package cn.hkim.addon.features.impl.ravengard

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.config.settings.BooleanSetting
import cn.hkim.addon.config.settings.NumberSetting
import cn.hkim.addon.config.settings.SelectorSetting
import cn.hkim.addon.events.impl.GuiEvent
import cn.hkim.addon.features.Category
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleInfo
import cn.hkim.addon.utils.randomDelay
import cn.hkim.addon.utils.ravengard.*
import cn.hkim.addon.utils.schedule
import meteordevelopment.orbit.EventHandler
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import kotlin.math.ceil

@ModuleInfo("chest_stealer", Category.RAVENGARD)
object ChestStealer : Module("Chest Stealer", "Automatically loots valuable items from chests.") {
    private val valueForSteal by NumberSetting("Value for Steal", "Only steal items worth more than this value.", 5f, 0f, 200f, 5f)
    private val betterArmor by BooleanSetting("Better Armor", "Steal armor that scores higher than your currently equipped armor.", true)
    private val betterWeapon by BooleanSetting("Better Weapon", "Steal weapons that score higher than your currently held weapon.", true)
    private val betterEquipment by BooleanSetting("Better Equipment", "Steal equipment with better stats than your equipped ones.", true)
    private val stealUnusable by BooleanSetting("Steal Unusable", "Steal items even if your class cannot use them.", false)
    private val sortBy by SelectorSetting("Sort By", "Steal priority. Value = Crowns value first, Score = item score first.", listOf("Value", "Score"), "Value")
    private val clickDelay by NumberSetting("Click Delay", "Delay between each click.", 100f, 100f, 500f, 5f, "ms")
    private val startDelay by NumberSetting("Start Delay", "Ticks to wait after opening a chest or loot bag before stealing.", 10f, 0f, 40f, 1f, "t")
    private val autoClose by BooleanSetting("Auto Close", "Close the chest once there is nothing to steal.", false)

    private var activeScreen: AbstractContainerScreen<*>? = null
    private var activeMenu: ChestMenu? = null
    private var taskScheduled = false
    private var session = 0

    private val valuePriority = compareBy<Slot> { it.item.itemStats.value }.thenBy { it.item.itemScore }
    private val scorePriority = compareBy<Slot> { it.item.itemScore }.thenBy { it.item.itemStats.value }

    @EventHandler
    private fun onGuiOpen(event: GuiEvent.Open) {
        if (!enabled || !inRavengardInstance) return
        val screen = event.screen as? AbstractContainerScreen<*> ?: return
        val menu = screen.menu as? ChestMenu ?: return
        if (!isLootContainer(screen)) return

        activeScreen = screen
        activeMenu = menu
        session++
        taskScheduled = false
        scheduleNext(startDelay.toInt() * 50, 0)
    }

    @EventHandler
    private fun onGuiClose(event: GuiEvent.Close) {
        if (event.screen !== activeScreen) return
        session++
        taskScheduled = false
        activeScreen = null
        activeMenu = null
    }

    private fun scheduleNext(baseDelayMs: Int = 50, varianceMs: Int = 0) {
        if (taskScheduled) return
        taskScheduled = true
        val currentSession = session
        val delayMs = randomDelay(baseDelayMs, varianceMs)
        schedule(ceil(delayMs / 50.0).toInt().coerceAtLeast(1)) {
            if (currentSession != session) return@schedule
            taskScheduled = false
            attemptSteal()
        }
    }

    private fun isLootContainer(screen: AbstractContainerScreen<*>): Boolean {
        val title = screen.title.string
        if (title.any { it in CHEST_GUI_GLYPHS }) return true
        if (title.trim() == "Dead Body") return true
        return false
    }

    private fun attemptSteal() {
        if (!enabled || !inRavengardInstance) {
            activeScreen = null
            activeMenu = null
            return
        }

        val screen = activeScreen ?: return
        val menu = activeMenu ?: return
        if (mc.gui.screen() !== screen) {
            activeScreen = null
            activeMenu = null
            return
        }
        val player = mc.player ?: return

        if (isBackpackFull()) {
            scheduleNext(250)
            return
        }

        EquipmentUpgrade.update(
            player.inventory,
            menu.slots.asSequence().filter { it.container !is Inventory }.map { it.item }.asIterable()
        )

        val priority = if (sortBy == 0) valuePriority else scorePriority
        val slot = menu.slots
            .asSequence()
            .filter { it.container !is Inventory && !it.item.isEmpty && accept(it.item) }
            .maxWithOrNull(priority)
        if (slot == null) {
            if (autoClose) player.closeContainer()
            activeScreen = null
            activeMenu = null
            return
        }

        mc.gameMode?.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.QUICK_MOVE, player)
        scheduleNext(clickDelay.toInt(), 50)
    }

    private fun isBackpackFull(): Boolean {
        val inventory = mc.player?.inventory ?: return true
        for (slot in 0 until Inventory.INVENTORY_SIZE) {
            if (slot in 9..12) continue
            if (inventory.getItem(slot).isEmpty) return false
        }
        return true
    }

    private fun accept(stack: ItemStack): Boolean {
        if (stack.isUnusable && !stealUnusable) return false
        val stats = stack.itemStats
        if (stats.value > valueForSteal) return true
        if (stack.isUnusable) return false // greyed gear is unusable
        return (betterArmor && isArmorUpgrade(stack, stats)) ||
                (betterWeapon && isWeaponUpgrade(stats)) ||
                (betterEquipment && EquipmentUpgrade.isUpgrade(stack))
    }

    private fun isArmorUpgrade(stack: ItemStack, stats: ItemStats): Boolean {
        val slot = stack.get(DataComponents.EQUIPPABLE)?.slot() ?: return false
        if (!slot.isArmor) return false
        return stats.armorScore > ArmorDefence.defenseOf(slot)
    }

    private fun isWeaponUpgrade(stats: ItemStats): Boolean {
        if (!stats.isWeapon) return false
        return stats.weaponScore > (mc.player?.mainHandItem?.itemStats?.weaponScore ?: 0.0)
    }
}
