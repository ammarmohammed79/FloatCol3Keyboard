package com.floatcol3.keyboard

import com.floatcol3.keyboard.ime.ImeSwitchHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImeSwitchHelperTest {

    private val ourPkg = "com.floatcol3.keyboard"
    private val ourIme = "com.floatcol3.keyboard/.ime.FloatCol3InputMethodService"
    private val gboard = "com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME"
    private val samsung = "com.samsung.android.honeyboard/.service.HoneyBoardService"

    @Test
    fun detectsOurImeIdCorrectly() {
        assertTrue(ImeSwitchHelper.isOurImeId(ourIme, ourPkg))
        assertFalse(ImeSwitchHelper.isOurImeId(gboard, ourPkg))
        assertFalse(ImeSwitchHelper.isOurImeId("", ourPkg))
    }

    @Test
    fun prefersSavedPreviousKeyboardWhenStillEnabled() {
        val chosen = ImeSwitchHelper.selectPreviousImeCandidate(
            currentImeId = ourIme,
            savedPreviousId = samsung,
            enabledImeIds = listOf(gboard, samsung, ourIme),
            ourPackageName = ourPkg
        )
        assertEquals(samsung, chosen)
    }

    @Test
    fun fallsBackToAnotherEnabledKeyboardIfSavedPreviousWasDisabled() {
        val chosen = ImeSwitchHelper.selectPreviousImeCandidate(
            currentImeId = ourIme,
            savedPreviousId = "com.removed.kb/.RemovedIme",
            enabledImeIds = listOf(gboard, ourIme),
            ourPackageName = ourPkg
        )
        assertEquals(gboard, chosen)
    }

    @Test
    fun returnsNullWhenOnlyOurKeyboardIsEnabled() {
        val chosen = ImeSwitchHelper.selectPreviousImeCandidate(
            currentImeId = ourIme,
            savedPreviousId = "",
            enabledImeIds = listOf(ourIme),
            ourPackageName = ourPkg
        )
        assertNull(chosen)
    }

    @Test
    fun normalizesShortAndFullImeIds() {
        val fullOurIme = "com.floatcol3.keyboard/com.floatcol3.keyboard.ime.FloatCol3InputMethodService"
        assertTrue(ImeSwitchHelper.isSameImeId(ourIme, fullOurIme))
        assertEquals(fullOurIme, ImeSwitchHelper.normalizeImeId(ourIme))

        val samsungShort = "com.samsung.android.honeyboard/.service.HoneyBoardService"
        val samsungFull = "com.samsung.android.honeyboard/com.samsung.android.honeyboard.service.HoneyBoardService"
        assertTrue(ImeSwitchHelper.isSameImeId(samsungShort, samsungFull))
        val chosen = ImeSwitchHelper.selectPreviousImeCandidate(
            currentImeId = ourIme,
            savedPreviousId = samsungFull,
            enabledImeIds = listOf(gboard, samsungShort, ourIme),
            ourPackageName = ourPkg
        )
        assertEquals(samsungShort, chosen)
    }
}
