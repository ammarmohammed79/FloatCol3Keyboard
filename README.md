<p align="center">
  <img src="assets/app-icon.svg" alt="3Cols Floating Keyboard Icon" width="96" height="96" />
</p>

# 3Cols Floating Keyboard

A lightweight, **floating 3-column vertical Android keyboard** (`InputMethodService`) built in Kotlin for fast, comfortable one-handed typing over any app.

## Direct Download (APK)
- **[Download 3ColsFloatingKeyboard-v1.4.1.apk](https://github.com/ammarmohammed79/FloatCol3Keyboard/raw/main/releases/3ColsFloatingKeyboard-v1.4.1.apk)** (Signed Release APK — Android 7.0+ / API 24–35)
- Or browse the [`releases/`](releases/) folder for previous builds.

## Screenshots

| Floating 3-Column Keyboard | Setup & Themes | Layout & Sizing Controls | Primary & Secondary Key Editor |
| :---: | :---: | :---: | :---: |
| ![Floating 3-Column Keyboard](screenshots/01-floating-keyboard.jpg) | ![Setup & Themes](screenshots/02-setup-and-themes.jpg) | ![Layout & Sizing Controls](screenshots/03-layout-and-sizing.jpg) | ![Primary & Secondary Key Editor](screenshots/04-key-and-secondary-editor.jpg) |

## Key Features (v1.4.1)

### 1. Floating Vertical 3-Column Layout & Multi-Language Support
- **6 Optional Languages**: Arabic (Alphabetical or Frequency-first), English, Kurdish (Sorani), Persian (Farsi), Turkish, and French — enable only the languages you want on the Globe key cycle.
- **Direct 3-Column (`3×N`) & Compact Multi-Tap (`3×4`)**: Every key grid and utility pad follows a strict 3-column vertical silhouette.
- **True Floating Window**: Uses `InputMethodService` with `TOUCHABLE_INSETS_REGION` so touches outside the keyboard pass directly to the app underneath without resizing the screen.
- **Independent Portrait & Landscape Position Memory**: Remembers separate floating coordinates for portrait and landscape orientations.
- **Live Corner Resize & Translucent Edge Peek Tab**: Drag the bottom-right corner grip to resize column width and key height live over any app, or collapse the keyboard into a slim translucent edge tab (`Edge Peek`) or classic floating pill.

### 2. High-Speed Gestures, Editing Pad & Mini Calculator
- **Flick-Up for Instant Secondary Character**: Swipe up on any key to immediately insert its first secondary character without waiting for the long-press timer (toggleable in settings).
- **Spacebar Cursor Swipe & Backspace Word Delete**: Slide horizontally on `Space` to move the cursor character-by-character; swipe left on `Backspace` to delete an entire word.
- **3-Column Text Editing Pad**: Dedicated floating drawer with `Select All`, 4-way directional arrows, toggleable `Select` mode, `Start`/`End`, `Cut`, `Copy`, `Paste`, and `Undo`.
- **Built-In 3-Column Mini Calculator**: Compute arithmetic expressions (`+`, `-`, `×`, `÷`, `(`, `)`, decimals) directly on the keyboard and insert the result into any chat or note with one tap.

### 3. Privacy, Smart Optional Tools & Text Shortcuts
- **Automatic Password Field Protection & Incognito Mode**: Automatically disables suggestions and word learning inside password fields, plus a one-tap **Incognito** toggle that pauses learning and clipboard capture.
- **Text Shortcuts (Snippets)**: Define custom triggers (e.g., `@@` → email address, `omw` → `On my way!`) that expand automatically on `Space` or via the suggestions bar.
- **Optional 3-Word Suggestions Strip & 3-Column Emoji Drawer**: Both can be independently enabled or disabled anytime in settings.
- **Smart Clipboard Manager**: Automatically tracks recent copied text with 1-tap pasting and long-press pinning (`📌`).

### 4. 16 Light/Dark Themes, Auto Day/Night, Key Swap & JSON Backup
- **8 Light Themes**: Frost Light, Pure Paper, Ocean Breeze, Warm Cream, Mint Fresh, Sakura Pink, Soft Lavender, and Desert Sand.
- **8 Dark Themes**: Dark Slate, AMOLED Black, Midnight Blue, Emerald Dark, Velvet Rose, Warm Amber, Royal Violet, and Cyber Neon.
- **Auto Day/Night Theme & Custom Color Picker**: Automatically switch between your chosen Daytime Light Theme and Nighttime Dark Theme following Android system Dark Mode, or create your own custom color palette.
- **Primary & Secondary Key Editor + Tap-to-Swap**: Edit any key's primary and long-press/flick-up secondary characters, or enable **Swap Mode** to swap any two keys (including their secondary characters) in two taps.
- **JSON Backup & Restore**: Export and import all custom keys, secondary characters, shortcuts, languages, and theme settings as JSON.

## Installation on Android
1. Download [`3ColsFloatingKeyboard-v1.4.1.apk`](https://github.com/ammarmohammed79/FloatCol3Keyboard/raw/main/releases/3ColsFloatingKeyboard-v1.4.1.apk) on your Android device and install it.
2. Open **3Cols Floating Keyboard**, tap **Open Keyboard Settings**, and enable **3Cols Floating Keyboard**.
3. Tap **Choose Input Method**, select **3Cols Floating Keyboard**, and customize your themes, languages, shortcuts, and keys.

## Building from Source
Requirements: JDK 17+, Android SDK 35, Gradle 8.8+.

```bash
git clone https://github.com/ammarmohammed79/FloatCol3Keyboard.git
cd FloatCol3Keyboard
gradle testDebugUnitTest assembleDebug
```

## License
Distributed under the [MIT License](LICENSE).
