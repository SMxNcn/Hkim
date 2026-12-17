package cn.hkim.addon.features.impl.render

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.config.settings.BooleanSetting
import cn.hkim.addon.config.settings.DropdownSetting
import cn.hkim.addon.config.settings.NumberSetting
import cn.hkim.addon.events.impl.TickEvent
import cn.hkim.addon.events.impl.WorldEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.features.impl.misc.FreeCam
import cn.hkim.addon.utils.containsOneOf
import cn.hkim.addon.utils.hasEthermerge
import cn.hkim.addon.utils.hasShadowWarp
import cn.hkim.addon.utils.itemId
import meteordevelopment.orbit.EventHandler
import net.minecraft.client.CameraType
import net.minecraft.core.BlockPos
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.Vec3
import kotlin.math.ceil

@ModuleInfo("camera", Category.RENDER)
object CameraHelper : Module("Camera Helper", "Modify your camera") {
    private val frontCamera by BooleanSetting("Front Camera", "Disables front camera.", true)
    private val cameraDist by NumberSetting("Camera Distance", "Third-person camera distance.", 4.0f, 2.0f, 10.0f, 0.1f)
    private val cameraClip by BooleanSetting("Camera Clip", "Allows the camera to clip through blocks.", false)

    private val smoothTransition by BooleanSetting("Smooth Perspective", "Animate the camera when switching between first and third person.", false)
    private val transitionDuration by NumberSetting("Transition Time", "Duration of the perspective switch animation.", 250f, 50f, 500f, 50f, "ms").depends { smoothTransition }

    private val smoothTeleport by BooleanSetting("Smooth Teleport", "Smoothly glide the camera when using teleport items.", false)
    private val teleportDuration by NumberSetting("Teleport Duration", "Duration of the smooth teleport animation.", 50f, 0f, 200f, 10f, "ms").depends { smoothTeleport }
    private val etherwarpDuration by NumberSetting("Etherwarp Duration", "Duration of the smooth etherwarp animation.", 100f, 0f, 200f, 10f, "ms").depends { smoothTeleport }
    private val smoothTeleportItems by DropdownSetting("Smooth Teleport Items", "Select which teleport items smooth the camera.").depends { smoothTeleport }
    private val smoothAote by BooleanSetting("AOTE / AOTV", "", true).depends { smoothTeleportItems }
    private val smoothEtherwarp by BooleanSetting("Etherwarp", "", true).depends { smoothTeleportItems }
    private val smoothWeird by BooleanSetting("Aspect of the Leech", "", true).depends { smoothTeleportItems }
    private val smoothSinrecall by BooleanSetting("Sinseeker Scythe", "", true).depends { smoothTeleportItems }
    private val smoothWither by BooleanSetting("Wither Blades", "", true).depends { smoothTeleportItems }

    private var smoothPos: Vec3? = null
    private var smoothRemainingMs = 0
    private var smoothDurationMs = 0
    private var smoothLastUseMs = 0L
    private var smoothLastFrameMs = 0L
    private var smoothOffset: Vec3 = Vec3.ZERO

    override fun onDisable() {
        resetSmoothTeleport()
    }

    @EventHandler
    private fun onItemUse(event: WorldEvent.ItemUse) {
        armSmoothTeleport(event.hand)
    }

    @EventHandler
    private fun onBlockUse(event: WorldEvent.BlockUse) {
        armSmoothTeleport(event.hand)
    }

    @EventHandler
    private fun onTick(event: TickEvent.End) {
        if (!enabled || !frontCamera) return
        if (mc.options.cameraType == CameraType.THIRD_PERSON_FRONT) {
            mc.options.cameraType = CameraType.FIRST_PERSON
        }
    }

    @JvmStatic
    fun canCameraClip() = enabled && cameraClip

    @JvmStatic
    fun getDistance() = cameraDist

    @JvmStatic
    private var suppressTransition = false

    @JvmStatic
    fun suppressNextTransition() {
        suppressTransition = true
    }

    @JvmStatic
    fun isTransitionActive(): Boolean {
        val active = enabled && smoothTransition && !suppressTransition
        suppressTransition = false
        return active
    }

    @JvmStatic
    fun getTransitionDurationMs() = transitionDuration.toLong()

    private fun armSmoothTeleport(hand: InteractionHand) {
        if (!enabled || !smoothTeleport || hand != InteractionHand.MAIN_HAND) return
        val player = mc.player ?: return
        if (mc.level == null || FreeCam.isFreecamActive) return

        val stack = player.mainHandItem
        val itemId = stack.itemId
        if (itemId.isEmpty()) return

        val aotv = itemId.containsOneOf("ASPECT_OF_THE_END", "ASPECT_OF_THE_VOID")
        val etherwarp = (aotv && mc.options.keyShift.isDown && stack.hasEthermerge) || itemId == "ETHERWARP_CONDUIT"
        val durationMs = if (etherwarp) {
            if (!smoothEtherwarp) return
            etherwarpDuration.toInt()
        } else {
            val allowed = when (itemId) {
                "ASPECT_OF_THE_END", "ASPECT_OF_THE_VOID" -> smoothAote
                "ASPECT_OF_THE_LEECH_1", "ASPECT_OF_THE_LEECH_2", "ASPECT_OF_THE_LEECH_3" -> smoothWeird
                "SINSEEKER_SCYTHE" -> smoothSinrecall
                "NECRON_BLADE", "ASTRAEA", "HYPERION", "SCYLLA", "VALKYRIE" -> smoothWither && stack.hasShadowWarp
                else -> false
            }
            if (!allowed) return
            teleportDuration.toInt()
        }
        if (durationMs <= 0) return

        smoothLastUseMs = System.currentTimeMillis()
        smoothDurationMs = durationMs
        if (smoothPos == null) {
            smoothPos = mc.gameRenderer.mainCamera().position()
        }
    }

    @JvmStatic
    fun onPlayerTeleport() {
        if (!enabled || !smoothTeleport || smoothPos == null) return
        if (FreeCam.isFreecamActive) {
            resetSmoothTeleport()
            return
        }
        smoothRemainingMs += minOf(300, smoothDurationMs)
        if (smoothRemainingMs > smoothDurationMs * 2) smoothRemainingMs = smoothDurationMs * 2
    }

    @JvmStatic
    fun getSmoothTeleportPos(realPos: Vec3): Vec3? {
        val now = System.currentTimeMillis()
        val delta = (now - smoothLastFrameMs).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        smoothLastFrameMs = now

        if (!enabled || !smoothTeleport) {
            resetSmoothTeleport()
            return null
        }
        if (smoothPos == null) return null
        val level = mc.level
        if (mc.player == null || level == null) {
            resetSmoothTeleport()
            return null
        }

        if (delta > 0) {
            if (smoothRemainingMs > smoothDurationMs * 2) smoothRemainingMs = smoothDurationMs * 2
            if (smoothRemainingMs < 0) smoothRemainingMs = 0

            if (now - smoothLastUseMs > 1000L && smoothRemainingMs <= 0) {
                resetSmoothTeleport()
                return null
            }

            if (smoothRemainingMs > 0) {
                val deltaMin = minOf(delta, smoothRemainingMs)
                val factor = deltaMin.toDouble() / smoothRemainingMs
                var pos = smoothPos!!.lerp(realPos, factor)
                if (!level.getBlockState(BlockPos.containing(pos.x, pos.y, pos.z)).isAir) {
                    pos = Vec3(pos.x, ceil(pos.y), pos.z)
                }
                smoothPos = pos
                smoothRemainingMs -= deltaMin
            } else {
                smoothPos = realPos
            }
        }

        if (smoothRemainingMs > 0) {
            val pos = smoothPos!!
            // Difference between the smoothed and real camera position, applied to the player model as well.
            smoothOffset = pos.subtract(realPos)
            return pos
        }
        smoothOffset = Vec3.ZERO
        return null
    }

    /**
     * Offset that the local player's render state should be shifted by so the model glides
     * together with the camera during a smooth teleport (used in third person).
     */
    @JvmStatic
    fun getSmoothTeleportOffset(): Vec3 {
        if (!enabled || !smoothTeleport || FreeCam.isFreecamActive) return Vec3.ZERO
        return smoothOffset
    }

    private fun resetSmoothTeleport() {
        smoothPos = null
        smoothRemainingMs = 0
        smoothDurationMs = 0
        smoothOffset = Vec3.ZERO
    }
}