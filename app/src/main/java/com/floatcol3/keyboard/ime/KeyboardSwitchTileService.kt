package com.floatcol3.keyboard.ime

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.floatcol3.keyboard.R
import com.floatcol3.keyboard.data.KeyboardPreferences

/**
 * Quick Settings Tile that automatically toggles between any active keyboard and
 * 3Cols Floating Keyboard without showing the "Choose input method" dialog when
 * QuickSwitchAccessibilityService (Android 11+) or WRITE_SECURE_SETTINGS is active.
 */
class KeyboardSwitchTileService : TileService() {

    private val preferences by lazy { KeyboardPreferences(this) }

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTileState()
    }

    override fun onStartListening() {
        super.onStartListening()
        recordOtherKeyboardIfActive()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        if (!ImeSwitchHelper.isOurImeEnabled(this)) {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launchActivityAndCollapse(intent)
            return
        }

        if (ImeSwitchHelper.isOurImeActive(this)) {
            switchFrom3ColsToPrevious()
        } else {
            switchFromOtherTo3Cols()
        }
    }

    private fun switchFrom3ColsToPrevious() {
        val savedPrev = preferences.loadPreviousImeId()
        val prevImeId = ImeSwitchHelper.resolvePreviousImeId(this, savedPrev)
        val prevName = ImeSwitchHelper.resolveImeDisplayName(this, prevImeId)
        val switchedMsg = if (!prevName.isNullOrBlank()) {
            getString(R.string.tile_switched_to, prevName)
        } else {
            getString(R.string.tile_switched_previous)
        }

        // 1) Automatic 1-tap switch via Accessibility SoftKeyboardController (Android 11+, no ADB/root)
        if (prevImeId != null && QuickSwitchAccessibilityService.switchToIme(prevImeId, dismissShade = true)) {
            refreshTileState()
            Toast.makeText(this, switchedMsg, Toast.LENGTH_SHORT).show()
            return
        }

        // 2) Automatic direct switch when WRITE_SECURE_SETTINGS is granted
        if (prevImeId != null && ImeSwitchHelper.directSwitchToIme(this, prevImeId)) {
            refreshTileState()
            Toast.makeText(this, switchedMsg, Toast.LENGTH_SHORT).show()
            return
        }

        // 3) Instant switch back via running InputMethodService (zero permissions needed)
        if (FloatCol3InputMethodService.switchActiveServiceToPrevious()) {
            refreshTileState()
            Toast.makeText(this, switchedMsg, Toast.LENGTH_SHORT).show()
            return
        }

        // 4) Last-resort fallback: native IME picker
        launchImePicker()
    }

    private fun switchFromOtherTo3Cols() {
        // Save the currently active keyboard so the next tap returns straight to it
        recordOtherKeyboardIfActive()

        val ourImeId = ImeSwitchHelper.resolveOurImeId(this)
        val switchedMsg = getString(R.string.tile_switched_to, getString(R.string.app_name))

        // 1) Automatic 1-tap switch via Accessibility SoftKeyboardController (Android 11+, no ADB/root)
        if (QuickSwitchAccessibilityService.switchToIme(ourImeId, dismissShade = true)) {
            refreshTileState()
            Toast.makeText(this, switchedMsg, Toast.LENGTH_SHORT).show()
            return
        }

        // 2) Automatic direct switch when WRITE_SECURE_SETTINGS is granted
        if (ImeSwitchHelper.directSwitchToIme(this, ourImeId)) {
            refreshTileState()
            Toast.makeText(this, switchedMsg, Toast.LENGTH_SHORT).show()
            return
        }

        // 3) Fallback if automatic switcher service hasn't been enabled yet
        Toast.makeText(this, R.string.tile_enable_auto_switch_hint, Toast.LENGTH_LONG).show()
        launchImePicker()
    }

    private fun recordOtherKeyboardIfActive() {
        val current = ImeSwitchHelper.currentDefaultImeId(this)
        if (current.isNotBlank() && !ImeSwitchHelper.isOurImeId(current, packageName)) {
            preferences.savePreviousImeId(current)
        }
    }

    private fun launchImePicker() {
        val intent = Intent(this, ImeSwitchTrampolineActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }
        launchActivityAndCollapse(intent)
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun launchActivityAndCollapse(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun refreshTileState() {
        val tile = qsTile ?: return
        val enabled = ImeSwitchHelper.isOurImeEnabled(this)
        val active = enabled && ImeSwitchHelper.isOurImeActive(this)

        tile.label = getString(R.string.tile_label)
        tile.state = when {
            !enabled -> Tile.STATE_INACTIVE
            active -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !enabled -> getString(R.string.tile_subtitle_enable)
                active -> {
                    val prevId = ImeSwitchHelper.resolvePreviousImeId(this, preferences.loadPreviousImeId())
                    val prevName = ImeSwitchHelper.resolveImeDisplayName(this, prevId)
                    if (!prevName.isNullOrBlank()) {
                        getString(R.string.tile_subtitle_back_to, prevName)
                    } else {
                        getString(R.string.tile_subtitle_active)
                    }
                }
                else -> getString(R.string.tile_subtitle_tap_switch)
            }
        }
        tile.updateTile()
    }

    companion object {
        fun requestTileUpdate(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, KeyboardSwitchTileService::class.java)
                )
            }
        }
    }
}
