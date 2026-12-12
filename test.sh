#!/usr/bin/env bash
# macOS / Linux: compile and run the self-test suite
set -e
cd "$(dirname "$0")"
mkdir -p out
find src -name "*.java" > sources.txt
javac -cp "lib/*" -d out @sources.txt
java -cp "out:lib/*" com.skillbridge.test.SelfTest
