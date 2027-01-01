# KeyCraft

<p align="center">
  <strong>A keyboard you can shape around the way you type.</strong><br/>
  A customizable Android keyboard built with Kotlin and Jetpack Compose.
</p>

<p align="center">
  <a href="https://github.com/fpqayoom/Keycraft/actions/workflows/android.yml"><img src="https://github.com/fpqayoom/Keycraft/actions/workflows/android.yml/badge.svg" alt="Android build"/></a>
  <img src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white" alt="Android"/>
  <img src="https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"/>
  <img src="https://img.shields.io/badge/status-Active%20development-8B5CF6" alt="Active development"/>
</p>

KeyCraft is an Android input method designed to go beyond a conventional keyboard. It brings together configurable layouts, directional key gestures, smart typing tools, themes, shortcuts, and advanced keyboard controls in one project.

> **Project status:** KeyCraft is actively being developed. Features and settings are evolving, and some capabilities—especially glide typing—are still experimental or unfinished. This repository should be treated as a work in progress, not a claim that every planned feature is production-ready.

---

## Contents

- [What makes KeyCraft different](#what-makes-keycraft-different)
- [Feature overview](#feature-overview)
- [Smart typing and languages](#smart-typing-and-languages)
- [Customization studios](#customization-studios)
- [Keyboard tools](#keyboard-tools)
- [Privacy and sensitive input](#privacy-and-sensitive-input)
- [Technology stack](#technology-stack)
- [Getting started](#getting-started)
- [Build the APK](#build-the-apk)
- [Enable KeyCraft on Android](#enable-keycraft-on-android)
- [Project structure](#project-structure)
- [Development status](#development-status)
- [Contributing](#contributing)
- [License](#license)

---

## What makes KeyCraft different

Most keyboards focus on a fixed layout and a familiar set of keys. KeyCraft explores a more flexible approach:

- **Make the keyboard yours:** customize layouts, key assignments, appearance, and behavior.
- **Do more from each key:** use directional gestures and configurable actions instead of relying only on taps.
- **Tune the typing experience:** control autocorrection, suggestions, word completion, and other smart-typing behavior.
- **Bring desktop-style controls to Android:** configure additional keys and actions for workflows that need more than a standard mobile keyboard.

The goal is simple: make a keyboard that adapts to its user, rather than forcing every user into the same typing style.

## Feature overview

### Custom keyboard layouts

- Layout templates and custom layout editing.
- Configurable key assignments and key actions.
- Layout management and switching.
- Advanced key editing foundations for building a keyboard around a preferred workflow.

### Directional gestures

KeyCraft includes a gesture system built around eight directions from a key:

| Direction | Gesture |
|---|---|
| ↖ | Up-left |
| ↑ | Up |
| ↗ | Up-right |
| ← | Left |
| → | Right |
| ↙ | Down-left |
| ↓ | Down |
| ↘ | Down-right |

Gesture behavior can be configured, including gesture enablement, directional repeat, continuous direction changes, and response settings. The exact options available depend on the current implementation and selected key/layout.

### Smart typing

- Word suggestions and autocomplete.
- Word completion and next-word suggestions.
- Configurable autocorrection behavior.
- Spelling-check support.
- Personal dictionary and learned-word preferences.
- Text expansion shortcuts for frequently used phrases.

### Appearance and interaction

- Theme Studio for keyboard appearance customization.
- Keyboard sizing and layout-related settings.
- Key-press visual feedback.
- Optional sound and haptic feedback controls where supported by the device and current settings.

### Productivity tools

- Clipboard history and paste tools.
- Text expansion shortcuts.
- Floating keyboard options.
- Backup and restore support for supported KeyCraft data.
- Additional keyboard actions and desktop-style key support.

---

## Smart typing and languages

KeyCraft's smart-typing settings are designed to let users choose how much assistance they want while typing.

Depending on the active configuration, users can control:

- Suggestions.
- Autocorrection.
- Next-word suggestions.
- Word completion.
- Spelling check.
- Personal dictionary.
- Personalized learning.
- Autocorrection mode.

The project includes bundled dictionary data for these language codes:

| Code | Language |
|---|---|
| ar | Arabic |
| de | German |
| en | English |
| es | Spanish |
| fr | French |
| hi | Hindi |
| it | Italian |
| pt | Portuguese |
| ru | Russian |
| tr | Turkish |
| ur | Urdu |

Language availability and behavior can vary as language support continues to develop. Dictionary assets include their own attribution/notice file at `app/src/main/assets/dictionaries/NOTICE.txt`.

---

## Customization studios

KeyCraft is organized around dedicated areas for configuring different parts of the keyboard.

| Studio / area | Purpose |
|---|---|
| **Layout Editor** | Create and manage keyboard layouts and key arrangements. |
| **Key Editor** | Configure individual keys and their actions. |
| **Gesture Studio** | Assign actions to the eight directions around a key and tune gesture behavior. |
| **Theme Studio** | Customize keyboard colors and visual styling. |
| **Text Expansion Studio** | Manage shortcuts that expand into longer text. |
| **Smart Typing Settings** | Tune suggestions, autocorrection, completion, spelling, and learning preferences. |

The studios are part of an evolving project. Screens, controls, and available options may change as the implementation is refined.

---

## Keyboard tools

KeyCraft also contains supporting tools intended to make everyday typing more flexible:

- **Clipboard tools:** access saved clipboard entries and paste text when appropriate.
- **Floating keyboard:** configure the floating keyboard behavior.
- **Backup and restore:** manage supported app and keyboard configuration data.
- **Keyboard actions:** use actions such as select all, copy, paste, tab, enter, and supported physical-key events.
- **Key feedback:** configure available press feedback and repeat behavior.

---

## Privacy and sensitive input

A keyboard is a sensitive part of a device. KeyCraft's input service includes handling for sensitive editor fields.

- Password-style fields and editors marked with Android's no-personalized-learning flag are treated as sensitive.
- Clipboard-history capture is scoped to an active, visible, non-sensitive input session.
- Clipboard text is not automatically inserted into the focused field merely because it was copied or cut; the user must invoke a paste action.
- The Android input service commits text through Android's `InputConnection`.

Please review the implementation and permissions in the source before using a development build with sensitive information. Privacy behavior should be tested whenever clipboard, learning, or input-service code changes.

---

## Technology stack

- **Language:** Kotlin
- **UI:** Jetpack Compose and Material 3
- **Android integration:** Android `InputMethodService` and `InputConnection`
- **Build:** Gradle Kotlin DSL
- **Compile SDK:** 35
- **Minimum Android version:** Android 6.0 (API 23)
- **Java compatibility:** Java 17

Application ID: `com.keycraft.keyboard`

---

## Getting started

### Requirements

- Android Studio with support for the project's Android Gradle Plugin version (8.10.1).
- Android SDK Platform 35.
- JDK 17.
- An Android device or emulator running Android 6.0 (API 23) or later.

### Open the project

1. Clone or download this repository.
2. Open the project root in Android Studio.
3. Allow Gradle sync to complete.
4. Connect an Android device or start an emulator.
5. Select the `app` run configuration.
6. Run the application.

If you are building from a terminal, use an installed Gradle version compatible with the project's Android Gradle Plugin. This repository currently uses the system Gradle command in its GitHub Actions workflow.

## Build the APK

In Android Studio:

1. Open **Build**.
2. Select **Build Bundle(s) / APK(s)**.
3. Select **Build APK(s)**.
4. When the build completes, use the notification's APK link to locate the output.

The debug APK is normally generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### GitHub Actions

The repository includes an Android workflow at `.github/workflows/android.yml`.

It runs on pushes, pull requests, and manual dispatch. The workflow:

1. Checks out the repository.
2. Sets up JDK 17.
3. Sets up Gradle.
4. Builds the debug APK.
5. Compiles the instrumentation-test APK.
6. Uploads the generated APK files as the `keycraft-debug-apk` workflow artifact.

Open the repository's **Actions** tab, select a successful run, and download the artifact from its **Artifacts** section. A workflow build does not by itself mean the APK has been tested on every physical device.

---

## Enable KeyCraft on Android

After installing the APK:

1. Open **KeyCraft**.
2. Tap **Enable KeyCraft**.
3. Android will open the available input-method settings. Enable **KeyCraft Keyboard**.
4. Return to KeyCraft.
5. Tap **Choose keyboard** and select KeyCraft.
6. Open any text field to try the keyboard.

Android's settings screens differ between manufacturers, so the exact labels and navigation may vary.

---

## Project structure

A quick guide to the main source files:

```text
Keycraft/
├── .github/
│   └── workflows/
│       └── android.yml
├── app/
│   └── src/
│       ├── androidTest/       # Instrumentation tests
│       └── main/
│           ├── assets/
│           │   └── dictionaries/
│           ├── java/com/keycraft/keyboard/
│           │   ├── MainActivity.kt
│           │   ├── KeyCraftImeService.kt
│           │   ├── KeyCraftKeyboardView.kt
│           │   ├── SmartTypingEngine.kt
│           │   ├── UnifiedKeyboard*.kt
│           │   ├── *StudioScreen.kt
│           │   └── *Store.kt
│           └── res/
└── README.md
```

The `*Store.kt` files generally contain persistence or state-management responsibilities; the screen files provide the corresponding UI areas.

---

## Development status

KeyCraft is being built in stages. The current codebase contains working implementations across several keyboard systems, while other areas remain under active refinement.

| Area | Status |
|---|---|
| Android input method foundation | Implemented |
| Custom layouts and key editing | Implemented; ongoing refinement |
| Eight-direction gesture engine | Implemented; ongoing refinement |
| Gesture configuration | Implemented; UI and behavior evolving |
| Theme Studio | Implemented; ongoing refinement |
| Smart typing and dictionary support | Implemented; ongoing refinement |
| Text expansion | Implemented |
| Clipboard tools | Implemented |
| Backup and restore | Implemented |
| Glide / swipe typing | Experimental and not yet considered complete |
| Performance and device compatibility | Ongoing testing |

“Implemented” does not mean every possible device, app text field, language, or edge case has been verified. Please report reproducible issues with device details and steps.

---

## Contributing

Contributions, bug reports, and thoughtful suggestions are welcome.

Before opening a pull request:

1. Check existing issues and discussions to avoid duplicate work.
2. Keep changes focused and explain the user-facing behavior they affect.
3. Preserve existing keyboard settings and user data during migrations or tests.
4. Test input behavior in multiple apps and, where possible, on a physical device.
5. Include screenshots or a short recording for UI changes.
6. Describe what you tested and what remains unverified.

For bug reports, include:

- Device model and Android version.
- KeyCraft build or commit.
- Steps to reproduce.
- Expected behavior and actual behavior.
- Logs or screenshots when useful (remove personal or sensitive text first).

---

## License

No repository-wide license has been specified yet. Until a license is added, do not assume that the project is available for unrestricted reuse, redistribution, or modification. Dictionary assets may have separate terms; see their notice file.

---

<p align="center">
  <strong>KeyCraft</strong><br/>
  <em>Build your keyboard. Shape your typing.</em>
</p>
