#!/usr/bin/env bash
# Build Open Jarvis locally inside AndroidHarness on an arm64 Android phone.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

TASK="${1:-:app:assembleDebug}"
J17="${JAVA_HOME_17:-$PREFIX/lib/jvm/java-17-openjdk}"
export JAVA_HOME="$J17"
export PATH="$JAVA_HOME/bin:$PREFIX/bin:$PATH"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"

TMP_DIR="${HARNESS_SCRATCH:?HARNESS_SCRATCH is required}/gradle-tmp"
mkdir -p "$TMP_DIR"
export GRADLE_OPTS="-Dorg.gradle.native=false -Djava.io.tmpdir=$TMP_DIR"
export JAVA_OPTS="-Djava.io.tmpdir=$TMP_DIR"
# Android reports Termux's home as Java's user.home. Robolectric then tries to
# create its download lock under an inaccessible Termux directory.
export JAVA_TOOL_OPTIONS="-Duser.home=$GRADLE_USER_HOME -Djava.io.tmpdir=$TMP_DIR"

if [ ! -f local.properties ]; then
    printf 'sdk.dir=%s\n' "$ANDROID_HOME" > local.properties
fi
if [ ! -x "$PREFIX/bin/aapt2" ]; then
    printf 'ARM aapt2 not found at %s/bin/aapt2\n' "$PREFIX" >&2
    exit 1
fi

bash ./gradlew "$TASK" \
    --console=plain \
    --no-daemon \
    --stacktrace \
    --max-workers=1 \
    -Dorg.gradle.native=false \
    "-Dorg.gradle.jvmargs=-Xmx${JARVIS_GRADLE_XMX:-1536m} -Dfile.encoding=UTF-8 -Djava.io.tmpdir=$TMP_DIR" \
    -Pandroid.aapt2FromMavenOverride="$PREFIX/bin/aapt2" \
    -Pandroid.injected.invoked.from.ide=true \
    -Pkotlin.compiler.execution.strategy=in-process
