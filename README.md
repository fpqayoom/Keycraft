# KeyCraft — Android keyboard starter

A native Android keyboard foundation using Kotlin, Jetpack Compose, and `InputMethodService`.

## Included
- Compose dashboard with keyboard activation and selection shortcuts
- A real Android IME service
- Canvas-drawn QWERTY keyboard
- Letter, shift, backspace, number/symbol, space, and enter actions
- Futuristic dark visual styling

## Open and build
1. Install Android Studio (a version supporting Android Gradle Plugin 8.10.1) and Android SDK 35.
2. Open this folder in Android Studio.
3. Let Gradle sync complete.
4. Connect an Android device or start an emulator.
5. Run the `app` configuration.
6. In KeyCraft, tap **Enable KeyCraft** and enable it in Android's keyboard settings.
7. Return to KeyCraft and tap **Choose keyboard**, then select KeyCraft.

You can also use Android Studio's Build > Build Bundle(s) / APK(s) > Build APK(s).

## Important
- This is the first working foundation, not the complete product.
- Text is committed through Android's `InputConnection`; the keyboard does not send typed text to a server.
- The starter intentionally does not include autocorrection, prediction, swipe typing, custom layouts, or theme editing yet.
- Some special keys (such as Enter) behave differently depending on the focused app and its `EditorInfo` configuration.
- Test on a physical device as well as an emulator.
