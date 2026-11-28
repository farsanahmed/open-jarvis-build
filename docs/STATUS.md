# Status

## Delivery state

Release `v1.0.97` (pre-release `UNVERIFIED (not tested on a device)`), asset
`open-jarvis.apk`, 63 373 003 bytes, sha256
`67f17020832cf3dc4e21388ba5fbf1c1d03fd174f9253f3f942121dcdacbf7f3`.

`/storage/emulated/0/Download/Open-Jarvis-UI.apk` is **INCOMPLETE**: 25 133 500 of
63 373 003 bytes. The phone's uplink collapsed mid-transfer (curl 28/56/6, DNS
failures), so the sha256 does not match and the file is not installable. Resume with
`curl -C -` against the same URL; older `Open-Jarvis*.apk` files were deleted.

## Label key

**REAL** the call chain from a UI control to the effect exists in code and compiles.
**PARTIAL** some of the chain exists, a documented behaviour is missing.
**STUB** a control or class exists with no effect behind it.
**MISSING** not in the build.

Nothing here is device-verified. Robolectric runs the real framework and app classes
on the JVM, which catches startup crashes and missing resources, but it is **not a real
device**. Only the person who installs the APK can confirm behaviour.

## Screens reachable from home

Home → Dashboard, Skills, MCP servers, Automation, Memory, Diagnostics, Prompt library,
Tutorial, Settings, Setup (Onboarding), Last crash, plus the mic button and
Start/Stop for the floating overlay (Start is on the Dashboard).

## Feature labels and call chains

| Feature | Label | Call chain |
|---|---|---|
| Command box → agent | REAL | `OutlinedTextField` → `AgentCore.executeTask` → `PromptSanitizer` → skill match → `TaskRouter.analyze` → `UniversalAdapter.complete` → `ActionExecutor` |
| Run gating | REAL | `UniversalAdapter.hasApiKey()` + `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` → `runBlockedReason()` → `Button(enabled = …)` |
| Stop | REAL | `Button(enabled = running)` → `AgentCore.stopTask()` → `currentJob.cancel()` |
| Voice mic button | REAL | `IconButton` → `VoiceManager.startListening/stopListening` → `AndroidSTTEngine` → `VoiceManager.state` |
| Setup / Onboarding | REAL | `Button` → `OnboardingActivity`; first launch auto-opens it when `onboarding_complete` is false |
| Settings + Test connection | REAL | `SettingsScreen` → `UniversalAdapter.saveSettings` → `testConnection()` → `Result.fold` → label shows ms or the exact error |
| Skills | REAL | `SkillsScreen` → `SkillEngine.ensureLoaded()` → `assets/skills/*.json` → `getAllSkills()`; agent runs a matched skill |
| MCP servers | PARTIAL | `McpScreen` → `MCPManager.addServer/getServers/getAllTools/testConnection/callTool`; tools only, no resources/prompts |
| Automation | REAL | `AutomationScreen` → `AutomationManager.createAutomation/runNow/toggleAutomation/deleteAutomation` → `AutomationWorker` → `AgentCore` |
| Memory | REAL | `MemoryScreen` → `GraphifyRepository.getMemoryCounts/getRecentTasks/clearMemory` → Room DAOs |
| Diagnostics | REAL | `DiagnosticsScreen` → `UniversalAdapter.getProviderName/getModelName/testConnection`, permission probes, `CrashReporter.lastTrace` |
| Prompt library | REAL | `PromptLibraryScreen` → `PromptLibrary.getAllPrompts()` → `AgentCore.executeTask` |
| Tutorial | PARTIAL | `TutorialScreen` → `TutorialMode.startGuidedMode/endSession`; highlight view exists, no step UI |
| Dashboard / floating overlay | PARTIAL | `DashboardScreen` → `OverlayService.start()`; overlay widget restored, not exercised |
| Accessibility actions | PARTIAL | `JarvisAccessibilityService` + `ActionExecutor`; needs a device |
| Graphify edges | STUB | `EdgeDao` exists, nothing writes edges |
| Streaming replies | MISSING | no SSE path in any provider |
| App Builder Mode | MISSING | upstream `builder/AppBuilderMode.kt` is not wired to any screen |
| Local model inference | PARTIAL | `ModelManager` + `DownloadService`; needs an external llama.cpp/Ollama server |
| Termux bridge | PARTIAL | `SocketServer` + `scripts/jarvis.sh`; no shared-token auth yet |

## Environment facts

- The hosted runner exposes `/dev/kvm` (`crw-rw---- 1 root kvm 10, 232`) and
  `egrep -c '(vmx|svm)' /proc/cpuinfo` = `4`. After `pre-emulator-launch-script` it is
  `crw-rw-rw-` and the log shows `Starting emulator.`, but adb never registers the
  device. Emulator jobs stay in the workflow, do not gate the release, and are NOT
  VERIFIED.
- Local builds on the phone are impossible: Gradle's `libnative-platform.so` and
  `libjansi.so` do not load under bionic. All compilation happens in GitHub Actions,
  which does not satisfy the local-build requirement.

## Signing

One RSA-4096 JKS keystore, generated once, kept outside the repo at
`/storage/emulated/0/.open-jarvis-signing/open-jarvis-release.jks`; base64 and
passwords exist only as the `KEYSTORE_BASE64`, `KS_STORE_PW`, `KS_KEY_PW`,
`KEY_ALIAS` secrets. Debug and release both use it, so builds install over each other.
The first install of a key-signed build requires uninstalling an older debug-signed one.
