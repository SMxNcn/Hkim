package cn.hkim.addon.gui.screen

//? if 26.4 {
/*import cn.hkim.addon.utils.mcGuiMouseX
import cn.hkim.addon.utils.mcGuiMouseY
*///? }
import cn.hkim.addon.Hkim
import cn.hkim.addon.compat.input.InputCompat
import cn.hkim.addon.config.ModuleConfig
import cn.hkim.addon.features.ModuleManager
import cn.hkim.addon.hud.Bounds
import cn.hkim.addon.hud.HudAlignment
import cn.hkim.addon.hud.HudBlurBackground
import cn.hkim.addon.hud.HudElement
import cn.hkim.addon.utils.HudUtils.drawHorizontalLine
import cn.hkim.addon.utils.HudUtils.drawVerticalLine
import cn.hkim.addon.utils.parseColoredText
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawRoundedRect
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawSkikoText
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import kotlin.math.abs

class HudEditScreen(private val parent: Screen? = null) : Screen(Component.literal("HUD Editor")) {
    private var draggingElement: HudElement? = null
    private var dragStartMouseX = 0f
    private var dragStartMouseY = 0f
    private var lastDragMouseX = 0f
    private var lastDragMouseY = 0f

    private var lastHoveredElement: HudElement? = null

    //? if 26.3 {
    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        val tick = object : DeltaTracker {
            override fun getGameTimeDeltaTicks(): Float = delta
            override fun getGameTimeDeltaPartialTick(ignoreFrozenGame: Boolean): Float = delta
            override fun getRealtimeDeltaTicks(): Float = delta
        }
        renderEditor(graphics, mouseX, mouseY, tick)
    }
    //? } else {
    /*override fun extractRenderState(graphics: GuiGraphicsExtractor) {
        renderEditor(graphics, mcGuiMouseX.toInt(), mcGuiMouseY.toInt(), Hkim.mc.deltaTracker)
    }
    *///? }

    private fun renderEditor(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, tick: DeltaTracker) {
        val mf = mouseX.toFloat(); val mfY = mouseY.toFloat()

        HudBlurBackground.renderEditor(graphics)

        val halfW = width / 2f; val halfH = height / 2f
        graphics.drawHorizontalLine(0f, halfH, width.toFloat(), -1, 0.5f)
        graphics.drawVerticalLine(halfW, 0f, height.toFloat(), -1, 0.5f)

        for (module in ModuleManager.getAll()) {
            if (module.enabled) {
                module.render(graphics, tick)
            }
        }

        val elements = ModuleManager.getAll().filter { it.enabled }.flatMap { it.hudElements }
        var hovered: HudElement? = null
        for (i in elements.indices.reversed()) {
            val el = elements[i]
            if (!el.isVisible()) continue
            val bounds = el.getScreenBounds()
            if (bounds.contains(mf, mfY) && hovered == null) hovered = el
        }
        lastHoveredElement = hovered

        for (el in elements) {
            if (!el.isVisible()) continue
            renderElementOverlay(graphics, el.getScreenBounds(), el == hovered)
        }

        val target = hovered ?: draggingElement
        if (target != null) {
            val displayName = target.name.ifEmpty { target.owner?.name ?: "?" }
            val boldName = "§l$displayName§r"
            val scaleText = "§f${"%.1f".format(target.hudScale)}x"
            val lines = if (isShiftDown()) {
                listOfNotNull(
                    "§f$boldName§7 §7(${target.owner?.javaClass?.simpleName ?: "?"}) $scaleText",
                    target.desc.takeIf { it.isNotEmpty() }?.let { "§f$it" }
                )
            } else {
                listOf("§f$boldName $scaleText")
            }
            var iy = 4f
            val fontSize = Hkim.mc.font.lineHeight.toFloat()
            for (line in lines) {
                graphics.drawSkikoText(parseColoredText(line).component, 4f, iy, fontSize, 0xFFFFFFFF.toInt())
                iy += Hkim.mc.font.lineHeight + 1f
            }
        }
    }

    private fun renderElementOverlay(graphics: GuiGraphicsExtractor, bounds: Bounds, hovered: Boolean = false) {
        if (bounds.w <= 0f || bounds.h <= 0f) return
        graphics.drawRoundedRect(
            bounds.x, bounds.y, bounds.w, bounds.h,
            if (hovered) HOVERED_FILL else IDLE_FILL,
            0f,
        )
    }

    private companion object {
        // Low-opacity white fills so the element content stays readable.
        private const val IDLE_FILL = 0x12FFFFFF    // ~7% white
        private const val HOVERED_FILL = 0x2EFFFFFF // ~18% white
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (event.button() != InputCompat.MOUSE_LEFT) return super.mouseClicked(event, doubleClick)
        val mx = event.x.toFloat(); val my = event.y.toFloat()
        val hit = ModuleManager.getAll().filter { it.enabled }.flatMap { it.hudElements }.asReversed().firstOrNull { el ->
            el.isVisible() && el.getScreenBounds().contains(mx, my)
        } ?: return super.mouseClicked(event, doubleClick)

        draggingElement = hit
        dragStartMouseX = mx
        dragStartMouseY = my
        lastDragMouseX = mx
        lastDragMouseY = my
        return true
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        val el = draggingElement ?: return super.mouseDragged(event, dx, dy)
        val mx = event.x.toFloat()
        val my = event.y.toFloat()
        el.setScreenX(el.actualX() + (mx - lastDragMouseX))
        el.setScreenY(el.actualY() + (my - lastDragMouseY))
        lastDragMouseX = mx
        lastDragMouseY = my

        if (isShiftDown()) snapToCrosshair(el)
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (draggingElement != null) {
            val mx = event.x.toFloat(); val my = event.y.toFloat()
            if (mx != dragStartMouseX || my != dragStartMouseY) {
                autoSwitchAnchor(draggingElement!!)
            }
            draggingElement = null
            ModuleConfig.saveConfig()
            return true
        }
        return super.mouseReleased(event)
    }

    private fun autoSwitchAnchor(el: HudElement) {
        val bounds = el.getScreenBounds()
        val newAlign = HudAlignment.forPosition(
            bounds.x + bounds.w / 2f,
            bounds.y + bounds.h / 2f,
            width.toFloat(),
            height.toFloat(),
        ) ?: return

        if (newAlign != el.hudAlignment) {
            el.switchAlignment(newAlign)
        }
    }

    private fun snapToCrosshair(el: HudElement) {
        val bounds = el.getScreenBounds()
        val sw = width.toFloat()
        val sh = height.toFloat()
        val cx = sw / 2f
        val cy = sh / 2f

        val snapThreshold = maxOf(bounds.w, bounds.h) * 0.3f
        if (snapThreshold <= 0f) return

        fun snapAxis(
            coord: Float, size: Float,
            screenCenter: Float, base: Float, origin: Float,
            setAnchor: (Float) -> Unit
        ) {
            val candidates = listOf(
                coord to 0f,
                coord + size / 2f to size / 2f,
                coord + size to size
            )
            val (closest, offset) = candidates.minBy { abs(it.first - screenCenter) }
            if (abs(closest - screenCenter) <= snapThreshold) {
                setAnchor(screenCenter - base - offset + origin)
            }
        }

        snapAxis(bounds.x, bounds.w, cx, el.hudAlignment.baseX(sw.toInt()), el.originX()) { el.anchorX = it }

        val newBounds = el.getScreenBounds()
        snapAxis(newBounds.y, newBounds.h, cy, el.hudAlignment.baseY(sh.toInt()), el.originY()) { el.anchorY = it }
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (scrollY == 0.0) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
        val el = lastHoveredElement ?: return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
        val delta = if (scrollY > 0) 0.1f else -0.1f
        val newScale = (el.hudScale + delta).coerceIn(0.2f, 4f)
        el.scaleCenter(newScale)
        ModuleConfig.saveConfig()
        return true
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        val el = lastHoveredElement ?: return super.keyPressed(event)
        val step = if (InputCompat.shiftPressed(event.modifiers())) 10f else 1f
        when (event.key) {
            InputCompat.KEY_LEFT -> el.anchorX -= step
            InputCompat.KEY_RIGHT -> el.anchorX += step
            InputCompat.KEY_UP -> el.anchorY -= step
            InputCompat.KEY_DOWN -> el.anchorY += step
            else -> return super.keyPressed(event)
        }
        ModuleConfig.saveConfig()
        return true
    }

    override fun isPauseScreen() = false

    private fun isShiftDown(): Boolean = InputCompat.isShiftDown()

    override fun onClose() {
        ModuleConfig.saveConfig()
        Hkim.mc.gui.setScreen(parent)
    }
}
