#!/usr/bin/env bash
# Runs a command and retries it only when it failed to download a dependency (Maven Central or the plugin portal
# rate-limiting or dropping a request), never on a compile or test failure. A cold dependency cache makes the checks
# job and four emulator jobs fetch everything at once, and Central answers some of those requests with HTTP 429.
# Matched failures:
#   Gradle:      "status code 429", "Could not GET/HEAD/download …", "Could not resolve all … for configuration",
#                "could not resolve plugin artifact" (plugin markers: Gradle hides the HTTP cause there)
#   Robolectric: "response code: 429", "Failed to fetch maven artifact" (android-all, downloaded at test time)
# Usage: scripts/retry-on-download-failure.sh ./gradlew <tasks...>   RETRY_SLEEP_UNIT (s, default 30) scales the backoff.
set -uo pipefail
attempts=4
unit=${RETRY_SLEEP_UNIT:-30}
pattern='status code 429|response code: 429|Could not (GET|HEAD|download) |Could not resolve all [a-z ]+ for configuration|could not resolve plugin artifact|Failed to fetch maven artifact'
log=$(mktemp)
trap 'rm -f "$log"' EXIT
for attempt in $(seq 1 "$attempts"); do
  if "$@" 2>&1 | tee "$log"; then exit 0; fi
  grep -qiE "$pattern" "$log" || exit 1
  [ "$attempt" -lt "$attempts" ] || break
  echo "Dependency download failed (attempt $attempt of $attempts); retrying in $((attempt * unit)) s"
  sleep $((attempt * unit))
done
echo "Dependency download still failing after $attempts attempts"
exit 1
