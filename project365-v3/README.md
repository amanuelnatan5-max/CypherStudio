# PROJECT 365 — Native Edition 3.0

Windows-first, Android-compatible training software built with Kotlin and Compose Multiplatform.

## Open in Android Studio

1. Open Android Studio.
2. Choose Open.
3. Select this project365-v3 folder.
4. Use Android Studio's embedded JDK 17 or newer when prompted.
5. Wait for Gradle sync.

Modules:
- composeApp — shared Compose UI and Windows desktop application.
- androidApp — Android launcher using the shared UI.

## Build commands

From this folder, with Gradle 8.13 and JDK 17:

    gradle :composeApp:compileKotlinDesktop
    gradle :composeApp:packageReleaseExe :composeApp:packageReleaseMsi
    gradle :androidApp:assembleDebug

GitHub Actions runs these checks and publishes the Windows EXE/MSI and Android debug APK as one workflow artifact.

## Training schedule

- Monday: calves, upper legs, abs and chest.
- Tuesday: forearms, biceps and triceps.
- Wednesday: calves, upper legs, abs and chest.
- Thursday: recovery.
- Friday: calves, upper legs, forearms and abs.
- Saturday: calves, forearms, arms and chest.
- Sunday: full recovery.

Default: two timed sets per movement; Settings allows three. Work sets and rest periods advance automatically. The only manual workout action is Skip Break.

## Important behavior

- Workout view lives inside the main application; Calendar, Workout, Progress and Settings remain accessible.
- Switching tabs or moving focus to another app pauses the countdown.
- Windows uses a normal decorated desktop window, a visible taskbar entry and a visible Windows taskbar.
- F11 maximizes the window without hiding the taskbar; Escape restores the normal window.
- Progress and preferences are saved locally.
- Desktop coaching uses the installed Windows speech voice, preferring an available male English voice. Music and the metallic service bell are generated locally.
- Android uses the device's installed text-to-speech engine and local audio generation.

## Performance

The UI is intentionally lightweight: no web browser control, no large animation video assets, no cloud runtime and no nutrition module. Exercise demonstrations are drawn with Compose Canvas and interpolated joint rigs.
