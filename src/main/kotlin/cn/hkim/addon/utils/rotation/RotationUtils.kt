package cn.hkim.addon.utils.rotation

import cn.hkim.addon.Hkim.mc
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import kotlin.math.abs
import kotlin.math.round

/**
 * Visible and silent rotation entry point.
 *
 * The client view stays untouched while silent aiming: only the
 * GCD-quantized server rotation is advanced towards the target.
 * Math helpers live in the sibling objects.
 */
object RotationUtils {
    private const val VISIBLE_AIM_TIMEOUT_NS = 1_000_000_000L
    private val smoother = RotationSmoother()
    private var initialized = false

    @JvmStatic
    var clientYaw = 0f
        private set

    @JvmStatic
    var clientPitch = 0f
        private set

    @JvmStatic
    var serverYaw = 0f
        private set

    @JvmStatic
    var serverPitch = 0f
        private set

    @JvmStatic
    var isSilentAiming = false
        private set

    @JvmStatic
    var isStoppingAiming = false
        private set

    private var aimOwner: Any? = null

    private var visibleAiming = false
    private var visibleAimOwner: Any? = null
    private var lastVisibleAimNs = 0L

    @JvmStatic
    fun syncClientRotation(yaw: Float, pitch: Float) {
        clientYaw = yaw
        clientPitch = pitch

        if (!initialized) {
            serverYaw = yaw
            serverPitch = pitch
            smoother.begin(yaw, pitch)
            initialized = true
        }

        if (visibleAiming && System.nanoTime() - lastVisibleAimNs > VISIBLE_AIM_TIMEOUT_NS) {
            visibleAiming = false
            if (aimOwner === visibleAimOwner) aimOwner = null
            visibleAimOwner = null
        }

        if (!isSilentAiming && !isStoppingAiming && !visibleAiming) {
            serverYaw = yaw
            serverPitch = pitch
        }
    }

    @JvmStatic
    fun aimSilent(target: Vec3, aimSpeed: Float, startSpeedMultiplier: Float = 1.5f, owner: Any) {
        if (!initialized) return
        val player = mc.player ?: return

        if (player.isPassenger) {
            if (isSilentAiming || isStoppingAiming) cancelSilentAiming()
            return
        }

        val starting = !isSilentAiming
        if (starting) smoother.begin(serverYaw, serverPitch)

        val effectiveSpeed = if (starting || isStoppingAiming) {
            (aimSpeed * startSpeedMultiplier).coerceAtMost(1.0f)
        } else {
            aimSpeed
        }

        val targetRot = RotationTarget.of(target) ?: return
        smoother.step(targetRot.yaw, targetRot.pitch, effectiveSpeed)

        val gcd = RotationGcd.current()
        serverYaw = RotationGcd.quantize(serverYaw, smoother.yaw, gcd, true)
        serverPitch = RotationGcd.quantize(serverPitch, smoother.pitch, gcd, false, -90f, 90f)

        isSilentAiming = true
        isStoppingAiming = false
        visibleAiming = false
        visibleAimOwner = null
        aimOwner = owner

        applyModelRotation(serverYaw)
    }

    @JvmStatic
    fun tickStopAiming(stopSpeed: Float, owner: Any): Boolean {
        if (aimOwner != null && aimOwner !== owner) return false
        val player = mc.player
        if (player == null) {
            reset()
            return false
        }
        if (player.isPassenger) {
            if (isSilentAiming || isStoppingAiming) cancelSilentAiming()
            return false
        }

        val gcd = RotationGcd.current()
        smoother.step(clientYaw, clientPitch, stopSpeed)

        val nextYaw = RotationGcd.quantize(serverYaw, smoother.yaw, gcd, true)
        val nextPitch = RotationGcd.quantize(serverPitch, smoother.pitch, gcd, false, -90f, 90f)

        val moved = nextYaw != serverYaw || nextPitch != serverPitch
        serverYaw = nextYaw
        serverPitch = nextPitch

        val remainingYaw = abs(RotationMath.wrapTo180(serverYaw - clientYaw))
        val remainingPitch = abs(serverPitch - clientPitch)

        if (!moved && remainingYaw < gcd && remainingPitch < gcd) {
            val deltaYaw = round((serverYaw - player.yRot) / 360.0f) * 360.0f
            if (deltaYaw != 0.0f) {
                player.yRot = player.yRot + deltaYaw
                player.yRotO += deltaYaw
            }
            clientYaw = player.yRot
            clientPitch = player.xRot
            resetSilentState()
            return false
        }

        applyModelRotation(serverYaw)
        isStoppingAiming = true
        return true
    }

    @JvmStatic
    fun aimVisible(target: Vec3, aimSpeed: Float, owner: Any) {
        val player = mc.player ?: return
        if (aimOwner != null && aimOwner !== owner) return

        val now = System.nanoTime()
        if (!visibleAiming || now - lastVisibleAimNs > VISIBLE_AIM_TIMEOUT_NS) {
            smoother.begin(player.yRot, player.xRot)
        }
        lastVisibleAimNs = now

        val gcd = RotationGcd.current()
        if (abs(RotationMath.wrapTo180(player.yRot - smoother.yaw)) > gcd * 2f ||
            abs(player.xRot - smoother.pitch) > gcd * 2f
        ) {
            smoother.snap(player.yRot, player.xRot)
        }

        val targetRot = RotationTarget.of(target) ?: return
        smoother.step(targetRot.yaw, targetRot.pitch, aimSpeed)

        player.yRot = RotationGcd.quantize(player.yRot, smoother.yaw, gcd, true)
        player.xRot = RotationGcd.quantize(player.xRot, smoother.pitch, gcd, false, -90f, 90f)

        serverYaw = player.yRot
        serverPitch = player.xRot
        visibleAiming = true
        visibleAimOwner = owner
        isSilentAiming = false
        isStoppingAiming = false
        aimOwner = owner
        applyModelRotation(player.yRot)
    }

    @JvmStatic
    fun resyncServerRotation(yaw: Float, pitch: Float) {
        if (!isSilentAiming && !isStoppingAiming) return

        serverYaw = yaw
        serverPitch = pitch.coerceIn(-90f, 90f)
        smoother.begin(yaw, pitch)
        applyModelRotation(serverYaw)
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
        val target = RotationTarget.of(targetVec) ?: return false
        return abs(RotationMath.wrapTo180(serverYaw - target.yaw)) < threshold &&
                abs(RotationMath.wrapTo180(serverPitch - target.pitch)) < threshold
    }

    @JvmStatic
    fun reset() {
        initialized = false
        isSilentAiming = false
        isStoppingAiming = false
        aimOwner = null
        clientYaw = 0f
        clientPitch = 0f
        serverYaw = 0f
        serverPitch = 0f
        smoother.reset()
        visibleAiming = false
        visibleAimOwner = null
        lastVisibleAimNs = 0L
    }

    private fun resetSilentState() {
        serverYaw = clientYaw
        serverPitch = clientPitch
        smoother.snap(clientYaw, clientPitch)
        isSilentAiming = false
        isStoppingAiming = false
        visibleAiming = false
        visibleAimOwner = null
        aimOwner = null
    }

    private fun cancelSilentAiming() {
        resetSilentState()
        smoother.resetTiming()
    }
}
