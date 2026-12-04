# Releasing Arch Agents

Arch Agents releases are built and signed via GitHub Actions and distributed as signed `arm64-v8a` APKs (`dev.archagents`) through GitHub Releases.

## Signing

CI uses repository secrets (`SIGNING_KEYSTORE_BASE64`, `SIGNING_KEYSTORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`) so every release APK is signed with the same persistent release key and installs cleanly in place over previous versions.

For local release builds, place a gitignored `keystore.properties` in the repository root:

```properties
storeFile=../arch-agents-release.jks
storePassword=...
keyAlias=archagents
keyPassword=...
```

## Cutting a release

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Move items from `## [Unreleased]` into a dated `## [<versionName>]` section in `CHANGELOG.md`.
3. Trigger `.github/workflows/android-apk.yml` (`variant=release`) to verify unit tests, R8 build, manifest ID (`dev.archagents`), and native libraries, or push a version tag:

```sh
git tag v<versionName>
git push origin v<versionName>
```

Pushing a `v*` tag triggers `.github/workflows/release.yml`, which builds `arch-agents-<versionName>.apk`, computes `SHA256SUMS`, attaches the R8 `mapping-<versionName>.txt`, and creates a GitHub Release with generated notes.

## Local native dependencies

If building locally instead of in CI:

```sh
./scripts/fetch-proot.sh                      # jniLibs are gitignored; required for release builds
./scripts/fetch-ghostty-vt.sh                 # omaterminal engine
JAVA_HOME=<JDK 17> ./scripts/fetch-sherpa.sh  # sherpa-onnx AAR for Voice
./gradlew :app:testFossDebugUnitTest :app:assembleFossRelease
```
