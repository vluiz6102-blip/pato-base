package com.mediastudio.app.ai

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.media.MediaFormat
import androidx.media3.common.MediaItem
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.coroutineContext

/**
 * Short-clip AI restoration using a reusable Real-ESRGAN session and Media3 image sequences.
 * Frames are processed independently; this is not a temporally trained video model.
 */
object OfflineVideoEnhancer {
    const val FPS = 25
    const val MAX_DURATION_MS = 8_000L
    private const val FRAME_DURATION_MS = 40L

    data class PreparedExport internal constructor(
        val composition: Composition,
        val frameCount: Int,
        val durationMs: Long,
        private val workDirectory: File
    ) : Closeable {
        override fun close() {
            workDirectory.deleteRecursively()
        }
    }

    suspend fun prepare(
        context: Context,
        uri: Uri,
        startMs: Long,
        endMs: Long,
        maxOutputEdge: Int = 1920,
        onProgress: suspend (Int, String) -> Unit
    ): PreparedExport = withContext(Dispatchers.IO) {
        val safeStart = startMs.coerceAtLeast(0L)
        val duration = (endMs - safeStart).coerceAtLeast(0L)
        require(duration in 500L..MAX_DURATION_MS) {
            "A restauração por IA aceita trechos de 0,5 a 8 segundos nesta versão."
        }

        val workDirectory = File(context.cacheDir, "media_studio_ai_video_" + System.currentTimeMillis())
        if (!workDirectory.mkdirs()) throw IllegalStateException("Não foi possível criar a pasta temporária de IA.")
        var success = false
        try {
            coroutineContext.ensureActive()
            onProgress(2, "Verificando vídeo e faixa de áudio...")
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val framesDirectory = File(workDirectory, "frames").apply { mkdirs() }
                val frameCount = ((duration + FRAME_DURATION_MS - 1L) / FRAME_DURATION_MS).toInt()
                val frameItems = ArrayList<EditedMediaItem>(frameCount)

                onProgress(5, "Carregando o modelo de IA...")
                OfflinePhotoEnhancer.open(context, maxOutputEdge.coerceIn(1280, 3840)).use { engine ->
                    for (index in 0 until frameCount) {
                        coroutineContext.ensureActive()
                        val timeUs = (safeStart + index * FRAME_DURATION_MS) * 1_000L
                        val frame = retriever.getFrameAtTime(
                            timeUs,
                            MediaMetadataRetriever.OPTION_CLOSEST
                        ) ?: throw IllegalStateException(
                            "Não foi possível decodificar o quadro " + (index + 1) + "."
                        )
                        val enhanced = try {
                            engine.enhance(frame)
                        } finally {
                            frame.recycle()
                        }
                        try {
                            val frameFile = File(framesDirectory, "frame_" + index.toString().padStart(5, '0') + ".jpg")
                            FileOutputStream(frameFile).use { stream ->
                                if (!enhanced.compress(android.graphics.Bitmap.CompressFormat.JPEG, 94, stream)) {
                                    throw IllegalStateException("Falha ao gravar um quadro aprimorado.")
                                }
                                stream.flush()
                            }
                            val image = MediaItem.Builder()
                                .setUri(Uri.fromFile(frameFile))
                                .setImageDurationMs(FRAME_DURATION_MS)
                                .build()
                            frameItems.add(
                                EditedMediaItem.Builder(image)
                                    .setFrameRate(FPS)
                                    .build()
                            )
                        } finally {
                            enhanced.recycle()
                        }
                        if (index % 2 == 0 || index == frameCount - 1) {
                            val percent = 8 + ((index + 1) * 82 / frameCount)
                            onProgress(percent, "Aprimorando quadro " + (index + 1) + " de " + frameCount + "...")
                        }
                    }
                }

                coroutineContext.ensureActive()
                val videoSequence = EditedMediaItemSequence.Builder(frameItems).build()
                val composition = if (containsAudio(context, uri)) {
                    val clipping = MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(safeStart)
                        .setEndPositionMs(endMs)
                        .build()
                    val audioItem = MediaItem.Builder()
                        .setUri(uri)
                        .setClippingConfiguration(clipping)
                        .build()
                    val audioEdited = EditedMediaItem.Builder(audioItem)
                        .setRemoveVideo(true)
                        .build()
                    val audioSequence = EditedMediaItemSequence.Builder(listOf(audioEdited)).build()
                    Composition.Builder(videoSequence, audioSequence).build()
                } else {
                    Composition.Builder(videoSequence).build()
                }
                onProgress(93, "Preparando a exportação do vídeo...")
                success = true
                PreparedExport(composition, frameCount, duration, workDirectory)
            } finally {
                retriever.release()
            }
        } finally {
            if (!success) workDirectory.deleteRecursively()
        }
    }

    private fun containsAudio(context: Context, uri: Uri): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            (0 until extractor.trackCount).any { index ->
                val format: MediaFormat = extractor.getTrackFormat(index)
                format.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            }
        } catch (_: Exception) {
            false
        } finally {
            extractor.release()
        }
    }
}
