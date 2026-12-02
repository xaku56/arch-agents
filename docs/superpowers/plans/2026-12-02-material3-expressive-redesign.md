# Material 3 Expressive Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Redesign the entire OmaLauncher fork (`xaku56/omalauncher-material3`) into a cohesive Material 3 Expressive launcher with Android Material You dynamic colors + system wallpaper by default, clean sans-serif UI typography, genuine Material 3 controls across all screens, and fast cached CI builds.

**Architecture:** Sync Android 12+ `dynamicDarkColorScheme`/`dynamicLightColorScheme` directly into both `MaterialTheme` and OmaLauncher's `Palette` (so Compose UI and all OWL widgets adapt together while Linux guest/terminals stay on the Omarchy theme), split UI sans-serif vs. monospace fonts cleanly, update `Style.kt` defaults to expressive rounded borderless geometry, and migrate shared primitives, Home, Settings, Setup, Store, Voice, and Files screens to `androidx.compose.material3` (`1.5.0`) components.

**Tech Stack:** Kotlin `2.4.21`, Jetpack Compose Multiplatform `1.12.2`, `androidx.compose.material3:material3:1.5.0`, AGP `9.5.3`, Android `compileSdk = 37` / `minSdk = 29`, GitHub Actions (`ubuntu-latest`).

**Spec:** [2026-12-02-material3-expressive-redesign-design.md](file:///C:/Users/zgami/Projects/omalauncher-material3/docs/superpowers/specs/2026-12-02-material3-expressive-redesign-design.md)

## Global Constraints

- `minSdk = 29`, `compileSdk = 37`, `targetSdk = 37`, `compose-material3 = 1.5.0`; do not add `material-icons-extended` (add lightweight `ImageVector` glyphs to `ui/Icons.kt`).
- `HardcodedTextTest`: zero hardcoded English/ASCII UI strings in Kotlin calls (`BasicText`, `BracketAction`, `PrimaryButton`, `OverlayPanel`, `PanelTitle`, `Heading`, `TextDialog`, `ConfirmDialog`, `contentDescription`, `hint`, `placeholder`, `subtitle`, `confirmLabel`); every new user-visible string goes in `app/src/main/res/values/strings_*.xml` AND `app/src/main/res/values-ru/strings_*.xml`.
- `CommentPolicyTest`: do not add disallowed comments in `.kt`/`.kts`/`.sh` files (write self-explanatory code; only external-fact comments starting with `Android`/`Compose`/etc., issue links, or directives are allowed), and do not delete existing baseline-counted comments without updating `app/src/test/resources/comment-baseline.txt`.
- Preserve keyboard/D-pad focus hooks (`holdsKeys`, `passesKeys`, `takesPassedKeys`, `leavesUpDown`, `keyActivated`) across all migrated screens.
- Preserve both `foss` (`dev.omalauncher`) and `preview` (`dev.omalauncher.preview`, zero SMS/call-log/notification-listener permissions) build variants.
- Local host is Windows without JDK/Android SDK; full Gradle unit test & APK verification runs in GitHub Actions (`ubuntu-latest`) via `.github/workflows/android-apk.yml`.

## Review Focus

- **Toggling Material You off then back on:** `Palette` must remember the loaded Omarchy `ThemePalette` so disabling Dynamic Color restores the Omarchy theme immediately without needing a restart or re-read from disk (pinned in Task 2 unit test `dynamicColorRestoresOmarchyPalette`).
- **Fresh install `StyleStore.importPrefs` corner override:** When legacy SharedPreferences has no `"corners"` key, `Style.CORNER_SCALE` must stay at `1.5` instead of silently resetting to `0.0` (pinned in Task 2 unit test `freshInstallKeepsExpressiveDefaults`).
- **Android 10–11 (`API 29–30`) fallback:** When `Build.VERSION.SDK_INT < Build.VERSION_CODES.S` even with `Style.DYNAMIC_COLOR == true`, `LauncherStyle.usesSystemWallpaper` must be `false` so Home still renders the Omarchy theme palette and wallpaper instead of a blank or broken dynamic scheme (pinned in Task 2 unit test `usesSystemWallpaperRequiresApi31`).
- **OWL widget compatibility with sans-serif split:** OWL `Text` with `font: null` must resolve to `LauncherStyle.uiFont` while `font: "mono"` resolves to `LauncherStyle.monoFont`, and `20-fetch.owl` / terminal / `CodeBlock` stay legible and aligned (pinned in Task 2 unit test `widgetFontSplitsUiAndMono`).
- **Picking an Omarchy theme while Material You is on:** Tapping an Omarchy theme in `StyleScreen` or `HomeMenu` must explicitly persist `Style.DYNAMIC_COLOR = false` so the selected theme and wallpaper take effect immediately (pinned in Task 5 review & code).

---

## File Structure Overview

- **CI & Signing (Task 1):** `.github/workflows/android-apk.yml`, `app/build.gradle.kts`
- **Core Theme, Fonts & Style Defaults (Task 2):** `theme/Style.kt`, `theme/StyleStore.kt`, `ui/Theme.kt`, `linux/LauncherFont.kt`, `widgets/render/Render.kt`, `ui/home/Launcher.kt`, `res/values/strings_style.xml`, `res/values-ru/strings_style.xml`, `test/.../theme/StyleTest.kt`, `test/.../ui/ThemeMaterialTest.kt`
- **Shared M3 Primitives & Icons (Task 3):** `ui/Icons.kt`, `ui/Components.kt`, `ui/FileDialogs.kt`, `PinShortcutActivity.kt`
- **Home Screen Surfaces (Task 4):** `ui/home/PromptBar.kt`, `ui/home/WidgetTile.kt`, `ui/home/HomeMenu.kt`, `ui/home/ShortcutTile.kt`, `ui/home/AppDrawer.kt`, `ui/home/PagesScreen.kt`, `ui/home/AnnouncementDialog.kt`, `ui/home/PinShortcutDialog.kt`, `ui/home/ShortcutMenu.kt`
- **Appearance, Onboarding & Linux (Task 5):** `ui/settings/StyleScreen.kt`, `ui/settings/Setup.kt`, `ui/settings/LinuxScreen.kt`, `res/values/strings_style.xml`, `res/values-ru/strings_style.xml`, `res/values/strings_linux.xml`, `res/values-ru/strings_linux.xml`
- **Remaining Screens (Task 6):** `ui/settings/SettingsScreen.kt`, `AgentsScreen.kt`, `PackagesScreen.kt`, `PermissionsScreen.kt`, `PhoneFoldersRow.kt`, `LinkComputer.kt`, `LicensesScreen.kt`, `ThemeCatalogScreen.kt`, `ui/store/StoreScreen.kt`, `ShareWidgetScreen.kt`, `SharedWidgetScreen.kt`, `ui/voice/VoiceScreen.kt`, `ui/files/FilesScreen.kt`, `FilesChrome.kt`, `EditorScreen.kt`

---

### Task 1: CI Native Caching, Unit Tests & Optional Persistent Signing

**Files:**
- Modify: `.github/workflows/android-apk.yml`
- Modify: `app/build.gradle.kts:67-91`

**Interfaces:**
- Produces: GitHub Actions workflow `Build Android APK` with native artifact caching (`libproot`, `ghostty-vt`, `sherpa-onnx`), unit test gate (`:app:testFossDebugUnitTest`), and optional `SIGNING_KEYSTORE_BASE64` / `SIGNING_KEYSTORE_PASSWORD` / `SIGNING_KEY_ALIAS` / `SIGNING_KEY_PASSWORD` signing support for `debug` and `preview` build types.

- [ ] **Step 1: Add optional persistent signing support in `app/build.gradle.kts`**

In `app/build.gradle.kts`, when `uploadKey != null` (populated from `keystore.properties`), apply `signingConfig = signingConfigs.getByName("release")` to `debug` and `preview` build types as well (falling back to Android's default debug signing when `keystore.properties` is absent). Keep `release` unchanged.

- [ ] **Step 2: Add native caching, unit test step, and optional keystore decode in `.github/workflows/android-apk.yml`**

Update `.github/workflows/android-apk.yml`:
1. Add three `actions/cache@v4` steps before `Build native dependencies`:
   - `proot`: path `app/src/main/jniLibs/arm64-v8a`, key `proot-arm64-${{ hashFiles('scripts/fetch-proot.sh', 'patches/proot/**') }}`
   - `ghostty-vt`: path `app/src/main/cpp/ghostty-vt`, key `ghostty-vt-arm64-${{ hashFiles('scripts/fetch-ghostty-vt.sh') }}`
   - `sherpa`: paths `app/libs/sherpa-onnx.aar` and `app/libs/sherpa-onnx.aar.source`, key `sherpa-onnx-${{ hashFiles('scripts/fetch-sherpa.sh') }}`
2. Guard each `scripts/fetch-*.sh` call inside `Build native dependencies` on cache miss (`if [ "$PROOT_CACHE_HIT" != "true" ]; then scripts/fetch-proot.sh; fi`, etc.), keeping `test -s app/src/main/cpp/ghostty-vt/arm64-v8a/libghostty-vt.a`.
3. Add optional `Configure persistent signing` step: if `${{ secrets.SIGNING_KEYSTORE_BASE64 }}` is non-empty, decode to `ci-upload.keystore` and write `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`).
4. Add `Run unit tests` step (`./gradlew :app:testFossDebugUnitTest`) before `Build Android APK` (note: do not depend on `HostNative` tests failing if native libs aren't on host; check which tests run in upstream `.github/workflows/ci.yml` first and mirror its exact test task).

- [ ] **Step 3: Inspect upstream `.github/workflows/ci.yml` to align exact Gradle test command**

Verify the test task name and any required env flags from `.github/workflows/ci.yml`, then finalize `.github/workflows/android-apk.yml`.

- [ ] **Step 4: Commit**

```bash
git add .github/workflows/android-apk.yml app/build.gradle.kts
git commit -m "Cache native dependencies and run unit tests in APK workflow."
```

---

### Task 2: Material You Color System, Typography Split & Expressive Style Defaults

**Files:**
- Modify: `app/src/main/kotlin/dev/omalauncher/theme/Style.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/theme/StyleStore.kt:104-125`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/Theme.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/linux/LauncherFont.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/widgets/render/Render.kt:1148-1158`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/Launcher.kt:93-148`
- Modify: `app/src/main/res/values/strings_style.xml`
- Modify: `app/src/main/res/values-ru/strings_style.xml`
- Modify: `app/src/test/kotlin/dev/omalauncher/theme/StyleTest.kt`
- Create: `app/src/test/kotlin/dev/omalauncher/ui/ThemeMaterialTest.kt`

**Interfaces:**
- Produces:
  - `Style.DYNAMIC_COLOR: Setting.Flag` (`key = "theme.dynamic-color"`, `default = true`)
  - Updated defaults in `Style`: `CORNER_SCALE = 1.5`, `TILE_BORDER_WIDTH = 0.0`, `SCREEN_BORDER_WIDTH = 0.0`, `GAPS_IN = 10.0`, `GAPS_OUT = 12.0`, `SCREEN_GAPS_OUT = 0.0`, `TILE_FROST = false`
  - `Corners.Expressive("expressive", R.string.style_corners_expressive, 1.5f)` and `Corners.of(null) == Corners.Expressive`
  - `LauncherStyle.dynamicColor: Boolean`
  - `LauncherStyle.usesSystemWallpaper: Boolean` (`Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dynamicColor`)
  - `LauncherStyle.uiFont: FontFamily` (defaults to `FontFamily.Default` when `Style.FONT == Style.SYSTEM_FONT`, else custom Linux font)
  - `LauncherStyle.monoFont: FontFamily` (system monospace + symbol fallbacks, or custom Linux font)
  - `Palette.applyColorScheme(scheme: ColorScheme, isLight: Boolean)` and `Palette.clearDynamic()` (restores last Omarchy `ThemePalette` set via `Palette.apply(...)`)
  - `LauncherMaterialTheme(content)` syncing Material You dynamic colors into `Palette` on API 31+ when `dynamicColor == true`, else mapping Omarchy `ThemePalette` into a complete M3 tonal `ColorScheme` (`surfaceContainerLowest..Highest`, `primaryContainer`, `secondaryContainer`, `tertiary`, `outline`, `outlineVariant`, `errorContainer`).

- [ ] **Step 1: Add string resources for `style_corners_expressive`, `style_dynamic_color`, `style_dynamic_color_hint`**

Add English strings to `app/src/main/res/values/strings_style.xml` and Russian translations to `app/src/main/res/values-ru/strings_style.xml`.

- [ ] **Step 2: Update `Style.kt` defaults and `StyleStore.kt` fresh-install corner handling**

1. Add `Style.DYNAMIC_COLOR = Setting.Flag("theme.dynamic-color", true, ...)` and include it in `StyleFile.ALL`.
2. Update defaults in `Style.kt`: `CORNER_SCALE = 1.5`, `TILE_BORDER_WIDTH = 0.0`, `SCREEN_BORDER_WIDTH = 0.0`, `GAPS_IN = 10.0`, `GAPS_OUT = 12.0`, `SCREEN_GAPS_OUT = 0.0`.
3. In `StyleStore.importPrefs`, only call `s = s.with(Style.CORNER_SCALE, ...)` when `themes.getString("corners", null) != null`.

- [ ] **Step 3: Upgrade `Theme.kt`, `LauncherFont.kt`, `Render.kt`, and `Launcher.kt`**

1. In `Theme.kt`:
   - Add `ThemePalette.fromColorScheme(scheme: ColorScheme, isLight: Boolean): ThemePalette` mapping M3 roles (`background`, `surface` -> `surfaceContainerHigh`, `foreground` -> `onSurface`, `muted` -> `onSurfaceVariant`, `accent` -> `primary`, `border` -> `outlineVariant`, `red` -> `error`, `green` -> `tertiary`) plus readable Material-harmonized ANSI named entries (`blue`, `cyan`, `magenta`, `yellow`, `orange`, `color0..15`).
   - Add `Palette.applyColorScheme(scheme, isLight)` and `Palette.clearDynamic()` keeping an internal `omarchyPalette` field updated by `Palette.apply(theme)`.
   - Add `omarchyColorScheme(palette: ThemePalette): ColorScheme` populating full M3 tonal container roles (`surfaceContainerLowest`..`surfaceContainerHighest`, `primaryContainer`/`onPrimaryContainer`, `secondary`/`secondaryContainer`/`onSecondaryContainer`, `tertiary`/`tertiaryContainer`, `outline`/`outlineVariant`, `errorContainer`/`onErrorContainer`).
   - Add `expressiveTypography(font: FontFamily?): Typography` configuring M3 Expressive hierarchy (sans-serif `FontFamily.Default` when `font == null`).
   - Update `LauncherMaterialTheme`: resolve dynamic scheme on `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LauncherStyle.dynamicColor` using `dynamicDarkColorScheme`/`dynamicLightColorScheme` with `isSystemInDarkTheme()`, sync into `Palette` inside `SideEffect`/`LaunchedEffect` (or synchronously before composition via `remember` so first frame has zero flash), and call `Palette.clearDynamic()` when dynamic color is off.
   - Add `LauncherStyle.dynamicColor`, `LauncherStyle.usesSystemWallpaper` (delegating to pure testable helper `usesSystemWallpaper(sdkInt, dynamicColor)`), `LauncherStyle.uiFont`, `LauncherStyle.monoFont`.
   - Add `Corners.Expressive` and make `Corners.of(null)` return `Expressive`.
2. In `LauncherFont.kt`: keep `system` monospace font in `LauncherStyle.monoFont` while setting `LauncherStyle.uiFont = built ?: FontFamily.Default` and `LauncherStyle.font = LauncherStyle.monoFont` (so explicit `Mono` consumers like terminal/code stay monospace).
3. In `Render.kt`: update `fontFamily(v, inst)` so `null -> LauncherStyle.uiFont`, `"mono" -> LauncherStyle.monoFont`, `"sans" -> FontFamily.SansSerif`, `"serif" -> FontFamily.Serif`, `"icon" -> NerdSymbols`.
4. In `Launcher.kt`:
   - When `LauncherStyle.usesSystemWallpaper` is `true`, `showOwnBackground` is `!ready`, skip drawing `runtime.themes.wallpaper`, and pass `Backdrop({ null }, { state.wallpaperOffset })` so the real Android/One UI system wallpaper shines through the transparent window (`1A`).

- [ ] **Step 4: Update `StyleTest.kt` and create `ThemeMaterialTest.kt`**

Update `StyleTest.kt` default assertions for `CORNER_SCALE = 1.5`, `GAPS_IN = 10.0`, `GAPS_OUT = 12.0`, `TILE_BORDER_WIDTH = 0.0`, `SCREEN_BORDER_WIDTH = 0.0`, `SCREEN_GAPS_OUT = 0.0`, `DYNAMIC_COLOR = true`.
Create `app/src/test/kotlin/dev/omalauncher/ui/ThemeMaterialTest.kt` covering:
- `dynamicColorRestoresOmarchyPalette`: applying Omarchy palette, then `Palette.applyColorScheme(...)`, then `Palette.clearDynamic()` restores exact Omarchy colors.
- `usesSystemWallpaperRequiresApi31`: `usesSystemWallpaper(30, true) == false`, `usesSystemWallpaper(31, true) == true`, `usesSystemWallpaper(31, false) == false`.
- `freshInstallKeepsExpressiveDefaults`: `Style()[Style.CORNER_SCALE] == 1.5`, `Corners.of(null) == Corners.Expressive`, `Style()[Style.DYNAMIC_COLOR] == true`.
- `widgetFontSplitsUiAndMono`: resolving OWL font `null` returns `LauncherStyle.uiFont` (`FontFamily.Default`) while `"mono"` returns `LauncherStyle.monoFont`.
- `omarchyColorSchemeMeetsContrast`: `omarchyColorScheme` produces valid distinct container tones for both dark (Tokyo Night) and light (White) palettes.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/kotlin/dev/omalauncher/theme/Style.kt app/src/main/kotlin/dev/omalauncher/theme/StyleStore.kt app/src/main/kotlin/dev/omalauncher/ui/Theme.kt app/src/main/kotlin/dev/omalauncher/linux/LauncherFont.kt app/src/main/kotlin/dev/omalauncher/widgets/render/Render.kt app/src/main/kotlin/dev/omalauncher/ui/home/Launcher.kt app/src/main/res/values/strings_style.xml app/src/main/res/values-ru/strings_style.xml app/src/test/kotlin/dev/omalauncher/theme/StyleTest.kt app/src/test/kotlin/dev/omalauncher/ui/ThemeMaterialTest.kt
git commit -m "Add Material You dynamic colors, sans-serif UI typography, and expressive defaults."
```

---

### Task 3: Material 3 Shared Primitives, Vector Icons & Dialogs

**Files:**
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/Icons.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/Components.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/FileDialogs.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/PinShortcutActivity.kt`

**Interfaces:**
- Consumes: `LauncherMaterialTheme`, `MaterialTheme.colorScheme` / `typography` / `shapes`, `LauncherStyle` from Task 2.
- Produces:
  - Vector icons in `Icons`: `Back`, `Check`, `ChevronDown`, `ChevronRight`, `ChevronUp`, `Minus`, `Send`, `Settings` (or existing `Gear`).
  - `OverlayPanel` & `PanelFrame`: edge-to-edge M3 `Surface(color = MaterialTheme.colorScheme.background)` when `SCREEN_GAPS_OUT == 0.dp && SCREEN_BORDER_WIDTH == 0.dp`, with M3 `IconButton` Back/Close vector icons.
  - `ChoicePopup` & `MenuItems`: elevated M3 `Surface(shape = RoundedCornerShape(20.dp), color = surfaceContainerHigh, shadowElevation = 6.dp)` with M3 `Text`, `secondaryContainer` selected highlight, and `Icons.Check`.
  - `Modifier.card(padding, onClick)`: M3 tonal container (`surfaceContainerLow`, `20.dp` rounded shape when `cornerScale > 0`).
  - `BracketAction(label, color, modifier, onClick)` & `TonalAction(label, modifier, containerColor, contentColor, onClick)`: clean M3 `TextButton`/`FilledTonalButton`-styled pill actions (zero ASCII brackets).
  - `DialogFrame`, `TextDialog`, `ConfirmDialog`: M3 `28.dp` `surfaceContainerHigh` dialogs with M3 rounded filled text field, `TextButton` cancel, and `Button`/`FilledTonalButton` confirm.

- [ ] **Step 1: Add lightweight Material vector icons to `ui/Icons.kt`**

Add `Back` (arrow back), `Check`, `ChevronDown`, `ChevronRight`, `ChevronUp`, `Minus`, `Send` using the existing `icon(name, path)` helper.

- [ ] **Step 2: Upgrade `ui/Components.kt` shared primitives**

1. Update `OverlayPanel` & `PanelFrame`:
   - When `PanelGap == 0.dp && LauncherStyle.panelBorderWidth == 0.dp`, render full-bleed `background(MaterialTheme.colorScheme.background)` with `safeDrawingPadding()` inside so content sits cleanly edge-to-edge; otherwise preserve configurable `PanelGap` / `panelBorderWidth` with `28.dp` shape.
   - Replace `Symbol(Glyph.Close, ...)` and `Symbol(Glyph.ChevronRight, ...).rotate(180f)` with `IconButton` + `Icon(Icons.Close / Icons.Back, ...)` tinted with `MaterialTheme.colorScheme.onSurfaceVariant` / `onSurface`.
2. Update `Modifier.card` to use `@Composable` or `MaterialTheme`-friendly helper (note: `Modifier.card` is currently a non-`@Composable` extension used in many files — keep signature compatible by reading `Palette.surface` or making it `@Composable fun Modifier.card(...)` since every caller is `@Composable`! Verify all callers are `@Composable` first, then use `MaterialTheme.colorScheme.surfaceContainerLow` and `RoundedCornerShape(20.dp)` when `LauncherStyle.cornerScale > 0f`).
3. Update `ChoicePopup` and `MenuItems` to use `Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 6.dp)`, M3 `Text` (`bodyLarge` / `bodySmall`), `secondaryContainer` pill on selected option, and `Icons.Check`.
4. Update `BracketAction` to clean pill M3 button padding/shape (`CircleShape`, `labelLarge`), add `TonalAction` (`FilledTonalButton` with compact content padding), and keep `CodeBlock` / `JobLog` monospace inside a `RoundedCornerShape(16.dp)` `surfaceContainerHighest` block.

- [ ] **Step 3: Upgrade `ui/FileDialogs.kt` and `PinShortcutActivity.kt`**

1. In `FileDialogs.kt`: upgrade `TextDialog` input to M3 rounded filled surface (`surfaceContainerHighest`, `bodyLarge` sans-serif, `primary` cursor) and replace confirm `BracketAction` with M3 `FilledTonalButton` (`ConfirmDialog` destructive confirm uses `errorContainer`/`onErrorContainer`).
2. In `PinShortcutActivity.kt`: replace remaining `BasicText(Mono)` with M3 `Text` and `FilledTonalButton`/`TextButton`.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/kotlin/dev/omalauncher/ui/Icons.kt app/src/main/kotlin/dev/omalauncher/ui/Components.kt app/src/main/kotlin/dev/omalauncher/ui/FileDialogs.kt app/src/main/kotlin/dev/omalauncher/PinShortcutActivity.kt
git commit -m "Migrate shared panels, popups, dialogs, and icons to Material 3."
```

---

### Task 4: Home Screen Redesign (`PromptBar`, `WidgetTile`, `HomeMenu`, `ShortcutTile`, `AppDrawer`, `PagesScreen`)

**Files:**
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/PromptBar.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/WidgetTile.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/HomeMenu.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/ShortcutTile.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/AppDrawer.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/PagesScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/AnnouncementDialog.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/PinShortcutDialog.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/home/ShortcutMenu.kt`

**Interfaces:**
- Consumes: `Icons`, `ChoicePopup`, `MenuItems`, `TonalAction`, `OverlayPanel`, `DialogFrame` from Task 3; `MaterialTheme` & `LauncherStyle` from Task 2.
- Produces: Expressive pill `PromptBar` (`PromptBarHeight = 56.dp`), M3 `WidgetTile` placeholders, M3 `HomeMenu`/`EditBar`/`ShortcutMenu`, sans-serif `ShortcutTile`, M3 `SettingsButton` & `PagesScreen`.

- [ ] **Step 1: Redesign `PromptBar.kt` as a Material 3 Expressive docked pill**

1. Set `PromptBarHeight = 56.dp`, container shape `CircleShape`, fill `MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = LauncherStyle.style[Style.TILE_OPACITY].toFloat())`, subtle `1.5.dp` `primary` border only when `focused || listening`.
2. Style `AgentName` as a compact `CircleShape` tonal chip (`secondaryContainer` when an agent is selected, `surfaceContainerHighest` when unset) with M3 `labelLarge` text and `Icons.ChevronDown` / `Icons.ChevronUp`.
3. Style `BasicTextField` and hint with `MaterialTheme.typography.bodyLarge` (`onSurface` / `onSurfaceVariant`).
4. Style send button as a `CircleShape` `primaryContainer` pill and `MicButton` as a `44.dp` `CircleShape` button (`primaryContainer` / `errorContainer` while listening), clipping the voice level bar cleanly to the pill.
5. Style `AgentsMenu` footer and speech error pill with M3 `Text` & `errorContainer`.

- [ ] **Step 2: Redesign `WidgetTile.kt`, `HomeMenu.kt`, `ShortcutTile.kt`, `AppDrawer.kt`**

1. `WidgetTile.kt`: migrate `LinuxPlaceholder`, missing-dependency state, and error card to M3 `Text` (`titleMedium`, `bodySmall`, `labelMedium`) and replace `TileButton` with `FilledTonalButton` (`CircleShape`).
2. `HomeMenu.kt`: replace `Menu` `frame(2.dp, Palette.accent, ...)` with M3 `Surface(shape = RoundedCornerShape(28.dp), color = surfaceContainerHigh, shadowElevation = 8.dp)`, render create buttons (`widget`/`app`/`panel`) as M3 `FilledTonalButton` / `AssistChip` pills, and style `EditBar` as a `CircleShape` floating M3 toolbar (`surfaceContainerHigh`, `shadowElevation = 6.dp`).
3. `ShortcutTile.kt`: use `MaterialTheme.typography.labelSmall` (sans-serif) for `TileLabel` and M3 `surfaceContainerHigh` for `IconBadge`.
4. `AppDrawer.kt`: update `SettingsButton` to `CircleShape` `surfaceContainerHigh` (`44.dp`) with `primary` gear icon and `error` update dot.

- [ ] **Step 3: Migrate `PagesScreen.kt`, `AnnouncementDialog.kt`, `PinShortcutDialog.kt`, `ShortcutMenu.kt`**

Replace `BasicText(Mono)` and boxed borders with M3 `Text`, `Modifier.card()`, `FilledTonalButton`, and `TextButton`, preserving all focus/key navigation modifiers.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/kotlin/dev/omalauncher/ui/home/
git commit -m "Redesign home PromptBar, widget tiles, menus, and dialogs in Material 3."
```

---

### Task 5: Appearance (`StyleScreen`), Onboarding (`Setup`) & Linux (`LinuxScreen`) Redesign

**Files:**
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/StyleScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/Setup.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/LinuxScreen.kt`
- Modify: `app/src/main/res/values/strings_style.xml`
- Modify: `app/src/main/res/values-ru/strings_style.xml`
- Modify: `app/src/main/res/values/strings_linux.xml`
- Modify: `app/src/main/res/values-ru/strings_linux.xml`

**Interfaces:**
- Consumes: `Style.DYNAMIC_COLOR`, `LauncherStyle.usesSystemWallpaper`, `Corners.Expressive` from Task 2; M3 `OverlayPanel`, `ChoicePopup`, `TonalAction`, `Icons` from Task 3.
- Produces: Native Material 3 `StyleScreen`, `SetupScreen`, `ThemeStrip` (with Material You dynamic option on API 31+), `AgentPicker`, `LinuxProgress`, and `LinuxScreen`.

- [ ] **Step 1: Add onboarding & style string resources (`en` and `ru`)**

Add strings for the Material You theme swatch title (`style_dynamic_color_name` = "Material You") and dynamic wallpaper hint in `strings_style.xml` and `strings_linux.xml` (both `values/` and `values-ru/`).

- [ ] **Step 2: Redesign `StyleScreen.kt` with real Material 3 components**

1. Add a top **Material You** card (on `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`) with `titleMedium`, `bodySmall`, and M3 `Switch` bound to `Style.DYNAMIC_COLOR`.
2. In `ThemeSection`: selecting any Omarchy `ThemeCard` runs `style.update { it.with(Style.DYNAMIC_COLOR, false) }` AND `store.apply(theme)` so the chosen palette immediately takes over; round `ThemeCard` to `16.dp` with a `2.5.dp` `primary` ring when selected (and `!LauncherStyle.usesSystemWallpaper`).
3. In `BackgroundSection`: only show when `!LauncherStyle.usesSystemWallpaper`; round `Thumbnail` and "Add image" tile to `16.dp`; replace `[ установить как обои android + системные цвета ]` with a `FilledTonalButton`.
4. Replace hand-rolled controls across `StyleScreen.kt`:
   - `Heading` -> M3 `titleSmall` in `MaterialTheme.colorScheme.primary`.
   - `Flag`: use M3 `Switch` row when options are on/off or shown/hidden (`R.string.style_on`/`style_off`, `R.string.style_shown`/`style_hidden`), and `SingleChoiceSegmentedButtonRow` with `SegmentedButton` for mode pairs (Monochrome/Colored, Boxed/Icon-only, One/Auto, Upright/Turned, Own/Pages).
   - `NumberOption` & `CountOption`: M3 `SingleChoiceSegmentedButtonRow` (for <= 4 items like Corners/Text size) or `FlowRow` of `FilterChip`s (for Columns 4..9).
   - `Stepper`: M3 pill (`surfaceContainerHigh`, `CircleShape`) with `FilledTonalIconButton` `Icons.Minus` / `Icons.Plus` and `bodyMedium` value.
   - `NumberSlider`: M3 `Slider` with `labelMedium` percentage readout.
   - `DropdownOption`: `Surface(shape = RoundedCornerShape(14.dp), color = surfaceContainerHigh)` button with `bodyMedium` + `Icons.ChevronDown` opening M3 `ChoicePopup`.
   - Keep `TerminalPreview` monospace inside a `16.dp` rounded `surfaceContainerHighest` card.

- [ ] **Step 3: Redesign `Setup.kt` and `LinuxScreen.kt`**

1. `Setup.kt`:
   - `Wordmark`: rounded pill color bars (`CircleShape`) + M3 `headlineMedium` bold title.
   - `ThemeStrip`: when `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` and `dynamicOption = true` (used in `SetupScreen` & `HomeMenu`), show a **Material You** swatch first reflecting `MaterialTheme.colorScheme` colors. When Material You is selected on `SetupScreen`, tapping `StartButton` finishes welcome immediately (`runtime.finishWelcome()`) without downloading an Omarchy theme; picking an Omarchy swatch sets `Style.DYNAMIC_COLOR = false` and fetches that theme.
   - `Choice` (used by `AgentPicker` & Linux toggle): `Surface(shape = RoundedCornerShape(20.dp), color = if (on) secondaryContainer else surfaceContainerLow)` with M3 `titleMedium`, `bodySmall`, and real M3 `Checkbox`.
   - `StageRow`: replace ASCII braille `Spinner()` with `CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)`, replace linear box with M3 `LinearProgressIndicator`, use `Icons.Check` / `Icons.Close`.
   - `PrimaryButton`: M3 `Button` with `CircleShape` (`heightIn(min = 52.dp)`) and `labelLarge`.
   - `LogTail`: `16.dp` rounded `surfaceContainerHighest` container keeping monospace log text.
2. `LinuxScreen.kt`: migrate `InstallOffer`, `Installed`, `RunningRow`, `GpuRow`, `CpuPinningRow` text and action buttons to M3 `Text` (`titleMedium`, `bodySmall`), `Modifier.card()`, and `FilledTonalButton`/`TextButton`.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/kotlin/dev/omalauncher/ui/settings/StyleScreen.kt app/src/main/kotlin/dev/omalauncher/ui/settings/Setup.kt app/src/main/kotlin/dev/omalauncher/ui/settings/LinuxScreen.kt app/src/main/res/values/strings_style.xml app/src/main/res/values-ru/strings_style.xml app/src/main/res/values/strings_linux.xml app/src/main/res/values-ru/strings_linux.xml
git commit -m "Redesign StyleScreen, onboarding Setup, and LinuxScreen with Material 3 controls."
```

---

### Task 6: Migrate Remaining Settings, Store, Voice & Files Screens

**Files:**
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/SettingsScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/AgentsScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/PackagesScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/PermissionsScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/PhoneFoldersRow.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/LinkComputer.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/LicensesScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/settings/ThemeCatalogScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/store/StoreScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/store/ShareWidgetScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/store/SharedWidgetScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/voice/VoiceScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/files/FilesScreen.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/files/FilesChrome.kt`
- Modify: `app/src/main/kotlin/dev/omalauncher/ui/files/EditorScreen.kt`

**Interfaces:**
- Consumes: `OverlayPanel`, `Modifier.card`, `TonalAction`, `BracketAction`, `ChoicePopup`, `Icons` from Task 3; `MaterialTheme` from Task 2.
- Produces: Consistent Material 3 Expressive look across every secondary screen in the app.

- [ ] **Step 1: Polish `SettingsScreen.kt`, `AgentsScreen.kt`, `PackagesScreen.kt`, `PermissionsScreen.kt`, `PhoneFoldersRow.kt`, `LinkComputer.kt`, `LicensesScreen.kt`, `ThemeCatalogScreen.kt`**

1. In `SettingsScreen.kt`: show "Material You" as Style row subtitle when `LauncherStyle.usesSystemWallpaper`, replace `Symbol(Glyph.Chevron*)` with `Icon(Icons.ChevronRight/Up/Down)`, migrate `UpdatesBox` and `SetupUpdates` from `BasicText(Mono)` to M3 `Text` + `TonalAction`.
2. In `AgentsScreen.kt` & `PackagesScreen.kt`: replace `BasicText(Mono)` with M3 `Text` (`titleMedium`, `bodySmall`, `labelMedium`), use `TonalAction` for Install/Open and `TextButton` (`error`) for Remove, keep `JobLog` monospace.
3. In `PermissionsScreen.kt`, `PhoneFoldersRow.kt`, `LinkComputer.kt`, `LicensesScreen.kt`, `ThemeCatalogScreen.kt`: replace `BasicText(Mono)` and boxed frames with M3 `Text`, `Modifier.card()`, M3 `Switch`/`FilledTonalButton`/`TextButton`, and `16.dp` rounded theme preview cards.

- [ ] **Step 2: Migrate `ui/store/*`, `ui/voice/VoiceScreen.kt`, and `ui/files/*`**

1. `StoreScreen.kt`, `ShareWidgetScreen.kt`, `SharedWidgetScreen.kt`: M3 `Text`, `FilterChip` category/sort pills, `20.dp` rounded cards, `FilledTonalButton` install/share actions.
2. `VoiceScreen.kt`: M3 `Text`, `CircleShape` `FilledTonalIconButton` / `FloatingActionButton`-styled mic controls, rounded transcript bubbles (`surfaceContainerLow` / `primaryContainer`).
3. `FilesScreen.kt`, `FilesChrome.kt`, `EditorScreen.kt`: M3 chrome, breadcrumbs, list rows, and toolbar icons while keeping `EditorScreen`'s code text area monospace.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/kotlin/dev/omalauncher/ui/settings/ app/src/main/kotlin/dev/omalauncher/ui/store/ app/src/main/kotlin/dev/omalauncher/ui/voice/ app/src/main/kotlin/dev/omalauncher/ui/files/
git commit -m "Migrate remaining settings, store, voice, and file screens to Material 3."
```

---

### Task 7: Push, CI Unit Tests & Preview APK Verification

**Files:**
- Modify (if `CommentPolicyTest` reports shrunk baseline): `app/src/test/resources/comment-baseline.txt`

**Interfaces:**
- Consumes: All commits from Tasks 1–6 on branch `material3`.
- Produces: Green GitHub Actions `Build Android APK` (`variant=preview`) run (passing `:app:testFossDebugUnitTest`, manifest check, native libs check) and downloaded `OmaLauncher-Material3-Expressive-Preview-arm64.apk` ready for the user's Samsung Galaxy A55.

- [ ] **Step 1: Push branch `material3` and trigger GitHub Actions `Build Android APK` (`variant=preview`)**

```bash
git -C C:\Users\zgami\Projects\omalauncher-material3 push origin material3
gh workflow run android-apk.yml --repo xaku56/omalauncher-material3 --ref material3 -f variant=preview
```

- [ ] **Step 2: Watch the workflow run to completion and fix any compiler/test failures**

Inspect logs with `gh run view <run-id> --repo xaku56/omalauncher-material3 --log-failed` if any step fails (including `StyleTest`, `HardcodedTextTest`, `CommentPolicyTest`, or Compose compilation). Fix, commit, push, and re-run until green.

- [ ] **Step 3: Download the verified Preview APK artifact**

Download `omalauncher-foss-preview` artifact to `C:\Users\zgami\Projects\omalauncher-material3\outputs\OmaLauncher-Material3-Expressive-Preview-arm64.apk` and share the clickable file link + GitHub Actions run URL with the user for testing on Samsung.
