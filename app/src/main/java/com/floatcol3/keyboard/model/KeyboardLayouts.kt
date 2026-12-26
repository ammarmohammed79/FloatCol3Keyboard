package com.floatcol3.keyboard.model

/**
 * Defines all keyboard pages using a strict 3-column vertical layout across
 * Arabic, English, Kurdish (Sorani), Persian (Farsi), Turkish, French, and Symbols.
 * Every row contains exactly [COLUMNS] (3) keys.
 */
object KeyboardLayouts {

    const val COLUMNS = 3

    fun buildRows(
        language: KeyboardLanguage,
        mode: LayoutMode,
        symbolsActive: Boolean,
        shiftState: ShiftState,
        arabicOrder: ArabicOrder = ArabicOrder.ALPHABETICAL,
        customKeys: Map<String, CustomKeyOverride> = emptyMap(),
        symbolsPage: Int = 0,
        useEasternArabicNumerals: Boolean = false
    ): List<List<KeySpec>> {
        val bodyRows = when {
            symbolsActive -> if (symbolsPage == 1) {
                buildSymbolsPage2Rows(language, useEasternArabicNumerals)
            } else {
                buildSymbolsRows(language, useEasternArabicNumerals)
            }
            mode == LayoutMode.DIRECT_3COL -> when (language) {
                KeyboardLanguage.ARABIC ->
                    if (arabicOrder == ArabicOrder.FREQUENCY) buildArabicFrequencyRows() else buildArabicDirectRows()
                KeyboardLanguage.ENGLISH -> buildEnglishDirectRows(shiftState)
                KeyboardLanguage.KURDISH -> buildKurdishDirectRows()
                KeyboardLanguage.PERSIAN -> buildPersianDirectRows()
                KeyboardLanguage.TURKISH -> buildTurkishDirectRows(shiftState)
                KeyboardLanguage.FRENCH -> buildFrenchDirectRows(shiftState)
            }
            else -> when (language) {
                KeyboardLanguage.ARABIC -> buildArabicCompactRows()
                KeyboardLanguage.KURDISH -> buildKurdishCompactRows()
                KeyboardLanguage.PERSIAN -> buildPersianCompactRows()
                KeyboardLanguage.ENGLISH, KeyboardLanguage.TURKISH, KeyboardLanguage.FRENCH ->
                    buildEnglishCompactRows(shiftState)
            }
        }
        return bodyRows.map { row ->
            row.map { key ->
                val updated = applyOverride(key, customKeys[key.id])
                if (updated.action == KeyAction.CHARACTER && updated.subLabel == null && updated.longPressVariants.isNotEmpty()) {
                    updated.copy(subLabel = updated.longPressVariants.take(3).joinToString(""))
                } else {
                    updated
                }
            }
        } + listOf(buildActionRow(language))
    }

    private fun applyOverride(key: KeySpec, override: CustomKeyOverride?): KeySpec {
        if (override == null) return key
        val effectiveLabel = override.label.ifBlank { key.label }
        val effectiveOutput = override.output.ifBlank { key.output }
        return when (key.action) {
            KeyAction.CHARACTER -> {
                val variants = override.longPressVariants ?: key.longPressVariants
                val sub = if (override.longPressVariants != null) {
                    variants.take(3).joinToString("").ifEmpty { null }
                } else {
                    key.subLabel
                }
                key.copy(
                    label = effectiveLabel,
                    output = effectiveOutput,
                    longPressVariants = variants,
                    subLabel = sub
                )
            }
            KeyAction.MULTI_TAP -> {
                val chars = when {
                    override.longPressVariants != null && override.longPressVariants.isNotEmpty() ->
                        override.longPressVariants
                    override.output.isNotBlank() ->
                        override.output.split(Regex("\\s+")).filter { it.isNotBlank() }
                            .ifEmpty { key.cycleChars }
                    else -> key.cycleChars
                }
                key.copy(
                    label = effectiveLabel,
                    cycleChars = chars,
                    longPressVariants = chars
                )
            }
            else -> key
        }
    }

    private fun buildArabicDirectRows(): List<List<KeySpec>> = listOf(
        row(
            key("ar_t", "ت", variants = listOf("ة", "ث")),
            key("ar_b", "ب", variants = listOf("پ")),
            key("ar_a", "ا", sub = "أإآ", variants = listOf("أ", "إ", "آ", "ء", "ٱ"))
        ),
        row(key("ar_ha", "ح"), key("ar_j", "ج", variants = listOf("چ")), key("ar_th", "ث")),
        row(key("ar_dh", "ذ"), key("ar_d", "د"), key("ar_kh", "خ")),
        row(key("ar_s", "س"), key("ar_z", "ز", variants = listOf("ژ")), key("ar_r", "ر")),
        row(key("ar_dd", "ض"), key("ar_ss", "ص"), key("ar_sh", "ش")),
        row(key("ar_ain", "ع"), key("ar_zz", "ظ"), key("ar_tt", "ط")),
        row(key("ar_q", "ق"), key("ar_f", "ف", variants = listOf("ڤ")), key("ar_gh", "غ")),
        row(
            key("ar_m", "م"),
            key("ar_l", "ل", sub = "لا", variants = listOf("لا", "لأ", "لإ", "لآ")),
            key("ar_k", "ك", variants = listOf("گ"))
        ),
        row(
            key("ar_w", "و", sub = "ؤ", variants = listOf("ؤ")),
            key("ar_h", "ه", sub = "ة", variants = listOf("ة")),
            key("ar_n", "ن")
        ),
        row(
            key("ar_dot", "،", sub = ".؟", variants = listOf(".", "؟", "!", ":", "؛")),
            key("ar_tm", "ة", sub = "ىء", variants = listOf("ى", "ئ", "ء", "ؤ")),
            key("ar_y", "ي", sub = "ىئ", variants = listOf("ى", "ئ", "ء"))
        )
    )

    private fun buildArabicFrequencyRows(): List<List<KeySpec>> = listOf(
        row(
            key("ar_y", "ي", sub = "ىئ", variants = listOf("ى", "ئ", "ء")),
            key("ar_l", "ل", sub = "لا", variants = listOf("لا", "لأ", "لإ", "لآ")),
            key("ar_a", "ا", sub = "أإآ", variants = listOf("أ", "إ", "آ", "ء", "ٱ"))
        ),
        row(key("ar_w", "و", sub = "ؤ", variants = listOf("ؤ")), key("ar_n", "ن"), key("ar_m", "م")),
        row(key("ar_h", "ه", sub = "ة", variants = listOf("ة")), key("ar_t", "ت", variants = listOf("ة", "ث")), key("ar_r", "ر")),
        row(key("ar_ain", "ع"), key("ar_d", "د"), key("ar_b", "ب", variants = listOf("پ"))),
        row(key("ar_k", "ك", variants = listOf("گ")), key("ar_f", "ف", variants = listOf("ڤ")), key("ar_s", "س")),
        row(key("ar_ha", "ح"), key("ar_tm", "ة", sub = "ىء", variants = listOf("ى", "ئ", "ء", "ؤ")), key("ar_q", "ق")),
        row(key("ar_sh", "ش"), key("ar_j", "ج", variants = listOf("چ")), key("ar_kh", "خ")),
        row(key("ar_tt", "ط"), key("ar_dd", "ض"), key("ar_ss", "ص")),
        row(key("ar_gh", "غ"), key("ar_dh", "ذ"), key("ar_z", "ز", variants = listOf("ژ"))),
        row(key("ar_dot", "،", sub = ".؟", variants = listOf(".", "؟", "!", ":", "؛")), key("ar_zz", "ظ"), key("ar_th", "ث"))
    )

    /**
     * Central Kurdish (Sorani) 3-Column Direct Layout (11 rows x 3 columns = 33 keys).
     */
    private fun buildKurdishDirectRows(): List<List<KeySpec>> = listOf(
        row(key("ku_p", "پ"), key("ku_b", "ب"), key("ku_a", "ا", variants = listOf("ئ", "آ"))),
        row(key("ku_ch", "چ"), key("ku_j", "ج"), key("ku_t", "ت")),
        row(key("ku_d", "د"), key("ku_kh", "خ"), key("ku_ha", "ح")),
        row(key("ku_z", "ز", variants = listOf("ژ")), key("ku_rr", "ڕ"), key("ku_r", "ر")),
        row(key("ku_sh", "ش"), key("ku_s", "س"), key("ku_zh", "ژ")),
        row(key("ku_f", "ف", variants = listOf("ڤ")), key("ku_gh", "غ"), key("ku_ain", "ع")),
        row(key("ku_k", "ک"), key("ku_q", "ق"), key("ku_v", "ڤ")),
        row(key("ku_ll", "ڵ"), key("ku_l", "ل"), key("ku_g", "گ")),
        row(key("ku_h", "ه"), key("ku_n", "ن"), key("ku_m", "م")),
        row(key("ku_o", "ۆ"), key("ku_w", "و", variants = listOf("وو", "ۆ")), key("ku_ae", "ە")),
        row(key("ku_dot", "،", variants = listOf(".", "؟", "!")), key("ku_ee", "ێ", variants = listOf("ئ")), key("ku_y", "ی", variants = listOf("ێ", "ئ")))
    )

    /**
     * Persian (Farsi) 3-Column Direct Layout (11 rows x 3 columns = 33 keys).
     */
    private fun buildPersianDirectRows(): List<List<KeySpec>> = listOf(
        row(key("fa_p", "پ"), key("fa_b", "ب"), key("fa_a", "ا", variants = listOf("آ", "أ", "ئ", "ء"))),
        row(key("fa_j", "ج"), key("fa_th", "ث"), key("fa_t", "ت")),
        row(key("fa_kh", "خ"), key("fa_ha", "ح"), key("fa_ch", "چ")),
        row(key("fa_r", "ر"), key("fa_dh", "ذ"), key("fa_d", "د")),
        row(key("fa_s", "س"), key("fa_zh", "ژ"), key("fa_z", "ز")),
        row(key("fa_dd", "ض"), key("fa_ss", "ص"), key("fa_sh", "ش")),
        row(key("fa_ain", "ع"), key("fa_zz", "ظ"), key("fa_tt", "ط")),
        row(key("fa_q", "ق"), key("fa_f", "ف"), key("fa_gh", "غ")),
        row(key("fa_l", "ل"), key("fa_g", "گ"), key("fa_k", "ک")),
        row(key("fa_w", "و", variants = listOf("ؤ")), key("fa_n", "ن"), key("fa_m", "م")),
        row(key("fa_dot", "،", variants = listOf(".", "؟", "!")), key("fa_y", "ی", variants = listOf("ئ", "ي")), key("fa_h", "ه", variants = listOf("ة")))
    )

    private fun buildEnglishDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(c: String, variants: List<String> = emptyList()): KeySpec {
            val out = if (upper) c.uppercase() else c.lowercase()
            return KeySpec(id = "en_$c", label = out, output = out, longPressVariants = variants)
        }
        return listOf(
            row(ch("a", listOf("@", "á", "à")), ch("b"), ch("c", listOf("ç"))),
            row(ch("d"), ch("e", listOf("é", "è", "€")), ch("f")),
            row(ch("g"), ch("h"), ch("i", listOf("í", "î"))),
            row(ch("j"), ch("k"), ch("l")),
            row(ch("m"), ch("n", listOf("ñ")), ch("o", listOf("ó", "ö"))),
            row(ch("p"), ch("q"), ch("r")),
            row(ch("s", listOf("$")), ch("t"), ch("u", listOf("ú", "ü"))),
            row(ch("v"), ch("w"), ch("x")),
            row(ch("y"), ch("z"), shiftKey("en_shift", shiftState))
        )
    }

    /**
     * Turkish 3-Column Direct Layout (10 rows x 3 columns = 30 keys including ç ğ ı ö ş ü).
     */
    private fun buildTurkishDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(id: String, lower: String, upperChar: String = lower.uppercase(), variants: List<String> = emptyList()): KeySpec {
            val out = if (upper) upperChar else lower
            return KeySpec(id = "tr_$id", label = out, output = out, longPressVariants = variants)
        }
        return listOf(
            row(ch("a", "a", variants = listOf("â")), ch("b", "b"), ch("c", "c", variants = listOf("ç"))),
            row(ch("cc", "ç"), ch("d", "d"), ch("e", "e")),
            row(ch("f", "f"), ch("g", "g"), ch("gg", "ğ")),
            row(ch("h", "h"), ch("ii", "ı", "I"), ch("i", "i", "İ")),
            row(ch("j", "j"), ch("k", "k"), ch("l", "l")),
            row(ch("m", "m"), ch("n", "n"), ch("o", "o")),
            row(ch("oo", "ö"), ch("p", "p"), ch("r", "r")),
            row(ch("s", "s"), ch("ss", "ş"), ch("t", "t")),
            row(ch("u", "u"), ch("uu", "ü"), ch("v", "v")),
            row(ch("y", "y"), ch("z", "z", variants = listOf("q", "w", "x")), shiftKey("tr_shift", shiftState))
        )
    }

    /**
     * French 3-Column Direct Layout with French accent long-press/flick-up defaults.
     */
    private fun buildFrenchDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(c: String, variants: List<String> = emptyList()): KeySpec {
            val out = if (upper) c.uppercase() else c.lowercase()
            val mappedVar = if (upper) variants.map { it.uppercase() } else variants
            return KeySpec(id = "fr_$c", label = out, output = out, longPressVariants = mappedVar)
        }
        return listOf(
            row(ch("a", listOf("à", "â", "æ")), ch("b"), ch("c", listOf("ç"))),
            row(ch("d"), ch("e", listOf("é", "è", "ê", "ë", "€")), ch("f")),
            row(ch("g"), ch("h"), ch("i", listOf("î", "ï"))),
            row(ch("j"), ch("k"), ch("l")),
            row(ch("m"), ch("n"), ch("o", listOf("ô", "œ"))),
            row(ch("p"), ch("q"), ch("r")),
            row(ch("s"), ch("t"), ch("u", listOf("ù", "û", "ü"))),
            row(ch("v"), ch("w"), ch("x")),
            row(ch("y", listOf("ÿ")), ch("z"), shiftKey("fr_shift", shiftState))
        )
    }

    private fun buildArabicCompactRows(): List<List<KeySpec>> = listOf(
        row(
            multi("ar_c3", "خ د ذ", listOf("خ", "د", "ذ")),
            multi("ar_c2", "ث ج ح", listOf("ث", "ج", "ح")),
            multi("ar_c1", "ا ب ت", listOf("ا", "ب", "ت", "أ", "إ", "آ", "ة"))
        ),
        row(
            multi("ar_c6", "ط ظ ع", listOf("ط", "ظ", "ع")),
            multi("ar_c5", "ش ص ض", listOf("ش", "ص", "ض")),
            multi("ar_c4", "ر ز س", listOf("ر", "ز", "س"))
        ),
        row(
            multi("ar_c9", "ن ه و", listOf("ن", "ه", "و", "ة", "ؤ")),
            multi("ar_c8", "ك ل م", listOf("ك", "ل", "م", "لا")),
            multi("ar_c7", "غ ف ق", listOf("غ", "ف", "ق"))
        ),
        row(
            KeySpec(id = "ar_c_sym", label = "١٢٣", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY),
            multi("ar_c11", "، . ؟", listOf("،", ".", "؟", "!", ":")),
            multi("ar_c10", "ي ى ئ", listOf("ي", "ى", "ئ", "ء", "ة"))
        )
    )

    private fun buildKurdishCompactRows(): List<List<KeySpec>> = listOf(
        row(
            multi("ku_c3", "ج چ ح خ", listOf("ج", "چ", "ح", "خ")),
            multi("ku_c2", "پ ت د", listOf("پ", "ت", "د")),
            multi("ku_c1", "ا ب ئ", listOf("ا", "ب", "ئ"))
        ),
        row(
            multi("ku_c6", "ع غ ف ڤ", listOf("ع", "غ", "ف", "ڤ")),
            multi("ku_c5", "س ش ژ", listOf("س", "ش", "ژ")),
            multi("ku_c4", "ر ڕ ز", listOf("ر", "ڕ", "ز"))
        ),
        row(
            multi("ku_c9", "م ن ه ە", listOf("م", "ن", "ه", "ە")),
            multi("ku_c8", "گ ل ڵ", listOf("گ", "ل", "ڵ")),
            multi("ku_c7", "ق ک", listOf("ق", "ک"))
        ),
        row(
            KeySpec(id = "ku_c_sym", label = "١٢٣", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY),
            multi("ku_c11", "و ۆ ، .", listOf("و", "ۆ", "،", ".", "؟")),
            multi("ku_c10", "ی ێ", listOf("ی", "ێ", "ئ"))
        )
    )

    private fun buildPersianCompactRows(): List<List<KeySpec>> = listOf(
        row(
            multi("fa_c3", "ج چ ح خ", listOf("ج", "چ", "ح", "خ")),
            multi("fa_c2", "ت ث د ذ", listOf("ت", "ث", "د", "ذ")),
            multi("fa_c1", "ا آ ب پ", listOf("ا", "آ", "ب", "پ"))
        ),
        row(
            multi("fa_c6", "ط ظ ع غ", listOf("ط", "ظ", "ع", "غ")),
            multi("fa_c5", "س ش ص ض", listOf("س", "ش", "ص", "ض")),
            multi("fa_c4", "ر ز ژ", listOf("ر", "ز", "ژ"))
        ),
        row(
            multi("fa_c9", "م ن و ه", listOf("م", "ن", "و", "ه")),
            multi("fa_c8", "ک گ ل", listOf("ک", "گ", "ل")),
            multi("fa_c7", "ف ق", listOf("ف", "ق"))
        ),
        row(
            KeySpec(id = "fa_c_sym", label = "١٢٣", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY),
            multi("fa_c11", "، . ؟", listOf("،", ".", "؟", "!")),
            multi("fa_c10", "ی ئ", listOf("ی", "ئ", "ء"))
        )
    )

    private fun buildEnglishCompactRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun t9(id: String, num: String, chars: List<String>): KeySpec {
            val mapped = chars.map { if (upper) it.uppercase() else it.lowercase() }
            return KeySpec(
                id = id,
                label = mapped.take(4).joinToString(""),
                subLabel = num,
                action = KeyAction.MULTI_TAP,
                cycleChars = mapped,
                longPressVariants = mapped + num
            )
        }
        return listOf(
            row(
                multi("en_c1", ".,?!", listOf(".", ",", "?", "!", "@", "-"), sub = "1"),
                t9("en_c2", "2", listOf("a", "b", "c")),
                t9("en_c3", "3", listOf("d", "e", "f"))
            ),
            row(
                t9("en_c4", "4", listOf("g", "h", "i")),
                t9("en_c5", "5", listOf("j", "k", "l")),
                t9("en_c6", "6", listOf("m", "n", "o"))
            ),
            row(
                t9("en_c7", "7", listOf("p", "q", "r", "s")),
                t9("en_c8", "8", listOf("t", "u", "v")),
                t9("en_c9", "9", listOf("w", "x", "y", "z"))
            ),
            row(
                shiftKey("en_c_shift", shiftState),
                multi("en_c0", "0@#", listOf("0", "@", "#", "_", "/", "+"), sub = "0"),
                KeySpec(id = "en_c_sym", label = "123", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY)
            )
        )
    }

    private fun buildSymbolsRows(language: KeyboardLanguage, useEasternArabicNumerals: Boolean): List<List<KeySpec>> {
        val comma = if (language.isRtlScript) "،" else ","
        val qmark = if (language.isRtlScript) "؟" else "?"
        val eastern = useEasternArabicNumerals && language.isRtlScript
        fun digitKey(id: String, west: String, east: String, extraVariants: List<String> = emptyList()): KeySpec {
            val primary = if (eastern) east else west
            val alt = if (eastern) west else east
            return key(id, primary, variants = listOf(alt) + extraVariants)
        }
        return listOf(
            row(digitKey("sym_1", "1", "١"), digitKey("sym_2", "2", "٢"), digitKey("sym_3", "3", "٣")),
            row(digitKey("sym_4", "4", "٤"), digitKey("sym_5", "5", "٥"), digitKey("sym_6", "6", "٦")),
            row(digitKey("sym_7", "7", "٧"), digitKey("sym_8", "8", "٨"), digitKey("sym_9", "9", "٩")),
            row(
                key("sym_dot", ".", variants = listOf(":", ";", "…")),
                digitKey("sym_0", "0", "٠", extraVariants = listOf("+")),
                key("sym_comma", comma, variants = listOf(",", "،", "'", "\""))
            ),
            row(key("sym_q", qmark, variants = listOf("?", "؟")), key("sym_ex", "!", variants = listOf("¡", "~")), key("sym_at", "@", variants = listOf("&", "%", "$"))),
            row(key("sym_hash", "#", variants = listOf("*", "^")), key("sym_minus", "-", variants = listOf("+", "=", "_")), key("sym_slash", "/", variants = listOf("\\", "|"))),
            row(
                key("sym_lp", "(", variants = listOf("[", "{", "<")),
                key("sym_rp", ")", variants = listOf("]", "}", ">")),
                KeySpec(
                    id = "sym_more",
                    label = "#+=",
                    action = KeyAction.TOGGLE_SYMBOLS_PAGE,
                    style = KeyStyle.SECONDARY
                )
            )
        )
    }

    /**
     * Symbols Page 2 (#+=) — strictly 3 columns x 7 rows:
     * Currencies, math symbols, arrows, quotes, and Arabic diacritics/ornaments for RTL scripts.
     */
    private fun buildSymbolsPage2Rows(language: KeyboardLanguage, useEasternArabicNumerals: Boolean): List<List<KeySpec>> {
        val backLabel = if (useEasternArabicNumerals && language.isRtlScript) "١٢٣" else "123"
        if (language.isRtlScript) {
            return listOf(
                row(key("sym2_fatha", "َ", variants = listOf("ً")), key("sym2_damma", "ُ", variants = listOf("ٌ")), key("sym2_kasra", "ِ", variants = listOf("ٍ"))),
                row(key("sym2_shadda", "ّ"), key("sym2_sukun", "ْ"), key("sym2_tanwin", "ً", variants = listOf("ٌ", "ٍ", "ٰ"))),
                row(key("sym2_q1", "«", variants = listOf("﴿", "\"")), key("sym2_q2", "»", variants = listOf("﴾", "'")), key("sym2_pct", "%", variants = listOf("‰"))),
                row(key("sym2_usd", "$", variants = listOf("¥", "﷼")), key("sym2_eur", "€", variants = listOf("£")), key("sym2_eq", "=", variants = listOf("≠", "≈"))),
                row(key("sym2_plus", "+", variants = listOf("±")), key("sym2_mul", "×", variants = listOf("*")), key("sym2_div", "÷", variants = listOf("√", "∞"))),
                row(key("sym2_arr_l", "←", variants = listOf("↑")), key("sym2_arr_r", "→", variants = listOf("↓")), key("sym2_and", "&", variants = listOf("~", "^"))),
                row(
                    key("sym2_lb", "[", variants = listOf("{", "<")),
                    key("sym2_rb", "]", variants = listOf("}", ">")),
                    KeySpec(id = "sym2_back", label = backLabel, action = KeyAction.TOGGLE_SYMBOLS_PAGE, style = KeyStyle.SECONDARY)
                )
            )
        }
        return listOf(
            row(key("sym2_usd", "$", variants = listOf("¢")), key("sym2_eur", "€"), key("sym2_gbp", "£", variants = listOf("¥"))),
            row(key("sym2_plus", "+", variants = listOf("±")), key("sym2_eq", "=", variants = listOf("≠", "≈")), key("sym2_pct", "%", variants = listOf("‰"))),
            row(key("sym2_mul", "×", variants = listOf("*")), key("sym2_div", "÷"), key("sym2_sqrt", "√", variants = listOf("∞", "π"))),
            row(key("sym2_lb", "[", variants = listOf("{")), key("sym2_rb", "]", variants = listOf("}")), key("sym2_amp", "&", variants = listOf("|", "~"))),
            row(key("sym2_lt", "<", variants = listOf("≤", "«")), key("sym2_gt", ">", variants = listOf("≥", "»")), key("sym2_caret", "^", variants = listOf("°", "`"))),
            row(key("sym2_arr_l", "←", variants = listOf("↑")), key("sym2_arr_r", "→", variants = listOf("↓")), key("sym2_quote", "\"", variants = listOf("'", "«", "»"))),
            row(
                key("sym2_colon", ":", variants = listOf(";")),
                key("sym2_under", "_", variants = listOf("—", "•")),
                KeySpec(id = "sym2_back", label = backLabel, action = KeyAction.TOGGLE_SYMBOLS_PAGE, style = KeyStyle.SECONDARY)
            )
        )
    }

    private fun buildActionRow(language: KeyboardLanguage): List<KeySpec> = row(
        KeySpec(id = "act_backspace", label = "⌫", action = KeyAction.BACKSPACE, style = KeyStyle.SECONDARY),
        KeySpec(
            id = "act_space",
            label = when (language) {
                KeyboardLanguage.ARABIC -> "مسافة"
                KeyboardLanguage.KURDISH -> "بۆشایی"
                KeyboardLanguage.PERSIAN -> "فاصله"
                KeyboardLanguage.TURKISH -> "Boşluk"
                KeyboardLanguage.FRENCH -> "Espace"
                KeyboardLanguage.ENGLISH -> "Space"
            },
            action = KeyAction.SPACE,
            style = KeyStyle.NORMAL
        ),
        KeySpec(id = "act_enter", label = "↵", action = KeyAction.ENTER, style = KeyStyle.ACCENT)
    )

    private fun shiftKey(id: String, shiftState: ShiftState) = KeySpec(
        id = id,
        label = when (shiftState) {
            ShiftState.OFF -> "⇧"
            ShiftState.ONCE -> "⬆"
            ShiftState.CAPS_LOCK -> "⇪"
        },
        action = KeyAction.SHIFT,
        style = if (shiftState == ShiftState.OFF) KeyStyle.SECONDARY else KeyStyle.ACCENT
    )

    private fun row(c1: KeySpec, c2: KeySpec, c3: KeySpec): List<KeySpec> = listOf(c1, c2, c3)

    private fun key(id: String, char: String, sub: String? = null, variants: List<String> = emptyList()) =
        KeySpec(id = id, label = char, subLabel = sub, action = KeyAction.CHARACTER, output = char, longPressVariants = variants)

    private fun multi(id: String, label: String, chars: List<String>, sub: String? = null) =
        KeySpec(id = id, label = label, subLabel = sub, action = KeyAction.MULTI_TAP, cycleChars = chars, longPressVariants = chars)
}
