# Mendel’s Pea for Android

A free, independent Android focus timer and app blocker. It runs locally with native Java views, original geometric drawings and generated sounds. There is no account, advertising, purchase flow or Internet permission.

## Version 0.6

The timer, bag, routine and history pages share a sliding navigation control. Choose the sliders icon to open Settings. Focus groups the phone policy, strict exit and Pomodoro controls. Display includes the theme, Reduce motion, haptics, screen wake and dimming options. Access groups Android permissions and Do Not Disturb. Drag a sheet down by its header or use the close button. Reduce motion and the Android system animation setting both affect transitions.

## Install and try a short block

1. Open a successful **Build Android APK** run on GitHub Actions and download **Mendels-Pea-debug**. Extract the ZIP and install the APK on Android 9 or later. You can also drag the APK onto a running Android Studio virtual device. Debug builds signed with different keys cannot replace each other. Uninstalling deletes local history and settings.
2. Tap the sliders at the top right and choose **Access → Accessibility**. Enable **Mendel's Pea blocking** on your own device. It uses foreground package changes to show the focus screen. It cannot read window contents. The service can be disabled in Android Settings.
3. Choose a bag in the second tab. Tap **Pack your bag**, select up to six apps and tap **Save**. In full-phone mode Home and ordinary unlisted apps bring the timer back. For selective mode, turn off **Full-phone blocking** and choose blocked apps in Settings.
4. Tap the time, enter 1 minute and drag the play handle to the right. Tap the dimmed screen to wake it. Tap the sound tile for ambience or +15 to extend a round up to four times. The phone icon opens the dialer.
5. To finish early, drag the parachute to the left or tap the small parachute tile. Type END if strict confirmation is on. Calls, system controls, the keyguard and Android Settings remain available. There is no charge to leave.

## Controls

- The timer presets change the ruler range. The two arrows adjust individual minutes. Hold Custom to remember a duration. Tap the tomato for Pomodoro rounds and breaks. Saved configurations are under Settings.
- Each of the three routines uses the corresponding bag in full-phone mode. Set the weekdays, tap a time for precise entry or drag the lower tracks in five-minute steps. Turn the switch on when ready. A schedule can cross midnight. A previously configured fourth schedule is accessible through Settings.
- Tap the graph or rotate the dial to inspect hours, days or months. Statistics count completed focus intervals and partial blocks ended early. Older day totals remain available without estimated hourly values. Five minutes counts toward a daily streak.
- Optional settings include haptics, light/dark/system theme, automatic dimming, keeping the screen awake and Do Not Disturb. Grant quiet-mode access only if you want the app to request priority interruptions during focus. Check your own call rules first. If Android stops the process, check Do Not Disturb manually.
- Timing of routines opens Android’s exact alarm controls when available. Without access alarms can be delayed. Force-stop, changed system time, vendor restrictions, multi-window and unavailable accessibility services can affect timing and blocking. The clock can continue even if enforcement is unavailable. Test emergency access on your own device.

## Build and checks

Use JDK 17, Gradle 8.9 and Android SDK 35. Run `gradle :app:assembleDebug`. The output is `app/build/outputs/apk/debug/app-debug.apk`. Use the Android emulator workflow only on a disposable test device. It tests navigation, slider gestures, Home, Back, extension and exit and captures screenshots. It never runs against a connected personal phone.

This project intentionally uses a separate name, free exits and its own art and audio. It does not implement account sync, subscriptions, device administration or anti-uninstall behavior.
