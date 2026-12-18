# Dear Me (personal build)

A personal habit, routine, journal and focus tracker for Android, modelled on the features of
"Dear Me: Daily Routine Tracker". All text, icons and artwork are original. Everything stays on the phone;
there is no account and no internet use.

## Install on the Redmi Turbo 5

The ready-made APK is `dist/DearMe-1.0.0.apk`.

**Option A — copy the file**
1. Copy `DearMe-1.0.0.apk` to the phone (USB cable, Google Drive, Telegram "Saved messages", etc.).
2. Open it from the Files app. HyperOS will ask to allow installs from that app; allow it, then tap **Install**.
3. If HyperOS shows a "security scan" or "risky app" screen, wait for the scan and choose **Install anyway**
   (it is flagged only because it doesn't come from a store).

**Option B — USB with adb (from this PC)**
1. On the phone: Settings → About phone → tap **OS version** 7 times to unlock Developer options.
2. Settings → Additional settings → Developer options → turn on **USB debugging** and **Install via USB**
   (Xiaomi asks you to sign in to a Mi account for "Install via USB").
3. Plug in the phone, accept the "Allow USB debugging" prompt, then run:

```powershell
D:\Android\Sdk\platform-tools\adb.exe install -r "D:\Projects\task tracking app\dearme-app\dist\DearMe-1.0.0.apk"
```

## Make reminders reliable on HyperOS (important)

Xiaomi kills background apps aggressively. Without these, reminders can arrive late or not at all:

1. **Autostart:** Settings → Apps → Manage apps → Dear Me → turn on **Autostart**.
2. **Battery:** same screen → Battery saver → **No restrictions**.
3. **Notifications:** same screen → Notifications → allow all, and turn on **Lock screen** and **Floating** for
   "Habit reminders".
4. **Lock the app in Recents:** open the Recents screen, long-press Dear Me, tap the lock icon.

The app's **Settings → Make reminders reliable** section shows the status of each of these and has shortcuts to the
right system screens.

## Home-screen widget

Long-press the home screen → Widgets → **Dear Me** → drag "Dear Me · Today" onto the screen. Tap a habit in the widget to
tick it off.

## Features

- **Today:** habits grouped by Morning / Afternoon / Evening / Anytime, week strip to move between days,
  progress card with daily quote, mood check-in, hide-completed, confetti when everything is done; long-press a habit
  and drag it to reorder, or drop it under another section to change its time of day.
- **Habits:** custom or from 100+ ideas in 8 categories; emoji, colour, time of day; repeat every day,
  specific weekdays, N times per week, every N days, days of the month, or once (to-do); count goals with units
  (glasses, minutes, pages, …); subtasks; several reminder times; start/end dates; notes; skip a day; archive.
- **Explore:** 16 ready-made routines (one tap adds all their habits), habit-building articles,
  recommendations based on the setup quiz.
- **Focus:** Pomodoro timer with adjustable focus/break lengths and rounds; tap the time to type a one-off length
  (minutes and seconds, quick 15–90 min buttons, optionally saved as the default); link a habit so each session counts toward it
  (focused minutes add up toward hour goals),
  works with the screen off (alarm + ongoing notification), session history and totals.
- **Journal:** daily mood (5 levels), feelings and reasons tags, writing prompt, gratitude line, mood calendar.
- **Progress:** week / 30-day completion, bar chart, mood trend, streaks (current and best) for each habit,
  per-habit calendar you can tap to fix past days, 10 achievements.
- **Reminders:** per-habit reminders with **Done** and **Snooze 10 min** buttons right in the notification,
  morning plan nudge, evening journal nudge; survive reboots.
- **Settings:** name, light/dark/system theme, week starts Sunday/Monday, morning/evening nudge times, backup to a
  JSON file and restore, retake the quiz, manage/reorder habits, erase all data.

## Build and test

Requires JDK 17 and the Android SDK at `D:\Android\Sdk`.

```powershell
.\gradlew.bat :app:testDebugUnitTest            # 38 logic tests (schedules, streaks, reminders, timer, backup)
.\gradlew.bat :app:connectedDebugAndroidTest    # 15 on-device tests (database, full UI journey, notifications, alarms)
.\gradlew.bat :app:assembleRelease              # APK in app\build\outputs\apk\release
```

The on-device tests were run on an Android 14 emulator. On this PC the emulator needs `-gpu host`; with software
rendering (`swiftshader`) the emulator process itself crashes.
