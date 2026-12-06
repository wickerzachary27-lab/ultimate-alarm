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
