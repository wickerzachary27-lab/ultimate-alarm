# T09 Test builds live beside the real app, and a release waits for green checks

Status: open · Wave: 2 · Depends on: T01, T02, T04, T07 · Size: medium

Goal: Whoever installs a test build keeps the real app and its alarms. The emulators run the code that ships, and a release with red checks can't go out. On a phone set to another language the app speaks one language, English, instead of two.

Answers: Q-03, Q-11, Q-15, Q-16, Q-26, Q-31, Q-32, Q-33, Q-34, Q-39, Q-43, U-74.
R-601, R-603, R-507, R-607.
Partly:
- Q-35: `ciChecks` and CLAUDE.md here, README in T58.
- Q-45: the domain tests in Turkish here. Other shapes came with T07, sums that run left to right are T30.
- A-04: the rig can check accessibility from here on. Each new screen turns it on, T58 turns it on everywhere.

Design: none, except the name of the test build below. U-74 is in the paragraph that starts "In every text" in `docs/design/spec.md`.

Decided here:
- (seen) The test build is called "Ultimate Alarm (test)" under its icon, in notifications and in Android's settings. Its icon is the same.
- (seen) An older test build on a phone or emulator isn't replaced. It has the real app's id and stays until someone uninstalls it.
- Fixed texts keep the old name: intent actions, task affinities and the debug action `com.ultimatealarm.app.debug.CONTROL`. All our intents name their class, so two apps with the same action don't meet.
- r8Test is the release code with two differences, the debug key and the debug receiver. Nothing may make it debuggable again: Android's build tools switch R8's renaming off for such a build, and then it proves nothing.
- The scripts read the app's log from logcat. `run-as` works only on debuggable builds, and the same scripts run on both.
- The R8 run skips the device tests. They need the debug build, and have run on Android 14 beside it.
- One Gradle step in CI instead of five. Coverage, pictures and unit tests then share one run of the tests. `--continue` shows every failure at once.
- `app/apk-size.txt` is the size at the start of the redesign and is never raised on the way. Who needs more says so and lets the owner decide.
- Start time and smoothness aren't checked in CI: an emulator there draws in software. T57 and T58 measure by hand.
- English is set in one place, `LookTheme`, for all Compose texts. The filter on the library texts isn't enough: on a phone set to Arabic, Android still writes the number in "%1$d hours" in Arabic digits, and on a Japanese one it takes the plural form for 1.

Change:

**Builds**

`app/build.gradle.kts`
- `debug { applicationIdSuffix = ".debug" }`. In `r8Test`: `applicationIdSuffix = ".debug"`, `isDebuggable = true` and its comment go, and the comment above says what the build is now. `namespace` and the release's `applicationId` stay.
- `val signForTesting = releaseStoreFile == null && providers.gradleProperty("signForTesting").orNull == "true"` takes the place of `debugSignedDryRun` and of the variable `RELEASE_DEBUG_SIGNED_DRY_RUN`. With the real key present the property does nothing.
- `androidResources { localeFilters += "en" }`, with a comment: goes with the first translation.
- In `androidComponents.onVariants`, beside the network check: `verify<Variant>AppId` reads `package` from the merged manifest and fails unless it is `com.ultimatealarm.app` for `release` and `com.ultimatealarm.app.debug` for the others.
- `testImplementation(libs.compose.ui.test.junit4.accessibility)`, see "Accessibility" below.

`app/src/debug/res/values/strings_debug.xml` and `app/src/r8Test/res/values/strings_test.xml` (new): both only `app_name` "Ultimate Alarm (test)".

`app/proguard-rules.pro`: only if the first run of the renamed code needs it, each rule with a comment that says what broke without it. Expect this to be where the work is. A fault that is small is fixed here. One that could keep an alarm from ringing, or needs more than a rule: stop and tell the owner.

`gradle/libs.versions.toml`: both `turbine` lines go; `compose-ui-test-junit4-accessibility = { module = "androidx.compose.ui:ui-test-junit4-accessibility" }` comes, without a version (the BOM has it). Both `uiautomator` lines go (the version and `androidx-test-uiautomator`), and with them `androidTestImplementation(libs.androidx.test.uiautomator)` in `app/build.gradle.kts`: no test uses the library, and the lock screen is checked by T01's scripts (Q-43). `adb shell uiautomator dump` is a command of the phone and keeps working.

`domain/build.gradle.kts`: a second test task `testInTurkish`, type `Test`, same classes and classpath as `test`, `useJUnit()`, `systemProperty("user.language", "tr")`, `systemProperty("user.country", "TR")`. In Turkish "I".lowercase() isn't "i", which is the classic way to break a comparison.

`build.gradle.kts`: a root task `ciChecks`, group `verification`, that depends on `:domain` and `:app` `ktlintCheck` and `detekt`, `:app:detektDebug`, `:domain:test`, `:domain:testInTurkish`, `:domain:koverVerify`, `:domain:koverXmlReport`, `:app:testDebugUnitTest`, `:app:verifyRoborazziDebug`, `:app:lintDebug`, `:app:verifyDebugNoNetworkPermission`, `:app:verifyReleaseNoNetworkPermission`, `:app:verifyDebugAppId`, `:app:verifyReleaseAppId`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, `:app:assembleRelease`.

**Scripts**

`scripts/e2e-lib.sh` (from T02)
- `PKG=com.ultimatealarm.app.debug`; `CODE=com.ultimatealarm.app`; `CONTROL=$CODE.debug.CONTROL`. The app id stands here and in no other script.
- Every class is written out: `$PKG/$CODE.MainActivity`. `$PKG/.MainActivity` would mean a class that doesn't exist.
- When the file is sourced: `adb shell su 0 setprop persist.logd.size 16M || true`, `adb logcat -G 16M`, `adb logcat -c || true`. The default of 256 KB can be full before the app logs its first line after a restart.
- `log`: what `reboot_phone` has saved, then `adb logcat -d -v raw -s UltimateAlarm`, without `\r` and without the lines that start with `-----`. `count` and `wait_for` stay.
- `reboot_phone <seconds>` (new, from step 4 of `emulator-e2e.sh`): reads the boot id (twice if need be, and fails without one), saves the log to a temporary file, `timeout 60 adb reboot || true`, `adb logcat -G 16M` as soon as `adb` answers, `wait_boot`, `grant`. A restart empties logcat, so without the saved part `count` would start at 0.
- `kill_app`: as root as today. In place of the `run-as` line, where there is no root: `adb shell am crash "$(app_pid)"` (T02). The pid and not the package, because `:rescue` belongs to the package too. It still fails if the app wasn't running or survives three tries. It sets `KILLED_BY` to `kill` or `crash`: a crash goes through T02's guard, so the plain screen follows and not the normal one. Step 5 of `scripts/e2e/crash.sh` asks for the normal screen only after `kill`.

`scripts/emulator-e2e.sh`: sources the library and loses its own copies of what stands there (`PKG`, `LOG`, `ctl`, `log`, `count`, `wait_for`, `stop_ring`, `boot_id`, `wait_boot`, `pids`, `kill_app`, `grant`, T01's five). Step 4 uses `reboot_phone 300`. `protected`, `set_tz` and the five steps stay, with full class names. "Requires a debug build" becomes "Requires a debug or r8Test build".

`scripts/e2e/crash.sh` (from T02) and every other script that lies in `scripts/e2e/` by then: no `run-as`, no `$PKG/.`, no app id written out.

`scripts/emulator-ci.sh`
- `E2E_BUILD` is `debug` (default) or `r8Test`, and takes the place of `R8_E2E`. It is exported, so a script can ask for it. `debug`: device tests, then the end-to-end scripts on `app-debug.apk`. `r8Test`: only the end-to-end scripts, on `app/build/outputs/apk/r8Test/app-r8Test.apk`. Before installing: `adb uninstall com.ultimatealarm.app.debug || true`.
- On r8Test, first `adb shell run-as "$PKG" true` has to fail. If it works: `FAIL r8Test is debuggable, so R8 changed nothing`.
- The device tests get a limit of their own, `timeout 20m`.
- **Limits.** They are for a run that hangs, not the time it takes. The job ends after `timeout-minutes` without saying where, so the sum of all limits inside has to stay below it:

      minutes = prepare + 32 + the sum over the scripts for this Android version of their "# MINUTES: n" (line 3, 10 if it is missing)
      prepare = 45 for debug (build 15, emulator start 10, device tests 20), 25 for r8Test (no device tests)
      32      = the limit of emulator-e2e.sh, whose own waits add up to about 30

  `scripts/emulator-ci.sh --plan` works this out for the five entries without an emulator, reads the one `timeout-minutes` from `.github/workflows/emulator.yml`, prints a line for each (`API 34 debug: 45 + 32 + 20 = 97 of 200 minutes`), and returns 1 if one is above, with the text `raise timeout-minutes in emulator.yml`. A normal run does the same first. So a later script that doesn't fit is reported on its own pull request, in the quick job.
- 200 minutes hold the whole plan. Today: crash 10 and second-call 10, so 97. With all that come, on Android 14 and the newest: crash 10, second-call 10, scene-crash 20 (T17), locked 12 (T36), unlock-to-snooze 15 (T51), morning 30 (T56), so 45 + 32 + 97 = 174; on r8Test 154; on Android 8 and 12 without scene-crash 154. From T57 on scene-crash takes 30: then it is 184, and 164 on r8Test. So none of them has to change `emulator.yml`. 16 minutes are left. A script that needs more raises `timeout-minutes` by that much, and `--plan` says so on its own pull request. A run that doesn't hang takes far less.

`scripts/check-apk-size.sh <apk>` (new): reads `app/apk-size.txt`, prints size, difference and limit, and returns 1 above that number plus 5,000,000. A missing file is an error, not a pass. `app/apk-size.txt` (new): one line, `67638195`.

`scripts/version-from-tag.sh <tag>` (new): prints `VERSION_NAME=1.2.3` and `VERSION_CODE=10203`, which is major × 10000 + minor × 100 + patch. Accepts only `v<major>.<minor>.<patch>`, major from 1, minor and patch 0 to 99, no leading zeros; anything else returns 1 with a message that shows the form. `--test` checks itself, in the manner of `scripts/retry-on-download-failure-test.sh`.

`scripts/screenshot.sh`: nothing but a run of `--check` in CI. If it fails on the way, the list or the table in `docs/DEMO.md` is corrected.

**Workflows**

`.github/workflows/ci.yml`
- Triggers: `push` to `main`, `pull_request`, `workflow_dispatch`, `workflow_call`. `tags` goes, because `release.yml` calls it.
- `group: ci-${{ github.event_name == 'pull_request' && github.ref || github.run_id }}` and `cancel-in-progress: ${{ github.event_name == 'pull_request' }}` (Q-33, ADR-047). Only a pull request's runs share a group. Every other run has one of its own: GitHub keeps one running and one waiting run per group and throws a waiting one out when a third comes, so with one group for `main` a merge could stay unchecked. Say that in a comment above the line.
- Steps after the set-up: "Script tests" (`retry-on-download-failure-test.sh`, `version-from-tag.sh --test`, `screenshot.sh --check`, `emulator-ci.sh --plan`); "Gradle checks" (`scripts/retry-on-download-failure.sh ./gradlew ciChecks --continue --stacktrace`); "Database schemas are committed"; "APK size" (`check-apk-size.sh app/build/outputs/apk/release/app-release-unsigned.apk`); the three uploads as today.
- "Database schemas are committed" fails if `git status --porcelain -- app/schemas` prints anything, and shows `git diff`. Message: `The database changed. Raise the version in AppDatabase, add a migration and commit app/schemas.` `git diff` alone would miss a new, unadded file.

`.github/workflows/emulator.yml`
- The same triggers, the same `cancel-in-progress`, and the same `group` with `emulator-` in front. `timeout-minutes: 200`.
- Five entries: 26, 31, 34 and 37 with `build: debug`, and 34 with `build: r8Test`. Names: `API ${{ matrix.api }}`, for the fifth `API 34, release code`. The four old names stay, in case `main` asks for them.
- The build step builds what its entry needs. `script: E2E_BUILD=${{ matrix.build }} ./scripts/emulator-ci.sh`. The artifact's name gets the build, because two jobs can't upload under one name.
- A comment above the matrix says what runs where: device tests and `emulator-e2e.sh` on all four; a script in `scripts/e2e/` on the versions of its second line; the release code only on 34.

`.github/workflows/release.yml`
- Two jobs that run only for a tag: `checks` (`uses: ./.github/workflows/ci.yml`) and `emulator` (`uses: ./.github/workflows/emulator.yml`), without `secrets`. `attach` has `needs: [release, checks, emulator]` and keeps its `if`. One red check, and nothing is attached; the artifact stays on the run's page.
- "Version from tag": for a tag `scripts/version-from-tag.sh "$GITHUB_REF_NAME" >> "$GITHUB_ENV"`, otherwise `0.0.0-dev` and 1. The step comes before the keystore is decoded, so a wrong tag ends at once.
- A rehearsal passes `-PsignForTesting=true`; the variable goes. For a tag, "Verify signature" also fails if the certificate says `CN=Android Debug`.
- "Tests before release" keeps only `:app:verifyReleaseNoNetworkPermission :app:verifyReleaseAppId`. The rest runs in `checks`.
- Rehearsal paths, besides today's four: `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradle/wrapper/**`, `domain/build.gradle.kts`, `app/src/main/baseline-prof.txt`, `scripts/retry-on-download-failure.sh`, `scripts/version-from-tag.sh`, and the two called workflows.

**English**

`app/src/main/kotlin/com/ultimatealarm/app/ui/look/words/English.kt` (new): `fun Context.inEnglish(): Context` = `createConfigurationContext(Configuration(resources.configuration).apply { setLocale(Locale.ENGLISH) })`. Its comment says: only for texts. `Times.of` gets the phone's own context. It would be right with this one too, because it asks for 12 or 24 hours in the phone's first language (T07). Android's own `is24HourFormat` would not: with this context a German phone would get "6:30 AM".

`app/src/main/kotlin/com/ultimatealarm/app/ui/look/LookTheme.kt` (from T04): `LookTheme` also provides `LocalResources` with `inEnglish().resources` of `LocalContext.current`, remembered for that context and `LocalConfiguration.current` (a context made this way doesn't follow a turned phone by itself). `LocalConfiguration` and `LocalContext` stay as they are.

**Accessibility**

`app/src/test/kotlin/com/ultimatealarm/app/rig/ScreenRig.kt` (from T07): `class ScreenRig(private val checkAccessibility: Boolean = false)`. With `true`, `shoot` checks every open window before it takes the picture, and each click checks as well: size of what can be touched, names for screen readers, contrast. An error fails the test, a warning doesn't.
- It isn't proven that this works without an emulator. Settle it first, with the three tests below. Try in this order: `enableAccessibilityChecks()` of Compose (the library above; `compose` is an `AndroidComposeTestRule`); `io.github.takahirom.roborazzi:roborazzi-accessibility-check` in Roborazzi's version; and if neither reports the bad examples, a check of our own over the merged semantics of every root: whatever has `OnClick` has a name and is at least 48 x 48 dp. The parameter and its meaning stay the same. Leave a library that isn't used out of the build files.

**Documents and helpers that name the app id**

- `CLAUDE.md`: under "Commands", `./gradlew ciChecks`, and that script tests, APK size and emulators come on top; the app id of test builds; `:app:assembleRelease -PsignForTesting=true`.
- `docs/RELEASING.md`: section 2 (number from the tag, allowed form, rehearsal with the property, when it runs), section 3 (a tag runs all checks first, which can take three hours; only then the AAB is attached; after a red check that wasn't the code's fault use "Re-run failed jobs", it keeps tag and number), section 4 (how to install the real release code for a test, and that it replaces no app signed with another key).
- `docs/DEMO.md`: the commands with `run-as`, `pm revoke` and `pm grant`. `docs/TRACES.md`: `am start -n com.ultimatealarm.app.debug/com.ultimatealarm.app.debug.TraceRecorderActivity` and the two paths. The same command in `app/src/debug/AndroidManifest.xml`, `TraceRecorderActivity.kt` and `DebugControlReceiver.kt` (comments only).
- `docs/prompts/1-review.md`, every command in it, because builders are sent there to run the app; `docs/review/tools/phone.sh` (`P`, `main`, and `stopring` with the fixed action) and `docs/review/tools/seed.py` (`P`).

Provides:
- App id of debug and r8Test `com.ultimatealarm.app.debug`, of their device tests `com.ultimatealarm.app.debug.test`. Code never writes the id down, it asks `context.packageName`.
- `./gradlew ciChecks`. `./gradlew :app:assembleRelease -PsignForTesting=true` gives `app/build/outputs/apk/release/app-release.apk`: the real release code with the real id, signed with this computer's debug key, without the debug receiver. It needs no secret. For T17's trial, T57 and T58.
- `scripts/e2e-lib.sh` with `PKG`, `CODE`, `CONTROL`, `log`, `count`, `wait_for`, `ctl`, `stop_ring`, `grant`, `pids`, `reboot_phone <seconds>`, `kill_app` with `KILLED_BY`, and what T01 and T02 put there. `E2E_BUILD` tells a script which build it runs on. Files of the app can't be read: what a script wants to know goes through `LocalLog` or a `dumpsys`.
- A script's limit, `# MINUTES: n` in line 3, counts into `scripts/emulator-ci.sh --plan`.
- `ScreenRig(checkAccessibility = true)` for the tests of every new screen. Old screens leave it off.
- `Context.inEnglish()` for texts outside Compose that hold a number or a plural: `context.inEnglish().getString(...)` in notifications, widget and tile (T29, T50, T56). Times never come from it: `Times.of(context, clock)`, with the phone's own context (R-507).
- No other task changes `build.gradle.kts`, `app/build.gradle.kts` or `gradle/libs.versions.toml`.

Leave alone:
- The four secrets, the key and who may release. Nothing about them changes.
- `README.md`, `docs/STORE.md` (it names the release's id) and `docs/DECISIONS.md`: ADR-046 and ADR-047 are there already.
- `docs/prompts/4-build.md`: still right, only longer than it has to be.
- `taskAffinity` in `app/src/main/AndroidManifest.xml`. Two apps with the same affinity don't share a `singleInstance` screen: Android looks for the class, not the affinity.

Tests first:
- `app/src/test/kotlin/com/ultimatealarm/app/TestBuildTest.kt` (new, Robolectric as in T07): `packageName` is `com.ultimatealarm.app.debug`, `R.string.app_name` is "Ultimate Alarm (test)". Fails today: the real id and name. (R-607)
- `:app:verifyReleaseAppId` is a guard: the release's id never changes, or Google Play and every phone take it for another app. Prove it once with the suffix on `release`, then take that back. (the same)
- `app/src/test/kotlin/com/ultimatealarm/app/ui/look/words/EnglishTest.kt` (new), for R-507:
  - `theLibrariesSpeakEnglish`: `RuntimeEnvironment.setQualifiers("+de")`, the string `m3c_time_picker_hour`, found with `resources.getIdentifier(name, "string", packageName)`, is "Hour". Fails today: "Stunde". If Robolectric doesn't see the filter, check the APK instead: `aapt2 dump configurations app-debug.apk` has no `de`.
  - `numbersStayEnglish`: `rig.show` with `LookTheme` and `Phone(language = "ar-rEG")`; inside it `LocalResources.current.getString(id of m3c_time_picker_hour_suffix, 7)` is "7 o'clock". Fails without the provider: the digit is Arabic.
  - `orderAndHoursStayThePhones`, a guard with two cases:
    - `"+en-rGB"` and `Settings.System.TIME_12_24` "12". After a call of `context.inEnglish()`, `Times.of(context, ScreenRig.fixedClock)` gives "3_Nov" for 3 November (`_` is a no-break space) and "6:30_AM" for 06:30. English must not become American. Broken by: `Locale.setDefault(Locale.ENGLISH)` in `inEnglish()`, which gives "Nov_3".
    - `"+de-rDE"` and `TIME_12_24` missing (`Settings.System.putString(resolver, TIME_12_24, null)`): even `Times.of(context.inEnglish(), ScreenRig.fixedClock)` gives "06:30". Broken by: a `Times.of` that hands the context it was given to `is24HourFormat`, which gives "6:30_AM".
- `app/src/test/kotlin/com/ultimatealarm/app/rig/ScreenRigAccessibilityTest.kt` (new), `ScreenRig(checkAccessibility = true)`:
  - `aSmallButtonWithoutANameFails`: a `Box` of 20 dp with `clickable` and no text: `shoot` throws and writes no picture.
  - `paleTextFails`: text `#777777` on `#888888`, the same. Left out if only our own check is left; say so in the pull request.
  - `aGoodPagePasses`: a button of 48 dp with a name, black on white: `show` and a click.
- `scripts/version-from-tag.sh --test`: `v1.0.0` 10000, `v1.2.3` 10203, `v12.34.56` 123456; refused: `1.2.3`, `v1.2`, `v1.100.0`, `v0.9.0`, `v1.02.3`, `v1.0.0-rc1`. (R-603)
- `scripts/check-apk-size.sh` with two empty files: 72,638,195 bytes pass, 72,638,196 fail (`dd if=/dev/zero of=big.apk bs=1 count=0 seek=72638196`). (R-601)
- `scripts/emulator-ci.sh --plan` with a script in `scripts/e2e/` that says `# MINUTES: 200`: fails. Take it back. (R-601)
- Schema step, Q-03: add a column to `AlarmEntity` without raising the version, run `:app:kspDebugKotlin`, then the step's command: it prints the file. Take it back. (R-601)
- `:domain:testInTurkish` passes today: a guard.

Check by hand:
1. Debug build on the emulator beside `app-release.apk` from `-PsignForTesting=true`: two icons, two names. Set an alarm in the release build, uninstall the test build: the alarm is still set (`adb shell dumpsys alarm`).
2. The release build, the phone dark and with a PIN: "Test my alarm", it is heard and seen (T01's words in `dumpsys audio`), solve Math. Then one alarm each with Color Hunt, Scan text and QR / barcode opens its camera. ML Kit and the database are what R8 breaks most easily. `adb logcat` shows no crash.
3. `E2E_BUILD=r8Test ./scripts/emulator-ci.sh` on Android 14.
4. The phone in German: `adb shell cmd locale set-app-locales` won't do, set the system language. The time picker of today's editor says "Hour".
5. In the pull request: the five emulator jobs, and the release rehearsal, which runs because its files changed. Read how long each took and write it down.
- What can't be seen before the first tag: that `attach` really waits, and the real key with the new build. The first release shows it. If something is wrong there, nothing is attached.

What the owner has to do: nothing before this is merged. From then on a tag must have the form `v1.0.0`. If `main` has required checks on GitHub, "API 34, release code" can be added there; look with `gh api repos/{owner}/{repo}/branches/main/protection` and say so in the pull request. Older test builds can be uninstalled.

Documents: `CLAUDE.md`, `docs/RELEASING.md`, `docs/DEMO.md` and `docs/TRACES.md` as above, `docs/prompts/1-review.md`, and this brief. For T58 to collect: README needs `ciChecks`, the test build's name and that it stands beside the real app; CHANGELOG one line.

Done when:
- All five emulator jobs and the rehearsal are green on this pull request, and the r8Test job shows that `run-as` was refused.
- The release build was rung by hand as in 1 and 2.
- `grep -rn "run-as" scripts` finds only the line that wants it refused, and no file in `scripts/` but `e2e-lib.sh` and `emulator-ci.sh` contains `com.ultimatealarm.app.debug`.
- `scripts/emulator-ci.sh --plan` prints five lines and passes.
- What R8 broke is listed under "Found on the way", fixed or reported.

Found on the way:
