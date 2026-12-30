package com.mediastudio.app.ui

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import kotlin.math.abs

/**
 * Headphone/speaker stereo field processor.
 *
 * Applies low-frequency mono anchoring and controllable mid/side width.
 * It does not synthesize discrete height channels or multichannel Atmos/DTS streams.
 */
@androidx.media3.common.util.UnstableApi
class StereoImmersiveAudioProcessor : BaseAudioProcessor() {
    @Volatile
    private var strength = 0f

    private var lowLeft = 0f
    private var lowRight = 0f
    private var lowPassAlpha = 0.08f

    fun setStrength(value: Float) {
        strength = value.coerceIn(0f, 1f)
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount != 2) return AudioProcessor.AudioFormat.NOT_SET
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) return AudioProcessor.AudioFormat.NOT_SET
        lowPassAlpha = (1f - kotlin.math.exp(
            (-2.0 * Math.PI * 180.0 / inputAudioFormat.sampleRate.coerceAtLeast(1)).toFloat()
        )).coerceIn(0.001f, 0.5f)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: java.nio.ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val inputFormat = inputAudioFormat
        val floatPcm = inputFormat.encoding == C.ENCODING_PCM_FLOAT
        val inputBytes = inputBuffer.remaining()
        val frameCount = inputBytes / 2 / if (floatPcm) 4 else 2
        val output = replaceOutputBuffer(inputBytes)
        val amount = strength
        val width = 1f + amount * 0.85f
        val lowLeftWeight = lowPassAlpha
        val lowRightWeight = lowPassAlpha

        repeat(frameCount) {
            val left = if (floatPcm) inputBuffer.float.coerceIn(-1f, 1f)
                else inputBuffer.short.toFloat() / 32768f
            val right = if (floatPcm) inputBuffer.float.coerceIn(-1f, 1f)
                else inputBuffer.short.toFloat() / 32768f

            lowLeft += (left - lowLeft) * lowLeftWeight
            lowRight += (right - lowRight) * lowRightWeight

            val lowMid = (lowLeft + lowRight) * 0.5f
            val highLeft = left - lowLeft
            val highRight = right - lowRight
            val highMid = (highLeft + highRight) * 0.5f
            val highSide = (highLeft - highRight) * 0.5f * width

            var outLeft = lowMid + highMid + highSide
            var outRight = lowMid + highMid - highSide

            // Softly fold excessive peaks back toward full scale without hard clipping.
            val peak = maxOf(abs(outLeft), abs(outRight))
            if (peak > 0.96f) {
                val gain = 0.96f / peak
                outLeft *= gain
                outRight *= gain
            }

            if (floatPcm) {
                output.putFloat(outLeft.coerceIn(-1f, 1f))
                output.putFloat(outRight.coerceIn(-1f, 1f))
            } else {
                output.putShort((outLeft * 32767f).toInt().coerceIn(-32768, 32767).toShort())
                output.putShort((outRight * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            }
        }
        output.flip()
    }

    override fun onFlush() {
        lowLeft = 0f
        lowRight = 0f
    }

    override fun onReset() {
        lowLeft = 0f
        lowRight = 0f
        strength = 0f
    }
}
