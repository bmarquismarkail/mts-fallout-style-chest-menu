#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
lib=${1:?Pass the Prism libraries directory}
cp=$(find "$lib" -name '*.jar' ! -name '*installer*' -print | paste -sd:)
classes=$(mktemp -d)
trap 'rm -rf -- "$classes"' EXIT
jdk="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}/bin"
"$jdk/javac" -proc:none -classpath "$lib/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-client.jar:$cp:libs/lootr-neoforge-1.21.1-1.11.38.127.jar:libs/travelersbackpack-neoforge-1.21.1-10.1.42.jar" -d "$classes" src/main/java/playtime/quickloot/*.java
"$jdk/jar" --create --date=2026-12-25T00:00:00Z --file mts-fallout-style-chest-menu-1.4.0.jar -C "$classes" . -C src/main/resources .
