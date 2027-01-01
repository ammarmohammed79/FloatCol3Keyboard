<p align="center">
  <img src="assets/app-icon.svg" alt="3Cols Floating Keyboard Icon" width="96" height="96" />
</p>

# 3Cols Floating Keyboard

A lightweight, **floating 3-column vertical Android keyboard** (`InputMethodService`) built in Kotlin for fast, comfortable one-handed typing over any app.

## Direct Download (APK)
- **[Download 3ColsFloatingKeyboard-v2.0.0.apk](https://github.com/ammarmohammed79/FloatCol3Keyboard/releases/latest/download/3ColsFloatingKeyboard-v2.0.0.apk)** (Signed Release APK — Android 7.0+ / API 24–35)
- Available on **Komi Store** (`ammarmohammed79/FloatCol3Keyboard`) with automatic Release APK assets, SHA-256 verification, and standard **Fastlane** store metadata.
- Or browse the [`releases/`](releases/) folder for previous builds.

## Screenshots

| Floating 3-Column Keyboard | Setup & Themes | Layout & Sizing Controls | Primary & Secondary Key Editor |
| :---: | :---: | :---: | :---: |
| ![Floating 3-Column Keyboard](screenshots/01-floating-keyboard.jpg) | ![Setup & Themes](screenshots/02-setup-and-themes.jpg) | ![Layout & Sizing Controls](screenshots/03-layout-and-sizing.jpg) | ![Primary & Secondary Key Editor](screenshots/04-key-and-secondary-editor.jpg) |

## Key Features (v2.0.0 — Material 3 Expressive Redesign)

### 1. Material 3 Expressive Design System, Solid Colours & Material You Dynamic Color
- **Solid Colour System & WCAG AA+ Contrast**: All 16 built-in themes (8 Light + 8 Dark), **Material You Dynamic Color** (Android 12+), and Custom Color Picker use crisp opaque tonal surfaces with unit-tested `≥ 4.5:1` WCAG AA+ text contrast (while preserving full user transparency control via the live opacity slider).
- **8-Point Grid System, Surface Hierarchy (L0–L5) & Negative Space**: Engineered around strict `8dp` / `16dp` / `24dp` spacing tokens, `24dp` Expressive Extra-Large containers, full-pill buttons & mode chips, and clean Light/Dark DayNight surface elevation layers.
- **Spring Physics & Expressive Key Shape Morphing**: Every keypress, popup, and collapse/expand transition uses `OvershootInterpolator` spring choreography and dynamic rounded-to-pill corner morphing on press (toggleable in Settings).
- **Fitts's Law Thumb Ergonomics, Optical Alignment & Progressive Disclosure**: Generous `≥ 44dp` bottom action row with a full-pill primary `Enter` CTA, optical icon alignment, and collapsible Progressive Disclosure cards in Settings (`Key Editor`, `Shortcuts`, `Stats`, `Backup`) for clutter-free scannability.

### 2. Independent Floating Word Suggestions Bar & Floating Panel
- **Show Word Suggestions in Floating Bar**: Independently draggable, horizontally scrollable full-pill floating bar displaying up to **6 full-width suggestions** without truncation (double-tap `⋮⋮` grip to auto-dock above the keyboard).
- **Show Word Suggestions in Floating Panel**: Independently draggable `24dp` floating card that automatically side-docks beside the keyboard showing up to **9 suggestions** (featured top word + 2-column grid) with one-tap dismiss (`✕`) and double-tap reset.
- **Flexible Mix-and-Match**: Independently toggle the in-keyboard 3-word strip, Floating Bar, and/or Floating Panel in Settings.

### 3. 28 Global Languages, Korean Hangul Engine & Strict 3-Column Floating Layout
- **28 Built-In Languages in Both Direct (`3×N`) & Compact (`3×4` Multi-Tap) Modes**:
  - **Arabic-Script (5)**: Arabic (Alphabetical or Frequency-first), Kurdish (Sorani), Persian (Farsi), Urdu, Pashto — with optional Eastern Arabic numerals (`٠ ١ ٢ ٣`) toggleable in Settings or via long-press on `123` / `١٢٣`.
  - **Global Latin-Script (14)**: English, Turkish, French, Spanish, Portuguese, Indonesian, German, Vietnamese, Italian, Polish, Dutch, Romanian, Swedish, and Kurdish (Kurmanji) — with native diacritics & accents on dedicated keys and long-press/flick-up variants.
  - **Cyrillic, Greek & Hebrew (5)**: Russian, Ukrainian, Bulgarian, Greek, and Hebrew (including all 5 final Sofit letters).
  - **Asian Scripts (4)**: Hindi (Devanagari), Bengali, Thai, and **Korean (Hangul)** with a pure-Kotlin **Hangul syllable composition engine** (combining Choseong + Jungseong + Jongseong, compound vowels, compound batchim splitting, and step-by-step Backspace decomposition).
- **Automatic Two-Way Quick Settings Tile (`3Cols Keyboard`)**: Tap once in Android's Quick Settings shade to automatically switch from any keyboard to **3Cols Floating Keyboard** — and tap again to return straight to your previous keyboard — with **no "Choose input method" popup** and **no PC/ADB/root** needed on Android 11+.
- **Live In-Keyboard Opacity Slider, Bottom Toolbar, Swipe Down to Collapse & Edge Peek**: Adjust transparency live (`40% – 100%`), place the toolbar at the top or bottom, flick down to collapse, or fold into a slim translucent edge tab.

### 4. Smart Typing, Voice Input, Drawers & Privacy-First Tools
- **Built-In Voice Typing (`🎤`)**: One-tap inline dictation via Android `SpeechRecognizer` with dedicated speech locales for all 28 languages.
- **Double-Space Period, Auto-Capitalization & Symbols Page 2 (`#+=`)**: Auto-Caps across Latin, Cyrillic, and Greek scripts; extended 3-column symbols, currencies, math operators, and Arabic diacritics.
- **Flick-Up Secondary Keys, Spacebar Cursor Swipe, Backspace Word Delete, Editing Pad, Mini Calculator & Smart Clipboard**: Complete productivity toolkit in a strict 3-column silhouette.
- **Custom Photo Background, Fonts, Tap-to-Swap Key Editor & JSON Backup (v4)**: Full customization with zero `INTERNET` permission and 100% on-device local typing stats.

## Installation on Android
1. Download [`3ColsFloatingKeyboard-v2.0.0.apk`](https://github.com/ammarmohammed79/FloatCol3Keyboard/releases/latest/download/3ColsFloatingKeyboard-v2.0.0.apk) on your Android device and install it (or install via **Komi Store**).
2. Open **3Cols Floating Keyboard**, tap **Open Keyboard Settings**, and enable **3Cols Floating Keyboard**.
3. Tap **Choose Input Method**, select **3Cols Floating Keyboard**, and customize your languages, Material 3 Expressive themes, floating suggestion surfaces, and keys.

## Building from Source
Requirements: JDK 17+, Android SDK 35, Gradle 8.8+.

```bash
git clone https://github.com/ammarmohammed79/FloatCol3Keyboard.git
cd FloatCol3Keyboard
gradle testDebugUnitTest assembleDebug
```

## License
Distributed under the [MIT License](LICENSE).
