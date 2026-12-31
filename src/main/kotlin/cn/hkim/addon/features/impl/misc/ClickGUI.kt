package cn.hkim.addon.features.impl.misc

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.compat.input.InputCompat
import cn.hkim.addon.config.clickgui.ClickGUIScreen
import cn.hkim.addon.config.settings.BooleanSetting
import cn.hkim.addon.config.settings.ColorSetting
import cn.hkim.addon.config.settings.KeybindSetting
import cn.hkim.addon.config.settings.SelectorSetting
import cn.hkim.addon.events.impl.InputEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import meteordevelopment.orbit.EventHandler

@ModuleInfo("click_gui", category = Category.MISC, true)
object ClickGUI : Module("Click GUI", "Click GUI settings.") {
    private val themeColor by ColorSetting("Theme Color", "Theme color of click gui.", 0xFF4A90E2.toInt())
    private val chatPrefix by SelectorSetting("Chat Prefix Style", "Message prefix style.", listOf("Arrow", "Bracket"), "Arrow")
    private val keybind by KeybindSetting("Click GUI Keybind", "", InputCompat.KEY_RALT)
    private val saveGuiState by BooleanSetting("Save GUI State", "Save ClickGUI UI state on close.", true)

    fun getGuiColor() = themeColor
    fun getPrefixStyle() = chatPrefix
    fun shouldSaveGuiState() = saveGuiState

    @EventHandler
    private fun onKeyEvent(event: InputEvent) {
        if (mc.gui.screen() != null) return
        if (event.matches(keybind)) mc.gui.setScreen(ClickGUIScreen(null))
    }

    override fun toggle() {}
}
