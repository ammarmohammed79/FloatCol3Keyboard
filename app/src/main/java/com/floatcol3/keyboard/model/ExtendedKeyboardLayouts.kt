package com.floatcol3.keyboard.model

/**
 * Strict 3-column Direct (3xN) and Compact (3x4 Multi-Tap) layouts for the 22 Tier 1 & Tier 2
 * languages added in v1.8.0 (bringing total supported languages to 28).
 * Every returned row is guaranteed to contain exactly [KeyboardLayouts.COLUMNS] (3) keys.
 */
internal object ExtendedKeyboardLayouts {

    fun buildDirectRows(language: KeyboardLanguage, shiftState: ShiftState): List<List<KeySpec>> = when (language) {
        KeyboardLanguage.URDU -> buildUrduDirectRows()
        KeyboardLanguage.PASHTO -> buildPashtoDirectRows()
        KeyboardLanguage.SPANISH -> buildSpanishDirectRows(shiftState)
        KeyboardLanguage.PORTUGUESE -> buildLatinStandardDirectRows("pt", shiftState, PORTUGUESE_VARIANTS)
        KeyboardLanguage.INDONESIAN -> buildLatinStandardDirectRows("id", shiftState, INDONESIAN_VARIANTS)
        KeyboardLanguage.GERMAN -> buildGermanDirectRows(shiftState)
        KeyboardLanguage.VIETNAMESE -> buildLatinStandardDirectRows("vi", shiftState, VIETNAMESE_VARIANTS)
        KeyboardLanguage.ITALIAN -> buildLatinStandardDirectRows("it", shiftState, ITALIAN_VARIANTS)
        KeyboardLanguage.POLISH -> buildLatinStandardDirectRows("pl", shiftState, POLISH_VARIANTS)
        KeyboardLanguage.DUTCH -> buildLatinStandardDirectRows("nl", shiftState, DUTCH_VARIANTS)
        KeyboardLanguage.ROMANIAN -> buildLatinStandardDirectRows("ro", shiftState, ROMANIAN_VARIANTS)
        KeyboardLanguage.SWEDISH -> buildSwedishDirectRows(shiftState)
        KeyboardLanguage.KURMANJI -> buildKurmanjiDirectRows(shiftState)
        KeyboardLanguage.RUSSIAN -> buildRussianDirectRows(shiftState)
        KeyboardLanguage.UKRAINIAN -> buildUkrainianDirectRows(shiftState)
        KeyboardLanguage.BULGARIAN -> buildBulgarianDirectRows(shiftState)
        KeyboardLanguage.GREEK -> buildGreekDirectRows(shiftState)
        KeyboardLanguage.HEBREW -> buildHebrewDirectRows()
        KeyboardLanguage.HINDI -> buildHindiDirectRows()
        KeyboardLanguage.BENGALI -> buildBengaliDirectRows()
        KeyboardLanguage.THAI -> buildThaiDirectRows()
        KeyboardLanguage.KOREAN -> buildKoreanDirectRows(shiftState)
        else -> emptyList()
    }

    fun buildCompactRows(language: KeyboardLanguage, shiftState: ShiftState): List<List<KeySpec>> = when (language) {
        KeyboardLanguage.URDU -> buildUrduCompactRows()
        KeyboardLanguage.PASHTO -> buildPashtoCompactRows()
        KeyboardLanguage.RUSSIAN -> buildCyrillicCompactRows("ru", shiftState, extraE = "ё", extraG = null, extraI = null)
        KeyboardLanguage.UKRAINIAN -> buildCyrillicCompactRows("uk", shiftState, extraE = "є", extraG = "ґ", extraI = "ії")
        KeyboardLanguage.BULGARIAN -> buildCyrillicCompactRows("bg", shiftState, extraE = null, extraG = null, extraI = null)
        KeyboardLanguage.GREEK -> buildGreekCompactRows(shiftState)
        KeyboardLanguage.HEBREW -> buildHebrewCompactRows()
        KeyboardLanguage.HINDI -> buildHindiCompactRows()
        KeyboardLanguage.BENGALI -> buildBengaliCompactRows()
        KeyboardLanguage.THAI -> buildThaiCompactRows()
        KeyboardLanguage.KOREAN -> buildKoreanCompactRows(shiftState)
        else -> buildLatinCompactRows(language, shiftState)
    }

    // -------------------------------------------------------------------------
    // Tier 1: Arabic-script (Urdu & Pashto)
    // -------------------------------------------------------------------------

    private fun buildUrduDirectRows(): List<List<KeySpec>> = listOf(
        row(key("ur_p", "پ"), key("ur_b", "ب"), key("ur_a", "ا", variants = listOf("آ", "أ", "ئ", "ء"))),
        row(key("ur_j", "ج"), key("ur_tt", "ٹ"), key("ur_t", "ت", variants = listOf("ث"))),
        row(key("ur_kh", "خ"), key("ur_ha", "ح"), key("ur_ch", "چ")),
        row(key("ur_r", "ر"), key("ur_dd", "ڈ"), key("ur_d", "د", variants = listOf("ذ"))),
        row(key("ur_z", "ز", variants = listOf("ژ")), key("ur_rr", "ڑ"), key("ur_s", "س")),
        row(key("ur_dad", "ض"), key("ur_sad", "ص"), key("ur_sh", "ش")),
        row(key("ur_ain", "ع"), key("ur_za", "ظ"), key("ur_ta", "ط")),
        row(key("ur_q", "ق"), key("ur_f", "ف"), key("ur_gh", "غ")),
        row(key("ur_l", "ل"), key("ur_g", "گ"), key("ur_k", "ک")),
        row(key("ur_ng", "ں"), key("ur_n", "ن", variants = listOf("ں")), key("ur_m", "م")),
        row(key("ur_h", "ہ", variants = listOf("ھ", "ۂ", "ة")), key("ur_do_h", "ھ"), key("ur_w", "و", variants = listOf("ؤ"))),
        row(key("ur_dot", "،", variants = listOf(".", "؟", "!", "۔")), key("ur_ay", "ے", variants = listOf("ئ", "ء")), key("ur_y", "ی", variants = listOf("ے", "ئ", "ء")))
    )

    private fun buildUrduCompactRows(): List<List<KeySpec>> = listOf(
        row(
            multi("ur_c3", "ج چ ح خ", listOf("ج", "چ", "ح", "خ")),
            multi("ur_c2", "ت ٹ ث د ڈ", listOf("ت", "ٹ", "ث", "د", "ڈ", "ذ")),
            multi("ur_c1", "ا آ ب پ", listOf("ا", "آ", "ب", "پ"))
        ),
        row(
            multi("ur_c6", "ط ظ ع غ", listOf("ط", "ظ", "ع", "غ")),
            multi("ur_c5", "س ش ص ض", listOf("س", "ش", "ص", "ض")),
            multi("ur_c4", "ر ڑ ز ژ", listOf("ر", "ڑ", "ز", "ژ"))
        ),
        row(
            multi("ur_c9", "م ن ں و", listOf("م", "ن", "ں", "و")),
            multi("ur_c8", "ک گ ل", listOf("ک", "گ", "ل")),
            multi("ur_c7", "ف ق ہ ھ", listOf("ف", "ق", "ہ", "ھ"))
        ),
        row(
            KeySpec(id = "ur_c_sym", label = "١٢٣", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY),
            multi("ur_c11", "، ۔ ؟ .", listOf("،", "۔", "؟", ".", "!")),
            multi("ur_c10", "ی ے ئ", listOf("ی", "ے", "ئ", "ء"))
        )
    )

    private fun buildPashtoDirectRows(): List<List<KeySpec>> = listOf(
        row(key("ps_p", "پ"), key("ps_b", "ب"), key("ps_a", "ا", variants = listOf("آ", "أ", "ئ", "ء"))),
        row(key("ps_ch", "چ"), key("ps_tt", "ټ"), key("ps_t", "ت", variants = listOf("ث"))),
        row(key("ps_kh", "خ"), key("ps_ha", "ح"), key("ps_j", "ج")),
        row(key("ps_dd", "ډ"), key("ps_d", "د", variants = listOf("ذ")), key("ps_dz", "ځ", variants = listOf("څ"))),
        row(key("ps_z", "ز", variants = listOf("ژ")), key("ps_rr", "ړ"), key("ps_r", "ر")),
        row(key("ps_sh", "ش"), key("ps_s", "س"), key("ps_ge", "ږ")),
        row(key("ps_ta", "ط", variants = listOf("ظ")), key("ps_sad", "ص", variants = listOf("ض")), key("ps_xin", "ښ")),
        row(key("ps_f", "ف"), key("ps_gh", "غ"), key("ps_ain", "ع")),
        row(key("ps_g", "ګ", variants = listOf("گ")), key("ps_k", "ک", variants = listOf("ك")), key("ps_q", "ق")),
        row(key("ps_n", "ن"), key("ps_m", "م"), key("ps_l", "ل")),
        row(key("ps_h", "ه", variants = listOf("ۀ", "ة")), key("ps_w", "و", variants = listOf("ؤ")), key("ps_nn", "ڼ")),
        row(key("ps_dot", "،", variants = listOf(".", "؟", "!")), key("ps_ee", "ې", variants = listOf("ۍ", "ئ")), key("ps_y", "ي", variants = listOf("ی", "ې", "ۍ")))
    )

    private fun buildPashtoCompactRows(): List<List<KeySpec>> = listOf(
        row(
            multi("ps_c3", "ج چ ځ څ", listOf("ج", "چ", "ځ", "څ", "ح", "خ")),
            multi("ps_c2", "ت ټ د ډ", listOf("ت", "ټ", "ث", "د", "ډ", "ذ")),
            multi("ps_c1", "ا آ ب پ", listOf("ا", "آ", "ب", "پ"))
        ),
        row(
            multi("ps_c6", "ص ط ع غ", listOf("ص", "ض", "ط", "ظ", "ع", "غ")),
            multi("ps_c5", "س ش ښ ږ", listOf("س", "ش", "ښ", "ږ")),
            multi("ps_c4", "ر ړ ز ژ", listOf("ر", "ړ", "ز", "ژ"))
        ),
        row(
            multi("ps_c9", "ن ڼ و ه", listOf("ن", "ڼ", "و", "ه", "ۀ")),
            multi("ps_c8", "ګ ل م", listOf("ګ", "ل", "م")),
            multi("ps_c7", "ف ق ک", listOf("ف", "ق", "ک"))
        ),
        row(
            KeySpec(id = "ps_c_sym", label = "١٢٣", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY),
            multi("ps_c11", "، . ؟ !", listOf("،", ".", "؟", "!")),
            multi("ps_c10", "ي ې ۍ", listOf("ي", "ې", "ۍ", "ی", "ئ"))
        )
    )

    // -------------------------------------------------------------------------
    // Tier 1: Global Latin-script (+11 including Kurmanji)
    // -------------------------------------------------------------------------

    private val PORTUGUESE_VARIANTS = mapOf(
        "a" to listOf("á", "à", "â", "ã"),
        "c" to listOf("ç"),
        "e" to listOf("é", "ê", "€"),
        "i" to listOf("í"),
        "o" to listOf("ó", "ô", "õ"),
        "u" to listOf("ú", "ü")
    )

    private val INDONESIAN_VARIANTS = mapOf(
        "a" to listOf("@", "á"),
        "e" to listOf("é", "è"),
        "s" to listOf("$")
    )

    private val VIETNAMESE_VARIANTS = mapOf(
        "a" to listOf("ă", "â", "á", "à", "ả", "ã", "ạ"),
        "d" to listOf("đ"),
        "e" to listOf("ê", "é", "è", "ẻ", "ẽ", "ẹ"),
        "i" to listOf("í", "ì", "ỉ", "ĩ", "ị"),
        "o" to listOf("ô", "ơ", "ó", "ò", "ỏ", "õ", "ọ"),
        "u" to listOf("ư", "ú", "ù", "ủ", "ũ", "ụ"),
        "y" to listOf("ý", "ỳ", "ỷ", "ỹ", "ỵ")
    )

    private val ITALIAN_VARIANTS = mapOf(
        "a" to listOf("à"),
        "e" to listOf("è", "é", "€"),
        "i" to listOf("ì", "í"),
        "o" to listOf("ò", "ó"),
        "u" to listOf("ù", "ú")
    )

    private val POLISH_VARIANTS = mapOf(
        "a" to listOf("ą"),
        "c" to listOf("ć"),
        "e" to listOf("ę", "€"),
        "l" to listOf("ł"),
        "n" to listOf("ń"),
        "o" to listOf("ó"),
        "s" to listOf("ś"),
        "z" to listOf("ż", "ź")
    )

    private val DUTCH_VARIANTS = mapOf(
        "a" to listOf("á", "ä"),
        "c" to listOf("ç"),
        "e" to listOf("é", "ë", "è", "€"),
        "i" to listOf("ï", "í"),
        "n" to listOf("ñ"),
        "o" to listOf("ó", "ö"),
        "u" to listOf("ú", "ü")
    )

    private val ROMANIAN_VARIANTS = mapOf(
        "a" to listOf("ă", "â"),
        "e" to listOf("€"),
        "i" to listOf("î"),
        "s" to listOf("ș"),
        "t" to listOf("ț")
    )

    private fun buildLatinStandardDirectRows(
        prefix: String,
        shiftState: ShiftState,
        variantsMap: Map<String, List<String>>
    ): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(c: String): KeySpec {
            val out = if (upper) c.uppercase() else c
            val rawVar = variantsMap[c].orEmpty()
            val mappedVar = if (upper) rawVar.map { it.uppercase() } else rawVar
            return KeySpec(id = "${prefix}_$c", label = out, output = out, longPressVariants = mappedVar)
        }
        return listOf(
            row(ch("a"), ch("b"), ch("c")),
            row(ch("d"), ch("e"), ch("f")),
            row(ch("g"), ch("h"), ch("i")),
            row(ch("j"), ch("k"), ch("l")),
            row(ch("m"), ch("n"), ch("o")),
            row(ch("p"), ch("q"), ch("r")),
            row(ch("s"), ch("t"), ch("u")),
            row(ch("v"), ch("w"), ch("x")),
            row(ch("y"), ch("z"), shiftKey("${prefix}_shift", shiftState))
        )
    }

    private fun buildSpanishDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        val map = mapOf(
            "a" to listOf("á"),
            "c" to listOf("ç"),
            "e" to listOf("é", "€"),
            "i" to listOf("í"),
            "n" to listOf("ñ"),
            "o" to listOf("ó"),
            "u" to listOf("ú", "ü")
        )
        fun ch(id: String, c: String): KeySpec {
            val out = if (upper) c.uppercase() else c
            val rawVar = map[c].orEmpty()
            val mappedVar = if (upper) rawVar.map { it.uppercase() } else rawVar
            return KeySpec(id = "es_$id", label = out, output = out, longPressVariants = mappedVar)
        }
        return listOf(
            row(ch("a", "a"), ch("b", "b"), ch("c", "c")),
            row(ch("d", "d"), ch("e", "e"), ch("f", "f")),
            row(ch("g", "g"), ch("h", "h"), ch("i", "i")),
            row(ch("j", "j"), ch("k", "k"), ch("l", "l")),
            row(ch("m", "m"), ch("n", "n"), ch("nn", "ñ")),
            row(ch("o", "o"), ch("p", "p"), ch("q", "q")),
            row(ch("r", "r"), ch("s", "s"), ch("t", "t")),
            row(ch("u", "u"), ch("v", "v"), ch("w", "w")),
            row(ch("x", "x"), ch("y", "y"), ch("z", "z")),
            row(
                key("es_iq", "¿", variants = listOf("?")),
                key("es_ie", "¡", variants = listOf("!")),
                shiftKey("es_shift", shiftState)
            )
        )
    }

    private fun buildGermanDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        val map = mapOf(
            "a" to listOf("ä"),
            "e" to listOf("€"),
            "o" to listOf("ö"),
            "s" to listOf("ß", "$"),
            "u" to listOf("ü")
        )
        fun ch(id: String, c: String): KeySpec {
            val out = if (upper) c.uppercase() else c
            val rawVar = map[c].orEmpty()
            val mappedVar = if (upper) rawVar.map { if (it == "ß") "ẞ" else it.uppercase() } else rawVar
            return KeySpec(id = "de_$id", label = out, output = out, longPressVariants = mappedVar)
        }
        return listOf(
            row(ch("a", "a"), ch("b", "b"), ch("c", "c")),
            row(ch("d", "d"), ch("e", "e"), ch("f", "f")),
            row(ch("g", "g"), ch("h", "h"), ch("i", "i")),
            row(ch("j", "j"), ch("k", "k"), ch("l", "l")),
            row(ch("m", "m"), ch("n", "n"), ch("o", "o")),
            row(ch("p", "p"), ch("q", "q"), ch("r", "r")),
            row(ch("s", "s"), ch("t", "t"), ch("u", "u")),
            row(ch("v", "v"), ch("w", "w"), ch("x", "x")),
            row(ch("y", "y"), ch("z", "z"), ch("ae", "ä")),
            row(ch("oe", "ö"), ch("ue", "ü"), shiftKey("de_shift", shiftState))
        )
    }

    private fun buildSwedishDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        val map = mapOf(
            "a" to listOf("å", "ä"),
            "e" to listOf("é", "€"),
            "o" to listOf("ö")
        )
        fun ch(id: String, c: String): KeySpec {
            val out = if (upper) c.uppercase() else c
            val rawVar = map[c].orEmpty()
            val mappedVar = if (upper) rawVar.map { it.uppercase() } else rawVar
            return KeySpec(id = "sv_$id", label = out, output = out, longPressVariants = mappedVar)
        }
        return listOf(
            row(ch("a", "a"), ch("b", "b"), ch("c", "c")),
            row(ch("d", "d"), ch("e", "e"), ch("f", "f")),
            row(ch("g", "g"), ch("h", "h"), ch("i", "i")),
            row(ch("j", "j"), ch("k", "k"), ch("l", "l")),
            row(ch("m", "m"), ch("n", "n"), ch("o", "o")),
            row(ch("p", "p"), ch("q", "q"), ch("r", "r")),
            row(ch("s", "s"), ch("t", "t"), ch("u", "u")),
            row(ch("v", "v"), ch("w", "w"), ch("x", "x")),
            row(ch("y", "y"), ch("z", "z"), ch("aa", "å")),
            row(ch("ae", "ä"), ch("oe", "ö"), shiftKey("sv_shift", shiftState))
        )
    }

    private fun buildKurmanjiDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(id: String, lower: String, upperChar: String = lower.uppercase(), variants: List<String> = emptyList()): KeySpec {
            val out = if (upper) upperChar else lower
            val mappedVar = if (upper) variants.map { it.uppercase() } else variants
            return KeySpec(id = "km_$id", label = out, output = out, longPressVariants = mappedVar)
        }
        return listOf(
            row(ch("a", "a"), ch("b", "b"), ch("c", "c", variants = listOf("ç"))),
            row(ch("cc", "ç"), ch("d", "d"), ch("e", "e", variants = listOf("ê"))),
            row(ch("ee", "ê"), ch("f", "f"), ch("g", "g")),
            row(ch("h", "h"), ch("i", "i", "I", variants = listOf("î")), ch("ii", "î", "Î")),
            row(ch("j", "j"), ch("k", "k"), ch("l", "l")),
            row(ch("m", "m"), ch("n", "n"), ch("o", "o")),
            row(ch("p", "p"), ch("q", "q"), ch("r", "r")),
            row(ch("s", "s", variants = listOf("ş")), ch("ss", "ş"), ch("t", "t")),
            row(ch("u", "u", variants = listOf("û")), ch("uu", "û"), ch("v", "v")),
            row(ch("w", "w"), ch("x", "x"), ch("y", "y")),
            row(ch("z", "z"), key("km_dot", ".", variants = listOf(",", "?", "!")), shiftKey("km_shift", shiftState))
        )
    }

    private fun buildLatinCompactRows(language: KeyboardLanguage, shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        val prefix = language.name.lowercase().take(2)
        val extraByKey = when (language) {
            KeyboardLanguage.SPANISH -> mapOf("2" to listOf("á"), "3" to listOf("é"), "4" to listOf("í"), "6" to listOf("ñ", "ó"), "8" to listOf("ú", "ü"))
            KeyboardLanguage.PORTUGUESE -> mapOf("2" to listOf("á", "â", "ã", "ç"), "3" to listOf("é", "ê"), "4" to listOf("í"), "6" to listOf("ó", "ô", "õ"), "8" to listOf("ú"))
            KeyboardLanguage.GERMAN -> mapOf("2" to listOf("ä"), "6" to listOf("ö"), "7" to listOf("ß"), "8" to listOf("ü"))
            KeyboardLanguage.VIETNAMESE -> mapOf("2" to listOf("ă", "â"), "3" to listOf("đ", "ê"), "6" to listOf("ô", "ơ"), "8" to listOf("ư"))
            KeyboardLanguage.ITALIAN -> mapOf("2" to listOf("à"), "3" to listOf("è", "é"), "4" to listOf("ì"), "6" to listOf("ò"), "8" to listOf("ù"))
            KeyboardLanguage.POLISH -> mapOf("2" to listOf("ą", "ć"), "3" to listOf("ę"), "5" to listOf("ł"), "6" to listOf("ń", "ó"), "7" to listOf("ś"), "9" to listOf("ż", "ź"))
            KeyboardLanguage.DUTCH -> mapOf("2" to listOf("ä"), "3" to listOf("é", "ë"), "4" to listOf("ï"), "6" to listOf("ö"), "8" to listOf("ü"))
            KeyboardLanguage.ROMANIAN -> mapOf("2" to listOf("ă", "â"), "4" to listOf("î"), "7" to listOf("ș"), "8" to listOf("ț"))
            KeyboardLanguage.SWEDISH -> mapOf("2" to listOf("å", "ä"), "6" to listOf("ö"))
            KeyboardLanguage.KURMANJI -> mapOf("2" to listOf("ç"), "3" to listOf("ê"), "4" to listOf("î"), "7" to listOf("ş"), "8" to listOf("û"))
            else -> emptyMap()
        }
        fun t9(num: String, base: List<String>): KeySpec {
            val all = base + extraByKey[num].orEmpty()
            val mapped = all.map { if (upper) it.uppercase() else it.lowercase() }
            val labelText = base.map { if (upper) it.uppercase() else it.lowercase() }.joinToString("")
            return KeySpec(
                id = "${prefix}_c$num",
                label = labelText,
                subLabel = num,
                action = KeyAction.MULTI_TAP,
                cycleChars = mapped,
                longPressVariants = mapped + num
            )
        }
        return listOf(
            row(
                multi("${prefix}_c1", ".,?!", listOf(".", ",", "?", "!", "@", "-"), sub = "1"),
                t9("2", listOf("a", "b", "c")),
                t9("3", listOf("d", "e", "f"))
            ),
            row(
                t9("4", listOf("g", "h", "i")),
                t9("5", listOf("j", "k", "l")),
                t9("6", listOf("m", "n", "o"))
            ),
            row(
                t9("7", listOf("p", "q", "r", "s")),
                t9("8", listOf("t", "u", "v")),
                t9("9", listOf("w", "x", "y", "z"))
            ),
            row(
                shiftKey("${prefix}_c_shift", shiftState),
                multi("${prefix}_c0", "0@#", listOf("0", "@", "#", "_", "/", "+"), sub = "0"),
                KeySpec(id = "${prefix}_c_sym", label = "123", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY)
            )
        )
    }

    // -------------------------------------------------------------------------
    // Tier 1: Cyrillic (Russian, Ukrainian, Bulgarian), Greek & Hebrew
    // -------------------------------------------------------------------------

    private fun buildRussianDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(id: String, c: String, variants: List<String> = emptyList()): KeySpec {
            val out = if (upper) c.uppercase() else c
            val mappedVar = if (upper) variants.map { it.uppercase() } else variants
            return KeySpec(id = "ru_$id", label = out, output = out, longPressVariants = mappedVar)
        }
        return listOf(
            row(ch("a", "а"), ch("b", "б"), ch("v", "в")),
            row(ch("g", "г"), ch("d", "д"), ch("e", "е", listOf("ё"))),
            row(ch("zh", "ж"), ch("z", "з"), ch("i", "и")),
            row(ch("j", "й"), ch("k", "к"), ch("l", "л")),
            row(ch("m", "м"), ch("n", "н"), ch("o", "о")),
            row(ch("p", "п"), ch("r", "р"), ch("s", "с")),
            row(ch("t", "т"), ch("u", "у"), ch("f", "ф")),
            row(ch("h", "х"), ch("ts", "ц"), ch("ch", "ч")),
            row(ch("sh", "ш"), ch("shch", "щ"), ch("hard", "ъ")),
            row(ch("y", "ы"), ch("soft", "ь", listOf("ъ")), ch("eh", "э")),
            row(ch("yu", "ю"), ch("ya", "я"), shiftKey("ru_shift", shiftState))
        )
    }

    private fun buildUkrainianDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(id: String, c: String, variants: List<String> = emptyList()): KeySpec {
            val out = if (upper) c.uppercase() else c
            val mappedVar = if (upper) variants.map { it.uppercase() } else variants
            return KeySpec(id = "uk_$id", label = out, output = out, longPressVariants = mappedVar)
        }
        return listOf(
            row(ch("a", "а"), ch("b", "б"), ch("v", "в")),
            row(ch("g", "г", listOf("ґ")), ch("d", "д"), ch("e", "е", listOf("є"))),
            row(ch("ye", "є"), ch("zh", "ж"), ch("z", "з")),
            row(ch("y", "и"), ch("i", "і", listOf("ї")), ch("yi", "ї")),
            row(ch("j", "й"), ch("k", "к"), ch("l", "л")),
            row(ch("m", "м"), ch("n", "н"), ch("o", "о")),
            row(ch("p", "п"), ch("r", "р"), ch("s", "с")),
            row(ch("t", "т"), ch("u", "у"), ch("f", "ф")),
            row(ch("h", "х"), ch("ts", "ц"), ch("ch", "ч")),
            row(ch("sh", "ш"), ch("shch", "щ"), ch("soft", "ь")),
            row(ch("yu", "ю"), ch("ya", "я"), shiftKey("uk_shift", shiftState))
        )
    }

    private fun buildBulgarianDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(id: String, c: String): KeySpec {
            val out = if (upper) c.uppercase() else c
            return KeySpec(id = "bg_$id", label = out, output = out)
        }
        return listOf(
            row(ch("a", "а"), ch("b", "б"), ch("v", "в")),
            row(ch("g", "г"), ch("d", "д"), ch("e", "е")),
            row(ch("zh", "ж"), ch("z", "з"), ch("i", "и")),
            row(ch("j", "й"), ch("k", "к"), ch("l", "л")),
            row(ch("m", "м"), ch("n", "н"), ch("o", "о")),
            row(ch("p", "п"), ch("r", "р"), ch("s", "с")),
            row(ch("t", "т"), ch("u", "у"), ch("f", "ф")),
            row(ch("h", "х"), ch("ts", "ц"), ch("ch", "ч")),
            row(ch("sh", "ш"), ch("sht", "щ"), ch("er", "ъ")),
            row(ch("soft", "ь"), ch("yu", "ю"), ch("ya", "я")),
            row(key("bg_comma", ",", variants = listOf(";")), key("bg_dot", ".", variants = listOf("?", "!")), shiftKey("bg_shift", shiftState))
        )
    }

    private fun buildCyrillicCompactRows(
        prefix: String,
        shiftState: ShiftState,
        extraE: String?,
        extraG: String?,
        extraI: String?
    ): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun t9(id: String, num: String, chars: List<String>): KeySpec {
            val mapped = chars.map { if (upper) it.uppercase() else it.lowercase() }
            return KeySpec(
                id = "${prefix}_c$id",
                label = mapped.take(4).joinToString(""),
                subLabel = num,
                action = KeyAction.MULTI_TAP,
                cycleChars = mapped,
                longPressVariants = mapped + num
            )
        }
        val grp2 = buildList { add("а"); add("б"); add("в"); add("г"); if (extraG != null) add(extraG) }
        val grp3 = buildList { add("д"); add("е"); if (extraE != null) add(extraE); add("ж"); add("з") }
        val grp4 = buildList { add("и"); if (extraI != null) extraI.forEach { add(it.toString()) }; add("й"); add("к"); add("л") }
        return listOf(
            row(
                multi("${prefix}_c1", ".,?!", listOf(".", ",", "?", "!", "-"), sub = "1"),
                t9("2", "2", grp2),
                t9("3", "3", grp3)
            ),
            row(
                t9("4", "4", grp4),
                t9("5", "5", listOf("м", "н", "о", "п")),
                t9("6", "6", listOf("р", "с", "т", "у"))
            ),
            row(
                t9("7", "7", listOf("ф", "х", "ц", "ч")),
                t9("8", "8", listOf("ш", "щ", "ъ", "ы")),
                t9("9", "9", listOf("ь", "э", "ю", "я"))
            ),
            row(
                shiftKey("${prefix}_c_shift", shiftState),
                multi("${prefix}_c0", "0@#", listOf("0", "@", "#", "_"), sub = "0"),
                KeySpec(id = "${prefix}_c_sym", label = "123", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY)
            )
        )
    }

    private fun buildGreekDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun ch(id: String, lower: String, upperChar: String = lower.uppercase(), variants: List<String> = emptyList()): KeySpec {
            val out = if (upper) upperChar else lower
            val mappedVar = if (upper) variants.map { it.uppercase() } else variants
            return KeySpec(id = "el_$id", label = out, output = out, longPressVariants = mappedVar)
        }
        return listOf(
            row(ch("a", "α", "Α", listOf("ά")), ch("b", "β", "Β"), ch("g", "γ", "Γ")),
            row(ch("d", "δ", "Δ"), ch("e", "ε", "Ε", listOf("έ", "€")), ch("z", "ζ", "Ζ")),
            row(ch("h", "η", "Η", listOf("ή")), ch("th", "θ", "Θ"), ch("i", "ι", "Ι", listOf("ί", "ϊ", "ΐ"))),
            row(ch("k", "κ", "Κ"), ch("l", "λ", "Λ"), ch("m", "μ", "Μ")),
            row(ch("n", "ν", "Ν"), ch("x", "ξ", "Ξ"), ch("o", "ο", "Ο", listOf("ό"))),
            row(ch("p", "π", "Π"), ch("r", "ρ", "Ρ"), ch("s", "σ", "Σ", listOf("ς"))),
            row(ch("t", "τ", "Τ"), ch("u", "υ", "Υ", listOf("ύ", "ϋ", "ΰ")), ch("f", "φ", "Φ")),
            row(ch("ch", "χ", "Χ"), ch("ps", "ψ", "Ψ"), ch("w", "ω", "Ω", listOf("ώ"))),
            row(ch("sf", "ς", "Σ"), key("el_dot", ".", variants = listOf(",", ";", "!")), shiftKey("el_shift", shiftState))
        )
    }

    private fun buildGreekCompactRows(shiftState: ShiftState): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun t9(id: String, num: String, chars: List<String>): KeySpec {
            val mapped = chars.map { if (upper) it.uppercase() else it.lowercase() }
            return KeySpec(
                id = "el_c$id",
                label = mapped.take(3).joinToString(""),
                subLabel = num,
                action = KeyAction.MULTI_TAP,
                cycleChars = mapped,
                longPressVariants = mapped + num
            )
        }
        return listOf(
            row(
                multi("el_c1", ".,;!", listOf(".", ",", ";", "!", "-"), sub = "1"),
                t9("2", "2", listOf("α", "β", "γ", "ά")),
                t9("3", "3", listOf("δ", "ε", "ζ", "έ"))
            ),
            row(
                t9("4", "4", listOf("η", "θ", "ι", "ή", "ί")),
                t9("5", "5", listOf("κ", "λ", "μ")),
                t9("6", "6", listOf("ν", "ξ", "ο", "ό"))
            ),
            row(
                t9("7", "7", listOf("π", "ρ", "σ", "ς")),
                t9("8", "8", listOf("τ", "υ", "φ", "ύ")),
                t9("9", "9", listOf("χ", "ψ", "ω", "ώ"))
            ),
            row(
                shiftKey("el_c_shift", shiftState),
                multi("el_c0", "0@#", listOf("0", "@", "#", "_"), sub = "0"),
                KeySpec(id = "el_c_sym", label = "123", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY)
            )
        )
    }

    private fun buildHebrewDirectRows(): List<List<KeySpec>> = listOf(
        row(key("he_g", "ג"), key("he_b", "ב"), key("he_a", "א")),
        row(key("he_v", "ו"), key("he_h", "ה"), key("he_d", "ד")),
        row(key("he_t", "ט"), key("he_ch", "ח"), key("he_z", "ז")),
        row(key("he_l", "ל"), key("he_k", "כ", variants = listOf("ך")), key("he_y", "י")),
        row(key("he_s", "ס"), key("he_n", "נ", variants = listOf("ן")), key("he_m", "מ", variants = listOf("ם"))),
        row(key("he_ts", "צ", variants = listOf("ץ")), key("he_p", "פ", variants = listOf("ף")), key("he_ay", "ע")),
        row(key("he_sh", "ש"), key("he_r", "ר"), key("he_q", "ק")),
        row(key("he_mf", "ם"), key("he_kf", "ך"), key("he_tv", "ת")),
        row(key("he_tsf", "ץ"), key("he_pf", "ף"), key("he_nf", "ן")),
        row(key("he_qmark", "?", variants = listOf("!", ":")), key("he_dot", ".", variants = listOf("'", "\"", "-")), key("he_comma", ",", variants = listOf("₪", ";")))
    )

    private fun buildHebrewCompactRows(): List<List<KeySpec>> = listOf(
        row(
            multi("he_c3", "ז ח ט", listOf("ז", "ח", "ט")),
            multi("he_c2", "ד ה ו", listOf("ד", "ה", "ו")),
            multi("he_c1", "א ב ג", listOf("א", "ב", "ג"))
        ),
        row(
            multi("he_c6", "ס ע פ ף", listOf("ס", "ע", "פ", "ף")),
            multi("he_c5", "מ ם נ ן", listOf("מ", "ם", "נ", "ן")),
            multi("he_c4", "י כ ך ל", listOf("י", "כ", "ך", "ל"))
        ),
        row(
            multi("he_c9", ".,?!", listOf(".", ",", "?", "!", "'")),
            multi("he_c8", "ש ת", listOf("ש", "ת")),
            multi("he_c7", "צ ץ ק ר", listOf("צ", "ץ", "ק", "ר"))
        ),
        row(
            KeySpec(id = "he_c_sym", label = "123", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY),
            multi("he_c0", "0₪-", listOf("0", "₪", "-", "\"")),
            multi("he_c10", "ך ם ן ף ץ", listOf("ך", "ם", "ן", "ף", "ץ"))
        )
    )

    // -------------------------------------------------------------------------
    // Tier 2: Major Asian Scripts (Hindi, Bengali, Thai, Korean Hangul)
    // -------------------------------------------------------------------------

    private fun buildHindiDirectRows(): List<List<KeySpec>> = listOf(
        row(key("hi_aa", "ा", variants = listOf("आ", "अ")), key("hi_i", "ि", variants = listOf("इ", "ी", "ई")), key("hi_ii", "ी", variants = listOf("ई", "ि", "इ"))),
        row(key("hi_u", "ु", variants = listOf("उ", "ू", "ऊ")), key("hi_e", "े", variants = listOf("ए", "ै", "ऐ")), key("hi_o", "ो", variants = listOf("ओ", "ौ", "औ"))),
        row(key("hi_hal", "्", variants = listOf("ं", "ँ", "ः")), key("hi_an", "ं", variants = listOf("ँ", "ः", "ृ")), key("hi_a", "अ", variants = listOf("आ", "इ", "ई", "उ", "ऊ", "ए", "ऐ", "ओ", "औ"))),
        row(key("hi_ka", "क", variants = listOf("क़", "क्ष")), key("hi_kha", "ख", variants = listOf("ख़")), key("hi_ga", "ग", variants = listOf("घ", "ग़"))),
        row(key("hi_ca", "च", variants = listOf("छ")), key("hi_ja", "ज", variants = listOf("झ", "ज़", "ज्ञ")), key("hi_tta", "ट", variants = listOf("ठ"))),
        row(key("hi_dda", "ड", variants = listOf("ढ", "ड़", "ढ़")), key("hi_nna", "ण"), key("hi_ta", "त", variants = listOf("थ", "त्र"))),
        row(key("hi_tha", "थ"), key("hi_da", "द", variants = listOf("ध")), key("hi_dha", "ध")),
        row(key("hi_na", "न", variants = listOf("ञ", "ङ")), key("hi_pa", "प", variants = listOf("फ़")), key("hi_pha", "फ")),
        row(key("hi_ba", "ब", variants = listOf("भ")), key("hi_bha", "भ"), key("hi_ma", "म")),
        row(key("hi_ya", "य"), key("hi_ra", "र", variants = listOf("ऋ", "ृ")), key("hi_la", "ल", variants = listOf("ळ"))),
        row(key("hi_va", "व"), key("hi_sha", "श", variants = listOf("ष")), key("hi_sa", "स")),
        row(key("hi_ha", "ह"), key("hi_uu", "ू", variants = listOf("ऊ", "ै", "ौ")), key("hi_danda", "।", variants = listOf(".", ",", "?", "!")))
    )

    private fun buildHindiCompactRows(): List<List<KeySpec>> = listOf(
        row(
            multi("hi_c1", "ा ि ी ु े ो", listOf("ा", "ि", "ी", "ु", "ू", "े", "ै", "ो", "ौ", "्", "ं")),
            multi("hi_c2", "अ आ इ उ ए", listOf("अ", "आ", "इ", "ई", "उ", "ऊ", "ए", "ऐ", "ओ", "औ")),
            multi("hi_c3", "क ख ग घ", listOf("क", "ख", "ग", "घ"))
        ),
        row(
            multi("hi_c4", "च छ ज झ", listOf("च", "छ", "ज", "झ")),
            multi("hi_c5", "ट ठ ड ढ ण", listOf("ट", "ठ", "ड", "ढ", "ण")),
            multi("hi_c6", "त थ द ध न", listOf("त", "थ", "द", "ध", "न"))
        ),
        row(
            multi("hi_c7", "प फ ब भ म", listOf("प", "फ", "ब", "भ", "म")),
            multi("hi_c8", "य र ल व", listOf("य", "र", "ल", "व")),
            multi("hi_c9", "श ष स ह", listOf("श", "ष", "स", "ह"))
        ),
        row(
            KeySpec(id = "hi_c_sym", label = "123", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY),
            multi("hi_c0", "् ं ँ ः", listOf("्", "ं", "ँ", "ः", "ृ")),
            multi("hi_c10", "। . , ?", listOf("।", ".", ",", "?", "!"))
        )
    )

    private fun buildBengaliDirectRows(): List<List<KeySpec>> = listOf(
        row(key("bn_aa", "া", variants = listOf("আ", "অ")), key("bn_i", "ি", variants = listOf("ই", "ী", "ঈ")), key("bn_ii", "ী", variants = listOf("ঈ", "ি", "ই"))),
        row(key("bn_u", "ু", variants = listOf("উ", "ূ", "ঊ")), key("bn_e", "ে", variants = listOf("এ", "ৈ", "ঐ")), key("bn_o", "ো", variants = listOf("ও", "ৌ", "ঔ"))),
        row(key("bn_has", "্", variants = listOf("ং", "ঃ", "ঁ")), key("bn_an", "ং", variants = listOf("ঁ", "ঃ", "ৃ")), key("bn_a", "অ", variants = listOf("আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ"))),
        row(key("bn_ka", "ক", variants = listOf("খ")), key("bn_kha", "খ"), key("bn_ga", "গ", variants = listOf("ঘ"))),
        row(key("bn_ca", "চ", variants = listOf("ছ")), key("bn_ja", "জ", variants = listOf("ঝ")), key("bn_tta", "ট", variants = listOf("ঠ"))),
        row(key("bn_dda", "ড", variants = listOf("ঢ", "ড়", "ঢ়")), key("bn_nna", "ণ"), key("bn_ta", "ত", variants = listOf("থ", "ৎ"))),
        row(key("bn_tha", "থ"), key("bn_da", "দ", variants = listOf("ধ")), key("bn_dha", "ধ")),
        row(key("bn_na", "ন", variants = listOf("ঞ", "ঙ")), key("bn_pa", "প", variants = listOf("ফ")), key("bn_pha", "ফ")),
        row(key("bn_ba", "ব", variants = listOf("ভ")), key("bn_bha", "ভ"), key("bn_ma", "ম")),
        row(key("bn_ya", "য", variants = listOf("য়")), key("bn_ra", "র", variants = listOf("ঋ", "ৃ")), key("bn_la", "ল")),
        row(key("bn_sha", "শ", variants = listOf("ষ")), key("bn_sa", "স", variants = listOf("ষ")), key("bn_ha", "হ")),
        row(key("bn_uu", "ূ", variants = listOf("ঊ", "ৈ", "ৌ")), key("bn_yya", "য়", variants = listOf("ড়", "ঢ়")), key("bn_danda", "।", variants = listOf(".", ",", "?", "!")))
    )

    private fun buildBengaliCompactRows(): List<List<KeySpec>> = listOf(
        row(
            multi("bn_c1", "া ি ী ু ে ো", listOf("া", "ি", "ী", "ু", "ূ", "ে", "ৈ", "ো", "ৌ", "্", "ং")),
            multi("bn_c2", "অ আ ই উ এ", listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ")),
            multi("bn_c3", "ক খ গ ঘ", listOf("ক", "খ", "গ", "ঘ"))
        ),
        row(
            multi("bn_c4", "চ ছ জ ঝ", listOf("চ", "ছ", "জ", "ঝ")),
            multi("bn_c5", "ট ঠ ড ঢ ণ", listOf("ট", "ঠ", "ড", "ঢ", "ণ")),
            multi("bn_c6", "ত থ দ ধ ন", listOf("ত", "থ", "দ", "ধ", "ন"))
        ),
        row(
            multi("bn_c7", "প ফ ব ভ ম", listOf("প", "ফ", "ব", "ভ", "ম")),
            multi("bn_c8", "য র ল য়", listOf("য", "র", "ল", "য়", "ড়")),
            multi("bn_c9", "শ ষ স হ", listOf("শ", "ষ", "স", "হ"))
        ),
        row(
            KeySpec(id = "bn_c_sym", label = "123", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY),
            multi("bn_c0", "্ ং ঃ ঁ", listOf("্", "ং", "ঃ", "ঁ", "ৎ")),
            multi("bn_c10", "। . , ?", listOf("।", ".", ",", "?", "!"))
        )
    )

    private fun buildThaiDirectRows(): List<List<KeySpec>> = listOf(
        row(key("th_aa", "า", variants = listOf("ำ", "ะ")), key("th_i", "ิ", variants = listOf("ี", "ึ", "ื")), key("th_ii", "ี", variants = listOf("ิ", "ึ", "ื"))),
        row(key("th_u", "ุ", variants = listOf("ู")), key("th_e", "เ", variants = listOf("แ", "โ", "ไ", "ใ")), key("th_ae", "แ", variants = listOf("โ", "ไ", "ใ"))),
        row(key("th_ai", "ไ", variants = listOf("ใ", "โ")), key("th_ek", "่", variants = listOf("้", "๊", "๋", "์")), key("th_tho", "้", variants = listOf("่", "๊", "๋", "์"))),
        row(key("th_han", "ั", variants = listOf("ะ", "ำ", "็")), key("th_ko", "ก", variants = listOf("ข", "ค", "ฆ")), key("th_kho", "ข", variants = listOf("ค", "ฆ"))),
        row(key("th_kho2", "ค", variants = listOf("ฆ", "ข")), key("th_ngo", "ง"), key("th_cho", "จ", variants = listOf("ฉ", "ช", "ซ"))),
        row(key("th_cho2", "ช", variants = listOf("ฉ", "ซ", "ฌ")), key("th_do", "ด", variants = listOf("ฎ", "ต", "ฏ")), key("th_to", "ต", variants = listOf("ฏ", "ถ", "ท"))),
        row(key("th_tho2", "ท", variants = listOf("ธ", "ถ", "ฐ", "ฑ", "ฒ")), key("th_no", "น", variants = listOf("ณ")), key("th_bo", "บ", variants = listOf("ป", "ผ", "ฝ"))),
        row(key("th_po", "ป", variants = listOf("ผ", "ฝ", "พ", "ฟ")), key("th_pho", "พ", variants = listOf("ภ", "ฟ", "ผ", "ฝ")), key("th_mo", "ม")),
        row(key("th_yo", "ย", variants = listOf("ญ")), key("th_ro", "ร", variants = listOf("ฤ")), key("th_lo", "ล", variants = listOf("ฬ"))),
        row(key("th_wo", "ว"), key("th_so", "ส", variants = listOf("ศ", "ษ", "ซ")), key("th_ho", "ห", variants = listOf("ฮ"))),
        row(key("th_o", "อ"), key("th_a", "ะ", variants = listOf("ำ", "ั")), key("th_oo", "โ", variants = listOf("ไ", "ใ"))),
        row(key("th_uu", "ู", variants = listOf("ุ")), key("th_thant", "์", variants = listOf("็", "ๆ", "ฯ")), key("th_dot", ".", variants = listOf(",", "?", "!")))
    )

    private fun buildThaiCompactRows(): List<List<KeySpec>> = listOf(
        row(
            multi("th_c1", "า ิ ี ุ ู ั", listOf("า", "ิ", "ี", "ึ", "ื", "ุ", "ู", "ั", "ะ", "ำ")),
            multi("th_c2", "เ แ โ ไ ใ", listOf("เ", "แ", "โ", "ไ", "ใ")),
            multi("th_c3", "่ ้ ๊ ๋ ์", listOf("่", "้", "๊", "๋", "์", "็", "ๆ"))
        ),
        row(
            multi("th_c4", "ก ข ค ง จ", listOf("ก", "ข", "ค", "ฆ", "ง", "จ")),
            multi("th_c5", "ฉ ช ซ ด ต", listOf("ฉ", "ช", "ซ", "ด", "ฎ", "ต", "ฏ")),
            multi("th_c6", "ถ ท ธ น ณ", listOf("ถ", "ท", "ธ", "น", "ณ"))
        ),
        row(
            multi("th_c7", "บ ป ผ พ ฟ ม", listOf("บ", "ป", "ผ", "ฝ", "พ", "ฟ", "ภ", "ม")),
            multi("th_c8", "ย ร ล ว", listOf("ย", "ญ", "ร", "ล", "ว")),
            multi("th_c9", "ศ ษ ส ห อ ฮ", listOf("ศ", "ษ", "ส", "ห", "อ", "ฮ"))
        ),
        row(
            KeySpec(id = "th_c_sym", label = "123", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY),
            multi("th_c0", ".,?!", listOf(".", ",", "?", "!", "฿")),
            multi("th_c10", "ๆ ฯ ฿", listOf("ๆ", "ฯ", "฿", "-"))
        )
    )

    /**
     * Korean Hangul Dubeolsik 3-Column Direct Layout (9 rows x 3 = 27 keys).
     * Pairs with [com.floatcol3.keyboard.engine.HangulComposer] for real-time syllable composition
     * and step-by-step Backspace decomposition. Shift activates tense consonants (ㄲㄸㅃㅆㅉ) and ㅒ/ㅖ.
     */
    private fun buildKoreanDirectRows(shiftState: ShiftState): List<List<KeySpec>> {
        val shifted = shiftState != ShiftState.OFF
        fun jamo(id: String, base: String, shiftChar: String = base, variants: List<String> = emptyList()): KeySpec {
            val out = if (shifted) shiftChar else base
            return KeySpec(id = "ko_$id", label = out, output = out, longPressVariants = variants)
        }
        return listOf(
            row(jamo("g", "ㄱ", "ㄲ", listOf("ㄲ")), jamo("n", "ㄴ"), jamo("d", "ㄷ", "ㄸ", listOf("ㄸ"))),
            row(jamo("r", "ㄹ"), jamo("m", "ㅁ"), jamo("b", "ㅂ", "ㅃ", listOf("ㅃ"))),
            row(jamo("s", "ㅅ", "ㅆ", listOf("ㅆ")), jamo("ng", "ㅇ"), jamo("j", "ㅈ", "ㅉ", listOf("ㅉ"))),
            row(jamo("ch", "ㅊ"), jamo("k", "ㅋ"), jamo("t", "ㅌ")),
            row(jamo("p", "ㅍ"), jamo("h", "ㅎ"), jamo("a", "ㅏ", variants = listOf("ㅐ", "ㅑ"))),
            row(jamo("ya", "ㅑ", variants = listOf("ㅒ")), jamo("eo", "ㅓ", variants = listOf("ㅔ", "ㅕ")), jamo("yeo", "ㅕ", variants = listOf("ㅖ"))),
            row(jamo("o", "ㅗ"), jamo("yo", "ㅛ"), jamo("u", "ㅜ")),
            row(jamo("yu", "ㅠ"), jamo("eu", "ㅡ"), jamo("i", "ㅣ")),
            row(jamo("ae", "ㅐ", "ㅒ", listOf("ㅒ")), jamo("e", "ㅔ", "ㅖ", listOf("ㅖ")), shiftKey("ko_shift", shiftState))
        )
    }

    private fun buildKoreanCompactRows(shiftState: ShiftState): List<List<KeySpec>> {
        val shifted = shiftState != ShiftState.OFF
        return listOf(
            row(
                multi("ko_c1", "ㄱ ㅋ ㄲ", if (shifted) listOf("ㄲ", "ㄱ", "ㅋ") else listOf("ㄱ", "ㅋ", "ㄲ")),
                multi("ko_c2", "ㄴ ㄹ", listOf("ㄴ", "ㄹ")),
                multi("ko_c3", "ㄷ ㅌ ㄸ", if (shifted) listOf("ㄸ", "ㄷ", "ㅌ") else listOf("ㄷ", "ㅌ", "ㄸ"))
            ),
            row(
                multi("ko_c4", "ㅂ ㅍ ㅃ", if (shifted) listOf("ㅃ", "ㅂ", "ㅍ") else listOf("ㅂ", "ㅍ", "ㅃ")),
                multi("ko_c5", "ㅅ ㅎ ㅆ", if (shifted) listOf("ㅆ", "ㅅ", "ㅎ") else listOf("ㅅ", "ㅎ", "ㅆ")),
                multi("ko_c6", "ㅈ ㅊ ㅉ", if (shifted) listOf("ㅉ", "ㅈ", "ㅊ") else listOf("ㅈ", "ㅊ", "ㅉ"))
            ),
            row(
                multi("ko_c7", "ㅇ ㅁ", listOf("ㅇ", "ㅁ")),
                multi("ko_c8", "ㅏ ㅑ ㅓ ㅕ", listOf("ㅏ", "ㅑ", "ㅓ", "ㅕ", "ㅐ", "ㅔ")),
                multi("ko_c9", "ㅗ ㅛ ㅜ ㅠ", listOf("ㅗ", "ㅛ", "ㅜ", "ㅠ", "ㅡ", "ㅣ"))
            ),
            row(
                shiftKey("ko_c_shift", shiftState),
                multi("ko_c0", "ㅡ ㅣ ㅐ ㅔ", listOf("ㅡ", "ㅣ", "ㅐ", "ㅔ", "ㅒ", "ㅖ")),
                KeySpec(id = "ko_c_sym", label = "123", action = KeyAction.TOGGLE_SYMBOLS, style = KeyStyle.SECONDARY)
            )
        )
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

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
