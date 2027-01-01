package com.floatcol3.keyboard.data

import android.content.Context
import android.content.SharedPreferences
import com.floatcol3.keyboard.engine.ClipboardStore
import com.floatcol3.keyboard.model.ArabicOrder
import com.floatcol3.keyboard.model.CustomKeyOverride
import com.floatcol3.keyboard.model.KeyFontStyle
import com.floatcol3.keyboard.model.KeyShape
import com.floatcol3.keyboard.model.KeySpec
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.KeyboardSettings
import com.floatcol3.keyboard.model.KeyboardTheme
import com.floatcol3.keyboard.model.LayoutMode
import com.floatcol3.keyboard.model.QuickProfile
import com.floatcol3.keyboard.model.TypingStats
import org.json.JSONArray
import org.json.JSONObject

class KeyboardPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): KeyboardSettings {
        val enabled = loadEnabledLanguages()
        val savedLang = KeyboardLanguage.fromName(prefs.getString(KEY_LANGUAGE, KeyboardLanguage.ARABIC.name))
        val activeLang = if (savedLang in enabled) savedLang else enabled.first()

        return KeyboardSettings(
            language = activeLang,
            enabledLanguages = enabled,
            layoutMode = runCatching {
                LayoutMode.valueOf(prefs.getString(KEY_LAYOUT_MODE, LayoutMode.DIRECT_3COL.name)!!)
            }.getOrDefault(LayoutMode.DIRECT_3COL),
            arabicOrder = runCatching {
                ArabicOrder.valueOf(prefs.getString(KEY_ARABIC_ORDER, ArabicOrder.ALPHABETICAL.name)!!)
            }.getOrDefault(ArabicOrder.ALPHABETICAL),
            theme = KeyboardTheme.fromKey(prefs.getString(KEY_THEME, KeyboardTheme.SLATE.key)),
            autoDayNightTheme = prefs.getBoolean(KEY_AUTO_DAY_NIGHT, false),
            dayTheme = KeyboardTheme.fromKey(prefs.getString(KEY_DAY_THEME, KeyboardTheme.PAPER.key)),
            nightTheme = KeyboardTheme.fromKey(prefs.getString(KEY_NIGHT_THEME, KeyboardTheme.SLATE.key)),
            keyShape = KeyShape.fromKey(prefs.getString(KEY_SHAPE, KeyShape.ROUNDED.key)),
            keyFontStyle = KeyFontStyle.fromKey(prefs.getString(KEY_FONT_STYLE, KeyFontStyle.DEFAULT.key)),
            keyHeightDp = prefs.getInt(KEY_HEIGHT_DP, 36).coerceIn(28, 46),
            keyTextSizeSp = prefs.getInt(KEY_TEXT_SIZE_SP, 16).coerceIn(12, 22),
            boldKeys = prefs.getBoolean(KEY_BOLD_KEYS, false),
            widthDp = prefs.getInt(KEY_WIDTH_DP, 192).coerceIn(156, 248),
            opacityPercent = prefs.getInt(KEY_OPACITY, 100).coerceIn(40, 100),
            longPressDelayMs = prefs.getInt(KEY_LONG_PRESS_MS, 350).coerceIn(200, 650),
            flickUpEnabled = prefs.getBoolean(KEY_FLICK_UP, true),
            edgePeekCollapsed = prefs.getBoolean(KEY_EDGE_PEEK, false),
            doubleSpacePeriod = prefs.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true),
            autoCaps = prefs.getBoolean(KEY_AUTO_CAPS, true),
            useEasternArabicNumerals = prefs.getBoolean(KEY_EASTERN_NUMERALS, false),
            bottomToolbar = prefs.getBoolean(KEY_BOTTOM_TOOLBAR, false),
            swipeDownCollapse = prefs.getBoolean(KEY_SWIPE_DOWN_COLLAPSE, true),
            showSecondaryHints = prefs.getBoolean(KEY_SHOW_SECONDARY_HINTS, true),
            expressiveAnimations = prefs.getBoolean(KEY_EXPRESSIVE_ANIMATIONS, true),
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC, true),
            hapticStrength = prefs.getInt(KEY_HAPTIC_STRENGTH, 50).coerceIn(10, 100),
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, false),
            snapToEdges = prefs.getBoolean(KEY_SNAP, true),
            emojiEnabled = prefs.getBoolean(KEY_EMOJI_ENABLED, true),
            suggestionsEnabled = prefs.getBoolean(KEY_SUGGESTIONS_ENABLED, true),
            suggestionsFloatingBarEnabled = prefs.getBoolean(KEY_SUGGESTIONS_FLOATING_BAR, false),
            suggestionsFloatingPanelEnabled = prefs.getBoolean(KEY_SUGGESTIONS_FLOATING_PANEL, false),
            autoReturnFromSymbols = prefs.getBoolean(KEY_AUTO_RETURN_SYM, true),
            autoExpandShortcuts = prefs.getBoolean(KEY_AUTO_EXPAND_SHORTCUTS, true),
            showClipboardBtn = prefs.getBoolean(KEY_SHOW_CLIPBOARD, true),
            showEditPadBtn = prefs.getBoolean(KEY_SHOW_EDIT_PAD, true),
            showCalcBtn = prefs.getBoolean(KEY_SHOW_CALC, true),
            showOpacityBtn = prefs.getBoolean(KEY_SHOW_OPACITY, true),
            showVoiceBtn = prefs.getBoolean(KEY_SHOW_VOICE, true),
            showIncognitoBtn = prefs.getBoolean(KEY_SHOW_INCOGNITO, true),
            backgroundImagePath = prefs.getString(KEY_BG_IMAGE_PATH, "").orEmpty(),
            backgroundDimPercent = prefs.getInt(KEY_BG_DIM_PERCENT, 45).coerceIn(15, 85),
            customPanelColor = prefs.getInt(KEY_CUSTOM_PANEL, 0xFFF8FAFC.toInt()),
            customKeyColor = prefs.getInt(KEY_CUSTOM_KEY, 0xFFFFFFFF.toInt()),
            customAccentColor = prefs.getInt(KEY_CUSTOM_ACCENT, 0xFF0284C7.toInt()),
            posX = prefs.getFloat(KEY_POS_X, -1f),
            posY = prefs.getFloat(KEY_POS_Y, -1f),
            landPosX = prefs.getFloat(KEY_LAND_POS_X, -1f),
            landPosY = prefs.getFloat(KEY_LAND_POS_Y, -1f),
            sugBarPosX = prefs.getFloat(KEY_SUG_BAR_POS_X, -1f),
            sugBarPosY = prefs.getFloat(KEY_SUG_BAR_POS_Y, -1f),
            sugPanelPosX = prefs.getFloat(KEY_SUG_PANEL_POS_X, -1f),
            sugPanelPosY = prefs.getFloat(KEY_SUG_PANEL_POS_Y, -1f),
            customKeys = loadCustomKeys(),
            textShortcuts = loadTextShortcuts()
        )
    }

    fun applyQuickProfile(profile: QuickProfile) {
        val ed = prefs.edit()
        when (profile) {
            QuickProfile.CHAT -> {
                ed.putString(KEY_LAYOUT_MODE, LayoutMode.DIRECT_3COL.name)
                ed.putInt(KEY_WIDTH_DP, 188)
                ed.putInt(KEY_OPACITY, 95)
                ed.putBoolean(KEY_EMOJI_ENABLED, true)
                ed.putBoolean(KEY_SUGGESTIONS_ENABLED, true)
                ed.putBoolean(KEY_DOUBLE_SPACE_PERIOD, true)
                ed.putBoolean(KEY_AUTO_CAPS, true)
                ed.putBoolean(KEY_EDGE_PEEK, false)
                ed.putString(KEY_FONT_STYLE, KeyFontStyle.DEFAULT.key)
            }
            QuickProfile.GAMING -> {
                ed.putString(KEY_LAYOUT_MODE, LayoutMode.COMPACT_3X4.name)
                ed.putInt(KEY_WIDTH_DP, 168)
                ed.putInt(KEY_OPACITY, 72)
                ed.putBoolean(KEY_SUGGESTIONS_ENABLED, false)
                ed.putBoolean(KEY_EDGE_PEEK, true)
                ed.putBoolean(KEY_SNAP, true)
            }
            QuickProfile.WORK -> {
                ed.putString(KEY_LAYOUT_MODE, LayoutMode.DIRECT_3COL.name)
                ed.putInt(KEY_WIDTH_DP, 198)
                ed.putInt(KEY_OPACITY, 100)
                ed.putBoolean(KEY_SUGGESTIONS_ENABLED, false)
                ed.putBoolean(KEY_AUTO_CAPS, false)
                ed.putBoolean(KEY_SHOW_CLIPBOARD, true)
                ed.putBoolean(KEY_SHOW_EDIT_PAD, true)
                ed.putBoolean(KEY_SHOW_CALC, true)
                ed.putString(KEY_FONT_STYLE, KeyFontStyle.MONOSPACE.key)
            }
        }
        ed.apply()
    }

    fun saveLanguage(language: KeyboardLanguage) = prefs.edit().putString(KEY_LANGUAGE, language.name).apply()

    fun saveEnabledLanguages(languages: List<KeyboardLanguage>) {
        val clean = languages.distinct().ifEmpty { listOf(KeyboardLanguage.ARABIC, KeyboardLanguage.ENGLISH) }
        prefs.edit().putString(KEY_ENABLED_LANGS, clean.joinToString(",") { it.name }).apply()
    }

    fun saveLayoutMode(mode: LayoutMode) = prefs.edit().putString(KEY_LAYOUT_MODE, mode.name).apply()
    fun saveArabicOrder(order: ArabicOrder) = prefs.edit().putString(KEY_ARABIC_ORDER, order.name).apply()
    fun saveTheme(theme: KeyboardTheme) = prefs.edit().putString(KEY_THEME, theme.key).apply()
    fun saveAutoDayNight(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_DAY_NIGHT, enabled).apply()
    fun saveDayTheme(theme: KeyboardTheme) = prefs.edit().putString(KEY_DAY_THEME, theme.key).apply()
    fun saveNightTheme(theme: KeyboardTheme) = prefs.edit().putString(KEY_NIGHT_THEME, theme.key).apply()
    fun saveKeyShape(shape: KeyShape) = prefs.edit().putString(KEY_SHAPE, shape.key).apply()
    fun saveKeyFontStyle(style: KeyFontStyle) = prefs.edit().putString(KEY_FONT_STYLE, style.key).apply()
    fun saveKeyHeightDp(heightDp: Int) = prefs.edit().putInt(KEY_HEIGHT_DP, heightDp.coerceIn(28, 46)).apply()
    fun saveKeyTextSizeSp(sizeSp: Int) = prefs.edit().putInt(KEY_TEXT_SIZE_SP, sizeSp.coerceIn(12, 22)).apply()
    fun saveBoldKeys(bold: Boolean) = prefs.edit().putBoolean(KEY_BOLD_KEYS, bold).apply()
    fun saveWidthDp(widthDp: Int) = prefs.edit().putInt(KEY_WIDTH_DP, widthDp.coerceIn(156, 248)).apply()
    fun saveOpacityPercent(opacity: Int) = prefs.edit().putInt(KEY_OPACITY, opacity.coerceIn(40, 100)).apply()
    fun saveLongPressDelayMs(delayMs: Int) = prefs.edit().putInt(KEY_LONG_PRESS_MS, delayMs.coerceIn(200, 650)).apply()
    fun saveFlickUpEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_FLICK_UP, enabled).apply()
    fun saveEdgePeekCollapsed(enabled: Boolean) = prefs.edit().putBoolean(KEY_EDGE_PEEK, enabled).apply()
    fun saveDoubleSpacePeriod(enabled: Boolean) = prefs.edit().putBoolean(KEY_DOUBLE_SPACE_PERIOD, enabled).apply()
    fun saveAutoCaps(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_CAPS, enabled).apply()
    fun saveUseEasternArabicNumerals(enabled: Boolean) = prefs.edit().putBoolean(KEY_EASTERN_NUMERALS, enabled).apply()
    fun saveBottomToolbar(enabled: Boolean) = prefs.edit().putBoolean(KEY_BOTTOM_TOOLBAR, enabled).apply()
    fun saveSwipeDownCollapse(enabled: Boolean) = prefs.edit().putBoolean(KEY_SWIPE_DOWN_COLLAPSE, enabled).apply()
    fun saveShowSecondaryHints(enabled: Boolean) = prefs.edit().putBoolean(KEY_SHOW_SECONDARY_HINTS, enabled).apply()
    fun saveExpressiveAnimations(enabled: Boolean) = prefs.edit().putBoolean(KEY_EXPRESSIVE_ANIMATIONS, enabled).apply()
    fun saveHapticEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    fun saveHapticStrength(strength: Int) = prefs.edit().putInt(KEY_HAPTIC_STRENGTH, strength.coerceIn(10, 100)).apply()
    fun saveSoundEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    fun saveSnapToEdges(enabled: Boolean) = prefs.edit().putBoolean(KEY_SNAP, enabled).apply()
    fun saveEmojiEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_EMOJI_ENABLED, enabled).apply()
    fun saveSuggestionsEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SUGGESTIONS_ENABLED, enabled).apply()
    fun saveSuggestionsFloatingBarEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SUGGESTIONS_FLOATING_BAR, enabled).apply()
    fun saveSuggestionsFloatingPanelEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SUGGESTIONS_FLOATING_PANEL, enabled).apply()
    fun saveAutoReturnFromSymbols(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_RETURN_SYM, enabled).apply()
    fun saveAutoExpandShortcuts(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_EXPAND_SHORTCUTS, enabled).apply()

    fun saveToolbarVisibility(
        clipboard: Boolean? = null,
        editPad: Boolean? = null,
        calc: Boolean? = null,
        opacity: Boolean? = null,
        voice: Boolean? = null,
        incognito: Boolean? = null
    ) {
        val ed = prefs.edit()
        clipboard?.let { ed.putBoolean(KEY_SHOW_CLIPBOARD, it) }
        editPad?.let { ed.putBoolean(KEY_SHOW_EDIT_PAD, it) }
        calc?.let { ed.putBoolean(KEY_SHOW_CALC, it) }
        opacity?.let { ed.putBoolean(KEY_SHOW_OPACITY, it) }
        voice?.let { ed.putBoolean(KEY_SHOW_VOICE, it) }
        incognito?.let { ed.putBoolean(KEY_SHOW_INCOGNITO, it) }
        ed.apply()
    }

    fun saveBackgroundImage(path: String) = prefs.edit().putString(KEY_BG_IMAGE_PATH, path).apply()
    fun saveBackgroundDimPercent(dim: Int) = prefs.edit().putInt(KEY_BG_DIM_PERCENT, dim.coerceIn(15, 85)).apply()

    fun saveCustomColors(panelColor: Int, keyColor: Int, accentColor: Int) {
        prefs.edit()
            .putInt(KEY_CUSTOM_PANEL, panelColor)
            .putInt(KEY_CUSTOM_KEY, keyColor)
            .putInt(KEY_CUSTOM_ACCENT, accentColor)
            .apply()
    }

    fun savePosition(x: Float, y: Float, isLandscape: Boolean = false) {
        if (isLandscape) {
            prefs.edit().putFloat(KEY_LAND_POS_X, x).putFloat(KEY_LAND_POS_Y, y).apply()
        } else {
            prefs.edit().putFloat(KEY_POS_X, x).putFloat(KEY_POS_Y, y).apply()
        }
    }

    fun saveSugBarPosition(x: Float, y: Float) {
        prefs.edit().putFloat(KEY_SUG_BAR_POS_X, x).putFloat(KEY_SUG_BAR_POS_Y, y).apply()
    }

    fun saveSugPanelPosition(x: Float, y: Float) {
        prefs.edit().putFloat(KEY_SUG_PANEL_POS_X, x).putFloat(KEY_SUG_PANEL_POS_Y, y).apply()
    }

    fun resetPosition() {
        prefs.edit()
            .putFloat(KEY_POS_X, -1f)
            .putFloat(KEY_POS_Y, -1f)
            .putFloat(KEY_LAND_POS_X, -1f)
            .putFloat(KEY_LAND_POS_Y, -1f)
            .putFloat(KEY_SUG_BAR_POS_X, -1f)
            .putFloat(KEY_SUG_BAR_POS_Y, -1f)
            .putFloat(KEY_SUG_PANEL_POS_X, -1f)
            .putFloat(KEY_SUG_PANEL_POS_Y, -1f)
            .apply()
    }

    fun loadPreviousImeId(): String = prefs.getString(KEY_PREVIOUS_IME_ID, "").orEmpty()
    fun savePreviousImeId(imeId: String) = prefs.edit().putString(KEY_PREVIOUS_IME_ID, imeId).apply()

    // --- Local Typing Stats (100% on-device) ---
    fun loadTypingStats(): TypingStats = TypingStats(
        totalWords = prefs.getLong(KEY_STAT_WORDS, 0L),
        totalKeys = prefs.getLong(KEY_STAT_KEYS, 0L),
        shortcutsExpanded = prefs.getLong(KEY_STAT_SHORTCUTS, 0L),
        peakWpm = prefs.getInt(KEY_STAT_PEAK_WPM, 0)
    )

    fun incrementStats(keysDelta: Long = 0L, wordsDelta: Long = 0L, shortcutsDelta: Long = 0L, currentWpm: Int = 0) {
        val cur = loadTypingStats()
        prefs.edit()
            .putLong(KEY_STAT_KEYS, cur.totalKeys + keysDelta)
            .putLong(KEY_STAT_WORDS, cur.totalWords + wordsDelta)
            .putLong(KEY_STAT_SHORTCUTS, cur.shortcutsExpanded + shortcutsDelta)
            .putInt(KEY_STAT_PEAK_WPM, maxOf(cur.peakWpm, currentWpm))
            .apply()
    }

    fun resetTypingStats() {
        prefs.edit()
            .putLong(KEY_STAT_WORDS, 0L)
            .putLong(KEY_STAT_KEYS, 0L)
            .putLong(KEY_STAT_SHORTCUTS, 0L)
            .putInt(KEY_STAT_PEAK_WPM, 0)
            .apply()
    }

    fun setCustomKey(keyId: String, override: CustomKeyOverride?) {
        val map = loadCustomKeys().toMutableMap()
        if (override == null) map.remove(keyId) else map[keyId] = override
        saveCustomKeys(map)
    }

    fun swapKeys(keyA: KeySpec, keyB: KeySpec) {
        if (keyA.id == keyB.id) return
        val map = loadCustomKeys().toMutableMap()
        map[keyA.id] = CustomKeyOverride(label = keyB.label, output = keyB.output, longPressVariants = keyB.longPressVariants)
        map[keyB.id] = CustomKeyOverride(label = keyA.label, output = keyA.output, longPressVariants = keyA.longPressVariants)
        saveCustomKeys(map)
    }

    fun resetAllCustomKeys() = prefs.edit().remove(KEY_CUSTOM_KEYS).apply()

    fun putTextShortcut(trigger: String, expansion: String) {
        val t = trigger.trim()
        val e = expansion.trim()
        if (t.isEmpty() || e.isEmpty()) return
        val map = loadTextShortcuts().toMutableMap()
        map[t] = e
        saveTextShortcuts(map)
    }

    fun removeTextShortcut(trigger: String) {
        val map = loadTextShortcuts().toMutableMap()
        map.remove(trigger)
        saveTextShortcuts(map)
    }

    private fun loadTextShortcuts(): Map<String, String> {
        if (!prefs.contains(KEY_SHORTCUTS_JSON)) return KeyboardSettings.DEFAULT_SHORTCUTS
        val raw = prefs.getString(KEY_SHORTCUTS_JSON, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k, "")
                if (k.isNotEmpty() && v.isNotEmpty()) result[k] = v
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun saveTextShortcuts(map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_SHORTCUTS_JSON, obj.toString()).apply()
    }

    private fun loadEnabledLanguages(): List<KeyboardLanguage> {
        val raw = prefs.getString(KEY_ENABLED_LANGS, null)
            ?: return listOf(KeyboardLanguage.ARABIC, KeyboardLanguage.ENGLISH)
        val parsed = raw.split(",")
            .mapNotNull { name -> KeyboardLanguage.entries.firstOrNull { it.name == name.trim() } }
            .distinct()
        return parsed.ifEmpty { listOf(KeyboardLanguage.ARABIC, KeyboardLanguage.ENGLISH) }
    }

    fun loadClipboardItems(): List<ClipboardStore.ClipItem> {
        val raw = prefs.getString(KEY_CLIPBOARD_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<ClipboardStore.ClipItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", "")
                val text = obj.optString("text", "")
                if (id.isNotEmpty() && text.isNotEmpty()) {
                    list.add(ClipboardStore.ClipItem(id, text, obj.optBoolean("pinned", false), obj.optLong("ts", 0L)))
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    fun saveClipboardItems(items: List<ClipboardStore.ClipItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("text", item.text)
            obj.put("pinned", item.pinned)
            obj.put("ts", item.timestampMs)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CLIPBOARD_JSON, arr.toString()).apply()
    }

    fun loadRecentEmojis(): List<String> {
        val raw = prefs.getString(KEY_RECENT_EMOJIS, null) ?: return emptyList()
        return raw.split("|").filter { it.isNotEmpty() }
    }

    fun recordRecentEmoji(emoji: String) {
        val list = loadRecentEmojis().toMutableList()
        list.remove(emoji)
        list.add(0, emoji)
        prefs.edit().putString(KEY_RECENT_EMOJIS, list.take(12).joinToString("|")).apply()
    }

    fun loadLearnedWords(): Map<String, Int> {
        val raw = prefs.getString(KEY_LEARNED_WORDS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val w = keys.next()
                map[w] = obj.optInt(w, 1)
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveLearnedWords(words: Map<String, Int>) {
        val top = words.entries.sortedByDescending { it.value }.take(400)
        val obj = JSONObject()
        top.forEach { (w, c) -> obj.put(w, c) }
        prefs.edit().putString(KEY_LEARNED_WORDS, obj.toString()).apply()
    }

    fun exportBackupJson(): String {
        val s = load()
        val root = JSONObject()
        root.put("version", 4)
        root.put("language", s.language.name)
        root.put("enabledLanguages", s.enabledLanguages.joinToString(",") { it.name })
        root.put("layoutMode", s.layoutMode.name)
        root.put("arabicOrder", s.arabicOrder.name)
        root.put("theme", s.theme.key)
        root.put("autoDayNightTheme", s.autoDayNightTheme)
        root.put("dayTheme", s.dayTheme.key)
        root.put("nightTheme", s.nightTheme.key)
        root.put("keyShape", s.keyShape.key)
        root.put("keyFontStyle", s.keyFontStyle.key)
        root.put("keyHeightDp", s.keyHeightDp)
        root.put("keyTextSizeSp", s.keyTextSizeSp)
        root.put("boldKeys", s.boldKeys)
        root.put("widthDp", s.widthDp)
        root.put("opacityPercent", s.opacityPercent)
        root.put("longPressDelayMs", s.longPressDelayMs)
        root.put("flickUpEnabled", s.flickUpEnabled)
        root.put("edgePeekCollapsed", s.edgePeekCollapsed)
        root.put("doubleSpacePeriod", s.doubleSpacePeriod)
        root.put("autoCaps", s.autoCaps)
        root.put("useEasternArabicNumerals", s.useEasternArabicNumerals)
        root.put("bottomToolbar", s.bottomToolbar)
        root.put("swipeDownCollapse", s.swipeDownCollapse)
        root.put("showSecondaryHints", s.showSecondaryHints)
        root.put("expressiveAnimations", s.expressiveAnimations)
        root.put("hapticEnabled", s.hapticEnabled)
        root.put("hapticStrength", s.hapticStrength)
        root.put("soundEnabled", s.soundEnabled)
        root.put("snapToEdges", s.snapToEdges)
        root.put("emojiEnabled", s.emojiEnabled)
        root.put("suggestionsEnabled", s.suggestionsEnabled)
        root.put("suggestionsFloatingBarEnabled", s.suggestionsFloatingBarEnabled)
        root.put("suggestionsFloatingPanelEnabled", s.suggestionsFloatingPanelEnabled)
        root.put("autoReturnFromSymbols", s.autoReturnFromSymbols)
        root.put("autoExpandShortcuts", s.autoExpandShortcuts)
        root.put("showClipboardBtn", s.showClipboardBtn)
        root.put("showEditPadBtn", s.showEditPadBtn)
        root.put("showCalcBtn", s.showCalcBtn)
        root.put("showOpacityBtn", s.showOpacityBtn)
        root.put("showVoiceBtn", s.showVoiceBtn)
        root.put("showIncognitoBtn", s.showIncognitoBtn)
        root.put("backgroundDimPercent", s.backgroundDimPercent)
        root.put("customPanelColor", s.customPanelColor)
        root.put("customKeyColor", s.customKeyColor)
        root.put("customAccentColor", s.customAccentColor)
        root.put("customKeys", serializeCustomKeys(s.customKeys))
        val scObj = JSONObject()
        s.textShortcuts.forEach { (k, v) -> scObj.put(k, v) }
        root.put("textShortcuts", scObj)
        return root.toString(2)
    }

    fun importBackupJson(rawJson: String): Boolean = runCatching {
        val root = JSONObject(rawJson)
        val ed = prefs.edit()
        root.optString("language").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_LANGUAGE, it) }
        root.optString("enabledLanguages").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_ENABLED_LANGS, it) }
        root.optString("layoutMode").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_LAYOUT_MODE, it) }
        root.optString("arabicOrder").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_ARABIC_ORDER, it) }
        root.optString("theme").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_THEME, it) }
        if (root.has("autoDayNightTheme")) ed.putBoolean(KEY_AUTO_DAY_NIGHT, root.getBoolean("autoDayNightTheme"))
        root.optString("dayTheme").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_DAY_THEME, it) }
        root.optString("nightTheme").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_NIGHT_THEME, it) }
        root.optString("keyShape").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_SHAPE, it) }
        root.optString("keyFontStyle").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_FONT_STYLE, it) }
        if (root.has("keyHeightDp")) ed.putInt(KEY_HEIGHT_DP, root.getInt("keyHeightDp").coerceIn(28, 46))
        if (root.has("keyTextSizeSp")) ed.putInt(KEY_TEXT_SIZE_SP, root.getInt("keyTextSizeSp").coerceIn(12, 22))
        if (root.has("boldKeys")) ed.putBoolean(KEY_BOLD_KEYS, root.getBoolean("boldKeys"))
        if (root.has("widthDp")) ed.putInt(KEY_WIDTH_DP, root.getInt("widthDp").coerceIn(156, 248))
        if (root.has("opacityPercent")) ed.putInt(KEY_OPACITY, root.getInt("opacityPercent").coerceIn(40, 100))
        if (root.has("longPressDelayMs")) ed.putInt(KEY_LONG_PRESS_MS, root.getInt("longPressDelayMs").coerceIn(200, 650))
        if (root.has("flickUpEnabled")) ed.putBoolean(KEY_FLICK_UP, root.getBoolean("flickUpEnabled"))
        if (root.has("edgePeekCollapsed")) ed.putBoolean(KEY_EDGE_PEEK, root.getBoolean("edgePeekCollapsed"))
        if (root.has("doubleSpacePeriod")) ed.putBoolean(KEY_DOUBLE_SPACE_PERIOD, root.getBoolean("doubleSpacePeriod"))
        if (root.has("autoCaps")) ed.putBoolean(KEY_AUTO_CAPS, root.getBoolean("autoCaps"))
        if (root.has("useEasternArabicNumerals")) ed.putBoolean(KEY_EASTERN_NUMERALS, root.getBoolean("useEasternArabicNumerals"))
        if (root.has("bottomToolbar")) ed.putBoolean(KEY_BOTTOM_TOOLBAR, root.getBoolean("bottomToolbar"))
        if (root.has("swipeDownCollapse")) ed.putBoolean(KEY_SWIPE_DOWN_COLLAPSE, root.getBoolean("swipeDownCollapse"))
        if (root.has("showSecondaryHints")) ed.putBoolean(KEY_SHOW_SECONDARY_HINTS, root.getBoolean("showSecondaryHints"))
        if (root.has("expressiveAnimations")) ed.putBoolean(KEY_EXPRESSIVE_ANIMATIONS, root.getBoolean("expressiveAnimations"))
        if (root.has("hapticEnabled")) ed.putBoolean(KEY_HAPTIC, root.getBoolean("hapticEnabled"))
        if (root.has("hapticStrength")) ed.putInt(KEY_HAPTIC_STRENGTH, root.getInt("hapticStrength").coerceIn(10, 100))
        if (root.has("soundEnabled")) ed.putBoolean(KEY_SOUND_ENABLED, root.getBoolean("soundEnabled"))
        if (root.has("snapToEdges")) ed.putBoolean(KEY_SNAP, root.getBoolean("snapToEdges"))
        if (root.has("emojiEnabled")) ed.putBoolean(KEY_EMOJI_ENABLED, root.getBoolean("emojiEnabled"))
        if (root.has("suggestionsEnabled")) ed.putBoolean(KEY_SUGGESTIONS_ENABLED, root.getBoolean("suggestionsEnabled"))
        if (root.has("suggestionsFloatingBarEnabled")) ed.putBoolean(KEY_SUGGESTIONS_FLOATING_BAR, root.getBoolean("suggestionsFloatingBarEnabled"))
        if (root.has("suggestionsFloatingPanelEnabled")) ed.putBoolean(KEY_SUGGESTIONS_FLOATING_PANEL, root.getBoolean("suggestionsFloatingPanelEnabled"))
        if (root.has("autoReturnFromSymbols")) ed.putBoolean(KEY_AUTO_RETURN_SYM, root.getBoolean("autoReturnFromSymbols"))
        if (root.has("autoExpandShortcuts")) ed.putBoolean(KEY_AUTO_EXPAND_SHORTCUTS, root.getBoolean("autoExpandShortcuts"))
        if (root.has("showClipboardBtn")) ed.putBoolean(KEY_SHOW_CLIPBOARD, root.getBoolean("showClipboardBtn"))
        if (root.has("showEditPadBtn")) ed.putBoolean(KEY_SHOW_EDIT_PAD, root.getBoolean("showEditPadBtn"))
        if (root.has("showCalcBtn")) ed.putBoolean(KEY_SHOW_CALC, root.getBoolean("showCalcBtn"))
        if (root.has("showOpacityBtn")) ed.putBoolean(KEY_SHOW_OPACITY, root.getBoolean("showOpacityBtn"))
        if (root.has("showVoiceBtn")) ed.putBoolean(KEY_SHOW_VOICE, root.getBoolean("showVoiceBtn"))
        if (root.has("showIncognitoBtn")) ed.putBoolean(KEY_SHOW_INCOGNITO, root.getBoolean("showIncognitoBtn"))
        if (root.has("backgroundDimPercent")) ed.putInt(KEY_BG_DIM_PERCENT, root.getInt("backgroundDimPercent").coerceIn(15, 85))
        if (root.has("customPanelColor")) ed.putInt(KEY_CUSTOM_PANEL, root.getInt("customPanelColor"))
        if (root.has("customKeyColor")) ed.putInt(KEY_CUSTOM_KEY, root.getInt("customKeyColor"))
        if (root.has("customAccentColor")) ed.putInt(KEY_CUSTOM_ACCENT, root.getInt("customAccentColor"))
        root.optJSONObject("customKeys")?.let { ed.putString(KEY_CUSTOM_KEYS, it.toString()) }
        root.optJSONObject("textShortcuts")?.let { ed.putString(KEY_SHORTCUTS_JSON, it.toString()) }
        ed.apply()
        true
    }.getOrDefault(false)

    private fun loadCustomKeys(): Map<String, CustomKeyOverride> {
        val raw = prefs.getString(KEY_CUSTOM_KEYS, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, CustomKeyOverride>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val obj = root.getJSONObject(id)
                val label = obj.optString("label", "")
                val output = obj.optString("output", label)
                val hasExplicitVariants = obj.optBoolean("hasVariants", obj.has("variants"))
                val variants: List<String>? = if (hasExplicitVariants) {
                    val variantsArr = obj.optJSONArray("variants")
                    val list = mutableListOf<String>()
                    if (variantsArr != null) {
                        for (i in 0 until variantsArr.length()) {
                            val v = variantsArr.optString(i, "")
                            if (v.isNotEmpty()) list.add(v)
                        }
                    }
                    list
                } else {
                    null
                }
                if (label.isNotEmpty() || variants != null) {
                    result[id] = CustomKeyOverride(label, output, variants)
                }
            }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    private fun serializeCustomKeys(map: Map<String, CustomKeyOverride>): JSONObject {
        val root = JSONObject()
        map.forEach { (id, ov) ->
            val obj = JSONObject()
            obj.put("label", ov.label)
            obj.put("output", ov.output)
            if (ov.longPressVariants != null) {
                obj.put("hasVariants", true)
                val arr = JSONArray()
                ov.longPressVariants.forEach { arr.put(it) }
                obj.put("variants", arr)
            } else {
                obj.put("hasVariants", false)
            }
            root.put(id, obj)
        }
        return root
    }

    private fun saveCustomKeys(map: Map<String, CustomKeyOverride>) {
        prefs.edit().putString(KEY_CUSTOM_KEYS, serializeCustomKeys(map).toString()).apply()
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(listener)

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(listener)

    companion object {
        private const val PREFS_NAME = "floatcol3_keyboard_prefs"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_ENABLED_LANGS = "enabled_languages"
        private const val KEY_LAYOUT_MODE = "layout_mode"
        private const val KEY_ARABIC_ORDER = "arabic_order"
        private const val KEY_THEME = "theme"
        private const val KEY_AUTO_DAY_NIGHT = "auto_day_night"
        private const val KEY_DAY_THEME = "day_theme"
        private const val KEY_NIGHT_THEME = "night_theme"
        private const val KEY_SHAPE = "key_shape"
        private const val KEY_FONT_STYLE = "key_font_style"
        private const val KEY_HEIGHT_DP = "key_height_dp"
        private const val KEY_TEXT_SIZE_SP = "key_text_size_sp"
        private const val KEY_BOLD_KEYS = "bold_keys"
        private const val KEY_WIDTH_DP = "width_dp"
        private const val KEY_OPACITY = "opacity_percent"
        private const val KEY_LONG_PRESS_MS = "long_press_delay_ms"
        private const val KEY_FLICK_UP = "flick_up_enabled"
        private const val KEY_EDGE_PEEK = "edge_peek_collapsed"
        private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period"
        private const val KEY_AUTO_CAPS = "auto_caps"
        private const val KEY_EASTERN_NUMERALS = "use_eastern_arabic_numerals"
        private const val KEY_BOTTOM_TOOLBAR = "bottom_toolbar"
        private const val KEY_SWIPE_DOWN_COLLAPSE = "swipe_down_collapse"
        private const val KEY_SHOW_SECONDARY_HINTS = "show_secondary_hints"
        private const val KEY_EXPRESSIVE_ANIMATIONS = "expressive_animations"
        private const val KEY_HAPTIC = "haptic_enabled"
        private const val KEY_HAPTIC_STRENGTH = "haptic_strength"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_SNAP = "snap_to_edges"
        private const val KEY_EMOJI_ENABLED = "emoji_enabled"
        private const val KEY_SUGGESTIONS_ENABLED = "suggestions_enabled"
        private const val KEY_SUGGESTIONS_FLOATING_BAR = "suggestions_floating_bar_enabled"
        private const val KEY_SUGGESTIONS_FLOATING_PANEL = "suggestions_floating_panel_enabled"
        private const val KEY_AUTO_RETURN_SYM = "auto_return_symbols"
        private const val KEY_AUTO_EXPAND_SHORTCUTS = "auto_expand_shortcuts"
        private const val KEY_SHOW_CLIPBOARD = "show_clipboard_btn"
        private const val KEY_SHOW_EDIT_PAD = "show_edit_pad_btn"
        private const val KEY_SHOW_CALC = "show_calc_btn"
        private const val KEY_SHOW_OPACITY = "show_opacity_btn"
        private const val KEY_SHOW_VOICE = "show_voice_btn"
        private const val KEY_SHOW_INCOGNITO = "show_incognito_btn"
        private const val KEY_BG_IMAGE_PATH = "bg_image_path"
        private const val KEY_BG_DIM_PERCENT = "bg_dim_percent"
        private const val KEY_CUSTOM_PANEL = "custom_panel_color"
        private const val KEY_CUSTOM_KEY = "custom_key_color"
        private const val KEY_CUSTOM_ACCENT = "custom_accent_color"
        private const val KEY_POS_X = "pos_x"
        private const val KEY_POS_Y = "pos_y"
        private const val KEY_LAND_POS_X = "land_pos_x"
        private const val KEY_LAND_POS_Y = "land_pos_y"
        private const val KEY_SUG_BAR_POS_X = "sug_bar_pos_x"
        private const val KEY_SUG_BAR_POS_Y = "sug_bar_pos_y"
        private const val KEY_SUG_PANEL_POS_X = "sug_panel_pos_x"
        private const val KEY_SUG_PANEL_POS_Y = "sug_panel_pos_y"
        private const val KEY_CUSTOM_KEYS = "custom_keys_json"
        private const val KEY_SHORTCUTS_JSON = "text_shortcuts_json"
        private const val KEY_CLIPBOARD_JSON = "clipboard_items_json"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
        private const val KEY_LEARNED_WORDS = "learned_words_json"
        private const val KEY_STAT_WORDS = "stat_total_words"
        private const val KEY_STAT_KEYS = "stat_total_keys"
        private const val KEY_STAT_SHORTCUTS = "stat_total_shortcuts"
        private const val KEY_STAT_PEAK_WPM = "stat_peak_wpm"
        private const val KEY_PREVIOUS_IME_ID = "previous_ime_id"
    }
}
