package com.mediastudio.app.ui

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.exp

/**
 * Lightweight linked-channel noise gate for PCM playback.
 *
 * This attenuates low-level ambience. It is not spectral AI denoising and cannot identify
 * a specific noise source. It is applied only when the decoder outputs PCM.
 */
@androidx.media3.common.util.UnstableApi
class NoiseGateAudioProcessor : BaseAudioProcessor() {
    @Volatile
    private var strength: Float = 0f

    private var smoothedGain: Float = 1f

    fun setStrength(value: Float) {
        strength = value.coerceIn(0f, 1f)
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        if (inputAudioFormat.channelCount !in 1..8) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return

        val encoding = inputAudioFormat.encoding
        val channels = inputAudioFormat.channelCount
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameSize = channels * bytesPerSample
        val inputBytes = inputBuffer.remaining()
        val frameCount = inputBytes / frameSize
        val output = replaceOutputBuffer(inputBytes)
        val threshold = 0.0005f + strength * strength * 0.045f
        val floorGain = 0.12f + (1f - strength) * 0.38f
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(1)
        val attack = (1.0 - exp(-1.0 / (sampleRate * 0.006))).toFloat()
        val release = (1.0 - exp(-1.0 / (sampleRate * 0.085))).toFloat()
        val frame = FloatArray(channels)

        repeat(frameCount) {
            var peak = 0f
            for (channel in 0 until channels) {
                val sample = if (encoding == C.ENCODING_PCM_FLOAT) {
                    inputBuffer.float.coerceIn(-1f, 1f)
                } else {
                    inputBuffer.short.toFloat() / 32768f
                }
                frame[channel] = sample
                peak = maxOf(peak, abs(sample))
            }

            val targetGain = if (strength <= 0.001f || peak >= threshold) {
                1f
            } else {
                floorGain + (1f - floorGain) * (peak / threshold).coerceIn(0f, 1f)
            }
            val smoothing = if (targetGain < smoothedGain) attack else release
            smoothedGain += (targetGain - smoothedGain) * smoothing

            for (channel in 0 until channels) {
                val processed = (frame[channel] * smoothedGain).coerceIn(-1f, 1f)
                if (encoding == C.ENCODING_PCM_FLOAT) {
                    output.putFloat(processed)
                } else {
                    output.putShort((processed * 32767f).toInt().coerceIn(-32768, 32767).toShort())
                }
            }
        }

        val remaining = inputBuffer.remaining()
        if (remaining > 0) {
            val tail = ByteArray(remaining)
            inputBuffer.get(tail)
            output.put(tail)
        }
        output.flip()
    }

    override fun onFlush() {
        smoothedGain = 1f
    }

    override fun onReset() {
        smoothedGain = 1f
        strength = 0f
    }
}
