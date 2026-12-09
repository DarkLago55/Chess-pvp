#!/usr/bin/env sh
# Builds the mod. Needs JDK 25 and internet access (Gradle downloads Minecraft + Fabric).
# The finished jar is build/libs/chess-pvp-<version>.jar (not the -sources one).
set -e
cd "$(dirname "$0")"
java -version 2>&1 | head -1
chmod +x ./gradlew
./gradlew build
echo
echo "Done. Put the jar from build/libs/ (without -sources) into your mods folder."
