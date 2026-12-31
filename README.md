<p align="center">
  <img src="assets/app-icon.svg" alt="3Cols Floating Keyboard Icon" width="96" height="96" />
</p>

# 3Cols Floating Keyboard

A lightweight, **floating 3-column vertical Android keyboard** (`InputMethodService`) built in Kotlin for fast, comfortable one-handed typing over any app.

## Direct Download (APK)
- **[Download 3ColsFloatingKeyboard-v1.9.0.apk](https://github.com/ammarmohammed79/FloatCol3Keyboard/releases/latest/download/3ColsFloatingKeyboard-v1.9.0.apk)** (Signed Release APK — Android 7.0+ / API 24–35)
- Available on **Komi Store** (`ammarmohammed79/FloatCol3Keyboard`) with automatic Release APK assets, SHA-256 verification, and standard **Fastlane** store metadata.
- Or browse the [`releases/`](releases/) folder for previous builds.

## Screenshots

| Floating 3-Column Keyboard | Setup & Themes | Layout & Sizing Controls | Primary & Secondary Key Editor |
| :---: | :---: | :---: | :---: |
| ![Floating 3-Column Keyboard](screenshots/01-floating-keyboard.jpg) | ![Setup & Themes](screenshots/02-setup-and-themes.jpg) | ![Layout & Sizing Controls](screenshots/03-layout-and-sizing.jpg) | ![Primary & Secondary Key Editor](screenshots/04-key-and-secondary-editor.jpg) |

## Key Features (v1.9.0)

### 1. Independent Floating Word Suggestions Bar & Floating Panel
- **Show Word Suggestions in Floating Bar**: An independently draggable, horizontally scrollable floating suggestion pill hovering above (or anywhere around) the keyboard showing up to **6 full-width suggestions** without truncation — double-tap the drag grip (`⋮⋮`) to auto-dock back above the keyboard.
- **Show Word Suggestions in Floating Panel**: An independently draggable multi-row floating card that automatically side-docks beside the 3-column keyboard showing up to **9 suggestions** at a glance (featured top suggestion + 2-column grid) with one-tap dismiss (`✕`) and double-tap auto-dock reset.
- **Flexible Mix-and-Match**: Independently toggle the built-in in-keyboard 3-word strip, the Floating Bar, and/or the Floating Panel in Settings, with saved independent positions and automatic theme/opacity matching.

### 2. 28 Global Languages, Korean Hangul Engine & Strict 3-Column Floating Layout
- **28 Built-In Languages in Both Direct (`3×N`) & Compact (`3×4` Multi-Tap) Modes**:
  - **Arabic-Script (5)**: Arabic (Alphabetical or Frequency-first), Kurdish (Sorani), Persian (Farsi), Urdu, Pashto — with optional Eastern Arabic numerals (`٠ ١ ٢ ٣`) toggleable in Settings or via long-press on `123` / `١٢٣`.
  - **Global Latin-Script (14)**: English, Turkish, French, Spanish, Portuguese, Indonesian, German, Vietnamese, Italian, Polish, Dutch, Romanian, Swedish, and Kurdish (Kurmanji) — with native diacritics & accents on dedicated keys and long-press/flick-up variants.
  - **Cyrillic, Greek & Hebrew (5)**: Russian, Ukrainian, Bulgarian, Greek, and Hebrew (including all 5 final Sofit letters).
  - **Asian Scripts (4)**: Hindi (Devanagari), Bengali, Thai, and **Korean (Hangul)** with a built-in pure-Kotlin **Hangul syllable composition engine** (combining Choseong + Jungseong + Jongseong, compound vowels, compound batchim splitting, and step-by-step Backspace decomposition).
- **Live Language Search & Dynamic Key Editor**: Search across all 28 languages in Settings, toggle active Globe-cycle languages with a live counter, and edit primary or secondary keys for any of the 28 languages.
- **Automatic Two-Way Quick Settings Tile (`3Cols Keyboard`)**: Tap once in Android's Quick Settings shade to automatically switch from any keyboard to **3Cols Floating Keyboard** — and tap again to return straight to your previous keyboard — with **no "Choose input method" popup** and **no PC/ADB/root** needed on Android 11+ (powered by Android's privacy-first `SoftKeyboardController.switchToInputMethod` API, plus automatic Quick Settings shade dismissal on Android 12+).
- **Live In-Keyboard Opacity Slider**: Tap the opacity drop icon in the floating toolbar to reveal a compact `40% – 100%` slider + one-tap presets (`50%`, `70%`, `85%`, `100%`) and adjust floating transparency live over any app.
- **Thumb-Friendly Bottom Toolbar, Swipe Down to Collapse & Edge Peek**: Place the floating quick toolbar at the top or bottom, flick down on the top drag bar to collapse immediately, or fold into a slim translucent edge tab (`Edge Peek`) or classic floating pill.
- **Direct 3-Column (`3×N`) & Compact Multi-Tap (`3×4`)**: Every key grid and utility pad follows a strict 3-column vertical silhouette with independent Portrait & Landscape position memory and live corner resizing.

### 3. Smart Typing, Voice Input & Extended Symbols
- **Built-In Voice Typing (`🎤`)**: One-tap inline dictation via Android `SpeechRecognizer` with dedicated speech locales for all 28 languages.
- **Double-Space Period & Auto-Capitalization**: Optional toggles to convert rapid double-space into `. ` and automatically capitalize sentence starts across Latin, Cyrillic, and Greek scripts.
- **Symbols Page 2 (`#+=`)**: Extended 3-column symbol layout with currencies (`$`, `€`, `£`, `¥`, `₹`), math operators, arrows, quotes/brackets, and Arabic diacritics/ornaments (`َ ُ ِ ّ ْ ً ٌ ٍ ﴿ ﴾`) for Arabic-script languages.
- **Flick-Up Instant Secondary Characters & Optional Corner Hints**: Swipe up on any key to immediately insert its first secondary character, and optionally hide corner secondary hints for an ultra-clean minimal look.
- **Spacebar Cursor Swipe, Backspace Word Delete, Editing Pad & Mini Calculator**: Slide on `Space` to move the cursor, swipe left on `Backspace` to delete a word, or open the 3-column **Editing Pad** and **Mini Calculator** drawers.

### 4. Customizable Toolbar, Quick Profiles & Privacy-First Tools
- **Customizable Floating Toolbar**: Independently show or hide `Clipboard`, `Edit Pad`, `Calculator`, `Emoji`, `Live Opacity`, `Voice Mic`, and `Incognito` icons.
- **One-Tap Quick Profiles**: Switch instantly between **Chat**, **Gaming / Video**, and **Work / Code**.
- **Local Typing Stats (100% On-Device)**: Private counters for words typed, keystrokes, shortcuts expanded, and peak WPM — paused automatically in Incognito & password fields.
- **Text Shortcuts (Snippets), Optional Suggestions & Smart Clipboard**: Custom triggers (e.g., `@@`, `omw`), script-aware word suggestions, optional 3-column emoji drawer, and clipboard history with long-press pinning (`📌`).

### 5. Custom Photo Background, Fonts, 16 Themes & JSON Backup
- **Custom Photo Background**: Pick any photo from your gallery as the floating keyboard background with an adjustable **Dim Overlay (`15% – 85%`)**.
- **Key Font Styles & 5 Button Shapes**: Choose between `Default`, `Monospace`, `Serif`, and `Condensed` fonts and 5 button styles (`Rounded`, `Pill`, `Sharp`, `Outlined`, `3D Tactile`).
- **16 Built-In Themes (8 Light + 8 Dark), Auto Day/Night & Custom Colors**: Automatic system Dark Mode theme switching plus a Custom Hex Color Picker.
- **Primary & Secondary Key Editor + Tap-to-Swap & JSON Backup (v4)**: Edit any key's primary and secondary characters across all 28 languages, swap any two keys in two taps, and back up or restore everything as JSON.

## Installation on Android
1. Download [`3ColsFloatingKeyboard-v1.9.0.apk`](https://github.com/ammarmohammed79/FloatCol3Keyboard/releases/latest/download/3ColsFloatingKeyboard-v1.9.0.apk) on your Android device and install it (or install via **Komi Store**).
2. Open **3Cols Floating Keyboard**, tap **Open Keyboard Settings**, and enable **3Cols Floating Keyboard**.
3. Tap **Choose Input Method**, select **3Cols Floating Keyboard**, and customize your languages, floating suggestion surfaces, themes, toolbar, and keys.

## Building from Source
Requirements: JDK 17+, Android SDK 35, Gradle 8.8+.

```bash
git clone https://github.com/ammarmohammed79/FloatCol3Keyboard.git
cd FloatCol3Keyboard
gradle testDebugUnitTest assembleDebug
```

## License
Distributed under the [MIT License](LICENSE).
