# TV Home

Ad-free home screen for Nathan's Insignia Fire TV (NS-50F502NA26, Fire OS 8.1): a clock, the
physical inputs (HDMI 1-3, AV), AirPlay settings and Settings.

- `HomeActivity`: the home screen.
- `InputPlayerActivity`: plays an input full screen with `TvView`. Amazon's own input player
  and Live TV deep links need Amazon-signed permissions (`TUNE_INPUT`), so we can't use them.
- `HomeGuardService`: accessibility service. Fire OS always sends Home to Amazon's launcher;
  when Amazon's home activity appears, this opens ours instead. Enabled over ADB with
  `settings put secure enabled_accessibility_services com.nathan.tvhome/com.nathan.tvhome.HomeGuardService`
  and `settings put secure accessibility_enabled 1`.

Settings tile opens `com.amazon.tv.launcher/.ui.MainSettingsActivity` directly: the normal
Settings intent goes through Amazon's home activity, which the redirect would bounce.
**Hold Select on the Settings tile** to switch ADB on and open Developer Options (needs
`pm grant com.nathan.tvhome android.permission.WRITE_SECURE_SETTINGS`, already granted). Fire OS
turns ADB off at every restart, and clears the accessibility service too; `BootReceiver` turns
the service back on.

Build and install (needs ADB Debugging on the TV): `./build.sh install`. Toolchain lives in
`~/.local/share/{jdk17,android-sdk,android-platform-tools}`. Keep `keystore/` - a new key
means uninstalling before the TV accepts an update.

Other changes made to the TV over ADB on 2026-11-29 (undo with `pm enable` / `pm unsuspend`):
- disabled: com.amazon.tv.acr, com.amazon.device.telemetry.emitter,
  com.amazon.wirelessmetrics.service, com.amazon.tv.forcedotaupdater.v2
- suspended: com.amazon.device.software.ota, com.amazon.device.software.ota.override,
  com.amazon.venezia (Appstore)
- screensaver off; all third-party apps uninstalled.
