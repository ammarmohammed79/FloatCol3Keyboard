package com.floatcol3.keyboard.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
    private var updatingThemeChips: Boolean = false
    private var updatingLangChips: Boolean = false

    private var swapModeActive: Boolean = false
    private var pendingSwapKey: KeySpec? = null

    private val exportBackupLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri == null) return@registerForActivityResult
            runCatching {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(preferences.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(this, R.string.export_done, Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(this, R.string.import_failed, Toast.LENGTH_SHORT).show()
            }
        }

    private val importBackupLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            val ok = runCatching {
                val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                preferences.importBackupJson(raw)
            }.getOrDefault(false)
            if (ok) {
                Toast.makeText(this, R.string.import_done, Toast.LENGTH_SHORT).show()
                syncUiFromPreferences()
            } else {
                Toast.makeText(this, R.string.import_failed, Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyEdgeToEdgeInsets()

        preferences = KeyboardPreferences(this)
        setupButtons()
        setupListeners()
        syncUiFromPreferences()
    }

    override fun onResume() {
        super.onResume()
        refreshImeStatus()
        syncUiFromPreferences()
    }

    private fun applyEdgeToEdgeInsets() {
        val basePadding = dp(20)
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootScroll) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            binding.contentContainer.setPadding(
                basePadding + bars.left,
                basePadding + bars.top,
                basePadding + bars.right,
                basePadding + bars.bottom
            )
            insets
        }
    }

    private fun setupButtons() {
        binding.btnEnableIme.setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        binding.btnSelectIme.setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        binding.btnChooseDayNight.setOnClickListener {
            showDayNightThemeDialog()
        }

        binding.btnSwapMode.setOnClickListener {
            swapModeActive = !swapModeActive
            pendingSwapKey = null
            updateSwapButtonUI()
            renderKeyEditorGrid()
        }

        binding.btnResetPosition.setOnClickListener {
            preferences.resetPosition()
            Toast.makeText(this, R.string.pos_reset_done, Toast.LENGTH_SHORT).show()
        }

        binding.btnResetCustomKeys.setOnClickListener {
            preferences.resetAllCustomKeys()
            pendingSwapKey = null
            renderKeyEditorGrid()
            Toast.makeText(this, R.string.editor_reset_all_done, Toast.LENGTH_SHORT).show()
        }

        binding.btnAddShortcut.setOnClickListener {
            showAddShortcutDialog()
        }

        binding.btnExportBackup.setOnClickListener {
            exportBackupLauncher.launch("floatcol3-backup.json")
        }

        binding.btnImportBackup.setOnClickListener {
            importBackupLauncher.launch(arrayOf("application/json", "text/*"))
        }
    }

    private fun updateSwapButtonUI() {
        binding.btnSwapMode.setText(if (swapModeActive) R.string.btn_swap_mode_on else R.string.btn_swap_mode_off)
    }

    private fun setupListeners() {
        binding.swSuggestions.setOnCheckedChangeListener { _, isChecked -> preferences.saveSuggestionsEnabled(isChecked) }
        binding.swEmoji.setOnCheckedChangeListener { _, isChecked -> preferences.saveEmojiEnabled(isChecked) }
        binding.swAutoReturnSym.setOnCheckedChangeListener { _, isChecked -> preferences.saveAutoReturnFromSymbols(isChecked) }
        binding.swSound.setOnCheckedChangeListener { _, isChecked -> preferences.saveSoundEnabled(isChecked) }
        binding.swFlickUp.setOnCheckedChangeListener { _, isChecked -> preferences.saveFlickUpEnabled(isChecked) }
        binding.swEdgePeek.setOnCheckedChangeListener { _, isChecked -> preferences.saveEdgePeekCollapsed(isChecked) }
        binding.swAutoExpandShortcuts.setOnCheckedChangeListener { _, isChecked -> preferences.saveAutoExpandShortcuts(isChecked) }
        binding.swAutoDayNight.setOnCheckedChangeListener { _, isChecked ->
            preferences.saveAutoDayNight(isChecked)
            renderKeyEditorGrid()
        }

        // Enabled Languages multi-select chips
        binding.cgEnabledLanguages.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingLangChips) return@setOnCheckedStateChangeListener
            val selected = mutableListOf<KeyboardLanguage>()
            if (R.id.chipLangAr in checkedIds) selected.add(KeyboardLanguage.ARABIC)
            if (R.id.chipLangEn in checkedIds) selected.add(KeyboardLanguage.ENGLISH)
            if (R.id.chipLangKu in checkedIds) selected.add(KeyboardLanguage.KURDISH)
            if (R.id.chipLangFa in checkedIds) selected.add(KeyboardLanguage.PERSIAN)
            if (R.id.chipLangTr in checkedIds) selected.add(KeyboardLanguage.TURKISH)
            if (R.id.chipLangFr in checkedIds) selected.add(KeyboardLanguage.FRENCH)
            if (selected.isNotEmpty()) {
                preferences.saveEnabledLanguages(selected)
            }
        }

        // Light Themes
        binding.cgLightThemes.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingThemeChips) return@setOnCheckedStateChangeListener
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val theme = when (id) {
                R.id.chipPaper -> KeyboardTheme.PAPER
                R.id.chipOcean -> KeyboardTheme.OCEAN
                R.id.chipCream -> KeyboardTheme.CREAM
                R.id.chipMint -> KeyboardTheme.MINT
                R.id.chipBlossom -> KeyboardTheme.BLOSSOM
                R.id.chipLavender -> KeyboardTheme.LAVENDER
                R.id.chipSand -> KeyboardTheme.SAND
                else -> KeyboardTheme.LIGHT
            }
            updatingThemeChips = true
            binding.cgDarkThemes.clearCheck()
            updatingThemeChips = false
            preferences.saveTheme(theme)
            renderKeyEditorGrid()
        }

        // Dark + Custom Themes
        binding.cgDarkThemes.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingThemeChips) return@setOnCheckedStateChangeListener
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            if (id == R.id.chipCustom) {
                updatingThemeChips = true
                binding.cgLightThemes.clearCheck()
                updatingThemeChips = false
                preferences.saveTheme(KeyboardTheme.CUSTOM)
                renderKeyEditorGrid()
                showCustomThemeDialog()
                return@setOnCheckedStateChangeListener
            }
            val theme = when (id) {
                R.id.chipAmoled -> KeyboardTheme.AMOLED
                R.id.chipMidnight -> KeyboardTheme.MIDNIGHT
                R.id.chipEmerald -> KeyboardTheme.EMERALD
                R.id.chipRose -> KeyboardTheme.ROSE
                R.id.chipAmber -> KeyboardTheme.AMBER
                R.id.chipPurple -> KeyboardTheme.PURPLE
                R.id.chipCyber -> KeyboardTheme.CYBER
                else -> KeyboardTheme.SLATE
            }
            updatingThemeChips = true
            binding.cgLightThemes.clearCheck()
            updatingThemeChips = false
            preferences.saveTheme(theme)
            renderKeyEditorGrid()
        }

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

        binding.rgLayoutMode.setOnCheckedChangeListener { _, checkedId ->
            val mode = if (checkedId == R.id.rbCompactMode) LayoutMode.COMPACT_3X4 else LayoutMode.DIRECT_3COL
            preferences.saveLayoutMode(mode)
            pendingSwapKey = null
            renderKeyEditorGrid()
        }

        binding.rgArabicOrder.setOnCheckedChangeListener { _, checkedId ->
            val order = if (checkedId == R.id.rbOrderFreq) ArabicOrder.FREQUENCY else ArabicOrder.ALPHABETICAL
            preferences.saveArabicOrder(order)
            renderKeyEditorGrid()
        }

        binding.sbWidth.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val widthDp = MIN_WIDTH_DP + progress
            binding.tvWidthValue.text = "$widthDp dp"
            if (fromUser) preferences.saveWidthDp(widthDp)
        })
        binding.sbKeyHeight.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val h = MIN_KEY_HEIGHT_DP + progress
            binding.tvKeyHeightValue.text = "$h dp"
            if (fromUser) preferences.saveKeyHeightDp(h)
        })
        binding.sbKeyFont.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val sp = MIN_KEY_FONT_SP + progress
            binding.tvKeyFontValue.text = "$sp sp"
            if (fromUser) {
                preferences.saveKeyTextSizeSp(sp)
                renderKeyEditorGrid()
            }
        })
        binding.sbOpacity.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val opacity = MIN_OPACITY + progress
            binding.tvOpacityValue.text = "$opacity%"
            if (fromUser) preferences.saveOpacityPercent(opacity)
        })
        binding.sbLongPress.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val delayMs = MIN_LONG_PRESS_MS + progress * 10
            binding.tvLongPressValue.text = "$delayMs ms"
            if (fromUser) preferences.saveLongPressDelayMs(delayMs)
        })
        binding.sbHapticStrength.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val strength = MIN_HAPTIC_STRENGTH + progress
            binding.tvHapticStrengthValue.text = "$strength%"
            if (fromUser) preferences.saveHapticStrength(strength)
        })

        binding.swBoldKeys.setOnCheckedChangeListener { _, isChecked ->
            preferences.saveBoldKeys(isChecked)
            renderKeyEditorGrid()
        }
        binding.swHaptic.setOnCheckedChangeListener { _, isChecked -> preferences.saveHapticEnabled(isChecked) }
        binding.swSnap.setOnCheckedChangeListener { _, isChecked -> preferences.saveSnapToEdges(isChecked) }

        binding.cgEditorPage.setOnCheckedStateChangeListener { _, checkedIds ->
            pendingSwapKey = null
            when (checkedIds.firstOrNull()) {
                R.id.chipEditEn -> { editorLang = KeyboardLanguage.ENGLISH; editorSymbols = false }
                R.id.chipEditKu -> { editorLang = KeyboardLanguage.KURDISH; editorSymbols = false }
                R.id.chipEditFa -> { editorLang = KeyboardLanguage.PERSIAN; editorSymbols = false }
                R.id.chipEditTr -> { editorLang = KeyboardLanguage.TURKISH; editorSymbols = false }
                R.id.chipEditFr -> { editorLang = KeyboardLanguage.FRENCH; editorSymbols = false }
                R.id.chipEditSym -> { editorSymbols = true }
                else -> { editorLang = KeyboardLanguage.ARABIC; editorSymbols = false }
            }
            renderKeyEditorGrid()
        }
    }

    private fun syncUiFromPreferences() {
        val current = preferences.load()

        binding.swSuggestions.isChecked = current.suggestionsEnabled
        binding.swEmoji.isChecked = current.emojiEnabled
        binding.swAutoReturnSym.isChecked = current.autoReturnFromSymbols
        binding.swSound.isChecked = current.soundEnabled
        binding.swFlickUp.isChecked = current.flickUpEnabled
        binding.swEdgePeek.isChecked = current.edgePeekCollapsed
        binding.swAutoExpandShortcuts.isChecked = current.autoExpandShortcuts
        binding.swAutoDayNight.isChecked = current.autoDayNightTheme

        // Active Languages
        updatingLangChips = true
        binding.chipLangAr.isChecked = KeyboardLanguage.ARABIC in current.enabledLanguages
        binding.chipLangEn.isChecked = KeyboardLanguage.ENGLISH in current.enabledLanguages
        binding.chipLangKu.isChecked = KeyboardLanguage.KURDISH in current.enabledLanguages
        binding.chipLangFa.isChecked = KeyboardLanguage.PERSIAN in current.enabledLanguages
        binding.chipLangTr.isChecked = KeyboardLanguage.TURKISH in current.enabledLanguages
        binding.chipLangFr.isChecked = KeyboardLanguage.FRENCH in current.enabledLanguages
        updatingLangChips = false

        // Themes
        updatingThemeChips = true
        binding.cgLightThemes.clearCheck()
        binding.cgDarkThemes.clearCheck()
        when (current.theme) {
            KeyboardTheme.LIGHT -> binding.cgLightThemes.check(R.id.chipLight)
            KeyboardTheme.PAPER -> binding.cgLightThemes.check(R.id.chipPaper)
            KeyboardTheme.OCEAN -> binding.cgLightThemes.check(R.id.chipOcean)
            KeyboardTheme.CREAM -> binding.cgLightThemes.check(R.id.chipCream)
            KeyboardTheme.MINT -> binding.cgLightThemes.check(R.id.chipMint)
            KeyboardTheme.BLOSSOM -> binding.cgLightThemes.check(R.id.chipBlossom)
            KeyboardTheme.LAVENDER -> binding.cgLightThemes.check(R.id.chipLavender)
            KeyboardTheme.SAND -> binding.cgLightThemes.check(R.id.chipSand)
            KeyboardTheme.SLATE -> binding.cgDarkThemes.check(R.id.chipSlate)
            KeyboardTheme.AMOLED -> binding.cgDarkThemes.check(R.id.chipAmoled)
            KeyboardTheme.MIDNIGHT -> binding.cgDarkThemes.check(R.id.chipMidnight)
            KeyboardTheme.EMERALD -> binding.cgDarkThemes.check(R.id.chipEmerald)
            KeyboardTheme.ROSE -> binding.cgDarkThemes.check(R.id.chipRose)
            KeyboardTheme.AMBER -> binding.cgDarkThemes.check(R.id.chipAmber)
            KeyboardTheme.PURPLE -> binding.cgDarkThemes.check(R.id.chipPurple)
            KeyboardTheme.CYBER -> binding.cgDarkThemes.check(R.id.chipCyber)
            KeyboardTheme.CUSTOM -> binding.cgDarkThemes.check(R.id.chipCustom)
        }
        updatingThemeChips = false

        val shapeChipId = when (current.keyShape) {
            KeyShape.ROUNDED -> R.id.chipShapeRounded
            KeyShape.PILL -> R.id.chipShapePill
            KeyShape.SHARP -> R.id.chipShapeSharp
            KeyShape.OUTLINED -> R.id.chipShapeOutlined
            KeyShape.TACTILE_3D -> R.id.chipShape3D
        }
        binding.cgKeyShape.check(shapeChipId)

        if (current.layoutMode == LayoutMode.DIRECT_3COL) binding.rbDirectMode.isChecked = true
        else binding.rbCompactMode.isChecked = true

        if (current.arabicOrder == ArabicOrder.FREQUENCY) binding.rbOrderFreq.isChecked = true
        else binding.rbOrderAlpha.isChecked = true

        binding.sbWidth.progress = (current.widthDp - MIN_WIDTH_DP).coerceIn(0, 92)
        binding.tvWidthValue.text = "${current.widthDp} dp"

        binding.sbKeyHeight.progress = (current.keyHeightDp - MIN_KEY_HEIGHT_DP).coerceIn(0, 18)
        binding.tvKeyHeightValue.text = "${current.keyHeightDp} dp"

        binding.sbKeyFont.progress = (current.keyTextSizeSp - MIN_KEY_FONT_SP).coerceIn(0, 10)
        binding.tvKeyFontValue.text = "${current.keyTextSizeSp} sp"

        binding.sbOpacity.progress = (current.opacityPercent - MIN_OPACITY).coerceIn(0, 40)
        binding.tvOpacityValue.text = "${current.opacityPercent}%"

        binding.sbLongPress.progress = ((current.longPressDelayMs - MIN_LONG_PRESS_MS) / 10).coerceIn(0, 45)
        binding.tvLongPressValue.text = "${current.longPressDelayMs} ms"

        binding.sbHapticStrength.progress = (current.hapticStrength - MIN_HAPTIC_STRENGTH).coerceIn(0, 90)
        binding.tvHapticStrengthValue.text = "${current.hapticStrength}%"

        binding.swBoldKeys.isChecked = current.boldKeys
        binding.swHaptic.isChecked = current.hapticEnabled
        binding.swSnap.isChecked = current.snapToEdges

        updateSwapButtonUI()
        renderKeyEditorGrid()
        renderShortcutsList()
    }

    private fun showDayNightThemeDialog() {
        val current = preferences.load()
        val lightThemes = KeyboardTheme.entries.filter { it != KeyboardTheme.CUSTOM && it.isLight }
        val darkThemes = KeyboardTheme.entries.filter { it != KeyboardTheme.CUSTOM && !it.isLight }

        var chosenDay = current.dayTheme
        var chosenNight = current.nightTheme

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(8))
        }
        scroll.addView(root)

        val dayLabel = TextView(this).apply {
            text = getString(R.string.day_theme_label)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_primary))
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
        }
        val dayGroup = ChipGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        lightThemes.forEach { t ->
            val chip = Chip(this).apply {
                text = themeDisplayName(t)
                isCheckable = true
                id = View.generateViewId()
                isChecked = t == chosenDay
                setOnClickListener { chosenDay = t }
            }
            dayGroup.addView(chip)
        }

        val nightLabel = TextView(this).apply {
            text = getString(R.string.night_theme_label)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_primary))
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
        }
        val nightGroup = ChipGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        darkThemes.forEach { t ->
            val chip = Chip(this).apply {
                text = themeDisplayName(t)
                isCheckable = true
                id = View.generateViewId()
                isChecked = t == chosenNight
                setOnClickListener { chosenNight = t }
            }
            nightGroup.addView(chip)
        }

        root.addView(dayLabel)
        root.addView(dayGroup)
        root.addView(nightLabel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        root.addView(nightGroup)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.day_night_dialog_title)
            .setView(scroll)
            .setPositiveButton(R.string.editor_save) { _, _ ->
                preferences.saveDayTheme(chosenDay)
                preferences.saveNightTheme(chosenNight)
                preferences.saveAutoDayNight(true)
                binding.swAutoDayNight.isChecked = true
                renderKeyEditorGrid()
            }
            .setNegativeButton(R.string.editor_cancel, null)
            .show()
    }

    private fun themeDisplayName(theme: KeyboardTheme): String = getString(
        when (theme) {
            KeyboardTheme.LIGHT -> R.string.theme_light
            KeyboardTheme.PAPER -> R.string.theme_paper
            KeyboardTheme.OCEAN -> R.string.theme_ocean
            KeyboardTheme.CREAM -> R.string.theme_cream
            KeyboardTheme.MINT -> R.string.theme_mint
            KeyboardTheme.BLOSSOM -> R.string.theme_blossom
            KeyboardTheme.LAVENDER -> R.string.theme_lavender
            KeyboardTheme.SAND -> R.string.theme_sand
            KeyboardTheme.SLATE -> R.string.theme_slate
            KeyboardTheme.AMOLED -> R.string.theme_amoled
            KeyboardTheme.MIDNIGHT -> R.string.theme_midnight
            KeyboardTheme.EMERALD -> R.string.theme_emerald
            KeyboardTheme.ROSE -> R.string.theme_rose
            KeyboardTheme.AMBER -> R.string.theme_amber
            KeyboardTheme.PURPLE -> R.string.theme_purple
            KeyboardTheme.CYBER -> R.string.theme_cyber
            KeyboardTheme.CUSTOM -> R.string.theme_custom
        }
    )

    private fun renderShortcutsList() {
        val list = binding.llShortcutsList
        list.removeAllViews()
        val shortcuts = preferences.load().textShortcuts

        shortcuts.entries.forEachIndexed { idx, (trigger, expansion) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(8), dp(8), dp(8))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(10).toFloat()
                    setColor(ContextCompat.getColor(this@MainActivity, R.color.brand_surface))
                    setStroke(dp(1), ContextCompat.getColor(this@MainActivity, R.color.brand_stroke))
                }
            }
            val tv = TextView(this).apply {
                text = "$trigger  →  $expansion"
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_on_surface))
                textSize = 13f
            }
            val del = TextView(this).apply {
                text = "✕"
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_muted))
                textSize = 14f
                setPadding(dp(10), dp(4), dp(6), dp(4))
                setOnClickListener {
                    preferences.removeTextShortcut(trigger)
                    renderShortcutsList()
                }
            }
            row.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(del)
            list.addView(
                row,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (idx > 0) topMargin = dp(6)
                }
            )
        }
    }

    private fun showAddShortcutDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(4))
        }
        val etTrigger = EditText(this).apply { hint = getString(R.string.shortcut_trigger_hint) }
        val etExpansion = EditText(this).apply { hint = getString(R.string.shortcut_expansion_hint) }
        container.addView(etTrigger)
        container.addView(etExpansion, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.shortcut_dialog_title)
            .setView(container)
            .setPositiveButton(R.string.editor_save) { _, _ ->
                val t = etTrigger.text.toString().trim()
                val e = etExpansion.text.toString().trim()
                if (t.isNotEmpty() && e.isNotEmpty()) {
                    preferences.putTextShortcut(t, e)
                    renderShortcutsList()
                }
            }
            .setNegativeButton(R.string.editor_cancel, null)
            .show()
    }

    private fun showCustomThemeDialog() {
        val current = preferences.load()
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(8))
        }
        scroll.addView(root)

        fun toHex(c: Int): String = String.format("#%06X", 0xFFFFFF and c)

        val etPanel = EditText(this).apply { setText(toHex(current.customPanelColor)) }
        val etKey = EditText(this).apply { setText(toHex(current.customKeyColor)) }
        val etAccent = EditText(this).apply { setText(toHex(current.customAccentColor)) }

        fun addField(labelRes: Int, edit: EditText, swatches: List<String>) {
            val tv = TextView(this).apply {
                text = getString(labelRes)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_primary))
                textSize = 12.5f
                setTypeface(typeface, Typeface.BOLD)
            }
            root.addView(tv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
            root.addView(edit)

            val hsv = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_LTR }
            swatches.forEach { hex ->
                val dot = View(this).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor(hex))
                        setStroke(dp(1), Color.GRAY)
                    }
                    setOnClickListener { edit.setText(hex) }
                }
                row.addView(dot, LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(8) })
            }
            hsv.addView(row)
            root.addView(hsv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4); bottomMargin = dp(6) })
        }

        addField(R.string.custom_panel_label, etPanel, listOf("#F8FAFC", "#FFFBEB", "#ECFDF5", "#FFF1F2", "#F5F3FF", "#0F172A", "#000000"))
        addField(R.string.custom_key_label, etKey, listOf("#FFFFFF", "#F1F5F9", "#FEF3C7", "#D1FAE5", "#FFE4E6", "#1E293B", "#18181B"))
        addField(R.string.custom_accent_label, etAccent, listOf("#0284C7", "#059669", "#E11D48", "#D97706", "#7C3AED", "#06B6D4", "#18181B"))

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.custom_theme_title)
            .setView(scroll)
            .setPositiveButton(R.string.editor_save) { _, _ ->
                val p = runCatching { Color.parseColor(etPanel.text.toString().trim()) }.getOrDefault(current.customPanelColor)
                val k = runCatching { Color.parseColor(etKey.text.toString().trim()) }.getOrDefault(current.customKeyColor)
                val a = runCatching { Color.parseColor(etAccent.text.toString().trim()) }.getOrDefault(current.customAccentColor)
                preferences.saveCustomColors(p, k, a)
                preferences.saveTheme(KeyboardTheme.CUSTOM)
                renderKeyEditorGrid()
                Toast.makeText(this, R.string.custom_theme_saved, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.editor_cancel, null)
            .show()
    }

    private fun renderKeyEditorGrid() {
        val settings = preferences.load()
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val palette = settings.resolvePalette(isNight)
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
        ).dropLast(1)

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
            val rowLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)).apply {
                if (rIdx > 0) topMargin = dp(4)
            }

            rowKeys.forEachIndexed { cIdx, keySpec ->
                val isEditable = keySpec.action == KeyAction.CHARACTER || keySpec.action == KeyAction.MULTI_TAP
                val isCustomized = settings.customKeys.containsKey(keySpec.id)
                val isSwapSelected = pendingSwapKey?.id == keySpec.id

                val card = FrameLayout(this).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = radius
                        setColor(
                            when {
                                isSwapSelected -> palette.keyAccentBg
                                isEditable -> palette.keyNormalBg
                                else -> palette.keySecondaryBg
                            }
                        )
                        if (isSwapSelected || isCustomized) {
                            setStroke(dp(2), palette.handleColor)
                        } else if (settings.keyShape == KeyShape.OUTLINED) {
                            setStroke(dp(1), palette.panelStroke)
                        }
                    }
                    alpha = if (isEditable) 1f else 0.55f
                    if (isEditable) {
                        setOnClickListener { handleEditorKeyClick(keySpec) }
                    }
                }

                val mainLabel = TextView(this).apply {
                    text = keySpec.label
                    gravity = Gravity.CENTER
                    setTextColor(if (isSwapSelected) palette.accentText else palette.keyText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                    setTypeface(typeface, if (settings.boldKeys || isCustomized || isSwapSelected) Typeface.BOLD else Typeface.NORMAL)
                    includeFontPadding = false
                }
                card.addView(
                    mainLabel,
                    FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER).apply {
                        topMargin = dp(6)
                    }
                )

                if (isEditable) {
                    val secondaryPreview = if (keySpec.longPressVariants.isNotEmpty()) {
                        keySpec.longPressVariants.take(3).joinToString("")
                    } else {
                        "+"
                    }
                    val secondaryLabel = TextView(this).apply {
                        text = secondaryPreview
                        setTextColor(
                            when {
                                isSwapSelected -> palette.accentText
                                keySpec.longPressVariants.isNotEmpty() -> palette.handleColor
                                else -> palette.keySubText
                            }
                        )
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                        alpha = if (keySpec.longPressVariants.isNotEmpty() || isSwapSelected) 1f else 0.55f
                        includeFontPadding = false
                        setPadding(dp(4), dp(2), dp(5), 0)
                    }
                    card.addView(
                        secondaryLabel,
                        FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END)
                    )
                }

                rowView.addView(card, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    if (cIdx < rowKeys.lastIndex) marginEnd = dp(4)
                })
            }
            grid.addView(rowView, rowLp)
        }
    }

    private fun handleEditorKeyClick(keySpec: KeySpec) {
        if (!swapModeActive) {
            showEditKeyDialog(keySpec)
            return
        }
        val first = pendingSwapKey
        if (first == null) {
            pendingSwapKey = keySpec
            Toast.makeText(this, getString(R.string.swap_select_second, keySpec.label), Toast.LENGTH_SHORT).show()
            renderKeyEditorGrid()
        } else if (first.id == keySpec.id) {
            pendingSwapKey = null
            renderKeyEditorGrid()
        } else {
            preferences.swapKeys(first, keySpec)
            pendingSwapKey = null
            Toast.makeText(this, R.string.swap_done, Toast.LENGTH_SHORT).show()
            renderKeyEditorGrid()
        }
    }

    private fun showEditKeyDialog(keySpec: KeySpec) {
        val secondaryList = keySpec.longPressVariants.toMutableList()

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(8))
        }
        scroll.addView(root)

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

        val secondaryHeader = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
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
        root.addView(secondaryHeader, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })

        val emptyHint = TextView(this).apply {
            text = getString(R.string.editor_secondary_empty)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_muted))
            textSize = 12f
            setPadding(0, dp(4), 0, dp(4))
        }
        val secondaryChipGroup = ChipGroup(this).apply { chipSpacingHorizontal = dp(6); chipSpacingVertical = dp(4) }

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

        btnClearSec.setOnClickListener { secondaryList.clear(); rebuildSecondaryChips() }
        root.addView(emptyHint)
        root.addView(secondaryChipGroup, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })

        val addRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val etAddSec = EditText(this).apply { hint = getString(R.string.editor_add_secondary_hint); textSize = 14f }
        val btnAddSec = MaterialButton(this).apply {
            text = getString(R.string.editor_add_btn)
            setOnClickListener {
                val tokens = etAddSec.text.toString().trim().split(Regex("[\\s,،]+")).filter { it.isNotEmpty() }
                if (tokens.isNotEmpty()) {
                    tokens.forEach { if (it !in secondaryList) secondaryList.add(it) }
                    etAddSec.setText("")
                    rebuildSecondaryChips()
                }
            }
        }
        addRow.addView(etAddSec, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        addRow.addView(btnAddSec, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        root.addView(addRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })

        fun addQuickRow(titleRes: Int, items: List<String>) {
            val tv = TextView(this).apply {
                text = getString(titleRes)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.brand_muted))
                textSize = 11.5f
            }
            root.addView(tv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10); bottomMargin = dp(4) })

            val hsv = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_LTR }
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
                row.addView(chip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(4) })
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
                val pending = etAddSec.text.toString().trim().split(Regex("[\\s,،]+")).filter { it.isNotEmpty() }
                pending.forEach { if (it !in secondaryList) secondaryList.add(it) }

                val newLabel = etLabel.text.toString().trim().ifEmpty { keySpec.label }
                preferences.setCustomKey(
                    keySpec.id,
                    CustomKeyOverride(label = newLabel, output = newLabel, longPressVariants = secondaryList.toList())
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
        binding.tvEnableStatus.setTextColor(ContextCompat.getColor(this, if (isEnabled) R.color.status_ok else R.color.status_warn))

        binding.tvActiveStatus.setText(if (isActive) R.string.status_active else R.string.status_not_active)
        binding.tvActiveStatus.setTextColor(ContextCompat.getColor(this, if (isActive) R.color.status_ok else R.color.status_warn))
    }

    private fun simpleSeekListener(onChange: (Int, Boolean) -> Unit) =
        object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) { onChange(progress, fromUser) }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    companion object {
        private const val MIN_WIDTH_DP = 156
        private const val MIN_KEY_HEIGHT_DP = 28
        private const val MIN_KEY_FONT_SP = 12
        private const val MIN_OPACITY = 60
        private const val MIN_LONG_PRESS_MS = 200
        private const val MIN_HAPTIC_STRENGTH = 10
    }
}
