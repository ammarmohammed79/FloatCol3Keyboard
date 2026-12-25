package com.floatcol3.keyboard.engine

/**
 * Pure-Kotlin multi-tap state machine used in Compact 3x4 mode.
 * Pressing the same key within [timeoutMs] replaces the previous character
 * with the next character in the key's cycle list.
 */
class MultiTapEngine(
    private val timeoutMs: Long = 750L
) {
    private var lastKeyId: String? = null
    private var lastTimestampMs: Long = 0L
    private var currentIndex: Int = 0

    data class TapResult(
        val textToCommit: String,
        val replacePreviousChar: Boolean
    )

    fun onTap(keyId: String, cycleChars: List<String>, nowMs: Long): TapResult? {
        if (cycleChars.isEmpty()) return null

        val isSameKeyWithinWindow =
            lastKeyId == keyId && (nowMs - lastTimestampMs) <= timeoutMs

        val replacePrevious: Boolean
        if (isSameKeyWithinWindow) {
            currentIndex = (currentIndex + 1) % cycleChars.size
            replacePrevious = true
        } else {
            currentIndex = 0
            replacePrevious = false
        }

        lastKeyId = keyId
        lastTimestampMs = nowMs

        return TapResult(
            textToCommit = cycleChars[currentIndex],
            replacePreviousChar = replacePrevious
        )
    }

    fun reset() {
        lastKeyId = null
        lastTimestampMs = 0L
        currentIndex = 0
    }
}
