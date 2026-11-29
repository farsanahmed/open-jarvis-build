# Open Jarvis Build Environment

## Device

- Android 9, API 28, arm64-v8a
- AndroidHarness app UID workspace
- Shared storage access granted
- Shizuku unavailable
- Direct root unavailable
- Device RAM/storage exact values not yet captured; collect them before local-model sizing

## Project configuration

- Package: `com.openjarvis`
- Compile SDK: 34
- Target SDK: 34
- Minimum SDK: 26
- Java source/target: 17
- Kotlin: 1.9.20
- Android Gradle Plugin: 8.2.0
- Compose BOM: 2024.09.00
- Room: 2.6.1
- WorkManager: 2.9.0
- ML Kit text recognition: 16.0.0
- AndroidX Security Crypto: 1.1.0-alpha06
- OkHttp: 4.12.0 including SSE artifact

## Available Linux tools

- OpenJDK 21: primary installed JDK
- OpenJDK 17 path used by local script when present
- Gradle 8.5 installed; wrapper distribution mirror has experienced download failures
- Android SDK platform 34 installed under the harness SDK
- Build-tools 34 and 35 installed
- `aapt2`, `apksigner`, `adb`, `d8`, `dexdump`
- SDK `apkanalyzer`
- Python 3, Node, Git, GitHub CLI
- APK reverse-engineering launchers: `jadx` and `apktool` are installed but broken in this environment (`jadx.cli.JadxCLI` and `apktool.jar` missing)

## Route A — local Android build

Status: **VIABLE AND PREFERRED**.

Earlier documentation claiming Gradle was impossible is stale. Recent local builds reached packaging and completed successfully with the recovered working tree. `scripts/build-local.sh` captures the working local route:

- Java 17 when installed
- writable Gradle temp directory under `HARNESS_SCRATCH`
- `--no-daemon`, one worker, in-process Kotlin compilation
- ARM64 `aapt2` override
- `assembleDebug` default

Latest saved local result: `:app:assembleDebug` succeeded after 36m06s; 39 tasks, 23 executed. This was run from another chat against the same recovered source state, so rerun after each relevant modification.

Local build command:

```bash
bash scripts/build-local.sh :app:assembleDebug
```

Do not repeat a failed command unchanged. Read the first actual compiler/resource error, fix its cause, and rerun a narrower task when possible.

## Route B — GitHub Actions

Status: **AVAILABLE FALLBACK**.

Existing repository, no new repository:

`https://github.com/farsanahmed/open-jarvis-build`

Use CI when:

- local native NDK/llama.cpp compilation becomes the only blocker;
- emulator/API matrix is required;
- local resources prevent a reliable release build;
- native ARM64 artifact generation needs a Linux runner.

CI must not replace feature work. Each change retains compile, manifest-vs-dex gate, and tests. Release publication must depend on successful required jobs.

## Local preview

Purpose: continuous visual inspection of the actual Android design during development.

Plan:

- Keep one localhost server running on a stable port.
- Generate the preview from the actual Compose theme tokens, screen models, and navigation structure.
- Refresh generated preview assets after each user-facing modification.
- Verify the URL loads and the latest build marker is visible before reporting it.
- Use browser preview only for layout/design/navigation inspection.
- Verify AccessibilityService, overlay, MediaProjection, microphone, notifications, system permissions, app control, and native GGUF on Android.

## Android compatibility constraints

- API 26 minimum retained.
- Android 11+ package visibility requires scoped `<queries>` for launcher apps and target packages.
- Android 13+ notification permission remains runtime-gated.
- MediaProjection requires explicit user consent and lifecycle-safe foreground capture.
- Android 14 foreground-service permissions/types must match actual work.
- Accessibility and overlay behavior require real API 26, 28, and newer-device tests.
- Battery optimization, notification access, microphone, storage, and overlay states need visible setup checks.
- Native GGUF must support arm64-v8a and fit verified RAM/storage limits.

## Signing

- Stable RSA-4096 keystore exists outside the repository.
- CI secrets hold its base64 and credentials.
- Debug and release use the stable key when available.
- Never commit keystore material or print passwords.
- Final release verification uses `apksigner verify --print-certs`.
