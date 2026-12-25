package com.floatcol3.keyboard.ime

import android.content.ClipboardManager
import android.content.Context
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
import com.floatcol3.keyboard.engine.ClipboardStore
import com.floatcol3.keyboard.engine.MultiTapEngine
import com.floatcol3.keyboard.engine.WordSuggestionEngine
import com.floatcol3.keyboard.model.EnterIconType
import com.floatcol3.keyboard.model.KeyAction
import com.floatcol3.keyboard.model.KeySpec
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.LayoutMode
import com.floatcol3.keyboard.model.ShiftState
import com.floatcol3.keyboard.ui.FloatingKeyboardView
import kotlin.math.abs

/**
 * Android InputMethodService implementing a true floating 3-column vertical keyboard.
 *
 * Includes optional 3-word bilingual suggestions, live clipboard history with pinned snippets,
 * optional 3-column emoji drawer, Spacebar cursor swipe, Backspace swipe-delete-word,
 * smart auto-return from symbols, and live corner resizing.
 */
class FloatCol3InputMethodService : InputMethodService(), FloatingKeyboardView.Listener {

    private lateinit var preferences: KeyboardPreferences
    private lateinit var suggestionEngine: WordSuggestionEngine
    private lateinit var clipboardStore: ClipboardStore
    private var clipboardManager: ClipboardManager? = null

    private val multiTapEngine = MultiTapEngine(timeoutMs = 750L)
    private var typedInSymbolsMode: Boolean = false

    private var rootOverlay: FrameLayout? = null
    private var floatingView: FloatingKeyboardView? = null

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        val updated = preferences.load()
        floatingView?.applySettings(updated)
        refreshSuggestions()
    }

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureSystemClipboard()
    }

    override fun onCreate() {
        super.onCreate()
        preferences = KeyboardPreferences(this)
        suggestionEngine = WordSuggestionEngine(preferences.loadLearnedWords())
        clipboardStore = ClipboardStore(preferences.loadClipboardItems())
        preferences.registerListener(prefListener)

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching { clipboardManager?.addPrimaryClipChangedListener(clipListener) }
        captureSystemClipboard()
    }

    override fun onDestroy() {
        preferences.unregisterListener(prefListener)
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipListener) }
        preferences.saveLearnedWords(suggestionEngine.exportLearnedWords())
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
        keyboardView.setClipboardItems(clipboardStore.getAllSorted())
        keyboardView.setRecentEmojis(preferences.loadRecentEmojis())

        overlay.addView(keyboardView)
        rootOverlay = overlay
        floatingView = keyboardView
        return overlay
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        configureTransparentFullWindow()
        multiTapEngine.reset()
        typedInSymbolsMode = false
        captureSystemClipboard()

        val view = floatingView ?: return
        view.applySettings(preferences.load())
        view.setEnterIcon(resolveEnterIcon(info))
        view.setClipboardItems(clipboardStore.getAllSorted())
        view.setRecentEmojis(preferences.loadRecentEmojis())

        val inputClass = (info?.inputType ?: 0) and EditorInfo.TYPE_MASK_CLASS
        val wantsNumbers = inputClass == EditorInfo.TYPE_CLASS_NUMBER ||
            inputClass == EditorInfo.TYPE_CLASS_PHONE
        view.setSymbolsActive(wantsNumbers)
        refreshSuggestions()
        requestInsetsRefresh()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        multiTapEngine.reset()
        floatingView?.dismissPopup()
        preferences.saveLearnedWords(suggestionEngine.exportLearnedWords())
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val decor = window?.window?.decorView ?: return
        val decorHeight = decor.height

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
                if (view.isSymbolsActive()) typedInSymbolsMode = true
                if (view.currentShiftState() == ShiftState.ONCE) {
                    view.setShiftState(ShiftState.OFF)
                }
                refreshSuggestions()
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
                refreshSuggestions()
            }

            KeyAction.SPACE -> {
                multiTapEngine.reset()
                learnCurrentWordIfAny()
                ic.commitText(" ", 1)
                if (view.currentSettings().autoReturnFromSymbols && view.isSymbolsActive() && typedInSymbolsMode) {
                    typedInSymbolsMode = false
                    view.setSymbolsActive(false)
                }
                refreshSuggestions()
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
                refreshSuggestions()
            }

            KeyAction.ENTER -> {
                multiTapEngine.reset()
                learnCurrentWordIfAny()
                handleEnterKey()
                refreshSuggestions()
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
                typedInSymbolsMode = false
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
                refreshSuggestions()
            }
        }
    }

    override fun onVariantSelected(text: String) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        ic.commitText(text, 1)
        if (floatingView?.isSymbolsActive() == true) typedInSymbolsMode = true
        if (floatingView?.currentShiftState() == ShiftState.ONCE) {
            floatingView?.setShiftState(ShiftState.OFF)
        }
        refreshSuggestions()
    }

    override fun onLanguageToggled(newLanguage: KeyboardLanguage) {
        multiTapEngine.reset()
        typedInSymbolsMode = false
        preferences.saveLanguage(newLanguage)
        refreshSuggestions()
    }

    override fun onLayoutModeToggled(newMode: LayoutMode) {
        multiTapEngine.reset()
        typedInSymbolsMode = false
        preferences.saveLayoutMode(newMode)
        requestInsetsRefresh()
    }

    override fun onSuggestionClicked(word: String) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        val before = ic.getTextBeforeCursor(40, 0)
        val currentWord = suggestionEngine.extractCurrentWord(before)
        if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
        }
        ic.commitText("$word ", 1)
        suggestionEngine.learnWord(word)
        refreshSuggestions()
    }

    override fun onMoveCursor(delta: Int) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(abs(delta).coerceAtMost(8)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    override fun onDeleteWord() {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        val selected = ic.getSelectedText(0)
        if (!TextUtils.isEmpty(selected)) {
            ic.commitText("", 1)
            refreshSuggestions()
            return
        }
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var idx = before.length - 1
        // Skip trailing whitespace first
        while (idx >= 0 && before[idx].isWhitespace()) idx--
        // Delete until next whitespace boundary
        while (idx >= 0 && !before[idx].isWhitespace()) idx--
        val deleteLen = before.length - 1 - idx
        if (deleteLen > 0) {
            ic.deleteSurroundingText(deleteLen, 0)
        }
        refreshSuggestions()
    }

    override fun onEmojiSelected(emoji: String) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        ic.commitText(emoji, 1)
        preferences.recordRecentEmoji(emoji)
        floatingView?.setRecentEmojis(preferences.loadRecentEmojis())
    }

    override fun onPasteClip(text: String) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        ic.commitText(text, 1)
        refreshSuggestions()
    }

    override fun onTogglePinClip(id: String) {
        if (clipboardStore.togglePin(id)) {
            val updated = clipboardStore.getAllSorted()
            preferences.saveClipboardItems(updated)
            floatingView?.setClipboardItems(updated)
        }
    }

    override fun onDeleteClip(id: String) {
        if (clipboardStore.remove(id)) {
            val updated = clipboardStore.getAllSorted()
            preferences.saveClipboardItems(updated)
            floatingView?.setClipboardItems(updated)
        }
    }

    override fun onClearUnpinnedClips() {
        clipboardStore.clearUnpinned()
        val updated = clipboardStore.getAllSorted()
        preferences.saveClipboardItems(updated)
        floatingView?.setClipboardItems(updated)
    }

    override fun onPositionSaved(x: Float, y: Float) {
        preferences.savePosition(x, y)
    }

    override fun onSizeSaved(widthDp: Int, keyHeightDp: Int) {
        preferences.saveWidthDp(widthDp)
        preferences.saveKeyHeightDp(keyHeightDp)
    }

    override fun onRequestHide() {
        multiTapEngine.reset()
        requestHideSelf(0)
    }

    override fun onTouchableBoundsChanged() {
        requestInsetsRefresh()
    }

    private fun refreshSuggestions() {
        val view = floatingView ?: return
        val settings = view.currentSettings()
        if (!settings.suggestionsEnabled) {
            view.setSuggestions(emptyList())
            return
        }
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)
        val prefix = suggestionEngine.extractCurrentWord(before)
        val list = suggestionEngine.suggest(prefix, view.currentLanguage(), limit = 3)
        view.setSuggestions(list)
    }

    private fun learnCurrentWordIfAny() {
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)
        val word = suggestionEngine.extractCurrentWord(before)
        if (word.length >= 2) {
            suggestionEngine.learnWord(word)
        }
    }

    private fun captureSystemClipboard() {
        runCatching {
            val clip = clipboardManager?.primaryClip ?: return
            if (clip.itemCount > 0) {
                val text = clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
                if (clipboardStore.addClip(text, System.currentTimeMillis())) {
                    val updated = clipboardStore.getAllSorted()
                    preferences.saveClipboardItems(updated)
                    floatingView?.setClipboardItems(updated)
                }
            }
        }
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
