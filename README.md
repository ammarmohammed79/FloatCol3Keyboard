<p align="center">
  <img src="assets/app-icon.svg" alt="3Cols Floating Keyboard Icon" width="96" height="96" />
</p>

# 3Cols Floating Keyboard

A lightweight, **floating 3-column vertical Android keyboard** (`InputMethodService`) built in Kotlin for fast, comfortable one-handed typing over any app.

## Direct Download (APK)
- **[Download 3ColsFloatingKeyboard-v1.5.0.apk](https://github.com/ammarmohammed79/FloatCol3Keyboard/raw/main/releases/3ColsFloatingKeyboard-v1.5.0.apk)** (Signed Release APK — Android 7.0+ / API 24–35)
- Or browse the [`releases/`](releases/) folder for previous builds.

## Screenshots

| Floating 3-Column Keyboard | Setup & Themes | Layout & Sizing Controls | Primary & Secondary Key Editor |
| :---: | :---: | :---: | :---: |
| ![Floating 3-Column Keyboard](screenshots/01-floating-keyboard.jpg) | ![Setup & Themes](screenshots/02-setup-and-themes.jpg) | ![Layout & Sizing Controls](screenshots/03-layout-and-sizing.jpg) | ![Primary & Secondary Key Editor](screenshots/04-key-and-secondary-editor.jpg) |

## Key Features (v1.5.0)

### 1. Floating Vertical 3-Column Layout & Live Controls
- **Live In-Keyboard Opacity Slider**: Tap the opacity drop icon in the floating toolbar to reveal a compact `40% – 100%` slider + one-tap presets (`50%`, `70%`, `85%`, `100%`) and adjust floating transparency live over any app.
- **6 Optional Languages**: Arabic (Alphabetical or Frequency-first), English, Kurdish (Sorani), Persian (Farsi), Turkish, and French — enable only the languages you want on the Globe key cycle, and **long-press the Globe key** to open Android's system IME picker.
- **Direct 3-Column (`3×N`) & Compact Multi-Tap (`3×4`)**: Every key grid and utility pad follows a strict 3-column vertical silhouette.
- **True Floating Window**: Uses `InputMethodService` with `TOUCHABLE_INSETS_REGION` so touches outside the keyboard pass directly to the app underneath without resizing the screen.
- **Independent Portrait & Landscape Position Memory**: Remembers separate floating coordinates for portrait and landscape orientations.
- **Live Corner Resize, Translucent Edge Peek Tab & Smooth Animations**: Drag the bottom-right corner grip to resize column width and key height live, collapse into a slim translucent edge tab (`Edge Peek`) or floating pill, and enjoy subtle open/collapse and drawer transitions.

### 2. Smart Typing, Voice Input & Extended Symbols
- **Built-In Voice Typing (`🎤`)**: One-tap inline dictation via Android `SpeechRecognizer` matching the active keyboard language.
- **Double-Space Period & Auto-Capitalization**: Optional toggles to convert rapid double-space into `. ` and automatically capitalize sentence starts in Latin scripts.
- **Symbols Page 2 (`#+=`)**: Extended 3-column symbol layout with currencies (`$`, `€`, `£`, `¥`, `₹`), math operators, arrows, quotes/brackets, and Arabic diacritics/ornaments (`َ ُ ِ ّ ْ ً ٌ ٍ ﴿ ﴾`) for RTL scripts.
- **Flick-Up Instant Secondary Characters**: Swipe up on any key to immediately insert its first secondary character without waiting for the long-press timer.
- **Spacebar Cursor Swipe & Backspace Word Delete**: Slide horizontally on `Space` to move the cursor character-by-character; swipe left on `Backspace` to delete an entire word.
- **3-Column Text Editing Pad & Mini Calculator**: Dedicated floating drawers for `Select All`, arrows, `Select` mode, `Cut`/`Copy`/`Paste`/`Undo`, and live arithmetic evaluation with 1-tap result insertion.

### 3. Customizable Toolbar, Quick Profiles & Privacy-First Tools
- **Customizable Floating Toolbar**: Independently show or hide `Clipboard`, `Edit Pad`, `Calculator`, `Emoji`, `Live Opacity`, `Voice Mic`, and `Incognito` icons from the top toolbar.
- **One-Tap Quick Profiles**: Switch instantly between **Chat**, **Gaming / Video** (compact semi-transparent + Edge Peek), and **Work / Code** (wide + monospace + editing tools).
- **Local Typing Stats (100% On-Device)**: Private counters for words typed, keystrokes, shortcuts expanded, and peak WPM — stored strictly locally, automatically paused in Incognito & password fields, with one-tap reset.
- **Automatic Password Field Protection & Incognito Mode**: Automatically disables suggestions, word learning, and stats inside password fields, plus a one-tap **Incognito** toggle.
- **Text Shortcuts (Snippets), Optional Suggestions & Smart Clipboard**: Custom triggers (e.g., `@@`, `omw`), optional 3-word suggestions bar, optional 3-column emoji drawer, and clipboard history with long-press pinning (`📌`).

### 4. Custom Photo Background, Fonts, 16 Themes & JSON Backup
- **Custom Photo Background**: Pick any photo from your gallery as the floating keyboard background (clipped cleanly to rounded corners) with an adjustable **Dim Overlay (`15% – 85%`)** for crisp key legibility.
- **Key Font Styles**: Choose between `Default`, `Monospace`, `Serif`, and `Condensed`.
- **16 Built-In Themes (8 Light + 8 Dark), Auto Day/Night & Custom Colors**: Frost Light, Pure Paper, Ocean Breeze, Warm Cream, Mint Fresh, Sakura Pink, Soft Lavender, Desert Sand, Dark Slate, AMOLED Black, Midnight Blue, Emerald Dark, Velvet Rose, Warm Amber, Royal Violet, Cyber Neon, plus Auto Day/Night switching and Custom Hex Color Picker.
- **Primary & Secondary Key Editor + Tap-to-Swap**: Edit any key's primary and long-press/flick-up secondary characters, or swap any two keys in two taps.
- **JSON Backup & Restore (v3)**: Export and import all settings, toolbar preferences, font style, custom keys, secondary characters, shortcuts, languages, and themes as JSON.

## Installation on Android
1. Download [`3ColsFloatingKeyboard-v1.5.0.apk`](https://github.com/ammarmohammed79/FloatCol3Keyboard/raw/main/releases/3ColsFloatingKeyboard-v1.5.0.apk) on your Android device and install it.
2. Open **3Cols Floating Keyboard**, tap **Open Keyboard Settings**, and enable **3Cols Floating Keyboard**.
3. Tap **Choose Input Method**, select **3Cols Floating Keyboard**, and customize your themes, toolbar, photo background, profiles, and keys.

## Building from Source
Requirements: JDK 17+, Android SDK 35, Gradle 8.8+.

```bash
git clone https://github.com/ammarmohammed79/FloatCol3Keyboard.git
cd FloatCol3Keyboard
gradle testDebugUnitTest assembleDebug
```

## License
Distributed under the [MIT License](LICENSE).
