# ARISE — Daily Timetable, Streaks & AI Activity Logger (Android)

An Android app built with Kotlin, Jetpack Compose, Material 3, Room, AlarmManager, Home/Lock Screen AppWidgets, and Google ML Kit on-device OCR.

## Features
- **Daily Timetable & Live Tracker**: Plan time-blocked schedules across **7 Life Aspects** (*Health, Knowledge, Career, Wealth, Relationship, Spirituality, Lifestyle*) with full-screen editors, zero-scroll category grids, and an inline 2-tap time picker.
- **Ideal Schedule (All-Days Template)**: Create a master routine from the top bar and apply it to any day in one tap.
- **Dual Reminder System**: Choose between **Push Notifications** (*Mark Done* & *Snooze 5m*) and full-screen **Alarm Clock** alerts (`AlarmManager.setAlarmClock` + ringtone/vibration).
- **Home & Custom Photo Lock Screen Widget**: Modern frosted dark-glass widget with live streak badge, progress bar, and one-tap task check-off.
- **Fibonacci Streaks & Achievement Badges**: Independent streak tracking for **full days** and **every task separately**, unlocking achievement badges at Fibonacci milestones (`1, 2, 3, 5, 8, 13, 21, 34, 55, 89, 144, 233, 377`).
- **Sleep Schedule & Live Tracker**: Set target bedtime/wake-up times and log exact sleep start & wake-up timestamps with history.
- **Unscheduled Activity Logger + On-Device AI Screenshot Extractor**: Log ad-hoc activities manually or scan any screenshot with Google ML Kit OCR to auto-fill title, life aspect, duration, timestamp, energy impact, and notes.
- **Enhance (+3) Suggestions**: Recommends 3 tailored unscheduled activities filtered by all 7 aspects or specific selected aspects.

## Build & Test
```bash
./gradlew testDebugUnitTest assembleDebug
```
