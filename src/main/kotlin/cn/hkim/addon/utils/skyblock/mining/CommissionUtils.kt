package cn.hkim.addon.utils.skyblock.mining

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.utils.clean
import cn.hkim.addon.utils.cleanString
import cn.hkim.addon.utils.loreString
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.multiplayer.PlayerInfo
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.GameType

object CommissionUtils {
    data class Commission(val name: String, val progress: Float, val done: Boolean)

    private val commissionNameRegex = Regex("^Commission #\\d+$")

    fun readCommissions(): List<Commission>? {
        val lines = (mc.connection?.listedOnlinePlayers ?: return null)
            .sortedWith(
                compareBy<PlayerInfo> { -it.tabListOrder }
                    .thenBy { if (it.gameMode == GameType.SPECTATOR) 1 else 0 }
                    .thenBy { it.team?.name ?: "" }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.profile.name }
            )
            .mapNotNull { it.tabListDisplayName?.string }
            .filter { it.isNotBlank() }

        val headerIndex = lines.indexOfFirst { it.trim().equals("Commissions:", ignoreCase = true) }
        if (headerIndex < 0) return null

        val result = ArrayList<Commission>()
        for (i in headerIndex + 1 until lines.size) {
            val raw = lines[i]
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) continue
            if (!raw.startsWith(" ")) break
            val separator = trimmed.lastIndexOf(": ")
            if (separator <= 0) continue
            val name = trimmed.substring(0, separator).trim()
            if (name.isEmpty()) continue
            val value = trimmed.substring(separator + 2)
            if (value.equals("DONE", ignoreCase = true)) {
                result += Commission(name, 100f, true)
                continue
            }
            if (!value.endsWith("%")) continue
            val clamped = (value.dropLast(1).toFloatOrNull() ?: continue).coerceIn(0f, 100f)
            result += Commission(name, clamped, clamped >= 100f)
        }
        return result
    }

    fun isCommissionsScreen(screen: AbstractContainerScreen<*>): Boolean = screen.title.cleanString.trim().contains("Commissions")

    fun isCommissionItem(stack: ItemStack): Boolean =
        !stack.isEmpty && stack.item == Items.WRITABLE_BOOK && stack.hoverName.cleanString.trim().matches(commissionNameRegex)

    fun isClaimable(stack: ItemStack): Boolean =
        isCommissionItem(stack) && stack.loreString.any { it.clean.contains("Click to claim rewards") }
}
