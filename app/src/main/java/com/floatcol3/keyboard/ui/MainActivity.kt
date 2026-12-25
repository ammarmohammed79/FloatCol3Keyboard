package com.floatcol3.keyboard.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.floatcol3.keyboard.R
import com.floatcol3.keyboard.data.KeyboardPreferences
import com.floatcol3.keyboard.databinding.ActivityMainBinding
import com.floatcol3.keyboard.model.ArabicOrder
import com.floatcol3.keyboard.model.CustomKeyOverride
import com.floatcol3.keyboard.model.KeyAction
import com.floatcol3.keyboard.model.KeyShape
import com.floatcol3.keyboard.model.KeySpec
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.KeyboardLayouts
import com.floatcol3.keyboard.model.KeyboardTheme
import com.floatcol3.keyboard.model.LayoutMode
import com.floatcol3.keyboard.model.ShiftState
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var preferences: KeyboardPreferences

    private var editorLang: KeyboardLanguage = KeyboardLanguage.ARABIC
    private var editorSymbols: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        preferences = KeyboardPreferences(this)
        setupButtons()
        bindSettings()
        setupKeyEditor()
    }

    override fun onResume() {
        super.onResume()
        refreshImeStatus()
        renderKeyEditorGrid()
    }

    private fun setupButtons() {
        binding.btnEnableIme.setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        binding.btnSelectIme.setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        binding.btnResetPosition.setOnClickListener {
            preferences.resetPosition()
            Toast.makeText(this, R.string.pos_reset_done, Toast.LENGTH_SHORT).show()
        }

        binding.btnResetCustomKeys.setOnClickListener {
            preferences.resetAllCustomKeys()
            renderKeyEditorGrid()
            Toast.makeText(this, R.string.editor_reset_all_done, Toast.LENGTH_SHORT).show()
        }
    }

    private fun bindSettings() {
        val current = preferences.load()

        // 10 Themes
        val themeChipId = when (current.theme) {
            KeyboardTheme.SLATE -> R.id.chipSlate
            KeyboardTheme.AMOLED -> R.id.chipAmoled
            KeyboardTheme.MIDNIGHT -> R.id.chipMidnight
            KeyboardTheme.EMERALD -> R.id.chipEmerald
            KeyboardTheme.ROSE -> R.id.chipRose
            KeyboardTheme.AMBER -> R.id.chipAmber
            KeyboardTheme.PURPLE -> R.id.chipPurple
            KeyboardTheme.CYBER -> R.id.chipCyber
            KeyboardTheme.LIGHT -> R.id.chipLight
            KeyboardTheme.OCEAN -> R.id.chipOcean
        }
        binding.cgTheme.check(themeChipId)
        binding.cgTheme.setOnCheckedStateChangeListener { _, checkedIds ->
            val theme = when (checkedIds.firstOrNull()) {
                R.id.chipAmoled -> KeyboardTheme.AMOLED
                R.id.chipMidnight -> KeyboardTheme.MIDNIGHT
                R.id.chipEmerald -> KeyboardTheme.EMERALD
                R.id.chipRose -> KeyboardTheme.ROSE
                R.id.chipAmber -> KeyboardTheme.AMBER
                R.id.chipPurple -> KeyboardTheme.PURPLE
                R.id.chipCyber -> KeyboardTheme.CYBER
                R.id.chipLight -> KeyboardTheme.LIGHT
                R.id.chipOcean -> KeyboardTheme.OCEAN
                else -> KeyboardTheme.SLATE
            }
            preferences.saveTheme(theme)
            renderKeyEditorGrid()
        }

        // 5 Key Shapes
        val shapeChipId = when (current.keyShape) {
            KeyShape.ROUNDED -> R.id.chipShapeRounded
            KeyShape.PILL -> R.id.chipShapePill
            KeyShape.SHARP -> R.id.chipShapeSharp
            KeyShape.OUTLINED -> R.id.chipShapeOutlined
            KeyShape.TACTILE_3D -> R.id.chipShape3D
        }
        binding.cgKeyShape.check(shapeChipId)
        binding.cgKeyShape.setOnCheckedStateChangeListener { _, checkedIds ->
            val shape = when (checkedIds.firstOrNull()) {
                R.id.chipShapePill -> KeyShape.PILL
                R.id.chipShapeSharp -> KeyShape.SHARP
                R.id.chipShapeOutlined -> KeyShape.OUTLINED
                R.id.chipShape3D -> KeyShape.TACTILE_3D
                else -> KeyShape.ROUNDED
            }
            preferences.saveKeyShape(shape)
            renderKeyEditorGrid()
        }

        // Layout Mode
        if (current.layoutMode == LayoutMode.DIRECT_3COL) {
            binding.rbDirectMode.isChecked = true
        } else {
            binding.rbCompactMode.isChecked = true
        }
        binding.rgLayoutMode.setOnCheckedChangeListener { _, checkedId ->
            val mode = if (checkedId == R.id.rbCompactMode) {
                LayoutMode.COMPACT_3X4
            } else {
                LayoutMode.DIRECT_3COL
            }
            preferences.saveLayoutMode(mode)
            renderKeyEditorGrid()
        }

        // Arabic Letter Order
        if (current.arabicOrder == ArabicOrder.FREQUENCY) {
            binding.rbOrderFreq.isChecked = true
        } else {
            binding.rbOrderAlpha.isChecked = true
        }
        binding.rgArabicOrder.setOnCheckedChangeListener { _, checkedId ->
            val order = if (checkedId == R.id.rbOrderFreq) {
                ArabicOrder.FREQUENCY
            } else {
                ArabicOrder.ALPHABETICAL
            }
            preferences.saveArabicOrder(order)
            renderKeyEditorGrid()
        }

        // Column Width (156dp .. 248dp -> SeekBar 0..92)
        binding.sbWidth.progress = (current.widthDp - MIN_WIDTH_DP).coerceIn(0, 92)
        binding.tvWidthValue.text = "${current.widthDp} dp"
        binding.sbWidth.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val widthDp = MIN_WIDTH_DP + progress
            binding.tvWidthValue.text = "$widthDp dp"
            if (fromUser) preferences.saveWidthDp(widthDp)
        })

        // Key Height (28dp .. 46dp -> SeekBar 0..18)
        binding.sbKeyHeight.progress = (current.keyHeightDp - MIN_KEY_HEIGHT_DP).coerceIn(0, 18)
        binding.tvKeyHeightValue.text = "${current.keyHeightDp} dp"
        binding.sbKeyHeight.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val h = MIN_KEY_HEIGHT_DP + progress
            binding.tvKeyHeightValue.text = "$h dp"
            if (fromUser) preferences.saveKeyHeightDp(h)
        })

        // Key Font Size (12sp .. 22sp -> SeekBar 0..10)
        binding.sbKeyFont.progress = (current.keyTextSizeSp - MIN_KEY_FONT_SP).coerceIn(0, 10)
        binding.tvKeyFontValue.text = "${current.keyTextSizeSp} sp"
        binding.sbKeyFont.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val sp = MIN_KEY_FONT_SP + progress
            binding.tvKeyFontValue.text = "$sp sp"
            if (fromUser) {
                preferences.saveKeyTextSizeSp(sp)
                renderKeyEditorGrid()
            }
        })

        // Opacity (60% .. 100% -> SeekBar 0..40)
        binding.sbOpacity.progress = (current.opacityPercent - MIN_OPACITY).coerceIn(0, 40)
        binding.tvOpacityValue.text = "${current.opacityPercent}%"
        binding.sbOpacity.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val opacity = MIN_OPACITY + progress
            binding.tvOpacityValue.text = "$opacity%"
            if (fromUser) preferences.saveOpacityPercent(opacity)
        })

        // Long-Press Delay (200ms .. 650ms -> SeekBar 0..45 in 10ms steps)
        binding.sbLongPress.progress = ((current.longPressDelayMs - MIN_LONG_PRESS_MS) / 10).coerceIn(0, 45)
        binding.tvLongPressValue.text = "${current.longPressDelayMs} ms"
        binding.sbLongPress.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val delayMs = MIN_LONG_PRESS_MS + progress * 10
            binding.tvLongPressValue.text = "$delayMs ms"
            if (fromUser) preferences.saveLongPressDelayMs(delayMs)
        })

        // Switches
        binding.swBoldKeys.isChecked = current.boldKeys
        binding.swBoldKeys.setOnCheckedChangeListener { _, isChecked ->
            preferences.saveBoldKeys(isChecked)
            renderKeyEditorGrid()
        }

        binding.swHaptic.isChecked = current.hapticEnabled
        binding.swHaptic.setOnCheckedChangeListener { _, isChecked ->
            preferences.saveHapticEnabled(isChecked)
        }

        binding.swSnap.isChecked = current.snapToEdges
        binding.swSnap.setOnCheckedChangeListener { _, isChecked ->
            preferences.saveSnapToEdges(isChecked)
        }
    }

    private fun setupKeyEditor() {
        binding.cgEditorPage.setOnCheckedStateChangeListener { _, checkedIds ->
            when (checkedIds.firstOrNull()) {
                R.id.chipEditEn -> {
                    editorLang = KeyboardLanguage.ENGLISH
                    editorSymbols = false
                }
                R.id.chipEditSym -> {
                    editorSymbols = true
                }
                else -> {
                    editorLang = KeyboardLanguage.ARABIC
                    editorSymbols = false
                }
            }
            renderKeyEditorGrid()
        }
        renderKeyEditorGrid()
    }

    private fun renderKeyEditorGrid() {
        val settings = preferences.load()
        val palette = settings.theme.palette
        val grid = binding.llKeyEditorGrid
        grid.removeAllViews()

        grid.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14).toFloat()
            setColor(palette.panelBg)
            setStroke(dp(1), palette.panelStroke)
        }

        val rows = KeyboardLayouts.buildRows(
            language = editorLang,
            mode = settings.layoutMode,
            symbolsActive = editorSymbols,
            shiftState = ShiftState.OFF,
            arabicOrder = settings.arabicOrder,
            customKeys = settings.customKeys
        ).dropLast(1) // Exclude fixed bottom action row from remapping

        val radius = when (settings.keyShape) {
            KeyShape.PILL -> dp(20).toFloat()
            KeyShape.SHARP -> dp(3).toFloat()
            else -> dp(8).toFloat()
        }

        rows.forEachIndexed { rIdx, rowKeys ->
            val rowView = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
            }
            val rowLp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46)
            ).apply {
                if (rIdx > 0) topMargin = dp(4)
            }

            rowKeys.forEachIndexed { cIdx, keySpec ->
                val isEditable = keySpec.action == KeyAction.CHARACTER || keySpec.action == KeyAction.MULTI_TAP
                val isCustomized = settings.customKeys.containsKey(keySpec.id)

                val card = FrameLayout(this).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radius
                        setColor(if (isEditable) palette.keyNormalBg else palette.keySecondaryBg)
                        if (isCustomized) {
                            setStroke(dp(2), palette.handleColor)
                        } else if (settings.keyShape == KeyShape.OUTLINED) {
                            setStroke(dp(1), palette.panelStroke)
                        }
                    }
                    alpha = if (isEditable) 1f else 0.55f
                    if (isEditable) {
                        setOnClickListener { showEditKeyDialog(keySpec) }
                    }
                }

                val mainLabel = TextView(this).apply {
                    text = keySpec.label
                    gravity = Gravity.CENTER
                    setTextColor(palette.keyText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                    setTypeface(typeface, if (settings.boldKeys || isCustomized) Typeface.BOLD else Typeface.NORMAL)
                    includeFontPadding = false
                }
                card.addView(
                    mainLabel,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        Gravity.CENTER
                    ).apply { topMargin = dp(6) }
                )

                // Show secondary long-press characters preview in top corner of every editable key
                if (isEditable) {
                    val secondaryPreview = when {
                        keySpec.longPressVariants.isNotEmpty() ->
                            keySpec.longPressVariants.take(3).joinToString("")
                        else -> "+"
                    }
                    val secondaryLabel = TextView(this).apply {
                        text = secondaryPreview
                        setTextColor(if (keySpec.longPressVariants.isNotEmpty()) palette.handleColor else palette.keySubText)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                        alpha = if (keySpec.longPressVariants.isNotEmpty()) 1f else 0.55f
                        includeFontPadding = false
                        setPadding(dp(4), dp(2), dp(5), 0)
                    }
                    card.addView(
                        secondaryLabel,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.TOP or Gravity.END
                        )
                    )
                }

                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    if (cIdx < rowKeys.lastIndex) marginEnd = dp(4)
                }
                rowView.addView(card, lp)
            }
            grid.addView(rowView, rowLp)
        }
    }

    /**
     * Rich visual dialog for editing BOTH the primary key character AND its secondary
     * (long-press) characters using interactive removable chips + quick-add presets.
     */
    private fun showEditKeyDialog(keySpec: KeySpec) {
        val secondaryList = keySpec.longPressVariants.toMutableList()

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(8))
        }
        scroll.addView(root)

        // 1. Primary Key Section
        val primaryTitle = TextView(this).apply {
            text = getString(R.string.editor_primary_section)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_primary))
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
        }
        val etLabel = EditText(this).apply {
            hint = getString(R.string.editor_label_hint)
            setText(keySpec.label)
            setSelection(text.length)
        }
        root.addView(primaryTitle)
        root.addView(etLabel)

        // 2. Secondary Characters Section Header + Clear Button
        val secondaryHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val secondaryTitle = TextView(this).apply {
            text = getString(R.string.editor_secondary_section)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_primary))
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
        }
        val btnClearSec = TextView(this).apply {
            text = getString(R.string.editor_clear_secondary)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.status_warn))
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        secondaryHeader.addView(secondaryTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        secondaryHeader.addView(btnClearSec)
        root.addView(
            secondaryHeader,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        )

        // Live Chips Container for Secondary Characters
        val emptyHint = TextView(this).apply {
            text = getString(R.string.editor_secondary_empty)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_muted))
            textSize = 12f
            setPadding(0, dp(4), 0, dp(4))
        }
        val secondaryChipGroup = ChipGroup(this).apply {
            chipSpacingHorizontal = dp(6)
            chipSpacingVertical = dp(4)
        }

        fun rebuildSecondaryChips() {
            secondaryChipGroup.removeAllViews()
            emptyHint.visibility = if (secondaryList.isEmpty()) View.VISIBLE else View.GONE
            secondaryList.forEachIndexed { index, ch ->
                val chip = Chip(this).apply {
                    text = ch
                    isCloseIconVisible = true
                    setOnCloseIconClickListener {
                        if (index in secondaryList.indices) {
                            secondaryList.removeAt(index)
                            rebuildSecondaryChips()
                        }
                    }
                }
                secondaryChipGroup.addView(chip)
            }
        }

        btnClearSec.setOnClickListener {
            secondaryList.clear()
            rebuildSecondaryChips()
        }

        root.addView(emptyHint)
        root.addView(
            secondaryChipGroup,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
        )

        // Add Custom Secondary Row
        val addRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val etAddSec = EditText(this).apply {
            hint = getString(R.string.editor_add_secondary_hint)
            textSize = 14f
        }
        val btnAddSec = MaterialButton(this).apply {
            text = getString(R.string.editor_add_btn)
            setOnClickListener {
                val tokens = etAddSec.text.toString()
                    .trim()
                    .split(Regex("[\\s,،]+"))
                    .filter { it.isNotEmpty() }
                if (tokens.isNotEmpty()) {
                    tokens.forEach { token ->
                        if (token !in secondaryList) secondaryList.add(token)
                    }
                    etAddSec.setText("")
                    rebuildSecondaryChips()
                }
            }
        }
        addRow.addView(etAddSec, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        addRow.addView(
            btnAddSec,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
        )
        root.addView(
            addRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        )

        // Quick-Add Preset Bars (Arabic Diacritics, Hamza/Punctuation, Emojis)
        fun addQuickRow(titleRes: Int, items: List<String>) {
            val tv = TextView(this).apply {
                text = getString(titleRes)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_muted))
                textSize = 11.5f
            }
            root.addView(
                tv,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10); bottomMargin = dp(4) }
            )

            val hsv = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
            }
            items.forEach { item ->
                val chip = Chip(this).apply {
                    text = item
                    setOnClickListener {
                        if (item !in secondaryList) {
                            secondaryList.add(item)
                            rebuildSecondaryChips()
                        }
                    }
                }
                row.addView(
                    chip,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(4) }
                )
            }
            hsv.addView(row)
            root.addView(hsv)
        }

        addQuickRow(R.string.editor_quick_tashkeel, listOf("َ", "ُ", "ِ", "ّ", "ْ", "ً", "ٌ", "ٍ"))
        addQuickRow(R.string.editor_quick_hamza, listOf("أ", "إ", "آ", "ء", "ؤ", "ئ", "ة", "ى", "لا", "؟", "،", "."))
        addQuickRow(R.string.editor_quick_emoji, listOf("😊", "❤️", "👍", "🔥", "😂", "✨"))

        rebuildSecondaryChips()

        MaterialAlertDialogBuilder(this)
            .setTitle("${getString(R.string.editor_dialog_title)}: ${keySpec.label}")
            .setView(scroll)
            .setPositiveButton(R.string.editor_save) { _, _ ->
                // Also append anything left un-added in the input box
                val pending = etAddSec.text.toString()
                    .trim()
                    .split(Regex("[\\s,،]+"))
                    .filter { it.isNotEmpty() }
                pending.forEach { if (it !in secondaryList) secondaryList.add(it) }

                val newLabel = etLabel.text.toString().trim().ifEmpty { keySpec.label }
                preferences.setCustomKey(
                    keySpec.id,
                    CustomKeyOverride(
                        label = newLabel,
                        output = newLabel,
                        longPressVariants = secondaryList.toList()
                    )
                )
                renderKeyEditorGrid()
            }
            .setNeutralButton(R.string.editor_reset_key) { _, _ ->
                preferences.setCustomKey(keySpec.id, null)
                renderKeyEditorGrid()
            }
            .setNegativeButton(R.string.editor_cancel, null)
            .show()
    }

    private fun refreshImeStatus() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val isEnabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val defaultIme = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        val isActive = defaultIme.startsWith("$packageName/")

        binding.tvEnableStatus.setText(if (isEnabled) R.string.status_enabled else R.string.status_not_enabled)
        binding.tvEnableStatus.setTextColor(
            ContextCompat.getColor(this, if (isEnabled) R.color.status_ok else R.color.status_warn)
        )

        binding.tvActiveStatus.setText(if (isActive) R.string.status_active else R.string.status_not_active)
        binding.tvActiveStatus.setTextColor(
            ContextCompat.getColor(this, if (isActive) R.color.status_ok else R.color.status_warn)
        )
    }

    private fun simpleSeekListener(onChange: (Int, Boolean) -> Unit) =
        object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                onChange(progress, fromUser)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    companion object {
        private const val MIN_WIDTH_DP = 156
        private const val MIN_KEY_HEIGHT_DP = 28
        private const val MIN_KEY_FONT_SP = 12
        private const val MIN_OPACITY = 60
        private const val MIN_LONG_PRESS_MS = 200
    }
}
