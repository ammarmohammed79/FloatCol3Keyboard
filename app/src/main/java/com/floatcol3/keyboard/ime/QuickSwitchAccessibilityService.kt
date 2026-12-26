package com.floatcol3.keyboard.ime

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Lightweight, privacy-first AccessibilityService (canRetrieveWindowContent="false") used
 * exclusively on Android 11+ (API 30+) to switch input methods automatically in one tap
 * via SoftKeyboardController.switchToInputMethod() without showing the "Choose input method"
 * dialog and without requiring ADB, Shizuku, or root.
 */
class QuickSwitchAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = WeakReference(this)
        KeyboardSwitchTileService.requestTileUpdate(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance?.get() === this) {
            instance = null
        }
        KeyboardSwitchTileService.requestTileUpdate(this)
        super.onDestroy()
    }

    fun switchToImeInternal(targetImeId: String, dismissShade: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        if (targetImeId.isBlank()) return false
        val switched = runCatching {
            softKeyboardController.switchToInputMethod(targetImeId)
        }.getOrDefault(false)
        if (switched && dismissShade && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE) }
        }
        return switched
    }

    companion object {
        @Volatile
        private var instance: WeakReference<QuickSwitchAccessibilityService>? = null

        fun isRunning(): Boolean = instance?.get() != null

        fun isEnabledInSettings(context: Context): Boolean {
            if (isRunning()) return true
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            val expectedShort = "${context.packageName}/.ime.QuickSwitchAccessibilityService"
            val expectedFull = "${context.packageName}/${QuickSwitchAccessibilityService::class.java.name}"
            return enabled.split(':').any { entry ->
                entry.equals(expectedShort, ignoreCase = true) ||
                    entry.equals(expectedFull, ignoreCase = true)
            }
        }

        fun switchToIme(targetImeId: String, dismissShade: Boolean = true): Boolean {
            val svc = instance?.get() ?: return false
            return svc.switchToImeInternal(targetImeId, dismissShade)
        }
    }
}
