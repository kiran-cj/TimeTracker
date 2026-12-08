# TimeTracker

A small Android app that tracks the hours you spend on each of your jobs or tasks, one day at a time, so that at the end of the month you have your own record to check against your payslip.

## Why

Part-time and shift work often gets paid on hours that someone else recorded. Keeping your own log is the easiest way to double-check your pay, but only if logging takes almost no effort. TimeTracker asks you at the right moments instead of waiting for you to remember. The same approach works for hours that aren't paid, like study, a side project or the gym.

## How it works

1. **Set up a job or task.** Give it a name and colour, and say whether it's **paid work**. For paid work you add your pay per hour, and the app estimates your pay. Other tasks track hours only. Every job has its own reminder times.
2. **Morning question** (default 7:00 AM): *"Café: working today?"* with **Yes** and **No** buttons right on the notification.
3. **Evening question** (default 6:00 PM, only if you tapped Yes): tap it to set **Start** and **End** on scroll wheels in 30-minute steps, plus an optional unpaid break. Too early? Tap **Remind me in 1 hour**.
4. **Month view:** a calendar where days you worked are filled in the job's colour with their hours, and other days are greyed out. Above it are total hours, days worked and estimated pay. Below it is a day-by-day list. An **All** tab combines every job, and you can share the month as text.

You can add, edit or delete any day by hand, and change a job's times or rate whenever you like.

```
7:00 AM  "Working today?" ── No ──▶ day marked off
              │
             Yes
              ▼
6:00 PM  "How was your shift?" ── Remind me in 1 hour
              │
            tap
              ▼
   Start / End wheels + break ──▶ saved ──▶ month totals & pay
```

## Install

Every push to `main` builds a signed APK with GitHub Actions and publishes it under **Releases**. On your phone, open the latest release, download `TimeTracker.apk` and install it. You need to allow installs from your browser. New builds install over the old one and keep your data.

## Tech

Kotlin, Jetpack Compose (Material 3), Room (SQLite) for storage, and AlarmManager for reminders. Reminders are set again after a reboot or clock change. Minimum Android version is 8.0 (API 26).

## File structure

```
app/src/main/java/com/timetracker/app/
├── MainActivity.kt         Entry point; opens the hours editor when a notification is tapped
├── TimeTrackerApp.kt       App start-up: notification channel and reminder scheduling
├── TimeText.kt             Time/duration formatting and the 30-minute wheel slots
├── data/
│   ├── Entities.kt         Job (name, colour, paid?, rate, reminder times) and Entry (one day's hours)
│   ├── Dao.kt              Database queries
│   ├── AppDatabase.kt      Room database
│   └── Prefs.kt            Small app settings (last selected job)
├── notify/
│   ├── Scheduler.kt        Sets each job's morning and evening alarms
│   ├── Notifier.kt         Builds the notifications and their buttons
│   └── Receivers.kt        Handles alarms, Yes/No/Remind buttons, and reboot
└── ui/
    ├── AppRoot.kt          Screen switching and first-time setup
    ├── HomeScreen.kt       Job tabs, month summary, calendar and day list
    ├── MonthCalendar.kt    Coloured month grid
    ├── EntryEditor.kt      Start/End wheels, break and note for one day
    ├── JobEditor.kt        Create or edit a job and its reminders
    ├── Wheel.kt            Half-hour scroll wheel
    └── Theme.kt            Colours
.github/workflows/build.yml  Builds the APK and publishes a release on every push
```

## Build it yourself

Open the project in Android Studio and press Run, or from a terminal run `./gradlew assembleRelease`. The APK ends up in `app/build/outputs/apk/release/`.
