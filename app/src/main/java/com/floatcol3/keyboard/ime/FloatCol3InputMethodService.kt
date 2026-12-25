package com.floatcol3.keyboard.ime

import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Region
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.text.TextUtils
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import com.floatcol3.keyboard.data.KeyboardPreferences
import com.floatcol3.keyboard.engine.MultiTapEngine
import com.floatcol3.keyboard.model.EnterIconType
import com.floatcol3.keyboard.model.KeyAction
import com.floatcol3.keyboard.model.KeySpec
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.LayoutMode
import com.floatcol3.keyboard.model.ShiftState
import com.floatcol3.keyboard.ui.FloatingKeyboardView

/**
 * Android InputMethodService implementing a true floating 3-column vertical keyboard.
 *
 * Uses a full-screen transparent IME overlay combined with
 * [InputMethodService.Insets.TOUCHABLE_INSETS_REGION] so touches outside the floating
 * 3-column panel pass directly through to the active app without resizing it.
 */
class FloatCol3InputMethodService : InputMethodService(), FloatingKeyboardView.Listener {

    private lateinit var preferences: KeyboardPreferences
    private val multiTapEngine = MultiTapEngine(timeoutMs = 750L)

    private var rootOverlay: FrameLayout? = null
    private var floatingView: FloatingKeyboardView? = null

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        floatingView?.applySettings(preferences.load())
    }

    override fun onCreate() {
        super.onCreate()
        preferences = KeyboardPreferences(this)
        preferences.registerListener(prefListener)
    }

    override fun onDestroy() {
        preferences.unregisterListener(prefListener)
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        configureTransparentFullWindow()

        val displayHeight = resources.displayMetrics.heightPixels
        val overlay = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                displayHeight
            )
            setBackgroundColor(Color.TRANSPARENT)
        }

        val keyboardView = FloatingKeyboardView(this, this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                displayHeight
            )
        }
        keyboardView.applySettings(preferences.load(), forceReposition = true)

        overlay.addView(keyboardView)
        rootOverlay = overlay
        floatingView = keyboardView
        return overlay
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        configureTransparentFullWindow()
        multiTapEngine.reset()

        val view = floatingView ?: return
        view.applySettings(preferences.load())
        view.setEnterIcon(resolveEnterIcon(info))

        val inputClass = (info?.inputType ?: 0) and EditorInfo.TYPE_MASK_CLASS
        val wantsNumbers = inputClass == EditorInfo.TYPE_CLASS_NUMBER ||
            inputClass == EditorInfo.TYPE_CLASS_PHONE
        view.setSymbolsActive(wantsNumbers)
        requestInsetsRefresh()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        multiTapEngine.reset()
        floatingView?.dismissPopup()
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val decor = window?.window?.decorView ?: return
        val decorHeight = decor.height

        // Keep underlying app full-sized and unobstructed behind the floating panel.
        outInsets.contentTopInsets = decorHeight
        outInsets.visibleTopInsets = decorHeight
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION

        val region = Region()
        val rects = floatingView?.getTouchableRects().orEmpty()
        for (rect in rects) {
            region.op(rect, Region.Op.UNION)
        }
        outInsets.touchableRegion.set(region)
    }

    override fun onKeyPressed(key: KeySpec) {
        val ic = currentInputConnection ?: return
        val view = floatingView ?: return

        when (key.action) {
            KeyAction.CHARACTER -> {
                multiTapEngine.reset()
                ic.commitText(key.output, 1)
                if (view.currentShiftState() == ShiftState.ONCE) {
                    view.setShiftState(ShiftState.OFF)
                }
            }

            KeyAction.MULTI_TAP -> {
                val result = multiTapEngine.onTap(
                    keyId = key.id,
                    cycleChars = key.cycleChars,
                    nowMs = SystemClock.uptimeMillis()
                ) ?: return

                if (result.replacePreviousChar) {
                    ic.deleteSurroundingText(1, 0)
                }
                ic.commitText(result.textToCommit, 1)
                if (view.currentShiftState() == ShiftState.ONCE && !result.replacePreviousChar) {
                    view.setShiftState(ShiftState.OFF)
                }
            }

            KeyAction.SPACE -> {
                multiTapEngine.reset()
                ic.commitText(" ", 1)
            }

            KeyAction.BACKSPACE -> {
                multiTapEngine.reset()
                val selected = ic.getSelectedText(0)
                if (!TextUtils.isEmpty(selected)) {
                    ic.commitText("", 1)
                } else {
                    val before = ic.getTextBeforeCursor(2, 0)
                    val deleteCount = if (before != null && before.length == 2 &&
                        Character.isSurrogatePair(before[0], before[1])
                    ) {
                        2
                    } else {
                        1
                    }
                    ic.deleteSurroundingText(deleteCount, 0)
                }
            }

            KeyAction.ENTER -> {
                multiTapEngine.reset()
                handleEnterKey()
            }

            KeyAction.SHIFT -> {
                multiTapEngine.reset()
                val next = when (view.currentShiftState()) {
                    ShiftState.OFF -> ShiftState.ONCE
                    ShiftState.ONCE -> ShiftState.CAPS_LOCK
                    ShiftState.CAPS_LOCK -> ShiftState.OFF
                }
                view.setShiftState(next)
            }

            KeyAction.TOGGLE_SYMBOLS -> {
                multiTapEngine.reset()
                view.setSymbolsActive(!view.isSymbolsActive())
                requestInsetsRefresh()
            }

            KeyAction.TOGGLE_LANGUAGE -> {
                multiTapEngine.reset()
                val next = if (view.currentLanguage() == KeyboardLanguage.ARABIC) {
                    KeyboardLanguage.ENGLISH
                } else {
                    KeyboardLanguage.ARABIC
                }
                preferences.saveLanguage(next)
                view.applySettings(preferences.load())
            }
        }
    }

    override fun onVariantSelected(text: String) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        ic.commitText(text, 1)
        if (floatingView?.currentShiftState() == ShiftState.ONCE) {
            floatingView?.setShiftState(ShiftState.OFF)
        }
    }

    override fun onLanguageToggled(newLanguage: KeyboardLanguage) {
        multiTapEngine.reset()
        preferences.saveLanguage(newLanguage)
    }

    override fun onLayoutModeToggled(newMode: LayoutMode) {
        multiTapEngine.reset()
        preferences.saveLayoutMode(newMode)
        requestInsetsRefresh()
    }

    override fun onPositionSaved(x: Float, y: Float) {
        preferences.savePosition(x, y)
    }

    override fun onRequestHide() {
        multiTapEngine.reset()
        requestHideSelf(0)
    }

    override fun onTouchableBoundsChanged() {
        requestInsetsRefresh()
    }

    private fun handleEnterKey() {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo
        val imeAction = (editorInfo?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val isMultiLine = ((editorInfo?.inputType ?: 0) and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0

        if (!isMultiLine && imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(imeAction)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    private fun resolveEnterIcon(info: EditorInfo?): EnterIconType {
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val isMultiLine = ((info?.inputType ?: 0) and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        if (isMultiLine) return EnterIconType.RETURN
        return when (action) {
            EditorInfo.IME_ACTION_SEARCH -> EnterIconType.SEARCH
            EditorInfo.IME_ACTION_SEND -> EnterIconType.SEND
            EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_NEXT -> EnterIconType.NEXT
            EditorInfo.IME_ACTION_DONE -> EnterIconType.DONE
            else -> EnterIconType.RETURN
        }
    }

    private fun configureTransparentFullWindow() {
        window?.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0f)
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    private fun requestInsetsRefresh() {
        rootOverlay?.requestLayout()
    }
}
