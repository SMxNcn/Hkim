package cn.hkim.addon.utils.rotation

import cn.hkim.addon.Hkim.mc
import kotlin.math.round

internal object RotationGcd {
    fun current(): Float {
        val f = mc.options.sensitivity().get() * 0.6 + 0.2
        return (f * f * f * 1.2).toFloat()
    }

    fun quantize(
        from: Float,
        to: Float,
        gcd: Float,
        wrapYaw: Boolean,
        min: Float? = null,
        max: Float? = null,
    ): Float {
        if (!gcd.isFinite() || gcd <= 0f) return to

        val delta = if (wrapYaw) RotationMath.wrapTo180(to - from) else to - from
        val pixels = round(delta.toDouble() / gcd.toDouble())
        var result = (from.toDouble() + pixels * gcd.toDouble()).toFloat()

        if (max != null && result > max) result -= gcd
        if (min != null && result < min) result += gcd
        return if (min != null && max != null) result.coerceIn(min, max) else result
    }
}
