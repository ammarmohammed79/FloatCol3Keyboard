package com.floatcol3.keyboard

import com.floatcol3.keyboard.engine.WordSuggestionEngine
import com.floatcol3.keyboard.model.KeyboardLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordSuggestionEngineTest {

    @Test
    fun suggestsArabicAndEnglishMatchesAndLearnsUserWords() {
        val engine = WordSuggestionEngine()

        val enMatches = engine.suggest("key", KeyboardLanguage.ENGLISH)
        assertTrue("Expected 'keyboard' in suggestions", "keyboard" in enMatches)

        val arMatches = engine.suggest("مر", KeyboardLanguage.ARABIC)
        assertTrue("Expected 'مرحبا' in suggestions", "مرحبا" in arMatches)

        engine.learnWord("FloatCol")
        engine.learnWord("FloatCol")
        val learned = engine.suggest("Flo", KeyboardLanguage.ENGLISH)
        assertEquals("FloatCol", learned.firstOrNull())
    }

    @Test
    fun extractsCurrentTrailingWordBeforeCursor() {
        val engine = WordSuggestionEngine()
        assertEquals("hello", engine.extractCurrentWord("say hello"))
        assertEquals("", engine.extractCurrentWord("say hello "))
        assertEquals("مرحبا", engine.extractCurrentWord("اهلا مرحبا"))
    }
}
