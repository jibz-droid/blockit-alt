# Mendel’s Pea for Android · 0.8

A locally stored focus timer for Android 9 and newer. No account, Internet permission, ads or subscriptions.

The timer and focus screens now share one responsive layout. The four duration presets are equal in size. The clock, action strip and navigation stay aligned as a block starts. The active screen shows seconds, extensions remaining, end time, round, sound and progress.

## Try the layout alongside an earlier build

The Compact emulator job builds a separate **Mendel’s Pea Preview** install with its own settings and history. To build it locally, use `gradle :app:assembleDebug -PpreviewInstall`. For a blocking test, use only one blocking service at a time, with no existing focus session running. The Tall job builds the regular app. Both run the same Android 15 tests.

## Before your first block

1. Install the APK from the Android emulator workflow. Debug builds can use different signing keys. Uninstalling a previous build deletes local schedules and history.
2. Open Settings → Access → Accessibility and enable Mendel’s Pea blocking on your own device. It uses foreground package and window class events. It does not read screen contents. Android Settings, keyguard, calls and system prompts remain accessible. Add any banking or payment apps you need to your bag. Their own screens are separate from Android’s biometric prompt.
3. Pick up to six allowed apps for a bag or turn off full-phone mode to choose a block list. Check your bag and test a one-minute session first. There is no early finish button. To recover from unexpected blocking, you can disable the accessibility service in Android Settings. This stops enforcement. The countdown continues.
4. Set the duration by tapping the digits or dragging the vertical ruler. Hold at the bottom of a shorter range to keep adding time, up to 12 hours. Slide the handle to start. Hold +15 for two seconds to extend once, up to four extensions per focus round.
5. The sound tile controls ambience. Tap the dimmed screen to wake it. The phone icon opens your dialer.

## Routines and restart

Select a routine to set its times, days and Pomodoro lengths. Long press a routine to rename it. Routine 1, 2 and 3 use their corresponding bags. Choose the switch to enable a schedule. A routine can start immediately if it covers the current time.

The independent Pomodoro starts when the routine begins. It repeats 25 minutes of focus and 5 minutes of break by default. Pause, resume or skip on the block screen. Tap the small clock to reset it. Breaks leave the routine block in place. Changing these controls never moves the block deadline. History tracks total blocked time. The separate manual Pomodoro on the timer page has its own rounds and unblocked breaks.

Open the app once after installation. Android delivers boot completion after the first unlock. The app restores pending alarms and checks schedules, including overnight blocks. Active deadlines and the separate Pomodoro are stored locally. A paused Pomodoro stays paused. Give the app routine timing access for precise alarms. Some devices also need manufacturer auto-start permission. Force-stop, changes to the clock, disabled services and vendor battery limits can interrupt enforcement.

The app requests full-screen use, declines picture-in-picture and hides its controls when Android reports multi-window mode. Some launchers may still show system windows or Home briefly. The app does not control other apps’ overlays. Select Settings → Display → Reduce motion for instant transitions.

## Build and test

Use JDK 17, Gradle 8.9, Android SDK 35. Run `gradle :app:assembleDebug`. The output is `app/build/outputs/apk/debug/app-debug.apk`. The Android emulator workflow tests a fresh virtual device with its own app data and reboots that emulator. Never run the CI script on a personal device.
