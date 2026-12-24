# Project 01 — English 365

A branded, offline-first Android release app for the original Project 01 English 365 content calendar.

## App features
- Full-year 2027 calendar: January 1 = Day 1; December 31 = Day 365.
- Monthly navigation and full-plan search.
- Original daily challenge details, hooks, filming concepts, success criteria, and notes.
- Local practice/publishing check-ins, TikTok links, 1–5 performance scores, and reflections.
- Day-to-day navigation, one-tap challenge sharing, and hook copying.
- Progress dashboard with totals, consecutive practice streak, pillar tracking, and average performance.
- CSV export plus JSON progress backup.
- Local-only tracking with Android system backup support.

## Branding and release
- Custom adaptive launcher icon and Android 12+ splash screen.
- Branded dark interface with gradients, transitions, and accessible touch targets.
- Release build is non-debuggable and uses application ID `com.projectcypher.english365`.
- App version: 1.1.0 (versionCode 2).

## Build
The GitHub Actions workflow runs `gradle assembleRelease` and publishes the unsigned release APK as the `Project-01-English-Tracker-Release-Unsigned` artifact. Sign that APK with a private release keystore before distribution. Never commit a release keystore or signing password to this repository.
