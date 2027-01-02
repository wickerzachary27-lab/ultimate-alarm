# T33 The alarm list in the new look

Status: open · Wave: 5 · Depends on: T07, T11, T13, T14, T15, T18, T23, T24, T28 · Size: large

Goal: The list shows at a glance what rings next, which alarms are on, off, skipped or snoozed, and one clear card if something
could keep an alarm silent. Nothing on it can be deleted by a wrong tap any more. With no alarm on it shows the current time.

Answers: A-12, U-03, U-16, U-22, U-36, U-45, U-54, U-63, U-110, U-120, U-147, V-03, V-20, V-25; movement and digits M01, D01. Partly:
U-35 (its messages are T53's), U-100, E-42, U-21, U-64.
Requirements: R-123, R-179, R-510. R-516: the stored time; its switch is T48's and its words on the list are T53's. It must keep R-104 (T28)
and touches R-207.

Design: `docs/design/spec.md`, "Alarm list" and "Time". In `docs/design/screens/` all pictures that begin with `list-`, `still-list-`,
`turned-list-`, `twelve-hour-clock-list-`, `without-3d-list-` and `large-text-small-phone-list-`, without the four that are T53's
(`list-missed-light.png`, `list-saved-light.png`, `list-deleted-light.png`, `list-alarm-problem-light.png`) and without
`large-text-small-phone-list-saved-light.png`. The digits are flat here, as in `without-3d-list-light.png`; 3D comes with T57. Of "It’s 23:18.
Bedtime in 27 min" only the first sentence is built here; the second comes with T53.

Decided here:

- (seen) With no alarm on, and with none at all, the heap shows the current time, and "It’s 23:18." says it in words (ADR-080). When the last
  alarm is switched off, its digits turn into the current time, and from then on with every minute.
- (seen) As long as alarms can't ring, the line at the top says "Won’t ring tomorrow at 06:30", and "Won’t ring" stands under every alarm
  that is on. Two pictures still show "Next: tomorrow, in 7 h 12 min" there; R-123 and the design's text count.
- (seen) For 0.7 s after another alarm has moved to the top, switches, "Skip next" and the rows do nothing. The list sorts itself anew
  when the first alarm is switched off or skipped. The second tap of a double tap would hit the alarm that moved up, and that one would
  then be silent without anybody wanting it.
- (seen) The other alarms stand by time of day as today, those that are off too. A row doesn't jump when it is switched.
- (seen) While alarms can't ring, "Test my alarm" leads to what has to be fixed, like "Fix now". Today it promises a ring that doesn't come.
- (seen) In a low window that isn't wide (split screen) the card scrolls with the list, as at 200 % text. Fixed, it would leave no room
  for the alarms.
- (seen) On an empty list the card about a problem stands on top too, then the line with the time, a smaller heap and "No alarm yet".
- (seen) On a phone lower than the one in the pictures the heap of the empty page gives way first. Only when it is down to 150 dp the page scrolls.
- (seen) An alarm without days has no "Skip next", as today and in the editor, although `list-alarm-problem-light.png` shows one: switching
  it off does the same.
- (heard) While alarms can't ring, and while no alarm is on, the digits say nothing. "Next alarm 06:30, asleep" would be wrong, and the line
  beside them says what there is to say.
- "Delete" for a screen reader deletes at once, as today; T53 adds "Undo".
- What rings next is worked out on the page, from the same moment as the words "in 7 h 12 min". Worked out in the view model, it would
  stay behind when a repeating alarm has rung, because nothing in the database changes then.
- The card says one thing, the worst (T11). The others follow once it is fixed.

Change:

**First commit: nothing that can be seen**

1. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/MainViewModel.kt`: the constructor becomes `(repository, coordinator, @AppScope appScope,
   settings: SettingsStore, clocks: Provider<Clock>)`. New `val clock: Clock get() = clocks.get()`. No `Instant.now()` and no
   `ZoneId.systemDefault()` in this file any more: `skipNext` and `testAlarm` take both from `clock`.
2. `app/src/test/kotlin/com/ultimatealarm/app/ui/main/ListScreenshotTest.kt` (from T11, T28): `list_today_off`, `list_today_skipped`, and
   `list_today_three` also in TURNED and SMALL.
3. New, in `app/src/test/kotlin/com/ultimatealarm/app/ui/main/ListBehaviourTest.kt`: `internal fun SchedulingRig.mainViewModel(context: Context, coordinator: AlarmCoordinator = this.coordinator()): MainViewModel`. Every test
   that built one by hand calls it, so the next parameter changes one line: `MainViewModelTest.kt`, `SnoozedQuestionTest.kt` and `AppNavTest.kt` in the same folder, and
   `app/src/test/kotlin/com/ultimatealarm/app/data/UndoTest.kt` (T20).

**Second commit: what the page knows**

4. `MainViewModel`:
   - `alarms: StateFlow<List<Alarm>?>`, null until they have been read for the first time.
   - `state: StateFlow<ListState>`: `combine(alarms, problems, settings.testPassed)`. `alarms` null → `Loading`, otherwise
     `Ready(alarms, problems.firstOrNull(), testPassed)`. `SharingStarted.WhileSubscribed(5_000)`, at first `Loading`.
5. `app/src/main/kotlin/com/ultimatealarm/app/data/SettingsStore.kt`: `testPassed` and `markTestPassed()`, key `test_passed` in
   `phonePrefs(context)` (T18). Lazy, and both inside `runCatching`, because T52 calls it from the ringing screen, perhaps before the
   first unlock. Nothing sets it back. It isn't part of `export()`.
   And `usualBedtime` with `setUsualBedtime(to)`, key `usual_bedtime` in "settings", because Android backs up that file and not "phone". The
   flow is made lazily, like `prefs`: the store is built before the first unlock, and touching "settings" then throws. Text that isn't
   exactly `HH:mm` reads as null, also "22:30:15", because what counts down to it (T53) needs whole minutes; null removes the key. `export()` has it
   only if it is set. `import()` takes a time, and leaves what is set if the key is missing or its text isn't one. Until T48 only a loaded file sets it.

**Third commit: the page**

6. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ListScreen.kt`. It only draws: no view model, no Android call.
   `now = rememberNow(clock)` (T23), `zone = remember(now) { ZoneId.systemDefault() }`, `times = rememberTimes(clock)` (T07).
   `LookPage` (T14) with the title "Ultimate Alarm" (`app_title`), without `onBack`, `scroll = null`, `wide = WideShape.WITH_BARS`.
   - `actions`: three `IconButton48` (T13): `icon_nap` with the name `words_nap` (T07), `icon_stats` "Statistics", `icon_settings` "Settings".
   - **Order**: the alarm that rings next, then the others as they come. `nextRing`: the earliest `NextFireCalculator.nextFire`; `again` if
     that is a `FireKind.SNOOZE`.
   - **The line**, `text20`, `accent`, side margin `Look.sizes.margin`; with `bigText` `text16Bold`:

     | When | Text |
     |---|---|
     | nothing in the way | "Next: tomorrow, in 7 h 12 min": `times.day(date of at)`, `Durations.of(at - now)` |
     | it is snoozed | "Work rings again in 4 min", without a name "Rings again in 4 min" |
     | `problem.canNotRing` | "Won’t ring tomorrow at 06:30": `times.dayAt(at)` |
     | no alarm is on | "No alarm is on" |

   - **The clock line**, only if nothing rings next: "It’s 23:18.", `times.say(now)`, in `text16` and `quiet`, side margin `Look.sizes.margin`. It stands
     right below "No alarm is on", or without any alarm right below the bar. It is ordinary text: a screen reader reads it when it
     gets there and isn't interrupted every minute.
   - **`Heap`**, private, the only call of `Digits` (T15) in this file. `rememberDigits(heapDigits(next, now, times), CrowdPose.ASLEEP)` stands
     above the list, not inside an item: otherwise it would breathe again each time it is scrolled back into view. `heapDigits` is
     `times.at(next?.at ?: now).digits`. `now` changes once a minute, so nothing is drawn in between. `breathe()` once when the page opens.
     `spoken` is "Next alarm 06:30, asleep", or null if nothing rings next or alarms can't ring. Under 62 dp of height it is left out.

     | Window | Height | `least` | Place |
     |---|---|---|---|
     | tall | 262 dp | `DIGITS_PAGE` | first item of the list, together with the line or both lines; its field begins 22 dp above the lower edge of the last one, because its upper part is always empty |
     | tall, with the card, or a low window | 150 dp | 560 | the same, below the line |
     | `bigText` | 130 dp | 620 | the same, below the line |
     | wide | the free height, at most 190 dp | 480 | `stage`, right below the line |
     | no alarm at all | see "Empty" | `DIGITS_PAGE` | below the clock line |

   - **Wide**: the line, the clock line and the heap stand in `stage`. With `bigText` the lines go into the list on the right, or the heap wouldn't fit.
   - **The card**: `ProblemCard` (T14) with `stringResource(problem.title)`, `.text`, `.button` (T11), `onFix = { actions.fix(problem) }` and
     `Modifier.semantics { traversalIndex = -1f }`, so that it is read first. In a tall window it is `notice`; in a wide one it stands
     fixed above the `LazyColumn` in the right column. With `bigText`, and in a low window that isn't wide, it is the first item of
     the list instead.
   - **`bottom`**: with `testPassed` `MainButton("New alarm", icon = icon_plus)`. Without, a row with gap 10 and `IntrinsicSize.Max`:
     `SecondButton("Test my alarm", tall = true)` takes the free width, `MainButton(text = null, icon = icon_plus, spoken = "New alarm")`
     is 92 dp wide and as high as its neighbour.
   - **Loading**: the bar with its three buttons, nothing else, no `bottom`.
   - **Empty**, a column that scrolls if it doesn't fit: the clock line, the heap, 26 dp, "No alarm yet" in `text36` as a heading, 10 dp,
     "Your first alarm takes a minute. You choose what gets you up." in `text16Bold`, both centred, 20 dp at the sides. The heap is
     `(maxHeight - 190.dp).coerceIn(150.dp, 330.dp)` high, `maxHeight` from a `BoxWithConstraints` around the column; 190 dp is what the texts take.
     150 dp with `bigText` or a card. `bottom` is `MainButton("Set your first alarm", icon = icon_plus)` alone, without the test.
     Wide: `WideShape.UNDER_BAR`; in `stage` the clock line and below it the heap, 250 dp high or what is free; on the right, in the middle of the
     height, a card if there is one, the heading, the sentence and the same button, and `bottom` is null.
   - **The guard**: the id of the first alarm is remembered. When it changes while the page is open, `switch`, `skip`, `dontSkip` and `open` do
     nothing for 700 ms. Not when the page opens. The actions of a screen reader are behind the same guard.
7. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmRow.kt`. Items have the alarm's id as key.
   - **Row**: at least 74 dp, padding 24 left (16 with `bigText`), 10 right, 6 above and below, gap 12. Time in `text36`, at least 98 dp wide,
     `clockText(text, half, 36.sp)` (T04). Then the name in `text16Bold`, " · ", and `times.days(…)`; below it in `quiet` `text16`
     `Names.plan(res, plan)`, " · ", `Names.difficulty` (T07), "Math → Color Hunt · Normal". Last `BarSwitch` (T13). Without a name only
     the days. Everything wraps, nothing is cut off.
   - **The first alarm**: at least 92 dp, gap 16, time in `text62`, name and days one below the other. Under it, side margin
     `Look.sizes.margin`, a `FlowRow` with gaps 12 and 8 and 10 dp below: on the left the notes and the challenges, on the right
     `SmallButton` "Skip next", or "Don’t skip" while it is skipped. No button while it is snoozed; "Skip next" only for an alarm with days.
     An alarm is shown this way only if it rings next.
   - `bigText`: the time stands above the text, the switch beside both.
   - **Notes**, each on a line of its own, icon 20 dp, gap 6, `text16Heavy`; in the first alarm above the challenges, in a row below them:

     | When | Icon, colour | Text |
     |---|---|---|
     | on, and `wontRing` | `icon_warn`, `error` | "Won’t ring" |
     | `isSnoozed(now)` (T28) | `icon_snooze`, `accent` | `snoozed_until` "Snoozed until 07:10" |
     | `NextFireCalculator.openSkip(…)` isn't null (T20) | `icon_arrow`, `accent` | "Skips tomorrow", `times.day(openSkip)` |

   - On is `enabled || isSnoozed(now)`. An alarm that is off has all its text in `quiet`, and its bar lies.
   - **Screen reader**: the row without the switch is one button, `contentDescription` "06:30, Work, Weekdays, Math then Color Hunt, Normal.
     Edit" with the notes before the full stop (`Names.plan(…, spoken = true)`). `customActions`: "Skip next, alarm at 06:30" or "Don’t
     skip, alarm at 06:30" by the same rule on every alarm that is on, and "Delete alarm at 06:30" on every alarm. The
     button "Skip next" says the same words. The switch is "Alarm at 06:30, Work"; on and off are Android's words.
   - The row is pressed with `lookTap` (T13).
8. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ListRoute.kt`: `ChosenLookTheme { ListScreen(state, actions, clock) }`, `clock =
   remember(vm) { vm.clock }`. Same signature as in T18. Everything T28 put here stays: the question for switching off, deleting and
   opening a snoozed alarm, `ringNow`, `doneAfterRing`. `checkHealth` stays in `LifecycleResumeEffect`, because a question of Android for
   a permission only pauses the page. `test`: asks `Phone.of(context)` once more and hands it to `checkHealth`; if the worst problem
   `canNotRing`, it does what `fix` does, otherwise `startTest(context, vm)` (T18). A failed switch, skip or deletion keeps T03's Toast.
9. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/SnoozedQuestion.kt`: a `LookSheet` (T14) in place of the `AlertDialog`, `onClose = onLeave`,
   buttons "Solve the challenge" (`main`) and "Leave it on". Parameters, words and the end of the snooze stay.
10. New: `app/src/main/res/values/strings_list.xml`, `_` is a no-break space (`\u00A0`):

    | Name | Text |
    |---|---|
    | `list_statistics`, `list_settings` | Statistics · Settings |
    | `list_next` | Next: %1$s, in_%2$s |
    | `list_again`, `list_again_unnamed` | %1$s rings again in_%2$s · Rings again in_%1$s |
    | `list_wont_ring_at`, `list_wont_ring` | Won’t ring %1$s · Won’t ring |
    | `list_none_on`, `list_none` | No alarm is on · No alarm yet |
    | `list_now` | It’s %1$s. |
    | `list_none_why` | Your first alarm takes a minute. You choose what gets you up. |
    | `list_first`, `list_new`, `list_test` | Set your first alarm · New alarm · Test my alarm |
    | `list_skip`, `list_dont_skip`, `list_skips` | Skip next · Don’t skip · Skips %1$s |
    | `list_heap_spoken` | Next alarm %1$s, asleep |
    | `list_row_spoken` | %1$s. Edit |
    | `list_switch_spoken`, `list_switch_unnamed` | Alarm at %1$s, %2$s · Alarm at %1$s |
    | `list_skip_spoken`, `list_dont_skip_spoken` | Skip next, alarm at %1$s · Don’t skip, alarm at %1$s |
    | `list_delete_spoken` | Delete alarm at %1$s |

    The title is `app_title` "Ultimate Alarm" in the same file, because `app_name` is "Ultimate Alarm (test)" in test builds.
11. Deleted: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmListScreen.kt` and the pictures `list_today_*`.

Provides:

- For T42, T53. Package `com.ultimatealarm.app.ui.main`:

  ```kotlin
  val MainViewModel.alarms: StateFlow<List<Alarm>?>      // null: not read yet
  val MainViewModel.state: StateFlow<ListState>
  val MainViewModel.clock: Clock                         // a new one on each call, in the phone's zone of this moment
  MainViewModel(repository, coordinator, appScope, settings: SettingsStore, clocks: Provider<Clock>)
  ```
- For T52: `SettingsStore.testPassed: StateFlow<Boolean>`, `fun SettingsStore.markTestPassed()`. It never throws, also before the first
  unlock. Stored as `test_passed` = true in the preferences "phone" (device-protected, in no backup); missing means not passed.
- For T48, T49, T53: `SettingsStore.usualBedtime: StateFlow<LocalTime?>`, `fun SettingsStore.setUsualBedtime(to: LocalTime?)`; null is off. Stored as
  `usual_bedtime` = "22:30" (`HH:mm`) in the preferences "settings" (in Android's backup), missing means off. Under the same key and in the
  same form in `export()`, `import()` and the file. Not to be read before the first unlock, like everything in "settings".
- For T53:

  ```kotlin
  sealed interface ListState {
      data object Loading : ListState
      data class Ready(val alarms: List<Alarm>, val problem: Problem? = null, val testPassed: Boolean = false) : ListState }
  data class NextRing(val at: Instant, val alarm: Alarm, val again: Boolean)
  internal fun nextRing(alarms: List<Alarm>, now: Instant, zone: ZoneId): NextRing?
  internal fun heapDigits(next: NextRing?, now: Instant, times: Times): String
  class ListActions(val pages: OpenPage, val open: (Alarm) -> Unit, val switch: (Alarm, Boolean) -> Unit, val skip: (Alarm) -> Unit,
      val dontSkip: (Alarm) -> Unit, val delete: (Alarm) -> Unit, val test: () -> Unit, val fix: (Problem) -> Unit)      // OpenPage: T18
  @Composable fun ListScreen(state: ListState, actions: ListActions, clock: Clock)
  data class AlarmNote(@DrawableRes val icon: Int, val text: String, val isProblem: Boolean)      // one line under an alarm
  ```
  `switch`, `delete` and `open` are wishes: the route asks first if the alarm is snoozed.
- For T57: `Heap` in `ListScreen.kt` is the one call of `Digits` for every window. It gets `lively = true` there, nothing else changes.
- For T53, in `ListBehaviourTest.kt`: `internal object ListSamples` with `all: List<Alarm>`, the four alarms of the pictures, and
  `internal fun SchedulingRig.mainViewModel(context: Context, coordinator: AlarmCoordinator = this.coordinator()): MainViewModel`.

Leave alone:

- How an alarm is stored, armed, skipped or rung early: T03, T20, T28. This page only calls `MainViewModel`.
- Messages after saving and deleting, "Undo", the nap, a missed ring, the notes about a missing camera, and the time until the usual
  bedtime: T53. The row that sets it: T48.
- "Test my alarm" in the setup, and when it is asked whether the test worked: T42, T52.
- `Format.kt` and `FormatTest.kt` stay until T58, also without a caller. `docs/review/` too.

Tests first:

Classes with pictures or a page: `@RunWith(AndroidJUnit4::class)`, `@GraphicsMode(GraphicsMode.Mode.NATIVE)`, `@Config(sdk = [35],
application = Application::class)`, `ScreenRig(checkAccessibility = true)` (T09). `ListSamples.all`: "Work" 06:30 Monday to Friday, Math then
Color Hunt, normal; "Class" 07:15 Tuesday and Thursday, Memory, easy; "Long run" 08:00 at weekends, Activity, hard; "Airport" 04:50 once,
off, QR / barcode, normal. `clockAt("23:18")` is a Tuesday. "Names first" is a `ListScreen` that draws today's `AlarmListScreen` with
`alarms.orEmpty()`, and a `heapDigits` that returns "". Robolectric says that exact alarms aren't allowed until a test says otherwise, so
`ShadowAlarmManager.setCanScheduleExactAlarms(true)` stands in a `@Before`.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/MainViewModelTest.kt`, on `SchedulingRig` (T03; 27 October 2026, 06:30 UTC), from now on with
`AndroidJUnit4` and a plain `Application`, because of `SettingsStore`:

- `nothingIsKnownBeforeTheAlarmsAreRead` (A-12, R-179): `alarms.value` is null and `state.value` `Loading`. Collected, with an empty database:
  `Ready(emptyList())`. Before: an empty list from the start.
- `theWorstProblemReachesTheList`: `checkHealth(Phone(exactAlarms = false, alarmVolume = 0f))`: `problem` is `EXACT_ALARMS`; after
  `checkHealth(Phone())` null. Before: no `state`.
- `skippingAndTestingUseTheClockFromOutside`: an alarm at 07:00 on weekdays, `skipNext`: `skipDate` is 2026-10-27. `testAlarm()`: TEST at 06:30:10.
  Before: the day this computer has.
- `aPassedTestStaysOnThisPhone` (R-510): `markTestPassed()`; a second `SettingsStore` says true. `export()` has no `test_passed`, and the
  key is in "phone" of the device-protected storage, not in "settings". With a context on which "settings" throws, as in T18's
  `ColourSetTest`, both work too. Before: the name is there and always false.

New: `app/src/test/kotlin/com/ultimatealarm/app/data/UsualBedtimeTest.kt`, plain `Application` (R-516). Names first: always null, the setter does nothing.

- `theUsualBedtimeIsKept`: null at first; `setUsualBedtime(22:30)`: the flow has it, a second store on the same context too, and "settings" has
  `usual_bedtime` = "22:30". Null: both say null, and the key is gone. Before: null after setting.
- `theFileCarriesTheUsualBedtime`: after 23:45 `export()["usual_bedtime"]` is "23:45"; after null `export()` has no such key. `import` of "00:00": the flow
  has midnight. A map without the key, and one with "25:99" or "22:30:15", leave it there. Before: no such key.
- `aDamagedUsualBedtimeIsNone`: "settings" holds "soon", then "", then "22:30:15": a new store says null each time. Seen to fail with a bare `LocalTime.parse`.
- `theUsualBedtimeWaitsForTheFirstUnlock`: "settings" holds "22:30", and the context throws for it, as in T18's `ColourSetTest`. Building the store
  throws nothing. Then the context stops throwing: the same store says 22:30. Seen to fail with a flow that is made in the constructor.

New: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/ListBehaviourTest.kt`:

- `theLineSaysWhatRingsNext` (R-179, U-22): "Next: tomorrow, in 7 h 12 min", "06:30" stands above "04:50", and no text begins with "It’s". All
  off: "No alarm is on". Before: no such line.
- `theLineMovesOn`, with `rig.clock` (06:30), alarms at 06:31 and 08:00: "Next: today, in 1 min"; after `mainClock.advanceTimeBy(60_000)` "Next: today, in
  1 h 29 min". Before: no such line.
- `withNoAlarmOnTheListSaysTheTime` (R-179), at 06:30 with one alarm at 06:30 that is off: "No alarm is on" and below it "It’s 06:30.". No node
  has "Next alarm" or "asleep" in its text or description. `Ready(emptyList())`: "No alarm yet" and "It’s 06:30.". With
  `Phone(hours24 = false)` "It’s 6:30 AM.". Before: no such line.
- `theDigitsAreTheNextAlarmOrTheTime` (R-179): `heapDigits` with a ring at 06:30, read at 23:18: "0630". Without one: "2318", a minute later "2319".
  With 12 hours: "1118". Before: an empty text.
- `theTimeMovesOnWithoutAnAlarm` (R-179), all off, `rig.clock`, clock by hand, in PHONE. "The heap" is what `captureToImage()` has between the lower edge
  of "It’s …" and the upper edge of the first row. Its pixels are the same after 10 s and after 50 s. After 65 s "It’s 06:31." is there
  and the heap is another picture. Before: no heap. Seen to fail with `now` from a plain `remember { clock.instant() }`.
- `loadingSaysNothing` (A-12, R-179): `Loading`: no text with "No alarm" or "It’s", no "Test my alarm", no "New alarm"; the three buttons at the top are there. Before: "No
  alarms yet. Tap + to add one.".
- `theFirstAlarmIsOneTapAway` (U-16): `Ready(emptyList())` in PHONE, TURNED and SMALL: "No alarm yet", and a tap on "Set your first alarm" calls
  `pages.newAlarm` (after `performScrollTo()` in TURNED); no "Test my alarm". Before: the test is the largest button.
- `aSkipIsSaidInWords` (R-179, V-03): "Work" with `skipDate` 28 October: "Next: Thursday, in 1 day 8 h" (31 h 12 min, rounded up by T07), "Skips tomorrow"; a tap
  on "Don’t skip" hands over "Work". Before: only "Undo skip".
- `aSnoozeIsSaidInWords` (R-179, U-45): at 07:06, "Work" snoozed until 07:10: "Work rings again in 4 min", "Snoozed until 07:10", the switch is on, no "Skip
  next". The same with a one-time alarm without a name that is off: "Rings again in 4 min", on. Before: no such line.
- `everyAlarmThatIsOnSaysThatItWontRing` (R-123), the real `ListRoute`, 06:30: 07:00 on weekdays, 08:30 once, 09:15 off;
  `setCanScheduleExactAlarms(false)`. "Alarms won’t ring" and "Won’t ring today at 07:00" are there, "Won’t ring" twice, and no text contains "30 min".
  After `rig.away { setCanScheduleExactAlarms(true) }`: "Alarms won’t ring" and "Won’t ring" are gone, and "Next: today, in 30 min" is there. Another card
  stands there then, because Robolectric says no to full-screen alarms. Before: "in 30 min" in spite of the card.
- `theTestWaitsUntilAlarmsCanRing` (U-110), the same start: a tap on "Test my alarm" arms nothing, and `shadowOf(application).nextStartedActivity` has the
  action `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM`. Allowed and back: TEST is set for 06:30:10. Before: set the first time already.
- `aDoubleTapTouchesOneAlarmOnly`, clock by hand: the test's `switch` changes the list it shows. Tap the switch of "Work", 100 ms, tap the same place again: only
  "Work" was handed over. After 700 ms a tap there counts. The same with "Skip next" and with "Class" in second place on Thursday. Seen to fail
  with the guard taken out: the second tap switches the next alarm off.
- `theCardStaysWhileTheListScrolls` (R-123): twelve alarms, `Problem.EXACT_ALARMS`, scrolled to the last. In PHONE and TURNED the card is shown, in SMALL and in
  `Shape("low", 411, 300)` it isn't, but it is the first thing of the list. Before: it scrolls away everywhere.
- `theWholeCardIsTheButton` (U-120): a tap on the card's sentence calls `fix(EXACT_ALARMS)`. Before: nothing happens.
- `nothingDeletesByTouch` (U-03, U-147): no text "Delete". Before: once for each alarm.
- `aScreenReaderHearsWhichAlarm` (U-54, U-63, R-207): "06:30, Work, Weekdays, Math then Color Hunt, Normal. Edit"; its actions are "Skip next, alarm at
  06:30" and "Delete alarm at 06:30", and both hand over "Work". "Airport" only has "Delete alarm at 04:50", and its switch "Alarm at 04:50, Airport" is
  off. The card has `traversalIndex` -1. Before: "Alarm at 04:50 enabled", and "Delete" without a time.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/SnoozedQuestionTest.kt`: "Delete" is now called through the action of the row. Everything else stays and
guards R-104.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/ListScreenshotTest.kt`, each advanced by 7000 ms, when the heap has breathed and rests:

- `list_light` in all five shapes; `list_dark` in PHONE and TURNED; `list_light_graphite`, `list_light_cobalt`, `list_dark_graphite`, `list_dark_cobalt`.
- `list_empty_light` in PHONE, TURNED, SMALL, `list_empty_dark`, `list_empty_problem_light` with `Problem.EXACT_ALARMS` in PHONE and TURNED, `list_empty_short_light` in
  `Shape("short", 360, 640)`; `list_all_off_light` in PHONE and TURNED, `list_all_off_dark`; `list_loading_light`. All but the last with the time 23:18.
- `list_skipped_light`, `list_snoozed_light`, both in PHONE and SMALL; `list_question_light` in PHONE and SMALL.
- `list_wont_ring_light` in PHONE, TURNED, SMALL, `list_wont_ring_dark`; `list_both_light`, `list_disturb_dark`, `list_volume_light`, `list_type_light`, each
  with its `Problem` of T11.
- `list_tested_light`; `list_twelve_light` with `Phone(hours24 = false)`; `list_still_dark` with `Phone(noAnimations = true)`, not advanced.
- `list_end_light` in SMALL, scrolled to the end, "Work" with the name "Early shift at the hospital, take the blue folder and the keys";
  `list_low_light` in `Shape("low", 411, 300)`; `list_light` in `Shape.TURNED.copy(suffix = "turned_200", fontScale = 2f)`.

Check by hand, with `PKG=com.ultimatealarm.app.debug`:

- Put your captures beside the approved pictures, light and dark, upright and turned. What differs on purpose stands under "Decided here".
- Save alarms at 06:30 on weekdays and 07:15. "Skip next" on the first: the line, the heap and the order follow. Switch the first one off with a
  quick double tap: only this one is off.
- Snooze a ring from `adb shell am broadcast -a com.ultimatealarm.app.debug.CONTROL -p $PKG --es cmd alarm --ei minutes 1 --ez repeat true`: "… rings again
  in …", "Snoozed until …". Switch, row and "Delete" (with TalkBack) ask; the sheet looks like `list-snoozed-switch-off-light.png`.
- Switch every alarm off: "No alarm is on", "It’s …" and the heap with the time of the phone's own clock. Wait for the next minute: both follow, and
  only the digits that differ turn. Delete every alarm: "No alarm yet" with the same time. With TalkBack the line is read, the heap isn't.
- Just after a full minute, stay on the list for 10 s, then `adb shell dumpsys gfxinfo $PKG | grep "Total frames"` twice, 20 s apart: the number stays. Once with an
  alarm on, once with none on. The heap breathes once and rests.
- On an emulator with Android 12: `adb shell appops set $PKG SCHEDULE_EXACT_ALARM deny`: the card, "Won’t ring …" in the line and under each alarm that is on. "Test
  my alarm" and "Fix now" open Android's page. Allow it and go back: everything is as before, and `adb shell dumpsys alarm | grep $PKG` has the alarms. From
  Android 13 on this permission can't be taken away; there the tests have to do.
- TalkBack: with a problem the card is read first. One swipe goes to a row, the next to its switch. The menu "Actions" has "Skip next" and "Delete" with the time.
- 200 % text on a small phone, split screen, a tablet: every alarm, its switch and both buttons can be reached.
- `adb shell am kill $PKG` in the background, open it again: the list comes without "No alarm yet" flashing up. Record it with `adb shell screenrecord`.

The button "New alarm" alone, after a passed test, can't be reached by hand before T52; `list_tested_light` shows it.

Documents: this brief. For T58 to collect: `docs/DEMO.md` and `docs/STRINGS.md` name today's list and its buttons ("Undo skip", "Delete", the small +).

Done when:

- All tests above are green, and each one that isn't called a guard was seen to fail first for the reason given.
- `grep -rn "AlarmListScreen\|list_today" app/src` finds nothing, and `grep -n "Instant.now\|systemDefault" MainViewModel.kt` neither.
- `grep -n "\bDigits(" ListScreen.kt` finds one line.
- Every check by hand was done, and the pull request has the captures next to the approved pictures.

Found on the way:
