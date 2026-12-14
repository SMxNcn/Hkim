package cn.hkim.addon.features.impl.skyblock

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.config.settings.BooleanSetting
import cn.hkim.addon.config.settings.ColorSetting
import cn.hkim.addon.config.settings.DropdownSetting
import cn.hkim.addon.config.settings.NumberSetting
import cn.hkim.addon.events.impl.PacketReceiveEvent
import cn.hkim.addon.events.impl.RenderEvent
import cn.hkim.addon.events.impl.TickEvent
import cn.hkim.addon.events.impl.WorldEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.utils.modMessage
import cn.hkim.addon.utils.render.drawText
import cn.hkim.addon.utils.render.drawTracer
import cn.hkim.addon.utils.render.drawWireFrameBox
import cn.hkim.addon.utils.renderBoundingBox
import cn.hkim.addon.utils.renderPos
import cn.hkim.addon.utils.schedule
import cn.hkim.addon.utils.skyblock.LocationUtils
import cn.hkim.addon.utils.skyblock.slayer.SlayerState
import cn.hkim.addon.utils.skyblock.slayer.SlayerType
import cn.hkim.addon.utils.skyblock.slayer.SlayerUtils
import cn.hkim.addon.utils.skyblock.slayer.blaze.BlazeSlayer
import cn.hkim.addon.utils.skyblock.slayer.wolf.WolfSlayer
import meteordevelopment.orbit.EventHandler
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket
import java.awt.Color

@ModuleInfo("slayer", Category.SKYBLOCK)
object Slayer : Module("Slayer", "Slayer features.") {
    private val sendKillTime by BooleanSetting("Send Kill Time", "Show your slayer boss kill time.", true)
    private val blaze by DropdownSetting("Blaze")
    private val hellionShield by BooleanSetting("Show Hellion Shield", "Show the current Hellion Shield type above the Blaze Slayer boss.", true).depends { blaze }
    private val hideParticles by BooleanSetting("Hide Particles", "Hide particles around the Blaze Slayer boss.", true).depends { blaze }
    private val particleRadius by NumberSetting("Hide Radius", "Radius which particles get hidden.", 10f, 2f, 10f, 1f).depends { blaze && hideParticles }
    private val wolf by DropdownSetting("Wolf")
    private val wolfTracer by BooleanSetting("Tracer", "Draw a tracer to the possessed Alpha Chief.", true).depends { wolf }
    private val wolfBox by BooleanSetting("Box", "Draw boxes around the possessed Alpha Chief and the Packmaster.", true).depends { wolf }
    private val wolfTracerColor by ColorSetting("Color", "Tracer and box color.", 0xFFADD8E6.toInt()).depends { wolf && (wolfTracer || wolfBox) }

    @EventHandler
    private fun onServerTick(event: TickEvent.Server) {
        if (!enabled || !LocationUtils.inSkyBlock) return
        SlayerUtils.onServerTick()
    }

    @EventHandler
    private fun onTick(event: TickEvent.End) {
        if (!enabled || !LocationUtils.inSkyBlock) {
            BlazeSlayer.reset()
            WolfSlayer.reset()
            SlayerUtils.resetState()
            return
        }

        SlayerUtils.updateState()?.let { killTime ->
            if (sendKillTime) {
                schedule(1) {
                    modMessage("Slayer took §6${"%.2f".format(killTime)}s§7 to kill!")
                }
            }
        }

        BlazeSlayer.showShield = hellionShield
        BlazeSlayer.hideParticles = hideParticles

        val activeType = SlayerUtils.currentType().takeIf { SlayerUtils.state.isActive }
        if (activeType == SlayerType.INFERNO) BlazeSlayer.onTick() else BlazeSlayer.reset()
        if (activeType == SlayerType.SVEN) WolfSlayer.onTick() else WolfSlayer.reset()
    }

    @EventHandler
    private fun onRender(event: RenderEvent.Extract) {
        if (!enabled || !LocationUtils.inSkyBlock) return

        if (hellionShield) {
            for ((entity, type, hits) in BlazeSlayer.shieldBosses) {
                if (!entity.isAlive) continue

                val text = Component.literal("${type.name} $hits").withColor(type.color.rgb).withStyle(ChatFormatting.BOLD)
                val pos = entity.renderPos.add(0.0, entity.bbHeight / 2.0 + 0.1, 0.0)
                event.drawText(text, pos, 1.5f, true, 0xFF000000.toInt() or type.color.rgb)
            }
        }

        if (wolfTracer && SlayerUtils.state == SlayerState.IN_COMBAT && SlayerUtils.currentType() == SlayerType.SVEN) {
            val player = mc.player
            WolfSlayer.boss
                ?.takeIf { it.isAlive && player != null && it.distanceToSqr(player) <= 100.0 }
                ?.let { boss ->
                    val target = boss.renderPos.add(0.0, boss.bbHeight / 2.0, 0.0)
                    event.drawTracer(target, Color(wolfTracerColor, true))
                }
        }

        if (wolfBox && SlayerUtils.state == SlayerState.IN_COMBAT && SlayerUtils.currentType() == SlayerType.SVEN) {
            WolfSlayer.boss?.takeIf { it.isAlive }?.let {
                event.drawWireFrameBox(it.renderBoundingBox, Color(wolfTracerColor, true))
            }
        }
    }

    @EventHandler
    private fun onPacketReceive(event: PacketReceiveEvent) {
        if (!enabled || !hideParticles) return

        val packet = event.packet as? ClientboundLevelParticlesPacket ?: return
        if (BlazeSlayer.shouldHideParticles(packet.x, packet.y, packet.z, particleRadius)) {
            event.cancel()
        }
    }

    @EventHandler
    private fun onWorldLoad(event: WorldEvent.Load) {
        BlazeSlayer.reset()
        WolfSlayer.reset()
        SlayerUtils.resetState()
    }

    override fun onDisable() {
        BlazeSlayer.reset()
        WolfSlayer.reset()
        SlayerUtils.resetState()
    }
}