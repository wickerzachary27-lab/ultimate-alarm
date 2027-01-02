# T50 Widget and tile in the chosen colours

Status: open · Wave: 7 · Depends on: T04, T07, T09, T11, T14, T15, T18, T34, T42, T44 · Size: medium

Goal: The widget says "Tomorrow" and "06:30" in the colours you chose, never stays on an old alarm, and says so if the alarm won't ring.

Answers:
- E-43, A-13, U-48, U-102, U-122, U-123.
- Partly: E-42 (widget and tile; the list is T33's, asking on saving T53's), U-21 (the hours of widget and tile).
- R-501.

Design:
- `docs/design/spec.md`: "**Widget.**" in "Outside the app".
- `docs/design/assets/code/screens-outside.js`, `UA.screens.widget` and `UA.screens.tile`. 1 px there is 1 dp.
- Pictures in `docs/design/screens/`: `widget-dark.png`, `widget-light.png`, `widget-no-alarm.png`, `twelve-hour-clock-widget-light.png`, `large-text-small-phone-widget-light.png`, `tile.png`.

Decided here:
- **The widget listens, it isn't told once.** Glance keeps a widget's session open for about 45 s and doesn't ask for the value again in that time (E-43). So the value comes from a flow that is collected inside `provideContent`.
- **The size of the time follows the width.** On many phones 2 × 1 is only 130 dp wide, and 40 dp letters would be cut off. System text size doesn't change the time, as in the pictures, only the line below.
- (seen) The heap shows the digits of the next ring, flat, as in the app without 3D.
- (seen) The line of a named snooze at 4 × 2 is "Snoozed · Work". The picture only has the small one.
- (seen) While the app is paused by Focus mode, no permission is missing, so the widget says only "Won’t ring".
- (seen) The example in the phone's widget list is always Daybreak, light. Android draws it before the app has run.
- (seen) Below Android 12 the corners stay square, as today: Glance rounds them only from there on, and a second way of drawing the ground for older phones isn't worth it.
- **One call at midnight that isn't an alarm.** "Tomorrow" becomes "Today" then. It doesn't wake the phone, isn't exact, and only tells the widget to draw itself again. R-003 is about rings; those go through `AlarmScheduler` alone, and this never does.
- On Android 12 and 12L the exact-alarm permission can be taken away without the app being told. There the widget asks once an hour, also without waking the phone. So it can be wrong for up to an hour; the tile never is, because it asks each time it is shown.

Change:

1. `app/src/main/kotlin/com/ultimatealarm/app/surfaces/NextAlarmSurfaces.kt`. `next(context)`, `label(context)` and the inner `NextAlarm` go.

   ```kotlin
   data class NextAlarm(val kind: Kind, val time: ClockText? = null, val day: String = "", val name: String = "",
       val permissionMissing: Boolean = false, val spoken: String = "") {
       enum class Kind { NONE, RINGS, SNOOZED, WONT_RING }
       companion object {
           fun now(context: Context, clock: Clock = Clock.systemDefaultZone()): NextAlarm
           internal fun of(context: Context, event: MirroredEvent?, problems: List<Problem>, clock: Clock): NextAlarm
       }
   }
   internal data class Shown(val next: NextAlarm, val look: LookSet)
   object NextAlarmSurfaces {
       internal val shown: StateFlow<Shown?>                                            // null: not read yet in this process
       fun refresh(context: Context, clock: Clock = Clock.systemDefaultZone())          // returns at once, never throws
       internal suspend fun read(context: Context, clock: Clock = Clock.systemDefaultZone())
       internal fun callAgain(context: Context, widgets: IntArray, clock: Clock)        // the next call
   }
   ```

   - `now` is `of(context, nextRinging(DirectBootStore(context).read(), clock.millis()), Health.problems(Phone.of(context)), clock)` (T11). Every text comes from `context.inEnglish()` (T09), every time and day from `Times.of(context, clock)` (T07), which asks the phone for 12 or 24 hours. Names of days are English either way.

     | | `kind` | `day` | `name` |
     |---|---|---|---|
     | no event | `NONE` | | |
     | an event, and a problem with `canNotRing` | `WONT_RING`; `permissionMissing` if `EXACT_ALARMS` or `EXACT_ALARMS_AND_NOTIFICATIONS` is among them | | |
     | `SNOOZE` | `SNOOZED` | | the event's `label` |
     | any other, also a nap or a test | `RINGS` | `times.day(date, start = true)` | the event's `label` |
   - `read`: on `private val lane = Dispatchers.Default.limitedParallelism(1)` it builds `Shown(NextAlarm.now(…), ChosenLook.current(context))` (T18) and puts it into `shown`, without suspending in between. With one lane an older answer can't overwrite a newer one.
   - `refresh`: in today's `scope`, each step in its own `runCatching` with a log line: `read` (`WIDGET_READ_FAIL`; the old value stays), `NextAlarmWidget(clock).updateAll(app)` and the tile as today, then `callAgain` with the ids of `AppWidgetManager.getAppWidgetIds(ComponentName(app, NextAlarmWidgetReceiver::class.java))` (`WIDGET_CALL_FAIL`).
   - `callAgain`: without a widget it cancels the call. Otherwise `AlarmManager.setWindow(AlarmManager.RTC, at, 600_000L, pending)`, with `at` = the start of tomorrow in the clock's zone, or, if `Permissions.canBeMissing(AppPermission.EXACT_ALARM)` (T42), one hour from now if that is sooner.
     `pending` = `PendingIntent.getBroadcast`, request code 0, `FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE`, an explicit intent to `NextAlarmWidgetReceiver` with `ACTION_APPWIDGET_UPDATE` and `EXTRA_APPWIDGET_IDS`. `setWindow` and not `set`: `set` may come hours late.
2. `app/src/main/kotlin/com/ultimatealarm/app/surfaces/NextAlarmWidget.kt`
   - `class NextAlarmWidget(private val clock: Clock = Clock.systemDefaultZone()) : GlanceAppWidget()`. The receiver takes the default. Tests hand in theirs: with the phone's own clock their stored events would be over, and the widget would say "No alarm".
   - `provideGlance`: `NextAlarmSurfaces.read(context, clock)` in `runCatching`, then `provideContent { val shown by NextAlarmSurfaces.shown.collectAsState() … }`. If it is still null, the first read failed: only the bell and "Next alarm" (`tile_label`) in Daybreak, never "No alarm", because nobody knows that.
   - `NextAlarmWidgetReceiver.onUpdate`: `NextAlarmSurfaces.refresh(context)`, then `super`. A new widget gets its value and its call this way.
   - `override val sizeMode = SizeMode.Exact`. What fits is one plain function:

     ```kotlin
     internal data class Fit(val wide: Boolean, val low: Boolean, val big: Boolean, val time: Float)      // time in dp
     internal fun fit(width: Float, height: Float, fontScale: Float, time: ClockText?): Fit
     ```

     `wide` = at least 250 × 110; `low` = less than 90 high; `big` = `fontScale` of 1.3 and more. `time` = the smaller of 50 (wide), 28 (low) or else 40, and (`width` − (wide 120, else 36) − (30 if there is an AM or PM)) / (0.58 × number of digits + 0.28).
   - Colours: `GlanceTheme(ColorProviders(light = materialColors(LookSets.colors(look, LIGHT), dark = false), dark = materialColors(LookSets.colors(look, DARK), dark = true)))`, `ColorProviders` from `androidx.glance.material3`. `background` is the ground, `onBackground` the ink. For the accent and the heap `androidx.glance.color.ColorProvider(day = …, night = …)` from the two `LookColors`.
   - Root: `fillMaxSize`, `appWidgetBackground()`, `cornerRadius(28.dp)`, `clickable(actionStartActivity<MainActivity>())`, 18 dp left and right (wide 20 left), `semantics { contentDescription = next.spoken }`, content centred in the height. So a screen reader has one stop.
   - Letters are the phone's own. Sizes written in dp become sp with `Density(context)`, because Android 14 doesn't scale large text evenly. The line below is 16 sp, but at most 26 dp unless wide; one line, cut off with "…".

     | | not wide | wide |
     |---|---|---|
     | `RINGS` | time, bold, AM or PM after it in 16 dp; below, 6 dp, `icon_bell` 22 dp in the accent, 6 dp, "Tomorrow" | the same with "Tomorrow · Work", or "Tomorrow" without a name; right of it the heap |
     | `SNOOZED` | time; `icon_snooze`, "Snoozed" | "Snoozed · Work"; heap |
     | `NONE` | `icon_bell`, 10 dp, "No alarm", 18 sp, at most 28 dp | `icon_bell`, "No alarm set" bold in 24 dp; 12 dp; "Tap to set one" |
     | `WONT_RING` | `icon_warn`, "Won’t ring: permission missing", 16 sp, up to three lines; with `big` only "Won’t ring" in at most 24 dp | the same in up to two lines |

     `big`: no icon and no heap. `low`: icon, time and line stand in one row.
   - **The heap**, in the space that is left, at most 150 × 120 dp: two masks on top of each other, `Image(ImageProvider(mask), colorFilter = ColorFilter.tint(…))`, first `digits.shade`, then `digits.flat`. Tinted masks follow a phone that turns dark by themselves; a coloured picture would stay light.
     `private fun mask(digits: String, flat: Color, shade: Color): Bitmap`: 150 × 120 dp, `drawFlat(DigitPoses.resting(CrowdState(digits, CrowdPose.ASLEEP)), DigitField.of(width, height, 450f), DigitColors(flat, shade, …), Color.Black)` (T05, T15) on black through `CanvasDrawScope`, then once through a `ColorMatrix` that makes the brightness the transparency. White digits and black shadow give the one, the reverse the other.
3. `app/src/main/kotlin/com/ultimatealarm/app/surfaces/NextAlarmTileService.kt`. `onStartListening` takes `NextAlarm.now(this)` in `runCatching`; if it throws, the tile stays as it is. What it shows comes from `internal fun tileTexts(context: Context, next: NextAlarm): TileTexts`, `internal data class TileTexts(val label: String, val detail: String, val single: String, val on: Boolean)`.

   | | `label` | `detail` | `single`, Android 8 and 9 | `on` |
   |---|---|---|---|---|
   | `RINGS` | "Next alarm" | "Tomorrow 06:30" | = `detail` | yes |
   | `SNOOZED` | "Snoozed" | "Rings 06:41" | "Snoozed 06:41" | yes |
   | `NONE` | "Next alarm" | "No alarm set" | = `detail` | no |
   | `WONT_RING` | "Next alarm" | "Won’t ring" | = `detail` | no |

   `contentDescription` = `next.spoken`. `onClick` stays.
4. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/ColorsSection.kt` (T34): `ColorsViewModel` gets `@ApplicationContext private val context: Context` as its last parameter; `pick` calls `NextAlarmSurfaces.refresh(context)` after `chooseLook`. `app/src/test/kotlin/com/ultimatealarm/app/ui/main/settings/ColorsSectionTest.kt` passes it.
5. The example in the widget list: `app/src/main/res/layout/widget_preview.xml` (new), plain views as in `widget-light.png` at 4 × 2 without the heap: `LinearLayout` on `#CDE6E3`, `widget_example_time` 50 sp bold, `@drawable/icon_bell` with `android:tint="#8F3A00"`, `widget_example_day` 16 sp, text `#0B2530`.
   `app/src/main/res/xml/next_alarm_widget_info.xml`: `android:previewLayout="@layout/widget_preview"` (Android 12 and later) and `android:previewImage="@drawable/widget_preview"` (before). `app/src/main/res/drawable-nodpi/widget_preview.png` (new) is a copy of the reference picture `app/src/test/screenshots/widget_preview.png`.
6. `app/src/main/res/values/strings_widget.xml` (new). `tile_label`, `tile_none`, `widget_description` move here from `app/src/main/res/values/strings.xml`, unchanged.

   | Name | Text |
   |---|---|
   | `tile_next` | "%1$s %2$s": "Tomorrow 06:30" |
   | `tile_rings`, `tile_snoozed` | "Rings %1$s", "Snoozed %1$s" |
   | `widget_snoozed`, `widget_named` | "Snoozed", "%1$s · %2$s" |
   | `widget_none`, `widget_set_one` | "No alarm", "Tap to set one" |
   | `widget_wont_ring`, `widget_wont_ring_permission` | "Won’t ring", "Won’t ring: permission missing" |
   | `widget_say_next`, `widget_say_named` | spoken: "Next alarm %1$s", "Next alarm %1$s, %2$s", with `times.dayAt`: "Next alarm tomorrow at 06:30, Work" |
   | `widget_say_snoozed` | spoken: "Snoozed. Rings at %1$s" |
   | `widget_say_none` | spoken: "No alarm set. Tap to set one" |
   | `widget_example_time`, `widget_example_day` | "06:30", "Tomorrow · Work" |

   For `WONT_RING` the text on the widget is spoken.

Provides:
- For T56: `NextAlarmWidgetReceiver` and `NextAlarmTileService` keep their names and manifest entries, and both open `MainActivity`. A new widget has a TextView with text as soon as Glance has drawn it.
- `NextAlarmSurfaces.refresh(context)`: call it when something changes that the widget shows. `AlarmCoordinator` does so after every reschedule (`onChanged`, T03), `ColorsViewModel.pick` after a new set.
- For T58: the strings above, pictures `widget_…`.

Leave alone:
- `AlarmScheduler`, `AlarmCoordinator`, `nextRinging` in `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmEventKind.kt`, `AppModule.kt`, `AndroidManifest.xml`: nothing to change.
- Notifications: T56. The launcher icon: T14. `app/build.gradle.kts`: `glance-material3` is there and is used now.

Tests first. Names first: `NextAlarm.now` returns `NONE`, `fit` and `tileTexts` empty values, `read` does nothing.

`app/src/test/kotlin/com/ultimatealarm/app/surfaces/NextAlarmSurfacesTest.kt` (new), class header of T07. `@Before`: `ShadowAlarmManager.setCanScheduleExactAlarms(true)`, because Robolectric starts with false; `ShadowSettings.set24HourTimeFormat(true)`, because without the setting English has 12 hours; and `DirectBootStore(context).write(…)` with the events of the test. `clock` is `ScreenRig.clockAt("23:18")`, 27 October 2026. Every test and every picture hands it on: `NextAlarmWidget(clock)`, `read(context, clock)`. `_` is a no-break space.
- `theNextRingHasADay` (R-501, U-123): `MAIN` "Work" on 28 Oct 06:30: `RINGS`, "06:30", "Tomorrow", "Work", spoken "Next alarm tomorrow at 06:30, Work". At 23:40 today "Today"; 30 Oct "Friday"; 2 Nov "Monday"; 3 Nov "Nov_3". With 12 hours (`ShadowSettings.set24HourTimeFormat(false)`) "6:30" and "AM" (U-21).
- `hoursGoByThePhoneNotByOurEnglish` (R-501, U-21): `Settings.System.putString(resolver, Settings.System.TIME_12_24, null)` and `RuntimeEnvironment.setQualifiers("+de-rDE")`: "06:30" without AM, and "Tomorrow". A guard. Broken by: `DateFormat.is24HourFormat(context.inEnglish())` in place of `Times`.
- `snoozeAndNapCount` (R-501): `SNOOZE` at 23:24 before the `MAIN` of tomorrow: `SNOOZED`, "23:24". `NAP` "Nap" at 23:38: `RINGS`, name "Nap". `PRE_ALARM` and `WAKE_CHECK` at 23:20 change nothing. Nothing stored: `NONE`.
- `itSaysIfItWontRing` (R-501, E-42): exact alarms false: `WONT_RING` with `permissionMissing`; `of(…, listOf(Problem.PAUSED), …)`: `WONT_RING` without, because Robolectric can't pause an app; with `BATTERY_RESTRICTED` alone `RINGS`. Exact alarms false and no alarm: `NONE`.
- `twoChangesInARow` (E-43): collect `NextAlarmWidget(clock).runComposition(context, sizes = listOf(DpSize(155.dp, 110.dp)))`; the newest `RemoteViews`, applied to a `FrameLayout`, has the text "06:30". Write 07:00, `read(context, clock)`: within 5 s the same collection brings "07:00". Against today's `provideGlance` it stays at the first time.
- `whatTheWidgetSays` (R-501, U-48): the same way for the four kinds at 155 × 110 and 330 × 150: exactly the texts of the table, and none of the other size. With `fontScale` 2 "No alarm", "Won’t ring", and no ImageView.
- `theWidgetIsOneStop` (U-122): the applied root has the content description "Next alarm tomorrow at 06:30, Work", and "No alarm set. Tap to set one" without an alarm.
- `theWidgetHasTheColoursOfTheSet` (R-501, A-13): `chooseLook(COBALT)`, `read(context, clock)`: the time's `currentTextColor` is the ink of Cobalt LIGHT; with the qualifier `night` that of Cobalt DARK.
- `theTimeFits`: `fit(155, 110, 1, 06:30)` 40; `fit(130, 102, 1, 06:30)` between 36 and 37; `fit(330, 150, 1, 06:30)` wide, 50; `fit(330, 150, 2, 06:30)` wide, big, 50; `fit(269, 51, 1, 06:30)` low, 28; `fit(155, 110, 1, "12:30" "AM")` between 34 and 35.
- `theNextCallIsAtMidnight`: one `setAlarmClock` for 06:30, then `callAgain(context, intArrayOf(7), clock)`. `scheduledAlarms` has a second one: type `RTC`, 28 Oct 00:00, without `alarmClockInfo`; the first is untouched. With `@Config(sdk = [31])` it is at 00:00 as well, because 18 minutes past midnight is later; at 12:00 it is at 13:00. After `callAgain(context, intArrayOf(), clock)` only the first is left. `refresh` itself isn't used here, because it goes on in the background; that it calls is checked by hand at 23:58.
- `whatTheTileSays` (R-501): the four rows of the table in 3, 12 hours once: "Tomorrow 6:30_AM".
- `aFailingWidgetStopsNothing` (R-501): `refresh` with a `ContextWrapper` that throws in `createDeviceProtectedStorageContext` and is its own `applicationContext`: it returns, no uncaught exception within 1 s (`Thread.setDefaultUncaughtExceptionHandler`), and `shown` keeps its value. A guard. That arming goes on is held by `aWidgetThatFailsIsNoFailedSave` (T03), and that every change of the alarms calls `refresh` by T03's tests that count `onChanged`.
- `aTapOpensTheApp` (R-501): `performClick()` on the applied root starts `MainActivity`. A guard.
- `theListHasAnExample` (U-102): the parsed `next_alarm_widget_info.xml` has both attributes, and `drawable-nodpi/widget_preview.png` has the same bytes as the reference picture.

`ColorsSectionTest`, new: `theWidgetFollowsTheSet`: `pick(GRAPHITE)`; within 5 s `NextAlarmSurfaces.shown.value?.look` is GRAPHITE. T34's `pickingStoresAndTouchesNoAlarm` stays green: no `setAlarmClock` changes.

Pictures, in the same class: `rig.shoot` with `AndroidView { }` around the applied `RemoteViews`: `widget_wide_dark`, `widget_wide_light`, `widget_small_dark`, `widget_small_light`, `widget_snoozed_light`, `widget_none_light`, `widget_wont_ring_light`, `widget_twelve_hours_light`, `widget_big_text_light`, `widget_wide_graphite`, `widget_wide_cobalt`, and `widget_preview` from the layout file.
- First commit, with today's widget: `widget_today_dark` and `widget_today_none`. Today's widget can't be handed a clock and reads the phone's own, so the event of `widget_today_dark` is on 28 October 2099, 06:30: still to come, and always a Wednesday. Nobody has tried yet whether Robolectric draws Glance's views. If `widget_today_dark` comes out empty, leave out all pictures but `widget_preview`, which is a plain layout, and put captures from an emulator into the pull request, before and after. The tests on texts and colours stay either way.

Check by hand. `PKG=com.ultimatealarm.app.debug`, Android 14 or later, unless it says otherwise.
- Widget list: the example is there. Put the widget on the home screen at 2 × 1 and at 4 × 2. Compare both with the pictures, light and dark: `adb shell cmd uimode night yes`, without touching the app. Then Graphite and Cobalt in the settings: both change within a few seconds.
- Two changes in a row: set an alarm to 06:30, and within 20 s to 07:00. After 10 s both widgets say 07:00.
- `adb shell cmd statusbar add-tile $PKG/com.ultimatealarm.app.surfaces.NextAlarmTileService`, `adb shell cmd statusbar expand-settings`. Compare with `tile.png`: an alarm, a snooze, none. A tap opens the app; on a locked phone only after unlocking.
- Set the clock to 23:58 in Android's settings, with an alarm at 06:30. Before midnight "Tomorrow", a few minutes after it "Today", without opening the app. Android may take up to ten minutes.
- Android 12: `adb shell appops set $PKG SCHEDULE_EXACT_ALARM deny`. The tile says "Won’t ring" when the panel is opened again; the widget within about an hour, or at once after opening the app.
- Android 8 and 17, the phone in German and then English, the 12/24-hour switch never touched: the widget and the app both say 06:30.
- Largest text and largest display size, 320 x 640: nothing is cut off at either size.
- TalkBack on the widget: one stop, "Next alarm tomorrow at 06:30, Work".
- How other makers' home screens cut and round the widget can't be seen on an emulator. Nobody checks it before 1.0.

Documents:
- Only this brief. For T58, in the pull request: `docs/STRINGS.md` gets `strings_widget.xml`; the change log gets "The widget and the tile say which day, follow your colours and say if an alarm won't ring."

Done when:
- All tests above pass and, apart from the guards, were seen failing first. The full check and the connected tests are green.
- The pull request has captures of the widget in both sizes, light and dark, and of the tile with an alarm, a snooze and none.
- `grep -rn "setWindow" app/src/main` finds only `NextAlarmSurfaces.kt` and what was there before this task; `git diff origin/main...HEAD` shows no change below `app/src/main/kotlin/com/ultimatealarm/app/scheduling/`.

Found on the way:
