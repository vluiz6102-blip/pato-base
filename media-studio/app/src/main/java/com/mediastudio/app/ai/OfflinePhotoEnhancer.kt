package com.mediastudio.app.ai

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/** Offline after its first model download. Uses Real-ESRGAN General x4v3. */
object OfflinePhotoEnhancer {
    private const val MODEL_URL =
        "https://huggingface.co/julienkay/Real-ESRGAN-onnx/resolve/main/onnx/realesr-general-x4v3.onnx?download=true"
    private const val MODEL_FILE = "realesr-general-x4v3.onnx"

    fun enhance(context: Context, input: Bitmap): Bitmap {
        val model = ensureModel(context)
        val tileSize = selectTileSize(context)
        val overlap = 16
        val scale = minOf(1f, 4096f / (maxOf(input.width, input.height) * 4f))
        val outputWidth = (input.width * 4f * scale).roundToInt().coerceAtLeast(1)
        val outputHeight = (input.height * 4f * scale).roundToInt().coerceAtLeast(1)
        val output = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(output)
        val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)

        val env = OrtEnvironment.getEnvironment()
        var options = OrtSession.SessionOptions()
        options.setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
        var session: OrtSession? = null
        try {
            try {
                options.addNnapi()
                session = env.createSession(model.absolutePath, options)
            } catch (_: Exception) {
                try { options.close() } catch (_: Exception) {}
                options = OrtSession.SessionOptions()
                options.setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
                session = env.createSession(model.absolutePath, options)
            }
            val activeSession = session
                ?: throw IllegalStateException("Não foi possível iniciar o modelo de IA.")
            val horizontalTiles = (input.width + tileSize - 1) / tileSize
            val verticalTiles = (input.height + tileSize - 1) / tileSize

            for (row in 0 until verticalTiles) {
                for (column in 0 until horizontalTiles) {
                    val coreLeft = column * tileSize
                    val coreTop = row * tileSize
                    val coreRight = minOf(input.width, coreLeft + tileSize)
                    val coreBottom = minOf(input.height, coreTop + tileSize)
                    val expandedLeft = maxOf(0, coreLeft - overlap)
                    val expandedTop = maxOf(0, coreTop - overlap)
                    val expandedRight = minOf(input.width, coreRight + overlap)
                    val expandedBottom = minOf(input.height, coreBottom + overlap)
                    val tile = Bitmap.createBitmap(
                        input,
                        expandedLeft,
                        expandedTop,
                        expandedRight - expandedLeft,
                        expandedBottom - expandedTop
                    )
                    val enhancedTile = try {
                        runInference(env, activeSession, tile)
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
        } finally {
            try { session?.close() } catch (_: Exception) {}
            try { options.close() } catch (_: Exception) {}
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

    private fun runInference(env: OrtEnvironment, session: OrtSession, bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val plane = width * height
        val floats = FloatArray(3 * plane)
        for (i in pixels.indices) {
            val color = pixels[i]
            floats[i] = Color.red(color) / 255f
            floats[plane + i] = Color.green(color) / 255f
            floats[2 * plane + i] = Color.blue(color) / 255f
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
            env, inputBuffer,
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
                for (i in 0 until outPlane) {
                    val r = (buffer.get(i).coerceIn(0f, 1f) * 255f).roundToInt()
                    val g = (buffer.get(outPlane + i).coerceIn(0f, 1f) * 255f).roundToInt()
                    val b = (buffer.get(2 * outPlane + i).coerceIn(0f, 1f) * 255f).roundToInt()
                    outPixels[i] = Color.rgb(r, g, b)
                }
                return Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888).apply {
                    setPixels(outPixels, 0, outWidth, 0, 0, outWidth, outHeight)
                }
            }
        } finally {
            inputTensor.close()
        }
    }

    private fun selectInputLimit(context: Context): Int {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        return when {
            memory.availMem >= 3_000_000_000L -> 768
            memory.availMem >= 1_500_000_000L -> 512
            else -> 384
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
