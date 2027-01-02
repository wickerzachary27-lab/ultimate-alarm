# T18 One route file for each page, and the chosen colour set is stored

Status: open · Wave: 3 · Depends on: T03, T04, T07, T09, T11, T14 · Size: large

Goal: Tapping Save or Back twice no longer empties the app or stores an alarm twice. In light mode the clock at the top of
the phone can be read, and nothing dark flashes at the start or between pages. A phone set to Arabic, Hebrew or Persian no
longer mirrors pages whose every word is English. The app can remember one of three colour sets, though nobody can choose
one yet.

Answers: U-01, A-16, V-04, U-73, V-05, M21. Partly: A-06, whose values are T04's and whose choice on the settings page is
T34's.
Requirements: R-508, R-174, R-175, R-176.

Design: `docs/design/spec.md`, section "Motion", row "A new screen opens". No picture: every page looks as it does today.

Decided here:

- **"Still the current page" decides, not "resumed".** A page may leave as long as its entry is the current one in the back
  stack. `dropUnlessResumed` would be shorter, but it also swallows an early tap that is meant, while the page still fades
  in. And it would drop `leave()` when the phone's screen turned off during the save: the editor would stay open with an
  alarm that is already stored, and the next Save would store it a second time.
- After a save that worked, Save stays dead until the page is gone. Only a failed save wakes it up again. The page takes
  taps for 0.2 s while it fades out, and a second Save then would store a second alarm.
- (seen) The message "This alarm no longer exists" is a short message of Android's own, as today's "Test alarm rings in
  10 seconds". T53 brings the app's own messages.
- (seen) Opening the app from the status bar, a notification, the tile or the widget while it is already open brings it
  back as it was left. Today it opens a second copy on top, and an alarm somebody was just editing seems lost. If the app
  isn't open, the list comes, as R-120 wants.
- (seen) On Android 14 and older the pages now reach behind the bars, as they already do from Android 15 on. So there is
  one layout to check and not two. The keyboard would then cover the lower fields of the editor, so `EditRoute` keeps clear
  of it with `Modifier.imePadding()`.
- (seen) The nap window stays open when the phone is turned. Today it closes.
- A request for the page "Permissions and battery" during the first setup is dropped, because the setup shows the same.
- A rotation in the few milliseconds of a save loses the answer: the alarm is stored and armed, but the editor opens afresh, as
  after every rotation today. T24 puts the running save into its view model; nothing is built for it here.
- The note that the setup was done stays where it is, `onboarded` in the preferences "app". T42 moves it.

Change:

1. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AppNav.kt`, package `com.ultimatealarm.app.ui.main`. It takes the
   NavHost out of `MainActivity.onCreate`. First move everything without changing what it does, then build the guards.
   - Signatures as under "Provides". `AppPages` has six parameters, each a composable with its real route as default:

     ```kotlin
     class AppPages(
         val list: @Composable (OpenPage, PageResult?, () -> Unit) -> Unit = { open, result, read -> ListRoute(open, result, read) },
         val edit: @Composable (Long, Leave) -> Unit = { id, leave -> EditRoute(id, leave) },
         val nap: @Composable (Leave) -> Unit = { NapRoute(it) },
         val permissions: @Composable (Boolean, Leave) -> Unit = { first, leave -> PermissionsRoute(first, leave) },
         val statistics: @Composable (Leave) -> Unit = { StatsRoute(it) },
         val settings: @Composable (Leave, () -> Unit) -> Unit = { leave, permissions -> SettingsRoute(leave, permissions) },
     )
     ```
     The unit tests have no Hilt, so they can't call `hiltViewModel()`; they pass pages of their own.
   - Destinations, as today: "onboarding", "permissions", "list", "edit/{id}", "stats", "settings". `0` as id means a new
     alarm; anything that isn't a number counts as 0.
   - **Leave.** AppNav builds one for each entry. `invoke(result)`: if `nav.currentBackStackEntry?.id != entry.id`, nothing.
     Otherwise it writes the result into `nav.previousBackStackEntry?.savedStateHandle` under the key `result` and calls
     `nav.popBackStack()`. The written form is text: `saved:12`, `deleted:12`, `gone`. It survives a killed process, and
     any other text counts as no result.
   - **The list** reads it with `entry.savedStateHandle.getStateFlow<String?>("result", null)`. `onResultRead` sets it back to
     null. Any other page never looks.
   - **OpenPage** has the same guard before each `nav.navigate(…)`. Turning to the page "permissions" from the settings has it
     too.
   - **First setup:** `PermissionsRoute(first = true, leave)`. This `leave` stores `onboarded = true` and goes to "list" with
     `popUpTo("onboarding") { inclusive = true }`, with the guard. AppNav is the only place that reads or writes `onboarded`.
   - **The nap** is today's window. Inside the destination "list": `var nap by rememberSaveable { mutableStateOf(false) }`, and
     while it is true `pages.nap(Leave { nap = false })` above the list. `OpenPage.nap` sets it.
   - **The ground and the fade:** `ChosenLookTheme { UltimateAlarmTheme { Box(fillMaxSize, background =
     MaterialTheme.colorScheme.background) { NavHost(…) } } }`. Read `LocalMotion.current` (T04) between the two themes. With
     motion all four transitions of the NavHost are `fadeIn(tween(200))` and `fadeOut(tween(200))`, without it
     `EnterTransition.None` and `ExitTransition.None`. Nobody but T04 reads the animation setting. The ground takes today's
     colour until T42 gives it the chosen set.
   - **asked:** a `LaunchedEffect(asked)` after the NavHost. If true: on "onboarding" nothing; if "permissions" is current
     already, nothing; otherwise `nav.navigate("permissions")`. Then `onAsked()` in every case.
   - `OpenApp` stands in the same file: `permissions(context)` is `Intent(context, MainActivity::class.java)` with the text
     extra `page` = `permissions` and `FLAG_ACTIVITY_NEW_TASK`. `internal fun wanted(intent: Intent?): Boolean` is true for
     exactly this value. `MainActivity` is exported, so any app can send it: it only opens this page and changes nothing.

2. New, same folder and package, one file each. Each takes its block out of `MainActivity` as T03 and T11 left it, asks for
   its own view model, and wraps its page in `UltimateAlarmTheme` itself.
   - `ListRoute.kt`: `AlarmListScreen` with the parameters of T11. `vm.checkHealth(Phone.of(context))` each time the page comes
     to the front (`LifecycleResumeEffect`). `onFix`: `problem.page` null → `open.permissions()`, else
     `SettingsPages.open(context, page)`. Skip, switch and delete keep T03's message for a failure. A `LaunchedEffect(result)`:
     for `Gone` a Toast with `R.string.nav_alarm_gone`; `Saved` and `Deleted` are dropped until T53; then `onResultRead()`.
   - `EditRoute.kt`: loads once. `id != 0` and nothing stored → `leave(PageResult.Gone)` and nothing is drawn; null means "new
     alarm" only for id 0. `busy` is set by Save and by Back, and reset only when a save failed. Save: nothing while `busy`;
     otherwise `vm.save(alarm)` in the tap itself, then wait, then `leave(PageResult.Saved(id))`, or on a failure T03's Toast
     and the page stays. Around the page `Box(Modifier.imePadding())`; T41 removes it with the old editor.
   - `NapRoute.kt`: `NapDialog`; starting a nap starts it and leaves.
   - `PermissionsRoute.kt`: `PermissionsScreen`, `onBack` null when `first`, `onDone` is `leave`.
   - `StatsRoute.kt`, `SettingsRoute.kt`: today's screens with the route's view model passed on.
   - The test alarm from the list and from the setup is one function, `internal fun startTest(context: Context, vm:
     MainViewModel)` in `ListRoute.kt`: `vm.testAlarm()` and today's Toast `test_alarm_scheduled`.
   - Every route has a `MainViewModel` of its own. List and editor no longer share one; they meet only in the database.

3. `app/src/main/kotlin/com/ultimatealarm/app/MainActivity.kt`: keeps the block that goes to a ringing alarm, unchanged. Before
   `super.onCreate` comes `enableEdgeToEdge()`; it also gives the bars dark icons in light mode and light ones in dark mode.
   `private var asked by mutableStateOf(false)`, set from `OpenApp.wanted(intent)` in `onCreate` only when
   `savedInstanceState == null`, and in `onNewIntent`. Content: `AppNav(asked = asked, onAsked = { asked = false })`. Nothing
   else. No later task touches this file.

4. `app/src/main/AndroidManifest.xml`: `android:supportsRtl="false"`, with a comment that the first right-to-left translation
   switches it on again. `MainActivity` gets `android:launchMode="singleTop"` and `android:theme="@style/Theme.UltimateAlarm.Pages"`
   (T14). Without `singleTop` Android puts a second `MainActivity` on top, and `onNewIntent` never comes. It also gets
   `android:windowSoftInputMode="adjustResize"`: without it Android 10 and older don't tell the page how high the keyboard is.

5. New: `app/src/main/res/values/strings_nav.xml`: `nav_alarm_gone` "This alarm no longer exists".

6. `app/src/main/kotlin/com/ultimatealarm/app/data/SettingsStore.kt`:
   - `fun phonePrefs(context: Context): SharedPreferences`, at the top of the file: the preferences "phone" of
     `context.createDeviceProtectedStorageContext()`. They hold what belongs to this phone alone, can be read before the first
     unlock, and are in no backup: the two files in `app/src/main/res/xml/` name only what is included. Leave them as they are.
   - `val lookSet: StateFlow<LookSet>`, created lazily like `prefs`. The coordinator builds this store before the first
     unlock, and touching "settings" then throws.
   - `fun chooseLook(set: LookSet)`: writes `look_set` = `set.name` into "settings", sets the flow, then calls
     `ChosenLook.current(context)`, which renews the copy. In this order, because a copy that is behind is repaired by the next
     read, and a choice that is missing isn't.
   - `export()` also holds `look_set`. `import()` takes it only if a set has this name; anything else, or nothing, leaves the
     set as it is.

7. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/look/ChosenLook.kt`, package `com.ultimatealarm.app.ui.look`:
   - `ChosenLook.current(context)`: if `UserManager.isUserUnlocked`, read `look_set` from "settings". If that differs from the
     copy in `phonePrefs(context)`, write the copy; a missing value removes it. That is how a set that came with a restored
     backup counts at once. Locked, or reading "settings" failed: take the copy. Everything stands in `runCatching`: unknown,
     missing and unreadable are `LookSet.DAYBREAK`. It never throws, because from T25 on the ringing screen calls it.
   - `rememberChosenLook()`: starts with `current(context)` and listens to the preferences "settings" in a `DisposableEffect`
     (`registerOnSharedPreferenceChangeListener`), reads once more right after registering, and again on `look_set`. Before the
     first unlock there is nothing to listen to. No Hilt, so it works on the ringing screen and in a test with a plain
     `Application`. Android keeps such a listener only weakly: hold it in the effect.
   - `ChosenLookTheme { }` is `LookTheme(rememberChosenLook(), pageGround(), content = content)`.

Provides:

- From `AppNav.kt`, for T23, T24, T28, T33, T34, T41, T42, T52, T53:

  ```kotlin
  @Composable fun AppNav(nav: NavHostController = rememberNavController(), pages: AppPages = AppPages(), asked: Boolean = false, onAsked: () -> Unit = {})
  class AppPages(val list, val edit, val nap, val permissions, val statistics, val settings)     // types and defaults above
  class Leave(private val go: (PageResult?) -> Unit) { operator fun invoke(result: PageResult? = null) }
  sealed interface PageResult { data class Saved(val alarmId: Long); data class Deleted(val alarmId: Long); data object Gone }   // all three : PageResult
  class OpenPage(val newAlarm: () -> Unit, val alarm: (Long) -> Unit, val nap: () -> Unit,
                 val permissions: () -> Unit, val statistics: () -> Unit, val settings: () -> Unit)
  object OpenApp { fun permissions(context: Context): Intent }     // starts the app on that page; Back leads to the page below
  ```
  - `leave()` is the only way out of a page: back arrow, Save, Delete, Done. The phone's own Back needs nothing. A page that has to
    ask first uses `BackHandler`.
  - A page hands over `Saved` or `Deleted` only after the work is stored, with the id from T03's `Result`. The list gets it once.
- The routes, for the task that gives a page its new look. It replaces `UltimateAlarmTheme` by `ChosenLookTheme`; the type of
  `vm` may change, the rest stays. Only T23 changes more: the nap becomes a destination, and its route gets a way to the page
  "permissions", like the settings:

  ```kotlin
  @Composable fun ListRoute(open: OpenPage, result: PageResult?, onResultRead: () -> Unit, vm: MainViewModel = hiltViewModel())
  @Composable fun EditRoute(id: Long, leave: Leave, vm: MainViewModel = hiltViewModel())
  @Composable fun NapRoute(leave: Leave, vm: ExtrasViewModel = hiltViewModel())
  @Composable fun PermissionsRoute(first: Boolean, leave: Leave, vm: MainViewModel = hiltViewModel())
  @Composable fun StatsRoute(leave: Leave, vm: ExtrasViewModel = hiltViewModel())
  @Composable fun SettingsRoute(leave: Leave, onPermissions: () -> Unit, vm: ExtrasViewModel = hiltViewModel())
  ```
- From `ChosenLook.kt`, for the ringing screen (T25), T34, T37, T50, T52, T55 and every page:
  `object ChosenLook { fun current(context: Context): LookSet }`, `@Composable fun rememberChosenLook(): LookSet`,
  `@Composable fun ChosenLookTheme(content: @Composable () -> Unit)`. This is the only way to ask for the set outside the
  settings page. The ringing screen takes `LookTheme(rememberChosenLook(), LookGround.RINGING)`.
- From `SettingsStore.kt`, for T33 (`test_passed`), T34, T42 (`setup_done`): `phonePrefs(context)`, `lookSet`, `chooseLook(set)`.
- Stored: key `look_set`, value `DAYBREAK`, `COBALT` or `GRAPHITE` (the names in the enum, so they must never be renamed), in the
  preferences "settings", in the file under the same key, and as a copy in "phone".

Leave alone:

- How pages look, their texts and their order. The list is T33's, settings T34's, statistics T35's, the nap page T23's, the
  editor T24's and T41's, setup T42's.
- Choosing a set, and telling the widget about it: T34 and T50. The ringing screen in the chosen set: T25.
- `RingRoute.kt`, `RingingActivity`, `RingingService`. An open app still has to jump to an alarm that rings (R-140, R-206).
- `docs/STRINGS.md` says that right-to-left is prepared. T58 corrects it.

Tests first:

Two steps make the tests compile: move the pages into AppNav with today's bare `popBackStack()`, and add the new names without
what they do (`current` returns Daybreak, `chooseLook` does nothing). Then see them fail.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/AppNavTest.kt`, with `ScreenRig` (T07), a plain `Application`, `onboarded` set to
true, and pages that show only a word ("LIST", "EDIT", …) and buttons that call what they were given. "By hand" means
`compose.mainClock.autoAdvance = false`.

- `backTappedTwiceLeavesOnePage`, for editor, permissions, statistics and settings: open it, clock by hand, tap Back, 100 ms,
  tap Back again, 1 s. "LIST" is there and `nav.currentDestination?.route` is "list". Before: the back stack is empty.
  (R-174)
- `twoTapsOpenOneEditor`: a button calls `open.newAlarm()` twice. One Back leads to "LIST". Before: to a second editor.
- `setupEndsOnce`: `onboarded` missing, a button calls `leave()` twice. "LIST" is there, `nav.previousBackStackEntry` is null,
  `onboarded` is true. Before: two lists lie on top of each other.
- `theListSaysThatTheAlarmIsGone`: the real `ListRoute` with `PageResult.Gone`. `ShadowToast.getTextOfLatestToast()` is "This
  alarm no longer exists", `onResultRead` was called once. (R-175)
- `aResultReachesTheListOnce`: the editor leaves with `Saved(12)`, `Deleted(12)`, `Gone`, one after the other. The list notes
  exactly these three, and after `rig.recreate()` still three.
- `pagesFadeForAFifthOfASecond`, clock by hand: open statistics. After 100 ms "LIST" and "STATISTICS" are both there, after
  400 ms only "STATISTICS". Before: both, because the library fades for 0.7 s. The same with `Phone(noAnimations = true)`: after
  three frames only "STATISTICS".
- `theGroundStaysInBetween`: after 100 ms of the fade the pixel at 2, 2 of `captureToImage()` is `#FFFBF7`, today's light
  background. Before: the colour of the test window.
- `askedOpensThePermissionsOnTop`: `asked = true` shows that page with `first = false`, Back leads to "LIST", `onAsked` came once.
  During the setup the page stays at `first = true`, and `onAsked` comes too. `OpenApp.wanted` is true for
  `OpenApp.permissions(context)`, false for an empty intent and for `page` = "list".
- In the same file a second class `LeftToRightTest`, with `createComposeRule()` and
  `@Config(sdk = [35], application = Application::class, qualifiers = "ar-ldrtl")`: `LocalLayoutDirection.current` is `Ltr`.
  Before: `Rtl`. The test reads the app's own manifest. (R-176)

New: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/EditRouteTest.kt`, set up in the same way, but with the real `EditRoute` in place of
the word "EDIT" and a `MainViewModel` on T03's `SchedulingRig`. A file of its own, because T24 gives the editor another view model and changes
these three, while T23 changes `AppNavTest.kt` in the same wave.

- `backAfterSaveLeavesOnePage` and `saveTappedTwiceStoresOneAlarm`, id 0: tap Save, 100 ms, tap Back or Save, 1 s. One alarm in
  `rig.dao`, "LIST" is there. The first fails before with an empty back stack. The second passes since T03 and guards that the
  move keeps it. (R-174)
- `aMissingAlarmClosesTheEditor`, id 7, empty rig. The list gets `Gone`, and no text "New alarm" was ever there. Before: "New
  alarm" with 07:00. (R-175)

`app/src/test/kotlin/com/ultimatealarm/app/data/ColourSetTest.kt`, plain `Application`. "Locked" means
`shadowOf(userManager).setUserUnlocked(false)` and a `ContextWrapper` whose `getSharedPreferences` throws, as in
`SettingsStoreDirectBootTest`. All for R-508:

- `aChosenSetIsReadBeforeTheFirstUnlock`: `chooseLook(COBALT)`; locked: `current` is COBALT. Before: DAYBREAK.
- `aRestoredSetCountsAtOnce`: "settings" holds GRAPHITE, the copy COBALT. `current` is GRAPHITE, and locked afterwards too.
- `whatCannotBeReadIsDaybreak`: `PINK` in both places, nothing at all, locked without a copy, and a context on which everything
  throws. A guard once the names are there: it holds "never throws".
- `theFileCarriesTheSet`: after `chooseLook(GRAPHITE)` `export()["look_set"]` is "GRAPHITE". `import` of "COBALT" changes it and
  `lookSet.value`; "PINK", and a map without the key, leave it at COBALT.
- `pagesChangeAtOnce`: `Text(rememberChosenLook().name)` shows "DAYBREAK", after `chooseLook(COBALT)` "COBALT", after an import
  "GRAPHITE", without a new page.
- `onlyTheSettingsAreInAndroidsBackup`, a guard: `backup_rules.xml` and `data_extraction_rules.xml` name `settings.xml`, and
  nowhere `phone.xml`.

`domain/src/test/kotlin/com/ultimatealarm/domain/backup/BackupCodecTest.kt`, `theColourSetSurvivesTheFile`: `look_set` = COBALT
through `encode` and `decode`; and T06's file `/backup/backup-1.0.0.json` has no such key and is still read. A guard: the form of
the file doesn't change.

On a device:

- `app/src/androidTest/kotlin/com/ultimatealarm/app/SettingsStoreDirectBootTest.kt`, `theColourSetIsReadFromItsCopyWhileLocked`:
  `chooseLook(COBALT)` with the real context, then `ChosenLook.current(locked)` is COBALT; put DAYBREAK back at the end. Before:
  DAYBREAK. `constructingWhileLockedDoesNotThrow` stays as it is and guards that `lookSet` is lazy.
- `app/src/androidTest/kotlin/com/ultimatealarm/app/MainActivityRingRouteTest.kt`: today's test stays word for word. New:
  - `openingTheAppAgainKeepsOnePage`: with `MainActivity` open, `startActivity(OpenApp.permissions(context))`. For 3 s there is
    never more than one `MainActivity` in the stages from CREATED to STOPPED. Before: two.
  - `theBarsCanBeReadOnEveryGround`: `WindowCompat.getInsetsController(window, decorView).isAppearanceLightStatusBars` is the
    opposite of the phone's night mode, and the theme's `android.R.attr.windowBackground` resolves to `R.color.start_ground`.
    Before: false in light mode, and `R.color.background`.

Check by hand:

With `PKG=com.ultimatealarm.app.debug`.

- Double taps, in light and in dark. New alarm, then Save twice:
  `adb shell "input tap X Y; input tap X Y"`. The list shows one new alarm. The same on the back arrow of the editor,
  statistics, settings and permissions: the list is there each time. Today the app is empty
  (`docs/review/pictures/editor-save-tapped-twice.png`).
- Open the editor of an alarm, press Home, send the debug command `clear`, then `adb shell am kill $PKG`, and open the app from
  the recent apps. The list comes, with "This alarm no longer exists". Today: "New alarm".
- Light mode: time, signal and battery can be read on list, editor, settings, statistics and setup. Measure the time in the
  capture: at least 4.5:1. Compare with `docs/review/pictures/list-light.png`, where that strip is empty.
- `adb shell screenrecord` of a cold start in light mode, then list → editor → Back. Look at single frames: none is darker than
  `#e3e8e9`, apart from the start icon and the page's own content. Compare with `docs/review/pictures/motion-cold-start-light.png`
  and `motion-list-to-editor-and-delete.png`. Once in dark mode, and once with the three animation scales at 0: the page changes at once.
- On Android 8 and on Android 14: every page keeps clear of the status bar and the gesture bar, and the field "Label" in the
  editor stays above the keyboard.
- `adb shell cmd locale set-app-locales $PKG --locales ar`, then list, editor and a ringing alarm: arrows, sums, Snooze and the
  emergency stop stand as in English. Afterwards `--locales ""`.
- Open the app, go into the editor, and let an alarm from the debug commands ring: the ringing screen comes to the front. After
  solving it, the editor is there again.
- Save the alarms to a file. It has `"look_set": "DAYBREAK"`. Change that to `COBALT`, load it, save again: now it says `COBALT`,
  and every page looks as before.
- With a PIN set, restart the phone and don't unlock it. An alarm that is due rings.

Documents: this brief. For T58 to collect: the ADRs ADR-052 and
ADR-053 are written; `docs/STRINGS.md` needs the correction about right-to-left.

Done when:

- All tests above are green, and each one that isn't called a guard was seen to fail first for the reason given.
- `MainActivity.kt` holds the jump to a ringing alarm, the two lines for `asked`, `enableEdgeToEdge()` and the call of `AppNav`, and
  `popBackStack` stands nowhere in `app/src/main` but in `AppNav.kt`.
- No reference picture changed.
- Every check by hand was done, and the pull request has the captures in light mode and the frames of both recordings.

Found on the way:
