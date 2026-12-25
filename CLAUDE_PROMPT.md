# Claude handoff — PROJECT 365 Classic Desktop

You are working on the existing PROJECT 365 Windows desktop application. The owner prefers the earlier classic interface. Your first responsibility is to PRESERVE that interface and improve the app inside its established design language. Do not replace the app with a new design, framework, or visual system.

## Non-negotiable starting point

- This project is the classic .NET 8 WPF + WebView2 Windows desktop application.
- The source archive has already been extracted and the v2.1 polish and v2.2 automatic-workout patches have been applied in this handoff.
- The existing interface is the approved visual baseline. Keep its layout, navigation, colors, typography, spacing, cards, exercise screen composition, and overall look.
- Do NOT migrate this project to Kotlin, Compose Multiplatform, MAUI, Electron, a browser/PWA, or a new application architecture.
- Do NOT replace the UI with a new design or a generic dashboard.
- Do NOT add the v2.3 kiosk/taskbar-hiding patch or the later v2.4 vector UI redesign.
- Do NOT make the application hide the Windows taskbar. The normal Windows taskbar and app taskbar button must remain available.
- Do NOT open a separate trapped workout window. Workout must remain inside the main application navigation.

## Primary objective

Finish and polish the classic PROJECT 365 application while preserving the existing interface. Add functionality as a careful extension of the current app, not as a redesign. Make the actual source changes; do not stop after writing a plan or describing what should be done.

## Required app behavior

### Windows desktop behavior
1. It must install and run as a normal Windows desktop application with its own icon, title, taskbar entry, and standard window controls.
2. The default mode must be a normal resizable Windows window. Full-screen is optional and reversible: F11 enters/exits it; Escape exits full-screen.
3. Never hide or disable the Windows taskbar. Never set ShowInTaskbar=False.
4. Calendar, Workout, Progress, and Settings must remain accessible from the main app navigation.
5. Workout must not trap the user. There must always be an obvious route back to Calendar and other tabs.
6. If the app loses focus or the user navigates away from Workout, pause the timer and audio without losing the current exercise/set/remaining time. When the user returns to Workout, show a clear Resume control or resume only if that behavior is already deliberately implemented and tested.

### 2027 training plan
Use this exact weekly structure:
- Monday: Calves + Upper legs + Abs + Chest
- Tuesday: Forearms + Biceps + Triceps
- Wednesday: Calves + Upper legs + Abs + Chest
- Thursday: Recovery
- Friday: Calves + Upper legs + Forearms + Abs
- Saturday: Calves + Forearms + Arms + Chest
- Sunday: Full recovery

Exercise catalogue:
- Calves: standing calf raises, single-leg calf raises
- Upper legs: squats, lunges, Bulgarian split squats, glute bridges
- Forearms: wrist curls, reverse wrist curls, hammer curls, grip holds
- Biceps: self-resisted curls
- Triceps: diamond push-ups, close-grip push-ups
- Abs: reverse crunches, leg raises, planks
- Chest: regular push-ups

Keep the training plan bodyweight-focused, no gym-equipment requirement, no nutrition module, and a maximum 30-minute session. Default to 2 sets per exercise (allow 2–3 where the existing settings model supports it). Keep the app's existing progression and recovery logic; do not invent exercise claims or form-grading features.

### Workout operation — hands-free first
1. Work intervals, rest intervals, set counting, exercise transitions, and workout completion must be driven by the timer automatically.
2. The user is standing in front of a camera with the PC some distance away. Do not require them to press Complete Set, Next Exercise, or similar buttons.
3. The only normal manual workout control should be Skip Break (and a clear Pause/Resume control for safety/focus recovery).
4. Pausing must freeze the countdown exactly; returning must not reset the session.
5. Display the current exercise, set, remaining time, next exercise, and overall progress clearly from a distance.
6. Use a service bell / kitchen-bell sound for set and rest transitions, not a harsh beep.

### Exercise demonstrations
- The owner disliked the later vector-animation redesign. Do not repeat that visual style or replace the approved screen with a large generic stick figure.
- Keep the existing workout UI and its proportions.
- Add original, exercise-specific movement demonstrations as a contained visual component within the existing exercise area. They should be visually polished, natural, smooth, and genuinely distinct for the individual exercise.
- Do not copy proprietary frames, character art, audio, or code from Leap Fitness Group / Six Pack in 30 Days.
- Do not present generic two-frame crossfades as sophisticated articulated animation.
- Prefer a consistent, attractive athlete illustration style with connected joints/body segments or a small set of original rendered sprites, and use clear movement cycles that match each exercise. If a movement cannot be represented accurately, show a restrained visual preview rather than a misleading animation.
- Do not add Correct vs. incorrect form grading or form-scoring guidance.

### Audio
- Keep sound settings optional and independent.
- Add original, low-volume motivational instrumental music that can be included in the user's PC screen recording.
- Add short, natural, friendly male-style English coach cues only at useful moments (start, transition, break, completion). Do not read every screen label, exercise description, or setting aloud.
- Use a suitable installed English male voice when available; choose a relaxed, slower-than-normal speaking rate. Provide volume and enable/disable settings.
- Use original music, voice prompts and sound design. Do not extract or copy the exact commercial app's recordings or soundtrack.
- Audio must stop or pause when the workout pauses, the app loses focus, or the user leaves Workout.
- Service bell should be warm and pleasant, with separate finish chime if appropriate.

### Progress, achievements, and backup
- Preserve the existing local progress data and progress screen.
- Include completed workout count, exercise/session history, monthly review, and the existing measurement fields if already present.
- Add achievement unlocks for meaningful milestones (first session, 7, 30, 100, and annual completion). Use a brief tasteful animation, not an intrusive full-screen interruption.
- Provide a practical backup/export workflow that saves progress to a JSON or CSV file. Offer an email/share route using the user's default email client; do not silently upload data or require credentials.
- Never delete or reset existing user data as part of an update or uninstall. If a schema change is necessary, migrate data safely.

## Design direction

- Preserve the classic interface exactly as the visual reference.
- Keep the existing dark, premium, minimal design language and accent colors.
- Maintain readable type sizes and strong contrast.
- Add motion only where it improves clarity or makes exercise demonstrations feel alive.
- Avoid gratuitous glow, excessive particles, oversized gradients, noisy backgrounds, and busy dashboards.
- The app should feel calm, focused, premium, and practical for someone exercising in front of a camera.
- The screen recording should look intentional and clean.

## Hardware constraints

The owner's PC is low-powered: Windows 10 Pro 64-bit, Intel i5-4300U (2 cores / 4 threads), 6 GB RAM, Intel HD graphics, HDD, 1600×900 display. Keep CPU, memory, disk and GPU use low. Do not add heavy 3D engines or continuously repaint the entire UI. Prefer lightweight 2D animation and local assets.

## Required workflow — do this, do not just describe it

1. Inspect the full project and understand its existing WPF/WebView2 structure before editing.
2. Run the existing build and record the baseline result.
3. Preserve the existing design and navigation.
4. Implement the requested changes in small, coherent commits.
5. Add or update automated checks for timer state transitions, pause/resume, navigation, and data persistence where practical.
6. Build the Windows x64 self-contained app and compile the Inno Setup installer.
7. Verify that the installer and published app contain the expected assets and dependencies.
8. Test the normal window, taskbar visibility, F11/Escape behavior, navigation away/back from Workout, automatic set progression, Skip Break, focus pause, service bell, music and coach toggles, and backup export.
9. Test a full workout flow with a shortened test timer and then verify the production timing.
10. Report exactly what was built and tested. Distinguish automated test results from things that still require testing on the owner's PC.

## Git and delivery rules
- Work on the branch `project365-classic-restore` (or create a dedicated feature branch from it).
- Do not push directly to `main`.
- Keep the existing WPF project and installer workflow.
- Keep the normal taskbar behavior; remove any taskbar-hiding or kiosk code if encountered.
- Do not report a feature as complete unless it exists in the source and the packaged app and has been tested.
- When finished, provide the exact changed-file list, build result, installer location/artifact, and any remaining limitations.
- Do not ask the user to repeat requirements already written in this prompt.
- Do not stop after analysis: implement, build, verify, and package.

Start by inspecting the source and preserving the approved classic UI. Then work through the required functionality.

## Critical GitHub source-of-truth requirement

The initial handoff is an extracted source snapshot. Before making feature changes, put the complete extracted project under the repository path:

`Project365Native/source/`

Commit all actual source files, XAML, C#, HTML, CSS/JS assets, icons, manifests, and installer files as normal Git-tracked files. Do not leave the only editable source trapped in `source.b64.*` files or in a temporary Actions artifact.

Update `.github/workflows/project365-native.yml` so that future builds use the committed `Project365Native/source/` directory directly:
- Remove the step that reconstructs the source from `source.b64.*`.
- Remove the v2.1/v2.2 patch-application steps after their changes have been incorporated into the committed source.
- Keep the .NET 8 restore/publish, WebView2 bootstrapper handling, Inno Setup compilation, and installer artifact upload.
- Ensure the workflow never reapplies kiosk mode, hides the taskbar, or injects the rejected vector redesign.
- Keep the branch filter on `project365-classic-restore`.

The deliverable must be a self-contained GitHub branch where Claude's edits are visible, reviewable, and reproducible from the committed source. Do not merely change the ZIP or an Actions-only temporary folder.
