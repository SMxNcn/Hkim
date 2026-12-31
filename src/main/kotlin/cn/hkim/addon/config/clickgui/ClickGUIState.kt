package cn.hkim.addon.config.clickgui

import cn.hkim.addon.features.Category

object ClickGUIState {
    var category: Category? = null
    var searchQuery = ""
    var scrollY = 0f
    val expandedCards = mutableSetOf<String>()

    fun clear() {
        category = null
        searchQuery = ""
        scrollY = 0f
        expandedCards.clear()
    }
}
