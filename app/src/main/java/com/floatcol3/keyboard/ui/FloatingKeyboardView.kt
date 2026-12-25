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
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.floatcol3.keyboard.R
import com.floatcol3.keyboard.engine.FloatingPositioner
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
 * Draggable, floating, vertical 3-column keyboard view rendered inside a transparent
 * full-screen overlay container. Touches outside the active floating card pass through
 * to the app underneath via InputMethodService.onComputeInsets.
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
        fun onPositionSaved(x: Float, y: Float)
        fun onRequestHide()
        fun onTouchableBoundsChanged()
    }

    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var settings: KeyboardSettings = KeyboardSettings()
    private var symbolsActive: Boolean = false
    private var shiftState: ShiftState = ShiftState.OFF
    private var enterIconType: EnterIconType = EnterIconType.RETURN
    private var isCollapsed: Boolean = false
    private var hasPositionedOnce: Boolean = false

    private val floatingPanel: LinearLayout
    private val headerBar: LinearLayout
    private val modeBar: LinearLayout
    private val keysContainer: LinearLayout
    private val collapsedPill: TextView
    private val popupOverlay: LinearLayout

    private lateinit var langChipContainer: FrameLayout
    private lateinit var langGlobeIcon: ImageView
    private lateinit var langBadgeText: TextView
    private lateinit var modeChip: TextView
    private lateinit var symChip: TextView
    private lateinit var gripIndicator: View

    private var backspaceRepeatRunnable: Runnable? = null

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
            setPadding(dp(6), dp(6), dp(6), dp(8))
            isClickable = true
            isFocusable = false
        }

        headerBar = buildHeaderBar()
        modeBar = buildModeBar()
        keysContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR
        }

        floatingPanel.addView(
            headerBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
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

    /**
     * Returns window-space Rects of all visible floating components so
     * InputMethodService.onComputeInsets can pass all outside touches through.
     */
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
            setPadding(dp(4), dp(3), dp(4), dp(3))
        }

        // Left button: collapse into floating pill
        val collapseBtn = TextView(context).apply {
            text = "▾"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(2), dp(8), dp(2))
            setOnClickListener {
                performHaptic(this)
                setCollapsed(true)
            }
        }

        // Center draggable handle area
        val dragZone = FrameLayout(context).apply {
            setPadding(dp(6), dp(8), dp(6), dp(8))
        }
        gripIndicator = View(context)
        dragZone.addView(
            gripIndicator,
            LayoutParams(dp(38), dp(4), Gravity.CENTER)
        )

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
                        // Double-tap on handle toggles left/right dock edge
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

        // Right button: close/hide IME
        val closeBtn = TextView(context).apply {
            text = "✕"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(2), dp(8), dp(2))
            setOnClickListener {
                performHaptic(this)
                dismissPopup()
                listener.onRequestHide()
            }
        }

        bar.addView(collapseBtn, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        bar.addView(dragZone, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(closeBtn, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        bar.tag = Pair(collapseBtn, closeBtn)
        return bar
    }

    /**
     * 3-column quick mode strip: [Globe Language Switch] [Grid 3×N / 3×4] [123 / ABC]
     */
    private fun buildModeBar(): LinearLayout {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER
        }

        // Column 1: Globe icon language switcher
        langChipContainer = FrameLayout(context).apply {
            isClickable = true
            isFocusable = false
            setOnClickListener {
                performHaptic(it)
                dismissPopup()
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
        langChipContainer.addView(
            langGlobeIcon,
            LayoutParams(dp(18), dp(18), Gravity.CENTER)
        )
        langChipContainer.addView(
            langBadgeText,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END)
        )

        // Column 2: 3xN / 3x4 toggle
        modeChip = createModeChip {
            performHaptic(it)
            dismissPopup()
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

        // Column 3: 123 / ABC toggle
        symChip = createModeChip {
            performHaptic(it)
            dismissPopup()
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
                        performHaptic(v)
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
        val palette = settings.theme.palette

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

        @Suppress("UNCHECKED_CAST")
        val headerButtons = headerBar.tag as Pair<TextView, TextView>
        headerButtons.first.setTextColor(palette.keySubText)
        headerButtons.second.setTextColor(palette.keySubText)

        gripIndicator.background = roundedRect(
            fill = palette.handleColor,
            strokeColor = Color.TRANSPARENT,
            strokeWidthPx = 0,
            radiusPx = dp(4)
        )

        collapsedPill.background = roundedRect(
            fill = palette.panelBg,
            strokeColor = palette.handleColor,
            strokeWidthPx = dp(2),
            radiusPx = dp(24)
        )
        collapsedPill.setTextColor(palette.keyText)

        // Update Globe language switcher button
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

        styleModeChip(modeChip, palette, highlighted = settings.layoutMode == LayoutMode.COMPACT_3X4, radius = chipRadius)
        styleModeChip(symChip, palette, highlighted = symbolsActive, radius = chipRadius)

        rebuildKeysOnly()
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
        val palette = settings.theme.palette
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
                val keyLp = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                ).apply {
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

        // Render crisp vector icons for Enter and Backspace so they never distort or mirror!
        if (keySpec.action == KeyAction.ENTER) {
            val iconRes = when (enterIconType) {
                EnterIconType.RETURN -> R.drawable.ic_key_enter
                EnterIconType.SEARCH -> R.drawable.ic_key_search
                EnterIconType.SEND -> R.drawable.ic_key_send
                EnterIconType.DONE -> R.drawable.ic_key_done
                EnterIconType.NEXT -> R.drawable.ic_key_next
            }
            val iconView = ImageView(context).apply {
                setImageResource(iconRes)
                imageTintList = ColorStateList.valueOf(textColor)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            container.addView(
                iconView,
                LayoutParams(dp(20), dp(20), Gravity.CENTER)
            )
        } else if (keySpec.action == KeyAction.BACKSPACE) {
            val iconView = ImageView(context).apply {
                setImageResource(R.drawable.ic_key_backspace)
                imageTintList = ColorStateList.valueOf(textColor)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            container.addView(
                iconView,
                LayoutParams(dp(19), dp(19), Gravity.CENTER)
            )
        } else {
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

        if (!keySpec.subLabel.isNullOrEmpty()) {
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

        // Hold-to-repeat for Backspace
        if (keySpec.action == KeyAction.BACKSPACE) {
            container.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        dismissPopup()
                        performHaptic(v)
                        listener.onKeyPressed(keySpec)
                        startBackspaceRepeat(keySpec)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        stopBackspaceRepeat()
                        true
                    }
                    else -> false
                }
            }
        } else if (keySpec.longPressVariants.isNotEmpty()) {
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
                            performHaptic(v)
                            if (keySpec.longPressVariants.size == 1) {
                                dismissPopup()
                                listener.onVariantSelected(keySpec.longPressVariants[0])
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
                            performHaptic(v)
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
        } else {
            container.setOnClickListener { v ->
                dismissPopup()
                performHaptic(v)
                listener.onKeyPressed(keySpec)
            }
        }

        return container
    }

    private fun startBackspaceRepeat(keySpec: KeySpec) {
        stopBackspaceRepeat()
        val runnable = object : Runnable {
            override fun run() {
                listener.onKeyPressed(keySpec)
                handler.postDelayed(this, 65L)
            }
        }
        backspaceRepeatRunnable = runnable
        handler.postDelayed(runnable, 380L)
    }

    private fun stopBackspaceRepeat() {
        backspaceRepeatRunnable?.let { handler.removeCallbacks(it) }
        backspaceRepeatRunnable = null
    }

    private fun showVariantPopup(anchor: View, variants: List<String>) {
        val palette = settings.theme.palette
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
                        performHaptic(v)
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

    private fun performHaptic(view: View) {
        if (!settings.hapticEnabled) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(10L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(10L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(10L)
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
                val fill = if (style == KeyStyle.ACCENT) {
                    normalColor
                } else {
                    ColorUtils.setAlphaComponent(normalColor, 95)
                }
                val stroke = if (style == KeyStyle.ACCENT) palette.handleColor else palette.panelStroke
                roundedRect(fill, stroke, dp(1), radius)
            }
            KeyShape.TACTILE_3D -> {
                val shadowColor = ColorUtils.blendARGB(normalColor, Color.BLACK, 0.42f)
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
