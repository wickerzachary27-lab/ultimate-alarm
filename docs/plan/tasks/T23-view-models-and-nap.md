# T23 Each page has its own view model, and the nap in the new look

Status: open · Wave: 4 · Depends on: T03, T07, T09, T13, T14, T15, T18 · Size: large

Goal: The nap is a page of its own in the new look, the first one. Before the start it says when it will ring, while it runs
it says when and in how long, and once it has rung it offers a new one. All six lengths can be reached in every window.
Statistics, reminder, file and nap no longer share one class, so a change for one page can't break another.

Answers: A-21, U-101, U-77. Partly: U-20, whose card on the list is T53's.
Requirements: R-509; it must keep R-503 and R-124, whose code moves.

Design: `docs/design/spec.md`, "Nap timer", and in `docs/design/screens/`: `nap-light.png`, `nap-dark.png`,
`nap-open-running-light.png`, `still-nap-light.png`, `turned-nap-dark.png`, `without-3d-nap-light.png`,
`large-text-small-phone-nap-light.png` and `large-text-small-phone-nap-light-end.png`. The digits stay flat on this page, as in
`without-3d-nap-light.png`: 3D comes only to the pages that T57 names.

Decided here:

- (seen) While alarms can't ring, a nap can't be started. The card from the list stands under the title ("Alarms won’t ring",
  "Fix now"), and the button says "A nap can’t ring yet". Today the app stores such a nap and stays silent.
- (seen) With that card the line says "Won’t ring at 23:38" instead of "Rings at 23:38, with Math", also for a nap that is
  already running. The page must never promise a ring that won't come.
- (seen) Only problems that keep an alarm silent for certain stand here. A low volume or a missing notification stays the
  list's business.
- (seen) In a low window that isn't wide (split screen, under 480 dp high) the digits are left out. They would take the place
  of the lengths, and the time stands there as text.
- (seen) Starting leads back to the list, as today. "Cancel nap" stays on the page, which then offers the lengths again.
- (seen) The length picked at first is always 20 min. Nothing remembers the last one.
- (heard) The line with the time isn't read aloud by itself. It changes every minute, and a screen reader would speak every
  minute.
- If the nap can't be stored or set, the page stays and says "Saving didn’t work. Try again.". Today the app closes.
- The time shown before the start is the one of this minute. What counts is the moment of the tap: started at 23:18:40, a nap of
  20 min rings at 23:38:40, and both are shown as 23:38.
- `BackupFile` has the same simple name as the class that describes the form of the file,
  `com.ultimatealarm.domain.backup.BackupFile`. App code only ever needs `BackupCodec` from there, so they never meet.

Change:

Three commits. The first two change nothing that can be seen.

**First commit: today's pages take plain values, and their pictures are taken**

1. `app/src/main/kotlin/com/ultimatealarm/app/ui/stats/StatsScreen.kt`: `StatsScreen(stats: StatsUi?, onBack: () -> Unit)`.
   `app/src/main/kotlin/com/ultimatealarm/app/ui/extras/SettingsScreen.kt`: `SettingsScreen(onBack, onPermissions, bedtimeOn:
   Boolean, sleepMinutes: Int, onBedtime: (Boolean, Int) -> Unit, onExport: () -> Unit, onImport: () -> Unit, message: String?,
   onMessageShown: () -> Unit)`. What they draw and say stays. The view model is asked for in
   `app/src/main/kotlin/com/ultimatealarm/app/ui/main/StatsRoute.kt` and `SettingsRoute.kt` (same folder), and the two file
   pickers move into `SettingsRoute` as they are. The nap window already has plain values.
2. Pictures with `ScreenRig` (T07) in today's `UltimateAlarmTheme`, see "Tests first".

**Second commit: one view model for each page**

3. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/stats/StatsViewModel.kt`: `StatsUi` and the code of `ExtrasViewModel.stats`.
   Today's date and the zone come from a `Provider<Clock>` (`AppModule.clock`).
4. New: `app/src/main/kotlin/com/ultimatealarm/app/data/BackupFile.kt`, package `com.ultimatealarm.app.data`:
   `class BackupFile @Inject constructor(@param:ApplicationContext context: Context, repository: AlarmRepository, coordinator:
   AlarmCoordinator, settings: SettingsStore, clock: Provider<Clock>)`, on `Dispatchers.IO`.
   - `write(target)`: first the whole text, then `openOutputStream(target, "wt")`, write, close. In this order, because "wt"
     empties the file, and a failed read must never cost an old backup.
   - `read(source)`: at most 2 MB (`readNBytesCompat` moves here), then decode, store what is new, take over the settings,
     `rescheduleAll("import")`. Once the first alarm is stored, the reschedule runs in every case, in a `finally`. If opening or
     reading fails: `class FileNotReadException(cause: Throwable) : Exception(cause)`, in the same file.
   - Whatever T03 wrote into `ExtrasViewModel.export` and `import` moves with its order.
5. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/FileViewModel.kt`: both run with `keepGoing` (T03) in the
   `@AppScope` scope, events `BACKUP_EXPORT_FAIL` and `BACKUP_IMPORT_FAIL`. Messages: today's sentence; `saving_file_written`;
   `saving_file_write_failed`; `saving_file_read_failed` for a `FileNotReadException`; the exception's own text for a
   `BackupException`; `saving_import_failed` for anything else.
6. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/BedtimeViewModel.kt`. `change` calls
   `SettingsStore.setBedtime`, then `coordinator.rescheduleAll("bedtime")` with `keepGoing("RESCHEDULE_FAIL")`, at each call.
7. `app/src/main/kotlin/com/ultimatealarm/app/data/SettingsStore.kt`: `BedtimeSetting`, `bedtime`, `setBedtime`, as under
   "Provides". `setBedtime` writes both keys in one edit and then sets the flow; the two properties `bedtimeEnabled` and
   `sleepMinutes` stay and set it too, and so does `import`. The flow is made lazily, like `prefs`: the store is built before
   the first unlock, and touching "settings" then throws.
8. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/NapViewModel.kt`, package `com.ultimatealarm.app.ui.main`:
   `@Inject constructor(coordinator: AlarmCoordinator, mirror: ScheduleMirror, clock: Provider<Clock>)`.
   - `stored()`: the entry of `mirror.read()` with `NapTimer.ID` and `AlarmEventKind.NAP`, only if it is after `clock`'s now.
   - `running`: a flow that reads `stored()` when someone starts to collect, and then again every 30 s, or at the nap's end if
     that is sooner, until there is no nap. `stateIn(viewModelScope, SharingStarted.WhileSubscribed(), stored())`. No grace
     time in `WhileSubscribed`: with one, the list would show the old state for 5 s after the nap page was left. `start` and
     `cancel` make it read at once.
   - `start(minutes)`: `NapPlanner.endsAt`, `coordinator.scheduleOneOff(NapTimer.ID, AlarmEventKind.NAP, end, "Nap")`, log
     `NAP_SET minutes=…`. On an exception: log `NAP_FAIL`, take back what was set (`cancelOneOff`, inside `runCatching`), false.
   - `start` and `cancel` are direct calls without a coroutine, as today, so leaving the page can't interrupt them.
9. `StatsRoute`, `SettingsRoute` and `app/src/main/kotlin/com/ultimatealarm/app/ui/main/NapRoute.kt` ask for the new view models.
   `SettingsRoute(leave, onPermissions, bedtime: BedtimeViewModel = hiltViewModel(), file: FileViewModel = hiltViewModel())`.
   Deleted: `app/src/main/kotlin/com/ultimatealarm/app/ui/extras/ExtrasViewModel.kt` and its test
   `app/src/test/kotlin/com/ultimatealarm/app/ui/extras/ExtrasViewModelTest.kt`, whose cases move.

**Third commit: the nap page**

10. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/Now.kt`: `rememberNow(clock)`. It starts with `clock.instant()`. A
    `LifecycleStartEffect` sets it anew each time the page comes to the front and, while the page is there, on
    `Intent.ACTION_TIME_CHANGED` and `ACTION_TIMEZONE_CHANGED` (`ContextCompat.registerReceiver`, not exported). A
    `LaunchedEffect`, keyed on clock, being in front and the last value, waits for the rest of the minute
    (`60_000 - clock.millis() % 60_000`) and sets it again. Nothing runs while the page isn't visible.
11. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/nap/NapSheet.kt`, package `com.ultimatealarm.app.ui.main.nap`. It is a
    `LookPage` (T14) with `onBack = onClose` and draws no dialog:
    - Title `words_nap` (T07), while a nap runs `nap_running_title`.
    - `notice`, only with a `problem`: `ProblemCard(stringResource(problem.title), stringResource(problem.text),
      stringResource(problem.button), onFix)` (T11, T14).
    - `stage`: `Digits(rememberDigits(digits, CrowdPose.ASLEEP), modifier)` (T15), `wide = WideShape.UNDER_BAR`. `digits` is
      `times.at(end).digits` with `rememberTimes(clock)` (T07). `spoken` stays null, because the line beside it says the time.
      In a window that is `Look.window.low` and not `wide`: no stage. From 130 % text `least = 520`.
    - The line: `text20`, `accent`, centred, side margin `Look.sizes.margin`. In a wide window it stands inside `stage` under the
      digits, with 16 dp below it; otherwise it is the first thing in the content, 22 dp below the digits.
    - The lengths, only while no nap runs: 22 dp below the line, `NapPlanner.PRESETS` in two rows of three equal columns, 10 dp
      apart. Each at least 92 dp high, padding 8 dp above and below and 4 dp at the sides, corner `shapes.card`; the number in
      `text36`, below it "min" in `text16`. Not picked: an outline of 2 dp in `edge`, text in `ink`. Picked: filled with `chosen`,
      text in `chosenInk`, no outline. `Modifier.lookTap(shape, onClick, role = Role.RadioButton)` (T13). 22 dp of space below.
    - While a nap runs, upright and below 130 % text: 190 dp of space below the line, so that the heap lies lower.
    - `bottom`: `MainButton("Nap for 20 min", …)`, with a problem `why = nap_cannot_ring`; while a nap runs
      `SecondButton("Cancel nap", tall = true)`.
    - The picked length is `rememberSaveable`. For a screen reader the group is a list of six with the name `nap_length`:
      `selectableGroup()` and `collectionInfo = CollectionInfo(rowCount = 6, columnCount = 1)`; each length has `selected`,
      `contentDescription` `nap_minutes_spoken` and `CollectionItemInfo(index, 1, 0, 1)`. Without these numbers it would count
      rows of three. "Picked" is Android's own word for it.
12. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/NapRoute.kt`: `ChosenLookTheme { NapSheet(…) }` with
    `NapRoute(leave: Leave, onPermissions: () -> Unit, vm: NapViewModel = hiltViewModel(), clock: Clock =
    Clock.systemDefaultZone())`.
    - `problem` is `Health.problems(Phone.of(context)).firstOrNull { it.canNotRing }` (T11), asked in a `LifecycleStartEffect`.
      `LifecycleResumeEffect` would be too late: the page only counts as resumed once the fade is over.
    - `onStart`: ask once more; with a problem nothing is started and the card appears. Otherwise `vm.start(minutes)`: true →
      `leave()`, false → a Toast with `R.string.saving_failed` (T03), and the page stays. A second tap during the fade starts the
      same nap again, which replaces the first.
    - `onFix`: `problem.page` null → `onPermissions()`, else `SettingsPages.open(context, page)`.
    - `onCancel`: `vm.cancel()`.
13. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AppNav.kt`: a destination "nap" in place of the saved `nap` of the list.
    `OpenPage.nap` opens it with the same guard as the others. `AppPages.nap` becomes `@Composable (Leave, () -> Unit) -> Unit`, like
    `settings`; the second value opens "permissions".
14. Deleted: `app/src/main/kotlin/com/ultimatealarm/app/ui/extras/NapDialog.kt`.
15. New: `app/src/main/res/values/strings_nap.xml`, `_` is a no-break space (`\u00A0`):

    | Name | Text |
    |---|---|
    | `nap_running_title` | A nap is running |
    | `nap_rings_with` | Rings at %1$s, with %2$s |
    | `nap_rings_in` | Rings at %1$s, in %2$s |
    | `nap_wont_ring` | Won’t ring at %1$s |
    | `nap_length` | Length |
    | `nap_unit` | min |
    | `nap_minutes_spoken` | %1$s minutes |
    | `nap_start` | Nap for %1$s_min |
    | `nap_cannot_ring` | A nap can’t ring yet |
    | `nap_cancel` | Cancel nap |

    Times come from `times.say(end)`, "in 18 min" from `Durations.of`, "Math" from `Names.challenge(ChallengeType.MATH)` (all T07).

Provides:

- For T33 and T53, package `com.ultimatealarm.app.ui.main`:

  ```kotlin
  @Composable fun rememberNow(clock: Clock): Instant      // for "in 7 h 12 min": new each full minute, on coming to the front, after a clock or zone change
  data class Nap(val endsAt: Instant)
  @HiltViewModel class NapViewModel { val running: StateFlow<Nap?>; fun start(minutes: Int): Boolean; fun cancel() }
  ```
  - A page takes `clock: Clock` as a parameter and hands it to `rememberNow` and to `rememberTimes` (T07).
  - Every page may have its own `NapViewModel`. Collect `running` with `collectAsStateWithLifecycle`: it reads the stored schedule
    again each time the page comes back, and is null from the moment the nap is due.
- From `NapSheet.kt`: `data class NapState(val running: Nap? = null, val problem: Problem? = null)`,
  `@Composable fun NapSheet(state: NapState, onStart: (Int) -> Unit, onCancel: () -> Unit, onClose: () -> Unit, clock: Clock, onFix: () -> Unit)`.
- For T35: `data class StatsUi(val wake: WakeSummary, val colors: List<ColorHistoryEntity>, val colorStreak: ColorStreaks.Streaks)`,
  unchanged but for its package, `@HiltViewModel class StatsViewModel { val stats: StateFlow<StatsUi?> }` with null while it loads,
  `StatsScreen(stats, onBack)`, all in `com.ultimatealarm.app.ui.stats`; and the pictures in `StatsScreenshotTest`.
- For T34 and T48, `com.ultimatealarm.app.data`: `data class BedtimeSetting(val on: Boolean, val sleepMinutes: Int)`,
  `SettingsStore.bedtime: StateFlow<BedtimeSetting>` (also changes when a file is loaded), `SettingsStore.setBedtime(to: BedtimeSetting)`.
  Keys as today: `bedtime_enabled`, `sleep_minutes`. In `com.ultimatealarm.app.ui.main.settings`:
  `@HiltViewModel class BedtimeViewModel { val bedtime: StateFlow<BedtimeSetting>; fun change(to: BedtimeSetting) }`. Today's page
  reschedules at every step of the slider; T34 changes that.
- For T34 and T49:

  ```kotlin
  @HiltViewModel class FileViewModel {        // com.ultimatealarm.app.ui.main.settings
      val suggestedName: String               // "ultimate-alarm-2026-10-27.json"
      fun save(target: Uri);  fun load(source: Uri)
      val message: StateFlow<String?>;  fun messageShown() }
  class BackupFile { suspend fun write(target: Uri);  suspend fun read(source: Uri): String }      // com.ultimatealarm.app.data; both throw
  class FileNotReadException(cause: Throwable) : Exception(cause)
  ```
  A page only opens Android's file picker and hands the `Uri` over. Saving and loading finish even if the page is left.

Leave alone:

- How a nap rings: with Math, as today. What it says while it rings is T43's, afterwards T52's.
- The card on the list (T53), and the look of statistics (T35) and settings (T34). Their pictures of today must not change here.
- The words about a file and what happens to alarms that are already there: T49.
- `SettingsStoreDirectBootTest` stays as it is. It guards that nothing touches "settings" before the first unlock.

Tests first:

All classes: `@RunWith(AndroidJUnit4::class)`, `@Config(sdk = [35], application = Application::class)`, those with pictures also
`@GraphicsMode(GraphicsMode.Mode.NATIVE)`. View models run on T03's `SchedulingRig` (27 October 2026, 06:30 UTC). The clock of
`NapViewModelTest` is `rig.now` plus what `runTest` has let pass, and `Dispatchers.Main` is set to its dispatcher.

`app/src/test/kotlin/com/ultimatealarm/app/ui/stats/StatsScreenshotTest.kt`, first commit, guards for the move:

- `stats_filled` in PHONE, TURNED and SMALL: `WakeSummary(23, 21, 2, 9, 48, 5, 12, 1, 6, 11, lastDays)` with 14 days up to 27 October,
  of which the 20th has one wake-up and one escape and the 23rd two snoozes; `Streaks(3, 5)`; two colours, "Teal" found with 91 and
  "Coral" with 48, not found. `stats_empty`: all 0, 14 days of 0, `Streaks(0, 0)`, no colours.
- Second commit, `theNumbersComeFromTheStoredRings`: a `StatsDao` with one ring of today, stopped by its challenge. `stats` is null
  first, then `wake.viaChallenge` is 1 and `currentStreak` 1.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/settings/SettingsScreenshotTest.kt`, guards:

- First commit: `settings_today` in PHONE, TURNED and SMALL, reminder on, 480 minutes, no message.
- Second commit, `everyChangeIsStoredAndTheRemindersFollow`: `change(BedtimeSetting(true, 465))`: a second `SettingsStore` on the same
  context says the same, and `rig.changes` went up by one. `aLoadedFileMovesTheSwitch`: `settings.import(mapOf("bedtime_enabled" to
  "true"))`, and `vm.bedtime.value.on` is true. It fails if the flow is only set by the view model, as in `ExtrasViewModel`.

`app/src/test/kotlin/com/ultimatealarm/app/data/BackupFileTest.kt`: the five cases of `ExtrasViewModelTest` with their values and names,
now through a `FileViewModel` on a real `BackupFile`. The file is `content://backup/file`, with
`shadowOf(context.contentResolver).registerInputStreamSupplier` and `registerOutputStreamSupplier`. They pass before and after the
move and guard R-503 and R-124. New: `anEndlessFileIsNoBackup`: the stream never ends; after
2 MB a message comes and nothing is stored.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/NapViewModelTest.kt`, for R-509. "Names first" is today's nap code moved
into the new class: read once at creation, `start` always true.

- `aNapThatHasRungIsNoLongerRunning` (U-101): collect `running`, `start(20)`: ends at 06:50. After 19 min 59 s it is still there, one
  second later null. Before: it stays.
- `aPageThatComesBackSeesTheNap`: two view models. The first is collected, then not; the second starts 20 min; the first is collected
  again and says 06:50. After `cancel` in the second and the same again: null. Before: null from the start, because the first
  never reads again.
- `aNapThatCantBeSetIsSaid`: `rig.scheduler.failSchedule = true`. `start(20)` is false, `running` is null, `rig.mirror.read()` is empty.
  Before: `IllegalStateException`.
- `theNapIsSetAndCancelled`, a guard: after `start(20)` `rig.scheduler.armed` has NAP at 06:50; a new view model on the same data says so
  too, which is an app that was killed in between; after `cancel()` nothing is set and the mirror is empty.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/nap/NapScreenshotTest.kt`, with `ScreenRig(checkAccessibility = true)` (T09). Here
"names first" is a `NapSheet` that shows today's `NapDialog`, and `rememberNow` is `remember { clock.instant() }`. Robolectric says
that exact alarms aren't allowed until a test says otherwise: `ShadowAlarmManager.setCanScheduleExactAlarms(true)` in a `@Before`.

- Pictures, with `clockAt("23:18")`, each advanced by 2500 ms: `nap_light` in all five shapes; `nap_dark` in PHONE and TURNED;
  `nap_running_light` (until 23:36) in PHONE, TURNED and SMALL; `nap_wont_ring_light` (`Problem.EXACT_ALARMS`) in PHONE and SMALL;
  `nap_end_light` in SMALL after `performScrollTo()` on "90 minutes"; `nap_low_light` in `Shape("low", 411, 300)`;
  `nap_graphite` and `nap_cobalt` in light; `nap_twelve` with `Phone(hours24 = false)`.
- `everyLengthCanBeReachedInALowWindow` (U-77), in 411 × 300 at 100 % and 200 %, and 411 × 400 at 200 %: for each of the six
  `performScrollTo().performClick()`, then the button with its number is shown, and a tap on it hands over that number. Before: at
  411 × 300 and 200 % none of the six can be tapped.
- `itSaysWhenAndHow`: "Rings at 23:38, with Math"; after a tap on 45 "Rings at 00:03, with Math" and "Nap for 45 min". With a running
  nap "A nap is running", "Rings at 23:36, in 18 min" and "Cancel nap", and no length. Before: "Nap alarm set for …".
- `theLengthStaysWhenThePhoneIsTurned`: tap 45, `rig.recreate(Shape.TURNED)`: "Nap for 45 min".
- `aScreenReaderHearsTwoOfSix`: the node "20 minutes" is selected, its `CollectionItemInfo.rowIndex` is 1, and its parent's
  `CollectionInfo.rowCount` is 6.
- `theTimesMoveOn`, with `rig.clock`: "Rings at 06:50, …"; after `mainClock.advanceTimeBy(60_000)` "Rings at 06:51, …". With a clock of
  its own: move it by an hour, send `Intent.ACTION_TIME_CHANGED`, and the line follows; move it once more during `rig.away { }`, and it
  follows too. Before: 06:50 each time.
- `noNapWhileAlarmsCannotRing`, the real `NapRoute`: `ShadowAlarmManager.setCanScheduleExactAlarms(false)`. "Alarms won’t ring" and
  "Won’t ring at 06:50" are there. A tap on "Nap for 20 min" sets nothing, and `leave` wasn't called. Then the shadow on true and
  `rig.away()`: the card is gone, a tap sets NAP at 06:50 and leaves once. Before: the first tap stores a nap.
- `theTapAsksOnceMore`: the shadow turns false while the page is open. The tap sets nothing, and the card appears.
- `aNapThatCantBeSetKeepsThePage`: `failSchedule = true`. `ShadowToast.getTextOfLatestToast()` is "Saving didn’t work. Try again.",
  `leave` wasn't called.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/AppNavTest.kt`:

- `theNapIsAPageOfItsOwn`: `open.nap()` twice, one second: "NAP" is there, "LIST" isn't, also after `recreate()`. One Back leads to
  "LIST". Before: both are there.
- `backTappedTwiceLeavesOnePage` also covers "nap". `theNapLeadsToThePermissions`: the second value opens that page with
  `first = false`, and Back leads to "NAP".

Check by hand, with `PKG=com.ultimatealarm.app.debug`:

- Start a nap of 10 min, go back to the nap page: "A nap is running", and the minutes go down without a touch. Press Home and wait for
  the ring, solve it, open the app: the page offers the lengths. Today it still says that a nap is set.
- Start one, `adb shell am kill $PKG`, open the app again: it is still running. Cancel it: `adb shell dumpsys alarm | grep $PKG` has
  none of its entries left.
- With a PIN set: start one, restart the phone, don't unlock it. The nap rings.
- Split screen with the smallest window, and 200 % text: every length can be reached, and the button stays visible.
- TalkBack: a length is read as "20 minutes", "selected" and "2 of 6". After a minute nothing is read by itself.
- Put your captures beside the eight pictures named above, light and dark, upright and turned.
- On an emulator with Android 12: `adb shell appops set $PKG SCHEDULE_EXACT_ALARM deny`, open the page: the card, "Won’t ring at …",
  and no nap can be started. "Fix now" opens Android's page; allow it and go back: the card is gone. From Android 13 on the
  permission can't be taken away, so on other emulators the tests have to do.
- Save the alarms to a file, leave the settings at once, load it again: the sentences are those of before.

Documents: this brief. For T58 to collect: `docs/STRINGS.md` counts `NapDialog.kt` and `ExtrasViewModel.kt`, which are gone.

Done when:

- All tests above are green, and each one that isn't called a guard was seen to fail first for the reason given.
- The pictures of the first commit are unchanged at the end.
- `grep -rn "ExtrasViewModel\|NapDialog" app/src` finds nothing, and no file of `ui/stats`, `ui/extras` or `ui/main/nap` names a view model
  other than its own.
- Every check by hand was done, and the pull request has the captures next to the approved pictures.

Found on the way:
