# T48 The bedtime reminder comes on time and says what for

Status: open · Wave: 7 · Depends on: T08, T29, T33, T34, T44, T45 · Size: medium

Goal: The reminder comes to the minute and names its times: "Asleep by 22:30 gives you 8 h before your 06:30 alarm." An alarm in
the evening no longer takes it away from the next morning, and the settings say when it comes, or why it doesn't. A second row
takes a usual bedtime, to which the list counts down while no alarm is on.

Answers: E-36, E-44, E-71, U-49, U-124. Requirements: R-500. Partly: R-516, the row that sets it. T33 stores it and shows the
current time on the list, T53 the time until it.

Design: `docs/design/spec.md`, "Settings." (*Bedtime reminder* and *Usual bedtime*) and the line "Bedtime" in the table under
"Outside the app". Picture: `docs/design/screens/settings-bedtime-light.png`; the page's code are the rows `bed` and `usual` of
the settings in `docs/design/assets/code/screens-home.js`. ADR-070 has the reasons for the reminder, ADR-080 those for the usual
bedtime.

Decided here:

- (seen) Only the first alarm of a day that rings from 3:00 until before 12:00 counts (R-500). Someone who works at night and
  sleeps by day gets no reminder, and the settings say so. A choice for each alarm was turned down: one more setting in an
  editor that is already long.
- (seen) "The first of the day" means the whole day, also if it has already rung. With alarms at 4:00 and 11:30, nobody is told
  at 7:15 to go to bed for 11:30.
- (seen) The settings have four answers: the next reminder; "too late" for the next alarm and none after it; no morning alarm;
  notifications off. The last two have a button. Notifications off comes first, because then the other answers would promise
  something that can't be seen.
- (seen) The button for "no morning alarm" goes back to the list, where an alarm can be added, switched on or moved. It uses the
  activity's own Back, so that neither a route nor SettingsPage gets a new parameter.
- (seen) If the alarm's time is already past when the reminder comes, which only happens after the clock was changed, nothing is
  shown.
- (seen) **"Usual bedtime" is a row of its own below the reminder, and neither changes the other.** It is there with the
  reminder off, with notifications off and without any alarm, because it is for the evenings without one. It rings nothing and
  sends nothing, so it arms nothing.
- (seen) Switched on, it starts at 22:30. − and + move it by 15 minutes, round the clock: 00:00 follows 23:45, and no button is
  ever at its end. Switching it off forgets the time, and on again starts at 22:30.
- `setExactAndAllowWhileIdle`, and never `setAlarmClock`: a reminder must not stand in the status bar as an alarm, nor be "the
  next alarm" for other apps (R-003 speaks of what rings). Without the permission for exact alarms it is set as today and can be
  up to an hour late; the list already warns about that permission.
- The reminder isn't mirrored and isn't made up for after a restart. "Time to wind down" in the morning helps nobody.
- Before the first unlock nothing is set, because the setting can't be read. The unlock sets it with everything else, as today.

Change:

1. First commit, pictures only: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/settings/BedtimeScreenshotTest.kt` with the
   section as T34 left it: `bedtime_off`, `bedtime_on`.

2. `domain/src/main/kotlin/com/ultimatealarm/domain/wake/Extras.kt`: `BedtimeReminder`, see "Provides".
   - For each alarm, its rings with `NextFireCalculator.nextOccurrence`, called again and again with the last result, until 8
     days after `now`. One without repeat days has only its first: for it `nextOccurrence` gives the same time on every
     following day. It leaves out alarms that are off and a skipped day (T20), and it doesn't look at a snooze.
   - Where it starts: a repeating alarm one millisecond before today's midnight in `zone`, one without repeat days at `now`.
     Otherwise one that rings once and whose time is over today would count for today, although it rings tomorrow.
   - Of these, the ones whose local time is at or after 3:00 and before 12:00; of each day the earliest; if two ring at the same
     minute, the lower id.
   - `asleepBy = ringsAt − sleep`, `at = asleepBy − WIND_DOWN`. `sleepMinutes` is held between 4 and 12 hours. Real hours: in
     the night in which the clocks change, 8 h are still 8 h.
   - `next`: the earliest `at` after `now`. `tooLate`: only if `next` is null, the first one whose `ringsAt` is still ahead.
   - `BedtimePlanner.reminderAt` goes; the constants stay, other files use them.

3. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmScheduler.kt`
   - Interface: `fun remind(reminder: BedtimeReminder) = schedule(Bedtime.ID, AlarmEventKind.BEDTIME, reminder.at)`. The body is
     for the tests: `FakeScheduler` (T03) finds the reminder in `armed` without a change.
   - AndroidAlarmScheduler overrides it: `setExactAndAllowWhileIdle(RTC_WAKEUP, …)` if `canScheduleExact()`, else
     `setAndAllowWhileIdle`. If the exact call throws a SecurityException because the permission was just taken away, the other
     call follows. Log `SCHEDULE_REMINDER at=… exact=…`.
   - The intent is the one of `operationIntent` with two more extras, so `cancel(Bedtime.ID, BEDTIME)` still takes it back:
     extras don't belong to a PendingIntent's identity. With `FLAG_UPDATE_CURRENT`, or the old times would stay in it.
   - **`schedule` isn't touched.** It sets what rings, and the reminder has a function of its own so that nobody takes one call
     for the other.

4. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt`: `scheduleBedtime` gets the alarms, `now` and the
   zone in place of the events: cancel, then `BedtimeReminder.next(alarms, sleep, now, zone)?.let(scheduler::remind)`. It stays
   inside the function that does the reschedule (`arm`, T03), so each reschedule sets it anew. **All of it, the reading of
   `sleep` too, stands in one `runCatching`**, log `REMINDER_FAIL`. It runs after the alarms are set and before the mirror is
   written. An exception there would leave the old mirror: every save would say that it didn't work, and after a restart a new
   alarm would be missing until the first unlock.

5. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmReceiver.kt`: `const val EXTRA_ASLEEP_BY = "asleep_by"`, `const
   val EXTRA_RINGS_AT = "rings_at"`, Long, milliseconds. BEDTIME calls `BedtimeNotification.show`, in `safely` as today. If one
   of them is missing, it shows the title without the sentence.

6. New: `app/src/main/kotlin/com/ultimatealarm/app/wake/BedtimeNotification.kt`
   - Number `Notifications.ID_BEDTIME` (1003), type `Notifications.CHANNEL_REMINDERS`, as today. Times with `Times.of(context,
     clock).say` (T07), the length with `Durations.of(context.inEnglish().resources, …)` (T09). `BigTextStyle`, so that the
     sentence isn't cut off. A tap opens the app and takes it away. Never throws.
   - `isOff(context)`: the app's notifications are off, or this type is.

7. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/BedtimeViewModel.kt`: `next` and `look`, see "Provides". `next`
   is made from `SettingsStore.bedtime`, `AlarmRepository.observe()`, the clock and what `look` was told last, with the same
   `BedtimeReminder` that AlarmCoordinator uses. Nothing is read back from AlarmManager. And `usual` with `changeUsual`: it
   calls `SettingsStore.setUsualBedtime` (T33) at once and nothing else, no coordinator and no waiting.

8. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/BedtimeSection.kt`
   - `BedtimeSection(vm = hiltViewModel())` keeps its signature. It draws both rows with a `RowLine` (T13) between them, so
     SettingsPage isn't touched.
   - **`BedtimeSection` with plain values: every new parameter has a default, so that the call in T34's
     `SettingsScreenshotTest.kt` compiles as it is.** T49 has that file in this wave.
   - `UsualBedtimeRow`: `SwitchRow(bedtime_usual, icon_snooze, detail = bedtime_usual_about)`. On: `onChange(22:30)`; off:
     `onChange(null)`. While it is on, below it `StepsRow(name = bedtime_usual, text = Times.say(time), step = 15)`, 4 dp above
     and 16 below, as under "Sleep". `StepsRow` cuts to its range and switches a button off at the end, so `value = minutes of
     the day + 1440` and `range = 0..4320`, and back with `Math.floorMod(value, 1440)`.
   - For the reminder: it calls `vm.look(BedtimeNotification.isOff(context))` in a `LaunchedEffect(rememberNow(clock))` (T23),
     so at every full minute and whenever the page comes to the front, also back from Android's settings.
   - With the switch on, below the steps of "Sleep 8 h", 12 dp away: one line, `text16Bold`, `Look.colors.accent`, polite live
     region. Below it, 12 dp away, a `SmallButton` (T13) where the table has one.
   - While `next` is null and the switch is on, the line is left out. That is only the moment before the alarms are read.

   | `next` | Line | Button |
   |---|---|---|
   | `At` | `bedtime_next_at` with `Times.dayAt(at)`, `Times.say(ringsAt)` | none |
   | `TooLate` | `bedtime_next_too_late` with `Times.say(ringsAt)`, `Durations.of(ringsAt − at)` | none |
   | `NoMorningAlarm` | `bedtime_next_none` with `Times.say` of 3:00 and 12:00 | `bedtime_next_none_button`: `LocalOnBackPressedDispatcherOwner`, `onBackPressed()` |
   | `NotificationsOff` | `bedtime_next_off`, with `R.drawable.icon_warn` before it | `bedtime_next_off_button`: `SettingsPages.open(context, SystemPage.NOTIFICATIONS)` (T11) |

9. New: `app/src/main/res/values/strings_bedtime.xml`

   | Name | Text |
   |---|---|
   | `bedtime_note_title` | "Time to wind down" |
   | `bedtime_note_text` | "Asleep by %1$s gives you %2$s before your %3$s alarm." |
   | `bedtime_next_at` | "Next reminder: %1$s, for your alarm at %2$s" |
   | `bedtime_next_too_late` | "No reminder before your alarm at %1$s: it rings in less than %2$s." |
   | `bedtime_next_none` | "No reminder: no alarm is on between %1$s and %2$s." |
   | `bedtime_next_none_button` | "Go to your alarms" |
   | `bedtime_next_off` | "No reminder can come: notifications are off." |
   | `bedtime_next_off_button` | "Turn on notifications" |
   | `bedtime_usual` | "Usual bedtime" |
   | `bedtime_usual_about` | "Your list counts down to it while no alarm is on" |

   The texts of the row "Bedtime reminder" stay in `strings_settings.xml` (T34), which T49 changes in the same wave.
   `bedtime_title` and `bedtime_text` in `strings.xml` have no use any more; T56 deletes them.

Provides:

- Package `com.ultimatealarm.domain.wake`:

  ```kotlin
  data class BedtimeReminder(val at: Instant, val asleepBy: Instant, val ringsAt: Instant, val alarmId: Long) {
      companion object {
          fun next(alarms: List<Alarm>, sleepMinutes: Int, now: Instant, zone: ZoneId): BedtimeReminder?
          fun tooLate(alarms: List<Alarm>, sleepMinutes: Int, now: Instant, zone: ZoneId): BedtimeReminder?
      }
  }
  ```

- `AlarmScheduler.remind(reminder: BedtimeReminder)`; `AlarmReceiver.EXTRA_ASLEEP_BY`, `EXTRA_RINGS_AT`.
- For T56, package `com.ultimatealarm.app.wake`: `object BedtimeNotification { fun show(context: Context, asleepBy: Instant?,
  ringsAt: Instant?, clock: Clock = Clock.systemDefaultZone()); fun isOff(context: Context): Boolean }`. From here on nothing
  calls `Notifications.bedtime`, and T56 deletes it. The type "reminders" stays; T56 gives it its new name and sentence.
- Package `com.ultimatealarm.app.ui.main.settings`:

  ```kotlin
  sealed interface BedtimeNext {
      data class At(val reminder: BedtimeReminder) : BedtimeNext
      data class TooLate(val reminder: BedtimeReminder) : BedtimeNext
      data object NoMorningAlarm : BedtimeNext
      data object NotificationsOff : BedtimeNext
  }
  // BedtimeViewModel
  val next: StateFlow<BedtimeNext?>          // null: the switch is off, or the alarms aren't read yet
  fun look(notificationsOff: Boolean)        // now is a new "now"
  val usual: StateFlow<LocalTime?>           // null: off
  fun changeUsual(to: LocalTime?)            // stored at once; touches no alarm and no reminder
  @Composable fun BedtimeSection(setting: BedtimeSetting, onChange: (BedtimeSetting) -> Unit, next: BedtimeNext? = null, onFix: () -> Unit = {},
      clock: Clock = Clock.systemDefaultZone(), usual: LocalTime? = null, onUsual: (LocalTime?) -> Unit = {})
  @Composable fun UsualBedtimeRow(time: LocalTime?, onChange: (LocalTime?) -> Unit)
  ```

  `onFix` is the button of whatever `next` is. If T34's test hands `onChange` over behind the brackets, `onChange` goes to the
  end of the list.

Leave alone:

- `schedule`, `setAlarmClock` and everything that rings. A mistake here may cost a reminder, never an alarm:
  `aBrokenReminderCostsNoAlarm` holds that.
- SettingsPage, SettingsRoute, the row of the reminder and its steps, and the half second after the last tap (T34).
- How the usual bedtime is stored: `SettingsStore.kt` (T33). What the list says about it: T33 and T53. The file: T49.
- `SettingsScreenshotTest.kt`: T49.
- Naps and the test alarm: they aren't in the list of alarms and so never count.

Tests first: New names get a body first that does what today's code does.

- `domain/src/test/kotlin/com/ultimatealarm/domain/wake/ExtrasTest.kt`, UTC; `now` is Sunday, 6 December 2026, 20:00, if nothing
  else is said
  - `anEveningAlarmDoesNotCount`, the first one written: at 12:00, a one-time alarm at 23:30 and one at 7:00, 8 h. Expected
    22:45 on the 6th, for 7:00. Today 15:15, for 23:30 (E-44).
  - `anEveningAlarmTakesNothingAway`: at 15:00 with 22:50 and 7:00. Expected 22:45. Today null, because 14:35 is past (E-71).
  - `bedtimeIsAlarmMinusSleepMinusWindDown`, rewritten for the new function with the old numbers: 7:00 and 8 h give 22:45 and
    "asleep by" 23:00; 1 h counts as 4 h, so 02:45; 24 h count as 12 h, so null; no alarm, null. A guard for the formula of
    R-500.
  - `aMorningGoesFromThreeToTwelve`: one alarm each at 2:59, 3:00, 11:59 and 12:00; only the middle two give a reminder. Of 6:30
    and 7:15, 6:30 counts.
  - `theNextNightIsTaken`: at 23:00 with an alarm at 7:00 from Monday to Friday. Expected Monday 22:45 for Tuesday. Today null.
  - `whatHasRungTodayWasTheFirst`: Monday 5:00, daily alarms at 4:00 and 11:30, 4 h. Expected Monday 23:45 for Tuesday 4:00, and
    not Monday 7:15.
  - `offSkippedAndSnoozed`: an alarm that is off gives null; a daily 7:00 with `skipDate` on the 7th gives the 7th, 22:45, for
    the 8th; a snooze changes nothing.
  - `eightHoursAreEightHours`: Europe/Berlin, 24 October 2026, 20:00 local, a one-time alarm at 7:00: "asleep by" is 00:00 on
    the 25th, because that night has an hour more. A guard.
  - `tooLateIsSaidOnlyWithoutANextOne`: at 23:00 with a one-time 7:00, `next` is null and `tooLate` names 7:00; with Monday to
    Friday, `tooLate` is null.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinatorTest.kt`, with the parts of `SchedulingRig`, `rig.now`
  at 15:00 and `bedtimeSleepMinutes = { 480 }`: `theReminderFollowsTheMorningAlarm`, daily alarms at 22:50 and 7:00. After
  `rescheduleAll`, `armed[Bedtime.ID to BEDTIME]` is 22:45; after the 7:00 alarm is switched off, it is gone, and 22:50 still
  has its MAIN. Today nothing is armed for the reminder.
  - `aBrokenReminderCostsNoAlarm` (R-500, R-144), in the same file: the coordinator gets `object : AlarmScheduler by
    rig.scheduler`, whose `remind` throws, and its `schedule` too for BEDTIME, because today's code comes that way. `save` of a
    daily 7:00 comes back without an error, 7:00 is armed as MAIN, and the mirror has it. In a second run `bedtimeSleepMinutes`
    throws: the same. Today `save` fails and the mirror stays empty.
- New: `app/src/test/kotlin/com/ultimatealarm/app/wake/BedtimeNotificationTest.kt`, `@Config(sdk = [35], application =
  Application::class)`, Robolectric's AlarmManager and NotificationManager
  - `itIsSetToTheMinute`: with exact alarms allowed, `remind` leaves one alarm with a window of 0 ms that isn't an alarm clock
    (`alarmClockInfo` is null). Not allowed: Android's own window. Today always the latter (E-36).
  - `itNamesBothTimes`: the PendingIntent's extras, sent to `AlarmReceiver().onReceive`, show "Time to wind down" and "Asleep by
    22:30 gives you 8 h before your 06:30 alarm."; with a 12-hour phone "Asleep by 10:30 PM gives you 8 h before your 6:30 AM
    alarm." (numbers and units joined as `Durations` does). Today "Head to bed now …" (U-124).
  - `theNewTimesReplaceTheOld`: `remind` twice; the intent holds the second pair. `cancel(Bedtime.ID, BEDTIME)` removes it.
  - `itDoesNotComeAfterTheAlarm`: `ringsAt` a minute ago, no notification; without extras, only the title.
- `app/src/test/kotlin/com/ultimatealarm/app/ui/main/settings/BedtimeViewModelTest.kt`. T34's two tests stay as guards and only
  get the new parameters of the constructor.
  - `theSettingSaysWhen`: switch off, null; on with a daily 6:30 at 23:18, `At` with tomorrow 22:15; all alarms off,
    `NoMorningAlarm`; a one-time 6:30 at 23:18, `TooLate`; `look(true)`, `NotificationsOff`, whatever else is true; after an
    alarm is added, `At` without another call (U-49).
  - `theUsualBedtimeArmsNothing` (R-516): one `setAlarmClock` for tomorrow 06:30 stands in `AlarmManager`, the reminder is on.
    `changeUsual(22:30)`, then 22:45: `SettingsStore.usualBedtime` has each at once. 10 s later
    `shadowOf(alarmManager).scheduledAlarms` is still that same single object, `rig.scheduler.armed` and `rig.changes` are what
    they were, and `bedtime` is unchanged. `change` with the reminder off leaves 22:45; `changeUsual(null)` leaves the reminder.
    The first body of `changeUsual` does nothing, so it fails at 22:30.
- `BedtimeScreenshotTest`, `ScreenRig.clockAt("23:18")`: `bedtime_off`, `bedtime_next` ("Next reminder: tomorrow at 22:15, for
  your alarm at 06:30") in `PHONE`, `SMALL`, `TURNED`, `bedtime_next_dark`, `bedtime_too_late`, `bedtime_none`,
  `bedtime_notifications_off` also in `SMALL`. The picture `bedtime_on` of the first commit goes. All of them show both rows:
  `bedtime_next` in every form with the usual bedtime on at 23:45, as in the design's picture, `bedtime_off` with both off.
  `bedtime_usual` has only the usual bedtime on. `theButtonFixes`: a click calls `onFix` once.
  - `theUsualBedtimeGoesRoundTheClock` (R-516), `UsualBedtimeRow` with null: one row, no − and +; a tap asks for 22:30. With
    23:45, + asks for 00:00; with 00:00, − asks for 23:45, and both buttons are enabled each time; a tap on the switch asks for
    null. With `Phone(hours24 = false)` "11:45 PM" stands there.
- T34's pictures `settings_list…`, `settings_bedtime_light` and `settings_trouble_light` get the new row: record them anew. T49
  records the last one too; whoever comes second does it again on top of the other.

Check by hand: on the emulator. The reminder comes at least 4 h 15 min before an alarm in the morning, so set a time zone by
hand in Android's settings in which it is between 23:00 and 7:30:

- Sleep 4 h, an alarm 4 h 17 min from now. `adb shell dumpsys alarm` shows the reminder with `window=0` under the app's package,
  and "Next alarm clock" names the alarm, not the reminder. Run `adb shell dumpsys deviceidle force-idle`: the notification
  comes in its minute, with both times. Afterwards `adb shell dumpsys deviceidle unforce`.
- On API 31, if an image is there: take "Alarms & reminders" away from the app; `dumpsys alarm` shows a window of up to an hour
  for the reminder.
- In the settings: switch on, press + and −: the line follows at once. Switch all alarms off, come back: the sentence and "Go to
  your alarms", which leads to the list. Turn the app's notifications off: the sentence, and its button opens Android's page;
  allow them, go back, and the line with the time is there.
- "Usual bedtime": note the app's part of `adb shell dumpsys alarm`, switch the row on, go over midnight with +, switch the
  reminder off and on. The time stays, and nothing new stands in `dumpsys alarm` but the reminder. Close the app with `adb shell
  am force-stop`, open it: the time is still there. If T53 is in, switch all alarms off: the list counts down to it.
- Turn the phone and set 200 %: the lines wrap, nothing is cut off.

Documents: only this brief. For T58 to collect: the new rule, the exact time and the usual bedtime, for the changelog.

Done when:

- All tests above are green, and each but the guards was seen to fail first.
- `dumpsys alarm` showed the reminder with a window of 0 and not as the next alarm clock, and the notification came within its
  minute with the phone idle; both outputs are in the pull request.
- The pull request shows `bedtime_on` from the first commit beside `bedtime_next`, and `bedtime_next` beside the design's
  picture, with both rows.
- Setting the usual bedtime changed nothing in `dumpsys alarm`; both outputs are in the pull request.
- `git diff origin/main...HEAD` shows no changed line in `schedule` of AndroidAlarmScheduler.

Found on the way:
