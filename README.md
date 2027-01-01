# Daily Routine 24h Android App

Complete Android project containing the 24-hour (96 × 15-minute slots) daily routine HTML planner with Google Drive (`appDataFolder`) sync.

## Option 1: Build APK in Android Studio
1. Unzip this folder and open it in **Android Studio**.
2. Wait for Gradle sync to finish.
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Your APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Option 2: Build APK Automatically Without Android Studio (GitHub Actions)
1. Upload the unzipped contents to a new GitHub repository (`main` branch).
2. Open the **Actions** tab → **Build Android APK**.
3. Download `DailyRoutineApp-debug-apk` from the workflow artifacts.

## Enabling Google Drive Sync
1. Open Google Cloud Console → Enable **Google Drive API**.
2. Configure the OAuth Consent Screen with scope `https://www.googleapis.com/auth/drive.appdata`.
3. Create an Android OAuth Client ID using package name `com.example.dailyroutine` and your SHA-1 fingerprint (`./gradlew signingReport`).
