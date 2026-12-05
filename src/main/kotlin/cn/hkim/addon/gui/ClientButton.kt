package cn.hkim.addon.gui

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.utils.ColorUtils
import cn.hkim.addon.utils.render.Easing
import cn.hkim.addon.utils.render.GuiAnimation
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawRoundedRectWithBorder
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawSkikoCenteredText
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.network.chat.Component

class ClientButton(
    x: Int, y: Int,
    width: Int, height: Int,
    private val component: Component,
    onPress: OnPress,
): Button(x, y, width, height, component, onPress, DEFAULT_NARRATION) {

    private val hoverAnim = GuiAnimation.create()
        .duration(150L)
        .easing(Easing.CUBIC_OUT)

    private var wasHovered = false

    //? if 26.3 {
    override fun extractContents(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, f: Float) {
        renderContents(graphics)
    }
    //? } else {
    /*override fun extractContents(graphics: GuiGraphicsExtractor) {
        renderContents(graphics)
    }
    *///? }

    private fun renderContents(graphics: GuiGraphicsExtractor) {
        val hovered = isHovered
        if (hovered != wasHovered) {
            wasHovered = hovered
            hoverAnim.animateTo(if (hovered) 1f else 0f)
        }

        val progress = hoverAnim.getValue()
        val bgColor = ColorUtils.lerpColor(0x202A2A2A, 0x20AAAAAA, progress)
        val borderColor = ColorUtils.lerpColor(0x53969696, 0x63AAAAAA, progress)

        val textColor = component.style.color
            ?.let { 0xFF000000.toInt() or (it.value and 0xFFFFFF) }
            ?: ColorUtils.lerpColor(0xFFE0E0E0.toInt(), 0xFFFFFFFF.toInt(), progress)

        graphics.drawRoundedRectWithBorder(x.toFloat(), y.toFloat(), width.toFloat(), height.toFloat(), bgColor, borderColor, 1f, 4f)

        graphics.drawSkikoCenteredText(// 1
            component.string,
            this.x + this.width / 2f,
            this.y + 3f,
            mc.font.lineHeight.toFloat(),
            textColor,
        )
    }
}