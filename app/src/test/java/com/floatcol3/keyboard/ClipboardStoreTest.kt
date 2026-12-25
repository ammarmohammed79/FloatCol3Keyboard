package com.floatcol3.keyboard

import com.floatcol3.keyboard.engine.ClipboardStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardStoreTest {

    @Test
    fun pinsStayAtTopAndSurviveClearUnpinned() {
        val store = ClipboardStore(maxUnpinned = 3)
        store.addClip("first@example.com", 100L)
        store.addClip("second note", 200L)
        store.addClip("third note", 300L)

        val firstId = store.getAllSorted().first { it.text == "first@example.com" }.id
        assertTrue(store.togglePin(firstId))

        // Pinned item floats to top even with older timestamp
        assertEquals("first@example.com", store.getAllSorted().first().text)

        store.clearUnpinned()
        val remaining = store.getAllSorted()
        assertEquals(1, remaining.size)
        assertEquals("first@example.com", remaining.first().text)
    }

    @Test
    fun trimsOldestUnpinnedBeyondLimit() {
        val store = ClipboardStore(maxUnpinned = 2)
        store.addClip("one", 1L)
        store.addClip("two", 2L)
        store.addClip("three", 3L)

        val texts = store.getAllSorted().map { it.text }
        assertEquals(listOf("three", "two"), texts)
    }
}
