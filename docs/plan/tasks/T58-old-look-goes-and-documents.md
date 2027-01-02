# T58 The old look goes, documents and last counts

Status: open · Wave: 10 · Depends on: T30, T31, T32, T35, T37, T38, T39, T40, T42, T46, T47, T48, T49, T50, T51, T52, T53, T54, T55, T56, T57, T59 · Size: medium

Goal: Nothing to see. The old theme, its helpers and every colour written outside the new one are gone, no page is without a test, and whoever reads the guides finds the app as it is.

**Before anything else, look at the third line of `docs/TRIAL-3D.md` and at the status of T57.** The code and most documents are the same in all three cases. What differs stands under "3D" below.

| `Answer:` | T57 | What you do |
|---|---|---|
| `yes` or `yes, flat beside a camera` | `done` | "3D: yes" |
| `no` | `dropped` | "3D: no" |
| `open` | `open` | "3D: no phone yet", but only if the owner has asked you to build T58 now. Otherwise stop: this task waits for T57. |

Any other pair is a mistake in the files. Stop and tell the owner. Every task but T57 has to be `done`.

Answers: A-04, A-05, A-11, A-18, A-20, V-18, Q-01, Q-07, Q-18, Q-35, Q-37, Q-38, Q-40, Q-42, Q-44, U-137, U-138.
No requirement of its own. It makes R-207 a check on every page.

Design: none. `docs/design/spec.md`, "Motion", is the list for check 4.

Decided here:
- No picture changes in this task. That is the proof that only dead code went. Two exceptions, each shown in the pull request: a missing picture that is added, and a fault the accessibility check finds on a page.
- The dark window behind the ringing screen, `background` `#101114` in `values/colors.xml`, stays as it is. It keeps the screen from flashing bright before its first frame, in every colour set.
- The trace recorder moves to the new theme and keeps its English texts and Material's buttons. Only debug builds have it.
- The list of pages is a test and not a document. A page that someone adds later fails until it has pictures.
- The text test looks at words, not at the function a text is handed to. Single words in small letters and words in capitals escape it, because tags, keys and event names look the same.
- The ends of rows in `docs/SPEC.md` that name a task go once the task is merged. Then a row says what holds today, and nothing else.
- Old ADRs aren't rewritten. Each gets a line that says what changed it. Only headings that would mislead are amended.
- The names of five groups of demo pictures change, because they carry words the app no longer uses. No such picture exists yet.
- The redesign goes into the changelog under 1.0.0. That version has no tag, so nobody has used the app without it.

Change: three commits. First the tests, then what goes, then the documents. Nothing else is being built in this wave, so a file that isn't named here may be changed if a check below demands it. Say so in the pull request.

**First commit: the tests that hold the end**

1. `app/src/test/kotlin/com/ultimatealarm/app/rig/ScreenRig.kt` (T07, T09)
   - `checkAccessibility` becomes `true` by default. Every `shoot` and every click is then checked in every test class: size, names, contrast (A-04). The parameter stays for `ScreenRigAccessibilityTest` and for an exception with a reason beside it.
   - The parameter `whole` of `shoot` goes, with its branch. T30 and T31 have taken away the six old pictures it was for. If one of `math`, `math_dark`, `math_font200`, `phrase`, `phrase_font200`, `memory` is still there, its test and its file in `app/src/test/screenshots/` go too.
   - A check that fails shows a real fault of that page: put it right there and record that one picture. If the check itself is wrong, switch it off for that one test and write the reason beside it. Don't switch it off for a whole class.
2. `app/src/test/kotlin/com/ultimatealarm/app/ui/ScreensTest.kt` (new), see "Tests first". Where a picture is missing, it is added in that page's own class.
3. `app/src/test/kotlin/com/ultimatealarm/app/HardcodedTextTest.kt`: rewritten, see "Tests first". A text it finds goes into the strings file of its page.
4. `app/src/test/kotlin/com/ultimatealarm/app/BaselineProfileTest.kt`, `ColorLiteralTest.kt` in the same folder: see "Tests first".
5. `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreenBehaviourTest.kt`: `theSumIsReadable` moves here from `RingingThemeTest.kt` as T30 left it, and nothing in it changes. Since T30 it measures in all three sets, with one digit typed, `RingingTags.QUESTION` against `ground` and `RingingTags.ANSWER` against `main`. It stays beside the accessibility check, because that one may not measure contrast (T09).

**Second commit: what goes**

6. In `app/src/main/kotlin/com/ultimatealarm/app/`:
   - `ui/ringing/RingingScreen.kt`: `OldPlate` (T25). `ChallengeHost` then stands in the frame directly. Every challenge calls `FrameSlots` by now, and a plate around it would only hide a mistake.
   - Deleted: `ui/theme/Theme.kt`, `ui/ringing/RingingTheme.kt`, `ui/main/Format.kt`.
   - `ring/RingingActivity.kt`, `showOverLockScreen()`: the line that fetches the `KeyguardManager` and drops it (A-18). The comment above it stays, because it says why nobody is asked to unlock.
   - `core/PermissionFlow.kt`: `PermissionAction.labelFor`, which has no caller since T47, and `label` with it if nobody reads that either. Their test in `app/src/test/kotlin/com/ultimatealarm/app/core/PermissionFlowTest.kt` goes too. `noTextIsWrittenInTheCode` finds these texts; they don't go into a strings file.
   - Also A-18, gone with their files if all went well: `extra` in `PermissionsScreen`, `tick` in `MathChallengeUi`, the comment in `AlarmEditScreen` about parameters that don't exist. Look once.
7. Deleted: `app/src/test/kotlin/com/ultimatealarm/app/ui/FormatTest.kt`, `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingThemeTest.kt`.
8. `app/src/debug/kotlin/com/ultimatealarm/app/debug/TraceRecorderActivity.kt`: `LookTheme(LookSet.DAYBREAK, pageGround()) { Screen() }` in place of `UltimateAlarmTheme`.
9. `app/src/main/baseline-prof.txt`: the line with `ui/theme/**` goes. Without that `everyRulePointsAtExistingCode` fails, because the folder is gone. `ui/look/**` is in since T04.
10. `app/src/main/res/values/strings.xml` and the other `strings_*.xml` beside it: every string that nobody uses goes. `ring_solve_first` in `strings_ringing.xml` is one (T51). This prints them:

        for n in $(grep -rhoE '<(string|plurals) name="[a-z0-9_]+"' app/src/main/res/values | cut -d'"' -f2); do
          grep -rqE "R\.(string|plurals)\.$n\b|@string/$n\b" app/src || echo "$n"; done

    `app_name` is used by the manifest. In `strings.xml` itself only `app_name`, `ringing_title` and `test_alarm_scheduled` can still be in use. T50 and T56 took the others.
11. A-20, by search in `app/src/main/kotlin`: `TopAppBar`, `OutlinedTextField`, `FilterChip`, `Slider(`, `AlertDialog`, and `Switch`, `Button`, `TextButton`, `OutlinedButton`, `Card`, `RadioButton` from `material3` may stand in `ui/look/` only. A hit elsewhere is replaced by the shared part of T13, T14 or T21.
12. U-137, U-138: whatever `oneNameAndOneSpelling` finds. In `domain/src/main/kotlin/com/ultimatealarm/domain/color/Palette.kt` "Light grey" becomes "Light gray" and "Stone grey" "Stone gray", also in every test that names them (T10's in `domain/src/test/kotlin/com/ultimatealarm/domain/color/`). The hex values stay. A Color Hunt that is already in the statistics keeps the name it was saved with; the app goes by the hex value.

**3D: yes**
- Nothing is deleted. `ui/look/scene/` and `scripts/e2e/scene-crash.sh` stay.
- ADR-077 from T57's pull request goes into `docs/DECISIONS.md`: kind of phone and Android version, never whose it was; the numbers beside the limits; the answer; 32 ms as the limit for slow pictures and why; one second for the first picture; that a slow start counts until the process ends. One line under it: "ADR-078 was kept for a no and isn't used."
- `README.md`, `CHANGELOG.md` and the long description in `docs/STORE.md`: "The digits are in 3D on phones that can. Everywhere else they are flat." With `yes, flat beside a camera` one more sentence: "Beside the camera picture they are always flat."
- `docs/DEMO.md`: on a real phone the digits are 3D, an emulator may show them flat.

**3D: no**
- Deleted: `app/src/main/kotlin/com/ultimatealarm/app/ui/look/scene/`, `app/src/test/kotlin/com/ultimatealarm/app/ui/look/scene/`, `scripts/e2e/scene-crash.sh`; in `app/src/main/kotlin/com/ultimatealarm/app/ui/look/digits/Digits.kt` the parameter `lively` and everything that names the scene; in `ui/ringing/RingingScreen.kt` the argument `lively`. `docs/TRIAL-3D.md` stays: it holds the numbers.
- `grep -rni "lively\|DigitScene\|SceneGuard\|SCENE_" app scripts` finds nothing afterwards.
- `PRIVACY.md` and `app/src/main/res/raw/privacy.txt`, in both the same: "whether the test alarm worked, and whether the last 3D picture was closed properly." becomes "and whether the test alarm worked." `PrivacyTextTest` compares them letter by letter.
- ADR-078, "The digits stay flat": the numbers, which limit wasn't met, what was deleted. One line under it: "ADR-077 was kept for a yes and isn't used." ADR-051 gets "Changed by ADR-078 (T58)."
- R-166 to R-169 and the lines that only T57 needed went out of `docs/SPEC.md` and `docs/DECISIONS.md` with the pull request that recorded the no. Check it, and do it here if it was forgotten.
- No document promises 3D. `docs/design/` stays as it was drawn.

**3D: no phone yet**
- Nothing of it is deleted, switched on or renamed. `ui/look/scene/`, `lively`, `scripts/e2e/scene-crash.sh`, the sentence in `PRIVACY.md` and T57's brief stay as they are. The sentence is true: the trial writes that note.
- R-166 to R-169 keep their " · T57", and the paragraph in `docs/SPEC.md` that explains such ends stays. So the spec says by itself that they don't hold yet.
- ADR-077 and ADR-078 stay free. `README.md`, `CHANGELOG.md`, `docs/STORE.md` and `docs/DEMO.md` don't mention 3D.
- `docs/ROADMAP.md`, under "Redesign for 1.0", as an open item: "3D trial ready, waiting for a phone (T17, T57)." T57 then writes its own documents.

**Third commit: the documents**

Collect first. Every brief has a part "Documents:", and every pull request of T01 to T59 may have more:

    grep -A14 "^Documents:" docs/plan/tasks/*.md
    gh pr list --state merged --limit 100 --json number,title,body

The lists below are what was known when this brief was written. Where a brief or a pull request says something else, it counts, because it is newer. In your own pull request put one line for each of the 59 tasks: taken in, or nothing to do.

13. `README.md`
    - First sentence: "only dismiss by completing real-world challenges" stays, and below it (Q-18): "Android always lets you force-stop or uninstall an app, and no alarm app can prevent that. If the phone is switched off, the alarm rings after the next start." "OCR" becomes "Scan text".
    - "First launch": "Set it up", then the page "What your alarm needs", which asks for each permission with its reason; "Test my alarm" is on the list until it has worked once, and always in the settings. "battery optimisation" goes.
    - Setup table, rows 7 and 8: the same words. In place of "no exact-alarm banner on the alarm list": no card about a problem above the list.
    - The test build is called "Ultimate Alarm (test)", has the id `com.ultimatealarm.app.debug` and stands beside the real app (T09).
    - "Everyday commands" (Q-35): `./gradlew ciChecks` in place of the long line, and one sentence: script tests, APK size and the emulator runs come on top (`.github/workflows/`, and `scripts/emulator-ci.sh` for one emulator).
14. `CLAUDE.md`: T09 has the commands. Under "Architecture": `ui/look/` (colour sets, type, shapes, words, shared parts, digits), `wake/`, and that a page is a plain function with values plus a route that holds the view model. Under "Rules": colours only in `LookSets.kt`, texts only in `strings_*.xml` in American English, a page needs pictures in `ScreensTest`.
15. `CHANGELOG.md`, under 1.0.0, new part "Redesign (docs/plan/plan.md)", one line each:
    - Look: every page in the new look, in three colour sets, light and dark, on small, turned, unfolded and large screens and with 200 % text.
    - T02, T08, T19, T36, T44, T59: "If the app crashes while an alarm rings, the alarm sounds again within seconds, however often it happens."; a second alarm clock stands 90 s behind every ring; the ring after this one is set even if the alarms can't be read; "After a restart, alarms ring every day, even if the phone is never unlocked."; an alarm that couldn't ring is made up for or named; if the file with the alarms is damaged, they come back and ring with Math.
    - T03: "An alarm you save is set even if you leave the app in that second." "If saving fails, the app says so, keeps what you entered and goes on trying."
    - T06: "One damaged alarm no longer stops all the others, and it still rings itself, with Math."
    - T10: "A phone that lies still can no longer end its own alarm with Color Hunt or Scan text." "Walking no longer counts as squats."
    - T12, T45: the sound starts low, never jumps and goes on if its file fails; music pauses, and an alarm during a call is heard; gentle wake has a sound of its own.
    - T20, T53: "A skipped alarm stays skipped when you travel to another time zone." "A deleted alarm can be brought back." "The list shows a running nap, a missed alarm, and when a saved alarm rings."
    - T22, T24: "Turning the phone while an alarm rings no longer restarts Math, Memory or Type a phrase." "Turning the phone no longer throws away what you entered for an alarm." "A skipped day stays skipped when you change only the name or the sound."
    - T28, T51: switching off a snoozed alarm asks for its challenge; before the first unlock the button says "Unlock to snooze".
    - T29, T37: "Are you up?" is a full screen with a sound of its own, in a notification type of its own. T56: the ringing screen comes back when it was left, and the notification types have new names.
    - T30, T31: "Math shows right and wrong at the answer itself, and its sums and keys run from left to right in every language." "Type a phrase has 64 sentences and ends with the last right letter. Memory shows all nine tiles in every position."
    - T32: the emergency stop opens in the challenge's place and says what it does. T38: "Activity and Shake show how many are left in numbers you can read across the room, keep them when the phone turns, and ignore touches in a pocket." T50: the widget and the tile say the day as well, and the widget has the chosen colours.
    - T54: "Snooze, sound, gentle wake, wake-up check and replacement each have one line in the editor that says what is set."
    - T41, T46: "The editor says when the alarm will ring, and asks before it throws changes away." "A mistyped time can't be saved any more." "A new alarm rings once unless you choose days." "The editor explains each challenge, says whether it gets you up, and what Easy, Normal and Hard mean." "The number of steps follows the difficulty again when you want it to."
    - T47: a label or code is scanned twice before it is used. T48: the bedtime reminder comes to the minute, and only the first alarm of a morning counts. T49: "Loading a file says what was added, what was already here and what couldn't be read, and asks before it changes an alarm." T55: the sunrise shows the time and the alarm, and ends with "I’m up".
    - T09: test builds stand beside the real app.
    - New part "Ringing screen", Q-37: "The sum and other texts on the ringing screen were black on a dark ground and couldn't be read." In "Added": "OCR" becomes "Scan text", "pre-alarm" "gentle wake", "emergency escape" "emergency stop", "JSON backup/restore" "alarms and settings in a file". "the result card shows ΔE" goes.
16. `docs/ROADMAP.md`
    - Session 4 is ticked. Session 5 stays open. "59 tasks in 10 waves" in the line on Session 3 stays true; the tasks that were dropped, if any, are named behind it. Phase lines are history and stay.
    - "Emulator playtest fixes": the fix is held by `RingingScreenBehaviourTest.theSumIsReadable`. `RingingThemeTest` only held it from T16 on, and is gone.
    - New names of tests: `CameraPreviewBoundsTest` (T26 says which test took its place), `ChallengeScreenshotTest.memory` is in `MemoryScreenshotTest`.
    - "Real-device demo" in each phase: one line under "Needs a human" in their place: "One visit with a borrowed phone: `docs/DEMO.md`, with the list 'For the borrowed phone' in `docs/plan/plan.md`." The other three lines there stay: key and tag, the README on a clean machine, real traces.
    - A-11: "the order of the redesign is the plan", with its path.
17. `docs/SPEC.md`
    - Read each row that ends with a task against the app, and take the end off. With all ends gone the paragraph "A row that ends with a task …" goes as well. If the app doesn't do what a row says, leave the row as it is, and name it in the pull request and under "Found on the way". The second review decides about it.
    - R-207: "OCR with spoken feedback" is "Scan text with spoken feedback". The architecture part at the top: "escape logic" is "emergency stop", "pre-alarm" "gentle wake".
    - A sentence below the table with R-206 (Q-18): "Force stop, uninstalling and switching the phone off end every alarm. Android allows them, and no app can prevent it. After the next start the alarm rings (R-122)."
    - R-170: only if T51 found an Android version on which the page for the PIN doesn't open over the ringing screen, that exception. R-601 and R-603 are right since T09 (Q-44).
18. `docs/DECISIONS.md`
    - Text from pull requests: ADR-075 "M PLUS Rounded 1c in the app" (T04), ADR-076 "The picture stands still while the app asks" (T47), ADR-077 or ADR-078 as above. They come after ADR-074 in the order of their numbers.
    - Results of measurements, one short paragraph each: ADR-038 (T02, four Android versions), ADR-067 (T44), ADR-068 (T45, the call), ADR-074 (T56's table), the last paragraph of ADR-033 (Q-17, T56), ADR-072 (T51, an exception if there is one).
    - "Changed by": ADR-021 "T51: Scan text and QR / barcode offer the replacement after two minutes", ADR-025 "T51: voice control counts as well", ADR-026 "T39: the result card shows no ΔE". ADR-033 names `ColorHuntUi` and `CameraPreviewBoundsTest`: the new names in brackets.
    - Headings: ADR-002 "(Kotlin 2.5 since ADR-031)"; ADR-007 "(amended by ADR-031 and ADR-044)". Between ADR-031 and ADR-033 one line: "ADR-032 was never used."
    - The sentence at the top, "Where the status names a task, the decision stands and the code follows with that task", becomes "The task a status names is the one that built it", except for T57 while it is open.
19. `docs/STRINGS.md`, new from top to bottom, short:
    - English only, American spelling (U-138). Where texts live: one `strings_*.xml` for each page or part, a table made from `ls app/src/main/res/values`. No text in the code, held by `HardcodedTextTest`. No budget any more.
    - One name for each feature (U-137), from `strings_words.xml`: Gentle wake (the notification of it says "Gentle wake-up"), Sunrise screen, Wake-up check (its question is "Are you up?"), Emergency stop, Replacement challenge, Scan text ("Find a word", "My own label"), Bedtime reminder, Nap timer, Statistics, Permissions and battery, Test my alarm.
    - 12 or 24 hours and the order of day and month follow the phone, everything else is English on every phone (T07, T09, R-507). `supportsRtl` is off until there is a translation (ADR-053); the old line says the opposite.
    - In `:domain`, in English: the sentences of Type a phrase and the names of colours. Before a translation, colours need a key of their own.
    - Log lines and the trace recorder stay English.
    - Order of work for a second language: the ringing path; setup and permissions; list and editor; settings, statistics, nap; then `_one` and `_many` become `<plurals>`, `localeFilters` in `app/build.gradle.kts` and `inEnglish()` go, `supportsRtl` is on again.
20. `docs/DEMO.md` and the list `NAMES` in `scripts/screenshot.sh`, always both, because `scripts/screenshot.sh --check` compares them. Take every word in bold from the app, not from here:
    | Section | What has changed |
    |---|---|
    | Prerequisites, test alarm | "Set it up", then the page with the permissions; the button at the bottom of both has the tag `setup_next` (T42). The card about a problem has other words, and "Missing:" is gone (T11, T33). A new alarm has no days. Days, challenge, difficulty and "Replacement challenge" as in T41, T46 and T54. |
    | Every ring | 30 % while you work, back up within 4 s (T12); leaving the screen brings it back (T56); after the end "You’re up" (T52) |
    | 1 to 4 Color Hunt | New words (T39). It begins with a touch or with picking the phone up (T10). On Hard the start is the first lit picture. No flashlight button without a flash (T26). The result card shows no ΔE. |
    | 5 to 7 Scan text, QR / barcode | Registered by scanning twice (T47). "Hold still", "Got it: …", and "Do Math instead" after two minutes (T40). Q-38: "Seeing: …" is no longer shown, and nobody needs TalkBack for it. |
    | 8 to 11 Activity, Shake | Steps with − and + in place of the slider (T46); the number can be read from two metres, touches in a pocket do nothing, and "Harder!" comes when the phone is shaken too softly (T38) |
    | 12 to 14 Math, Type a phrase, Memory | No minus key, ✓ sends (T30). A phrase ends with its last right letter (T31). |
    | 17 Snooze | Switching off a snoozed alarm asks for its challenge (T28). "2 left, solve first" (T51). |
    | 18 Gentle wake | Its name, its own sound, "Stop the soft sound" (T45); the sunrise with time and "I’m up" (T55) |
    | 19 "Are you up?" | A full screen with a countdown (T37) |
    | 20 Emergency stop | New words, in the challenge's place and not in a window (T32); in the statistics "emergency stop" |
    | 21, 22 | The note says what was replaced and why (T43). Q-38: with TalkBack "Match N %" is spoken, and 55 % is enough. |
    | 23 Restart | "Unlock to snooze" (T51); leave the phone locked for a second day (T36) |
    | 25 File | "Save to a file", "Load from a file", and the question about alarms that differ (T34, T49) |
    | 26 Statistics | A page without tiles (T35) |
    | 27, new: what only a real phone shows | Points 2 to 7 under "For the borrowed phone" in `docs/plan/plan.md`, each with what to do and what has to happen. No pictures. |

    New names: `00-onboarding-permissions` is `00-setup`; `05-ocr-register-text`, `05-ocr-registered-scan`, `06-ocr-word-hunt` are `05-scan-text-register`, `05-scan-text-label`, `06-scan-text-word`; `18-pre-alarm-notification` is `18-gentle-wake`; `20-escape-…` is `20-emergency-…`; `25-backup-export`, `25-backup-import` are `25-file-save`, `25-file-load`. The third group of slots in `docs/STORE.md` uses one of them.
21. `docs/STORE.md`: T34 has changed some sentences, T51 allows "voice control" under "Accessible". Here: "walk 40 steps" is 60; "word hunt: find a given word" is "find a word that fits"; "backup challenge" is "replacement challenge"; "Pre-alarm" is "Gentle wake"; "emergency escape" is "emergency stop", "logged in your stats" is "counted in your statistics"; "analysed" is "analyzed"; "JSON backup" is "alarms in a file". The slot for statistics may take `app/src/test/screenshots/statistics_dark.png` until there is a picture from a phone. The full description stays below 4,000 characters, the short one at 80 or fewer.
    - What is declared to Google Play about the full-screen permission has to be true, here and in `docs/PLAY_POLICY.md`. Since T37 it also opens the question "Are you up?".
    - `docs/PLAY_POLICY.md`, "Full-screen intent": "configured with a pre-alarm" becomes "set up with a gentle wake", and after that sentence: "It also opens the question "Are you up?" some minutes after an alarm the user set it for. Without an answer the alarm rings again, so it is part of the alarm too." "Used only to show the ringing alarm" becomes "Used only for the alarm: to show it ringing".
    - `docs/STORE.md`, row `USE_FULL_SCREEN_INTENT`: "Shows the ringing alarm over the lock screen, and two screens that belong to it if the user set them for that alarm: the sunrise before it and the question "Are you up?" after it." Row `POST_NOTIFICATIONS`: "pre-alarm" is "gentle wake", and what else `strings_notifications.xml` names (T56) is added.
22. `docs/TRACES.md` (Q-38): ten synthetic files, not nine. Count with `ls domain/src/test/resources/traces`.
23. `docs/prompts/1-review.md`: the one place that names `ColorHuntUi.kt`. The second review works with it.
24. `app/src/main/res/raw/licences.txt`: if `gentle_wake.wav` (T45) or the sound of "Are you up?" (T29) isn't made for the app alone, its source and licence stand there.

Provides: nothing for another task. What stays for whoever comes later: `ScreensTest` with its list of pages, `ScreenRig()` that checks accessibility by default, and `HardcodedTextTest` without a budget.

Leave alone:
- Everything an alarm needs to ring: `scheduling/`, the service, the player, stored data. Of `ring/` only the one line in step 6.
- Words in the app, except what `oneNameAndOneSpelling` finds. The design has settled them.
- `app/build.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `.github/workflows/`, `app/apk-size.txt`. T09 has done what there was to do.
- `docs/design/`, `docs/review/`, `docs/plan/plan.md`, every other brief.

Tests first:

`ScreensTest.kt` (Q-01, Q-07), a plain JUnit test that reads files, as `HardcodedTextTest` does. Its table has one line for each page: function, name of its usual picture, name of the picture when it is empty (or none), shapes.

| Function | Usual | Empty or first | Shapes |
|---|---|---|---|
| `ListScreen` | `list_light` | `list_empty_light` | all five |
| `SnoozedQuestion` | `list_question_light` | | phone, small |
| `WelcomeScreen`, `SetupScreen` | `setup_welcome`, `setup_missing` | | all five |
| `EditScreen` | `edit_work` | `edit_new` | all five |
| `ChallengeSheet` | the one of `ChallengeSectionScreenshotTest` (T46) | | phone, turned, small |
| `RegisterScreen` | the one of `RegisterScreenshotTest` (T47) | | all five |
| `NapSheet` | `nap_light` | | all five |
| `SettingsPage`, `ColorsPage` | `settings_list`, `settings_colors` | | all five |
| `TextPage` | `settings_privacy_light` | | phone, small |
| `StatsScreen` | `statistics_dark` | `statistics_empty` | all five |
| `RingingRoot` | `math_start` | | all five |
| `OverScreen` | the one of `OverScreenshotTest` (T52) | | all five |
| `WakeCheckScreen`, `SunriseScreen` | `wake_check`, `sunrise_middle` | | all five |

- `noPageIsMissing`: every `@Composable fun` under `ui/` and `wake/` in `app/src/main/kotlin` that isn't private and whose name ends in Screen, Page, Sheet, Root or Question is in the table or in the list `PARTS` (`LookPage`, `LookSheet`, others with a reason). And every name in the table exists. Broken by: one line taken out of the table.
- `everyPageHasItsPictures`: `app/src/test/screenshots/<name>.png` and `<name>_<suffix>.png` exist for the shapes of its line, and the name stands in quotation marks in a file under `app/src/test/kotlin`, so a picture without a test doesn't count. The empty one has to exist in the phone's shape. Fails at first wherever a task left a shape out.
- `everyChallengeHasItsPictures`: `math_start`, `phrase_start`, `memory_watch`, `hunt_start` (T39), `scan_word` (T40), `activity_squats` and `shake_harder` (T38) in all five shapes, `scan_code` (T40) in phone, turned and small. `scan_code` exists only upright before, so the other two are added here, in `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ScanScreenshotTest.kt`.
- What the pages do when they are tapped is in their own classes and not repeated here.

`HardcodedTextTest.kt` (Q-40)
- `noTextIsWrittenInTheCode`: all `.kt` under `src/main/kotlin`, comments taken out first. In each string literal take out `${…}` and `$name`; then it is a text if `(^|[^A-Za-z$])[A-Z][a-z]|[a-z]{2,}[.,!?:]? [A-Za-z]` is found. Not looked at: lines with `LocalLog.`, `Log.`, `error(`, `check(`, `checkNotNull(`, `require(`, `requireNotNull(`, `throw `, `Regex(`, `const val`, and lines that begin with `@`. A short list `EXCEPTIONS` holds file, literal and reason. On `main` at f8c8e10 this finds 218 texts where the old test counted 95, and none outside `ui/`, `core/` and `wake/`.
- `findsWhatItShould`: finds `Text("Save")`, `Section("Repeat")`, `if (new) "New alarm" else "Edit alarm"`; doesn't find `"ring_snooze"`, `"HH:mm"`, `"%1$s"`, `LocalLog.i("RING", "started at once")`. Fails with the old pattern.
- `timesComeFromOnePlace` (U-21, U-127): `ofPattern("HH:mm` and `ofPattern("h:mm` stand in no file under `src/main/kotlin`, except `Times.kt` if it needs them.
- `oneNameAndOneSpelling` (U-137, U-138): in all texts of `src/main/res/values/strings*.xml` and all literals of `../domain/src/main/kotlin/com/ultimatealarm/domain/color/Palette.kt` nobody finds, whatever the capitals: `colour`, `\bgrey`, `optimis`, `analys(e|ed)\b`, `pre-alarm`, `wake-up light`, `\bescape`, `\bOCR\b`, `backup challenge`, `word hunt`, `your stats`. Put "Light grey" back once to see it fail.

`BaselineProfileTest.kt` (Q-42): `theStartAndRingPathsAreCovered` asks for these too, each loaded with `Class.forName`, so that a new name is noticed: `ring.RingingActivity`, `ui.ringing.RingingRootKt`, `ui.ringing.RingingScreenKt`, `ui.challenge.MathTaskKt`, `ui.look.LookThemeKt`, `ui.look.digits.DigitsKt`, `ui.main.ListScreenKt`, and with "3D: yes" one class of `ui.look.scene`. Broken by: the two lines with `ui/ringing/**` taken out of `baseline-prof.txt`. Today's test passes with them gone, which is the fault.

`ColorLiteralTest.kt` (A-05): the list becomes `LookSets.kt`; `CameraParts.kt` (a light and a dark line on any picture); `SunriseScreen.kt` (black or white on a calculated sky); `PlainRingingActivity.kt` (has nothing of the look on purpose). New `everyExceptionIsNeeded`: each name exists and has at least one hit, otherwise it goes from the list. Fails with today's longer list.

`theSumIsReadable` (Q-12, R-207): passes before and after the theme is deleted, so it is a guard for that. Broken by: `LookTheme` taken out of `RingingRoot`.

Check by hand:
1. Old pictures. Once all tests are green: delete every file in `app/src/test/screenshots/`, run `./gradlew :app:recordRoborazziDebug` (this one time, not with `--tests`), then `git status`. A file that is gone belongs to no test: leave it deleted. A file that changed is a fault: find out why before anything else. A few pictures may differ between two machines only if they already did on `main`.
2. The real release code: `./gradlew :app:assembleRelease -PsignForTesting=true`, on an emulator with Android 17 and on one with Android 8. `docs/prompts/5-second-review.md`, "Step 1", has the `avdmanager` line that makes the second one. Set a PIN, screen dark, let an alarm ring with one wrong and three right answers. Until the last right answer `adb shell dumpsys audio` has a line with `state:started` and `USAGE_ALARM`, which Android 8 writes as `usage=4`, and with `mutedState:none` where Android names it. Afterwards it has none. Snooze once.
3. Start and smoothness, on the same build with Android 17, as in the table at the end of `docs/review/findings.md`: median of five cold starts (142 ms then), and the frames of a ring with three sums (99 % within 19 ms then). Put both beside the old numbers in the pull request. Twice as slow or more: tell the owner, don't repair it here.
4. V-18: go through the table "Motion" in `docs/design/spec.md`, 23 rows. For each, the test or the recording in a merged pull request that shows it, and the same with "Remove animations" on. The list goes into the pull request. A row without anything is looked at now. For the last one, "Scanned, and it can't be used", the page that registers has to call `rememberFeedback().reject()` (T14, T47). If nothing does, add it there. An emulator doesn't vibrate; `adb shell dumpsys vibrator_manager` lists what was asked for.
5. The guide: with an emulator go through `docs/DEMO.md` from the first step, as far as it needs no camera and no body. Every word in bold is on the screen exactly so.
6. The trace recorder opens with the command in `docs/TRACES.md`, light and dark, and every text can be read.
7. `README.md`: every command in "Everyday commands" runs.
- Camera, real light, steps, sound and heat can't be checked here. That is the final demo on a borrowed phone, point 8 under "For the borrowed phone" in `docs/plan/plan.md`.

What the owner has to do: nothing before this is merged. Afterwards the second review (`docs/prompts/5-second-review.md`), then the demo, the key and the tag.

Documents: all of them are above, and this brief.

Done when:
- `grep -rnE "UltimateAlarmTheme|RingingTheme|OldPlate|ui\.theme|ui\.main\.Format" app/src` finds nothing, and the loop in step 10 prints nothing.
- No picture changed except those the pull request shows and explains. Check 1 was done.
- No test says `checkAccessibility = false` without a reason beside it, and `whole` is gone from the rig.
- Every test named above was seen failing in the way it says.
- The full check, `scripts/screenshot.sh --check` and `scripts/emulator-ci.sh --plan` pass.
- `grep -nE "· T[0-9]+(, T[0-9]+)* \|$" docs/SPEC.md` finds nothing but the rows the pull request names because the app doesn't do what they say, and R-166 to R-169 with "3D: no phone yet".
- `grep -rnE "ColorHuntUi|CameraPreviewBoundsTest|RingingThemeTest|ChallengeScreenshotTest|PermissionsScreen|ScanChallenges|MotionChallenges|ClassicChallenges" README.md CLAUDE.md docs/*.md docs/prompts` finds only sentences that say what took their place.
- The pull request has one line for each of the 59 tasks, the list of check 4 and the numbers of check 3.
- What the documents say about 3D is the one of the three cases that is true.

Found on the way: (filled in by the builder)
