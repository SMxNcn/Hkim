package cn.hkim.addon.gui

import cn.hkim.addon.Hkim
import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.compat.RenderCompat
import cn.hkim.addon.features.impl.MainMenuModule
import cn.hkim.addon.utils.render.CustomRenderPipelines
import com.mojang.blaze3d.platform.NativeImage
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
//? if 26.3 {
import net.minecraft.client.renderer.texture.DynamicTexture
//? } else {
/*import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.renderer.pipeline.RenderPipelines
import net.minecraft.client.renderer.texture.Base64TextureProvider2d
*///? }
import net.minecraft.resources.Identifier
import java.awt.image.BufferedImage
import java.net.URI
import java.nio.file.Path
import javax.imageio.ImageIO

object Background {
    private const val FADE_DURATION = 1000L
    private const val BG_URL = "https://gitee.com/mixturedg/hkim-repo/raw/master/bg/bg0.png"

    private val cacheDir: Path by lazy {
        FabricLoader.getInstance().configDir.resolve("hkim/backgrounds").also { it.toFile().mkdirs() }
    }

    private val backgrounds = mutableListOf<Identifier>()

    private var currentIndex = 0
    private var nextIndex = 0
    private var fadeStartTime = 0L
    private var isFading = false
    private var currentAlpha = 1f
    private var nextAlpha = 0f
    private var lastSwitchTime = 0L
    private var initialized = false

    fun getDefaultBackground() {
        val file = cacheDir.resolve("bg0.png").toFile()
        if (file.exists()) return

        Thread {
            runCatching {
                val image = ImageIO.read(URI.create(BG_URL).toURL())
                ImageIO.write(image, "png", file)
                Hkim.logger.info("Default background downloaded.")
            }.onFailure {
                Hkim.logger.error("Failed to download bg0: ${it.message}")
            }
        }.apply {
            name = "Hkim-Download"
            isDaemon = true
            start()
        }
    }

    @JvmStatic
    fun loadBackgrounds() {
        if (initialized) return

        val texManager = mc.textureManager

        cacheDir.toFile().listFiles { it.name.lowercase().endsWith(".png") }?.forEach { file ->
            runCatching {
                ImageIO.read(file)?.let { image ->
                    //? if 26.3 {
                    val native = convertToNativeImage(image)
                    val texture = DynamicTexture({ "${file.name}" }, native)
                    val location = Identifier.fromNamespaceAndPath("hkim", "bg_${file.nameWithoutExtension}")
                    texManager.register(location, texture)
                    //? } else {
                    /*val bytes = java.io.ByteArrayOutputStream().use { out ->
                        ImageIO.write(image, "png", out)
                        out.toByteArray()
                    }
                    val base64 = java.util.Base64.getEncoder().encodeToString(bytes)
                    val location = Identifier.fromNamespaceAndPath("hkim", "bg_${file.nameWithoutExtension}")
                    texManager.registerProvider(location, Base64TextureProvider2d(base64))
                    *///? }
                    backgrounds.add(location)
                    initialized = true
                }
            }.onFailure { Hkim.logger.error("Failed: ${file.name} - ${it.message}") }
        }

        Hkim.logger.info("Loaded ${backgrounds.size} backgrounds")
    }

    private fun ensureInitialized() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            loadBackgrounds()
        }
    }

    fun renderBackground(screen: Screen, graphics: GuiGraphicsExtractor, offsetX: Float, offsetY: Float) {
        if (MainMenuModule.backgroundMode == 1) {
            renderShaderBackground(screen, graphics, 0f, 0f)
            return
        }
        if (MainMenuModule.backgroundMode == 2) {
            renderVanillaPanorama(graphics, screen)
            return
        }

        val currentBg = backgrounds.getOrNull(currentIndex)
        if (currentBg != null && currentAlpha > 0) {
            renderBackgroundWithAlpha(screen, graphics, currentBg, offsetX, offsetY, currentAlpha)
        }

        if (isFading && nextAlpha > 0) {
            val nextBg = backgrounds.getOrNull(nextIndex)
            if (nextBg != null) {
                renderBackgroundWithAlpha(screen, graphics, nextBg, offsetX, offsetY, nextAlpha)
            }
        }
    }

    fun convertToNativeImage(bufferedImage: BufferedImage): NativeImage {
        val width = bufferedImage.width
        val height = bufferedImage.height
        val nativeImage = NativeImage(NativeImage.Format.RGBA, width, height, false)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val argb = bufferedImage.getRGB(x, y)
                nativeImage.setPixel(x, y, argb)
            }
        }
        return nativeImage
    }

    fun renderVanillaPanorama(graphics: GuiGraphicsExtractor, screen: Screen) {
        val guiRenderState = mc.gameRenderer.gameRenderState().guiRenderState
        if (guiRenderState.panoramaRenderState != null) return

        mc.gameRenderer.panorama().extractRenderState(graphics, screen.width, screen.height)

        if (mc.options.menuBackgroundBlurriness >= 1) {
            graphics.blurBeforeThisStratum()
        }

        graphics.blit(RenderCompat.GUI_TEXTURED, Screen.MENU_BACKGROUND, 0, 0, 0f, 0f, screen.width, screen.height, 32, 32)
    }

    fun renderBackgroundWithAlpha(screen: Screen, graphics: GuiGraphicsExtractor, texture: Identifier, offsetX: Float, offsetY: Float, alpha: Float) {
        ensureInitialized()
        if (alpha <= 0f) return

        val extraSize = 30
        val drawWidth = screen.width + extraSize * 2
        val drawHeight = screen.height + extraSize * 2

        val intOffX = offsetX.toInt()
        val intOffY = offsetY.toInt()
        val fracOffX = offsetX - intOffX
        val fracOffY = offsetY - intOffY

        val startX = -extraSize + intOffX
        val startY = -extraSize + intOffY

        val alphaInt = (alpha * 255).toInt()
        val color = (alphaInt shl 24) or 0x00FFFFFF

        graphics.pose().pushMatrix()
        graphics.pose().translate(fracOffX, fracOffY)
        graphics.blit(
            RenderCompat.GUI_TEXTURED,
            texture,
            startX, startY,
            0f, 0f,
            drawWidth, drawHeight,
            drawWidth, drawHeight,
            color
        )
        graphics.pose().popMatrix()
    }

    fun renderShaderBackground(screen: Screen, graphics: GuiGraphicsExtractor, offsetX: Float, offsetY: Float) {
        val mouse = mc.mouseHandler
        BackgroundShader.update(mc.window.width, mc.window.height, mouse.getScaledXPos(mc.window), mouse.getScaledYPos(mc.window))

        val extraSize = 30
        val intOffX = offsetX.toInt()
        val intOffY = offsetY.toInt()
        val fracOffX = offsetX - intOffX
        val fracOffY = offsetY - intOffY

        val alphaInt = (currentAlpha * 255).toInt().coerceIn(0, 255)
        val color = (alphaInt shl 24) or 0x00FFFFFF

        graphics.pose().pushMatrix()
        graphics.pose().translate(fracOffX, fracOffY)
        graphics.fill(
            //? if 26.3 {
            CustomRenderPipelines.BACKGROUND,
            //? } else {
            //GuiPipeline.of { CustomRenderPipelines.BACKGROUND },
            //? }
            intOffX - extraSize,
            intOffY - extraSize,
            intOffX - extraSize + screen.width + extraSize * 2,
            intOffY - extraSize + screen.height + extraSize * 2,
            color
        )
        graphics.pose().popMatrix()
    }

    fun update() {
        if (MainMenuModule.backgroundMode != 0) {
            isFading = false
            currentAlpha = 1f
            nextAlpha = 0f
            return
        }

        ensureInitialized()
        if (!isFading && backgrounds.size > 1) {
            val now = System.currentTimeMillis()
            if (now - lastSwitchTime >= MainMenuModule.switchInterval.toLong() * 1000L) {
                nextIndex = (currentIndex + 1) % backgrounds.size
                fadeStartTime = now
                isFading = true
                lastSwitchTime = now
            }
        }

        if (isFading) {
            val elapsed = System.currentTimeMillis() - fadeStartTime
            if (elapsed >= FADE_DURATION) {
                isFading = false
                currentIndex = nextIndex
                currentAlpha = 1f
                nextAlpha = 0f
            } else {
                val progress = elapsed.toFloat() / FADE_DURATION
                currentAlpha = 1f - progress
                nextAlpha = progress
            }
        }
    }
}