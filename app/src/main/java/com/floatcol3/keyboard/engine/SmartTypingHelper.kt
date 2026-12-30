package com.floatcol3.keyboard.engine

import com.floatcol3.keyboard.model.KeyboardLanguage

/**
 * Pure-Kotlin helpers for Auto-Capitalization, Double-Space Period, and local WPM tracking.
 */
object SmartTypingHelper {

    const val DOUBLE_SPACE_WINDOW_MS = 450L

    /**
     * Returns true when the next letter in a Latin-script language should auto-capitalize
     * (start of field, after newline, or after sentence-ending punctuation + space).
     */
    fun shouldAutoCapitalize(
        textBeforeCursor: CharSequence?,
        language: KeyboardLanguage
    ): Boolean {
        if (!language.supportsAutoCaps) return false
        if (textBeforeCursor.isNullOrEmpty()) return true
        val s = textBeforeCursor.toString()
        if (s.endsWith("\n")) return true
        if (s.length >= 2 && s.last() == ' ') {
            val prev = s.dropLast(1).trimEnd().lastOrNull() ?: return true
            return prev == '.' || prev == '!' || prev == '?'
        }
        return false
    }

    /**
     * Returns true when a rapid second Space tap should convert the trailing space into ". ".
     */
    fun shouldConvertDoubleSpaceToPeriod(
        textBeforeCursor: CharSequence?,
        lastSpaceMs: Long,
        nowMs: Long
    ): Boolean {
        if (lastSpaceMs <= 0L || (nowMs - lastSpaceMs) > DOUBLE_SPACE_WINDOW_MS) return false
        if (textBeforeCursor.isNullOrEmpty() || textBeforeCursor.length < 2) return false
        val last = textBeforeCursor[textBeforeCursor.length - 1]
        val beforeLast = textBeforeCursor[textBeforeCursor.length - 2]
        return last == ' ' && (beforeLast.isLetterOrDigit() || beforeLast == ')' || beforeLast == '"' || beforeLast == '»')
    }
}

/**
 * Sliding 60-second local WPM calculator (100% on-device).
 */
class TypingSpeedTracker {
    private val wordTimestamps = ArrayDeque<Long>()

    fun recordWord(nowMs: Long): Int {
        wordTimestamps.addLast(nowMs)
        val cutoff = nowMs - 60_000L
        while (wordTimestamps.isNotEmpty() && wordTimestamps.first() < cutoff) {
            wordTimestamps.removeFirst()
        }
        if (wordTimestamps.size < 3) return 0
        val spanMs = (nowMs - wordTimestamps.first()).coerceAtLeast(10_000L)
        return ((wordTimestamps.size * 60_000L) / spanMs).toInt().coerceIn(1, 220)
    }
}
