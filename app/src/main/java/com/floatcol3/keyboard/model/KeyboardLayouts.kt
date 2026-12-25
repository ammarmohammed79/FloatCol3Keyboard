package com.floatcol3.keyboard.model

/**
 * Defines all keyboard pages using a strict 3-column vertical layout.
 * Every row contains exactly [COLUMNS] (3) keys so the floating keyboard maintains
 * a crisp vertical column silhouette across Arabic, English, Symbols, and Compact 3x4 modes.
 * Supports user-defined key remapping via [customKeys] and selectable Arabic letter order.
 */
object KeyboardLayouts {

    const val COLUMNS = 3

    fun buildRows(
        language: KeyboardLanguage,
        mode: LayoutMode,
        symbolsActive: Boolean,
        shiftState: ShiftState,
        arabicOrder: ArabicOrder = ArabicOrder.ALPHABETICAL,
        customKeys: Map<String, CustomKeyOverride> = emptyMap()
    ): List<List<KeySpec>> {
        val bodyRows = when {
            symbolsActive -> buildSymbolsRows(language)
            mode == LayoutMode.DIRECT_3COL && language == KeyboardLanguage.ARABIC ->
                if (arabicOrder == ArabicOrder.FREQUENCY) buildArabicFrequencyRows() else buildArabicDirectRows()
            mode == LayoutMode.DIRECT_3COL && language == KeyboardLanguage.ENGLISH ->
                buildEnglishDirectRows(shiftState)
            mode == LayoutMode.COMPACT_3X4 && language == KeyboardLanguage.ARABIC ->
                buildArabicCompactRows()
            else ->
                buildEnglishCompactRows(shiftState)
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

    /**
     * Arabic Direct 3-Column Mode — Alphabetical (10 rows x 3 columns = 30 dedicated keys).
     */
    private fun buildArabicDirectRows(): List<List<KeySpec>> = listOf(
        row(
            key("ar_t", "ت", variants = listOf("ة", "ث")),
            key("ar_b", "ب", variants = listOf("پ")),
            key("ar_a", "ا", sub = "أإآ", variants = listOf("أ", "إ", "آ", "ء", "ٱ"))
        ),
        row(
            key("ar_ha", "ح"),
            key("ar_j", "ج", variants = listOf("چ")),
            key("ar_th", "ث")
        ),
        row(
            key("ar_dh", "ذ"),
            key("ar_d", "د"),
            key("ar_kh", "خ")
        ),
        row(
            key("ar_s", "س"),
            key("ar_z", "ز", variants = listOf("ژ")),
            key("ar_r", "ر")
        ),
        row(
            key("ar_dd", "ض"),
            key("ar_ss", "ص"),
            key("ar_sh", "ش")
        ),
        row(
            key("ar_ain", "ع"),
            key("ar_zz", "ظ"),
            key("ar_tt", "ط")
        ),
        row(
            key("ar_q", "ق"),
            key("ar_f", "ف", variants = listOf("ڤ")),
            key("ar_gh", "غ")
        ),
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

    /**
     * Arabic Direct 3-Column Mode — Most-Frequent Letters First (optimized for rapid thumb reach).
     */
    private fun buildArabicFrequencyRows(): List<List<KeySpec>> = listOf(
        row(
            key("ar_y", "ي", sub = "ىئ", variants = listOf("ى", "ئ", "ء")),
            key("ar_l", "ل", sub = "لا", variants = listOf("لا", "لأ", "لإ", "لآ")),
            key("ar_a", "ا", sub = "أإآ", variants = listOf("أ", "إ", "آ", "ء", "ٱ"))
        ),
        row(
            key("ar_w", "و", sub = "ؤ", variants = listOf("ؤ")),
            key("ar_n", "ن"),
            key("ar_m", "م")
        ),
        row(
            key("ar_h", "ه", sub = "ة", variants = listOf("ة")),
            key("ar_t", "ت", variants = listOf("ة", "ث")),
            key("ar_r", "ر")
        ),
        row(
            key("ar_ain", "ع"),
            key("ar_d", "د"),
            key("ar_b", "ب", variants = listOf("پ"))
        ),
        row(
            key("ar_k", "ك", variants = listOf("گ")),
            key("ar_f", "ف", variants = listOf("ڤ")),
            key("ar_s", "س")
        ),
        row(
            key("ar_ha", "ح"),
            key("ar_tm", "ة", sub = "ىء", variants = listOf("ى", "ئ", "ء", "ؤ")),
            key("ar_q", "ق")
        ),
        row(
            key("ar_sh", "ش"),
            key("ar_j", "ج", variants = listOf("چ")),
            key("ar_kh", "خ")
        ),
        row(
            key("ar_tt", "ط"),
            key("ar_dd", "ض"),
            key("ar_ss", "ص")
        ),
        row(
            key("ar_gh", "غ"),
            key("ar_dh", "ذ"),
            key("ar_z", "ز", variants = listOf("ژ"))
        ),
        row(
            key("ar_dot", "،", sub = ".؟", variants = listOf(".", "؟", "!", ":", "؛")),
            key("ar_zz", "ظ"),
            key("ar_th", "ث")
        )
    )

    /**
     * English Direct 3-Column Mode (9 rows x 3 columns = 27 dedicated keys: A-Z + Shift).
     */
    private fun buildEnglishDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(c: String, variants: List<String> = emptyList()): KeySpec {
            val out = if (upper) c.uppercase() else c.lowercase()
            return KeySpec(
                id = "en_$c",
                label = out,
                output = out,
                longPressVariants = variants
            )
        }

        val shiftLabel = when (shiftState) {
            ShiftState.OFF -> "⇧"
            ShiftState.ONCE -> "⬆"
            ShiftState.CAPS_LOCK -> "⇪"
        }
        val shiftStyle = if (shiftState == ShiftState.OFF) KeyStyle.SECONDARY else KeyStyle.ACCENT

        return listOf(
            row(ch("a", listOf("@", "á", "à")), ch("b"), ch("c", listOf("ç"))),
            row(ch("d"), ch("e", listOf("é", "è", "€")), ch("f")),
            row(ch("g"), ch("h"), ch("i", listOf("í", "î"))),
            row(ch("j"), ch("k"), ch("l")),
            row(ch("m"), ch("n", listOf("ñ")), ch("o", listOf("ó", "ö"))),
            row(ch("p"), ch("q"), ch("r")),
            row(ch("s", listOf("$")), ch("t"), ch("u", listOf("ú", "ü"))),
            row(ch("v"), ch("w"), ch("x")),
            row(
                ch("y"),
                ch("z"),
                KeySpec(
                    id = "en_shift",
                    label = shiftLabel,
                    subLabel = if (shiftState == ShiftState.CAPS_LOCK) "CAPS" else null,
                    action = KeyAction.SHIFT,
                    style = shiftStyle
                )
            )
        )
    }

    /**
     * Arabic Compact 3x4 Multi-Tap Mode (4 rows x 3 columns = 12 keys).
     */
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
            KeySpec(
                id = "ar_c_sym",
                label = "١٢٣",
                action = KeyAction.TOGGLE_SYMBOLS,
                style = KeyStyle.SECONDARY
            ),
            multi("ar_c11", "، . ؟", listOf("،", ".", "؟", "!", ":")),
            multi("ar_c10", "ي ى ئ", listOf("ي", "ى", "ئ", "ء", "ة"))
        )
    )

    /**
     * English Compact 3x4 Multi-Tap Mode (classic T9 3-column layout).
     */
    private fun buildEnglishCompactRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun t9(id: String, num: String, chars: List<String>): KeySpec {
            val mapped = chars.map { if (upper) it.uppercase() else it.lowercase() }
            val title = mapped.take(4).joinToString("")
            return KeySpec(
                id = id,
                label = title,
                subLabel = num,
                action = KeyAction.MULTI_TAP,
                cycleChars = mapped,
                longPressVariants = mapped + num
            )
        }

        val shiftLabel = when (shiftState) {
            ShiftState.OFF -> "⇧"
            ShiftState.ONCE -> "⬆"
            ShiftState.CAPS_LOCK -> "⇪"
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
                KeySpec(
                    id = "en_c_shift",
                    label = shiftLabel,
                    action = KeyAction.SHIFT,
                    style = if (shiftState == ShiftState.OFF) KeyStyle.SECONDARY else KeyStyle.ACCENT
                ),
                multi("en_c0", "0@#", listOf("0", "@", "#", "_", "/", "+"), sub = "0"),
                KeySpec(
                    id = "en_c_sym",
                    label = "123",
                    action = KeyAction.TOGGLE_SYMBOLS,
                    style = KeyStyle.SECONDARY
                )
            )
        )
    }

    /**
     * Numbers & Symbols 3-Column Mode (7 rows x 3 columns = 21 keys).
     */
    private fun buildSymbolsRows(language: KeyboardLanguage): List<List<KeySpec>> {
        val comma = if (language == KeyboardLanguage.ARABIC) "،" else ","
        val qmark = if (language == KeyboardLanguage.ARABIC) "؟" else "?"
        return listOf(
            row(
                key("sym_1", "1", variants = listOf("١")),
                key("sym_2", "2", variants = listOf("٢")),
                key("sym_3", "3", variants = listOf("٣"))
            ),
            row(
                key("sym_4", "4", variants = listOf("٤")),
                key("sym_5", "5", variants = listOf("٥")),
                key("sym_6", "6", variants = listOf("٦"))
            ),
            row(
                key("sym_7", "7", variants = listOf("٧")),
                key("sym_8", "8", variants = listOf("٨")),
                key("sym_9", "9", variants = listOf("٩"))
            ),
            row(
                key("sym_dot", ".", variants = listOf(":", ";", "…")),
                key("sym_0", "0", variants = listOf("٠", "+")),
                key("sym_comma", comma, variants = listOf(",", "،", "'", "\""))
            ),
            row(
                key("sym_q", qmark, variants = listOf("?", "؟")),
                key("sym_ex", "!", variants = listOf("¡", "~")),
                key("sym_at", "@", variants = listOf("&", "%", "$"))
            ),
            row(
                key("sym_hash", "#", variants = listOf("*", "^")),
                key("sym_minus", "-", variants = listOf("+", "=", "_")),
                key("sym_slash", "/", variants = listOf("\\", "|"))
            ),
            row(
                key("sym_lp", "(", variants = listOf("[", "{", "<")),
                key("sym_rp", ")", variants = listOf("]", "}", ">")),
                KeySpec(
                    id = "sym_back",
                    label = if (language == KeyboardLanguage.ARABIC) "أبج" else "ABC",
                    action = KeyAction.TOGGLE_SYMBOLS,
                    style = KeyStyle.SECONDARY
                )
            )
        )
    }

    /**
     * Bottom Action Row — strictly 3 columns: [Backspace] [Space] [Enter].
     */
    private fun buildActionRow(language: KeyboardLanguage): List<KeySpec> = row(
        KeySpec(
            id = "act_backspace",
            label = "⌫",
            action = KeyAction.BACKSPACE,
            style = KeyStyle.SECONDARY
        ),
        KeySpec(
            id = "act_space",
            label = if (language == KeyboardLanguage.ARABIC) "مسافة" else "Space",
            action = KeyAction.SPACE,
            style = KeyStyle.NORMAL
        ),
        KeySpec(
            id = "act_enter",
            label = "↵",
            action = KeyAction.ENTER,
            style = KeyStyle.ACCENT
        )
    )

    private fun row(c1: KeySpec, c2: KeySpec, c3: KeySpec): List<KeySpec> = listOf(c1, c2, c3)

    private fun key(
        id: String,
        char: String,
        sub: String? = null,
        variants: List<String> = emptyList()
    ) = KeySpec(
        id = id,
        label = char,
        subLabel = sub,
        action = KeyAction.CHARACTER,
        output = char,
        longPressVariants = variants
    )

    private fun multi(
        id: String,
        label: String,
        chars: List<String>,
        sub: String? = null
    ) = KeySpec(
        id = id,
        label = label,
        subLabel = sub,
        action = KeyAction.MULTI_TAP,
        cycleChars = chars,
        longPressVariants = chars
    )
}
