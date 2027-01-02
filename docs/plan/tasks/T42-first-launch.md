# T42 First launch and permissions in the new look

Status: open · Wave: 6 · Depends on: T07, T09, T11, T13, T14, T15, T18, T23, T33, T34 · Size: large

Goal: The first screen says what kind of alarm this is and how the emergency stop works. Then the app asks for what every alarm needs, and setting up ends in the first alarm. Whoever says no to everything gets there just as well.

Answers:
- U-13, U-26, U-34, U-37, U-38, U-39, U-82, U-97, U-111, U-151.
- Partly: U-16 (setting up ends in the editor; the empty list is T33's), U-64 (these pages at 200 %), U-34 (that a camera alarm says so when the permission is gone again is T46's and T53's).
- R-130, R-131, R-132, R-504, R-513. ADR-065; ADR-025 stays (setup is no hard gate).

Design:
- `docs/design/spec.md`: "First launch and permissions." in "Registering, first launch, permissions, nap, statistics, settings".
- `docs/design/assets/code/screens-home.js`, `UA.screens.first` and `UA.screens.permissions`; `look.css`, `.stick`. 1 px there is 1 dp.
- Pictures in `docs/design/screens/`: `first-launch-dark.png`, `first-launch-light.png`, `still-first-launch-light.png`, `turned-first-launch-light.png`, `large-text-small-phone-first-launch-light.png`, `large-text-small-phone-first-launch-light-end.png`, `permissions-dark.png`, `permissions-light.png`, `permissions-light-end.png`,
  `permissions-ready-dark.png`, `permissions-ready-light.png`, `permissions-refused-light.png`, `large-text-small-phone-permissions-light.png`, `large-text-small-phone-permissions-light-end.png`.

Decided here:
- **Nothing holds anybody up.** No question comes by itself, no answer is required, and the button at the bottom is always there and always works. The table under 7 says what each "no" means for the alarm.
- **The note about the setup stays on this phone** (ADR-065). If reading the alarms fails or takes longer than 2 s, the app goes on as if there were none: the welcome is a small mistake then, an empty screen would be a big one.
- (seen) "Continue without notifications" leads to the editor for the first alarm too, not only "Set your first alarm". Otherwise the people who say no end on an empty list.
- (seen) On a new phone that brought alarms along, there is no welcome, and the button says "Done" and leads to the list.
- (seen) The page shows only what this Android version can refuse, so at most six entries; the pictures show all seven to have each once. "Alarms & reminders" is there on Android 12 and 12L alone.
- (seen) "Test my alarm" is no longer on this page. The list offers it as long as it hasn't worked once (T33), and the settings always (T34).
- (seen) The steps for the maker of the phone keep their heading "Your phone maker" and stand before the last line. The pictures have no such phone.
- The count "2 things are missing" counts only what every alarm needs. Camera and steps are a choice.
- Battery use keeps leading to Android's list. The direct question (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) was turned down: it needs one more permission, and Google Play allows it only for few apps.

Change:

1. `app/src/main/kotlin/com/ultimatealarm/app/core/Permissions.kt`

   ```kotlin
   enum class AppPermission(@StringRes val title: Int, @StringRes val why: Int, @StringRes val button: Int, @StringRes val whyShort: Int = why)
       { EXACT_ALARM, NOTIFICATIONS, FULL_SCREEN, BATTERY, UNUSED, CAMERA, ACTIVITY }      // in this order on the page
   ```

   | | Title | Why | Button | Can be missing on |
   |---|---|---|---|---|
   | `EXACT_ALARM` | "Alarms & reminders" | "Rings to the minute." | "Allow exact alarms" | Android 12, 12L (31, 32) |
   | `NOTIFICATIONS` | "Notifications" | "Shows the ringing alarm." | "Allow notifications" | all |
   | `FULL_SCREEN` | "Full-screen alarms" | "Opens the alarm on a locked phone." | "Allow full-screen alarms" | from 14 (34) |
   | `BATTERY` | "Unrestricted battery use" | "So the phone doesn’t silence the alarm. Choose “All apps”, find Ultimate Alarm and choose “Don’t optimize”." | "Open the battery list" | all |
   | `UNUSED` | "Don’t pause this app when unused" | "Otherwise Android takes its permissions away after months." | "Open app settings" | from 11 (30) |
   | `CAMERA` | "Camera" | "For Color Hunt, Scan text and QR / barcode. Choose “While using the app”. Pictures are never saved." Short: "For Color Hunt, Scan text and QR / barcode." | "Allow camera" | all |
   | `ACTIVITY` | "Physical activity" | "For counting steps." | "Allow physical activity" | from 10 (29) |

   - `fun canBeMissing(p: AppPermission, sdk: Int = Build.VERSION.SDK_INT): Boolean`: the last column.
   - `UNUSED`: granted is `packageManager.isAutoRevokeWhitelisted` from API 30, true below; `runtimePermission` null; `systemPage` `APP_DETAILS`, where the switch is.
   - `needed` (T11) gets `UNUSED` as its last entry; the row in the settings counts it from then on. `val forSomeChallenges = listOf(CAMERA, ACTIVITY)`. `Problem` (T11) doesn't change: a missing `BATTERY` or `UNUSED` alone makes no card on the list.
   - `OemGuidance.forManufacturer(manufacturer: String = Build.MANUFACTURER): Int?`, in the same file: the same makers, the texts as strings (8). "honor" stays with Huawei.
2. `app/src/main/kotlin/com/ultimatealarm/app/core/PermissionFlow.kt`. What is there stays; `PermissionAction.labelFor` still has a caller, `ScanRegistrationDialog.kt`, until T47.

   ```kotlin
   enum class Start { LIST, WELCOME, PERMISSIONS }                                                  // beside PermissionFlow
   fun setupDone(context: Context): Boolean
   fun noteSetupDone(context: Context)
   fun setupDone(note: Boolean?, oldNote: Boolean, updated: Boolean): Boolean                       // note ?: (oldNote && updated)
   fun askAgain(alarms: List<Alarm>, isGranted: (AppPermission) -> Boolean): Boolean
   fun start(done: Boolean, alarms: List<Alarm>, isGranted: (AppPermission) -> Boolean): Start
   ```

   | Setup done | Alarms stored | Something they need is missing | `start` |
   |---|---|---|---|
   | yes | – | – | LIST |
   | no | none | – | WELCOME |
   | no | yes | yes | PERMISSIONS |
   | no | yes | no | LIST |

   - Stored: `setup_done` = true in `phonePrefs(context)` (T18), device-protected, in no backup. The old note, `onboarded` in the preferences "app", is read only while the new one is missing, and counts only if `PackageInfo.lastUpdateTime` is later than `firstInstallTime`. If it counts, `setup_done` is written at once. "app" is never written again.
   - `askAgain`: an alarm is stored, switched on or not, and something of `needed` or of `PermissionNeeds.missingFor(alarm)` (T11) is missing.
3. `app/src/main/res/xml/backup_rules.xml` and `data_extraction_rules.xml`: the three lines with `app.xml` go.
4. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AppNav.kt`
   - `AppPages`: `permissions` becomes `@Composable (Leave) -> Unit = { PermissionsRoute(it) }`. New last parameter `setup: @Composable (Boolean, Leave) -> Unit = { welcome, leave -> SetupRoute(welcome, leave) }`.
   - `AppNav` gets a last parameter `storedAlarms: @Composable () -> List<Alarm>? = { hiltViewModel<MainViewModel>().alarms.collectAsStateWithLifecycle().value }`, null until the list was read (T33). It is called only while the start isn't known.
   - `var start by rememberSaveable { mutableStateOf(if (PermissionFlow.setupDone(context)) Start.LIST else null) }`. While it is null: only the ground. It is set from `storedAlarms()`, or from an empty list after 2 s. Saved, because the first destination of a NavHost must be the same after turning the phone.
     When it becomes LIST without the note, call `noteSetupDone`, or the question would come back with the first permission that is taken away.
   - First destination: LIST → "list", else "onboarding", which shows `pages.setup(start == Start.WELCOME, leave)`.
   - Leaving the setup, with T18's guard against a second tap: `noteSetupDone(context)`; `navigate("list") { popUpTo("onboarding") { inclusive = true } }`; after WELCOME also `navigate("edit/0")`. So Back from the first alarm leads to the list, never back into the setup.
   - `asked` (T18) keeps its rule: on "onboarding" nothing, else the page "permissions" on top. While `start` is null it waits.
   - The ground: `UltimateAlarmTheme` in the middle goes, the background is `Look.colors.ground` of `ChosenLookTheme`.
5. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/PermissionsRoute.kt`

   ```kotlin
   @Composable fun PermissionsRoute(leave: Leave)                       // from list and settings
   @Composable fun SetupRoute(welcome: Boolean, leave: Leave)           // welcome, then the permissions; false: the permissions alone
   ```

   - Both read the needs in a `LifecycleResumeEffect` and after each answer: `AppPermission.entries.filter { Permissions.canBeMissing(it) }`; ALLOWED by `isGranted`; REFUSED if it isn't granted, `Permissions.toRequest` (T11) has a name and `PermissionFlow.buttonAction` says `OPEN_SETTINGS`; else MISSING. So "Only this time" is right again as soon as the page comes back.
   - `allow`: `toRequest` has a name and the state isn't REFUSED → the launcher with `pending` and `rationaleBefore` as today (`rememberSaveable`, because Android's question outlives a rotation). Otherwise `SettingsPages.open(context, permission.systemPage)` (T11). While `pending` is set, a second tap does nothing. The answer clears it, and so does coming to the front without one, so that a lost answer never blocks the buttons.
   - `SetupRoute`: `var asking by rememberSaveable { mutableStateOf(!welcome) }`. "Set it up" sets it; Back on the permissions sets it back if there is a welcome, else Back leaves the app as everywhere. `hasAlarms = !welcome`. Around it `Modifier.semantics { testTagsAsResourceId = true }`.
   - Both in `ChosenLookTheme`. `MainViewModel` isn't needed here any more.
6. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/SetupScreen.kt` (new)

   ```kotlin
   enum class NeedState { ALLOWED, MISSING, REFUSED }                   // REFUSED: for good, only Android's settings can change it
   data class Need(val permission: AppPermission, val state: NeedState)
   class SetupActions(val allow: (Need) -> Unit, val next: () -> Unit, val back: (() -> Unit)?)
   @Composable fun WelcomeScreen(onNext: () -> Unit, clock: Clock = Clock.systemDefaultZone())
   @Composable fun SetupScreen(first: Boolean, needs: List<Need>, @StringRes advice: Int?, actions: SetupActions, hasAlarms: Boolean = false)
   ```

   - **Welcome**, no top bar. Digits `rememberDigits(Times.at(LocalTime.of(6, 30)).digits, CrowdPose.RISING, done = 0.56f)`, `colors = Look.colors.awake`, silent, in all height that is left (at least 130 dp). Below, 34 dp away, 26 at the sides: `setup_title` in `text50`, a heading; 14 dp; `setup_about`; 12 dp; `setup_emergency` with its first words bold. At the bottom, pinned:
     `MainButton(setup_start)`.
     Big text: everything above the button scrolls, digits 136 dp high with `least = 480`, title in `text36`. Turned: digits left in 400 dp, text right, centred in the height, the button below the text.
     T14's `BarIcons()`; insets on all sides.
   - **Permissions**: `LookPage(title = if (first) setup_needs else words_permissions, onBack = actions.back, bottom = if (first) …)`, one column.
     - The first line in `text24`, 6 dp above, `LiveRegionMode.Polite`: `setup_ready`, or `missingForAlarms(res, n)` (T34) with n from the group "needed".
     - `GroupHeading(setup_group_needed)`, its rows, 26 dp, `GroupHeading(setup_group_some)`, its rows. `RowLine` between two rows. A group without rows isn't shown.
     - A row, 10 dp above and below: `AllowedBar(allowed)` (T13), 10 dp, the title in `text16Bold`, below it `setup_allowed` in `quiet` or `setup_missing` in `error`, bold. If something is missing: the reason over the full width, 2 dp above, 12 below, and `SmallButton(kind = MAIN)` over the full width, 16 dp below it.
       REFUSED: `whyShort`, a space and `setup_refused`; the button says `setup_open_settings`.
     - For a screen reader title, state and reason are one stop: "Notifications, missing. Shows the ringing alarm." The button is the next: "Allow notifications".
     - With `advice`: 26 dp, `GroupHeading(setup_maker)` and the text. At the end, 26 dp above, `health_focus_mode` (T11) in `quiet`.
     - Bottom button, `testTag("setup_next")`, as the one of the welcome:

       | Missing in "needed" | Form | Text |
       |---|---|---|
       | nothing | `MainButton` | "Set your first alarm"; with `hasAlarms` "Done" |
       | only notifications | `SecondButton(tall = true)` | "Continue without notifications" |
       | one other | the same | "Continue without it" |
       | two and more | the same | "Continue without them" |
   - Delete `app/src/main/kotlin/com/ultimatealarm/app/ui/main/PermissionsScreen.kt` and `app/src/test/kotlin/com/ultimatealarm/app/ui/main/PermissionsScreenshotTest.kt`.
7. What a "no" means. Nothing is built for this table; it is what the tests and the checks by hand hold, and the reason why the button may always lead on.

   | Declined | Does the alarm ring? | What is different, and where it is said |
   |---|---|---|
   | Alarms & reminders | **No.** Android 12 refuses to set it. | The alarm is stored. The list says "Alarms won’t ring" with "Fix now" (T11, T33). Once it is allowed, all alarms are set by themselves, as today. From Android 13 on nobody can decline it. |
   | Notifications | Yes, with sound and vibration. | The screen doesn't open by itself. Opening the app leads straight to the alarm. The list warns. |
   | Full-screen alarms | Yes. | On a locked phone a notification comes, and a tap opens the alarm. The list warns. |
   | Unrestricted battery use | Yes, as an alarm clock Android wakes the phone for it. Some makers stop apps anyway. | The steps for that maker. |
   | Don't pause when unused | Yes, as long as the app is used. | After months without use Android may take permissions away. |
   | Camera | Yes. | The replacement challenge, Math by default. |
   | Physical activity | Yes. | The movement sensor counts the steps. |
   | All of them | As the rows say: from Android 13 on it rings. | |
8. `app/src/main/res/values/strings_setup.xml` (new). For each permission `setup_exact`, `setup_notifications`, `setup_full_screen`, `setup_battery`, `setup_unused`, `setup_camera`, `setup_activity`, each with `_title`, `_why`, `_button` from the table in 1, and `setup_camera_why_short`. And:

   | Name | Text |
   |---|---|
   | `setup_title` | "It stops when you’re up" |
   | `setup_about` | "Solve sums, find a color or walk 60 steps. You choose what ends your alarm." |
   | `setup_emergency`, `setup_emergency_start` | "%1$s hold “%2$s” for 3 seconds. It’s on every alarm screen." with %2$s = `words_emergency_stop`; "In an emergency," |
   | `setup_start` | "Set it up" |
   | `setup_needs` | "What your alarm needs" |
   | `setup_ready` | "Your alarms can ring." |
   | `setup_group_needed`, `setup_group_some` | "Needed so that alarms work", "Only for some challenges" |
   | `setup_allowed`, `setup_missing` | "Allowed", "Missing" |
   | `setup_row_allowed`, `setup_row_missing` | spoken: "%1$s, allowed", "%1$s, missing. %2$s" |
   | `setup_refused`, `setup_open_settings` | "You said no before, so only Android’s settings can change it.", "Open Android’s settings" |
   | `setup_first_alarm`, `setup_done` | "Set your first alarm", "Done" |
   | `setup_without_notifications`, `setup_without_one`, `setup_without_many` | "Continue without notifications", "Continue without it", "Continue without them" |
   | `setup_maker` | "Your phone maker" |
   | `setup_samsung` | "Samsung: Settings → Apps → Ultimate Alarm → Battery → Unrestricted. Also remove it from Settings → Battery → Background usage limits → Sleeping apps and Deep sleeping apps." |
   | `setup_xiaomi` | T11's text for Xiaomi, unchanged, with curly quotation marks |
   | `setup_oneplus` | "OnePlus: Settings → Battery → Battery optimization → Ultimate Alarm → Don’t optimize. Also Settings → Apps → Ultimate Alarm → Battery usage → Allow background activity." |
   | `setup_huawei` | "Huawei: Settings → Battery → App launch → Ultimate Alarm → Manage manually, and switch on Auto-launch, Secondary launch and Run in background." |

Provides:
- For T46, T47, T53: `AppPermission.title`, `.why`, `.button`, now as strings; `Permissions.canBeMissing(p, sdk)` (T50 too). In `PermissionFlow` these stay as they are: `buttonAction(context, runtime)`, `showRationale(context, permission)`, `onResult(context, permission, granted, rationaleBefore)`, `activityOf(context)`. Ask `Permissions.toRequest` and `buttonAction` before asking Android, as in 5.
- For T56, on a device: a fresh install shows "Set it up", then "What your alarm needs". Two taps on the button with the resource id `setup_next` lead past both, into the editor; Back leads to the list. With `setup_done` = true in `phonePrefs(context)` the list comes at once.
- For T56 and T58: `start`, `noteSetupDone`, `AppPages.setup`, `AppPages.permissions(leave)`, pictures `setup_…`.
- `scripts/screenshot.sh` and `docs/DEMO.md` still describe the old page; T58 changes them.

Leave alone:
- The warning card on the list and its words: T11, T33. Asking when a challenge is chosen: T46. Asking when an alarm is saved, and the note on an alarm: T53.
- The row in the settings: T34. The editor: T41. `MainActivity.kt`: nothing (T18 was the last to change it).
- `ScanRegistrationDialog.kt`: T47. What the ringing screen does without a permission: T43.

Tests first. Names first: `start` returns LIST, `setupDone(note, …)` `note ?: oldNote`, `canBeMissing` true, both screens empty. `ScreenRig(checkAccessibility = true)` (T09) and the class header of T07.

`app/src/test/kotlin/com/ultimatealarm/app/core/PermissionFlowTest.kt` (plain JUnit)
- `theNoteDecidesAndTheOldOneOnlyAfterAnUpdate` (R-513): note true → done, whatever else; no note, old note, updated → done; no note, old note, fresh install → not; nothing → not. The third fails.
- `setupComesOnceIfSomethingIsMissing` (R-513): the four rows of the table in 2, with a Math alarm and a Color Hunt alarm. Also: with only the camera missing, the Color Hunt alarm leads to PERMISSIONS, the Math alarm to LIST.
- `onlyWhatThisAndroidCanRefuse` (R-130, U-151): the whole list for 26, 29, 30, 31, 33, 34 and 37 as in the table in 1. Fails: all seven each time.
- `nothingAboutTheSetupIsInTheBackup` (R-513): both files in `src/main/res/xml/` name neither `app.xml` nor `phone.xml`, and still `ultimate-alarm.db` and `settings.xml`. Fails: `app.xml` is there.

`app/src/test/kotlin/com/ultimatealarm/app/core/OemGuidanceTest.kt`: the same makers, now with a string; "Google" none.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/SetupScreenshotTest.kt` (new)
- First commit, still with T11's `PermissionsContent` in `PermissionsScreenshotTest`: `permissions_today_refused` and `permissions_today_small` beside T11's two. They go with the old page.
- Second commit: `setup_welcome` in `Shape.ALL`, `setup_welcome_light`, `setup_welcome_still_light`; `setup_missing` in `Shape.ALL` (all seven entries; missing: notifications, full screen, battery, camera, activity), `setup_missing_light`, `setup_one_missing_light` (from the settings, `first = false`, full screen and camera), `setup_ready_dark`, `setup_ready_light`, `setup_refused_light`
  (notifications), `setup_xiaomi_light`, `setup_graphite`, `setup_cobalt`. For RISING the resting picture: `Phone(noAnimations = true)`.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/SetupBehaviourTest.kt` (new)
- `theWelcomeNamesTheEmergencyStop` (R-504, U-82): "It stops when you’re up" and "In an emergency, hold “Emergency stop” for 3 seconds. It’s on every alarm screen." stand there before any permission is named.
- `theButtonAlwaysLeadsOn` (R-504, U-111): for nothing missing, each of the seven alone, all five of "needed", and all seven REFUSED: `setup_next` has the text of the table, is enabled, lies inside the window without scrolling in PHONE and in SMALL, and a tap calls `next`.
- `withAlarmsItSaysDone` (R-513).
- `twoGroups` (R-130, U-38): "Camera" and "Physical activity" stand below "Only for some challenges", the others above it. With only camera and activity missing the first line says "Your alarms can ring."
- `aRowIsOneStopAndItsButtonNamesIt` (U-26): one node "Notifications, missing. Shows the ringing alarm.", then a button "Allow notifications"; allowed: "Notifications, allowed" and no button.
- `theStepsAreOnThePage` (R-132, U-39): the battery row names "All apps" and "Don’t optimize". With "samsung", "Xiaomi", "OnePlus" and "HUAWEI" the page has that maker's steps, and Xiaomi's contain "Show on Lock screen" and "Display pop-up windows while running in the background".
- `nothingIsAskedBeforeTheReasonIsRead` (R-131): after `SetupRoute(welcome = false)` has drawn, `shadowOf(activity).lastRequestedPermission` is null; the reason for the camera is there. Take the activity from the content, with `LocalActivity.current`; the rig hands out none. After a tap on "Allow camera" it is `CAMERA`. Guards that no later change asks at the start.
- `afterAFinalNoTheButtonOpensAndroidsSettings` (R-131): the preferences "permissions_denied" have `android.permission.CAMERA` = true, and there is no rationale. The row says "For Color Hunt, Scan text and QR / barcode. You said no before, so only Android’s settings can change it."; the tap starts `ACTION_APPLICATION_DETAILS_SETTINGS`, and no question was asked.
- `comingBackReadsAgain` (U-34): `rig.away { shadowOf(packageManager).setAutoRevokeWhitelisted(true) }` turns "Don’t pause this app when unused" from missing to allowed. The first line counts one less.
- `turningKeepsThePlace`: on the permissions `recreate(Shape.TURNED)`: still there; Back leads to the welcome.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/AppNavTest.kt`: `onboarded` becomes `PermissionFlow.noteSetupDone(context)` in the `@Before`; the pages get `setup`.
- `setupEndsOnceAndInTheEditor` (R-504), in place of `setupEndsOnce`: no note, no alarms. The setup calls `leave()` twice. "EDIT" is there; Back: "LIST"; `previousBackStackEntry` is null; the note is there. Fails: it ends on the list.
- `withRestoredAlarmsItEndsOnTheList` (R-513): no note, one alarm, notifications off: `setup` with `welcome = false`; after `leave()` "LIST", no editor. A second start: "LIST" at once.
- `withTheNoteNobodyWaits` (R-513): `storedAlarms` throws if it is called; "LIST" is in the first frame. With `onboarded` = true in "app" and `shadowOf(packageManager).getInternalMutablePackageInfo(packageName)` with a later `lastUpdateTime`: the same, and `setup_done` is written.
- `nobodyWaitsLongerThanTwoSeconds`: `storedAlarms = { null }`. After 1.9 s only the ground, after 2.1 s the setup with `welcome = true`.
- `theGroundStaysInBetween` (T18): the pixel is now Daybreak's LIGHT `ground`. `askedOpensThePermissionsOnTop` stays, its half about the setup now with the page `setup`; new half: asked while the start isn't known opens the page once the list is there.

R-504's last sentence, "Test my alarm" after 10 s, is held by two tests: `theTestSaysWhenItRings` in `SettingsScreenshotTest` (T34) for the row and what it says, `skippingAndTestingUseTheClockFromOutside` in `MainViewModelTest` (T33) for the 10 s.

Check by hand. `PKG=com.ultimatealarm.app.debug`, `adb shell pm clear $PKG` before each round.
- Compare welcome and permissions with the pictures under "Design", light and dark, turned, and at 200 % on 320 x 640 dp.
- **Say no to everything**, Android 14 or later: "Set it up", each question "Don’t allow", "Continue without them". The editor is there. Save an alarm two minutes ahead, lock the phone. It rings (`adb shell dumpsys audio | grep -i usage_alarm` shows a player). Open the app: the alarm screen is there; solve it. Then the same with `adb shell appops set $PKG USE_FULL_SCREEN_INTENT deny` and
  notifications allowed: a notification, a tap opens the alarm. The list shows its warning both times.
- On an emulator with Android 12: `adb shell appops set $PKG SCHEDULE_EXACT_ALARM deny`. The page has "Alarms & reminders, missing", the setup ends in the editor, the alarm is stored, the list says "Alarms won’t ring". Allow it there: `adb shell dumpsys alarm | grep -A3 "Next alarm clock"` shows it.
- Press each button once: each leads to the page it names. In the battery list follow the steps on the row, word for word.
- Camera "Only this time", home, two minutes later back: the row says missing again.
- A phone that brought alarms along, without a second phone: `adb shell pm clear $PKG`, then `adb shell am broadcast --include-stopped-packages -a com.ultimatealarm.app.debug.CONTROL -p $PKG --es cmd alarm --ei minutes 600 --ez repeat true`, open the app: "What your alarm needs" comes first, no welcome, and "Continue without …" leads to the list with the alarm. Close and open: the list. A real move with Android's backup can't be shown
  on an emulator; nobody checks it before 1.0.
- An update: install the build from before this task, finish its setup, install this one over it (`adb install -r`). The list comes at once.
- TalkBack through both pages: each row is one stop, then its button. Allow one thing: the new first line is spoken.

Documents:
- Only this brief. For T58, in the pull request: `docs/STRINGS.md` loses the inline texts of `PermissionsScreen.kt`, `Permissions.kt` and `OemGuidance`; `docs/DEMO.md` and `scripts/screenshot.sh` name the old setup.

Done when:
- All tests above pass and, apart from the guards, were seen failing first. The full check and the connected tests are green.
- With everything declined on Android 14 or later an alarm rings, and the pull request has the capture of `dumpsys audio` and of the screen after opening the app.
- `grep -rn "onboarded" app/src/main` finds only the one read in `PermissionFlow.kt`; `grep -rn "app.xml" app/src/main/res/xml` finds nothing.
- `grep -rln "RequestPermission" app/src/main` finds nothing below `ring/`, `ui/ringing/` or `ui/challenge/` (R-131: never while an alarm rings).

Found on the way:
