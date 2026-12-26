package com.floatcol3.keyboard.ime

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat

/**
 * Helper for inspecting active/enabled IMEs, tracking the previous keyboard,
 * and performing instant switching when WRITE_SECURE_SETTINGS is granted.
 */
object ImeSwitchHelper {

    fun currentDefaultImeId(context: Context): String =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()

    fun isOurImeId(imeId: String, packageName: String): Boolean =
        imeId.startsWith("$packageName/")

    fun isSameImeId(first: String, second: String): Boolean {
        if (first.isBlank() || second.isBlank()) return false
        if (first == second) return true
        return normalizeImeId(first) == normalizeImeId(second)
    }

    fun normalizeImeId(imeId: String): String {
        val slash = imeId.indexOf('/')
        if (slash <= 0 || slash >= imeId.lastIndex) return imeId.trim()
        val pkg = imeId.substring(0, slash).trim()
        val cls = imeId.substring(slash + 1).trim()
        val fullCls = if (cls.startsWith(".")) "$pkg$cls" else cls
        return "$pkg/$fullCls"
    }

    fun isOurImeActive(context: Context): Boolean =
        isOurImeId(currentDefaultImeId(context), context.packageName)

    fun isOurImeEnabled(context: Context): Boolean {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
        return imm.enabledInputMethodList.any { it.packageName == context.packageName }
    }

    fun resolveOurImeId(context: Context): String {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val found = imm?.enabledInputMethodList?.firstOrNull { it.packageName == context.packageName }?.id
        return found ?: "${context.packageName}/.ime.FloatCol3InputMethodService"
    }

    fun hasWriteSecureSettings(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun hasInstantAutoSwitch(context: Context): Boolean =
        QuickSwitchAccessibilityService.isEnabledInSettings(context) || hasWriteSecureSettings(context)

    fun resolvePreviousImeId(context: Context, savedPreviousId: String): String? {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return null
        val enabledIds = imm.enabledInputMethodList.map { it.id }
        return selectPreviousImeCandidate(
            currentImeId = currentDefaultImeId(context),
            savedPreviousId = savedPreviousId,
            enabledImeIds = enabledIds,
            ourPackageName = context.packageName
        )
    }

    fun resolveImeDisplayName(context: Context, imeId: String?): String? {
        if (imeId.isNullOrBlank()) return null
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return null
        val info = imm.enabledInputMethodList.firstOrNull { isSameImeId(it.id, imeId) } ?: return null
        return runCatching { info.loadLabel(context.packageManager).toString() }.getOrNull()
    }

    /**
     * Switches the system default keyboard directly when WRITE_SECURE_SETTINGS is granted.
     * Resets subtype to default (-1) and compares normalized component IDs so short/full
     * class names never cause false negatives.
     */
    fun directSwitchToIme(context: Context, targetImeId: String): Boolean {
        if (targetImeId.isBlank() || !hasWriteSecureSettings(context)) return false
        return runCatching {
            val cr = context.contentResolver
            Settings.Secure.putString(cr, Settings.Secure.DEFAULT_INPUT_METHOD, targetImeId)
            runCatching { Settings.Secure.putInt(cr, "selected_input_method_subtype", -1) }
            isSameImeId(currentDefaultImeId(context), targetImeId)
        }.getOrDefault(false)
    }

    /**
     * Pure selection helper for choosing the best previous keyboard ID to switch back to.
     */
    fun selectPreviousImeCandidate(
        currentImeId: String,
        savedPreviousId: String,
        enabledImeIds: List<String>,
        ourPackageName: String
    ): String? {
        val otherEnabled = enabledImeIds.filter { !isOurImeId(it, ourPackageName) }
        if (otherEnabled.isEmpty()) return null
        if (savedPreviousId.isNotBlank()) {
            val matched = otherEnabled.firstOrNull { isSameImeId(it, savedPreviousId) }
            if (matched != null) return matched
        }
        if (currentImeId.isNotBlank() && !isOurImeId(currentImeId, ourPackageName)) {
            val matchedCurrent = otherEnabled.firstOrNull { isSameImeId(it, currentImeId) }
            if (matchedCurrent != null) return matchedCurrent
        }
        return otherEnabled.first()
    }
}
