#!/usr/bin/env bash
# Runs inside reactivecircus/android-emulator-runner: instrumented tests, then end-to-end checks.
# Prints failing test details to the job log so failures are diagnosable without downloading artifacts.
set -uo pipefail

status=0

# Maven Central sometimes answers 429 while Gradle resolves test-runtime artifacts. Retry only that
# (network resolution) failure, with backoff; real test failures are never retried.
run_instrumented() {
  local attempt out=/tmp/connected-$$.log
  for attempt in 1 2 3 4; do
    if ./gradlew :app:connectedDebugAndroidTest --stacktrace 2>&1 | tee "$out"; then return 0; fi
    if grep -qE "status code 429|Could not GET 'https://|Could not resolve all (files|dependencies)" "$out"; then
      echo "dependency download failed (attempt $attempt); retrying in $((attempt * 30)) s"
      sleep $((attempt * 30))
    else
      return 1
    fi
  done
  return 1
}

if ! run_instrumented; then
  status=1
  echo "::group::Failed instrumented tests"
  python3 - <<'PY'
import glob, html, re
for f in glob.glob("app/build/outputs/androidTest-results/connected/**/*.xml", recursive=True):
    s = open(f, encoding="utf-8", errors="replace").read()
    for m in re.finditer(r'<testcase name="([^"]+)" classname="([^"]+)"[^>]*>\s*<failure[^>]*>(.*?)</failure>', s, re.S):
        print(f"FAILED {m.group(2)}.{m.group(1)}")
        print(html.unescape(m.group(3))[:3000])
PY
  echo "::endgroup::"
fi

adb install -r -g app/build/outputs/apk/debug/app-debug.apk
./scripts/emulator-e2e.sh || status=1

# Same end-to-end checks on the R8-minified build (ADR-020), where the job asks for it.
if [ "${R8_E2E:-0}" = "1" ]; then
  echo "::group::End-to-end on the R8 (minified) build"
  adb uninstall com.ultimatealarm.app >/dev/null 2>&1 || true
  adb install -r -g app/build/outputs/apk/r8Test/app-r8Test.apk && ./scripts/emulator-e2e.sh || status=1
  echo "::endgroup::"
fi
exit $status
