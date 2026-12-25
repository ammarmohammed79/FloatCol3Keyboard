# FloatCol3 Keyboard

A lightweight, **floating 3-column vertical Android keyboard** (`InputMethodService`) built in Kotlin for fast, comfortable one-handed typing in **English and Arabic** over any app.

## Direct Download (APK)
- **[Download FloatCol3Keyboard-v1.3.0.apk](https://github.com/ammarmohammed79/FloatCol3Keyboard/raw/main/releases/FloatCol3Keyboard-v1.3.0.apk)** (Signed Release APK — Android 7.0+ / API 24–35)
- Or browse the [`releases/`](releases/) folder for previous builds.

## Screenshots

| Floating 3-Column Keyboard | Setup & Themes | Layout & Sizing Controls | Primary & Secondary Key Editor |
| :---: | :---: | :---: | :---: |
| ![Floating 3-Column Keyboard](screenshots/01-floating-keyboard.jpg) | ![Setup & Themes](screenshots/02-setup-and-themes.jpg) | ![Layout & Sizing Controls](screenshots/03-layout-and-sizing.jpg) | ![Primary & Secondary Key Editor](screenshots/04-key-and-secondary-editor.jpg) |

## Key Features (v1.3.0)

### 1. Floating Vertical 3-Column Layout & Gestures
- **Direct 3-Column Mode (`3×N`)**: Dedicated key per letter across 3 vertical columns (English 9×3 with Shift/Caps Lock, Arabic 10×3 with Alphabetical or Frequency-first order, and Numbers/Symbols 7×3).
- **Compact Multi-Tap Mode (`3×4`)**: Ultra-compact 3×4 floating keypad with smart multi-tap cycling and a 3-column long-press picker popup.
- **Precision Gestures**:
  - **Spacebar Cursor Swipe**: Slide left or right on `Space` to move the text cursor character-by-character.
  - **Backspace Word Delete**: Swipe left on `Backspace` to delete an entire word at once; tap or hold for character deletion.
- **True Floating Window & Live Corner Resize**: Built on `InputMethodService` with `TOUCHABLE_INSETS_REGION` so outside touches pass directly through to the active app. Drag the top handle freely, double-tap to jump between screen edges, collapse into a mini pill (`⌨ 3×`), or drag the bottom-right corner grip to resize column width and button height live over any app.

### 2. Optional Smart Features (Toggleable in Settings)
- **3-Word Suggestions Strip (Optional)**: Lightweight bilingual (English & Arabic) 3-word suggestion bar that learns words you type frequently. Can be enabled or disabled anytime in settings.
- **Built-in 3-Column Emoji Panel (Optional)**: Organized 3-column emoji drawer with category tabs and recent emojis. Can be shown or hidden anytime in settings.
- **Smart Clipboard Manager**: Automatically remembers copied text in a compact floating drawer with 1-tap pasting and long-press pinning for reusable snippets (emails, addresses, greetings).
- **Auto-Return from `123` (Optional)**: Automatically switches back to letters when pressing `Space` after typing numbers or punctuation.

### 3. 16 Built-In Themes (8 Light + 8 Dark) + Custom Colors
- **8 Light Themes**: Frost Light, Pure Paper, Ocean Breeze, Warm Cream, Mint Fresh, Sakura Pink, Soft Lavender, and Desert Sand.
- **8 Dark Themes**: Dark Slate, AMOLED Black, Midnight Blue, Emerald Dark, Velvet Rose, Warm Amber, Royal Violet, and Cyber Neon.
- **Custom Theme Picker**: Pick your own panel, button, and accent colors with automatic high-contrast text calculation.
- **5 Button Styles**: Rounded, Pill, Sharp, Outlined Glass, and 3D Tactile.
- **Unified Crisp Vector Icons**: Vector icons for Globe (language switch), Shift / Caps Lock, Enter / Search / Send / Done / Next, Backspace, Emoji, Clipboard, and Resize grip.

### 4. Full Primary & Secondary Key Editor + JSON Backup
- **Primary & Secondary Long-Press Editor**: Tap any key in the companion app's 3-column editor grid to customize its main character, symbol, or emoji, and manage its long-press secondary characters using visual removable chips and quick-add presets.
- **Adjustable Long-Press Speed (`200ms – 650ms`)**: Single secondary characters commit directly on hold with a quick visual flash badge; multiple secondary characters open a 3-column floating picker.
- **Vibration Strength (`10% – 100%`) & Optional Click Sound**.
- **Backup & Restore (JSON)**: Export your custom keys, secondary characters, and theme settings to a JSON file and restore them anytime.

## Installation on Android
1. Download [`FloatCol3Keyboard-v1.3.0.apk`](https://github.com/ammarmohammed79/FloatCol3Keyboard/raw/main/releases/FloatCol3Keyboard-v1.3.0.apk) on your Android device and install it (allow installing from unknown sources if prompted).
2. Open **FloatCol3 Keyboard**, tap **Open Keyboard Settings**, and enable **FloatCol3 (3-Column Floating)**.
3. Tap **Choose Input Method**, select **FloatCol3 Keyboard**, and try it directly in the built-in test area.

## Building from Source
Requirements: JDK 17+, Android SDK 35, Gradle 8.8+.

```bash
git clone https://github.com/ammarmohammed79/FloatCol3Keyboard.git
cd FloatCol3Keyboard
gradle testDebugUnitTest assembleDebug
```

## License
Distributed under the [MIT License](LICENSE).
