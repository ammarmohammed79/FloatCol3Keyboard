package com.floatcol3.keyboard

import com.floatcol3.keyboard.engine.MultiTapEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiTapEngineTest {

    @Test
    fun cyclesWithinTimeoutAndWrapsAround() {
        val engine = MultiTapEngine(timeoutMs = 750L)
        val chars = listOf("ا", "ب", "ت")

        val t1 = engine.onTap("ar_c1", chars, nowMs = 1000L)
        assertNotNull(t1)
        assertEquals("ا", t1!!.textToCommit)
        assertFalse(t1.replacePreviousChar)

        val t2 = engine.onTap("ar_c1", chars, nowMs = 1300L)
        assertEquals("ب", t2!!.textToCommit)
        assertTrue(t2.replacePreviousChar)

        val t3 = engine.onTap("ar_c1", chars, nowMs = 1600L)
        assertEquals("ت", t3!!.textToCommit)
        assertTrue(t3.replacePreviousChar)

        val t4 = engine.onTap("ar_c1", chars, nowMs = 1900L)
        assertEquals("ا", t4!!.textToCommit)
        assertTrue(t4.replacePreviousChar)
    }

    @Test
    fun commitsNewCharacterAfterTimeoutOrKeySwitch() {
        val engine = MultiTapEngine(timeoutMs = 750L)
        val charsA = listOf("a", "b", "c")
        val charsD = listOf("d", "e", "f")

        val t1 = engine.onTap("k2", charsA, nowMs = 1000L)!!
        assertEquals("a", t1.textToCommit)
        assertFalse(t1.replacePreviousChar)

        // After timeout -> starts new character without replacing
        val t2 = engine.onTap("k2", charsA, nowMs = 2000L)!!
        assertEquals("a", t2.textToCommit)
        assertFalse(t2.replacePreviousChar)

        // Switching to another key immediately -> starts new character without replacing
        val t3 = engine.onTap("k3", charsD, nowMs = 2100L)!!
        assertEquals("d", t3.textToCommit)
        assertFalse(t3.replacePreviousChar)
    }
}
