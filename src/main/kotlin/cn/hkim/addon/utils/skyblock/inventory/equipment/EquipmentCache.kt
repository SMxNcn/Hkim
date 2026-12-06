package cn.hkim.addon.utils.skyblock.inventory.equipment

import cn.hkim.addon.Hkim
import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.events.impl.GuiEvent
import cn.hkim.addon.events.impl.WorldEvent
import cn.hkim.addon.utils.*
import cn.hkim.addon.utils.skyblock.Island
import cn.hkim.addon.utils.skyblock.LocationUtils
import com.mojang.serialization.DynamicOps
import meteordevelopment.orbit.EventHandler
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtIo
import net.minecraft.nbt.NbtOps
import net.minecraft.nbt.Tag
import net.minecraft.resources.RegistryOps
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.file.Path

object EquipmentCache {
    private const val SLOT_COUNT = 4
    private val SLOT_IDS = intArrayOf(10, 19, 28, 37)

    private val mainSlots = Array(SLOT_COUNT) { ItemStack.EMPTY }
    private val riftSlots = Array(SLOT_COUNT) { ItemStack.EMPTY }

    private val equipmentDir: Path = PathUtils.subDir("data", "equipment")
    private val codec = ItemStack.OPTIONAL_CODEC.listOf()

    private var dirty = false
    private var saveScheduled = false
    private var loadedUuid = ""

    init {
        ClientLifecycleEvents.CLIENT_STOPPING.register { saveNow() }
    }

    val slots: Array<ItemStack>
        get() = if (LocationUtils.currentArea == Island.Rift) riftSlots else mainSlots

    @EventHandler
    private fun onWorldLoad(event: WorldEvent.Load) {
        ensureLoaded()
    }

    @EventHandler
    private fun onWorldUnload(event: WorldEvent.Unload) {
        saveNow()
    }

    @EventHandler
    private fun onGuiOpen(event: GuiEvent.Open) {
        if (!LocationUtils.inSkyBlock) return
        val screen = event.screen as? AbstractContainerScreen<*> ?: return
        ensureLoaded()
        if (!isEquipmentScreen(screen)) return
        capture(screen)
        schedule(2) {
            if (mc.gui.screen() === screen) capture(screen)
        }
    }

    @EventHandler
    private fun onSlotUpdate(event: GuiEvent.SlotUpdate) {
        if (!LocationUtils.inSkyBlock) return
        if (event.packet.containerId != event.menu.containerId) return
        val screen = event.screen as? AbstractContainerScreen<*> ?: return
        if (!isEquipmentScreen(screen)) return
        val index = SLOT_IDS.indexOf(event.packet.slot)
        if (index < 0) return
        updateSlot(index, event.packet.item)
    }

    private fun isEquipmentScreen(screen: AbstractContainerScreen<*>): Boolean = screen.title.cleanString.contains("Stats & Equipment")

    private fun capture(screen: AbstractContainerScreen<*>) {
        val menuSlots = screen.menu.slots
        for (i in SLOT_IDS.indices) {
            val slot = menuSlots.getOrNull(SLOT_IDS[i]) ?: continue
            updateSlot(i, slot.item)
        }
    }

    private fun updateSlot(index: Int, stack: ItemStack) {
        val target = slots
        val value = if (stack.isEquipmentPlaceholder()) ItemStack.EMPTY else stack.copy()
        if (ItemStack.isSameItemSameComponents(target[index], value) && target[index].count == value.count) return
        target[index] = value
        markDirty()
    }

    private fun ItemStack.isEquipmentPlaceholder(): Boolean {
        if (isEmpty) return true
        val name = hoverName.string.clean.trim()
        if (name.startsWith("Empty", ignoreCase = true)) return true
        if (item == Items.BARRIER) return true
        return item.descriptionId.endsWith("stained_glass_pane")
    }

    private fun markDirty() {
        dirty = true
        if (saveScheduled) return
        saveScheduled = true
        schedule(20) {
            saveScheduled = false
            if (!dirty) return@schedule
            dirty = false
            saveForCurrentPlayer()
        }
    }

    private fun ensureLoaded() {
        val uuid = mc.user.profileId.toString()
        if (uuid == loadedUuid) return
        if (mc.level == null) return

        loadedUuid = uuid
        mainSlots.fill(ItemStack.EMPTY)
        riftSlots.fill(ItemStack.EMPTY)

        val bytes = FileIO.readBytes(PathUtils.file(equipmentDir, uuid, "nbt")) ?: return
        try {
            val root = DataInputStream(ByteArrayInputStream(bytes)).use { NbtIo.read(it) } ?: return
            val tag = root.get("items") ?: return
            val items = codec.parse(createOps(), tag).getOrThrow()
            for (i in 0 until SLOT_COUNT) {
                mainSlots[i] = items.getOrElse(i) { ItemStack.EMPTY }
                riftSlots[i] = items.getOrElse(i + SLOT_COUNT) { ItemStack.EMPTY }
            }
        } catch (e: Exception) {
            Hkim.logger.error("Failed to load equipment cache.", e)
        }
    }

    @JvmStatic
    fun saveNow() {
        if (!dirty) return
        dirty = false
        saveForCurrentPlayer()
    }

    private fun saveForCurrentPlayer() {
        val uuid = mc.user.profileId.toString()
        try {
            val items = mainSlots.toList() + riftSlots.toList()
            val tag = codec.encodeStart(createOps(), items).getOrThrow()
            val root = CompoundTag().apply { put("items", tag) }
            val bytes = ByteArrayOutputStream().use { buffer ->
                DataOutputStream(buffer).use { NbtIo.write(root, it) }
                buffer.toByteArray()
            }
            FileIO.writeBytesAtomic(PathUtils.file(equipmentDir, uuid, "nbt"), bytes)
        } catch (e: Exception) {
            Hkim.logger.error("Failed to save equipment cache.", e)
        }
    }

    private fun createOps(): DynamicOps<Tag> {
        val level = mc.level ?: return NbtOps.INSTANCE
        return RegistryOps.create(NbtOps.INSTANCE, level.registryAccess())
    }
}
