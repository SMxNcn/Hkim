package cn.hkim.addon.utils.render.skiko

import cn.hkim.addon.runtime.AssetInstaller
import cn.hkim.addon.utils.shadow
import org.jetbrains.skia.*
import org.jetbrains.skia.svg.SVGDOM
import org.jetbrains.skia.svg.SVGLengthContext
import org.joml.Matrix3x2fc
import java.awt.Color
import java.nio.file.Files
import java.nio.file.Path
import kotlin.math.*

object Skiko {
    private val typefaces = HashMap<SkikoFont, Typeface>()
    private val fallbackTypefaces = HashMap<FallbackKey, Typeface?>()
    private val imageCache = HashMap<String, CachedImage>()
    private var canvas: Canvas? = null
    private var frameSaveCount = 0
    private var alphaFactor = 1f

    val defaultFont = SkikoFont.system()

    private val fallbackRegular = SkikoFont.file("assets/hkim/font/Symbols-Regular.ttf")
    private val fallbackBold = SkikoFont.file("assets/hkim/font/Symbols-Bold.ttf")

    private const val SVG_RASTER_SCALE = 8f
    private const val SVG_MAX_RASTER = 2048
    private const val FONT_CACHE_LIMIT = 64

    private fun currentCanvas(): Canvas {
        return canvas ?: throw IllegalStateException("Skiko frame has not started.")
    }

    fun beginFrame(canvas: Canvas, width: Float, height: Float, dpr: Float) {
        this.canvas = canvas
        this.alphaFactor = 1f
        frameSaveCount = canvas.save()
        canvas.clipRect(Rect.makeXYWH(0f, 0f, width, height))
        canvas.scale(dpr, dpr)
    }

    fun endFrame() {
        currentCanvas().restoreToCount(frameSaveCount)
        canvas = null
        frameSaveCount = 0
        alphaFactor = 1f
    }

    fun push() {
        currentCanvas().save()
    }

    fun pop() {
        currentCanvas().restore()
    }

    fun scale(x: Number, y: Number) {
        currentCanvas().scale(x.toFloat(), y.toFloat())
    }

    fun scale(n: Number) = scale(n, n)

    fun translate(x: Number, y: Number) {
        currentCanvas().translate(x.toFloat(), y.toFloat())
    }

    fun rotate(radians: Number) {
        currentCanvas().rotate(Math.toDegrees(radians.toDouble()).toFloat())
    }

    fun transform(matrix: Matrix3x2fc) {
        currentCanvas().concat(matrix.toSkikoMatrix())
    }

    fun globalAlpha(amount: Number) {
        alphaFactor = amount.toFloat().coerceIn(0f, 1f)
    }

    fun pushScissor(x: Number, y: Number, w: Number, h: Number) {
        currentCanvas().save()
        currentCanvas().clipRect(Rect.makeXYWH(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat()))
    }

    fun popScissor() {
        currentCanvas().restore()
    }

    fun clipRect(x: Number, y: Number, w: Number, h: Number) {
        currentCanvas().clipRect(Rect.makeXYWH(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat()), ClipMode.INTERSECT)
    }

    fun clipRoundRect(x: Number, y: Number, w: Number, h: Number, radius: Number) {
        currentCanvas().clipRRect(
            RRect.makeLTRB(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), radius.toFloat()),
            ClipMode.INTERSECT
        )
    }

    fun line(x1: Number, y1: Number, x2: Number, y2: Number, thickness: Number, color: Color) {
        withPaint(color, PaintMode.STROKE) {
            it.strokeWidth = thickness.toFloat()
            currentCanvas().drawLine(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), it)
        }
    }

    fun drawEdgeRoundedRect(x: Number, y: Number, w: Number, h: Number, color: Color, radius: Number, edge: SkikoRoundEdge) {
        val fx = x.toFloat()
        val fy = y.toFloat()
        val fw = w.toFloat()
        val fh = h.toFloat()
        val fr = radius.toFloat().coerceAtLeast(0f)
        val radii = when (edge) {
            SkikoRoundEdge.TOP -> floatArrayOf(fr, fr, fr, fr, 0f, 0f, 0f, 0f)
            SkikoRoundEdge.BOTTOM -> floatArrayOf(0f, 0f, 0f, 0f, fr, fr, fr, fr)
            SkikoRoundEdge.LEFT -> floatArrayOf(fr, fr, 0f, 0f, 0f, 0f, fr, fr)
            SkikoRoundEdge.RIGHT -> floatArrayOf(0f, 0f, fr, fr, fr, fr, 0f, 0f)
        }

        withPaint(color) {
            currentCanvas().drawRRect(RRect.makeComplexLTRB(fx, fy, fx + fw, fy + fh, radii), it)
        }
    }

    fun rect(x: Number, y: Number, w: Number, h: Number, color: Color, radius: Number) {
        withPaint(color) {
            currentCanvas().drawRRect(RRect.makeLTRB(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), radius.toFloat()), it)
        }
    }

    fun rect(x: Number, y: Number, w: Number, h: Number, color: Color) {
        withPaint(color) {
            currentCanvas().drawRect(Rect.makeXYWH(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat()), it)
        }
    }

    fun hollowRect(x: Number, y: Number, w: Number, h: Number, thickness: Number, color: Color, radius: Number) {
        withPaint(color, PaintMode.STROKE) {
            it.strokeWidth = thickness.toFloat()
            currentCanvas().drawRRect(RRect.makeLTRB(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), radius.toFloat()), it)
        }
    }

    fun gradientRect(
        x: Number,
        y: Number,
        w: Number,
        h: Number,
        color1: Color,
        color2: Color,
        gradient: SkikoGradient,
        radius: Float
    ) {
        withPaint(Color.WHITE) { fill ->
            fill.shader = linearGradient(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat(), color1, color2, gradient)
            currentCanvas().drawRRect(RRect.makeLTRB(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), radius), fill)
        }
    }

    fun gradientRectMulti(
        x: Number,
        y: Number,
        w: Number,
        h: Number,
        colors: List<Color>,
        positions: FloatArray? = null,
        gradient: SkikoGradient,
        radius: Float
    ) {
        if (colors.size < 2) return
        withPaint(Color.WHITE) { fill ->
            fill.shader = multiLinearGradient(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat(), colors, positions, gradient)
            currentCanvas().drawRRect(RRect.makeLTRB(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), radius), fill)
        }
    }

    fun dropShadow(
        x: Number, y: Number, width: Number, height: Number,
        feather: Number, spread: Number, radius: Number,
        color: Color = Color(0, 0, 0, 125)
    ) {
        withPaint(color) { p ->
            p.maskFilter = MaskFilter.makeBlur(FilterBlurMode.NORMAL, feather.toFloat(), true)
            val spreadF = spread.toFloat()
            currentCanvas().drawRRect(
                RRect.makeLTRB(
                    x.toFloat() - spreadF,
                    y.toFloat() - spreadF,
                    x.toFloat() + width.toFloat() + spreadF,
                    y.toFloat() + height.toFloat() + spreadF,
                    radius.toFloat()
                ),
                p
            )
        }
    }

    fun circle(x: Number, y: Number, radius: Number, color: Color) {
        withPaint(color) {
            currentCanvas().drawCircle(x.toFloat(), y.toFloat(), radius.toFloat(), it)
        }
    }

    fun arc(cx: Number, cy: Number, radius: Number, startAngle: Float, sweepAngle: Float, thickness: Number, color: Color) {
        val r = radius.toFloat()
        val stroke = thickness.toFloat()
        if (r <= 0f || sweepAngle == 0f || stroke <= 0f) return
        if (abs(sweepAngle) >= (PI * 2.0).toFloat() - 1e-3f) {
            withPaint(color, PaintMode.STROKE) {
                it.strokeWidth = stroke
                currentCanvas().drawCircle(cx.toFloat(), cy.toFloat(), r, it)
            }
            return
        }
        PathBuilder().use { builder ->
            builder.arcTo(oval(cx.toFloat(), cy.toFloat(), r), degrees(startAngle), degrees(sweepAngle), true)
            builder.detach().use { path ->
                withPaint(color, PaintMode.STROKE) {
                    it.strokeWidth = stroke
                    currentCanvas().drawPath(path, it)
                }
            }
        }
    }

    fun sector(cx: Number, cy: Number, innerRadius: Number, outerRadius: Number, startAngle: Float, sweepAngle: Float, color: Color) {
        val outer = outerRadius.toFloat()
        val centerX = cx.toFloat()
        val centerY = cy.toFloat()
        val inner = innerRadius.toFloat().coerceIn(0f, outer)
        if (outer <= 0f || sweepAngle == 0f) return
        PathBuilder().use { builder ->
            if (inner > 0f) {
                builder.arcTo(oval(centerX, centerY, outer), degrees(startAngle), degrees(sweepAngle), true)
                builder.arcTo(oval(centerX, centerY, inner), degrees(startAngle + sweepAngle), degrees(-sweepAngle), false)
            } else {
                builder.moveTo(centerX, centerY)
                builder.arcTo(oval(centerX, centerY, outer), degrees(startAngle), degrees(sweepAngle), false)
            }
            builder.closePath()
            builder.detach().use { path ->
                withPaint(color) {
                    currentCanvas().drawPath(path, it)
                }
            }
        }
    }

    fun parallelSector(
        cx: Number, cy: Number,
        innerRadius: Number, outerRadius: Number,
        startAngle: Float, endAngle: Float,
        gap: Number,
        color: Color
    ) {
        val outer = outerRadius.toFloat()
        val inner = innerRadius.toFloat().coerceIn(0f, outer)
        val offset = (gap.toFloat() / 2f).coerceIn(0f, inner * 0.9f)
        val centerX = cx.toFloat()
        val centerY = cy.toFloat()
        if (outer <= 0f || endAngle <= startAngle) return

        PathBuilder().use { builder ->
            if (inner > 0f) {
                val outerStart = SkikoDraw.edgeAngle(startAngle, offset, outer)
                val outerEnd = SkikoDraw.edgeAngle(endAngle, -offset, outer)
                val innerEnd = SkikoDraw.edgeAngle(endAngle, -offset, inner)
                val innerStart = SkikoDraw.edgeAngle(startAngle, offset, inner)
                builder.arcTo(oval(centerX, centerY, outer), degrees(outerStart), degrees(outerEnd - outerStart), true)
                builder.arcTo(oval(centerX, centerY, inner), degrees(innerEnd), degrees(innerStart - innerEnd), false)
            } else {
                val outerStart = SkikoDraw.edgeAngle(startAngle, offset, outer)
                val outerEnd = SkikoDraw.edgeAngle(endAngle, -offset, outer)
                builder.moveTo(centerX, centerY)
                builder.lineTo(centerX + cos(outerStart) * outer, centerY + sin(outerStart) * outer)
                builder.arcTo(oval(centerX, centerY, outer), degrees(outerStart), degrees(outerEnd - outerStart), false)
            }
            builder.closePath()
            builder.detach().use { path ->
                withPaint(color) {
                    currentCanvas().drawPath(path, it)
                }
            }
        }
    }

    private fun oval(cx: Float, cy: Float, radius: Float) =
        Rect.makeXYWH(cx - radius, cy - radius, radius * 2f, radius * 2f)

    private fun degrees(radians: Float) = Math.toDegrees(radians.toDouble()).toFloat()

    fun text(text: String, x: Number, y: Number, size: Number, color: Color, font: SkikoFont = defaultFont) {
        if (text.isEmpty()) return
        withPaint(color) { fill ->
            val sizeF = size.toFloat()
            val baseline = y.toFloat() - skikoFont(font, sizeF).metrics.ascent
            forEachFontRun(text, font, sizeF, x.toFloat()) { run, runX ->
                currentCanvas().drawString(run.text, runX, baseline, run.font, fill)
            }
        }
    }

    fun textGradient(
        text: String,
        x: Number,
        y: Number,
        size: Number,
        width: Number,
        color1: Color,
        color2: Color,
        font: SkikoFont = defaultFont,
        direction: SkikoGradient = SkikoGradient.LEFT_RIGHT
    ) {
        if (text.isEmpty()) return

        withPaint(Color.WHITE) { fill ->
            val sizeF = size.toFloat()
            fill.shader = linearGradient(x.toFloat(), y.toFloat() - sizeF, width.toFloat(), sizeF, color1, color2, direction)
            val baseline = y.toFloat() - skikoFont(font, sizeF).metrics.ascent
            forEachFontRun(text, font, sizeF, x.toFloat()) { run, runX ->
                currentCanvas().drawString(run.text, runX, baseline, run.font, fill)
            }
        }
    }

    fun textShadow(text: String, x: Number, y: Number, size: Number, color: Color, font: SkikoFont = defaultFont) {
        val textX = round(x.toFloat())
        val textY = round(y.toFloat())
        text(text, textX + 0.5f, textY + 0.5f, size, Color(color.rgb.shadow, true), font)
        text(text, textX, textY, size, color, font)
    }

    fun textWidth(text: String, size: Number, font: SkikoFont = defaultFont): Float {
        if (text.isEmpty()) return 0f
        val sizeF = size.toFloat()
        var width = 0f
        for (run in buildFontRuns(text, font, sizeF)) width += run.width
        return width
    }

    fun textHeight(size: Number, font: SkikoFont = defaultFont): Float {
        val metrics = skikoFont(font, size.toFloat()).metrics
        return metrics.descent - metrics.ascent
    }

    fun drawWrappedString(
        text: String,
        x: Number,
        y: Number,
        w: Number,
        size: Number,
        color: Color,
        font: SkikoFont = defaultFont,
        lineHeight: Number = 1f
    ) {
        var cursorY = y.toFloat()
        val spacing = size.toFloat() * lineHeight.toFloat()
        wrap(text, w.toFloat(), size.toFloat(), font).forEach { line ->
            text(line, x, cursorY, size, color, font)
            cursorY += spacing
        }
    }

    fun createImage(resourcePath: String): SkikoImage {
        imageCache[resourcePath]?.let { return it.handle }
        val handle = SkikoImage(resourcePath)
        imageCache[resourcePath] = CachedImage(handle, loadImage(handle))
        return handle
    }

    fun image(image: SkikoImage, x: Number, y: Number, w: Number, h: Number, radius: Number, tint: Int? = null) {
        val rect = Rect.makeXYWH(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat())
        val canvas = currentCanvas()
        canvas.save()
        canvas.clipRRect(
            RRect.makeLTRB(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), radius.toFloat()),
            ClipMode.INTERSECT
        )
        if (tint != null) {
            withPaint(Color.WHITE) { p ->
                p.colorFilter = ColorFilter.makeBlend(tint, BlendMode.SRC_IN)
                canvas.drawImageRect(getImage(image), rect, p)
            }
        }
        else {
            canvas.drawImageRect(getImage(image), rect)
        }
        canvas.restore()
    }

    fun image(path: String, x: Number, y: Number, w: Number, h: Number, radius: Number, tint: Int? = null) {
        image(createImage(path), x, y, w, h, radius, tint)
    }

    private fun getImage(image: SkikoImage): Image {
        return imageCache[image.location]?.image ?: throw IllegalStateException("Image (${image.location}) doesn't exist")
    }

    private fun loadImage(image: SkikoImage): Image {
        if (!image.isSvg) return Image.makeFromEncoded(image.bytes)

        val data = Data.makeFromBytes(image.bytes)
        val dom = SVGDOM(data)
        val root = dom.root ?: throw IllegalStateException("Failed to read SVG root: ${image.location}")
        val intrinsic = root.getIntrinsicSize(SVGLengthContext(256f, 256f, 96f))
        val intrinsicW = max(1, intrinsic.x.toInt())
        val intrinsicH = max(1, intrinsic.y.toInt())

        val viewBox = root.viewBox
        val contentW = if (viewBox != null && viewBox.width > 0f) viewBox.width else intrinsicW.toFloat()
        val contentH = if (viewBox != null && viewBox.height > 0f) viewBox.height else intrinsicH.toFloat()
        val scale = minOf(SVG_RASTER_SCALE, SVG_MAX_RASTER / maxOf(contentW, contentH))
        val width = max(1, (contentW * scale).toInt())
        val height = max(1, (contentH * scale).toInt())

        val surface = Surface.makeRaster(ImageInfo(width, height, ColorType.N32, ColorAlphaType.PREMUL, ColorSpace.sRGB))
        val canvas = surface.canvas
        canvas.clear(0)
        canvas.save()
        canvas.scale(width / intrinsicW.toFloat(), height / intrinsicH.toFloat())
        dom.setContainerSize(width.toFloat(), height.toFloat())
        dom.render(canvas)
        canvas.restore()
        val snapshot = surface.makeImageSnapshot()
        surface.close()
        dom.close()
        data.close()
        return snapshot
    }

    private val fonts = HashMap<FontKey, Font>()

    fun skikoFont(font: SkikoFont, size: Float): Font {
        val typeface = typefaces.getOrPut(font) { resolveTypeface(font) }
        return fontForTypeface(typeface, size)
    }

    private fun fontForTypeface(typeface: Typeface, size: Float): Font {
        val key = FontKey(typeface, size)
        fonts[key]?.let { return it }
        val created = Font(typeface, size).apply { edging = FontEdging.SUBPIXEL_ANTI_ALIAS }
        if (fonts.size >= FONT_CACHE_LIMIT) fonts.clear()
        fonts[key] = created
        return created
    }

    private data class FontKey(val typeface: Typeface, val size: Float)

    private fun resolveTypeface(font: SkikoFont): Typeface {
        val manager = FontMgr.default
        return when {
            font.family != null -> {
                val set = manager.matchFamily(font.family)
                if (font.bold && set.count() > 0) {
                    manager.matchFamilyStyle(font.family, FontStyle.BOLD)
                        ?: set.getTypeface(0) ?: Typeface.makeEmpty()
                }
                else if (set.count() > 0) set.getTypeface(0) ?: Typeface.makeEmpty()
                else Typeface.makeEmpty()
            }
            font.location != null ->
                manager.makeFromData(Data.makeFromBytes(font.bytes)) ?: Typeface.makeEmpty()
            else -> {
                val files = externalFontFiles(font.bold)
                files.firstNotNullOfOrNull { file ->
                    manager.makeFromData(Data.makeFromBytes(Files.readAllBytes(file)))
                } ?: throw IllegalStateException(
                    "No loadable font files in ${AssetInstaller.fontsDir()} — " +
                        "PreLaunch should have installed them; restart the game"
                )
            }
        }
    }

    private fun externalFontFiles(bold: Boolean): List<Path> {
        val dir = AssetInstaller.fontsDir()
        if (!Files.isDirectory(dir)) return emptyList()
        val fonts = Files.list(dir).use { stream ->
            stream.filter { path ->
                val name = path.fileName.toString().lowercase()
                name.endsWith(".ttf") || name.endsWith(".otf")
            }.sorted().toList()
        }
        if (fonts.isEmpty()) return emptyList()
        val (boldFonts, regularFonts) = fonts.partition {
            it.fileName.toString().lowercase().contains("bold")
        }
        return if (bold) boldFonts + regularFonts else regularFonts + boldFonts
    }

    private data class FallbackKey(val codePoint: Int, val bold: Boolean)
    private data class RunsKey(val text: String, val font: SkikoFont, val size: Float)
    private val glyphSupport = HashMap<Long, Boolean>()
    private val runsCache = HashMap<RunsKey, List<FontRun>>()

    private const val RUNS_CACHE_LIMIT = 256

    private class FontRun(val text: String, val font: Font) {
        val width: Float = font.measureTextWidth(text)
    }

    private fun Typeface.supportsGlyph(codePoint: Int): Boolean {
        val key = (uniqueId.toLong() shl 32) or (codePoint.toLong() and 0xFFFFFFFFL)
        glyphSupport[key]?.let { return it }
        val supported = getUTF32Glyph(codePoint) != 0.toShort()
        if (glyphSupport.size >= 4096) glyphSupport.clear()
        glyphSupport[key] = supported
        return supported
    }

    private inline fun forEachFontRun(
        text: String,
        font: SkikoFont,
        size: Float,
        x: Float,
        action: (FontRun, Float) -> Unit,
    ) {
        var cursor = x
        for (run in buildFontRuns(text, font, size)) {
            action(run, cursor)
            cursor += run.width
        }
    }

    private fun buildFontRuns(text: String, font: SkikoFont, size: Float): List<FontRun> {
        if (text.isEmpty()) return emptyList()

        val cacheKey = RunsKey(text, font, size)
        runsCache[cacheKey]?.let { return it }

        val primary = skikoFont(font, size)
        val primaryTypeface = primary.typeface ?: Typeface.makeEmpty()
        val bold = font.bold

        var scan = 0
        while (scan < text.length) {
            val codePoint = text.codePointAt(scan)
            if (!primaryTypeface.supportsGlyph(codePoint)) break
            scan += Character.charCount(codePoint)
        }

        val result = if (scan >= text.length) {
            listOf(FontRun(text, primary))
        } else {
            val runs = ArrayList<FontRun>()
            val current = StringBuilder()
            var currentFont: Font? = null

            fun flush() {
                if (current.isEmpty()) return
                runs += FontRun(current.toString(), currentFont ?: primary)
                current.setLength(0)
            }

            var i = 0
            while (i < text.length) {
                val codePoint = text.codePointAt(i)
                val chars = Character.charCount(codePoint)
                val resolved = if (primaryTypeface.supportsGlyph(codePoint)) {
                    primary
                } else {
                    fallbackFont(codePoint, bold, size) ?: primary
                }
                if (resolved !== currentFont) {
                    flush()
                    currentFont = resolved
                }
                current.append(text, i, i + chars)
                i += chars
            }
            flush()
            runs
        }

        if (runsCache.size >= RUNS_CACHE_LIMIT) runsCache.clear()
        runsCache[cacheKey] = result
        return result
    }

    private val fallbackRegularTypeface: Typeface? by lazy { fallbackRegular.loadTypeface() }
    private val fallbackBoldTypeface: Typeface? by lazy { fallbackBold.loadTypeface() }

    private fun SkikoFont.loadTypeface(): Typeface? = runCatching {
        FontMgr.default.makeFromData(Data.makeFromBytes(bytes))
    }.getOrNull()

    private fun symbolFont(codePoint: Int, bold: Boolean, size: Float): Font? {
        if (bold) {
            val boldTypeface = fallbackBoldTypeface
            if (boldTypeface?.supportsGlyph(codePoint) == true) {
                return fontForTypeface(boldTypeface, size)
            }
        }
        val regularTypeface = fallbackRegularTypeface
        if (regularTypeface?.supportsGlyph(codePoint) == true) {
            return fontForTypeface(regularTypeface, size)
        }
        return null
    }

    private fun fallbackFont(codePoint: Int, bold: Boolean, size: Float): Font? {
        symbolFont(codePoint, bold, size)?.let { return it }

        val key = FallbackKey(codePoint, bold)
        val typeface = if (fallbackTypefaces.containsKey(key)) {
            fallbackTypefaces[key]
        } else {
            val style = if (bold) FontStyle.BOLD else FontStyle.NORMAL
            val resolved = runCatching {
                FontMgr.default.matchFamilyStyleCharacter(null, style, null, codePoint)
            }.getOrNull()
            fallbackTypefaces[key] = resolved
            resolved
        } ?: return null

        if (!typeface.supportsGlyph(codePoint)) return null
        return fontForTypeface(typeface, size)
    }

    private val scratchPaint = Paint()

    private inline fun withPaint(color: Color, mode: PaintMode = PaintMode.FILL, block: (Paint) -> Unit) {
        val paint = scratchPaint.reset()
            .setARGB(color.alpha, color.red, color.green, color.blue)
            .setAlphaf((color.alpha / 255f) * alphaFactor)
            .also {
                it.mode = mode
                it.isAntiAlias = true
                it.isDither = true
            }
        block(paint)
    }

    private fun linearGradient(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        color1: Color,
        color2: Color,
        direction: SkikoGradient
    ): Shader {
        return multiLinearGradient(x, y, w, h, listOf(color1, color2), null, direction)
    }

    private fun multiLinearGradient(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        colors: List<Color>,
        positions: FloatArray?,
        direction: SkikoGradient
    ): Shader {
        val (x0, y0, x1, y1) = when (direction) {
            SkikoGradient.LEFT_RIGHT -> floatArrayOf(x, y, x + w, y)
            SkikoGradient.TOP_BOTTOM -> floatArrayOf(x, y, x, y + h)
        }
        val gradient = Gradient(
            Gradient.Colors(colors.map { it.toColor4f() }.toTypedArray(), positions, FilterTileMode.CLAMP, null),
            Gradient.Interpolation()
        )
        return Shader.makeLinearGradient(x0, y0, x1, y1, gradient, null)
    }

    private fun Color.toColor4f(): Color4f {
        return Color4f(red / 255f, green / 255f, blue / 255f, alpha / 255f)
    }

    fun wrap(text: String, maxWidth: Float, size: Float, font: SkikoFont = defaultFont): List<String> {
        val lines = mutableListOf<String>()
        var line = StringBuilder()

        fun flush() {
            if (line.isNotEmpty()) {
                lines.add(line.toString())
                line = StringBuilder()
            }
        }

        fun width(s: String) = textWidth(s, size, font)

        fun appendWord(word: String, spaceBefore: Boolean) {
            if (spaceBefore && line.isNotEmpty()) {
                val candidate = "$line $word"
                if (width(candidate) <= maxWidth) {
                    line.append(' ').append(word)
                    return
                }
                flush()
            }
            for (ch in word) {
                if (line.isNotEmpty() && width(line.toString() + ch) > maxWidth) {
                    flush()
                }
                line.append(ch)
            }
        }

        val words = text.split(' ')
        words.forEachIndexed { index, word -> appendWord(word, index > 0) }
        flush()
        return lines
    }
    
    private fun Color.toSkikoColor(): Int {
        return ((alpha and 0xff) shl 24) or
                ((red and 0xff) shl 16) or
                ((green and 0xff) shl 8) or
                (blue and 0xff)
    }

    private fun Matrix3x2fc.toSkikoMatrix(): Matrix33 {
        return Matrix33(
            m00(), m10(), m20(),
            m01(), m11(), m21(),
            0f, 0f, 1f
        )
    }

    private data class CachedImage(val handle: SkikoImage, val image: Image)
}