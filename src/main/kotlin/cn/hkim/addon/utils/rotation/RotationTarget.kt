package cn.hkim.addon.utils.rotation

import cn.hkim.addon.Hkim.mc
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import kotlin.math.atan2
import kotlin.math.sqrt

internal data class TargetRotation(val yaw: Float, val pitch: Float)

internal object RotationTarget {
    fun of(vec: Vec3): TargetRotation? {
        val player = mc.player ?: return null

        val dx = vec.x - player.x
        val dz = vec.z - player.z
        val eyeY = player.y + player.eyeHeight
        val dy = vec.y - eyeY

        val horizontalDist = sqrt(dx * dx + dz * dz)
        if (horizontalDist < 0.001) {
            return TargetRotation(player.yRot, if (dy > 0) -90f else 90f)
        }

        val yawRad = atan2(dz, dx)
        val pitchRad = atan2(dy, horizontalDist)

        val yaw = (yawRad * 180.0f / Math.PI).toFloat() - 90.0f
        val pitch = (pitchRad * 180.0f / Math.PI).toFloat() * -1.0f

        return TargetRotation(
            Mth.wrapDegrees(yaw),
            Mth.wrapDegrees(pitch).coerceIn(-90f, 90f)
        )
    }
}
