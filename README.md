# PROJECT 365 — Native Edition v3

A Windows-first bodyweight workout companion built with Kotlin and Compose Multiplatform. The shared UI and workout rules also target Android through a separate native Android entry-point module.

## What is in this first v3 source milestone

- Native desktop window with normal Windows controls and taskbar behavior.
- F11 toggles full-screen; Escape exits full-screen.
- Calendar, Workout, Progress, and Settings remain inside one application window.
- The 2027 weekly schedule follows the supplied five-training-day / two-recovery-day plan.
- Shared exercise catalogue covers calves, upper legs, forearms, biceps, triceps, abs, and chest.
- Timed work sets advance automatically. There is no Complete Set button.
- The only in-session action for shortening recovery is Skip Break.
- The session pauses when the window loses focus or the user navigates away from Workout.
- Completed workout dates persist locally on Windows and Android.
- Each exercise family has its own smooth articulated 2D movement guide.

## Open in Android Studio

1. Open Android Studio.
2. Choose **Open** and select this repository folder.
3. Allow Gradle sync to complete.
4. Run the **composeApp** configuration on an Android device, or run the desktop Gradle task.

Android Studio with Kotlin Multiplatform support is required. The CI build generates and commits the Gradle Wrapper on the first successful Windows build, so subsequent local builds can use gradlew.bat.

## Build targets

Windows desktop installer (from a terminal after the wrapper is available):

    .\gradlew.bat :composeApp:packageReleaseDistributionForCurrentOS

Android release APK:

    .\gradlew.bat :androidApp:assembleRelease

Artifacts are produced by the GitHub Actions workflow **PROJECT 365 v3 - Native multiplatform build**.

## Technical stack

- Kotlin Multiplatform 2.5.0
- Compose Multiplatform 1.13.0
- Android Gradle Plugin 9.4.1
- Gradle 9.6
- Windows x64 desktop and Android API 24+

## Project principles

- The workout screen is not a modal or a separate trapped window.
- Full-screen is opt-in and temporary; the ordinary Windows taskbar and window controls remain available.
- Timers advance automatically; rest can be skipped manually.
- Local progress is persisted without a nutrition module.
- Exercise artwork and audio are original PROJECT 365 assets, not copied from another workout app.
