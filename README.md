# SmartAlarm Android App (v6.0)

Offline Android alarm, events, calendar, hydration reminder, timer/stopwatch, and tasks app built with **Kotlin, Jetpack Compose (Material 3), Room (migrations v1->v2->v3->v4), DataStore, and AlarmManager**.

## What's New in v6.0
- **Lock-Screen Half-Page Photo Ringing Screen**: Top half shows the animated ringing bell, live tabular clock, alarm title, and category. Bottom half shows your attached photo (if set) with a high-contrast frosted Snooze & Dismiss dock. Works directly on the lock screen without unlocking.
- **Auto-Selected Category on New Alarm**: Tapping `+` while viewing a category or inside an Events category card automatically pre-selects that category in the editor.
- **Export & Import Backup (JSON)**: Save all alarms, categories (with volumes), water logs, tasks, and preferences to a `.json` file and import (Merge or Replace) on any future version or phone.
- **Compact Alarm Cards (2–3 Line Titles)**: Tighter balanced spacing with full readable titles like `"Dr appointment for Mom"`, 4dp left category color stripe, baseline-locked `tnum` clock, Skip Next pill, and delete confirmation.
- **Events View**: Dedicated Events tab where listed categories (Anniversary, Birthday, Bills, Medicine, etc.) appear as distinct cards on the same page with all their alarms and countdowns.
- **Calendar Week View**: Switch smoothly between Month, Week, and Agenda views with category color dots and day-by-day alarm schedules.
- **Enhanced Settings**:
  - Toggle to auto-enable non-repeating (one-time) alarms on save
  - Dark Mode selector (System / Light / Dark)
  - Multiple Themes (`Ocean Indigo` original default, `Emerald Sage`, `Amber Sunset`, `Rose Quartz`, `Nordic Slate`)
  - Haptic Feedback toggle wired across interactive UI controls
  - Per-category Volume sliders (0%–100%) in Settings and per-alarm volume slider in the Create/Edit Alarm sheet

## How to Build the APK on GitHub (No Coding Needed)
1. Unzip this file on your computer or phone. Make sure you upload the **contents** (folders `.github`, `app`, and files `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `.gitignore`, `README.md`) directly into the root of your GitHub repository — not inside an extra folder.
2. Open your GitHub repository and click the **Actions** tab at the top.
3. Click **Build SmartAlarm APK** on the left (it starts automatically after uploading, or click **Run workflow**).
4. Wait about 3–5 minutes until the green checkmark appears.
5. Click the finished workflow run, scroll down to **Artifacts**, and click **SmartAlarm-debug-apk** to download the zip containing `app-debug.apk`.
6. Transfer `app-debug.apk` to your Android phone, tap it, allow "Install unknown apps" if asked, and install.
