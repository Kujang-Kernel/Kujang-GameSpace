# Kujang Game Space

A small, manually updatable Game Space companion app for Kujang kernels. Unlike the AOSP `GameBar`, this is a **regular user app** signed with its own key — no platform signature and no system privileges needed.

## Features (v1)

- **Saturation / value sliders** for KCAL (`kcal_sat`, `kcal_val`), range 0–512, neutral 255
- Apply / reset / read from kernel
- **kprofiles** mode buttons: Battery (1), Balanced (2), Performance (3)
- **Bridge mode**: replaces the KSU bridge module — foreground service polls the GameSpace prop and session file, then writes `kp_mode` and KCAL. Starts on boot if enabled.
- **GameSpace clone**: three GameSpace-like modes (kp_mode + perf/touchboost props), add/remove current app to game list (auto KCAL when that app is foreground), and a **Quick Settings tile** to cycle modes
- **In-game sidebar** — draggable overlay with 3 kprofiles buttons + cycle toggle, live saturation slider, and up to 4 quick-app launch buttons, shown only while a game from the list is in the foreground (requires "Display over other apps")
- Root status check, KSU bridge module conflict warning, and "Check update" button
- Manual APK install/update — versionCode increases per release

## Requirements

- Root granted to this app via **KernelSU** (or Magisk)
- Kernel must expose `/sys/devices/platform/kcal_ctrl.0/kcal_sat|kcal_val` and `/sys/kernel/kprofiles/kp_mode` (Kujang 4.14 does)
- Android 8.0+ (API 26+)

## Build

GitHub Actions: `.github/workflows/build.yml` (`workflow_dispatch`).
Toolchain: Gradle 8.7, AGP 8.5.2, Kotlin 1.9.24, compileSdk 35, JDK 17.

Local build: `./gradlew assembleRelease`.

## Notes

- The APK is signed with a **committed release key** (`app/kujang-release.jks`), so every CI build has the same signature. Manual updates will install over the previous version.
- This app does not replace the ROM's system Game Space. It complements the existing KSU bridge module (`Kujang-GS-KProfiles-Bridge`) by giving direct slider control.
- SourceForge uploads, if any, are manual.

## Credits

- **@MasMasBertelur** — contributions and support
- **@slipzsix** — contributions and support