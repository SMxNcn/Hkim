package cn.hkim.addon.features

import cn.hkim.addon.Hkim
import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.features.impl.misc.*
import cn.hkim.addon.features.impl.skyblock.CommissionsHUD
import cn.hkim.addon.features.impl.skyblock.ProtectItem
import cn.hkim.addon.features.impl.skyblock.RngMeter
import cn.hkim.addon.features.impl.skyblock.Slayer
import cn.hkim.addon.gui.screen.HudEditScreen
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
import net.minecraft.resources.Identifier
import java.lang.invoke.MethodHandles

object ModuleManager {
    private val modules = mutableListOf<Module>()
    private var isInitialized = false
    private var hudHookRegistered = false
    private val hideModules = listOf(ClickGUI, CommissionsHUD, DynamicIsland, MainMenuModule, ModuleList, ProtectItem, RadialMenu, RngMeter, Slayer, SwapOptions, Test, TitleManager)

    fun initOrbit() {
        Hkim.EVENT_BUS.registerLambdaFactory("cn.hkim.addon") { lookupInMethod, klass ->
            try {
                lookupInMethod.invoke(null, klass, MethodHandles.lookup()) as MethodHandles.Lookup
            } catch (e: Exception) {
                throw RuntimeException(e)
            }
        }
    }

    fun initModules() {
        if (isInitialized) return
        val modules = ModuleScanner.discoverModules()
        registerAll(modules)
        isInitialized = true
    }

    private fun register(module: Module) {
        if (module in modules) return
        modules.add(module)
        Hkim.EVENT_BUS.subscribe(module)
        initHudRenderHook()
    }

    private fun initHudRenderHook() {
        if (hudHookRegistered) return
        hudHookRegistered = true
        //? if 26.3 {
        HudElementRegistry.attachElementBefore(VanillaHudElements.SLEEP,
            Identifier.fromNamespaceAndPath("hkim", "hud_elements")
        ) { graphics, tick ->
            if (mc.gui.hud.isHidden || mc.gui.screen() is HudEditScreen) return@attachElementBefore
            for (module in modules) {
                if (module.enabled) {
                    module.render(graphics, tick)
                }
            }
            DynamicIsland.renderStandalone(graphics)
        }
        //? } else {
        /*HudElementRegistry.attachElementBefore(VanillaHudElements.SLEEP,
            Identifier.fromNamespaceAndPath("hkim", "hud_elements")
        ) { graphics ->
            if (mc.gui.hud.isHidden || mc.gui.screen() is HudEditScreen) return@attachElementBefore
            for (module in modules) {
                if (module.enabled) {
                    module.render(graphics, mc.deltaTracker)
                }
            }
            DynamicIsland.renderStandalone(graphics)
        }
        *///? }
        Hkim.logger.info("HUD element render hook registered.")
    }

    private fun registerAll(modules: List<Module>) {
        if (this.modules.isEmpty()) {
            initOrbit()
        }
        modules.forEach { register(it) }
    }

    fun getAll(): List<Module> = modules.toList()
    fun getByCategory(cat: Category): List<Module> = modules.filter { it.category == cat }
    fun getEnabled(): List<Module> = modules.filter { it.enabled }
    fun getById(id: String): Module? = modules.find { it.id == id }
    fun getEnabledToName(): List<String> = modules.filter { it.enabled && it !in hideModules }.map { it.name.replace(" ", "") }
}