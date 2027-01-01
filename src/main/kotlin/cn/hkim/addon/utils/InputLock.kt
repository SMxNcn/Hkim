package cn.hkim.addon.utils

import cn.hkim.addon.Hkim.mc
import net.minecraft.client.player.ClientInput
import java.util.IdentityHashMap

object InputLock {
    private const val VIEW = 1
    private const val MOVE = 2
    private const val CLICK = 4
    private const val SCROLL = 8

    private val owners = IdentityHashMap<Any, Int>()
    private var savedInput: ClientInput? = null
    private var dummyInput: ClientInput? = null

    @JvmStatic
    val isViewLocked: Boolean get() = hasLock(VIEW)

    @JvmStatic
    val isClickLocked: Boolean get() = hasLock(CLICK)

    @JvmStatic
    val isScrollLocked: Boolean get() = hasLock(SCROLL)

    @JvmStatic
    fun lock(owner: Any, view: Boolean, move: Boolean) {
        if (!view && !move) {
            unlock(owner)
            return
        }
        var mask = CLICK or SCROLL
        if (view) mask = mask or VIEW
        if (move) mask = mask or MOVE
        val wasMoveLocked = hasLock(MOVE)
        owners[owner] = mask
        val moveLocked = hasLock(MOVE)
        if (!wasMoveLocked && moveLocked) suppressInput()
        else if (wasMoveLocked && !moveLocked) restoreInput()
    }

    @JvmStatic
    fun unlock(owner: Any) {
        val mask = owners.remove(owner) ?: return
        if (mask and MOVE != 0 && !hasLock(MOVE)) restoreInput()
    }

    private fun hasLock(flag: Int): Boolean = owners.values.any { it and flag != 0 }

    private fun suppressInput() {
        val player = mc.player ?: return
        savedInput = player.input
        val dummy = ClientInput()
        dummyInput = dummy
        player.input = dummy
    }

    private fun restoreInput() {
        val saved = savedInput ?: return
        val dummy = dummyInput
        savedInput = null
        dummyInput = null
        val player = mc.player ?: return
        if (player.input === dummy) player.input = saved
    }
}
