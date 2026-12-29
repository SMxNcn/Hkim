package cn.hkim.addon.runtime

import cn.hkim.addon.utils.render.skiko.SkikoGradient
import cn.hkim.addon.utils.render.skiko.SkikoRoundEdge
import net.minecraft.client.gui.GuiGraphicsExtractor

data class SkikoTextRun(val text: String, val color: Int, val bold: Boolean)

interface SkikoRuntime : AutoCloseable {
    fun initPipRenderer()

    fun beginBatch(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, width: Float, height: Float,
        clipRadius: Float = 0f
    )

    fun beginBatch(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, width: Float, height: Float,
        clipRadius: Float = 0f,
        backdrop: BackdropBlur
    )

    fun beginCachedBatch(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, width: Float, height: Float,
        cacheKey: Any?,
        cacheToken: Int?,
        clipRadius: Float = 0f
    )

    fun endBatch()

    fun drawBackdropBlur(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, w: Float, h: Float,
        backdrop: BackdropBlur,
        cacheKey: Any? = null
    )

    fun drawRoundedRect(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, w: Float, h: Float,
        fillColor: Int,
        borderColor: Int = 0,
        borderWidth: Float = 0f,
        radius: Float = 0f,
        shadowColor: Int = 0,
        feather: Float = 0f,
        spread: Float = 0f,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawRoundedRect(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, w: Float, h: Float,
        fillColor: Int,
        borderColor: Int = 0,
        borderWidth: Float = 0f,
        radius: Float = 0f,
        shadowColor: Int = 0,
        feather: Float = 0f,
        spread: Float = 0f,
        cacheKey: Any? = null,
        cacheToken: Int? = null,
        backdrop: BackdropBlur
    )

    fun drawEdgeRoundedRect(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, w: Float, h: Float,
        fillColor: Int,
        radius: Float,
        edge: SkikoRoundEdge,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawCircle(
        graphics: GuiGraphicsExtractor,
        cx: Float, cy: Float,
        fillColor: Int,
        borderColor: Int = 0,
        borderWidth: Float = 0f,
        radius: Float,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawArc(
        graphics: GuiGraphicsExtractor,
        cx: Float, cy: Float,
        radius: Float,
        startAngle: Float,
        sweepAngle: Float,
        thickness: Float,
        color: Int,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawSector(
        graphics: GuiGraphicsExtractor,
        cx: Float, cy: Float,
        innerRadius: Float,
        outerRadius: Float,
        startAngle: Float,
        sweepAngle: Float,
        color: Int,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawParallelSector(
        graphics: GuiGraphicsExtractor,
        cx: Float, cy: Float,
        innerRadius: Float,
        outerRadius: Float,
        startAngle: Float,
        endAngle: Float,
        gap: Float,
        color: Int,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawLine(
        graphics: GuiGraphicsExtractor,
        x1: Float, y1: Float, x2: Float, y2: Float,
        color: Int,
        thickness: Float = 1f,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawGradientRectMulti(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, w: Float, h: Float,
        colors: List<Int>,
        positions: FloatArray? = null,
        direction: SkikoGradient = SkikoGradient.LEFT_RIGHT,
        radius: Float = 0f,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawGradientRectMulti(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, w: Float, h: Float,
        colors: List<Int>,
        positions: FloatArray? = null,
        direction: SkikoGradient = SkikoGradient.LEFT_RIGHT,
        radius: Float = 0f,
        cacheKey: Any? = null,
        cacheToken: Int? = null,
        backdrop: BackdropBlur
    )

    fun drawSquareClipped(
        graphics: GuiGraphicsExtractor,
        cx: Float, cy: Float,
        width: Float, height: Float,
        borderColor: Int,
        borderWidth: Float,
        clipX: Float, clipY: Float, clipW: Float, clipH: Float,
        clipRadius: Float = 0f,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun textWidth(text: String, size: Float, bold: Boolean = false): Float
    fun textHeight(size: Float, bold: Boolean = false): Float

    fun drawCenteredText(
        graphics: GuiGraphicsExtractor,
        text: String,
        centerX: Float,
        y: Float,
        size: Float,
        color: Int,
        bold: Boolean = false,
        shadow: Boolean = false,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawTextRuns(
        graphics: GuiGraphicsExtractor,
        runs: List<SkikoTextRun>,
        x: Float,
        y: Float,
        size: Float,
        width: Float,
        shadow: Boolean = false,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawClippedText(
        graphics: GuiGraphicsExtractor,
        text: String,
        x: Float, y: Float,
        size: Float,
        color: Int,
        clipX: Float, clipY: Float, clipW: Float, clipH: Float,
        bold: Boolean = false,
        clipRadius: Float = 0f,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawGradientText(
        graphics: GuiGraphicsExtractor,
        text: String,
        x: Float, y: Float,
        size: Float,
        startColor: Int,
        endColor: Int,
        bold: Boolean = false,
        direction: SkikoGradient = SkikoGradient.LEFT_RIGHT,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawClippedRect(
        graphics: GuiGraphicsExtractor,
        x: Float, y: Float, w: Float, h: Float,
        color: Int,
        clipX: Float, clipY: Float, clipW: Float, clipH: Float,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun drawImage(
        graphics: GuiGraphicsExtractor,
        resourcePath: String,
        x: Float, y: Float,
        w: Float, h: Float,
        radius: Float,
        tintColor: Int = 0,
        rotationDegrees: Float = 0f,
        cacheKey: Any? = null,
        cacheToken: Int? = null
    )

    fun status(): String

    override fun close() = Unit
}
