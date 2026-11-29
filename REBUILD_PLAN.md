# Open Jarvis Rebuild Plan

## Strategy

Repair the existing fork in place. Preserve recovered modules. Connect them to real interfaces and behavior. Do not reduce functionality for build speed.

## Required phase gates

Every phase ends with:

1. local build attempt;
2. relevant tests;
3. `PROJECT_STATUS.md` update;
4. `FEATURE_INVENTORY.md` update;
5. verified localhost preview for user-facing changes;
6. actual-work report, including remaining gaps.

## Phase 0 — Protect and establish evidence

- [x] Inspect staged and unstaged changes.
- [x] Identify staged VOID rollback.
- [x] Identify unstaged `getStateFlow()` fix and overlay ViewTree compatibility fix.
- [x] Create `recovery/pre-rebuild-20261129`.
- [x] Preserve source/docs/scripts in commit `c162651`.
- [x] Decode previous APK with aapt2, apkanalyzer, zipfile, and DEX inventory.
- [x] Create `PROJECT_ANALYSIS.md`, `APK_ANALYSIS.md`, `FEATURE_INVENTORY.md`, `BUILD_ENVIRONMENT.md`, `REBUILD_PLAN.md`.

## Phase 1 — Stable local foundation

- Preserve recovered module source.
- Complete the rollback of the broken VOID redesign without discarding working design elements.
- Fix Compose service owner setup using compatible lifecycle APIs.
- Keep `AgentCore.getStateFlow()` bridge.
- Verify Java/Gradle/SDK/aapt2 configuration.
- Run local `:app:assembleDebug`.
- Run JVM/Robolectric tests.
- Run manifest-vs-dex gate.
- Add Android package-visibility queries and Android 14 foreground-service permissions/types.

Gate: fresh local debug APK plus passing relevant tests.

## Phase 2 — Complete navigation and VOID shell

- Build one shared Compose navigation shell.
- Add routes for Home, Dashboard, Conversation, Skills, MCP, Watch, Automation, Memory, Prompt Library, Tutorial, App Builder, Notifications, Settings, Onboarding, Diagnostics.
- Connect route state, back navigation, and visible current state.
- Add explicit states: Idle, Listening, Thinking, Planning, Executing, Verifying, Completed, Failed.
- Connect text/voice commands, history, suggestions, overlay control, and status feedback.
- Provide a synchronized localhost preview generated from the actual Compose design tokens/components.
- Provide the preview URL and wait for visual review before another substantial UI screen.

Gate: every route opens, navigation tests pass, localhost preview is current.

## Phase 3 — Core agent and accessibility

- Verify launch/tap/type/scroll/navigation actions.
- Add explicit action verification against expected UI state.
- Add graceful inaccessible-element handling.
- Ensure one task at a time and reliable cancellation.
- Connect risky-action approval in app and overlay.
- Integrate self-healing with bounded attempts and verification.
- Integrate multi-phase execution, conditions, retry/fallback, and success criteria.
- Implement conversation context and transcript.

Gate: controlled accessibility fixture passes all Android control acceptance tests.

## Phase 4 — Providers, vision, and voice

- Add streaming to the provider interface and provider-specific parsers.
- Persist provider success/failure/latency; learn fallback order.
- Verify provider selection, model selection, credentials, errors, and connection tests.
- Implement MediaProjection consent/capture lifecycle.
- Connect ML Kit OCR to screenshot plus accessibility-tree fallback.
- Implement real VAD behavior and offline-capability reporting.
- Connect TTS to task completion/failure.

Gate: mocked provider/vision/voice tests and live configured-provider/device tests.

## Phase 5 — Graphify and app intelligence

- Persist app/task/contact/pattern/provider outcomes and meaningful edges.
- Generalize contact extraction.
- Learn successful repeated sequences.
- Generate context-aware suggestions from live graph data.
- Trigger app analysis on onboarding/boot/package changes.
- Implement trust updates and best-app routing.
- Complete AI-app response extraction and multi-app working-memory handoff.

Gate: repeated-task graph test and controlled multi-app workflow.

## Phase 6 — Extensions

- Complete skill CRUD, variable substitution, execution, verification.
- Complete MCP CRUD, auth, SSE, tools/resources/prompts, invocation UI.
- Complete Watch rule editor, lifecycle, privacy, start/pause/stop.
- Complete Automation CRUD, schedule edit, enable/disable/run-now.
- Fix Termux bridge peer authentication and JSON encoding.
- Add notification and clipboard management interfaces.

Gate: each extension has a connected UI path and integration test.

## Phase 7 — App Builder and local inference

- Add Builder interface and generated-project registry.
- Validate generated source; fail clearly instead of producing stub success.
- Transfer project to Termux, run real Gradle build, report/install APK.
- Add arm64 llama.cpp JNI or maintained equivalent for GGUF inference.
- Add checksum, disk/RAM validation, cancellation, unload, and runtime selection.
- Make local command execution independent of cloud keys.

Gate: generated app builds/installs; local model answers in airplane mode.

## Phase 8 — Regression, compatibility, and release

- API 26, 28, 34, and newer-device tests.
- Full unit/instrumentation suite.
- Local release build first; CI fallback only for unavoidable blocker.
- Manifest, dex, assets, native ABI, signature, install, launch, crash scan.
- Cold-start, idle-memory, voice-memory, local-model-memory, and APK-size measurements.
- Publish `Open-Jarvis-Full-Release.apk` to Downloads and GitHub release artifact.

Gate: every acceptance scenario has evidence; every README feature remains listed until verified.

## Localhost preview contract

- Preview server remains running on a reused port.
- Every user-facing modification refreshes the preview.
- Preview reflects actual Compose theme tokens, screen structure, and current navigation.
- Browser preview never substitutes for native Android verification.
- Native-only features are labeled as such.
- Each preview URL is verified before it is reported.
