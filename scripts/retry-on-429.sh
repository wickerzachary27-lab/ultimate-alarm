#!/usr/bin/env bash
# Runs a command and retries it only when it failed on a Maven Central rate limit (HTTP 429), never on a compile or test
# failure. Gradle reports "status code 429"; Robolectric's runtime download of android-all reports "response code: 429".
# Usage: scripts/retry-on-429.sh ./gradlew <tasks...>      RETRY_SLEEP_UNIT (seconds, default 30) scales the backoff.
set -uo pipefail
attempts=4
unit=${RETRY_SLEEP_UNIT:-30}
log=$(mktemp)
trap 'rm -f "$log"' EXIT
for attempt in $(seq 1 "$attempts"); do
  if "$@" 2>&1 | tee "$log"; then exit 0; fi
  grep -qE "status code 429|response code: 429" "$log" || exit 1
  [ "$attempt" -lt "$attempts" ] || break
  echo "Maven Central rate limit (attempt $attempt of $attempts); retrying in $((attempt * unit)) s"
  sleep $((attempt * unit))
done
echo "Maven Central rate limit persisted after $attempts attempts"
exit 1
