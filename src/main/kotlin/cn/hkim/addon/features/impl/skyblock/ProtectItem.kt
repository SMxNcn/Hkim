package cn.hkim.addon.features.impl.skyblock

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.compat.input.InputCompat
import cn.hkim.addon.config.settings.BooleanSetting
import cn.hkim.addon.config.settings.KeybindSetting
import cn.hkim.addon.events.impl.GuiEvent
import cn.hkim.addon.events.impl.InputEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.compat.hoveredSlotCompat
import cn.hkim.addon.mixins.accessors.AbstractContainerScreenAccessor
import cn.hkim.addon.utils.*
import cn.hkim.addon.utils.skyblock.LocationUtils
import meteordevelopment.orbit.EventHandler
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.world.item.ItemStack
import java.nio.file.Path

@ModuleInfo("protect_item", Category.SKYBLOCK, true)
object ProtectItem : Module("Protect Item", "Protect your item.") {
    private val sendMessage by BooleanSetting("Send Message", "Send protect messages.", false)
    private val renderProtectTag by BooleanSetting("Render Protect", "Render protect tag on items.", false)
    private val protectKeybind by KeybindSetting("Protect Keybind", "Key to protect item in inventory", InputCompat.KEY_V)

    private val dataFile: Path = PathUtils.file("protected_items.json", "data")
    private val protectedIds = mutableSetOf<String>()
    private inline val ItemStack.isAutoProtectable: Boolean
        get() = this.itemUpgradeLevel >= 1 || this.isRecombobulated

    @EventHandler
    private fun onKeyPress(event: InputEvent) {
        val dropKey = mc.options.keyDrop.boundKey
        if (!enabled || event.key != dropKey) return
        if (LocationUtils.inDungeons) return
        val player = mc.player ?: return
        val item = player.mainHandItem
        if (containsUUID(item.itemUUID)) {
            sendMsg("${item.hoverName.legacy} §r§cis protected!")
            event.cancel()
        }
    }

    @EventHandler
    private fun onGuiOpen(event: GuiEvent.Open) {
        if (!enabled) return
        val screen = event.screen as? AbstractContainerScreen<*> ?: return
        val slots = screen.menu.slots

        schedule(1) {
            for (slot in slots) {
                if (slot.item.isAutoProtectable) addUUID(slot.item.itemUUID)
            }
        }
    }

    @EventHandler
    private fun onKeyDown(event: GuiEvent.KeyPress) {
        if (!enabled || mc.gui.screen() == null) return
        val screen = mc.gui.screen() as? AbstractContainerScreen<*> ?: return
        val accessor = screen as AbstractContainerScreenAccessor

        if (InputCompat.matchesKeyboard(event.input.key(), protectKeybind)) {
            val slot = accessor.hoveredSlotCompat
            if (slot == null || !slot.hasItem()) return
            val uuid = slot.item.itemUUID
            if (uuid.isBlank()) {
                modMessage("§cThis item doesn't have a UUID!")
                return
            }
            if (containsUUID(uuid)) {
                if (removeUUID(uuid)) sendMsg("${slot.item.hoverName.legacy} §r§7is now no longer protected.")
            } else {
                if (addUUID(uuid)) sendMsg("${slot.item.hoverName.legacy} §r§7is now protected.")
            }
            return
        }

        if (!mc.options.keyDrop.matches(event.input)) return
        val slot = accessor.hoveredSlotCompat ?: return
        if (!slot.hasItem()) return
        if (containsUUID(slot.item.itemUUID)) {
            sendMsg("${slot.item.hoverName.legacy} §r§cis protected!")
            event.cancel()
        }
    }

    private fun addUUID(uuid: String): Boolean {
        val normalized = uuid.trim().lowercase()
        if (normalized.isEmpty() || containsUUID(normalized)) return false
        protectedIds.add(normalized)
        save()
        return true
    }

    private fun removeUUID(uuid: String): Boolean {
        val removed = protectedIds.removeIf { it.equals(uuid.trim(), ignoreCase = true) }
        if (removed) save()
        return removed
    }

    private fun containsUUID(uuid: String): Boolean = protectedIds.contains(uuid.trim().lowercase())

    fun loadUUID() {
        val loaded = JsonIO.readOrNull<List<String>>(dataFile) ?: return
        protectedIds.clear()
        protectedIds.addAll(loaded.map { it.trim().lowercase() })
    }

    private fun save() {
        JsonIO.write(dataFile, protectedIds.toList())
    }

    @JvmStatic
    fun sendMsg(message: String) {
        if (sendMessage) modMessage(message)
    }

    @JvmStatic
    val canRenderTag: Boolean get() = enabled && renderProtectTag

    @JvmStatic
    fun isProtected(stack: ItemStack): Boolean = containsUUID(stack.itemUUID)
}
