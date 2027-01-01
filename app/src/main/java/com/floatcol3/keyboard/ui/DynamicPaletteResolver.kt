package com.floatcol3.keyboard.ui

import android.content.Context
import android.os.Build
import androidx.core.content.ContextCompat
import com.floatcol3.keyboard.model.KeyboardSettings
import com.floatcol3.keyboard.model.KeyboardTheme
import com.floatcol3.keyboard.model.KeyboardThemePalette

/**
 * Resolves a Solid Material You Dynamic Color palette on Android 12+ (API 31+)
 * from the user's wallpaper tonal roles, falling back cleanly to Solid Expressive
 * Cobalt Light/Dark on older Android versions.
 */
object DynamicPaletteResolver {

    fun resolve(context: Context, settings: KeyboardSettings, isNightMode: Boolean): KeyboardThemePalette {
        if (settings.theme != KeyboardTheme.DYNAMIC) {
            return settings.resolvePalette(isNightMode)
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return if (isNightMode) KeyboardTheme.SLATE.palette else KeyboardTheme.LIGHT.palette
        }
        return runCatching {
            val c = { resId: Int -> ContextCompat.getColor(context, resId) }
            if (isNightMode) {
                val panel = c(android.R.color.system_neutral1_900)
                val header = c(android.R.color.system_neutral1_800)
                val keyBg = c(android.R.color.system_neutral2_800)
                val keyPressed = c(android.R.color.system_neutral2_700)
                val keySec = c(android.R.color.system_neutral1_700)
                val accent = c(android.R.color.system_accent1_300)
                val accentText = if (KeyboardSettings.isColorLight(accent)) {
                    c(android.R.color.system_accent1_900)
                } else {
                    0xFFFFFFFF.toInt()
                }
                KeyboardThemePalette(
                    id = "dynamic_dark",
                    panelBg = (0xFF shl 24) or (panel and 0x00FFFFFF),
                    panelStroke = c(android.R.color.system_neutral2_700),
                    headerBg = header,
                    keyNormalBg = keyBg,
                    keyNormalPressed = keyPressed,
                    keySecondaryBg = keySec,
                    keyAccentBg = accent,
                    keyText = c(android.R.color.system_neutral1_50),
                    keySubText = c(android.R.color.system_neutral2_300),
                    accentText = accentText,
                    handleColor = accent,
                    popupBg = c(android.R.color.system_neutral1_900)
                )
            } else {
                val panel = c(android.R.color.system_neutral1_100)
                val header = c(android.R.color.system_neutral2_100)
                val keyBg = c(android.R.color.system_neutral1_0)
                val keyPressed = c(android.R.color.system_accent1_100)
                val keySec = c(android.R.color.system_neutral2_200)
                val accent = c(android.R.color.system_accent1_600)
                val accentText = if (KeyboardSettings.isColorLight(accent)) {
                    c(android.R.color.system_neutral1_900)
                } else {
                    0xFFFFFFFF.toInt()
                }
                KeyboardThemePalette(
                    id = "dynamic_light",
                    panelBg = (0xFF shl 24) or (panel and 0x00FFFFFF),
                    panelStroke = c(android.R.color.system_neutral2_300),
                    headerBg = header,
                    keyNormalBg = keyBg,
                    keyNormalPressed = keyPressed,
                    keySecondaryBg = keySec,
                    keyAccentBg = accent,
                    keyText = c(android.R.color.system_neutral1_900),
                    keySubText = c(android.R.color.system_neutral2_600),
                    accentText = accentText,
                    handleColor = accent,
                    popupBg = c(android.R.color.system_neutral1_50)
                )
            }
        }.getOrElse {
            if (isNightMode) KeyboardTheme.SLATE.palette else KeyboardTheme.LIGHT.palette
        }
    }
}
