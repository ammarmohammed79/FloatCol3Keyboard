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
    fun eighteenThemesAndFiveKeyShapesAreUniqueAndResolvable() {
        assertEquals(18, KeyboardTheme.entries.size)
        assertEquals(18, KeyboardTheme.entries.map { it.key }.toSet().size)
        val builtIn = KeyboardTheme.entries.filter { it != KeyboardTheme.CUSTOM && it != KeyboardTheme.DYNAMIC }
        val builtInLightCount = builtIn.count { it.isLight }
        val builtInDarkCount = builtIn.count { !it.isLight }
        assertEquals(8, builtInLightCount)
        assertEquals(8, builtInDarkCount)
        for (t in KeyboardTheme.entries) {
            assertEquals(t, KeyboardTheme.fromKey(t.key))
        }

        // Verify Solid Colour System (opaque surfaces), Surface Hierarchy, and WCAG AA+ (>= 4.5) contrast
        for (t in builtIn) {
            val p = t.palette
            assertEquals("Solid panelBg alpha must be 0xFF for $t", 0xFF, (p.panelBg ushr 24) and 0xFF)
            assertTrue("Surface hierarchy requires distinct panelBg and keyNormalBg for $t", p.panelBg != p.keyNormalBg)
            val keyContrast = com.floatcol3.keyboard.model.KeyboardSettings.contrastRatio(p.keyText, p.keyNormalBg)
            assertTrue("Key text contrast ($keyContrast) < 4.5 for $t", keyContrast >= 4.5)
            val accentContrast = com.floatcol3.keyboard.model.KeyboardSettings.contrastRatio(p.accentText, p.keyAccentBg)
            assertTrue("Accent text contrast ($accentContrast) < 4.5 for $t", accentContrast >= 4.5)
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

        // Hebrew is RTL but uses Western digits; Urdu & Pashto use Eastern Arabic numerals when enabled
        val heStillWestern = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.HEBREW,
            mode = LayoutMode.DIRECT_3COL,
            symbolsActive = true,
            shiftState = ShiftState.OFF,
            useEasternArabicNumerals = true
        ).flatten()
        assertEquals("1", heStillWestern.first { it.id == "sym_1" }.output)

        val urEastern = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.URDU,
            mode = LayoutMode.DIRECT_3COL,
            symbolsActive = true,
            shiftState = ShiftState.OFF,
            useEasternArabicNumerals = true
        ).flatten()
        assertEquals("١", urEastern.first { it.id == "sym_1" }.output)
    }

    @Test
    fun all28LanguagesHaveUniqueIdsValidMetadataAndNonEmptyDirectAndCompactRows() {
        assertEquals(28, KeyboardLanguage.entries.size)
        for (lang in KeyboardLanguage.entries) {
            assertTrue("Badge blank for $lang", lang.badge.isNotBlank())
            assertTrue("Speech locale blank for $lang", lang.speechLocale.isNotBlank())
            assertTrue("Space label blank for $lang", lang.spaceLabel.isNotBlank())
            assertTrue("Native name blank for $lang", lang.nativeName.isNotBlank())

            val directRows = KeyboardLayouts.buildRows(lang, LayoutMode.DIRECT_3COL, false, ShiftState.OFF)
            assertTrue("Direct rows too short for $lang", directRows.size >= 9)
            val directIds = directRows.flatten().map { it.id }
            assertEquals("Duplicate key IDs in Direct mode for $lang", directIds.size, directIds.toSet().size)

            val compactRows = KeyboardLayouts.buildRows(lang, LayoutMode.COMPACT_3X4, false, ShiftState.OFF)
            assertEquals("Compact mode must be 4 body rows + 1 action row for $lang", 5, compactRows.size)
        }
    }

    @Test
    fun koreanShiftActivatesTenseConsonantsAndCompoundVowels() {
        val base = KeyboardLayouts.buildRows(KeyboardLanguage.KOREAN, LayoutMode.DIRECT_3COL, false, ShiftState.OFF)
            .dropLast(1).flatten().map { it.output }.toSet()
        assertTrue("ㄱ" in base)
        assertTrue("ㅏ" in base)
        assertTrue("ㅐ" in base)

        val shifted = KeyboardLayouts.buildRows(KeyboardLanguage.KOREAN, LayoutMode.DIRECT_3COL, false, ShiftState.ONCE)
            .dropLast(1).flatten().map { it.output }.toSet()
        assertTrue("ㄲ" in shifted)
        assertTrue("ㄸ" in shifted)
        assertTrue("ㅃ" in shifted)
        assertTrue("ㅆ" in shifted)
        assertTrue("ㅉ" in shifted)
        assertTrue("ㅒ" in shifted)
        assertTrue("ㅖ" in shifted)
    }

    @Test
    fun floatingSuggestionsModesComputeCorrectLimits() {
        val none = com.floatcol3.keyboard.model.KeyboardSettings(
            suggestionsEnabled = false,
            suggestionsFloatingBarEnabled = false,
            suggestionsFloatingPanelEnabled = false
        )
        assertEquals(false, none.anySuggestionsEnabled())
        assertEquals(0, none.maxSuggestionCount())

        val inlineOnly = none.copy(suggestionsEnabled = true)
        assertTrue(inlineOnly.anySuggestionsEnabled())
        assertEquals(3, inlineOnly.maxSuggestionCount())

        val floatingBar = none.copy(suggestionsFloatingBarEnabled = true)
        assertTrue(floatingBar.anySuggestionsEnabled())
        assertEquals(6, floatingBar.maxSuggestionCount())

        val floatingPanel = none.copy(suggestionsFloatingPanelEnabled = true)
        assertTrue(floatingPanel.anySuggestionsEnabled())
        assertEquals(9, floatingPanel.maxSuggestionCount())

        val engine = com.floatcol3.keyboard.engine.WordSuggestionEngine()
        assertEquals(9, engine.suggest("", KeyboardLanguage.ARABIC, limit = 9).size)
        assertEquals(6, engine.suggest("", KeyboardLanguage.ENGLISH, limit = 6).size)
    }
}
