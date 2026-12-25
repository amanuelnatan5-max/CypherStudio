# PROJECT 365 — Native Edition v3.1

Windows-first bodyweight workout companion built with Kotlin and Compose Multiplatform.

## Included
- Native Windows desktop app with the normal Windows title bar, taskbar and app controls.
- F11 toggles full-screen; Escape exits full-screen.
- Calendar, Workout, Progress and Settings are tabs inside one application window.
- 2027 weekly workout plan based on the supplied five-day/two-recovery-day schedule.
- Shared catalog with all 17 requested bodyweight exercises and individual animated movement profiles.
- Automatic timed work sets and recovery transitions. The only manual workout action is Skip Break.
- Workout pauses when the app loses focus or you move to another tab; it resumes when you return to Workout.
- Original synthesized motivational music and service-bell sound effects.
- Short optional spoken cues using an available English voice, with independent music/coach toggles and volume controls.
- Achievement milestones for first session, 7, 30, 100 and 261 completed sessions.
- Monthly measurements: weight, chest, waist, arms, thighs and calves.
- Local progress storage on Windows and Android.
- Email/share backup action: Windows saves a JSON backup and opens the default email client; Android opens the system share chooser.

## Open in Android Studio
1. Open Android Studio.
2. Choose Open and select the repository root.
3. Allow Gradle sync to finish.
4. Run the androidApp target on an Android device, or run the desktop run task.

The repository includes the Gradle Wrapper (gradlew.bat on Windows).

## Build
Windows installer:

    .\gradlew.bat :composeApp:packageReleaseDistributionForCurrentOS

Android release APK:

    .\gradlew.bat :androidApp:assembleRelease

GitHub Actions builds both platforms and uploads the Windows installer and Android APK as separate artifacts.

## Stack
- Kotlin Multiplatform 2.5.0
- Compose Multiplatform 1.13.0
- Android Gradle Plugin 9.4.1
- Gradle 9.6
- Android API 37.1 / minimum API 24

All exercise artwork, music and audio effects are original PROJECT 365 content rather than copied from another workout app.