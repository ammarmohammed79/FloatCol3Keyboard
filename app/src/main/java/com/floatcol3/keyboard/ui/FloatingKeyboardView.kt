package com.floatcol3.keyboard.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.floatcol3.keyboard.R
import com.floatcol3.keyboard.engine.ClipboardStore
import com.floatcol3.keyboard.engine.FloatingPositioner
import com.floatcol3.keyboard.engine.MiniCalculatorEngine
import com.floatcol3.keyboard.model.EmojiCatalog
import com.floatcol3.keyboard.model.EnterIconType
import com.floatcol3.keyboard.model.KeyAction
import com.floatcol3.keyboard.model.KeyFontStyle
import com.floatcol3.keyboard.model.KeyShape
import com.floatcol3.keyboard.model.KeySpec
import com.floatcol3.keyboard.model.KeyStyle
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.KeyboardLayouts
import com.floatcol3.keyboard.model.KeyboardSettings
import com.floatcol3.keyboard.model.KeyboardThemePalette
import com.floatcol3.keyboard.model.LayoutMode
import com.floatcol3.keyboard.model.ShiftState
import java.io.File
import kotlin.math.abs

/**
 * Draggable, resizable, floating vertical 3-column keyboard view (v1.9.0).
 * Supports live in-keyboard opacity slider, independent Floating Suggestions Bar & Panel,
 * custom photo background with dim overlay, customizable toolbar, voice typing indicator,
 * symbols page 2 (#+=), key font styles, long-press Globe IME picker, Flick-Up secondary keys,
 * Editing Pad, Mini Calculator, Smart Clipboard, optional Emoji & Suggestions, and Incognito mode.
 */
class FloatingKeyboardView(
    context: Context,
    private val listener: Listener
) : FrameLayout(context) {

    enum class EditPadAction {
        SELECT_ALL, COPY, CUT, PASTE, UNDO,
        LEFT, RIGHT, UP, DOWN, HOME, END
    }

    interface Listener {
        fun onKeyPressed(key: KeySpec)
        fun onVariantSelected(text: String)
        fun onLanguageToggled(newLanguage: KeyboardLanguage)
        fun onRequestImePicker()
        fun onLayoutModeToggled(newMode: LayoutMode)
        fun onOpacityChanged(opacityPercent: Int)
        fun onEasternNumeralsToggled(enabled: Boolean)
        fun onVoiceToggleRequested()
        fun onIncognitoToggled()
        fun onSuggestionClicked(word: String)
        fun onMoveCursor(delta: Int)
        fun onDeleteWord()
        fun onEditPadAction(action: EditPadAction, selectMode: Boolean)
        fun onInsertCalculated(result: String)
        fun onEmojiSelected(emoji: String)
        fun onPasteClip(text: String)
        fun onTogglePinClip(id: String)
        fun onDeleteClip(id: String)
        fun onClearUnpinnedClips()
        fun onPositionSaved(x: Float, y: Float, isLandscape: Boolean)
        fun onSugBarPositionSaved(x: Float, y: Float)
        fun onSugPanelPositionSaved(x: Float, y: Float)
        fun onSizeSaved(widthDp: Int, keyHeightDp: Int)
        fun onRequestHide()
        fun onTouchableBoundsChanged()
    }

    private enum class ActiveDrawer { KEYS, EMOJI, CLIPBOARD, EDITING, CALC }

    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var settings: KeyboardSettings = KeyboardSettings()
    private var symbolsActive: Boolean = false
    private var symbolsPage: Int = 0
    private var shiftState: ShiftState = ShiftState.OFF
    private var enterIconType: EnterIconType = EnterIconType.RETURN
    private var isCollapsed: Boolean = false
    private var hasPositionedOnce: Boolean = false
    private var activeDrawer: ActiveDrawer = ActiveDrawer.KEYS
    private var selectedEmojiCategory: Int = 0
    private var isIncognitoVisual: Boolean = false
    private var isVoiceListening: Boolean = false
    private var opacityStripVisible: Boolean = false
    private var editSelectMode: Boolean = false
    private var calcExpression: String = ""

    private var suggestions: List<String> = emptyList()
    private var recentEmojis: List<String> = emptyList()
    private var clipItems: List<ClipboardStore.ClipItem> = emptyList()
    private var sugPanelDismissed: Boolean = false

    private var cachedBgPath: String = ""
    private var cachedBgModTime: Long = -1L
    private var cachedBgBitmap: Bitmap? = null

    private val floatingPanel: FrameLayout
    private val bgImageView: ImageView
    private val bgDimView: View
    private val panelContent: LinearLayout
    private val panelBorderOverlay: View

    private val floatingSuggestionsBar: LinearLayout
    private val floatingSuggestionsBarDragHandle: TextView
    private val floatingSuggestionsBarRow: LinearLayout

    private val floatingSuggestionsPanel: LinearLayout
    private val floatingSuggestionsPanelHeader: LinearLayout
    private val floatingSuggestionsPanelTitle: TextView
    private val floatingSuggestionsPanelClose: TextView
    private val floatingSuggestionsPanelBody: LinearLayout

    private val headerBar: LinearLayout
    private val utilityBar: LinearLayout
    private val opacityStrip: LinearLayout
    private val suggestionsBar: LinearLayout
    private val modeBar: LinearLayout
    private val keysContainer: LinearLayout
    private val emojiPanel: LinearLayout
    private val clipboardPanel: LinearLayout
    private val editPadPanel: LinearLayout
    private val calcPanel: LinearLayout
    private val footerResizeRow: FrameLayout
    private val collapsedPill: TextView
    private val popupOverlay: LinearLayout
    private val flashBadge: TextView

    private lateinit var collapseBtn: TextView
    private lateinit var closeBtn: TextView
    private lateinit var gripIndicator: View
    private lateinit var resizeIcon: ImageView

    private lateinit var clipboardBtn: ImageView
    private lateinit var editPadBtn: ImageView
    private lateinit var calcBtn: ImageView
    private lateinit var emojiBtn: ImageView
    private lateinit var opacityBtn: ImageView
    private lateinit var voiceBtn: ImageView
    private lateinit var incognitoBtn: ImageView

    private lateinit var opacitySeekBar: SeekBar
    private lateinit var opacityValueLabel: TextView
    private val opacityPresetViews = mutableListOf<Pair<Int, TextView>>()
    private var updatingOpacitySeekInternally = false

    private lateinit var langChipContainer: FrameLayout
    private lateinit var langGlobeIcon: ImageView
    private lateinit var langBadgeText: TextView
    private lateinit var modeChip: TextView
    private lateinit var symChip: TextView

    private var backspaceRepeatRunnable: Runnable? = null
    private var backspaceRepeatFired = false
    private var flashHideRunnable: Runnable? = null

    init {
        layoutDirection = LAYOUT_DIRECTION_LTR
        setBackgroundColor(Color.TRANSPARENT)
        clipChildren = false
        clipToPadding = false

        floatingPanel = FrameLayout(context).apply {
            layoutDirection = LAYOUT_DIRECTION_LTR
            elevation = dp(12).toFloat()
            isClickable = true
            isFocusable = false
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, dp(24).toFloat())
                }
            }
        }

        bgImageView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
            isClickable = false
            isFocusable = false
        }

        bgDimView = View(context).apply {
            visibility = View.GONE
            isClickable = false
            isFocusable = false
        }

        panelContent = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            setPadding(dp(8), dp(8), dp(8), dp(6))
        }

        panelBorderOverlay = View(context).apply {
            visibility = View.GONE
            isClickable = false
            isFocusable = false
        }

        headerBar = buildHeaderBar()
        utilityBar = buildUtilityBar()
        opacityStrip = buildOpacityStrip()
        suggestionsBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            visibility = View.GONE
        }
        modeBar = buildModeBar()
        keysContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
        }
        emojiPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            visibility = View.GONE
        }
        clipboardPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            visibility = View.GONE
        }
        editPadPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            visibility = View.GONE
        }
        calcPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            visibility = View.GONE
        }
        footerResizeRow = buildResizeFooter()

        panelContent.addView(headerBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        panelContent.addView(utilityBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(26)).apply { topMargin = dp(3) })
        panelContent.addView(opacityStrip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })
        panelContent.addView(suggestionsBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(28)).apply { topMargin = dp(3) })
        panelContent.addView(modeBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4); bottomMargin = dp(5) })
        panelContent.addView(keysContainer, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        panelContent.addView(emojiPanel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        panelContent.addView(clipboardPanel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        panelContent.addView(editPadPanel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        panelContent.addView(calcPanel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        panelContent.addView(footerResizeRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(16)).apply { topMargin = dp(2) })

        floatingPanel.addView(bgImageView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        floatingPanel.addView(bgDimView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        floatingPanel.addView(panelContent, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        floatingPanel.addView(panelBorderOverlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        addView(floatingPanel, LayoutParams(dp(settings.widthDp), LayoutParams.WRAP_CONTENT))

        // Independent Floating Word Suggestions Bar (draggable horizontal pill)
        floatingSuggestionsBarDragHandle = TextView(context).apply {
            text = "⋮⋮"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
            setPadding(dp(7), dp(4), dp(5), dp(4))
        }
        floatingSuggestionsBarRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
        }
        val barScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutDirection = LAYOUT_DIRECTION_LTR
            addView(floatingSuggestionsBarRow, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT))
        }
        floatingSuggestionsBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            elevation = dp(12).toFloat()
            setPadding(dp(4), dp(4), dp(6), dp(4))
            visibility = View.GONE
            isClickable = true
            addView(floatingSuggestionsBarDragHandle, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT))
            addView(barScroll, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)))
        }
        setupFloatingOverlayDrag(
            handle = floatingSuggestionsBarDragHandle,
            target = floatingSuggestionsBar,
            onPositionSaved = { x, y ->
                settings = settings.copy(sugBarPosX = x, sugBarPosY = y)
                listener.onSugBarPositionSaved(x, y)
            },
            onDoubleTapReset = {
                settings = settings.copy(sugBarPosX = -1f, sugBarPosY = -1f)
                listener.onSugBarPositionSaved(-1f, -1f)
                positionFloatingSuggestionsBar()
                listener.onTouchableBoundsChanged()
            }
        )
        addView(floatingSuggestionsBar, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        // Independent Floating Word Suggestions Panel (draggable multi-row card)
        floatingSuggestionsPanelTitle = TextView(context).apply {
            text = "⋮⋮ Suggestions"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(2))
        }
        floatingSuggestionsPanelClose = TextView(context).apply {
            text = "✕"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(2), dp(4), dp(2))
        }
        floatingSuggestionsPanelHeader = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(1), dp(2), dp(4))
            addView(floatingSuggestionsPanelTitle, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            addView(floatingSuggestionsPanelClose, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        }
        floatingSuggestionsPanelBody = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
        }
        floatingSuggestionsPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            elevation = dp(12).toFloat()
            setPadding(dp(6), dp(5), dp(6), dp(6))
            visibility = View.GONE
            isClickable = true
            addView(floatingSuggestionsPanelHeader, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            addView(floatingSuggestionsPanelBody, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        floatingSuggestionsPanelClose.setOnClickListener {
            performKeyFeedback(it)
            sugPanelDismissed = true
            floatingSuggestionsPanel.visibility = View.GONE
            listener.onTouchableBoundsChanged()
        }
        setupFloatingOverlayDrag(
            handle = floatingSuggestionsPanelTitle,
            target = floatingSuggestionsPanel,
            onPositionSaved = { x, y ->
                settings = settings.copy(sugPanelPosX = x, sugPanelPosY = y)
                listener.onSugPanelPositionSaved(x, y)
            },
            onDoubleTapReset = {
                settings = settings.copy(sugPanelPosX = -1f, sugPanelPosY = -1f)
                listener.onSugPanelPositionSaved(-1f, -1f)
                positionFloatingSuggestionsPanel()
                listener.onTouchableBoundsChanged()
            }
        )
        addView(floatingSuggestionsPanel, LayoutParams(dp(168), LayoutParams.WRAP_CONTENT))

        // Collapsed handle (classic pill OR slim edge peek tab)
        collapsedPill = TextView(context).apply {
            text = "⌨  3×"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            elevation = dp(12).toFloat()
            visibility = View.GONE
        }
        setupCollapsedPillTouch()
        addView(collapsedPill, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        popupOverlay = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            elevation = dp(16).toFloat()
            setPadding(dp(6), dp(6), dp(6), dp(6))
            visibility = View.GONE
            isClickable = true
        }
        addView(popupOverlay, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        flashBadge = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(5), dp(12), dp(5))
            elevation = dp(18).toFloat()
            visibility = View.GONE
        }
        addView(flashBadge, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (!hasPositionedOnce && width > 0 && height > 0 && floatingPanel.width > 0) {
                hasPositionedOnce = true
                applyStoredOrDefaultPosition()
                positionFloatingSuggestionOverlays()
            } else if (width > 0 && height > 0) {
                clampActiveViewIntoBounds()
                positionFloatingSuggestionOverlays()
            }
            listener.onTouchableBoundsChanged()
        }
    }

    private fun isSystemNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun isLandscape(): Boolean =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private val springInterpolator = OvershootInterpolator(1.5f)

    private fun activePalette(): KeyboardThemePalette =
        DynamicPaletteResolver.resolve(context, settings, isSystemNightMode())

    private fun hasCustomPhotoBackground(): Boolean = cachedBgBitmap != null

    private fun resolveKeyTypeface(bold: Boolean): Typeface {
        val style = if (bold) Typeface.BOLD else Typeface.NORMAL
        return when (settings.keyFontStyle) {
            KeyFontStyle.DEFAULT -> Typeface.create(Typeface.DEFAULT, style)
            KeyFontStyle.MONOSPACE -> Typeface.create(Typeface.MONOSPACE, style)
            KeyFontStyle.SERIF -> Typeface.create(Typeface.SERIF, style)
            KeyFontStyle.SANS_CONDENSED -> Typeface.create("sans-serif-condensed", style)
        }
    }

    private fun refreshBackgroundBitmap() {
        val path = settings.backgroundImagePath.trim()
        if (path.isEmpty()) {
            cachedBgPath = ""
            cachedBgModTime = -1L
            cachedBgBitmap = null
            return
        }
        val file = File(path)
        if (!file.exists() || !file.isFile) {
            cachedBgPath = ""
            cachedBgModTime = -1L
            cachedBgBitmap = null
            return
        }
        val mod = file.lastModified()
        if (path == cachedBgPath && mod == cachedBgModTime && cachedBgBitmap != null) {
            return
        }
        cachedBgBitmap = runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        cachedBgPath = path
        cachedBgModTime = mod
    }

    fun applySettings(newSettings: KeyboardSettings, forceReposition: Boolean = false) {
        val prevWidth = settings.widthDp
        val posReset = newSettings.posX < 0f && newSettings.posY < 0f &&
            (settings.posX >= 0f || settings.posY >= 0f)
        settings = newSettings

        if (!newSettings.emojiEnabled && activeDrawer == ActiveDrawer.EMOJI) {
            activeDrawer = ActiveDrawer.KEYS
        }
        if (!newSettings.showClipboardBtn && activeDrawer == ActiveDrawer.CLIPBOARD) {
            activeDrawer = ActiveDrawer.KEYS
        }
        if (!newSettings.showEditPadBtn && activeDrawer == ActiveDrawer.EDITING) {
            activeDrawer = ActiveDrawer.KEYS
        }
        if (!newSettings.showCalcBtn && activeDrawer == ActiveDrawer.CALC) {
            activeDrawer = ActiveDrawer.KEYS
        }
        if (!newSettings.showOpacityBtn && opacityStripVisible) {
            opacityStripVisible = false
        }

        refreshBackgroundBitmap()

        if (prevWidth != newSettings.widthDp) {
            floatingPanel.layoutParams = (floatingPanel.layoutParams as LayoutParams).apply {
                width = dp(newSettings.widthDp)
            }
        }

        val alpha = (newSettings.opacityPercent / 100f).coerceIn(0.4f, 1.0f)
        floatingPanel.alpha = alpha
        floatingSuggestionsBar.alpha = alpha
        floatingSuggestionsPanel.alpha = alpha
        if (forceReposition || newSettings.suggestionsFloatingPanelEnabled && !settings.suggestionsFloatingPanelEnabled) {
            sugPanelDismissed = false
        }
        applyToolbarPlacement(newSettings.bottomToolbar)
        updateCollapsedHandleAppearance()

        rebuildVisuals()

        if ((forceReposition || posReset) && width > 0 && height > 0) {
            post {
                applyStoredOrDefaultPosition()
                positionFloatingSuggestionOverlays()
                listener.onTouchableBoundsChanged()
            }
        }
    }

    private var toolbarAtBottom: Boolean = false

    private fun applyToolbarPlacement(atBottom: Boolean) {
        if (toolbarAtBottom == atBottom) return
        toolbarAtBottom = atBottom
        panelContent.removeView(utilityBar)
        panelContent.removeView(opacityStrip)

        val utilLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(26)).apply {
            topMargin = dp(if (atBottom) 5 else 3)
        }
        val stripLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(4)
        }

        if (atBottom) {
            val footerIdx = panelContent.indexOfChild(footerResizeRow).coerceAtLeast(0)
            panelContent.addView(opacityStrip, footerIdx, stripLp)
            panelContent.addView(utilityBar, footerIdx + 1, utilLp)
        } else {
            val headerIdx = panelContent.indexOfChild(headerBar).coerceAtLeast(0)
            panelContent.addView(utilityBar, headerIdx + 1, utilLp)
            panelContent.addView(opacityStrip, headerIdx + 2, stripLp)
        }
    }

    fun setIncognitoActive(active: Boolean) {
        if (isIncognitoVisual != active) {
            isIncognitoVisual = active
            rebuildVisuals()
        }
    }

    fun setVoiceListening(listening: Boolean) {
        if (isVoiceListening != listening) {
            isVoiceListening = listening
            updateToolbarAppearance()
            if (listening) {
                showCommitFlash(voiceBtn, "🎤")
            }
        }
    }

    fun resetFloatingSuggestionOverlays() {
        sugPanelDismissed = false
    }

    fun setSuggestions(words: List<String>) {
        suggestions = words.take(9)
        rebuildSuggestionsBar()
    }

    fun setClipboardItems(items: List<ClipboardStore.ClipItem>) {
        clipItems = items
        if (activeDrawer == ActiveDrawer.CLIPBOARD) rebuildClipboardPanel()
    }

    fun setRecentEmojis(emojis: List<String>) {
        recentEmojis = emojis
        if (activeDrawer == ActiveDrawer.EMOJI) rebuildEmojiPanel()
    }

    fun setShiftState(state: ShiftState) {
        if (shiftState != state) {
            shiftState = state
            rebuildKeysOnly()
        }
    }

    fun setSymbolsActive(active: Boolean) {
        if (symbolsActive != active) {
            symbolsActive = active
            symbolsPage = 0
            dismissPopup()
            if (active) activeDrawer = ActiveDrawer.KEYS
            rebuildVisuals()
        }
    }

    fun toggleSymbolsPage() {
        symbolsPage = if (symbolsPage == 0) 1 else 0
        dismissPopup()
        rebuildKeysOnly()
        animateViewIn(keysContainer)
    }

    fun setEnterIcon(iconType: EnterIconType) {
        if (enterIconType != iconType) {
            enterIconType = iconType
            rebuildKeysOnly()
        }
    }

    fun isSymbolsActive(): Boolean = symbolsActive
    fun currentShiftState(): ShiftState = shiftState
    fun currentLanguage(): KeyboardLanguage = settings.language
    fun currentLayoutMode(): LayoutMode = settings.layoutMode
    fun currentSettings(): KeyboardSettings = settings

    fun getTouchableRects(): List<Rect> {
        val rects = mutableListOf<Rect>()
        val activeView: View = if (isCollapsed) collapsedPill else floatingPanel
        if (activeView.visibility == View.VISIBLE && activeView.width > 0 && activeView.height > 0) {
            rects.add(viewWindowRect(activeView))
        }
        if (!isCollapsed && floatingSuggestionsBar.visibility == View.VISIBLE &&
            floatingSuggestionsBar.width > 0 && floatingSuggestionsBar.height > 0
        ) {
            rects.add(viewWindowRect(floatingSuggestionsBar))
        }
        if (!isCollapsed && floatingSuggestionsPanel.visibility == View.VISIBLE &&
            floatingSuggestionsPanel.width > 0 && floatingSuggestionsPanel.height > 0
        ) {
            rects.add(viewWindowRect(floatingSuggestionsPanel))
        }
        if (popupOverlay.visibility == View.VISIBLE && popupOverlay.width > 0 && popupOverlay.height > 0) {
            rects.add(viewWindowRect(popupOverlay))
        }
        return rects
    }

    private fun viewWindowRect(view: View): Rect {
        val loc = IntArray(2)
        view.getLocationInWindow(loc)
        return Rect(loc[0], loc[1], loc[0] + view.width, loc[1] + view.height)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildHeaderBar(): LinearLayout {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(2))
        }

        collapseBtn = TextView(context).apply {
            text = "▾"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(2), dp(8), dp(2))
            setOnClickListener {
                performKeyFeedback(this)
                setCollapsed(true)
            }
        }

        val dragZone = FrameLayout(context).apply {
            setPadding(dp(6), dp(8), dp(6), dp(8))
        }
        gripIndicator = View(context)
        dragZone.addView(gripIndicator, LayoutParams(dp(40), dp(4), Gravity.CENTER))

        var lastTapTime = 0L
        var downTimeMs = 0L
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0f
        var startY = 0f
        var dragging = false

        dragZone.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dismissPopup()
                    downTimeMs = System.currentTimeMillis()
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = floatingPanel.x
                    startY = floatingPanel.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) dragging = true
                    if (dragging) {
                        val pt = FloatingPositioner.clamp(
                            x = startX + dx,
                            y = startY + dy,
                            panelWidth = floatingPanel.width,
                            panelHeight = floatingPanel.height,
                            containerWidth = width,
                            containerHeight = height,
                            marginPx = dp(6)
                        )
                        floatingPanel.x = pt.x
                        floatingPanel.y = pt.y
                        positionFloatingSuggestionOverlays()
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        val elapsed = System.currentTimeMillis() - downTimeMs
                        val dx = event.rawX - downRawX
                        val dy = event.rawY - downRawY
                        if (event.actionMasked == MotionEvent.ACTION_UP &&
                            settings.swipeDownCollapse &&
                            elapsed < 280L &&
                            dy > dp(46) &&
                            abs(dx) < dy * 0.55f
                        ) {
                            floatingPanel.x = startX
                            floatingPanel.y = startY
                            performKeyFeedback(dragZone)
                            setCollapsed(true)
                            return@setOnTouchListener true
                        }

                        val finalPt = if (settings.snapToEdges) {
                            FloatingPositioner.snapToEdge(
                                floatingPanel.x, floatingPanel.y,
                                floatingPanel.width, floatingPanel.height,
                                width, height, dp(8), dp(44)
                            )
                        } else {
                            FloatingPositioner.clamp(
                                floatingPanel.x, floatingPanel.y,
                                floatingPanel.width, floatingPanel.height,
                                width, height, dp(6)
                            )
                        }
                        floatingPanel.animate()
                            .x(finalPt.x)
                            .y(finalPt.y)
                            .setDuration(120L)
                            .withEndAction {
                                positionFloatingSuggestionOverlays()
                                listener.onPositionSaved(finalPt.x, finalPt.y, isLandscape())
                                listener.onTouchableBoundsChanged()
                            }
                            .start()
                    } else {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTime < 320L) {
                            toggleDockSide()
                            lastTapTime = 0L
                        } else {
                            lastTapTime = now
                        }
                    }
                    true
                }
                else -> false
            }
        }

        closeBtn = TextView(context).apply {
            text = "✕"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(2), dp(8), dp(2))
            setOnClickListener {
                performKeyFeedback(this)
                dismissPopup()
                listener.onRequestHide()
            }
        }

        bar.addView(collapseBtn, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        bar.addView(dragZone, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(closeBtn, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        return bar
    }

    /**
     * Customizable compact icon utility strip:
     * [Clipboard] [Edit Pad] [Calculator] [Emoji] [Live Opacity] [Voice] [Incognito]
     */
    private fun buildUtilityBar(): LinearLayout {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER
        }

        fun iconBtn(resId: Int, onClick: (View) -> Unit): ImageView = ImageView(context).apply {
            setImageResource(resId)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(3), dp(4), dp(3), dp(4))
            setOnClickListener {
                performKeyFeedback(it)
                dismissPopup()
                onClick(it)
            }
        }

        fun toggleDrawer(drawer: ActiveDrawer) {
            activeDrawer = if (activeDrawer == drawer) ActiveDrawer.KEYS else drawer
            rebuildVisuals()
            val targetView = when (activeDrawer) {
                ActiveDrawer.KEYS -> keysContainer
                ActiveDrawer.EMOJI -> emojiPanel
                ActiveDrawer.CLIPBOARD -> clipboardPanel
                ActiveDrawer.EDITING -> editPadPanel
                ActiveDrawer.CALC -> calcPanel
            }
            animateViewIn(targetView)
            post {
                clampActiveViewIntoBounds()
                listener.onTouchableBoundsChanged()
            }
        }

        clipboardBtn = iconBtn(R.drawable.ic_key_clipboard) { toggleDrawer(ActiveDrawer.CLIPBOARD) }
        editPadBtn = iconBtn(R.drawable.ic_key_edit_pad) { toggleDrawer(ActiveDrawer.EDITING) }
        calcBtn = iconBtn(R.drawable.ic_key_calc) { toggleDrawer(ActiveDrawer.CALC) }
        emojiBtn = iconBtn(R.drawable.ic_key_emoji) { toggleDrawer(ActiveDrawer.EMOJI) }
        opacityBtn = iconBtn(R.drawable.ic_key_opacity) {
            opacityStripVisible = !opacityStripVisible
            updateToolbarAppearance()
            updateOpacityStripVisuals()
            if (opacityStripVisible) animateViewIn(opacityStrip)
            post {
                clampActiveViewIntoBounds()
                listener.onTouchableBoundsChanged()
            }
        }
        voiceBtn = iconBtn(R.drawable.ic_key_mic) { listener.onVoiceToggleRequested() }
        incognitoBtn = iconBtn(R.drawable.ic_key_incognito) { listener.onIncognitoToggled() }

        val lp = { LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f) }
        bar.addView(clipboardBtn, lp())
        bar.addView(editPadBtn, lp())
        bar.addView(calcBtn, lp())
        bar.addView(emojiBtn, lp())
        bar.addView(opacityBtn, lp())
        bar.addView(voiceBtn, lp())
        bar.addView(incognitoBtn, lp())
        return bar
    }

    /**
     * Compact live in-keyboard opacity adjustment strip (40% - 100%) + one-tap presets.
     */
    private fun buildOpacityStrip(): LinearLayout {
        val strip = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            setPadding(dp(6), dp(5), dp(6), dp(5))
            visibility = View.GONE
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
        }

        opacitySeekBar = SeekBar(context).apply {
            max = 60 // 40..100
            progress = (settings.opacityPercent - 40).coerceIn(0, 60)
            setPadding(dp(6), 0, dp(6), 0)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser || updatingOpacitySeekInternally) return
                    val percent = (40 + progress).coerceIn(40, 100)
                    applyLiveOpacity(percent, persist = false)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    val percent = (40 + (seekBar?.progress ?: 54)).coerceIn(40, 100)
                    applyLiveOpacity(percent, persist = true)
                }
            })
        }

        opacityValueLabel = TextView(context).apply {
            text = "${settings.opacityPercent}%"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            minWidth = dp(34)
        }

        topRow.addView(opacitySeekBar, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        topRow.addView(opacityValueLabel, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        strip.addView(topRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val presetsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
        }
        val presets = listOf(50, 70, 85, 100)
        opacityPresetViews.clear()
        presets.forEachIndexed { idx, value ->
            val chip = TextView(context).apply {
                text = "$value%"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                setOnClickListener {
                    performKeyFeedback(it)
                    applyLiveOpacity(value, persist = true)
                }
            }
            opacityPresetViews.add(value to chip)
            presetsRow.addView(chip, LinearLayout.LayoutParams(0, dp(22), 1f).apply {
                if (idx < presets.lastIndex) marginEnd = dp(3)
            })
        }
        strip.addView(presetsRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(4)
        })

        return strip
    }

    private fun applyLiveOpacity(percent: Int, persist: Boolean) {
        val clamped = percent.coerceIn(40, 100)
        settings = settings.copy(opacityPercent = clamped)
        floatingPanel.alpha = clamped / 100f
        updateCollapsedHandleAppearance()
        updateOpacityStripVisuals()
        if (persist) {
            listener.onOpacityChanged(clamped)
        }
    }

    private fun updateOpacityStripVisuals() {
        val show = opacityStripVisible && settings.showOpacityBtn
        opacityStrip.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) return

        val palette = activePalette()
        opacityStrip.background = roundedRect(palette.headerBg, palette.panelStroke, dp(1), dp(10))
        opacityValueLabel.text = "${settings.opacityPercent}%"
        opacityValueLabel.setTextColor(palette.handleColor)

        val tint = ColorStateList.valueOf(palette.handleColor)
        opacitySeekBar.progressTintList = tint
        opacitySeekBar.thumbTintList = tint
        opacitySeekBar.progressBackgroundTintList = ColorStateList.valueOf(palette.panelStroke)

        updatingOpacitySeekInternally = true
        val targetProgress = (settings.opacityPercent - 40).coerceIn(0, 60)
        if (opacitySeekBar.progress != targetProgress) {
            opacitySeekBar.progress = targetProgress
        }
        updatingOpacitySeekInternally = false

        opacityPresetViews.forEach { (value, chip) ->
            val selected = abs(settings.opacityPercent - value) <= 2
            chip.background = roundedRect(
                fill = if (selected) palette.keyAccentBg else palette.keySecondaryBg,
                strokeColor = Color.TRANSPARENT,
                strokeWidthPx = 0,
                radiusPx = dp(6)
            )
            chip.setTextColor(if (selected) palette.accentText else palette.keyText)
        }
    }

    private fun updateToolbarAppearance() {
        val palette = activePalette()
        val incognitoAccent = 0xFFF59E0B.toInt()
        val voiceActiveColor = 0xFFEF4444.toInt()

        clipboardBtn.visibility = if (settings.showClipboardBtn) View.VISIBLE else View.GONE
        editPadBtn.visibility = if (settings.showEditPadBtn) View.VISIBLE else View.GONE
        calcBtn.visibility = if (settings.showCalcBtn) View.VISIBLE else View.GONE
        emojiBtn.visibility = if (settings.emojiEnabled) View.VISIBLE else View.GONE
        opacityBtn.visibility = if (settings.showOpacityBtn) View.VISIBLE else View.GONE
        voiceBtn.visibility = if (settings.showVoiceBtn) View.VISIBLE else View.GONE
        incognitoBtn.visibility = if (settings.showIncognitoBtn) View.VISIBLE else View.GONE

        val anyVisible = settings.showClipboardBtn || settings.showEditPadBtn || settings.showCalcBtn ||
            settings.emojiEnabled || settings.showOpacityBtn || settings.showVoiceBtn || settings.showIncognitoBtn
        utilityBar.visibility = if (anyVisible) View.VISIBLE else View.GONE

        clipboardBtn.imageTintList = ColorStateList.valueOf(if (activeDrawer == ActiveDrawer.CLIPBOARD) palette.handleColor else palette.keySubText)
        editPadBtn.imageTintList = ColorStateList.valueOf(if (activeDrawer == ActiveDrawer.EDITING) palette.handleColor else palette.keySubText)
        calcBtn.imageTintList = ColorStateList.valueOf(if (activeDrawer == ActiveDrawer.CALC) palette.handleColor else palette.keySubText)
        emojiBtn.imageTintList = ColorStateList.valueOf(if (activeDrawer == ActiveDrawer.EMOJI) palette.handleColor else palette.keySubText)
        opacityBtn.imageTintList = ColorStateList.valueOf(if (opacityStripVisible) palette.handleColor else palette.keySubText)
        voiceBtn.imageTintList = ColorStateList.valueOf(if (isVoiceListening) voiceActiveColor else palette.keySubText)
        incognitoBtn.imageTintList = ColorStateList.valueOf(if (isIncognitoVisual) incognitoAccent else palette.keySubText)
    }

    private fun animateViewIn(view: View) {
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = -dp(4).toFloat()
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(110L)
            .start()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildResizeFooter(): FrameLayout {
        val footer = FrameLayout(context)
        resizeIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_key_resize)
            scaleType = ImageView.ScaleType.FIT_CENTER
            alpha = 0.65f
        }
        val gripTarget = FrameLayout(context).apply {
            setPadding(dp(12), 0, dp(2), 0)
            addView(resizeIcon, LayoutParams(dp(14), dp(14), Gravity.END or Gravity.CENTER_VERTICAL))
        }

        var downRawX = 0f
        var downRawY = 0f
        var startWidthDp = 188
        var startKeyHeightDp = 34
        var lastWidthDp = 188
        var lastKeyHeightDp = 34

        gripTarget.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dismissPopup()
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startWidthDp = settings.widthDp
                    startKeyHeightDp = settings.keyHeightDp
                    lastWidthDp = startWidthDp
                    lastKeyHeightDp = startKeyHeightDp
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val density = resources.displayMetrics.density
                    val dxDp = ((event.rawX - downRawX) / density).toInt()
                    val dyDp = ((event.rawY - downRawY) / density).toInt()
                    val nextWidth = (startWidthDp + dxDp).coerceIn(156, 248)
                    val nextHeight = (startKeyHeightDp + dyDp / 8).coerceIn(28, 46)
                    if (nextWidth != lastWidthDp || nextHeight != lastKeyHeightDp) {
                        lastWidthDp = nextWidth
                        lastKeyHeightDp = nextHeight
                        settings = settings.copy(widthDp = nextWidth, keyHeightDp = nextHeight)
                        floatingPanel.layoutParams = (floatingPanel.layoutParams as LayoutParams).apply {
                            width = dp(nextWidth)
                        }
                        if (activeDrawer == ActiveDrawer.KEYS) rebuildKeysOnly()
                        clampActiveViewIntoBounds()
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    listener.onSizeSaved(lastWidthDp, lastKeyHeightDp)
                    listener.onTouchableBoundsChanged()
                    true
                }
                else -> false
            }
        }

        footer.addView(gripTarget, LayoutParams(dp(36), LayoutParams.MATCH_PARENT, Gravity.END))
        return footer
    }

    private fun buildModeBar(): LinearLayout {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER
        }

        langChipContainer = FrameLayout(context).apply {
            isClickable = true
            isFocusable = false
            setOnClickListener {
                performKeyFeedback(it)
                dismissPopup()
                activeDrawer = ActiveDrawer.KEYS
                val next = settings.nextEnabledLanguage()
                settings = settings.copy(language = next)
                symbolsActive = false
                symbolsPage = 0
                listener.onLanguageToggled(next)
                rebuildVisuals()
            }
            setOnLongClickListener {
                performKeyFeedback(it)
                dismissPopup()
                listener.onRequestImePicker()
                true
            }
        }
        langGlobeIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_key_globe)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        langBadgeText = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 7.5f)
            setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
            setPadding(dp(3), dp(1), dp(3), 0)
        }
        langChipContainer.addView(langGlobeIcon, LayoutParams(dp(18), dp(18), Gravity.CENTER))
        langChipContainer.addView(langBadgeText, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END))

        modeChip = createModeChip {
            performKeyFeedback(it)
            dismissPopup()
            activeDrawer = ActiveDrawer.KEYS
            val next = if (settings.layoutMode == LayoutMode.DIRECT_3COL) LayoutMode.COMPACT_3X4 else LayoutMode.DIRECT_3COL
            settings = settings.copy(layoutMode = next)
            symbolsActive = false
            symbolsPage = 0
            listener.onLayoutModeToggled(next)
            rebuildVisuals()
            animateViewIn(keysContainer)
            post {
                clampActiveViewIntoBounds()
                listener.onTouchableBoundsChanged()
            }
        }

        symChip = createModeChip {
            performKeyFeedback(it)
            dismissPopup()
            activeDrawer = ActiveDrawer.KEYS
            symbolsActive = !symbolsActive
            symbolsPage = 0
            rebuildVisuals()
            animateViewIn(keysContainer)
            post {
                clampActiveViewIntoBounds()
                listener.onTouchableBoundsChanged()
            }
        }.apply {
            setOnLongClickListener {
                if (!settings.language.usesArabicNumerals) return@setOnLongClickListener false
                performKeyFeedback(it)
                dismissPopup()
                val next = !settings.useEasternArabicNumerals
                settings = settings.copy(useEasternArabicNumerals = next)
                listener.onEasternNumeralsToggled(next)
                showCommitFlash(it, if (next) "١٢٣" else "123")
                rebuildVisuals()
                true
            }
        }

        val lp = { marginEndDp: Int ->
            LinearLayout.LayoutParams(0, dp(30), 1f).apply { marginEnd = dp(marginEndDp) }
        }
        bar.addView(langChipContainer, lp(4))
        bar.addView(modeChip, lp(4))
        bar.addView(symChip, lp(0))
        return bar
    }

    private fun createModeChip(onClick: (View) -> Unit): TextView =
        TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setOnClickListener(onClick)
        }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupCollapsedPillTouch() {
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0f
        var startY = 0f
        var dragging = false

        collapsedPill.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = collapsedPill.x
                    startY = collapsedPill.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) dragging = true
                    if (dragging) {
                        val margin = if (settings.edgePeekCollapsed) 0 else dp(8)
                        val pt = FloatingPositioner.clamp(
                            startX + dx, startY + dy,
                            collapsedPill.width, collapsedPill.height,
                            width, height, margin
                        )
                        collapsedPill.x = pt.x
                        collapsedPill.y = pt.y
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        val margin = if (settings.edgePeekCollapsed) 0 else dp(8)
                        val snapped = FloatingPositioner.snapToEdge(
                            collapsedPill.x, collapsedPill.y,
                            collapsedPill.width, collapsedPill.height,
                            width, height, margin,
                            alwaysSnap = settings.snapToEdges || settings.edgePeekCollapsed
                        )
                        collapsedPill.animate()
                            .x(snapped.x)
                            .y(snapped.y)
                            .setDuration(120L)
                            .withEndAction {
                                updateCollapsedHandleAppearance()
                                listener.onTouchableBoundsChanged()
                            }
                            .start()
                    } else {
                        performKeyFeedback(v)
                        setCollapsed(false)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun updateCollapsedHandleAppearance() {
        val palette = activePalette()
        val baseAlpha = (settings.opacityPercent / 100f).coerceIn(0.4f, 1.0f)

        if (settings.edgePeekCollapsed) {
            val isLeft = width > 0 && collapsedPill.x < width / 2f
            collapsedPill.text = if (isLeft) "›" else "‹"
            collapsedPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            collapsedPill.setPadding(0, 0, 0, 0)
            collapsedPill.layoutParams = (collapsedPill.layoutParams as LayoutParams).apply {
                width = dp(20)
                height = dp(60)
            }
            collapsedPill.alpha = (baseAlpha * 0.65f).coerceIn(0.35f, 0.78f)
            val rad = dp(12).toFloat()
            val radii = if (isLeft) {
                floatArrayOf(0f, 0f, rad, rad, rad, rad, 0f, 0f)
            } else {
                floatArrayOf(rad, rad, 0f, 0f, 0f, 0f, rad, rad)
            }
            collapsedPill.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadii = radii
                setColor(palette.panelBg)
                setStroke(dp(1), palette.handleColor)
            }
            collapsedPill.setTextColor(palette.handleColor)
        } else {
            collapsedPill.text = "⌨  3×"
            collapsedPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            collapsedPill.setPadding(dp(14), dp(10), dp(14), dp(10))
            collapsedPill.layoutParams = (collapsedPill.layoutParams as LayoutParams).apply {
                width = LayoutParams.WRAP_CONTENT
                height = LayoutParams.WRAP_CONTENT
            }
            collapsedPill.alpha = baseAlpha
            collapsedPill.background = roundedRect(palette.panelBg, palette.handleColor, dp(2), dp(24))
            collapsedPill.setTextColor(palette.keyText)
        }
    }

    private fun setCollapsed(collapsed: Boolean) {
        if (isCollapsed == collapsed) return
        dismissPopup()
        isCollapsed = collapsed
        val targetAlpha = (settings.opacityPercent / 100f).coerceIn(0.4f, 1.0f)
        if (collapsed) {
            collapsedPill.x = floatingPanel.x
            collapsedPill.y = floatingPanel.y
            floatingPanel.visibility = View.GONE
            floatingSuggestionsBar.visibility = View.GONE
            floatingSuggestionsPanel.visibility = View.GONE
            collapsedPill.visibility = View.VISIBLE
            updateCollapsedHandleAppearance()
            val pillTargetAlpha = collapsedPill.alpha
            collapsedPill.alpha = 0f
            collapsedPill.scaleX = 0.84f
            collapsedPill.scaleY = 0.84f
            collapsedPill.animate()
                .alpha(pillTargetAlpha)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(if (settings.expressiveAnimations) 180L else 120L)
                .setInterpolator(if (settings.expressiveAnimations) springInterpolator else null)
                .start()
            post {
                val margin = if (settings.edgePeekCollapsed) 0 else dp(8)
                val clamped = FloatingPositioner.snapToEdge(
                    collapsedPill.x, collapsedPill.y,
                    collapsedPill.width, collapsedPill.height,
                    width, height, margin,
                    alwaysSnap = settings.snapToEdges || settings.edgePeekCollapsed
                )
                collapsedPill.x = clamped.x
                collapsedPill.y = clamped.y
                updateCollapsedHandleAppearance()
                listener.onTouchableBoundsChanged()
            }
        } else {
            collapsedPill.visibility = View.GONE
            floatingPanel.visibility = View.VISIBLE
            floatingPanel.alpha = 0f
            floatingPanel.scaleX = 0.92f
            floatingPanel.scaleY = 0.92f
            floatingPanel.animate()
                .alpha(targetAlpha)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(if (settings.expressiveAnimations) 200L else 130L)
                .setInterpolator(if (settings.expressiveAnimations) springInterpolator else null)
                .start()
            post {
                clampActiveViewIntoBounds()
                rebuildSuggestionsBar()
                listener.onTouchableBoundsChanged()
            }
        }
    }

    private fun toggleDockSide() {
        if (width <= 0 || floatingPanel.width <= 0) return
        val margin = dp(8).toFloat()
        val rightEdge = (width - floatingPanel.width - dp(8)).coerceAtLeast(dp(8)).toFloat()
        val isNearRight = abs(floatingPanel.x - rightEdge) < abs(floatingPanel.x - margin)
        val targetX = if (isNearRight) margin else rightEdge
        floatingPanel.animate()
            .x(targetX)
            .setDuration(160L)
            .withEndAction {
                positionFloatingSuggestionOverlays()
                listener.onPositionSaved(targetX, floatingPanel.y, isLandscape())
                listener.onTouchableBoundsChanged()
            }
            .start()
    }

    private fun applyStoredOrDefaultPosition() {
        if (width <= 0 || height <= 0 || floatingPanel.width <= 0) return
        val margin = dp(8)
        val savedX = if (isLandscape()) settings.landPosX else settings.posX
        val savedY = if (isLandscape()) settings.landPosY else settings.posY

        val pt = if (savedX >= 0f && savedY >= 0f) {
            FloatingPositioner.clamp(savedX, savedY, floatingPanel.width, floatingPanel.height, width, height, margin)
        } else {
            FloatingPositioner.defaultPosition(floatingPanel.width, floatingPanel.height, width, height, margin)
        }
        floatingPanel.x = pt.x
        floatingPanel.y = pt.y
    }

    private fun clampActiveViewIntoBounds() {
        if (width <= 0 || height <= 0) return
        val active = if (isCollapsed) collapsedPill else floatingPanel
        if (active.width <= 0 || active.height <= 0) return
        val margin = if (isCollapsed && settings.edgePeekCollapsed) 0 else dp(6)
        val pt = FloatingPositioner.clamp(active.x, active.y, active.width, active.height, width, height, margin)
        active.x = pt.x
        active.y = pt.y
    }

    private fun rebuildVisuals() {
        val palette = activePalette()
        val incognitoAccent = 0xFFF59E0B.toInt()
        val strokeColor = if (isIncognitoVisual) incognitoAccent else palette.panelStroke
        val strokeWidthPx = dp(if (isIncognitoVisual) 2 else 1)

        val bgBmp = cachedBgBitmap
        if (bgBmp != null) {
            floatingPanel.background = roundedRect(Color.BLACK, Color.TRANSPARENT, 0, dp(24))
            bgImageView.setImageBitmap(bgBmp)
            bgImageView.visibility = View.VISIBLE
            val dimAlpha = ((settings.backgroundDimPercent.coerceIn(15, 85) / 100f) * 255f).toInt().coerceIn(30, 225)
            bgDimView.setBackgroundColor(ColorUtils.setAlphaComponent(Color.BLACK, dimAlpha))
            bgDimView.visibility = View.VISIBLE
            panelBorderOverlay.background = roundedRect(Color.TRANSPARENT, strokeColor, strokeWidthPx, dp(24))
            panelBorderOverlay.visibility = View.VISIBLE
        } else {
            bgImageView.visibility = View.GONE
            bgDimView.visibility = View.GONE
            panelBorderOverlay.visibility = View.GONE
            floatingPanel.background = roundedRect(
                fill = palette.panelBg,
                strokeColor = strokeColor,
                strokeWidthPx = strokeWidthPx,
                radiusPx = dp(24)
            )
        }

        val headerFill = if (bgBmp != null) ColorUtils.setAlphaComponent(palette.headerBg, 185) else palette.headerBg
        headerBar.background = roundedRect(headerFill, Color.TRANSPARENT, 0, dp(16))
        utilityBar.background = roundedRect(headerFill, Color.TRANSPARENT, 0, dp(14))
        collapseBtn.setTextColor(palette.keySubText)
        closeBtn.setTextColor(palette.keySubText)
        gripIndicator.background = roundedRect(if (isIncognitoVisual) incognitoAccent else palette.handleColor, Color.TRANSPARENT, 0, dp(4))
        resizeIcon.imageTintList = ColorStateList.valueOf(palette.keySubText)

        updateToolbarAppearance()
        updateOpacityStripVisuals()
        updateCollapsedHandleAppearance()

        val chipRadius = when (settings.keyShape) {
            KeyShape.SHARP -> dp(6)
            else -> dp(16)
        }
        langChipContainer.background = keyStateDrawable(KeyStyle.SECONDARY, palette, forcePill = settings.keyShape != KeyShape.SHARP)
        langGlobeIcon.imageTintList = ColorStateList.valueOf(palette.keyText)
        langBadgeText.text = settings.language.badge
        langBadgeText.setTextColor(palette.keySubText)

        modeChip.text = if (settings.layoutMode == LayoutMode.DIRECT_3COL) "3×N" else "3×4"
        modeChip.typeface = resolveKeyTypeface(true)
        symChip.text = if (symbolsActive) {
            alphabetReturnLabel()
        } else if (settings.useEasternArabicNumerals && settings.language.usesArabicNumerals) {
            "١٢٣"
        } else {
            "123"
        }
        symChip.typeface = resolveKeyTypeface(true)

        styleModeChip(modeChip, palette, highlighted = settings.layoutMode == LayoutMode.COMPACT_3X4 && activeDrawer == ActiveDrawer.KEYS, radius = chipRadius)
        styleModeChip(symChip, palette, highlighted = symbolsActive && activeDrawer == ActiveDrawer.KEYS, radius = chipRadius)

        rebuildSuggestionsBar()

        keysContainer.visibility = if (activeDrawer == ActiveDrawer.KEYS) View.VISIBLE else View.GONE
        emojiPanel.visibility = if (activeDrawer == ActiveDrawer.EMOJI) View.VISIBLE else View.GONE
        clipboardPanel.visibility = if (activeDrawer == ActiveDrawer.CLIPBOARD) View.VISIBLE else View.GONE
        editPadPanel.visibility = if (activeDrawer == ActiveDrawer.EDITING) View.VISIBLE else View.GONE
        calcPanel.visibility = if (activeDrawer == ActiveDrawer.CALC) View.VISIBLE else View.GONE

        when (activeDrawer) {
            ActiveDrawer.KEYS -> rebuildKeysOnly()
            ActiveDrawer.EMOJI -> rebuildEmojiPanel()
            ActiveDrawer.CLIPBOARD -> rebuildClipboardPanel()
            ActiveDrawer.EDITING -> rebuildEditPadPanel()
            ActiveDrawer.CALC -> rebuildCalcPanel()
        }
    }

    private fun rebuildSuggestionsBar() {
        val showInline = settings.suggestionsEnabled && activeDrawer == ActiveDrawer.KEYS && suggestions.isNotEmpty()
        suggestionsBar.visibility = if (showInline) View.VISIBLE else View.GONE
        if (showInline) {
            val palette = activePalette()
            suggestionsBar.removeAllViews()
            val padded = List(3) { idx -> suggestions.getOrNull(idx).orEmpty() }
            padded.forEachIndexed { idx, word ->
                val tv = TextView(context).apply {
                    text = word
                    setTextColor(if (idx == 0) palette.handleColor else palette.keyText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    setTypeface(typeface, if (idx == 0) Typeface.BOLD else Typeface.NORMAL)
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dp(4), 0, dp(4), 0)
                    background = roundedRect(palette.keySecondaryBg, Color.TRANSPARENT, 0, dp(8))
                    isClickable = word.isNotEmpty()
                    if (word.isNotEmpty()) {
                        setOnClickListener {
                            performKeyFeedback(this)
                            listener.onSuggestionClicked(word)
                        }
                    }
                }
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    if (idx < 2) marginEnd = dp(3)
                }
                suggestionsBar.addView(tv, lp)
            }
        }

        rebuildFloatingSuggestionsBar()
        rebuildFloatingSuggestionsPanel()
    }

    private fun rebuildFloatingSuggestionsBar() {
        val show = settings.suggestionsFloatingBarEnabled &&
            !isCollapsed &&
            activeDrawer == ActiveDrawer.KEYS &&
            suggestions.isNotEmpty()
        val wasVisible = floatingSuggestionsBar.visibility == View.VISIBLE
        floatingSuggestionsBar.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) {
            if (wasVisible) listener.onTouchableBoundsChanged()
            return
        }

        val palette = activePalette()
        floatingSuggestionsBar.background = roundedRect(palette.panelBg, palette.panelStroke, dp(1), dp(22))
        floatingSuggestionsBarDragHandle.setTextColor(palette.keySubText)
        floatingSuggestionsBarRow.removeAllViews()

        val items = suggestions.take(6)
        items.forEachIndexed { idx, word ->
            val chip = TextView(context).apply {
                text = word
                setTextColor(if (idx == 0) palette.accentText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                typeface = resolveKeyTypeface(idx == 0 || settings.boldKeys)
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(dp(12), dp(4), dp(12), dp(4))
                background = roundedRect(
                    if (idx == 0) palette.keyAccentBg else palette.keySecondaryBg,
                    Color.TRANSPARENT,
                    0,
                    dp(16)
                )
                setOnClickListener {
                    performKeyFeedback(this)
                    listener.onSuggestionClicked(word)
                }
            }
            floatingSuggestionsBarRow.addView(
                chip,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT).apply {
                    if (idx < items.lastIndex) marginEnd = dp(6)
                }
            )
        }

        post {
            positionFloatingSuggestionsBar()
            listener.onTouchableBoundsChanged()
        }
    }

    private fun rebuildFloatingSuggestionsPanel() {
        val show = settings.suggestionsFloatingPanelEnabled &&
            !isCollapsed &&
            !sugPanelDismissed &&
            activeDrawer == ActiveDrawer.KEYS &&
            suggestions.isNotEmpty()
        val wasVisible = floatingSuggestionsPanel.visibility == View.VISIBLE
        floatingSuggestionsPanel.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) {
            if (wasVisible) listener.onTouchableBoundsChanged()
            return
        }

        val palette = activePalette()
        floatingSuggestionsPanel.background = roundedRect(palette.panelBg, palette.panelStroke, dp(1), dp(24))
        floatingSuggestionsPanelTitle.text = if (settings.language == KeyboardLanguage.ARABIC) "⋮⋮ الاقتراحات" else "⋮⋮ Suggestions"
        floatingSuggestionsPanelTitle.setTextColor(palette.handleColor)
        floatingSuggestionsPanelClose.setTextColor(palette.keySubText)
        floatingSuggestionsPanelBody.removeAllViews()

        val items = suggestions.take(9)
        // Featured top suggestion spanning full width
        val topWord = items.first()
        val featuredBtn = TextView(context).apply {
            text = topWord
            setTextColor(palette.accentText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = resolveKeyTypeface(true)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = roundedRect(palette.keyAccentBg, Color.TRANSPARENT, 0, dp(10))
            setOnClickListener {
                performKeyFeedback(this)
                listener.onSuggestionClicked(topWord)
            }
        }
        floatingSuggestionsPanelBody.addView(
            featuredBtn,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )

        // Remaining up to 8 suggestions in a clean 2-column grid
        val rest = items.drop(1)
        rest.chunked(2).forEach { pair ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = LAYOUT_DIRECTION_LTR
            }
            pair.forEachIndexed { idx, word ->
                val cell = TextView(context).apply {
                    text = word
                    setTextColor(palette.keyText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    typeface = resolveKeyTypeface(settings.boldKeys)
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dp(5), dp(6), dp(5), dp(6))
                    background = roundedRect(palette.keySecondaryBg, palette.panelStroke, dp(1) / 2, dp(9))
                    setOnClickListener {
                        performKeyFeedback(this)
                        listener.onSuggestionClicked(word)
                    }
                }
                row.addView(
                    cell,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx == 0 && pair.size == 2) marginEnd = dp(4)
                    }
                )
            }
            floatingSuggestionsPanelBody.addView(
                row,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(4)
                }
            )
        }

        post {
            positionFloatingSuggestionsPanel()
            listener.onTouchableBoundsChanged()
        }
    }

    private fun positionFloatingSuggestionOverlays() {
        positionFloatingSuggestionsBar()
        positionFloatingSuggestionsPanel()
    }

    private fun positionFloatingSuggestionsBar() {
        if (width <= 0 || height <= 0 || floatingSuggestionsBar.visibility != View.VISIBLE) return
        val maxW = (width - dp(16)).coerceAtLeast(dp(120)).coerceAtMost(dp(340))
        floatingSuggestionsBar.measure(
            MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST)
        )
        val barW = floatingSuggestionsBar.measuredWidth.coerceAtMost(maxW)
        val barH = floatingSuggestionsBar.measuredHeight
        if (barW <= 0 || barH <= 0) return

        val desiredX: Float
        val desiredY: Float
        if (settings.sugBarPosX >= 0f && settings.sugBarPosY >= 0f) {
            desiredX = settings.sugBarPosX
            desiredY = settings.sugBarPosY
        } else {
            desiredX = floatingPanel.x + (floatingPanel.width - barW) / 2f
            val aboveY = floatingPanel.y - barH - dp(8)
            desiredY = if (aboveY >= dp(8)) aboveY else floatingPanel.y + floatingPanel.height + dp(8)
        }
        val pt = FloatingPositioner.clamp(desiredX, desiredY, barW, barH, width, height, dp(8))
        floatingSuggestionsBar.x = pt.x
        floatingSuggestionsBar.y = pt.y
    }

    private fun positionFloatingSuggestionsPanel() {
        if (width <= 0 || height <= 0 || floatingSuggestionsPanel.visibility != View.VISIBLE) return
        floatingSuggestionsPanel.measure(
            MeasureSpec.makeMeasureSpec(dp(168), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST)
        )
        val panelW = floatingSuggestionsPanel.measuredWidth
        val panelH = floatingSuggestionsPanel.measuredHeight
        if (panelW <= 0 || panelH <= 0) return

        val desiredX: Float
        val desiredY: Float
        if (settings.sugPanelPosX >= 0f && settings.sugPanelPosY >= 0f) {
            desiredX = settings.sugPanelPosX
            desiredY = settings.sugPanelPosY
        } else {
            val kbCenterX = floatingPanel.x + floatingPanel.width / 2f
            desiredX = if (kbCenterX >= width / 2f) {
                floatingPanel.x - panelW - dp(8)
            } else {
                floatingPanel.x + floatingPanel.width + dp(8)
            }
            desiredY = floatingPanel.y + dp(12)
        }
        val pt = FloatingPositioner.clamp(desiredX, desiredY, panelW, panelH, width, height, dp(8))
        floatingSuggestionsPanel.x = pt.x
        floatingSuggestionsPanel.y = pt.y
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupFloatingOverlayDrag(
        handle: View,
        target: View,
        onPositionSaved: (Float, Float) -> Unit,
        onDoubleTapReset: () -> Unit
    ) {
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0f
        var startY = 0f
        var dragging = false
        var lastTapMs = 0L

        handle.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dismissPopup()
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = target.x
                    startY = target.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) dragging = true
                    if (dragging) {
                        val pt = FloatingPositioner.clamp(
                            x = startX + dx,
                            y = startY + dy,
                            panelWidth = target.width,
                            panelHeight = target.height,
                            containerWidth = width,
                            containerHeight = height,
                            marginPx = dp(6)
                        )
                        target.x = pt.x
                        target.y = pt.y
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        val pt = FloatingPositioner.clamp(
                            target.x, target.y,
                            target.width, target.height,
                            width, height, dp(6)
                        )
                        target.x = pt.x
                        target.y = pt.y
                        onPositionSaved(pt.x, pt.y)
                        listener.onTouchableBoundsChanged()
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs < 320L) {
                            performKeyFeedback(handle)
                            onDoubleTapReset()
                            lastTapMs = 0L
                        } else {
                            lastTapMs = now
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    /**
     * 3-Column Text Editing Pad (Select All, Directional Arrows, Select Mode, Home/End, Cut/Copy/Paste, Undo).
     */
    private fun rebuildEditPadPanel() {
        val palette = activePalette()
        editPadPanel.removeAllViews()
        val isAr = settings.language == KeyboardLanguage.ARABIC

        fun btn(label: String, style: KeyStyle = KeyStyle.NORMAL, onClick: () -> Unit): TextView =
            TextView(context).apply {
                text = label
                setTextColor(if (style == KeyStyle.ACCENT) palette.accentText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (label.length <= 2) 16f else 11.5f)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                background = keyStateDrawable(style, palette)
                setOnClickListener {
                    performKeyFeedback(this)
                    onClick()
                }
            }

        fun addRow(views: List<View>, heightDp: Int = 38, topMarginDp: Int = 4) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = LAYOUT_DIRECTION_LTR
            }
            views.forEachIndexed { idx, v ->
                row.addView(v, LinearLayout.LayoutParams(0, dp(heightDp), 1f).apply {
                    if (idx < views.lastIndex) marginEnd = dp(3)
                })
            }
            editPadPanel.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (topMarginDp > 0) topMargin = dp(topMarginDp)
            })
        }

        addRow(listOf(
            btn(if (isAr) "تحديد الكل" else "All", KeyStyle.SECONDARY) { listener.onEditPadAction(EditPadAction.SELECT_ALL, false) },
            btn("▲") { listener.onEditPadAction(EditPadAction.UP, editSelectMode) },
            btn(if (isAr) "تراجع" else "Undo", KeyStyle.SECONDARY) { listener.onEditPadAction(EditPadAction.UNDO, false) }
        ), topMarginDp = 0)

        addRow(listOf(
            btn("◀") { listener.onEditPadAction(EditPadAction.LEFT, editSelectMode) },
            btn(if (isAr) "تحديد" else "Select", if (editSelectMode) KeyStyle.ACCENT else KeyStyle.SECONDARY) {
                editSelectMode = !editSelectMode
                rebuildEditPadPanel()
            },
            btn("▶") { listener.onEditPadAction(EditPadAction.RIGHT, editSelectMode) }
        ))

        addRow(listOf(
            btn(if (isAr) "بداية" else "Start", KeyStyle.SECONDARY) { listener.onEditPadAction(EditPadAction.HOME, editSelectMode) },
            btn("▼") { listener.onEditPadAction(EditPadAction.DOWN, editSelectMode) },
            btn(if (isAr) "نهاية" else "End", KeyStyle.SECONDARY) { listener.onEditPadAction(EditPadAction.END, editSelectMode) }
        ))

        addRow(listOf(
            btn(if (isAr) "قص" else "Cut") { listener.onEditPadAction(EditPadAction.CUT, false); editSelectMode = false; rebuildEditPadPanel() },
            btn(if (isAr) "نسخ" else "Copy") { listener.onEditPadAction(EditPadAction.COPY, false); editSelectMode = false; rebuildEditPadPanel() },
            btn(if (isAr) "لصق" else "Paste") { listener.onEditPadAction(EditPadAction.PASTE, false) }
        ))

        addRow(listOf(
            buildKeyView(KeySpec("ed_bksp", "⌫", action = KeyAction.BACKSPACE, style = KeyStyle.SECONDARY), palette, false, true),
            btn(alphabetReturnLabel(), KeyStyle.NORMAL) { activeDrawer = ActiveDrawer.KEYS; rebuildVisuals() },
            buildKeyView(KeySpec("ed_enter", "↵", action = KeyAction.ENTER, style = KeyStyle.ACCENT), palette, false, true)
        ), heightDp = 38, topMarginDp = 5)
    }

    private fun alphabetReturnLabel(): String = when (settings.language) {
        KeyboardLanguage.ARABIC, KeyboardLanguage.KURDISH, KeyboardLanguage.PERSIAN,
        KeyboardLanguage.URDU, KeyboardLanguage.PASHTO -> "أبج"
        KeyboardLanguage.HEBREW -> "אבג"
        KeyboardLanguage.RUSSIAN, KeyboardLanguage.UKRAINIAN, KeyboardLanguage.BULGARIAN -> "АБВ"
        KeyboardLanguage.GREEK -> "ΑΒΓ"
        KeyboardLanguage.HINDI -> "अआ"
        KeyboardLanguage.BENGALI -> "অআ"
        KeyboardLanguage.THAI -> "กข"
        KeyboardLanguage.KOREAN -> "한글"
        else -> "ABC"
    }

    /**
     * 3-Column Floating Mini Calculator — compute expressions and insert results straight into any app.
     */
    private fun rebuildCalcPanel() {
        val palette = activePalette()
        calcPanel.removeAllViews()
        val isAr = settings.language == KeyboardLanguage.ARABIC
        val previewResult = MiniCalculatorEngine.evaluate(calcExpression)

        val displayCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = roundedRect(palette.headerBg, palette.panelStroke, dp(1), dp(10))
        }
        val exprView = TextView(context).apply {
            text = calcExpression.ifEmpty { "0" }
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.END
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.START
        }
        val resultView = TextView(context).apply {
            text = if (previewResult != null) "= $previewResult" else ""
            setTextColor(palette.handleColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.END
            maxLines = 1
        }
        displayCard.addView(exprView)
        displayCard.addView(resultView)
        calcPanel.addView(displayCard, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(5)
        })

        fun cbtn(label: String, style: KeyStyle = KeyStyle.NORMAL, onClick: () -> Unit): TextView =
            TextView(context).apply {
                text = label
                setTextColor(if (style == KeyStyle.ACCENT) palette.accentText else palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (label.length > 2) 11.5f else 15f)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                background = keyStateDrawable(style, palette)
                setOnClickListener {
                    performKeyFeedback(this)
                    onClick()
                }
            }

        fun addRow(items: List<TextView>, topMarginDp: Int = 3) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = LAYOUT_DIRECTION_LTR
            }
            items.forEachIndexed { idx, v ->
                row.addView(v, LinearLayout.LayoutParams(0, dp(34), 1f).apply {
                    if (idx < items.lastIndex) marginEnd = dp(3)
                })
            }
            calcPanel.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (topMarginDp > 0) topMargin = dp(topMarginDp)
            })
        }

        fun append(s: String) {
            if (calcExpression.length < 32) {
                calcExpression += s
                rebuildCalcPanel()
            }
        }

        addRow(listOf(cbtn("7") { append("7") }, cbtn("8") { append("8") }, cbtn("9") { append("9") }), topMarginDp = 0)
        addRow(listOf(cbtn("4") { append("4") }, cbtn("5") { append("5") }, cbtn("6") { append("6") }))
        addRow(listOf(cbtn("1") { append("1") }, cbtn("2") { append("2") }, cbtn("3") { append("3") }))
        addRow(listOf(
            cbtn(".") { append(".") },
            cbtn("0") { append("0") },
            cbtn("⌫", KeyStyle.SECONDARY) {
                if (calcExpression.isNotEmpty()) {
                    calcExpression = calcExpression.dropLast(1)
                    rebuildCalcPanel()
                }
            }
        ))
        addRow(listOf(
            cbtn("+", KeyStyle.SECONDARY) { append("+") },
            cbtn("-", KeyStyle.SECONDARY) { append("-") },
            cbtn("×", KeyStyle.SECONDARY) { append("×") }
        ))
        addRow(listOf(
            cbtn("÷", KeyStyle.SECONDARY) { append("÷") },
            cbtn("(", KeyStyle.SECONDARY) { append("(") },
            cbtn(")", KeyStyle.SECONDARY) { append(")") }
        ))
        addRow(listOf(
            cbtn("C", KeyStyle.SECONDARY) { calcExpression = ""; rebuildCalcPanel() },
            cbtn("=", KeyStyle.SECONDARY) {
                val res = MiniCalculatorEngine.evaluate(calcExpression)
                if (res != null) {
                    calcExpression = res
                    rebuildCalcPanel()
                }
            },
            cbtn(if (isAr) "إدراج" else "Insert", KeyStyle.ACCENT) {
                val toInsert = MiniCalculatorEngine.evaluate(calcExpression) ?: calcExpression
                if (toInsert.isNotEmpty()) {
                    listener.onInsertCalculated(toInsert)
                    calcExpression = ""
                    activeDrawer = ActiveDrawer.KEYS
                    rebuildVisuals()
                }
            }
        ), topMarginDp = 5)
    }

    private fun rebuildEmojiPanel() {
        val palette = activePalette()
        emojiPanel.removeAllViews()

        val tabsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
        }
        EmojiCatalog.categories.forEachIndexed { idx, cat ->
            val tab = TextView(context).apply {
                text = cat.icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
                background = roundedRect(if (idx == selectedEmojiCategory) palette.keyAccentBg else palette.keySecondaryBg, Color.TRANSPARENT, 0, dp(8))
                setOnClickListener {
                    performKeyFeedback(this)
                    selectedEmojiCategory = idx
                    rebuildEmojiPanel()
                }
            }
            tabsRow.addView(tab, LinearLayout.LayoutParams(0, dp(30), 1f).apply {
                if (idx < EmojiCatalog.categories.lastIndex) marginEnd = dp(3)
            })
        }
        emojiPanel.addView(tabsRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })

        val scroll = ScrollView(context).apply { isVerticalScrollBarEnabled = false }
        val listContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutDirection = LAYOUT_DIRECTION_LTR }

        val emojisToShow = buildList {
            if (selectedEmojiCategory == 0 && recentEmojis.isNotEmpty()) addAll(recentEmojis.take(6))
            addAll(EmojiCatalog.categories[selectedEmojiCategory].emojis)
        }.distinct()

        emojisToShow.chunked(3).forEachIndexed { rIdx, chunk ->
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = LAYOUT_DIRECTION_LTR }
            for (c in 0 until 3) {
                val emoji = chunk.getOrNull(c).orEmpty()
                val cell = TextView(context).apply {
                    text = emoji
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                    gravity = Gravity.CENTER
                    background = if (emoji.isNotEmpty()) keyStateDrawable(KeyStyle.NORMAL, palette) else null
                    if (emoji.isNotEmpty()) {
                        setOnClickListener {
                            performKeyFeedback(this)
                            listener.onEmojiSelected(emoji)
                        }
                    }
                }
                row.addView(cell, LinearLayout.LayoutParams(0, dp(36), 1f).apply { if (c < 2) marginEnd = dp(3) })
            }
            listContainer.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (rIdx > 0) topMargin = dp(3)
            })
        }
        scroll.addView(listContainer)
        emojiPanel.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(220)))

        val bottomRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = LAYOUT_DIRECTION_LTR }
        val backKey = buildKeyView(KeySpec("emoji_bksp", "⌫", action = KeyAction.BACKSPACE, style = KeyStyle.SECONDARY), palette, false, true)
        val returnToKeys = TextView(context).apply {
            text = alphabetReturnLabel()
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = keyStateDrawable(KeyStyle.NORMAL, palette)
            setOnClickListener {
                performKeyFeedback(this)
                activeDrawer = ActiveDrawer.KEYS
                rebuildVisuals()
            }
        }
        val enterKey = buildKeyView(KeySpec("emoji_enter", "↵", action = KeyAction.ENTER, style = KeyStyle.ACCENT), palette, false, true)
        bottomRow.addView(backKey, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(3) })
        bottomRow.addView(returnToKeys, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(3) })
        bottomRow.addView(enterKey, LinearLayout.LayoutParams(0, dp(38), 1f))
        emojiPanel.addView(bottomRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) })
    }

    private fun rebuildClipboardPanel() {
        val palette = activePalette()
        clipboardPanel.removeAllViews()

        val header = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = TextView(context).apply {
            text = if (settings.language == KeyboardLanguage.ARABIC) "الحافظة" else "Clipboard"
            setTextColor(palette.handleColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(typeface, Typeface.BOLD)
        }
        val clearBtn = TextView(context).apply {
            text = if (settings.language == KeyboardLanguage.ARABIC) "مسح" else "Clear"
            setTextColor(palette.keySubText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dp(6), dp(2), dp(6), dp(2))
            setOnClickListener {
                performKeyFeedback(this)
                listener.onClearUnpinnedClips()
            }
        }
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(clearBtn)
        clipboardPanel.addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(5) })

        val scroll = ScrollView(context).apply { isVerticalScrollBarEnabled = false }
        val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        if (clipItems.isEmpty()) {
            val empty = TextView(context).apply {
                text = if (settings.language == KeyboardLanguage.ARABIC) {
                    "انسخ أي نص ليظهر هنا\n(اضغط مطوّلاً للتثبيت)"
                } else {
                    "Copy text to see it here\n(Long-press to pin)"
                }
                setTextColor(palette.keySubText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(28), dp(8), dp(28))
            }
            list.addView(empty)
        } else {
            clipItems.forEachIndexed { idx, item ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(8), dp(6), dp(6), dp(6))
                    background = roundedRect(palette.keyNormalBg, if (item.pinned) palette.handleColor else palette.panelStroke, dp(1), dp(9))
                    setOnClickListener { performKeyFeedback(this); listener.onPasteClip(item.text) }
                    setOnLongClickListener { performKeyFeedback(this); listener.onTogglePinClip(item.id); true }
                }
                val txt = TextView(context).apply {
                    text = if (item.pinned) "📌 ${item.text}" else item.text
                    setTextColor(palette.keyText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                }
                val del = TextView(context).apply {
                    text = "✕"
                    setTextColor(palette.keySubText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    setPadding(dp(6), dp(2), dp(2), dp(2))
                    setOnClickListener { performKeyFeedback(this); listener.onDeleteClip(item.id) }
                }
                row.addView(txt, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(del)
                list.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (idx > 0) topMargin = dp(4)
                })
            }
        }
        scroll.addView(list)
        clipboardPanel.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(220)))

        val backBtn = TextView(context).apply {
            text = if (settings.language == KeyboardLanguage.ARABIC) "العودة للوحة المفاتيح" else "Back to Keyboard"
            setTextColor(palette.accentText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = keyStateDrawable(KeyStyle.ACCENT, palette)
            setOnClickListener {
                performKeyFeedback(this)
                activeDrawer = ActiveDrawer.KEYS
                rebuildVisuals()
            }
        }
        clipboardPanel.addView(backBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36)).apply { topMargin = dp(5) })
    }

    private fun styleModeChip(chip: TextView, palette: KeyboardThemePalette, highlighted: Boolean, radius: Int) {
        val strokeColor = if (settings.keyShape == KeyShape.OUTLINED) palette.panelStroke else Color.TRANSPARENT
        val strokeWidth = if (settings.keyShape == KeyShape.OUTLINED) dp(1) else 0
        chip.background = roundedRect(
            fill = if (highlighted) palette.keyAccentBg else palette.keySecondaryBg,
            strokeColor = strokeColor,
            strokeWidthPx = strokeWidth,
            radiusPx = radius
        )
        chip.setTextColor(if (highlighted) palette.accentText else palette.keyText)
    }

    private fun rebuildKeysOnly() {
        keysContainer.removeAllViews()
        val palette = activePalette()
        val rows = KeyboardLayouts.buildRows(
            language = settings.language,
            mode = settings.layoutMode,
            symbolsActive = symbolsActive,
            shiftState = shiftState,
            arabicOrder = settings.arabicOrder,
            customKeys = settings.customKeys,
            symbolsPage = symbolsPage,
            useEasternArabicNumerals = settings.useEasternArabicNumerals
        )

        val isCompact = settings.layoutMode == LayoutMode.COMPACT_3X4 && !symbolsActive
        val baseHeight = settings.keyHeightDp.coerceIn(28, 46)
        val keyHeightDp = when {
            isCompact -> (baseHeight + 12).coerceAtMost(56)
            symbolsActive -> (baseHeight + 4).coerceAtMost(48)
            else -> baseHeight
        }
        // Fitts's Law thumb-zone ergonomics: action row is generously sized (>= 44dp)
        val actionHeightDp = (baseHeight + 8).coerceIn(44, 52)

        rows.forEachIndexed { rowIndex, rowKeys ->
            val isActionRow = rowIndex == rows.lastIndex
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = LAYOUT_DIRECTION_LTR
            }
            val rowLp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(if (isActionRow) actionHeightDp else keyHeightDp)
            ).apply {
                if (rowIndex > 0) topMargin = dp(if (isActionRow) 8 else 4)
            }

            rowKeys.forEachIndexed { colIndex, keySpec ->
                val keyView = buildKeyView(keySpec, palette, isCompact, isActionRow)
                val keyLp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    if (colIndex < rowKeys.lastIndex) marginEnd = dp(4)
                }
                rowLayout.addView(keyView, keyLp)
            }

            keysContainer.addView(rowLayout, rowLp)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildKeyView(
        keySpec: KeySpec,
        palette: KeyboardThemePalette,
        isCompact: Boolean,
        isActionRow: Boolean
    ): View {
        val isExpressiveEnter = keySpec.action == KeyAction.ENTER && settings.keyShape != KeyShape.SHARP
        val container = FrameLayout(context).apply {
            background = keyStateDrawable(keySpec.style, palette, forcePill = isExpressiveEnter)
            isClickable = true
            isFocusable = false
        }

        val textColor = if (keySpec.style == KeyStyle.ACCENT) palette.accentText else palette.keyText

        when (keySpec.action) {
            KeyAction.ENTER -> {
                val iconRes = when (enterIconType) {
                    EnterIconType.RETURN -> R.drawable.ic_key_enter
                    EnterIconType.SEARCH -> R.drawable.ic_key_search
                    EnterIconType.SEND -> R.drawable.ic_key_send
                    EnterIconType.DONE -> R.drawable.ic_key_done
                    EnterIconType.NEXT -> R.drawable.ic_key_next
                }
                container.addView(
                    ImageView(context).apply {
                        setImageResource(iconRes)
                        imageTintList = ColorStateList.valueOf(textColor)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        // Optical alignment for directional enter icon inside full-pill CTA
                        translationY = dp(1).toFloat()
                    },
                    LayoutParams(dp(21), dp(21), Gravity.CENTER)
                )
            }
            KeyAction.BACKSPACE -> {
                container.addView(
                    ImageView(context).apply {
                        setImageResource(R.drawable.ic_key_backspace)
                        imageTintList = ColorStateList.valueOf(textColor)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    },
                    LayoutParams(dp(19), dp(19), Gravity.CENTER)
                )
            }
            KeyAction.SHIFT -> {
                val shiftRes = when (shiftState) {
                    ShiftState.OFF -> R.drawable.ic_key_shift
                    ShiftState.ONCE -> R.drawable.ic_key_shift_on
                    ShiftState.CAPS_LOCK -> R.drawable.ic_key_caps
                }
                container.addView(
                    ImageView(context).apply {
                        setImageResource(shiftRes)
                        imageTintList = ColorStateList.valueOf(textColor)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    },
                    LayoutParams(dp(18), dp(18), Gravity.CENTER)
                )
            }
            else -> {
                val baseSp = settings.keyTextSizeSp.coerceIn(12, 22).toFloat()
                val mainTextSizeSp = when {
                    isActionRow && keySpec.action == KeyAction.SPACE -> (baseSp - 3.5f).coerceAtLeast(11f)
                    isCompact && keySpec.action == KeyAction.MULTI_TAP -> (baseSp - 2.5f).coerceAtLeast(11.5f)
                    keySpec.label.length > 2 -> (baseSp - 3.5f).coerceAtLeast(11f)
                    else -> baseSp
                }

                val useBold = settings.boldKeys || isActionRow || keySpec.style == KeyStyle.ACCENT
                val labelView = TextView(context).apply {
                    text = keySpec.label
                    setTextColor(textColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, mainTextSizeSp)
                    typeface = resolveKeyTypeface(useBold)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                }
                container.addView(labelView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER))
            }
        }

        if (settings.showSecondaryHints && !keySpec.subLabel.isNullOrEmpty() && keySpec.action != KeyAction.SHIFT) {
            val subView = TextView(context).apply {
                text = keySpec.subLabel
                setTextColor(palette.keySubText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f)
                typeface = resolveKeyTypeface(false)
                includeFontPadding = false
                setPadding(dp(3), dp(1), dp(3), 0)
            }
            container.addView(subView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END))
        }

        when {
            keySpec.action == KeyAction.BACKSPACE -> {
                var downX = 0f
                var swipedWord = false
                container.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.isPressed = true
                            animateKeySpring(v, pressed = true)
                            downX = event.rawX
                            swipedWord = false
                            dismissPopup()
                            performKeyFeedback(v)
                            startBackspaceRepeat(keySpec)
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (!swipedWord && (event.rawX - downX) <= -dp(26)) {
                                swipedWord = true
                                stopBackspaceRepeat()
                                performKeyFeedback(v)
                                listener.onDeleteWord()
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.isPressed = false
                            animateKeySpring(v, pressed = false)
                            val wasRepeating = backspaceRepeatFired
                            stopBackspaceRepeat()
                            if (!swipedWord && !wasRepeating) listener.onKeyPressed(keySpec)
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.isPressed = false
                            animateKeySpring(v, pressed = false)
                            stopBackspaceRepeat()
                            true
                        }
                        else -> false
                    }
                }
            }

            keySpec.action == KeyAction.SPACE -> {
                var downX = 0f
                var lastStepX = 0f
                var cursorSwiped = false
                val stepPx = dp(16).toFloat()
                container.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.isPressed = true
                            animateKeySpring(v, pressed = true)
                            downX = event.rawX
                            lastStepX = downX
                            cursorSwiped = false
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (!cursorSwiped && abs(event.rawX - downX) > dp(14)) cursorSwiped = true
                            if (cursorSwiped) {
                                val deltaPx = event.rawX - lastStepX
                                if (abs(deltaPx) >= stepPx) {
                                    val steps = (deltaPx / stepPx).toInt()
                                    if (steps != 0) {
                                        lastStepX += steps * stepPx
                                        listener.onMoveCursor(steps)
                                    }
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.isPressed = false
                            animateKeySpring(v, pressed = false)
                            if (!cursorSwiped) {
                                dismissPopup()
                                performKeyFeedback(v)
                                listener.onKeyPressed(keySpec)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.isPressed = false
                            animateKeySpring(v, pressed = false)
                            true
                        }
                        else -> false
                    }
                }
            }

            // Keys with secondary characters: supports BOTH Flick-Up (instant 1st secondary) AND Long-Press (picker)
            keySpec.longPressVariants.isNotEmpty() -> {
                var triggered = false
                var downY = 0f
                var longPressTask: Runnable? = null
                val flickThresholdPx = dp(22).toFloat()

                container.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.isPressed = true
                            animateKeySpring(v, pressed = true)
                            triggered = false
                            downY = event.rawY
                            val task = Runnable {
                                triggered = true
                                v.isPressed = false
                                animateKeySpring(v, pressed = false)
                                performKeyFeedback(v)
                                if (keySpec.longPressVariants.size == 1) {
                                    dismissPopup()
                                    val ch = keySpec.longPressVariants[0]
                                    showCommitFlash(v, ch)
                                    listener.onVariantSelected(ch)
                                } else {
                                    showVariantPopup(v, keySpec.longPressVariants)
                                }
                            }
                            longPressTask = task
                            handler.postDelayed(task, settings.longPressDelayMs.toLong())
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (!triggered && settings.flickUpEnabled && (event.rawY - downY) <= -flickThresholdPx) {
                                // Instant Flick-Up commits first secondary character without waiting!
                                triggered = true
                                longPressTask?.let { handler.removeCallbacks(it) }
                                longPressTask = null
                                v.isPressed = false
                                animateKeySpring(v, pressed = false)
                                dismissPopup()
                                performKeyFeedback(v)
                                val ch = keySpec.longPressVariants[0]
                                showCommitFlash(v, ch)
                                listener.onVariantSelected(ch)
                            } else if (!triggered) {
                                val inside = event.x >= 0 && event.x <= v.width && event.y >= 0 && event.y <= v.height
                                if (!inside) {
                                    longPressTask?.let { handler.removeCallbacks(it) }
                                    longPressTask = null
                                    v.isPressed = false
                                    animateKeySpring(v, pressed = false)
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            longPressTask?.let { handler.removeCallbacks(it) }
                            longPressTask = null
                            val wasPressed = v.isPressed
                            v.isPressed = false
                            animateKeySpring(v, pressed = false)
                            if (!triggered && wasPressed) {
                                dismissPopup()
                                performKeyFeedback(v)
                                listener.onKeyPressed(keySpec)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            longPressTask?.let { handler.removeCallbacks(it) }
                            longPressTask = null
                            v.isPressed = false
                            animateKeySpring(v, pressed = false)
                            true
                        }
                        else -> false
                    }
                }
            }

            else -> {
                container.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.isPressed = true
                            animateKeySpring(v, pressed = true)
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val inside = event.x >= 0 && event.x <= v.width && event.y >= 0 && event.y <= v.height
                            if (v.isPressed != inside) {
                                v.isPressed = inside
                                animateKeySpring(v, pressed = inside)
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            val wasPressed = v.isPressed
                            v.isPressed = false
                            animateKeySpring(v, pressed = false)
                            if (wasPressed) {
                                dismissPopup()
                                performKeyFeedback(v)
                                listener.onKeyPressed(keySpec)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.isPressed = false
                            animateKeySpring(v, pressed = false)
                            true
                        }
                        else -> false
                    }
                }
            }
        }

        return container
    }

    private fun animateKeySpring(view: View, pressed: Boolean) {
        if (!settings.expressiveAnimations) return
        view.animate().cancel()
        if (pressed) {
            view.animate()
                .scaleX(0.92f)
                .scaleY(0.92f)
                .setDuration(75L)
                .setInterpolator(null)
                .start()
        } else {
            view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(170L)
                .setInterpolator(springInterpolator)
                .start()
        }
    }

    private fun startBackspaceRepeat(keySpec: KeySpec) {
        stopBackspaceRepeat()
        backspaceRepeatFired = false
        val runnable = object : Runnable {
            override fun run() {
                backspaceRepeatFired = true
                listener.onKeyPressed(keySpec)
                handler.postDelayed(this, 65L)
            }
        }
        backspaceRepeatRunnable = runnable
        handler.postDelayed(runnable, 360L)
    }

    private fun stopBackspaceRepeat() {
        backspaceRepeatRunnable?.let { handler.removeCallbacks(it) }
        backspaceRepeatRunnable = null
    }

    private fun showCommitFlash(anchor: View, text: String) {
        flashHideRunnable?.let { handler.removeCallbacks(it) }
        val palette = activePalette()
        flashBadge.text = text
        flashBadge.setTextColor(palette.accentText)
        flashBadge.background = roundedRect(palette.keyAccentBg, palette.panelStroke, dp(1), dp(12))
        flashBadge.visibility = View.VISIBLE
        flashBadge.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST)
        )
        val anchorLoc = IntArray(2)
        val rootLoc = IntArray(2)
        anchor.getLocationInWindow(anchorLoc)
        getLocationInWindow(rootLoc)
        val x = (anchorLoc[0] - rootLoc[0]) + (anchor.width - flashBadge.measuredWidth) / 2f
        val y = ((anchorLoc[1] - rootLoc[1]) - flashBadge.measuredHeight - dp(6)).toFloat()
        val pt = FloatingPositioner.clamp(x, y, flashBadge.measuredWidth, flashBadge.measuredHeight, width, height, dp(4))
        flashBadge.x = pt.x
        flashBadge.y = pt.y
        val hide = Runnable { flashBadge.visibility = View.GONE }
        flashHideRunnable = hide
        handler.postDelayed(hide, 420L)
    }

    private fun showVariantPopup(anchor: View, variants: List<String>) {
        val palette = activePalette()
        popupOverlay.removeAllViews()
        popupOverlay.background = roundedRect(palette.popupBg, palette.handleColor, dp(1), dp(12))

        variants.chunked(KeyboardLayouts.COLUMNS).forEachIndexed { rIdx, rowChars ->
            val rowLayout = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = LAYOUT_DIRECTION_LTR }
            rowChars.forEachIndexed { cIdx, ch ->
                val btn = TextView(context).apply {
                    text = ch
                    setTextColor(palette.keyText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    typeface = resolveKeyTypeface(settings.boldKeys)
                    gravity = Gravity.CENTER
                    background = keyStateDrawable(KeyStyle.NORMAL, palette)
                    setOnClickListener { v ->
                        performKeyFeedback(v)
                        dismissPopup()
                        listener.onVariantSelected(ch)
                    }
                }
                rowLayout.addView(btn, LinearLayout.LayoutParams(dp(44), dp(36)).apply {
                    if (cIdx < rowChars.lastIndex) marginEnd = dp(4)
                })
            }
            popupOverlay.addView(rowLayout, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (rIdx > 0) topMargin = dp(4)
            })
        }

        popupOverlay.visibility = View.VISIBLE
        popupOverlay.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST)
        )

        val anchorLoc = IntArray(2)
        val rootLoc = IntArray(2)
        anchor.getLocationInWindow(anchorLoc)
        getLocationInWindow(rootLoc)

        val relX = (anchorLoc[0] - rootLoc[0]).toFloat()
        val relY = (anchorLoc[1] - rootLoc[1]).toFloat()

        val popupW = popupOverlay.measuredWidth
        val popupH = popupOverlay.measuredHeight
        val pt = FloatingPositioner.clamp(
            relX + (anchor.width - popupW) / 2f,
            relY - popupH - dp(8),
            popupW, popupH, width, height, dp(6)
        )
        popupOverlay.x = pt.x
        popupOverlay.y = pt.y
        popupOverlay.animate().cancel()
        popupOverlay.alpha = 0f
        popupOverlay.scaleX = 0.86f
        popupOverlay.scaleY = 0.86f
        popupOverlay.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(if (settings.expressiveAnimations) 160L else 90L)
            .setInterpolator(if (settings.expressiveAnimations) springInterpolator else null)
            .start()
        post { listener.onTouchableBoundsChanged() }
    }

    fun dismissPopup() {
        if (popupOverlay.visibility == View.VISIBLE) {
            popupOverlay.visibility = View.GONE
            listener.onTouchableBoundsChanged()
        }
    }

    private fun performKeyFeedback(view: View) {
        if (settings.soundEnabled) {
            runCatching { audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f) }
        }
        if (!settings.hapticEnabled) return

        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val strength = settings.hapticStrength.coerceIn(10, 100)
        val durationMs = (5L + (strength * 20L) / 100L)
        val amplitude = (40 + (strength * 215) / 100).coerceIn(1, 255)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(durationMs)
                }
            }
        }
    }

    private fun keyStateDrawable(
        style: KeyStyle,
        palette: KeyboardThemePalette,
        forcePill: Boolean = false
    ): StateListDrawable {
        val baseNormalColor = when (style) {
            KeyStyle.NORMAL -> palette.keyNormalBg
            KeyStyle.SECONDARY -> palette.keySecondaryBg
            KeyStyle.ACCENT -> palette.keyAccentBg
        }
        val normalColor = if (hasCustomPhotoBackground() && style != KeyStyle.ACCENT) {
            ColorUtils.setAlphaComponent(baseNormalColor, 195)
        } else {
            baseNormalColor
        }
        val pressedColor = if (style == KeyStyle.ACCENT) {
            ColorUtils.blendARGB(palette.keyAccentBg, palette.keyText, 0.16f)
        } else {
            palette.keyNormalPressed
        }
        val radius = if (forcePill) {
            dp(26)
        } else {
            when (settings.keyShape) {
                KeyShape.ROUNDED -> dp(12)
                KeyShape.PILL -> dp(24)
                KeyShape.SHARP -> dp(4)
                KeyShape.OUTLINED -> dp(12)
                KeyShape.TACTILE_3D -> dp(12)
            }
        }
        // Material 3 Expressive Shape Morphing: rounded keys morph toward pill on press
        val pressedRadius = if (settings.expressiveAnimations && !forcePill && settings.keyShape != KeyShape.SHARP) {
            (radius + dp(8)).coerceAtMost(dp(22))
        } else {
            radius
        }

        val normalDrawable: Drawable = when (settings.keyShape) {
            KeyShape.OUTLINED -> {
                val fill = if (style == KeyStyle.ACCENT) normalColor else ColorUtils.setAlphaComponent(normalColor, 95)
                val stroke = if (style == KeyStyle.ACCENT) palette.handleColor else palette.panelStroke
                roundedRect(fill, stroke, dp(1), radius)
            }
            KeyShape.TACTILE_3D -> {
                val shadowColor = ColorUtils.blendARGB(normalColor, Color.BLACK, 0.35f)
                val baseShadow = roundedRect(shadowColor, Color.TRANSPARENT, 0, radius)
                val topCap = roundedRect(normalColor, palette.panelStroke, dp(1), radius)
                LayerDrawable(arrayOf(baseShadow, topCap)).apply { setLayerInset(1, 0, 0, 0, dp(3)) }
            }
            else -> roundedRect(normalColor, Color.TRANSPARENT, 0, radius)
        }

        val pressedDrawable: Drawable = roundedRect(pressedColor, palette.handleColor, dp(1), pressedRadius)
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressedDrawable)
            addState(intArrayOf(), normalDrawable)
        }
    }

    private fun roundedRect(fill: Int, strokeColor: Int, strokeWidthPx: Int, radiusPx: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx.toFloat()
            setColor(fill)
            if (strokeWidthPx > 0 && strokeColor != Color.TRANSPARENT) {
                setStroke(strokeWidthPx, strokeColor)
            }
        }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()
}
