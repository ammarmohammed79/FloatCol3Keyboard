package com.floatcol3.keyboard

import com.floatcol3.keyboard.engine.SmartTypingHelper
import com.floatcol3.keyboard.engine.TypingSpeedTracker
import com.floatcol3.keyboard.model.KeyboardLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartTypingHelperTest {

    @Test
    fun autoCapsTriggersForLatinStartNewlineAndSentenceEnd() {
        assertTrue(SmartTypingHelper.shouldAutoCapitalize("", KeyboardLanguage.ENGLISH))
        assertTrue(SmartTypingHelper.shouldAutoCapitalize(null, KeyboardLanguage.FRENCH))
        assertTrue(SmartTypingHelper.shouldAutoCapitalize("Hello\n", KeyboardLanguage.ENGLISH))
        assertTrue(SmartTypingHelper.shouldAutoCapitalize("Hello world. ", KeyboardLanguage.ENGLISH))
        assertTrue(SmartTypingHelper.shouldAutoCapitalize("Wow! ", KeyboardLanguage.TURKISH))
        assertTrue(SmartTypingHelper.shouldAutoCapitalize("Ready? ", KeyboardLanguage.ENGLISH))

        assertFalse(SmartTypingHelper.shouldAutoCapitalize("Hello ", KeyboardLanguage.ENGLISH))
        assertFalse(SmartTypingHelper.shouldAutoCapitalize("Hello", KeyboardLanguage.ENGLISH))
        assertFalse(SmartTypingHelper.shouldAutoCapitalize("Hello. ", KeyboardLanguage.ARABIC))
        assertFalse(SmartTypingHelper.shouldAutoCapitalize("", KeyboardLanguage.KURDISH))
        assertFalse(SmartTypingHelper.shouldAutoCapitalize("", KeyboardLanguage.PERSIAN))
    }

    @Test
    fun doubleSpacePeriodConvertsWithinWindowAfterWord() {
        assertTrue(SmartTypingHelper.shouldConvertDoubleSpaceToPeriod("hello ", lastSpaceMs = 1000L, nowMs = 1250L))
        assertTrue(SmartTypingHelper.shouldConvertDoubleSpaceToPeriod("مرحبا ", lastSpaceMs = 1000L, nowMs = 1400L))

        // Too slow
        assertFalse(SmartTypingHelper.shouldConvertDoubleSpaceToPeriod("hello ", lastSpaceMs = 1000L, nowMs = 1700L))
        // Already punctuation before space
        assertFalse(SmartTypingHelper.shouldConvertDoubleSpaceToPeriod("hello. ", lastSpaceMs = 1000L, nowMs = 1200L))
        // Two spaces already
        assertFalse(SmartTypingHelper.shouldConvertDoubleSpaceToPeriod("hello  ", lastSpaceMs = 1000L, nowMs = 1200L))
        // No previous space timestamp
        assertFalse(SmartTypingHelper.shouldConvertDoubleSpaceToPeriod("hello ", lastSpaceMs = 0L, nowMs = 1200L))
    }

    @Test
    fun typingSpeedTrackerComputesPositiveWpmAfterThreeWords() {
        val tracker = TypingSpeedTracker()
        assertEquals(0, tracker.recordWord(10_000L))
        assertEquals(0, tracker.recordWord(11_000L))
        val wpm3 = tracker.recordWord(12_000L)
        assertTrue("Expected positive WPM after 3 words, got $wpm3", wpm3 > 0)

        val wpm6 = tracker.recordWord(15_000L)
        assertTrue("Expected WPM <= 220, got $wpm6", wpm6 in 1..220)
    }
}
