# Previous APK Analysis

## Artifact

- File: `.harness/attachments/1129-054800-569b2a38-open-jarvis(2).apk`
- Size: `63,209,163` bytes
- SHA-256: `8c7ceb6e800cf35d5da669948a773d63ffe29a30d78766d142a78a8a64c45a5a`
- GitHub identity: exact digest of `farsanahmed/open-jarvis-build` release `v1.0.71`, built from commit `8833f69b34c1bda9d1d6f9dfcf4095108f236fd2`

## Direct tools used

- `file`
- `sha256sum`
- `aapt2 dump badging`
- `aapt2 dump xmltree`
- Android SDK `apkanalyzer manifest print`
- Android SDK `apkanalyzer dex packages`
- Android SDK `apkanalyzer dex code`
- Python `zipfile` extraction and inventory
- DEX string and defined-class inventory

`apktool` and `jadx` launchers were present but broken: apktool could not locate `apktool.jar`; jadx could not load `jadx.cli.JadxCLI`. Direct manifest, resource, archive, and DEX evidence was therefore collected with the working SDK tools.

## Direct manifest evidence

### Identity and compatibility

- Package: `com.openjarvis`
- Version: `1.0.0` (`versionCode 1`)
- Compile SDK: 34 / Android 14
- Minimum SDK: 26 / Android 8.0
- Target SDK: 34
- Application label: `Open Jarvis`
- Launcher: `com.openjarvis.ui.MainActivity`
- Build type: debuggable

### Permissions

Directly declared:

- `android.permission.INTERNET`
- `android.permission.ACCESS_NETWORK_STATE`
- `android.permission.RECORD_AUDIO`
- `android.permission.WAKE_LOCK`
- `android.permission.SYSTEM_ALERT_WINDOW`
- `android.permission.FOREGROUND_SERVICE`
- `android.permission.FOREGROUND_SERVICE_SPECIAL_USE`
- `android.permission.POST_NOTIFICATIONS`
- `android.permission.RECEIVE_BOOT_COMPLETED`
- generated `com.openjarvis.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`

### App-owned components

- Activity `com.openjarvis.ui.MainActivity`
- Activity `com.openjarvis.ui.SettingsActivity`
- Activity `com.openjarvis.ui.CrashReportActivity`
- Activity `com.openjarvis.ui.onboarding.OnboardingActivity`
- Service `com.openjarvis.accessibility.JarvisAccessibilityService`
- Service `com.openjarvis.ui.OverlayService` (`specialUse`, subtype `ai_assistant_overlay`)
- Service `com.openjarvis.local.DownloadService` (`dataSync`)
- Service `com.openjarvis.intelligence.JarvisNotificationListener`
- Receiver `com.openjarvis.intelligence.AppIntelligenceReceiver`

Dependency-owned components include Compose PreviewActivity, ML Kit initializer, WorkManager, Firebase transport, and AndroidX startup components.

### Accessibility configuration

Direct `res/xml/accessibility_service_config.xml` values:

- accessibility event types: `0xffffffff`
- feedback type: `0x10`
- notification timeout: `100`
- accessibility flags: `0x48`
- can retrieve window content: true
- can perform gestures: true

## Direct archive evidence

- ZIP entries: 1,047
- DEX files: 18
- Native libraries: 8
- Assets: 28
- ABIs: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`
- App skill assets: exactly 7
  - `call-contact.json`
  - `google-something.json`
  - `open-youtube-search.json`
  - `send-sms.json`
  - `send-whatsapp-message.json`
  - `set-alarm.json`
  - `take-screenshot.json`

### Native libraries

Only dependency libraries are present:

- `libandroidx.graphics.path.so`
- `libmlkit_google_ocr_pipeline.so`

Each exists for all four ABIs. No llama.cpp, GGUF runtime, or application-owned inference library is present.

## Direct DEX evidence

`apkanalyzer dex packages --defined-only` found 35,058 defined classes overall and 657 app-owned classes. App-owned class distribution:

| Package | Defined classes |
|---|---:|
| `accessibility` | 8 |
| `agent` | 55 |
| `automation` | 31 |
| `bridge` | 12 |
| `crash` | 2 |
| `graphify` | 133 |
| `intelligence` | 62 |
| `llm` | 52 |
| `local` | 21 |
| `mcp` | 16 |
| `skills` | 7 |
| `ui` | 189 |
| `vision` | 13 |
| `voice` | 24 |
| `watch` | 22 |

Directly present:

- `com.openjarvis.agent.AgentCore`
- `com.openjarvis.agent.PromptEngine`
- `com.openjarvis.agent.SelfHealingExecutor`
- `com.openjarvis.agent.RiskyActionConfirmation`
- `com.openjarvis.skills.SkillEngine`
- `com.openjarvis.mcp.MCPClient`
- `com.openjarvis.watch.ScreenWatcher`
- `com.openjarvis.automation.AutomationWorker`
- `com.openjarvis.graphify.GraphifyRepository`
- `com.openjarvis.graphify.AnalysisEngine`
- `com.openjarvis.intelligence.JarvisNotificationListener`
- `com.openjarvis.local.ModelManager`
- `com.openjarvis.llm.UniversalAdapter`
- `com.openjarvis.ui.dashboard.DashboardScreenKt`
- `com.openjarvis.ui.overlay.FloatingOverlayWidgetKt`
- `com.openjarvis.ui.tutorial.TutorialMode`

Directly absent:

- `com.openjarvis.ui.NavScreensKt`
- `com.openjarvis.builder.AppBuilderMode`

## UI evidence

The supplied screenshot directly matches the APK’s simplified launcher:

- title `Open Jarvis`
- single `Command` field
- `Run` and `Stop`
- `Status: Idle`
- `Open Accessibility Settings`
- `Overlay Permission`
- `Settings`
- `Last crash`

DEX labels also include `Automation`, `Memory`, and `Notifications`, proving some management interfaces existed in the APK but were not reachable from the visible launcher navigation shown in the screenshot.

Direct DEX inspection of `MainActivityKt` shows a small Compose surface rather than a complete application shell. Advanced dashboard and overlay composables exist, but the launcher did not expose a coherent route graph.

## Feature conclusions

### Present in the APK

- Accessibility service registration and core accessibility package
- Core agent, prompt, fallback, self-healing, and confirmation classes
- Graphify Room/model classes and analysis engine
- App intelligence and notification listener
- Cloud/local HTTP provider adapters and model manager
- STT/TTS and ML Kit OCR
- Skills, MCP, Watch, Automation, and Termux bridge classes
- Seven built-in skill assets
- Dashboard and floating-overlay Compose classes

### Incomplete, disconnected, or absent

- Complete navigation shell (`NavScreensKt` absent)
- App Builder implementation and UI (`AppBuilderMode` absent)
- Embedded local GGUF inference (no native runtime)
- User approval path for risky actions
- Agent integration for self-healing and multi-phase models
- Screen Watch management surface
- Full conversation, notification, clipboard, and memory management surfaces
- Real App Builder Gradle/Termux build path

### Inference, not direct proof

The following are not claimed as working from static decoding:

- taps, typing, scrolling, or app launching on a device
- OCR capture through MediaProjection
- microphone recognition or TTS
- overlay behavior over another app
- MCP network connection or tool invocation
- WorkManager task execution
- Termux socket round trips
- provider API calls
- any automated task execution

Those require Android or integration tests.

## Comparison with upstream README

The APK is not upstream README revision `0487399`. It is a fork debug build from `8833f69`. It contains substantially more source than the visible launcher exposes, but it still does not satisfy the README’s complete-feature claim. The prior interface was a packaged, partly connected command runner rather than a complete autonomous assistant.

## Rebuild consequences

1. Preserve the recovered modules in the APK and fork.
2. Add a complete navigation shell and real interfaces.
3. Integrate rather than duplicate existing classes.
4. Implement the absent App Builder and native local inference.
5. Treat class presence as implementation evidence only, never behavioral verification.
