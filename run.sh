#!/usr/bin/env bash
# macOS / Linux: compile everything (console app + API) and start the console UI
set -e
cd "$(dirname "$0")"
mkdir -p out
find src -name "*.java" > sources.txt
javac -cp "lib/*" -d out @sources.txt
echo "Build OK -> out/  (mongodb driver jars from lib/)"
java -cp "out:lib/*" com.skillbridge.Main "$@"
