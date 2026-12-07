#!/usr/bin/env bash
# Tests for scripts/retry-on-429.sh (run in CI before the unit tests).
set -u
here=$(cd "$(dirname "$0")" && pwd)
retry="$here/retry-on-429.sh"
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
  if [ "$n" -le "$1" ]; then echo "$2"; return 1; fi
  echo "BUILD SUCCESSFUL"
}
export -f fake; export tmp

check "success runs once" 0 1 bash -c 'fake 0 ""'
check "Gradle 429 is retried" 0 2 bash -c 'fake 1 "> Received status code 429 from server: Too Many Requests"'
check "Robolectric 429 is retried" 0 3 bash -c 'fake 2 "Server returned HTTP response code: 429 for URL"'
check "test failure is not retried" 1 1 bash -c 'fake 1 "ExampleTest > fails FAILED"'
check "compile error is not retried" 1 1 bash -c 'fake 5 "e: Unresolved reference"'
check "persistent 429 gives up after 4" 1 4 bash -c 'fake 9 "Received status code 429 from server"'

[ "$fails" = 0 ] || { echo "$fails retry test(s) failed"; exit 1; }
echo "all retry tests passed"
