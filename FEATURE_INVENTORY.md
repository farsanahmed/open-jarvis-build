# Open Jarvis Feature Inventory

## Authority and evidence rules

The original README at `tokenarc/open-jarvis@04873998933830ce582018fe4664ebce5ec64d2f` is the feature specification. Every documented capability remains listed until implemented and verified.

Statuses:

- **IMPLEMENTED AND VERIFIED** — behavior passed the stated test.
- **IMPLEMENTED BUT UNVERIFIED** — implementation exists but the required test has not passed.
- **PARTIALLY IMPLEMENTED** — some required behavior exists; documented behavior is missing.
- **MISSING** — implementation or required surface is absent.
- **BROKEN** — implementation exists but the required behavior or integration fails.

A class, interface, asset, or dex entry is implementation evidence only. It is not behavioral proof.

## Source state

Recovery branch: `recovery/pre-rebuild-20261129`  
Recovery snapshot: `c162651609292bf96b44633a0969e35cfe906fea`  
Previous APK: `v1.0.71` / `8833f69` / SHA-256 `8c7ceb6e800cf35d5da669948a773d63ffe29a30d78766d142a78a8a64c45a5a`

## M1 — Accessibility and app launching

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M1.1 | Accessibility service | Real Android `AccessibilityService`, no root | `accessibility/JarvisAccessibilityService.kt`; manifest service; XML config | Service and full accessibility config decoded directly | PARTIALLY IMPLEMENTED | Exercise every action on a real Android device; verify service lifecycle and permission denial | Instrumented test against controlled app with buttons, fields, scrollable content | NOT RUN |
| M1.2 | Open installed applications | Launch by package or label | `openAppByPackage`, `openAppByLabel`; agent label resolution | Accessibility package present in dex | IMPLEMENTED BUT UNVERIFIED | Add post-launch verification and package-visibility handling | Launch Settings/Chrome and another installed app on API 28 and API 34 | NOT RUN |
| M1.3 | Detect screen elements | Read accessibility node tree, text, descriptions, hints | `ScreenReader.kt` | `ScreenReader` present in dex | IMPLEMENTED BUT UNVERIFIED | Handle stale nodes and custom-rendered surfaces safely | Instrumented UI tree assertions across standard and custom-rendered apps | NOT RUN |
| M1.4 | Tap buttons and elements | Tap by text/content description and coordinates | `tapByText`, `tapByCoords`, `Action.TAP` | Tap methods/classes present | IMPLEMENTED BUT UNVERIFIED | Verify target matching and inaccessible-element result | Controlled app with duplicate labels and inaccessible controls | NOT RUN |
| M1.5 | Type text | Enter and clear text | `typeText`, `clearText`, `Action.TYPE` | Type methods/classes present | IMPLEMENTED BUT UNVERIFIED | Verify focus, emoji, and clearing behavior | Controlled text fields; device screenshots and state assertions | NOT RUN |
| M1.6 | Scroll and navigate | Scroll/swipe plus back/home/recents | Accessibility gesture methods; agent actions | Gesture methods present | IMPLEMENTED BUT UNVERIFIED | Verify gestures over scrollable and non-scrollable windows | Controlled long list plus device navigation checks | NOT RUN |
| M1.7 | Verify actions | Inspect result after execution | Agent returns success/failure; graph memory records outcomes | Agent/Graphify classes present | PARTIALLY IMPLEMENTED | Add explicit expected-state verification and recovery | Controlled app records action result; agent asserts final screen/state | NOT RUN |
| M1.8 | Inaccessible elements | Graceful failure, no infinite retries | Validation/error propagation exists | Agent and accessibility classes present | PARTIALLY IMPLEMENTED | Define error taxonomy and bounded fallback | Missing-element scenario; assert one clear failure and bounded attempts | NOT RUN |

## M1.5 — Premium VOID interface

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M1.5.1 | Animated Jarvis status orb | Premium animated assistant identity | `FloatingOverlayWidget.kt`; dashboard visual treatment | Orb composable directly present in dex | PARTIALLY IMPLEMENTED | Integrate orb into a coherent app shell and preserve across navigation | Compose screenshot test and device screenshot | NOT RUN |
| M1.5.2 | Floating assistant pill | Draggable/expandable assistant control | `FloatingOverlayWidget.kt`, `OverlayService.kt` | Pill, expanded overlay, status line, suggestions, task log directly present | PARTIALLY IMPLEMENTED | Restore stable overlay lifecycle; verify over another app | Android device overlay test | NOT RUN |
| M1.5.3 | Expanded command interface | Voice/text input, status, history, suggestions | Overlay composables; `AgentCore`; voice manager | Expanded overlay directly present | PARTIALLY IMPLEMENTED | Connect all controls to one shared agent state | Device overlay command test | NOT RUN |
| M1.5.4 | Dashboard | Premium dark dashboard with metrics and recent activity | `dashboard/DashboardScreen.kt` | Dashboard composable directly present | PARTIALLY IMPLEMENTED | Replace static counts with live data; expose all modules | Populated database screenshot test | NOT RUN |
| M1.5.5 | Settings | Provider, voice, permissions, modules | `ui/settings/SettingsScreen.kt`, `SettingsActivity.kt` | Settings activity present | PARTIALLY IMPLEMENTED | Complete module/provider/local-model controls | Compose UI test plus live provider test | NOT RUN |
| M1.5.6 | Memory insights | Patterns, apps, contacts, providers, history | `MemoryInsightCard.kt`, Graphify repository | Graphify/UI classes present; Memory label decoded | PARTIALLY IMPLEMENTED | Ensure live graph data and full management actions | Seed Room data; assert displayed values | NOT RUN |
| M1.5.7 | Complete navigation | All advanced surfaces accessible | 20-route `Screen` enum and router in recovery branch; dedicated routes for App Builder, Clipboard, Watch, Intelligence, Vision, Voice, Notifications | Previous APK lacked `NavScreensKt`; current build adds the missing routes | PARTIALLY IMPLEMENTED | Visual route review and device navigation test | Local compile/APK/gate pass; device NOT RUN |

## M2 — AI providers and screen vision

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M2.1 | Provider selection | Groq, Gemini, Anthropic, OpenAI, OpenRouter, Ollama, LM Studio, custom | `UniversalAdapter`, provider classes, settings | Provider classes directly present in dex | IMPLEMENTED BUT UNVERIFIED | Confirm every provider UI and request path | MockWebServer/request-shape tests plus live connection test | NOT RUN |
| M2.2 | Model selection | Per-provider model selection | Provider settings and defaults | Provider/model settings classes present | IMPLEMENTED BUT UNVERIFIED | Add model discovery where provider supports it; preserve custom models | Settings test plus provider mock test | NOT RUN |
| M2.3 | API key configuration | Secure provider credentials | `SecureCredentialStore`, `UniversalAdapter`; settings UI | Credential/provider classes present | IMPLEMENTED BUT UNVERIFIED | Verify no plaintext/log leakage on device | Keystore inspection and log scan | NOT RUN |
| M2.4 | Connection testing | Test selected provider before use | `LLMProvider.testConnection`, settings UI | Provider test methods present | IMPLEMENTED BUT UNVERIFIED | Validate timeout/error UI | Mock success/error and live provider test | NOT RUN |
| M2.5 | Streaming responses | Stream assistant output | OkHttp SSE dependency exists | No streaming implementation path evidenced | MISSING | Add streaming interface and provider-specific SSE parsing | Mock SSE test and UI token-update test | NOT RUN |
| M2.6 | Provider fallback | Continue through configured providers | `ProviderFallbackChain` | Provider fallback class directly present | PARTIALLY IMPLEMENTED | Learn ordering from success/latency; persist performance | Mock failure sequence test | NOT RUN |
| M2.7 | Provider performance | Track best provider and success rates | Graphify `ProviderNode`/DAO/repository exist | Provider node classes present | PARTIALLY IMPLEMENTED | Write success/failure/latency data and expose it | Provider fallback test followed by database assertions | NOT RUN |
| M2.8 | Error handling | Clear provider/network/rate-limit errors | `JarvisErrorTranslator`, fallback chain | Error/fallback classes present | PARTIALLY IMPLEMENTED | Map all provider-specific failures and recovery suggestions | Parameterized error tests | NOT RUN |
| M2.9 | Screen OCR | ML Kit OCR over current screen | `VisionModule.kt` | ML Kit OCR native libs and assets directly present | IMPLEMENTED BUT UNVERIFIED | Connect capture to OCR and validate accuracy | OCR fixture/device test | NOT RUN |
| M2.10 | Screen capture | MediaProjection capture with consent | `ScreenshotCapture.kt` | ML Kit native libs present; capture path not behaviorally proven | BROKEN | Implement consent flow, projection lifecycle, foreground service, fallback | Device MediaProjection test | NOT RUN |

## M3 — Voice system

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M3.1 | Speech-to-text | Android speech recognition | `AndroidSTTEngine.kt` | Voice classes directly present | IMPLEMENTED BUT UNVERIFIED | Device microphone test and offline-language behavior | API 28 and API 34 speech test | NOT RUN |
| M3.2 | Text-to-speech | Spoken results | `AndroidTTSEngine.kt` | Voice classes present | IMPLEMENTED BUT UNVERIFIED | Verify lifecycle and settings | Device TTS test | NOT RUN |
| M3.3 | Push-to-talk | Hold/tap to record | `VoiceManager`, overlay/home mic controls | Voice state classes present | PARTIALLY IMPLEMENTED | Correct press/release UI semantics | Device UI interaction test | NOT RUN |
| M3.4 | Voice Activity Detection | Automatic silence detection | `STTMode.AUTO_VAD` currently delegates to recognizer | Voice mode classes present | PARTIALLY IMPLEMENTED | Implement explicit silence/VAD behavior | Timed spoken test | NOT RUN |
| M3.5 | Listening indicators | Recording/listening/transcribing states | `VoiceState` and Compose UI | Voice state strings present | IMPLEMENTED BUT UNVERIFIED | Confirm visual states and recovery | Compose/state test | NOT RUN |
| M3.6 | Transcription | Return recognized command | STT callbacks into agent | Voice/agent classes present | IMPLEMENTED BUT UNVERIFIED | Ensure result reaches command field | Device speech-to-command test | NOT RUN |
| M3.7 | Spoken task results | Read successful result | `VoiceManager.speak` | Voice classes present | PARTIALLY IMPLEMENTED | Wire completion/failure output to TTS | Device command test | NOT RUN |
| M3.8 | Offline voice | Offline capability where supported | Uses Android platform recognizer | Voice classes present | PARTIALLY IMPLEMENTED | Detect installed offline language support and report capability | Airplane-mode test with offline language installed | NOT RUN |

## M4 — Graphify memory

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M4.1 | AppNode | Remember installed app usage | Graphify AppNode/DAO/repository | 133 Graphify classes directly present | IMPLEMENTED BUT UNVERIFIED | Verify writes from real app launches | Room/instrumented test | NOT RUN |
| M4.2 | TaskNode | Remember task history/outcomes | TaskNode/DAO/repository | Present in dex | IMPLEMENTED BUT UNVERIFIED | Persist provider and latency consistently | Agent execution test | NOT RUN |
| M4.3 | ContactNode | Remember contact preferences | ContactNode/DAO/repository; fuzzy lookup | Present in dex | PARTIALLY IMPLEMENTED | Generic contact extraction; current rule is partly hard-coded | Repeated contact test | NOT RUN |
| M4.4 | PatternNode | Learn repeated successful sequences | `AnalysisEngine`; pattern DAO | AnalysisEngine directly present | PARTIALLY IMPLEMENTED | Correct sequence identity and successful-only learning | Repeated sequence test | NOT RUN |
| M4.5 | ProviderNode | Track provider performance | ProviderNode/DAO/repository | Present in dex | PARTIALLY IMPLEMENTED | Record real outcomes/latency | Provider fallback test | NOT RUN |
| M4.6 | EdgeEntity | Graph relationships | EdgeEntity/DAO; analysis writes some edges | Present in dex | PARTIALLY IMPLEMENTED | Ensure all meaningful relationships have edges | Database assertions | NOT RUN |
| M4.7 | Smart suggestions | Context-aware suggestions from memory | Repository suggestion query; overlay chips | Overlay suggestion composable present | PARTIALLY IMPLEMENTED | Source suggestions from live patterns/context | Repeated-task UI test | NOT RUN |

## M5 — Termux CLI bridge

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M5.1 | Socket server | Local CLI communication | `bridge/SocketServer.kt` | Bridge classes directly present | PARTIALLY IMPLEMENTED | Enforce real peer UID authentication | Unauthorized client test | NOT RUN |
| M5.2 | CLI protocol | JSON request/response, progress/done/error | Socket server and `jarvis.sh` | Bridge/script source matches release lineage | PARTIALLY IMPLEMENTED | Escape arbitrary command JSON; validate response | Termux round-trip test | NOT RUN |
| M5.3 | Task execution | Run commands through CLI | Socket server calls `AgentCore` | Agent/bridge classes present | IMPLEMENTED BUT UNVERIFIED | Verify end-to-end task | Termux command test | NOT RUN |
| M5.4 | Status/history/providers/memory/help | Documented CLI commands | `jarvis.sh`; server handlers | Script/classes present | PARTIALLY IMPLEMENTED | Verify each command and actual data source | CLI command matrix | NOT RUN |

## M6-AI — App intelligence and chaining

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M6.1 | Installed app analysis | Index installed applications | `AppAnalyzer.kt` | Intelligence classes directly present | PARTIALLY IMPLEMENTED | Trigger analysis reliably after install/onboarding | Install/remove controlled apps; assert index | NOT RUN |
| M6.2 | Categories/capabilities | Classify apps and capabilities | `AppAnalyzer`, `AppIntelligenceEntity` | Present in dex | IMPLEMENTED BUT UNVERIFIED | Verify classification rules | Seed controlled package set | NOT RUN |
| M6.3 | Trust scores | Learn per-app reliability | Entity trust field; analyzer/router | Present in dex | PARTIALLY IMPLEMENTED | Implement success +0.02/failure -0.05 updates | Agent success/failure test | NOT RUN |
| M6.4 | Intelligent app selection | Choose best installed app | `TaskRouter.kt` | Router class present | PARTIALLY IMPLEMENTED | Ensure scoring uses live capability/category/trust data | Controlled competing-app test | NOT RUN |
| M6.5 | AI app detection | Detect ChatGPT/Gemini/Claude/etc. | `AIAppMeta.kt`, `AIApps` | AI/interactor classes present | IMPLEMENTED BUT UNVERIFIED | Verify installed detection | Install/metadata test | NOT RUN |
| M6.6 | AI app interaction | Open, prompt, read response | `AIAppInteractor.kt` | Direct class present | PARTIALLY IMPLEMENTED | Response extraction is weak; implement per-app extraction | Controlled mock AI app | NOT RUN |
| M6.7 | Multi-app chaining | Pass data between apps | `TaskWorkingMemory`, `ExecutionPlan` | Intelligence classes present | PARTIALLY IMPLEMENTED | Reliable working-memory handoff and output keys | Two-app controlled workflow | NOT RUN |
| M6.8 | Success/failure learning | Update app reliability | Data model exists | Present in dex | PARTIALLY IMPLEMENTED | Wire outcomes into trust score | Repeated success/failure test | NOT RUN |

## M6 — Local offline AI

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M6.1 | GGUF model support | Phi-3 Mini, Gemma and other GGUF models | `ModelManager.kt` model tiers/download | ModelManager present; no native llama library | PARTIALLY IMPLEMENTED | Integrate real runtime, model validation, checksum | Download/load/inference test | NOT RUN |
| M6.2 | Model downloading | In-app resumable download | `DownloadService`, `ModelManager.downloadModel` | Download/local classes present | IMPLEMENTED BUT UNVERIFIED | Verify large-file resume and storage errors | Interrupted-download test | NOT RUN |
| M6.3 | Model management/selection | Select, load, unload models | ModelManager state; adapter helpers | Local classes present | PARTIALLY IMPLEMENTED | Real load/unload and native memory lifecycle | Device model lifecycle test | NOT RUN |
| M6.4 | Local inference | Run model inside app | `LlamaProvider` calls HTTP localhost endpoint | No application inference native lib | BROKEN | Add embedded arm64 llama.cpp JNI or maintained equivalent | On-device inference test | NOT RUN |
| M6.5 | Offline execution | No cloud key required | HTTP local provider path only | No native runtime | BROKEN | Complete embedded inference and task path | Airplane-mode command test | NOT RUN |

## M6.5 — Advanced capabilities

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M6.5.1 | Skills system | Reusable JSON task templates | `SkillEngine`, seven assets, agent matching | Engine and seven assets directly present | PARTIALLY IMPLEMENTED | Substitute variables in action templates; full CRUD/UI; verify outcomes | Execute every built-in skill | NOT RUN |
| M6.5.2 | MCP servers | Configure, test, discover, execute tools | `MCPManager`, `MCPClient`, UI | MCP classes directly present | PARTIALLY IMPLEMENTED | Auth header, SSE, resources/prompts, robust result decode | Local MCP server integration test | NOT RUN |
| M6.5.3 | Screen Watch | Monitor screen and trigger actions | `ScreenWatcher.kt` | Watch classes directly present | PARTIALLY IMPLEMENTED | UI, persisted rules, service-safe lifecycle, privacy controls | Controlled trigger test | NOT RUN |
| M6.5.4 | Automation scheduler | Create/edit/enable/disable/execute schedules | `AutomationManager`, WorkManager worker, UI | Automation classes directly present | PARTIALLY IMPLEMENTED | Full edit UI and exact scheduling compatibility | Short schedule test | NOT RUN |

## M6.8 — Advanced agent features

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M6.8.1 | Conversation mode | Multi-turn context | `PromptEngine.ConversationContext` | PromptEngine/context classes present | PARTIALLY IMPLEMENTED | Integrate into agent, persist transcript, UI | Multi-turn reference test | NOT RUN |
| M6.8.2 | Notification intelligence | Read/summarize/respond to notifications | `JarvisNotificationListener` | Listener/service directly present | PARTIALLY IMPLEMENTED | Opt-in privacy, UI, agent hook, safe reply | Messaging/banking notification tests | NOT RUN |
| M6.8.3 | Tutorial mode | Highlight target before executing | `TutorialMode.kt` | Tutorial classes directly present | PARTIALLY IMPLEMENTED | Integrate with agent steps and highlight retrieval | Guided controlled-app test | NOT RUN |
| M6.8.4 | Prompt library | Reusable prompt examples | `PromptLibrary.kt` and UI | Prompt library source/classes present | IMPLEMENTED BUT UNVERIFIED | Verify selection populates real command | Compose interaction test | NOT RUN |
| M6.8.5 | Risky action confirmation | Explicit approval for send/call/publish/delete/purchase | Pure `classify()` + Approve/Cancel dialog wired via `setConfirmationHandler` | Classifier existed; no approval UI | PARTIALLY IMPLEMENTED | Classifier + dialog compiled and classifier unit-tested 10/10; device dialog flow NOT RUN | `RiskyActionTest` 10/10 PASS (JVM) | CLASSIFIER PASS; DEVICE NOT VERIFIED |
| M6.8.6 | Onboarding flow | Permission setup and explanation | `OnboardingActivity.kt` | Activity directly present | PARTIALLY IMPLEMENTED | Notification access, battery, complete flow persistence | Fresh-install onboarding test | NOT RUN |
| M6.8.7 | Clipboard intelligence | Classify and act on clipboard content | `ClipboardIntelligence`; read/write actions | Intelligence class present | PARTIALLY IMPLEMENTED | URL/email/phone actions, privacy setting, agent integration | Clipboard content-type test | NOT RUN |
| M6.8.8 | Self-healing executor | Re-read, re-evaluate, bounded recovery, verify | `SelfHealingExecutor.kt` | Class directly present | BROKEN | Integrate into agent; verify recovered result; stop after bounded attempts | Recoverable and unrecoverable failure tests | NOT RUN |
| M6.8.9 | Multi-phase prompt engine | Phase execution, validation, retry, fallback | `PromptEngine` phase/condition models | PromptEngine directly present | BROKEN | Execute phases with persisted state and success criteria | Three-phase branch/failure test | NOT RUN |

## M7 — App Builder Mode

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M7.1 | Requirements analysis | Turn prompt into app specification | `builder/AppBuilderMode.kt` | `AppBuilderMode` absent from previous APK | PARTIALLY IMPLEMENTED | Validate LLM output; expose interface | App-spec parser test | NOT RUN |
| M7.2 | Project generation | Generate complete Android project | Generator creates file list/content | Generator absent from previous APK | PARTIALLY IMPLEMENTED | Avoid stub fallback; validate generated source | Generated-project compile test | NOT RUN |
| M7.3 | Termux/Gradle integration | Build generated project to APK | Generator has `buildApk` placeholder | No builder in previous APK | BROKEN | Implement real Gradle/Termux process and report output | Build/install generated app | NOT RUN |
| M7.4 | Builder management | Registry, history, build status | `BuildState` only | Builder absent | MISSING | UI, registry, progress/error/retry | UI and lifecycle test | NOT RUN |

## M8 — Optimization and release

| ID | README feature | Original description | Current source implementation | Previous APK evidence | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|---|---|---|
| M8.1 | R8/shrinking | Release optimization | Release build uses R8/resource shrinking | Previous APK is debuggable | IMPLEMENTED BUT UNVERIFIED | Build and inspect release APK | Release assemble and size/resource check | NOT RUN |
| M8.2 | Performance | Cold start, idle memory, local model memory | No benchmark harness | No measured evidence | MISSING | Add reproducible measurements without removing features | Device benchmark report | NOT RUN |
| M8.3 | GitHub Actions | Compatible Linux CI, tests, artifact/release | Existing workflow and fork | Previous release exists | PARTIALLY IMPLEMENTED | Make emulator/device gates meaningful; prevent red build release | CI run with green jobs and uploaded artifact | NOT RUN |
| M8.4 | Signed release | Valid downloadable APK | CI stable signing secrets; local signing config | Previous APK exists | PARTIALLY IMPLEMENTED | Produce final signed APK after all features | `apksigner verify`, install, launch | NOT RUN |
| M8.5 | Documentation | Complete README/docs/build instructions | Extensive docs exist; new authoritative documents created | Not an APK behavior | IMPLEMENTED BUT UNVERIFIED | Keep status/inventory/test reports current per phase | Documentation review each phase | NOT RUN |

## Platform and UI requirements not tied to one README row

| ID | Feature | Current status | Missing functionality / required repair | Verification method | Final test result |
|---|---|---|---|---|---|
| P.1 | Android 8/API 26 compatibility | PARTIALLY IMPLEMENTED | Exercise every permission/background path on API 26 | API 26 emulator/device suite | NOT RUN |
| P.2 | Android 9/API 28 compatibility | PARTIALLY IMPLEMENTED | Physical-device acceptance suite | This phone, API 28 | NOT RUN |
| P.3 | Newer Android compatibility | PARTIALLY IMPLEMENTED | Android 13 notification, Android 14 FGS, overlay restrictions | API 34+ emulator/device suite | NOT RUN |
| P.4 | Package visibility | MISSING | Add scoped `<queries>` for launcher apps and target packages | Install controlled package; query test | NOT RUN |
| P.5 | Foreground services | PARTIALLY IMPLEMENTED | Match Android 14 service-type permissions and lifecycle | API 34 start/stop test | NOT RUN |
| P.6 | Continuous localhost preview | IMPLEMENTED BUT UNVERIFIED | Source-linked preview server and Kotlin theme/route generator now expose 20 current routes; expand mirrors as each screen is rebuilt | HTTP 200 and route/fingerprint checks after navigation changes; visual review pending | HTTP VERIFIED; VISUAL REVIEW PENDING |
| P.7 | Complete navigation shell | PARTIALLY IMPLEMENTED | 20 routes compiled into `MainActivity`; dedicated feature screens connected through `FeatureScreens.kt`; preview shows 20 routes | Navigation test plus fresh APK gate | COMPILE/GATE PASS; DEVICE NOT RUN |

## Current phase summary

- **IMPLEMENTED AND VERIFIED:** none.
- **IMPLEMENTED BUT UNVERIFIED:** multiple source-level features listed above.
- **PARTIALLY IMPLEMENTED:** most recovered modules.
- **MISSING:** streaming, embedded local inference, complete Builder management, performance harness, package visibility, localhost preview.
- **BROKEN:** screen capture, risky approval, self-healing integration, multi-phase execution, App Builder build path, offline inference.

No feature may move to **IMPLEMENTED AND VERIFIED** without fresh test evidence recorded here and in `PROJECT_STATUS.md`.
