# FloatCol3 Keyboard

A lightweight, **floating 3-column vertical Android keyboard** (`InputMethodService`) built in Kotlin for fast, comfortable one-handed typing in **English and Arabic** over any app.

## Direct Download (APK)
- **[Download FloatCol3Keyboard-v1.2.0.apk](https://github.com/ammarmohammed79/FloatCol3Keyboard/raw/main/releases/FloatCol3Keyboard-v1.2.0.apk)** (4.6 MB — signed Release APK, Android 7.0+ / API 24–35)
- Or browse the [`releases/`](releases/FloatCol3Keyboard-v1.2.0.apk) folder.

## Screenshots

| Floating 3-Column Keyboard | Setup & 10 Themes | Layout & Sizing Controls | Primary & Secondary Key Editor |
| :---: | :---: | :---: | :---: |
| ![Floating 3-Column Keyboard](screenshots/01-floating-keyboard.jpg) | ![Setup & 10 Themes](screenshots/02-setup-and-themes.jpg) | ![Layout & Sizing Controls](screenshots/03-layout-and-sizing.jpg) | ![Primary & Secondary Key Editor](screenshots/04-key-and-secondary-editor.jpg) |

## Key Features (v1.2.0)

### 1. Floating Vertical 3-Column Layout
- **Direct 3-Column Mode (`3×N`)**: Every letter has its own dedicated key arranged cleanly across 3 columns (English 9×3 with Shift/Caps Lock, Arabic 10×3 with selectable Alphabetical or Frequency-first order, and Numbers/Symbols 7×3).
- **Compact Multi-Tap Mode (`3×4`)**: Ultra-compact 3×4 floating keypad with smart multi-tap letter cycling and a 3-column long-press picker popup.
- **3-Column Bottom Action Row**: Dedicated Backspace (with hold-to-repeat), Space, and context-aware Enter/Search/Send/Done action key.

### 2. True Floating Window Experience
- Built on Android's native `InputMethodService` using `onComputeInsets` with `TOUCHABLE_INSETS_REGION` so touches outside the floating panel pass straight through to the app underneath without resizing the screen or requiring overlay permissions.
- **Free Drag & Magnetic Edge Snap**: Drag the top handle anywhere on screen, snap smoothly to left/right screen edges, or double-tap the handle to jump between left and right sides.
- **Quick Collapse Pill**: Minimize the floating column into a compact draggable pill button (`⌨ 3×`) and tap to reopen instantly.

### 3. Full Primary & Secondary Key Customization
- **Interactive Key Editor**: Tap any key in the companion app's 3-column editor grid (English, Arabic, or Symbols) to change its primary character, symbol, or emoji.
- **Secondary (Long-Press) Characters Editor**: Add, remove, clear, or customize the secondary characters triggered on long press for any key, including quick-add presets for diacritics, punctuation, and emojis.
- **Adjustable Long-Press Speed**: Configure the long-press trigger delay from `200 ms` to `650 ms`. Keys with a single secondary character commit immediately on hold; keys with multiple secondary characters open a floating 3-column variant picker.

### 4. Themes, Button Shapes & Crisp Vector Icons
- **10 Built-In Themes**: Dark Slate, AMOLED Black, Midnight Blue, Emerald Dark, Velvet Rose, Warm Amber, Royal Violet, Cyber Neon, Frost Light, and Ocean Breeze.
- **5 Button Styles**: Rounded, Pill, Sharp, Outlined Glass, and 3D Tactile.
- **Fine-Grained Sizing**: Adjust column width (`156dp – 248dp`), button height (`28dp – 46dp`), key font size (`12sp – 22sp`), bold labels, opacity (`60% – 100%`), and haptic vibration.
- **Crisp Vector Icons**: Custom vector Globe icon for language switching, plus clean Material vector icons for Enter, Search, Send, Done, Next, and Backspace.

## Installation on Android
1. Download [`FloatCol3Keyboard-v1.2.0.apk`](https://github.com/ammarmohammed79/FloatCol3Keyboard/raw/main/releases/FloatCol3Keyboard-v1.2.0.apk) on your Android device and install it (allow installing from unknown sources if prompted).
2. Open **FloatCol3 Keyboard**, tap **Open Keyboard Settings**, and enable **FloatCol3 (3-Column Floating)**.
3. Tap **Choose Input Method**, select **FloatCol3 Keyboard**, and test it directly inside the app's built-in typing area.

## Building from Source
Requirements: JDK 17+, Android SDK 35, Gradle 8.8+.

```bash
git clone https://github.com/ammarmohammed79/FloatCol3Keyboard.git
cd FloatCol3Keyboard
gradle testDebugUnitTest assembleDebug
```

## Project Structure
- `app/src/main/java/com/floatcol3/keyboard/ime/` — `FloatCol3InputMethodService` (floating IME window & touch pass-through)
- `app/src/main/java/com/floatcol3/keyboard/ui/` — `FloatingKeyboardView` & `MainActivity` (floating keyboard UI, settings, and visual key editor)
- `app/src/main/java/com/floatcol3/keyboard/model/` — 3-column layout definitions, 10 themes, key shapes, and custom key override models
- `app/src/main/java/com/floatcol3/keyboard/engine/` — `MultiTapEngine` & `FloatingPositioner` (bounds clamping and edge snapping)
- `app/src/main/java/com/floatcol3/keyboard/data/` — `KeyboardPreferences` (`SharedPreferences` persistence)
- `app/src/test/java/com/floatcol3/keyboard/` — Unit tests covering 3-column invariants, multi-tap logic, positioning, and key overrides
