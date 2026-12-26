package com.floatcol3.keyboard.ime

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.inputmethod.InputMethodManager

/**
 * Invisible trampoline activity launched from the Quick Settings Tile on standard Android
 * devices (without WRITE_SECURE_SETTINGS) to display Android's native Input Method Picker
 * cleanly after the notification shade collapses, then immediately finish.
 */
class ImeSwitchTrampolineActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var pickerOpened = false
    private var focusLostOnce = false

    private val fallbackFinishRunnable = Runnable {
        KeyboardSwitchTileService.requestTileUpdate(this)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Safety finish in case the dialog never gains/loses focus
        handler.postDelayed(fallbackFinishRunnable, 6000L)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !pickerOpened) {
            pickerOpened = true
            handler.postDelayed({
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
            }, 120L)
        } else if (!hasFocus && pickerOpened) {
            focusLostOnce = true
        } else if (hasFocus && focusLostOnce) {
            handler.removeCallbacks(fallbackFinishRunnable)
            KeyboardSwitchTileService.requestTileUpdate(this)
            finish()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(fallbackFinishRunnable)
        KeyboardSwitchTileService.requestTileUpdate(this)
        super.onDestroy()
    }
}
