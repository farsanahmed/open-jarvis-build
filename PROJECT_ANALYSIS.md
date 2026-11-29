# Open Jarvis Project Analysis

## Scope

Repair-first reconstruction of `farsanahmed/open-jarvis-build`. The upstream README at `tokenarc/open-jarvis@04873998933830ce582018fe4664ebce5ec64d2f` remains the authoritative feature specification.

## Authorities examined

- Upstream repository and revision `04873998933830ce582018fe4664ebce5ec64d2f`
- Upstream README, CHANGELOG, RELEASE_NOTES, CONTRIBUTING, LICENSE
- Upstream `docs/BRIDGE.md`, `GRAPHIFY.md`, `MILESTONES.md`, `PROVIDERS.md`, `SKILLS.md`, `MCP.md`, `BUILDER.md`
- Current fork source, tests, manifest, Gradle files, CI workflow, scripts, and existing inventories
- Supplied APK `.harness/attachments/1129-054800-569b2a38-open-jarvis(2).apk`
- Supplied screenshot of the previous launcher
- Local build logs and GitHub Actions metadata

## Existing architecture

Open Jarvis is a layered Android application:

- `accessibility/`: `AccessibilityService`, node reading, tap/type/scroll/navigation
- `agent/`: natural-language task execution, action validation, provider fallback, risky-action classification, self-healing, multi-phase prompt models
- `graphify/`: Room database and graph model for apps, tasks, contacts, patterns, providers, and edges
- `intelligence/`: installed-app analysis, task routing, AI-app interaction, notification and clipboard intelligence
- `llm/`: provider interface, universal adapter, provider implementations, encrypted credential storage
- `local/`: GGUF model tiers, resumable downloads, local model lifecycle
- `voice/`: Android STT/TTS and voice state
- `vision/`: MediaProjection capture and ML Kit OCR
- `bridge/`: local TCP server for Termux control
- `skills/`, `mcp/`, `watch/`, `automation/`: extension layer
- `builder/`: App Builder Mode
- `ui/`: Compose application shell, dashboard, settings, onboarding, tutorial, prompt library, and floating overlay

The recovered modules are valuable and remain in the repair branch.

## Why the previous build became a command runner

1. Fork commit `a67ef2d` explicitly removed advanced modules to “reduce to compiling core.”
2. Later commits restored module source, but the launcher remained a basic command/Run/Stop screen.
3. The launcher had no complete navigation shell, so advanced capabilities were packaged but inaccessible.
4. The previous APK screenshot matches the simplified fork launcher, not upstream’s intended dashboard experience.
5. Some restored classes were only partially wired: risky confirmation had no approval UI, self-healing and multi-phase models were disconnected, and App Builder did not build APKs.
6. Current HEAD `f204189` introduced a second problem: a large VOID UI redesign with Kotlin syntax/dependency errors.

## Current recovery state

- Recovery branch: `recovery/pre-rebuild-20261129`
- Recovery snapshot commit: `c162651609292bf96b44633a0969e35cfe906fea`
- The snapshot preserves:
  - staged rollback of eight broken VOID UI files toward the known `898bfcc` implementations;
  - unstaged `AgentCore.getStateFlow()` bridge required by `SocketServer`;
  - unstaged compatible `ComposeView` ViewTree extension calls in `OverlayService`;
  - local Android build script and portable manifest gate changes;
  - prior status/progress edits.
- No reset, clean, checkout, or discard operation was used on valuable changes.

## Upstream discrepancies

The upstream documentation overstates completion. Its README marks all features live while `docs/MILESTONES.md` leaves M2–M7 unchecked. Upstream source also contains partial implementations and an incorrect manifest launcher path (`.MainActivity` rather than the actual `ui.MainActivity` in the upstream tree). The fork corrected several manifest and build problems, but did not complete integration.

## Decision

Repair the existing fork. Do not start a fresh project or delete recovered modules. Rebuild only the missing wiring and behavior, then verify each feature independently.

## Recovery priorities

1. Protect and commit the current state.
2. Complete direct APK forensics.
3. Restore a stable compiling source baseline.
4. Build a complete VOID navigation shell connected to real modules.
5. Repair core agent/accessibility execution.
6. Complete provider, vision, voice, Graphify, app intelligence, extension, advanced-agent, App Builder, and local-GGUF behavior.
7. Run API/device regression, build a signed release, and update the inventory with evidence.
