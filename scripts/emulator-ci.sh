#!/usr/bin/env bash
# Runs inside reactivecircus/android-emulator-runner: instrumented tests, then end-to-end checks.
# Prints failing test details to the job log so failures are diagnosable without downloading artifacts.
set -uo pipefail

status=0
if ! ./gradlew :app:connectedDebugAndroidTest --stacktrace; then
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
exit $status
