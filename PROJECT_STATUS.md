# Open Jarvis Project Status

Updated: 2026-11-29

## Current branch and protection

- Branch: `recovery/pre-rebuild-20261129`
- Recovery snapshot: `c162651609292bf96b44633a0969e35cfe906fea`
- Source repository remains `farsanahmed/open-jarvis-build`.
- No fresh project or second repository created.
- Existing staged rollback, `getStateFlow()` fix, overlay ViewTree compatibility fix, local build script, gate compatibility, and status notes are preserved.

## Phase 0 — protection and forensics

### Completed

- Inspected staged and unstaged changes.
- Created and checked out recovery branch.
- Committed valuable pre-rebuild state.
- Directly decoded the supplied APK with aapt2, apkanalyzer, zipfile, and DEX class inspection.
- Confirmed APK SHA-256: `8c7ceb6e800cf35d5da669948a773d63ffe29a30d78766d142a78a8a64c45a5a`.
- Identified APK as fork release `v1.0.71`, commit `8833f69`.
- Confirmed the supplied screenshot matches the APK's simple command-runner launcher.
- Confirmed direct APK absence of `NavScreensKt` and `AppBuilderMode`.
- Created authoritative `PROJECT_ANALYSIS.md`, `APK_ANALYSIS.md`, `FEATURE_INVENTORY.md`, `REBUILD_PLAN.md`, and `BUILD_ENVIRONMENT.md`.

### Tool limitations

- Installed `jadx` launcher fails because `jadx.cli.JadxCLI` is missing.
- Installed `apktool` launcher fails because `apktool.jar` is missing.
- SDK `apkanalyzer`, aapt2, DEX inspection, and Python ZIP extraction supplied the required direct evidence.

## Build state

- Fresh local build: `bash scripts/build-local.sh :app:assembleDebug` completed successfully in 3m40s on the Android phone; 39 tasks, 1 executed, 38 up-to-date.
- APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Fresh local test attempt: 24 tests ran; 22 Robolectric tests failed before test bodies because Android reported Termux's inaccessible home as `user.home`, so Robolectric could not create `.robolectric-download-lock`. Plain JUnit `UnitSanityTest` passed 2/2. The local script now pins `user.home`; Robolectric android-all jars are being staged for a rerun. Full local Robolectric suite is not yet green.
- Local build remains preferred.
- GitHub Actions remains available for unavoidable native/emulator/release blockers.

## Localhost preview

- URL: `http://127.0.0.1:8088/preview/index.html`
- Server: `python3 -m http.server 8088 --bind 127.0.0.1`, process 17, kept running.
- Generator: `scripts/generate-preview.py` reads `VoidColor.kt`, the `Screen` enum, and current navigation labels from Kotlin source, then writes `preview/index.html`.
- Latest verified by HTTP request: status 200, 20 routes, current source fingerprint `14694e573fc5`, labels `App Builder` and `Screen Watch` present.
- Native-only behavior is labeled in the preview and still requires Android verification.

## Feature state

See `FEATURE_INVENTORY.md` for every README feature.

- No feature is currently marked **IMPLEMENTED AND VERIFIED** under the final acceptance criteria.
- Source-level implementations exist across all recovered packages.
- Critical incomplete/broken paths: complete navigation, risky-action approval UI, self-healing integration, multi-phase execution, screenshot consent, embedded local GGUF inference, and App Builder build execution.

## Next phase

Phase 1: stable local foundation is compiling and packaging. Next is the complete VOID navigation shell with live agent state, then core accessibility verification.

## Phase 1 progress — navigation shell

- Added 20 routes to `Screen`: existing 11 plus `Activity`, `Tools`, `AppBuilder`, `Clipboard`, `ScreenWatch`, `AppIntelligence`, `Vision`, `Voice`, `Notifications`.
- Wired those routes in [MainActivity.kt](app/src/main/java/com/openjarvis/ui/MainActivity.kt) to real recovered modules through [FeatureScreens.kt](app/src/main/java/com/openjarvis/ui/FeatureScreens.kt).
- Latest full local APK: `:app:assembleDebug` BUILD SUCCESSFUL in 6m15s; `app/build/outputs/apk/debug/app-debug.apk`; copied to `/storage/emulated/0/Download/Open-Jarvis-Full-Release.apk`; both SHA-256 `c2fc947a9c2a9fb90a70a8dd9f2681dfbf98c360e5ff2537d3e819d191d5008e`. Gate PASS 31/31. Debug-signed (stable keystore passwords exist only as GitHub secrets and are not readable here, so local re-sign was not possible).
- Preview regenerated and verified over HTTP: 200, 20 routes, fingerprint `ad071cf77116`.

## Phase 3 start — risky-action approval (safety first)

- [RiskyActionConfirmation.kt](app/src/main/java/com/openjarvis/agent/RiskyActionConfirmation.kt) now has a pure `classify()` covering messaging/clipboard/MCP/notification-reply/consequential-text and financial/social app opens.
- [MainActivity.kt](app/src/main/java/com/openjarvis/ui/MainActivity.kt) installs the confirmation handler and shows an Approve/Cancel AlertDialog; the agent suspends until the user decides.
- Tests: `RiskyActionTest` 10/10 PASS and `UnitSanityTest` 2/2 PASS locally (plain JUnit). First run caught a real gap ("buy the ticket" was not classified); fixed and rerun green. Robolectric classes still fail locally with UnsatisfiedLinkError (android-all jar not downloadable on this device); CI fallback.
- NOT VERIFIED on device: dialog display and agent suspension behavior.
