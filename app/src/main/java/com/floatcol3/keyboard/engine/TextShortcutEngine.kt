package com.floatcol3.keyboard.engine

/**
 * Resolves user-defined text shortcuts (e.g. "@@" -> email, "سل" -> full greeting).
 * Matches the last non-whitespace token immediately before the cursor.
 */
object TextShortcutEngine {

    data class Match(
        val trigger: String,
        val expansion: String
    )

    fun extractToken(textBeforeCursor: CharSequence?): String {
        if (textBeforeCursor.isNullOrEmpty()) return ""
        val sb = StringBuilder()
        for (i in textBeforeCursor.length - 1 downTo 0) {
            val c = textBeforeCursor[i]
            if (!c.isWhitespace()) sb.append(c) else break
        }
        return sb.reverse().toString()
    }

    fun findExactMatch(
        textBeforeCursor: CharSequence?,
        shortcuts: Map<String, String>
    ): Match? {
        if (shortcuts.isEmpty()) return null
        val token = extractToken(textBeforeCursor)
        if (token.isEmpty()) return null

        val direct = shortcuts[token]
        if (direct != null) return Match(token, direct)

        val lower = token.lowercase()
        val entry = shortcuts.entries.firstOrNull { it.key.lowercase() == lower } ?: return null
        return Match(token, entry.value)
    }

    fun findPrefixSuggestions(
        textBeforeCursor: CharSequence?,
        shortcuts: Map<String, String>,
        limit: Int = 2
    ): List<String> {
        if (shortcuts.isEmpty()) return emptyList()
        val token = extractToken(textBeforeCursor)
        if (token.isEmpty()) return emptyList()
        val lower = token.lowercase()
        return shortcuts.entries
            .filter { it.key.lowercase().startsWith(lower) }
            .map { it.value }
            .distinct()
            .take(limit)
    }
}
