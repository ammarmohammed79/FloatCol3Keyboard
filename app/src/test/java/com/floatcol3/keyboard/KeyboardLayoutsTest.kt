package com.floatcol3.keyboard

import com.floatcol3.keyboard.model.ArabicOrder
import com.floatcol3.keyboard.model.CustomKeyOverride
import com.floatcol3.keyboard.model.KeyAction
import com.floatcol3.keyboard.model.KeyShape
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.KeyboardLayouts
import com.floatcol3.keyboard.model.KeyboardTheme
import com.floatcol3.keyboard.model.LayoutMode
import com.floatcol3.keyboard.model.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutsTest {

    @Test
    fun everyRowInEveryModeStrictlyHasThreeColumns() {
        for (lang in KeyboardLanguage.entries) {
            for (mode in LayoutMode.entries) {
                for (order in ArabicOrder.entries) {
                    for (symbols in listOf(false, true)) {
                        for (symPage in if (symbols) listOf(0, 1) else listOf(0)) {
                            for (shift in ShiftState.entries) {
                                val rows = KeyboardLayouts.buildRows(lang, mode, symbols, shift, order, symbolsPage = symPage)
                                assertTrue("Layout must not be empty", rows.isNotEmpty())
                                rows.forEachIndexed { idx, row ->
                                    assertEquals(
                                        "Expected 3 columns at row $idx for $lang/$mode/$order/sym=$symbols/page=$symPage/shift=$shift",
                                        KeyboardLayouts.COLUMNS,
                                        row.size
                                    )
                                }
                                if (symbols) {
                                    val hasPageToggle = rows.flatten().any { it.action == KeyAction.TOGGLE_SYMBOLS_PAGE }
                                    assertTrue("Symbols page $symPage must contain TOGGLE_SYMBOLS_PAGE key", hasPageToggle)
                                }
                                val actionRow = rows.last()
                                assertEquals(KeyAction.BACKSPACE, actionRow[0].action)
                                assertEquals(KeyAction.SPACE, actionRow[1].action)
                                assertEquals(KeyAction.ENTER, actionRow[2].action)
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun englishDirectCoversAll26LettersAndRespectsShift() {
        val lowerRows = KeyboardLayouts.buildRows(
            KeyboardLanguage.ENGLISH,
            LayoutMode.DIRECT_3COL,
            symbolsActive = false,
            shiftState = ShiftState.OFF
        )
        val lowerChars = lowerRows.dropLast(1).flatten()
            .filter { it.action == KeyAction.CHARACTER }
            .map { it.output }
            .toSet()

        assertEquals(('a'..'z').map { it.toString() }.toSet(), lowerChars)

        val upperRows = KeyboardLayouts.buildRows(
            KeyboardLanguage.ENGLISH,
            LayoutMode.DIRECT_3COL,
            symbolsActive = false,
            shiftState = ShiftState.CAPS_LOCK
        )
        val upperChars = upperRows.dropLast(1).flatten()
            .filter { it.action == KeyAction.CHARACTER }
            .map { it.output }
            .toSet()

        assertEquals(('A'..'Z').map { it.toString() }.toSet(), upperChars)
    }

    @Test
    fun bothArabicOrdersCoverAll28StandardArabicLetters() {
        val expected28 = listOf(
            "ا", "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر", "ز", "س", "ش", "ص",
            "ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ك", "ل", "م", "ن", "ه", "و", "ي"
        )
        for (order in ArabicOrder.entries) {
            val rows = KeyboardLayouts.buildRows(
                KeyboardLanguage.ARABIC,
                LayoutMode.DIRECT_3COL,
                symbolsActive = false,
                shiftState = ShiftState.OFF,
                arabicOrder = order
            )
            val outputs = rows.dropLast(1).flatten().map { it.output }.toSet()
            for (letter in expected28) {
                assertTrue("Missing Arabic letter $letter in $order", letter in outputs)
            }
        }
    }

    @Test
    fun customKeyOverridesReplaceAndClearSecondaryVariants() {
        val overrides = mapOf(
            "ar_dot" to CustomKeyOverride(
                label = "😊",
                output = "😊",
                longPressVariants = listOf("❤️", "👍", "🔥")
            ),
            // Add secondary chars to a key that had none by default
            "ar_r" to CustomKeyOverride(
                label = "ر",
                output = "ر",
                longPressVariants = listOf("َ", "ُ", "ِ", "ّ")
            ),
            // Explicitly clear secondary chars on a key that originally had defaults
            "ar_a" to CustomKeyOverride(
                label = "ا",
                output = "ا",
                longPressVariants = emptyList()
            )
        )
        val rows = KeyboardLayouts.buildRows(
            KeyboardLanguage.ARABIC,
            LayoutMode.DIRECT_3COL,
            symbolsActive = false,
            shiftState = ShiftState.OFF,
            customKeys = overrides
        )
        val all = rows.flatten()

        val dotKey = all.first { it.id == "ar_dot" }
        assertEquals("😊", dotKey.label)
        assertEquals("😊", dotKey.output)
        assertEquals(listOf("❤️", "👍", "🔥"), dotKey.longPressVariants)

        val rKey = all.first { it.id == "ar_r" }
        assertEquals("ر", rKey.label)
        assertEquals(listOf("َ", "ُ", "ِ", "ّ"), rKey.longPressVariants)
        assertEquals("َُِ", rKey.subLabel)

        val aKey = all.first { it.id == "ar_a" }
        assertEquals("ا", aKey.label)
        assertTrue("Cleared secondary variants must stay empty", aKey.longPressVariants.isEmpty())
        assertEquals(null, aKey.subLabel)
    }

    @Test
    fun seventeenThemesAndFiveKeyShapesAreUniqueAndResolvable() {
        assertEquals(17, KeyboardTheme.entries.size)
        assertEquals(17, KeyboardTheme.entries.map { it.key }.toSet().size)
        val builtInLightCount = KeyboardTheme.entries.count { it != KeyboardTheme.CUSTOM && it.isLight }
        val builtInDarkCount = KeyboardTheme.entries.count { it != KeyboardTheme.CUSTOM && !it.isLight }
        assertEquals(8, builtInLightCount)
        assertEquals(8, builtInDarkCount)
        for (t in KeyboardTheme.entries) {
            assertEquals(t, KeyboardTheme.fromKey(t.key))
        }

        val customLight = com.floatcol3.keyboard.model.KeyboardSettings(
            theme = KeyboardTheme.CUSTOM,
            customKeyColor = 0xFFFFFFFF.toInt()
        ).resolvePalette()
        assertEquals(0xFF0F172A.toInt(), customLight.keyText)

        val customDark = com.floatcol3.keyboard.model.KeyboardSettings(
            theme = KeyboardTheme.CUSTOM,
            customKeyColor = 0xFF111827.toInt()
        ).resolvePalette()
        assertEquals(0xFFF8FAFC.toInt(), customDark.keyText)

        assertEquals(5, KeyShape.entries.size)
        for (s in KeyShape.entries) {
            assertEquals(s, KeyShape.fromKey(s.key))
        }
    }

    @Test
    fun easternArabicNumeralsSwitchCorrectlyForRtlAndLatin() {
        val arEastern = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.ARABIC,
            mode = LayoutMode.DIRECT_3COL,
            symbolsActive = true,
            shiftState = ShiftState.OFF,
            useEasternArabicNumerals = true
        ).flatten()
        assertEquals("١", arEastern.first { it.id == "sym_1" }.output)
        assertEquals("٠", arEastern.first { it.id == "sym_0" }.output)
        assertTrue(arEastern.first { it.id == "sym_1" }.longPressVariants.contains("1"))

        val enStillWestern = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.ENGLISH,
            mode = LayoutMode.DIRECT_3COL,
            symbolsActive = true,
            shiftState = ShiftState.OFF,
            useEasternArabicNumerals = true
        ).flatten()
        assertEquals("1", enStillWestern.first { it.id == "sym_1" }.output)
        assertEquals("0", enStillWestern.first { it.id == "sym_0" }.output)
    }
}
