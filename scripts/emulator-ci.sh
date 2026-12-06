#!/usr/bin/env bash
# Runs inside reactivecircus/android-emulator-runner: instrumented tests, then end-to-end checks.
# Prints failing test details to the job log so failures are diagnosable without downloading artifacts.
set -uo pipefail

status=0

# Backstop for one end-to-end run. A run usually takes a few minutes, but emulator-e2e.sh's own bounded waits
# add up to about 26 minutes, so the cap sits above that: only a real hang (an adb call that never returns)
# reaches it. It then fails this script with a message inside the job's 60-minute limit, instead of the job
# being cancelled without saying where.
e2e() {
  timeout --kill-after=30s "${E2E_TIMEOUT:-28m}" ./scripts/emulator-e2e.sh
  local rc=$?
  if [ "$rc" -eq 124 ] || [ "$rc" -eq 137 ]; then
    echo "::error::end-to-end run hung: stopped after ${E2E_TIMEOUT:-28m}"
    adb devices -l || true
  fi
  return "$rc"
}

# Offline: the build step already downloaded everything, including the test platform's runtime
# (:app:prefetchConnectedTestDependencies). A missing dependency fails here by name instead of
# depending on Maven Central answering from inside the emulator step.
run_instrumented() {
  ./gradlew --offline :app:connectedDebugAndroidTest --stacktrace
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
e2e || status=1

# Same end-to-end checks on the R8-minified build (ADR-020), where the job asks for it.
if [ "${R8_E2E:-0}" = "1" ]; then
  echo "::group::End-to-end on the R8 (minified) build"
  adb uninstall com.ultimatealarm.app >/dev/null 2>&1 || true
  adb install -r -g app/build/outputs/apk/r8Test/app-r8Test.apk && e2e || status=1
  echo "::endgroup::"
fi
exit $status
