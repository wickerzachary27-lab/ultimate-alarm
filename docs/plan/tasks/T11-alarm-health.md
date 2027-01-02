# T11 The app says what could keep your alarm silent

Status: open · Wave: 2 · Depends on: T02, T03, T07 · Size: medium

Goal: Whoever opens the alarm list in the evening sees the one thing that would keep the alarm silent or hide its screen, what will happen because of it, and a button that leads to the place where it can be changed. Today the list knows three permissions and one text for all of them.

Answers: E-05 (the warning; the store text is T34), E-06 (the warning; that a start that leads to nothing is tried again is T02), E-12, E-17, E-19, E-21, U-17, U-40.
R-133, R-134, R-141, and of R-130 the sentence about the notification type "Ringing alarm".
Partly:
- E-42: the list says "Won’t ring" in T33, widget and tile in T50, the question when an alarm is switched on or saved in T53.
- U-34, U-39, U-151: the new words and rows of the permissions page are T42.
- U-36: the right words per problem come here, the new card is T33.
- U-28: which permission an alarm needs is worked out here; the editor shows it in T46, the list in T53.

Design: `docs/design/spec.md`, "Alarm list", the table "Problem, Heading, Sentence, Button". The card keeps today's red look until T33, so no picture has to match; for the words compare `list-permission-missing-light.png`, `list-two-permissions-missing-light.png`, `list-ringing-channel-blocked-light.png`, `list-do-not-disturb-dark.png` and `list-low-volume-light.png` in `docs/design/screens/`. Where a picture and the table differ, the table counts.

Decided here:
- (seen) Order, worst first: what makes the alarm silent, then what only hides its screen, last the volume. Only the first one is shown; when it is fixed, the next one comes up by itself. A wall of warnings gets dismissed unread.
- (seen) "Very low" volume means the lowest step, or at most 15 % of the highest one. On a phone with 7 steps that is step 1, with 15 steps it is steps 1 and 2.
- (seen) Do Not Disturb warns only while it is on and blocks alarms. What a schedule will do tonight isn't readable.
- (seen) While Do Not Disturb blocks alarms there is no volume warning, because Android then reports the muted volume as 0.
- (seen) Restricted battery use warns on every version from Android 9, also on those that let alarm clocks through: from Android 13 on, such an app doesn't get the broadcast after a restart, so its alarms aren't set again until it is opened.
- A missing exception from battery optimisation is no problem for the list: `setAlarmClock` rings without it. It stays on the permissions page.
- The type "Alarm (backup sound)" isn't checked. It only speaks when the ringing service can't start at all, and a card about it would need words the design doesn't have.
- What an Android version can't answer, or what throws, counts as all right. A false warning every evening would teach people to ignore the card.
- Nothing is blocked: an alarm can be saved and switched on with any of these problems.
- The pause notes keep the last 20 pauses, because only the one around a silent ring is ever asked for.
- (seen) The line about Focus mode stands at the end of today's permissions page already, so that E-12 isn't open until wave 6.

Change:

First commit, no change for the person: pictures of today. Everything else is the second commit.

`app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmListScreen.kt`
- First commit: a last parameter `clock: Clock = Clock.systemDefaultZone()`, used for `now` and the zone, so that pictures stand still.
- Second commit: `problem: Problem?` takes the place of `missingCritical: List<String>`, and `onFix: (Problem) -> Unit` the place of `onPermissions`. The red card shows `stringResource(problem.title)`, `.text` and a button `.button`; with `null` there is no card. Look and place of the card stay.

`app/src/main/kotlin/com/ultimatealarm/app/ui/main/PermissionsScreen.kt`
- First commit: `PermissionsScreen(onBack, onDone, onTest, extra)` keeps its parameters, reads the phone and holds the launcher as today. What it draws moves into
  `@Composable internal fun PermissionsContent(rows: List<PermissionRow>, maker: String?, onBack: (() -> Unit)?, onAllow: (PermissionRow) -> Unit, onDone: () -> Unit, onTest: () -> Unit, extra: @Composable () -> Unit = {})`
  with `internal data class PermissionRow(val permission: AppPermission, val granted: Boolean, val action: PermissionAction)`.
- Second commit: the button asks with `Permissions.toRequest(context, p)` and otherwise calls `SettingsPages.open(context, p.systemPage)`. Below the card "Your phone maker" stands the text `health_focus_mode`, on every phone.

`app/src/main/kotlin/com/ultimatealarm/app/core/Health.kt` (new), no Hilt, no Compose:

    data class Phone(
        val exactAlarms: Boolean = true, val notifications: Boolean = true, val ringingType: Boolean = true, val fullScreen: Boolean = true,
        val batteryRestricted: Boolean = false, val paused: Boolean = false, val disturbBlocksAlarms: Boolean = false, val alarmVolume: Float = 1f,
    ) { companion object { fun of(context: Context): Phone } }
    enum class Problem(@StringRes val title: Int, @StringRes val text: Int, @StringRes val button: Int, val canNotRing: Boolean, val page: SystemPage?)
    object Health { fun problems(phone: Phone): List<Problem>; fun canNotRing(context: Context): Boolean }

| `Problem`, in the order of `problems` | When | `canNotRing` | `page` |
|---|---|---|---|
| `EXACT_ALARMS_AND_NOTIFICATIONS` | both answers are false; stands in place of the two single ones | yes | null |
| `EXACT_ALARMS` | `!exactAlarms` | yes | `EXACT_ALARMS` |
| `PAUSED` | `paused` | yes | `GENERAL` |
| `DO_NOT_DISTURB` | `disturbBlocksAlarms` | no | `DO_NOT_DISTURB` |
| `BATTERY_RESTRICTED` | `batteryRestricted` | no | `APP_DETAILS` |
| `NOTIFICATIONS` | `!notifications` | no | null |
| `RINGING_TYPE` | `!ringingType`, only while `notifications` is true | no | `RINGING_TYPE` |
| `FULL_SCREEN` | `!fullScreen` | no | `FULL_SCREEN` |
| `LOW_VOLUME` | `alarmVolume <= 0.15f`, only while `disturbBlocksAlarms` is false | no | `SOUND` |

- `page == null` means the app's own page "Permissions and battery", because Android's question can be asked there.
- `canNotRing(context)` is `problems(Phone.of(context)).any { it.canNotRing }`. Do Not Disturb and battery use don't count: they may have changed by the time the alarm is due, and "Won’t ring" has to be certain.
- `Phone.of` reads each answer by itself through one private helper that returns the default and logs `HEALTH_UNKNOWN <name>` if it throws. What it reads:
  - `exactAlarms`, `fullScreen`: `Permissions.isGranted` for `EXACT_ALARM` and `FULL_SCREEN`.
  - `notifications`: `NotificationManager.areNotificationsEnabled()`.
  - `ringingType`: the channel `Notifications.CHANNEL_RINGING` is missing (not made yet) or has at least `IMPORTANCE_HIGH`. Below that Android doesn't open a full-screen alarm.
  - `batteryRestricted`: from API 28, `ActivityManager.isBackgroundRestricted`.
  - `paused`: from API 29, `PackageManager.isPackageSuspended()`. If it is false, `PauseNotes.over(context)` is called (below).
  - `disturbBlocksAlarms`: `internal fun disturbBlocks(sdk: Int, filter: Int, categories: Int?): Boolean`, a plain function. `INTERRUPTION_FILTER_NONE`: true. `INTERRUPTION_FILTER_PRIORITY`: true if `categories` is known and lacks `Policy.PRIORITY_CATEGORY_ALARMS`, but false below API 28, where priority mode always lets alarms through. Every other filter: false. `categories` comes from `consolidatedNotificationPolicy` from API 30, from `notificationPolicy` on 28 and 29 (it may throw there: then null).
  - `alarmVolume`: volume of `STREAM_ALARM` divided by its maximum, and 0 at the lowest step (`getStreamMinVolume` from API 28, before that 0).
- Call it when a page comes to the front, never while drawing: it asks Android eight times.

`app/src/main/kotlin/com/ultimatealarm/app/core/SettingsPages.kt` (new):

    enum class SystemPage { EXACT_ALARMS, NOTIFICATIONS, RINGING_TYPE, FULL_SCREEN, BATTERY_LIST, DO_NOT_DISTURB, SOUND, APP_DETAILS, GENERAL }
    object SettingsPages { fun open(context: Context, page: SystemPage): Boolean }

| Page | `Settings.…`, all with `FLAG_ACTIVITY_NEW_TASK` |
|---|---|
| `EXACT_ALARMS` | `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`, `package:` address, from API 31 |
| `NOTIFICATIONS` | `ACTION_APP_NOTIFICATION_SETTINGS` with `EXTRA_APP_PACKAGE`. If the app's notifications are on, only the type can be off, so this opens the page of `RINGING_TYPE` |
| `RINGING_TYPE` | `ACTION_CHANNEL_NOTIFICATION_SETTINGS` with `EXTRA_APP_PACKAGE` and `EXTRA_CHANNEL_ID` = `Notifications.CHANNEL_RINGING` |
| `FULL_SCREEN` | `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`, `package:` address, from API 34 |
| `BATTERY_LIST` | `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` |
| `DO_NOT_DISTURB` | `ACTION_ZEN_MODE_PRIORITY_SETTINGS` |
| `SOUND` | `ACTION_SOUND_SETTINGS` |
| `APP_DETAILS` | `ACTION_APPLICATION_DETAILS_SETTINGS`, `package:` address |
| `GENERAL` | `ACTION_SETTINGS` |

- `open` tries the page, then `APP_DETAILS`, then `GENERAL`, and returns true with the first that starts. It catches `ActivityNotFoundException` and `SecurityException` and logs `SETTINGS_PAGE_MISSING <page>`. False if none started; it never throws. Don't ask `resolveActivity` first: from Android 11 on it hides pages that exist.

`app/src/main/kotlin/com/ultimatealarm/app/core/Permissions.kt`
- `isGranted(context, NOTIFICATIONS)`: the app's notifications are on and the type "Ringing alarm" has high importance or doesn't exist yet, on every Android version. `Phone.of` uses the same two functions.
- `fun toRequest(context: Context, p: AppPermission): String?`: `runtimePermission(p)` unless it is granted already, else null. Without it the button for a switched-off type would ask for a permission that is there, and nothing would happen.
- `val needed: List<AppPermission>` = `EXACT_ALARM, NOTIFICATIONS, FULL_SCREEN, BATTERY`; `fun missing(context: Context): List<AppPermission>`. `critical` and `settingsIntent` go.
- `val AppPermission.systemPage: SystemPage`: `EXACT_ALARMS`, `NOTIFICATIONS`, `FULL_SCREEN`, `BATTERY_LIST` for their own four, `APP_DETAILS` for `CAMERA` and `ACTIVITY`.
- New `object PermissionNeeds` in this file:
  `fun neededFor(alarm: Alarm): List<AppPermission>` = `EXACT_ALARM`; then `CAMERA` if a challenge of the plan is `COLOR_HUNT`, `OCR` or `QR_BARCODE`; then `ACTIVITY` if one is `ACTIVITY` and `alarm.activityMode` is `STEPS`. Every challenge of a chain or of "one at random" counts, the backup doesn't.
  `fun missingFor(alarm: Alarm, isGranted: (AppPermission) -> Boolean): List<AppPermission>` and `fun missingFor(context: Context, alarm: Alarm): List<AppPermission>`.
- The text for Xiaomi, Redmi and POCO becomes: "Xiaomi: Settings → Apps → Manage apps → Ultimate Alarm → enable Autostart, and Battery saver → No restrictions. Under Other permissions, allow “Show on Lock screen” and “Display pop-up windows while running in the background”. Lock the app in the recent-apps screen." It stays in the code with its neighbours; T42 moves them all.

`app/src/main/kotlin/com/ultimatealarm/app/core/SuspendedReceiver.kt` (new): `class SuspendedReceiver : BroadcastReceiver()` and, in the same file, `object PauseNotes`.
- `onReceive`: `ACTION_MY_PACKAGE_SUSPENDED` notes the start and logs `APP_PAUSED`, `ACTION_MY_PACKAGE_UNSUSPENDED` the end and logs `APP_UNPAUSED`; any other action does nothing. It arms nothing. (The app re-arms by itself whenever its process starts, as today.)
- Stored in the preferences "pauses" in device-protected storage, key `pauses`, as `from-until;from-until` in milliseconds; `until` is empty while it lasts. The last 20 are kept. Written with `edit(commit = true)`, because the process may end right after. In no backup: the two files in `app/src/main/res/xml/` list what is copied, and this isn't there.
- Android may send the first broadcast again while the pause lasts: with an open entry a second start changes nothing. An end without a start is dropped. An entry that can't be read is skipped.
- `fun wasPaused(context: Context, at: Instant): Boolean`: an entry with `from <= at < until`, or an open one with `from <= at`. Never throws: false.
- `internal fun over(context: Context, now: Instant = Instant.now())` closes an open entry. The end can be missed while the phone is off, and an entry that stays open would explain every later silent ring wrongly.

`app/src/main/AndroidManifest.xml`: receiver `.core.SuspendedReceiver`, `android:exported="false"`, `android:directBootAware="true"`, with the two actions `android.intent.action.MY_PACKAGE_SUSPENDED` and `android.intent.action.MY_PACKAGE_UNSUSPENDED`. Android itself may still reach it.

`app/src/main/kotlin/com/ultimatealarm/app/ui/main/MainViewModel.kt`: `val problems: StateFlow<List<Problem>>`, empty at the start, and `fun checkHealth(phone: Phone)`, which puts `Health.problems(phone)` into it.

`app/src/main/kotlin/com/ultimatealarm/app/MainActivity.kt`: in the destination "list" a `LifecycleResumeEffect(Unit)` calls `vm.checkHealth(Phone.of(this@MainActivity))`. The list gets `problems.firstOrNull()`. `onFix` opens `SettingsPages.open(this@MainActivity, page)`, or the destination "permissions" if `page` is null. A second tap on the button while Android's page opens is harmless: Android brings the same page to the front.

`app/src/main/kotlin/com/ultimatealarm/app/ui/main/ScanRegistrationDialog.kt`: `SettingsPages.open(context, SystemPage.APP_DETAILS)` in place of `startActivity(Permissions.settingsIntent(…))`.

`app/src/main/res/values/strings_health.xml` (new), with these quotation marks and apostrophes:

| Name | `_title` | `_text` | `_button` |
|---|---|---|---|
| `health_exact_both` | "Alarms won’t ring" | "“Alarms & reminders” and notifications are missing." | "Fix both" |
| `health_exact` | "Alarms won’t ring" | "Android has to allow “Alarms & reminders” first." | "Fix now" |
| `health_paused` | "Alarms won’t ring while the app is paused" | "Take Ultimate Alarm out of Focus mode." | "Open settings" |
| `health_disturb` | "You won’t hear your alarms" | "Do Not Disturb is set to block them." | "Change it" |
| `health_battery` | "Alarms may stay silent" | "Android may stop this app in the background." | "Fix now" |
| `health_notifications` | "The alarm screen won’t open" | "The alarm rings, but you have to open the app to stop it." | "Fix now" |
| `health_type` | "The alarm screen won’t open" | "The notification type “Ringing alarm” is switched off in Android." | "Switch it on" |
| `health_full_screen` | "The alarm screen won’t open by itself" | "You get a notification to tap instead." | "Fix now" |
| `health_volume` | "Alarm volume is very low" | "You may not hear your next alarm." | "Turn it up" |

and `health_focus_mode`: "Don’t choose Ultimate Alarm in Focus mode, and keep it as an essential app in Extreme Battery Saver."

`Capabilities.kt`, which the plan names, needs no change.

Provides:
- Everything in the two code blocks above with package `com.ultimatealarm.app.core`: `Phone`, `Problem`, `Health` for T18, T23, T33, T34, T50, T52, T53; `SystemPage`, `SettingsPages.open` for every button that leads into Android's settings (T33, T34, T42, T46, T47, T48, T52).
- `Permissions.needed`, `.missing(context)`, `.toRequest(context, p)`, `AppPermission.systemPage`: T34, T42. `PermissionNeeds.neededFor`, `.missingFor`: T42, T46, T47, T53. Only a missing `CAMERA` means "rings with Math"; without `ACTIVITY` the movement sensor counts the steps.
- "Only this time" looks allowed for about a minute. So every page asks again when it comes to the front, and nobody stores the answer.
- `PauseNotes.wasPaused(context, at)`: T44 and T53, to say why a ring was silent. A paused app can't be opened, so `Problem.PAUSED` itself is rarely seen.
- `MainViewModel.problems`, `checkHealth(phone)`: T33. `health_focus_mode`: T42.
- Pages take the texts from `Problem`, never by string name. Icons and colours belong to the page that draws the card.

Leave alone: how alarms are set, started or rung (T02, T08, T12); the time in the list's rows (T33); the order, titles and reasons of today's permissions (T42); `Notifications.kt` (T56); the text of `docs/STORE.md` and `docs/PLAY_POLICY.md` (T34).

Tests first (each class with `@RunWith(AndroidJUnit4::class)` and `@Config(sdk = [35], application = Application::class)` unless it says otherwise). Put the names in first: `problems` returns an empty list, `Phone.of` returns `Phone()`, `wasPaused` returns false, `SettingsPages.open` starts the page without catching anything, `isGranted` stays as it is.
- `app/src/test/kotlin/com/ultimatealarm/app/core/HealthTest.kt` (new). `@Before`: `ShadowAlarmManager.setCanScheduleExactAlarms(true)`, because Robolectric starts each test with false:
  - Each wrong answer alone gives exactly its problem, for all eight. Fails: empty list.
  - Exact alarms and notifications together give `EXACT_ALARMS_AND_NOTIFICATIONS` alone. Everything wrong at once gives `EXACT_ALARMS_AND_NOTIFICATIONS, PAUSED, DO_NOT_DISTURB, BATTERY_RESTRICTED, FULL_SCREEN`, in this order. Fails: empty list.
  - `alarmVolume` 0, 1/7 and 2/15 warn, 2/7 and 3/15 don't. Fails on the first three.
  - `canNotRing` is true for the first three values of `Problem` and for no other. Guards E-42's "only when it is certain".
  - `Phone.of` with one shadow changed at a time: `ShadowAlarmManager.setCanScheduleExactAlarms(false)`; `setNotificationsEnabled(false)`; the channel "ringing" with `IMPORTANCE_DEFAULT` (and true with `IMPORTANCE_HIGH` and without a channel); `setBackgroundRestricted(true)`; filter NONE, and PRIORITY with a consolidated policy of 0, block, while ALARMS, ALL and PRIORITY with `PRIORITY_CATEGORY_ALARMS` don't; volume 1 of 1 to 7 gives 0, volume 3 gives 3/7. Fails: always `Phone()`. Full-screen and paused can't be changed in Robolectric; they are checked by hand.
  - `disturbBlocks(27, INTERRUPTION_FILTER_PRIORITY, null)` is false. Guards Android 8.
  - A `ContextWrapper` whose `getSystemService` throws gives `Phone()`. Guards R-133's last sentence: what can't be answered counts as all right.
  - `Permissions.isGranted(NOTIFICATIONS)` is false when `POST_NOTIFICATIONS` is granted and the channel has `IMPORTANCE_LOW` (E-19, R-130). Fails: today only the permission is asked, so it is true.
  - Pause notes: start at 1,000, again at 2,000, end at 3,000: paused at 1,500 and 2,500, not at 500 and 3,000. Start only: paused at any later time, and not any more after `over`. 21 pauses leave 20. The text "x;5-;" is read as one open pause. Another action notes nothing. Fails: `wasPaused` is always false.
- `app/src/test/kotlin/com/ultimatealarm/app/core/SettingsPagesTest.kt` (new), with `shadowOf(application).checkActivities(true)`, so that a page that isn't registered throws as on a phone (R-134, U-40):
  - No page registered: `open` returns false for each `SystemPage`. Fails: `ActivityNotFoundException`, as today.
  - Only the app's details page registered: every page ends there, with `package:<app id>`. Only `ACTION_SETTINGS`: every page ends there. Both fail the same way.
  - A page that exists but throws `SecurityException` leads to the details page. Fails: it throws.
  - All registered: action, address and extras for each row of the table above. `NOTIFICATIONS` opens the type's page while the app's notifications are on, and the app's notification page when they are off. Fails on the first half.
- `app/src/test/kotlin/com/ultimatealarm/app/core/PermissionFlowTest.kt` (plain JUnit, stays so): with nothing granted, Math needs `EXACT_ALARM`; a chain of Math and Color Hunt `EXACT_ALARM, CAMERA`; one at random of Memory and Activity with steps `EXACT_ALARM, ACTIVITY`; Activity with squats `EXACT_ALARM`; Math with Color Hunt as backup `EXACT_ALARM`. With everything granted none is missing. Fails: new names return an empty list.
- `app/src/test/kotlin/com/ultimatealarm/app/core/OemGuidanceTest.kt`: the text for "Xiaomi", "redmi" and "POCO" names both switches. Fails today (E-21).
- `app/src/test/kotlin/com/ultimatealarm/app/ManifestExposureTest.kt`: `.core.SuspendedReceiver` is there, not exported, and works before the first unlock. Fails: no such receiver.
- `app/src/test/kotlin/com/ultimatealarm/app/ui/main/MainViewModelTest.kt` (from T03): `checkHealth(Phone(fullScreen = false))` gives `[FULL_SCREEN]`, then `checkHealth(Phone())` gives an empty list (U-17). Fails: always empty.
- Pictures with `ScreenRig`, in today's `UltimateAlarmTheme`. First commit: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/ListScreenshotTest.kt` (new) with `list_today_empty`, `list_today_three` (07:00 "Work" on weekdays, 08:30 once, 09:15 off) and `list_today_missing` (today's card with "Notifications"); `PermissionsScreenshotTest.kt` (new, same folder) with `permissions_today_missing` and `permissions_today_allowed`. Second commit: `list_today_missing` shows `Problem.NOTIFICATIONS`, new are `list_today_disturb` and `list_today_paused`, the only place where the paused card can be looked at; the two of the permissions page get the new last line. The other pictures must not change.

Check by hand (`PKG` is `com.ultimatealarm.app`, or `com.ultimatealarm.app.debug` once T09 is merged; the emulator runs Android 17):
1. Open the list, press Home, `adb shell appops set $PKG USE_FULL_SCREEN_INTENT deny`, open the app again: "The alarm screen won’t open by itself". Turn the phone: the card stays. "Fix now" opens Android's page; allow it there, go back: the card is gone without any other tap (U-17).
2. `adb shell cmd notification set_dnd none`, Home, back: "You won’t hear your alarms"; "Change it" opens the page for Do Not Disturb. Then `set_dnd alarms`: no card. Leave it there, set the ringer to silent in Android's sound settings, and let a saved alarm ring with the screen off: `dumpsys audio` shows a started player with `USAGE_ALARM` and `mutedState:none` (R-141). `set_dnd off` at the end.
3. `adb shell cmd media_session volume --stream 4 --set 1`: "Alarm volume is very low". With `--set 5` the card is gone.
4. `adb shell cmd appops set $PKG RUN_ANY_IN_BACKGROUND ignore`: "Alarms may stay silent"; the button opens the app's page in Android's settings. Add `set_dnd none`: only the card about Do Not Disturb shows. Set both back (`allow`, `off`).
5. `adb shell am start -a android.settings.CHANNEL_NOTIFICATION_SETTINGS --es android.provider.extra.APP_PACKAGE $PKG --es android.provider.extra.CHANNEL_ID ringing`, switch the type off: the list says "The alarm screen won’t open" with "Switch it on", the permissions page shows "Notifications" as not granted, and its button opens the page of this type, not nothing.
6. `adb shell cmd package suspend $PKG`, then `unsuspend`: `adb logcat -d -s UltimateAlarm` has `APP_PAUSED` and `APP_UNPAUSED`.
7. `adb shell pm revoke $PKG android.permission.POST_NOTIFICATIONS` and open the app: "Fix now" opens the app's own page, whose button asks.

An emulator can't show Focus mode, Extreme Battery Saver or what a maker's own battery rules do: that is point 4 of "For the borrowed phone" in `docs/plan/plan.md`. The card for exact alarms needs Android 12; without such an emulator, `HealthTest` and `SettingsPagesTest` have to do.

Documents: this brief. Into the pull request for T58: `docs/DEMO.md` step 3 names the old card "Alarms may not ring" and the word "Missing:"; `docs/STRINGS.md` counts three inline texts fewer in `AlarmListScreen.kt`. ADR-049 is written already; change nothing in it.

Done when:
- All tests above pass, and those marked as failing were seen to fail first.
- The first commit changes no behaviour: its pictures were taken before the second one.
- Points 1 to 7 by hand gave what stands there, and after point 2 the ring stopped only after its sums.
- No call of `startActivity` with an action of `android.provider.Settings` is left outside `SettingsPages.kt` (`grep -rn "Settings.ACTION" app/src/main/kotlin`).
- `Permissions.critical` and `Permissions.settingsIntent` are gone.

Found on the way:
