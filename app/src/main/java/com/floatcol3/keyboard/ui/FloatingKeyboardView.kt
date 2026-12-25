package com.floatcol3.keyboard.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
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
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.floatcol3.keyboard.R
import com.floatcol3.keyboard.engine.ClipboardStore
import com.floatcol3.keyboard.engine.FloatingPositioner
import com.floatcol3.keyboard.model.EmojiCatalog
import com.floatcol3.keyboard.model.EnterIconType
import com.floatcol3.keyboard.model.KeyAction
import com.floatcol3.keyboard.model.KeyShape
import com.floatcol3.keyboard.model.KeySpec
import com.floatcol3.keyboard.model.KeyStyle
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.KeyboardLayouts
import com.floatcol3.keyboard.model.KeyboardSettings
import com.floatcol3.keyboard.model.KeyboardThemePalette
import com.floatcol3.keyboard.model.LayoutMode
import com.floatcol3.keyboard.model.ShiftState
import kotlin.math.abs

/**
 * Draggable, resizable, floating vertical 3-column keyboard view rendered inside a
 * transparent full-screen overlay container. Supports:
 * - Direct 3xN and Compact 3x4 modes
 * - Optional 3-word suggestions strip & 3-column Emoji drawer
 * - Smart Clipboard drawer with pinned snippets
 * - Spacebar cursor-swipe & Backspace swipe-left word-delete gestures
 * - Live bottom-corner resize grip
 */
class FloatingKeyboardView(
    context: Context,
    private val listener: Listener
) : FrameLayout(context) {

    interface Listener {
        fun onKeyPressed(key: KeySpec)
        fun onVariantSelected(text: String)
        fun onLanguageToggled(newLanguage: KeyboardLanguage)
        fun onLayoutModeToggled(newMode: LayoutMode)
        fun onSuggestionClicked(word: String)
        fun onMoveCursor(delta: Int)
        fun onDeleteWord()
        fun onEmojiSelected(emoji: String)
        fun onPasteClip(text: String)
        fun onTogglePinClip(id: String)
        fun onDeleteClip(id: String)
        fun onClearUnpinnedClips()
        fun onPositionSaved(x: Float, y: Float)
        fun onSizeSaved(widthDp: Int, keyHeightDp: Int)
        fun onRequestHide()
        fun onTouchableBoundsChanged()
    }

    private enum class ActiveDrawer { KEYS, EMOJI, CLIPBOARD }

    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var settings: KeyboardSettings = KeyboardSettings()
    private var symbolsActive: Boolean = false
    private var shiftState: ShiftState = ShiftState.OFF
    private var enterIconType: EnterIconType = EnterIconType.RETURN
    private var isCollapsed: Boolean = false
    private var hasPositionedOnce: Boolean = false
    private var activeDrawer: ActiveDrawer = ActiveDrawer.KEYS
    private var selectedEmojiCategory: Int = 0
    private var suggestions: List<String> = emptyList()
    private var recentEmojis: List<String> = emptyList()
    private var clipItems: List<ClipboardStore.ClipItem> = emptyList()

    private val floatingPanel: LinearLayout
    private val headerBar: LinearLayout
    private val suggestionsBar: LinearLayout
    private val modeBar: LinearLayout
    private val keysContainer: LinearLayout
    private val emojiPanel: LinearLayout
    private val clipboardPanel: LinearLayout
    private val footerResizeRow: FrameLayout
    private val collapsedPill: TextView
    private val popupOverlay: LinearLayout
    private val flashBadge: TextView

    private lateinit var collapseBtn: TextView
    private lateinit var clipboardBtn: ImageView
    private lateinit var emojiBtn: ImageView
    private lateinit var closeBtn: TextView
    private lateinit var gripIndicator: View
    private lateinit var resizeIcon: ImageView

    private lateinit var langChipContainer: FrameLayout
    private lateinit var langGlobeIcon: ImageView
    private lateinit var langBadgeText: TextView
    private lateinit var modeChip: TextView
    private lateinit var symChip: TextView

    private var backspaceRepeatRunnable: Runnable? = null
    private var flashHideRunnable: Runnable? = null

    init {
        layoutDirection = LAYOUT_DIRECTION_LTR
        setBackgroundColor(Color.TRANSPARENT)
        clipChildren = false
        clipToPadding = false

        // 1. Floating vertical 3-column keyboard card
        floatingPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            elevation = dp(12).toFloat()
            setPadding(dp(6), dp(6), dp(6), dp(4))
            isClickable = true
            isFocusable = false
        }

        headerBar = buildHeaderBar()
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
        footerResizeRow = buildResizeFooter()

        floatingPanel.addView(
            headerBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        floatingPanel.addView(
            suggestionsBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(28)
            ).apply {
                topMargin = dp(4)
            }
        )
        floatingPanel.addView(
            modeBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(4)
                bottomMargin = dp(5)
            }
        )
        floatingPanel.addView(
            keysContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        floatingPanel.addView(
            emojiPanel,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        floatingPanel.addView(
            clipboardPanel,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        floatingPanel.addView(
            footerResizeRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(16)
            ).apply { topMargin = dp(2) }
        )

        addView(
            floatingPanel,
            LayoutParams(dp(settings.widthDp), LayoutParams.WRAP_CONTENT)
        )

        // 2. Collapsed floating pill (draggable mini button)
        collapsedPill = TextView(context).apply {
            text = "⌨  3×"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(10), dp(14), dp(10))
            elevation = dp(12).toFloat()
            visibility = View.GONE
        }
        setupCollapsedPillTouch()
        addView(
            collapsedPill,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        )

        // 3. Long-press 3-column variant picker popup
        popupOverlay = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            elevation = dp(16).toFloat()
            setPadding(dp(6), dp(6), dp(6), dp(6))
            visibility = View.GONE
            isClickable = true
        }
        addView(
            popupOverlay,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        )

        // 4. Visual feedback pill for single secondary character long-press commit
        flashBadge = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(5), dp(12), dp(5))
            elevation = dp(18).toFloat()
            visibility = View.GONE
        }
        addView(
            flashBadge,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        )

        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (!hasPositionedOnce && width > 0 && height > 0 && floatingPanel.width > 0) {
                hasPositionedOnce = true
                applyStoredOrDefaultPosition()
            } else if (width > 0 && height > 0) {
                clampActiveViewIntoBounds()
            }
            listener.onTouchableBoundsChanged()
        }
    }

    fun applySettings(newSettings: KeyboardSettings, forceReposition: Boolean = false) {
        val prevWidth = settings.widthDp
        val posReset = newSettings.posX < 0f && newSettings.posY < 0f &&
            (settings.posX >= 0f || settings.posY >= 0f)
        settings = newSettings

        if (!newSettings.emojiEnabled && activeDrawer == ActiveDrawer.EMOJI) {
            activeDrawer = ActiveDrawer.KEYS
        }

        if (prevWidth != newSettings.widthDp) {
            floatingPanel.layoutParams = (floatingPanel.layoutParams as LayoutParams).apply {
                width = dp(newSettings.widthDp)
            }
        }

        val alpha = (newSettings.opacityPercent / 100f).coerceIn(0.6f, 1.0f)
        floatingPanel.alpha = alpha
        collapsedPill.alpha = alpha

        rebuildVisuals()

        if ((forceReposition || posReset) && width > 0 && height > 0) {
            post {
                applyStoredOrDefaultPosition()
                listener.onTouchableBoundsChanged()
            }
        }
    }

    fun setSuggestions(words: List<String>) {
        suggestions = words.take(3)
        rebuildSuggestionsBar()
    }

    fun setClipboardItems(items: List<ClipboardStore.ClipItem>) {
        clipItems = items
        if (activeDrawer == ActiveDrawer.CLIPBOARD) {
            rebuildClipboardPanel()
        }
    }

    fun setRecentEmojis(emojis: List<String>) {
        recentEmojis = emojis
        if (activeDrawer == ActiveDrawer.EMOJI) {
            rebuildEmojiPanel()
        }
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
            dismissPopup()
            if (active) activeDrawer = ActiveDrawer.KEYS
            rebuildVisuals()
        }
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
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }

        collapseBtn = TextView(context).apply {
            text = "▾"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(2), dp(6), dp(2))
            setOnClickListener {
                performKeyFeedback(this)
                setCollapsed(true)
            }
        }

        clipboardBtn = ImageView(context).apply {
            setImageResource(R.drawable.ic_key_clipboard)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(4), dp(4), dp(4), dp(4))
            setOnClickListener {
                performKeyFeedback(this)
                dismissPopup()
                activeDrawer = if (activeDrawer == ActiveDrawer.CLIPBOARD) ActiveDrawer.KEYS else ActiveDrawer.CLIPBOARD
                rebuildVisuals()
                post {
                    clampActiveViewIntoBounds()
                    listener.onTouchableBoundsChanged()
                }
            }
        }

        // Center draggable handle
        val dragZone = FrameLayout(context).apply {
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }
        gripIndicator = View(context)
        dragZone.addView(gripIndicator, LayoutParams(dp(32), dp(4), Gravity.CENTER))

        var lastTapTime = 0L
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0f
        var startY = 0f
        var dragging = false

        dragZone.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dismissPopup()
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
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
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
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        val finalPt = if (settings.snapToEdges) {
                            FloatingPositioner.snapToEdge(
                                x = floatingPanel.x,
                                y = floatingPanel.y,
                                panelWidth = floatingPanel.width,
                                panelHeight = floatingPanel.height,
                                containerWidth = width,
                                containerHeight = height,
                                marginPx = dp(8),
                                snapThresholdPx = dp(44)
                            )
                        } else {
                            FloatingPositioner.clamp(
                                x = floatingPanel.x,
                                y = floatingPanel.y,
                                panelWidth = floatingPanel.width,
                                panelHeight = floatingPanel.height,
                                containerWidth = width,
                                containerHeight = height,
                                marginPx = dp(6)
                            )
                        }
                        floatingPanel.animate()
                            .x(finalPt.x)
                            .y(finalPt.y)
                            .setDuration(120L)
                            .withEndAction {
                                listener.onPositionSaved(finalPt.x, finalPt.y)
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

        emojiBtn = ImageView(context).apply {
            setImageResource(R.drawable.ic_key_emoji)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(4), dp(4), dp(4), dp(4))
            setOnClickListener {
                performKeyFeedback(this)
                dismissPopup()
                activeDrawer = if (activeDrawer == ActiveDrawer.EMOJI) ActiveDrawer.KEYS else ActiveDrawer.EMOJI
                rebuildVisuals()
                post {
                    clampActiveViewIntoBounds()
                    listener.onTouchableBoundsChanged()
                }
            }
        }

        closeBtn = TextView(context).apply {
            text = "✕"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(2), dp(6), dp(2))
            setOnClickListener {
                performKeyFeedback(this)
                dismissPopup()
                listener.onRequestHide()
            }
        }

        bar.addView(collapseBtn, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        bar.addView(clipboardBtn, LinearLayout.LayoutParams(dp(24), dp(24)))
        bar.addView(dragZone, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(emojiBtn, LinearLayout.LayoutParams(dp(24), dp(24)))
        bar.addView(closeBtn, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        return bar
    }

    /**
     * Live corner resize footer: drag horizontally to resize column width, vertically to resize key height.
     */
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
                val next = if (settings.language == KeyboardLanguage.ARABIC) {
                    KeyboardLanguage.ENGLISH
                } else {
                    KeyboardLanguage.ARABIC
                }
                settings = settings.copy(language = next)
                symbolsActive = false
                listener.onLanguageToggled(next)
                rebuildVisuals()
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
            val next = if (settings.layoutMode == LayoutMode.DIRECT_3COL) {
                LayoutMode.COMPACT_3X4
            } else {
                LayoutMode.DIRECT_3COL
            }
            settings = settings.copy(layoutMode = next)
            symbolsActive = false
            listener.onLayoutModeToggled(next)
            rebuildVisuals()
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
            rebuildVisuals()
            post {
                clampActiveViewIntoBounds()
                listener.onTouchableBoundsChanged()
            }
        }

        val lp = { marginEndDp: Int ->
            LinearLayout.LayoutParams(0, dp(30), 1f).apply {
                marginEnd = dp(marginEndDp)
            }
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
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        val pt = FloatingPositioner.clamp(
                            x = startX + dx,
                            y = startY + dy,
                            panelWidth = collapsedPill.width,
                            panelHeight = collapsedPill.height,
                            containerWidth = width,
                            containerHeight = height,
                            marginPx = dp(8)
                        )
                        collapsedPill.x = pt.x
                        collapsedPill.y = pt.y
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        val snapped = FloatingPositioner.snapToEdge(
                            x = collapsedPill.x,
                            y = collapsedPill.y,
                            panelWidth = collapsedPill.width,
                            panelHeight = collapsedPill.height,
                            containerWidth = width,
                            containerHeight = height,
                            marginPx = dp(8),
                            alwaysSnap = settings.snapToEdges
                        )
                        collapsedPill.animate()
                            .x(snapped.x)
                            .y(snapped.y)
                            .setDuration(120L)
                            .withEndAction { listener.onTouchableBoundsChanged() }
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

    private fun setCollapsed(collapsed: Boolean) {
        if (isCollapsed == collapsed) return
        dismissPopup()
        isCollapsed = collapsed
        if (collapsed) {
            collapsedPill.x = floatingPanel.x
            collapsedPill.y = floatingPanel.y
            floatingPanel.visibility = View.GONE
            collapsedPill.visibility = View.VISIBLE
            post {
                val clamped = FloatingPositioner.snapToEdge(
                    x = collapsedPill.x,
                    y = collapsedPill.y,
                    panelWidth = collapsedPill.width,
                    panelHeight = collapsedPill.height,
                    containerWidth = width,
                    containerHeight = height,
                    marginPx = dp(8),
                    alwaysSnap = settings.snapToEdges
                )
                collapsedPill.x = clamped.x
                collapsedPill.y = clamped.y
                listener.onTouchableBoundsChanged()
            }
        } else {
            collapsedPill.visibility = View.GONE
            floatingPanel.visibility = View.VISIBLE
            post {
                clampActiveViewIntoBounds()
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
                listener.onPositionSaved(targetX, floatingPanel.y)
                listener.onTouchableBoundsChanged()
            }
            .start()
    }

    private fun applyStoredOrDefaultPosition() {
        if (width <= 0 || height <= 0 || floatingPanel.width <= 0) return
        val margin = dp(8)
        val pt = if (settings.posX >= 0f && settings.posY >= 0f) {
            FloatingPositioner.clamp(
                x = settings.posX,
                y = settings.posY,
                panelWidth = floatingPanel.width,
                panelHeight = floatingPanel.height,
                containerWidth = width,
                containerHeight = height,
                marginPx = margin
            )
        } else {
            FloatingPositioner.defaultPosition(
                panelWidth = floatingPanel.width,
                panelHeight = floatingPanel.height,
                containerWidth = width,
                containerHeight = height,
                marginPx = margin
            )
        }
        floatingPanel.x = pt.x
        floatingPanel.y = pt.y
    }

    private fun clampActiveViewIntoBounds() {
        if (width <= 0 || height <= 0) return
        val active = if (isCollapsed) collapsedPill else floatingPanel
        if (active.width <= 0 || active.height <= 0) return
        val pt = FloatingPositioner.clamp(
            x = active.x,
            y = active.y,
            panelWidth = active.width,
            panelHeight = active.height,
            containerWidth = width,
            containerHeight = height,
            marginPx = dp(6)
        )
        active.x = pt.x
        active.y = pt.y
    }

    private fun rebuildVisuals() {
        val palette = settings.resolvePalette()

        floatingPanel.background = roundedRect(
            fill = palette.panelBg,
            strokeColor = palette.panelStroke,
            strokeWidthPx = dp(1),
            radiusPx = dp(18)
        )

        headerBar.background = roundedRect(
            fill = palette.headerBg,
            strokeColor = Color.TRANSPARENT,
            strokeWidthPx = 0,
            radiusPx = dp(12)
        )

        collapseBtn.setTextColor(palette.keySubText)
        closeBtn.setTextColor(palette.keySubText)
        clipboardBtn.imageTintList = ColorStateList.valueOf(
            if (activeDrawer == ActiveDrawer.CLIPBOARD) palette.handleColor else palette.keySubText
        )
        emojiBtn.visibility = if (settings.emojiEnabled) View.VISIBLE else View.GONE
        emojiBtn.imageTintList = ColorStateList.valueOf(
            if (activeDrawer == ActiveDrawer.EMOJI) palette.handleColor else palette.keySubText
        )
        gripIndicator.background = roundedRect(palette.handleColor, Color.TRANSPARENT, 0, dp(4))
        resizeIcon.imageTintList = ColorStateList.valueOf(palette.keySubText)

        collapsedPill.background = roundedRect(palette.panelBg, palette.handleColor, dp(2), dp(24))
        collapsedPill.setTextColor(palette.keyText)

        val chipRadius = when (settings.keyShape) {
            KeyShape.PILL -> dp(16)
            KeyShape.SHARP -> dp(4)
            else -> dp(8)
        }
        langChipContainer.background = keyStateDrawable(KeyStyle.SECONDARY, palette)
        langGlobeIcon.imageTintList = ColorStateList.valueOf(palette.keyText)
        langBadgeText.text = settings.language.badge
        langBadgeText.setTextColor(palette.keySubText)

        modeChip.text = if (settings.layoutMode == LayoutMode.DIRECT_3COL) "3×N" else "3×4"
        symChip.text = if (symbolsActive) {
            if (settings.language == KeyboardLanguage.ARABIC) "أبج" else "ABC"
        } else {
            "123"
        }

        styleModeChip(modeChip, palette, highlighted = settings.layoutMode == LayoutMode.COMPACT_3X4 && activeDrawer == ActiveDrawer.KEYS, radius = chipRadius)
        styleModeChip(symChip, palette, highlighted = symbolsActive && activeDrawer == ActiveDrawer.KEYS, radius = chipRadius)

        rebuildSuggestionsBar()

        keysContainer.visibility = if (activeDrawer == ActiveDrawer.KEYS) View.VISIBLE else View.GONE
        emojiPanel.visibility = if (activeDrawer == ActiveDrawer.EMOJI) View.VISIBLE else View.GONE
        clipboardPanel.visibility = if (activeDrawer == ActiveDrawer.CLIPBOARD) View.VISIBLE else View.GONE

        when (activeDrawer) {
            ActiveDrawer.KEYS -> rebuildKeysOnly()
            ActiveDrawer.EMOJI -> rebuildEmojiPanel()
            ActiveDrawer.CLIPBOARD -> rebuildClipboardPanel()
        }
    }

    private fun rebuildSuggestionsBar() {
        val show = settings.suggestionsEnabled && activeDrawer == ActiveDrawer.KEYS && suggestions.isNotEmpty()
        suggestionsBar.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) return

        val palette = settings.resolvePalette()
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

    private fun rebuildEmojiPanel() {
        val palette = settings.resolvePalette()
        emojiPanel.removeAllViews()

        // 3-column category tabs
        val tabsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
        }
        EmojiCatalog.categories.forEachIndexed { idx, cat ->
            val tab = TextView(context).apply {
                text = cat.icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
                background = roundedRect(
                    fill = if (idx == selectedEmojiCategory) palette.keyAccentBg else palette.keySecondaryBg,
                    strokeColor = Color.TRANSPARENT,
                    strokeWidthPx = 0,
                    radiusPx = dp(8)
                )
                setOnClickListener {
                    performKeyFeedback(this)
                    selectedEmojiCategory = idx
                    rebuildEmojiPanel()
                }
            }
            val lp = LinearLayout.LayoutParams(0, dp(30), 1f).apply {
                if (idx < EmojiCatalog.categories.lastIndex) marginEnd = dp(3)
            }
            tabsRow.addView(tab, lp)
        }
        emojiPanel.addView(
            tabsRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(5)
            }
        )

        // Scrollable 3-column emoji grid
        val scroll = ScrollView(context).apply { isVerticalScrollBarEnabled = false }
        val listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
        }

        val emojisToShow = buildList {
            if (selectedEmojiCategory == 0 && recentEmojis.isNotEmpty()) {
                addAll(recentEmojis.take(6))
            }
            addAll(EmojiCatalog.categories[selectedEmojiCategory].emojis)
        }.distinct()

        emojisToShow.chunked(3).forEachIndexed { rIdx, chunk ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = LAYOUT_DIRECTION_LTR
            }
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
                val lp = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                    if (c < 2) marginEnd = dp(3)
                }
                row.addView(cell, lp)
            }
            listContainer.addView(
                row,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (rIdx > 0) topMargin = dp(3)
                }
            )
        }
        scroll.addView(listContainer)
        emojiPanel.addView(
            scroll,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(220))
        )

        // Bottom 3-column bar: [Backspace] [Keys] [Enter]
        val bottomRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
        }
        val backKey = buildKeyView(
            KeySpec("emoji_bksp", "⌫", action = KeyAction.BACKSPACE, style = KeyStyle.SECONDARY),
            palette,
            isCompact = false,
            isActionRow = true
        )
        val returnToKeys = TextView(context).apply {
            text = if (settings.language == KeyboardLanguage.ARABIC) "أبج" else "ABC"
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
        val enterKey = buildKeyView(
            KeySpec("emoji_enter", "↵", action = KeyAction.ENTER, style = KeyStyle.ACCENT),
            palette,
            isCompact = false,
            isActionRow = true
        )
        bottomRow.addView(backKey, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(3) })
        bottomRow.addView(returnToKeys, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(3) })
        bottomRow.addView(enterKey, LinearLayout.LayoutParams(0, dp(38), 1f))
        emojiPanel.addView(
            bottomRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(5)
            }
        )
    }

    private fun rebuildClipboardPanel() {
        val palette = settings.resolvePalette()
        clipboardPanel.removeAllViews()

        // Top bar: title + Clear unpinned
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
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
        clipboardPanel.addView(
            header,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(5)
            }
        )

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
                    background = roundedRect(
                        fill = palette.keyNormalBg,
                        strokeColor = if (item.pinned) palette.handleColor else palette.panelStroke,
                        strokeWidthPx = dp(1),
                        radiusPx = dp(9)
                    )
                    setOnClickListener {
                        performKeyFeedback(this)
                        listener.onPasteClip(item.text)
                    }
                    setOnLongClickListener {
                        performKeyFeedback(this)
                        listener.onTogglePinClip(item.id)
                        true
                    }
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
                    setOnClickListener {
                        performKeyFeedback(this)
                        listener.onDeleteClip(item.id)
                    }
                }
                row.addView(txt, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(del)
                list.addView(
                    row,
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        if (idx > 0) topMargin = dp(4)
                    }
                )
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
        clipboardPanel.addView(
            backBtn,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36)).apply { topMargin = dp(5) }
        )
    }

    private fun styleModeChip(
        chip: TextView,
        palette: KeyboardThemePalette,
        highlighted: Boolean,
        radius: Int
    ) {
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
        val palette = settings.resolvePalette()
        val rows = KeyboardLayouts.buildRows(
            language = settings.language,
            mode = settings.layoutMode,
            symbolsActive = symbolsActive,
            shiftState = shiftState,
            arabicOrder = settings.arabicOrder,
            customKeys = settings.customKeys
        )

        val isCompact = settings.layoutMode == LayoutMode.COMPACT_3X4 && !symbolsActive
        val baseHeight = settings.keyHeightDp.coerceIn(28, 46)
        val keyHeightDp = when {
            isCompact -> (baseHeight + 12).coerceAtMost(56)
            symbolsActive -> (baseHeight + 3).coerceAtMost(48)
            else -> baseHeight
        }
        val actionHeightDp = (baseHeight + 6).coerceIn(38, 48)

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
                if (rowIndex > 0) topMargin = dp(if (isActionRow) 5 else 3)
            }

            rowKeys.forEachIndexed { colIndex, keySpec ->
                val keyView = buildKeyView(keySpec, palette, isCompact, isActionRow)
                val keyLp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    if (colIndex < rowKeys.lastIndex) marginEnd = dp(3)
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
        val container = FrameLayout(context).apply {
            background = keyStateDrawable(keySpec.style, palette)
            isClickable = true
            isFocusable = false
        }

        val textColor = if (keySpec.style == KeyStyle.ACCENT) palette.accentText else palette.keyText

        // Crisp vector icons for Enter, Backspace, and Shift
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
                    },
                    LayoutParams(dp(20), dp(20), Gravity.CENTER)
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
                    setTypeface(typeface, if (useBold) Typeface.BOLD else Typeface.NORMAL)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                }
                container.addView(
                    labelView,
                    LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER)
                )
            }
        }

        if (!keySpec.subLabel.isNullOrEmpty() && keySpec.action != KeyAction.SHIFT) {
            val subView = TextView(context).apply {
                text = keySpec.subLabel
                setTextColor(palette.keySubText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f)
                includeFontPadding = false
                setPadding(dp(3), dp(1), dp(3), 0)
            }
            container.addView(
                subView,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END)
            )
        }

        // Touch & Gesture handling
        when {
            // Backspace: tap = char delete, hold = repeat delete, swipe left = delete whole word
            keySpec.action == KeyAction.BACKSPACE -> {
                var downX = 0f
                var swipedWord = false
                container.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.isPressed = true
                            downX = event.rawX
                            swipedWord = false
                            dismissPopup()
                            performKeyFeedback(v)
                            startBackspaceRepeat(keySpec)
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = event.rawX - downX
                            if (!swipedWord && dx <= -dp(26)) {
                                swipedWord = true
                                stopBackspaceRepeat()
                                performKeyFeedback(v)
                                listener.onDeleteWord()
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.isPressed = false
                            val wasRepeating = backspaceRepeatFired
                            stopBackspaceRepeat()
                            if (!swipedWord && !wasRepeating) {
                                listener.onKeyPressed(keySpec)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.isPressed = false
                            stopBackspaceRepeat()
                            true
                        }
                        else -> false
                    }
                }
            }

            // Spacebar: tap = space, horizontal swipe = precision cursor movement
            keySpec.action == KeyAction.SPACE -> {
                var downX = 0f
                var lastStepX = 0f
                var cursorSwiped = false
                val stepPx = dp(16).toFloat()
                container.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.isPressed = true
                            downX = event.rawX
                            lastStepX = downX
                            cursorSwiped = false
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val totalDx = event.rawX - downX
                            if (!cursorSwiped && abs(totalDx) > dp(14)) {
                                cursorSwiped = true
                            }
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
                            if (!cursorSwiped) {
                                dismissPopup()
                                performKeyFeedback(v)
                                listener.onKeyPressed(keySpec)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.isPressed = false
                            true
                        }
                        else -> false
                    }
                }
            }

            // Keys with secondary long-press characters
            keySpec.longPressVariants.isNotEmpty() -> {
                var longPressTriggered = false
                var longPressTask: Runnable? = null
                container.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.isPressed = true
                            longPressTriggered = false
                            val task = Runnable {
                                longPressTriggered = true
                                v.isPressed = false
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
                            val inside = event.x >= 0 && event.x <= v.width && event.y >= 0 && event.y <= v.height
                            if (!inside && !longPressTriggered) {
                                longPressTask?.let { handler.removeCallbacks(it) }
                                longPressTask = null
                                v.isPressed = false
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            longPressTask?.let { handler.removeCallbacks(it) }
                            longPressTask = null
                            val wasPressed = v.isPressed
                            v.isPressed = false
                            if (!longPressTriggered && wasPressed) {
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
                            true
                        }
                        else -> false
                    }
                }
            }

            else -> {
                container.setOnClickListener { v ->
                    dismissPopup()
                    performKeyFeedback(v)
                    listener.onKeyPressed(keySpec)
                }
            }
        }

        return container
    }

    private var backspaceRepeatFired = false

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
        val palette = settings.resolvePalette()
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
        val palette = settings.resolvePalette()
        popupOverlay.removeAllViews()
        popupOverlay.background = roundedRect(
            fill = palette.popupBg,
            strokeColor = palette.handleColor,
            strokeWidthPx = dp(1),
            radiusPx = dp(12)
        )

        val chunks = variants.chunked(KeyboardLayouts.COLUMNS)
        chunks.forEachIndexed { rIdx, rowChars ->
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = LAYOUT_DIRECTION_LTR
            }
            rowChars.forEachIndexed { cIdx, ch ->
                val btn = TextView(context).apply {
                    text = ch
                    setTextColor(palette.keyText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    gravity = Gravity.CENTER
                    background = keyStateDrawable(KeyStyle.NORMAL, palette)
                    setOnClickListener { v ->
                        performKeyFeedback(v)
                        dismissPopup()
                        listener.onVariantSelected(ch)
                    }
                }
                val lp = LinearLayout.LayoutParams(dp(44), dp(36)).apply {
                    if (cIdx < rowChars.lastIndex) marginEnd = dp(4)
                }
                rowLayout.addView(btn, lp)
            }
            val rowLp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                if (rIdx > 0) topMargin = dp(4)
            }
            popupOverlay.addView(rowLayout, rowLp)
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
        val targetX = relX + (anchor.width - popupW) / 2f
        val targetY = relY - popupH - dp(8)

        val pt = FloatingPositioner.clamp(
            x = targetX,
            y = targetY,
            panelWidth = popupW,
            panelHeight = popupH,
            containerWidth = width,
            containerHeight = height,
            marginPx = dp(6)
        )
        popupOverlay.x = pt.x
        popupOverlay.y = pt.y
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

    private fun keyStateDrawable(style: KeyStyle, palette: KeyboardThemePalette): StateListDrawable {
        val normalColor = when (style) {
            KeyStyle.NORMAL -> palette.keyNormalBg
            KeyStyle.SECONDARY -> palette.keySecondaryBg
            KeyStyle.ACCENT -> palette.keyAccentBg
        }
        val pressedColor = if (style == KeyStyle.ACCENT) palette.handleColor else palette.keyNormalPressed
        val radius = when (settings.keyShape) {
            KeyShape.ROUNDED -> dp(9)
            KeyShape.PILL -> dp(24)
            KeyShape.SHARP -> dp(3)
            KeyShape.OUTLINED -> dp(10)
            KeyShape.TACTILE_3D -> dp(9)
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
                LayerDrawable(arrayOf(baseShadow, topCap)).apply {
                    setLayerInset(1, 0, 0, 0, dp(3))
                }
            }
            else -> roundedRect(normalColor, Color.TRANSPARENT, 0, radius)
        }

        val pressedDrawable: Drawable = roundedRect(pressedColor, palette.handleColor, dp(1), radius)

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressedDrawable)
            addState(intArrayOf(), normalDrawable)
        }
    }

    private fun roundedRect(
        fill: Int,
        strokeColor: Int,
        strokeWidthPx: Int,
        radiusPx: Int
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusPx.toFloat()
        setColor(fill)
        if (strokeWidthPx > 0 && strokeColor != Color.TRANSPARENT) {
            setStroke(strokeWidthPx, strokeColor)
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
}
