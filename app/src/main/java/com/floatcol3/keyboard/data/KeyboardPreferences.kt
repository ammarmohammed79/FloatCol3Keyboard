package com.floatcol3.keyboard.data

import android.content.Context
import android.content.SharedPreferences
import com.floatcol3.keyboard.engine.ClipboardStore
import com.floatcol3.keyboard.model.ArabicOrder
import com.floatcol3.keyboard.model.CustomKeyOverride
import com.floatcol3.keyboard.model.KeyShape
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.KeyboardSettings
import com.floatcol3.keyboard.model.KeyboardTheme
import com.floatcol3.keyboard.model.LayoutMode
import org.json.JSONArray
import org.json.JSONObject

class KeyboardPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): KeyboardSettings = KeyboardSettings(
        language = runCatching {
            KeyboardLanguage.valueOf(prefs.getString(KEY_LANGUAGE, KeyboardLanguage.ARABIC.name)!!)
        }.getOrDefault(KeyboardLanguage.ARABIC),
        layoutMode = runCatching {
            LayoutMode.valueOf(prefs.getString(KEY_LAYOUT_MODE, LayoutMode.DIRECT_3COL.name)!!)
        }.getOrDefault(LayoutMode.DIRECT_3COL),
        arabicOrder = runCatching {
            ArabicOrder.valueOf(prefs.getString(KEY_ARABIC_ORDER, ArabicOrder.ALPHABETICAL.name)!!)
        }.getOrDefault(ArabicOrder.ALPHABETICAL),
        theme = KeyboardTheme.fromKey(prefs.getString(KEY_THEME, KeyboardTheme.SLATE.key)),
        keyShape = KeyShape.fromKey(prefs.getString(KEY_SHAPE, KeyShape.ROUNDED.key)),
        keyHeightDp = prefs.getInt(KEY_HEIGHT_DP, 34).coerceIn(28, 46),
        keyTextSizeSp = prefs.getInt(KEY_TEXT_SIZE_SP, 16).coerceIn(12, 22),
        boldKeys = prefs.getBoolean(KEY_BOLD_KEYS, false),
        widthDp = prefs.getInt(KEY_WIDTH_DP, 188).coerceIn(156, 248),
        opacityPercent = prefs.getInt(KEY_OPACITY, 95).coerceIn(60, 100),
        longPressDelayMs = prefs.getInt(KEY_LONG_PRESS_MS, 350).coerceIn(200, 650),
        hapticEnabled = prefs.getBoolean(KEY_HAPTIC, true),
        hapticStrength = prefs.getInt(KEY_HAPTIC_STRENGTH, 50).coerceIn(10, 100),
        soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, false),
        snapToEdges = prefs.getBoolean(KEY_SNAP, true),
        emojiEnabled = prefs.getBoolean(KEY_EMOJI_ENABLED, true),
        suggestionsEnabled = prefs.getBoolean(KEY_SUGGESTIONS_ENABLED, true),
        autoReturnFromSymbols = prefs.getBoolean(KEY_AUTO_RETURN_SYM, true),
        customPanelColor = prefs.getInt(KEY_CUSTOM_PANEL, 0xFFF8FAFC.toInt()),
        customKeyColor = prefs.getInt(KEY_CUSTOM_KEY, 0xFFFFFFFF.toInt()),
        customAccentColor = prefs.getInt(KEY_CUSTOM_ACCENT, 0xFF0284C7.toInt()),
        posX = prefs.getFloat(KEY_POS_X, -1f),
        posY = prefs.getFloat(KEY_POS_Y, -1f),
        customKeys = loadCustomKeys()
    )

    fun saveLanguage(language: KeyboardLanguage) = prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
    fun saveLayoutMode(mode: LayoutMode) = prefs.edit().putString(KEY_LAYOUT_MODE, mode.name).apply()
    fun saveArabicOrder(order: ArabicOrder) = prefs.edit().putString(KEY_ARABIC_ORDER, order.name).apply()
    fun saveTheme(theme: KeyboardTheme) = prefs.edit().putString(KEY_THEME, theme.key).apply()
    fun saveKeyShape(shape: KeyShape) = prefs.edit().putString(KEY_SHAPE, shape.key).apply()
    fun saveKeyHeightDp(heightDp: Int) = prefs.edit().putInt(KEY_HEIGHT_DP, heightDp.coerceIn(28, 46)).apply()
    fun saveKeyTextSizeSp(sizeSp: Int) = prefs.edit().putInt(KEY_TEXT_SIZE_SP, sizeSp.coerceIn(12, 22)).apply()
    fun saveBoldKeys(bold: Boolean) = prefs.edit().putBoolean(KEY_BOLD_KEYS, bold).apply()
    fun saveWidthDp(widthDp: Int) = prefs.edit().putInt(KEY_WIDTH_DP, widthDp.coerceIn(156, 248)).apply()
    fun saveOpacityPercent(opacity: Int) = prefs.edit().putInt(KEY_OPACITY, opacity.coerceIn(60, 100)).apply()
    fun saveLongPressDelayMs(delayMs: Int) = prefs.edit().putInt(KEY_LONG_PRESS_MS, delayMs.coerceIn(200, 650)).apply()
    fun saveHapticEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    fun saveHapticStrength(strength: Int) = prefs.edit().putInt(KEY_HAPTIC_STRENGTH, strength.coerceIn(10, 100)).apply()
    fun saveSoundEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    fun saveSnapToEdges(enabled: Boolean) = prefs.edit().putBoolean(KEY_SNAP, enabled).apply()
    fun saveEmojiEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_EMOJI_ENABLED, enabled).apply()
    fun saveSuggestionsEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SUGGESTIONS_ENABLED, enabled).apply()
    fun saveAutoReturnFromSymbols(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_RETURN_SYM, enabled).apply()

    fun saveCustomColors(panelColor: Int, keyColor: Int, accentColor: Int) {
        prefs.edit()
            .putInt(KEY_CUSTOM_PANEL, panelColor)
            .putInt(KEY_CUSTOM_KEY, keyColor)
            .putInt(KEY_CUSTOM_ACCENT, accentColor)
            .apply()
    }

    fun savePosition(x: Float, y: Float) {
        prefs.edit().putFloat(KEY_POS_X, x).putFloat(KEY_POS_Y, y).apply()
    }

    fun resetPosition() {
        prefs.edit().putFloat(KEY_POS_X, -1f).putFloat(KEY_POS_Y, -1f).apply()
    }

    fun setCustomKey(keyId: String, override: CustomKeyOverride?) {
        val map = loadCustomKeys().toMutableMap()
        if (override == null) map.remove(keyId) else map[keyId] = override
        saveCustomKeys(map)
    }

    fun resetAllCustomKeys() {
        prefs.edit().remove(KEY_CUSTOM_KEYS).apply()
    }

    // --- Clipboard persistence ---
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
                    list.add(
                        ClipboardStore.ClipItem(
                            id = id,
                            text = text,
                            pinned = obj.optBoolean("pinned", false),
                            timestampMs = obj.optLong("ts", 0L)
                        )
                    )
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

    // --- Recent Emojis ---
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

    // --- Learned Words ---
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

    // --- Full JSON Export / Import Backup ---
    fun exportBackupJson(): String {
        val s = load()
        val root = JSONObject()
        root.put("version", 1)
        root.put("language", s.language.name)
        root.put("layoutMode", s.layoutMode.name)
        root.put("arabicOrder", s.arabicOrder.name)
        root.put("theme", s.theme.key)
        root.put("keyShape", s.keyShape.key)
        root.put("keyHeightDp", s.keyHeightDp)
        root.put("keyTextSizeSp", s.keyTextSizeSp)
        root.put("boldKeys", s.boldKeys)
        root.put("widthDp", s.widthDp)
        root.put("opacityPercent", s.opacityPercent)
        root.put("longPressDelayMs", s.longPressDelayMs)
        root.put("hapticEnabled", s.hapticEnabled)
        root.put("hapticStrength", s.hapticStrength)
        root.put("soundEnabled", s.soundEnabled)
        root.put("snapToEdges", s.snapToEdges)
        root.put("emojiEnabled", s.emojiEnabled)
        root.put("suggestionsEnabled", s.suggestionsEnabled)
        root.put("autoReturnFromSymbols", s.autoReturnFromSymbols)
        root.put("customPanelColor", s.customPanelColor)
        root.put("customKeyColor", s.customKeyColor)
        root.put("customAccentColor", s.customAccentColor)
        root.put("customKeys", serializeCustomKeys(s.customKeys))
        return root.toString(2)
    }

    fun importBackupJson(rawJson: String): Boolean = runCatching {
        val root = JSONObject(rawJson)
        val ed = prefs.edit()
        root.optString("language").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_LANGUAGE, it) }
        root.optString("layoutMode").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_LAYOUT_MODE, it) }
        root.optString("arabicOrder").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_ARABIC_ORDER, it) }
        root.optString("theme").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_THEME, it) }
        root.optString("keyShape").takeIf { it.isNotEmpty() }?.let { ed.putString(KEY_SHAPE, it) }
        if (root.has("keyHeightDp")) ed.putInt(KEY_HEIGHT_DP, root.getInt("keyHeightDp").coerceIn(28, 46))
        if (root.has("keyTextSizeSp")) ed.putInt(KEY_TEXT_SIZE_SP, root.getInt("keyTextSizeSp").coerceIn(12, 22))
        if (root.has("boldKeys")) ed.putBoolean(KEY_BOLD_KEYS, root.getBoolean("boldKeys"))
        if (root.has("widthDp")) ed.putInt(KEY_WIDTH_DP, root.getInt("widthDp").coerceIn(156, 248))
        if (root.has("opacityPercent")) ed.putInt(KEY_OPACITY, root.getInt("opacityPercent").coerceIn(60, 100))
        if (root.has("longPressDelayMs")) ed.putInt(KEY_LONG_PRESS_MS, root.getInt("longPressDelayMs").coerceIn(200, 650))
        if (root.has("hapticEnabled")) ed.putBoolean(KEY_HAPTIC, root.getBoolean("hapticEnabled"))
        if (root.has("hapticStrength")) ed.putInt(KEY_HAPTIC_STRENGTH, root.getInt("hapticStrength").coerceIn(10, 100))
        if (root.has("soundEnabled")) ed.putBoolean(KEY_SOUND_ENABLED, root.getBoolean("soundEnabled"))
        if (root.has("snapToEdges")) ed.putBoolean(KEY_SNAP, root.getBoolean("snapToEdges"))
        if (root.has("emojiEnabled")) ed.putBoolean(KEY_EMOJI_ENABLED, root.getBoolean("emojiEnabled"))
        if (root.has("suggestionsEnabled")) ed.putBoolean(KEY_SUGGESTIONS_ENABLED, root.getBoolean("suggestionsEnabled"))
        if (root.has("autoReturnFromSymbols")) ed.putBoolean(KEY_AUTO_RETURN_SYM, root.getBoolean("autoReturnFromSymbols"))
        if (root.has("customPanelColor")) ed.putInt(KEY_CUSTOM_PANEL, root.getInt("customPanelColor"))
        if (root.has("customKeyColor")) ed.putInt(KEY_CUSTOM_KEY, root.getInt("customKeyColor"))
        if (root.has("customAccentColor")) ed.putInt(KEY_CUSTOM_ACCENT, root.getInt("customAccentColor"))
        val ck = root.optJSONObject("customKeys")
        if (ck != null) ed.putString(KEY_CUSTOM_KEYS, ck.toString())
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

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val PREFS_NAME = "floatcol3_keyboard_prefs"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_LAYOUT_MODE = "layout_mode"
        private const val KEY_ARABIC_ORDER = "arabic_order"
        private const val KEY_THEME = "theme"
        private const val KEY_SHAPE = "key_shape"
        private const val KEY_HEIGHT_DP = "key_height_dp"
        private const val KEY_TEXT_SIZE_SP = "key_text_size_sp"
        private const val KEY_BOLD_KEYS = "bold_keys"
        private const val KEY_WIDTH_DP = "width_dp"
        private const val KEY_OPACITY = "opacity_percent"
        private const val KEY_LONG_PRESS_MS = "long_press_delay_ms"
        private const val KEY_HAPTIC = "haptic_enabled"
        private const val KEY_HAPTIC_STRENGTH = "haptic_strength"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_SNAP = "snap_to_edges"
        private const val KEY_EMOJI_ENABLED = "emoji_enabled"
        private const val KEY_SUGGESTIONS_ENABLED = "suggestions_enabled"
        private const val KEY_AUTO_RETURN_SYM = "auto_return_symbols"
        private const val KEY_CUSTOM_PANEL = "custom_panel_color"
        private const val KEY_CUSTOM_KEY = "custom_key_color"
        private const val KEY_CUSTOM_ACCENT = "custom_accent_color"
        private const val KEY_POS_X = "pos_x"
        private const val KEY_POS_Y = "pos_y"
        private const val KEY_CUSTOM_KEYS = "custom_keys_json"
        private const val KEY_CLIPBOARD_JSON = "clipboard_items_json"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
        private const val KEY_LEARNED_WORDS = "learned_words_json"
    }
}
