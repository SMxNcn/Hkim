package cn.hkim.addon.utils.rotation

internal object RotationMath {
    fun wrapTo180(angle: Float): Float {
        var result = angle % 360.0f
        if (result >= 180.0f) result -= 360.0f
        if (result < -180.0f) result += 360.0f
        return result
    }
}
