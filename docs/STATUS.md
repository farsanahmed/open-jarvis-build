# Status

## Current local-build milestone

A complete APK was built locally on the Android phone on 2026-11-29. Gradle 8.5 ran with JDK 17, Android SDK 34 and ARM64 AAPT2. `assembleDebug` finished successfully in 36m 6s. The artifact is `/storage/emulated/0/Download/Open-Jarvis-Local-760afd35.apk`, 63,386,646 bytes, SHA-256 `760afd3590f2ec4e4fe3470cfbffb5539a20b7c1efca70b95ec31c3f236840a8`. Package/signature checks passed and the repaired gate found all 31 manifest components in DEX. This is not runtime verification or a claim that every README feature is complete. See `FEATURE_VERIFICATION_REPORT.md`. Cloud-only statements below are historical.

## Delivery state

Release `v1.0.97` (pre-release `UNVERIFIED (not tested on a device)`), asset
`open-jarvis.apk`, 63 373 003 bytes, sha256
`67f17020832cf3dc4e21388ba5fbf1c1d03fd174f9253f3f942121dcdacbf7f3`.

`/storage/emulated/0/Download/Open-Jarvis-UI.apk` is **INCOMPLETE**: 25 133 500 of
63 373 003 bytes. The phone's uplink collapsed mid-transfer (curl 28/56/6, DNS
failures), so the sha256 does not match and the file is not installable. Resume with
`curl -C -` against the same URL; older `Open-Jarvis*.apk` files were deleted.

Previous complete build: `v1.0.86` → `/storage/emulated/0/Download/Open-Jarvis-Final.apk`
(63 209 163 bytes, sha256 `3aa03fd8c42cdd8e7e378001f24ed512d6e32916c7f56752508210e171cfed7a`).

## Label key

**REAL** the call chain from a UI control to the effect exists in code and compiles.
**PARTIAL** some of the chain exists, a documented behaviour is missing.
**STUB** a control or class exists with no effect behind it.
**MISSING** not in the build.

## Environment facts

- The hosted runner **does** expose `/dev/kvm` (`crw-rw---- 1 root kvm 10, 232`) and
  `egrep -c '(vmx|svm)' /proc/cpuinfo` returns `4`. The earlier emulator failures
  were a permissions problem (`root:kvm 0660`), now handled by
  `pre-emulator-launch-script` reloading the udev rule and `chmod 666 /dev/kvm`.
- Local builds on the phone are impossible: this is AndroidHarness's Linux shell on
  bionic libc and Gradle's `libnative-platform.so`/`libjansi.so` do not load. All
  compilation happens in GitHub Actions, which does **not** satisfy the
  "built locally on the phone" requirement.

## Signing

A single RSA-4096 JKS keystore was generated once and stored **outside the repo** at
`/storage/emulated/0/.open-jarvis-signing/open-jarvis-release.jks`. Its base64 and
passwords live only as GitHub Actions secrets (`KEYSTORE_BASE64`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Both `debug` and `release`
build types use it, so successive builds install over each other. The first
install of a key-signed build requires uninstalling any older debug-signed build.

## Current blockers

- Emulator jobs: NOT VERIFIED since the KVM permission fix (`8833f69`).
- Every feature listed in `COMPLETE_FEATURE_INVENTORY.md` is at most
  "implemented, compiled, included in the APK" until someone runs it on the phone.

## Stage A gate (local build environment)

NOT PASSED — Gradle native library incompatibility prevents APK generation on this
device. Java 21, Git, and Android SDK tools (aapt2, apksigner, adb, d8) all work.
Gradle 8.5 can start but cannot initialize native services due to bionic libc
incompatibility. All builds run on GitHub Actions.
