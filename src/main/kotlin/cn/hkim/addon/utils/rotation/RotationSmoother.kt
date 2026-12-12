package cn.hkim.addon.utils.rotation

import kotlin.math.pow

internal class RotationSmoother {

    var yaw = 0f
        private set

    var pitch = 0f
        private set

    private var lastStepNs = 0L

    fun begin(yaw: Float, pitch: Float) {
        snap(yaw, pitch)
        lastStepNs = 0L
    }

    fun snap(yaw: Float, pitch: Float) {
        this.yaw = RotationMath.wrapTo180(yaw)
        this.pitch = pitch.coerceIn(-90f, 90f)
    }

    fun reset() {
        begin(0f, 0f)
    }

    fun resetTiming() {
        lastStepNs = 0L
    }

    fun step(targetYaw: Float, targetPitch: Float, factor: Float) {
        val now = System.nanoTime()
        val rawDelta = if (lastStepNs == 0L) {
            FRAME_60_SECONDS
        } else {
            (now - lastStepNs) / 1_000_000_000.0
        }
        lastStepNs = now

        val deltaSeconds = if (rawDelta > MAX_STEP_DELTA_SECONDS) {
            FRAME_60_SECONDS
        } else {
            rawDelta.coerceAtLeast(MIN_STEP_DELTA_SECONDS)
        }

        val f = factor.coerceIn(0.01f, 1.0f)
        val targetPerSecond = 1.0 - (1.0 - f).pow(NORMALISATION_FPS)
        val frameFactor = (1.0 - (1.0 - targetPerSecond).pow(deltaSeconds))
            .toFloat()
            .coerceAtMost(MAX_STEP_FRACTION)

        yaw = RotationMath.wrapTo180(yaw + RotationMath.wrapTo180(targetYaw - yaw) * frameFactor)
        pitch = (pitch + (targetPitch - pitch) * frameFactor).coerceIn(-90f, 90f)
    }

    private companion object {
        const val FRAME_60_SECONDS = 1.0 / 60.0
        const val MIN_STEP_DELTA_SECONDS = 1.0 / 1000.0
        const val MAX_STEP_DELTA_SECONDS = 0.1
        const val MAX_STEP_FRACTION = 0.25f
        const val NORMALISATION_FPS = 160.0
    }
}
