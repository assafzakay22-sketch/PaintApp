# PaintApp (Android)

A modern Android painting application built with Kotlin, Jetpack Compose, and Material 3.

## Features
- **Drawing Tools**: Smooth freehand brush (quadratic Bezier smoothing), Eraser, Line, Rectangle, and Circle.
- **Color & Stroke Controls**: 13-color palette, adjustable brush size (`2`–`64`), and opacity (`10%`–`100%`).
- **History**: Undo, Redo, and Clear Canvas with confirmation dialog.
- **Export**: Save artwork as PNG to `Pictures/PaintApp` or share via Android's share sheet.

## Build & Test
```bash
gradle testDebugUnitTest
gradle assembleDebug
```

## GitHub Actions APK Build
The workflow at `.github/workflows/build-apk.yml` runs on `push`, `pull_request`, and manual `workflow_dispatch`:
1. Runs `gradle testDebugUnitTest`
2. Builds `app/build/outputs/apk/debug/app-debug.apk` with `gradle assembleDebug`
3. Uploads the APK as the `paint-app-debug-apk` workflow artifact
