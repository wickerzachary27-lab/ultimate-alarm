# T07 One test rig for pictures and behaviour, and one place for times and words

Status: open · Wave: 1 · Depends on: none · Size: medium

Goal: Nothing to see. Every later screen can be drawn and tapped by a test in any size, text size, colour set and with motion off, with a clock that stands still. Every time, duration, count and name in the new screens is written one way, because all of them ask the same few functions.

Answers: Q-29, Q-30.
R-505, R-506.
Partly:
- Q-07, Q-01: the rig. Each later task takes the pictures and the behaviour tests of its own screen with it; T58 checks that no screen is missing.
- Q-45: the shapes and the system's text size. The domain tests in Turkish are T09, sums that run left to right are T30.
- A-04: the contrast of today's ringing screen. The accessibility check is switched on in T09, the contrast of the new colours is T04.
- U-21, U-127, U-128, U-137, U-51: one way to write it. Each screen takes it over when it is rebuilt; the old screens keep `Format.kt` until T58.

Design: `docs/design/spec.md`, "Time", and the paragraph that starts "In every text". Names of the eight challenges and the choices of Scan text: `docs/design/screens/editor-choose-challenge-light.png` and `editor-scan-text-light.png`. This task draws nothing new.

Decided here:
- (seen) Time still to go is rounded up: 7 h 11 min 20 s is "7 h 12 min". Rounded down, the app would promise a minute it doesn't have.
- (seen) From one day on it is told in days and hours, also rounded up: "1 day 7 h". Zero parts are left out: "8 h", "2 days".
- (seen) A countdown shows seconds only in its last minute: "2 min", "1 min", "59 s". Numbers that change every second all night long would keep drawing.
- (seen) A day is "today", "tomorrow", then its weekday for the next six days, then its date. "Tuesday" a week ahead could mean today. Looking back it is "Today", "Yesterday", the weekday, "Last Tuesday" exactly a week ago, then the date.
- (seen) Day and month names are English, their order is the phone's: "Nov 14" or "14 Nov". No year: nothing in the app lies more than a year away.
- (seen) A number and its unit never break apart: a no-break space stands between them, also in "91 %" and "6:30 AM".
- (seen) A random choice is written "Random: Math, Memory", always in the order of the enum, as in the list today.
- Numbers go into a string as text (`%1$s` with `n.toString()`), and one and many are two strings, not `<plurals>`. Android picks digits and plural form by the phone's language: an English app would say "٧ h" on an Arabic phone and "1 snoozes" on a Japanese one. The strings become `<plurals>` with the first translation.
- The rig opens its own activity for each shape. `createComposeRule()` can show content only once per test, and a shape set after the activity has started changes nothing in it.
- The rig knows no theme, no screen and no Hilt, so old and new screens use it alike.
- The smallest picture is 320 x 640 at 200 % text. It is smaller than the small phone in the design (360 x 640), because that is the size the device tests run at.
- The new names have no caller yet. That is right: wave 2 starts with them.

Change:

`app/src/test/kotlin/com/ultimatealarm/app/rig/ScreenRig.kt` (new), signatures under "Provides".
- `compose` is `createEmptyComposeRule()` from `androidx.compose.ui.test.junit4.v2`. `apply` wraps the test in it; afterwards, also when the test failed, the rig closes its activity and puts back the default time zone, text size 1, 24 hours and animation scale 1.
- Opening a shape, in this order: close the activity that is open; `TimeZone.setDefault(UTC)`; `RuntimeEnvironment.setQualifiers("<language>-w<width>dp-h<height>dp-<night|notnight>-<density>")`; `RuntimeEnvironment.setFontScale(fontScale)`; `ShadowSettings.set24HourTimeFormat(hours24)`; `Settings.Global.ANIMATOR_DURATION_SCALE` to 0 or 1; then `ActivityScenario.launch(ComponentActivity::class.java)` and `setContent { theme { content() } }`. The settings must stand before the activity starts. `ComponentActivity` is in the debug manifest already (`compose-ui-test-manifest`).
- `shoot` sets `compose.mainClock.autoAdvance = false`, and for each shape: opens it, runs `before`, calls `compose.waitForIdle()` (it lays out, but lets no time pass), then takes the picture. At the end `autoAdvance` is true again. A picture without `before` is the first frame, however slow the machine is (ADR-034).
- The picture: `captureScreenRoboImage("src/test/screenshots/<file>.png")`, which takes all windows. `onRoot()` fails as soon as a dialog or a sheet is open, because then there are two roots. With `whole = false` it is `compose.onRoot().captureRoboImage(...)` instead: only what the content draws, as large as it is. That is for the six old pictures and goes with them in T58.
- `show` opens one shape and doesn't touch `autoAdvance`.
- `clock` tells `fixedClock` plus what `compose.mainClock.currentTime` has moved since the last opening, so each shape starts at the same moment. `withZone` keeps following.
- `recreate`: with a shape, set the qualifiers and the text size first; then `scenario.recreate()`, then the same `setContent` again. Saved state comes back by itself, because the content sits in the same place. If the new activity keeps the old size, use Robolectric's `ActivityController` (`Robolectric.buildActivity(ComponentActivity::class.java).setup()`, then `configurationChange(...)`) in place of `ActivityScenario` for the whole rig; the test below decides.
- `away`: the activity goes to `Lifecycle.State.CREATED`, `block` runs, and it goes back to `RESUMED`.

`app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/MathScreenshotTest.kt`, `PhraseScreenshotTest.kt`, `MemoryScreenshotTest.kt` (new)
- The six tests of `ChallengeScreenshotTest` move there with their names: `math`, `mathLargeFont`, `mathDark`; `phrase`, `phraseLargeFont`; `memory`. Same seeds (`kotlin.random.Random(1)`), same presets (`Difficulty.NORMAL`).
- Each class has `private val old = Shape("", 411, 891, density = "xxhdpi")`, and for large text `old.copy(suffix = "font200", fontScale = 2f)` with the name `math` or `phrase`. Theme: `UltimateAlarmTheme(dark) { Surface { it() } }`. All with `whole = false`.
- `memory` keeps its regression test of ADR-034: `before = { Thread.sleep(1_000) }`.
- The six files in `app/src/test/screenshots/` are not recorded again. If only the two with large text differ, the text curve is the reason: then those two tests keep `CompositionLocalProvider(LocalDensity provides Density(density, 2f))` around the content and `fontScale = 1f`.

`app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ChallengeScreenshotTest.kt`: deleted.

`app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingThemeTest.kt`
- The test also reads `MaterialTheme.colorScheme.background`, and asserts that `content` isn't `Color.Unspecified` and that the contrast of `content` on that background is at least 4.5. Contrast: `(lighter.luminance() + 0.05) / (darker.luminance() + 0.05)`.

`app/src/main/kotlin/com/ultimatealarm/app/ui/look/words/Times.kt`, `Durations.kt`, `Counts.kt`, `Names.kt` (new). No Compose except `rememberTimes`, so notifications, widget and tile can use them.
- `Times.of` reads at that moment:
  - 12 or 24 hours: `DateFormat.is24HourFormat(...)`, asked with a context whose only language is the phone's first one: `context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocales(LocaleList(LocaleList.getDefault()[0])) })`. Android looks at the 12/24-hour switch first. As long as nobody has touched it, the first language of the context decides. On a phone with German and then English that is English in this app, because Android puts the language the app has texts for in front. The app would say "6:30 AM" and the phone's own clock "06:30" (R-501, R-507). Android sorts only a list of several languages, so a list of one stays as it is.
  - The zone: `clock.withZone(ZoneId.systemDefault())`, because the app's one `Clock` keeps the zone it was made in.
  - The order of day and month: `dayFirst` is true if `d` stands before `M` or `L` in `DateFormat.getBestDateTimePattern(LocaleList.getDefault()[0], "MMMd")`. `LocaleList.getDefault()[0]` is the phone's first language; `Locale.getDefault()` becomes English on a phone with two languages.
- Names of days and months: `getDisplayName(TextStyle.FULL or SHORT, Locale.ENGLISH)`.
- 12 hours: the hour without a leading zero, 0 is 12: "12:05 AM", "12:30 PM".
- `rememberTimes` makes a new `Times.of(LocalContext.current, clock)` when the screen comes to the front (`LifecycleResumeEffect`), when `LocalConfiguration.current` changes and when `clock` changes. Android tells an app nothing when the 12/24-hour setting changes.
- `day` with a date before today, and `pastDay` with one after today (the clock was set back), give the date.
- `Durations.of`: whole minutes, rounded up, at least 1. From 1440 minutes on: whole hours, rounded up, split into days and hours. `left`: up to 59 s the seconds, rounded up, never below 0; otherwise `of`. `exact`: seconds cut off; no seconds from an hour on; negative is "0 s".
- `Names.plan`: `Single` the name; `Chain` all names joined; `RandomOf` the names sorted by the enum, because it is a set.

`app/src/main/res/values/strings_words.xml` (new). `_` stands for a no-break space (`\u00A0`):

| Names | Texts |
|---|---|
| `words_am`, `words_pm`, `words_time_half` | "AM", "PM", "%1$s_%2$s" |
| `words_today`, `words_today_start`, `words_tomorrow`, `words_tomorrow_start`, `words_yesterday` | "today", "Today", "tomorrow", "Tomorrow", "Yesterday" |
| `words_last_day`, `words_day_at`, `words_date_month_first`, `words_date_day_first` | "Last %1$s", "%1$s at %2$s", "%1$s_%2$s" (month, day), "%2$s_%1$s" |
| `words_days_once`, `words_days_weekdays`, `words_days_weekends`, `words_days_all` | "Once", "Weekdays", "Weekends", "Every day" |
| `words_every_once`, `words_every_weekday`, `words_every_weekend`, `words_every_day`, `words_every_days` | "once", "every weekday", "every weekend", "every day", "every %1$s" |
| `words_seconds`, `words_minutes`, `words_hours`, `words_two_parts` | "%1$s_s", "%1$s_min", "%1$s_h", "%1$s_%2$s" |
| `words_percent` | "%1$s_%%" |
| `words_alarm_one`, `words_alarm_many` | "1_alarm", "%1$s_alarms" |
| `words_snooze_one`, `words_snooze_many` | "1_snooze", "%1$s_snoozes" |
| `words_emergency_one`, `words_emergency_many` | "1_emergency stop", "%1$s_emergency stops" |
| `words_day_one`, `words_day_many` | "1_day", "%1$s_days" |
| `words_time_one`, `words_time_many` | "1_time", "%1$s_times" |
| `words_try_one`, `words_try_many` | "1_try", "%1$s_tries" |
| `words_step_one`, `words_step_many` | "1_step", "%1$s_steps" |
| `words_squat_one`, `words_squat_many` | "1_squat", "%1$s_squats" |
| `words_jack_one`, `words_jack_many` | "1_jumping jack", "%1$s_jumping jacks" |
| `words_math`, `words_phrase`, `words_memory`, `words_shake` | "Math", "Type a phrase", "Memory", "Shake" |
| `words_code`, `words_color_hunt`, `words_scan_text`, `words_activity` | "QR / barcode", "Color Hunt", "Scan text", "Activity" |
| `words_easy`, `words_normal`, `words_hard` | "Easy", "Normal", "Hard" |
| `words_steps`, `words_squats`, `words_jumping_jacks` | "Steps", "Squats", "Jumping jacks" |
| `words_scan_word`, `words_scan_label` | "Find a word", "My own label" |
| `words_plan_then`, `words_plan_then_spoken`, `words_plan_random`, `words_plan_and` | "%1$s → %2$s", "%1$s then %2$s", "Random: %1$s", "%1$s, %2$s" |

And one name for each feature, for every screen that names it: `words_snooze` "Snooze", `words_emergency_stop` "Emergency stop", `words_gentle_wake` "Gentle wake", `words_sunrise` "Sunrise screen", `words_wake_check` "Wake-up check", `words_replacement` "Replacement challenge", `words_bedtime` "Bedtime reminder", `words_statistics` "Statistics", `words_settings` "Settings", `words_permissions` "Permissions and battery", `words_nap` "Nap timer", `words_test_alarm` "Test my alarm".

Provides:

For tests, package `com.ultimatealarm.app.rig`:

    data class Shape(val suffix: String, val width: Int, val height: Int, val fontScale: Float = 1f, val density: String = "xhdpi") {
        companion object { val PHONE     // "", 390 x 844
            val SMALL                    // "small", 320 x 640, fontScale 2f
            val TURNED                   // "turned", 844 x 390
            val UNFOLDED                 // "unfolded", 673 x 841
            val TABLET                   // "tablet", 1280 x 800
            val ALL: List<Shape> } }     // these five, in this order
    data class Phone(val hours24: Boolean = true, val noAnimations: Boolean = false, val night: Boolean = false, val language: String = "en-rUS")
    typealias Theme = @Composable (content: @Composable () -> Unit) -> Unit
    class ScreenRig : TestRule {
        val compose: ComposeTestRule
        val clock: Clock
        fun shoot(name: String, shapes: List<Shape> = listOf(Shape.PHONE), theme: Theme, phone: Phone = Phone(),
                  before: ScreenRig.() -> Unit = {}, whole: Boolean = true, content: @Composable () -> Unit)
        fun show(theme: Theme, shape: Shape = Shape.PHONE, phone: Phone = Phone(), content: @Composable () -> Unit)
        fun recreate(shape: Shape? = null)
        fun away(block: () -> Unit = {})
        companion object {
            val fixedClock: Clock            // Tuesday, 27 October 2026, 06:30 UTC; stands still
            fun clockAt(time: String): Clock // the same day: clockAt("23:18")
            fun random(): Random             // kotlin.random.Random(1), a new one each time
            fun nb(text: String): String     // every space becomes a no-break space: nb("7 h 12 min")
        }
    }

- A picture is `app/src/test/screenshots/<name>.png`, with another shape `<name>_<suffix>.png`. All tests share that folder, so a name starts with its screen: `list_empty`, `math_wrong_cobalt`.
- A test class for a screen, pictures and behaviour alike:

      @RunWith(AndroidJUnit4::class)
      @GraphicsMode(GraphicsMode.Mode.NATIVE)
      @Config(sdk = [35], application = Application::class)
      class NapSheetTest {
          @get:Rule val rig = ScreenRig()
          private val dark: Theme = { LookTheme(LookSet.COBALT, LookGround.DARK, content = it) }
          @Test fun idle() = rig.shoot("nap_idle", Shape.ALL, dark) { NapSheet(state, {}, {}) }
          @Test fun starts() {
              rig.show(dark) { NapSheet(state, { started = it }, {}) }
              rig.compose.onNodeWithText("Nap for " + ScreenRig.nb("20 min")).performClick()
          }
      }

- `language` is a resource qualifier: "de", "iw", "ar-rEG". For right-to-left pictures, and for texts that must stay English.
- `noAnimations` sets `Settings.Global.ANIMATOR_DURATION_SCALE` to 0, the value of "Remove animations". Whatever follows that setting must read exactly this one.

For the app, package `com.ultimatealarm.app.ui.look.words`. In Compose, `res` is `LocalResources.current`:

    class Times(private val res: Resources, private val clock: Clock, private val hours24: Boolean, private val dayFirst: Boolean = false) {
        fun at(time: LocalTime): ClockText;   fun at(instant: Instant): ClockText   // to draw: "6:30" and a smaller "AM"
        fun say(time: LocalTime): String;     fun say(instant: Instant): String     // in a sentence and aloud: "06:30", "6:30 AM"
        fun day(date: LocalDate, start: Boolean = false): String      // "tomorrow"; start = true at the start of a sentence: "Tomorrow"
        fun dayAt(instant: Instant, start: Boolean = false): String   // "tomorrow at 06:30"
        fun pastDay(date: LocalDate): String                          // "Yesterday", "Last Tuesday", "Oct 19"
        fun days(days: Set<DayOfWeek>): String                        // "Once", "Weekdays", "Mon Wed"
        fun every(days: Set<DayOfWeek>): String                       // "once", "every weekday", "every Mon Wed"
        companion object { fun of(context: Context, clock: Clock): Times } }
    data class ClockText(val text: String, val half: String?) { val digits: String }   // digits: text without ":", "0630" or "630"; half is null with 24 hours
    @Composable fun rememberTimes(clock: Clock): Times
    object Durations {
        fun of(res: Resources, d: Duration): String      // still to go: "7 h 12 min"
        fun left(res: Resources, d: Duration): String    // a countdown: "15 min", "42 s"
        fun exact(res: Resources, d: Duration): String } // measured: "1 min 11 s"
    enum class Count { ALARMS, SNOOZES, EMERGENCY_STOPS, DAYS, TIMES, TRIES, STEPS, SQUATS, JUMPING_JACKS }
    object Counts { fun of(res: Resources, kind: Count, n: Int): String; fun percent(res: Resources, n: Int): String }
    object Names {
        @StringRes fun challenge(type: ChallengeType): Int;   @StringRes fun difficulty(level: Difficulty): Int
        @StringRes fun activity(mode: ActivityMode): Int;     @StringRes fun scan(mode: OcrMode): Int
        fun plan(res: Resources, plan: ChallengePlan, spoken: Boolean = false): String }   // "Math → Color Hunt", spoken "Math then Color Hunt"

These functions return pieces. The sentence around them ("Next: %1$s, in %2$s") is a string of the screen's own file. `java.time.Duration` is meant.

Leave alone:
- `app/src/main/kotlin/com/ultimatealarm/app/ui/main/Format.kt` and `app/src/test/kotlin/com/ultimatealarm/app/ui/FormatTest.kt`, and every screen of today. No text changes.
- `docs/DECISIONS.md` already says that Robolectric is allowed for behaviour too: ADR-044. That decision is what Q-30 asks for.

Tests first. `WordsTest` and `ScreenRigTest` don't compile before the change; put empty bodies in first (functions return `""`, `shoot` and `show` do nothing), then every line below fails for its own reason. Both classes: `@RunWith(AndroidJUnit4::class)`, `@GraphicsMode(NATIVE)`, `@Config(sdk = [35], application = Application::class)`.

`app/src/test/kotlin/com/ultimatealarm/app/ui/look/words/WordsTest.kt` (new), now = `ScreenRig.fixedClock`, `_` is a no-break space:
- `hours` (R-505): 06:30, 00:05, 12:30, 23:18 give with 24 hours "06:30", "00:05", "12:30", "23:18", half null, digits "0630"; with 12 hours `say` gives "6:30_AM", "12:05_AM", "12:30_PM", "11:18_PM", `at(06:30)` gives text "6:30", half "AM", digits "630".
- `ofReadsThePhone` (the same): `ShadowSettings.set24HourTimeFormat(false)`, then `Times.of(context, fixedClock).say(06:30)` is "6:30_AM"; with true, "06:30".
- `hoursFollowThePhonesFirstLanguage` (R-501, R-507), a phone with German and then English: `RuntimeEnvironment.setQualifiers("+en-rUS")`, and after it, because that call sets the list too, `LocaleList.setDefault(LocaleList(Locale.GERMANY, Locale.US))`. With the switch missing, `Settings.System.putString(resolver, Settings.System.TIME_12_24, null)`, 06:30 is "06:30". With `ShadowSettings.set24HourTimeFormat(false)` it is "6:30_AM". Broken by: `is24HourFormat(context)` with the context as it came; then the first one is "6:30_AM".
- `aChangeShowsWhenTheAppComesBack` (the same): `rig.show` a `Text(rememberTimes(rig.clock).say(LocalTime.of(6, 30)))`; "06:30" is there. `rig.away { ShadowSettings.set24HourTimeFormat(false) }`; now "6:30_AM" is there.
- `ofUsesTheZoneOfNow`: a clock with zone UTC, default zone set to Asia/Tokyo (back to UTC in `finally`): `Times.of(context, clock).say(fixedClock.instant())` is "15:30".
- `daysAhead` (R-506): 27 Oct "today", 28 Oct "tomorrow", 29 Oct "Thursday", 2 Nov "Monday", 3 Nov "Nov_3", 26 Oct "Oct_26"; with `start` "Today", "Tomorrow". With `dayFirst = true` 3 Nov is "3_Nov". `dayAt(28 Oct 06:30)` is "tomorrow at 06:30".
- `dayFirstFollowsThePhone`: `RuntimeEnvironment.setQualifiers("+en-rGB")`: `Times.of(...).day(3 Nov)` is "3_Nov"; `"+en-rUS"`: "Nov_3". If Robolectric can't answer `getBestDateTimePattern`, drop this test, say so in the pull request, and check "3 Nov" on an emulator set to English (United Kingdom) when the first screen shows a date.
- `daysBack`: 27 Oct "Today", 26 Oct "Yesterday", 21 Oct "Wednesday", 20 Oct "Last Tuesday", 19 Oct "Oct_19".
- `daysOfAnAlarm`: none, Mon to Fri, Sat and Sun, all, {Wed, Mon}: "Once", "Weekdays", "Weekends", "Every day", "Mon Wed"; `every`: "once", "every weekday", "every weekend", "every day", "every Mon Wed".
- `toGo` (R-506): 0 s and 1 s "1_min"; 60 s "1_min"; 61 s "2_min"; 7 h 11 min 20 s "7_h_12_min"; 7 h 59 min 30 s "8_h"; 23 h 59 min 30 s "1_day"; 30 h 1 min "1_day_7_h"; 48 h "2_days".
- `countdown` (the same): 15 min "15_min"; 61 s "2_min"; 60 s and 59.3 s "1_min"; 59 s "59_s"; 41.2 s "42_s"; 0 and -5 s "0_s".
- `measured`: 71 s "1_min_11_s"; 42.9 s "42_s"; 120 s "2_min"; 65 min 10 s "1_h_5_min"; 60 min "1_h".
- `counts`: for every `Count`, 1 and 3: the two texts of the table; 0 takes the second one ("0_alarms"). `percent(91)` is "91_%".
- `onAPhoneInAnotherLanguage`: `"+ja"`: `Counts.of(res, SNOOZES, 1)` is "1_snooze"; `"+ar-rEG"`: `Durations.of(res, 7 h 12 min)` is "7_h_12_min" and `day(29 Oct)` is "Thursday". Fails if someone goes back to `<plurals>` or `%1$d`.
- `names`: every value of the four enums gives the text of the table, each once. `plan`: `Chain([MATH, COLOR_HUNT])` is "Math → Color Hunt", spoken "Math then Color Hunt"; `Single(OCR)` is "Scan text"; `RandomOf({MEMORY, MATH})` is "Random: Math, Memory".

`app/src/test/kotlin/com/ultimatealarm/app/rig/ScreenRigTest.kt` (new), theme `MaterialTheme`:
- `eachShapeReachesTheScreen`: `show` in each of `Shape.ALL`: `LocalConfiguration.current` has the width, height and font scale of the shape, and `LocalDensity.current.density` is 2.
- `thePhoneIsAsAsked`: `Phone(hours24 = false, noAnimations = true, night = true, language = "iw")`: `DateFormat.is24HourFormat` is false, the animator scale 0, `isSystemInDarkTheme()` true, the first language Hebrew. A second `show` with `Phone()` gives true, 1, false, English.
- `theClockMovesWithTheTest`: in `before`, `clock.instant()` is 06:30:00; after `compose.mainClock.advanceTimeBy(2_000)` it is 2 s later; in the next shape it is 06:30:00 again.
- `turningKeepsSavedStateOnly`: a counter in `rememberSaveable` and one in `remember`, both tapped to 2; `recreate(Shape.TURNED)`: 2 and 0, and the width is 844.
- `dialog`: `shoot("rig_dialog")` with a grey page and an open `AlertDialog`. The new picture `rig_dialog.png` shows both. Look at it once.

`RingingThemeTest` passes before and after: a guard for "text is never black on dark". Prove the new half once by hand: empty the body of `RingingTheme`, see the test fail, put it back.

`MathScreenshotTest`, `PhraseScreenshotTest`, `MemoryScreenshotTest`: guards. `:app:verifyRoborazziDebug` is green without recording.

Check by hand: nothing to see on an emulator. Look at `rig_dialog.png`.

Documents: only this brief.

Done when:
- All tests above are green, and `git status` shows none of the six old pictures as changed, one new picture `rig_dialog.png`.
- `ChallengeScreenshotTest.kt` is gone and its six tests run in the three new classes.
- No file of the app outside `ui/look/words/` and `strings_words.xml` has changed.

Found on the way:
