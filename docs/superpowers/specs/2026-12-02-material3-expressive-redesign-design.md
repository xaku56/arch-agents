# Material 3 Expressive Redesign for OmaLauncher Fork

**Date:** 2026-12-02
**Repository:** `xaku56/omalauncher-material3` (branch `material3`)
**Target device:** Samsung Galaxy A55 (`SM-A556E`, Android 17, ARM64) + Android 10+ (`minSdk = 29`)

---

## 1. Intent & Why

The user wants a full-featured fork of OmaLauncher (keeping Arch Linux ARM via PRoot, Wayland Linux apps in Recents, terminal, CLI agents like Codex & Antigravity, and OWL widget creation) that looks and feels like a modern native **Material 3 Expressive** Android app instead of an Omarchy/Hyprland terminal-style launcher.

The initial Material 3 pass (`442ef35a`) only touched ~116 lines (top-level settings rows, `PanelFrame`, `PanelSearchField`, and `PrimaryButton`). On device screenshots, ~90% of the app remained sharp-cornered (`0 dp`), `2 dp`-bordered, monospace, and flat-colored because:
1. `Style.kt` defaults still force `CORNER_SCALE = 0.0`, `TILE_BORDER_WIDTH = 2.0`, `SCREEN_BORDER_WIDTH = 2.0`, and `FONT = "system"` (Android monospace).
2. `StyleStore.importPrefs` forces `Corners.of(null) -> Edge (0f)` on fresh installs.
3. Most screens (`StyleScreen`, `LinuxScreen`, `Setup`, `PromptBar`, `WidgetTile`, `AgentsScreen`, `PackagesScreen`, popups, dialogs) still render raw `BasicText(Mono)` and hand-drawn boxes instead of `androidx.compose.material3` (`1.5.0`) components.
4. `Theme.kt` only maps Omarchy palettes without Android Material You dynamic colors or full M3 tonal surface elevation.

---

## 2. Goals, Non-Goals & Anti-Goals

### Goals
- **Material You Dynamic Color by default** on Android 12+ (`API 31+`), synced into `Palette` so both Compose UI and all OWL widgets (bundled and agent-generated) automatically adapt to the phone's wallpaper and system dark/light theme.
- **Keep Omarchy themes as an optional palette mode** in Appearance settings (mapping any selected Omarchy theme into a complete Material 3 tonal `ColorScheme`).
- **Clean system sans-serif typography** across all launcher UI and regular OWL widget text by default, reserving monospace strictly for terminal views, code/log output, and explicit `font: "mono"` widget elements.
- **Expressive Material 3 geometry & components across all screens**: soft `20–28 dp` rounded surfaces, `0 dp` default borders, tonal container hierarchy (`surfaceContainerLowest` → `surfaceContainerHighest`), real M3 controls (`Switch`, `SingleChoiceSegmentedButtonRow`, `Slider`, `Checkbox`, `FilledTonalButton`, `Button`, `TextButton`, `LinearProgressIndicator`), and pill-shaped home `PromptBar`.
- **100% feature parity** with upstream OmaLauncher FOSS + Preview build variants (`foss` full permissions, `preview` reduced permissions with `.preview` suffix for sideloading alongside upstream).
- **Fast, repeatable CI builds** in GitHub Actions with native-dependency caching and optional persistent APK signing so updates preserve installed Arch Linux data.

### Non-Goals
- Removing launcher functionality or converting OmaLauncher into a non-launcher app with Jetpack Glance widgets (deferred until after testing the redesigned fork).
- Rewriting individual bundled `.owl` widget layouts (e.g., `10-today.owl`, `20-fetch.owl`, `50-koi.owl`) unless a specific compatibility issue arises — OWL widgets inherit the new look automatically via `Palette`, `LauncherStyle`, and `Render.kt`.
- Adding custom One UI-specific skins or duplicating Samsung proprietary components.

### Anti-Goals (What would make this a failure)
- **Half-migrated UI ("Frankenstein look")** where Settings looks like Material 3 while Appearance, Linux setup, Packages, Agents, Popups, or Home remain sharp-edged monospace boxes.
- **Breaking OWL widget compatibility** (e.g., removing `Palette` color names, breaking `corners` scaling, or forcing sans-serif inside terminal/code/explicit-mono widgets).
- **Breaking upstream repo tests** (`HardcodedTextTest`, `StyleTest`, `CommentPolicyTest`, `BuildLimitsTest`).
- **Breaking keyboard/D-pad focus navigation** (`holdsKeys`, `passesKeys`, `takesPassedKeys`) already wired through OmaLauncher screens.

---

## 3. Constraints

- **Toolchain & SDK:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 29`, `compose-material3 = 1.5.0`, Compose Multiplatform `1.12.2`, Kotlin `2.4.21`.
- **Build environment:** Local machine is Windows without Android SDK/NDK/WSL; all APK builds and JVM unit tests run in GitHub Actions (`ubuntu-latest`) via `.github/workflows/android-apk.yml`.
- **Repo policies enforced by unit tests:**
  - `HardcodedTextTest`: all new user-visible strings must live in `app/src/main/res/values/strings_*.xml` (plus Russian translations in `app/src/main/res/values-ru/strings_*.xml`).
  - `StyleTest`: validates `Style` defaults, `style.toml` round-trip encoding, and `defaults.toml` parsing — must be updated alongside any default changes in `Style.kt`.
  - `CommentPolicyTest`: enforces project comment style rules.
- **Play Protect & sideloading:** Both `preview` (`dev.omalauncher.preview`, without SMS/call-log/notification-listener permissions) and `foss` (`dev.omalauncher`, full permissions) variants must keep building and passing manifest checks in CI.

---

## 4. Approaches Considered

### Approach 1: Full Material 3 Expressive Design System + All Screens + CI Caching *(Selected)*
Upgrade the theme/style/font foundation (`Theme.kt`, `Style.kt`, `StyleStore.kt`, `LauncherFont.kt`, `Render.kt`), replace shared UI primitives (`Components.kt`, `FileDialogs.kt`), redesign the home screen (`PromptBar`, `WidgetTile`, `ShortcutTile`, `HomeMenu`, `AppDrawer`, `PagesScreen`), and migrate every settings/store/voice/files screen to real Material 3 components — while also adding native-dependency caching and optional persistent signing in GitHub Actions.
- **Pros:** Cohesive, genuinely native Material 3 Expressive experience everywhere; OWL widgets automatically adopt Material You colors, rounded corners, and sans-serif text; fast 3–5 min CI iterations.
- **Trade-offs:** Touches more UI files across multiple staged commits, requiring careful preservation of focus/keyboard hooks and existing unit tests.

### Approach 2: Core Defaults + Top 4 Screens Only *(Rejected)*
Change `Style.kt` defaults + Material You and redesign only Home, Settings, Appearance, and Linux, leaving Agents, Packages, Store, Voice, Files, and popups in the original monospace box style.
- **Why rejected:** Directly causes the disjointed look the user wanted to fix; navigating into Packages, Agents, or dialogs would break visual consistency immediately.

---

## 5. Architecture & Design Details

### 5.1 Color System, Wallpaper & Linux Theming *(User-decided: 1A, 2A)*
- Add `Style.DYNAMIC_COLOR = Setting.Flag("theme.dynamic-color", true, ...)` to `Style.kt` and `StyleFile.ALL`.
- In `Theme.kt`:
  - `LauncherMaterialTheme` checks `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LauncherStyle.dynamicColor`.
  - **When Dynamic Color is active (Android 12+):**
    - Use `dynamicDarkColorScheme(context)` or `dynamicLightColorScheme(context)` based on `isSystemInDarkTheme()`.
    - Sync `Palette` with the active dynamic `ColorScheme` via `Palette.applyColorScheme(scheme, isLight)` (while keeping `ThemeStore`'s loaded Omarchy palette stored so toggling Dynamic Color off restores it cleanly):
      - `background` = `scheme.surface` (or `scheme.background`)
      - `surface` = `scheme.surfaceContainerHigh`
      - `foreground` = `scheme.onSurface`
      - `muted` = `scheme.onSurfaceVariant`
      - `accent` = `scheme.primary`
      - `border` = `scheme.outlineVariant`
      - `red` = `scheme.error`
      - `green` = `scheme.tertiary`
      - Named ANSI/semantic keys (`blue`, `cyan`, `magenta`, `yellow`, `orange`, `color0..15`) retain readable Material-harmonized fallbacks so OWL widgets like `20-fetch.owl` and `10-today.owl` always have vivid, legible colors.
    - **Home screen wallpaper (`1A`):** `MainActivity`'s window already declares `android:windowShowWallpaper = true`. When Dynamic Color is active (Android 12+), `Launcher.kt` leaves the window transparent and skips drawing `runtime.themes.wallpaper` so the user's real Android/One UI system wallpaper shows through and matches Material You colors. `Backdrop` / `Frost.kt` returns `null` (no local-file blur) while using the system wallpaper; cards rely on semi-transparent Material 3 tonal surfaces (`surfaceContainer` with `TILE_OPACITY`). In `StyleScreen`, the Omarchy `BackgroundSection` is hidden or clearly noted as active only when using an Omarchy theme.
  - **When Dynamic Color is off (or Android < 12):**
    - Build a complete Material 3 tonal `ColorScheme` from the active Omarchy `ThemePalette`, populating all M3 container roles (`surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`, `primaryContainer`, `onPrimaryContainer`, `secondary`, `secondaryContainer`, `onSecondaryContainer`, `tertiary`, `outline`, `outlineVariant`, `errorContainer`, `onErrorContainer`) with contrast-checked foreground colors.
    - `Launcher.kt` draws the Omarchy theme wallpaper (and supports `Frost.kt` blur if enabled) just like upstream.
- **Linux guest apps & terminals (`2A`):**
  - Built-in terminal, `foot`, `btop`, GTK apps, and CLI agent configs (`GuestThemeConfig`, `LinuxWindowActivity`) stay on the stored Omarchy theme (`ThemeStore.current`, defaulting to dark Tokyo Night) and are **not** recolored by Material You. Only Compose launcher UI and OWL widgets follow Dynamic Color.
- **Interaction with Omarchy theme picker:**
  - Selecting an Omarchy theme in `StyleScreen` or `HomeMenu`'s `ThemeStrip` automatically sets `Style.DYNAMIC_COLOR = false` so the chosen palette and wallpaper take effect immediately.
  - Toggling the **Material You / Dynamic colors** switch back on sets `Style.DYNAMIC_COLOR = true`.

### 5.2 Typography Split *(User-decided)*
- Default launcher UI font (`Style.FONT == Style.SYSTEM_FONT`):
  - `LauncherMaterialTheme` uses clean Material 3 sans-serif `Typography` (`FontFamily.Default`) with expressive scale and weights (semi-bold display/headlines, medium titles/labels, regular body).
  - Keep a dedicated `MonoFont` (`LauncherFont.systemMono` with Noto/Nerd symbol fallbacks) separate from `LauncherStyle.uiFont`.
  - `Render.kt` (OWL widgets):
    - `font == null` uses `LauncherStyle.uiFont` (sans-serif by default when `Style.FONT == Style.SYSTEM_FONT`, or the user's custom Linux font if picked).
    - `font == "mono"` explicitly uses `LauncherStyle.monoFont` (monospace + symbols), preserving terminal/tabular widgets.
  - Built-in terminal, `foot`, `CodeBlock`, `JobLog`, `LogTail`, `TerminalPreview`, and `EditorScreen` code view always remain monospace.

### 5.3 Expressive Geometry Defaults, Upgrade Behavior & Onboarding *(Builder calls)*
- Update defaults in `Style.kt`:
  - `CORNER_SCALE`: `1.5` (range `0.0..2.0`; `16.dp * 1.5 = 24.dp` widget corners). Add `Expressive("expressive", ..., 1.5f)` to `Corners` enum (defaulting `Corners.of(null)` to `Expressive` while preserving `edge`/`soft`/`round` ids).
  - `TILE_BORDER_WIDTH`: `0.0` (clean borderless M3 cards; focused tile still uses `focusWidth = 2.dp` with `primary` color).
  - `SCREEN_BORDER_WIDTH`: `0.0` (no outer border around full-screen settings/panels).
  - `GAPS_IN`: `10.0`, `GAPS_OUT`: `12.0`, `SCREEN_GAPS_OUT`: `0.0`.
  - `TILE_OPACITY`: `0.88` (existing `GLASS`), `TILE_FROST`: `false` (since Dynamic Color mode displays the real system wallpaper, where Android restricts local bitmap blur; `TILE_FROST` remains available as a toggle when using an Omarchy/local wallpaper).
- **Upgrade behavior for existing installs *(Builder call)*:** Flip defaults in-place without a v1→v2 migration that would freeze existing preview installs onto `0 dp` corners / `2 dp` borders. Updating an already-installed Preview APK on the user's phone will immediately show the new Material 3 Expressive look without wiping Arch data. Explicitly picking an Omarchy theme writes `theme.dynamic-color = false`.
- **First-run `SetupScreen` *(Builder call)*:** On Android 12+, add a **Material You** card at the start of the onboarding theme strip (selected by default). When Material You is selected, tapping Start calls `runtime.finishWelcome()` immediately without blocking on downloading an Omarchy theme/wallpaper from GitHub. Selecting any Omarchy theme swatch during onboarding sets `Style.DYNAMIC_COLOR = false` and downloads that theme as before.
- Fix `StyleStore.importPrefs`: only set `Style.CORNER_SCALE` if legacy SharedPreferences explicitly contains `"corners"`, so fresh installs inherit the new `1.5` default instead of `0.0`.
- Update `StyleTest.kt` assertions to match the new Material 3 defaults while keeping all `style.toml` validation/migration tests intact.

### 5.4 Shared UI Primitives (`Components.kt`, `FileDialogs.kt`, `Icons.kt`)
- **Full-screen panels (`OverlayPanel`, `PanelFrame`):**
  - When `SCREEN_GAPS_OUT == 0.dp` and `SCREEN_BORDER_WIDTH == 0.dp`, render edge-to-edge on `MaterialTheme.colorScheme.background` (with `safeDrawingPadding()` on content) instead of a floating bordered frame.
  - Top bar uses Material 3 `IconButton` with clean vector Back (`←`) and Close (`×`) icons instead of NerdFont `Symbol` glyphs, plus `headlineSmall` / `titleLarge` title.
- **Cards (`Modifier.card`):**
  - Rounded `20.dp` (or `LauncherStyle.shape(16.dp)` with a sensible minimum in M3 panels), filled with `surfaceContainerLow` / `surfaceContainer`, clean M3 ripple on click.
- **Popups & Menus (`ChoicePopup`, `MenuItems`):**
  - `Surface(shape = RoundedCornerShape(20.dp), color = surfaceContainerHigh, shadowElevation = 6.dp)` with no `2 dp` accent border.
  - Selected item uses a `secondaryContainer` pill highlight with a vector checkmark instead of `"● "`.
- **Actions (`BracketAction`):**
  - Replace ASCII bracket style with clean Material 3 `TextButton` / `FilledTonalButton` styling (keeping the helper signature compatible across callers where helpful, or introducing `TonalAction` / `TextAction` variants).
- **Dialogs (`DialogFrame`, `TextDialog`, `ConfirmDialog`):**
  - `surfaceContainerHigh`, `28.dp` (`extraLarge`) corners, Material 3 `OutlinedTextField` / filled rounded field, `TextButton` for cancel and `Button`/`FilledTonalButton` for confirm.

### 5.5 Home Screen & Launch Surfaces
- **`PromptBar.kt`:**
  - Expressive Material 3 pill (`CircleShape`, min height `56.dp`, `surfaceContainerHigh` with `TILE_OPACITY` glass tint, optional frost, no square border; subtle `primary` outline only while focused/listening).
  - Agent selector rendered as a compact `secondaryContainer` / `primaryContainer` pill chip (`agent.bin` + vector chevron).
  - Input field uses `MaterialTheme.typography.bodyLarge`.
  - Send action uses a circular `primary` icon/label pill; Mic/Voice button uses a circular `44.dp` button (`primaryContainer` / `errorContainer` when listening).
  - Voice level indicator rendered as a smooth rounded progress bar or subtle pill highlight clipped cleanly to the pill shape.
- **`WidgetTile.kt`:**
  - `LinuxPlaceholder` and missing-dependency card use M3 typography (`titleMedium`, `bodySmall`) and `FilledTonalButton` (replacing square `TileButton`).
- **`HomeMenu.kt` & `EditBar`:**
  - `Menu` container uses `surfaceContainerHigh` + `28.dp` rounded corners + elevation (no `2 dp` blue outline).
  - "Create with agent" actions (Widget / App / Panel) use M3 `AssistChip` / `FilledTonalButton` pills.
  - `EditBar` uses an M3 floating toolbar pill (`CircleShape`, `surfaceContainerHigh`, `shadowElevation = 6.dp`).
- **`ShortcutTile.kt` & `AppDrawer.kt`:**
  - `TileLabel` uses clean sans-serif `labelSmall` with subtle readability shadow on bare wallpaper.
  - `SettingsButton` uses M3 `FilledTonalIconButton` style (`CircleShape`, `surfaceContainerHigh`, `primary` icon tint).
- **`PagesScreen.kt`:**
  - Rounded M3 cards for page list, reorder/edit/delete controls using M3 `IconButton`/`FilledTonalButton`.

### 5.6 Settings & Secondary Screens
- **`SettingsScreen.kt`:**
  - Grouped M3 cards (`surfaceContainerLow`, `20.dp` corners), clean vector chevrons, M3 `UpdatesBox` and `SetupUpdates` cards with `FilledTonalButton` update actions.
- **`StyleScreen.kt` (Appearance):**
  - **Material You Dynamic Color** card at top with M3 `Switch` (visible on Android 12+; explains that colors follow system wallpaper, while choosing an Omarchy theme below switches to that theme).
  - `ThemeCard` and `Thumbnail`: `16.dp` rounded cards with `primary` ring on selected item; "Add image" tile uses M3 `surfaceContainerHigh` with `+` icon; "Use as Android wallpaper + system colors" becomes a `FilledTonalButton` (no `[ ... ]` text).
  - `Flag`: uses M3 `Switch` for boolean on/off & shown/hidden toggles, and `SingleChoiceSegmentedButtonRow` for mutually exclusive mode choices (Monochrome/Colored, Boxed/Icon-only, Upright/Turned, etc.).
  - `NumberOption` / `CountOption`: `SingleChoiceSegmentedButtonRow` or `FlowRow` of M3 `FilterChip`s.
  - `Stepper`: compact M3 pill (`surfaceContainerHigh`) with `−` / `+` circular tonal buttons and sans-serif value label.
  - `NumberSlider`: Material 3 `Slider`.
  - `DropdownOption`: tonal pill selector (`surfaceContainerHigh`, `14.dp` corners, vector chevron) opening M3 `ChoicePopup`.
  - Section headers use `MaterialTheme.typography.titleSmall` in `primary` color, with clean vertical rhythm.
- **`LinuxScreen.kt` & `Setup.kt`:**
  - `Wordmark`: modern M3 header with rounded color pills and clean `headlineMedium` title.
  - `Choice` (agent picker rows & optional Linux card): M3 `Surface` (`20.dp` rounded, `secondaryContainer` when checked, `surfaceContainerLow` when unchecked) with real M3 `Checkbox`.
  - `StageRow`: M3 `LinearProgressIndicator` for determinate progress, `CircularProgressIndicator` (`18.dp`) for active stage, vector check/error icons for done/failed.
  - `Installed` rows (`RunningRow`, `GpuRow`, `CpuPinningRow`): M3 cards with `titleMedium` / `bodySmall` and `FilledTonalButton` / `OutlinedButton` actions.
  - `LogTail`: M3 rounded container keeping monospace log text.
- **Remaining screens (`AgentsScreen`, `PackagesScreen`, `PermissionsScreen`, `LinkComputer`, `LicensesScreen`, `ThemeCatalogScreen`, `StoreScreen`, `ShareWidgetScreen`, `SharedWidgetScreen`, `VoiceScreen`, `FilesScreen`, `EditorScreen`, `PinShortcutActivity`):**
  - Migrate all `BasicText(Mono)` UI chrome to M3 `Text` with semantic `typography` & `colorScheme` roles, rounded M3 cards, M3 `SearchField`, and M3 buttons/chips.
  - Keep monospace in `EditorScreen` code editor, `JobLog`, and `CodeBlock`.

### 5.7 CI Caching & Persistent Signing (`.github/workflows/android-apk.yml`, `app/build.gradle.kts`)
- **Native dependency caching:** Add `actions/cache@v4` steps in `android-apk.yml` caching:
  - `app/src/main/jniLibs/arm64-v8a` (PRoot + `.source`) keyed on `hashFiles('scripts/fetch-proot.sh', 'patches/proot/**')`
  - `app/src/main/cpp/ghostty-vt` keyed on `hashFiles('scripts/fetch-ghostty-vt.sh')`
  - `app/libs/sherpa-onnx.aar` and `app/libs/sherpa-onnx.aar.source` keyed on `hashFiles('scripts/fetch-sherpa.sh')`
  Each `fetch-*.sh` runs only on cache miss (verified via existing `.source` checks).
- **Unit tests in CI:** Run `./gradlew :app:testFossDebugUnitTest` before assembling the APK so regressions in `StyleTest`, `HardcodedTextTest`, or `CommentPolicyTest` fail fast.
- **Optional persistent signing:** Support decoding an optional `SIGNING_KEYSTORE_BASE64` GitHub Actions secret into a local keystore + `keystore.properties` (used by `debug`/`preview` signingConfig when present, falling back to Android's default debug keystore if secrets are not configured yet). This lets the user add a single keystore once and install all future Preview/FOSS updates without uninstalling Arch.

---

## 6. Left to the Builder

- Exact file-by-file commit/stage breakdown and ordering during implementation planning.
- Specific vector `ImageVector` path definitions for standard M3 icons (Back, Close, Check, Chevron, Add, Mic, Search) — avoiding bloated `material-icons-extended` dependency by adding lightweight vector icons in `ui/Icons.kt` (matching OmaLauncher's existing pattern).
- Exact spacing, padding, elevation values, and motion curves within Material 3 Expressive guidelines.
- How `20-fetch.owl` or other bundled widgets declare `font: "mono"` if tabular alignment requires it.
