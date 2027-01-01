package com.floatcol3.keyboard.ui

import android.Manifest
import android.app.StatusBarManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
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
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.floatcol3.keyboard.R
import com.floatcol3.keyboard.data.KeyboardPreferences
import com.floatcol3.keyboard.databinding.ActivityMainBinding
import com.floatcol3.keyboard.ime.ImeSwitchHelper
import com.floatcol3.keyboard.ime.KeyboardSwitchTileService
import com.floatcol3.keyboard.model.ArabicOrder
import com.floatcol3.keyboard.model.CustomKeyOverride
import com.floatcol3.keyboard.model.KeyAction
import com.floatcol3.keyboard.model.KeyFontStyle
import com.floatcol3.keyboard.model.KeyShape
import com.floatcol3.keyboard.model.KeySpec
import com.floatcol3.keyboard.model.KeyboardLanguage
import com.floatcol3.keyboard.model.KeyboardLayouts
import com.floatcol3.keyboard.model.KeyboardTheme
import com.floatcol3.keyboard.model.LayoutMode
import com.floatcol3.keyboard.model.QuickProfile
import com.floatcol3.keyboard.model.ShiftState
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.color.DynamicColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var preferences: KeyboardPreferences

    private var editorLang: KeyboardLanguage = KeyboardLanguage.ARABIC
    private var editorSymbols: Boolean = false
    private var updatingThemeChips: Boolean = false
    private var updatingLangChips: Boolean = false
    private var updatingToolbarChips: Boolean = false
    private var updatingFontChips: Boolean = false

    private var swapModeActive: Boolean = false
    private var pendingSwapKey: KeySpec? = null

    private val langChipsMap = linkedMapOf<KeyboardLanguage, Chip>()
    private val editorChipToLang = linkedMapOf<Int, KeyboardLanguage?>()

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Toast.makeText(
                this,
                if (granted) R.string.mic_permission_granted else R.string.mic_permission_denied,
                Toast.LENGTH_SHORT
            ).show()
            updateMicPermissionButton()
        }

    private val pickPhotoLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            val savedPath = saveResizedBackgroundPhoto(uri)
            if (savedPath != null) {
                preferences.saveBackgroundImage(savedPath)
                syncUiFromPreferences()
                Toast.makeText(this, R.string.bg_photo_saved, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.bg_photo_failed, Toast.LENGTH_SHORT).show()
            }
        }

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
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyEdgeToEdgeInsets()

        preferences = KeyboardPreferences(this)
        populateLanguageChips()
        populateEditorPageChips()
        setupDisclosureSections()
        setupButtons()
        setupListeners()
        syncUiFromPreferences()
        handleMicIntentIfNeeded(intent)
    }

    /**
     * Progressive Disclosure: keep secondary heavy tools neatly collapsed until tapped
     * for clean Negative Space and effortless scanning.
     */
    private fun setupDisclosureSections() {
        bindDisclosure(binding.headerKeyEditor, binding.chevronKeyEditor, binding.bodyKeyEditor, initiallyExpanded = false)
        bindDisclosure(binding.headerShortcuts, binding.chevronShortcuts, binding.bodyShortcuts, initiallyExpanded = false)
        bindDisclosure(binding.headerStats, binding.chevronStats, binding.bodyStats, initiallyExpanded = false)
        bindDisclosure(binding.headerBackup, binding.chevronBackup, binding.bodyBackup, initiallyExpanded = false)
    }

    private fun bindDisclosure(header: View, chevron: View, body: View, initiallyExpanded: Boolean) {
        var expanded = initiallyExpanded
        body.visibility = if (expanded) View.VISIBLE else View.GONE
        chevron.rotation = if (expanded) 0f else -90f
        header.setOnClickListener {
            expanded = !expanded
            body.visibility = if (expanded) View.VISIBLE else View.GONE
            chevron.animate().rotation(if (expanded) 0f else -90f).setDuration(180L).start()
        }
    }

    private fun populateLanguageChips() {
        langChipsMap.clear()
        binding.cgEnabledLanguages.removeAllViews()
        for (lang in KeyboardLanguage.entries) {
            val chip = Chip(
                this,
                null,
                com.google.android.material.R.attr.chipStyle
            ).apply {
                id = View.generateViewId()
                isCheckable = true
                isCheckedIconVisible = true
                text = if (lang.nativeName.equals(lang.displayNameEn, ignoreCase = true)) {
                    lang.displayNameEn
                } else {
                    "${lang.nativeName} · ${lang.displayNameEn}"
                }
            }
            langChipsMap[lang] = chip
            binding.cgEnabledLanguages.addView(chip)
        }
    }

    private fun populateEditorPageChips() {
        editorChipToLang.clear()
        binding.cgEditorPage.removeAllViews()
        var firstId = View.NO_ID
        for (lang in KeyboardLanguage.entries) {
            val chipId = View.generateViewId()
            if (firstId == View.NO_ID) firstId = chipId
            val chip = Chip(
                this,
                null,
                com.google.android.material.R.attr.chipStyle
            ).apply {
                id = chipId
                isCheckable = true
                isCheckedIconVisible = true
                text = lang.nativeName
            }
            editorChipToLang[chipId] = lang
            binding.cgEditorPage.addView(chip)
        }
        val symId = View.generateViewId()
        val symChip = Chip(
            this,
            null,
            com.google.android.material.R.attr.chipStyle
        ).apply {
            id = symId
            isCheckable = true
            isCheckedIconVisible = true
            text = getString(R.string.editor_tab_sym)
        }
        editorChipToLang[symId] = null
        binding.cgEditorPage.addView(symChip)
        if (firstId != View.NO_ID) {
            binding.cgEditorPage.check(firstId)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleMicIntentIfNeeded(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshImeStatus()
        syncUiFromPreferences()
    }

    private fun handleMicIntentIfNeeded(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false) == true) {
            intent.removeExtra(EXTRA_REQUEST_MIC)
            requestMicPermission()
        }
    }

    private fun requestMicPermission() {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            Toast.makeText(this, R.string.mic_permission_granted, Toast.LENGTH_SHORT).show()
            updateMicPermissionButton()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun updateMicPermissionButton() {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        binding.btnMicPermission.visibility = if (granted) View.GONE else View.VISIBLE
    }

    private fun saveResizedBackgroundPhoto(uri: Uri): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDim = 720
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: return@runCatching null

        val scale = minOf(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
        val finalBmp = if (scale < 0.99f) {
            val w = (raw.width * scale).toInt().coerceAtLeast(1)
            val h = (raw.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, w, h, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        val outFile = File(filesDir, "kb_bg.jpg")
        FileOutputStream(outFile).use { fos ->
            finalBmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
        }
        finalBmp.recycle()
        outFile.absolutePath
    }.getOrNull()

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

        binding.btnEnableAutoSwitch.setOnClickListener {
            Toast.makeText(this, R.string.auto_switch_setup_toast, Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.btnAddQsTile.setOnClickListener {
            requestAddQuickSettingsTile()
        }

        binding.btnCopyAdbInstant.setOnClickListener {
            val cmd = "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("ADB Command", cmd))
            Toast.makeText(this, R.string.adb_cmd_copied, Toast.LENGTH_LONG).show()
        }

        binding.btnProfileChat.setOnClickListener {
            preferences.applyQuickProfile(QuickProfile.CHAT)
            syncUiFromPreferences()
            Toast.makeText(this, R.string.profile_applied, Toast.LENGTH_SHORT).show()
        }

        binding.btnProfileGaming.setOnClickListener {
            preferences.applyQuickProfile(QuickProfile.GAMING)
            syncUiFromPreferences()
            Toast.makeText(this, R.string.profile_applied, Toast.LENGTH_SHORT).show()
        }

        binding.btnProfileWork.setOnClickListener {
            preferences.applyQuickProfile(QuickProfile.WORK)
            syncUiFromPreferences()
            Toast.makeText(this, R.string.profile_applied, Toast.LENGTH_SHORT).show()
        }

        binding.btnMicPermission.setOnClickListener {
            requestMicPermission()
        }

        binding.btnPickBgPhoto.setOnClickListener {
            pickPhotoLauncher.launch(arrayOf("image/*"))
        }

        binding.btnClearBgPhoto.setOnClickListener {
            runCatching { File(filesDir, "kb_bg.jpg").delete() }
            preferences.saveBackgroundImage("")
            syncUiFromPreferences()
            Toast.makeText(this, R.string.bg_photo_cleared, Toast.LENGTH_SHORT).show()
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

        binding.btnResetStats.setOnClickListener {
            preferences.resetTypingStats()
            renderTypingStats()
            Toast.makeText(this, R.string.stats_reset_done, Toast.LENGTH_SHORT).show()
        }

        binding.btnExportBackup.setOnClickListener {
            exportBackupLauncher.launch("floatcol3-backup.json")
        }

        binding.btnImportBackup.setOnClickListener {
            importBackupLauncher.launch(arrayOf("application/json", "text/*"))
        }

        binding.btnCheckUpdates.setOnClickListener {
            openExternalUrl(URL_RELEASES_LATEST)
        }

        binding.btnSourceCode.setOnClickListener {
            openExternalUrl(URL_SOURCE_CODE)
        }

        populateAboutInfo()
    }

    private fun populateAboutInfo() {
        val (versionName, versionCode) = runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            val name = info.versionName.orEmpty().ifBlank { "1.0.0" }
            val code = PackageInfoCompat.getLongVersionCode(info)
            name to code
        }.getOrDefault("1.0.0" to 1L)

        binding.tvAboutVersion.text = getString(R.string.about_version_fmt, versionName, versionCode)
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(this, R.string.browser_open_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateSwapButtonUI() {
        binding.btnSwapMode.setText(if (swapModeActive) R.string.btn_swap_mode_on else R.string.btn_swap_mode_off)
    }

    private fun setupListeners() {
        binding.swSuggestions.setOnCheckedChangeListener { _, isChecked -> preferences.saveSuggestionsEnabled(isChecked) }
        binding.swSuggestionsFloatingBar.setOnCheckedChangeListener { _, isChecked -> preferences.saveSuggestionsFloatingBarEnabled(isChecked) }
        binding.swSuggestionsFloatingPanel.setOnCheckedChangeListener { _, isChecked -> preferences.saveSuggestionsFloatingPanelEnabled(isChecked) }
        binding.swEmoji.setOnCheckedChangeListener { _, isChecked ->
            preferences.saveEmojiEnabled(isChecked)
            if (!updatingToolbarChips) {
                updatingToolbarChips = true
                binding.chipTbEmoji.isChecked = isChecked
                updatingToolbarChips = false
            }
        }
        binding.swDoubleSpace.setOnCheckedChangeListener { _, isChecked -> preferences.saveDoubleSpacePeriod(isChecked) }
        binding.swAutoCaps.setOnCheckedChangeListener { _, isChecked -> preferences.saveAutoCaps(isChecked) }
        binding.swEasternNumerals.setOnCheckedChangeListener { _, isChecked ->
            preferences.saveUseEasternArabicNumerals(isChecked)
            renderKeyEditorGrid()
        }
        binding.swAutoReturnSym.setOnCheckedChangeListener { _, isChecked -> preferences.saveAutoReturnFromSymbols(isChecked) }
        binding.swSound.setOnCheckedChangeListener { _, isChecked -> preferences.saveSoundEnabled(isChecked) }
        binding.swFlickUp.setOnCheckedChangeListener { _, isChecked -> preferences.saveFlickUpEnabled(isChecked) }
        binding.swShowSecondaryHints.setOnCheckedChangeListener { _, isChecked -> preferences.saveShowSecondaryHints(isChecked) }
        binding.swExpressiveAnimations.setOnCheckedChangeListener { _, isChecked -> preferences.saveExpressiveAnimations(isChecked) }
        binding.swSwipeDownCollapse.setOnCheckedChangeListener { _, isChecked -> preferences.saveSwipeDownCollapse(isChecked) }
        binding.swBottomToolbar.setOnCheckedChangeListener { _, isChecked -> preferences.saveBottomToolbar(isChecked) }
        binding.swEdgePeek.setOnCheckedChangeListener { _, isChecked -> preferences.saveEdgePeekCollapsed(isChecked) }
        binding.swAutoExpandShortcuts.setOnCheckedChangeListener { _, isChecked -> preferences.saveAutoExpandShortcuts(isChecked) }
        binding.swAutoDayNight.setOnCheckedChangeListener { _, isChecked ->
            preferences.saveAutoDayNight(isChecked)
            renderKeyEditorGrid()
        }

        // Customizable Floating Toolbar multi-select chips
        binding.cgToolbarButtons.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingToolbarChips) return@setOnCheckedStateChangeListener
            val emojiChecked = R.id.chipTbEmoji in checkedIds
            preferences.saveEmojiEnabled(emojiChecked)
            binding.swEmoji.isChecked = emojiChecked
            preferences.saveToolbarVisibility(
                clipboard = R.id.chipTbClipboard in checkedIds,
                editPad = R.id.chipTbEditPad in checkedIds,
                calc = R.id.chipTbCalc in checkedIds,
                opacity = R.id.chipTbOpacity in checkedIds,
                voice = R.id.chipTbVoice in checkedIds,
                incognito = R.id.chipTbIncognito in checkedIds
            )
        }

        // Enabled Languages multi-select chips (28 languages + live search filter)
        binding.cgEnabledLanguages.setOnCheckedStateChangeListener { _, _ ->
            if (updatingLangChips) return@setOnCheckedStateChangeListener
            val selected = KeyboardLanguage.entries.filter { langChipsMap[it]?.isChecked == true }
            if (selected.isNotEmpty()) {
                preferences.saveEnabledLanguages(selected)
                binding.tvEnabledLangCount.text = "${selected.size} / ${KeyboardLanguage.entries.size}"
            }
        }

        binding.etLanguageFilter.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim()?.lowercase().orEmpty()
                for ((lang, chip) in langChipsMap) {
                    val matches = query.isEmpty() ||
                        lang.displayNameEn.lowercase().contains(query) ||
                        lang.nativeName.lowercase().contains(query) ||
                        lang.badge.lowercase().contains(query) ||
                        lang.name.lowercase().contains(query)
                    chip.visibility = if (matches) View.VISIBLE else View.GONE
                }
            }
        })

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
                R.id.chipDynamic -> KeyboardTheme.DYNAMIC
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

        binding.cgFontStyle.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingFontChips) return@setOnCheckedStateChangeListener
            val style = when (checkedIds.firstOrNull()) {
                R.id.chipFontMono -> KeyFontStyle.MONOSPACE
                R.id.chipFontSerif -> KeyFontStyle.SERIF
                R.id.chipFontCondensed -> KeyFontStyle.SANS_CONDENSED
                else -> KeyFontStyle.DEFAULT
            }
            preferences.saveKeyFontStyle(style)
            renderKeyEditorGrid()
        }

        binding.sbBgDim.setOnSeekBarChangeListener(simpleSeekListener { progress, fromUser ->
            val dim = MIN_BG_DIM + progress
            binding.tvBgDimValue.text = "$dim%"
            if (fromUser) preferences.saveBackgroundDimPercent(dim)
        })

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
            val checkedId = checkedIds.firstOrNull()
            if (checkedId != null && editorChipToLang.containsKey(checkedId)) {
                val lang = editorChipToLang[checkedId]
                if (lang == null) {
                    editorSymbols = true
                } else {
                    editorLang = lang
                    editorSymbols = false
                }
            } else {
                editorLang = KeyboardLanguage.ARABIC
                editorSymbols = false
            }
            renderKeyEditorGrid()
        }
    }

    private fun syncUiFromPreferences() {
        val current = preferences.load()

        binding.swSuggestions.isChecked = current.suggestionsEnabled
        binding.swSuggestionsFloatingBar.isChecked = current.suggestionsFloatingBarEnabled
        binding.swSuggestionsFloatingPanel.isChecked = current.suggestionsFloatingPanelEnabled
        binding.swEmoji.isChecked = current.emojiEnabled
        binding.swDoubleSpace.isChecked = current.doubleSpacePeriod
        binding.swAutoCaps.isChecked = current.autoCaps
        binding.swEasternNumerals.isChecked = current.useEasternArabicNumerals
        binding.swAutoReturnSym.isChecked = current.autoReturnFromSymbols
        binding.swSound.isChecked = current.soundEnabled
        binding.swFlickUp.isChecked = current.flickUpEnabled
        binding.swShowSecondaryHints.isChecked = current.showSecondaryHints
        binding.swExpressiveAnimations.isChecked = current.expressiveAnimations
        binding.swSwipeDownCollapse.isChecked = current.swipeDownCollapse
        binding.swBottomToolbar.isChecked = current.bottomToolbar
        binding.swEdgePeek.isChecked = current.edgePeekCollapsed
        binding.swAutoExpandShortcuts.isChecked = current.autoExpandShortcuts
        binding.swAutoDayNight.isChecked = current.autoDayNightTheme

        // Toolbar buttons
        updatingToolbarChips = true
        binding.chipTbClipboard.isChecked = current.showClipboardBtn
        binding.chipTbEditPad.isChecked = current.showEditPadBtn
        binding.chipTbCalc.isChecked = current.showCalcBtn
        binding.chipTbEmoji.isChecked = current.emojiEnabled
        binding.chipTbOpacity.isChecked = current.showOpacityBtn
        binding.chipTbVoice.isChecked = current.showVoiceBtn
        binding.chipTbIncognito.isChecked = current.showIncognitoBtn
        updatingToolbarChips = false
        updateMicPermissionButton()

        // Active Languages (28)
        updatingLangChips = true
        for ((lang, chip) in langChipsMap) {
            chip.isChecked = lang in current.enabledLanguages
        }
        binding.tvEnabledLangCount.text = "${current.enabledLanguages.size} / ${KeyboardLanguage.entries.size}"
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
            KeyboardTheme.DYNAMIC -> binding.cgDarkThemes.check(R.id.chipDynamic)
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

        updatingFontChips = true
        val fontChipId = when (current.keyFontStyle) {
            KeyFontStyle.DEFAULT -> R.id.chipFontDefault
            KeyFontStyle.MONOSPACE -> R.id.chipFontMono
            KeyFontStyle.SERIF -> R.id.chipFontSerif
            KeyFontStyle.SANS_CONDENSED -> R.id.chipFontCondensed
        }
        binding.cgFontStyle.check(fontChipId)
        updatingFontChips = false

        val hasPhoto = current.backgroundImagePath.isNotBlank() && File(current.backgroundImagePath).exists()
        binding.tvBgPhotoStatus.setText(if (hasPhoto) R.string.bg_photo_active else R.string.bg_photo_none)
        binding.tvBgPhotoStatus.setTextColor(ContextCompat.getColor(this, if (hasPhoto) R.color.status_ok else R.color.brand_muted))
        binding.btnClearBgPhoto.isEnabled = hasPhoto
        binding.sbBgDim.progress = (current.backgroundDimPercent - MIN_BG_DIM).coerceIn(0, 70)
        binding.tvBgDimValue.text = "${current.backgroundDimPercent}%"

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

        binding.sbOpacity.progress = (current.opacityPercent - MIN_OPACITY).coerceIn(0, 60)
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
        renderTypingStats()
    }

    private fun renderTypingStats() {
        val stats = preferences.loadTypingStats()
        binding.tvStatWords.text = stats.totalWords.toString()
        binding.tvStatKeys.text = stats.totalKeys.toString()
        binding.tvStatShortcuts.text = stats.shortcutsExpanded.toString()
        binding.tvStatPeakWpm.text = stats.peakWpm.toString()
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
            KeyboardTheme.DYNAMIC -> R.string.theme_dynamic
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
        val palette = DynamicPaletteResolver.resolve(this, settings, isNight)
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
            customKeys = settings.customKeys,
            useEasternArabicNumerals = settings.useEasternArabicNumerals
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
                    val isBold = settings.boldKeys || isCustomized || isSwapSelected
                    typeface = resolveFontTypeface(settings.keyFontStyle, isBold)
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

    private fun requestAddQuickSettingsTile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sbm = getSystemService(StatusBarManager::class.java)
            if (sbm != null) {
                sbm.requestAddTileService(
                    ComponentName(this, KeyboardSwitchTileService::class.java),
                    getString(R.string.tile_label),
                    Icon.createWithResource(this, R.drawable.ic_tile_keyboard),
                    mainExecutor
                ) { result ->
                    when (result) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                            Toast.makeText(this, R.string.qs_tile_added, Toast.LENGTH_SHORT).show()
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                            Toast.makeText(this, R.string.qs_tile_already_added, Toast.LENGTH_SHORT).show()
                    }
                }
                return
            }
        }
        Toast.makeText(this, R.string.qs_tile_manual_hint, Toast.LENGTH_LONG).show()
    }

    private fun refreshImeStatus() {
        val isEnabled = ImeSwitchHelper.isOurImeEnabled(this)
        val isActive = ImeSwitchHelper.isOurImeActive(this)

        binding.tvEnableStatus.setText(if (isEnabled) R.string.status_enabled else R.string.status_not_enabled)
        binding.tvEnableStatus.setTextColor(ContextCompat.getColor(this, if (isEnabled) R.color.status_ok else R.color.status_warn))

        binding.tvActiveStatus.setText(if (isActive) R.string.status_active else R.string.status_not_active)
        binding.tvActiveStatus.setTextColor(ContextCompat.getColor(this, if (isActive) R.color.status_ok else R.color.status_warn))

        val instantMode = ImeSwitchHelper.hasInstantAutoSwitch(this)
        binding.tvQsTileMode.setText(if (instantMode) R.string.qs_tile_mode_instant else R.string.qs_tile_mode_standard)
        binding.tvQsTileMode.setTextColor(ContextCompat.getColor(this, if (instantMode) R.color.status_ok else R.color.status_warn))
        val canUseAccessibilityAutoSwitch = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        binding.btnEnableAutoSwitch.visibility = if (!instantMode && canUseAccessibilityAutoSwitch) View.VISIBLE else View.GONE
        binding.btnCopyAdbInstant.visibility = if (instantMode) View.GONE else View.VISIBLE

        KeyboardSwitchTileService.requestTileUpdate(this)
    }

    private fun simpleSeekListener(onChange: (Int, Boolean) -> Unit) =
        object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) { onChange(progress, fromUser) }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        }

    private fun resolveFontTypeface(fontStyle: KeyFontStyle, bold: Boolean): Typeface {
        val style = if (bold) Typeface.BOLD else Typeface.NORMAL
        return when (fontStyle) {
            KeyFontStyle.DEFAULT -> Typeface.create(Typeface.DEFAULT, style)
            KeyFontStyle.MONOSPACE -> Typeface.create(Typeface.MONOSPACE, style)
            KeyFontStyle.SERIF -> Typeface.create(Typeface.SERIF, style)
            KeyFontStyle.SANS_CONDENSED -> Typeface.create("sans-serif-condensed", style)
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    companion object {
        const val EXTRA_REQUEST_MIC = "request_mic_permission"
        private const val URL_SOURCE_CODE = "https://github.com/ammarmohammed79/FloatCol3Keyboard"
        private const val URL_RELEASES_LATEST = "https://github.com/ammarmohammed79/FloatCol3Keyboard/releases/latest"
        private const val MIN_WIDTH_DP = 156
        private const val MIN_KEY_HEIGHT_DP = 28
        private const val MIN_KEY_FONT_SP = 12
        private const val MIN_OPACITY = 40
        private const val MIN_BG_DIM = 15
        private const val MIN_LONG_PRESS_MS = 200
        private const val MIN_HAPTIC_STRENGTH = 10
    }
}
