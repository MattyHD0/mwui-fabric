#!/usr/bin/env bash
# What JitPack runs for a tag (see jitpack.yml): publishes the build for each Minecraft version to ~/.m2.
set -euo pipefail

# JitPack has no Java 25 of its own.
if ! java -version 2>&1 | grep -q 'version "25'; then
    export JAVA_HOME="$HOME/jdk-25"
    mkdir -p "$JAVA_HOME"
    curl -fsSL --retry 5 "https://api.adoptium.net/v3/binary/latest/25/ga/linux/x64/jdk/hotspot/normal/eclipse" \
        | tar -xz --strip-components=1 -C "$JAVA_HOME"
    export PATH="$JAVA_HOME/bin:$PATH"
fi
java -version

bash ./gradlew --no-daemon publishToMavenLocal
for overrides in gradle/versions/*.properties; do
    bash ./gradlew --no-daemon "-Pmc=$(basename "$overrides" .properties)" publishToMavenLocal
done
