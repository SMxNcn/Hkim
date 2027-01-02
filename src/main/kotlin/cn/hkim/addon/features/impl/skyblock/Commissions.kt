package cn.hkim.addon.features.impl.skyblock

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.config.settings.BooleanSetting
import cn.hkim.addon.config.settings.ColorSetting
import cn.hkim.addon.config.settings.NumberSetting
import cn.hkim.addon.events.impl.GuiEvent
import cn.hkim.addon.events.impl.PacketReceiveEvent
import cn.hkim.addon.events.impl.TickEvent
import cn.hkim.addon.events.impl.WorldEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.gui.screen.HudEditScreen
import cn.hkim.addon.hud.HudAlignment
import cn.hkim.addon.hud.HudElement
import cn.hkim.addon.runtime.BackdropBlur
import cn.hkim.addon.utils.ColorUtils
import cn.hkim.addon.utils.notification.ICON_ENABLED
import cn.hkim.addon.utils.notification.NOTIFICATION_SUCCESS_COLOR
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawBackdropBlur
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawRoundedRect
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawRoundedRectWithBorder
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawSkikoArc
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawSkikoCenteredText
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawSkikoImage
import cn.hkim.addon.utils.render.skiko.SkikoDraw.drawSkikoText
import cn.hkim.addon.utils.render.skiko.SkikoDraw.skikoBatch
import cn.hkim.addon.utils.render.skiko.SkikoDraw.skikoCacheToken
import cn.hkim.addon.utils.render.skiko.SkikoDraw.skikoTextHeight
import cn.hkim.addon.utils.render.skiko.SkikoDraw.skikoTextWidth
import cn.hkim.addon.utils.skyblock.mining.CommissionUtils
import cn.hkim.addon.utils.skyblock.mining.CommissionUtils.Commission
import meteordevelopment.orbit.EventHandler
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket
import kotlin.math.PI
import kotlin.math.roundToInt

@ModuleInfo("commissions", Category.SKYBLOCK)
object Commissions : Module("Commissions", "Mining commissions features.") {
    private val highlightClaim by BooleanSetting("Highlight Claim", "Highlight claimable commission rewards in the Commissions menu.", true)
    private val disableNuker by BooleanSetting("Disable Nuker", "Disable Nuker when a commission completes.", false)

    private val hudEnabled by BooleanSetting("HUD", "Show the commissions HUD.", true)
    private val backgroundColor by ColorSetting("Background Color", "HUD background color. Alpha 0 = no color.", 0xC00D0D14.toInt()).depends { hudEnabled }
    private val borderEnabled by BooleanSetting("Border", "Draw a border around the background.", true).depends { hudEnabled }
    private val borderColor by ColorSetting("Border Color", "HUD border color.", 0x6655FFFF).depends { hudEnabled && borderEnabled }
    private val borderWidth by NumberSetting("Border Width", "HUD border width.", 1f, 0.5f, 2f, 0.1f).depends { hudEnabled && borderEnabled }
    private val cornerRadius by NumberSetting("Corner Radius", "HUD background corner radius.", 6f, 0f, 16f, 1f).depends { hudEnabled }
    private val backgroundBlur by BooleanSetting("Background Blur", "Apply blur behind the HUD background.", false).depends { hudEnabled }
    private val blurRadius by NumberSetting("Blur Radius", "Blur strength.", 10f, 0f, 20f, 1f).depends { hudEnabled && backgroundBlur }
    private val hud by HudElement(
        name = "Commissions",
        desc = "Shows your current mining commissions.",
        x = 10f, y = 10f,
        alignment = HudAlignment.TOP_LEFT,
    ) { graphics ->
        renderHud(graphics)
    }.depends { hudEnabled }

    private const val TITLE = "Commissions"
    private const val TITLE_SIZE = 8.5f
    private const val PAD_X = 6f
    private const val PAD_TOP = 5f
    private const val ROW_GAP = 4f
    private const val RING_DIAMETER = 18f
    private const val RING_THICKNESS = 2.2f
    private const val RING_NAME_GAP = 6f
    private const val RING_TEXT_SIZE = 6.5f
    private const val CHECK_ICON_SIZE = 12f
    private const val NAME_SIZE = 8f

    private val COMPLETE_COLOR = NOTIFICATION_SUCCESS_COLOR
    private val FULL_CIRCLE = (PI * 2.0).toFloat()

    @Volatile
    private var dirty = true

    @Volatile
    private var commissions: List<Commission> = emptyList()

    private var lastDoneNames: Set<String>? = null

    @EventHandler
    private fun onPacket(event: PacketReceiveEvent) {
        if (!enabled) return
        if (event.packet is ClientboundPlayerInfoUpdatePacket || event.packet is ClientboundSetPlayerTeamPacket) {
            dirty = true
        }
    }

    @EventHandler
    private fun onWorldLoad(event: WorldEvent.Load) {
        if (!enabled) return
        dirty = true
        lastDoneNames = null
    }

    @EventHandler
    private fun onWorldUnload(event: WorldEvent.Unload) {
        if (!enabled) return
        commissions = emptyList()
        dirty = true
        lastDoneNames = null
    }

    @EventHandler
    private fun onTick(event: TickEvent.Start) {
        if (!enabled || !dirty) return
        dirty = false
        refreshCommissions()
    }

    @EventHandler
    private fun onDrawSlot(event: GuiEvent.DrawSlot) {
        if (!enabled || !highlightClaim) return
        val screen = event.screen as? AbstractContainerScreen<*> ?: return
        if (!CommissionUtils.isCommissionsScreen(screen)) return
        val slot = event.slot
        if (!CommissionUtils.isClaimable(slot.item)) return
        event.graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xFF00FF00.toInt())
    }

    override fun onEnable() {
        dirty = true
        lastDoneNames = null
    }

    override fun onDisable() {
        commissions = emptyList()
        lastDoneNames = null
    }

    private fun refreshCommissions() {
        val list = CommissionUtils.readCommissions()
        if (list == null) {
            commissions = emptyList()
            return
        }
        commissions = list

        val doneNames = list.filter { it.done }.map { it.name }.toSet()
        val previous = lastDoneNames
        lastDoneNames = doneNames
        if (previous == null || doneNames.none { it !in previous }) return

        if (disableNuker) Nuker.disable()
    }

    private fun renderHud(graphics: GuiGraphicsExtractor): Pair<Float, Float> {
        val list = if (mc.gui.screen() is HudEditScreen) {
            commissions.ifEmpty {
                listOf(
                    Commission("Mithril Miner", 42f, false),
                    Commission("Titanium Miner", 100f, true),
                    Commission("Gemstone Collector", 67f, false),
                )
            }
        } else {
            commissions
        }
        if (list.isEmpty()) return 0f to 0f

        val width = maxOf(
            skikoTextWidth(TITLE, TITLE_SIZE, bold = true),
            list.maxOf { RING_DIAMETER + RING_NAME_GAP + skikoTextWidth(it.name, NAME_SIZE) },
        ) + PAD_X * 2f
        val rowsTop = PAD_TOP + skikoTextHeight(TITLE_SIZE, bold = true) + 4f
        val height = rowsTop + list.size * RING_DIAMETER + (list.size - 1) * ROW_GAP + 6f
        val radius = cornerRadius.coerceIn(0f, minOf(width, height) / 2f)

        if (backgroundBlur && blurRadius > 0f) {
            val scale = hud.hudScale
            graphics.drawBackdropBlur(
                0f, 0f, width, height,
                BackdropBlur(
                    radius = blurRadius * scale,
                    cornerRadius = radius * scale,
                ),
            )
        }

        graphics.skikoBatch(
            0f, 0f, width, height,
            cacheKey = hud,
            cacheToken = skikoCacheToken(list, width, height, backgroundColor, borderEnabled, borderColor, borderWidth, cornerRadius),
        ) {
            if (borderEnabled) {
                graphics.drawRoundedRectWithBorder(0f, 0f, width, height, backgroundColor, borderColor, borderWidth, radius)
            } else {
                graphics.drawRoundedRect(0f, 0f, width, height, backgroundColor, radius)
            }
            graphics.drawSkikoText(TITLE, PAD_X, PAD_TOP, TITLE_SIZE, 0xFF55FFFF.toInt(), bold = true)

            for ((index, commission) in list.withIndex()) {
                drawCommission(graphics, commission, PAD_X, rowsTop + index * (RING_DIAMETER + ROW_GAP))
            }
        }
        return width to height
    }

    private fun drawCommission(graphics: GuiGraphicsExtractor, commission: Commission, ringX: Float, rowTop: Float) {
        val cx = ringX + RING_DIAMETER / 2f
        val cy = rowTop + RING_DIAMETER / 2f
        val radius = (RING_DIAMETER - RING_THICKNESS) / 2f

        graphics.drawSkikoArc(cx, cy, radius, 0f, FULL_CIRCLE, RING_THICKNESS, 0x33FFFFFF)

        if (commission.done) {
            graphics.drawSkikoArc(cx, cy, radius, 0f, FULL_CIRCLE, RING_THICKNESS, COMPLETE_COLOR)
            graphics.drawSkikoImage(
                ICON_ENABLED,
                cx - CHECK_ICON_SIZE / 2f, cy - CHECK_ICON_SIZE / 2f,
                CHECK_ICON_SIZE, CHECK_ICON_SIZE,
                0f, tintColor = COMPLETE_COLOR,
            )
        } else {
            val fraction = (commission.progress / 100f).coerceIn(0f, 1f)
            if (fraction > 0f) {
                graphics.drawSkikoArc(cx, cy, radius, (-PI / 2).toFloat(), FULL_CIRCLE * fraction, RING_THICKNESS, progressColor(fraction))
            }
            drawRingPercent(graphics, cx, cy, commission.progress)
        }

        graphics.drawSkikoText(
            commission.name,
            ringX + RING_DIAMETER + RING_NAME_GAP,
            rowTop + (RING_DIAMETER - skikoTextHeight(NAME_SIZE)) / 2f,
            NAME_SIZE,
            0xFFE8EAED.toInt(),
        )
    }

    private fun drawRingPercent(graphics: GuiGraphicsExtractor, cx: Float, cy: Float, progress: Float) {
        val digits = progress.roundToInt().coerceIn(0, 99).toString()
        val digitCell = ('0'..'9').maxOf { skikoTextWidth(it.toString(), RING_TEXT_SIZE) }
        var x = cx - digits.length * digitCell / 2f

        for (ch in digits) {
            graphics.drawSkikoCenteredText(
                ch.toString(),
                x + digitCell / 2f,
                cy - skikoTextHeight(RING_TEXT_SIZE) / 2f,
                RING_TEXT_SIZE,
                0xFFFFFFFF.toInt(),
            )
            x += digitCell
        }
    }

    private fun progressColor(fraction: Float): Int =
        ColorUtils.hsvToRgb(fraction.coerceIn(0f, 1f) / 3f, 0.67f, 1f)
}
