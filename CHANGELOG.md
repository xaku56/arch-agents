# Changelog

All notable changes to **Arch Agents** are documented here.

Arch Agents is based on [Omalauncher](https://github.com/SimonSchubert/omalauncher) (MIT).

## [1.16.3] - 2026-12-08

- Redesigned Jetpack Glance home-screen widgets (`AgentsStatusWidget` and `AgentShortcutWidget`):
  - Adaptive theming synced with the active app palette (`jade-horse` by default, custom palettes, or Material You dynamic colors) and persisted across cold starts.
  - Real agent icons instead of letter monograms in `1×1` / `2×1` shortcuts, `4×1` quick-launch bar, and the `4×2` 4-agent dock with per-agent live status dots.
  - Live contextual widget header prioritizing approval prompts, multi-agent counts (`2 agents`), single active agent, or terminal sessions, plus updated One UI picker & pin previews.
- Polished Material 3 UI (`AgentAvatar` full-bleed squircles, `ExpressiveSegmentedRow` active contrast, cleaned legacy Omarchy/One UI copy) and added debug-only Compose `@Preview` screens.
- Hardened phone reliability: Android 10–13 safe `LinuxService` foreground start, background-start crash guard, tap-to-open foreground notification, **Unrestricted battery** status shortcut in Permissions, `WindowInput` pointer fix, and `Speech` error constant cleanup.
- Enabled release resource shrinking (`isShrinkResources = true`), removed 273 unused resources, enforced Android Lint in CI, and added `SIGNING_CERT.txt` certificate fingerprint export to GitHub Releases.

## [1.16.2] - 2026-12-07

- Switched app icon to the green mint-and-teal Figma Adaptive Icon (`#142828` background, `#B1F2D8` prompt, `#54C6C9` star).
- Set the default theme to green (`jade-horse`) with matching default custom palette and Material You dynamic color off by default.
- Trimmed optional legacy Omarchy packages from initial Arch Linux ARM setup (`cliamp`, `man-db`, `tealdeer`, `inxi`, `whois`, `neovim`, `pulseaudio`, `pulseaudio-alsa`) and guarded `AudioBridge` when `pulseaudio` is not installed.

## [1.16.1] - 2026-12-07

- Fixed `foot.ini` theme template errors (`{{ purple_strip }}`, `{{ bright_*_strip }}`, `{{ bright_foreground_strip }}`) on first terminal launch by resolving custom palettes through `ThemeColors.resolve(...)`, enforcing resolution in `GuestThemeConfig`, and re-rendering stale custom guest configs on app update.

## [1.16.0] - 2026-12-04

- Updated app icon to the new Figma blue-lavender Adaptive Icon (`#151E30` background, `#72C5FF` prompt, `#B7A8F5` star).
- Implemented Figma widget designs (`Выбранные виджеты · состояния`):
  - Status panel (`2×1`, `4×1`, `4×2`) with `#20283B` surface, semantic status colors (`#78DBA5` working, `#FFD288` approval, `#8290A6` inactive), quick action pills (`Терминал`, `Голос`, `Агенты`), and Arch Linux session footer.
  - `1×1` monogram shortcut widget (`#B9C9FF` / `#8090B4` squircle with ringed status dot) plus `2×1` status card expansion and matching picker/pin previews.
- Removed legacy Play Store (`fastlane/`, `Gemfile*`), old store promo assets (`store/`, promo images/scripts), dead WebSocket/ZoomableImage/IconMask/`pixels.c`/ThemeRepo/Tarball/ZXing code, and unused string resource files.
- Polished `AppHub` grouped agent card spacing, `PaletteScreen` Android 10–11 selection & state preservation, `LinuxAppsScreen` search filtering, `AgentsScreen` accessibility, and `ThemeStore` guest recoloring deduplication.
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
