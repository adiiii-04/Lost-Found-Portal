#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT_DIR"

mkdir -p backend/out uploads data

find backend/src -name "*.java" > backend/out/sources.txt
javac -encoding UTF-8 -d backend/out @backend/out/sources.txt
rm -f backend/out/sources.txt

CP="backend/out"
if [ -d "lib" ]; then
  for jar in lib/*.jar; do
    [ -e "$jar" ] && CP="$CP:$jar"
  done
fi

exec java -cp "$CP" com.campus.lostfound.Main
