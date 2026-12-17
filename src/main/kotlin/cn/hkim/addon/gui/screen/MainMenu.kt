package cn.hkim.addon.gui.screen

//? if 26.4 {
/*import cn.hkim.addon.utils.mcGuiMouseX
import cn.hkim.addon.utils.mcGuiMouseY
*///? }
import cn.hkim.addon.Hkim
import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.compat.RenderCompat
import cn.hkim.addon.config.ModuleConfig
import cn.hkim.addon.features.impl.misc.MainMenuModule
import cn.hkim.addon.gui.Background
import cn.hkim.addon.gui.ClientButton
import cn.hkim.addon.utils.buildGradientComponent
import cn.hkim.addon.utils.mcVersion
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawRoundedRectWithBorder
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawSkikoText
import cn.hkim.addon.utils.render.skiko.SkikoDraw.skikoTextWidth
import cn.hkim.addon.utils.withColor
import com.terraformersmc.modmenu.gui.ModsScreen
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen
import net.minecraft.client.gui.screens.options.OptionsScreen
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import java.awt.Color

class MainMenu : Screen(Component.literal("Main Menu")) {
    private val logoTex = Identifier.fromNamespaceAndPath("hkim", "icon.png")

    private var currentParallaxX = 0f
    private var currentParallaxY = 0f
    private var targetParallaxX = 0f
    private var targetParallaxY = 0f

    override fun init() {
        initButtons()
        super.init()
    }

    private fun updateParallax(mouseX: Double, mouseY: Double) {
        val centerX = this.width / 2.0
        val centerY = this.height / 2.0
        val parallaxStrength = 0.06f

        val normX = (mouseX - centerX) / this.width
        val normY = (mouseY - centerY) / this.height

        targetParallaxX = (normX * this.width * parallaxStrength).toFloat()
        targetParallaxY = (normY * this.height * parallaxStrength).toFloat()
    }

    //? if 26.3 {
    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        renderFrame(graphics, mouseX, mouseY, partialTick)
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
    }
    //? } else {
    /*override fun extractRenderState(graphics: GuiGraphicsExtractor) {
        renderFrame(graphics, mcGuiMouseX.toInt(), mcGuiMouseY.toInt(), 1f)
        super.extractRenderState(graphics)
    }
    *///? }

    private fun renderFrame(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        val s1 = " · Minecraft $mcVersion"
        val s2 = "Hkim v${Hkim.VERSION}"
        val s3 = "Cheaters get banned!"

        val startColor = Color(142, 221, 255).rgb
        val endColor = Color(180, 180, 180).rgb
        val fontSize = 9f

        Background.update()
        this.updateParallax(mouseX.toDouble(), mouseY.toDouble())
        //? if 26.3 {
        this.extractBackground(graphics, mouseX, mouseY, partialTick)
        //? } else {
        //this.extractBackground(graphics)
        //? }
        graphics.drawSkikoText(s1, skikoTextWidth(s2, fontSize) + 4, (height - 14).toFloat(), fontSize, 0xFFFFFFFF.toInt())
        graphics.drawSkikoText(buildGradientComponent(s2, startColor, endColor, 3), 4f, (height - 14).toFloat(), fontSize, 0xFFFFFFFF.toInt())
        graphics.drawSkikoText(s3, (width - skikoTextWidth(s3, fontSize) - 4), (height - 14).toFloat(), fontSize, 0xFFFFFFFF.toInt())
    }

    private fun initButtons() {
        val centerX = width / 2
        val centerY = height / 2
        val btnW = 180
        val btnH = 18

        addRenderableWidget(ClientButton(centerX - 90, centerY + 1, btnW, btnH, Component.translatable("menu.singleplayer")) {
            mc.gui.setScreen(SelectWorldScreen(this))
        })

        addRenderableWidget(ClientButton(centerX - 90, centerY + 23, btnW, btnH, Component.translatable("menu.multiplayer")) {
            mc.gui.setScreen(JoinMultiplayerScreen(this))
        })

        addRenderableWidget(ClientButton(centerX - 90, centerY + 45, btnW, btnH, Component.translatable("modmenu.title")) {
            mc.gui.setScreen(ModsScreen(this))
        })

        addRenderableWidget(ClientButton(centerX - 90, centerY + 67, 88, btnH, Component.translatable("menu.options")) {
            mc.gui.setScreen(OptionsScreen(this, mc.options))
        })

        addRenderableWidget(ClientButton(centerX + 2, centerY + 67, 88, btnH, Component.translatable("menu.quit")) {
            mc.stop()
        })

        addRenderableWidget(ClientButton(width - 55, 5, 50, btnH, "Vanilla".withColor(0xFF4CAF50.toInt())) {
            MainMenuModule.enabled = false
            ModuleConfig.saveConfig()
            mc.gui.setScreen(TitleScreen())
        })
    }

    //? if 26.3 {
    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        renderBackground(graphics)
    }
    //? } else {
    /*override fun extractBackground(graphics: GuiGraphicsExtractor) {
        renderBackground(graphics)
    }
    *///? }

    private fun renderBackground(graphics: GuiGraphicsExtractor) {
        currentParallaxX += (targetParallaxX - currentParallaxX) * 0.15f
        currentParallaxY += (targetParallaxY - currentParallaxY) * 0.15f
        val centerX = this.width / 2
        val centerY = this.height / 2

        Background.renderBackground(this, graphics, currentParallaxX, currentParallaxY)

        val rectW = 380f
        val rectH = 400f
        graphics.drawRoundedRectWithBorder(
            centerX - rectW / 4f, centerY - rectH / 4f,
            rectW / 2f, rectW / 2f,
            0x0f8C8C8C, 0x4D969696, 1f, 8f
        )

        val logoSize = 64
        graphics.blit(
            RenderCompat.GUI_TEXTURED,
            logoTex,
            centerX - logoSize / 2, centerY - 76,
            0F, 0F,
            logoSize, logoSize,
            logoSize, logoSize
        )
    }

    override fun shouldCloseOnEsc(): Boolean = false
}