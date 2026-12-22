#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"

JUNIT_JAR="${JUNIT_JAR:-$HOME/.m2/repository/junit/junit/4.13.2/junit-4.13.2.jar}"
HAMCREST_JAR="${HAMCREST_JAR:-$HOME/.m2/repository/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar}"

if [ ! -f "$JUNIT_JAR" ] && [ -f "$ROOT/tests/junit-4.13.2.jar" ]; then
  JUNIT_JAR="$ROOT/tests/junit-4.13.2.jar"
fi
if [ ! -f "$HAMCREST_JAR" ] && [ -f "$ROOT/tests/hamcrest-core-1.3.jar" ]; then
  HAMCREST_JAR="$ROOT/tests/hamcrest-core-1.3.jar"
fi

if [ ! -f "$JUNIT_JAR" ] || [ ! -f "$HAMCREST_JAR" ]; then
  echo "JUnit jars not found. Set JUNIT_JAR and HAMCREST_JAR or place junit-4.13.2.jar and hamcrest-core-1.3.jar inside tests/."
  exit 1
fi

OUT="${TMPDIR:-/tmp}/tether-test-classes"
rm -rf "$OUT"
mkdir -p "$OUT"

javac -encoding UTF-8 -cp "$JUNIT_JAR:$HAMCREST_JAR" -d "$OUT" \
  "$ROOT/app/src/main/java/com/example/tether/TetherLogic.java" \
  "$ROOT/app/src/main/java/com/example/tether/PinValidator.java" \
  "$ROOT/app/src/main/java/com/example/tether/SecurityLog.java" \
  "$ROOT/tests/TetherTest.java"

java -cp "$OUT:$JUNIT_JAR:$HAMCREST_JAR" org.junit.runner.JUnitCore com.example.tether.TetherTest
