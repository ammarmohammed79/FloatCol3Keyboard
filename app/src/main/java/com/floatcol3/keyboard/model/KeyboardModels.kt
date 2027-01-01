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
 * 18 themes: 8 Dark Solid + 8 Light Solid + Material You DYNAMIC (Android 12+) + CUSTOM user palette.
 * Follows the Solid Colour System (0xFF opaque surfaces; overall translucency is controlled by opacityPercent)
 * with clear tonal Surface Hierarchy (panelBg L3 -> headerBg L2 -> keyNormalBg L4 -> keyAccentBg L5).
 */
enum class KeyboardTheme(
    val key: String,
    val isLight: Boolean,
    val palette: KeyboardThemePalette
) {
    // --- Dark Solid Themes (8) ---
    SLATE(
        key = "slate",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "slate",
            panelBg = 0xFF151C28.toInt(),
            panelStroke = 0xFF2E3B52.toInt(),
            headerBg = 0xFF1D2637.toInt(),
            keyNormalBg = 0xFF263248.toInt(),
            keyNormalPressed = 0xFF364766.toInt(),
            keySecondaryBg = 0xFF1E283B.toInt(),
            keyAccentBg = 0xFF60A5FA.toInt(),
            keyText = 0xFFF1F5F9.toInt(),
            keySubText = 0xFF94A3B8.toInt(),
            accentText = 0xFF06213F.toInt(),
            handleColor = 0xFF60A5FA.toInt(),
            popupBg = 0xFF0D1119.toInt()
        )
    ),
    AMOLED(
        key = "amoled",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "amoled",
            panelBg = 0xFF000000.toInt(),
            panelStroke = 0xFF27272A.toInt(),
            headerBg = 0xFF0D0D10.toInt(),
            keyNormalBg = 0xFF18181D.toInt(),
            keyNormalPressed = 0xFF2A2A32.toInt(),
            keySecondaryBg = 0xFF111115.toInt(),
            keyAccentBg = 0xFF22D3EE.toInt(),
            keyText = 0xFFFFFFFF.toInt(),
            keySubText = 0xFFA1A1AA.toInt(),
            accentText = 0xFF041C24.toInt(),
            handleColor = 0xFF22D3EE.toInt(),
            popupBg = 0xFF09090B.toInt()
        )
    ),
    MIDNIGHT(
        key = "midnight",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "midnight",
            panelBg = 0xFF0D132B.toInt(),
            panelStroke = 0xFF2D3A6B.toInt(),
            headerBg = 0xFF151E42.toInt(),
            keyNormalBg = 0xFF1E2A57.toInt(),
            keyNormalPressed = 0xFF2E3F7D.toInt(),
            keySecondaryBg = 0xFF172147.toInt(),
            keyAccentBg = 0xFF818CF8.toInt(),
            keyText = 0xFFEEF2FF.toInt(),
            keySubText = 0xFFA5B4FC.toInt(),
            accentText = 0xFF0F1333.toInt(),
            handleColor = 0xFF818CF8.toInt(),
            popupBg = 0xFF080C1F.toInt()
        )
    ),
    EMERALD(
        key = "emerald",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "emerald",
            panelBg = 0xFF0C1C18.toInt(),
            panelStroke = 0xFF1E483E.toInt(),
            headerBg = 0xFF132924.toInt(),
            keyNormalBg = 0xFF1C3B34.toInt(),
            keyNormalPressed = 0xFF28544A.toInt(),
            keySecondaryBg = 0xFF152E28.toInt(),
            keyAccentBg = 0xFF34D399.toInt(),
            keyText = 0xFFECFDF5.toInt(),
            keySubText = 0xFF6EE7B7.toInt(),
            accentText = 0xFF03281E.toInt(),
            handleColor = 0xFF34D399.toInt(),
            popupBg = 0xFF071310.toInt()
        )
    ),
    ROSE(
        key = "rose",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "rose",
            panelBg = 0xFF210D16.toInt(),
            panelStroke = 0xFF5C223B.toInt(),
            headerBg = 0xFF301321.toInt(),
            keyNormalBg = 0xFF421A2D.toInt(),
            keyNormalPressed = 0xFF612642.toInt(),
            keySecondaryBg = 0xFF331423.toInt(),
            keyAccentBg = 0xFFFB7185.toInt(),
            keyText = 0xFFFFF1F2.toInt(),
            keySubText = 0xFFFDA4AF.toInt(),
            accentText = 0xFF3B0613.toInt(),
            handleColor = 0xFFFB7185.toInt(),
            popupBg = 0xFF17080F.toInt()
        )
    ),
    AMBER(
        key = "amber",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "amber",
            panelBg = 0xFF1F160B.toInt(),
            panelStroke = 0xFF593D16.toInt(),
            headerBg = 0xFF2E2110.toInt(),
            keyNormalBg = 0xFF3D2C16.toInt(),
            keyNormalPressed = 0xFF594020.toInt(),
            keySecondaryBg = 0xFF302211.toInt(),
            keyAccentBg = 0xFFFBBF24.toInt(),
            keyText = 0xFFFFFBEB.toInt(),
            keySubText = 0xFFFCD34D.toInt(),
            accentText = 0xFF261805.toInt(),
            handleColor = 0xFFFBBF24.toInt(),
            popupBg = 0xFF140E06.toInt()
        )
    ),
    PURPLE(
        key = "purple",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "purple",
            panelBg = 0xFF170F29.toInt(),
            panelStroke = 0xFF462B7A.toInt(),
            headerBg = 0xFF22163D.toInt(),
            keyNormalBg = 0xFF2F1E54.toInt(),
            keyNormalPressed = 0xFF462D7D.toInt(),
            keySecondaryBg = 0xFF251842.toInt(),
            keyAccentBg = 0xFFC084FC.toInt(),
            keyText = 0xFFFAF5FF.toInt(),
            keySubText = 0xFFD8B4FE.toInt(),
            accentText = 0xFF210B38.toInt(),
            handleColor = 0xFFC084FC.toInt(),
            popupBg = 0xFF0F091C.toInt()
        )
    ),
    CYBER(
        key = "cyber",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "cyber",
            panelBg = 0xFF0B0B1A.toInt(),
            panelStroke = 0xFFE11D8F.toInt(),
            headerBg = 0xFF151430.toInt(),
            keyNormalBg = 0xFF1E1D42.toInt(),
            keyNormalPressed = 0xFF302D66.toInt(),
            keySecondaryBg = 0xFF191538.toInt(),
            keyAccentBg = 0xFF00F5D4.toInt(),
            keyText = 0xFFECFEFF.toInt(),
            keySubText = 0xFFF472B6.toInt(),
            accentText = 0xFF041F1B.toInt(),
            handleColor = 0xFF00F5D4.toInt(),
            popupBg = 0xFF060612.toInt()
        )
    ),

    // --- Light Solid Themes (8) ---
    LIGHT(
        key = "light",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "light",
            panelBg = 0xFFEAEFF8.toInt(),
            panelStroke = 0xFFCBD5E1.toInt(),
            headerBg = 0xFFDFE7F4.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFDCE6F7.toInt(),
            keySecondaryBg = 0xFFD9E2F2.toInt(),
            keyAccentBg = 0xFF1D4ED8.toInt(),
            keyText = 0xFF0F172A.toInt(),
            keySubText = 0xFF475569.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF1D4ED8.toInt(),
            popupBg = 0xFFFFFFFF.toInt()
        )
    ),
    PAPER(
        key = "paper",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "paper",
            panelBg = 0xFFF1F2F4.toInt(),
            panelStroke = 0xFFDADCE0.toInt(),
            headerBg = 0xFFE6E8EC.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFE2E4E9.toInt(),
            keySecondaryBg = 0xFFE4E6EB.toInt(),
            keyAccentBg = 0xFF18181B.toInt(),
            keyText = 0xFF18181B.toInt(),
            keySubText = 0xFF52525B.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF27272A.toInt(),
            popupBg = 0xFFFFFFFF.toInt()
        )
    ),
    OCEAN(
        key = "ocean",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "ocean",
            panelBg = 0xFFDDF0FC.toInt(),
            panelStroke = 0xFF7DD3FC.toInt(),
            headerBg = 0xFFC5E6FA.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFBAE6FD.toInt(),
            keySecondaryBg = 0xFFC8E7FA.toInt(),
            keyAccentBg = 0xFF0369A1.toInt(),
            keyText = 0xFF0C4A6E.toInt(),
            keySubText = 0xFF0369A1.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF0369A1.toInt(),
            popupBg = 0xFFF0F9FF.toInt()
        )
    ),
    CREAM(
        key = "cream",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "cream",
            panelBg = 0xFFFAF1DC.toInt(),
            panelStroke = 0xFFEBD096.toInt(),
            headerBg = 0xFFF2E3C2.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFF5E6C4.toInt(),
            keySecondaryBg = 0xFFF0E1BE.toInt(),
            keyAccentBg = 0xFFB45309.toInt(),
            keyText = 0xFF3B1A05.toInt(),
            keySubText = 0xFF7C3A0B.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFFB45309.toInt(),
            popupBg = 0xFFFFFBEB.toInt()
        )
    ),
    MINT(
        key = "mint",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "mint",
            panelBg = 0xFFDDF7EC.toInt(),
            panelStroke = 0xFF9BE6C7.toInt(),
            headerBg = 0xFFC7EEDF.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFC2EEDC.toInt(),
            keySecondaryBg = 0xFFC5EBDC.toInt(),
            keyAccentBg = 0xFF047857.toInt(),
            keyText = 0xFF064E3B.toInt(),
            keySubText = 0xFF065F46.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF047857.toInt(),
            popupBg = 0xFFECFDF5.toInt()
        )
    ),
    BLOSSOM(
        key = "blossom",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "blossom",
            panelBg = 0xFFFCE7EC.toInt(),
            panelStroke = 0xFFF8B8C7.toInt(),
            headerBg = 0xFFF9D4DD.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFFAD1DC.toInt(),
            keySecondaryBg = 0xFFF7D0DA.toInt(),
            keyAccentBg = 0xFFBE123C.toInt(),
            keyText = 0xFF4C0519.toInt(),
            keySubText = 0xFF9F1239.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFFBE123C.toInt(),
            popupBg = 0xFFFFF1F2.toInt()
        )
    ),
    LAVENDER(
        key = "lavender",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "lavender",
            panelBg = 0xFFECE8FC.toInt(),
            panelStroke = 0xFFCFC4F7.toInt(),
            headerBg = 0xFFDFD7FA.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFDCD3FA.toInt(),
            keySecondaryBg = 0xFFDDD4F7.toInt(),
            keyAccentBg = 0xFF6D28D9.toInt(),
            keyText = 0xFF2E1065.toInt(),
            keySubText = 0xFF5B21B6.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF6D28D9.toInt(),
            popupBg = 0xFFF5F3FF.toInt()
        )
    ),
    SAND(
        key = "sand",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "sand",
            panelBg = 0xFFF2E6DC.toInt(),
            panelStroke = 0xFFDCC4B2.toInt(),
            headerBg = 0xFFE6D5C7.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFE6D4C5.toInt(),
            keySecondaryBg = 0xFFE4D2C4.toInt(),
            keyAccentBg = 0xFFC2410C.toInt(),
            keyText = 0xFF3A1306.toInt(),
            keySubText = 0xFF7C2D12.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFFC2410C.toInt(),
            popupBg = 0xFFFAF5F0.toInt()
        )
    ),

    // --- Material You Dynamic Color (Android 12+) ---
    DYNAMIC(
        key = "dynamic",
        isLight = false,
        palette = KeyboardThemePalette(
            id = "dynamic",
            panelBg = 0xFF151C28.toInt(),
            panelStroke = 0xFF2E3B52.toInt(),
            headerBg = 0xFF1D2637.toInt(),
            keyNormalBg = 0xFF263248.toInt(),
            keyNormalPressed = 0xFF364766.toInt(),
            keySecondaryBg = 0xFF1E283B.toInt(),
            keyAccentBg = 0xFF60A5FA.toInt(),
            keyText = 0xFFF1F5F9.toInt(),
            keySubText = 0xFF94A3B8.toInt(),
            accentText = 0xFF06213F.toInt(),
            handleColor = 0xFF60A5FA.toInt(),
            popupBg = 0xFF0D1119.toInt()
        )
    ),

    // --- Custom User Palette ---
    CUSTOM(
        key = "custom",
        isLight = true,
        palette = KeyboardThemePalette(
            id = "custom",
            panelBg = 0xFFEAEFF8.toInt(),
            panelStroke = 0xFFCBD5E1.toInt(),
            headerBg = 0xFFDFE7F4.toInt(),
            keyNormalBg = 0xFFFFFFFF.toInt(),
            keyNormalPressed = 0xFFDCE6F7.toInt(),
            keySecondaryBg = 0xFFD9E2F2.toInt(),
            keyAccentBg = 0xFF1D4ED8.toInt(),
            keyText = 0xFF0F172A.toInt(),
            keySubText = 0xFF475569.toInt(),
            accentText = 0xFFFFFFFF.toInt(),
            handleColor = 0xFF1D4ED8.toInt(),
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
    val keyHeightDp: Int = 36,
    val keyTextSizeSp: Int = 16,
    val boldKeys: Boolean = false,
    val widthDp: Int = 192,
    val opacityPercent: Int = 100,
    val longPressDelayMs: Int = 350,
    val flickUpEnabled: Boolean = true,
    val edgePeekCollapsed: Boolean = false,
    val doubleSpacePeriod: Boolean = true,
    val autoCaps: Boolean = true,
    val useEasternArabicNumerals: Boolean = false,
    val bottomToolbar: Boolean = false,
    val swipeDownCollapse: Boolean = true,
    val showSecondaryHints: Boolean = true,
    val expressiveAnimations: Boolean = true,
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
    val customPanelColor: Int = 0xFFEAEFF8.toInt(),
    val customKeyColor: Int = 0xFFFFFFFF.toInt(),
    val customAccentColor: Int = 0xFF1D4ED8.toInt(),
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
            theme == KeyboardTheme.DYNAMIC -> if (isSystemNightMode) KeyboardTheme.SLATE else KeyboardTheme.LIGHT
            autoDayNightTheme -> if (isSystemNightMode) nightTheme else dayTheme
            else -> theme
        }
        if (activeTheme != KeyboardTheme.CUSTOM) return activeTheme.palette
        val panel = (0xFF shl 24) or (customPanelColor and 0x00FFFFFF)
        val keyBg = (0xFF shl 24) or (customKeyColor and 0x00FFFFFF)
        val accent = (0xFF shl 24) or (customAccentColor and 0x00FFFFFF)
        val isKeyLight = isColorLight(keyBg)
        val isAccentLight = isColorLight(accent)
        val keyText = if (isKeyLight) 0xFF0F172A.toInt() else 0xFFF8FAFC.toInt()
        val subText = if (isKeyLight) 0xFF475569.toInt() else 0xFF94A3B8.toInt()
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

        /** WCAG 2.1 contrast ratio between two sRGB colors (1.0 .. 21.0). */
        fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
            val l1 = relativeLuminance(fgArgb)
            val l2 = relativeLuminance(bgArgb)
            val lighter = maxOf(l1, l2)
            val darker = minOf(l1, l2)
            return (lighter + 0.05) / (darker + 0.05)
        }

        private fun relativeLuminance(argb: Int): Double {
            fun linearize(channel: Int): Double {
                val c = channel / 255.0
                return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
            }
            val r = linearize((argb shr 16) and 0xFF)
            val g = linearize((argb shr 8) and 0xFF)
            val b = linearize(argb and 0xFF)
            return 0.2126 * r + 0.7152 * g + 0.0722 * b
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
