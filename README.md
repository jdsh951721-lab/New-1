# CYBER SHR 1K — iPhone-style Android Launcher 2.0

An unofficial Android home-screen launcher concept inspired by the clean layout and visual language of iPhone. It is not iOS and is not affiliated with Apple.

## Implemented
- Android HOME/DEFAULT intent filters so the app can be selected as the default launcher.
- Installed-app discovery through `PackageManager` launcher activities.
- App icon grid, app launching, app search, app library toggle.
- Long-press app dialog with Open and Android App Info actions.
- Bottom dock with up to three commonly named apps, App Library, and Settings.
- Dark/light appearance preference saved using SharedPreferences.
- Launcher settings screen and Android default-home role request on Android 10+.
- Futuristic neon styling, gradient background, rounded glass-like panels.
- Control Center-style overlay with clearly labelled demo toggles.

## Build in Android Studio
1. Extract this ZIP.
2. Open the `CYBER_SHR_1K_iPhone_Launcher` folder in Android Studio.
3. Use JDK 17 and allow Gradle sync.
4. Run on an Android device or emulator (Android 8.0/API 26 or later).
5. Open Launcher Settings → Set as default launcher, then select Cyber SHR 1K.

## Important platform notes
- The quick-control buttons are UI demonstrations only; they do not toggle Wi-Fi, airplane mode, battery saver, or other protected system settings.
- Android decides whether the app can become the default Home app. The user must confirm the system prompt.
- The app does not replace the secure lock screen, notification shade, or system Control Center.
- The status-bar clock is a launch-time display; it is not a continuously ticking system clock.
- For production release, add adaptive launcher icons, accessibility testing, automated tests, and a tested Gradle wrapper.
