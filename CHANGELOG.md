# Changelog

All notable changes to **Arch Agents** are documented here.

Arch Agents is based on [Omalauncher](https://github.com/SimonSchubert/omalauncher) (MIT).

## [Unreleased]

- Removed legacy Play Store (`fastlane/`, `Gemfile*`), old store promo assets (`store/`, promo images/scripts), and unused code.
- Updated `AGENTS.md`, `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/RELEASING.md`, and GitHub release workflow for Arch Agents.

## [1.15.2] - 2026-12-04

- Redesigned Jetpack Glance home-screen widgets:
  - Status & Agents panel (`4×2`, `4×1`, `2×1`) with balanced header, status subtitle, larger Voice/Terminal controls, and compact agent tiles.
  - Single Agent shortcut widget (`1×1` icon badge with live status dot, expanding to a `2×1` per-agent status card).
- Added native One UI widget picker previews (`previewLayout`) and live pin-dialog previews (`EXTRA_APPWIDGET_PREVIEW`).
- Polished Permissions screen copy (sentence case, removed redundant `on/off` prefix), clarified Licenses attribution header, and fixed 4-tab label truncation in System.

## [1.15.1] - 2026-12-03

- Upgraded `androidx.work:work-runtime-ktx` to `2.11.2` and `androidx.glance` to `1.2.0` to fix immediate startup crash on Android 14+ (`targetSdk = 37`).

## [1.15.0] - 2026-12-03

- Rebranded package and project to **Arch Agents** (`dev.archagents`, `xaku56/arch-agents`) with explicit Omalauncher attribution.
- Removed legacy home-launcher, `:owl` widget language, live wallpaper, and online Omarchy catalog while keeping the Wayland compositor, `foot`, `omaterminal`, and Mesa/Zink GPU acceleration.
- Added offline/custom theme palette builder (`PaletteScreen`) with live terminal recoloring and contrast protection.
- Added **Apps** tab (`LinuxAppsScreen`) to browse and launch installed Linux GUI programs in Wayland windows.
- Added Jetpack Glance home-screen widgets with smart tap handling (focus existing window, auto-boot stopped Arch Linux).
