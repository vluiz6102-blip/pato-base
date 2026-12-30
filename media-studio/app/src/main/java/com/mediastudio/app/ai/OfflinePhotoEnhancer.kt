package com.mediastudio.app.ai

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import java.io.Closeable
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Local Real-ESRGAN x4 inference.
 * The model is downloaded once; an open Session can be reused for an entire video.
 */
object OfflinePhotoEnhancer {
    private const val MODEL_URL =
        "https://huggingface.co/julienkay/Real-ESRGAN-onnx/resolve/main/onnx/realesr-general-x4v3.onnx?download=true"
    private const val MODEL_FILE = "realesr-general-x4v3.onnx"

    fun enhance(context: Context, input: Bitmap): Bitmap {
        open(context, 4096).use { engine -> return engine.enhance(input) }
    }

    fun open(context: Context, maxOutputEdge: Int = 4096): Session {
        val model = ensureModel(context)
        val env = OrtEnvironment.getEnvironment()
        val tileSize = selectTileSize(context)
        val nnapiOptions = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
        }
        try {
            nnapiOptions.addNnapi()
            val nnapiSession = env.createSession(model.absolutePath, nnapiOptions)
            return Session(env, nnapiSession, nnapiOptions, tileSize, maxOutputEdge, model.absolutePath, true)
        } catch (_: Exception) {
            try { nnapiOptions.close() } catch (_: Exception) {}
        }

        val cpuOptions = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
        }
        return try {
            val cpuSession = env.createSession(model.absolutePath, cpuOptions)
            Session(env, cpuSession, cpuOptions, tileSize, maxOutputEdge, model.absolutePath, false)
        } catch (error: Exception) {
            try { cpuOptions.close() } catch (_: Exception) {}
            throw error
        }
    }

    class Session internal constructor(
        private val environment: OrtEnvironment,
        private var session: OrtSession,
        private var sessionOptions: OrtSession.SessionOptions,
        private val tileSize: Int,
        private val maxOutputEdge: Int,
        private val modelPath: String,
        private var nnapiActive: Boolean
    ) : Closeable {
        @Synchronized
        fun enhance(input: Bitmap): Bitmap {
            require(!input.isRecycled) { "A imagem de entrada já foi liberada." }
            val edgeLimit = maxOutputEdge.coerceIn(512, 4096)
            val scale = minOf(1f, edgeLimit.toFloat() / (maxOf(input.width, input.height) * 4f))
            val outputWidth = (input.width * 4f * scale).roundToInt().coerceAtLeast(1)
            val outputHeight = (input.height * 4f * scale).roundToInt().coerceAtLeast(1)
            val output = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(output)
            val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
            val overlap = 16

            try {
                val columns = (input.width + tileSize - 1) / tileSize
                val rows = (input.height + tileSize - 1) / tileSize
                for (row in 0 until rows) {
                    for (column in 0 until columns) {
                        val coreLeft = column * tileSize
                        val coreTop = row * tileSize
                        val coreRight = minOf(input.width, coreLeft + tileSize)
                        val coreBottom = minOf(input.height, coreTop + tileSize)
                        val expandedLeft = maxOf(0, coreLeft - overlap)
                        val expandedTop = maxOf(0, coreTop - overlap)
                        val expandedRight = minOf(input.width, coreRight + overlap)
                        val expandedBottom = minOf(input.height, coreBottom + overlap)
                        val tile = Bitmap.createBitmap(
                            input, expandedLeft, expandedTop,
                            expandedRight - expandedLeft, expandedBottom - expandedTop
                        )
                        val enhancedTile = try {
                            infer(tile)
                        } finally {
                            if (tile !== input) tile.recycle()
                        }
                        try {
                            val sourceRect = android.graphics.Rect(
                                (coreLeft - expandedLeft) * 4,
                                (coreTop - expandedTop) * 4,
                                (coreRight - expandedLeft) * 4,
                                (coreBottom - expandedTop) * 4
                            )
                            val destinationRect = android.graphics.RectF(
                                coreLeft * 4f * scale,
                                coreTop * 4f * scale,
                                coreRight * 4f * scale,
                                coreBottom * 4f * scale
                            )
                            canvas.drawBitmap(enhancedTile, sourceRect, destinationRect, paint)
                        } finally {
                            enhancedTile.recycle()
                        }
                    }
                }
                return output
            } catch (error: Exception) {
                output.recycle()
                throw error
            }
        }

        private fun infer(bitmap: Bitmap): Bitmap {
            return try {
                inferWithCurrentSession(bitmap)
            } catch (error: Exception) {
                if (!nnapiActive) throw error
                // Some NNAPI drivers accept the graph but fail with a dynamic tile shape.
                // Recreate a CPU session once, then retry this exact tile.
                try { session.close() } catch (_: Exception) {}
                try { sessionOptions.close() } catch (_: Exception) {}
                val cpuOptions = OrtSession.SessionOptions().apply {
                    setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
                }
                session = try {
                    environment.createSession(modelPath, cpuOptions)
                } catch (cpuError: Exception) {
                    try { cpuOptions.close() } catch (_: Exception) {}
                    throw cpuError
                }
                sessionOptions = cpuOptions
                nnapiActive = false
                inferWithCurrentSession(bitmap)
            }
        }

        private fun inferWithCurrentSession(bitmap: Bitmap): Bitmap {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val plane = width * height
            val floats = FloatArray(3 * plane)
            for (index in pixels.indices) {
                val color = pixels[index]
                floats[index] = Color.red(color) / 255f
                floats[plane + index] = Color.green(color) / 255f
                floats[2 * plane + index] = Color.blue(color) / 255f
            }

            val inputName = session.inputNames.firstOrNull()
                ?: throw IllegalStateException("O modelo não declarou uma entrada.")
            val outputName = session.outputNames.firstOrNull()
                ?: throw IllegalStateException("O modelo não declarou uma saída.")
            val inputBuffer = ByteBuffer.allocateDirect(floats.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
            inputBuffer.put(floats)
            inputBuffer.rewind()
            val inputTensor = OnnxTensor.createTensor(
                environment,
                inputBuffer,
                longArrayOf(1, 3, height.toLong(), width.toLong())
            )
            try {
                session.run(mapOf(inputName to inputTensor)).use { result ->
                    val output = result.get(outputName).orElseThrow {
                        IllegalStateException("O modelo não retornou imagem.")
                    } as? OnnxTensor ?: throw IllegalStateException("Saída do modelo inválida.")
                    val shape = (output.info as TensorInfo).shape
                    if (shape.size != 4 || shape[1] != 3L) {
                        throw IllegalStateException("Formato de saída incompatível.")
                    }
                    val outHeight = shape[2].toInt()
                    val outWidth = shape[3].toInt()
                    val outPlane = outWidth * outHeight
                    val buffer = output.floatBuffer
                        ?: throw IllegalStateException("Não foi possível ler a saída do modelo.")
                    if (buffer.remaining() < outPlane * 3) {
                        throw IllegalStateException("Saída do modelo incompleta.")
                    }
                    val outPixels = IntArray(outPlane)
                    for (index in 0 until outPlane) {
                        val red = (buffer.get(index).coerceIn(0f, 1f) * 255f).roundToInt()
                        val green = (buffer.get(outPlane + index).coerceIn(0f, 1f) * 255f).roundToInt()
                        val blue = (buffer.get(2 * outPlane + index).coerceIn(0f, 1f) * 255f).roundToInt()
                        outPixels[index] = Color.rgb(red, green, blue)
                    }
                    return Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888).apply {
                        setPixels(outPixels, 0, outWidth, 0, 0, outWidth, outHeight)
                    }
                }
            } finally {
                inputTensor.close()
            }
        }

        override fun close() {
            try { session.close() } finally {
                try { sessionOptions.close() } catch (_: Exception) {}
            }
        }
    }

    private fun selectTileSize(context: Context): Int {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        return when {
            memory.availMem >= 3_000_000_000L -> 384
            memory.availMem >= 1_500_000_000L -> 320
            else -> 256
        }
    }

    private fun ensureModel(context: Context): File {
        val directory = File(context.filesDir, "models").apply { mkdirs() }
        val model = File(directory, MODEL_FILE)
        if (model.exists() && model.length() in 1_000_000L..20_000_000L) return model

        val partial = File(directory, "$MODEL_FILE.part")
        if (partial.exists()) partial.delete()
        val connection = URL(MODEL_URL).openConnection() as HttpURLConnection
        connection.connectTimeout = 20_000
        connection.readTimeout = 120_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "MEDIA-STUDIO-Android")
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException(
                    "Não foi possível baixar o modelo de IA (" + connection.responseCode + ")."
                )
            }
            connection.inputStream.use { input ->
                partial.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            if (partial.length() !in 1_000_000L..20_000_000L) {
                throw IllegalStateException("O arquivo do modelo está incompleto ou inválido.")
            }
            if (model.exists()) model.delete()
            if (!partial.renameTo(model)) {
                partial.copyTo(model, overwrite = true)
                partial.delete()
            }
            return model
        } catch (error: Exception) {
            partial.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }
}
