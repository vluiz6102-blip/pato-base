package com.mediastudio.app.ui

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max

/**
 * Linked-channel program compressor for PCM playback/export.
 * The strength control ranges from transparent to moderate compression.
 */
@androidx.media3.common.util.UnstableApi
class DynamicCompressorAudioProcessor : BaseAudioProcessor() {
    @Volatile
    private var strength: Float = 0f
    private var envelopeGain = 1f
    private var attackCoefficient = 0.1f
    private var releaseCoefficient = 0.01f

    fun setStrength(value: Float) {
        strength = value.coerceIn(0f, 1f)
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) return AudioProcessor.AudioFormat.NOT_SET
        if (inputAudioFormat.channelCount !in 1..8) return AudioProcessor.AudioFormat.NOT_SET
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(1)
        attackCoefficient = (1.0 - exp(-1.0 / (sampleRate * 0.012))).toFloat()
        releaseCoefficient = (1.0 - exp(-1.0 / (sampleRate * 0.160))).toFloat()
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: java.nio.ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val floatPcm = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val channels = inputAudioFormat.channelCount
        val bytesPerSample = if (floatPcm) 4 else 2
        val frameBytes = channels * bytesPerSample
        val frameCount = inputBuffer.remaining() / frameBytes
        val output = replaceOutputBuffer(inputBuffer.remaining())
        val amount = strength
        val threshold = 0.92f - amount * 0.48f
        val ratio = 1f + amount * 4.5f
        val makeupGain = 1f + amount * 0.18f
        val samples = FloatArray(channels)

        repeat(frameCount) {
            var peak = 0f
            for (channel in 0 until channels) {
                val sample = if (floatPcm) {
                    inputBuffer.float.coerceIn(-1f, 1f)
                } else {
                    inputBuffer.short.toFloat() / 32768f
                }
                samples[channel] = sample
                peak = max(peak, abs(sample))
            }

            val targetGain = if (amount <= 0.001f || peak <= threshold) {
                1f
            } else {
                val compressedPeak = threshold + (peak - threshold) / ratio
                (compressedPeak / peak).coerceIn(0.2f, 1f)
            }
            val coefficient = if (targetGain < envelopeGain) attackCoefficient else releaseCoefficient
            envelopeGain += (targetGain - envelopeGain) * coefficient

            for (channel in 0 until channels) {
                val processed = (samples[channel] * envelopeGain * makeupGain).coerceIn(-1f, 1f)
                if (floatPcm) {
                    output.putFloat(processed)
                } else {
                    output.putShort((processed * 32767f).toInt().coerceIn(-32768, 32767).toShort())
                }
            }
        }
        output.flip()
    }

    override fun onFlush() {
        envelopeGain = 1f
    }

    override fun onReset() {
        envelopeGain = 1f
        strength = 0f
    }
}
