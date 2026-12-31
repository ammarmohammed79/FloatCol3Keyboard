package com.floatcol3.keyboard.ime

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Region
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.TextUtils
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.floatcol3.keyboard.data.KeyboardPreferences
import com.floatcol3.keyboard.engine.ClipboardStore
import com.floatcol3.keyboard.engine.HangulComposer
import com.floatcol3.keyboard.engine.MultiTapEngine
import com.floatcol3.keyboard.engine.SmartTypingHelper
import com.floatcol3.keyboard.engine.TextShortcutEngine
import com.floatcol3.keyboard.engine.TypingSpeedTracker
import com.floatcol3.keyboard.engine.WordSuggestionEngine
import com.floatcol3.keyboard.model.EnterIconType
import com.floatcol3.keyboard.model.KeyAction
import com.floatcol3.keyboard.model.KeySpec
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.LayoutMode
import com.floatcol3.keyboard.model.ShiftState
import com.floatcol3.keyboard.ui.FloatingKeyboardView
import com.floatcol3.keyboard.ui.MainActivity
import java.lang.ref.WeakReference
import kotlin.math.abs

/**
 * Android InputMethodService implementing 3Cols Floating Keyboard:
 * - Live in-keyboard opacity adjustment, customizable toolbar, custom photo background
 * - Voice typing via Android SpeechRecognizer, Auto-Caps, Double-Space Period
 * - Long-press Globe quick system IME picker, Symbols Page 2 (#+=), local typing stats
 * - Two-way Quick Settings Tile integration (switch to/from previous keyboard)
 */
class FloatCol3InputMethodService : InputMethodService(), FloatingKeyboardView.Listener {

    private lateinit var preferences: KeyboardPreferences
    private lateinit var suggestionEngine: WordSuggestionEngine
    private lateinit var clipboardStore: ClipboardStore
    private var clipboardManager: ClipboardManager? = null

    private val multiTapEngine = MultiTapEngine(timeoutMs = 750L)
    private val speedTracker = TypingSpeedTracker()

    private var speechRecognizer: SpeechRecognizer? = null
    private var isVoiceListening: Boolean = false

    private var typedInSymbolsMode: Boolean = false
    private var isPasswordInput: Boolean = false
    private var isIncognitoMode: Boolean = false
    private var lastSpaceMs: Long = 0L

    private var rootOverlay: FrameLayout? = null
    private var floatingView: FloatingKeyboardView? = null

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        val updated = preferences.load()
        floatingView?.applySettings(updated)
        refreshSuggestions()
    }

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (!isIncognitoMode && !isPasswordInput) {
            captureSystemClipboard()
        }
    }

    override fun onCreate() {
        super.onCreate()
        activeInstance = WeakReference(this)
        preferences = KeyboardPreferences(this)
        suggestionEngine = WordSuggestionEngine(preferences.loadLearnedWords())
        clipboardStore = ClipboardStore(preferences.loadClipboardItems())
        preferences.registerListener(prefListener)

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching { clipboardManager?.addPrimaryClipChangedListener(clipListener) }
        captureSystemClipboard()
        KeyboardSwitchTileService.requestTileUpdate(this)
    }

    override fun onDestroy() {
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        stopVoiceListening()
        preferences.unregisterListener(prefListener)
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipListener) }
        preferences.saveLearnedWords(suggestionEngine.exportLearnedWords())
        KeyboardSwitchTileService.requestTileUpdate(this)
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val displayHeight = resources.displayMetrics.heightPixels
        rootOverlay?.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, displayHeight)
        floatingView?.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, displayHeight)
        floatingView?.applySettings(preferences.load(), forceReposition = true)
        requestInsetsRefresh()
    }

    override fun onCreateInputView(): View {
        configureTransparentFullWindow()

        val displayHeight = resources.displayMetrics.heightPixels
        val overlay = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, displayHeight)
            setBackgroundColor(Color.TRANSPARENT)
        }

        val keyboardView = FloatingKeyboardView(this, this).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, displayHeight)
        }
        keyboardView.applySettings(preferences.load(), forceReposition = true)
        keyboardView.setClipboardItems(clipboardStore.getAllSorted())
        keyboardView.setRecentEmojis(preferences.loadRecentEmojis())
        keyboardView.setIncognitoActive(isIncognitoMode)

        overlay.addView(keyboardView)
        rootOverlay = overlay
        floatingView = keyboardView
        return overlay
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        activeInstance = WeakReference(this)
        KeyboardSwitchTileService.requestTileUpdate(this)
        configureTransparentFullWindow()
        multiTapEngine.reset()
        typedInSymbolsMode = false
        lastSpaceMs = 0L
        isPasswordInput = detectPasswordField(info)

        if (!isIncognitoMode && !isPasswordInput) captureSystemClipboard()

        val view = floatingView ?: return
        view.resetFloatingSuggestionOverlays()
        view.applySettings(preferences.load())
        view.setEnterIcon(resolveEnterIcon(info))
        view.setClipboardItems(clipboardStore.getAllSorted())
        view.setRecentEmojis(preferences.loadRecentEmojis())
        view.setIncognitoActive(isIncognitoMode || isPasswordInput)

        val inputClass = (info?.inputType ?: 0) and EditorInfo.TYPE_MASK_CLASS
        val wantsNumbers = inputClass == EditorInfo.TYPE_CLASS_NUMBER ||
            inputClass == EditorInfo.TYPE_CLASS_PHONE
        view.setSymbolsActive(wantsNumbers)
        applyAutoCapsIfNeeded()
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
        applyAutoCapsIfNeeded()
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopVoiceListening()
        multiTapEngine.reset()
        floatingView?.dismissPopup()
        if (!isIncognitoMode) {
            preferences.saveLearnedWords(suggestionEngine.exportLearnedWords())
        }
        KeyboardSwitchTileService.requestTileUpdate(this)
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
                lastSpaceMs = 0L
                commitTextWithHangulIfNeeded(ic, view, key.output)
                recordStatKey()
                if (view.isSymbolsActive()) typedInSymbolsMode = true
                if (view.currentShiftState() == ShiftState.ONCE) {
                    view.setShiftState(ShiftState.OFF)
                }
                refreshSuggestions()
            }

            KeyAction.MULTI_TAP -> {
                lastSpaceMs = 0L
                val result = multiTapEngine.onTap(key.id, key.cycleChars, SystemClock.uptimeMillis()) ?: return
                val isKoreanJamo = view.currentLanguage() == KeyboardLanguage.KOREAN &&
                    !view.isSymbolsActive() &&
                    result.textToCommit.length == 1 &&
                    HangulComposer.isHangulJamo(result.textToCommit[0])
                if (isKoreanJamo) {
                    val jamo = result.textToCommit[0]
                    if (result.replacePreviousChar) {
                        val prev = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
                        val decomposedChar = HangulComposer.backspace(prev)?.textToCommit?.firstOrNull()
                        ic.deleteSurroundingText(1, 0)
                        if (decomposedChar != null) {
                            val composed = HangulComposer.compose(decomposedChar, jamo)
                            if (composed.deleteBeforeCount > 0) {
                                ic.commitText(composed.textToCommit, 1)
                            } else {
                                ic.commitText("$decomposedChar${composed.textToCommit}", 1)
                            }
                        } else {
                            ic.commitText(jamo.toString(), 1)
                        }
                    } else {
                        commitTextWithHangulIfNeeded(ic, view, result.textToCommit)
                    }
                } else {
                    if (result.replacePreviousChar) ic.deleteSurroundingText(1, 0)
                    ic.commitText(result.textToCommit, 1)
                }
                if (!result.replacePreviousChar) recordStatKey()
                if (view.currentShiftState() == ShiftState.ONCE && !result.replacePreviousChar) {
                    view.setShiftState(ShiftState.OFF)
                }
                refreshSuggestions()
            }

            KeyAction.SPACE -> {
                multiTapEngine.reset()
                val nowMs = SystemClock.uptimeMillis()
                val settings = view.currentSettings()
                val before = ic.getTextBeforeCursor(40, 0)

                // Double-Space Period check
                if (settings.doubleSpacePeriod &&
                    SmartTypingHelper.shouldConvertDoubleSpaceToPeriod(before, lastSpaceMs, nowMs)
                ) {
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(". ", 1)
                    lastSpaceMs = 0L
                    applyAutoCapsIfNeeded()
                    refreshSuggestions()
                    return
                }

                val expanded = if (!isPasswordInput && settings.autoExpandShortcuts) {
                    tryExpandShortcutBeforeCursor(settings.textShortcuts)
                } else {
                    false
                }
                if (!expanded) {
                    learnCurrentWordIfAllowed()
                }
                ic.commitText(" ", 1)
                lastSpaceMs = nowMs

                if (settings.autoReturnFromSymbols && view.isSymbolsActive() && typedInSymbolsMode) {
                    typedInSymbolsMode = false
                    view.setSymbolsActive(false)
                }
                applyAutoCapsIfNeeded()
                refreshSuggestions()
            }

            KeyAction.BACKSPACE -> {
                multiTapEngine.reset()
                lastSpaceMs = 0L
                val selected = ic.getSelectedText(0)
                if (!TextUtils.isEmpty(selected)) {
                    ic.commitText("", 1)
                } else if (view.currentLanguage() == KeyboardLanguage.KOREAN && !view.isSymbolsActive()) {
                    val lastChar = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
                    val decomposed = HangulComposer.backspace(lastChar)
                    if (decomposed != null) {
                        if (decomposed.deleteBeforeCount > 0) {
                            ic.deleteSurroundingText(decomposed.deleteBeforeCount, 0)
                        }
                        ic.commitText(decomposed.textToCommit, 1)
                    } else {
                        val before = ic.getTextBeforeCursor(2, 0)
                        val deleteCount = if (before != null && before.length == 2 &&
                            Character.isSurrogatePair(before[0], before[1])
                        ) 2 else 1
                        ic.deleteSurroundingText(deleteCount, 0)
                    }
                } else {
                    val before = ic.getTextBeforeCursor(2, 0)
                    val deleteCount = if (before != null && before.length == 2 &&
                        Character.isSurrogatePair(before[0], before[1])
                    ) 2 else 1
                    ic.deleteSurroundingText(deleteCount, 0)
                }
                applyAutoCapsIfNeeded()
                refreshSuggestions()
            }

            KeyAction.ENTER -> {
                multiTapEngine.reset()
                lastSpaceMs = 0L
                learnCurrentWordIfAllowed()
                handleEnterKey()
                applyAutoCapsIfNeeded()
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

            KeyAction.TOGGLE_SYMBOLS_PAGE -> {
                multiTapEngine.reset()
                view.toggleSymbolsPage()
                requestInsetsRefresh()
            }

            KeyAction.TOGGLE_LANGUAGE -> {
                multiTapEngine.reset()
                val next = view.currentSettings().nextEnabledLanguage()
                preferences.saveLanguage(next)
                view.applySettings(preferences.load())
                applyAutoCapsIfNeeded()
                refreshSuggestions()
            }
        }
    }

    private fun commitTextWithHangulIfNeeded(
        ic: android.view.inputmethod.InputConnection,
        view: FloatingKeyboardView,
        text: String
    ) {
        if (view.currentLanguage() == KeyboardLanguage.KOREAN &&
            !view.isSymbolsActive() &&
            text.length == 1 &&
            HangulComposer.isHangulJamo(text[0])
        ) {
            val prev = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
            val composed = HangulComposer.compose(prev, text[0])
            if (composed.deleteBeforeCount > 0) {
                ic.deleteSurroundingText(composed.deleteBeforeCount, 0)
            }
            ic.commitText(composed.textToCommit, 1)
        } else {
            ic.commitText(text, 1)
        }
    }

    override fun onVariantSelected(text: String) {
        val ic = currentInputConnection ?: return
        val view = floatingView ?: return
        multiTapEngine.reset()
        lastSpaceMs = 0L
        commitTextWithHangulIfNeeded(ic, view, text)
        recordStatKey()
        if (view.isSymbolsActive()) typedInSymbolsMode = true
        if (view.currentShiftState() == ShiftState.ONCE) {
            view.setShiftState(ShiftState.OFF)
        }
        refreshSuggestions()
    }

    override fun onLanguageToggled(newLanguage: KeyboardLanguage) {
        multiTapEngine.reset()
        typedInSymbolsMode = false
        preferences.saveLanguage(newLanguage)
        applyAutoCapsIfNeeded()
        refreshSuggestions()
    }

    override fun onRequestImePicker() {
        multiTapEngine.reset()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    override fun onLayoutModeToggled(newMode: LayoutMode) {
        multiTapEngine.reset()
        typedInSymbolsMode = false
        preferences.saveLayoutMode(newMode)
        requestInsetsRefresh()
    }

    override fun onOpacityChanged(opacityPercent: Int) {
        preferences.saveOpacityPercent(opacityPercent)
    }

    override fun onEasternNumeralsToggled(enabled: Boolean) {
        preferences.saveUseEasternArabicNumerals(enabled)
    }

    override fun onVoiceToggleRequested() {
        if (isVoiceListening) {
            stopVoiceListening()
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            // Open MainActivity to request RECORD_AUDIO permission cleanly
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(MainActivity.EXTRA_REQUEST_MIC, true)
            }
            startActivity(intent)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            onRequestImePicker()
            return
        }
        startVoiceListening()
    }

    private fun startVoiceListening() {
        stopVoiceListening()
        val langTag = (floatingView?.currentLanguage() ?: KeyboardLanguage.ARABIC).speechLocale
        runCatching {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isVoiceListening = true
                    floatingView?.setVoiceListening(true)
                }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    isVoiceListening = false
                    floatingView?.setVoiceListening(false)
                }
                override fun onError(error: Int) {
                    stopVoiceListening()
                }
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                    if (text.isNotEmpty()) {
                        currentInputConnection?.commitText("$text ", 1)
                        if (!isIncognitoMode && !isPasswordInput) {
                            val words = text.split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
                            preferences.incrementStats(wordsDelta = words)
                        }
                        refreshSuggestions()
                    }
                    stopVoiceListening()
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            speechRecognizer = recognizer
            isVoiceListening = true
            floatingView?.setVoiceListening(true)
            recognizer.startListening(intent)
        }.onFailure {
            stopVoiceListening()
        }
    }

    private fun stopVoiceListening() {
        isVoiceListening = false
        floatingView?.setVoiceListening(false)
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    override fun onIncognitoToggled() {
        isIncognitoMode = !isIncognitoMode
        floatingView?.setIncognitoActive(isIncognitoMode || isPasswordInput)
        refreshSuggestions()
    }

    override fun onSuggestionClicked(word: String) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        lastSpaceMs = 0L
        val before = ic.getTextBeforeCursor(40, 0)
        val token = TextShortcutEngine.extractToken(before)
        val currentWord = suggestionEngine.extractCurrentWord(before)
        val deleteLen = if (token.length > currentWord.length) token.length else currentWord.length
        if (deleteLen > 0) ic.deleteSurroundingText(deleteLen, 0)
        ic.commitText("$word ", 1)
        if (!isIncognitoMode && !isPasswordInput) {
            if (!word.contains(" ")) suggestionEngine.learnWord(word)
            val wpm = speedTracker.recordWord(SystemClock.uptimeMillis())
            preferences.incrementStats(wordsDelta = 1L, currentWpm = wpm)
        }
        applyAutoCapsIfNeeded()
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
        lastSpaceMs = 0L
        val selected = ic.getSelectedText(0)
        if (!TextUtils.isEmpty(selected)) {
            ic.commitText("", 1)
            refreshSuggestions()
            return
        }
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var idx = before.length - 1
        while (idx >= 0 && before[idx].isWhitespace()) idx--
        while (idx >= 0 && !before[idx].isWhitespace()) idx--
        val deleteLen = before.length - 1 - idx
        if (deleteLen > 0) ic.deleteSurroundingText(deleteLen, 0)
        refreshSuggestions()
    }

    override fun onEditPadAction(action: FloatingKeyboardView.EditPadAction, selectMode: Boolean) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        when (action) {
            FloatingKeyboardView.EditPadAction.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            FloatingKeyboardView.EditPadAction.COPY -> ic.performContextMenuAction(android.R.id.copy)
            FloatingKeyboardView.EditPadAction.CUT -> ic.performContextMenuAction(android.R.id.cut)
            FloatingKeyboardView.EditPadAction.PASTE -> ic.performContextMenuAction(android.R.id.paste)
            FloatingKeyboardView.EditPadAction.UNDO -> ic.performContextMenuAction(android.R.id.undo)
            FloatingKeyboardView.EditPadAction.LEFT -> sendDirectionalKey(KeyEvent.KEYCODE_DPAD_LEFT, selectMode)
            FloatingKeyboardView.EditPadAction.RIGHT -> sendDirectionalKey(KeyEvent.KEYCODE_DPAD_RIGHT, selectMode)
            FloatingKeyboardView.EditPadAction.UP -> sendDirectionalKey(KeyEvent.KEYCODE_DPAD_UP, selectMode)
            FloatingKeyboardView.EditPadAction.DOWN -> sendDirectionalKey(KeyEvent.KEYCODE_DPAD_DOWN, selectMode)
            FloatingKeyboardView.EditPadAction.HOME -> sendDirectionalKey(KeyEvent.KEYCODE_MOVE_HOME, selectMode)
            FloatingKeyboardView.EditPadAction.END -> sendDirectionalKey(KeyEvent.KEYCODE_MOVE_END, selectMode)
        }
        refreshSuggestions()
    }

    override fun onInsertCalculated(result: String) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        ic.commitText(result, 1)
        refreshSuggestions()
    }

    override fun onEmojiSelected(emoji: String) {
        val ic = currentInputConnection ?: return
        multiTapEngine.reset()
        ic.commitText(emoji, 1)
        if (!isIncognitoMode) {
            preferences.recordRecentEmoji(emoji)
            floatingView?.setRecentEmojis(preferences.loadRecentEmojis())
        }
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

    override fun onPositionSaved(x: Float, y: Float, isLandscape: Boolean) {
        preferences.savePosition(x, y, isLandscape)
    }

    override fun onSugBarPositionSaved(x: Float, y: Float) {
        preferences.saveSugBarPosition(x, y)
    }

    override fun onSugPanelPositionSaved(x: Float, y: Float) {
        preferences.saveSugPanelPosition(x, y)
    }

    override fun onSizeSaved(widthDp: Int, keyHeightDp: Int) {
        preferences.saveWidthDp(widthDp)
        preferences.saveKeyHeightDp(keyHeightDp)
    }

    override fun onRequestHide() {
        stopVoiceListening()
        multiTapEngine.reset()
        requestHideSelf(0)
    }

    override fun onTouchableBoundsChanged() {
        requestInsetsRefresh()
    }

    private fun applyAutoCapsIfNeeded() {
        val view = floatingView ?: return
        val settings = view.currentSettings()
        if (!settings.autoCaps || isPasswordInput || view.isSymbolsActive()) return
        if (view.currentShiftState() == ShiftState.CAPS_LOCK) return

        val before = currentInputConnection?.getTextBeforeCursor(20, 0)
        val shouldCap = SmartTypingHelper.shouldAutoCapitalize(before, view.currentLanguage())
        view.setShiftState(if (shouldCap) ShiftState.ONCE else ShiftState.OFF)
    }

    private fun sendDirectionalKey(keyCode: Int, withShift: Boolean) {
        val ic = currentInputConnection ?: return
        val now = SystemClock.uptimeMillis()
        val meta = if (withShift) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
    }

    private fun tryExpandShortcutBeforeCursor(shortcuts: Map<String, String>): Boolean {
        val ic = currentInputConnection ?: return false
        val before = ic.getTextBeforeCursor(40, 0)
        val match = TextShortcutEngine.findExactMatch(before, shortcuts) ?: return false
        ic.deleteSurroundingText(match.trigger.length, 0)
        ic.commitText(match.expansion, 1)
        if (!isIncognitoMode && !isPasswordInput) {
            preferences.incrementStats(wordsDelta = 1L, shortcutsDelta = 1L)
        }
        return true
    }

    private fun recordStatKey() {
        if (!isIncognitoMode && !isPasswordInput) {
            preferences.incrementStats(keysDelta = 1L)
        }
    }

    private fun refreshSuggestions() {
        val view = floatingView ?: return
        val settings = view.currentSettings()
        if (!settings.anySuggestionsEnabled() || isPasswordInput) {
            view.setSuggestions(emptyList())
            return
        }
        val maxCount = settings.maxSuggestionCount().coerceAtLeast(3)
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)
        val shortcutMatches = TextShortcutEngine.findPrefixSuggestions(before, settings.textShortcuts, limit = 2)
        val prefix = suggestionEngine.extractCurrentWord(before)
        val wordSuggestions = if (isIncognitoMode) {
            WordSuggestionEngine().suggest(prefix, view.currentLanguage(), limit = maxCount)
        } else {
            suggestionEngine.suggest(prefix, view.currentLanguage(), limit = maxCount)
        }
        view.setSuggestions((shortcutMatches + wordSuggestions).distinct().take(maxCount))
    }

    private fun learnCurrentWordIfAllowed() {
        if (isIncognitoMode || isPasswordInput) return
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)
        val word = suggestionEngine.extractCurrentWord(before)
        if (word.length >= 2) {
            suggestionEngine.learnWord(word)
            val wpm = speedTracker.recordWord(SystemClock.uptimeMillis())
            preferences.incrementStats(wordsDelta = 1L, currentWpm = wpm)
        }
    }

    private fun detectPasswordField(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: return false
        val inputClass = inputType and EditorInfo.TYPE_MASK_CLASS
        val variation = inputType and EditorInfo.TYPE_MASK_VARIATION
        return when (inputClass) {
            EditorInfo.TYPE_CLASS_TEXT ->
                variation == EditorInfo.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == EditorInfo.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                    variation == EditorInfo.TYPE_TEXT_VARIATION_WEB_PASSWORD
            EditorInfo.TYPE_CLASS_NUMBER ->
                variation == EditorInfo.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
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
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
    }

    private fun requestInsetsRefresh() {
        rootOverlay?.requestLayout()
    }

    fun switchBackToPreviousKeyboard(): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                switchToPreviousInputMethod()
            } else {
                val token = window?.window?.attributes?.token ?: return false
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
                @Suppress("DEPRECATION")
                imm.switchToLastInputMethod(token)
            }
        }.getOrDefault(false)
    }

    companion object {
        @Volatile
        private var activeInstance: WeakReference<FloatCol3InputMethodService>? = null

        fun switchActiveServiceToPrevious(): Boolean {
            val svc = activeInstance?.get() ?: return false
            return svc.switchBackToPreviousKeyboard()
        }
    }
}
