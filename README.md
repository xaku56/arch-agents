# Arch Agents

A standalone Material 3 Expressive Android app that runs **Arch Linux ARM** without root (`proot`), paired with preconfigured **CLI AI coding agents**, a built-in terminal (`omaterminal` / `ghostty-vt`), voice prompt control, an optional **Wayland** graphical window stack (`foot` & Linux GUI apps), and **Jetpack Glance** home-screen widgets for Samsung One UI and any Android launcher.

> **Attribution:** Arch Agents is based on [Omalauncher](https://github.com/SimonSchubert/omalauncher) by Simon Schubert. It keeps the unprivileged Arch Linux ARM `proot` runtime, Wayland compositor, built-in Ghostty-based terminal, and CLI coding agent integrations while refocusing the app into a standalone companion rather than a home-screen launcher.

## Features

- **Arch Linux ARM without root**: Full `pacman` + AUR support inside `proot`, running alongside your existing Android launcher (Samsung One UI, Pixel Launcher, etc.).
- **CLI AI Coding Agents**: One-tap install, default agent picker, and direct launch for Claude Code, Codex, Antigravity (Gemini), OpenCode, Copilot, Cursor, Grok, Kimi, Qwen Code, MiniMax Code, Kiro, Ori, Muse Code, Devin, Hermes, Pi, and more.
- **Built-in Terminal & Optional Wayland GUI**: Fast native terminal (`omaterminal` powered by `libghostty-vt`) with a two-row Compose extra-keys bar (`Esc`, `Tab`, `Ctrl`/`Alt` latches, arrows, clipboard, image attach), plus full `wayland/` + `foot` + opt-in Mesa/GPU acceleration and a dedicated **Apps** tab to launch installed Linux GUI programs in their own Android tasks.
- **Voice Input & Hands-Free Agent Control**: Speak directly to supported coding agents with on-device speech recognition (`Parakeet` / Android STT) and spoken replies.
- **Jetpack Glance Home-Screen Widgets**:
  - **Status & Agents Panel** (responsive from compact `2×1` up to `4×2+`): displays live Arch Linux & background agent status (`Working`, `Thinking`, `Needs approval`, open terminal sessions) with one-tap agent, terminal, and voice shortcuts.
  - **Single Agent Shortcut (`1×1`)**: configurable per installed agent (and pinnable from the Agents tab), focusing existing open windows and auto-starting Arch Linux if stopped.
- **Offline Material 3 Expressive Themes**: Android Material You dynamic colors, 23 built-in palettes, and custom user palette colors applied to both the app and terminal.

Requires an `arm64-v8a` Android device running Android 10 (API 29) or newer.

## The `archagents` Guest CLI

Scripts and AI coding agents inside Arch Linux can reach allowed phone capabilities via `archagents` (compatibility shims `omalauncher` and `phone` remain available):

```sh
archagents notify "Build done" "All tests passed"
archagents share report.pdf
archagents folders
archagents ls Documents
archagents get Documents/notes.md .
archagents put report.pdf Documents
archagents pick
archagents battery
archagents airpods
archagents location
archagents calendar 7
archagents version
```

Only permissions explicitly granted by the user in **Settings → Permissions & phone folders** are accessible; the CLI never prompts for new Android permissions on its own.

## Building

Builds and tests run automatically via [`.github/workflows/android-apk.yml`](.github/workflows/android-apk.yml) (`assembleFossRelease` signed with persistent keystore secrets `SIGNING_KEYSTORE_BASE64`, `SIGNING_KEYSTORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`).

To build locally on Linux/macOS with Android SDK & NDK installed:

```sh
./scripts/fetch-proot.sh
./scripts/fetch-ghostty-vt.sh
./scripts/fetch-sherpa.sh
./gradlew :app:testFossDebugUnitTest :app:assembleFossRelease
```
