package com.floatcol3.keyboard.model

/**
 * Curated emoji categories rendered in a strict 3-column grid inside the floating emoji panel.
 */
object EmojiCatalog {

    data class Category(val icon: String, val emojis: List<String>)

    val categories: List<Category> = listOf(
        Category(
            icon = "😊",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😂", "🤣",
                "😊", "😇", "🙂", "😉", "😍", "🥰",
                "😘", "😋", "😎", "🤩", "🥳", "🤔",
                "😴", "😅", "😢", "😭", "😡", "🤯"
            )
        ),
        Category(
            icon = "❤️",
            emojis = listOf(
                "❤️", "🧡", "💛", "💚", "💙", "💜",
                "🖤", "🤍", "💔", "💕", "💖", "💘",
                "👍", "👎", "👏", "🙌", "🤝", "🙏",
                "👌", "✌️", "💪", "👋", "🫶", "🎉"
            )
        ),
        Category(
            icon = "🌙",
            emojis = listOf(
                "☀️", "🌙", "⭐", "✨", "🔥", "⚡",
                "🌈", "☁️", "🌧️", "❄️", "🌸", "🌹",
                "🌿", "🍀", "☕", "🍵", "🍕", "🍰",
                "🚗", "✈️", "🏠", "📱", "💻", "🎵"
            )
        )
    )
}
