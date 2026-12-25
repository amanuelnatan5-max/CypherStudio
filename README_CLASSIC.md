# PROJECT 365 — Classic Desktop Restore

This branch restores the earlier WPF/WebView2 desktop application that the owner preferred.

## What this branch is

- Classic .NET 8 WPF + WebView2 Windows desktop app.
- The v2.1 UI polish and v2.2 automatic workout flow/service bell changes are included.
- No v2.3 taskbar-hiding kiosk patch.
- No v2.4 vector-animation/coach redesign.
- This branch is the source baseline for Claude to continue from while preserving the existing UI.

## Files for Claude

- `CLAUDE_PROMPT.md` — full implementation instructions. Give this to Claude together with the extracted app project.
- `Project365Native/source.b64.*` — original compressed source archive parts.
- `Project365Native/polish.b64.*` and `Project365Native/workout-update.b64` — classic v2.1/v2.2 patch data.
- `.github/workflows/project365-native.yml` — existing Windows build and installer workflow.
- `.github/workflows/export-classic-source.yml` — exports the fully extracted, patched source as a ZIP artifact for Claude.

## Build

The existing GitHub Actions workflow builds a Windows x64 self-contained desktop application and installer. Open **Actions** and download the `PROJECT_365_Classic_Source_Handoff` artifact to get the complete source in a conventional folder structure.

## Important

Do not apply the v2.3 kiosk/taskbar-hiding patch or the v2.4 vector redesign. Preserve the classic interface and normal Windows taskbar behavior.
