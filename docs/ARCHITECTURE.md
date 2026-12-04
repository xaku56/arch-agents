# Architecture

How **Arch Agents** (`dev.archagents`) is put together.

Arch Agents is an Android application (based on Omalauncher) that runs an unrooted Arch Linux ARM environment under PRoot, acts as its Wayland compositor, provides a native terminal (`omaterminal` via `libghostty-vt`) and `foot`, manages CLI AI coding agents and Linux GUI apps, supports voice interaction (Parakeet/Sherpa-ONNX), and exposes Jetpack Glance home-screen widgets.

Linux is optional until installed from the first-run setup or System › Arch Linux. Removing Linux deletes `files/arch` only; shared data lives outside the rootfs under `storage/LauncherData.kt` (`files/omarchy`, `files/style`, `files/themes`) and is bind-mounted by PRoot.

## Source layout

Paths are under `app/src/main/kotlin/dev/archagents/` unless noted otherwise:

- **Package root (`dev.archagents`)**:
  - `App.kt`, `Runtime.kt` (central service container and lifecycle coordinator)
  - Activities & services: `MainActivity.kt` (Material 3 hub: Terminal / System / Settings), `LinuxWindowActivity.kt` (Wayland & `omaterminal` windows + per-agent Recents aliases), `WidgetLaunchActivity.kt` (smart widget launch trampoline: focus existing window or auto-boot Arch Linux), `FilesActivity.kt`, `EditorActivity.kt`, `VoiceActivity.kt`, `ShareInActivity.kt`, `PickActivity.kt`, `SpeakNowActivity.kt`, `LinuxService.kt`
- **Native C / JNI (`app/src/main/cpp/`)**:
  - `wlbridge.c`: unix sockets with fd passing, shm mapping, pixel stores, and Wayland compositing into `ANativeWindow`
  - `pixels.c`: image masking/blur native acceleration (Kotlin fallback preserved)
  - `procstat.c`: `/proc` CPU-time reader for `ProcShim`
  - `pty.c`, `vt.c`, `noterminal.c`: pseudo-terminal and `libghostty-vt` terminal screen
  - `aap.c`: classic L2CAP helper for AirPods bridge
- **`core/`**: shared JSON, crypto, and file-watching (`FileWatcher.kt`) utilities
- **`terminal/` & `ui/terminal/`**: built-in terminal session, PTY, VT state, keyboard mapping, glyph atlas, box drawing, and `TerminalWindows` registry
- **`wayland/`**: pure-Kotlin Wayland server (`wl_compositor`, `wl_shm`, `wl_subcompositor`, `wl_seat`, `wl_output`, `wl_data_device_manager`, `xdg_wm_base`, xdg/KDE decoration, `text-input-v3`) and `WindowRenderer`
- **`linux/`**: PRoot runner, Arch Linux ARM bootstrapper (`Bootstrap.kt`), `Pacman`, `Aur`, `Agents` catalog & `mise` installers, `LinuxAppCatalog` (desktop entries for Linux GUI apps), `Gpu` / `GpuDrivers` (Mesa Zink / Turnip / PanVK), `SystemUpdates`, `AudioBridge`, `SessionBus`, `OpenBridge`, `PhoneBridge` (`archagents` CLI with `omalauncher`/`phone` compat shims)
- **`theme/`**: `Style` / `StyleStore` (`style.toml`), `ThemeStore` (23 bundled offline palettes + custom palette builder in `CustomPalette.kt` + `GuestThemeConfig` live recoloring for `foot`, `btop`, `claude`, `pi`, and GTK)
- **`ui/`**: Jetpack Compose Material 3 UI:
  - `ui/app/`: `AppHub.kt` (bottom navigation: Terminal, System, Settings), `AgentIcon.kt`
  - `ui/settings/`: `Setup.kt`, `AgentsScreen.kt`, `LinuxAppsScreen.kt`, `PackagesScreen.kt`, `LinuxScreen.kt`, `StyleScreen.kt`, `PaletteScreen.kt`, `PermissionsScreen.kt`, `PhoneFoldersRow.kt`, `SettingsScreen.kt`, `LicensesScreen.kt`
  - `ui/widget/`: Jetpack Glance widgets (`AgentsStatusWidget.kt`, `AgentShortcutWidget.kt`, `AgentWidgetConfigActivity.kt`, `AgentWidgetSnapshot.kt`, `WidgetUpdater.kt`)
  - `ui/files/`: file browser & code editor
  - `ui/voice/`: voice assistant UI
  - `ui/ExtraKeys.kt`: pure-Compose terminal extra-keys bar
- **`voice/`**: `VoiceSession`, `AgentLink`, `Speech` (Android recognizer + Parakeet), `Parakeet`, `SherpaVoice`, `Speaker`
- **`net/`**, **`storage/`**, **`system/`**, **`upgrade/`**: HTTP/WebSocket helpers, storage paths & SAF phone folders, Android helpers (`AppLanguage`, permissions, notifications), and upgrade infrastructure (`ManagedFiles`, `Provisioner`, `StepJournal`, `SyncedFile`, `Versioned`)

## Rendering & GPU acceleration

- Wayland clients commit damaged `wl_shm` rectangles into per-surface pixel stores; `WindowRenderer` composites dirty regions onto each window's `SurfaceView` on vsync using `BufferDamage` and only sends frame callbacks to visible windows.
- Opt-in GPU acceleration (`linux/Gpu.kt`) supports Adreno 6xx+ (Turnip KGSL) and Mali v10+ (PanVK) with patched Mesa Zink presenting over `wl_shm`. It self-verifies after system updates and automatically falls back to `llvmpipe` on failure.

## Jetpack Glance widgets

- `AgentsStatusWidget` (`SizeMode.Responsive`: `Compact` 2×1, `Medium` 4×1, `Expanded` 4×2+) displays live agent/voice/session status, Voice and Terminal quick actions, and installed agent shortcuts.
- `AgentShortcutWidget` (`SizeMode.Responsive`: `IconOnly`, `Tile` 1×1, `WideCard` 2×1) launches a configured agent, Terminal, or Voice and adapts from an icon tile with live status dot to a horizontal per-agent status card.
- `WidgetUpdater` combines Compose runtime state and `bootstrap.state` (`distinctUntilChanged`) into `AgentWidgetSnapshot`, publishes live updates through `WidgetSnapshotBus`, persists cold-start metadata in `WidgetSnapshotStore`, and wakes Glance sessions via `updateAll`.
- `WidgetLaunchActivity` (`exported="false"`) handles widget taps with unique `archagents://widget/...` URIs: focuses an already-open agent/terminal window when present, or auto-boots a stopped Arch Linux session before launching.

## Updates

1. **Rootfs steps (`linux/Bootstrap.kt`)**: idempotent steps tracked in `files/rootfs-steps.json`. Bump a step ID to run updated logic on existing installs.
2. **Managed files (`upgrade/ManagedFiles.kt`)**: `Owned` files always match the APK; `Seeded` files update only if unmodified by the user.
3. **Saved formats (`upgrade/Versioned.kt`)**: versioned JSON with forward migrations; never drop old readers.
4. **App & system updates**: `SystemUpdates` checks pacman + `mise outdated`; `LauncherUpdates` (`app/src/foss`) checks GitHub releases for `xaku56/arch-agents`.

## Where to change what

- **Add a coding agent**: add an `Agent` entry in `linux/Agents.kt`, localized `linux_agent_<id>` strings, SVG in `art/icons/` + PNG via `scripts/make-icons.sh`, `agentIconRes` in `ui/app/AgentIcon.kt`, `activity-alias` in `AndroidManifest.xml`, and a test in `AgentsTest.kt`.
- **Add a guest bridge command**: update `app/src/main/assets/omalauncher.sh`, `linux/PhoneBridge.kt`, and `README.md` (`OmalauncherScriptTest` enforces agreement).
- **Widget layouts or previews**: edit `ui/widget/AgentsStatusWidget.kt`, `ui/widget/AgentShortcutWidget.kt`, `res/layout/widget_preview_*.xml`, and `res/xml/widget_*.xml`.
