package com.floatcol3.keyboard.data

import android.content.Context
import android.content.SharedPreferences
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
        snapToEdges = prefs.getBoolean(KEY_SNAP, true),
        posX = prefs.getFloat(KEY_POS_X, -1f),
        posY = prefs.getFloat(KEY_POS_Y, -1f),
        customKeys = loadCustomKeys()
    )

    fun saveLanguage(language: KeyboardLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
    }

    fun saveLayoutMode(mode: LayoutMode) {
        prefs.edit().putString(KEY_LAYOUT_MODE, mode.name).apply()
    }

    fun saveArabicOrder(order: ArabicOrder) {
        prefs.edit().putString(KEY_ARABIC_ORDER, order.name).apply()
    }

    fun saveTheme(theme: KeyboardTheme) {
        prefs.edit().putString(KEY_THEME, theme.key).apply()
    }

    fun saveKeyShape(shape: KeyShape) {
        prefs.edit().putString(KEY_SHAPE, shape.key).apply()
    }

    fun saveKeyHeightDp(heightDp: Int) {
        prefs.edit().putInt(KEY_HEIGHT_DP, heightDp.coerceIn(28, 46)).apply()
    }

    fun saveKeyTextSizeSp(sizeSp: Int) {
        prefs.edit().putInt(KEY_TEXT_SIZE_SP, sizeSp.coerceIn(12, 22)).apply()
    }

    fun saveBoldKeys(bold: Boolean) {
        prefs.edit().putBoolean(KEY_BOLD_KEYS, bold).apply()
    }

    fun saveWidthDp(widthDp: Int) {
        prefs.edit().putInt(KEY_WIDTH_DP, widthDp.coerceIn(156, 248)).apply()
    }

    fun saveOpacityPercent(opacity: Int) {
        prefs.edit().putInt(KEY_OPACITY, opacity.coerceIn(60, 100)).apply()
    }

    fun saveLongPressDelayMs(delayMs: Int) {
        prefs.edit().putInt(KEY_LONG_PRESS_MS, delayMs.coerceIn(200, 650)).apply()
    }

    fun saveHapticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    }

    fun saveSnapToEdges(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SNAP, enabled).apply()
    }

    fun savePosition(x: Float, y: Float) {
        prefs.edit()
            .putFloat(KEY_POS_X, x)
            .putFloat(KEY_POS_Y, y)
            .apply()
    }

    fun resetPosition() {
        prefs.edit()
            .putFloat(KEY_POS_X, -1f)
            .putFloat(KEY_POS_Y, -1f)
            .apply()
    }

    fun setCustomKey(keyId: String, override: CustomKeyOverride?) {
        val map = loadCustomKeys().toMutableMap()
        if (override == null) {
            map.remove(keyId)
        } else {
            map[keyId] = override
        }
        saveCustomKeys(map)
    }

    fun resetAllCustomKeys() {
        prefs.edit().remove(KEY_CUSTOM_KEYS).apply()
    }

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

    private fun saveCustomKeys(map: Map<String, CustomKeyOverride>) {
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
        prefs.edit().putString(KEY_CUSTOM_KEYS, root.toString()).apply()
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
        private const val KEY_SNAP = "snap_to_edges"
        private const val KEY_POS_X = "pos_x"
        private const val KEY_POS_Y = "pos_y"
        private const val KEY_CUSTOM_KEYS = "custom_keys_json"
    }
}
