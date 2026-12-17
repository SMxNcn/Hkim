package cn.hkim.addon.events

import cn.hkim.addon.Hkim
import cn.hkim.addon.events.impl.RenderEvent
import cn.hkim.addon.events.impl.WorldEvent
import cn.hkim.addon.features.ModuleManager.initOrbit
import cn.hkim.addon.utils.render.RenderBatchManager
import cn.hkim.addon.utils.skyblock.farming.Plot
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.fabricmc.fabric.api.event.player.UseItemCallback
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundEvent
import net.minecraft.world.InteractionResult

class EventDispatcher {
    companion object {
        fun postEvents() {
            UseItemCallback.EVENT.register { _, _, hand ->
                Hkim.EVENT_BUS.post(WorldEvent.ItemUse(hand))
                InteractionResult.PASS
            }
            UseBlockCallback.EVENT.register { _, _, hand, _ ->
                Hkim.EVENT_BUS.post(WorldEvent.BlockUse(hand))
                InteractionResult.PASS
            }

            ClientPlayConnectionEvents.JOIN.register { _, _, _ ->
                Hkim.EVENT_BUS.post(WorldEvent.Load())
                Plot.load()
            }

            ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
                Hkim.EVENT_BUS.post(WorldEvent.Unload())
            }

            LevelExtractionEvents.END_EXTRACTION.register { handler ->
                Hkim.EVENT_BUS.post(RenderEvent.Extract(handler, RenderBatchManager.renderConsumer))
            }

            //? if 26.3 {
            LevelRenderEvents.END_MAIN.register { handler ->
                Hkim.EVENT_BUS.post(RenderEvent.Last(handler))
            }

            LevelRenderEvents.END_MAIN.register { handler -> RenderBatchManager.renderBatch(handler) }
            //? } else {
            
            /*LevelRenderEvents.AFTER_RENDER_PASS.register { handler ->
                Hkim.EVENT_BUS.post(RenderEvent.Last(handler))
            }

            LevelRenderEvents.AFTER_RENDER_PASS.register { handler -> RenderBatchManager.renderBatch(handler) }
            *///? }

            Registry.register(BuiltInRegistries.SOUND_EVENT, Identifier.fromNamespaceAndPath("hkim", "enable"),
                SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("hkim", "enable")))
            Registry.register(BuiltInRegistries.SOUND_EVENT, Identifier.fromNamespaceAndPath("hkim", "disable"),
                SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("hkim", "disable")))
            Registry.register(BuiltInRegistries.SOUND_EVENT, Identifier.fromNamespaceAndPath("hkim", "zxf2"),
                SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("hkim", "zxf2")))
        }

        fun registerListeners(vararg listeners: Any) {
            initOrbit()
            listeners.forEach { Hkim.EVENT_BUS.subscribe(it) }
        }
    }
}