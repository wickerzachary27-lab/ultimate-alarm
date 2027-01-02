# T34 Settings in the new look, with the three colour sets

Status: open · Wave: 5 · Depends on: T04, T07, T09, T11, T13, T14, T15, T18, T23 · Size: large

Goal: You can choose Daybreak, Graphite or Cobalt, and the whole app, also the ringing screen, changes at once. Whoever reads the privacy
text learns everything the app keeps, and what the phone's own backup may copy.

Answers:
- A-06 (the choice; storing it came with T18), E-66, Q-06, Q-09, Q-10, Q-28, U-103.
- E-05, the sentence in the store text only (the warning is T11's).
- Partly: U-49 (T48 adds when the reminder comes), U-128 and U-14 (this page; other pages are their own tasks'), U-64 (this page at 200 %), Q-18 (`docs/STORE.md`; the sentence in `README.md` is T58's).
- R-511, R-512, and R-500, R-503 as they are today.

Design:
- `docs/design/spec.md`: "Settings." in "Registering, first launch, permissions, nap, statistics, settings".
- `docs/design/assets/code/screens-home.js`, `UA.screens.settings` and `UA.screens.colors`; `look.css`, lines with `.sets`. 1 px there is 1 dp.
- Pictures in `docs/design/screens/`: `settings-colors-dark.png`, `settings-colors-light.png`, `settings-dark.png`, `settings-light.png`, `settings-light-end.png`, `settings-bedtime-light.png`, `turned-settings-colors-light.png`,
  `without-3d-settings-colors-light.png`, `large-text-small-phone-settings-colors-light.png`, `large-text-small-phone-settings-light.png`.

Decided here:
- **Each section is one file and asks for its own view model.** T48, T49, T50 and T52 each change one section in the same wave. If `SettingsPage` handed values down, they would all change that file.
- **Colors, the privacy text and the licenses are places inside the settings, not destinations of AppNav.** AppNav belongs to other tasks. Back goes to the list of settings first.
- (seen) "Private by design" is a row with an arrow that opens the whole privacy text. In the picture it is plain text, but U-103 wants the text inside the app, and a sixth row with the same subject would be one too many.
- (seen) The version is shown as built, "Version 1.0.0", because that is what someone has to name when they report a problem.
- (seen) A section answers in place, with a line below its row, not with a short message that goes away after 6 s: the sentences about a file are long, and that the alarm rings in 10 seconds has to be seen.
- (seen) After a tap on "Test my alarm" it says "Lock your phone now, the alarm rings in 10 seconds", because only on a locked phone does the test show what the morning will be like. The list shows the same sentence from then on.
- (seen) "Test my alarm" doesn't start a test that can't ring. It says why, in T11's words.
- (seen) Sleep goes in steps of 15 minutes with − and +, as in the picture. The setting is stored with each step, and all alarms are set again once, half a second after the last step (E-66).
- **`PRIVACY.md` and the text in the app are the same file, byte for byte.** So `PRIVACY.md` uses only three marks that the page knows: `# `, `## ` and `- `. Nothing bold, no links with a name, because the page would show the marks.
- **The privacy text already describes what tasks up to T56 add.** Nothing is published before 1.0, and a text that is right only for one wave helps nobody. Whoever lets the app keep or read something that isn't in it changes both files in the same commit.
- **The notices of ML Kit's own parts are in the app.** ML Kit brings about 200 open-source parts, and their licences ask that the notices travel along. Android Studio's ready-made page for that was turned down: it is one more library, in Android's old look.

Change:

1. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/SettingsPage.kt` (new)
   - `LookPage(title = words_settings, onBack)` (T14), one column. It only stacks the sections: colors, bedtime, permissions, test; then `SectionHeading(settings_file_heading)` and file; then `SectionHeading(settings_about_heading)` and about. Headings have 26 dp above and
     4 below, rows `Look.sizes.margin` at the sides, a `RowLine` between two rows.
   - `place` decides what is drawn: the list, `ColorsPage`, or `TextPage`. `BackHandler(enabled = place != LIST) { onPlace(LIST) }`, and the back arrow does the same. Keep the list's `rememberScrollState()` above the `when`, or the list
     jumps to the top on the way back.
   - The row "Permissions and battery" (`icon_battery`): `PermissionsSection(onOpen)` counts `Permissions.missing(context)` (T11) in a `LifecycleResumeEffect`, so it is right after coming back from Android's settings; `PermissionsSection(missing: Int, onOpen)` draws a
     `LinkRow` with `missingForAlarms(res, missing)`, or `settings_permissions_ok` for 0. With something missing, `icon_warn` in `Look.colors.error` stands before the arrow (silent, because the words say it).
2. `ColorsSection.kt` (new, same folder)
   - The row: `LinkRow(settings_colors, icon_sun, detail = name of the set, end = { three dots })`. Dots: 28 dp circles, each 8 dp over the one before, colours `LookSets.colors(set, RINGING).ground`, `LookSets.colors(set, DARK).digits.flat`, `LookSets.colors(set, RINGING).pad`; around
     each 2 dp in the page's `ground`, and a 2 dp line in `edge` inside. They are silent.
   - `ColorsPage`: `LookPage(title = settings_colors, onBack, stage = { Digits(rememberDigits(Times.at(LocalTime.of(6, 30)).digits, CrowdPose.ASLEEP), it) })`, `spoken` null. With `Look.window.bigText` pass `least = 560`. `LookPage` puts the stage on the left when turned.
   - Three cards in the order Daybreak, Graphite, Cobalt, equal widths, 12 dp apart; with `bigText` one below the other, 26 dp apart, 20 dp from the digits. A card is three strips, each 62 dp high, in corners of 22 dp: DARK, LIGHT, RINGING, each with its `ground` and "6:30" in its
     `digits.flat`, ExtraBold, 30 dp whatever the text size, no screen-reader text: it is a picture. Each strip takes its colours from `LookSets.colors(set, ground)`; no `LookTheme` is needed for two values. Outline 2 dp `edge`; the picked card has 3 dp of `ground` and then 4 dp of `ink` around it.
     Below, at least 36 dp high and centred: the name in `text16Bold`, before it `icon_check` (22 dp) on the picked one.
   - Row or column: `Modifier.selectableGroup()` with `contentDescription` = `settings_colors`; a card: `lookTap(role = Role.RadioButton)` (T13) with `semantics { selected = … }` and the name as its text; no `selectable(…)` on top, or one card has two nodes to tap. TalkBack then says "Graphite, 2 of 3" by itself. A tap on another set vibrates with `rememberFeedback().tick()`; a
     tap on the picked one does nothing.
   - Below the cards, 12 dp away: `settings_colors_about` in `quiet`.
   - `ColorsViewModel.pick` calls `SettingsStore.chooseLook(set)` (T18) and nothing else. `ChosenLookTheme` listens to the store, so page, bars and, if one is open, the ringing screen follow in the next frame.
3. `BedtimeSection.kt` (new): `SwitchRow(words_bedtime, icon_bell, detail = settings_bedtime_about)`. While it is on, below it `StepsRow(name = settings_sleep, text = settings_sleep_value with Durations.of, value = sleepMinutes, range = BedtimePlanner.MIN_SLEEP_MINUTES..MAX_SLEEP_MINUTES, step = 15)`, 4 dp above and 16 below.
   `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/BedtimeViewModel.kt`, `change`:

       store the setting; waiting?.cancel()
       waiting = appScope.launch { delay(500); appScope.keepGoing("RESCHEDULE_FAIL") { coordinator.rescheduleAll("bedtime") } }

   Only the waiting can be cancelled, never a reschedule that has begun (T03). It runs in the AppScope, so leaving the page right after a tap loses nothing. If the process ends within the half second, the next start of the app sets everything again from the stored value, as today.
4. `FileSection.kt` (new): two `LinkRow`s with `icon_file`. A tap opens Android's file picker with `CreateDocument("application/json")` and `vm.suggestedName`, or `OpenDocument` with today's three types (`application/json`, `text/plain`, `application/octet-stream`), and hands the address to
   `FileViewModel.save` or `.load` (T23). `vm.message` stands below as `text16Bold` with `LiveRegionMode.Polite`, 14 dp above and 16 below. A tap on either row calls `vm.messageShown()` first; otherwise the message stays until the page is left. Its words are today's (T49 changes them). A second tap while the picker opens does nothing: a flag in `rememberSaveable`, cleared with the picker's answer, also when nothing was chosen.
5. `TestSection.kt` (new): `LinkRow(words_test_alarm, icon_play, detail = settings_test_about)`. A tap asks `internal fun whyNoTest(context: Context): String?` (same file): title and text, joined by ". ", of the first of `Health.problems(Phone.of(context))` (T11) that `canNotRing`, or null. The tap goes through `internal fun startTest(context: Context, start: () -> Unit): String?` (same file), the only place that starts a test: it returns that sentence, or calls `start` and returns null. If there is one, it stands below the row in `error` with `icon_warn`, and nothing is started. Otherwise `vm.testAlarm()`, and
   `test_alarm_scheduled` stands there for 10 s. In `app/src/main/res/values/strings.xml` that text becomes "Lock your phone now, the alarm rings in 10 seconds"; nothing else changes in that file. Keep the moment of the tap in `rememberSaveable`, so that a turned phone shows the line for the rest of the 10 s. A second tap moves the same test alarm to 10 s from then, and the line with it.
6. `AboutSection.kt` (new)
   - `LinkRow(settings_private, detail = settings_private_about)`, `LinkRow(settings_licenses, icon_hint)`, `LinkRow(settings_report, icon_ask, detail = settings_report_about)`, then `settings_version` in `quiet`, 16 dp above and 24 below.
   - "Report a problem": `Intent(ACTION_VIEW, settings_report_address)`. Nothing about the phone or the alarms goes along. Without a browser (`ActivityNotFoundException`) `settings_report_none` with the address stands below the row.
   - `TextPage(title, texts: List<Int>, onBack)`: `LookPage(scroll = null)` with a `LazyColumn`, because one `Text` with the licences would stand still for seconds. The texts are read with `Dispatchers.IO` in `produceState`. `internal fun textBlocks(text: String): List<TextBlock>` and `internal data class TextBlock(val kind: Kind, val text: String) { enum class Kind
     { HEADING, ITEM, TEXT } }`: an empty line ends a block, a line with `- ` begins one, and the other lines of a block are joined with a space; `# ` is left out because the bar has the title; `## ` is a `GroupHeading`, an item has "•" before it.
   - Privacy: `R.raw.privacy`. Licenses: `R.raw.licences`, `R.raw.licence_mplus` (T04), `R.raw.licences_mlkit`, in this order.
7. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/SettingsRoute.kt`: `SettingsRoute(leave: Leave, onPermissions: () -> Unit)`, the parameters `bedtime` and `file` (T23) go. `place` in `rememberSaveable`, `ChosenLookTheme { SettingsPage(…) }` in place of `UltimateAlarmTheme`. Delete `app/src/main/kotlin/com/ultimatealarm/app/ui/extras/SettingsScreen.kt`.
8. `app/src/main/res/values/strings_settings.xml` (new). Names of features come from `strings_words.xml` (T07).

   | Name | Text |
   |---|---|
   | `settings_colors` | "Colors" |
   | `settings_daybreak`, `settings_graphite`, `settings_cobalt` | "Daybreak", "Graphite", "Cobalt" |
   | `settings_colors_about` | "From top to bottom: dark, light, ringing. Dark or light follows your phone." |
   | `settings_bedtime_about` | "15 min before it’s time to sleep" |
   | `settings_sleep`, `settings_sleep_value` | "Sleep", "Sleep %1$s" |
   | `settings_permissions_ok` | "Everything your alarms need is allowed" |
   | `settings_permissions_one`, `settings_permissions_many` | "1 thing is missing for your alarms.", "%1$s things are missing for your alarms." |
   | `settings_test_about` | "Rings 10 seconds later. Lock your phone first" |
   | `settings_file_heading` | "Your alarms as a file" |
   | `settings_file_save`, `settings_file_save_about` | "Save to a file", "For a new phone" |
   | `settings_file_load`, `settings_file_load_about` | "Load from a file", "Adds alarms, removes none" |
   | `settings_about_heading` | "About" |
   | `settings_private`, `settings_private_about` | "Private by design", "The app has no internet access. Your phone’s own backup may include your alarms and history." |
   | `settings_licenses` | "Open-source licenses" |
   | `settings_report`, `settings_report_about` | "Report a problem", "Opens the project page in your browser" |
   | `settings_report_none` | "No browser found. The address is %1$s" |
   | `settings_report_address` | `translatable="false"`: the repository's address and `/issues` (see 9) |
   | `settings_version` | "Version %1$s" |
   | `settings_privacy_title` | "Privacy" |

9. `PRIVACY.md` and `app/src/main/res/raw/privacy.txt` (new), both with exactly this text, wrapped at 100 characters. `ADDRESS` stands for the repository's address as it is in `docs/STORE.md`, row "Privacy policy URL", up to `ultimate-alarm`.

       # Privacy policy of Ultimate Alarm

       For version 1.0 and later.

       Ultimate Alarm has no internet access. It doesn't ask Android for it, so it can't send anything anywhere. There are
       no accounts, no ads and no statistics for the makers. What you read here stays on your phone, unless Android's own
       backup copies it or you save a file yourself.

       ## What the app keeps

       - Your alarms: time, days, name, sound, volume, snooze, gentle wake, "Are you up?" and the challenge with its
         settings. If you register a text or a code for a challenge, the app keeps it in readable form.
       - Your history: when an alarm rang, when and how it was stopped, how long the challenge took, which challenges it
         had, failed tries, snoozes, and whether you answered "Are you up?". For Color Hunt also the color you had to find,
         the color you showed and how well they matched. Deleting an alarm doesn't delete its history.
       - Your settings: bedtime reminder, hours of sleep, usual bedtime and colors.

       ## What the app keeps so that alarms still ring after a restart or a crash

       After a restart, Android locks your alarms away until you unlock the phone for the first time. So that they ring
       before that, the app keeps some things in a place that can be read before you unlock. None of this is in a backup.

       - For each alarm: time, days, on or off, name, sound, snooze and gentle wake. No challenge, no registered text and
         no code.
       - Which alarms ring next, which one is ringing, waiting or has just ended.
       - The last missed alarm: time, name and reason. From Android 11 on, the app reads Android's own note about why the
         app was ended.
       - The last 20 times Android paused the app.
       - Which colors you chose, whether the setup is done, whether the app had to bring your alarms back after damage,
         whether the test alarm worked, and whether the last 3D picture was closed properly.
       - A log for finding faults: the times of alarms, rings and errors. It holds no names of alarms, no registered text
         or code, and nothing the camera saw. It has two files of 256 KB at most; the oldest entries go first.

       ## Small notes

       These are in no backup either.

       - The last five sentences you were given in Type a phrase, so that they don't repeat. They are the app's own
         sentences. What you type isn't kept.
       - If an alarm had to use another challenge, for example because the camera wasn't allowed: which one, why and when.
       - Which permissions you have refused.

       ## Camera

       The camera runs only while you solve Color Hunt, Scan text or QR / barcode, and while you register a text or a code.
       Each picture is looked at in the phone's memory and dropped at once. Pictures are never saved, logged or sent. Of
       what the camera reads, the app keeps only a text or code that you confirm, and the colors of Color Hunt.

       Text and codes are read by ML Kit, a library by Google that works inside the app. It has a part that counts for
       Google how the library is used. The app has no internet access, so this part can't send anything itself. It may
       leave small files on your phone. They are in no backup.

       ## Sensors and calls

       While an alarm rings, the app uses the movement sensor to notice that you picked up the phone, and to count shakes,
       squats and jumping jacks. The proximity sensor notices that the phone is in a pocket. The step sensor runs only
       while you walk your steps, and only if you allowed "Physical activity". Readings aren't kept.

       While an alarm rings, the app also asks Android whether you are in a call, so that you hear the alarm. It doesn't
       learn who you are talking to.

       ## What others can see

       - The name of an alarm stands on the alarm screen and in notifications, also on the locked phone, and in the
         widget. Choose names that others may read.
       - Android shows when your next alarm rings, and other apps can ask for that time. They don't get the name.

       ## Backups and new phones

       If backup is switched on in Android's settings, Android may copy your alarms, with their names, registered texts and
       codes, your history, your Color Hunt results and your settings to your Google account, or directly to a new phone.
       Android does this, not the app. You can switch it off in Android's settings. If you install the app again, Android
       may bring these things back.

       ## Files you save

       "Save to a file" writes your alarms and settings to a place you choose, with registered texts and codes in readable
       form. Whoever can open the file can read them. Your history isn't in it.

       ## Deleting

       Uninstalling the app, or clearing its data in Android's settings, deletes everything it keeps on the phone. Backups in
       your Google account and files you saved stay until you delete them there.

       ## Questions

       Open an issue on the project page: ADDRESS/issues. Everybody can read it, so leave out what is private.

   These two files take straight quotation marks, because they are also read as plain text.
10. `app/src/main/res/raw/licences.txt` (new), in the same three marks: first "Ultimate Alarm is open source, under the MIT License." with the text of `LICENSE`; then one line for each group of libraries, name, "Copyright" line and licence; then the full text of the Apache License 2.0 and of the BSD 3-Clause License (CameraX names both). The groups are
    those that `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` lists; today: AndroidX with Compose, CameraX, Glance, Room, Navigation and WorkManager (The Android Open Source Project), Kotlin and kotlinx (JetBrains), Dagger and Hilt (The Dagger Authors), `javax.inject` and `jakarta.inject`, Guava's annotations,
    JSpecify, Firebase components and encoders, Google's data transport (Google), all Apache 2.0; ML Kit and Google Play services under "ML Kit Terms of Service, https://developers.google.com/ml-kit/terms" and "Android Software Development Kit License, https://developer.android.com/studio/terms.html".
11. `scripts/licences-mlkit.py` (new) and what it writes, `app/src/main/res/raw/licences_mlkit.txt` (new, about 1.8 MB, 0.4 MB in the APK). The script takes every `*.aar` below `~/.gradle/caches/modules-2/files-2.1/com.google.mlkit`, reads `third_party_licenses.json` (name, `start`, `length`) and `third_party_licenses.txt` from each,
    joins names that have the same text, and sorts by name. First line: `# ` and the names of the files it read, such as `text-recognition-16.0.1.aar`; then `## ` and the names, and the text. Some of the licence texts have lines of their own that begin with `# ` or `## `; the script takes these marks away, or the page would leave such a line out or make a heading of it. Python's standard library is enough.
12. `docs/PLAY_POLICY.md`. Before the first heading: "What the app keeps, reads and may be copied is listed in `PRIVACY.md`, and only there." Then:
    - Camera: "Used only while a camera challenge runs (Color Hunt, Scan text, QR / barcode) and while a text or a code is registered. Frames are processed in memory on the device and never stored or transmitted. Declared as optional hardware (`required="false"`): without a camera, or without the permission, the replacement
      challenge chosen for the alarm runs, Math by default."
    - Activity recognition: "Used only while the Activity challenge counts steps, to read the step sensor. Squats and jumping jacks use the movement sensor, which needs no permission. Asked for in the setup or when the challenge is chosen, with an explanation, never while an alarm rings. Without it the movement sensor counts the steps."
    - Foreground service, in place of "The service runs only while an alarm rings.": "Two services use it. One plays the alarm and runs only while an alarm rings. The other plays the gentle wake, a soft sound of at most 60 seconds some minutes before the alarm, and only if the person switched it on for that alarm."
    - Data safety, the sentence on the backup: "Android's own backup may copy the alarms with registered texts and codes, the wake-up history, the Color Hunt results and the settings to the user's Google account; the user controls it, and it is not collection by the developer. A restore can bring them back after the app was uninstalled. Logs and
      everything kept for the time before the first unlock are excluded."
13. `docs/STORE.md`
    - "Rings at the exact time through Do Not Disturb, over the lock screen, after a reboot, and with the phone in deep sleep." becomes "Rings at the exact time over the lock screen, after a reboot and with the phone in deep sleep, in silent mode and during Do Not Disturb. If Do Not Disturb is set to block alarms, the app warns you beforehand."
    - "If the app is killed while ringing, it rings again." becomes "If the app crashes while ringing, it rings again. If the phone is switched off, the alarm rings after the next start. Android always lets you force-stop or uninstall an app; no alarm app can prevent that."
    - In the feature list, "Do Not Disturb" becomes "Do Not Disturb unless it blocks alarms".
    - The rows of the permission table for the foreground service, `CAMERA` and `ACTIVITY_RECOGNITION` say the same as 12.
    - Data safety: "Uninstalling or clearing app data deletes everything stored on the device; a copy in the user's own Google backup can come back with a restore." The note for the reviewer gets the sentence on the backup from 12. The description stays below 4,000 characters.

Provides:

Package `com.ultimatealarm.app.ui.main.settings`, for T48 (bedtime), T49 (file), T50 (colors), T52 (test):

```kotlin
enum class SettingsPlace { LIST, COLORS, PRIVACY, LICENSES }
class SettingsSections(                                       // each with its real section as default; only tests pass others
    val colors: @Composable (onOpen: () -> Unit) -> Unit, val bedtime: @Composable () -> Unit,
    val permissions: @Composable (onOpen: () -> Unit) -> Unit, val test: @Composable () -> Unit,
    val file: @Composable () -> Unit, val about: @Composable (onOpen: (SettingsPlace) -> Unit) -> Unit)
@Composable fun SettingsPage(place: SettingsPlace, onPlace: (SettingsPlace) -> Unit, onBack: () -> Unit, onPermissions: () -> Unit,
    sections: SettingsSections = SettingsSections())
@Composable fun ColorsSection(onOpen: () -> Unit, vm: ColorsViewModel = hiltViewModel())
@Composable fun ColorsSection(picked: LookSet, onOpen: () -> Unit)
@Composable fun ColorsPage(picked: LookSet, onPick: (LookSet) -> Unit, onBack: () -> Unit)
@HiltViewModel class ColorsViewModel { val picked: StateFlow<LookSet>; fun pick(set: LookSet) }
@Composable fun BedtimeSection(vm: BedtimeViewModel = hiltViewModel())
@Composable fun BedtimeSection(setting: BedtimeSetting, onChange: (BedtimeSetting) -> Unit)
@Composable fun FileSection(vm: FileViewModel = hiltViewModel())
@Composable fun FileSection(message: String?, onSave: () -> Unit, onLoad: () -> Unit)
@Composable fun TestSection(vm: MainViewModel = hiltViewModel())
@Composable fun TestSection(ringsSoon: Boolean, problem: String?, onTest: () -> Unit)
fun missingForAlarms(res: Resources, missing: Int): String    // in SettingsPage.kt, 1 and more; T42 says the same on its page
```

- The first function of each section asks for its view model and has no other parameter, so a later task never touches `SettingsPage` or `SettingsRoute`. The second has plain values, is the one in the pictures, and may change freely.
- T50 puts the refresh of the widget into `ColorsViewModel.pick`. It must still touch no alarm.
- T48 and T49 put new texts into `strings_bedtime.xml` and `strings_file.xml` and delete here what they replace. T48 adds its tests to `BedtimeViewModelTest.kt`, which exists from here on.
- Files: `PRIVACY.md` = `res/raw/privacy.txt`; `res/raw/licences.txt`, to which whoever adds a library adds a line.

Leave alone:
- How the set is stored, read and passed on, and `AppNav.kt`: T18. `SettingsStore.kt`, `FileViewModel.kt`: no change needed.
- `MainViewModel.kt` and its test: T33 changes them in this wave; `testAlarm()` is called as it is.
- The row "Usual bedtime" in the pictures comes with T48, inside `BedtimeSection`. When the reminder comes, and its notification: T48. What is said about a file, and alarms that differ: T49. The page behind "Permissions and battery": T42.
- The widget's colours: T50. `README.md`, and the store text's other words, pictures and "40 steps": T58.

Tests first. Each class as T07 gives it: `@RunWith(AndroidJUnit4::class)`, `@GraphicsMode(NATIVE)`, `@Config(sdk = [35], application = Application::class)`, `ScreenRig(checkAccessibility = true)` (T09). Stubs first: the sections empty, `pick` and `change` without effect, `textBlocks` returns an empty list, `whyNoTest` null.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/settings/ColorsSectionTest.kt` (new)
- `pickingStoresAndTouchesNoAlarm` (R-511, last sentence): one `setAlarmClock` for tomorrow 06:30 stands in `AlarmManager`. A real `SettingsStore`; `pick(COBALT)`, then `pick(GRAPHITE)`. `lookSet.value` is GRAPHITE, `ChosenLook.current(context)` too, and of `shadowOf(alarmManager).scheduledAlarms` the one with an `alarmClockInfo` is still the same single object. Fails: the set stays
  Daybreak. From T50 on, the second half guards that the widget's refresh arms nothing.
- `theWholePageChangesAtOnce` (same row): `ColorsPage` in `ChosenLookTheme`, with a real `ColorsViewModel`. Before, the page's pixel at 4, 300 is Daybreak's DARK `ground`; a tap on "Graphite", one frame, and it is Graphite's. Fails: nothing to tap.
- `aCardShowsDarkLightAndRinging` (same row): in `captureToImage()` of each card, the pixel 6 dp from the left in the middle of each strip is that set's `ground` for DARK, LIGHT, RINGING: nine colours.
- `oneIsPicked`: three nodes with `Role.RadioButton` in a selectable group, named as in the table; the picked one `assertIsSelected`. A tap on it calls nothing, a tap on another calls `onPick` once.
- `atDoubleSizeAllThreeCanBeReached` (U-64): in `Shape.SMALL` the three cards have the same left edge, and `performScrollTo` reaches "Cobalt" and the sentence below.

`BedtimeViewModelTest.kt` (new, same folder), with T03's `SchedulingRig` and a `CoroutineScope(StandardTestDispatcher(testScheduler))` as the AppScope
- `manyStepsSetTheAlarmsOnce` (E-66): switch on, then 480, 495, 510 with 100 ms between. The store has 510 at once. 499 ms after the last, `rig.changes` is what it was; at 500 ms it is one more, and 10 s later no further. Fails: today each change sets them, and at once.
- `leavingThePageLosesNothing`: `change`, then `ViewModelStore.clear()` after 100 ms; at 500 ms the alarms were set once. Guards that the waiting isn't in `viewModelScope`.

`SettingsScreenshotTest.kt` (from T23)
- First commit: none new; `settings_today`, `settings_today_turned` and `settings_today_small` (T23) are the pictures from before. They go in the second commit.
- New: `settings_list` in `Shape.ALL`, `settings_list_light` and `settings_list_light_end`, `settings_bedtime_light` (on, 8 h), `settings_trouble_light` (2 things missing, a file message, the test that can't ring), `settings_colors` in `Shape.ALL`, `settings_colors_light`, `settings_colors_graphite`, `settings_colors_cobalt`, `settings_privacy_light` in
  PHONE and SMALL, `settings_licenses_light`. With `Phone(noAnimations = true)`; for the two texts wait until the first block is there.
- `backLeadsToTheSettingsFirst`: `SettingsRoute` with fake sections; open COLORS, Back: the list is there and `leave` wasn't called; Back again: once. Fails: no such place.
- `turningKeepsThePlace`: in COLORS `recreate(Shape.TURNED)`: still "Colors".
- `theRowCountsWhatIsMissing`: `PermissionsSection(0 / 1 / 3) {}` shows the three texts. And with the real one: note the number, `rig.away { shadowOf(notificationManager).setNotificationsEnabled(false) }`, one more.
- `thePageShowsVersionPrivacyAndLicenses` (R-512): "Version " + `BuildConfig.VERSION_NAME`; a tap on "Private by design" leads to a page with "What the app keeps", one on "Open-source licenses" to a page with "Apache License", and scrolled on "SIL OPEN FONT LICENSE" and "Leptonica".
- `reportingOpensTheProjectPage` (same row): the next started activity is `ACTION_VIEW` with `settings_report_address`, and has no extras. With `shadowOf(application).checkActivities(true)` and no browser: the sentence with the address, no crash.
- `theTestSaysWhenItRings` (R-504, last sentence): `TestSection(ringsSoon = true, problem = null) {}` shows "Lock your phone now, the alarm rings in 10 seconds" as a polite live region; with `ringsSoon = false` it isn't there. A tap on the row calls `onTest` once. Fails: another sentence. Build no real `MainViewModel` here: T33 changes its constructor in this wave. That `testAlarm()` sets
  a test for 10 s later is held by `skippingAndTestingUseTheClockFromOutside` in `MainViewModelTest` (T33).
- `aTestThatCantRingSaysWhy`: `whyNoTest(context)` is null with `ShadowAlarmManager.setCanScheduleExactAlarms(true)` (Robolectric starts with false), and with false it is "Alarms won’t ring. Android has to allow “Alarms & reminders” first." `TestSection(ringsSoon = false, problem = that sentence) {}` shows it. `startTest(context) { started++ }`: once with the permission, never without it, when it returns the sentence.

`PrivacyTextTest.kt` (new, same folder)
- `theAppShowsPrivacyMd` (R-512, last sentence): `File("../PRIVACY.md")` and `File("src/main/res/raw/privacy.txt")` have the same bytes. Fails: the second doesn't exist.
- `thePageKnowsEveryMark`: `textBlocks` of it has 10 headings, no block contains `*`, a back tick, `](` or a line break, and none begins with `#` or `-`.
- `blocksAreJoined`: `"# T\n\na\nb\n\n## H\n\n- c\n  d\n- e"` gives TEXT "a b", HEADING "H", ITEM "c d", ITEM "e".
- `theNoticesBelongToTheVersionsInUse`: the first line of `licences_mlkit.txt` contains `text-recognition-<mlkitText>` and `barcode-scanning-<mlkitBarcode>`, with the versions from `../gradle/libs.versions.toml`. Only this first line begins with `# `. Its message says: "Run scripts/licences-mlkit.py". It fails when Dependabot brings a new ML Kit; that is its purpose.

Check by hand:
- Compare the pictures with those under "Design": the dots, the strong outline of the picked card, the order of the rows, 26 dp above headings.
- Pick each set on the emulator, in dark and in light mode, and look at list, statistics and the nap. Then let an alarm ring: the ringing screen has the set. Pick another set while a saved alarm is set; `adb shell dumpsys alarm | grep -A3 "Next alarm clock"` is the same before and after.
- "Test my alarm", then lock the phone: it rings 10 s later. On Android 12, after `adb shell appops set com.ultimatealarm.app.debug SCHEDULE_EXACT_ALARM deny`, a tap says why not, and nothing rings.
- `adb logcat -s UltimateAlarm` while you tap + eight times in the bedtime row: one reschedule, half a second after the last tap. Hold +: it stops at 12 h.
- Airplane mode on: privacy text and licenses open. TalkBack: "Graphite, 2 of 3", "Colors, Daybreak", and the file message is read once. Scroll the licenses to the end with the finger; nothing stands still.
- What is stored, against the text: with a debug build in which an alarm with a registered code rang once, `adb shell run-as $PKG find /data/data/$PKG /data/user_de/0/$PKG -type f` (`PKG=com.ultimatealarm.app.debug`). Each file belongs to a sentence of the privacy text, to a library's working files (Glance, WorkManager, ML Kit), or to something that isn't built yet. Put the list into the
  pull request.
- What a phone's own backup copies stands in `app/src/main/res/xml/backup_rules.xml` and `app/src/main/res/xml/data_extraction_rules.xml`. Read both against the section "Backups and new phones" of the privacy text.

Documents:
- This brief, `PRIVACY.md`, `docs/PLAY_POLICY.md`, `docs/STORE.md`.
- For T58, in the pull request: `docs/STRINGS.md` loses the 11 inline texts of `SettingsScreen.kt`; `README.md` needs the sentence of Q-18; `docs/DEMO.md` names "Export" and "Import".

Done when:
- All tests above pass and, apart from the guards, were seen failing first. The full check and the connected tests are green.
- `PRIVACY.md` is word for word the text above, and the list of stored files in the pull request has no file without a sentence.
- `grep -rn "alarms and settings" PRIVACY.md docs/PLAY_POLICY.md docs/STORE.md` finds no sentence about the backup.
- `grep -rn "SettingsScreen" app/src` finds only `SettingsScreenshotTest`, and no slider is left in the settings.
- `scripts/licences-mlkit.py` run twice writes the same file.

Found on the way:
