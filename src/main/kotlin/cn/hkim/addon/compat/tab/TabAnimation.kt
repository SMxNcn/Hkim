package cn.hkim.addon.compat.tab

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.features.impl.misc.DynamicIsland
import cn.hkim.addon.gui.screen.HudEditScreen
import cn.hkim.addon.hud.Bounds
import cn.hkim.addon.utils.render.Easing
import cn.hkim.addon.utils.render.GuiAnimation
import cn.hkim.addon.utils.render.island.IslandAnchor
import cn.hkim.addon.utils.render.island.IslandHost
import cn.hkim.addon.utils.render.island.IslandUser
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle

object TabAnimation {
    private const val CONTAINER_PADDING = 2f
    private const val MEASURE_OFFSET = 4096f

    private val anim = GuiAnimation.create(0f, 0f)
        .duration(150L)
        .easing(Easing.CUBIC_OUT)

    private var target = 0f
    private var listRect: Bounds? = null

    private var measuring: TabBounds? = null
    private var measuringBackground: TabBounds? = null
    private var offsetY = 0f
    private var insideSpan = false
    private var alpha = 1f

    private var skyHanniUpAt = 0L
    private var externalDrawRequested = false
    private var externalUp = false
    private var suppressNative = false
    private var inManualRender = false

    var forcingListKey = false

    class TabFrame internal constructor(
        val progress: Float,
        val container: Bounds?,
        internal val external: Boolean,
    )

    @JvmStatic
    fun requestExternalDraw(): Boolean {
        skyHanniUpAt = System.currentTimeMillis()
        if (!DynamicIsland.enabled || !DynamicIsland.canRenderTabOnIsland || insideSpan || !SkyHanniTab.available) return false
        externalDrawRequested = true
        setTarget(1f)
        return true
    }

    @JvmStatic
    fun shouldSuppressNative(): Boolean {
        if (inManualRender || !suppressNative) return false
        if (!DynamicIsland.enabled || !DynamicIsland.canRenderTabOnIsland) return false
        if (mc.gui.hud.isHidden || mc.gui.screen() is HudEditScreen) return false
        return true
    }

    @JvmStatic
    fun noteNativeFrame() {
        if (inManualRender) return
        IslandHost.listShowing = listShowingNow()
    }

    fun beginIsland(): TabFrame? {
        suppressNative = false
        IslandHost.listShowing = listShowingNow()

        val drawnThisFrame = externalDrawRequested
        externalDrawRequested = false
        if (drawnThisFrame) externalUp = true

        if (!DynamicIsland.canRenderTabOnIsland) {
            resetState()
            return null
        }

        if (IslandHost.hasOther(IslandUser.TAB)) {
            if (listRect != null) anim.snapTo(0f)
            target = 0f
            externalUp = false
            listRect = null
            releaseTab()
            return null
        }

        if (externalUp) {
            setTarget(if (drawnThisFrame) 1f else 0f)
            val progress = anim.getValue()
            if (!drawnThisFrame && progress <= 0f) {
                externalUp = false
            } else {
                return prepare(progress, external = true)
            }
        }

        val down = mc.options.keyPlayerList.isDown
        setTarget(if (down) 1f else 0f)
        val progress = anim.getValue()
        if (!down && progress <= 0f) {
            listRect = null
            releaseTab()
            return null
        }
        return prepare(progress, external = false)
    }

    fun drawContent(graphics: GuiGraphicsExtractor, tickTracker: DeltaTracker, shape: IslandAnchor?, frame: TabFrame) {
        val progress = frame.progress
        insideSpan = true
        alpha = ((progress - 0.1f) / (0.5f - 0.1f)).coerceIn(0f, 1f)

        var pushed = false
        var scissor = false
        val container = frame.container
        if (container != null && shape != null && progress < 1f) {
            val inset = shape.radius * 0.2929f
            val left = (shape.bounds.x + inset).toInt()
            val top = (shape.bounds.y + inset).toInt()
            val right = (shape.bounds.x + shape.bounds.w - inset).toInt().coerceAtLeast(left + 1)
            val bottom = (shape.bounds.y + shape.bounds.h - inset).toInt().coerceAtLeast(top + 1)
            graphics.enableScissor(left, top, right, bottom)
            scissor = true
        }
        if (container == null) {
            graphics.pose().pushMatrix()
            graphics.pose().translate(0f, -MEASURE_OFFSET)
            pushed = true
            offsetY = MEASURE_OFFSET
        } else {
            offsetY = 0f
        }

        if (scissor) {
            measuring = null
            measuringBackground = null
        } else {
            measuring = TabBounds()
            measuringBackground = TabBounds()
        }
        try {
            if (frame.external) {
                SkyHanniTab.draw(graphics)
            } else {
                forcingListKey = true
                inManualRender = true
                try {
                    VanillaTab.draw(graphics, tickTracker)
                } finally {
                    inManualRender = false
                    forcingListKey = false
                }
            }
        } finally {
            insideSpan = false
            if (pushed) graphics.pose().popMatrix()
            if (scissor) graphics.disableScissor()
            finishMeasuring()
        }
    }

    fun reset() {
        insideSpan = false
        inManualRender = false
        forcingListKey = false
        measuring = null
        measuringBackground = null
        offsetY = 0f
        alpha = 1f
        skyHanniUpAt = 0L
        resetState()
    }

    @JvmStatic
    fun trackElement(bounds: ScreenRectangle?) {
        measuring?.include(bounds)
    }

    @JvmStatic
    fun dropTabBackground(color: Int, bounds: ScreenRectangle?): Boolean {
        if (!insideSpan || color != 0x80000000.toInt()) return false
        measuringBackground?.include(bounds)
        return true
    }

    @JvmStatic
    fun fadeTabColor(color: Int): Int {
        if (!insideSpan || alpha >= 1f) return color
        val faded = ((color ushr 24) * alpha).toInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (faded shl 24)
    }

    private fun prepare(progress: Float, external: Boolean): TabFrame {
        suppressNative = true
        val rect = listRect ?: return TabFrame(progress, null, external)
        IslandHost.acquire(IslandUser.TAB)
        val container = Bounds(
            rect.x - CONTAINER_PADDING, rect.y - CONTAINER_PADDING,
            rect.w + CONTAINER_PADDING * 2f, rect.h + CONTAINER_PADDING * 2f,
        )
        return TabFrame(progress, container, external)
    }

    private fun finishMeasuring() {
        val collector = measuring ?: return
        val background = measuringBackground
        measuring = null
        measuringBackground = null
        val offset = offsetY

        val content = collector.result?.let { shift(it, offset) }
        val backgroundRect = background?.result?.let { shift(it, offset) }
        val measured = backgroundRect ?: content
        if (measured == null) {
            listRect = null
            releaseTab()
            return
        }
        listRect = if (SkyHanniTab.hidesBackground()) union(measured, SkyHanniTab.listBounds()) else measured
    }

    private fun shift(rect: Bounds, offset: Float): Bounds =
        if (offset == 0f) rect else Bounds(rect.x, rect.y + offset, rect.w, rect.h)

    private fun resetState() {
        externalUp = false
        externalDrawRequested = false
        target = 0f
        anim.snapTo(0f)
        listRect = null
        releaseTab()
    }

    private fun listShowingNow(): Boolean =
        mc.options.keyPlayerList.isDown ||
            (skyHanniUpAt != 0L && System.currentTimeMillis() - skyHanniUpAt < 120L)

    private fun setTarget(value: Float) {
        if (target == value) return
        target = value
        anim.duration(DynamicIsland.animationDurationMs)
        anim.animateTo(value)
    }

    private fun releaseTab() {
        IslandHost.clearShape(IslandUser.TAB)
        IslandHost.release(IslandUser.TAB)
    }

    private fun union(a: Bounds, b: Bounds?): Bounds {
        if (b == null) return a
        val left = minOf(a.x, b.x)
        val top = minOf(a.y, b.y)
        return Bounds(
            left, top,
            maxOf(a.x + a.w, b.x + b.w) - left,
            maxOf(a.y + a.h, b.y + b.h) - top,
        )
    }
}
