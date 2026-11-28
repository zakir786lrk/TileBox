# TileBox

**TileBox** is an open-source Android Quick Settings utility app (forked from [RBN-Apps/Quick-Tile-Settings](https://github.com/RBN-Apps/Quick-Tile-Settings) and combining multi-toggle Caffeine inspired by [OpenAppsLabs/Coffee](https://github.com/OpenAppsLabs/Coffee) plus an Advanced Power Menu tile).

## Features

- **Private DNS Quick Tile** *(from Quick-Tile Settings)*
  - Cycle through Off, Auto, Cloudflare, AdGuard, Quad9, and custom Private DNS hostnames.
  - Auto-revert countdown timer, VPN detection, Wi-Fi / Mobile network automation, and per-SSID/BSSID Wi-Fi rules.
- **USB Debugging Quick Tile** *(from Quick-Tile Settings)*
  - Toggle USB Debugging (and optionally Developer Options / Wireless Debugging) with optional auto-revert and device-unlock protection.
- **Multi-Toggle Caffeine Quick Tile** *(inspired by OpenAppsLabs/Coffee, extended for TileBox)*
  - Tap the tile to cycle through multiple durations: **Off → 1m → 5m → 10m → 30m → Infinite → Off** (fully customizable with 60m and custom 1–720 min presets).
  - Live countdown on the tile & persistent notification with `+5 min` extend and `Stop` actions.
  - Supports WakeLock mode or Alternate System Screen-Timeout mode (`WRITE_SETTINGS`), plus auto-stop on screen off.
- **Advanced Power Menu Quick Tile** *(new in TileBox)*
  - Opens a customizable Material 3 Power Menu dialog with:
    - **Power Off**, **Reboot**, **Reboot to Recovery**, **Reboot to Bootloader**, **Restart SystemUI**, **Safe Mode** *(via Root or Shizuku)*
    - **Lock Screen**, **Screenshot**, **System Power Dialog** *(via built-in Accessibility Service, or Root/Shizuku)*
  - Optional confirmation prompt for destructive actions and device-unlock guard.
- **App Shortcuts & Backup/Restore**
  - Configurable dynamic launcher shortcuts (DNS, USB, Caffeine, Power Menu, Lock Screen) and JSON settings export/import (backward-compatible with Quick-Tile Settings backups).

## Permissions

- `WRITE_SECURE_SETTINGS` (ADB, Shizuku, or Root): Required for Private DNS and USB Debugging tiles.
  ```bash
  adb shell pm grant com.zakir786lrk.tilebox android.permission.WRITE_SECURE_SETTINGS
  ```
- **Root / Shizuku**: Optional for advanced reboot/shutdown/SystemUI actions in the Power Menu tile (and granting `WRITE_SECURE_SETTINGS` without a PC).
- **Accessibility Service (`TileBox Power Actions`)**: Optional, offline-only; enables System Power Dialog, Lock Screen, and Screenshot without Root.
- `WRITE_SETTINGS`: Optional for Caffeine's system screen-timeout Alternate Mode.

## Credits & Attribution

TileBox is a forked & combined project licensed under **GNU GPL v3.0**. Full credit to the original authors:

- **[RBN-Apps / Quick-Tile-Settings](https://github.com/RBN-Apps/Quick-Tile-Settings)** — Primary codebase and fork origin (Private DNS, USB Debugging, Auto-Revert, Network Automation, App Shortcuts, Shizuku/Root permission flow).
- **[OpenAppsLabs / Coffee](https://github.com/OpenAppsLabs/Coffee)** — Caffeine foreground service, wake lock, and alternate screen-timeout architecture.
- **[Joshua Wolfsohn / Private-DNS-Quick-Tile](https://github.com/joshuawolfsohn/Private-DNS-Quick-Tile)** — Original Private DNS tile inspiration.
- **[RikkaApps / Shizuku](https://github.com/RikkaApps/Shizuku)** — Privileged system API bridge.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
