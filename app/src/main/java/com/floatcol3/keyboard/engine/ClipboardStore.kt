package com.floatcol3.keyboard.engine

/**
 * Manages recent and pinned clipboard entries for quick 1-tap pasting
 * inside the floating keyboard's 3-column clipboard drawer.
 */
class ClipboardStore(
    initialItems: List<ClipItem> = emptyList(),
    private val maxUnpinned: Int = 15
) {
    data class ClipItem(
        val id: String,
        val text: String,
        val pinned: Boolean = false,
        val timestampMs: Long = 0L
    )

    private val items: MutableList<ClipItem> = initialItems.toMutableList()

    fun addClip(rawText: String, nowMs: Long): Boolean {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 1000) return false

        val existingIndex = items.indexOfFirst { it.text == text }
        if (existingIndex >= 0) {
            val existing = items.removeAt(existingIndex)
            items.add(0, existing.copy(timestampMs = nowMs))
            return true
        }

        val id = "clip_${nowMs}_${text.hashCode()}"
        items.add(0, ClipItem(id = id, text = text, pinned = false, timestampMs = nowMs))
        trimUnpinned()
        return true
    }

    fun togglePin(id: String): Boolean {
        val idx = items.indexOfFirst { it.id == id }
        if (idx < 0) return false
        val item = items[idx]
        items[idx] = item.copy(pinned = !item.pinned)
        trimUnpinned()
        return true
    }

    fun remove(id: String): Boolean = items.removeAll { it.id == id }

    fun clearUnpinned() {
        items.removeAll { !it.pinned }
    }

    fun getAllSorted(): List<ClipItem> =
        items.sortedWith(compareByDescending<ClipItem> { it.pinned }.thenByDescending { it.timestampMs })

    fun replaceAll(newItems: List<ClipItem>) {
        items.clear()
        items.addAll(newItems)
        trimUnpinned()
    }

    private fun trimUnpinned() {
        val unpinned = items.filter { !it.pinned }.sortedByDescending { it.timestampMs }
        if (unpinned.size > maxUnpinned) {
            val toRemove = unpinned.drop(maxUnpinned).map { it.id }.toSet()
            items.removeAll { it.id in toRemove }
        }
    }
}
