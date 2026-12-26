package com.floatcol3.keyboard

import com.floatcol3.keyboard.engine.TextShortcutEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TextShortcutEngineTest {

    private val shortcuts = mapOf(
        "@@" to "user@example.com",
        "سل" to "السلام عليكم ورحمة الله وبركاته",
        "omw" to "On my way!"
    )

    @Test
    fun findsExactMatchForSymbolsArabicAndLatinCaseInsensitive() {
        val m1 = TextShortcutEngine.findExactMatch("my email is @@", shortcuts)
        assertNotNull(m1)
        assertEquals("@@", m1!!.trigger)
        assertEquals("user@example.com", m1.expansion)

        val m2 = TextShortcutEngine.findExactMatch("سل", shortcuts)
        assertEquals("السلام عليكم ورحمة الله وبركاته", m2!!.expansion)

        val m3 = TextShortcutEngine.findExactMatch("Hey OMW", shortcuts)
        assertEquals("On my way!", m3!!.expansion)

        assertNull(TextShortcutEngine.findExactMatch("hello ", shortcuts))
    }

    @Test
    fun suggestsMatchingPrefixExpansions() {
        val suggestions = TextShortcutEngine.findPrefixSuggestions("om", shortcuts)
        assertEquals(listOf("On my way!"), suggestions)
    }
}
