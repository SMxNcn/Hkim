package cn.hkim.addon.features.impl.skyblock

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.config.settings.KeybindSetting
import cn.hkim.addon.events.impl.InputEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.utils.sendCommand
import cn.hkim.addon.utils.skyblock.LocationUtils
import meteordevelopment.orbit.EventHandler

@ModuleInfo("command_keybinds", Category.SKYBLOCK)
object CommandKeybinds : Module("Command Keybinds", "Various keybinds for skyblock commands.") {
    private val pet by KeybindSetting("Pets", "Open the pets menu.")
    private val armorWd by KeybindSetting("Wardrobe", "Opens the wardrobe menu.")
    private val equipmentWd by KeybindSetting("Equipment Wardrobe", "Opens the equipment wardrobe menu.")
    private val loadouts by KeybindSetting("Loadouts", "Opens the loadouts menu.")
    private val stats by KeybindSetting("Stats", "Open the stats menu. (Swap single equipment)")
    private val potion by KeybindSetting("Potion Bag", "Open the potion bag.")
    private val cookie by KeybindSetting("Cookie Menu", "Opens the cookie menu.")

    @EventHandler
    private fun onKeyPressed(event: InputEvent) {
        if (!enabled || mc.gui.screen() != null || !LocationUtils.inSkyBlock) return
        when {
            event.matches(pet) -> sendCommand("pets")
            event.matches(armorWd) -> sendCommand("wardrobe")
            event.matches(equipmentWd) -> sendCommand("equipment")
            event.matches(loadouts) -> sendCommand("loadouts")
            event.matches(stats) -> sendCommand("stats")
            event.matches(potion) -> sendCommand("potionbag")
            event.matches(cookie) -> sendCommand("boostercookie")
        }
    }
}