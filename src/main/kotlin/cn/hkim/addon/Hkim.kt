package cn.hkim.addon

import cn.hkim.addon.commands.*
import cn.hkim.addon.compat.iris.IrisCompatibility
import cn.hkim.addon.config.ModuleConfig
import cn.hkim.addon.events.CustomEventDispatcher
import cn.hkim.addon.events.EventDispatcher
import cn.hkim.addon.features.ModuleManager
import cn.hkim.addon.features.impl.skyblock.ProtectItem
import cn.hkim.addon.gui.Background
import cn.hkim.addon.runtime.BridgeLoader
import cn.hkim.addon.runtime.SkikoRuntime
import cn.hkim.addon.utils.NoGui
import cn.hkim.addon.utils.ServerUtils
import cn.hkim.addon.utils.TickTasks
import cn.hkim.addon.utils.ravengard.ArmorDefence
import cn.hkim.addon.utils.ravengard.InstanceStateTracker
import cn.hkim.addon.utils.render.RenderBatchManager
import cn.hkim.addon.utils.skyblock.DungeonUtils
import cn.hkim.addon.utils.skyblock.FailSafeUtils
import cn.hkim.addon.utils.skyblock.LocationUtils
import cn.hkim.addon.utils.skyblock.inventory.equipment.EquipmentCache
import cn.hkim.addon.utils.skyblock.mining.MiningEventTracker
import cn.hkim.addon.utils.skyblock.mining.MiningStatsTracker
import cn.hkim.addon.utils.skyblock.mining.Pingless
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import meteordevelopment.orbit.EventBus
import meteordevelopment.orbit.IEventBus
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import kotlin.coroutines.CoroutineContext

object Hkim : ClientModInitializer {
    val logger: Logger = LogManager.getLogger(Hkim.javaClass)

    private val clientDispatcher = object : CoroutineDispatcher() {
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            mc.execute(block)
        }
    }

    val scope = CoroutineScope(SupervisorJob() + clientDispatcher)
    
    @JvmField
    val mc: Minecraft = Minecraft.getInstance()
    @JvmField
    val EVENT_BUS: IEventBus = EventBus()
    @Volatile
    var runtime: SkikoRuntime? = null
        private set

    val VERSION: String = FabricLoader.getInstance().getModContainer("hkim").get().metadata.version.friendlyString

    override fun onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            arrayOf(autoSellCommand, highlightCommand, hkimCommand, hwpCommand, ldCommand, wdCommand).forEach { commodore -> commodore.register(dispatcher) }
        }

        EventDispatcher.postEvents()
        RenderBatchManager.init()
        EventDispatcher.registerListeners(ArmorDefence, CustomEventDispatcher, DungeonUtils, EquipmentCache, FailSafeUtils, InstanceStateTracker, MiningEventTracker, MiningStatsTracker, IrisCompatibility, LocationUtils, NoGui, Pingless, ServerUtils, TickTasks)
        ModuleManager.initModules()
        ModuleConfig.loadConfig()
        Background.getDefaultBackground()
        ProtectItem.loadUUID()

        runtime = BridgeLoader.load()
        if (runtime != null) {
            runtime!!.initPipRenderer()
            logger.info("Skiko runtime loaded via bridge classloader.")
        } else {
            logger.error("Skiko runtime unavailable!")
        }
    }
}