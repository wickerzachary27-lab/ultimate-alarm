# T53 List: undo, a running nap, what was missed, and messages

Status: open · Wave: 7 · Depends on: T06, T11, T14, T20, T23, T24, T33, T36, T41, T42, T43, T44 · Size: medium

Goal: A deleted alarm comes back with one tap, a running nap shows on top, a missed or cut-off alarm is named, and saving tells you when it
rings. Whatever the list has to say about an alarm stands below it, and it asks for a missing permission when an alarm is switched on. With no alarm
on, it says how long it is until the usual bedtime.

Answers: U-04, U-19, U-20, U-35, U-98, U-114, E-54, E-58.
Requirements: R-126 (what the list says), R-131 (after saving and switching on), R-135, R-136 (the card), R-183, R-184, R-185, R-218, R-516 (what the list says). It must keep R-104
(T28), R-123 and R-179 (T33), and R-172 (T14: how long a message stays).

Design: `docs/design/spec.md`, "Alarm list" with its table of cards. In `docs/design/screens/`: `list-saved-light.png`,
`large-text-small-phone-list-saved-light.png`, `list-deleted-light.png`, `list-alarm-problem-light.png`, `list-missed-light.png`, `nap-running-light.png`,
`nap-running-dark.png`; and for the words about the bedtime `list-empty-light.png`, `list-empty-dark.png`, `list-all-off-light.png`, `list-all-off-dark.png`,
`turned-list-empty-light.png`, `large-text-small-phone-list-empty-dark.png`. Restored alarms, the sheet that asks, and the line about a part that couldn't be read have no picture.

Decided here:

- **Nothing here stores or arms an alarm.** "Undo" calls `MainViewModel.restore()` (T20), "Cancel" `NapViewModel.cancel()` (T23). This task only decides what is said.
- **"Undo" brings back only the alarm its message names.** If another one was deleted meanwhile, it does nothing; that one's message follows at once.
- (seen) If "Undo" fails, "Saving didn’t work. Try again." stands there with "Undo" again. T20 forgets the alarm only once it is armed, so trying again works.
- (seen) After a working "Undo" no message comes. The alarm stands in the list again.
- (seen) Every saving says "Saved and switched on.", also if the alarm was on already: saving in the editor always switches it on (T24), and the sentence is true either way.
- (seen) Switching an alarm on in the list says nothing, because its row shows it. It only asks if a permission is missing.
- (seen) If alarms can't ring, the message is "Saved, but it can’t ring yet". The card above says why.
- **One card at a time above the list**, the first of: a problem that keeps alarms from ringing; restored alarms; a ring that was missed or cut off; any other problem. What keeps the
  next alarm silent comes before what is over.
- (seen) The button of a past ring follows its reason: "See what helps" if the phone stopped or paused the app or nobody knows, because the page behind it can help; "OK" if the phone was
  off or the app was updated. Either way the card doesn't come back. The whole card is the button (T14).
- (seen) "The phone stopped the app before you solved the challenge." is said only if Android's record says so. An update, a phone that was switched off, a pause and an unknown reason have
  sentences of their own.
- A card about a past ring, and the one about restored alarms, are drawn like a problem (`CardKind.NEEDS_ACTION`, T14), whatever the button says: somebody may have overslept.
- (seen) If the past ring wasn't today, its sentence begins with the day: "Yesterday. The phone was switched off."
- (seen) "Used Math this morning" before noon, "Used Math today" from noon on. The next day it is gone.
- (seen) Below an alarm every line that applies stands, in this order: "Won’t ring", "Part of this alarm couldn’t be read. Check it.", "Snoozed until …" or "Skips …", "No camera allowed: rings with
  Math", "Used Math this morning".
- (seen) The camera line stands only below an alarm that is on. The line about a part that couldn't be read also below one that is off.
- (seen) A missing permission is asked for each time an alarm is saved or switched on, one after the other if two are missing. "Not now" is one tap, and the alarm is saved and on already.
- The question doesn't outlive a killed app. The line below the alarm does, because it is worked out anew.
- (seen) With a nap and no alarm at all, the line, the digits and the nap's card stand above "No alarm yet".
- (heard) The digits of a nap say "Nap at 23:36, asleep".
- (seen) The line with the current time (T33) goes on with the usual bedtime, if one is set: "It’s 23:18. Bedtime in 27 min", and for four hours from that time on
  "It’s 23:18, past your bedtime" (ADR-080). While a nap runs, the nap is next and the whole line is left out.
- The time until then is real time, also in the nights when the clocks change. A bedtime that the clocks jump over counts from the first moment after the jump (02:30
  is 03:00 then), one that comes twice counts the first time, as with alarms (R-105, R-106).
- The short messages of T18, T28 and T33 that came as a Toast ("This alarm no longer exists", "The alarm couldn’t start. …", "Saving didn’t work. …") move into the same place. "Lock your phone now, the alarm rings in 10 seconds" (T34) stays a
  Toast.

Change:

**First commit: nothing that can be seen**

1. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/MainViewModel.kt`: two more constructor parameters at the end, `missed: MissedAlarms` (T44) and `mirror: ScheduleMirror`. Both are
   singletons: the coordinator writes what this page reads. `val snack = LookSnackHost()` (T14); here it
   survives turning the phone.
2. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ListMessages.kt` with `ListCard` and `listCard`. In `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ListScreen.kt` `ListActions.fix` becomes `card: (ListCard) -> Unit`, and what T33 drew
   from `state.problem` comes from `listCard(state)`.
3. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ListRoute.kt`: a last parameter `nap: NapViewModel = hiltViewModel()`. The tests that show the real route pass one on the rig:
   `app/src/test/kotlin/com/ultimatealarm/app/ui/main/AppNavTest.kt`, `SnoozedQuestionTest.kt` and `ListBehaviourTest.kt` in the same folder. `SchedulingRig.mainViewModel(context, coordinator)` (T33) hands over the two new
   parameters, and the `MissedAlarms` is the one `SchedulingRig` gives its coordinator (T44); with a second one the page would never hear of a missed ring. A last parameter
   `settings: SettingsStore = SettingsStore(context)` lets a test change a setting while the page is open.
   All pictures of the list stay as T33 left them in this commit.

**Second commit: what the page knows**

4. `MainViewModel`:
   - `state` also takes `repository.damaged` (T06), `missed.past` and `restored`. `restored` reads `mirror.alarmsRestored` (T36; the alarms are put back and the flag is set by T59) in `checkHealth`, so each time the list comes to the
     front, and with each new list from the database, because the alarms can come back while the list is open. In `runCatching`: false.
   - `pastSeen()` = `missed.markSeen()`. `restoredSeen()`: the card goes at once; `mirror.alarmsRestored = false` in `appScope.keepGoing("RESTORED_SEEN_FAIL")`. If that fails, the card is back the next time.
   - `suspend fun alarm(id: Long): Alarm?` = `repository.get(id)`, for the message after saving.
   - `state` fills `problem`, `testPassed`, `past`, `restored`, `damaged` and `usualBedtime` (`SettingsStore.usualBedtime`, T33). `nap` and `notes` stay empty there: `ListRoute` adds them with `copy`, because one comes from `NapViewModel` and the other needs a `Context`.
5. `ListMessages.notes(context, alarm, damaged, now, times)`:
   - damaged → `icon_warn`, `list_note_damaged`, `isProblem`.
   - the alarm is on or snoozed and `AppPermission.CAMERA` is in `PermissionNeeds.missingFor(context, alarm)` (T11) → `icon_warn`, `list_note_camera`, `isProblem`. The name is `Names.challenge(alarm.backup)` (T07), or Math if the replacement
     needs the camera itself (`backup.requirements`), as `ChallengeResolver` does it. A missing "Physical activity" gives no line: the steps are counted without it.
   - `ReplacementNotes.last(context, alarm.id)` (T43), `at` on today's date in the phone's zone → `icon_swap`, `list_note_used_morning` before 12:00, else `list_note_used_today`, with `Names.challenge(used)`.
   - `ListRoute` works them out with `remember(alarms, damaged, now, resumes)`; `resumes` counts up in the `LifecycleResumeEffect`, because a permission can change in Android's settings.

6. New: `domain/src/main/kotlin/com/ultimatealarm/domain/wake/UsualBedtime.kt`, as under "Provides". Looked at are the bedtime of yesterday, today and tomorrow in the zone, each
   `NextFireCalculator.resolve(date, AlarmSchedule(time), zone)`, which has the rules for the nights when the clocks change. The last one that isn't after `now` is less than four hours ago → `Past`; otherwise `In`, with the time until
   the first one after `now`. So at the bedtime itself it is `Past`, and exactly four hours later it counts again.

**Third commit: the page**

7. `ListRoute.kt`
   - `LaunchedEffect(result)`: `Saved(id)`: the alarm from `vm.alarm(id)`, `NextFireCalculator.nextFire`, then `snack.show(saved(…), icon_check, DONE)`, or with `canNotRing` `icon_warn`, FAILED; then the question (9). No next ring: no message. `Deleted(id)`: `showDeleted(id)`. `Gone`:
     `nav_alarm_gone`, `icon_hint`, PLAIN. Then `onResultRead()`.
   - `showDeleted(id)`: only if `vm.lastDeleted?.id == id`: `snack.show(deleted(…), icon_trash, PLAIN, undo)`. Also after "Delete" of a screen reader, and when `doneAfterRing` (T28) says DELETE. After a restart of the app there is nothing to bring back, so nothing is said.
   - `undo`: if `vm.lastDeleted?.id` is still `id`, `vm.restore()`; on failure `snack.show(saving_failed, icon_warn, FAILED, undo)`. It holds only the view model, never the page.
   - A switch, a skip or a deletion that fails: `saving_failed`, `icon_warn`, FAILED. `snoozed_failed` (T28) the same.
   - When the list leaves the screen for another page, `snack.clear()`; not when the phone is turned (`isChangingConfigurations`). Otherwise "in 7 h 12 min" would come back later, and wrong.
   - `card`: `Wrong` as T33's `fix`. `Restored`: `restoredSeen()`. `Past`: `pastSeen()`, and with "See what helps" `open.permissions()`. `cancelNap`: `nap.cancel()`.
   - A second tap does no harm: `LookSnack` runs `undo` once (T14), `restore()` has its own lock (T20), and `cancel()`, `markSeen()` and the flag may be repeated.
   - Before the first unlock after a restart Android doesn't open this page, so nothing here reads the database too early.
8. `ListScreen.kt`, `snack` goes to `LookPage`:
   - The clock line of T33 takes its text from `ListMessages.clock(…)`, with the same `now` as the digits, so that both change in the same moment. Place and look stay. If the line
     is too long, it breaks before "Bedtime" and nowhere after it, as in the large-text picture; the texts below see to that. The rule stays too that it stands there only if nothing rings next; a nap counts as next.
   - `nextRing` also takes the nap: if it ends before every alarm, `NextRing(at, alarm = null, again = false)`. The line: "Next: nap, in 18 min", or "Won’t ring today at 23:36". The digits show the nap's time.
     The alarm that rings next after it stays the large one on top, with "Skip next".
   - `NapCard` between the digits and the first alarm, in a wide window on top of the right column, side margin `Look.sizes.margin`: `icon_nap` 30 dp in `accent`, gap 12, "Nap rings at 23:36" in `text16Bold`, below it in `quiet` "in 18 min, with Math", right
     `SmallButton` "Cancel". With `bigText` the button stands below. While alarms can't ring: "Won’t ring at 23:36" (`nap_wont_ring`, T23) in `error`. The text is one for a screen reader, the button says "Cancel nap" (`nap_cancel`, T23).
     With it the digits' field begins 46 dp above the line's lower edge in place of 22, and the card comes 14 dp closer.
   - The card above: `ProblemCard` with the words below, at the place and by the rules of T33 (fixed; scrolling with `bigText` and in a low window).
   - `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmRow.kt`: the notes of `state.notes` in the order under "Decided here", drawn and read like T33's.
9. **The question.** After `Saved`, and after a switch to on that worked: `asking` (the alarm's id) and `answered` (names of permissions) in `rememberSaveable`. Asked for is the first of `PermissionNeeds.missingFor(context, alarm)` that isn't
   in `answered`; if there is none, `asking` is null. Worked out anew with `resumes`. Shown only while `RingingSession.state` is null. `AskSheet` in `ListMessages.kt` is a `LookSheet` (T14): title `permission.title`, text `permission.why` (T42) and
   what happens without it, buttons: `permission.button`, or "Open settings" if `PermissionFlow.buttonAction` says so (`main`), and "Not now". Back and a tap beside it are "Not now". Every answer puts the name into `answered`.
   - The first button: `Permissions.toRequest` has a name and `buttonAction` is REQUEST → `rememberLauncherForActivityResult(RequestPermission())` with `rationaleBefore` and `PermissionFlow.onResult`, as in T42's `PermissionsRoute`. Otherwise
     `SettingsPages.open(context, permission.systemPage)`.
   - Nothing of it touches the alarm. Notifications, full screen and battery are the card's.
10. `app/src/main/res/values/strings_list.xml` (T33), `_` is a no-break space:

   | Name | Text |
   |---|---|
   | `list_saved` | Saved and switched on. Rings %1$s, in_%2$s |
   | `list_saved_cannot_ring` | Saved, but it can’t ring yet |
   | `list_deleted` | Alarm %1$s deleted |
   | `list_next_nap`, `list_nap_spoken` | Next: nap, in_%1$s · Nap at %1$s, asleep |
   | `list_nap_rings`, `list_nap_in`, `list_nap_cancel` | Nap rings at %1$s · in_%1$s, with %2$s · Cancel |
   | `list_now_bedtime`, `list_now_past` | It’s %1$s. Bedtime_in_%2$s · It’s %1$s, past your bedtime |
   | `list_note_damaged` | Part of this alarm couldn’t be read. Check it. |
   | `list_note_camera` | No camera allowed: rings with %1$s |
   | `list_note_used_morning`, `list_note_used_today` | Used %1$s this morning · Used %1$s today |
   | `list_restored_title`, `list_restored_button` | Your alarms were restored · OK |
   | `list_restored_text` | The file they were in was damaged. They ring with Math until you choose again, and your statistics start over. |
   | `list_cut_off`, `list_cut_off_unnamed` | %1$s was cut off at %2$s · An alarm was cut off at %1$s |
   | `list_missed`, `list_missed_unnamed` | %1$s didn’t ring at %2$s · An alarm didn’t ring at %1$s |
   | `list_cut_stopped` | The phone stopped the app before you solved the challenge. |
   | `list_cut_updated`, `list_cut_off_phone`, `list_cut_paused` | The app was updated while it rang. · The phone was switched off while it rang. · Android paused the app while it rang. |
   | `list_cut_unknown` | It stopped before you solved the challenge. The phone doesn’t say why. |
   | `list_missed_off`, `list_missed_updated`, `list_missed_paused` | The phone was switched off. · The app was being updated. · Android had paused the app. |
   | `list_missed_stopped`, `list_missed_unknown` | The phone had stopped the app. · The phone didn’t let it ring. |
   | `list_past_day` | %1$s. %2$s |
   | `list_past_help`, `list_past_ok` | See what helps · OK |
   | `list_ask_exact` | %1$s Without it, this alarm won’t ring. |
   | `list_ask_camera` | %1$s Without it, this alarm rings with %2$s. |
   | `list_ask_activity` | %1$s Without it, the steps are counted less exactly. |
   | `list_ask_settings`, `list_ask_later` | Open settings · Not now |

   Names and times of a past ring: `PastRing.label`, `times.say(at)`, and `times.pastDay(date)` if it wasn't today. "OK" is written twice on purpose: two cards, two meanings. `list_missed_unknown` belongs to "See what helps".

Provides:

- For T57: `Heap` in `ListScreen.kt` is still the one call of `Digits`; it also shows a nap. For T58: all texts above.
- Package `com.ultimatealarm.domain.wake`:

  ```kotlin
  sealed interface UsualBedtime {
      data class In(val left: Duration) : UsualBedtime      // always more than zero
      data object Past : UsualBedtime                        // from the bedtime on, for PAST_FOR
      companion object { val PAST_FOR: Duration = Duration.ofHours(4); fun at(time: LocalTime, now: Instant, zone: ZoneId): UsualBedtime } }
  ```
- Package `com.ultimatealarm.app.ui.main`:

  ```kotlin
  sealed interface ListCard { data class Wrong(val problem: Problem) : ListCard; data object Restored : ListCard; data class Past(val ring: PastRing) : ListCard }
  fun listCard(state: ListState.Ready): ListCard?
  object ListMessages {
      fun saved(res: Resources, next: Instant, now: Instant, canRing: Boolean, times: Times): String
      fun deleted(res: Resources, alarm: Alarm, times: Times): String
      fun clock(res: Resources, now: Instant, zone: ZoneId, usualBedtime: LocalTime?, times: Times): String       // "It’s 23:18. Bedtime in 27 min"
      fun notes(context: Context, alarm: Alarm, damaged: Boolean, now: Instant, times: Times): List<AlarmNote> }
  class ListActions(pages: OpenPage, open, switch, skip, dontSkip, delete, test, card: (ListCard) -> Unit, cancelNap: () -> Unit)      // the others as in T33
  data class NextRing(val at: Instant, val alarm: Alarm?, val again: Boolean)                                                     // alarm is null for a nap
  MainViewModel(repository, coordinator, appScope, settings, clocks, missed: MissedAlarms, mirror: ScheduleMirror)
  val MainViewModel.snack: LookSnackHost;  fun MainViewModel.pastSeen();  fun MainViewModel.restoredSeen()
  ListState.Ready(alarms, problem, testPassed, nap: Nap? = null, past: PastRing? = null, restored: Boolean = false, damaged: Set<Long> = emptySet(), notes: Map<Long, List<AlarmNote>> = emptyMap(), usualBedtime: LocalTime? = null)
  @Composable fun ListScreen(state: ListState, actions: ListActions, clock: Clock, snack: LookSnackHost? = null)
  @Composable fun ListRoute(open: OpenPage, result: PageResult?, onResultRead: () -> Unit, vm: MainViewModel = hiltViewModel(), nap: NapViewModel = hiltViewModel())
  ```

Leave alone:

- How an alarm is stored, armed, deleted and brought back: T03, T20, T28. `AlarmCoordinator.kt` and `AlarmRepository.kt` aren't touched.
- The notification about a missed alarm: T44. The note on the ringing screen: T43. Putting damaged alarms back: T59, in this wave; this task doesn't wait for it.
- The camera card in the editor: T46. The page "Permissions and battery": T42.
- How the usual bedtime is stored: T33. Where it is set: T48, in this wave; this task doesn't wait for it.

Tests first:

"The real route": `ListRoute` in `screen`, a `ScreenRig(checkAccessibility = true)` (T07, T09), with one `coordinator = rig.coordinator()` and `rig.mainViewModel(context, coordinator)` on `rig`, a `SchedulingRig` (T03: Tuesday, 27 October 2026, 06:30 UTC) and a `NapViewModel` on the same coordinator and mirror. Every `rescheduleAll` below is that coordinator's. "A new view model" is a second `rig.mainViewModel(context)`, as after a restart. Exact alarms are allowed in a `@Before`, as in T33;
the camera isn't, because Robolectric gives no permission by itself. A is "Work", 07:15 on weekdays, Math; C is "Color", 08:00 on weekdays, Color Hunt. "Before" means after the first commit, where `notes` is empty and `listCard` knows only `Wrong`.

New: `domain/src/test/kotlin/com/ultimatealarm/domain/wake/UsualBedtimeTest.kt` (R-516), zone Europe/Berlin. Names first: `at` always says `In(Duration.ZERO)`, so each one fails.

- `itCountsDownToTheNextBedtime`: bedtime 23:45, at 23:18: 27 min; at 23:44:30: 30 s; at 04:00: 19 h 45 min. Bedtime 00:15, at 23:50: 25 min.
- `itIsPastForFourHours`: bedtime 23:45: at 23:45:00, at 00:10 and at 03:44:59 `Past`; at 03:45:00 20 h. Bedtime 00:00: at 00:00 `Past`, at 23:59 1 min.
- `theClocksGoBack`, the night to 25 October 2026 (03:00 becomes 02:00): at 00:00, bedtime 04:00: 5 h. Bedtime 02:30: 2 h 30 min, and at the second 02:30 `Past`. Bedtime 23:00 the evening
  before: at the first 02:00 `Past`, at the second one, four hours after it, 21 h.
- `theClocksGoForward`, the night to 28 March 2027 (02:00 becomes 03:00): at 00:00, bedtime 04:00: 3 h. Bedtime 02:30, which doesn't exist then: 2 h, and at 03:00 `Past`.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/ListBehaviourTest.kt`:

- `theListSaysHowLongUntilBedtime` (R-516), `ListScreen` at 23:18, all alarms off: with 23:45 "It’s 23:18. Bedtime in 27 min" stands under "No alarm is on"; with 23:00 "It’s 23:18, past your bedtime";
  with null "It’s 23:18.". `Ready(emptyList(), usualBedtime = 23:45)`: the same first sentence, and "No alarm yet". With `screen.clock` (06:30) and 07:00: "It’s 06:30. Bedtime in 30 min", after
  `mainClock.advanceTimeBy(60_000)` "It’s 06:31. Bedtime in 29 min". Before: "It’s 23:18." each time.
- `theBedtimeStaysAwayWhileSomethingRingsNext` (R-516), 23:18, bedtime 23:45: with "Work" on, and with all off and a nap until 23:36: no text begins with "It’s" or has "edtime" in it. All off without the nap: it is there.
  Before: with the nap it is there too.
- `savingSaysWhenItRings` (R-183, U-19, U-114), the real route with `Saved(1)`: "Saved and switched on. Rings today at 07:15, in 45 min". With exact alarms not allowed: "Saved, but it can’t ring yet", and the sheet
  "Alarms & reminders" with "Without it, this alarm won’t ring." (R-135). Before: no message.
- `undoBringsTheAlarmBackArmed` (R-183, U-04): A with chain, snooze rules, a code and a skip for 28 October. Note the row and `rig.scheduler.armed`; "Delete alarm at 07:15" through the row's action: "Alarm 07:15 deleted", no row, nothing armed for 1. Tap "Undo": the row is equal to before,
  with its id, MAIN is set for 07:15, "Work" stands in the list. After 10 s without a tap "Undo" is gone. Before: no "Undo".
- `aFailedUndoCanBeTriedAgain` (R-183): `rig.scheduler.failSchedule = true`, "Undo": "Saving didn’t work. Try again." and "Undo" are there. `failSchedule = false`, "Undo": one row, armed. Before: no "Undo".
- `undoBringsBackOnlyItsOwn`: delete A, then `vm.delete(C)` directly, "Undo": both stay deleted. Seen to fail without the comparison: C comes back.
- `theMessageSurvivesTurningButNotAnotherPage`: `screen.recreate(Shape.TURNED)`: the message is there. The route leaves the composition and comes back: it isn't.
- `aDeletionThroughTheChallengeCanBeUndone` (R-183): A snoozed; a pending dismissal of A with `then = DELETE` (T28) and `rescheduleAll`: "Alarm 07:15 deleted", "Undo" brings it back. Before: nothing is said.
- `whatFailsIsSaidInTheList`: `rig.dao.fail = true`, tap a switch: the message in the list, and `ShadowToast.getLatestToast()` is null. Before: a Toast.
- `aNapIsTheNextRing` (R-184, U-20), at 23:18 with `ListSamples.all`, nap 23:36: "Next: nap, in 18 min", "Nap rings at 23:36", "in 18 min, with Math", "Nap at 23:36, asleep"; "06:30" has "Skip next". "Cancel" calls `cancelNap` once. Nap at 07:00 tomorrow: the line is about 06:30, the card is there. No alarm
  on: "Next: nap, in 18 min". Before: no card, and the line is about 06:30.
- `theNapGoesWhenItIsCancelled`, the real route: `nap.start(20)`, "Cancel": no card, and NAP isn't armed any more. Before: no "Cancel".
- `oneCardAtATime` (R-136, R-185): EXACT_ALARMS, restored, a past ring and LOW_VOLUME in turn taken away from `Ready`: the headings are "Alarms won’t ring", "Your alarms were restored", "Work was cut off at 06:34", "Alarm volume is very low". Before: the past ring and the restored alarms have no heading.
- `okForRestoredAlarmsIsRemembered` (R-136), the real route, `rig.mirror.alarmsRestored = true`: the card is there, also in a new view model on the same rig. "OK": it is gone, the flag is false, a new view model has none. Set to true while the list is open, then a new alarm is stored: the card comes. Before: no card.
- `aPastRingStaysUntilItIsAnswered` (R-185, E-58), the real route: a MAIN of A from Monday, 22:00, in `rig.mirror`, `rescheduleAll` once, in the same boot. T44 looks for rings that never began at every reschedule, without a restart too, and this one is older
  than six hours, so it is reported and not made up for. "Work didn’t ring at 22:00", and the sentence begins with "Yesterday. ". After `screen.recreate()` still there. Tap the card: gone, also in a new view
  model; with "See what helps" `open.permissions` was called once. Before: nothing is said.
- `everyReasonHasItsSentence` (R-185): for the ten pairs of `cutOff` and `Why` the sentence and the button of the table; without a name "An alarm was cut off at 06:34". "before you solved the challenge" together with "The phone stopped the app" stands only at STOPPED_BY_PHONE and cut off.
- `aMissingPermissionIsAskedForAfterSwitchingOn` (R-131, R-135, E-54), the real route, C off: tap its switch. C is on and armed; the sheet says "Camera", what it is for, and "Without it, this alarm rings with Math.". `shadowOf(activity).lastRequestedPermission` is null. "Allow camera": now it is the camera. The same start, "Not now": no sheet, C is on and armed. The same with
  `Saved(2)`. Before: nothing is asked.
- `aFinalNoLeadsToTheSettings` (R-131): `PermissionFlow.onResult` with a refusal and `rationaleBefore = true`: the button is "Open settings", and the next activity has `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`.
- `nothingIsAskedWhileAnAlarmRings` (R-131): `RingingSession.begin(RingState(9, …))`, switch C on: no sheet. `RingingSession.end()`: the sheet. Seen to fail without the condition. `end()` in `@After`.
- `theNotesInTheirOrder` (R-126, R-218, U-98): C is in `damaged`, the camera isn't allowed, and `ReplacementNotes.put` says Math, NO_PERMISSION, today 06:00: "Part of this alarm couldn’t be read. Check it.", "No camera allowed: rings with Math", "Used Math this morning", from top to bottom, and the row's words have them in this order. With the camera as its own
  replacement: also "rings with Math". C off: the first and the last. Before: none.
- `usedIsGoneTheNextDay` (R-218): `at` 26 October 23:59: no line. 27 October 13:00, read at 14:00: "Used Math today".
- `theDamagedNoteGoesAfterSaving` (R-126), the real route, with T06's `map` that throws for id 1: the line is below A. Switch A off and on: it is gone. Before: no line.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/MainViewModelTest.kt`: `restoredIsReadWithEachList` and `aFlagThatCantBeWrittenComesBack` (`rig.mirror.failWrites = true`, `restoredSeen()`: no crash, a new view model says true).
`theUsualBedtimeReachesTheList` (R-516): `setUsualBedtime(23:45)` on the store the view model was given: `Ready.usualBedtime` is 23:45 without another call; with null it is null again. Before: always null.

`AppNavTest.kt`: `theListSaysThatTheAlarmIsGone` (T18) finds the sentence in the list instead of a Toast. `SnoozedQuestionTest.kt`: the same for `snoozed_failed`.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/ListScreenshotTest.kt`, as T33 has it there:

- `list_saved_light` in PHONE, SMALL, TURNED; `list_deleted_light`; `list_failed_light`, with "Undo".
- `list_nap_light` in PHONE, SMALL, TURNED; `list_nap_dark`; `list_nap_empty_light`; `list_nap_wont_ring_light`.
- `list_missed_light` in PHONE and SMALL (cut off, stopped by the phone), `list_missed_ok_light` (phone off, yesterday), `list_restored_light` in PHONE and SMALL.
- `list_alarm_problem_light`: as the approved picture, "Airport" on, without the camera, "Work" used Math. `list_damaged_light`: "Class" with the line of T06.
- `list_ask_light` in PHONE, SMALL, TURNED.
- At 23:18 with the bedtime 23:45: `list_bedtime_empty_light` in PHONE, TURNED and SMALL, `list_bedtime_empty_dark`, `list_bedtime_off_light`, `list_bedtime_off_dark`. With 23:00: `list_bedtime_past_light`, all off,
  in PHONE and SMALL. T33's pictures of both pages, without a bedtime, stay as they are.

Check by hand, with `PKG=com.ultimatealarm.app.debug` and `c() { adb shell am broadcast -a com.ultimatealarm.app.debug.CONTROL -p $PKG --es cmd "$@"; }` (a function, because zsh doesn't split a variable into words):

- Save an alarm, delete it in the editor, "Undo": `adb shell dumpsys alarm | grep $PKG` is as before. Delete again, press Home, come back after 30 s: no message, no alarm.
- Start a nap of 10 min: line, digits and card. Turn the phone. "Cancel": `dumpsys alarm` has no nap any more.
- `c alarm --ei minutes 2`, let it ring, run `kill_app` of `scripts/e2e-lib.sh` (T09) and wait until it sounds again; solve it. The card names the ring, and a tap leads to "Permissions and battery". Which reason is said follows Android's record (Android 11 and later).
- A missed alarm, on an emulator image that allows `adb root`: set an alarm in the app for half an hour from now. `adb root`, `adb shell settings put global auto_time 0`, `adb shell am force-stop $PKG` (it takes
  the alarm away from Android, so it can't ring late), `adb shell 'date @$(($(date +%s) + 25200))'`, seven hours on. Open the app: "… didn’t ring at …". Tap the card, close the app, open it: no card. Afterwards `adb shell settings put global auto_time 1`.
- `adb shell pm revoke $PKG android.permission.CAMERA`; switch a Color Hunt alarm on: the sheet, then Android's question. Refuse twice: "Open settings". The line below the alarm stays until the camera is allowed.
- Let that alarm ring without the camera: afterwards "Used Math this morning" or "… today" stands below it.
- The usual bedtime, with every alarm switched off: in the settings once T48 is in; until then save the alarms to a file, put `"usual_bedtime": "…"` with a time a few minutes ahead into its
  settings and load it. The list counts down every minute, and from that time on it says "past your bedtime". Start a nap: the line is gone. "Cancel": it is back. `adb shell dumpsys alarm | grep $PKG` has
  nothing for the bedtime.
- TalkBack: every message is read once, and "Undo" can be reached before it goes (20 s). The card is read first. 200 % text on a small phone: with card, nap and message together everything can still be scrolled to.

Restored alarms can be seen by hand only with T59: its own check by hand ends with this card. Until both are in `main`, the tests and `list_restored_light` have to do. A phone maker that stops the app can't be shown on an emulator; `kill_app` stands in for it, and nobody can check more before 1.0.

Documents: this brief. ADR-079, ADR-080, ADR-042 and the rows of `docs/SPEC.md` are written. For T58 to collect, `CHANGELOG.md`: "A deleted alarm can be brought back.", "The list shows a running nap, a missed alarm, and when a saved alarm rings.", "With no alarm on, the list shows the time and how long it is until your usual bedtime."

Done when:

- All tests above are green, and each one that isn't called a guard was seen to fail first for the reason given.
- In `ListRoute.kt` the only Toast left is `test_alarm_scheduled`.
- `git diff` of the pull request has no change in `scheduling/` and none in `AlarmRepository.kt`.
- Every check by hand was done, and the pull request has the captures next to the approved pictures named under "Design".

Found on the way:
