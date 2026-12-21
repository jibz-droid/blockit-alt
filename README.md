# Mendel's Pea — Android

An independently written, offline-first app blocker and focus timer inspired by the feature categories of Blockit 2.3.6. This is a source prototype, not a patched APK. No code, images or other assets from Blockit are included. No accounts, billing, ads, analytics, network permission or device-admin permission.

**[Download the Android APK · v0.7.0](https://github.com/jibz-droid/blockit-alt/releases/download/v0.7.0/Mendels-Pea-v0.7.apk)** &nbsp; · &nbsp; [All release files](https://github.com/jibz-droid/blockit-alt/releases/tag/v0.7.0)

Android 9 or newer · Signed debug build · No GitHub login required

| What you need | Download |
| --- | --- |
| Install on a phone or emulator | [Mendels-Pea-v0.7.apk](https://github.com/jibz-droid/blockit-alt/releases/download/v0.7.0/Mendels-Pea-v0.7.apk) |
| APK, matching source, screenshots, setup guide, checksums and license | [Mendels-Pea-v0.7-complete.zip](https://github.com/jibz-droid/blockit-alt/releases/download/v0.7.0/Mendels-Pea-v0.7-complete.zip) |
| Setup and troubleshooting | [INSTALL.txt](https://github.com/jibz-droid/blockit-alt/releases/download/v0.7.0/INSTALL.txt) |
| Verify the files | [SHA256SUMS.txt](https://github.com/jibz-droid/blockit-alt/releases/download/v0.7.0/SHA256SUMS.txt) |

> **Upgrading from v0.6?** The signing key changed. Android cannot update v0.6 in place. Uninstalling it deletes local history and settings. If you already have the tested v0.7 APK, this is the same build.

## Try a one-minute block

1. Download and open the **APK** on Android. Choose **Install**. Only allow installation from sources you trust.
2. Open the sliders in Mendel’s Pea, then **Access → Accessibility**. Enable **Mendel’s Pea blocking** in Android Settings.
3. Open **Bag → Pack your bag** and choose essential apps, including any payment or authentication apps you use.
4. Tap the timer digits, enter **1** minute and slide to start. Check that you can access your essential apps. Hold **+15** for two seconds to extend a block.

**There is no early finish button.** If blocking interferes with something essential, you can disable the service in Android’s Accessibility settings. The countdown continues.

## Source and verification

The [v0.7.0 source](https://github.com/jibz-droid/blockit-alt/tree/v0.7.0) matches the [Android 15 emulator test](https://github.com/jibz-droid/blockit-alt/actions/runs/50828011123). The [download checks](https://github.com/jibz-droid/blockit-alt/actions/runs/50831062978) verify that the public APK matches the tested file. For the current source, use the release tag or the complete ZIP. The default branch contains an older implementation.

<details>
<summary>Earlier main-branch build instructions and notes</summary>

## Build an APK

Requirements: JDK 17, Gradle 8.9, Android SDK Platform 35 and build tools 35.0.0. Open this directory in Android Studio with Android SDK configured and use **Build > Generate App Bundles or APKs > Generate APKs** (menu wording varies). Or run `gradle :app:assembleDebug` from the project root. The APK is `app/build/outputs/apk/debug/app-debug.apk`. No Gradle wrapper binaries are bundled. Alternatively put this project at the root of a GitHub repository, enable Actions, and run **Build Android APK**; its output artifact contains the debug APK. Debug builds are installable for personal testing, not production signing. If you rebuild using a different debug key, uninstalling the previous copy may be needed, which clears app data.

## Use

1. Install the APK on Android 9+ and open it. Enable the Mendel's Pea accessibility service in Android Settings. On some Android versions a sideloaded app needs Allow restricted settings in its App info menu before Accessibility can be enabled. Only enable if you trust the build.
2. On Apps, choose full-phone mode with allowlisted apps or selective blocking with a blocklist. System controls, launcher, emergency-related packages and the default dialer are exempt. Some OEM-specific phone/emergency apps may need manual allowlisting; test this before using full mode.
3. On Focus choose duration, break, rounds and strict mode, then start. Blocked apps are covered by a touch-intercepting accessibility overlay. Break phases remove the barrier. In strict mode type END to finish early. Android Settings can disable the service at any time.
4. Routines supports one daily recurring window; it attempts to start during that window and uses the configured app policy. Inexact Android alarms may be delayed. A routine is not a guaranteed alarm-clock replacement.
5. Stats show recorded focus minutes, last seven days and current streak (a day counts after one minute).

## Implementation and constraints

- Java 17, native Android views, SharedPreferences, local daily statistics. No third-party runtime dependencies.
- The accessibility service consumes foreground window-state events and package names only; no window tree access. It does not attempt to disable Android settings, prevent uninstall, prevent force-stop, or seize device administration. No permission for network access is declared.
- The timer persists wall-clock deadlines and phase state. It advances missed phases after reboot or restart. Changing the device clock can affect deadlines/statistics. Recorded time is elapsed session time, not independently verified engagement. System force-stop, revoked accessibility, multi-window, unusual OEM windows, process restrictions and delayed alarms can reduce enforcement. An active timer may continue counting while enforcement is unavailable. There is no guarantee of blocking every system surface or bypass.
- The overlay requires real-device testing. Verify that calls, emergency access and system navigation work before using strict/full mode. Do not use on someone else's device without consent.
- Not yet implemented: multiple weekday-specific routines, cloud sync, widgets, guardian pass, precise alarms, device administrator, advanced anti-tamper logic, DND, pause/resume, import/export or production signing. These are intentionally not claimed as complete.

## Validation checklist

- Enable/disable accessibility; confirm settings and emergency dialer remain accessible.
- Select one ordinary app; start short focus; open the selected app and confirm barrier; switch home and test allowed app.
- Test whitelist and strict END confirmation; test split screen and OEM-specific phone calls before full mode.
- Test focus/break/next round, early stop and midnight record split.
- Reopen the activity, reboot during a session, check routine timing under battery saver.
- Verify stats and no network permission in App info.

This project has not been compiled or tested on a phone in the authoring environment. Android SDK and Gradle were unavailable there; build and run the checklist before relying on it. All functionality is free of payment gates. The code is provided under the MIT license; it comes without warranty.

</details>
