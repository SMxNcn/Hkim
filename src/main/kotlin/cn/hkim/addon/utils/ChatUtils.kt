package cn.hkim.addon.utils

import cn.hkim.addon.Hkim.mc
import cn.hkim.addon.features.impl.misc.ClickGUI
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
//? if 26.4 {
//import net.minecraft.network.chat.FormattedText
//? }
import net.minecraft.network.chat.Style
import java.util.*

fun <T : Any> Component.visitStyled(style: Style, consumer: (Style, String) -> Optional<T>): Optional<T> {
    //? if 26.3 {
    return this.visit({ s, t -> consumer(s, t) }, style)
    //? } else {
    /*return this.visitUnbounded(
        object : FormattedText.StyledContentConsumer<T> {
            override fun accept(style: Style, text: String): Optional<T> = consumer(style, text)
        },
        style,
    )
    *///? }
}

private val name = Component.literal("")
    .append("H".withColor(0xAD74E6).withStyle(ChatFormatting.BOLD))
    .append("k".withColor(0x9A82EC).withStyle(ChatFormatting.BOLD))
    .append("i".withColor(0x888FF3).withStyle(ChatFormatting.BOLD))
    .append("m".withColor(0x759DF9).withStyle(ChatFormatting.BOLD))

private val arrowPrefix = name.copy().append(Component.literal(" §8»"))

private val bracketPrefix = Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)
    .append(name.copy())
    .append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY))

private fun buildPrefix(): MutableComponent = when (ClickGUI.getPrefixStyle()) {
    0 -> arrowPrefix.copy()
    else -> bracketPrefix.copy()
}

fun modMessage(message: Any?) {
    val text = buildPrefix().append(Component.literal("§r §7$message"))
    mc.execute { mc.gui.hud.chat.addClientSystemMessage(text) }
}

fun sendChatMessage(message: Any) {
    mc.execute { mc.player?.connection?.sendChat(message.toString()) }
}

fun sendCommand(command: String) {
    mc.execute { mc.player?.connection?.sendCommand(command) }
}

val String.clean: String
    get() = this.replace(Regex("§."), "")

val String.cleanInvisible: String
    get() = this.replace(Regex("§[^0-9a-fk-orz]"), "")

val Component.cleanString: String
    get() = this.string.replace(Regex("§."), "").removeSurrounding("[", "]")

val Component.legacy: String
    get() {
        val builder = StringBuilder()
        var active = false

        this.visitStyled(Style.EMPTY, { style: Style, text: String ->
            if (text.isNotEmpty()) {
                val colorCode = style.color?.let { getLegacyColorCode(it.value) }
                if (colorCode != null) builder.append(colorCode)
                else if (active) builder.append("§r")

                val bold = style.isBold
                val italic = style.isItalic
                val underlined = style.isUnderlined
                val strikethrough = style.isStrikethrough
                val obfuscated = style.isObfuscated
                if (bold) builder.append("§l")
                if (italic) builder.append("§o")
                if (underlined) builder.append("§n")
                if (strikethrough) builder.append("§m")
                if (obfuscated) builder.append("§k")

                active = colorCode != null || bold || italic || underlined || strikethrough || obfuscated
            }

            builder.append(text)
            Optional.empty<Unit>()
        })

        return builder.toString()
    }
