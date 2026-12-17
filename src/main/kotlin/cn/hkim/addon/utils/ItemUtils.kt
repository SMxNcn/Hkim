package cn.hkim.addon.utils

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.utils.skyblock.inventory.ItemRarity
import com.google.gson.JsonParser
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.tags.BlockTags
import net.minecraft.tags.ItemTags
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.animal.equine.AbstractHorse
import net.minecraft.world.entity.animal.happyghast.HappyGhast
import net.minecraft.world.entity.animal.pig.Pig
import net.minecraft.world.entity.decoration.ArmorStand
import net.minecraft.world.entity.decoration.ItemFrame
import net.minecraft.world.entity.monster.Strider
import net.minecraft.world.entity.npc.villager.AbstractVillager
import net.minecraft.world.entity.vehicle.VehicleEntity
import net.minecraft.world.item.*
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.component.ItemLore
import net.minecraft.world.level.block.*
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.entity.decoration.Cushion

inline val ItemStack.customData: CompoundTag
    get() = getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()

inline val ItemStack.itemId: String
    get() = customData.getString("id").orElse("")!!

inline val CompoundTag.itemId: String
    get() = getString("id").orElse("")!!

inline val ItemStack.itemUUID: String
    get() = customData.getString("uuid").orElse("")!!

inline val ItemStack.petInfo: String
    get() = customData.getString("petInfo").orElse("")!!

inline val ItemStack.itemUpgradeLevel: Int
    get() = customData.getInt("upgrade_level").orElse(0)!!

inline val ItemStack.lore: List<Component>
    get() = getOrDefault(DataComponents.LORE, ItemLore.EMPTY).styledLines()

inline val ItemStack.loreString: List<String>
    get() = lore.map { it.string }

inline val ItemStack.isSword: Boolean
    get() = `is` { it.`is`(ItemTags.SWORDS) }

inline val ItemStack.isShield: Boolean
    get() = item is ShieldItem

val ItemStack.isInteractable: Boolean
    get() = isShield || (!isEmpty && (item.javaClass != Item::class.java ||
            has(DataComponents.FOOD) || has(DataComponents.CONSUMABLE) || has(DataComponents.EQUIPPABLE) ||
            mc.player?.let { getUseDuration(it) > 0 } == true))

val strengthRegex = Regex("Strength: \\+(\\d+)")

inline val ItemStack.strength: Int
    get() = this.loreString.firstOrNull {
        it.contains("Strength:")
    }?.let { lineString ->
        strengthRegex.find(lineString)?.groups?.get(1)?.value?.toIntOrNull()
    } ?: 0

inline val ItemStack.hasEthermerge: Boolean
    get() = customData.getInt("ethermerge").orElse(0) == 1

val ItemStack.hasShadowWarp: Boolean
    get() {
        val scrolls = customData.getListOrEmpty("ability_scroll")
        for (i in 0 until scrolls.size) {
            if (scrolls.getStringOr(i, "") == "SHADOW_WARP_SCROLL") return true
        }
        return false
    }

inline val ItemStack.isRecombobulated: Boolean
    get() = customData.getInt("rarity_upgrades").orElse(0) == 1

inline val ItemStack.hasGlint: Boolean
    get() = get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE) ?: false

fun ItemStack.enchantment(name: String): Int {
    val enchantments = customData.getCompound("enchantments").orElse(null) ?: return 0
    return enchantments.getInt(name).orElse(0)!!
}

fun isSkyBlockItem(stack: ItemStack): Boolean {
    if (stack.isEmpty) return false
    val customData = stack.customData
    return customData.copy().contains("id")
}

fun getItemRarity(itemStack: ItemStack): ItemRarity? {
    if (itemStack.itemId == "PET") {
        val petInfo = itemStack.petInfo
        if (petInfo.isNotEmpty()) {
            try {
                val json = JsonParser.parseString(petInfo).asJsonObject
                val tier = json.get("tier")?.asString
                if (tier != null) return ItemRarity.entries.find { it.name == tier }
            } catch (_: Exception) {}
        }
    }

    val lore = itemStack.lore
    for (i in lore.indices.reversed()) {
        val match = ItemRarity.RARITY_PATTERN.find(lore[i].legacy) ?: continue
        val rarity = match.groups["rarity"]?.value?.clean
            ?.replace("SHINY ", "")
            ?.let { name -> ItemRarity.entries.find { it.loreName == name } } ?: continue
        return rarity
    }
    return null
}

fun findItemByID(itemID: String?, hotbar: Boolean = false): Int {
    if (itemID.isNullOrEmpty()) return -1
    val player = mc.player ?: return -1

    return (0 until if (hotbar) 9 else 36)
        .firstOrNull { slot ->
            val stack = player.inventory.getItem(slot)
            !stack.isEmpty && stack.itemId.contains(itemID, ignoreCase = true)
        } ?: -1
}

fun isNormalRod(slot: Int): Boolean =
    mc.player?.let { player ->
        val stack = player.inventory.getItem(slot)
        !stack.isEmpty && stack.item == Items.FISHING_ROD && !stack.itemId.containsOneOf("SOUL_WHIP", "FLAMING_FLAY", ignoreCase = true)
    } ?: false

fun isLeapItem(slot: Int): Boolean =
    mc.player?.let { player ->
        val stack = player.inventory.getItem(slot)
        !stack.isEmpty && stack.item == Items.PLAYER_HEAD && stack.itemId.containsOneOf("INFINITE_SPIRIT_LEAP", "SPIRIT_LEAP", ignoreCase = true)
    } ?: false

fun findRodSlot(): Int = (0..8).firstOrNull { isNormalRod(it) } ?: -1

fun findLeapSlot(): Int = (0..8).firstOrNull { isLeapItem(it) } ?: -1

private fun isPlant(state: BlockState): Boolean {
    return state.`is`(BlockTags.REPLACEABLE_BY_TREES) ||
            state.`is`(BlockTags.MAINTAINS_FARMLAND) ||
            state.`is`(BlockTags.CORAL_PLANTS) ||
            state.`is`(BlockTags.FLOWERS)
}

fun isBuildingBlock(stack: ItemStack?): Boolean {
    if (stack == null || stack.isEmpty) return false
    val item = stack.item
    if (item !is BlockItem) return false
    val block = item.block
    val state = block.defaultBlockState()

    if (state.isSolidRender) return true

    return !isBlockCarrier(block, state)
}

fun isBlockCarrier(stack: ItemStack?): Boolean {
    if (stack == null || stack.isEmpty) return false
    val item = stack.item
    if (item !is BlockItem) return false
    return isBlockCarrier(item.block, item.block.defaultBlockState())
}

private fun isBlockCarrier(block: Block, state: BlockState): Boolean {
    if (state.isSolidRender) return false
    return block is AbstractSkullBlock ||
            block is FlowerPotBlock ||
            isPlant(state) ||
            block is MushroomBlock ||
            block is CactusBlock ||
            block is SugarCaneBlock ||
            block is KelpBlock ||
            block is SeagrassBlock ||
            block is LilyPadBlock ||
            block is ChorusFlowerBlock ||
            block is ChorusPlantBlock ||
            block is CocoaBlock ||
            block is WebBlock ||
            block is SporeBlossomBlock ||
            block is AzaleaBlock ||
            block is FrogspawnBlock
}

fun lookingAtUsable(): Boolean = lookingAtUsableBlock() || lookingAtInteractableEntity()

fun lookingAtUsableBlock(): Boolean {
    val player = mc.player ?: return false
    val level = mc.level ?: return false
    val hit = mc.hitResult as? BlockHitResult ?: return false
    if (player.eyePosition.distanceTo(hit.location) > player.blockInteractionRange()) return false

    val state = level.getBlockState(hit.blockPos)
    if (state.getMenuProvider(level, hit.blockPos) != null) return true

    if (state.`is`(BlockTags.BUTTONS) || state.`is`(BlockTags.DOORS) || state.`is`(BlockTags.TRAPDOORS) ||
        state.`is`(BlockTags.FENCE_GATES) || state.`is`(BlockTags.FLOWER_POTS) || state.`is`(BlockTags.BEDS)
    ) return true

    return when (state.block) {
        is EnderChestBlock -> true

        is LeverBlock, is DiodeBlock, is SignBlock, is CaveVines, is NoteBlock, is DaylightDetectorBlock,
        is CakeBlock, is BellBlock, is JukeboxBlock, is DragonEggBlock, is SweetBerryBushBlock,
        is RedstoneWireBlock, is RespawnAnchorBlock, is ChiseledBookShelfBlock, is ShelfBlock,
        is DecoratedPotBlock
            -> true

        else -> false
    }
}

private fun lookingAtInteractableEntity(): Boolean {
    val player = mc.player ?: return false
    val hit = mc.hitResult as? EntityHitResult ?: return false
    if (player.eyePosition.distanceTo(hit.location) > player.entityInteractionRange()) return false
    return hit.entity.isInteractable
}

private val Entity.isInteractable: Boolean
    get() =
        this is AbstractVillager || this is VehicleEntity || this is AbstractHorse ||
        this is Pig || this is Strider || this is HappyGhast ||
        this is ItemFrame || this is ArmorStand ||
        this is Cushion
