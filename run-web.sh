#!/usr/bin/env bash
# macOS / Linux: build nothing, just start the REST API + web UI on :8080
# (run ./run.sh --reset once first if you have never compiled)
set -e
cd "$(dirname "$0")"
if [ ! -d out/com/skillbridge ]; then
  echo "First build the classes:  ./run.sh  (or: javac -cp \"lib/*\" -d out @sources.txt)"
  exit 1
fi
java -cp "out:lib/*" com.skillbridge.web.ApiServer "${1:-8080}" "${2:-}"
