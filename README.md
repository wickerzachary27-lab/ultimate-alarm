# Ultimate Alarm

An Android alarm clock you can only dismiss by completing real-world challenges:
**Color Hunt** (find a real object matching a target color), **OCR** (scan
registered text or hunt for a word), **Activity** (walk N steps, squats, jumping
jacks), plus classic challenges (math, type-a-phrase, shake, QR/barcode, memory),
smart snooze rules, gentle wake and a wake-up check.

Offline, no accounts, no analytics. See [PRIVACY.md](PRIVACY.md).

- Spec: [docs/SPEC.md](docs/SPEC.md) · Roadmap: [docs/ROADMAP.md](docs/ROADMAP.md) · ADRs: [docs/DECISIONS.md](docs/DECISIONS.md)

## Run it in under 10 minutes

**Prerequisites:** JDK 17+ (21 recommended) and either Android Studio (latest
stable) or the Android command-line tools.

### Option A — Android Studio
1. `File → Open…` the repository folder. Accept the SDK Platform 37.2 install prompt.
2. Pick the `app` run configuration and a device/emulator (API 26+). Press Run.

### Option B — command line
```bash
git clone https://github.com/wickerzachary27-lab/ultimate-alarm.git
```
```bash
cd ultimate-alarm
```
Install the SDK packages once (skip if Android Studio already did):
```bash
sdkmanager "platforms;android-37.2" "build-tools;36.0.0" "platform-tools"
```
Point Gradle at your SDK (or set `ANDROID_HOME`):
```bash
echo "sdk.dir=$ANDROID_HOME" > local.properties
```
Build and install on a connected device or running emulator:
```bash
./gradlew :app:installDebug
```

### First launch
Onboarding asks for each permission with an explanation (notifications, exact
alarms, full-screen alarm, camera, activity recognition, battery optimisation).
Use **Test my alarm** to ring 10 seconds later.

## Fresh-machine setup checklist
Time it once on a clean machine and fill in the last column. **Target: steps
4–8 (hands-on time from clone to a ringing test alarm) take < 10 minutes.**
Steps 1–3 are large one-time downloads/installs and are timed separately, as is
the first Gradle wrapper + dependency download (it happens in step 4 or 5,
whichever runs Gradle first; note it in that row). Expected times assume a ~50 Mbit/s connection and a 2020-or-newer laptop.

| # | Step | Done when | Expected | Your time |
|---|------|-----------|----------|-----------|
| 1 | Install JDK 17+ (21 recommended, e.g. Temurin) | `java -version` prints 17 or higher | 3 min *(download, not counted)* | ☐ ___ |
| 2 | Install Android Studio (latest stable) **or** the Android command-line tools | Studio opens / `sdkmanager --version` works | 10–15 min *(download, not counted)* | ☐ ___ |
| 3 | Install SDK packages `platforms;android-37.2`, `build-tools;36.0.0`, `platform-tools` (Studio's SDK Manager or the `sdkmanager` line in Option B) and, if you have no phone, an emulator image API 26+ | `adb version` works; platform 37.2 listed as installed | 3–10 min *(download, not counted)* | ☐ ___ |
| 4 | `git clone` the repo, `cd ultimate-alarm`, create `local.properties` (Option B) or open the folder in Studio and let it sync | Gradle sync / `./gradlew help` finishes without errors | 1 min (+ first-time Gradle/dependency download, record separately) | ☐ ___ |
| 5 | First build: `./gradlew :app:assembleDebug` | `BUILD SUCCESSFUL`; `app/build/outputs/apk/debug/app-debug.apk` exists | 3–5 min cold | ☐ ___ |
| 6 | Connect a phone (USB debugging on) or start the emulator; install with `./gradlew :app:installDebug` or Studio's Run | `adb devices` lists it; app icon appears | 1–2 min | ☐ ___ |
| 7 | Open the app and go through onboarding, granting each permission it explains (R-131, R-504) | Permissions screen shows them granted; no exact-alarm banner on the alarm list (R-123) | 2 min | ☐ ___ |
| 8 | Tap **Test my alarm (rings in 10 s)**, lock the screen, wait | Alarm rings over the lock screen after ~10 s; dismiss it by solving the challenge (R-504) | 1 min | ☐ ___ |
|   | **Total hands-on (steps 4–8)** | | **< 10 min** | ___ |

If it takes longer than the target, or any step fails, open an issue with:
which step, the time it took, OS + CPU/RAM, JDK version (`java -version`),
Android Studio / cmdline-tools version, device or emulator model and Android
version, network speed if downloads dominated, and the last ~30 lines of the
failing command (add `--stacktrace`). Do not attach `local.properties`,
keystores or anything from `~/.gradle/gradle.properties` — they can hold paths
or secrets (R-006).

## Everyday commands
| What | Command |
|------|---------|
| All checks CI runs | `./gradlew ktlintCheck detekt :domain:test :domain:koverVerify :app:testDebugUnitTest :app:lintDebug :app:verifyDebugNoNetworkPermission :app:verifyReleaseNoNetworkPermission :app:assembleDebug` |
| Domain unit tests | `./gradlew :domain:test` |
| Coverage report | `./gradlew :domain:koverHtmlReport` → `domain/build/reports/kover/html/index.html` |
| Auto-format | `./gradlew ktlintFormat` |
| Instrumented tests (device/emulator) | `./gradlew :app:connectedDebugAndroidTest` |

## Project layout
```
domain/   Pure Kotlin: scheduling, snooze, color science, OCR matching, step/rep detection, challenge logic
app/      Android: Room, Hilt, AlarmManager, ringing service & activity, Compose UI, CameraX, ML Kit, sensors
docs/     Spec, roadmap, ADRs, release & Play policy notes
```

## Releasing
See [docs/RELEASING.md](docs/RELEASING.md). Signing keys only ever live in CI secrets.

## License
MIT — see [LICENSE](LICENSE).
