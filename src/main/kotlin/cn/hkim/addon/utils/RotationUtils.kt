package cn.hkim.addon.utils

import cn.hkim.addon.Hkim.mc
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import kotlin.math.*

object RotationUtils {

    class Rotation(var yaw: Float, var pitch: Float) {
        override fun toString(): String = "Rotation{yaw=$yaw, pitch=$pitch}"

        fun equals(other: Rotation, epsilon: Float = 0.01f): Boolean =
            abs(this.yaw - other.yaw) < epsilon && abs(this.pitch - other.pitch) < epsilon
    }

    private var initialized = false

    @JvmStatic
    var clientYaw: Float = 0f
        private set

    @JvmStatic
    var clientPitch: Float = 0f
        private set

    @JvmStatic
    var serverYaw: Float = 0f
        private set

    @JvmStatic
    var serverPitch: Float = 0f
        private set

    @JvmStatic
    var isSilentAiming: Boolean = false
        private set

    @JvmStatic
    var isStoppingAiming: Boolean = false
        private set

    @JvmStatic
    private var aimOwner: Any? = null

    fun wrapAngleTo180(angle: Float): Float {
        var result = angle % 360.0f
        if (result >= 180.0f) result -= 360.0f
        if (result < -180.0f) result += 360.0f
        return result
    }

    fun exponentialSmooth(current: Float, target: Float, factor: Float): Float {
        val f = factor.coerceIn(0.01f, 1.0f)
        val steps = (mc.frameTimeNs / (1_000_000_000.0 / 200.0)).coerceIn(0.0, 10.0)
//        val frameFactor = 1.0 - (1.0 - f).pow(steps)
        val deltaSeconds = mc.frameTimeNs / 1_000_000_000.0
        val targetPerSecond = 1.0 - (1.0 - f).pow(300.0)
        val frameFactor = 1.0 - (1.0 - targetPerSecond).pow(deltaSeconds)
        return current + wrapAngleTo180(target - current) * frameFactor.toFloat()
    }

    fun vec3ToRotation(vec: Vec3): Rotation {
        val player = mc.player ?: return Rotation(0f, 0f)

        val dx = vec.x - player.x
        val dz = vec.z - player.z
        val eyeY = player.y + player.eyeHeight
        val dy = vec.y - eyeY

        val horizontalDist = sqrt(dx * dx + dz * dz)

        if (horizontalDist < 0.001) {
            return Rotation(
                player.yRot,
                if (dy > 0) -90f else 90f
            )
        }

        val yawRad = atan2(dz, dx)
        val pitchRad = atan2(dy, horizontalDist)

        val yaw = (yawRad * 180.0f / Math.PI).toFloat() - 90.0f
        val pitch = (pitchRad * 180.0f / Math.PI).toFloat() * -1.0f

        return Rotation(
            Mth.wrapDegrees(yaw),
            Mth.clamp(Mth.wrapDegrees(pitch), -90f, 90f)
        )
    }

    @JvmStatic
    fun syncClientRotation(yaw: Float, pitch: Float) {
        clientYaw = yaw
        clientPitch = pitch

        if (!initialized) {
            serverYaw = yaw
            serverPitch = pitch
            initialized = true
        }

        if (!isSilentAiming && !isStoppingAiming) {
            serverYaw = yaw
            serverPitch = pitch
        }
    }

    @JvmStatic
    fun aimSilent(target: Vec3, aimSpeed: Float, startSpeedMultiplier: Float = 1.5f, owner: Any) {
        if (!initialized) return
        val targetRot = vec3ToRotation(target)

        val effectiveSpeed = if (isStoppingAiming || !isSilentAiming) {
            isStoppingAiming = false
            (aimSpeed * startSpeedMultiplier).coerceAtMost(1.0f)
        } else {
            aimSpeed
        }

        serverYaw = exponentialSmooth(serverYaw, targetRot.yaw, effectiveSpeed)
        serverPitch = exponentialSmooth(serverPitch, targetRot.pitch, effectiveSpeed)
        isSilentAiming = true
        aimOwner = owner

        applyModelRotation(serverYaw)
    }

    @JvmStatic
    fun tickStopAiming(stopSpeed: Float, owner: Any): Boolean {
        if (aimOwner != null && aimOwner !== owner) return false
        val angularDiffYaw = abs(wrapAngleTo180(serverYaw - clientYaw))
        val angularDiffPitch = abs(wrapAngleTo180(serverPitch - clientPitch))

        if (angularDiffYaw < 0.1f && angularDiffPitch < 0.1f) {
            val player = mc.player
            if (player != null) {
                val deltaYaw = round((serverYaw - player.yRot) / 360.0f) * 360.0f
                if (deltaYaw != 0.0f) {
                    player.yRot = player.yRot + deltaYaw
                    player.yRotO += deltaYaw
                }
                clientYaw = player.yRot
            } else {
                clientYaw += round((serverYaw - clientYaw) / 360.0f) * 360.0f
            }
            serverYaw = clientYaw
            serverPitch = clientPitch
            isStoppingAiming = false
            isSilentAiming = false
            aimOwner = null
            return false
        }

        serverYaw = exponentialSmooth(serverYaw, clientYaw, stopSpeed)
        serverPitch = exponentialSmooth(serverPitch, clientPitch, stopSpeed)
        applyModelRotation(serverYaw)
        isStoppingAiming = true
        return true
    }

    @JvmStatic
    fun aimVisible(target: Vec3, aimSpeed: Float, owner: Any) {
        val player = mc.player ?: return
        if (aimOwner != null && aimOwner !== owner) return
        val targetRot = vec3ToRotation(target)
        player.yRot = exponentialSmooth(player.yRot, targetRot.yaw, aimSpeed)
        player.xRot = exponentialSmooth(player.xRot, targetRot.pitch, aimSpeed)
        serverYaw = player.yRot
        serverPitch = player.xRot
        applyModelRotation(player.yRot)
        isSilentAiming = false
        aimOwner = owner
    }

    @JvmStatic
    fun applyModelRotation(yaw: Float) {
        val player = mc.player ?: return
        val wrapped = Mth.wrapDegrees(yaw)
        player.yBodyRot = wrapped
        player.yBodyRotO = wrapped
        player.yHeadRot = wrapped
        player.yHeadRotO = wrapped
    }

    @JvmStatic
    fun isAligned(targetVec: Vec3, threshold: Float = 0.5f): Boolean {
        val target = vec3ToRotation(targetVec)
        return abs(wrapAngleTo180(serverYaw - target.yaw)) < threshold &&
                abs(wrapAngleTo180(serverPitch - target.pitch)) < threshold
    }

    @JvmStatic
    fun reset() {
        initialized = false
        isSilentAiming = false
        isStoppingAiming = false
        aimOwner = null
        clientYaw = 0f; clientPitch = 0f
        serverYaw = 0f; serverPitch = 0f
    }
}