package com.floatcol3.keyboard.engine

import com.floatcol3.keyboard.model.KeyboardLanguage

/**
 * Lightweight bilingual (Arabic & English) 3-word suggestion engine.
 * Combines a starter frequency dictionary with user-learned words persisted across sessions.
 */
class WordSuggestionEngine(
    initialLearned: Map<String, Int> = emptyMap()
) {
    private val learnedCounts: MutableMap<String, Int> = initialLearned.toMutableMap()

    fun learnWord(rawWord: String) {
        val word = rawWord.trim()
        if (word.length < 2 || word.length > 28) return
        if (!word.any { it.isLetter() }) return
        learnedCounts[word] = (learnedCounts[word] ?: 0) + 1
    }

    fun exportLearnedWords(): Map<String, Int> = learnedCounts.toMap()

    fun replaceLearnedWords(words: Map<String, Int>) {
        learnedCounts.clear()
        learnedCounts.putAll(words)
    }

    /**
     * Extracts the active trailing word right before the cursor (empty if cursor follows whitespace/punctuation).
     */
    fun extractCurrentWord(textBeforeCursor: CharSequence?): String {
        if (textBeforeCursor.isNullOrEmpty()) return ""
        val sb = StringBuilder()
        for (i in textBeforeCursor.length - 1 downTo 0) {
            val c = textBeforeCursor[i]
            if (c.isLetter() || c == '\'' || isArabicDiacritic(c)) {
                sb.append(c)
            } else {
                break
            }
        }
        return sb.reverse().toString()
    }

    /**
     * Returns up to [limit] (default 3) suggestions matching [prefix].
     */
    fun suggest(
        prefix: String,
        language: KeyboardLanguage,
        limit: Int = 3
    ): List<String> {
        val clean = prefix.trim()
        val baseDict = if (language == KeyboardLanguage.ARABIC) ARABIC_DICT else ENGLISH_DICT
        val lowerClean = clean.lowercase()

        if (clean.isEmpty()) {
            // Show top 3 frequent starters for the active language
            val learnedForLang = learnedCounts.entries
                .filter { matchesLanguage(it.key, language) }
                .sortedByDescending { it.value }
                .map { it.key }
            return (learnedForLang + baseDict).distinct().take(limit)
        }

        val candidates = linkedMapOf<String, Int>()
        // User-learned words get high priority
        for ((word, count) in learnedCounts) {
            if (word.lowercase().startsWith(lowerClean) && word.lowercase() != lowerClean) {
                candidates[word] = 1000 + count * 10
            }
        }
        // Built-in dictionary matches
        baseDict.forEachIndexed { idx, word ->
            if (word.lowercase().startsWith(lowerClean) && word.lowercase() != lowerClean) {
                if (!candidates.containsKey(word)) {
                    candidates[word] = 500 - idx
                }
            }
        }

        val ranked = candidates.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(limit)

        // Preserve leading uppercase if English user typed a capitalized prefix
        return if (language == KeyboardLanguage.ENGLISH && clean.firstOrNull()?.isUpperCase() == true) {
            ranked.map { w -> w.replaceFirstChar { it.uppercase() } }
        } else {
            ranked
        }
    }

    private fun matchesLanguage(word: String, language: KeyboardLanguage): Boolean {
        val hasArabic = word.any { it in '\u0600'..'\u06FF' }
        return if (language == KeyboardLanguage.ARABIC) hasArabic else !hasArabic
    }

    private fun isArabicDiacritic(c: Char): Boolean = c in '\u064B'..'\u065F'

    companion object {
        private val ARABIC_DICT = listOf(
            "السلام", "عليكم", "مرحبا", "اهلا", "صباح", "مساء", "الخير", "النور",
            "شكرا", "جزيلا", "عفوا", "ان", "شاء", "الله", "الحمد", "لله",
            "كيف", "حالك", "بخير", "تمام", "ممتاز", "رائع", "جميل", "جدا",
            "اليوم", "غدا", "الان", "ممكن", "طبعا", "اكيد", "نعم", "لا",
            "في", "من", "على", "الى", "عن", "مع", "هذا", "هذه", "التي", "الذي",
            "اريد", "احتاج", "ارسال", "تحديث", "برنامج", "تطبيق", "كيبورد",
            "هاتف", "رسالة", "ملاحظة", "سريع", "جديد", "مفتاح", "اعدادات",
            "بالتوفيق", "معذرة", "تفضل", "موافق", "انتظر", "لحظة", "قريبا"
        )

        private val ENGLISH_DICT = listOf(
            "the", "thanks", "thank", "you", "hello", "good", "morning", "evening",
            "please", "great", "awesome", "sure", "okay", "yes", "about", "after",
            "again", "already", "always", "android", "another", "application", "around",
            "because", "before", "between", "button", "change", "check", "column",
            "could", "custom", "default", "design", "download", "email", "emoji",
            "english", "floating", "from", "github", "going", "have", "here",
            "keyboard", "know", "language", "layout", "light", "like", "make",
            "message", "more", "need", "next", "nice", "note", "open", "phone",
            "quick", "ready", "really", "release", "right", "screen", "send",
            "settings", "should", "simple", "smart", "sorry", "space", "start",
            "still", "theme", "there", "these", "think", "this", "time", "today",
            "tomorrow", "update", "using", "version", "very", "want", "well",
            "what", "when", "where", "which", "will", "with", "work", "would", "your"
        )
    }
}
