# Working on Arch Agents

This file is for coding agents (and contributors) modifying this repository. Read [README.md](README.md) for what the app is, then [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for how it is structured and where to make common changes.

Arch Agents (`dev.archagents`) is an Android app that runs Arch Linux ARM under PRoot alongside a built-in Wayland compositor, `omaterminal` (`libghostty-vt`), `foot`, CLI AI coding agents, Voice (Parakeet/Sherpa-ONNX), and Jetpack Glance home-screen widgets. It is based on [Omalauncher](https://github.com/SimonSchubert/omalauncher) (MIT).

## Build and test

```sh
./scripts/fetch-proot.sh      # once per checkout, and again when patches/proot changes; needs bsdtar and python3
./scripts/fetch-ghostty-vt.sh # built-in terminal engine; without it its native tests skip
./scripts/fetch-sherpa.sh     # voice's sherpa-onnx AAR (needs JDK 17)
./gradlew :app:testFossDebugUnitTest
./gradlew :app:assembleFossDebug :app:lintFossDebug
./gradlew :app:assembleFossRelease
./scripts/sanitize-c.sh       # runs C unit tests under ASan/UBSan; needs gcc
```

GitHub Actions (`.github/workflows/android-apk.yml`) builds native dependencies, runs `:app:testFossDebugUnitTest`, assembles the signed `foss` release APK, and verifies the manifest (`dev.archagents`) and native libraries.

- `app/src/main/jniLibs/` (proot) and `local.properties` are gitignored. A fresh checkout or `git worktree` needs `fetch-proot.sh` or copied binaries to execute Linux commands.
- JVM unit tests live in `app/src/test/kotlin/dev/archagents/`. Add unit tests for pure logic and new behavior.
- Debug builds can launch guest commands from adb:
  `adb shell am start -n dev.archagents/.MainActivity --es exec '<cmd>'`

## Rules the code doesn't show

- **Existing installs must keep working.** Changes to saved data, rootfs steps, or managed guest files must go through the update mechanisms in `docs/ARCHITECTURE.md` (`Bootstrap` rootfs step IDs, `Versioned` migrations, `ManagedFiles` policies). Never break an existing reader without a migration.
- **Keep Wayland + `foot` + Mesa intact.** Arch Agents is a standalone app (not a home-screen launcher), but it intentionally retains the full Wayland compositor, `foot`, and Mesa/Zink GPU stack so Linux GUI apps work cleanly.
- **Persistent release signing.** Release APKs are signed with the repo's persistent release keystore (`SIGNING_KEYSTORE_*` secrets in CI) so updates install cleanly in place over existing `dev.archagents` installations.
- **UI text goes in `res/values/strings_<area>.xml`** (and `res/values-ru/strings_<area>.xml` plus other locales as appropriate). `HardcodedTextTest` fails on hardcoded UI strings.
- **Don't enable `generateLocaleConfig`.** `AppLanguage` manages in-app language switching without restarting system settings tasks.
- **Keep `androidx.work` and `androidx.glance` modern.** `targetSdk` is 37; `work-runtime` must stay >= 2.11.x so `WorkManagerInitializer` stays Android 14+ compliant.
- **Respect third-party licenses.** Keep `LICENSE` (preserving original Simon Schubert MIT copyright) and `THIRD_PARTY.md` accurate.

## Comments

Don't write comments that explain what code does, and never write one excusing a workaround or shortcut. Fix the cause instead: clearer names, tighter types, `@MainThread`/`@WorkerThread`, or tests.

A comment stays only for:
- a fact about something outside this code (Android, OEM quirks, proot, Linux, Wayland, Mesa, a library), starting with what it is about (`"Android 12+ refuses..."`);
- an issue or PR link (`#123` or a URL);
- a license header or tool directive (`SPDX-License-Identifier`, `shellcheck disable=...`).

`CommentPolicyTest` enforces `app/src/test/resources/comment-baseline.txt` so disallowed comments can only shrink. Never raise the baseline for new comments; if you delete comments or files listed in the baseline, lower or remove their entries with:
`UPDATE_COMMENT_BASELINE=1 ./gradlew :app:testFossDebugUnitTest --tests '*CommentPolicyTest*' --rerun`.

## Commits

Keep commits small, focused, and ordered. One clear subject line explaining what changed and why. Stage files explicitly by path (never commit `outputs/*.apk`). Update `CHANGELOG.md` when cutting a release.

## Docs

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): app structure, Wayland compositor, GPU acceleration, Glance widgets, and update mechanisms
- [docs/RELEASING.md](docs/RELEASING.md): signing and GitHub Releases workflow
- [docs/superpowers/](docs/superpowers/): design specs and implementation plans
