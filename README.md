# Tide & Horizon (v1.0)

Offline minimalist sunset fishing & aquarium game built with Kotlin, Jetpack Compose, and Room Database.

## Build APK on GitHub Actions (Recommended)

This repository includes `.github/workflows/build-apk.yml`, which automatically builds the APK whenever you push to `main` or `master` (or trigger manually under the **Actions** tab):

1. Push the project to your GitHub repository.
2. Open the **Actions** tab → select **Build Android APK**.
3. Download **`TideAndHorizon-debug-apk`** from the workflow run artifacts.

## Build APK Locally

1. Restore the debug keystore from `debug.keystore.base64`:
   - **macOS / Linux:** `base64 -d debug.keystore.base64 > debug.keystore`
   - **Windows (PowerShell):** `[IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content debug.keystore.base64 -Raw)))`
2. Build the debug APK:
   - **macOS / Linux:** `./gradlew assembleDebug`
   - **Windows:** `gradlew.bat assembleDebug`
3. Find the output APK at `app/build/outputs/apk/debug/app-debug.apk`.
