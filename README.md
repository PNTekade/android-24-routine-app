# Daily Routine 24h Android App (v2.0)

## What's Fixed in v2.0
1. **No More "Google Drive sign-in canceled" Errors:** Removed the unconfigured OAuth sign-in prompt that failed on debug APKs.
2. **Native Local Data Storage (`LocalStorageManager.kt`):** Automatically saves all schedule edits and checkboxes to internal device storage (`filesDir/daily_routine_state.json`) + WebView `localStorage` + Android Auto Backup (`android:allowBackup="true"`).
3. **Zero-Setup Google Drive & Device Backup/Restore:** Tap **Backup (Drive / Local)** or **Restore Backup** to save/load `daily_routine_backup.json` directly via Android's native Storage Access Framework (supports Google Drive and local folders with zero OAuth/SHA-1 setup).
4. **Custom Shree Logo (`shree.png`):** Generated all Android launcher icons (`mipmap-mdpi` through `mipmap-xxxhdpi`, square & round) and embedded `shree.png` inside the app header.

## Build the APK
- **Android Studio:** Open `DailyRoutineApp` → **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
- **GitHub Actions:** Push to `main` → **Actions → Build Android APK → Download `DailyRoutineApp-v2-debug-apk`**.
