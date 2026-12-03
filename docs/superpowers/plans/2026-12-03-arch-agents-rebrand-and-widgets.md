# Arch Agents: Rebrand, Cleanup, Linux App Launcher & Jetpack Glance Widgets Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebrand the repository and app cleanly to **Arch Agents** (`xaku56/arch-agents`, `dev.archagents`), strip unused home-launcher subsystems while preserving Wayland/`foot` GUI support, replace online Omarchy endpoints with local/custom palettes + Linux GUI app launcher, rewrite `README.md` with Omalauncher attribution, and ship responsive Jetpack Glance home-screen widgets for Samsung One UI.

**Architecture:** First decouple shared utilities (`Json`, hashes, `PhoneBridge` hardware/folder providers) and rewrite `ExtraKeys` in pure Jetpack Compose so legacy `widgets/` and `:owl` can be removed safely before moving Kotlin sources and `applicationId` to `dev.archagents`. Then add offline custom/preset palette selection and a `System -> Apps` Linux GUI launcher using existing `LinuxAppCatalog`, followed by a shared conflated `AgentWidgetSnapshot`/`WidgetUpdater` layer and two Jetpack Glance `1.1.1` widgets (`AgentsStatusWidget` with `SizeMode.Responsive`, `AgentShortcutWidget` with config picker and One UI pin support) backed by a cold-boot-safe `WidgetLaunchActivity` trampoline.

**Tech Stack:** Kotlin `2.4.21`, AGP `9.5.3`, Compose Multiplatform `1.12.2`, Material 3 `1.5.0`, Jetpack Glance `1.1.1` (`glance-appwidget`, `glance-material3`), JUnit 4, GitHub Actions CI (`./gradlew :app:testFossDebugUnitTest`, `:app:assembleFossRelease`).

**Spec:** `docs/superpowers/specs/2026-12-03-arch-agents-rebrand-and-widgets-design.md`

## Global Constraints

- Gradle / Android SDK floor: `compileSdk = 37`, `targetSdk = 37`, `minSdk = 29`, `ndk { abiFilters += "arm64-v8a" }`.
- Policy gate (`CommentPolicyTest`): zero unbaselined `//` comments in new or edited Kotlin files; update `app/src/test/resources/comment-baseline.txt` for removed/renamed files.
- Policy gate (`HardcodedTextTest`): zero hardcoded user-facing English string literals in inspected Compose UI files; all UI strings must live in `values/strings*.xml` and `values-ru/strings*.xml`.
- Preserve Wayland stack (`wayland/`, `LinuxWindowActivity`, Mesa/Zink GPU, `foot`, activity-aliases).
- Guest CLI primary command: `archagents` (`~/.config/archagents/`), with `omalauncher` and `phone` compatibility shims preserved in `/usr/local/bin/`.
- `README.md` must explicitly attribute original inspiration/fork to [Omalauncher](https://github.com/SimonSchubert/omalauncher).
- Local Windows environment has no JDK/Android SDK: run PowerShell XML/comment/import checks locally and run `:app:testFossDebugUnitTest` + `:app:assembleFossRelease` via GitHub Actions CI.

## Review Focus

- **Cold-start widget tap while Linux is stopped or booting:** Tapping an agent/terminal widget when `linuxStopped == true` or `Runtime` just started must auto-boot Arch Linux cleanly and open the target window once ready (not dump the user on an error or Settings), unless Arch is not installed (routes to `MainActivity` setup) -> pinned by unit test in Task 5.
- **Active agent tracking for `foot` (the default `TERMINAL_BUILT_IN = false`):** Widget active indicators and window focusing must track Wayland/`WindowManager.appWindows` (`launchedAgents`) identically to built-in `TerminalWindows` (`omaterminal`) -> pinned by unit test in Task 5.
- **Tapping an already-running agent widget must focus, never duplicate (and handle stale Recents cards after process restart):** Matching open window handles (`TerminalWindows.get` / `WindowManager.windowByHandle` + `ActivityManager.appTasks`) must reuse the live task, while stale handles fall back cleanly to launching -> pinned by unit test in Task 5.
- **Passive widget updates must not eagerly instantiate `Speaker` / TTS:** `WidgetUpdater` reading `VoiceSession` state must check `voiceSession.isInitialized()` before reading `Phase`, avoiding audio/TTS initialization on every background widget refresh -> pinned by unit test in Task 5.
- **Glance `SizeMode.Responsive` breakpoints & missing/corrupt persisted shortcut IDs:** Shrinking `AgentsStatusWidget` down to `2×1` or tapping `AgentShortcutWidget` after uninstalling an agent must gracefully hide secondary buttons and route cleanly without crashing -> pinned by unit test in Task 6.

---

### Task 1: Decouple Core Utilities, Replace `ExtraKeys` in Compose & Retire Legacy `SettingsActivity`

**Files:**
- Create: `app/src/main/kotlin/dev/omalauncher/core/Json.kt`, `app/src/main/kotlin/dev/omalauncher/core/Crypto.kt`, `app/src/main/kotlin/dev/omalauncher/core/FileWatcher.kt`
- Create: `app/src/main/kotlin/dev/omalauncher/linux/PhoneSensors.kt` (extracted `battery`, `PhoneLocation`, `PhoneCalendar`, `AirPods` helpers needed by `PhoneBridge`)
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/ExtraKeys.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/Theme.kt`, `app/src/main/kotlin/dev/omalauncher/ui/BrowserView.kt`, `app/src/main/kotlin/dev/omalauncher/ui/Keyboard.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/linux/Bootstrap.kt`, `app/src/main/kotlin/dev/omalauncher/linux/Shell.kt`, `app/src/main/kotlin/dev/omalauncher/linux/PhoneBridge.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/upgrade/ManagedFiles.kt`, `app/src/main/kotlin/dev/omalauncher/upgrade/SyncedFile.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/voice/AgentLink.kt`, `app/src/main/kotlin/dev/omalauncher/voice/ModelFiles.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/MainActivity.kt`, `app/src/main/kotlin/dev/omalauncher/VoiceActivity.kt`, `app/src/main/kotlin/dev/omalauncher/App.kt`, `app/src/main/kotlin/dev/omalauncher/Runtime.kt`
- Test: `app/src/test/kotlin/dev/omalauncher/ui/ExtraKeysSpecTest.kt`

**Interfaces:**
- Produces: `dev.omalauncher.core.{Json, Value, Obj, Str, Num, Bool, Lst, Null, bool, sha256Hex, hex, shQuote, watchFile}`, `dev.omalauncher.linux.{PhoneLocation, PhoneCalendar, AirPods, Aap, battery}`, `MainActivity.launchIntent(context, tab, systemSection, subpage)`, `ExtraKeys(runtime, modifier)` (pure Compose, zero `WidgetKeybar` dependency).

- [ ] **Step 1: Write failing unit test `ExtraKeysSpecTest` covering the two terminal rows and modifier latches**

```kotlin
package dev.omalauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraKeysSpecTest {
    @Test
    fun twoRowsMatchStandardTerminalLayout() {
        assertEquals(2, ExtraKeyRows.rows.size)
        assertEquals(listOf("esc", "/", "-", "home", "up", "end", "pgup"), ExtraKeyRows.rows[0].take(7).map { it.id })
        assertTrue(ExtraKeyRows.rows[1].any { it.latch == "ctrl" } && ExtraKeyRows.rows[1].any { it.latch == "alt" })
    }
}
```

- [ ] **Step 2: Extract `core/` utilities and `PhoneSensors` from `widgets/` & `owl/`**

Copy pure `Json`/`Value` parser/serializer, `sha256Hex`/`hex`/`shQuote`/`Pins`, `watchFile`, `KeyNames`, and `PhoneBridge` sensor/battery helpers out of `widgets/lang` and `widgets/runtime` into `core/` and `linux/PhoneSensors.kt`. Update imports in `Bootstrap.kt`, `Shell.kt`, `PhoneBridge.kt`, `ManagedFiles.kt`, `SyncedFile.kt`, `ModelFiles.kt`, `Net/Http.kt`, `Keyboard.kt`.

- [ ] **Step 3: Replace `WidgetKeybar` in `ui/ExtraKeys.kt` with native Compose two-row toolbar**

Define `internal object ExtraKeyRows` + `ExtraKeys(runtime, modifier)` directly using `RepeatingKeyCap`, `ModifierKey` (`ctrl`/`alt` `KeyboardBridge` latches), clipboard `ctrl+insert`/`shift+insert`, and `ImagePicker`. Remove `WidgetKeybar`, `WidgetInstance`, `LocalHomeCovered`, `frost`, `NativeMeshKernel`/`MeshKernels` calls from `Theme.kt`, `BrowserView.kt`, and `App.kt`.

- [ ] **Step 4: Route `VoiceActivity`, `Runtime.openSettings`/`openLinux`, and `AgentLink` onto `MainActivity` deep links**

Add `MainActivity.launchIntent(context: Context, tab: String?, section: String?, subpage: String?)` and read extras in `MainActivity` -> `AppHubRoot`. Remove `WidgetEngine.GUEST_DIR` in `AgentLink.kt` (use `Proot.GUEST_HOME`) and remove `editByVoicePrompt` dependency from `VoiceActivity.kt`. Update `Runtime.kt` to remove `widgets`, `androidApps`, `usage`, `terminals`, `computerLink`, `deviceSync`, `announcements`, `launcherFiles` (`widgets::managed`), leaving `linuxApps`, `themes`, `agents`, `pacman`, `phoneFolders`, `phoneBridge`, `style`, `terminalWindows`, `wm`, `voice`.

- [ ] **Step 5: Verify no leftover `widgets.` / `apps.` / `SettingsActivity` references outside deleted directories**

Run PowerShell `Select-String` across retained files (`App.kt`, `Runtime.kt`, `ExtraKeys.kt`, `Theme.kt`, `BrowserView.kt`, `Keyboard.kt`, `linux/`, `voice/`) confirming zero imports of `dev.omalauncher.widgets`, `dev.omalauncher.apps`, or `SettingsActivity`, plus comment-count baseline check.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/kotlin app/src/test/kotlin
git commit -m "Refactor: decouple core utils, native Compose ExtraKeys, and MainActivity deep links"
```

---

### Task 2: Delete Dead Home-Launcher Code, Legacy Settings & Online Omarchy Catalog

**Files:**
- Delete directories: `app/src/main/kotlin/dev/omalauncher/widgets/`, `app/src/main/kotlin/dev/omalauncher/apps/`, `app/src/main/kotlin/dev/omalauncher/ui/home/`, `app/src/main/kotlin/dev/omalauncher/ui/store/`, `owl/`
- Delete files: `PinShortcutActivity.kt`, `OwlAppActivity.kt`, `SettingsActivity.kt`, `ui/settings/SettingsPages.kt`, `ui/settings/LinkComputer.kt`, `ui/settings/ThemeCatalogScreen.kt`, `linux/ComputerLink.kt`, `linux/DeviceSync.kt`, `net/Announcements.kt`, `theme/ThemeCatalog.kt`, `assets/widgets/`, `assets/owl-check.sh`, `assets/owl-send.sh`, `assets/omalauncher-link.sh`, `assets/omalauncher-sync.sh`
- Delete obsolete tests for removed subsystems: `apps/*`, `ui/home/*`, `ui/store/*`, `widgets/*`, `linux/ComputerLinkTest.kt`, `linux/LinkScriptTest.kt`, `net/AnnouncementsTest.kt`, `theme/ThemeCatalogTest.kt`
- Modify: `settings.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/dev/omalauncher/theme/Style.kt`, `app/src/main/kotlin/dev/omalauncher/theme/ThemeStore.kt`, `app/src/main/kotlin/dev/omalauncher/ui/app/AppHub.kt`, `app/src/main/res/values*/strings*.xml`, `app/src/test/resources/comment-baseline.txt`, `app/src/test/kotlin/dev/omalauncher/theme/StyleTest.kt`

**Interfaces:**
- Produces: Lightweight clean module structure (`settings.gradle.kts` with only `:app`; `SettingsPage` enum trimmed to `{ Themes, Permissions, Licenses }` in `ui/app/AppHub.kt` or `ui/settings/SettingsScreen.kt`; `Style.kt` pruned of `home.*`/`widgets.*`/`gestures.*` keys).

- [ ] **Step 1: Delete dead home-launcher source directories, assets, `:owl`, and obsolete tests**

Remove all listed obsolete files/directories cleanly. Strip `OmarchyWallpaperService` references from `ThemeStore.kt` & `Theme.kt` and remove `include(":owl")` in `settings.gradle.kts` + `project(":owl")` / `inputs.dir("src/main/assets/widgets")` in `app/build.gradle.kts`.

- [ ] **Step 2: Prune dead `Style.kt` home/widget/gesture settings & update `StyleTest`**

Remove launcher-only grid/widget/drawer/gesture flags from `Style.kt` (keeping appearance/theme/font/terminal/keybar/hardware-keyboard settings used by `AppHub`, `Theme`, `TerminalFont`, `LauncherFont`, and `ExtraKeys`) and update `StyleTest.kt` assertions to match retained settings.

- [ ] **Step 3: Clean `AndroidManifest.xml` & `AppHub.kt` of removed Activities & `Computers` section**

Remove `PinShortcutActivity`, `OwlAppActivity`, `SettingsActivity` declarations from `AndroidManifest.xml`. In `AppHub.kt`, remove `SettingsPage.Computers` (`LinkedComputersScreen`) and keep `SettingsPage.Themes`, `SettingsPage.Permissions`, `SettingsPage.Licenses` (with a temporary stub or wiring ready for Task 4's local palette picker). Update `comment-baseline.txt` removing deleted file entries.

- [ ] **Step 4: Run local static checks & push branch to verify `:app:testFossDebugUnitTest` passes in CI**

Verify XML validity (`strings*.xml`, `AndroidManifest.xml`), zero unbaselined comments across remaining Kotlin files, commit, push, and run CI unit test check (`gh workflow run` or fast check).

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "Cleanup: remove home-launcher widgets, :owl, apps catalog, and online Omarchy links"
```

---

### Task 3: Full Rebrand (`xaku56/arch-agents`, `dev.archagents`), CI Update & `README.md` Rewrite

**Files:**
- Modify: `settings.gradle.kts`, `app/build.gradle.kts`, `app/proguard-reproducible.pro`, `.github/workflows/android-apk.yml`
- Move/Rename packages: `app/src/main/kotlin/dev/omalauncher/**` -> `app/src/main/kotlin/dev/archagents/**`, `app/src/test/kotlin/dev/omalauncher/**` -> `app/src/test/kotlin/dev/archagents/**`, `app/src/foss/**`, `app/src/play/**`
- Modify: `app/src/main/AndroidManifest.xml`, `app/src/foss/kotlin/dev/archagents/LauncherUpdates.kt` (rename -> `AppUpdates.kt`), `app/src/main/kotlin/dev/archagents/ui/settings/LicensesScreen.kt`
- Modify: `app/src/main/res/values/themes.xml`, `app/src/main/res/values*/strings*.xml`, `app/src/main/res/xml/*.xml`, `app/src/main/assets/omalauncher.sh` -> rename `archagents.sh`, `app/src/main/kotlin/dev/archagents/linux/Proot.kt`, `app/src/main/kotlin/dev/archagents/voice/AgentLink.kt`
- Modify: `app/src/test/resources/comment-baseline.txt`
- Rewrite: `README.md`

**Interfaces:**
- Produces: Package `dev.archagents`, `applicationId = "dev.archagents"`, scheme `archagents://`, guest CLI `/usr/local/bin/archagents` (+ `omalauncher`/`phone` compat symlinks), guest config dir `~/.config/archagents/`, CI artifact `archagents-foss-$build`, `AppUpdates` checking `https://api.github.com/repos/xaku56/arch-agents/releases/latest`.

- [ ] **Step 1: Rename GitHub repository & update local remote**

Run `gh repo rename arch-agents --yes` inside `C:\Users\zgami\Projects\omalauncher-material3` and update local git `origin` URL to `https://github.com/xaku56/arch-agents.git`.

- [ ] **Step 2: Move Kotlin package `dev.omalauncher` -> `dev.archagents` across main/foss/play/test and update `comment-baseline.txt`**

Move directory trees with `git mv`, replace `package dev.omalauncher` / `import dev.omalauncher` and `Runtime` `setClassName(context, "dev.archagents.$activity")` / `ShareInActivity` `ComponentName` / `FileProvider` authority (`${applicationId}.fileprovider`). Update `rootProject.name = "ArchAgents"`, `namespace = "dev.archagents"`, `applicationId = "dev.archagents"`. Rename theme styles to `Theme.ArchAgents*`.

- [ ] **Step 3: Repoint `AppUpdates`, `LicensesScreen`, `VOICE_PROMPT`, guest CLI & `.github/workflows/android-apk.yml`**

- `AppUpdates.kt`: point release check URL to `https://api.github.com/repos/xaku56/arch-agents/releases/latest`.
- `LicensesScreen.kt`: point source URL to `https://github.com/xaku56/arch-agents` and drop widget/owl license rows from `strings_linux.xml` / `assets/licenses` if unused.
- `AgentLink.kt`: rewrite `VOICE_PROMPT` cleanly for **Arch Agents** CLI assistant using `archagents` helper command (removing "launcher" / "all my launcher" mentions).
- `Proot.kt` & `PhoneBridge.kt`: store app config under `~/.config/archagents/`, install primary `/usr/local/bin/archagents` from `archagents.sh`, keeping thin `omalauncher` and `phone` forwarder shims.
- `.github/workflows/android-apk.yml`: update artifact name (`archagents-foss-$build`) and manifest verifier (`expected_id="dev.archagents"` / `.preview`).

- [ ] **Step 4: Rewrite `README.md` for Arch Agents (with Omalauncher attribution)**

Rewrite `README.md` clearly documenting:
- What Arch Agents is (standalone Arch Linux ARM `proot` companion app for Samsung One UI / Android with Material 3 Expressive UI, built-in terminal + Wayland/`foot` GUI support, CLI AI coding agents, voice input, and Jetpack Glance home widgets).
- `archagents` guest CLI helper commands (`notify`, `share`, `folders`, `ls`, `get`, `put`, `pick`, `battery`, `location`, `calendar`).
- Explicit attribution section crediting [Omalauncher](https://github.com/SimonSchubert/omalauncher) by Simon Schubert as the project foundation/fork origin.
- Build & CI signing instructions.

- [ ] **Step 5: Run CI unit test + release build verification before adding new features**

Commit, push to `origin/material3`, run `gh workflow run android-apk.yml --ref material3 -f variant=release` and confirm `:app:testFossDebugUnitTest` + `:app:assembleFossRelease` + `Verify APK manifest` (`dev.archagents`) pass cleanly.

---

### Task 4: Offline Theme Palettes + Custom Palette Picker & Linux GUI Apps Tab

**Files:**
- Create: `app/src/main/kotlin/dev/archagents/ui/settings/PaletteScreen.kt`, `app/src/main/kotlin/dev/archagents/ui/settings/LinuxAppsScreen.kt`
- Modify: `app/src/main/kotlin/dev/archagents/theme/Style.kt`, `app/src/main/kotlin/dev/archagents/theme/ThemeStore.kt`, `app/src/main/kotlin/dev/archagents/ui/app/AppHub.kt`
- Modify: `app/src/main/res/values/strings_linux.xml`, `app/src/main/res/values-ru/strings_linux.xml`
- Test: `app/src/test/kotlin/dev/archagents/theme/CustomPaletteTest.kt`, `app/src/test/kotlin/dev/archagents/linux/LinuxAppListFilterTest.kt`

**Interfaces:**
- Consumes: `ThemeStore.themes` (23 bundled `BundledTheme` palettes), `Style.DYNAMIC_COLOR`, `Style.THEME`, `LinuxAppCatalog` (`runtime.linuxApps`), `Runtime.launchApp(id: String)`.
- Produces: `Style.CUSTOM_ACCENT`, `Style.CUSTOM_BG`, `Style.CUSTOM_SURFACE`, `Style.CUSTOM_FG` (when `Style.THEME == "custom"`), `PaletteScreen(runtime, onDismiss)`, `LinuxAppsScreen(runtime)`.

- [ ] **Step 1: Write failing tests for custom palette color encoding & Linux GUI app search filter**

```kotlin
package dev.archagents.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CustomPaletteTest {
    @Test
    fun parsesValidHexAndRejectsInvalid() {
        assertEquals(0xFF7AA2F7.toInt(), parsePaletteHex("#7AA2F7"))
        assertNull(parsePaletteHex("not-hex"))
    }
}
```
And `LinuxAppListFilterTest` testing `filterLinuxApps(apps, query)` case-insensitive substring matching on `app.name` / `app.id`.

- [ ] **Step 2: Add custom palette support in `Style.kt` & `ThemeStore.kt`**

Add `Style.CUSTOM_BG`, `Style.CUSTOM_SURFACE`, `Style.CUSTOM_FG`, `Style.CUSTOM_ACCENT` flags/colors and handle `theme == "custom"` cleanly in `ThemeStore` (writing custom hex palette into runtime `Palette` + guest theme config without any remote `ThemeCatalog` HTTP dependency).

- [ ] **Step 3: Build `PaletteScreen.kt` (Dynamic Material You + 23 bundled palettes + Custom Palette editor)**

Render offline Material 3 screen showing:
1. Material You Dynamic Colors toggle;
2. Curated swatch presets + hex accent/surface customization for `"Своя палитра"` (`Custom`) when selected;
3. Grid/list of the 23 built-in palettes with live color dots.
All labels stored in `strings_linux.xml` (EN + RU). Wire `SettingsPage.Themes` in `AppHub.kt` to `PaletteScreen`.

- [ ] **Step 4: Build `LinuxAppsScreen.kt` & add «Приложения» (`Apps`) segment to `SystemTab` in `AppHub.kt`**

Add `SystemSection.Apps` in `AppHub.kt` segmented selector (`Arch Linux`, `Агенты`, `Пакеты`, `Приложения`). When `LinuxState.Installed`, `LinuxAppsScreen` shows a search bar, refresh action (`runtime.linuxApps.refresh()`), and `GroupedCard` rows for each `LinuxApp` (decoded icon + name) launching into its Wayland window via `runtime.launchApp(app.id)` on tap.

- [ ] **Step 5: Verify local XML / comments / tests & commit**

```bash
git add app/src/main/kotlin app/src/main/res app/src/test/kotlin
git commit -m "Feat: offline/custom theme palette screen and Linux GUI apps launcher tab"
```

---

### Task 5: Unified Widget Snapshot State, `WidgetUpdater` & `WidgetLaunchActivity` Trampoline

**Files:**
- Create: `app/src/main/kotlin/dev/archagents/ui/widget/AgentWidgetSnapshot.kt`, `app/src/main/kotlin/dev/archagents/ui/widget/WidgetUpdater.kt`, `app/src/main/kotlin/dev/archagents/WidgetLaunchActivity.kt`
- Modify: `app/src/main/kotlin/dev/archagents/ui/terminal/TerminalWindows.kt`, `app/src/main/kotlin/dev/archagents/ui/WindowManager.kt`, `app/src/main/kotlin/dev/archagents/Runtime.kt`, `app/src/main/AndroidManifest.xml`
- Test: `app/src/test/kotlin/dev/archagents/ui/widget/AgentWidgetSnapshotTest.kt`

**Interfaces:**
- Produces:
  - `data class AgentWidgetSnapshot(linuxState: WidgetLinuxState, activeAgentId: String?, activeAgentName: String?, voicePhase: VoiceSession.Phase, openTerminalCount: Int, openAgentIds: Set<String>, installedAgents: List<AgentWidgetItem>)`
  - `WidgetLinuxState` enum `{ NotInstalled, Installing, Ready, Stopped }`
  - `resolveStatusHeadline(snapshot): WidgetHeadline` (pure function tested in JVM test)
  - `WidgetUpdater(context, runtime)` (debounced 150ms conflated updates, reads `voiceSession.isInitialized()` before accessing `VoiceSession`)
  - `WidgetLaunchActivity.intent(context, action: String, agentId: String?)` (focuses existing live window task across both `TerminalWindows` + `WindowManager.appWindows` / `ActivityManager.appTasks`, opens `VoiceActivity` for voice/approval, or auto-starts stopped/booting Arch Linux before launching).

- [ ] **Step 1: Write failing unit tests in `AgentWidgetSnapshotTest.kt` (covering all Review Focus cases)**

Test:
1. Headline priority: `Approval` beats `Working`/`Thinking`, which beats `openTerminalCount`, which beats `Installing`/`Ready`/`Stopped`/`NotInstalled`.
2. Combining open sessions from BOTH `TerminalWindows` (`omaterminal`) and `WindowManager` Wayland (`foot`) populates `openTerminalCount` and `openAgentIds` identically.
3. Cold-start JSON/SharedPreferences snapshot serialization preserves installed agents when `Runtime` has not booted yet, while resetting transient `openTerminalCount = 0` after process restart.
4. `decideWidgetTapAction(...)` routes: (a) `Voice`/`Approval` -> `OpenVoice`, (b) `NotInstalled` -> `OpenSetup`, (c) `agentId in liveAgentTaskIds` -> `FocusExistingTask`, (d) `Stopped`/`Booting` -> `AutoBootAndLaunch(agentId)`.

- [ ] **Step 2: Expose observable window/agent tracking in `TerminalWindows.kt`, `WindowManager.kt`, and `Runtime.kt`**

Track `mutableStateOf` / callback notifications on open/close in both `TerminalWindows` (`omaterminal`) and `Runtime`/`WindowManager` (`foot` + GUI windows with `Agent?` association & Recents URI handle), plus safe read-only access `fun voiceStateOrNull(): Pair<VoiceSession.Phase, String?>?` in `Runtime.kt` guarded by `voiceSession.isInitialized()` so `Speaker`/TTS is NEVER initialized passively! Add `suspend fun awaitLinuxReady(): Boolean` + `fun focusOrLaunchAgent(agentId: String)` + `fun focusOrLaunchTerminal()` in `Runtime.kt`.

- [ ] **Step 3: Implement `AgentWidgetSnapshot.kt`, `WidgetUpdater.kt` & `WidgetLaunchActivity.kt`**

Implement pure snapshot state model, cold-start `SharedPreferences` cache, debounced `WidgetUpdater`, and exported single-shot transparent trampoline `WidgetLaunchActivity` (declared in `AndroidManifest.xml` with `excludeFromRecents="true"`, `theme="@style/Theme.ArchAgents.Dialog"`). When tapping while Linux is `Stopped`, show minimal loading indicator or run `startLinux()`, await `LinuxState.Installed`, launch target window, and `finish()`.

- [ ] **Step 4: Check local policy rules & commit**

Verify zero `//` comments in new Kotlin files and commit.

```bash
git add app/src/main/kotlin app/src/main/AndroidManifest.xml app/src/test/kotlin
git commit -m "Feat: observable widget state, cold-boot cache, and focus/auto-start trampoline"
```

---

### Task 6: Jetpack Glance Widgets (`AgentsStatusWidget`, `AgentShortcutWidget`, Pinning) & Final CI Verification

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/play-permissions.txt`, `app/proguard-rules.pro` (if needed), `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/kotlin/dev/archagents/ui/widget/AgentsStatusWidget.kt`, `app/src/main/kotlin/dev/archagents/ui/widget/AgentShortcutWidget.kt`, `app/src/main/kotlin/dev/archagents/ui/widget/AgentWidgetConfigActivity.kt`
- Create: `app/src/main/res/xml/widget_agents_status.xml`, `app/src/main/res/xml/widget_agent_shortcut.xml`
- Modify: `app/src/main/kotlin/dev/archagents/Runtime.kt` (wire `WidgetUpdater`), `app/src/main/kotlin/dev/archagents/ui/settings/AgentsScreen.kt` (pin icon button), `app/src/main/res/values/strings_linux.xml`, `app/src/main/res/values-ru/strings_linux.xml`
- Test: `app/src/test/kotlin/dev/archagents/ui/widget/WidgetResponsiveLayoutTest.kt`

**Interfaces:**
- Consumes: `AgentWidgetSnapshot`, `WidgetUpdater`, `WidgetLaunchActivity.intent(...)`, `androidx.glance.appwidget.*`, `androidx.glance.material3.GlanceTheme`.
- Produces: `AgentsStatusWidgetReceiver`, `AgentShortcutWidgetReceiver`, `AgentWidgetConfigActivity`.

- [ ] **Step 1: Add Jetpack Glance `1.1.1` dependencies to `gradle/libs.versions.toml` & `app/build.gradle.kts`**

Add `androidx-glance-appwidget` and `androidx-glance-material3` (`1.1.1`), ensure Glance receiver/state keep rules if R8 requires any, and update `app/play-permissions.txt` if Glance `work-runtime` adds manifest permissions (`WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`).

- [ ] **Step 2: Write failing unit tests in `WidgetResponsiveLayoutTest.kt` for small-size breakpoints & stale/missing shortcut fallback**

```kotlin
package dev.archagents.ui.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetResponsiveLayoutTest {
    @Test
    fun selectsExpectedLayoutModeAndHandlesMissingAgent() {
        assertEquals(PanelLayoutTier.Compact, panelTierFor(DpSize(120.dp, 48.dp)))
        assertEquals(PanelLayoutTier.Medium, panelTierFor(DpSize(260.dp, 48.dp)))
        assertEquals(PanelLayoutTier.Expanded, panelTierFor(DpSize(260.dp, 120.dp)))
        assertEquals("default", resolveShortcutTarget(configuredId = "removed-agent", installedIds = listOf("claude", "codex")))
    }
}
```

- [ ] **Step 3: Implement `AgentsStatusWidget` with `SizeMode.Responsive` (`COMPACT`, `MEDIUM`, `EXPANDED`) & `res/xml/widget_agents_status.xml`**

Implement `GlanceTheme` Material 3 layout with `LocalSize`:
- `Compact`: status dot + 1-line truncated status + Voice & Terminal icon buttons.
- `Medium`: compact status line + row of up to 4 installed agent icons (with running dot) + Voice & Terminal buttons.
- `Expanded`: status header + agent status/open-windows subtitle + Voice & Terminal buttons + row of up to 5 installed agent tiles with icons and labels.
All taps invoke `actionStartActivity(WidgetLaunchActivity.intent(...))`.

- [ ] **Step 4: Implement `AgentShortcutWidget`, `AgentWidgetConfigActivity`, XML metadata & in-app Pin button**

Create `AgentWidgetConfigActivity` (Material 3 Expressive list picking installed agent, Terminal, or Voice; writes `Preferences` to Glance state, triggers `update`, returns `RESULT_OK`), `AgentShortcutWidget` (centered `agent_*` drawable, optional compact label on `>= 80dp` height, active status dot), and subtle Pin button on installed agents in `AgentsScreen.kt` (`AppWidgetManager.requestPinAppWidget`). Declare both receivers and `AgentWidgetConfigActivity` in `AndroidManifest.xml`.

- [ ] **Step 5: Wire `WidgetUpdater` updates in `Runtime.kt` & add EN/RU widget strings**

Trigger `WidgetUpdater.refresh()` on `Bootstrap.state` transitions, `AgentStore` changes, `VoiceSession` phase transitions, and `TerminalWindows`/`WindowManager` window open/close events.

- [ ] **Step 6: Run local checks + full CI unit test suite & release APK build (`assembleFossRelease`)**

Verify XML syntax, comment counts (`CommentPolicyTest`), zero hardcoded text (`HardcodedTextTest`), commit, push to `origin/material3`, run `gh workflow run android-apk.yml --ref material3 -f variant=release`, inspect logs if anything fails (e.g. `play-permissions.txt`, R8, test assertion), fix cleanly until CI is green, and download verified `ArchAgents-Release-arm64.apk`.
