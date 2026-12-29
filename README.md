# MORPH

**MORPH** is a native Android productivity and life-management app built with **Kotlin** and **Jetpack Compose**, designed with an Apple-inspired **Liquid Glass / Glassmorphism** interface and smooth motion.

It brings four essential productivity tools into one cohesive experience:
- **Notes** — Rich local note-taking with folders, tags, pinning, favorites, checklists, and auto-save
- **Focus (Pomodoro Timer)** — Customizable focus/break intervals with animated countdown rings and background foreground-service support
- **Calendar** — Monthly, weekly, and daily agenda views with color-coded events
- **Reminders & Notifications** — Priority-based, recurring local reminders powered by Android notification APIs

---

## Tech Stack

- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose + Material 3 (custom Liquid Glass design system)
- **Architecture:** MVVM (UI Layer → ViewModels → Repositories → Room / DataStore)
- **Local Storage:** Room Database + DataStore Preferences
- **Concurrency:** Kotlin Coroutines & Flow
- **Navigation:** Navigation Compose
- **Background Work & Alerts:** Foreground Service, WorkManager & AlarmManager

---

## Project Structure

```text
app/src/main/java/com/morph/app/
├── MorphApp.kt                  # Application entry point
├── MainActivity.kt              # Single-activity Compose host
├── data/
│   ├── local/                   # Room entities, DAOs, database, DataStore
│   └── repository/              # Repositories bridging data & ViewModels
├── service/                     # Pomodoro foreground service & alarm receivers
└── ui/
    ├── theme/                   # Colors, typography, Liquid Glass surfaces
    ├── components/              # Reusable glass cards, buttons, bars
    ├── navigation/              # Navigation graph & floating bottom bar
    └── screens/
        ├── home/                # Main dashboard
        ├── notes/               # Notes list & distraction-free editor
        ├── focus/               # Pomodoro timer & focus stats
        ├── calendar/            # Calendar & daily agenda
        └── reminders/           # Reminders & notification settings
```

---

## Development Roadmap

- [x] **Phase 1:** Project setup and GitHub integration
- [x] **Phase 2:** Design system, typography, colours, glass surfaces & navigation
- [x] **Phase 3:** Main dashboard
- [x] **Phase 4:** Notes module with local Room database
- [x] **Phase 5:** Pomodoro timer with background foreground service
- [x] **Phase 6:** Calendar module
- [x] **Phase 7:** Reminders & Android notifications
- [x] **Phase 8:** Animation refinement & performance optimisation
- [x] **Phase 9:** Testing, bug fixing & APK generation

---

## How to Get the APK on Your Android Phone

### Easiest Way: Download from GitHub Actions (No Android Studio Needed)
1. Open your repository on GitHub and click the **Actions** tab.
2. Open the latest **Build Android APK** workflow run.
3. Scroll down to **Artifacts** and download **`MORPH-debug-apk`**.
4. Unzip it on your phone (or PC) to get **`app-debug.apk`**.
5. Tap `app-debug.apk` on your Android phone to install (allow *"Install unknown apps"* if prompted).

### Option 2: Using Android Studio
1. Clone this repository:
   ```bash
   git clone https://github.com/chitranshu697-coder/Notetake.git
   ```
2. Open the cloned folder in **Android Studio**.
3. Wait for Gradle sync to finish automatically.
4. Connect an Android phone (with USB Debugging enabled) or start an emulator.
5. Click the green **Run** button.

### Option 3: Building a Debug APK from the Terminal
```bash
./gradlew testDebugUnitTest assembleDebug
```
The generated APK will be located at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Requirements

- Android Studio (Koala / Ladybug or newer)
- JDK 17+
- Android SDK 35 (`compileSdk = 35`, `minSdk = 26` / Android 8.0+)
