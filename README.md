# CYPHER STUDIO — MVP repository

Cypher Studio is an offline-first Windows + Android companion MVP.

## What this build implements
- Windows desktop shell with a single recording workflow.
- PC desktop capture to MP4 using FFmpeg `gdigrab` (FFmpeg is bundled by the GitHub Actions workflow).
- Android companion app that displays the phone's local IP address and requests camera permission.
- Recording folder selection, timer, start/stop, and independent PC-screen recording.

## Not yet implemented in this MVP
This repository is an early MVP, not the complete studio requested. It implements PC screen recording and an Android permission/network-information companion only. It does **not** implement a camera stream, phone remote control, Android screen capture, phone microphone transport/muxing, multi-source timestamp synchronization, pause/resume, editable picture-in-picture layouts, or final 9:16 composition/export. The Windows phone-connect control is disabled rather than pretending those features work. These need a subsequent tested implementation pass.

## Build without compiling on your PC
1. Create a GitHub repository and upload the contents of this folder.
2. Open the repository's **Actions** tab.
3. Enable Actions if GitHub asks.
4. Run **Build Cypher Studio** (or push a commit and let it run).
5. Open the completed workflow run and download `CypherStudio-Windows` and `CypherStudio-Android`.
6. Install the Windows package on Windows 10 x64. Install the APK on your Samsung phone and grant Camera permission.
7. Install and open the Android companion to verify it launches and displays network/permission information. Phone-to-PC streaming is not included in this MVP.

The Windows workflow publishes a self-contained .NET app folder with FFmpeg beside it, packaged as a ZIP artifact. The Android workflow produces a debug APK for testing.

## Requirements
- Windows 10 x64.
- Android 8.0+ (API 26+).
- Same local network for phone camera preview.
- Camera permission on Android.
- Windows Firewall may ask whether to allow local-network access.

## START HERE
See `START_HERE.txt` for the click-by-click path.
