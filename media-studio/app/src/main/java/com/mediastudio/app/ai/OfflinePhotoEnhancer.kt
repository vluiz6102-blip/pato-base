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
        val maxSide = selectInputLimit(context)
        val longest = maxOf(input.width, input.height)
        val scale = minOf(1f, maxSide.toFloat() / longest.toFloat())
        val working = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                input,
                (input.width * scale).roundToInt().coerceAtLeast(1),
                (input.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else input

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
            val activeSession = session ?: throw IllegalStateException("Não foi possível iniciar o modelo de IA.")
            return runInference(env, activeSession, working)
        } finally {
            try { session?.close() } catch (_: Exception) {}
            try { options.close() } catch (_: Exception) {}
            if (working !== input) working.recycle()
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
