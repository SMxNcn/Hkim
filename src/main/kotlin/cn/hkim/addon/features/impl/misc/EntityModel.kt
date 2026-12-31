package cn.hkim.addon.features.impl.misc

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.config.settings.BooleanSetting
import cn.hkim.addon.config.settings.DropdownSetting
import cn.hkim.addon.config.settings.NumberSetting
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.utils.toRadians
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.Font
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.entity.state.HumanoidRenderState
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState
import net.minecraft.network.chat.Component
import net.minecraft.util.LightCoordsUtil
import org.joml.Quaternionf
import kotlin.math.cos
import kotlin.math.sin

@ModuleInfo("entity_model", Category.MISC)
object EntityModel : Module("Entity Model", "Customize entities models.") {
    private val targets by DropdownSetting("Targets", "Which entities receive the transforms.")
    private val self by BooleanSetting("Self", "Apply to your own model.", true).depends { targets }
    private val players by BooleanSetting("Players", "Apply to other players.", false).depends { targets }
    private val mobs by BooleanSetting("Mobs", "Apply to all other visible mobs.", false).depends { targets }

    private val sixSeven by BooleanSetting("67", "67 Dance?!", false)
    private val bounce by BooleanSetting("Bounce", "Squash the model against the feet.", true)
    private val spin by BooleanSetting("Spin", "Rotate the model around the world Y axis.", false)

    private val bounceDepth by NumberSetting("Bounce Depth", "How far the height travels, anchored at the feet.", 0.4f, 0.05f, 0.9f, 0.05f).depends { bounce }
    private val bounceWidth by NumberSetting("Bounce Width", "Extra width at maximum squash; depth stays unchanged.", 0.5f, 0f, 2f, 0.05f).depends { bounce }
    private val bounceSpeed by NumberSetting("Bounce Speed", "Bounce loops per second; each loop squashes twice.", 1.1f, 0.2f, 5f, 0.1f).depends { bounce }
    private val spinSpeed by NumberSetting("Spin Speed", "", 390f, -480f, 480f, 10f, "°/s").depends { spin }

    private var scaleX = 1f
    private var scaleY = 1f
    private var scaleZ = 1f
    private var yawDegrees = 0f
    private var offsetX = 0f
    private var offsetY = 0f
    private var offsetZ = 0f

    @JvmStatic
    @JvmOverloads
    fun setScale(x: Float, y: Float = x, z: Float = x) {
        scaleX = x
        scaleY = y
        scaleZ = z
    }

    @JvmStatic
    fun setYaw(degrees: Float) {
        yawDegrees = degrees
    }

    @JvmStatic
    fun setOffset(x: Float, y: Float, z: Float) {
        offsetX = x
        offsetY = y
        offsetZ = z
    }

    fun resetTransform() {
        setScale(1f)
        setYaw(0f)
        setOffset(0f, 0f, 0f)
    }

    private fun shouldTransform(state: LivingEntityRenderState): Boolean {
        if (!enabled || state.isInvisible || state.isInvisibleToPlayer || state.deathTime > 0f) return false
        val avatar = state as? AvatarRenderState
        if (avatar != null && avatar.id == mc.player?.id) return self

        return (players && avatar != null) || (mobs && avatar == null)
    }

    @JvmStatic
    fun applyWorldTransform(state: LivingEntityRenderState, poseStack: PoseStack) {
        if (!shouldTransform(state)) return

        var yaw = yawDegrees
        val x = offsetX
        val y = offsetY
        val z = offsetZ

        if (spin) yaw += spinAngle()

        if (yaw != 0f) poseStack.rotate(Quaternionf().rotateY(toRadians(yaw)))
        if (x != 0f || y != 0f || z != 0f) poseStack.translate(x, y, z)
    }

    @JvmStatic
    fun applyModelScale(state: LivingEntityRenderState, poseStack: PoseStack) {
        if (!shouldTransform(state)) return

        val amount = if (bounce) bounceAmount() else 0f
        val y = scaleY * (1f - bounceDepth * amount)
        val spread = 1f + bounceWidth * amount

        val x = scaleX * spread
        val z = scaleZ * spread
        if (x == 1f && y == 1f && z == 1f) return
        poseStack.scale(x, y, z)
    }

    private fun spinAngle(): Float = (System.currentTimeMillis() / 1000.0 * spinSpeed % 360.0).toFloat()

    private fun phase(speed: Float): Float {
        val periodMs = (1000f / speed).coerceAtLeast(1f)
        return (System.currentTimeMillis() % periodMs.toLong()).toFloat() / periodMs
    }

    private const val BOUNCE_LENGTH = 0.91667f
    private val BOUNCE_TIMES = floatArrayOf(0f, 0.25f, 0.45833f, 0.70833f, BOUNCE_LENGTH)
    private val BOUNCE_VALUES = floatArrayOf(0f, 1f, 0f, 1f, 0f)

    private fun bounceAmount(): Float {
        val time = phase(bounceSpeed) * BOUNCE_LENGTH
        var i = 0
        while (i < BOUNCE_TIMES.size - 2 && time > BOUNCE_TIMES[i + 1]) i++
        val t = (time - BOUNCE_TIMES[i]) / (BOUNCE_TIMES[i + 1] - BOUNCE_TIMES[i])
        val p1 = BOUNCE_VALUES[i]
        val p2 = BOUNCE_VALUES[i + 1]

        return p1 + (p2 - p1) * t * t * (3f - 2f * t)
    }

    private const val SIX_SEVEN_PERIOD_MS = 500L
    private const val SIX_SEVEN_RANGE = 7f
    private val SIX_SEVEN_VALUES = floatArrayOf(-7f, 0f, 7f, 0f, -7f)

    @JvmStatic
    fun applyBodyAnimation(state: HumanoidRenderState, model: HumanoidModel<*>) {
        if (!sixSeven) return
        val avatar = state as? AvatarRenderState ?: return
        if (!shouldTransform(avatar)) return

        val value = sixSevenValue()
        val k = sixSevenFraction(value)

        model.head.zRot = toRadians(value)
        model.body.zRot = toRadians(-value)
        model.rightArm.xRot = toRadians(-(105f + (50f - 105f) * k))
        model.rightArm.zRot = toRadians(30f)
        model.leftArm.xRot = toRadians(-(50f + (105f - 50f) * k))
        model.leftArm.zRot = toRadians(-30f)
    }

    private fun sixSevenValue(): Float {
        val phase = (System.currentTimeMillis() % SIX_SEVEN_PERIOD_MS).toFloat() / SIX_SEVEN_PERIOD_MS
        val segments = SIX_SEVEN_VALUES.size - 1
        val scaled = phase * segments
        val i = scaled.toInt().coerceAtMost(segments - 1)
        val t = scaled - i
        val eased = t * t * (3f - 2f * t)
        val from = SIX_SEVEN_VALUES[i]
        val to = SIX_SEVEN_VALUES[i + 1]
        return from + (to - from) * eased
    }

    private fun sixSevenFraction(value: Float): Float = ((value + SIX_SEVEN_RANGE) / (SIX_SEVEN_RANGE * 2f)).coerceIn(0f, 1f)

    private fun sixSevenDisplayFraction(): Float {
        val phase = (System.currentTimeMillis() % SIX_SEVEN_PERIOD_MS).toFloat() / SIX_SEVEN_PERIOD_MS
        return if (phase < 0.5f) phase * 2f else 2f - phase * 2f
    }

    private const val SIX_SEVEN_DISPLAY_HEIGHT = 1.9f
    private const val SIX_SEVEN_DISPLAY_FORWARD = 0.6f
    private const val SIX_SEVEN_DISPLAY_SIDE = 0.3f
    private const val SIX_SEVEN_GLYPH_HALF_HEIGHT = 0.1125f // 9 px line height * 0.025 / 2

    private val sixText = Component.literal("6").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
    private val sevenText = Component.literal("7").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)

    @JvmStatic
    fun submitBodyDisplay(state: LivingEntityRenderState, poseStack: PoseStack, collector: SubmitNodeCollector) {
        if (!sixSeven) return
        val avatar = state as? AvatarRenderState ?: return
        if (!shouldTransform(avatar)) return

        val k = sixSevenDisplayFraction()
        val text = if (k < 0.5f) sixText else sevenText
        val yawRad = toRadians(avatar.bodyRot)
        val sinYaw = sin(yawRad)
        val cosYaw = cos(yawRad)

        val side = (1f - 2f * k) * SIX_SEVEN_DISPLAY_SIDE
        val x = -sinYaw * SIX_SEVEN_DISPLAY_FORWARD - cosYaw * side
        val y = SIX_SEVEN_DISPLAY_HEIGHT + SIX_SEVEN_GLYPH_HALF_HEIGHT
        val z = cosYaw * SIX_SEVEN_DISPLAY_FORWARD - sinYaw * side

        poseStack.pushPose()
        poseStack.translate(x, y, z)
        poseStack.rotate(Quaternionf().rotateY(-yawRad))
        val glyphScale = 0.025f
        poseStack.scale(glyphScale, -glyphScale, glyphScale)
        collector.submitText(
            poseStack,
            -mc.font.width(text) / 2f,
            6.7f,
            text.visualOrderText,
            true,
            Font.DisplayMode.NORMAL,
            LightCoordsUtil.FULL_BRIGHT,
            0xFFFFFFFF.toInt(),
            0,
            0,
        )
        poseStack.popPose()
    }

    override fun onDisable() = resetTransform()
}
