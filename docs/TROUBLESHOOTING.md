# Troubleshooting

- **Workflow fails:** Open the failed GitHub Actions step and read its first error. Confirm the repository contains the complete `windows/`, `android/`, and `.github/` folders.
- **Windows app says ffmpeg.exe missing:** Download and extract the `CypherStudio-Windows` artifact from a successful workflow run; keep `ffmpeg.exe` beside `CypherStudio.exe`.
- **Phone camera preview is unavailable:** Camera streaming is not implemented in this MVP. The Android companion currently displays permission and local network information only.
- **Windows screen recording fails:** Check that `ffmpeg.exe` is beside `CypherStudio.exe`, that Windows allows desktop capture, and that the recording folder is writable.
- **MP4 does not finalize:** Use the app's Stop button and wait for FFmpeg to finish writing the file before closing the app.
- **Windows security warning:** The app is unsigned. Use only a build from your own GitHub repository.
