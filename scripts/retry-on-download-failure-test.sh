#!/usr/bin/env bash
# Tests for scripts/retry-on-download-failure.sh (run in CI before the Gradle steps).
set -u
here=$(cd "$(dirname "$0")" && pwd)
retry="$here/retry-on-download-failure.sh"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export RETRY_SLEEP_UNIT=0
fails=0
check() { # name, expected exit code, expected number of runs, command...
  local name=$1 want_rc=$2 want_runs=$3; shift 3
  echo 0 >"$tmp/runs"
  "$retry" "$@" >"$tmp/out" 2>&1; local rc=$?
  local runs; runs=$(cat "$tmp/runs")
  if [ "$rc" = "$want_rc" ] && [ "$runs" = "$want_runs" ]; then echo "ok   $name"
  else echo "FAIL $name: exit $rc (want $want_rc), runs $runs (want $want_runs)"; cat "$tmp/out"; fails=$((fails + 1)); fi
}
# Fake command: counts its runs; fails with the given message for the first N runs, then succeeds.
fake() { # fail_runs, message
  local n; n=$(($(cat "$tmp/runs") + 1)); echo "$n" >"$tmp/runs"
  if [ "$n" -le "$1" ]; then printf '%s\n' "$2"; return 1; fi
  echo "BUILD SUCCESSFUL"
}
export -f fake; export tmp

check "success runs once" 0 1 bash -c 'fake 0 ""'
# Seen on main after #48: Central rate-limited Robolectric's native runtime jar.
check "Gradle 429 is retried" 0 2 bash -c 'fake 1 "   > Could not download nativeruntime-dist-compat-1.0.20.jar
      > Could not GET '\''https://repo.maven.apache.org/x.jar'\''.
         > Received status code 429 from server: Too Many Requests"'
# Seen on #45 and #49 (emulator build step): the plugin marker failed with no HTTP cause shown.
check "plugin marker failure is retried" 0 2 bash -c 'fake 1 "- Plugin Repositories (could not resolve plugin artifact '\''io.github.takahirom.roborazzi:io.github.takahirom.roborazzi.gradle.plugin:1.81.0'\'')"'
check "configuration resolution failure is retried" 0 3 bash -c 'fake 2 "> Could not resolve all files for configuration '\'':app:debugUnitTestRuntimeClasspath'\''."'
check "Robolectric 429 is retried" 0 2 bash -c 'fake 1 "Caused by: java.io.IOException: Server returned HTTP response code: 429 for URL: https://repo1.maven.org/x"'
check "Robolectric fetch failure is retried" 0 2 bash -c 'fake 1 "java.lang.AssertionError: Failed to fetch maven artifact"'
check "test failure is not retried" 1 1 bash -c 'fake 1 "ExampleTest > fails FAILED
    java.lang.AssertionError: expected 3 but was 4"'
check "compile error is not retried" 1 1 bash -c 'fake 5 "e: file:///x/Foo.kt:3:5 Unresolved reference '\''bar'\''."'
check "lint error is not retried" 1 1 bash -c 'fake 5 "Lint found errors in the project; aborting build."'
check "persistent failure gives up after 4" 1 4 bash -c 'fake 9 "Received status code 429 from server: Too Many Requests"'

[ "$fails" = 0 ] || { echo "$fails retry test(s) failed"; exit 1; }
echo "all retry tests passed"
