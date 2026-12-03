# Arch Agents: Rebrand, Cleanup, Linux App Launcher & Jetpack Glance Widgets Design

**Date:** 2026-12-03  
**Branch / Target Repo:** `material3` -> `xaku56/arch-agents` (renamed from `omalauncher-material3`)  
**Package / Application ID:** `dev.archagents` (replacing `dev.omalauncher`)

## 1. Intent & Why

Arch Agents is a standalone Material 3 Expressive Android app that runs alongside Samsung One UI (or any launcher), providing an unprivileged Arch Linux ARM environment (`proot`), CLI AI coding agents, a built-in terminal (`omaterminal`), voice prompt control (`VoiceSession`), and an optional Wayland/`foot` graphical window stack (`wayland/`).

This project completes the transition away from the original `Omalauncher` home-screen launcher:
1. **Complete Rebrand & `README.md` Rewrite:** Rename the repository (`arch-agents`), change `applicationId` and Kotlin packages to `dev.archagents`, eliminate all `Omalauncher`/`Omarchy` network endpoints and UI references, and rewrite `README.md`.
2. **Dead-Code Removal + Essential Replacements:** Remove unused launcher modules (`ui/home`, `ui/store`, `apps/`, legacy `SettingsActivity` overlay stack, old `widgets/` engine, `:owl`), while replacing `keybar.owl` with a native Jetpack Compose `ExtraKeys` bar, replacing the online theme store with local palettes + custom palette selection, and exposing installed Linux GUI apps in the `System` tab (preserving `wayland/`, `foot`, and `PhoneBridge`).
3. **Jetpack Glance Home-Screen Widgets for One UI:** Add Material 3 Glance home-screen widgets supporting background agent/terminal status tracking, responsive small-size adaptation, one-tap launch with Linux auto-start, and bringing already-open agent windows to the foreground.

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- Complete brand independence: `Arch Agents` UI naming, `dev.archagents` package & `applicationId`, `xaku56/arch-agents` GitHub repo + self-update endpoint + license links, rewritten `README.md`, and updated CI checks.
- Clean removal of `ui/home`, `ui/store`, `apps/`, `PinShortcutActivity`, `OwlAppActivity`, legacy `SettingsActivity`, `LinkComputer`/`ComputerLink`/`DeviceSync`, `ThemeCatalog`, `Announcements`, `widgets/`, and `:owl`.
- Preserved `ExtraKeys` two-row terminal toolbar (`Esc`, `Tab`, `Ctrl`/`Alt` latches, arrows, `Home`/`End`/`PgUp`/`PgDn`, copy/paste, photo attach) rewritten in pure Jetpack Compose without `keybar.owl`.
- Preserved `wayland/`, `foot`, Mesa/GPU acceleration, and a new **Linux Apps** list in `System` tab using `LinuxAppCatalog` to launch installed GUI apps into Wayland windows.
- Local theme palette switcher (bundled palettes + Material You + user custom palette colors) with zero `omarchy-widgets` or upstream `SimonSchubert` network calls.
- Two Jetpack Glance (`1.1.1`) widgets for Samsung One UI: responsive **Status & Agents Panel** (`AgentsStatusWidget`) and configurable **Single Agent Shortcut** (`AgentShortcutWidget`), tracking both `omaterminal` and `foot`/Wayland windows plus `VoiceSession.Phase`, auto-starting Arch Linux when stopped, and focusing already-running agent windows on tap.

### Non-Goals
- Running an interactive PTY or typing directly inside a home-screen widget (`RemoteViews` restriction; tapping opens/focuses the window or `VoiceActivity`).
- Changing the persistent signing keystore already uploaded to GitHub Secrets (device will do one clean install under `dev.archagents`, then install all future releases in place).

### Anti-Goals
- Breaking `PhoneBridge` (`Json`/phone sensor helpers) or `Bootstrap`/`Shell` utilities when deleting `widgets/` and `:owl`.
- Breaking `omaterminal` / `foot` touch input by removing `keybar.owl` without replacing `ExtraKeys`.
- Missing active-agent status for `foot` users (`Style.TERMINAL_BUILT_IN` defaults to `false`).
- Violating `CommentPolicyTest` or `HardcodedTextTest`.

## 3. Constraints & Preservation Boundaries

- **Toolchain:** AGP `9.5.3`, Kotlin `2.4.21`, Compose Multiplatform `1.12.2`, `compose-material3 = "1.5.0"`, `minSdk = 29`, `compileSdk = 37`, `arm64-v8a`.
- **Policy Gates:** Maintain zero unbaselined comments (`CommentPolicyTest`) and update `comment-baseline.txt` when files move/delete. Keep zero hardcoded English UI strings in Compose (`HardcodedTextTest`). Keep `play-permissions.txt` synced if `play` flavor remains enabled alongside Glance's `work-runtime` permissions.
- **Wayland & GUI Stack:** `dev.archagents.wayland`, `LinuxWindowActivity`, `TerminalWindow`, `BtopWindow`, agent window aliases, and `foot` remain intact.
- **Guest CLI Compatibility:** Primary guest command becomes `archagents` (`~/.config/archagents/`, scheme `archagents://`), with legacy `omalauncher` and `phone` shell shims retained in `/usr/local/bin/` so existing guest scripts/instructions still function.

## 4. Approaches Considered

### A. Home-Screen Widgets: Jetpack Glance vs Raw `AppWidgetProvider`
- **Selected:** Jetpack Glance (`androidx.glance:glance-appwidget:1.1.1` + `androidx.glance:glance-material3:1.1.1`) per user preference. Enables `SizeMode.Responsive` breakpoints (`COMPACT` / `MEDIUM` / `EXPANDED`), `GlanceTheme` Material You dynamic color mapping, and per-widget `PreferencesGlanceStateDefinition`.
- *Alternative rejected:* Raw `AppWidgetProvider` + XML `RemoteViews` (smaller footprint, but separate XML per size class and rejected by user).

### B. Dead-Code Cleanup & Decoupling
- **Selected:** Targeted staged extraction before deletion:
  1. Move retained pure utilities (`Json`, `Value`, `sha256Hex`, `hex`, `shQuote`, `Pins`, `KeyNames`, `watchFile`, plus `PhoneBridge` hardware/folder helpers `battery`, `PhoneLocation`, `PhoneCalendar`, `AirPods`) into `dev.archagents.core` / `dev.archagents.linux`.
  2. Replace `WidgetKeybar` in `ui/ExtraKeys.kt` with a native Compose 2-row keybar.
  3. Move `ThemeStore` bundled palettes + custom user palette settings into a clean offline model (removing `ThemeCatalog`, `Announcements`, `OmarchyWallpaperService`).
  4. Replace `SettingsActivity`/`SettingsPages` callers (`Runtime.openSettings`, `VoiceActivity`) with `MainActivity` intent deep links into `AppHub` tabs/subpages.
  5. Delete `ui/home`, `ui/store`, `apps`, `widgets`, `:owl`, `PinShortcutActivity`, `OwlAppActivity`, `LinkComputer`/`ComputerLink`/`DeviceSync`, and unused assets (`assets/widgets`, `owl-*.sh`, `omalauncher-link.sh`, `omalauncher-sync.sh`).

### C. Package & Repo Rebrand Scope
- **Selected:** Full rename across repository (`xaku56/arch-agents`), CI (`.github/workflows/android-apk.yml`), Gradle (`rootProject.name = "ArchAgents"`, `applicationId = "dev.archagents"`, `namespace = "dev.archagents"`), Kotlin source package (`dev.archagents.*`), manifests, theme styles, guest config dirs (`~/.config/archagents/`), `VOICE_PROMPT`, and `README.md`.

## 5. Detailed Design

### Part 1: Rebrand, Dead-Code Cleanup & Replacements

1. **Repo & Identity:**
   - Rename GitHub repo to `xaku56/arch-agents` and update local `origin`.
   - `applicationId = "dev.archagents"`, `namespace = "dev.archagents"`, Kotlin packages `dev.archagents.*`.
   - Repoint `LauncherUpdates` (renamed `AppUpdates`) and `LicensesScreen` repository links to `https://github.com/xaku56/arch-agents` (and `api.github.com/repos/xaku56/arch-agents/releases/latest`).
   - Remove `Announcements` (`announcements.json`), `AnnouncementDialog`, and `ThemeCatalog` (`simonschubert.github.io/omarchy-widgets`).

2. **Themes (Local Palettes + Custom Variant):**
   - Keep the 23 bundled color palettes in `ThemeStore` + **Dynamic Material You** toggle + add a **Custom Palette** option ("Своя палитра" with editable primary/background/surface/accent hex presets or color swatches stored locally in `Style` / `~/.config/archagents/custom-theme.toml`) with zero online catalog dependencies.
   - Prune dead `Style.kt` home/widget/gesture keys and remove broken `OmarchyWallpaperService` hooks.

3. **Native Compose `ExtraKeys` Bar:**
   - Keep `KeyRowHeight`, `KeyGap`, `RepeatingKeyCap`, `KeyboardBridge.latches`, and `ImagePicker`.
   - Render the two-row touch toolbar directly in Compose (`Esc`, `Tab`, `Ctrl`, `Alt`, `/`, `-`, `~`, arrow cluster, `Home`/`End`/`PgUp`/`PgDn`, copy/paste, image attach) styled via active Material 3 / terminal palette colors.

4. **Installed Linux GUI Apps Launcher:**
   - Keep `wayland/`, `LinuxWindowActivity`, `foot`, Mesa/Zink GPU support, and `LinuxAppCatalog` (`runtime.linuxApps`).
   - Add a **«Приложения» (`Apps`)** segment inside `SystemTab` in `AppHub.kt` (alongside `Arch Linux`, `Агенты`, `Пакеты`): displays `.desktop` apps discovered by `LinuxAppCatalog` (with icons, refresh button, and search/filter if long), tapping launches the app via `runtime.launchApp(app.id)` directly into its Wayland window (`LinuxWindowActivity`).

5. **Deep-Link Navigation (Retiring `SettingsActivity`):**
   - Route `Runtime.openLinuxSetup()`, `VoiceActivity` settings requests, and widget error CTAs directly to `MainActivity` via extras (`EXTRA_TAB`, `EXTRA_SYSTEM_SECTION`, `EXTRA_SETTINGS_SUBPAGE`), removing legacy `SettingsActivity.kt` and `SettingsPages.kt`.

6. **`README.md` Rewrite:**
   - Rewrite cleanly for **Arch Agents**: project description (Arch Linux ARM `proot` companion for Samsung One UI / Android, CLI AI agents, `omaterminal` + optional Wayland/`foot` GUI windows, voice input, Jetpack Glance home widgets, `archagents` guest CLI helper, CI release signing). Keep an explicit attribution line noting that Arch Agents is based on / forked from [Omalauncher](https://github.com/SimonSchubert/omalauncher). Remove Omalauncher collage, Play Store launcher badge, `drawer.owl`, and launcher gestures.

### Part 2: Jetpack Glance Home-Screen Widgets (`dev.archagents.ui.widget`)

#### Unified Observable Widget State (`AgentWidgetSnapshot`)
- Exposed via a conflated observable snapshot builder (`WidgetUpdater`) reading:
  - `Bootstrap.state` (`LinuxState`: `NotInstalled`, `Checking`, `Installing`, `Stopped`/`Installed`, `Failed`)
  - `AgentStore` (`installed` list, `default` agent)
  - `VoiceSession` state (`Phase`: `Off`, `Starting`, `Idle`, `Thinking`, `Working`, `Approval` + active `agent`)
  - **Both terminal backends:**
    - `TerminalWindows.open` (observable snapshot/count/agentIds for `omaterminal`)
    - `WindowManager.appWindows` + `Runtime.launchedAgents` (tracked active agent windows & IDs for `foot` / Wayland)
  - Cached lightweight last-known state in `SharedPreferences` so cold-start widgets still render installed agents immediately before `Runtime` finishes booting.
- Derived status text priority:
  1. `VoiceSession.Phase.Approval` -> `"<Agent>: Ждёт подтверждения"`
  2. `VoiceSession.Phase.Working / Thinking / Starting` -> `"<Agent>: Работает…"` / `"Думает…"`
  3. Open agent/terminal windows > 0 -> active agent name (if 1) or `"Активно окон: N"`
  4. `LinuxState.Installing` -> `"Установка Arch…"`
  5. `Installed && !linuxStopped` -> `"Arch · Готов"`
  6. `Installed && linuxStopped` -> `"Arch · Остановлен"`
  7. `NotInstalled` -> `"Arch · Не установлен"`

#### Widget 1: `AgentsStatusWidget` (Responsive Status & Agents Panel)
- **`GlanceAppWidget` with `SizeMode.Responsive` breakpoints:**
  - `COMPACT` (`DpSize(110.dp, 48.dp)` — small 2×1 / 2×2): rounded Material 3 surface pill with colored status dot, 1-line truncated status (`Claude: Работает…` or `Arch · Готов`), and 2 compact icon buttons: **Voice / Active Agent** + **Terminal**.
  - `MEDIUM` (`DpSize(250.dp, 48.dp)` — 4×1): top/left compact status pill + horizontal row of up to 4 installed agent icons (active dot on running/default agent) + Voice & Terminal icon buttons.
  - `EXPANDED` (`DpSize(250.dp, 110.dp)` — 4×2+): header row with status indicator + background agent/window subtitle + **Голос** & **Терминал** pills; row/grid of up to 5 installed agent tiles (icon + short label + active dot). Shows direct setup CTA when Arch or agents are not yet installed.
- Metadata `res/xml/widget_agents_status.xml`: `minWidth="110dp"`, `minHeight="40dp"`, `targetCellWidth="4"`, `targetCellHeight="2"`, `resizeMode="horizontal|vertical"`.

#### Widget 2: `AgentShortcutWidget` (Single Agent Tile, 1×1+)
- **`AgentWidgetConfigActivity`:** launched on widget placement; Material 3 Expressive picker listing installed agents (+ Terminal and Voice shortcuts), persists choice per `GlanceId` in `PreferencesGlanceStateDefinition`.
- **In-app pinning:** optional "Вынести на рабочий стол" icon button on installed agent rows in `AgentsScreen.kt` using `AppWidgetManager.requestPinAppWidget`.
- **Adaptive layout:** Material 3 rounded tile with agent icon (`agent_*` drawable), optional short label (shown when height permits via `SizeMode.Responsive`), and active indicator dot if that agent is currently running in `VoiceSession`, `TerminalWindows`, or `WindowManager`.
- Metadata `res/xml/widget_agent_shortcut.xml`: `minWidth="40dp"`, `minHeight="40dp"`, `targetCellWidth="1"`, `targetCellHeight="1"`, `resizeMode="horizontal|vertical"`.

#### Widget Tap Execution (`WidgetLaunchActivity`)
All widget taps route through a lightweight non-UI exported trampoline `WidgetLaunchActivity`:
1. **Focus existing window if active:** If tapping an agent (`agentId`) that already has an open `LinuxWindowActivity` task (`TerminalWindows` or `WindowManager.appWindows` / matching `ActivityManager.appTasks`), bring that existing Android task to front cleanly (`moveTaskToFront` / launch existing task intent).
2. **Focus approval/voice:** Tapping the Voice button or an `Approval` status opens `VoiceActivity` directly.
3. **Cold start / Stopped Linux auto-boot:**
   - If Arch is not installed -> open `MainActivity` on `System -> Arch Linux`.
   - If Arch is installed and `linuxStopped == true` or `Runtime` is still starting -> call `runtime.start()` / `runtime.startLinux()`, suspend cleanly waiting on `bootstrap.state == LinuxState.Installed` (with cancellation/timeout fallback to `MainActivity` if boot fails), and then execute `launchAgent(agent)` or `launchTerminal()`.
   - Calling `runtime.voice` only occurs when the user actually taps Voice (never instantiating `Speaker`/TTS just to read passive widget status).

## 6. Builder Calls (Resolved & Recorded)
1. Rename Kotlin source directory/package `dev.omalauncher` -> `dev.archagents` in sync with `applicationId = "dev.archagents"`.
2. Add `androidx.glance:glance-appwidget:1.1.1` and `androidx.glance:glance-material3:1.1.1` to `gradle/libs.versions.toml` and keep `app/play-permissions.txt` / R8 ProGuard rules compatible.
3. Extract `Json`/`Value`, `sha256Hex`/`hex`/`shQuote`, `Pins`, `KeyNames`, `watchFile`, and `PhoneBridge` sensor/folder helpers (`battery`, `PhoneLocation`, `PhoneCalendar`, `AirPods`) into `dev.archagents.core` / `dev.archagents.linux` prior to deleting `widgets/` and `:owl`.
4. Add a `Приложения` (`LinuxApps`) segment to `SystemTab` backed by existing `LinuxAppCatalog` (`runtime.linuxApps`), keeping all Wayland/`foot` GUI capabilities intact.
5. Keep user guest path migration clean at `~/.config/archagents/` while keeping legacy `omalauncher` and `phone` shell shims in `/usr/local/bin/` pointing to `archagents`.
