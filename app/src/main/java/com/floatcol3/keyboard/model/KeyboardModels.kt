package com.floatcol3.keyboard.model

enum class KeyboardLanguage(val badge: String) {
    ARABIC("ع"),
    ENGLISH("EN")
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

enum class KeyAction {
    CHARACTER,
    MULTI_TAP,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    TOGGLE_SYMBOLS,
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

enum class KeyboardTheme(val key: String, val palette: KeyboardThemePalette) {
    SLATE(
        key = "slate",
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
    LIGHT(
        key = "light",
        palette = KeyboardThemePalette(
            id = "light",
            panelBg = 0xF2F8FAFC.toInt(),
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
    OCEAN(
        key = "ocean",
        palette = KeyboardThemePalette(
            id = "ocean",
            panelBg = 0xF2E0F2FE.toInt(),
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
    );

    companion object {
        fun fromKey(key: String?): KeyboardTheme =
            entries.firstOrNull { it.key == key } ?: SLATE
    }
}

data class KeyboardSettings(
    val language: KeyboardLanguage = KeyboardLanguage.ARABIC,
    val layoutMode: LayoutMode = LayoutMode.DIRECT_3COL,
    val arabicOrder: ArabicOrder = ArabicOrder.ALPHABETICAL,
    val theme: KeyboardTheme = KeyboardTheme.SLATE,
    val keyShape: KeyShape = KeyShape.ROUNDED,
    val keyHeightDp: Int = 34,
    val keyTextSizeSp: Int = 16,
    val boldKeys: Boolean = false,
    val widthDp: Int = 188,
    val opacityPercent: Int = 95,
    val longPressDelayMs: Int = 350,
    val hapticEnabled: Boolean = true,
    val snapToEdges: Boolean = true,
    val posX: Float = -1f,
    val posY: Float = -1f,
    val customKeys: Map<String, CustomKeyOverride> = emptyMap()
)
