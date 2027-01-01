package cn.hkim.addon.utils.skyblock.inventory

import cn.hkim.addon.Hkim
import cn.hkim.addon.events.impl.PacketReceiveEvent
import cn.hkim.addon.features.impl.misc.SwapOptions
import cn.hkim.addon.utils.InputLock
import cn.hkim.addon.utils.NoGui
import cn.hkim.addon.utils.cleanString
import cn.hkim.addon.utils.schedule
import meteordevelopment.orbit.EventHandler
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket

data class SwapInfo(val title: String, val detail: String)

abstract class SwapHandler {
    companion object {
        @JvmStatic var isInSwap = false
            private set
        private val handlers = mutableListOf<SwapHandler>()

        const val TIMEOUT_MS = 2000L

        init {
            NoGui.register(SwapOptions) { screen -> consumeScreen(screen) }
        }

        /** Resets every swap handler and clears the global swap state. */
        fun resetSwap() {
            handlers.toList().forEach { it.reset() }
        }

        fun startSwap(info: SwapInfo? = null) {
            if (!SwapOptions.noGui) return
            NoGui.begin(SwapOptions)
            if (info != null) NoGui.setInfo(SwapOptions, info.title, info.detail)
        }

        private fun consumeScreen(screen: AbstractContainerScreen<*>): Boolean {
            if (!SwapOptions.noGui) return false
            val title = screen.title
            val handler = handlers.firstOrNull { it.isActive && it.matchesTitle(title.cleanString) } ?: return false
            activateSwap()
            handler.consumeGuiOpen(title)
            return true
        }

        private fun activateSwap() {
            if (isInSwap) return
            isInSwap = true
            val noGui = SwapOptions.noGui
            InputLock.lock(SwapOptions, noGui, true)
        }

        fun endSwap() {
            InputLock.unlock(SwapOptions)
            NoGui.end(SwapOptions)
            isInSwap = false
        }
    }

    @Volatile var isActive = false
        protected set
    @Volatile var isProcessing = false
        protected set
    @Volatile var containerId = -1
        protected set
    protected var callback: ((Boolean) -> Unit)? = null

    init {
        handlers += this
        Hkim.EVENT_BUS.subscribe(this)
    }

    @EventHandler
    protected open fun onPacket(event: PacketReceiveEvent) {
        if (!isActive) return
        val packet = event.packet as? ClientboundOpenScreenPacket ?: return
        if (!matchesTitle(packet.title.cleanString)) return
        containerId = packet.containerId
        if (!SwapOptions.noGui) {
            schedule(1) {
                if (!isActive) return@schedule
                activateSwap()
                consumeGuiOpen(packet.title)
            }
        }
    }

    fun consumeGuiOpen(title: Component): Boolean {
        if (!isActive) return false
        if (isProcessing) return true
        handleGuiOpen(title.cleanString)
        return true
    }

    protected abstract fun matchesTitle(title: String): Boolean

    protected abstract fun handleGuiOpen(title: String)

    protected open fun reset() {
        callback = null
        isActive = false
        isProcessing = false
        containerId = -1
        endSwap()
    }
}

abstract class PagedSwapHandler(private val titleRegex: Regex) : SwapHandler() {
    final override fun matchesTitle(title: String) = titleRegex.containsMatchIn(title)

    protected fun parsePageInfo(title: String): Pair<Int, Int>? {
        val (current, total) = titleRegex.find(title)?.destructured ?: return null
        return (current.toIntOrNull() ?: return null) to (total.toIntOrNull() ?: return null)
    }
}