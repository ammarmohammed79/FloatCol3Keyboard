package com.floatcol3.keyboard.model

enum class KeyboardLanguage(
    val badge: String,
    val isRtlScript: Boolean,
    val usesArabicNumerals: Boolean,
    val supportsShiftCase: Boolean,
    val supportsAutoCaps: Boolean,
    val speechLocale: String,
    val spaceLabel: String,
    val displayNameEn: String,
    val nativeName: String
) {
    // Original 6 languages
    ARABIC("ع", true, true, false, false, "ar-IQ", "مسافة", "Arabic", "العربية"),
    ENGLISH("EN", false, false, true, true, "en-US", "Space", "English", "English"),
    KURDISH("کو", true, true, false, false, "ckb-IQ", "بۆشایی", "Kurdish (Sorani)", "کوردی"),
    PERSIAN("فا", true, true, false, false, "fa-IR", "فاصله", "Persian", "فارسی"),
    TURKISH("TR", false, false, true, true, "tr-TR", "Boşluk", "Turkish", "Türkçe"),
    FRENCH("FR", false, false, true, true, "fr-FR", "Espace", "French", "Français"),

    // Tier 1: Arabic-script (+2)
    URDU("ار", true, true, false, false, "ur-PK", "وقفہ", "Urdu", "اردو"),
    PASHTO("پښ", true, true, false, false, "ps-AF", "تش ځای", "Pashto", "پښتو"),

    // Tier 1: Global Latin-script (+10)
    SPANISH("ES", false, false, true, true, "es-ES", "Espacio", "Spanish", "Español"),
    PORTUGUESE("PT", false, false, true, true, "pt-BR", "Espaço", "Portuguese", "Português"),
    INDONESIAN("ID", false, false, true, true, "id-ID", "Spasi", "Indonesian", "Indonesia"),
    GERMAN("DE", false, false, true, true, "de-DE", "Leertaste", "German", "Deutsch"),
    VIETNAMESE("VI", false, false, true, true, "vi-VN", "Cách", "Vietnamese", "Tiếng Việt"),
    ITALIAN("IT", false, false, true, true, "it-IT", "Spazio", "Italian", "Italiano"),
    POLISH("PL", false, false, true, true, "pl-PL", "Spacja", "Polish", "Polski"),
    DUTCH("NL", false, false, true, true, "nl-NL", "Spatie", "Dutch", "Nederlands"),
    ROMANIAN("RO", false, false, true, true, "ro-RO", "Spațiu", "Romanian", "Română"),
    SWEDISH("SV", false, false, true, true, "sv-SE", "Mellanslag", "Swedish", "Svenska"),

    // Tier 1: Cyrillic, Greek, Hebrew & Kurmanji (+6)
    RUSSIAN("RU", false, false, true, true, "ru-RU", "Пробел", "Russian", "Русский"),
    UKRAINIAN("UK", false, false, true, true, "uk-UA", "Пробіл", "Ukrainian", "Українська"),
    BULGARIAN("BG", false, false, true, true, "bg-BG", "Интервал", "Bulgarian", "Български"),
    GREEK("EL", false, false, true, true, "el-GR", "Διάστημα", "Greek", "Ελληνικά"),
    HEBREW("עב", true, false, false, false, "he-IL", "רווח", "Hebrew", "עברית"),
    KURMANJI("KU", false, false, true, true, "ku-TR", "Valahî", "Kurdish (Kurmanji)", "Kurmancî"),

    // Tier 2: Major Asian Scripts (+4)
    HINDI("हि", false, false, false, false, "hi-IN", "स्पेस", "Hindi", "हिन्दी"),
    BENGALI("বা", false, false, false, false, "bn-BD", "স্পেস", "Bengali", "বাংলা"),
    THAI("ไท", false, false, false, false, "th-TH", "เว้นวรรค", "Thai", "ไทย"),
    KOREAN("한", false, false, true, false, "ko-KR", "간격", "Korean", "한국어");

    companion object {
        fun fromName(name: String?): KeyboardLanguage =
            entries.firstOrNull { it.name == name } ?: ARABIC
    }
}

enum class LayoutMode {
    /** Every letter gets its own dedicated key arranged vertically in 3 columns. */
    DIRECT_3COL,
    /** Classic compact 3x4 multi-tap keypad with long-press direct letter popup. */
    COMPACT_3X4
}

enum class ArabicOrder {
    ALPHABETICAL,
    FREQUENCY
}

enum class KeyShape(val key: String) {
    ROUNDED("rounded"),
    PILL("pill"),
    SHARP("sharp"),
    OUTLINED("outlined"),
    TACTILE_3D("tactile_3d");

    companion object {
        fun fromKey(key: String?): KeyShape =
            entries.firstOrNull { it.key == key } ?: ROUNDED
    }
}

enum class EnterIconType {
    RETURN,
    SEARCH,
    SEND,
    DONE,
    NEXT
}

enum class ShiftState {
    OFF,
    ONCE,
    CAPS_LOCK
}

enum class KeyFontStyle(val key: String) {
    DEFAULT("default"),
    MONOSPACE("monospace"),
    SERIF("serif"),
    SANS_CONDENSED("condensed");

    companion object {
        fun fromKey(key: String?): KeyFontStyle =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class QuickProfile {
    CHAT,
    GAMING,
    WORK
}

data class TypingStats(
    val totalWords: Long = 0L,
    val totalKeys: Long = 0L,
    val shortcutsExpanded: Long = 0L,
    val peakWpm: Int = 0
)

enum class KeyAction {
    CHARACTER,
    MULTI_TAP,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    TOGGLE_SYMBOLS,
    TOGGLE_SYMBOLS_PAGE,
    TOGGLE_LANGUAGE
}

enum class KeyStyle {
    NORMAL,
    SECONDARY,
    ACCENT
}

data class CustomKeyOverride(
    val label: String,
    val output: String = label,
    /** Null keeps the layout's default secondary characters; emptyList clears them; non-empty replaces them. */
    val longPressVariants: List<String>? = null
)

data class KeySpec(
    val id: String,
    val label: String,
    val subLabel: String? = null,
    val action: KeyAction = KeyAction.CHARACTER,
    val output: String = label,
    val cycleChars: List<String> = emptyList(),
    val longPressVariants: List<String> = emptyList(),
    val style: KeyStyle = KeyStyle.NORMAL
)

data class KeyboardThemePalette(
    val id: String,
    val panelBg: Int,
    val panelStroke: Int,
    val headerBg: Int,
    val keyNormalBg: Int,
    val keyNormalPressed: Int,
    val keySecondaryBg: Int,
    val keyAccentBg: Int,
    val keyText: Int,
    val keySubText: Int,
    val accentText: Int,
    val handleColor: Int,
    val popupBg: Int
)

/**
 * 16 built-in themes (8 dark + 8 light) plus CUSTOM user-defined palette.
 */
enum class KeyboardTheme(
    val key: String,
    val isLight: Boolean,
    val palette: KeyboardThemePalette
) {
    // --- Dark Themes (8) ---
    SLATE(
        key = "slate",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "slate",
            panelBg = 0xEE0F172A.toInt(),
            panelStroke = 0xFF334155.toInt(),
            headerBg = 0xFF1E293B.toInt(),
            keyNormalBg = 0xFF1E293B.toInt(),
            keyNormalPressed = 0xFF334155.toInt(),
            keySecondaryBg = 0xFF293548.toInt(),
            keyAccentBg = 0xFF0284C7.toInt(),
            keyText = 0xFFF8FAFC.toInt(),
            keySubText = 0xFF94A3B8.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF38BDF8.toInt(),
            popupBg = 0xFF0B1120.toInt()
        )
    ),
    AMOLED(
        key = "amoled",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "amoled",
            panelBg = 0xF5000000.toInt(),
            panelStroke = 0xFF27272A.toInt(),
            headerBg = 0xFF0A0A0C.toInt(),
            keyNormalBg = 0xFF121216.toInt(),
            keyNormalPressed = 0xFF27272A.toInt(),
            keySecondaryBg = 0xFF1C1C22.toInt(),
            keyAccentBg = 0xFF06B6D4.toInt(),
            keyText = 0xFFFFFFFF.toInt(),
            keySubText = 0xFFA1A1AA.toInt(),
            accentText = 0xFF041C24.toInt(),
            handleColor = 0xFF22D3EE.toInt(),
            popupBg = 0xFF000000.toInt()
        )
    ),
    MIDNIGHT(
        key = "midnight",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "midnight",
            panelBg = 0xEE0B1026.toInt(),
            panelStroke = 0xFF2D3A6B.toInt(),
            headerBg = 0xFF151E3F.toInt(),
            keyNormalBg = 0xFF19244D.toInt(),
            keyNormalPressed = 0xFF2C3E7A.toInt(),
            keySecondaryBg = 0xFF222E5E.toInt(),
            keyAccentBg = 0xFF6366F1.toInt(),
            keyText = 0xFFEEF2FF.toInt(),
            keySubText = 0xFFA5B4FC.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF818CF8.toInt(),
            popupBg = 0xFF070B1A.toInt()
        )
    ),
    EMERALD(
        key = "emerald",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "emerald",
            panelBg = 0xEE061A17.toInt(),
            panelStroke = 0xFF164E43.toInt(),
            headerBg = 0xFF0C2B26.toInt(),
            keyNormalBg = 0xFF10352F.toInt(),
            keyNormalPressed = 0xFF1A5249.toInt(),
            keySecondaryBg = 0xFF134039.toInt(),
            keyAccentBg = 0xFF10B981.toInt(),
            keyText = 0xFFECFDF5.toInt(),
            keySubText = 0xFF6EE7B7.toInt(),
            accentText = 0xFF022C22.toInt(),
            handleColor = 0xFF34D399.toInt(),
            popupBg = 0xFF03110E.toInt()
        )
    ),
    ROSE(
        key = "rose",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "rose",
            panelBg = 0xEE1F0B14.toInt(),
            panelStroke = 0xFF5C1F38.toInt(),
            headerBg = 0xFF301120.toInt(),
            keyNormalBg = 0xFF3B1627.toInt(),
            keyNormalPressed = 0xFF5E223D.toInt(),
            keySecondaryBg = 0xFF4A1B31.toInt(),
            keyAccentBg = 0xFFF43F5E.toInt(),
            keyText = 0xFFFFF1F2.toInt(),
            keySubText = 0xFFFDA4AF.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFFFB7185.toInt(),
            popupBg = 0xFF15070D.toInt()
        )
    ),
    AMBER(
        key = "amber",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "amber",
            panelBg = 0xEE1C140A.toInt(),
            panelStroke = 0xFF593D16.toInt(),
            headerBg = 0xFF2B1F0F.toInt(),
            keyNormalBg = 0xFF362713.toInt(),
            keyNormalPressed = 0xFF573E1E.toInt(),
            keySecondaryBg = 0xFF453118.toInt(),
            keyAccentBg = 0xFFF59E0B.toInt(),
            keyText = 0xFFFFFBEB.toInt(),
            keySubText = 0xFFFCD34D.toInt(),
            accentText = 0xFF1C140A.toInt(),
            handleColor = 0xFFFBBF24.toInt(),
            popupBg = 0xFF120C05.toInt()
        )
    ),
    PURPLE(
        key = "purple",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "purple",
            panelBg = 0xEE150D26.toInt(),
            panelStroke = 0xFF462B7A.toInt(),
            headerBg = 0xFF21143B.toInt(),
            keyNormalBg = 0xFF291A4A.toInt(),
            keyNormalPressed = 0xFF432A78.toInt(),
            keySecondaryBg = 0xFF34215E.toInt(),
            keyAccentBg = 0xFFA855F7.toInt(),
            keyText = 0xFFFAF5FF.toInt(),
            keySubText = 0xFFD8B4FE.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFFC084FC.toInt(),
            popupBg = 0xFF0E081B.toInt()
        )
    ),
    CYBER(
        key = "cyber",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "cyber",
            panelBg = 0xF0090915.toInt(),
            panelStroke = 0xFFE11D8F.toInt(),
            headerBg = 0xFF14132A.toInt(),
            keyNormalBg = 0xFF181733.toInt(),
            keyNormalPressed = 0xFF2A2857.toInt(),
            keySecondaryBg = 0xFF231942.toInt(),
            keyAccentBg = 0xFF00E5C3.toInt(),
            keyText = 0xFFECFEFF.toInt(),
            keySubText = 0xFFF472B6.toInt(),
            accentText = 0xFF061A17.toInt(),
            handleColor = 0xFF00F5D4.toInt(),
            popupBg = 0xFF05050D.toInt()
        )
    ),

    // --- Light Themes (8) ---
    LIGHT(
        key = "light",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "light",
            panelBg = 0xF4F8FAFC.toInt(),
            panelStroke = 0xFFCBD5E1.toInt(),
            headerBg = 0xFFE2E8F0.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFE2E8F0.toInt(),
            keySecondaryBg = 0xFFE2E8F0.toInt(),
            keyAccentBg = 0xFF0284C7.toInt(),
            keyText = 0xFF0F172A.toInt(),
            keySubText = 0xFF64748B.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF0284C7.toInt(),
            popupBg = 0xFFFFFFFF.toInt()
        )
    ),
    PAPER(
        key = "paper",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "paper",
            panelBg = 0xF6FFFFFF.toInt(),
            panelStroke = 0xFFE4E4E7.toInt(),
            headerBg = 0xFFF4F4F5.toInt(),
            keyNormalBg = 0xFFFAFAFA.toInt(),
            keyNormalPressed = 0xFFE4E4E7.toInt(),
            keySecondaryBg = 0xFFECECEF.toInt(),
            keyAccentBg = 0xFF18181B.toInt(),
            keyText = 0xFF18181B.toInt(),
            keySubText = 0xFF71717A.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF3F3F46.toInt(),
            popupBg = 0xFFFFFFFF.toInt()
        )
    ),
    OCEAN(
        key = "ocean",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "ocean",
            panelBg = 0xF4E0F2FE.toInt(),
            panelStroke = 0xFF7DD3FC.toInt(),
            headerBg = 0xFFBAE6FD.toInt(),
            keyNormalBg = 0xFFF0F9FF.toInt(),
            keyNormalPressed = 0xFFBAE6FD.toInt(),
            keySecondaryBg = 0xFFCCEBF9.toInt(),
            keyAccentBg = 0xFF0369A1.toInt(),
            keyText = 0xFF0C4A6E.toInt(),
            keySubText = 0xFF0284C7.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF0284C7.toInt(),
            popupBg = 0xFFF0F9FF.toInt()
        )
    ),
    CREAM(
        key = "cream",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "cream",
            panelBg = 0xF4FFFBEB.toInt(),
            panelStroke = 0xFFFDE68A.toInt(),
            headerBg = 0xFFFEF3C7.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFFEF3C7.toInt(),
            keySecondaryBg = 0xFFFEF3C7.toInt(),
            keyAccentBg = 0xFFD97706.toInt(),
            keyText = 0xFF451A03.toInt(),
            keySubText = 0xFFB45309.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFFD97706.toInt(),
            popupBg = 0xFFFFFBEB.toInt()
        )
    ),
    MINT(
        key = "mint",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "mint",
            panelBg = 0xF4ECFDF5.toInt(),
            panelStroke = 0xFFA7F3D0.toInt(),
            headerBg = 0xFFD1FAE5.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFD1FAE5.toInt(),
            keySecondaryBg = 0xFFD1FAE5.toInt(),
            keyAccentBg = 0xFF059669.toInt(),
            keyText = 0xFF064E3B.toInt(),
            keySubText = 0xFF047857.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF059669.toInt(),
            popupBg = 0xFFECFDF5.toInt()
        )
    ),
    BLOSSOM(
        key = "blossom",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "blossom",
            panelBg = 0xF4FFF1F2.toInt(),
            panelStroke = 0xFFFECDD3.toInt(),
            headerBg = 0xFFFFE4E6.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFFFE4E6.toInt(),
            keySecondaryBg = 0xFFFFE4E6.toInt(),
            keyAccentBg = 0xFFE11D48.toInt(),
            keyText = 0xFF4C0519.toInt(),
            keySubText = 0xFFBE123C.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFFE11D48.toInt(),
            popupBg = 0xFFFFF1F2.toInt()
        )
    ),
    LAVENDER(
        key = "lavender",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "lavender",
            panelBg = 0xF4F5F3FF.toInt(),
            panelStroke = 0xFFDDD6FE.toInt(),
            headerBg = 0xFFEDE9FE.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFEDE9FE.toInt(),
            keySecondaryBg = 0xFFEDE9FE.toInt(),
            keyAccentBg = 0xFF7C3AED.toInt(),
            keyText = 0xFF2E1065.toInt(),
            keySubText = 0xFF6D28D9.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF7C3AED.toInt(),
            popupBg = 0xFFF5F3FF.toInt()
        )
    ),
    SAND(
        key = "sand",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "sand",
            panelBg = 0xF4FAF5F0.toInt(),
            panelStroke = 0xFFE7D5C5.toInt(),
            headerBg = 0xFFF0E4D8.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFE7D5C5.toInt(),
            keySecondaryBg = 0xFFF0E4D8.toInt(),
            keyAccentBg = 0xFFC2410C.toInt(),
            keyText = 0xFF431407.toInt(),
            keySubText = 0xFF9A3412.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFFC2410C.toInt(),
            popupBg = 0xFFFAF5F0.toInt()
        )
    ),

    // --- Custom User Palette ---
    CUSTOM(
        key = "custom",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "custom",
            panelBg = 0xF4F8FAFC.toInt(),
            panelStroke = 0xFFCBD5E1.toInt(),
            headerBg = 0xFFE2E8F0.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFE2E8F0.toInt(),
            keySecondaryBg = 0xFFE2E8F0.toInt(),
            keyAccentBg = 0xFF0284C7.toInt(),
            keyText = 0xFF0F172A.toInt(),
            keySubText = 0xFF64748B.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF0284C7.toInt(),
            popupBg = 0xFFFFFFFF.toInt()
        )
    );

    companion object {
        fun fromKey(key: String?): KeyboardTheme =
            entries.firstOrNull { it.key == key } ?: SLATE
    }
}

data class KeyboardSettings(
    val language: KeyboardLanguage = KeyboardLanguage.ARABIC,
    val enabledLanguages: List<KeyboardLanguage> = listOf(KeyboardLanguage.ARABIC, KeyboardLanguage.ENGLISH),
    val layoutMode: LayoutMode = LayoutMode.DIRECT_3COL,
    val arabicOrder: ArabicOrder = ArabicOrder.ALPHABETICAL,
    val theme: KeyboardTheme = KeyboardTheme.SLATE,
    val autoDayNightTheme: Boolean = false,
    val dayTheme: KeyboardTheme = KeyboardTheme.PAPER,
    val nightTheme: KeyboardTheme = KeyboardTheme.SLATE,
    val keyShape: KeyShape = KeyShape.ROUNDED,
    val keyFontStyle: KeyFontStyle = KeyFontStyle.DEFAULT,
    val keyHeightDp: Int = 34,
    val keyTextSizeSp: Int = 16,
    val boldKeys: Boolean = false,
    val widthDp: Int = 188,
    val opacityPercent: Int = 95,
    val longPressDelayMs: Int = 350,
    val flickUpEnabled: Boolean = true,
    val edgePeekCollapsed: Boolean = false,
    val doubleSpacePeriod: Boolean = true,
    val autoCaps: Boolean = true,
    val useEasternArabicNumerals: Boolean = false,
    val bottomToolbar: Boolean = false,
    val swipeDownCollapse: Boolean = true,
    val showSecondaryHints: Boolean = true,
    val hapticEnabled: Boolean = true,
    val hapticStrength: Int = 50,
    val soundEnabled: Boolean = false,
    val snapToEdges: Boolean = true,
    val emojiEnabled: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val suggestionsFloatingBarEnabled: Boolean = false,
    val suggestionsFloatingPanelEnabled: Boolean = false,
    val autoReturnFromSymbols: Boolean = true,
    val autoExpandShortcuts: Boolean = true,
    val showClipboardBtn: Boolean = true,
    val showEditPadBtn: Boolean = true,
    val showCalcBtn: Boolean = true,
    val showOpacityBtn: Boolean = true,
    val showVoiceBtn: Boolean = true,
    val showIncognitoBtn: Boolean = true,
    val backgroundImagePath: String = "",
    val backgroundDimPercent: Int = 45,
    val customPanelColor: Int = 0xFFF8FAFC.toInt(),
    val customKeyColor: Int = 0xFFFFFFFF.toInt(),
    val customAccentColor: Int = 0xFF0284C7.toInt(),
    val posX: Float = -1f,
    val posY: Float = -1f,
    val landPosX: Float = -1f,
    val landPosY: Float = -1f,
    val sugBarPosX: Float = -1f,
    val sugBarPosY: Float = -1f,
    val sugPanelPosX: Float = -1f,
    val sugPanelPosY: Float = -1f,
    val customKeys: Map<String, CustomKeyOverride> = emptyMap(),
    val textShortcuts: Map<String, String> = DEFAULT_SHORTCUTS
) {
    fun anySuggestionsEnabled(): Boolean =
        suggestionsEnabled || suggestionsFloatingBarEnabled || suggestionsFloatingPanelEnabled

    fun maxSuggestionCount(): Int = when {
        suggestionsFloatingPanelEnabled -> 9
        suggestionsFloatingBarEnabled -> 6
        suggestionsEnabled -> 3
        else -> 0
    }

    fun nextEnabledLanguage(): KeyboardLanguage {
        val list = enabledLanguages.ifEmpty { listOf(KeyboardLanguage.ARABIC, KeyboardLanguage.ENGLISH) }
        val idx = list.indexOf(language)
        return list[(idx + 1) % list.size]
    }

    fun resolvePalette(isSystemNightMode: Boolean = false): KeyboardThemePalette {
        val activeTheme = when {
            autoDayNightTheme -> if (isSystemNightMode) nightTheme else dayTheme
            else -> theme
        }
        if (activeTheme != KeyboardTheme.CUSTOM) return activeTheme.palette
        val panel = (0xF2 shl 24) or (customPanelColor and 0x00FFFFFF)
        val keyBg = (0xFF shl 24) or (customKeyColor and 0x00FFFFFF)
        val accent = (0xFF shl 24) or (customAccentColor and 0x00FFFFFF)
        val isKeyLight = isColorLight(keyBg)
        val isAccentLight = isColorLight(accent)
        val keyText = if (isKeyLight) 0xFF0F172A.toInt() else 0xFFF8FAFC.toInt()
        val subText = if (isKeyLight) 0xFF64748B.toInt() else 0xFF94A3B8.toInt()
        val accentText = if (isAccentLight) 0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()
        val secBg = shadeColor(keyBg, if (isKeyLight) 0.90f else 1.18f)
        val pressedBg = shadeColor(keyBg, if (isKeyLight) 0.84f else 1.30f)
        val stroke = shadeColor(panel, if (isColorLight(panel)) 0.82f else 1.35f)
        return KeyboardThemePalette(
            id = "custom",
            panelBg = panel,
            panelStroke = stroke,
            headerBg = secBg,
            keyNormalBg = keyBg,
            keyNormalPressed = pressedBg,
            keySecondaryBg = secBg,
            keyAccentBg = accent,
            keyText = keyText,
            keySubText = subText,
            accentText = accentText,
            handleColor = accent,
            popupBg = panel
        )
    }

    companion object {
        val DEFAULT_SHORTCUTS: Map<String, String> = linkedMapOf(
            "سل" to "السلام عليكم ورحمة الله وبركاته",
            "جزاك" to "جزاك الله خيراً",
            "omw" to "On my way!",
            "ty" to "Thank you!"
        )

        fun isColorLight(argb: Int): Boolean {
            val r = (argb shr 16) and 0xFF
            val g = (argb shr 8) and 0xFF
            val b = argb and 0xFF
            return (0.299 * r + 0.587 * g + 0.114 * b) >= 145.0
        }

        private fun shadeColor(argb: Int, factor: Float): Int {
            val a = (argb ushr 24) and 0xFF
            val r = (((argb shr 16) and 0xFF) * factor).toInt().coerceIn(0, 255)
            val g = (((argb shr 8) and 0xFF) * factor).toInt().coerceIn(0, 255)
            val b = ((argb and 0xFF) * factor).toInt().coerceIn(0, 255)
            return (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}
