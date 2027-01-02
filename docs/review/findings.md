# Review of Ultimate Alarm before the redesign

31 December 2026. First of five sessions that lead to the redesigned 1.0; the plan (session 3) builds on the decisions in
this file, and the second review (session 5) checks against it.

**What was reviewed:** `main` at 375c5aa with pull requests 50 (text colour while ringing) and 60 (camera picture inside its
box) merged into a throwaway copy, because both were still open at the start. Both have been merged since, and `main` at
1570b8b holds the same app code. Two known points are therefore fixed and not listed: the black sum on the near-black ringing
screen (now 16.7 to 1) and the camera picture drawn over the text around it. Pull request 63 was
merged on the same day, after the review. It fixes E-02 and E-08, which are marked as done. It was read for this review, not
run, and it moved some lines in `ring/RingingService.kt` and `ui/ringing/RingingScreen.kt`.

**How:** thirteen topics and four gaps were each reviewed on their own. Every finding of the thirteen topics was checked by a
second reader, who tried to refute it; the findings about app lifetime, situations around a ring, older Android versions and
screen shapes were checked against the code afterwards. What only a running phone could settle was tried on an emulator with
Android 17 (API 37). For about 50 minutes one of the two emulators ran `main` at
375c5aa without the two pull requests, by mistake. The two builds differ only in the text colour while ringing and in the edges
of the camera picture; the seven pictures this could have changed were taken again with the right build. There was no real
phone. A point that says *unverified* still needs one, or another Android version.

**Reading the entries:** paths such as `ring/RingingService.kt` are below `app/src/main/kotlin/com/ultimatealarm/app/`, those
that start with `domain/` below `domain/src/main/kotlin/com/ultimatealarm/domain/`. Line numbers belong to the code named
above. "From memory" marks what is known about Android but was not looked up or tried. The decisions are
final: all of them were confirmed as suggested on 31 December 2026.

## 1. Where the app stands

Ultimate Alarm does its core job on a normal morning: it rings on time, starts the sound before anything else can go wrong,
comes back after a crash or a kill, and lets every challenge stop it in the way it promises. The rules behind it are cleanly
separated and well tested, and nothing leaves the phone. The weak points lie at the edges. 15 findings are critical:
the alarm can stay silent after a restart, during a pause of the app such as Focus mode, or with a Do Not Disturb mode that
blocks alarms, and nothing warns; and it can be ended without a challenge, by switching it off during a snooze, by a camera
that happens to see the right colour or word, or by walking instead of squatting. For someone new to the app the bigger
trouble is the setting up: the editor loses its content when the phone turns, one tap deletes an alarm, and nothing says when
the next alarm rings or that a challenge was passed. The look is held together by the library's defaults, not by a theme of
its own, so the redesign meets little resistance; but the ringing screen has almost no spare height, and hardly any test
looks at a real screen. Both need work before the new digits go in.

There are 395 findings: 15 critical, 34 high, 167 medium, 179 low. Decided: 312 do, 81 later, 2 no. When the
work was planned on 1 January 2027, Q-22 moved from do to later and E-15 from later to do. `docs/plan/plan.md` says which task answers each `do`.

## 2. Findings

By area, worst first. Severity: *critical*, an alarm might be silent or stop without its challenge, or data is lost; *high*,
someone can't do what they came for, or loses work; *medium*, slow, confusing or inconsistent; *low*, polish. Size: *small*,
one or two files; *medium*, one screen or package; *large*, several pull requests.

## 2a. Engine: when the alarm rings, how, and what stops it

96 findings.

### E-01 Snooze, then switch the alarm off, edit or delete it: out without the challenge
Severity: critical · Size: small · Checked: seen on Android 17 · Decision: do

One tap on "Snooze" and one on the switch in the list end the alarm for good, with no challenge. Saving the alarm in the editor or deleting it does the same. The statistics don't record it as an escape, and the list doesn't even say that the alarm is snoozed.

Evidence: ui/main/MainViewModel.kt:39-46 saves snoozedUntil = null and snoozeCount = 0; ui/main/AlarmEditScreen.kt:115-123 does the same on save; scheduling/AlarmCoordinator.kt:39-50 cancels everything on delete. The following rescheduleAll finds no snooze (domain/schedule/NextFireCalculator.kt, nextFire). ui/main/AlarmListScreen.kt:126-142 shows a snooze only as "in 9 min". ADR-029 states that switching off clears the snooze, but does not weigh this way out. The specification opens with "can only be dismissed by completing real-world challenges". On the emulator: Snooze, then the switch in the list. The alarm was off, nothing was set at Android any more, and no challenge was asked for ([list-snoozed-light](pictures/list-snoozed-light.png)). See also AlarmEditScreen.kt:122, MainViewModel.kt:37, docs/DECISIONS.md:506.

Suggestion: Show "Snoozed until 7:10" in the list. While an alarm is snoozed, let switching off, editing and deleting ask for its challenge or the emergency stop first, and record the latter as an escape. Touches R-104, R-206 and ADR-029.

### E-02 A ring that Android stops stays silent, and later alarms wait behind it
Severity: critical · Size: small · Checked: seen and measured on an Android 17 emulator; cause confirmed in the code · Decision: do (done)

If Android stops the ringing service but keeps the app alive, the app still believes that the alarm is ringing. The rescue alarm then joins this dead ring and every later alarm waits behind it, all without a sound. It was seen after a restart in the middle of a ring, when nobody opened the ringing screen.

Evidence: ring/RingingService.kt:388-394: onDestroy stops the player and only logs; it never calls RingingSession.end(). The next start therefore returns early at RingingService.kt:97 and only logs RING_MERGED or RING_QUEUED (172-185). Measured after a restart on Android 17: muted after 27 s with the app's tile in use and 47 s with its widget, stopped after 81 s and 99 s, silent from then on. Why Android stops it: the service asks only for the mediaPlayback type (RingingService.kt:84), which Android 15+ refuses for a while after BOOT_COMPLETED. Pull request 63 was read for this review, not run. See also scheduling/AlarmCoordinator.kt:148-149, ring/RingingService.kt:82-90.

Suggestion: Done: on `main` since 31 December 2026 (pull request 63, ADR-036). The ring now ends in onDestroy, a rescue follows five seconds later, and the service also asks for the systemExempted type when mediaPlayback is refused. After such a rescue the challenges start over. Nothing of this finding is left to build. Still to try: a real phone, and Android 15 and 16. Touches R-130, R-144 and ADR-004.

### E-03 An alarm that comes due while Android backs the app up is dropped for good
Severity: critical · Size: small · Checked: seen on Android 17 with the backup held open for ten seconds; the rest read in Android 15's code · Decision: do

About once a day, while the phone charges unused (so mostly at night), Android backs the app's data up. During those seconds Android throws away every wake-up call for the app. An alarm due in that moment does not ring. Because the next ring is only set when an alarm fires, that alarm also stays silent on later days, until another alarm rings, the phone restarts or the app is opened. It is rare, but nothing would show why.

Evidence: app/src/main/AndroidManifest.xml has allowBackup and fullBackupOnly set to true. Android 15 bytecode: ActivityManagerService.bindBackupAgent calls ProcessRecord.setInFullBackup(true) for full backups. BroadcastQueueModernImpl.shouldSkipReceiver returns "isInFullBackup" for such a process, so the receiver is skipped, not delayed. FullBackupJob runs every 24 h (BackupManagerConstants: 86400000 ms), requires charging and device idle. On the app side only one event per alarm is armed (scheduling/AlarmCoordinator.kt:66-70), and the rescue is armed only once RingingService runs (ring/RingingService.kt:117, 365-373), so nothing follows a dropped call. On the emulator the 07:00 alarm did not fire, Android noted "reason: isInFullBackup", and no later ring was set. Left alone, a backup of this app took 0.1 to 0.4 seconds, so meeting it is very unlikely on any one night.

Suggestion: Arm a second alarm clock (the existing RESCUE event) 90 s after every MAIN and SNOOZE event at the time these are scheduled, and let a normal ring take it over. It also covers a process that dies before the service runs. Touches ADR-020, R-120 and R-144.

### E-04 Leaving at the wrong moment stores an alarm that never rings
Severity: critical · Size: small · Checked: unit test for save and delete; import, bedtime and export read in the code · Decision: do

Storing an alarm and setting it at Android are two steps, and both are cancelled when the screen goes away. Close the app right after "Save", or leave the settings right after an import, and the alarm is in the list, switched on, but not set. Deleting has the reverse gap: the alarm is unset first and can then stay in the list.

Evidence: ui/main/MainViewModel.kt:63-65 and ui/extras/ExtrasViewModel.kt:160-162 launch in viewModelScope. scheduling/AlarmCoordinator.kt:31-37 stores, then reschedules; :39-50 cancels all events, then deletes. Tests: cancelled right after the insert: stored=[true], armed={}. Cancelled during delete: stored=[true], armed={}. The import saves alarm by alarm and reschedules last (ExtrasViewModel.kt:125-128); its view model ends with the settings screen. The export writes in the screen's own scope after truncating the file (ui/extras/SettingsScreen.kt:71-77), so leaving can also leave a cut-off backup. The next process start repairs the alarms (UltimateAlarmApp.kt:31-40), not an app that stays alive.

Suggestion: Run save, delete, import and export in a scope that lives as long as the app, inside AlarmCoordinator, so no caller can cancel between storing and arming. Add the cancelled-save test as a regression test. Touches R-120 and R-503.

### E-05 Do Not Disturb that blocks alarms silences the app without a warning
Severity: critical · Size: small · Checked: seen on Android 17; code read again · Decision: do

If Do Not Disturb is set to block alarms, or to total silence, the alarm makes no sound and the screen usually stays dark. The app believes it is ringing. Neither the setup page nor the alarm list mentions it, while the specification and the draft store text promise ringing through Do Not Disturb.

Evidence: No code reads the Do Not Disturb state; core/Permissions.kt:14-24 lists what the setup page checks. ring/AlarmPlayer.kt plays every stage on the alarm stream, which Android mutes in this mode, so the fallbacks are muted as well. setBypassDnd in ring/Notifications.kt:53 and 72 needs an access the app does not ask for and does not cover the player. Seen: alarms allowed: audible, screen on. Alarms blocked: volume -inf, screen off. Promised in docs/SPEC.md:85 (R-141) and docs/STORE.md:45 and 75.

Suggestion: Read NotificationManager.currentInterruptionFilter (and the policy's alarm category from Android 9) and show "Do Not Disturb is blocking alarms" in the list, on the setup page and after saving, with a button to the setting. Correct R-141 and STORE.md.

### E-06 Battery use "Restricted" on Android 9 to 13 can silence the alarm
Severity: critical · Size: small · Checked: read in the code only, unverified: no Android 9 to 13 at hand. Android 14 and newer let alarm clocks through (seen on 17) · Decision: do

If the app's battery use is set to "Restricted", Android 12 and 13 probably play the alarm for about 70 seconds without a ringing screen and then stop it. On Android 9 to 11 it probably never starts. The app asks to be freed from battery optimisation but never says that this setting is dangerous.

Evidence: ring/RingingService.kt:82-90 reacts only to an exception, but Android ignores startForeground from a restricted app without one. ring/RingingService.kt:413-425 and scheduling/AlarmReceiver.kt:52-61 do not check whether the service really started. core/Permissions.kt:43-44 checks only the battery optimisation exemption, and BATTERY is missing from the critical list (:82). ActivityManager.isBackgroundRestricted is used nowhere. The Android 9 to 13 behaviour is from general knowledge.

Suggestion: Check ActivityManager.isBackgroundRestricted() (API 28+), treat it as critical in Permissions, and in the receiver handle a null result of startForegroundService like a failed start. Touches R-132 and ADR-024.

### E-07 Walking counts as squats or jumping jacks on phones with a step sensor
Severity: critical · Size: small · Checked: read in the code, and a small unit test in a throwaway copy · Decision: do

If you choose squats or jumping jacks, every step you walk is counted too, so 15 ordinary steps end the alarm without one squat. A step also replaces the number of squats counted so far, so the count can jump backwards.

Evidence: ui/challenge/MotionChallenges.kt:100-101 creates a StepChallenge in every mode; :156 always passes the step source to sensors.start; :143-154 onStepDetected/onStepCounter call afterStep, which publishes s.steps (:127) against the rep target (:109-117). In rep mode steps never gets accelerometer samples (:131-140), so its shaking veto has no data either. sensors/MotionSensors.kt:41-48, 74-78 picks TYPE_STEP_DETECTOR whenever the phone has it and the permission is granted. Test: ActivityUi with activityMode = SQUATS and then JUMPING_JACKS, Difficulty.NORMAL, Robolectric step detector plus accelerometer, permission granted, step events 600 ms apart: no success after 14, onSuccess called once after 15, in both modes. Contradicts R-342, R-343 and ADR-026 (docs/DECISIONS.md:343-344, "Walking in a pocket no longer earns squats"). TraceTest cannot see it because it tests RepCounter alone. How it was checked: run twice independently: with the challenge set to squats or to jumping jacks and a step sensor present, 15 step events and no other movement finished the 15-repetition challenge.

Suggestion: Create StepChallenge and pass a step source only when the mode is STEPS, and keep the test above as the regression test (R-342, R-343).

### E-08 One challenge can count twice, so the next one in a chain is skipped
Severity: critical · Size: small · Checked: read in the code; two fingers lifted together on Memory's last tile were shown to do it in an earlier unit test, not rerun here · Decision: do (done)

In a chain, a finished challenge can report success twice, for example when two fingers leave Memory's last tile together or Submit is tapped twice very quickly. The second report is counted for the next challenge, so that one is skipped, or the alarm stops without it.

Evidence: ui/ringing/RingingScreen.kt:125-131 calls chain.advance() on every success, without checking which step reported. domain/challenge/MemoryChallenge.kt:44 returns the finished state again when a tile is tapped after the end, and ui/challenge/ClassicChallenges.kt:137-144 then calls onSuccess again. The same pattern is in ClassicChallenges.kt:78-86 (phrase) and MathChallengeUi.kt:104-114 (math), because PhraseChallenge.submit and MathChallenge.submit also return the finished state again. Pull request 63 was read for this review, not run.

Suggestion: Done: on `main` since 31 December 2026 (pull request 63, ADR-036). Each success report now carries its step number, and only a report for the current step moves the chain on. This covers every challenge and comes with a device test. Nothing of this finding is left to build. Still to try: a real phone. Touches R-201.

### E-09 Color Hunt can be passed with nobody touching the phone
Severity: critical · Size: small · Checked: seen on Android 17 with a still camera picture, and in a unit test · Decision: do

On Easy and Normal, Color Hunt accepts any picture that stays still for 1.5 seconds. If the phone stands in a dock facing a pale wall and the colour of the day is light grey, the alarm can stop by itself while the person sleeps on.

Evidence: domain/color/ColorHuntEngine.kt (onFrame) locks in by itself after a steady hold, and ui/challenge/ColorHuntUi.kt:176 accepts it with no earlier touch or movement. The scene-change check is on only for Hard (DifficultyPresets.kt:77-82). In a test, a still picture of #C8C4BC passed 'Snow white' and 'Light grey' on Easy (2 of 14 colours) and 'Light grey' on Normal (1 of 23); #5A4030 passed 'Chocolate brown' on Easy; #8A5A35 passed 'Wood brown' on Normal. No tested picture passed on Hard. A phone lying flat on its back sees black and does not pass. On the emulator: a plain #C8C4BC wall in front of the camera, target "Light grey", Easy. The alarm stopped by itself 4 seconds after it began, with nobody touching anything.

Suggestion: Start automatic lock-in only after the person has touched the screen or picked the phone up since the alarm began; the Lock in button can stay as it is (R-305).

### E-10 Word hunt can also pass by itself if print is in view
Severity: critical · Size: small · Checked: seen on Android 17 with a still camera picture · Decision: do

Word hunt needs only three camera pictures with a fitting word and no touch at all. A phone in a dock that faces a bookshelf, a poster or a calendar can end its own alarm within seconds.

Evidence: ui/challenge/ScanChallenges.kt:170-193 reports success as soon as the same word is seen in 3 pictures in a row, with no condition on touch or movement. Easy rules are broad: a word starting with a common letter, a word with at least 5 letters, or a number containing a given digit (domain/ocr/WordHunt.kt, rule()). On the emulator a still picture with the words MILK, COFFEE and BREAD stood in front of the camera, Easy, nobody touching anything. Asked for "a word starting with C", the alarm stopped by itself 2.8 seconds after it began, and the log says "challenge". In four further tries the word asked for was not in view, and it went on ringing. Picture: [ringing-word-hunt-by-itself](pictures/ringing-word-hunt-by-itself.png).

Suggestion: Use the same rule as for Color Hunt: count matches only after the phone was touched or picked up since the alarm began (R-321, R-323).

### E-11 If the alarms can't be read right after a ring, the next days stay silent
Severity: critical · Size: small · Checked: unit test with a database that fails to read on one morning, and read in the code · Decision: do

The app sets tomorrow's ring when today's alarm starts and once more when it is solved. If reading the database fails both times, for example on a full or failing storage, a daily alarm is no longer set at all. It stays silent until the app is opened or the phone restarts, and the log says nothing. This is unlikely, but nobody would notice before oversleeping.

Evidence: ring/RingingService.kt:131 and :306 call rescheduleAll inside runCatching and ignore the result, without a log line; the snooze at :278 does log it. rescheduleAll stops at the first failed read (scheduling/AlarmCoordinator.kt:59). Test: daily alarm at 7:00, reading failed at ring start and after solving. Afterwards nothing was set at Android, and the mirror held only the ring that was already past.

Suggestion: Log both failures. If the reschedule after solving fails, compute the next ring from the alarm that is already loaded for this ring, set it directly, and try the full reschedule again a minute later. Touches R-144, R-120 and ADR-024.

### E-12 Focus mode and other ways to pause apps silence the alarm, and nothing warns
Severity: critical · Size: small · Checked: seen on Android 17 with the app paused by command · Decision: do

Some phones can pause apps, for example in Focus mode, with an app timer or in Extreme Battery Saver. If this app is among them, the alarm comes due without sound, vibration or a screen, while the app believes it is ringing. The setup page says that alarms ring on time "even in battery saver" and never mentions this.

Evidence: Android 15, AppOpsService: OPS_RESTRICTED_ON_SUSPEND holds 28, 27, 26 and 3 (play audio, record audio, camera, vibrate), and checkOperationUnchecked refuses these for a suspended package. ActivityStartInterceptor stops its screens and NotificationManagerService hides its notifications. AlarmManagerService has no such check, so the alarm still fires and the app believes that it rings. In the app, core/Permissions.kt:19 promises "even in battery saver", core/Capabilities.kt:30-53 does not look at suspension, and AndroidManifest.xml:95-100 does not listen for it. A search for 'suspended' in app/src finds nothing. Normal battery saver is not affected: alarm vibration (usage 17) is on Android's list of exceptions. On the emulator, paused with "cmd package suspend": the ring started, Android muted its player ("opPlayAudio"), nothing vibrated and no screen opened. When the pause ended the sound came back, the vibration did not. How it was checked: that Focus mode, app timers and Extreme Battery Saver pause apps in this way is from memory.

Suggestion: Say on the setup page that the app must be an essential app in Extreme Battery Saver and must not be chosen in Focus mode. Check PackageManager.isPackageSuspended() and listen for MY_PACKAGE_SUSPENDED and MY_PACKAGE_UNSUSPENDED, so that the app can say afterwards why it was silent. Touches R-132 and R-141.

### E-13 A phone that restarts and is not unlocked rings each alarm once, then never again
Severity: critical · Size: medium · Checked: seen on Android 17, and in a unit test · Decision: do

After a restart, a phone with a PIN can only see a small copy of the schedule, and that copy holds just the next ring of each alarm. If you solve the alarm on the lock screen without unlocking, nothing is set for the next morning, so a daily alarm stays silent from the second day on. This hits a phone that is only used as a bedside clock. A time-zone change before the first unlock is not followed either.

Evidence: In app/src/main/kotlin/com/ultimatealarm/app: scheduling/AlarmCoordinator.kt:66-74 mirrors one MAIN event per alarm. ring/RingingService.kt:131 skips the reschedule when locked, and :302-304 only calls consumeFired. scheduling/AlarmCoordinator.kt:106-117 can only re-arm what is still in the mirror. Test: daily 07:00 alarm, locked restart at 03:00 (armed for 07:00), dismissal while locked at 07:05: scheduler empty, mirror empty, and a later clock-change reschedule arms nothing. The mirror stores fixed instants (scheduling/DirectBootStore.kt:12-18), so rescheduleFromMirror after TIMEZONE_CHANGED keeps the old zone's time. On the emulator: daily alarm, PIN, restart, phone left locked. It rang on time; after the third right answer Android's alarm list held nothing from this app. The next ring was set only after unlocking.

Suggestion: Mirror each alarm's time, weekdays, on/off state and skip instead of one instant, and compute the next ring with NextFireCalculator also while locked, at ring start and after a locked dismissal. Touches R-122, R-102, R-107 and ADR-023.

### E-14 After two crashes in a row, "Close app" silences the alarm for good
Severity: critical · Size: medium · Checked: seen on Android 17 (app code and graphics driver); on Android 8.0 the message comes at the first crash · Decision: do

After a first crash while ringing, the alarm sounds again within seconds. After a second one in the app's own code Android shows "Ultimate Alarm keeps stopping" while the alarm plays on. If that message is still open when the rescue alarm comes, the rescue is lost, and "Close app" then ends the sound for good. No crash is known today, but a redesign is where one could come from. A crash before the ringing service runs leaves no rescue at all.

Evidence: ring/RingingService.kt:117 and 365-373: the rescue is armed only inside the running service, after the player has started. domain/model/RingWatchdog.kt: 90 s delay, 60 s heartbeat. Android 15 bytecode: AlarmManagerService sends its calls with Intent flag 4 (FLAG_FROM_BACKGROUND); ProcessList.startProcessLocked returns null when that flag is set and AppErrors.isBadProcess is true; the mark is cleared only by a start without the flag. To repeat: run adb shell am crash com.ultimatealarm.app twice within two minutes while it rings. After a crash in a graphics driver it is silent until the rescue about 80 s later. Repeated for this review: message left open for 90 s, then "Close app": silence, no rescue set. Tapped at once, the rescue still came. The next alarm rang normally in both runs. Picture: [crash-keeps-stopping](pictures/crash-keeps-stopping.png).

Suggestion: While an alarm rings, handle the app's own uncaught exceptions: write the local log and end the process without reporting a crash, so Android does not block it and the rescue gets through. Arm the rescue already when the alarm is scheduled (see E-03). Before 3D arrives, consider running sound and service in a separate process from the screen. Touches ADR-020 and R-144.

### E-15 If the alarm database is damaged, all alarms vanish without a word
Severity: critical · Size: medium · Checked: unit test with a real database file damaged in four ways (simulated Android 15), and the picture of the empty list · Decision: do

If the file that holds the alarms is damaged, for example after a sudden power loss, Android deletes it and the app starts with an empty one. The list then says "No alarms yet. Tap + to add one.", as if there had never been any. Each old alarm still rings once, although it is not in the list, and then never again. This is unlikely, but it takes everything at once.

Evidence: The database is built without any handling of damage (di/AppModule.kt:32). Test: file header, all inner pages or the whole content destroyed: rescheduleAll reported success with 0 alarms. Only the alarm table destroyed: the first start failed with SQLiteDatabaseCorruptException and the file was deleted, the second start was empty. In all cases the mirror, the last copy of the schedule, was then overwritten with nothing (scheduling/AlarmCoordinator.kt:82), while the old rings stayed set at Android, because only stored alarms are cancelled. After a restart those are gone too. The first failed start would close the app when the list is open, since the list has no error handling (ui/main/MainViewModel.kt:29). Text of the empty list: ui/main/AlarmListScreen.kt:105.

Suggestion: Write a small copy of all alarms (the existing backup format) after each change. If the database comes up empty or new while that copy holds alarms, restore them, set them and show "Your alarms were restored after a storage error". Never empty the mirror in that case. Touches R-122, R-144 and R-503.

### E-16 Snooze can still be tapped after the challenge is solved, and brings the alarm back
Severity: high · Size: small · Checked: the leftover buttons were seen on an emulator; the effect was read in the code · Decision: do

For a moment after the last challenge is solved, the screen shows only the Snooze and emergency buttons, moved up to where the challenge was. A tap on Snooze in that moment is carried out next to the dismissal. The solved alarm can come back in 10 minutes, and a one-time alarm can stay switched on.

Evidence: [ringing-moment-after-success](pictures/ringing-moment-after-success.png): challenge gone, 'Snooze 10 min' active near the top. ui/ringing/RingingScreen.kt:123-169 still draws the controls when no challenge is left. finish() (RingingService.kt:280-312) and snooze() (235-275) each start their own coroutine and nothing marks the ring as ending. snooze() saves the copy of the alarm from before the dismissal (237, 253), so the last write wins. Two quick taps on Snooze also run snooze() twice and can count two snoozes (271). See also RingingScreen.kt:136, ring/RingingService.kt:235-275, ui/ringing/RingingScreen.kt:123-133.

Suggestion: Once an end is under way, ignore further dismiss and snooze commands in the service, and replace the buttons with a short 'Done' state. Add a test for snooze after dismiss. Touches R-101 and R-400.

### E-17 Nothing warns when the phone's alarm volume is very low, and the volume buttons don't help
Severity: high · Size: small · Checked: read in the code (search over the app code and docs) · Decision: do

The app plays at a share of the phone's alarm volume. If that volume is at its lowest step, the alarm can be too quiet to wake anyone, and neither the list, the setup page nor the test alarm says so.

Evidence: A search of app/src, domain/src and docs for getStreamVolume finds nothing; the alarm stream is mentioned only for the emergency tone (ring/AlarmPlayer.kt:132). The app then lowers the level further: 20 % at the start of the ramp and 30 % while a challenge is being solved (domain audio/VolumePolicy.kt:16-17). R-141 says only that the volume follows the alarm stream. Pressing volume down ten times during a ring turned the media volume to 0 and left the alarm volume at 6 of 7 (Android 17). So nobody can turn the alarm down by accident, but a quiet one can't be made louder with the buttons either, and music is silent afterwards.

Suggestion: Read the alarm volume when the app opens and when an alarm is saved, and show a warning with a link to the sound settings when it is low. Add this to R-141 and R-123's group of banners.

### E-18 An alarm that Android drops while the app is being updated is never made up for
Severity: high · Size: medium · Checked: app side in a unit test; the loss itself could not be brought about on Android 17 · Decision: do

Phones install app updates at night. If Android drops the wake-up call of an alarm, snooze, nap or "Are you up?" check that comes due during an update, the updated app does not look for it: a one-time alarm then rings a day late, a snooze never. After a restart it does look.

Evidence: Android 15 freezes an app while it is updated (code optimisation is part of that time). An alarm sent to a frozen app fails to start it and is dropped, not sent again. After the update scheduling/RescheduleReceiver.kt:31 and :88 run rescheduleAll. recoverMissedRings looks for missed rings only when the phone's boot number has changed (scheduling/AlarmCoordinator.kt:131), and an update does not change it. Then only times after now are set (domain/schedule/NextFireCalculator.kt:39) and the mirror is rewritten without the past ring (AlarmCoordinator.kt:82), so a later restart cannot find it either. Test: a one-time alarm and a Tuesday/Friday alarm for Tuesday 7:00, update finished at 7:00:20. Afterwards the one-time alarm was set for Wednesday 7:00 and still on, the other for Friday, and no rescue ring was set. On the emulator four updates were placed right across the minute the alarm was due. Each took 0.1 to 0.2 seconds, and each time the alarm rang about half a second late. Phones may need longer for an update. See also domain/schedule/NextFireCalculator.kt:58, scheduling/AlarmEventKind.kt:43-46.

Suggestion: In rescheduleAll, treat a ringing event that is still in the mirror and up to 6 hours past as missed, also without a new boot, and ring it a few seconds later. An alarm that did ring has normally left the mirror; make sure of it by calling consumeFired at every ring start. Take care of the start in which the alarm itself wakes the app. Start with a regression test for MY_PACKAGE_REPLACED. Touches R-121, R-101 and ADR-027.

### E-19 With the ringing notification switched off no ringing screen opens, and setup still says Granted
Severity: high · Size: small · Checked: seen on Android 17 · Decision: do

On Android 10 to 12 with the app's notifications off, or on any later version with only the "ringing" category off or lowered, the alarm sounds but its screen does not open by itself. You have to find the app and open it to get to the challenge. The setup page shows a tick for Notifications all the same.

Evidence: core/Permissions.kt:32-34 is always true below Android 13 and checks only the runtime permission from 13 on. Neither areNotificationsEnabled() nor the channel's importance is read anywhere. The ringing screen depends on that notification's full-screen intent; the direct start in ring/RingingService.kt:224-233 is blocked in the background. The list's warning card uses the same check (MainActivity.kt, missingCritical). With the notification type "Ringing alarm" switched off the ring started, the screen stayed dark, and the list showed no warning ([list-ringing-channel-blocked-light](pictures/list-ringing-channel-blocked-light.png)).

Suggestion: Let NOTIFICATIONS count as granted only if NotificationManagerCompat.areNotificationsEnabled() is true and the ringing channel has high importance; otherwise open that channel's settings. Touches R-130 and ADR-025.

### E-20 Preparing the alarm sound can block the app and also its own safety check
Severity: high · Size: small · Checked: read in the code; a hang of the media service was seen on an overloaded emulator, not on a phone · Decision: do

The app opens the sound file on the same thread that draws the screen. If the file hangs while it is being opened, the screen freezes and the step to the next, simpler sound cannot run. The rescue alarm is not set yet at that point either, so the phone would only vibrate.

Evidence: ring/AlarmPlayer.kt:120 calls the blocking mp.prepare(). It runs on the main thread from RingingService.kt:105. The 2.5 s playback check is set up only after prepare() has returned and runs on the same thread (AlarmPlayer.kt:30, 126), so it cannot catch a hang. The rescue alarm is armed later still (RingingService.kt:117).

Suggestion: Use prepareAsync() with a time limit that moves on to the bundled sound, or prepare on another thread. Touches R-143 and R-144.

### E-21 The advice for Xiaomi, Redmi and POCO phones leaves out the two switches that let the ringing screen appear
Severity: high · Size: small · Checked: read in the code; not tried on such a phone · Decision: do

These phones have their own switches for showing a screen over the lock screen and for opening windows from the background. The app's advice names neither, so the person may hear the alarm but see only the lock screen until they unlock the phone.

Evidence: core/Permissions.kt:92-94 names only Autostart, the battery saver and locking the app in the recent apps. ring/RingingActivity.kt:196-207 relies on Android's own setShowWhenLocked. Below Android 14 the 'Full-screen alarm' card always counts as granted (Permissions.kt:37-39). Newer versions of Xiaomi's system may allow it by default; this is unconfirmed.

Suggestion: Add 'Show on Lock screen' and 'Display pop-up windows while running in the background' to the Xiaomi text. Touches R-132 and R-140.

### E-22 Two gentle pre-alarms close together leave a sound that nothing can stop
Severity: high · Size: small · Checked: read in the code; not tried · Decision: do

If two alarms have their gentle pre-alarm within the same minute, the app starts a second soft sound and loses track of the first. The first keeps looping under the main alarm and even after it is solved, until the app is closed or Android clears it away.

Evidence: wake/PreAlarmService.kt:75-79 overwrites 'player' on every start without stopping the one before. The sound loops (ring/AlarmPlayer.kt:114). onDestroy stops only the latest one (PreAlarmService.kt:106-108). The first alarm's 60 s timer also ends the second pre-alarm early, because it stops the whole service (81-82).

Suggestion: When a pre-alarm is already playing, keep that player and restart its 60 s timer instead of making a new one. Touches R-401.

### E-23 An alarm that fires in the instant another ring ends can be lost
Severity: high · Size: small · Checked: read in the code; the order of events is from memory of Android's rules and was not reproduced · Decision: do

If a second alarm fires in the same few milliseconds in which the first is being stopped, the app can shut down the service before the second alarm has started. That alarm then makes no sound and no rescue is armed for it. This is very rare.

Evidence: RingingService.kt:385 calls stopSelf() without a start id, so Android stops the service even if another start has just come in. Either the second alarm's start is dropped, or it is still handled and its ring begins just before the service is destroyed. In the second case the ring state stays set, so its rescue alarm joins a ring that no longer exists. The same function cancels every rescue (376) and releases the wake lock that the new alarm has just taken (384). The new alarm would be queued or given a rescue only once onStartCommand runs (97, 117).

Suggestion: Remember the latest startId and stop with stopSelfResult(startId); keep the service and the wake lock when that returns false. Touches R-144 and ADR-023.

### E-24 Color Hunt sets the brightness while the phone still lies on the table
Severity: high · Size: small · Checked: read in the code; not tried on a phone · Decision: do

The camera measures the light once, one second after the alarm starts, and then keeps that setting. If the phone is lying on its back at that moment, every later picture can be far too bright, so the right object scores low and nothing on the screen says why.

Evidence: ui/challenge/ColorHuntUi.kt:184-185 locks exposure and white balance METERING_MILLIS (1000 ms, camera/ColorCamera.kt:114) after the camera starts. Only the flashlight button measures again (ColorHuntUi.kt:271-276). R-308 asks for the 1 s measurement but doesn't say the phone may still be lying down.

Suggestion: Measure again when the picture goes from dark to light or the phone is picked up, and lock only then (R-308).

### E-25 The 'get up' check on Hard does nothing if the phone was lying on its back
Severity: high · Size: small · Checked: read in the code; not tried on a phone · Decision: do

On Hard, Color Hunt should refuse a colour found right where the alarm rang. If the phone was lying on its back, its starting picture is black, so everything looks like a new place and the person can pass from bed.

Evidence: ui/challenge/ColorHuntUi.kt:186 stores the starting picture one second after the camera starts. domain/color/AntiCheat.kt:21,36 only asks for an average difference of 8 lightness units, which nearly any lit picture has against black. Switching the flashlight on in a dark room has the same effect.

Suggestion: Take the first lit picture as the starting scene, or ask for real movement such as a few steps on Hard (R-309, ADR-015); update step 3 of docs/DEMO.md with it.

### E-26 An update while an alarm rings can silence it for good
Severity: high · Size: small · Checked: app side: unit test with the real AlarmCoordinator. Android side: read in the system code of Android 15. Not yet seen on a device · Decision: do

If the app is updated while an alarm is ringing, the sound stops at once. Usually the alarm comes back after 30 to 90 seconds. If the update is still running at that moment, it does not come back, although the challenge was never solved. Days later, solving another alarm can suddenly bring the old one up as a second challenge.

Evidence: While ringing, a rescue ring is kept 90 s ahead and renewed every 60 s (domain/model/RingWatchdog.kt:12-13), so it is due 30 to 90 s after the app is stopped. Test: update finished before the rescue was due: it was kept and set again. Update finished after it: the rescue was dropped because retainedOneOffs keeps only future events (scheduling/AlarmEventKind.kt:43-46), and nothing was set except the next day's ring. The note that an alarm was ringing stayed in the mirror, but only the next ring of another alarm reads it (ring/RingPlans.kt:97, ring/RingingService.kt:148). The same test with a forced stop and opening the app 5 minutes later gave the same result. From memory: the Play Store usually avoids updating an app that is in use, so this is rare.

Suggestion: In rescheduleAll, if the mirror still says that an alarm is ringing, nothing rings in this process and no rescue is ahead, set a rescue a few seconds from now, with the same 6-hour limit as after a restart. This also helps after a forced stop. Touches ADR-020, ADR-027 and ADR-029.

### E-27 A missed alarm leaves no trace, and a missed one-time alarm rings a day late
Severity: high · Size: medium · Checked: unit test for the one-time alarm; the rest read in the code · Decision: do

If the phone was off for more than six hours past the alarm time, or a battery manager stopped the app, the app says nothing afterwards. A one-time alarm for 7:00 stays switched on and rings the next day at 7:00, when nobody expects it. If it was missed by less than six hours it rings at once, but doesn't say it is a late one.

Evidence: scheduling/AlarmEventKind.kt:112-133 drops older rings; scheduling/AlarmCoordinator.kt:134 looks for missed rings only on a new boot, so after a force-stop in the same boot past events vanish from the mirror at :82 without even a log line. No missed-alarm notification exists in ring/Notifications.kt. Test: one-time alarm at 07:00 on 3 March, phone on again at 14:00: armed for 07:00 on 4 March, enabled = true. The six-hour limit itself is settled in ADR-027; the missing notice and the roll-over are not mentioned there.

Suggestion: When a reschedule finds a past ring in the mirror that never fired, post "Missed alarm 7:00" with the likely reason, and switch a dropped one-time alarm off. Show the original time on a late ring. Touches R-101 and ADR-027.

### E-28 A slow start replaces the chosen challenge with Math and removes Snooze for the whole ring
Severity: high · Size: medium · Checked: seen on an overloaded emulator; read in the code · Decision: do

If the phone needs more than about 2 seconds to read the alarm, the ringing screen shows Math instead of the chosen challenge, and there is no Snooze button. It stays that way for the whole ring, even if the alarm could be read a moment later.

Evidence: RingingService.kt:210-213 with LOAD_TIMEOUT_MS = 2000 (408): the alarm is read once and not tried again during the ring. ring/RingingActivity.kt:117-126 waits at most 2.5 s (210), then fixes Math as the plan and passes one snapshot to the screen (147), so a later load never arrives. ui/ringing/RingingScreen.kt:82 hides Snooze without an alarm. The loaded alarm is also handed to the screen only after the history row was written (RingingService.kt:128-129), which has no time limit.

Suggestion: Hand the alarm to the screen as soon as it is read, before the history is written; keep trying to read it during the ring; let the screen take over the real plan as long as nothing has been solved. Touches R-205, R-400 and ADR-013.

### E-29 A text registered from a label with several lines may never match again
Severity: high · Size: medium · Checked: read in the code; the 47 % is an earlier calculation, not repeated here · Decision: do

When a text is registered, the app keeps the six words nearest the middle, even if they come from different lines. When the alarm rings it only compares words that follow each other, so the same label at the same distance can fail every time.

Evidence: camera/RegistrationText.kt:39-47 picks the words. domain/ocr/TextMatching.kt:58-77 compares only with runs of neighbouring words. A five-line label reaches about 47 % where 80 to 90 % is needed. Labels with one or two large words work. The backup is offered after 60 s.

Suggestion: Register whole neighbouring lines, and ask for one test scan before the text is saved (R-320).

### E-30 An alarm that comes due during a phone call probably plays softly into the earpiece
Severity: high · Size: medium · Checked: missing check read in the code; the earpiece is from memory, unverified · Decision: do

If a call is still open when the alarm comes due, for example because someone fell asleep on the phone, Android probably sends the alarm to the earpiece or headset of the call and limits it to about the volume of the call. That may not wake anyone. If the phone is in use, only a banner appears over the call, not the ringing screen.

Evidence: ring/AlarmPlayer.kt:52-57 and 106-127 play with USAGE_ALARM and never ask for the call state or the output device. A search of app/src for getMode, TelephonyManager, AudioDeviceInfo and setPreferredDevice finds nothing. From memory: Android's audio policy, which is native code and not in the Android 15 file at hand, uses the device of the call for alarm sounds and caps their volume. Android 15's MediaFocusControl mutes only media and games in a call (usages 1 and 14), so the alarm is not muted there. VibrationSettings has no rule about calls, so the vibration should run. R-141 does not mention calls. On the emulator, with a call answered during the ring, Android kept the alarm on the loudspeaker. A phone may do it differently.

Suggestion: Measure it first. Then, while AudioManager.getMode() reports a call, ask for the loudspeaker with setPreferredDevice, keep the vibration on even for an alarm set to None, and go back to normal when the call ends. Write the behaviour into R-141.

### E-31 The sunrise screen stays bright and on if the alarm does not ring after it
Severity: medium · Size: small · Checked: read in the code; not tried · Decision: do

The sunrise screen closes only when an alarm starts ringing while it is still getting brighter. If the alarm is switched off or deleted meanwhile, or starts a moment late, the screen can stay at full brightness and never turns itself off, which drains the battery.

Evidence: wake/SunriseActivity.kt:44-49: the check for a ringing alarm sits inside 'while (progress < 1f)', so it ends when full brightness is reached. FLAG_KEEP_SCREEN_ON (37) and the full brightness set at line 46 stay until the person leaves the screen. See also wake/SunriseActivity.kt:37, scheduling/AlarmCoordinator.kt:31-50, wake/PreAlarmService.kt:81-82, 106-112.

Suggestion: Keep checking after full brightness, and close the screen a minute or two after the planned alarm time. Touches R-402.

### E-32 Two wake-up checks share one notification, and answering one leaves the other running
Severity: medium · Size: small · Checked: read in the code · Decision: do

Two alarms solved shortly after each other ask "Are you up?" within the same minute. The second question replaces the first, both look the same, and "I'm up" answers only the second. The first alarm then rings although you answered. Its ring also removes any open question of the other alarm.

Evidence: ring/Notifications.kt has one fixed number ID_WAKE_CHECK = 1002, used in wake/WakeCheckNotifier.kt:60 for every alarm. The button carries one alarm id (:40-46), and WakeCheckReceiver cancels only that alarm's deadline (:78-85). WakeCheckNotifier.cancel (:65-67), called from scheduling/AlarmReceiver.kt:50, removes the shared notification. The text names neither alarm nor time (values/strings.xml:15-17; picture [wake-check-notification-shade](pictures/wake-check-notification-shade.png)). See also ring/Notifications.kt:30, WakeCheckNotifier.kt:34-36, wake/WakeCheckNotifier.kt:51-52.

Suggestion: Let "I'm up" confirm every open check, since it says that the person is awake. Name the alarm in the text. Touches R-403.

### E-33 Renaming or moving one class turns stored challenges into Math without a word
Severity: medium · Size: small · Checked: unit test · Decision: do

Each alarm stores its challenge together with the internal name of a Kotlin class. Nothing is wrong today. But if a later change renames or moves that class, every alarm falls back to one Math challenge and nothing tells the user. Importing an older backup file then skips every alarm in it and counts it as "invalid". One unknown challenge in a chain also replaces the whole chain. No test would notice.

Evidence: domain/challenge/ChallengeTypes.kt: ChallengePlan and its three kinds have no @SerialName. Stored text: {"kind":"com.ultimatealarm.domain.challenge.ChallengePlan.Chain","types":[…]}. app/data/AlarmMapper.kt:43-45 falls back to Single(MATH) without a log entry. Test with the package name changed: plan = Single(MATH), backup import rejected = 1; with one unknown type in a chain: Single(MATH). AlarmMapperTest and BackupCodecTest only write and read with the same version; ADR-019 calls the field names a contract but not these. See also ChallengeTypes.kt:47-70, data/AlarmMapper.kt:25, data/AlarmMapper.kt:45, domain/backup/Backup.kt:102, 122.

Suggestion: Pin today's names with @SerialName, add a stored-text sample per plan kind to the tests, log the fallback, and keep the challenges of a chain that are still known. Touches ADR-019 and R-201.

### E-34 The "Are you up?" question makes no sound on a phone set to silent
Severity: medium · Size: small · Checked: read in the code; not tried · Decision: do

The question uses the normal notification sound. On a phone set to silent or vibrate it is easy to miss, and 60 seconds later the full alarm rings although the person was awake.

Evidence: ring/Notifications.kt:82-84 creates the wake_check channel without a sound of its own, unlike the fallback channel, which uses alarm sound settings (57-73). wake/WakeCheckNotifier.kt:47-60 posts to it. R-403 gives 60 s to answer. Do Not Disturb may let it through because of its alarm category; this was not checked. See also wake/WakeCheckNotifier.kt:31, wake/WakeCheckNotifier.kt:31-34.

Suggestion: Give the channel a short, gentle sound with alarm sound settings. A channel's sound cannot be changed later, so this needs a new channel id. Touches R-403.

### E-35 Importing a backup leaves a switched-off or changed alarm as it is and says "already present"
Severity: medium · Size: small · Checked: unit test; message seen (pictures settings-imported-light and settings-import-partly-light) · Decision: do

Import compares only time, days, label, challenge and difficulty. An alarm that is on in the backup but off on the phone stays off, and different snooze rules, wake-up check or registered code are not restored. The app counts it as "already present", so someone who restores a backup can believe the alarm is on. Existing alarms are never replaced or deleted.

Evidence: domain/backup/Backup.kt:138-146, newOnly and identity. Test: same alarm, on with no snooze, a wake-up check and a code in the file, off on the phone: nothing imported. Two QR alarms that differ only in their code: only one is imported. Message built in ui/extras/ExtrasViewModel.kt:129-134.

Suggestion: Compare everything except the id. If an alarm matches but differs in other settings, ask whether to take over the backup's version, and say how many imported alarms are now on. Touches R-503 and ADR-019.

### E-36 The bedtime reminder can come up to an hour late
Severity: medium · Size: small · Checked: seen on Android 17 (dumpsys) · Decision: do

The setting promises "15 min before I need to sleep", but Android may deliver the reminder up to an hour after the set time, so 45 minutes after bedtime. Its text gives no time ("Head to bed now"), so you can't tell that it is late.

Evidence: scheduling/AlarmScheduler.kt:49-54 uses setAndAllowWhileIdle; dumpsys alarm shows window=+1h0m0s0ms for it. Text: values/strings.xml:8-9; picture [notification-bedtime](pictures/notification-bedtime.png). ADR-018 chose this call to avoid the exact-alarm permission, but does not mention the window, and the app holds that permission anyway for its alarms. R-500 gives a definite time. See also scheduling/AlarmScheduler.kt:49-51, ui/extras/SettingsScreen.kt:118.

Suggestion: Use setExactAndAllowWhileIdle when exact alarms are allowed, today's call otherwise; it doesn't show as an alarm clock. Name the times: "Alarm at 7:00, asleep by 23:00". Touches ADR-018 and R-500; R-003 only covers alarms that ring.

### E-37 After solving, the sound goes on until everything has been saved, without a time limit
Severity: medium · Size: small · Checked: read in the code · Decision: do

When the last challenge is solved, the app first saves the alarm, writes the history and re-arms all alarms, and only then stops the sound. On a slow phone it keeps ringing although the person has finished, and if a save hangs it never stops.

Evidence: RingingService.kt:284-310: applyDismiss, stats.ringEnded and rescheduleAll("dismissed") run before stopAndRingNext(). Only reading the alarm again has a limit (RELOAD_TIMEOUT_MS, 10 s, lines 345 and 409). ADR-028 keeps the sound on until the dismissal is applied and says that this limit bounds the delay, but the three later steps have none. See also ring/RingingService.kt:280-312, ui/challenge/ColorHuntUi.kt:157-163, [ringing-color-hunt-done](pictures/ringing-color-hunt-done.png).

Suggestion: Put one time limit around the whole block and fall back to the stored pending dismissal when it runs out. Correct the sentence about the limit in ADR-028.

### E-38 Color Hunt counts failed tries while the phone just lies there
Severity: medium · Size: small · Checked: unit test · Decision: do

Every still picture counts as a try about every 1.6 seconds, even if nobody is aiming. The statistics then show hundreds of failed tries that nobody made, and the 'try something closer' card keeps being filled in.

Evidence: A still wrong picture gave 375 tries in 10 minutes in a test at 10 pictures a second. They are kept without a limit in ColorHuntSession (domain/color/ColorHunt.kt), passed on as failures (ui/challenge/ColorHuntUi.kt:163) and shown as 'failed tries' (ui/stats/StatsScreen.kt:93). See also ColorHuntEngine.kt:72, ColorHuntUi.kt:172-177, [ringing-color-hunt-start](pictures/ringing-color-hunt-start.png).

Suggestion: Record a try only for a tap on Lock in, or for a new steady aim after the picture has moved; keep only the best and the last result (R-306, R-502).

### E-39 A wake-up check due while the phone is off or restarting is dropped
Severity: medium · Size: small · Checked: unit test · Decision: do

If the phone restarts, for example for an update, in the minute the "Are you up?" question is due, nobody is asked and the alarm doesn't ring again. Someone who switches the phone off right after the challenge avoids the check too, but has to be awake to switch it on again. If the restart falls after the question, the alarm does ring again.

Evidence: scheduling/AlarmEventKind.kt:17-23: WAKE_CHECK does not count as ringing, so missedRings (:118) and mirrorRearm (:81) skip it once it is past, and retainedOneOffs (:43-46) keeps only future events. Test: check at 22:05, restart, first reschedule at 22:06: only the MAIN event is armed. MirrorRearmTest and MissedRingsTest expect this, but no ADR gives a reason.

Suggestion: After a boot, ask a check that was missed by less than, say, 30 minutes right away. Update both tests and note the choice in an ADR. Touches R-403.

### E-40 "Are you up?" is asked while another alarm rings, so the first alarm rings again
Severity: medium · Size: small · Checked: read in the code · Decision: do

With alarms at 7:00 and 7:05 and a check five minutes after the first, the question comes as a notification while you work on the second alarm's challenge. Its 60 seconds run out meanwhile, and once you have solved the second alarm the first one rings again. You were clearly awake.

Evidence: scheduling/AlarmReceiver.kt:38 asks without looking at RingingSession, while the pre-alarm in :32-37 does look. wake/WakeCheckNotifier.kt:31-37 arms the deadline 60 s ahead. When it fires during the other ring, ring/RingingService.kt:177-181 queues it (RingPlans.kt, MergedRingPlan: other alarm and not a rescue), and stopAndRingNext (:351-362) rings it.

Suggestion: If an alarm is ringing when the check is due, postpone the question until that ring has ended, or count the solved challenge as the answer. Touches R-403.

### E-41 If storing fails, the app crashes instead of saying so
Severity: medium · Size: small · Checked: read in the code · Decision: do

When the phone's storage is full or the database can't be opened, tapping "Save", a switch or "Import" crashes the app. The editor has already closed by then, so the entries are gone and it is unclear whether the alarm exists.

Evidence: ui/main/MainViewModel.kt:63-65 and ui/extras/ExtrasViewModel.kt:160-162 launch without a handler. importJson catches only BackupException (ExtrasViewModel.kt:135), not a database error. MainActivity.kt, EditRoute: vm.save(it) is followed at once by onDone(). The ringing service, by contrast, handles failed writes (ring/RingingService.kt:253-263).

Suggestion: Return the result of saving to the screen: close the editor only after storing and arming succeeded, otherwise show what went wrong and keep the entries. Touches R-120 and R-144.

### E-42 Without the exact-alarm permission the list, widget and tile still promise a ring
Severity: medium · Size: small · Checked: read in the code · Decision: do

On Android 12 the permission for exact alarms can be taken away. The app then sets no alarm at all, which is right, but every alarm still says "in 7 h" and the widget and tile show the next time as if all were well. Only a card in the list warns, and you can go on saving alarms. The specification asks for a blocking banner.

Evidence: scheduling/AlarmScheduler.kt:57-60 only logs the refusal. scheduling/AlarmCoordinator.kt:68-69 mirrors the event regardless, and surfaces/NextAlarmSurfaces.kt:31-38 reads the mirror. ui/main/AlarmListScreen.kt:90-100 is a normal card and :142 shows the time in any case. canScheduleExact() is declared in AlarmScheduler.kt:14 but never called. R-123 says "blocking banner". Android 13 and newer grant the permission by themselves.

Suggestion: Let schedule() report whether the alarm was set, show "Won't ring: permission missing" in list, widget and tile, and ask for the permission before the first save. Touches R-123.

### E-43 The widget can keep showing an old alarm after two changes in a row
Severity: medium · Size: small · Checked: read in the code of the app and of the widget library; not tried on a device, unverified there · Decision: do

If an alarm is changed twice within about 45 seconds, the widget can stay on the first version until something else changes. Someone who sets 6:30 and then corrects it to 7:00 could still read 6:30, or "No alarm set" after a ring that was stopped quickly.

Evidence: surfaces/NextAlarmWidget.kt:29 reads the next alarm before provideContent (line 31), so the value is fixed for the whole widget session. In Glance 1.2.0, getOrCreateAppWidgetSession starts a new session only if none is running; otherwise AppWidgetSession.processEvent handles UpdateGlanceState, which reloads only Glance's own stored state and does not call provideGlance again. TimeoutOptions defaults: 45 s first, 5 s extra. surfaces/NextAlarmSurfaces.kt:46 relies on updateAll, and updatePeriodMillis is 0, so nothing corrects it later.

Suggestion: Read the next alarm inside the content from something that can change while the session runs (a flow collected in provideContent, or Glance's own widget state written before updateAll), and add a test with two changes in a row (R-501).

### E-44 The bedtime reminder follows any alarm, also one in the afternoon or late evening
Severity: medium · Size: small · Checked: read in code; not run · Decision: do

The reminder is worked out from the very next alarm, whatever it is for. With an 11:30 pm medicine alarm and eight hours of sleep, "Time to wind down" comes at 3:15 pm, and as long as that alarm is the next one no reminder is planned for the morning alarm.

Evidence: scheduling/AlarmCoordinator.kt:192-201 takes the earliest MAIN event of all alarms and subtracts the sleep time and 15 minutes. After the 11:30 pm alarm rings, the reminder time for a 7:00 am alarm (10:45 pm) has already passed. There is no filter for time of day and no per-alarm choice.

Suggestion: Count only alarms that end a night, for example the first alarm between 3 am and noon, or let the user choose which alarms count; add a domain test with a late-evening alarm (R-500).

### E-45 An alarm with a slow volume rise starts at full volume
Severity: medium · Size: small · Checked: measured on a busy emulator; read in the code · Decision: do

With the default settings the alarm should start quietly and get louder over 30 seconds. Instead it starts at full volume, drops to a quiet level and rises from there.

Evidence: ring/AlarmPlayer.kt:33 starts with volume = 1f, applied at line 121. The rising volume is set for the first time in volumeLoop() (RingingService.kt:132, 215-222), after the alarm was read, the history written and all alarms re-armed (118-131). Measured: about 2 s at 0 dB, then -9.8 dB, then rising. The computer was very busy, so the burst is probably shorter on a phone. Not affected: a ramp of 0 s, or a ring carried on after its ramp.

Suggestion: Give the player its first volume from VolumePolicy before it starts, and start volumeLoop() at once instead of after storage. Touches R-404.

### E-46 Pressing the power button ends the vibration for the rest of the ring
Severity: medium · Size: small · Checked: seen on Android 17 (Android's vibration list says cancelled_by_screen_off); read in the code · Decision: do

While an alarm rings, one press of the power button stops the vibration and it does not come back. The sound goes on, but someone who relies on the vibration, for example because they are hard of hearing, notices nothing more.

Evidence: ring/AlarmPlayer.kt:154-178 starts the vibration once per start; domain audio/AlarmOutputChain.kt:36-45 is the only caller. A search of app/src/main for ACTION_SCREEN_OFF finds nothing, so nothing starts it again.

Suggestion: While ringing, listen for the screen going off and start the vibration again. Touches R-143 and R-404.

### E-47 Changing the clock during a ring keeps the alarm quiet, or opens the emergency stop early
Severity: medium · Size: small · Checked: unit test (three cases passed, showing today's behaviour) · Decision: do

The volume and the 15-minute emergency stop follow the phone's wall clock. If the clock is set back an hour during a ring, the alarm can stay at 20 or 30 percent for that hour. If it is set forward by 15 minutes or more, the one-tap emergency stop is available at once.

Evidence: domain audio/VolumePolicy.kt:30: a last touch that lies in the future counts as 'just touched', giving 0.3; line 39 gives 0.2 for a start time in the future. challenge/EscapePolicy.kt:15-18 compares the same clock. A temporary test confirmed 0.3 and 0.2 at one hour and at one minute before the reference time, and an open emergency stop one hour ahead. RingingService.kt:219 passes Instant.now().

Suggestion: Measure time during a ring with elapsedRealtime, or at least treat a touch or start in the future as over. Touches R-203, R-206 and R-404.

### E-48 Music or a podcast keeps playing under the alarm
Severity: medium · Size: small · Checked: read in the code (search); not tried · Decision: do

The app never asks other apps to pause. Someone who falls asleep to music or a podcast hears the alarm mixed with it, and a call during a ring is not handled either.

Evidence: A search of app/src and domain/src for AudioFocus, TelephonyManager and MODE_IN_CALL finds nothing. ring/AlarmPlayer.kt:106-127 starts playback directly. SPEC R-141 does not mention other sound.

Suggestion: Ask for temporary audio focus when a ring starts and give it back when it ends, but keep ringing if it is refused or lost. Write the behaviour during a call into R-141.

### E-49 The check that the alarm is really playing runs only once
Severity: medium · Size: small · Checked: read in the code · Decision: do

The app checks 2.5 seconds after the start whether the sound is running. If the sound stops later without an error message, nobody notices and only the vibration is left.

Evidence: ring/AlarmPlayer.kt:126 sets up a single check per player; later failures are noticed only through setOnErrorListener (115-119). The volume loop runs every 0.5 s (RingingService.kt:215-222) but looks at nothing except the volume, and AlarmPlayer.kt:151 swallows errors there.

Suggestion: Repeat the playback check during the whole ring, for example from the volume loop, and move to the next sound when it fails. Touches R-143.

### E-50 The locked brightness stays on after the screen was off, and into the next camera challenge
Severity: medium · Size: small · Checked: read in the code; how the camera library keeps the setting was not tried on a phone · Decision: do

After Color Hunt has locked the camera's brightness, turning the screen off and on, or moving on to a text or code scan in the same chain, starts with the old setting. The picture can then be too dark or too bright to use.

Evidence: camera/ColorCamera.kt:103-107 stops the camera without removing the lock set in lines 87-97. camera/ScanCamera.kt has no exposure code, so it can't clear it either. The second case needs Color Hunt before a scan in the chain. Turning the phone clears it.

Suggestion: Remove the lock when Color Hunt stops, and measure again each time the camera comes back (R-308).

### E-51 Hard calls real objects on a dark table 'a screen'
Severity: medium · Size: small · Checked: unit test with drawn pictures; not tried with a real camera · Decision: do

On Hard, a bright object in front of something dark is refused with 'That looks like a screen. Find a real object.' A real banana on a wooden table is enough, and the message doesn't say that going closer helps.

Evidence: domain/color/AntiCheat.kt:15,33 refuses a coloured middle that is 2.5 times brighter than the edge of the picture. In a test with the exact target colour in the middle, 8 of the 31 colours were refused on wood (#8A5A35), including Banana yellow, Orange and Lime green, and 21 of 31 on dark wood (#4A2C20) or navy (#22325C). None were refused on grey or a light wall.

Suggestion: Require a second sign of a screen, such as flicker or a pixel pattern, before refusing, and add 'go closer' to the message (R-309, ADR-015).

### E-52 Color Hunt waits for storage without a time limit
Severity: medium · Size: small · Checked: read in the code; a hanging storage was not reproduced · Decision: do

Before Color Hunt shows a colour, it reads the list of earlier colours. If the phone's storage is very slow at that moment, the person sees only a turning circle, with no camera and no backup. After a pass, stopping the alarm waits for storage again.

Evidence: ui/challenge/ColorHuntUi.kt:107-117 shows only a spinner until colorHistory() returns, and lines 159-163 wait for recordColor() before reporting success. ring/StatsChallengeServices.kt:16,23 catches errors but sets no time limit, although its comment says the history must not block waking up. RingingService.loadAlarm has such a limit.

Suggestion: Give the reading about one second and then pick any colour; save the result in the background after the alarm has stopped (R-205, R-307).

### E-53 Word hunt can fail to settle on a page with many fitting words
Severity: medium · Size: small · Checked: unit test; how often real text recognition changes the order was not checked · Decision: do

The app looks at the first fitting word in each picture and needs the same one three times in a row. On a full page the order can change from picture to picture, so it can keep saying 'Hold steady' although several right words are in view the whole time.

Evidence: domain/ocr/WordHunt.kt:108 returns only the first match, and StabilityTracker (TextMatching.kt:84-99) starts again when the word changes. In a test, two reading orders of the same four fitting words, one after the other, never settled in 300 pictures.

Suggestion: Accept any fitting word that is present in all three pictures (R-323).

### E-54 After months without use, an alarm switched on again may have lost its camera permission
Severity: medium · Size: small · Checked: app side: read in the code. That Android takes permissions back from unused apps is from memory · Decision: do

Android takes permissions away from apps that were not used for some months. Someone who switches the work alarm off for a long break and on again later is not told that the camera is no longer allowed. The Color Hunt alarm then rings with its backup challenge instead. Alarms that ring regularly should be safe, because the ringing screen counts as use.

Evidence: The card in the list looks only at notifications, exact alarms and full screen (core/Permissions.kt:82), not at camera or physical activity. Switching an alarm on (ui/main/MainViewModel.kt:39) does not check what its challenge needs. The app never asks Android whether the pause for unused apps applies to it: there is no isAutoRevokeWhitelisted and no unused-app setting in the code or the docs. In Android 15 an app counts as used again when a screen of it opens or it is otherwise used; a foreground service alone is not among the three events that end the pause. How it was checked: what ends the pause was read in the system code of Android 15.

Suggestion: When an alarm is switched on or saved, check the permissions that its challenge needs, and ask for a missing one there with a short explanation. In addition, add a row "Don't pause this app when unused" to the setup screen. Touches R-131, R-132 and R-504.

### E-55 An incoming call ends the vibration for the rest of the ring
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: do

If somebody calls while the alarm rings and the phone vibrates for the call, the call's vibration replaces the alarm's, which does not come back afterwards. If the alarm comes due while the phone is already vibrating for a call, it never vibrates at all. Someone who relies on vibration notices nothing more.

Evidence: Android 15, VibratorManagerService.getVibrationImportance gives a ringtone 5 and an alarm 4. A more important vibration cancels the running one (CANCELLED_SUPERSEDED), and a less important one that arrives meanwhile is refused (IGNORED_FOR_HIGHER_IMPORTANCE). The app asks for vibration once per start: domain audio/AlarmOutputChain.kt start(), carried out in ring/AlarmPlayer.kt:154-178. RingingService's volume loop (215-222) and watchdog (365-373) do not start it again. The effect is the same as with the power button (E-46), but the cause is a different one that a listener for the screen would miss. After a call that was answered and ended, the alarm still sounded and nothing vibrated, also one minute later ([ringing-with-incoming-call](pictures/ringing-with-incoming-call.png)).

Suggestion: Start the vibration again at a fixed interval while the alarm rings, for example every 10 seconds from the volume loop. That repairs this case and the power button together. Touches R-143 and R-404.

### E-56 After Home, the ringing screen never comes back by itself
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: do

Back is blocked, but Home or opening another app puts the ringing screen away. The alarm goes on ringing, yet the challenge can only be reached through the notification or the app icon. It is not among the recent apps either, so someone half asleep who brushed the screen has to search for it with the alarm sounding.

Evidence: ring/RingingActivity.kt:57-62 handles only Back; there is no onStop, onPause or onUserLeaveHint. ring/RingingService.kt:134 opens the screen once per ring and nothing repeats that later. The notification is posted again only on a command or once the alarm has loaded (73, 126). AndroidManifest.xml:48-56 keeps the screen out of the recent apps. Without notification permission only the app icon is left (MainActivity.kt:46-53 leads to the challenge). The sound is not weakened by leaving: VolumePolicy.kt:25-35 returns to full volume at most 30 s after the last touch inside the challenge. Forty seconds after Home the home screen was still in front and the alarm still sounded ([ringing-left-with-home](pictures/ringing-left-with-home.png)).

Suggestion: When the ringing screen has been out of sight for about 20 seconds, and whenever the display goes off, post the notification with its full-screen intent again. On a locked phone this opens the screen, on one in use it shows the banner. Fits together with U-66 and U-91; touches R-140 and ADR-025.

### E-57 A skipped alarm rings after all if you travel west
Severity: medium · Size: medium · Checked: unit test · Decision: do

"Skip next" remembers a moment, not a day. Skip tomorrow's 7:00 in New York, fly to Los Angeles, and the alarm still rings at 7:00 there, three hours after the moment that was skipped. Going east it works. People skip alarms when they travel.

Evidence: domain/model/RingTransitions.kt, skipNext stores the instant; domain/schedule/NextFireCalculator.kt, nextOccurrence skips only candidates at or before it. Test: skip of 3 March 07:00 set in New York: next ring at home 4 March 07:00, in Los Angeles 3 March 07:00, in Tokyo 4 March 07:00. R-103 says the next occurrence is skipped, and R-107 and ADR-005 say alarms follow the local clock.

Suggestion: Store the skipped local date and compare dates; that needs a database column and a migration. Touches R-103, R-107 and ADR-005.

### E-58 A force stop ends the ring for good, and the app never mentions it
Severity: medium · Size: medium · Checked: read in the code and in Android 15's code; not tried · Decision: do

"Force stop" in the phone's settings ends a ringing alarm, and it does not ring again by itself. No app can prevent that. But when the app is opened later it says nothing, the statistics do not count the morning as an escape, and the streak goes on as if nothing had happened. The other alarms stay unset until the app is opened.

Evidence: Android 15, AlarmManagerService reacts to PACKAGE_RESTARTED by removing all of the package's alarms, including the rescue. In the app, scheduling/AlarmEventKind.kt:43-46 keeps a rescue only while it lies in the future, so opening the app within about 90 s brings the ring back and later does not. scheduling/AlarmCoordinator.kt:126-138 looks for interrupted rings only after a new boot. The record mirror.ringing remains but nothing shows it. domain stats/WakeStats.kt: rows without a reason are left out of 'finished', so neither escapes nor streak see them. E-27 covers alarms that never fired; this is one that was already ringing.

Suggestion: At app start, if a ringing record is left, no ring is running and the phone was not restarted: ring again if it is recent (within the six hours of ADR-027), otherwise close the history row with a new reason "stopped from outside", count it as an escape and show one line about it. ActivityManager.getHistoricalProcessExitReasons can confirm the cause from Android 11. Touches R-206, R-502 and ADR-027.

### E-59 An emergency stop also starts the wake-up check, so the alarm can ring again
Severity: medium · Size: small · Checked: read in the code; ADR-021 assumes in its note on streaks that an alarm can ring again after an emergency stop · Decision: later

After an emergency stop the app still asks "Are you up?" some minutes later, and the full alarm returns if nobody answers. Someone who used the emergency stop because the alarm had to be quiet, for example in a meeting, is surprised by this.

Evidence: RingingService.kt:324-328 arms the check for every reason except TEST; ESCAPE_LONG_PRESS and ESCAPE_TIMEOUT are included. scheduling/PendingDismiss.kt (deferredWakeCheckAt) does the same before the first unlock. R-403 says 'after dismissal' and does not mention the emergency stop. ADR-021 only settles how such a second ring counts for the streak. How it was checked: but no ADR decides whether it should.

Suggestion: Decide and write into R-403 whether an emergency stop counts as a dismissal. If it stays, say in the emergency dialog that the alarm will check again.

### E-60 Lying still for a minute is enough to swap a scan for the backup
Severity: medium · Size: small · Checked: read in the code · Decision: later

The 60 seconds before a text or code scan offers the backup start when the scan opens, even if the phone is never picked up. Someone can wait in bed for a minute and then do sums instead of walking to the kitchen.

Evidence: ui/challenge/ScanChallenges.kt:76,103 with domain/challenge/CameraWatchdog.kt:40,45. In Color Hunt, a finger over the lens for 20 s has the same effect. The offer after 60 s was chosen on purpose in ADR-021; new here is that the time runs without any try.

Suggestion: Count only time in which the camera sees a lit, changing picture, and keep the emergency stop as the way out for everything else (R-205, ADR-021).

### E-61 The pass mark on Hard may be out of reach for a phone camera
Severity: medium · Size: small · Checked: unit test and the project's own decision record; needs a real phone · Decision: later

Hard asks for a 93 % match. The project's own notes expect real phone cameras to be further off than that, so even the right object may fail again and again while the alarm rings.

Evidence: docs/DECISIONS.md ADR-006 gives 93 % as a colour difference of 3.5 and says real phone cameras land at 5 to 20. In a test, making Tomato red only 10 % darker already gives a difference of 4.9 and 90 %, which fails.

Suggestion: Measure a few known colours with a real phone in daylight and lamp light, then set the Hard mark from that (R-306, ADR-006).

### E-62 On some phones, real steps are not counted
Severity: medium · Size: small · Checked: unit test; how phones really deliver the steps needs a phone · Decision: later

Some phones report steps in groups instead of one by one. The app counts at most 8 from each group, so a person may have to walk more than twice as far as the alarm says.

Evidence: domain/activity/StepChallenge.kt:54,73 cuts each group to 8. In a test, 120 real steps in groups of 20 every 10 seconds were counted as 48. This concerns only phones that have a step counter but no step detector (R-341).

Suggestion: Limit a group by the time since the last one, at most 4 steps a second, instead of a fixed 8 (R-341, R-343).

### E-63 With full storage, a solved one-time alarm rings again the next day
Severity: medium · Size: small · Checked: unit test with a database that refuses to save · Decision: later

If the phone's storage is full when you solve a one-time alarm, the app cannot note that it is done. The sound stops as it should, but the alarm stays switched on and is set for the same time the next day.

Evidence: Test: saving failed with "database full" while solving a one-time alarm for 7:00. The dismissal was put on the waiting list for the next reschedule, that reschedule could not save it either, and the alarm was set for the next day at 7:00. scheduling/AlarmCoordinator.kt:58 only logs a failed waiting dismissal, and :59 then sets the alarm as stored. In addition the answer of commit() is ignored throughout scheduling/DirectBootStore.kt (for example :51), so on a full storage the waiting list may exist only until the app is closed. Whether reading still works on a really full phone was not tried.

Suggestion: In rescheduleAll, apply waiting dismissals to the loaded alarms in memory as well, so that the schedule is right even if saving fails, and log a commit() that returns false. Touches R-101, R-144 and ADR-023.

### E-64 In a work profile or private space, alarms stop when that space is paused
Severity: medium · Size: medium · Checked: app side: unit test with the real AlarmCoordinator. Android side: read in the system code of Android 15 and partly from memory · Decision: later

The app can be installed in a work profile, in Android's private space or for a second user. When that space is paused or locked, for example the work profile at the weekend, its alarms do not ring, and the app never mentions this. When the space is switched on again, a missed alarm is not rung late, as it would be after a restart.

Evidence: Android 15 removes all alarms of a user or profile that is stopped (AlarmManagerService). When the profile starts again, the app gets the boot message, but the phone's boot number is unchanged, so scheduling/AlarmCoordinator.kt:131 does not look for missed rings. Test: one-time alarm for 7:00, profile stopped, started again at 8:00. While still locked, the late ring was set for 8:00:05; the reschedule after unlocking 3 seconds later replaced it with the next day at 7:00. The code and the docs never ask whether the app runs in a profile. From memory: newer Android versions may start a second user before its alarm; in the Android 15 code that was read this switch is off. How it was checked: not seen on a device.

Suggestion: Treat BOOT_COMPLETED like a new boot when looking for missed rings, even if the boot number is the same. If the app runs in a profile, show one line in the setup: "Alarms here stay silent while this profile is paused. Install the app in your main profile." Touches R-121, R-504 and ADR-027.

### E-65 After answering a call, the alarm keeps sounding over the conversation
Severity: medium · Size: medium · Checked: the missing handling was read in the code; how both sounds mix is from memory · Decision: later

If someone calls while the alarm rings and you answer, the alarm goes on, probably in the same ear as the caller. Nothing lowers it for the call. If the call is urgent, you have to solve the challenge or use the emergency stop first, or shout over it.

Evidence: A search of app/src for getMode, TelephonyManager and OnModeChanged finds nothing. The only thing that lowers the sound is a touch or movement inside the challenge (ring/RingingSession.kt:104 with VolumePolicy.kt:25-35). Android 15's MediaFocusControl does not mute alarms in a call. The ringing screen should lie under the call screen afterwards, but nothing in the app makes sure of it (see E-56). E-48 only notes that a call is not handled.

Suggestion: Decide it and write it into R-141 and R-203: for example 30 % volume while a call is answered, for at most a few minutes, then full volume again. Never silent, so a call from a second phone is no way out.

### E-66 Dragging the sleep slider reschedules every alarm at each step
Severity: low · Size: small · Checked: read in code · Decision: do

Every step of the slider saves the setting and sets all alarms again. That is needless work on the most delicate part of the app.

Evidence: ui/extras/SettingsScreen.kt:124-126 calls setBedtime from onValueChange; ui/extras/ExtrasViewModel.kt:106-114 calls coordinator.rescheduleAll("bedtime") each time. See also ui/extras/SettingsScreen.kt:126, scheduling/AlarmCoordinator.kt:53-87, ui/extras/SettingsScreen.kt:124-128, scheduling/AlarmCoordinator.kt:62-75, /wake/Extras.kt:9-10, SettingsScreen.kt:166.

Suggestion: Update the text while dragging, and save and reschedule once when the finger lifts (onValueChangeFinished) (R-500).

### E-67 Early in a slow volume ramp-up, the first tap makes the alarm louder
Severity: low · Size: small · Checked: unit test · Decision: do

With a gentle ramp-up the alarm starts at 20 %. A tap sets it to 30 %, even if the ramp hasn't got that far. With the longest ramp of 120 seconds that is so for the first 15 seconds, with the default 30 seconds for almost 4. Reacting quickly makes it louder instead of quieter.

Evidence: domain/audio/VolumePolicy.kt:30-32 returns engagedFraction (0.3) whatever the ramp is at; rampStartFraction is 0.2. Test values for a 120 s ramp: after 1 s 0.207 untouched and 0.3 touched, after 10 s 0.267 and 0.3, after 16 s 0.307 and 0.3.

Suggestion: While someone is active, use the lower of the two values: min(engagedFraction, ramp). Add a case to VolumePolicyTest (R-203, R-404).

### E-68 A snooze missed while the phone was off uses up the next morning's snoozes
Severity: low · Size: small · Checked: unit test · Decision: do

The count of used snoozes is reset only when a ring is dismissed, or when the person switches or saves the alarm by hand. If the phone is off for more than six hours during a snooze, the next morning starts with the old count, so the snooze button can be missing from the first ring on.

Evidence: domain/model/RingTransitions.kt: of the ring steps only onDismissed sets snoozeCount = 0; besides that, only switching the alarm (MainViewModel.kt:44) and saving it (AlarmEditScreen.kt:130) reset it. The dropped snooze leaves the row unchanged (scheduling/AlarmCoordinator.kt:140-148). Test: three snoozes used, phone off overnight: the next ring is armed as MAIN with snoozeCount = 3 and canSnooze = false. The database backup also carries snoozeCount and snoozedUntil to a new phone.

Suggestion: Reset snoozeCount when a MAIN event starts a ring, or when a reschedule finds an expired snooze. Touches R-400.

### E-69 One unreadable alarm stops all alarms from being set
Severity: low · Size: small · Checked: unit test for the scheduling; the crash of the list was read in the code · Decision: do

If a single stored alarm has a value outside the allowed range, reading the list fails as a whole and no alarm is set again. Alarms that are already set stay set until the phone restarts; after that only the next ring from the small copy is left. The alarm list reads the same data, so the app would probably crash when it is opened, and the bad alarm could not be repaired there. It takes a damaged database, or a later version that lowers a limit, so it is unlikely, but it hits every alarm at once.

Evidence: app/data/AlarmMapper.kt:29-61 falls back for unknown names, but time, pre-alarm minutes and label length can still throw (AlarmSchedule and Alarm init blocks). app/data/AlarmRepository.kt:11-13 maps the whole list, for scheduling and for the screen; ui/main/MainViewModel.kt:28-33 collects it without handling an error. Test: two alarms, one with preAlarmMinutes = 500: IllegalArgumentException, armed = {}. The backup import already skips bad alarms one by one (ADR-021).

Suggestion: Clamp these three values in AlarmMapper as is done for rampSeconds, and read rows one by one so a bad one is logged and the others are armed. Touches R-144.

### E-70 A reschedule in the second an alarm is due can remove it before it rings
Severity: low · Size: small · Checked: unit test of the rule; the moment itself was not provoked · Decision: do

Every change to the alarms first cancels all of them and then sets them again for times after "now". If that happens a few milliseconds after the full minute, before Android has delivered the alarm, today's ring is replaced by tomorrow's. The window is tiny, but nobody would ever find out why.

Evidence: scheduling/AlarmCoordinator.kt:56 takes the time, :63-65 cancels, :66-70 arms only what is strictly later. Test: reschedule 20 ms after 07:00 with the ring not yet delivered: armed for 07:00 the next day. The mirror still holds the past event at this point, but outside a new boot it is dropped (:82). The bedtime slider reschedules on every step (ui/extras/SettingsScreen.kt:126, ExtrasViewModel.kt:106-114), so such moments are not only theoretical.

Suggestion: Don't cancel an event that is about to be set again (setAlarmClock replaces it), and re-arm a mirrored ring that became due within the last minute and has not fired. Reschedule once when the slider is released. Touches R-120.

### E-71 An evening alarm swallows the bedtime reminder for the next morning
Severity: low · Size: small · Checked: unit test · Decision: do

The reminder looks only at the very next alarm. With a 22:50 alarm for medicine and one at 7:00, the reminder at 22:45 for the morning is never set, because eight hours before 22:50 is long past.

Evidence: scheduling/AlarmCoordinator.kt:193-201 takes the earliest MAIN event only; BedtimePlanner.reminderAt (domain/wake/Extras.kt) returns null when that time is past. Test at 15:00 with 8 h sleep: with the 7:00 alarm alone the reminder is armed for 22:45; with the 22:50 alarm added none is armed.

Suggestion: Use the earliest alarm whose reminder time is still ahead. Touches R-500.

### E-72 The alarm writes to storage before it makes its first sound
Severity: low · Size: small · Checked: read in the code; the delay was not measured · Decision: do

The code says it never waits for storage before making noise, but it reads and writes a file first. On a slow or nearly full phone that delays the first sound.

Evidence: ring/RingingService.kt:98-99 call carriedRing and claimQueued before p.start at :105; the comment at :102 says "never wait on storage before making noise". claimQueuedRing (scheduling/DirectBootStore.kt:120-127) goes through mutateList, which always ends in commit() on the main thread, even when the queue is empty and nothing changes (:134-140). LocalLog also appends to its file on the calling thread (core/LocalLog.kt:42-64).

Suggestion: Start the player first and claim the queue entry afterwards, and make mutateList skip the write when the list is unchanged (R-144).

### E-73 A ring that Android restarts by itself does not keep the phone awake
Severity: low · Size: small · Checked: read in the code · Decision: do

The spec says that the ringing service holds the lock that keeps the phone awake. In fact only the alarm signal takes it. When Android restarts the service after a crash, the ring runs without it until the next rescue alarm.

Evidence: WakeLocks.acquire is called only in scheduling/AlarmReceiver.kt:49; RingingService.kt has only the release (384). The lock also ends after 60 minutes (ring/WakeLocks.kt:10). The rescue alarm renews it if the phone does fall asleep, which limits the effect.

Suggestion: Call WakeLocks.acquire in startRinging() as well. It does nothing if the lock is already held. Touches R-142.

### E-74 The gentle pre-alarm uses the bundled emergency tone and starts for an instant at full volume
Severity: low · Size: small · Checked: read in the code; not listened to · Decision: do

The gentle wake-up plays the same tone that serves as the emergency sound for a failed alarm. It is also started at full volume and turned down only afterwards, so a short loud click is possible.

Evidence: ring/AlarmPlayer.kt:67 leaves out the phone's alarm sound when 'gentle' is set, so the bundled fallback_alarm plays (68, 96-101). wake/PreAlarmService.kt:77-78 calls start() first and setVolume(0.15) after it, while AlarmPlayer.kt:33 begins at 1f.

Suggestion: Set the volume before the start, and add a soft sound of its own for the pre-alarm. Touches R-401.

### E-75 The list of the app's own words for word hunt is out of date
Severity: low · Size: small · Checked: unit test · Decision: do

Word hunt should ignore words from the alarm screen itself. The list it uses no longer matches the texts on the screen, so a mirror or a second device showing the alarm screen can give a valid word.

Evidence: ui/challenge/ScanChallenges.kt:161 lists the title, 'Hold steady', 'Emergency escape', 'Snooze' and 'Wake up', but not 'Point the camera at printed text.', 'Flashlight on' or 'Do the backup challenge instead'. In a test with the words now on the screen, 'printed' passed the rule 'at least 7 letters', 'flashlight' the rule 'at least 9 letters' and 'too' the double-letter rule.

Suggestion: Build the list from the same texts the screen shows, so that it can't get out of date (R-324).

### E-76 The wake-up check runs even if the question cannot be shown
Severity: low · Size: small · Checked: read in the code · Decision: later

If notifications are switched off for the app, the "Are you up?" question never appears. The alarm still rings again a minute later, and nothing explains why.

Evidence: wake/WakeCheckNotifier.kt:31-37 arms the 60 s deadline before the notification is posted (60). Nothing in app/src/main checks areNotificationsEnabled. See also wake/WakeCheckNotifier.kt:31-38, Permissions.kt:34, ui/main/AlarmEditScreen.kt:275-277, wake/WakeCheckNotifier.kt:55-60, ring/Notifications.kt:75-86, Notifications.kt:139.

Suggestion: If notifications or this channel are off, say so next to the wake-up check setting in the editor. Touches R-403 and R-130.

### E-77 Changing the clock by hand shifts a running nap, snooze or wake-up check
Severity: low · Size: small · Checked: read in the code · Decision: later

A 20-minute nap is stored as a time of day, not as a duration. Set the phone's clock an hour forward meanwhile and it rings at once; set it back and it rings an hour late. Time-zone changes are fine.

Evidence: ui/extras/ExtrasViewModel.kt:94-99 and domain/model/RingTransitions.kt store a wall-clock instant. scheduling/AlarmCoordinator.kt:80-84 re-arms it unchanged after TIME_SET, and scheduling/AlarmScheduler.kt:55 can only set alarm clocks by wall clock.

Suggestion: Store the elapsed-time end next to it and correct the instant when TIME_SET arrives. Phones set their clock automatically, so this can wait. Touches R-104 and R-501.

### E-78 Importing a file with more than 500 active alarms can crash the app and leave alarms unset
Severity: low · Size: small · Checked: read in the code and in Android 15's system code; the crash itself was not run · Decision: later

Android lets one app set about 500 alarms. A damaged or home-made backup file can hold more; the app saves them all, then fails while setting them, and the alarms after that point stay unset although the list shows them on.

Evidence: The import limit is only 2 MB (ui/extras/SettingsScreen.kt:163). ui/extras/ExtrasViewModel.kt:125-128 saves every alarm, then calls rescheduleAll, and catches only BackupException. scheduling/AlarmScheduler.kt:48-60 catches only SecurityException. Android's AlarmManagerService throws IllegalStateException "Maximum limit of concurrent alarms" when an app has too many. The loop in scheduling/AlarmCoordinator.kt:62-75 then stops before the mirror is written (:80-84), and the same happens on every later save. On app start the error is only logged (UltimateAlarmApp.kt:34-38).

Suggestion: Refuse a file with more than, say, 100 alarms with a clear message, and let one alarm that can't be set be logged and skipped rather than stop the loop (R-503, R-144).

### E-79 Failed tries are lost when the ring ends by emergency stop or snooze without a challenge
Severity: low · Size: small · Checked: read in code · Decision: later

"Failed tries" counts only challenges that were finished in the end. The hardest mornings, where someone gave up and used the emergency stop, count as zero failed tries.

Evidence: ring/RingingActivity.kt: complete() is the only caller of stats.challengeFinished; the paths onEscape and onSnoozeNoChallenge go straight to dismiss and snooze. data/StatsRecorder.kt:43-49 is the only place that stores failures.

Suggestion: Hand the failures so far to the recorder on every way a ring can end, or name the tile "failed tries in finished challenges" (R-502).

### E-80 Wake-ups before the first unlock are missing, and their check is written to an older day
Severity: low · Size: small · Checked: read in code; not run · Decision: later

If the phone restarted overnight, that morning is not counted in the statistics. The answer to "Are you up?" is then stored with the last earlier wake-up of the same alarm.

Evidence: ring/RingStatsPlan.kt:30-35 records nothing while the phone is locked after a restart. data/StatsRecorder.kt:52-59 (wakeCheck) takes the latest event of the alarm without looking at its date.

Suggestion: Attach the answer only to an event of the same ring or the last few hours, and keep a small note of the locked ring to add after unlocking (R-502, R-122).

### E-81 After a missed "Are you up?" all snoozes are available again
Severity: low · Size: small · Checked: read in the code · Decision: later

The check exists for people who fall back asleep. When it makes the alarm ring again, the snooze count starts from zero, so you can snooze the full number of times once more.

Evidence: domain/model/RingTransitions.kt:15 sets snoozeCount to 0 at the dismissal, and the ring after a missed check loads that alarm. SPEC R-403 says only that it "rings again with its challenge".

Suggestion: Decide and write down in R-403 whether the second ring may be snoozed. Suggested: no snooze after a missed check.

### E-82 An alarm set to no vibration still buzzes at the start
Severity: low · Size: small · Checked: read in the code; not tried · Decision: later

Every ring starts with the standard vibration until the alarm's settings have been read. An alarm with vibration None therefore buzzes briefly, and with any choice other than Standard the sound is cut and started again.

Evidence: RingingService.kt:105 always starts with VibrationPattern.STANDARD. Lines 122-125 stop and restart the whole player as soon as a different pattern is loaded. Starting before storage is read is intended (ADR-013); restarting the sound for a vibration change is not needed for that.

Suggestion: Change only the vibration and leave the sound running. To avoid the first buzz, keep the pattern in the copy that can be read at once (see the mirrored event). Touches R-404.

### E-83 Before the first unlock the screen says "backup challenge" but always gives Math
Severity: low · Size: small · Checked: read in the code; Math with this sentence seen in ringing-before-first-unlock.png · Decision: later

Someone who chose Phrase or Memory as the backup challenge still gets Math before the first unlock, although the screen says that the backup challenge is used.

Evidence: ring/RingingActivity.kt:126 and 131 use Math whenever the alarm is not loaded. ui/ringing/RingingScreen.kt:99-105 shows the text. The spec disagrees with itself: R-122 says Math, R-205 says the chosen backup challenge.

Suggestion: Say 'using Math' in this case, or store the backup challenge in the mirror. Make R-122 and R-205 agree.

### E-84 An alarm that nobody stops rings until the battery is empty
Severity: low · Size: small · Checked: read in the code and in SPEC; no decision found in the ADRs that were read · Decision: later

If the phone is left at home, the alarm rings at full volume without an end. That fits the rule that an alarm is never silent, but nowhere is it written that this is wanted.

Evidence: RingingService.kt:365-373 renews the rescue every 60 s for as long as the ring lasts, and volumeLoop (215-222) has no end. SPEC.md names no limit.

Suggestion: Write the choice into SPEC next to R-143: no limit, or for example pauses after an hour. No code change until that is decided.

### E-85 The wake-up check ignores the answer time stored with the alarm
Severity: low · Size: small · Checked: read in the code · Decision: later

Each alarm can store how long the person has to answer "Are you up?", but the app always uses 60 seconds. No screen offers this setting, so today only an edited backup file would show the difference.

Evidence: domain schedule/WakeUpCheck.kt:15-19 allows 10 to 600 seconds and backup/Backup.kt:53 carries it. wake/WakeCheckNotifier.kt:31 and 55 create a new WakeUpCheckPolicy() with the default instead of using the alarm's.

Suggestion: Remove the unused setting, or read it from the alarm. R-403 says 60 s, so removing it is simpler.

### E-86 The registered text is shown in full while the alarm rings
Severity: low · Size: small · Checked: read in the code and seen in a captured screen · Decision: later

The alarm screen shows exactly which words it wants. Someone in bed can type them on another device and scan that instead of going to the kitchen.

Evidence: ui/challenge/ScanChallenges.kt:206 prints the registered text. In this mode nothing is left out of the match (lines 176-179), and there is no check for screens as in Color Hunt on Hard.

Suggestion: On Hard, show only a hint, such as the first letters or a name the person gave the object (R-320, R-324).

### E-87 The ban on pasting a phrase can be walked around
Severity: low · Size: small · Checked: unit test · Decision: later

The app only checks how much longer the text gets. Pasting over text of the same length is accepted, and a refused paste simply does nothing, without a message.

Evidence: domain/challenge/PhraseChallenge.kt:87-90 compares only the two lengths, with a limit of 12 (line 107). In a test, replacing equally long junk with the whole sentence was accepted and solved the challenge. ui/challenge/ClassicChallenges.kt:64-67 drops a refused edit silently.

Suggestion: Count how many characters really changed in one edit, and show 'Please type it' when a paste is refused (R-361).

### E-88 Random can pick a challenge that can't run although others could
Severity: low · Size: small · Checked: read in the code · Decision: later

With Random, the app first picks a challenge and only then checks whether it works. Without camera access it can pick Color Hunt and switch to the backup, although Shake was also in the selection and would have worked.

Evidence: domain/challenge/ChallengeResolver.kt:30-32 picks first and substitutes afterwards (lines 35-46). R-201 says one is picked uniformly, and R-205 asks for the backup only if a requirement is not met.

Suggestion: Pick only among the challenges that can run now, and use the backup only if none can (R-201, R-205).

### E-89 If a snooze can't be saved, the alarm rings on without saying why
Severity: low · Size: small · Checked: read in the code · Decision: later

If the storage is full, tapping "Snooze" does nothing you can see: the alarm goes on ringing and the challenge starts over. That it does not go silent is right. But someone who just solved a challenge in order to snooze has to guess what happened.

Evidence: ring/RingingService.kt:253 catches the failed save, and :268 restarts the challenge and writes SNOOZE_NOT_ARMED to the log. No message goes to the screen, and ui/ringing/RingingScreen.kt has no text for this case.

Suggestion: Show one line on the ringing screen: "Snooze didn't work. Solve the challenge to stop the alarm." Touches R-400 and ADR-023.

### E-90 An older version installed over a newer one closes at every start
Severity: low · Size: small · Checked: unit test: a database with a higher version number opened by today's app · Decision: later

If someone goes back to an older version of the app after the database has changed, the app cannot read its alarms any more. It closes each time it is opened, and each alarm rings at most once more. The Play Store does not install older versions, so this mainly concerns testers who install files by hand.

Evidence: Test: version number of the database raised from 2 to 3, then rescheduleAll: IllegalStateException "A migration from 3 to 2 was required but not found". The ring already set and the mirror stayed as they were. The database is built without a rule for this case (di/AppModule.kt:32), and the list has no error handling (ui/main/MainViewModel.kt:29).

Suggestion: Catch this error at the start and show "These alarms were saved by a newer version. Please update the app." instead of closing. Do not delete the data. Mention it in docs/RELEASING.md. Touches R-144.

### E-91 A camera taken by another app for five seconds changes the challenge for the whole ring
Severity: low · Size: small · Checked: read in the code; which app wins the camera is from memory · Decision: later

If a video call or another camera app holds the camera when the alarm rings, Color Hunt and the scanning challenges give up at once or after five seconds and Math takes over. There is no way back to the camera for that ring, even when it is free again. Someone who wanted to be driven out of bed can then stay in it.

Evidence: domain challenge/CameraWatchdog.kt: stalled after 5 s without a picture or 10 failures in a row. ui/challenge/ColorHuntUi.kt:187-190 and 204-218 and ui/challenge/ScanChallenges.kt:96-111 then call toBackup. ui/challenge/ChallengeHost.kt:50-53 stores that in ring/RingingSession.kt:52-58, where nothing removes it. From memory, Android gives the camera to the app in front, so the call would normally lose it and this is rare. The missing explanation is already U-27.

Suggestion: Offer "Try the camera again" on the backup challenge, shown when CameraManager.AvailabilityCallback reports the camera as free. Touches R-205.

### E-92 Taking away the camera permission during a ring swaps the challenge for the backup, unrecorded
Severity: low · Size: small · Checked: read in the code; that Android ends the app when a permission is removed is from memory · Decision: later

Someone who knows the settings can take the camera permission away while the alarm rings. The app is ended, is silent for up to about 90 seconds and then rings again, now with Math instead of the walk to a colour. The history does not show that the challenge was swapped.

Evidence: core/Capabilities.kt:30-53 treats a missing permission as a missing camera, and ring/RingingActivity.kt:124-138 checks it when the screen opens. The ring itself returns through START_STICKY (ring/RingingService.kt:79) or the rescue (365-373), with the same history row. This is the rule of R-205, and the alarm is not lost; only the trace is missing. The emergency stop is still the shorter way (U-92).

Suggestion: Store in the history when the backup ran because a permission was missing, and say on the list the next day: "Camera permission is off, so Math was used." Keep R-205 as it is.

### E-93 An old ring ended by force stop can come back days later behind another alarm
Severity: low · Size: small · Checked: read in the code; not tried · Decision: later

If an alarm was ended by a force stop on Monday, it can ring again right after a different alarm on Thursday. That is meant to stop cheating, but nothing tells the person why a second alarm follows, and there is no age limit.

Evidence: ring/RingPlans.kt:97-100 (displaced) queues any interrupted ring of another alarm without looking at its age; used in ring/RingingService.kt:148. After a restart the same record is dropped once it is older than six hours (scheduling/AlarmCoordinator.kt:146-148). DECISIONS.md states the queueing after a force stop as wanted (ADR-027), but not that it has no limit. The next ring of the same alarm simply starts fresh.

Suggestion: Use the six-hour limit here too, and record the older ring as "stopped from outside" (E-58) instead of ringing it. If it is to stay, say on the screen "This alarm was stopped on Monday without its challenge". Touches ADR-027.

### E-94 Nobody has checked or written down where the alarm sounds with headphones or a speaker connected
Severity: low · Size: small · Checked: the missing check was read in the code; the behaviour of Android is from memory · Decision: later

With earbuds, a Bluetooth speaker or a car connected, Android probably plays the alarm on the phone and on the connected device at once. That would be right for earbuds in their case, but it may be very loud for someone who sleeps with them in. The app neither checks nor mentions it.

Evidence: ring/AlarmPlayer.kt has no output device check, and a search of app/src for AudioDeviceInfo and setPreferredDevice finds nothing. SPEC R-141 speaks only of the alarm volume. From memory: Android's audio policy adds the loudspeaker to the headset for alarm sounds, and casting carries only media, so the alarm stays on the phone. During a call this is different (E-30). An emulator has no Bluetooth headset, so this needs a phone.

Suggestion: Add a short check on a real phone to the release list: earbuds worn, earbuds in the case, wired headset, Bluetooth speaker. Write the result into R-141. Change code only if the loudspeaker stays silent in one of them.

### E-95 Before the first unlock after a restart, the alarm ignores its own vibration and volume settings
Severity: low · Size: medium · Checked: read in the code; not tried · Decision: later

After a restart and before the first unlock, every alarm vibrates in the standard pattern and rises over 30 seconds, whatever was chosen. An alarm set to no vibration vibrates, and one set to full volume at once starts quietly. This lasts for the whole ring, even if the phone is unlocked during it.

Evidence: scheduling/DirectBootStore.kt:11-18: the copy that can be read before unlock holds only id, time, kind and label. RingingService.kt:105 starts with VibrationPattern.STANDARD and line 119 does not load the alarm while locked, so volumePolicy keeps its 30 s default (62). The spec also lists the alarm sound and the backup challenge for this copy; both are missing. The sound makes no difference today, because no screen lets anyone choose one.

Suggestion: Add vibration, ramp and backup challenge to the mirrored event and use them for a locked ring, or change R-122 to what is really stored.

### E-96 The generated emergency tone ignores the quieter level during a challenge
Severity: low · Size: small · Checked: read in the code · Decision: no

If no sound file can be played, the app uses a generated beep. This beep is always at full volume, also at the start and while a challenge is being solved, and the app never tries a real sound again.

Evidence: ring/AlarmPlayer.kt:132 creates the tone at MAX_VOLUME. setVolume (149-152) changes only the MediaPlayer. loopTone (138-142) repeats until the ring ends.

Suggestion: Leave it: this is the last resort and errs on the loud side. Add one sentence to R-143 saying that the volume rules do not apply to it.

## 2b. Architecture

25 findings.

### A-01 A failure in the 3D would take the sound down with it
Severity: high · Size: large · Checked: read in the code; that a crash in a graphics driver silences the alarm for about 80 seconds was seen on Android 17 · Decision: do

Screen, sound and rescue logic run in one process. A crash in a 3D library or in the graphics driver therefore ends the alarm's sound as well, until the rescue alarm rings. No such crash is known today, because the app has no 3D. The new look would bring in the risk, and there is no plan yet for what to show when 3D can't start.

Evidence: app/src/main/AndroidManifest.xml has no android:process, so RingingActivity and RingingService share one process. They also share the state in memory (ring/RingingSession.kt:61-111), so they can't simply be separated. gradle/libs.versions.toml and app/build.gradle.kts contain no 3D library. The screenshot tests stop the clock (ADR-034) and cover only the challenges, so they would not notice a 3D failure on a phone.

Suggestion: Choose the least risky way first: digits rendered in advance as pictures and drawn by Compose, with no 3D engine in the ringing process. If a live engine is used all the same: plain text digits are always there underneath, 3D appears only after its first good frame, any error or a wait of more than about a second switches it off for this ring, and after a crash while ringing the next ring starts without 3D. Put this in a new ADR and test it by making 3D fail on purpose (R-143, R-144).

### A-02 A challenge does not report its progress to the ringing screen
Severity: medium · Size: medium · Checked: read in the code; searched for progress callbacks · Decision: do

The large clock is drawn by the ringing screen, while each challenge keeps its progress to itself. Digits that stand up as the challenge is solved have nothing to follow, and today's bar for a chain only moves when a whole step is done.

Evidence: ui/ringing/RingingScreen.kt:93 draws the time and :113 calls chain.overall(0f), always with zero. ui/challenge/ChallengeHost.kt:36-43 has only onInteract and onSuccess. The progress stays inside MathChallengeUi.kt:46, ClassicChallenges.kt:56 and :118, ScanChallenges.kt:166, MotionChallenges.kt:52 and ColorHuntUi.kt:288. domain/challenge/ChallengeState.kt:47-48 already computes overall progress from a step's own progress, and only its test uses that. See also ui/ringing/RingingScreen.kt:113, MotionChallenges.kt:87-89, ui/challenge/ScanChallenges.kt:271-280, ui/challenge/ColorHuntUi.kt:288-290.

Suggestion: Add onProgress(Float) to ChallengeHost and every challenge, keep the value in ChallengeRun, and feed chain.overall(progress) to both the bar and the new digits (R-200, observable progress).

### A-03 The rules for saving an alarm sit inside the screen code
Severity: medium · Size: medium · Checked: read in the code · Decision: do

What happens to skips, snoozes, empty choices and missing codes on saving is decided in the middle of the editor's drawing code. That makes these rules hard to test, and several mistakes above come from there.

Evidence: AlarmEditScreen.kt:108-141 (build) decides enabled, snooze, skip, the replacement Math, sunrise and the snooze rules. CLAUDE.md says logic belongs in :domain with unit tests. See also ui/main/MainViewModel.kt:39-46, docs/SPEC.md:45, MainViewModel.kt:51.

Suggestion: Create an AlarmDraft in :domain with the changes, a check that returns what is missing, and toAlarm(). The screen then only shows the draft. This also solves the lost changes when the phone turns.

### A-04 No automatic check for contrast or screen reader labels
Severity: medium · Size: medium · Checked: read the theme, SPEC R-207 and all tests that touch accessibility · Decision: do

The spec promises readable contrast and spoken labels on every control. Nothing measures either, and three new colour sets make it easy to ship text that sleepy eyes cannot read.

Evidence: SPEC.md:102 (R-207) promises TalkBack labels, 200 % font scale and WCAG AA. In ui/theme/Theme.kt the only support is the comment 'Colors chosen for WCAG AA contrast'. The three accessibility tests cover the 200 % controls (RingingScreenFontScaleTest), the notice (AccessibleAlternativeNoticeTest) and the choice of the alternative (AccessibleAlternativeTest in :domain). None computes a contrast or checks labels. See also RingingScreenFontScaleTest.kt:53-59.

Suggestion: Add a unit test that computes the contrast of every text and background pair in every colour set (at least 4.5:1, large text 3:1), and turn on the accessibility checks of Compose tests in the new screen tests.

### A-05 Camera, statistics, sunrise and widget colours are written outside the theme
Severity: medium · Size: medium · Checked: read in the code; searched all Kotlin and XML under app/src/main and app/src/debug · Decision: do

Most screens take their colours from the theme, but the camera screens, one statistics swatch, the sunrise screen, the widget and the launch window do not. With three colour sets to choose from, these places would keep their old colours.

Evidence: Marks and frames: ui/challenge/ColorHuntUi.kt:245 (black behind the camera), :340 (white swatch border), :355 (white aiming square), :359 (green 0xFF7CFFB2); ui/challenge/ScanPreview.kt:38 (black), :48 (green 0xFF7CFFB2 and 0xCCFFFFFF). Statistics: ui/stats/StatsScreen.kt:162 (grey 0xFF808080 when no colour was sampled). Sunrise: wake/SunriseActivity.kt:52 (ramp from domain/wake/Sunrise.kt:12-16) and :56 (0x88FFFFFF). Widget: surfaces/NextAlarmWidget.kt:32,36,42,45 (Glance default colours). Resources: app/src/main/res/values/colors.xml:2 (window), :3 and :4 (launcher icon), res/values/themes.xml:2-4, res/drawable/ic_launcher_foreground.xml:4, res/mipmap-anydpi-v26/ic_launcher.xml:3, res/drawable/ic_alarm.xml:3 (white, tinted by the system, fine). No notification sets an accent colour (ring/Notifications.kt, wake/WakeCheckNotifier.kt, wake/PreAlarmService.kt). Not a problem, because the colour is data: ColorHuntUi.kt:339 and StatsScreen.kt:163, and the hunt palette in domain/color/Palette.kt. The theme itself is ui/theme/Theme.kt:13-32.

Suggestion: Add named roles to the theme for camera backdrop, camera mark, match mark and swatch border, and use them in ColorHuntUi, ScanPreview and StatsScreen. Keep hunted and sampled colours exact (R-3xx Color Hunt), and add a test that fails on new Color(0x...) outside ui/theme.

### A-06 There is no place to store or pass on a chosen colour set
Severity: medium · Size: medium · Checked: read in the code and in docs/SPEC.md · Decision: do

The theme only knows light and dark, and the settings store only knows the bedtime reminder. A colour choice also has to be readable when the phone has restarted and is still locked, or the alarm screen would show the wrong set.

Evidence: ui/theme/Theme.kt:36-41 takes only `dark`. data/SettingsStore.kt keeps only the bedtime keys, in storage that is closed before the first unlock, offers no value a screen can observe, and lists its backup keys by hand (:27-32). RingingActivity and SunriseActivity can run before the first unlock (directBootAware in app/src/main/AndroidManifest.xml). ui/ringing/RingingTheme.kt:13-15 is always dark, so each set needs a light, a dark and a ringing version. docs/SPEC.md has no requirement for colour sets.

Suggestion: Add a requirement and an ADR first. Then store the choice in SettingsStore as an observable value with a copy in device-protected storage, pass it to UltimateAlarmTheme(set, dark), refresh the widget on change, and include it in the JSON backup (R-503).

### A-07 The theme has colours only; sizes and corners are written per screen
Severity: medium · Size: medium · Checked: read in the code; searched for text sizes and corner shapes · Decision: do

Text sizes and rounded corners are typed into each screen. A new font and new shapes would have to be applied by hand in about 25 places.

Evidence: ui/theme/Theme.kt:40 passes only a colour scheme. Text sizes: ui/ringing/RingingScreen.kt:93,260; ui/main/AlarmListScreen.kt:132; ui/challenge/MathChallengeUi.kt:49,59,100,114; ClassicChallenges.kt:59,86; ColorHuntUi.kt:235,258,307; ScanChallenges.kt:205,276; MotionChallenges.kt:58,174,221; surfaces/NextAlarmWidget.kt:42,45. Corners: ColorHuntUi.kt:244,339,340; ScanPreview.kt:37; ClassicChallenges.kt:132. (Paths under app/src/main/kotlin/com/ultimatealarm/app.)

Suggestion: Add typography and shapes to UltimateAlarmTheme, with named styles for clock, challenge prompt and key, and replace the fixed values with them.

### A-08 The editor keeps about twenty values inside the drawing code
Severity: medium · Size: medium · Checked: read in the code · Decision: do

Every field of the editor is a separate value inside one long function. A redesigned editor, for example in sections or steps, cannot share or test that state, and nothing can tell whether there are unsaved changes.

Evidence: ui/main/AlarmEditScreen.kt:70-106 creates the time picker state and about twenty remembered values; build() at :108-141 collects them again. No editor view model exists; MainActivity.kt:116-134 loads the alarm.

Suggestion: Add an EditViewModel with one AlarmDraft value stored in SavedStateHandle, and pass the draft and one change callback to the screen. Do this before redrawing the editor.

### A-09 Clock, camera and sensors are created inside the screens
Severity: medium · Size: medium · Checked: read in the code; searched for clock calls and constructors · Decision: do

Screens ask the system for the time and open the camera and sensors themselves. Tests cannot supply a fixed time or a recorded movement, although the spec promises that.

Evidence: docs/SPEC.md:47-48 says camera, sensors, audio, alarm manager and clock sit behind interfaces so that tests can feed recordings. That is fully true only for the alarm manager (scheduling/AlarmScheduler.kt:13). Sound is covered in part (AlarmOutputChain.Output in :domain, used by ring/AlarmPlayer.kt:71-73), and the clock from di/AppModule.kt:56 reaches only the coordinator. FrameScanner and MotionListener are callbacks and do not replace the camera or the sensors. ui/challenge/MotionChallenges.kt:86 and :201 create MotionSensors, ColorHuntUi.kt:170 creates ColorCamera, ScanChallenges.kt:81 creates ScanCamera, ring/RingingActivity.kt:103 creates AlarmPlayer. Direct clock calls remain in RingingScreen.kt:74,78,93, AlarmListScreen.kt:67,71, MainViewModel.kt:50,58, ExtrasViewModel.kt:57,95,117,158 and ColorHuntUi.kt:110,161,200.

Suggestion: Pass a Clock and small camera and sensor interfaces to the screens through the existing LocalChallengeServices or view models, with fakes in tests.

### A-10 Camera, rules and drawing are mixed in single large functions
Severity: medium · Size: large · Checked: read in the code and in the test folders · Decision: do

The Color Hunt, text scan, code scan, activity and shake screens start the camera or sensors, apply the rules and draw the picture in one function. Redrawing them means touching code that decides whether the alarm stops, and they cannot be shown in a test picture without a camera.

Evidence: ui/challenge/ColorHuntUi.kt:123-314 holds engine, camera, watchdog, torch, statistics and layout. The same pattern is in ScanChallenges.kt:149-226 (OCR) and :230-281 (code), and MotionChallenges.kt:75-186 (activity) and :190-225 (shake). app/src/test/screenshots holds only math, math_dark, math_font200, phrase, phrase_font200 and memory.

Suggestion: Before the redesign, split each into a state holder that owns the device and rules, and a drawing function that takes plain values. Then add screenshot tests for the drawing functions.

### A-11 The redesign needs preparation in a fixed order
Severity: medium · Size: large · Checked: follows from the points above and from reading every screen · Decision: do

Rebuilding every screen touches the theme, the navigation, seven screens and dialogs, eight challenges, the sunrise, the widget and their texts. Done in the wrong order, each screen would be changed twice and mistakes would not be noticed.

Evidence: Theme without font, shapes or set: ui/theme/Theme.kt:36-41. No picture tests for most screens: app/src/test/screenshots has six files, all of math, phrase and memory. Drawing mixed with rules: ui/challenge/ColorHuntUi.kt:123-314. Editor state in the screen: ui/main/AlarmEditScreen.kt:70-106. app/src/main/baseline-prof.txt lists packages by name, so new packages must be added, and HardcodedTextTest limits inline texts to 95.

Suggestion: Work in this order, one pull request each: picture tests of today's screens; theme with roles, font, shapes and the stored set; shared components; editor view model; challenges split into state and drawing, with progress passed up; then redraw one screen at a time, starting with the list. Add the order to docs/ROADMAP.md.

### A-12 The list cannot tell "still loading" from "no alarms"
Severity: low · Size: small · Checked: read in the code; how long it is visible was not measured · Decision: do

Until the alarms are read, the list treats them as an empty list. It can briefly say "No alarms yet" to someone who has alarms, and a larger empty-state picture would make that flash more visible.

Evidence: ui/main/MainViewModel.kt:28-33 starts with emptyList(). ui/main/AlarmListScreen.kt:104-106 shows the text whenever the list is empty. See also [motion-cold-start-light](pictures/motion-cold-start-light.png).

Suggestion: Start with null for "loading" and show the empty state only for a list that was really read.

### A-13 The widget uses the phone's colours and leaves a library unused
Severity: low · Size: small · Checked: read in the code; searched for uses of the library · Decision: do

The home-screen widget takes default colours instead of the app's. It would not follow the chosen colour set.

Evidence: surfaces/NextAlarmWidget.kt:32 calls GlanceTheme without colours. app/build.gradle.kts:157 includes glance-material3, which can pass the app's colours, but nothing in app/src uses it. See also surfaces/NextAlarmWidget.kt:32-45, [widget-dark](pictures/widget-dark.png), [list-light](pictures/list-light.png).

Suggestion: Pass ColorProviders built from the chosen set to GlanceTheme and refresh the widget when the set changes. If following the phone is preferred, write that in an ADR and remove the library.

### A-14 Challenges reach into the global ringing state
Severity: low · Size: small · Checked: read in the code · Decision: do

The challenge screens fetch the running alarm from a global object although the ringing screen already has it. That makes them harder to show in a test, and the ringing and screen packages depend on each other in a circle.

Evidence: ui/challenge/ChallengeHost.kt:47 and ColorHuntUi.kt:105 call RingingSession.currentRun(); RingingScreen receives `run` (ring/RingingActivity.kt:146-148). ring/RingingActivity.kt and ring/StatsChallengeServices.kt import from ui, while ui/ringing and ui/challenge import from ring.

Suggestion: Pass ChallengeRun from RingingScreen to ChallengeHost and ColorHuntUi, and move ChallengeRun and ChallengeServices to a package that both sides may use.

### A-15 The ringing screen works with a snapshot of the alarm
Severity: low · Size: small · Checked: read in the code · Decision: do

The ringing screen is given the alarm's state once and never again. If storage is very slow and the alarm arrives late, its name and settings do not appear. This should be rare.

Evidence: ring/RingingActivity.kt:117-121 waits at most 2.5 s (LOAD_WAIT_MS, RingingActivity.kt:210), takes one value, and :147 passes it on as `state = s`. ring/RingingService.kt stops loading the alarm after 2 s (:211, :408), but then writes the history entry, which has no time limit, before it publishes the alarm at :129. The alarm can therefore arrive after the screen has stopped waiting.

Suggestion: Collect RingingSession.state inside setContent and pass the current value. Keep the resolved challenge plan fixed for the ring, as today (R-201).

### A-16 An alarm that no longer exists opens as a new one
Severity: low · Size: small · Checked: read in the code; not tried · Decision: do

The editor shows nothing while it loads. If the alarm was deleted in the meantime, it opens as "New alarm" with default values instead of returning to the list.

Evidence: MainActivity.kt:120-128: a missing alarm gives null, and null is also the value for a new alarm (AlarmEditScreen.kt:67-69).

Suggestion: Close the editor when a requested id is not found, and keep null for new alarms only.

### A-17 The sunrise screen is drawn outside the app's theme
Severity: low · Size: small · Checked: read in the code · Decision: do

The sunrise screen is the only full screen of the app without the app's theme. A new font or text style would not reach it.

Evidence: wake/SunriseActivity.kt:40-57 calls setContent without UltimateAlarmTheme or RingingTheme; the text colour is fixed at :56. The colour ramp is in domain/wake/Sunrise.kt:10-17.

Suggestion: Wrap it in the ringing theme and take the text style from there. Keep the red to warm white ramp the same for all sets (R-402).

### A-18 Small leftovers in the screen code
Severity: low · Size: small · Checked: read in the code · Decision: do

A few lines do nothing any more. They mislead whoever rebuilds these screens.

Evidence: Under app/src/main/kotlin/com/ultimatealarm/app: ui/main/PermissionsScreen.kt:52 and :137 (`extra` is never used), ring/RingingActivity.kt:206 (a service is fetched and dropped), ui/challenge/MathChallengeUi.kt:44 and :109 (`tick` is written, never read), ui/main/AlarmEditScreen.kt:59 (comment describes parameters that no longer exist).

Suggestion: Remove them in one small clean-up before the redesign.

### A-19 The common challenge contract in the spec does not exist
Severity: low · Size: medium · Checked: read in the code; searched :domain and :app for interfaces · Decision: do

The spec describes one contract that every challenge follows, with start, observable progress and a clear end. In the code each challenge is its own class with its own way of working, so each screen is wired by hand.

Evidence: docs/SPEC.md:95 (R-200). A search for `interface` in domain/src/main finds no Challenge type; the only shared parts are ChallengeState (domain/.../challenge/ChallengeState.kt:7) and accessibleAlternative() (AccessibleAlternative.kt:26). ChallengeHost.kt:67-106 has one hand-written branch per type. Screens read plain changeable objects, which Compose cannot observe.

Suggestion: Add a small Challenge interface in :domain that exposes ChallengeState as a StateFlow, and move the challenges to it one at a time. Otherwise correct R-200 to what was built.

### A-20 Screens repeat the same building blocks
Severity: low · Size: medium · Checked: read in the code · Decision: do

The top bar with a back arrow, the row with a switch, the colour swatch and the line under a challenge are each written more than once. A redesign would have to change every copy and keep them alike.

Evidence: Top bar and scrolling page: ui/main/AlarmEditScreen.kt:143-160, ui/extras/SettingsScreen.kt:97-115, ui/stats/StatsScreen.kt:57-74, ui/main/PermissionsScreen.kt:70-91. Switch row: AlarmEditScreen.kt:299 and SettingsScreen.kt:117-120. Swatch: ui/challenge/ColorHuntUi.kt:332-340 and StatsScreen.kt:161-163. Status line: ui/challenge/ClassicChallenges.kt:163 and MathChallengeUi.kt:62-76.

Suggestion: Create a ui/components package with page frame, switch row, choice row, swatch and status line, and move the screens onto it before restyling.

### A-21 One view model serves statistics, nap, bedtime and backup
Severity: low · Size: medium · Checked: read in the code · Decision: do

Three different screens share one class, and the settings screen reads and writes backup files itself. A change for one screen can affect the others.

Evidence: ui/extras/ExtrasViewModel.kt:43-53 takes five dependencies and covers R-500 to R-503. ui/stats/StatsScreen.kt imports it from ui/extras. ui/extras/SettingsScreen.kt:57-96 opens the files in the screen.

Suggestion: Split it into StatsViewModel, NapViewModel and SettingsViewModel, and move file reading and writing into a small backup class.

### A-22 Statistics store the planned challenge, not the one that was solved
Severity: low · Size: small · Checked: read in the code; searched for every use of the field · Decision: later

When a challenge is swapped during the ring, for example because the camera fails, the history still records the original one. The app does not show this field yet, so nobody sees the mistake today.

Evidence: ring/RingingActivity.kt:151-153 stores the types from the resolved plan. ui/challenge/ChallengeHost.kt:48-57 swaps to the backup or the accessible alternative later, without changing that plan. The field is written in data/StatsRecorder.kt:48 and defined in data/AlarmEntity.kt:48; no screen reads it.

Suggestion: Record the type that was actually solved in ChallengeRun and store that. Do it before the new statistics screen shows challenge names (R-502).

### A-23 Some background parts build their own helpers instead of using injection
Severity: low · Size: small · Checked: read in the code; the lock was checked, so no data is at risk · Decision: later

A few receivers and the widget create the alarm store and scheduler themselves, although the app has one place for that. It does no harm today but makes these parts harder to test.

Evidence: wake/WakeCheckNotifier.kt:32,34,80,82, surfaces/NextAlarmSurfaces.kt:32, scheduling/AlarmReceiver.kt:94,96. ring/RingingActivity.kt also creates EscapePolicy (:48) and StatsChallengeServices (:49). The store's lock is shared by the whole process (scheduling/DirectBootStore.kt:45-50,153).

Suggestion: Pass the store and scheduler in as parameters with the current values as defaults. Leave AlarmReceiver's emergency path independent of injection.

### A-24 Challenge messages are English sentences in the rules module
Severity: low · Size: medium · Checked: read in the code · Decision: later

Several messages shown during a challenge are written in the module that holds the rules. That module cannot use Android's text files, so these messages cannot be translated or reworded with the rest.

Evidence: domain/challenge/ChallengeState.kt:10,18,21 carries `message` as text. Color Hunt hints (ColorHuntText) and word rules (WordHunt rule.describe()) do the same. HardcodedTextTest counts texts in the app only.

Suggestion: Return a reason code with its numbers from :domain and turn it into text in the app. Plan it with the string work in docs/STRINGS.md.

### A-25 Rules about when an alarm rings live outside :domain
Severity: low · Size: medium · Checked: read in the code · Decision: later

What to ring after a restart, what to keep, what to drop and what rings next are decided in the Android part of the app, although the project's own rule puts such decisions in :domain, where at least 90 % must be tested. So a change here is not held to that limit.

Evidence: missedRings, mirrorRearm, consumeFired, retainedOneOffs, ringingAfterBoot and nextRinging in scheduling/AlarmEventKind.kt:43-149; enqueueRing and nextQueuedRing in scheduling/DirectBootStore.kt:158-170; scheduling/PendingDismiss.kt; ring/RingPlans.kt. All are plain Kotlin without Android imports. docs/SPEC.md section 2: "Everything that decides whether or when something happens lives in :domain"; section 10 point 2 and R-601 ask for at least 90 % line coverage there only.

Suggestion: Move these functions and their data classes to domain/schedule together with their tests, best along with the change for E-13.

## 2c. Tests, build, speed and privacy

54 findings.

### Q-01 Most screens are never opened by any test
Severity: high · Size: large · Checked: listed every screen function in the app and searched for its name in all unit and instrumented tests · Decision: do

The alarm list, the editor, settings, statistics, permissions, nap, scan registration and four of the eight challenges are never shown in a test. A rebuilt screen could crash on opening or lose a button and nothing would report it.

Evidence: No test file names AlarmListScreen, AlarmEditScreen, SettingsScreen, StatsScreen, PermissionsScreen, NapDialog, ScanRegistrationDialog, OcrUi, CodeUi, ActivityUi, ShakeUi or ScanControls. MainViewModel and ExtrasViewModel have no tests either, nor does the navigation in MainActivity.kt:56. MainActivityRingRouteTest starts MainActivity only for the hand-over to the ringing screen.

Suggestion: Split each screen into a part that takes plain state and callbacks and a thin part that gets the view model. Then add for each one: a test that it opens with empty and with full data, a test of its main action, and a picture (Q-07). Write these as part of the rebuild, screen by screen.

### Q-02 The checks cannot tell a silent alarm from a loud one
Severity: high · Size: small · Checked: read RingingService.startRinging, AlarmPlayer, the emulator script and the instrumented ring tests · Decision: do

The tests call an alarm successful as soon as the app notes that ringing began. That note is written even when no sound could be started, so a change that made alarms silent would pass every check.

Evidence: RingingService.kt:104-112 catches a failing p.start, logs PLAYER_START_FAIL, then still begins the session and logs RING_START. The script waits only for RING_START (scripts/emulator-e2e.sh:104, 115, 167, 174, 178) and the instrumented tests only for RingingSession.isRinging (AlarmFiresTest.kt:107, 120, 134, 144, 160). AlarmPlayer already logs `PLAYER_START source=...` and keeps activeSource 'for logs and tests' (ring/AlarmPlayer.kt:37-39), but a search for PLAYER_START and activeSource in scripts/ and app/src/androidTest finds nothing. AlarmOutputChainTest covers the order of the fallbacks, not the Android player. How it was checked: searched scripts and tests for any check of the player.

Suggestion: In emulator-e2e.sh, after each RING_START also require a new `PLAYER_START source=` line and an active player with USAGE_ALARM in `dumpsys audio`. Add one test with an unreadable sound URI that must end at the system or bundled sound (R-141, R-143).

### Q-03 A database change without a new version number goes unnoticed
Severity: high · Size: small · Checked: added a column to the alarms table in a throwaway copy without raising the version and ran the code generator · Decision: do

If a new alarm setting is added to the database and the version number is forgotten, all checks can stay green, but phones that update would crash when the app opens its data. Alarms could not be read until a fix is released.

Evidence: Experiment: a new column in data/AlarmEntity.kt with the version left at 2, then `:app:kspDebugKotlin`: build successful, and app/schemas/com.ultimatealarm.app.data.AppDatabase/2.json was rewritten with a new identityHash. Nothing in .github/workflows/ci.yml compares app/schemas with git. MigrationTest.kt:20-27 migrates 1 to 2 and validates against that rewritten file. The database is built without a fallback (di/AppModule.kt:32), so Room's identity check throws on a phone with the old version 2. How it was checked: read the migration test, the database setup and the CI workflow.

Suggestion: Add a CI step after the build: `git diff --exit-code app/schemas`, with a message to raise the version and add a migration. Once 1.0 is out, never change a released schema file (R-503).

### Q-04 No test stops, snoozes or escapes an alarm through the screen
Severity: high · Size: medium · Checked: read all 11 instrumented test files, the app unit tests and the emulator script · Decision: do

Every automatic test ends a ringing alarm with a hidden test command, never by solving the challenge. If a rebuilt screen no longer stopped the alarm after the right answer, stopped it after a wrong one, or lost the snooze or emergency button, all checks would still be green.

Evidence: A search for performClick, performTouchInput and performTextInput in app/src/test and app/src/androidTest finds nothing. Rings end with RingingService.dismiss(context, DismissReason.TEST) (AlarmFiresTest.kt:110, 123, 147, 161, 375; RingFallbackTest.kt:137) and in the script with `ctl stop` (scripts/emulator-e2e.sh:33, DebugControlReceiver.kt:80). The untested chain is ChallengeHost success -> chain.advance() -> onChainComplete (ui/ringing/RingingScreen.kt:125-131) -> complete() -> dismiss or snooze (ring/RingingActivity.kt:151-155, 175-193). RingingScreenFontScaleTest passes empty lambdas for these callbacks. How it was checked: searched every test for clicks, touches and text input: none. Read the wiring in RingingScreen and RingingActivity.

Suggestion: Before the rebuild, add Compose behaviour tests for RingingScreen: wrong answer never calls onChainComplete, right answer calls it once, a chain needs every step, snooze with and without challenge, and the emergency stop by holding and by time. Add one emulator test that solves Math in the real RingingActivity and checks that the ring ends with reason CHALLENGE (R-400, ADR-007 and ADR-031 need the amendment in Q-30).

### Q-05 Nothing checks that saving an alarm keeps every setting
Severity: high · Size: medium · Checked: read AlarmEditScreen from loading to build() and searched for tests of it · Decision: do

The editor copies about twenty settings into the screen and back when you tap Save. If one is forgotten in the rebuild, a change to it would silently be lost, or the saved value would be overwritten with a default, for example for the wake-up check or the vibration.

Evidence: ui/main/AlarmEditScreen.kt:70-106 loads the settings one by one, and build() at 108-141 writes them back with base.copy(...). A field left out of build() keeps its old value, so the user's change is lost; a field loaded with a default overwrites the saved one. build() is a local function inside the screen, so no unit test can call it. No test names AlarmEditScreen.

Suggestion: Move the fields and build() into an AlarmDraft class in :domain and test there that an alarm with no default values comes back unchanged except for the documented resets (enabled, skip, snooze count).

### Q-06 "Nothing is ever uploaded" isn't quite true: Android backs up the alarms
Severity: medium · Size: small · Checked: read in the code · Decision: do

The first sentence of the app promises that nothing is ever uploaded, and the settings say that nothing leaves the device. But Android's automatic backup may copy the alarms, history and settings to the user's Google account. The privacy policy says so; the app doesn't.

Evidence: ui/main/PermissionsScreen.kt:92 "Nothing is ever uploaded: the app has no internet access." ui/extras/SettingsScreen.kt:135-136 "Nothing leaves the device unless you move the file." AndroidManifest.xml has allowBackup="true", and res/xml/data_extraction_rules.xml includes the whole database (alarms, wake-up history, colour history) and the settings under cloud-backup. PRIVACY.md (the paragraph "Backups") and docs/PLAY_POLICY.md mention the backup, but only for "alarms and settings", not for the history.

Suggestion: Write what holds: "The app has no internet access. Your phone's own backup may include your alarms and history." Correct both screens, and add the history to PRIVACY.md and docs/PLAY_POLICY.md (R-004, R-503).

### Q-07 Screenshots cover three challenges and none of the real screens
Severity: medium · Size: medium · Checked: read ChallengeScreenshotTest, listed the reference pictures and compared the wrapper with the one used by the ringing screen · Decision: do

Six pictures guard the look of Math, Type a phrase and Memory, and only the moment they open. The list, the editor, the ringing screen itself, small phones, sideways and error states have no picture, so visual mistakes in a rebuild must be found by eye.

Evidence: app/src/test/screenshots holds math, math_dark, math_font200, phrase, phrase_font200 and memory. shoot() wraps the content in UltimateAlarmTheme and its own Surface instead of RingingTheme, takes light mode unless told otherwise, and stops the clock at the first frame (ChallengeScreenshotTest.kt:71-88). The ringing screen is always dark.

Suggestion: For the rebuild, record each screen in its real theme for all three colour sets, plus key states (wrong answer, nearly done, done, 200 % font, 320 dp wide, sideways). Use mainClock.advanceTimeBy for later moments (ADR-031, ADR-034).

### Q-08 Color Hunt redraws its whole screen for every camera picture
Severity: medium · Size: small · Checked: read in the code; not measured on a phone · Decision: do

For every picture the camera delivers, the app redraws the Color Hunt screen and looks up the nearest colour name, even when nobody uses the spoken description. That costs battery and can make a slow phone stutter while the alarm rings.

Evidence: ui/challenge/ColorHuntUi.kt:172-177 sets the reading state per frame; it is read directly in the composable body at :251, :255, :286, :291 and :305. :255 runs Palette.nearest on the main thread for each update, whatever `accessible` is; domain/color/Palette.kt:83-86 converts every palette colour to Lab again and computes CIEDE2000 for each. :286 takes the engine lock on the main thread, which the camera thread also holds during onFrame (:171). camera/ColorCamera.kt:79 allocates a new 320x240 array per frame (307,200 bytes, about 9 MB a second at 30 pictures a second); the comment there explains why it is not reused.

Suggestion: Grade every frame but publish to the screen at most about 10 times a second, read the state in small child composables, cache the palette's Lab values, and work out the nearest name only for the spoken text (R-301, R-207).

### Q-09 The privacy texts leave out most of what the backup copies
Severity: medium · Size: small · Checked: compared the three documents with the backup rules and the database · Decision: do

The privacy policy and store texts say Google's backup may copy your alarms and settings. It copies the whole database, including your wake-up history, every Color Hunt result, and the text and code you registered.

Evidence: PRIVACY.md:23-25, docs/PLAY_POLICY.md:35-36 and docs/STORE.md:110-111 say "alarms and settings". app/src/main/res/xml/backup_rules.xml:4 and data_extraction_rules.xml include all of ultimate-alarm.db; data/AppDatabase.kt:8 has AlarmEntity, WakeEventEntity and ColorHistoryEntity, and data/AlarmEntity.kt:30-32 holds registeredText and registeredCode. docs/STORE.md:104 also says uninstalling deletes everything stored on the device, without saying that a backup can bring it back.

Suggestion: Name the history, colour results and registered text and code in all three texts, and add that a restore can bring them back after uninstalling (R-503).

### Q-10 The Play texts say the sound service runs only while an alarm rings, but the pre-alarm uses one too
Severity: medium · Size: small · Checked: compared the documents with the code and the built manifest · Decision: do

The explanation written for Google leaves out a second background sound service: the gentle pre-alarm, which plays for up to a minute before the alarm. A declaration that doesn't match the app can hold up the store review.

Evidence: docs/PLAY_POLICY.md:28-30 "The service runs only while an alarm rings" and docs/STORE.md:90 "only while an alarm rings". wake/PreAlarmService.kt:58-59 starts in the foreground with type mediaPlayback and plays for DURATION_MS = 60 s (:81, :117), minutes before the alarm. The release APK's manifest lists both .ring.RingingService and .wake.PreAlarmService.

Suggestion: Add the pre-alarm (gentle sound, at most 60 seconds, only if switched on) to both texts (R-401, ADR-004).

### Q-11 The code that ships is never run by a check
Severity: medium · Size: small · Checked: read the build types, ADR-020 and the build log of a full local check, and looked at the mapping file of the release build · Decision: do

The project has a special build that should catch problems caused by shrinking the app for release. Because of one setting, that build skips renaming and optimising, so the version users get is first run by users.

Evidence: app/build.gradle.kts:56-63 says the r8Test build makes shrinking and obfuscation bugs 'fail CI, not users', but sets isDebuggable = true. The build itself warns: "BuildType 'r8Test' is both debuggable and has 'isMinifyEnabled' set to true. All code optimizations and obfuscation are disabled for debuggable builds." The real release is renamed (app/build/outputs/mapping/release/mapping.txt maps classes to names such as `ll` and `fi4`). ADR-020 (docs/DECISIONS.md:166-171) makes the same promise.

Suggestion: Make r8Test not debuggable and read the log from logcat (LocalLog also writes there) or with `su 0` on images that allow it, then correct ADR-020. Treat that build warning as an error in CI.

### Q-12 The black-text test does not look at the ringing screen
Severity: medium · Size: small · Checked: read the test, RingingActivity and the screenshot wrapper. Earlier the fix was undone in a copy and the test still passed · Decision: do

Texts on the ringing screen were once black on black. The test meant to prevent this checks only the theme on its own, so if the ringing screen stopped using that theme the text would be unreadable again and the test would stay green.

Evidence: RingingThemeTest.kt:27-34 composes only RingingTheme with an empty body. The real use is ring/RingingActivity.kt:139-140. ChallengeScreenshotTest.kt:83 adds its own UltimateAlarmTheme and Surface. docs/ROADMAP.md:177-180 says the test pins the fix.

Suggestion: Test what the user sees: compose the same function that RingingActivity uses (move theme and screen into one RingingRoot) and take a picture of the Math problem in it. Correct the ROADMAP line.

### Q-13 Ringing before the first unlock is only simulated
Severity: medium · Size: small · Checked: read step 4 of the emulator script and searched scripts and workflows for a screen lock · Decision: do

An alarm must also ring when the phone restarted at night and nobody has entered the PIN yet. The automatic restart test uses a phone without a PIN, so this case is never really run.

Evidence: scripts/emulator-e2e.sh:145-169 reboots without setting a PIN and accepts either boot message (158, 164-165). RING_START logs `locked=` (RingingService.kt:112), but the script does not look at it. R-122 in docs/SPEC.md:71.

Suggestion: Add a step that sets a PIN, arms an alarm, reboots, does not unlock, and requires RING_START with locked=true; then removes the PIN (R-122).

### Q-14 The end-to-end run never checks that the ringing screen appears
Severity: medium · Size: small · Checked: read emulator-e2e.sh and the tests that start the ringing screen · Decision: do

The full run on emulators listens only for the note that ringing began. If the challenge no longer came up over the lock screen, the alarm would ring with no visible way to stop it and the run would pass.

Evidence: Every pass condition in scripts/emulator-e2e.sh is a RING_START, schedule or boot line in the log (104, 115, 165-167, 174-178). MainActivityRingRouteTest checks that the ringing screen is reached from the app's main screen, not that a firing alarm opens it.

Suggestion: After RING_START, wait until `dumpsys activity activities` shows RingingActivity as resumed, with the screen off and locked before the alarm (R-140, R-145).

### Q-15 A release does not wait for the other checks
Severity: medium · Size: small · Checked: read release.yml, ci.yml, emulator.yml and RELEASING.md · Decision: do

When a version is tagged, building the release and running the tests on emulators start at the same time. A version whose emulator tests fail is still published on GitHub.

Evidence: All three workflows start on tags v* (release.yml:5, ci.yml:7, emulator.yml:7) and none waits for another. The release job runs neither the screenshot check, lint, detektDebug nor emulator tests (release.yml:70), and `attach` needs only `release` (release.yml:96-113). docs/RELEASING.md:131 asks a person to make sure main is green.

Suggestion: Call the CI and emulator workflows from release.yml (workflow_call) and let `attach` need them, or refuse a tag whose commit has no green runs on main (R-603, ADR-022).

### Q-16 Test builds replace the real app and its alarms
Severity: medium · Size: small · Checked: read the build types, the signing settings and the CI upload of the debug APK · Decision: do

The test version uses the same identity as the app from the store. Someone who wants to try a test build on their own phone must first uninstall the real app and loses all alarms.

Evidence: app/build.gradle.kts:22 sets one applicationId and no build type adds a suffix. ci.yml:73-78 offers app-debug.apk, signed with a key made fresh on each runner, so two CI builds do not install over each other either. RestoreRearmTest.kt:47 works on the app's real database, so running the device tests on a phone in use touches real data. How it was checked: the install conflict follows from Android's signing rule and was not tried here.

Suggestion: Add applicationIdSuffix ".debug" and an own app name for debug and r8Test; adapt the package name in the scripts and DEMO.md. Note in the README never to run device tests on a phone whose alarms matter.

### Q-17 On the Android 8.0 test emulator, Android's own System UI crashes when the ringing screen opens, and nobody has checked an ordinary Android 8 phone
Severity: medium · Size: small · Checked: read in the project's own decision record. Cause and effect on a phone with a navigation bar are unknown · Decision: do

The project's notes say that on the Android 8.0 emulator without a navigation bar, the part of Android that draws the status bar crashes when the ringing screen opens, and its error window covers the app. The test works around it by closing the window. If this also happens on real Android 8 phones, a half-asleep person sees an error message on top of the challenge.

Evidence: docs/DECISIONS.md, ADR-033, last paragraph: "there System UI crashes when the ringing screen opens in an earlier test; its error dialog hid the picture". The workaround is in CameraPreviewBoundsTest, which closes system dialogs first. No entry in the roadmap follows it up.

Suggestion: Reproduce it once on Android 8.0 with a navigation bar. If it happens there, find which window setting of the ringing screen triggers it and avoid it on that version. If not, write in ADR-033 that only emulators without a navigation bar are affected.

### Q-18 The store text does not say which ways out no app can close
Severity: medium · Size: small · Checked: read in the texts and the code; the effect of each way out is partly read in Android 15's code and partly from memory · Decision: do

The store text promises that the app will not let you turn the alarm off from bed. In truth force stop, uninstalling and clearing the app's data end it for good, switching the phone off ends it until the next start, and a Do Not Disturb mode that blocks alarms mutes it. People who buy the app for that promise should read this before, not find out in a bad review.

Evidence: docs/STORE.md:24 "An alarm you can only stop by getting up", :30 "won't let you turn it off from bed", :49 "If the app is killed while ringing, it rings again" (true for a crash or for "Stop" among the active apps, not for a force stop). README.md:3 "you can only dismiss by completing real-world challenges". docs/PLAY_POLICY.md does not mention it. No text names force stop, uninstalling or switching off as a way out; STORE.md:104 mentions uninstalling only as a way to delete data. After switching off, the alarm rings again at the next start if less than six hours have passed (scheduling/AlarmCoordinator.kt:126-156).

Suggestion: Add one honest sentence to docs/STORE.md and README.md, for example: "Android always lets you force-stop or uninstall an app, and no alarm app can prevent that. If you switch the phone off, the alarm rings again when it starts." Change line 49 to "If the app crashes while ringing". Note the list as a known limit next to R-206.

### Q-19 3D that never rests would draw about 60 times as much as the ringing screen does now
Severity: medium · Size: medium · Checked: read in the code and calculated; frames measured on Android 17 (emulator); battery use not measured · Decision: do

Today the ringing screen draws only when something changes, mostly once a second for the countdown. It stays on for as long as the alarm rings, and an alarm nobody stops has no end. 3D that moves all the time would work the graphics chip throughout, make the phone warm and take battery and computing time from the camera and the recognition of text.

Evidence: The countdown changes once a second (ui/ringing/RingingScreen.kt:75-81), so 15 minutes are about 900 pictures; at 60 a second it would be 54,000. Measured on the release build: one test ring with three sums solved drew 130 frames in all, 10.77 % late (0.77 % by Android's older count), slowest 1 % at 19 ms, with 16.7 ms available per frame at 60 Hz. ring/RingingActivity.kt:204 keeps the screen on, and no limit exists. Color Hunt already rebuilds its texts for every camera picture, on the main thread (ui/challenge/ColorHuntUi.kt:170-178, 219, 251-287).

Suggestion: Set rules for the 3D before it is built: it draws only while a digit is moving, at most about a second after each step, and rests as a still picture otherwise; no endless idle movement; none while a camera challenge is on the screen; a still picture with 'Remove animations' or battery saver. Test it on a slow phone against the numbers above, with the frame count of an untouched minute of ringing as the check (R-140).

### Q-20 The class that sets every alarm has no fast test
Severity: medium · Size: medium · Checked: read in the code; tried with a throwaway test · Decision: do

AlarmCoordinator decides what is set at Android and what is kept for a restart. It is only tested on emulators. A dozen quick checks written for this review ran in seconds and showed several of the gaps listed here, so such tests would have caught them.

Evidence: AlarmCoordinator is constructed in tests only in app/src/androidTest/…/AlarmFiresTest.kt. app/src/test/…/scheduling tests just the single rules. It needs the concrete DirectBootStore, which needs an Android Context (scheduling/DirectBootStore.kt:33-36), and ADR-031 allows Robolectric only for screenshots. The restart step of scripts/emulator-e2e.sh sets no PIN, so it does not make sure that the time before the first unlock is covered.

Suggestion: Put an interface in front of DirectBootStore, then test AlarmCoordinator on the JVM with fakes: save, delete, restart, locked days, missed rings, cancellation. Add an emulator step with a PIN. Touches R-601 and ADR-007/031.

### Q-21 Snooze, pre-alarm, wake-up check and restart mid-ring are not tested on a device
Severity: medium · Size: medium · Checked: searched the instrumented tests and the emulator script for snooze, wake check, pre-alarm and escape; read the steps of the script · Decision: do

The rules for snoozing, the gentle pre-alarm and the 'Are you up?' check are tested as arithmetic only. That the phone really rings again after a snooze or a missed check has never been checked by a machine.

Evidence: In app/src/androidTest, snooze appears only in a database count (DatabaseTest.kt:41-44), in table columns (MigrationTest.kt:22-23) and as an empty callback (RingingScreenFontScaleTest.kt:47); there is no hit for a wake check or a pre-alarm. scripts/emulator-e2e.sh has none of these words. Its step 5 (171-181) kills the app once while ringing; it has no second kill and no phone restart while ringing.

Suggestion: Add short e2e steps driven by the debug receiver: snooze for 1 minute and ring again, miss the wake-up check and ring again, pre-alarm followed by the main alarm, kill twice, reboot while ringing (R-400, R-401, R-403, ADR-020).

### Q-22 Three steps to version 1.0 have never been done
Severity: medium · Size: medium · Checked: compared SPEC section 10 with the ROADMAP and release.yml · Decision: later, after the redesign, because it needs a person, the signing key and a real phone; docs/plan/plan.md (T09 and T58) prepares it

The spec asks for a try-out of every challenge on a real phone, a signed release and a timed fresh setup. None has happened, so the first real release would also be the first test of signing and publishing.

Evidence: docs/ROADMAP.md, 'Needs a human': real-device demos and screenshots, release keystore and tag v1.0.0, and the README setup on a clean machine are all open. The `attach` job runs only for tags (release.yml:99), so it has never run. docs/SPEC.md:174 (R-604) promises a running setup in under 10 minutes.

Suggestion: Before 1.0, tag a test version such as v0.9.0 with the real key to prove signing and publishing. Do the real-phone demo after the rebuild, not before, so it is needed only once.

### Q-23 The automatic checks never see the setup screen, a refused permission, the bars or the widget on any Android version
Severity: medium · Size: medium · Checked: read in the code, scripts and workflow · Decision: do

The tests on emulators grant every permission first and then read the app's log to see whether the alarm rang. So they would not notice that a warning is missing, that the ringing screen stayed hidden behind the lock screen, or that a page looks wrong on an older phone. None of the findings in this group would have made a check fail.

Evidence: .github/workflows/emulator.yml:25-39 runs Android 8.0, 12, 14 and the newest. Not covered: 10 or 11 (first with the block on opening screens from the background), 13 (first with the notification dialog) and 15 (first with forced drawing behind the bars). scripts/emulator-ci.sh:43 installs with all permissions granted, and scripts/emulator-e2e.sh:67-71 grants more. The end-to-end steps wait for RING_START in the log (emulator-e2e.sh:102-178) and never look at the screen. androidTest/AlarmFiresTest.kt always sets exact alarms to "allow", so refusing and allowing again on Android 12 is untested. The screenshot tests use one version, Android 15 (test/ui/challenge/ChallengeScreenshotTest.kt:35).

Suggestion: Add three steps to the emulator run: on Android 12 refuse exact alarms, allow them again and check that the alarm is armed; on every version check that the ringing screen is the visible window while the phone is locked; once run with notifications refused. Add one version between 10 and 11, and Android 15. Add screenshots of the list and the setup screen on an old and a new version. Touches R-601 and ADR-031.

### Q-24 An alarm nobody answers keeps the screen and camera on without limit
Severity: medium · Size: medium · Checked: read in the code · Decision: later

If you left the house without your phone, the alarm rings with the screen on, and with a camera challenge also the camera, until the battery is empty. The sound must go on, but the screen and camera need not.

Evidence: ring/RingingActivity.kt:204 sets FLAG_KEEP_SCREEN_ON for the whole ring; there is no time limit in RingingActivity or in RingingService's volume loop (ring/RingingService.kt:215-222) and watchdog (365-373). Camera and recogniser run as long as the challenge is on screen (ui/challenge/ColorHuntUi.kt:180-203, ui/challenge/ScanChallenges.kt:84-95). Only the partial wake lock has a limit, 60 minutes (ring/WakeLocks.kt:10). docs/SPEC.md:84 (R-140) says the ringing screen keeps the screen on and names no limit.

Suggestion: After some minutes without a touch or movement, dim the screen and pause the camera behind a "Tap to continue", with the sound at full volume. This changes R-140 (keeps screen on), so amend it in SPEC together with R-203. Never stop the sound.

### Q-25 Camera challenges are never run with a camera
Severity: medium · Size: medium · Checked: read the emulator options, the camera test and ADR-031 and ADR-033 · Decision: later

The automatic phones have no camera. Whether Color Hunt, text and code scanning really start, get pictures and switch to the backup when the camera fails is checked only by hand.

Evidence: .github/workflows/emulator.yml:69 has `-camera-back none`. CameraPreviewBoundsTest puts a plain view in place of the picture (ADR-033: 'CI's emulators have no camera'). ColorCamera and ScanCamera are created directly in the screens (ui/challenge/ColorHuntUi.kt:170, ScanChallenges.kt:81), so a test cannot put in a fake one.

Suggestion: Pass the camera in through an interface so tests can feed fixed frames, and run one API level with `-camera-back emulated` to test start, frames and fallback (R-205, ADR-031).

### Q-26 No limit on app size, start time or smoothness
Severity: low · Size: medium · Checked: looked at the built files, local measurements and the workflows · Decision: do

Moving 3D digits can make the app bigger, slower to start and less smooth on cheap phones. Nothing would report that.

Evidence: The release APK is 67,638,195 bytes. One measurement on an emulator (Android 17) gave a cold start of 142 ms (median of five). While ringing, 14 of 130 frames counted as late, but only 1 by Android's older measure, and 99 % took 19 ms or less, so this is a starting value and not a fault. No workflow checks any of these. Emulator tests run with `disable-animations: true` (emulator.yml:70), so motion is never exercised. See also gradle.kts:52-53.

Suggestion: Add a CI step that fails when the release APK grows more than 5 MB over a number kept in the repository. Measure start and frames by hand on a slow phone before and after the rebuild and note the numbers in an ADR.

### Q-27 The exported file holds the registered code in readable form, and nothing says so
Severity: low · Size: small · Checked: read in the code · Decision: do

An exported backup contains the full content of the QR code you registered. If that is, say, the Wi-Fi code on the fridge, the password is in a file you might share.

Evidence: domain/backup/Backup.kt:58-59 writes registeredText and registeredCode as plain JSON; RegisteredCode.value is the raw scanned value (domain/.../model/Alarm.kt). The only text next to the button is ui/extras/SettingsScreen.kt:135-136, "Export your alarms and settings to a JSON file". PRIVACY.md:24-25 does not mention it either.

Suggestion: Say next to Export that the file includes registered texts and codes. Storing only a hash of the code would be a larger change to R-363 and the file format; weigh it separately.

### Q-28 Smaller places where the privacy and store texts disagree with the app
Severity: low · Size: small · Checked: compared the documents with the code · Decision: do

Three details differ between the texts and the app: what happens without a camera, when the movement sensors are used, and which alarm data can be read before you unlock the phone.

Evidence: 1) docs/PLAY_POLICY.md:21-22 says phones without a camera fall back to Math; the app uses the backup challenge chosen for the alarm (data/AlarmEntity.kt:24, ui/challenge/ChallengeHost.kt:70-90), and docs/STORE.md:92 says "another challenge". 2) docs/STORE.md:93 says activity recognition is used only in the Steps challenge, but MotionChallenges.kt:100,156 reads the step sensor in squats and jumping jacks as well (see E-07); PRIVACY.md:20-21 says Activity or Shake. 3) PRIVACY.md does not say that alarm times and names are kept in storage readable before the first unlock (scheduling/DirectBootStore.kt:12-18, :36) or that the name shows on the lock screen (ring/Notifications.kt:111, ring/RingingService.kt:398).

Suggestion: Correct the three texts together with Q-09 and Q-10, and keep one list in PRIVACY.md that the other two refer to (R-005, R-122, R-205).

### Q-29 The black-text test could compare two empty values
Severity: low · Size: small · Checked: read RingingThemeTest line by line · Decision: do

The test compares two colours that both start as 'not set'. If the theme did not show its content at all, they would still be equal and the test would pass.

Evidence: RingingThemeTest.kt:25-26 set both to Color.Unspecified; line 34 only compares them with each other. An empty theme body would probably be reported by detekt as an unused parameter, but not by the test.

Suggestion: Also assert that the colour is not Unspecified and that its contrast with the background is at least 4.5:1. Do it together with Q-12.

### Q-30 A written rule forbids the tests the rebuild needs
Severity: low · Size: small · Checked: read ADR-007, ADR-031, the build file and RingingThemeTest · Decision: do

The project's decisions allow the fast phone simulation only for screenshot tests. One test already breaks that rule, and fast tests of buttons and answers would break it too.

Evidence: docs/DECISIONS.md:50 (ADR-007) and ADR-031 (about lines 599-600): 'Robolectric is allowed only for :app screenshot tests'. RingingThemeTest.kt:15-17 runs on Robolectric and takes no picture.

Suggestion: Amend ADR-031: Robolectric is allowed for screenshot and Compose behaviour tests in :app; alarms, sound, sensors and camera stay on emulators.

### Q-31 Some build changes skip the release rehearsal
Severity: low · Size: small · Checked: compared the path list in release.yml with the files that shape the release bundle; searched the workflows for bundleRelease · Decision: do

A practice release runs only when certain files change. Several files that can break a release are not on the list, so the mistake would first show on release day.

Evidence: release.yml:9-13 lists four files. Missing: the root build.gradle.kts, settings.gradle.kts, gradle.properties, gradle/wrapper/, domain/build.gradle.kts, app/src/main/baseline-prof.txt and scripts/retry-on-download-failure.sh. `bundleRelease` runs nowhere else; ci.yml:63 builds only assembleRelease.

Suggestion: Add these paths, or run the rehearsal weekly on main as well.

### Q-32 Renaming the release workflow would restart the version number
Severity: low · Size: small · Checked: read the version step in release.yml and the note in RELEASING.md · Decision: do

The internal version number comes from a counter that belongs to one workflow. If that workflow file is replaced or renamed, the number starts again and Google Play refuses the update.

Evidence: release.yml:60: VERSION_CODE=$((1000 + GITHUB_RUN_NUMBER)). GitHub counts this per workflow. docs/RELEASING.md:112 says it 'always increases between runs' without this limit. How it was checked: the counter's behaviour is GitHub's documented one, not tried here.

Suggestion: Derive versionCode from the tag (1.2.3 -> 10203), which R-603 allows, or note the limit in RELEASING.md and check the number against the last release.

### Q-33 Two quick merges leave the first one unchecked
Severity: low · Size: small · Checked: read the concurrency settings of both workflows and ADR-022 · Decision: do

When two changes are merged shortly after each other, the checks of the first are cancelled. If something breaks, it is harder to say which change did it.

Evidence: ci.yml:11-13 and emulator.yml:11-13 use `cancel-in-progress: true` with a group per branch, which includes main.

Suggestion: Set `cancel-in-progress: ${{ github.event_name == 'pull_request' }}` in both files (ADR-022).

### Q-34 The Android 14 run can hit the job limit before it reports a hang
Severity: low · Size: small · Checked: added up the limits in emulator-ci.sh and emulator.yml. Real run times on GitHub were not looked at · Decision: do

One of the four emulator runs does the long test twice. If both are slow, the whole job is cut off without saying where, which the script promises to avoid.

Evidence: scripts/emulator-ci.sh:8-13 caps one run at 28 minutes 'inside the job's 60-minute limit'. With r8: "1" on API 34 it runs twice (44, 47-51), so up to 56 minutes, plus building, emulator start and instrumented tests, in a 60-minute job (emulator.yml:22, 36).

Suggestion: Move the R8 run into its own matrix entry, or raise the limit of that entry to 90 minutes.

### Q-35 'All checks CI runs' is not the full list
Severity: low · Size: small · Checked: compared README and CLAUDE.md with ci.yml line by line · Decision: do

Someone who runs the documented command and sees it pass can still get a red result on GitHub.

Evidence: README.md:77 lacks :app:detektDebug, :app:verifyRoborazziDebug, :app:assembleDebugAndroidTest and :app:assembleRelease (ci.yml:44, 50, 63). CLAUDE.md:20 has the screenshot check but lacks the other three. Neither mentions the script tests (ci.yml:42) or the emulator runs.

Suggestion: Create one Gradle task `ciChecks` and use it in ci.yml, README and CLAUDE.md; say in one sentence that emulator tests come on top.

### Q-36 The camera picture test does not open the registration dialog
Severity: low · Size: small · Checked: read CameraPreviewBoundsTest, ADR-033, CHANGELOG and ROADMAP · Decision: do

The notes say the camera picture no longer hides the instructions when you register a text or code. That is true for the picture box, but no test opens that dialog, so covered instructions there, for example sideways or in split screen, would go unnoticed.

Evidence: CameraPreviewBoundsTest.kt:100-115 shows ScanPreview alone, centred on an empty screen, and checks pixels outside the box. No test names ScanRegistrationDialog. The notes are in CHANGELOG.md (Camera screens, ADR-033) and docs/ROADMAP.md:40-41.

Suggestion: When the dialog is rebuilt, add a test that opens it upright, sideways and in a half-height window and checks that instructions, picture and buttons do not overlap (R-320, ADR-033).

### Q-37 The changelog leaves out the black-text fix
Severity: low · Size: small · Checked: read CHANGELOG.md in full and compared it with the ROADMAP · Decision: do

The fix that made the math problem readable again on the ringing screen is missing from the list of changes.

Evidence: docs/ROADMAP.md:177-180 lists the fix. CHANGELOG.md has no line on it; its last section, 'Camera screens (ADR-033)', names only the camera fix.

Suggestion: Add one line under a 'Ringing screen' heading in CHANGELOG.md.

### Q-38 Three small mistakes in the test guides
Severity: low · Size: small · Checked: compared DEMO.md and TRACES.md with the code and the files · Decision: do

A person following the demo guide will look for texts that the app does not show in that form and may report a fault that is none.

Evidence: docs/DEMO.md:155 promises 'Seeing: ...' for everyone, but ui/challenge/ScanChallenges.kt:219-223 shows it only with TalkBack on. DEMO.md:85 and 87 quote 'Match N %' without the colour distance that domain/color/ColorHuntText.kt:26 adds ('Match N % · ΔE x'). docs/TRACES.md:103 says 'nine synthetic ones'; scripts/gen_traces.py writes ten files and domain/src/test/resources/traces holds ten.

Suggestion: Correct the three places. The rebuild will change many labels, so update DEMO.md in the same pull request as each screen.

### Q-39 The check of the screenshot names never runs
Severity: low · Size: small · Checked: ran `scripts/screenshot.sh --check` (passes, 52 names) and searched the workflows for it · Decision: do

A small script keeps the list of demo pictures and the guide in step, but nobody runs it automatically. A rebuild that changes the guide can break it unnoticed.

Evidence: docs/ROADMAP.md:140 says `--check` 'keeps both in sync'. A search for screenshot.sh in .github finds nothing.

Suggestion: Add `scripts/screenshot.sh --check` to the checks job in ci.yml next to the retry script tests.

### Q-40 The guard against untranslatable text misses many texts
Severity: low · Size: small · Checked: ran the test's own pattern over the code (95 hits, equal to the budget) and searched for texts it does not see · Decision: do

A test should stop new English texts from being written straight into the code. It sees only the simplest form, so new texts can slip in and later stay English in every language.

Evidence: HardcodedTextTest.kt:29 needs the text directly after Text(, text=, label=, title= or contentDescription=. Not counted, for example: Text(if (initial == null) "New alarm" else "Edit alarm") (AlarmEditScreen.kt:146), Section("Repeat") (162), Toggle("Require the challenge to snooze") (263), Tile("Wake-up streak") (StatsScreen.kt:89) and all names in ui/main/Format.kt:13-46.

Suggestion: In the rebuild put every text in strings.xml and then change the test to 'no literal with letters in ui/ and wake/', with a short list of exceptions (docs/STRINGS.md).

### Q-41 Device tests depend on English wording
Severity: low · Size: small · Checked: listed how each Compose test finds its element and searched for testTag: none in the app · Decision: do

The few screen tests look for exact English words. A rebuild with new wording would break them, and the easy way out is to delete them although they guard real mistakes.

Evidence: RingingScreenFontScaleTest.kt:53-56 ('Snooze', 'or tap in', 'Hold 3 s for emergency stop'), AccessibleAlternativeNoticeTest.kt:35 ('Accessibility is on'), ChainStepStateTest.kt:34, 38 ('Show again').

Suggestion: Give the key controls fixed test tags (snooze, escape, notice, challenge input) before the rebuild, switch these tests to them, and keep the tags in the new screens.

### Q-42 The start-up speed list can go stale unnoticed
Severity: low · Size: small · Checked: read baseline-prof.txt and BaselineProfileTest · Decision: do

The app ships a hand-written list of code to prepare for a fast start. After a rebuild the new screens may be missing from it, and the first ring after an update would open more slowly.

Evidence: BaselineProfileTest.kt:25-43 checks that rules point at existing code and that three classes are covered (UltimateAlarmApp, MainActivity, RingingService). RingingActivity, the ringing screen and the theme are not in that check.

Suggestion: Extend the test to RingingActivity and the packages of the new ringing and theme code (ADR-031).

### Q-43 Two test libraries are listed but not used
Severity: low · Size: small · Checked: searched all build files and Kotlin files for both names · Decision: do

Two helper libraries are kept up to date without being used. This has no effect on alarms; it only costs maintenance.

Evidence: turbine appears only in gradle/libs.versions.toml:22, 73. uiautomator is added in app/build.gradle.kts:178, but no Kotlin file uses it.

Suggestion: Remove turbine. Keep uiautomator only if the new lock screen test (Q-14) uses it.

### Q-44 The spec and decisions are behind the workflows
Severity: low · Size: small · Checked: compared SPEC R-601 with the workflow triggers and read the headings in DECISIONS.md · Decision: do

Small contradictions in the documents make it harder to know which rule holds. Alarms are not affected.

Evidence: docs/SPEC.md:171 (R-601) says checks run 'on every PR and push'; ci.yml:4-8 and emulator.yml:4-8 run on pull requests, main and tags only (ADR-022). The number ADR-032 does not exist (DECISIONS.md goes from 031 at line 578 to 033 at 626). ADR-002's title says Kotlin 2.4; gradle/libs.versions.toml:3 has 2.5.0.

Suggestion: Correct R-601 to 'every PR, main and release tags', add one line saying that ADR-032 was not used, and mark ADR-002 as amended by ADR-031.

### Q-45 No test runs in another language or on another screen shape
Severity: low · Size: small · Checked: unit test runs with other languages, and read in the code · Decision: do

The reversed sums, the cut-off grid and the stretched tablet screens could stay unnoticed because every picture test uses an English phone held upright. The same will happen again in the redesign.

Evidence: test/ui/challenge/ChallengeScreenshotTest.kt covers upright phones only. There is no test for ui/main/Format.kt. The existing tests do pass when the default language is Turkish or Arabic (domain and app), Thai or Persian (domain), so the logic itself is sound. The 200 % pictures scale all text evenly, while Android 14 and later enlarge big text less.

Suggestion: Add a small matrix to the picture tests: 844x390, 673x841 and 1280x800 dp, 200 % text through the system font scale, and one Hebrew picture of Math. Run the domain tests once with Turkish as the default language in CI.

### Q-46 Text and code scanning run at full speed with no pause
Severity: low · Size: small · Checked: read in the code; not measured on a phone · Decision: later

While a scan challenge is open, the app starts reading the next picture as soon as the last one is done. On an alarm that rings for a long time this keeps the processor busy and warms the phone.

Evidence: camera/ScanCamera.kt:87-93 closes the picture only when the recogniser is done and the next one follows at once; SIZE is 1280x720 (:110). There is no minimum interval. A match needs 3 stable frames for text (domain/.../challenge/DifficultyPresets.kt:84-89) and 2 for codes (ui/challenge/ScanChallenges.kt, CODE_STABLE_FRAMES), so a few readings a second would be enough. Each result also redraws the frames around the words.

Suggestion: Leave about 150-200 ms between readings, and measure the time to a match before and after so scanning does not feel slower (R-320 to R-325, R-363).

### Q-47 The widget and tile are refreshed when the next alarm has not changed
Severity: low · Size: small · Checked: read in the code · Decision: later

Deleting one alarm refreshes the home-screen widget and the quick settings tile ten times, and a ringing alarm refreshes them every minute, although they would show the same thing. Each refresh costs a little battery.

Evidence: scheduling/AlarmCoordinator.kt:178, :189 and :213 call onChanged() after every one-off change; cancelAll (:216) does so once for each of the 9 AlarmEventKind values, and delete then reschedules, which refreshes again (:85). RingingService.kt:365-373 schedules the rescue every 60 s (domain/.../model/RingWatchdog.kt:12), and a rescue is never shown as the next alarm (scheduling/AlarmEventKind.kt:58-65). onChanged is NextAlarmSurfaces.refresh (di/AppModule.kt:73), which always runs updateAll and requestListeningState (surfaces/NextAlarmSurfaces.kt:43-51).

Suggestion: Remember the last next alarm shown and refresh only when it changed, and let cancelAll do one mirror write and one refresh (R-501).

### Q-48 The diagnostic log can't be seen, shared or cleared
Severity: low · Size: small · Checked: read every log call in the app · Decision: later

The app keeps a log of when alarms were set, rang and were dismissed, but gives you no way to look at it, send it with a bug report or clear it. The privacy policy calls it a log with no personal content, though these times show when you get up.

Evidence: core/LocalLog.kt:14,60-64 keeps up to about 2 x 256 KB in device-protected storage, and :52-56 copies every line to the system log in release builds as well. scheduling/AlarmScheduler.kt:52,56 logs each alarm's id and time, ring/RingingService.kt:112 each ring. No call passes an alarm name, registered text or code. PRIVACY.md:14 says "no personal content". No screen reads the file.

Suggestion: Add "Share diagnostic log" and "Clear" to Settings, write "times of alarms and rings, no names or scanned content" in PRIVACY.md, and send only warnings and errors to the system log in release builds (R-144, ADR-008).

### Q-49 "No analytics" depends on one removed permission, and the policy doesn't explain it
Severity: low · Size: small · Checked: listed the components and code of the release APK · Decision: later

The scanning library brings along Google's own component for sending usage data. It can't send anything because the app has no internet permission, but the component is in the app, so "no analytics" is true only as long as that permission stays out.

Evidence: The release APK's manifest contains com.google.android.datatransport's TransportBackendDiscovery with the cct backend, JobInfoSchedulerService and AlarmManagerSchedulerBroadcastReceiver, all not exported. app/src/main/AndroidManifest.xml:5-8 removes INTERNET and ACCESS_NETWORK_STATE and names the library in a comment; the built APK has neither permission. PRIVACY.md:5-7 says there are no analytics SDKs and does not mention this.

Suggestion: Say in PRIVACY.md that the scanning library contains a Google reporting component that cannot send without internet access. Try removing its services from the manifest as a second lock, with a scan test to prove recognition still works (R-004).

### Q-50 The start-up speed list leaves out the camera, sensor and grading code
Severity: low · Size: small · Checked: read the profile; no timing was made · Decision: later

The app tells Android which code to prepare at install so that the first ring runs smoothly. The code behind Color Hunt, scanning, steps and the sunrise is missing from that list, so those run slower the first times.

Evidence: app/src/main/baseline-prof.txt covers app/{di,data,core,scheduling,ring}, ui/{main,theme,ringing,challenge} and domain/{model,schedule,audio,challenge}. Missing: domain/color, domain/ocr, domain/activity, app/camera, app/sensors, app/wake and app/surfaces, although its comment says it covers the challenges on the ring path.

Suggestion: Add these packages and measure the first Color Hunt after install before and after (ADR-031).

### Q-51 A wrong library version waits through four attempts
Severity: low · Size: small · Checked: read the pattern and the waiting times in the retry script. Not run with a wrong version · Decision: later

The script that repeats failed downloads probably also repeats when a version number is simply wrong. The developer then waits several minutes for an error that cannot go away.

Evidence: scripts/retry-on-download-failure.sh:13 matches 'Could not resolve all ... for configuration', the general headline Gradle also prints for a version that does not exist. Lines 11-21 make four attempts with growing pauses.

Suggestion: Do not retry when the output contains 'Could not find' without a network error, and add that case to retry-on-download-failure-test.sh.

### Q-52 Very long screen functions are exempt from the code checks
Severity: low · Size: small · Checked: read config/detekt/detekt.yml, ADR-028 and AlarmEditScreen · Decision: later

The rules that limit how long and complicated code may get do not apply to screens. The editor has grown into one very long function, which makes mistakes in a rebuild more likely.

Evidence: config/detekt/detekt.yml:9-14 sets ignoreAnnotated: ['Composable'] for LongMethod and CyclomaticComplexMethod, so the limit of 80 lines does not apply to screens. ADR-028 (docs/DECISIONS.md:408-409) records that LongMethod and LongParameterList ignore composables. AlarmEditScreen in ui/main/AlarmEditScreen.kt runs from line 62 to 286.

Suggestion: After the rebuild, set a higher but real limit for screen functions, for example 150 lines, instead of none, and amend ADR-028, which records the exemption.

### Q-53 No figure for how much of the app part is tested
Severity: low · Size: small · Checked: read the coverage settings and the CI steps · Decision: later

The rules part must be 90 % tested, but nothing shows how little of the screens, sound and scheduling code is covered. The gap is easy to overlook.

Evidence: ci.yml:46 runs :domain:koverVerify and :domain:koverXmlReport only; the 90 % gate is for :domain.

Suggestion: Report coverage of :app unit tests without a limit first, and set a rising floor once the rebuilt screens have tests.

### Q-54 Downloaded build tools are not verified by checksum
Severity: low · Size: medium · Checked: read gradle-wrapper.properties and looked for a verification file · Decision: later

The build downloads Gradle and many libraries and trusts what arrives. A tampered download would end up in the app without a warning.

Evidence: gradle/wrapper/gradle-wrapper.properties has no distributionSha256Sum. The gradle folder holds only libs.versions.toml and wrapper, so there is no verification-metadata.xml.

Suggestion: Add distributionSha256Sum now. Consider dependency verification before the first store release and note the cost for Dependabot updates in an ADR.

## 2d. Using the app

177 findings.

### U-01 Tapping Save or Back twice empties the app and can store the alarm twice
Severity: high · Size: small · Checked: seen on Android 17, and in a unit test · Decision: do

The fade between screens leaves the old screen's buttons working. A second tap on 'Save' or on the back arrow within at least 0.3 seconds closes the list as well, so the app shows an empty screen with nothing to tap. With 'Save' on a new alarm the save also runs twice, which creates two identical alarms.

Evidence: MainActivity.kt:104, 106, 108 and 129-132 call nav.popBackStack() with no check that the screen is still current. In the test, two taps 150 ms and also 300 ms apart gave: Back, back stack [] and no node with the text 'Ultimate Alarm'; Save, saves=2 and back stack []. A new alarm has id 0, and data/AlarmRepository.kt:17-18 inserts a new row for every save with id 0. A double tap on + did not do harm: one editor opened. Two taps on Save 0.12 seconds apart: two alarms for 07:00 were stored and the app showed an empty black screen, also after leaving and opening it again ([editor-save-tapped-twice](pictures/editor-save-tapped-twice.png)). See also MainActivity.kt:129-132.

Suggestion: Ignore taps from a screen that is no longer in front (dropUnlessResumed, or check that the destination is still current before popping), and let Save run only once. Start with a regression test that taps both buttons twice. Statistics, Settings and Permissions use the same call.

### U-02 An alarm can be saved without the text or code it needs
Severity: high · Size: small · Checked: read in the code and seen in the captured screens of the edit page · Decision: do

With 'Registered text' chosen but nothing scanned, the alarm saves without a warning and then rings with an ordinary word hunt, which any book next to the bed can solve. A code alarm without a code rings with the backup.

Evidence: ui/main/AlarmEditScreen.kt:241-256 shows only 'No text registered' or 'No code registered', and Save (line 283) doesn't check it. ScanChallenges.kt:158-160 falls back to word hunt. The requirement REGISTERED_TEXT exists (ChallengeTypes.kt:36, core/Capabilities.kt:51), but no challenge uses it (ChallengeTypes.kt:16). QR does require its code (ChallengeTypes.kt:14). See also AlarmEditScreen.kt:241-250, AlarmEditScreen.kt:251-256, core/Capabilities.kt:50, domain/challenge/ChallengeResolver.kt:41-45, AlarmListScreen.kt:141, [list-after-unregistered-ocr-light](pictures/list-after-unregistered-ocr-light.png).

Suggestion: On Save, say what is missing and offer to scan now; at ring time use the backup instead of a silent word hunt (R-205, R-320).

### U-03 "Delete" moves to the place where "Skip next" was
Severity: high · Size: small · Checked: seen on Android 17 and measured · Decision: do

On a repeating alarm the first button is "Skip next". On a one-time alarm, or as soon as the alarm is switched off, "Delete" is in exactly that spot. Both look the same, and one tap deletes without a question. Someone who has learned to tap the first button to skip loses the alarm.

Evidence: [list-light](pictures/list-light.png): "Skip next" takes x 32 to 115 dp on the 06:30 card, "Delete" x 32 to 97 dp on the 05:45 and 07:15 cards. [motion-list-to-editor-and-delete](pictures/motion-list-to-editor-and-delete.png), row 3: after switching 06:30 off, "Delete" slides under that spot. ui/main/AlarmListScreen.kt:143-152: same TextButton style, side by side, and the first one is left out when it does not apply. See also ui/main/AlarmListScreen.kt:142-151.

Suggestion: Take "Delete" off the card: put it into the editor or behind a swipe with undo. If it stays, give it a fixed place at the other end of the card and a different look.

### U-04 One tap on Delete removes an alarm for good
Severity: high · Size: small · Checked: read in the code; button positions measured in list-light · Decision: do

Tapping "Delete" on the list removes the alarm at once, with no question and no way back. The button sits right beside "Skip next", so a slip can mean no alarm the next morning and a challenge that has to be set up again.

Evidence: ui/main/AlarmListScreen.kt:143-152 places "Skip next" and "Delete" side by side; line 151 calls onDelete directly. MainActivity.kt:81 passes it to MainViewModel.kt:37, which deletes. In the picture [list-light](pictures/list-light.png) the two touch areas share an edge: "Skip next" x 64-231 px and "Delete" x 231-361 px, each 48 dp high.

Suggestion: Delete at once but show "Alarm deleted - Undo" for several seconds, and put back the complete alarm on Undo. Move Delete away from Skip next, for example into the editor or a menu.

### U-05 The window for registering a text or code cannot scroll, so its buttons can be out of reach
Severity: high · Size: small · Checked: seen sideways on Android 17; the other sizes measured in a layout test · Decision: do

With the phone sideways, the camera picture fills the whole window: the title, the instructions, "Use this text" and "Cancel" are all gone. With the largest text on an upright phone of normal size, "Cancel" is missing and the main button is cut off; on a small phone both are missing. Then nothing can be registered, and only the phone's Back closes the window.

Evidence: ui/main/ScanRegistrationDialog.kt:75-109 is a Column without scrolling. ui/challenge/ScanPreview.kt:33-38 makes the camera picture a square as wide as the window. Picture [turned-editor-ocr-scan-dialog](pictures/turned-editor-ocr-scan-dialog.png): only the camera image is visible. Measured by rendering the same layout with a plain box for the camera and room left for the system bars: sideways the square is 748 dp high and starts 165 dp above the window, both buttons 0 dp. 390x844 dp at 200 % text: "Use this text" 30 dp, Cancel 0. 360x640 dp: 28 dp and 0 at normal text, 0 and 0 at 200 %. 390x844 dp at 100 % and 130 % is fine.

Suggestion: Let the content scroll, limit the camera picture to the height that is left, and pin the buttons at the bottom (R-207, R-320, R-363). Add screenshot tests sideways and at 200 % text.

### U-06 In a fully dark room the way out of Color Hunt does not appear by itself
Severity: high · Size: small · Checked: read in the code; the 45 seconds were seen earlier on the emulator, not repeated here · Decision: do

After 20 seconds of darkness, Color Hunt should offer the backup challenge. If the picture is completely black, or camera access is switched off for the whole phone, the button stays away until something else on the screen changes, so a sleepy person sees no way on except the emergency stop.

Evidence: ui/challenge/ColorHuntUi.kt:219 works out the 20 seconds only when the screen is redrawn. Identical black pictures write the same values (lines 174-175), so nothing is redrawn. The offer stayed away for 45 s on the emulator. A tap on the flashlight button after 20 s brings it up. Line 175 also starts the count again after a single brighter picture.

Suggestion: Let a timer that starts with the darkness show the button after 20 seconds, and don't restart it for one brighter picture (R-205, R-308).

### U-07 The Memory grid is as tall as the screen is wide, so you cannot see the tiles you must remember
Severity: high · Size: small · Checked: seen on Android 17 on a phone lying sideways, and measured in a unit test at ten sizes · Decision: do

On a tablet or phone lying sideways, a foldable opened sideways, or in split screen, only the first one or two rows of tiles fit. The sequence also lights up tiles below the edge, so you cannot copy it. Memory can also be chosen as the backup challenge.

Evidence: ui/challenge/ClassicChallenges.kt:130-131 gives each tile a third of the width and makes it square, with no limit from the height. Measured: at 1280x800 dp each tile is 400 dp, tile 9 lies at 1047-1447 and Snooze at 1547. At 844x390 dp a tile is 255 dp and rows 2 and 3 are fully outside. At 841x673 dp and 411x450 dp row 3 is outside. At 673x841 dp the grid is just cut (174 of 198 dp of the last row) and Snooze and the emergency stop are outside. All 9 tiles fit at 320x568, 360x640, 390x844, 411x891, 600x960 and 800x1280 dp. Picture: [turned-ringing-memory](pictures/turned-ringing-memory.png).

Suggestion: Make the grid a square no larger than the smaller of the free width and the free height, with an upper limit of about 360 dp, and put the exits beside it when the screen is wider than high. Add picture tests at 844x390 and 1280x800 dp (R-364, R-207).

### U-08 On Arabic, Hebrew and Persian phones the Math sum is drawn backwards
Severity: high · Size: small · Checked: seen on Android 17 in Hebrew, and in a unit test in Arabic, Hebrew and Persian · Decision: do

The sum 39 − 16 = ? appears as "? = 16 − 39". Someone who reads sums from left to right, as in Hebrew and in this English app, works out the wrong answer and the alarm keeps ringing. Plus and times are not affected, minus is.

Evidence: ui/challenge/MathChallengeUi.kt:47-49 draws the sum without a text direction, and app/src/main/AndroidManifest.xml:35 lets the layout mirror (supportsRtl). The spoken description stays correct ("39 minus 16"). The emergency question in ui/ringing/RingingScreen.kt:256 is built the same way, but uses a plus sum, so it only looks odd. Drawing the same screen with the direction forced to left-to-right gave the correct order in all three languages. Picture: [ringing-math-hebrew](pictures/ringing-math-hebrew.png).

Suggestion: Draw every sum and every answer left to right, whatever the phone's language, and add one picture test in Hebrew (R-360). See also U-73 for the wider fix.

### U-09 Turning the phone while setting up an alarm throws the changes away
Severity: high · Size: medium · Checked: confirmed on an emulator before this review; the cause was read in the code again · Decision: do

If the phone turns while you edit an alarm, everything except the time and the scroll position jumps back to what it was before: days, label, challenge, snooze, registered text or code. An open scan window closes too. The same should happen when night mode, font size or language changes, or when Android removes the app from memory in the background.

Evidence: ui/main/AlarmEditScreen.kt:72-106 keeps about 20 form values in plain `remember`; only the time picker (line 70) and the scroll position survive a restart. MainActivity.kt:115-134 does the same with the loaded alarm. app/src/main/AndroidManifest.xml:39-46 does not take over any configuration change, so the screen is rebuilt.

Suggestion: Keep the unsaved alarm as one draft in a ViewModel backed by SavedStateHandle, including which scan window is open. Start with a failing test that recreates the editor (StateRestorationTester).

### U-10 In Color Hunt, Snooze and the emergency stop are below the edge of the screen
Severity: high · Size: medium · Checked: seen on Android 17 (390 x 844 dp) · Decision: do

Color Hunt fills the whole screen, so Snooze and the emergency stop can't be seen, and nothing hints that you could scroll to them. In the dark, the way out "Do the backup challenge instead" is half cut off as well. Someone who can't find the colour doesn't see any way out.

Evidence: No Color Hunt picture shows Snooze or the emergency stop: [ringing-color-hunt-start](pictures/ringing-color-hunt-start.png), -on-white, -black, -flashlight-on, [ringing-too-dark-offer](pictures/ringing-too-dark-offer.png). In [ringing-color-hunt-flashlight-on](pictures/ringing-color-hunt-flashlight-on.png) the backup offer sits at y 1614-1640, where the visible area ends (1640). Cause: ui/ringing/RingingScreen.kt:83-91 is one scrolling column and the controls are its last item (134-169); the camera square takes the full width (ColorHuntUi.kt:240-243), and the dark text, result card, button and backup offer come under it (286-312).

Suggestion: Take Snooze and the emergency stop out of the scrolling part and pin them at the bottom; let the camera picture shrink so that result, Lock in and the backup offer fit above them (R-206, R-205, R-207).

### U-11 Turning the phone while the alarm rings throws away the progress of the current challenge
Severity: high · Size: medium · Checked: read in the code · Decision: do

If the phone turns while you are solving, the current step starts again: solved sums, steps, shakes and typed text are lost, and the word to find changes. An open emergency-stop question closes too. With auto-rotate on, lifting the phone out of bed is enough.

Evidence: The ring keeps the chain position, failures, snooze choice, colour target and backup choice (RingingActivity.kt:123-145, ChallengeHost.kt:45-53) but not progress inside a step. That lives in remember: MathChallengeUi.kt:42-44, ClassicChallenges.kt:53-54 and 100-102, MotionChallenges.kt:87-89 and 198-199, ScanChallenges.kt:159-167 (new word rule). The emergency question: RingingScreen.kt:75 and 251. The manifest entry of RingingActivity has no screenOrientation or configChanges (AndroidManifest.xml:48-56).

Suggestion: Keep each step's progress in the ring's ChallengeRun, as already done for the chain (R-201). Locking the ringing screen to upright is the smaller first step, but large screens may ignore it.

### U-12 No way to the backup when the colour isn't in the home or the movement isn't possible
Severity: high · Size: medium · Checked: read in the code · Decision: do

Text and code scans offer the backup after 60 seconds. Color Hunt offers it only in the dark, and Activity and Shake only if the sensor is missing. Someone with an injury, a phone that doesn't count, or no hot pink object at home is left with the emergency stop, which is recorded as an escape.

Evidence: ui/challenge/ColorHuntUi.kt:308-312 shows the button only for darkness. MotionChallenges.kt:156-160,217 switches only if no sensor starts. ScanChallenges.kt:103,132-134 has the 60 s offer for scans. The spec names only unmet requirements in R-205, so this is a gap in the spec as well.

Suggestion: Offer the backup in all camera and movement challenges after a fixed time of real trying, for example 2 or 3 minutes, and write it into R-205.

### U-13 On a new phone the restored app skips setup, although its permissions may be missing
Severity: medium · Size: small · Checked: read in the code; not tried with a real transfer · Decision: do

Android's own backup brings the alarms to a new phone, and also the note that setup is done. So the app opens on the list. The card there names missing notifications, exact alarms or full screen, but not camera, physical activity or battery. A restored Color Hunt alarm would then ring with its backup challenge, and nobody was told beforehand.

Evidence: res/xml/backup_rules.xml:5 and data_extraction_rules.xml include app.xml, which holds the "onboarded" flag (MainActivity.kt, prefs "app"). With it the start screen is "list". core/Permissions.kt:82: the critical list has three of the six permissions. ADR-025 keeps the "already asked" notes out of the backup for this very reason, but not this flag. See also MainActivity.kt:54-55, MainActivity.kt:60, core/PermissionFlow.kt:56.

Suggestion: Leave app.xml out of the backup, or show setup once when permissions that the stored alarms need are missing. Touches R-131, R-503 and R-504.

### U-14 Four switches have no name for a screen reader, and their text can't be tapped
Severity: medium · Size: small · Checked: seen in the accessibility dumps on Android 17 · Decision: do

The switches for "Require the challenge to snooze", "Sunrise screen", "Are you up?" and the bedtime reminder have no name. A blind person who lands on one hears only "off, switch" and has to guess from the text before it. For everyone else only the small switch at the right edge reacts, not the sentence beside it.

Evidence: [editor-new-light-end](pictures/editor-new-light-end.png).xml: checkable nodes at [644,302], [644,798] and [644,1486], each 52x48 dp, without text or content-desc in themselves or their children. [settings-bedtime-on-light](pictures/settings-bedtime-on-light.png).xml: the same at [644,336]. Code: Toggle() in ui/main/AlarmEditScreen.kt:299-308 and ui/extras/SettingsScreen.kt:117-120 put a Text and a Switch side by side with no link. R-207 promises "TalkBack labels on all controls". See also AlarmEditScreen.kt:298-308, [after-nap-back-in-app](pictures/after-nap-back-in-app.png), [settings-light](pictures/settings-light.png).

Suggestion: Make the whole row one switch: Modifier.toggleable(role = Role.Switch) on the Row and onCheckedChange = null on the Switch. Use one shared row for the editor and the settings. Fulfils R-207.

### U-15 With the phone in a pocket, nothing tells you how many you have done
Severity: medium · Size: small · Checked: read in the code · Decision: do, but without the vibration for each move (spec.md, Motion)

Jumping jacks ask for the phone in a pocket, but the count is only on the screen. The person has to guess, or keep taking the phone out, and the touch screen with Snooze on it lies against the leg meanwhile.

Evidence: ui/challenge/MotionChallenges.kt:172 asks for the pocket. The count is shown only by ProgressRing (line 177), and publish() (lines 109-117) gives no vibration or sound. See also MotionChallenges.kt:109-117.

Suggestion: Give a short vibration for each counted move and a longer one at the end, and ignore touches while the phone's proximity sensor is covered (R-342, R-344).

### U-16 After setup nothing leads to the first alarm
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: do

"Done" ends on an almost empty page. The largest button there is "Test my alarm", although there is no alarm yet. The way on is one plain line, "No alarms yet. Tap + to add one", with the plus at the far bottom corner.

Evidence: Pictures [list-empty-light](pictures/list-empty-light.png) and [list-empty-dark](pictures/list-empty-dark.png). ui/main/AlarmListScreen.kt:101-106: the test button always comes first, the empty state is a plain Text. MainActivity.kt:62-65: "Done" opens the list. The test button keeps the first place later too, above all alarms (picture [list-light](pictures/list-light.png)). See also AlarmListScreen.kt:104-106.

Suggestion: End setup with "Set your first alarm", which opens the editor. Give the empty list one clear button in the middle, and move the test to the settings or the setup screen once alarms exist (R-504).

### U-17 The list does not notice when a permission changes while the app is in the background
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: do

The app looks at its permissions only when the list is redrawn for another reason. Someone who takes a permission away in Android's settings and comes back sees no warning, and one who fixes the problem can still see "Alarms may not ring".

Evidence: MainActivity.kt:72 works out the missing permissions while drawing, with nothing that triggers it on return. The setup screen does it properly with LifecycleResumeEffect (ui/main/PermissionsScreen.kt:55-59). With the full-screen permission taken away while the app was in the background, the list came back without a warning. See also docs/SPEC.md:72.

Suggestion: Check again each time the app comes to the front, as the setup screen does, and hold the result in the view model (R-123).

### U-18 A new alarm is set to Monday-Friday, and nothing explains how to get a one-time alarm
Severity: medium · Size: small · Checked: seen in the pictures and read in the code · Decision: do

A new alarm starts with Monday to Friday switched on. Someone who sets one on Friday evening for Saturday and only changes the time will not be woken until Monday. Nothing says that switching all days off means "once".

Evidence: AlarmEditScreen.kt:67-69 uses 07:00 with every day except Saturday and Sunday; the day chips at 164-171 have no text explaining an empty choice. The word "Once" appears only on the list afterwards (ui/main/Format.kt). See also ui/main/AlarmListScreen.kt:142, [editor-new-light-1](pictures/editor-new-light-1.png).

Suggestion: Start a new alarm with no days selected and show a live line under the chips: "Rings once, tomorrow at 07:00" or "Every weekday" (R-101).

### U-19 Neither the editor nor saving tells you when the alarm will ring
Severity: medium · Size: small · Checked: read in the code and seen in the pictures · Decision: do

After Save the editor simply closes. There is no "rings in 7 h 20 min", so a wrong day or a mix-up such as 07:00 for 19:00 goes unnoticed unless you find the alarm in the list and read its small line.

Evidence: MainActivity.kt:129-132 saves and goes back with no message. The countdown text exists already (Format.until, used in AlarmListScreen.kt:142) but not in the editor. See also ui/main/AlarmListScreen.kt:89-111, ui/extras/SettingsScreen.kt:61-67.

Suggestion: Show the next ring time live beside Save, and after saving show "Rings tomorrow at 07:00, in 7 h 20 min" using NextFireCalculator.

### U-20 A running nap cannot be seen on the list
Severity: medium · Size: small · Checked: seen in the pictures and read in the code · Decision: do

Tapping a nap length closes the window at once with no confirmation, and the list looks exactly as before. You cannot tell whether the nap was started or when it will ring without opening the nap window again.

Evidence: MainActivity.kt:93-96 starts the nap and closes the window without a message. Comparing the element lists of [list-light](pictures/list-light.png) and [nap-running-light](pictures/nap-running-light.png) shows no difference. The end time appears only inside the window (ui/extras/NapDialog.kt:33-36). See also MainActivity.kt:91-99, ui/main/AlarmListScreen.kt:52-66, [nap-dialog-running-light](pictures/nap-dialog-running-light.png).

Suggestion: Show a card at the top while a nap runs: "Nap - rings 14:35, in 18 min" with Cancel. Confirm the start with the same end time (R-501).

### U-21 The list and editor always use 24-hour time, while the nap follows the phone
Severity: medium · Size: small · Checked: seen in the pictures and read in the code · Decision: do

On a phone set to 12-hour time, alarms still show as 19:00, while the nap window says 12:54 AM. People used to AM and PM can easily set 07:00 when they mean the evening.

Evidence: AlarmListScreen.kt:127 formats "HH:mm"; AlarmEditScreen.kt:70 sets is24Hour = true. NapDialog.kt:33-36 and surfaces/NextAlarmSurfaces.kt use the phone's format. docs/STRINGS.md:41-43 already records the gap and the fix. See also ui/ringing/RingingScreen.kt:93, surfaces/NextAlarmSurfaces.kt:35, ui/stats/StatsScreen.kt:129.

Suggestion: Follow the phone's setting everywhere: DateFormat.is24HourFormat for the picker and one shared formatter for display.

### U-22 The list has no single line saying what rings next
Severity: medium · Size: small · Checked: seen in the pictures and read in the code · Decision: do

The main question before sleep is "when will I be woken?". The list is sorted by time of day, so with several alarms and different days you must compare the small countdowns yourself.

Evidence: data/AlarmDao.kt sorts by hour and minute; AlarmListScreen.kt has no summary. The widget and tile already work it out (NextAlarmSurfaces.next). See also data/AlarmDao.kt:11, ui/main/AlarmListScreen.kt:142, [list-light](pictures/list-light.png).

Suggestion: Put one line at the top: "Next: tomorrow 06:30, in 5 h 56 min", or "No alarm is on". Include naps and snoozes.

### U-23 The 14-day chart has no days, dates or scale
Severity: medium · Size: small · Checked: seen in the pictures and text dump; code read · Decision: do

It is impossible to tell which bar belongs to which day or how many wake-ups a bar stands for. A screen reader reads computer dates and wrong plurals, such as "2026-12-18: 1 wake-ups".

Evidence: Picture [statistics-light](pictures/statistics-light.png) and its dump. ui/stats/StatsScreen.kt:102-125: bars without labels; line 108 builds the spoken text from the raw date and fixed plurals. See also [statistics-light-1](pictures/statistics-light-1.png), [statistics-empty-light](pictures/statistics-empty-light.png).

Suggestion: Put weekday letters under the bars, mark today, show the highest number, and speak "Friday 18 December, 1 wake-up, 1 snooze" (R-502, R-207).

### U-24 One-tap Snooze stays live while you shake or carry the phone in a pocket
Severity: medium · Size: small · Checked: read in the code; button position seen on Android 17 · Decision: do

Shake, steps, squats and jumping jacks are done with the phone in your fist or pocket, and the screen stays on. All that time Snooze reacts to a single touch. A thumb or the cloth of a pocket can snooze the alarm in the middle of the exercise, and the count starts at zero next time.

Evidence: RingingScreen.kt:136-148 shows Snooze as a plain button during every challenge; the title says "phone in a pocket" (MotionChallenges.kt:172). In [ringing-shake-start](pictures/ringing-shake-start.png) Snooze is at y 944-1056, under a thumb that holds the phone. Counts are not kept (MotionChallenges.kt:87-89, 198-199). See also ui/ringing/RingingScreen.kt:136-154, ring/RingingActivity.kt:204, [ringing-activity-jumping-jacks-nearly-done](pictures/ringing-activity-jumping-jacks-nearly-done.png), [ringing-emergency-after-15-min](pictures/ringing-emergency-after-15-min.png), [ringing-emergency-after-15-min-tapped](pictures/ringing-emergency-after-15-min-tapped.png).

Suggestion: While movement is being counted, ask for a short hold or a second tap to snooze (R-400, R-340, R-362).

### U-25 In Memory you can't see when it is your turn, and a tapped tile doesn't light up
Severity: medium · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

The tiles look the same while the pattern plays and while it waits for you; only the line above, the bar and the greyed-out 'Show again' button differ. Taps that come too early are ignored without a sign, and your own taps don't light the tile, so it is hard to follow what you have entered.

Evidence: ClassicChallenges.kt:126-127: a tile has the bright colour only while the pattern plays; 137: clickable only when it isn't showing; 138-139: a tap changes the state but never `lit`. Pictures [ringing-memory-start](pictures/ringing-memory-start.png), [ringing-memory-nearly-done](pictures/ringing-memory-nearly-done.png).

Suggestion: Dim the grid while it plays, brighten it for your turn, and light each tile you tap for a moment (R-364).

### U-26 Permission cards read the state before the name, and all buttons just say "Allow"
Severity: medium · Size: small · Checked: seen in the accessibility dump · Decision: do

On first launch a screen reader says "Not granted", then "Notifications", then the reason, then "Allow", as separate stops. It isn't clear what the state belongs to, and the three "Allow" buttons sound the same. This is the first screen of the app and decides whether alarms can ring.

Evidence: [first-launch-light](pictures/first-launch-light.png).xml: ImageView "Not granted" comes before TextView "Notifications", and "Allow" appears at [548,432], [548,1140] and [548,1376] with no other text. ui/main/PermissionsScreen.kt:95-119: the card isn't merged, the icon carries the state, and the button text is only action.label. After granting, the icon changes with no announcement. See also ui/main/PermissionsScreen.kt:96-118, core/PermissionFlow.kt:16-17.

Suggestion: Merge icon, name and reason into one stop: "Notifications, not granted. Shows the ringing alarm …". Name the button "Allow notifications"; PermissionAction.labelFor() already does this in the scan dialog. Touches R-504 and R-207.

### U-27 The switch to the backup during an alarm is not explained
Severity: medium · Size: small · Checked: read in the code; the switch was seen earlier on the emulator · Decision: do

If the camera delivers no picture for five seconds, sums suddenly replace the camera challenge without a word. The person doesn't know why, and that challenge doesn't come back for this alarm even if the camera works again.

Evidence: ui/challenge/ChallengeHost.kt:50-54,69-92 only writes the reason to the log. The sentence 'isn't available right now' is shown only for switches made at the start (ui/ringing/RingingScreen.kt:116-122). The limit is 5 s (CameraWatchdog.kt:43), and the choice is kept (ring/RingingSession.kt:55-58). It also happens while Android's own question about camera access is open. See also ChallengeHost.kt:50-53, [ringing-backup-halfway](pictures/ringing-backup-halfway.png).

Suggestion: Show one line with the reason above the backup, for example 'The camera gave no picture. Here is your backup.' (R-205).

### U-28 An alarm that needs the camera can be saved without the camera permission, and nothing warns
Severity: medium · Size: medium · Checked: list without a warning seen on Android 17; editor and ring behaviour read in the code · Decision: do

Someone who skips the camera at first launch can still choose Color Hunt or OCR word hunt and save. Neither the editor nor the list says that something is missing. In the morning the alarm rings with Math instead and only says that color hunt "isn't available right now", not why.

Evidence: The only places that ask for the camera are the setup screen (ui/main/PermissionsScreen.kt:109-117) and the scan window for a registered text or code (ui/main/ScanRegistrationDialog.kt:95-104). AlarmEditScreen.kt:189-205 lets you choose any challenge and :283 saves without a check. The list only checks Permissions.critical = notifications, exact alarms, full screen (core/Permissions.kt:82, MainActivity.kt:72). ring substitution text: ui/ringing/RingingScreen.kt:116-121. Picture [list-two-permissions-missing-light](pictures/list-two-permissions-missing-light.png): a Color Hunt and an OCR alarm are listed, the card names only "Notifications". SPEC R-131 asks for permissions "during onboarding or alarm setup". See also ScanRegistrationDialog.kt:95-107, Capabilities.kt:38-42, ChallengeResolver.kt:41-45, Capabilities.kt:46-49.

Suggestion: When a chosen challenge needs a permission that is missing, show one line with an "Allow camera" button right under the challenge in the editor, and a short note on that alarm's card in the list (R-131, R-205).

### U-29 Challenge names aren't explained where you choose them
Severity: medium · Size: medium · Checked: seen on Android 17 · Decision: do

For the first alarm you pick from eight bare names: "OCR", "Color Hunt", "QR / barcode", "Memory". Nothing says what you will have to do, how long it takes or whether you must get up. Math is preselected, which can be solved in bed, so many will never discover what makes the app special.

Evidence: Picture [editor-new-light-1](pictures/editor-new-light-1.png). ui/main/AlarmEditScreen.kt:189-205 shows chips with Format.type(t) only (ui/main/Format.kt:30-40). Default Math: domain/model/Alarm.kt:44. docs/STORE.md already calls OCR "Scan text" and has a sentence for most challenges. See also AlarmEditScreen.kt:177-205.

Suggestion: Show each challenge with an icon and one sentence ("Scan text: find a word on something in the house"), rename OCR to "Scan text", and mark which ones get you out of bed (R-201, section 5 of the SPEC).

### U-30 After the last right answer the screen just closes, without a word
Severity: medium · Size: medium · Checked: seen on Android 17 and read in the code · Decision: do

When you finish the challenge the ringing screen disappears and you are back on the lock or home screen. Nothing says that you did it, that the alarm is really off, or that an "Are you up?" question will follow in a few minutes. Half asleep, you can't tell success from a crash or a snooze.

Evidence: ui/ringing/RingingScreen.kt:125-131 advances the chain and calls onChainComplete at once; the challenge is only drawn while there is a current step (123). The success words exist but are never seen: "Good morning!" in PhraseChallenge.kt:75, similar ones in MathChallenge.kt and MemoryChallenge.kt. RingingActivity.kt:162-166 finishes the screen when the session ends. Only Color Hunt pauses, 1.2 s (ColorHuntUi.kt:157-164). Picture [ringing-moment-after-success](pictures/ringing-moment-after-success.png). The wake-up check is armed silently in ring/RingingService.kt:324-328. See also ui/ringing/RingingScreen.kt:123-133.

Suggestion: Show a short closing state after the sound has stopped: done, the time, and "I'll ask if you are up at 07:05" when a check is set (R-403). It must never delay the end of the sound.

### U-31 After Snooze nothing says when the alarm comes back
Severity: medium · Size: medium · Checked: read in the code · Decision: do

Tap Snooze and the screen closes. No message, no notification and no note on the lock screen says that a snooze is running or until when. Half asleep, you can't be sure whether you snoozed or switched the alarm off.

Evidence: ring/RingingService.kt:242-274 saves the snooze, writes a log line and stops. ring/Notifications.kt has channels for ringing, fallback, sunrise, wake-up check and reminders (20-33), none for a running snooze. The list shows only the ordinary time until the next ring (ui/main/AlarmListScreen.kt:142). See also ring/RingingService.kt:235-275.

Suggestion: Say "Rings again at 07:10" as the screen closes and keep a quiet notification with that time until it rings. Don't offer switching off there without the challenge (R-400).

### U-32 Snooze and the emergency stop are in a different place in every challenge
Severity: medium · Size: medium · Checked: seen on Android 17; the overlap is calculated · Decision: do

The two controls sit wherever the challenge happens to end, so you can't learn where they are. In a series it can go wrong: after the last tile of Memory, a second tap can land on the Snooze button that has just appeared in the next step.

Evidence: Top of the Snooze text in the dumps: steps 956, Shake 980, QR 1256, Memory 1407, Math 1544; Color Hunt off the screen. The controls follow the challenge in the same column (RingingScreen.kt:123-169). With the series header added, Snooze of a Shake step covers about y 1014-1126 on the left half, where Memory's bottom row (about 1034-1240) was a moment before. See also ui/ringing/RingingScreen.kt:134-169, [ringing-moment-after-success](pictures/ringing-moment-after-success.png).

Suggestion: One fixed place at the bottom for both, the same in all eight challenges, and ignore taps for a moment after a step changes (R-206, R-400).

### U-33 The colour you are looking for and the colour you point at are far apart and small
Severity: medium · Size: medium · Checked: seen on Android 17 and compared with the specification · Decision: do

The task is to compare two colours. But the one to find is a small square above the camera picture, and the one you point at a smaller square below it. The specification promises a large swatch, and both side by side.

Evidence: docs/SPEC.md:109 (R-300: "large swatch") and :111 (R-302: "sampled swatch next to the target"). ColorHuntUi.kt:233 draws the target at 56 dp above the picture, 253 the sample at 40 dp below it; the full-width picture is between them. Picture [ringing-color-hunt-start](pictures/ringing-color-hunt-start.png).

Suggestion: Put both colours next to each other as two large touching fields, close to the camera picture (R-300, R-302).

### U-34 "Only this time" counts as a granted camera, but the permission is gone by morning
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: do

Android's camera question offers "Only this time". The setup screen then shows a tick, but Android takes that permission back soon after the app is left. The camera alarm set in the evening then rings with Math, and the person believes setup was complete.

Evidence: Picture [permission-dialog-camera-light](pictures/permission-dialog-camera-light.png) shows the three choices. core/Permissions.kt:40 and core/Capabilities.kt:55-58 only ask whether the permission is granted at this moment. No text in the app mentions "While using the app" or "Only this time" (search over app/src/main). On the emulator: "Only this time", home, screen off. The permission was gone after 60 to 80 seconds.

Suggestion: Say before asking: choose "While using the app", because the alarm needs the camera in the morning. Check again when the app is opened, and show the note from U-28 on affected alarms (R-131, R-145).

### U-35 The missing exact-alarm warning isn't blocking, as the spec asks, and scrolls away
Severity: medium · Size: small · Checked: card seen on Android 17 for notifications; behaviour for exact alarms read in the code · Decision: do

Without the exact-alarm permission (Android 12) no alarm rings at all. The app shows this in a small card that is the first entry of the list and disappears when you scroll. You can go on adding and saving alarms that will never ring.

Evidence: ui/main/AlarmListScreen.kt:89-100: the card is an ordinary item of the LazyColumn and as wide as its text. onAdd and Save don't check anything (AlarmListScreen.kt:86, AlarmEditScreen.kt:283). SPEC R-123: "the app shows a blocking banner and guidance". Picture [list-permission-missing-light](pictures/list-permission-missing-light.png) shows size and place of the same card.

Suggestion: Keep the warning fixed above the list at full width, with a filled button. For exact alarms also ask for the permission when an alarm is saved or switched on (R-123).

### U-36 "Alarms may not ring" is shown for three different problems, and is wrong for two
Severity: medium · Size: small · Checked: seen on Android 17 for notifications; the rest read in the code · Decision: do

With notifications off, the list says "Alarms may not ring. Missing: Notifications". In fact the alarm sounds, but its screen may not open and you have to open the app to stop it. With only the full-screen alarm off, the alarm sounds and its notification can be tapped. The setup screen explains the first case; the list doesn't. For exact alarms, where the alarm really stays silent, the words are the same.

Evidence: ui/main/AlarmListScreen.kt:94-96 has one text for all of Permissions.critical (core/Permissions.kt:82). The correct explanation is in ui/main/PermissionsScreen.kt:130-136, and DECISIONS ADR-025 says the ring goes on without notifications. Picture [list-permission-missing-light](pictures/list-permission-missing-light.png).

Suggestion: Say per problem what will happen. Exact alarms: "Alarms won't ring". Notifications: "The alarm rings, but its screen may not open. Open Ultimate Alarm to stop it". Full screen: "The alarm rings, but you must tap its notification to open it" (R-123, R-130, ADR-025).

### U-37 With large text the battery card breaks into pieces of words
Severity: medium · Size: small · Checked: unit test (layout rendered at 360x640 dp and 390x844 dp, 200 % font) · Decision: do

With the largest font on a small phone, the button "Open settings" takes nearly the whole width. The explanation next to it is left with two or three letters per line: "Ba / tte / ry / op / ti ...". One sentence becomes taller than the screen, and "Done" ends up about ten screens down.

Evidence: ui/main/PermissionsScreen.kt:96-119 puts icon, text and button in one row; the button is measured first and the text gets the rest. Measured by rendering PermissionsScreen in a Robolectric test with nothing granted: at 360x640 dp and 200 % the text column is 36 dp wide, the title 378 dp and the sentence 825 dp tall, "Done" starts at 6274 dp. At 390x844 dp and 200 %: 66 dp wide, sentence 450 dp tall. At 130 %: 112 dp wide. To repeat: wrap PermissionsScreen in a Density with fontScale 2 and read getUnclippedBoundsInRoot. The test scales all sizes evenly, a phone scales larger ones slightly less. The pictures [large-text-small-phone-setup](pictures/large-text-small-phone-setup.png)* don't show it because everything was granted there. "Open settings" also appears on every card refused for good.

Suggestion: Put the button under the text, always or from about 130 % font size, as the ringing screen already does with its controls, and add a picture test at 200 % (R-207).

### U-38 Setup marks required and optional permissions the same
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: do

Six cards look alike, and four of them carry the same red warning sign at first launch. Nothing says that notifications are needed for every alarm, while camera and physical activity only matter for certain challenges. A newcomer either grants everything blindly or gives up on all of it.

Evidence: Pictures [first-launch-light](pictures/first-launch-light.png) and [first-launch-light-end](pictures/first-launch-light-end.png): red triangles at Notifications, Camera, Physical activity and Battery. ui/main/PermissionsScreen.kt:93-101 uses one icon and the error colour for every AppPermission, although core/Permissions.kt:81-82 already knows which are critical. Without the activity permission steps are still counted with the motion sensor (sensors/MotionSensors.kt:42-49), so the red sign overstates it.

Suggestion: Two groups: "Needed so that alarms work" and "Only for some challenges", the second without a warning colour and asked for when such a challenge is chosen (R-130, R-131).

### U-39 The battery button opens a long list of all apps with no word on what to do there
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: do

"Open settings" leads to the phone's general battery list, not to this app. You have to find Ultimate Alarm among all your apps and know which of the choices is right. The card doesn't tell you either.

Evidence: core/Permissions.kt:74 uses ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, which carries no app name; all other pages get the package (:68-77). The card's only text is "Stops the phone from delaying or killing the alarm." (core/Permissions.kt:23). SPEC R-132 asks for this prompt plus guidance. The page that opens is called "App battery usage" and lists all apps from A to Z; Ultimate Alarm is not among the first ones on the screen. Picture: [permissions-battery-page](pictures/permissions-battery-page.png).

Suggestion: Write the steps on the card: "Choose All apps, find Ultimate Alarm, choose Don't optimise". Or open the app's own page and name the battery entry there (R-132).

### U-40 A settings page that a phone doesn't have crashes the app during setup
Severity: medium · Size: small · Checked: read in the code; no such phone at hand · Decision: do

Some phones lack one of the settings pages the buttons lead to; Android's own documentation warns about it. Tapping "Open settings" would then close the app with an error, possibly within the first minute.

Evidence: ui/main/PermissionsScreen.kt:115 and ui/main/ScanRegistrationDialog.kt:102 call startActivity without catching anything. No ActivityNotFoundException or resolveActivity in app/src. It concerns above all the pages for full-screen alarms, exact alarms and battery (core/Permissions.kt:70-74). Android's reference for these Settings actions says that a matching activity may not exist and to guard against it.

Suggestion: Open these pages through one helper that falls back to the app's details page and then to the general settings, with a unit test for the missing page (R-130, R-132).

### U-41 The editor opens with the keyboard over the form, and Save is at the very end
Severity: medium · Size: small · Checked: seen on the emulator pictures; read in the code · Decision: do

Opening an alarm brings up the number keyboard at once and hides about 40 % of the form, and nearly all of it with large text on a small phone. To save, you must close it and scroll past every setting, even if you only changed the time.

Evidence: ui/main/AlarmEditScreen.kt:161 uses TimeInput, whose hour field takes the focus by itself; line 283 puts Save as the last item of the scrolling column. Pictures: [editor-new-light-keyboard](pictures/editor-new-light-keyboard.png); [large-text-small-phone-editor-keyboard](pictures/large-text-small-phone-editor-keyboard.png) (only the time and the word "Repeat" are left); [turned-editor-keyboard](pictures/turned-editor-keyboard.png) (the days are the last thing that fits).

Suggestion: Do not focus the time field on opening (or use the dial, with typing as an option), and keep Save always visible in the top bar or a bottom bar.

### U-42 A mistyped time can be saved, and becomes a different time
Severity: medium · Size: small · Checked: unit test that types into the time field; saving read in the code · Decision: do

If you type an hour or minute that does not exist, such as 25 or 75, a small message appears under the field, but Save still works. It stores the last valid number instead, so 25 becomes 2 o'clock. An emptied hour field becomes midnight with no message at all. Save is far below, where the message is out of sight. The alarm would then ring at a time you never entered.

Evidence: ui/main/AlarmEditScreen.kt:118 builds the time from `time.hour` and `time.minute` with no validity check, and Save (283) is always active. A test that typed into Material 3 1.5.0's TimeInput gave: hour field 25, state hour 2, message "Hour must be 0–23"; minute field 75, state minute 7, message "Minute must be 0–59"; hour field emptied, state hour 0, no message. The library offers `isInputValid`, which the app does not call. On the emulator the hour field could not be filled this way by command, so the wrong ring time itself was not seen.

Suggestion: Switch Save off while `isInputValid` is false or a field is empty, and say next to Save that the time is not complete. Add a test that types 25.

### U-43 Going back discards all changes without asking
Severity: medium · Size: small · Checked: read in the code · Decision: do

The arrow at the top and the phone's Back leave the editor at once and drop everything you changed. Because Save is far down at the end, it is easy to leave believing the alarm was saved.

Evidence: AlarmEditScreen.kt:148 calls onBack directly; MainActivity.kt:104 and 132 make that a plain popBackStack. There is no BackHandler and no comparison with the original alarm.

Suggestion: If something changed, ask "Save changes?" with Save, Discard and Keep editing. Leave at once if nothing changed.

### U-44 Editing a skipped alarm quietly brings the skipped day back
Severity: medium · Size: small · Checked: read in the code · Decision: do

If you skipped tomorrow's alarm and then change only its label or sound settings, saving removes the skip. The alarm then rings on the day you wanted to sleep in.

Evidence: AlarmEditScreen.kt:117-124 sets `skipUntil = null` on every save, whatever was changed, and the editor does not mention a skip.

Suggestion: Keep the skip when time and days are unchanged. If they changed, say "The skip for tomorrow was removed" (R-103). Move this rule to :domain with a unit test.

### U-45 The list does not say that an alarm is snoozed
Severity: medium · Size: small · Checked: read in the code · Decision: do

During a snooze the card still shows the normal alarm time and only a short countdown. Someone half asleep cannot tell whether that is the snooze or a new alarm.

Evidence: AlarmListScreen.kt:127-142 shows time, label, days, challenge and Format.until; snoozedUntil and snoozeCount are never read there.

Suggestion: Show "Snoozed until 07:09 (1 of 3)" on the card.

### U-46 Easy, Normal and Hard are not explained
Severity: medium · Size: small · Checked: seen in the pictures and read in the code · Decision: do

The editor offers three levels but, except for the number of steps, never says what they change. You learn only when the alarm rings that Hard means 4 sums in several steps or 70 shakes.

Evidence: AlarmEditScreen.kt:206-207 shows only the three chips. The real values are in DifficultyPresets.kt: Math 3 single-digit, 3 two-digit or 4 multi-step sums; 20, 40 or 70 shakes; 4, 6 or 8 memory tiles; 70, 85 or 93 % colour match.

Suggestion: Show one line for the chosen challenge and level, such as "Hard: 4 multi-step sums", taken from DifficultyPresets so it cannot go out of date (R-202).

### U-47 The text or code can change just as you tap "Use this"
Severity: medium · Size: small · Checked: read in the code · Decision: do

The suggestion follows every camera picture, so the text under your finger may already be a different one when you tap. With several codes in view, the app takes whichever comes first. You could register the wrong object and be unable to match it in the morning.

Evidence: ScanRegistrationDialog.kt:124-143 replaces the suggested text with each new picture; line 153 takes `codes.firstOrNull()`. Tapping stores it at once and closes the window, with no second look.

Suggestion: Hold a reading still once it stays the same for a moment, then ask "Use this?" with "Scan again". With several codes, take the one nearest the centre, as the text scan does.

### U-48 "No alarm set" is cut off in the widget
Severity: medium · Size: small · Checked: seen in the picture at the default size · Decision: do

At its normal size the widget has no room for "No alarm set": the second line is cut off. This is the message that matters most, because nothing will ring.

Evidence: Picture [widget-no-alarm](pictures/widget-no-alarm.png). surfaces/NextAlarmWidget.kt:40-43 uses the same 28 sp bold style for this sentence as for a time; the default size is 2x1 cells (next_alarm_widget_info.xml).

Suggestion: Give the empty state its own smaller text style so it fits a 2x1 widget, also with large system text (R-501, R-207).

### U-49 The bedtime setting never says when the reminder will come
Severity: medium · Size: small · Checked: seen in the pictures; code read · Decision: do

After switching the reminder on, nothing shows the resulting time. The screen also does not say when no reminder can come because no alarm is set or notifications are off.

Evidence: Pictures [settings-light](pictures/settings-light.png) and [settings-bedtime-on-light](pictures/settings-bedtime-on-light.png). ui/extras/SettingsScreen.kt:116-131 shows only the switch, the target sleep and a slider.

Suggestion: Add one line under the slider: "Next reminder: tonight 10:45 pm", or the reason there is none, with a button to fix it (R-500).

### U-50 "Avg. challenge" also counts the time before anyone starts the challenge
Severity: medium · Size: small · Checked: read in code · Decision: do

The number is the time from the first sound until the alarm is stopped. Someone who sleeps through ten minutes of ringing and then solves the challenge in 20 seconds gets more than ten minutes as challenge time.

Evidence: data/StatsRecorder.kt:37 stores Duration.between(startedAt, at); ring/RingingService.kt:110 and 301 pass the start of the ring. The tile is ui/stats/StatsScreen.kt:93. R-502 asks for the average challenge time.

Suggestion: Either rename the tile to "Time to stop the alarm", which the data already supports, or also store the first touch and measure from there (R-502).

### U-51 "OCR" and "Registered text" are technical names for scanning text
Severity: medium · Size: small · Checked: texts read · Decision: do

The challenge is called "OCR" and its choice "OCR mode". Few people know the word. The draft store page already calls it "Scan text".

Evidence: ui/main/Format.kt:38; ui/main/AlarmEditScreen.kt:242-247; core/Permissions.kt:21 ("Color Hunt, OCR and QR challenges"); docs/STORE.md uses "Scan text".

Suggestion: Name it "Scan text" everywhere, with the choices "My own label" and "Find a word", and "No label scanned yet" instead of "No text registered".

### U-52 With the phone sideways, Color Hunt shows only a strip of the camera picture
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: do

Sideways, the camera square is as wide as the screen and therefore much taller than it. You see only its top edge, not the aiming mark in the middle, nor the match, nor Lock in. The text and code scanners use the same kind of box.

Evidence: Picture [turned-ringing-color-hunt](pictures/turned-ringing-color-hunt.png); its dump lists only the clock, "Wake up!", "Find: Leaf green" and the colour code. ColorHuntUi.kt:240-243 and ScanPreview.kt:33-38 use full width with aspect ratio 1 and no height limit.

Suggestion: Limit the camera box to a share of the visible height, or put picture and controls side by side when the screen is wider than high (R-300, R-302).

### U-53 "Complete the challenge to snooze" can't be taken back
Severity: medium · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

If an alarm needs a challenge to snooze, one tap on Snooze switches the whole ring to snoozing. There is no way back: you do the full challenge and only get 10 minutes for it, although the same work would have switched the alarm off. A tap by accident costs you a second round.

Evidence: RingingScreen.kt:140-142 sets snoozeMode and nothing in the screen ever clears it; the button then disappears (136). RingingActivity.kt:184-188: the finished chain snoozes instead of dismissing. Pictures [ringing-snooze-needs-challenge-start](pictures/ringing-snooze-needs-challenge-start.png) and -asking.

Suggestion: Keep a visible "Switch it off instead" in place of the Snooze button; or ask after the challenge: off, or 10 more minutes (R-400).

### U-54 An alarm that is off is still called "enabled" by the screen reader
Severity: medium · Size: small · Checked: seen in the accessibility dump on Android 17 and read in the code; not listened to with TalkBack · Decision: do

The switch of every alarm is named "Alarm at 05:45 enabled", also when the alarm is off. TalkBack adds the real state, so a blind person hears both "enabled" and "off" for the same alarm. The card itself never says off or skipped in words.

Evidence: ui/main/AlarmListScreen.kt:138 sets contentDescription = "Alarm at $time enabled" whatever alarm.schedule.enabled is. [list-light](pictures/list-light.png).xml: the 05:45 switch has checked=false and its label is "Alarm at 05:45 enabled"; 06:30 has checked=true and the same wording. The card texts (lines 132-142) hold time, label, days, plan and countdown, but no word for off or skipped. [list-skipped-light](pictures/list-skipped-light.png).xml: only "Undo skip" and "in 1 d 5 h" hint at the skip.

Suggestion: Name the switch "Alarm at 05:45, Early flight" and let the switch state say on or off. Put "Off" or "Skipped until Monday" as text on the card, so everyone gets it. Touches R-207.

### U-55 The screen reader stays silent when Color Hunt is too dark or the backup button appears
Severity: medium · Size: small · Checked: read in the code; the texts are seen in the picture and dump, not listened to with TalkBack · Decision: do

In a dark bedroom a blind person hears only a low match, such as "Match 0 percent, close to Charcoal", and concludes the colour is wrong. In fact it is too dark, "Lock in" is switched off and no try can count. The warning and the button for the backup challenge appear further down without being spoken. The same goes for the backup button when scanning text or a code.

Evidence: ui/challenge/ColorHuntUi.kt:291-293 (dark warning) and 308-312 (backup button) have no liveRegion. Line 262 has one for the match, line 326 for the result card. ui/challenge/ScanChallenges.kt:132-134: the backup offer after 60 s has none either. "Lock in" is disabled in the dark (ColorHuntUi.kt:305), so the spoken "Too dark to grade" in ColorHuntText.kt cannot normally be reached. Pictures and dumps: [ringing-too-dark-offer](pictures/ringing-too-dark-offer.png), [ringing-color-hunt-black](pictures/ringing-color-hunt-black.png). The texts can be found by swiping on.

Suggestion: Make the dark warning a polite live region. While it is dark, speak "Too dark" instead of the percentage. Announce the backup offer once when it appears, in Color Hunt and in both scan challenges. Touches R-207 and R-308.

### U-56 The sliders in the editor have no name and are read as percentages
Severity: medium · Size: small · Checked: seen in the accessibility dumps; how the value is read follows from the library code · Decision: do

The sliders for the number of snoozes, the volume ramp and the steps have no name. A blind person hears something like "60 percent, slider" where the screen says "Max snoozes: 3". While moving the slider they don't hear the number they are setting.

Evidence: [editor-new-light-2](pictures/editor-new-light-2.png).xml: SeekBar [12,1050] and [editor-new-light-end](pictures/editor-new-light-end.png).xml: SeekBar [12,994], both with empty text and content-desc. ui/main/AlarmEditScreen.kt:231-238 (steps), 260 (snoozes) and 271 (ramp) pass no semantics. Compose ui 1.13.1 fills in a percentage (template_percent) when no stateDescription is set, and the app sets none anywhere. The settings slider has a name (ui/extras/SettingsScreen.kt:130), but the percentage is still added to it.

Suggestion: Give each slider a contentDescription ("Max snoozes") and a stateDescription with the real value ("3", "30 seconds", "60 steps", "8 hours"). Touches R-207.

### U-57 After 15 minutes the plain emergency stop isn't offered to phone aids or an external keyboard
Severity: medium · Size: small · Checked: seen in the accessibility dump and read in the code; not tried with Switch Access, Voice Access, TalkBack or a keyboard · Decision: do

After 15 minutes of ringing one tap on "Emergency stop" should end the alarm. Phone aids such as Switch Access are told only about a long press, and that opens the sum instead, so their users still have to solve it. The button isn't announced as a button, and with an external keyboard it can't be reached at all.

Evidence: [ringing-emergency-after-15-min](pictures/ringing-emergency-after-15-min.png).xml: the node "Emergency stop" has long-clickable=true, but clickable=false and focusable=false. ui/ringing/RingingScreen.kt:190-196 defines only onLongClick, which always calls onLongPressDone() (the sum), also when timeOk is true. The real tap is handled in raw pointerInput (197-202), which accessibility services don't see. No role is set. R-206 promises dismissal after escapeAfterMinutes without a sum.

Suggestion: Once timeOk is true, add role = Role.Button and onClick { onTimeEscape() } and drop the long press. Before that, keep the long press action. Make the box focusable and let Enter work. Touches R-206 and R-207.

### U-58 "Are you up?" gives everyone 60 seconds, also people who need longer
Severity: medium · Size: small · Checked: read in the code; the notification is seen in the pictures · Decision: do

The wake-up check must be answered within 60 seconds or the alarm rings again with its challenge. Finding the phone, opening the notifications and moving to "I'm up" takes much longer with a screen reader or switches. Someone who is awake can then be punished for being slow, and the time can't be changed.

Evidence: wake/WakeCheckNotifier.kt:31 and 55 always use WakeUpCheckPolicy() with its default. Domain schedule/WakeUpCheck.kt:15-19: confirmWindowSeconds is 60 and could be 10 to 600, but the editor offers only the delay (ui/main/AlarmEditScreen.kt:276-277). The text "Tap within 60 seconds" is fixed in strings.xml. The app never asks Android for the user's preferred time to act. WCAG 2.2.1 wants time limits to be adjustable.

Suggestion: Extend the window, for example to 3 minutes, when a screen reader or switch access is on, or use AccessibilityManager.getRecommendedTimeoutMillis (Android 10 and later). Put the real time into the notification text. Changes R-403.

### U-59 Colour-blind people aren't told which colour the camera sees, though the app knows it
Severity: medium · Size: small · Checked: read in the code; the missing text is seen in the pictures · Decision: do

Color Hunt works out the name of the colour in view, but gives it only to screen readers ("close to Olive"). Everyone else sees a small square and a percentage. Someone who mixes up red and green can't tell which way they are off and has to try objects blindly while the alarm rings. The easier 55 % target is also only for screen reader and switch users.

Evidence: ui/challenge/ColorHuntUi.kt:255-264: near = Palette.nearest(sample).name goes only into contentDescription; the visible text is "Match $pct %". [ringing-color-hunt-start](pictures/ringing-color-hunt-start.png).xml: text "Match 0 %", description "Match 0 percent, close to Purple". The result card (ColorHuntText.kt) says only "Try something closer." The editor says nothing about colour vision.

Suggestion: Show the name for everyone under the match ("Looks like: Olive") and in the result card ("This is olive, you need tomato red"). It also helps people with normal sight. Touches R-302 and R-306.

### U-60 Math doesn't say aloud what has been typed
Severity: medium · Size: small · Checked: read in the code and in the accessibility dump; not listened to with TalkBack · Decision: do

A blind person typing an answer on the number pad gets no spoken confirmation of what now stands in the answer line. A key that missed or counted twice is noticed only after "Submit", or by swiping all the way back up. Math is also what replaces Shake and Activity for them, so it matters more than most screens.

Evidence: ui/challenge/MathChallengeUi.kt:57-61: the answer line has only a contentDescription ("Your answer: …") and no liveRegion, while the problem (line 53) and the message (line 74) have one. domain challenge/AccessibleAlternative.kt:31 makes Math the substitute for Shake and Activity; R-360 makes it the default backup.

Suggestion: Make the answer line a polite live region that speaks "40" after each key, "empty" after deleting, and "minus 5" for negative numbers. Touches R-207 and R-360.

### U-61 The typing challenge opens a password keyboard, which may not speak its letters
Severity: medium · Size: small · Checked: read in the code; what the keyboard speaks is unverified, it needs a screen reader · Decision: do

To switch off autocorrect, Type a phrase asks for a password keyboard. Many keyboards then hide what a blind person touches and say "dot" instead of the letter, unless headphones are in or speaking passwords is allowed. Finding the keys for a whole sentence would then be guesswork.

Evidence: ui/challenge/ClassicChallenges.kt:73 uses KeyboardType.Password. In the Compose version used this gives input type 129 (text plus password variation). KeyboardType.PasswordVisible exists beside it and gives 145 (visible password). AccessibleAlternative.kt lists PHRASE as already accessible ("typed input").

Suggestion: Use KeyboardType.PasswordVisible: it also asks for no suggestions, but tells the keyboard that the text is not secret. Check with Gboard and TalkBack that autocorrect stays off and letters are spoken. Touches R-207 and R-361.

### U-62 People who can't lift the phone still get the camera challenges
Severity: medium · Size: small · Checked: read in the code · Decision: do

With switch access on, only Shake and Activity are replaced by Math. Color Hunt, text and code scanning stay, although the phone must be carried to an object and aimed. The way out to the backup appears only after 60 seconds when scanning, and in Color Hunt only when it's dark. The store text promises that every challenge has an alternative that works with switch access.

Evidence: domain challenge/AccessibleAlternative.kt: COLOR_HUNT is Relaxed; OCR and QR_BARCODE are SpokenGuidance, which changes nothing for switch users because speech is tied to touch exploration (ui/challenge/ScanChallenges.kt:138-141). CameraWatchdog.kt: OFFER_BACKUP_AFTER_MS = 60_000. ui/challenge/ColorHuntUi.kt:308: offered only when too dark. docs/STORE.md, section "Accessible".

Suggestion: With switch access on, show the "Do the backup challenge instead" button from the start in all three camera challenges. The backup is still a challenge, so R-204 holds. Extends R-200 and ADR-025.

### U-63 "Delete" and "Skip next" don't say which alarm they belong to
Severity: medium · Size: small · Checked: seen in the accessibility dump · Decision: do

With four alarms a screen reader reads "Delete, button" four times with no time attached. Voice control sees four buttons of the same name. Since one tap deletes without asking, picking the wrong one costs an alarm.

Evidence: [list-light](pictures/list-light.png).xml: the nodes "Delete" at [64,566], [231,964] and [64,1362] all have only the text "Delete". ui/main/AlarmListScreen.kt:146-151: TextButtons without contentDescription. The card's own click has no label either (line 128), so it isn't announced as editing.

Suggestion: Speak "Delete alarm at 06:30" and "Skip next, alarm at 06:30", and give the card onClickLabel "Edit". In the new list, also offer skip and delete as custom actions on the card, so each alarm is one stop. Touches R-207.

### U-64 No headings, so a screen reader must step through the whole editor
Severity: medium · Size: small · Checked: read in the code; stops counted in the accessibility dumps · Decision: do

Screen reader users normally jump from heading to heading. The app marks none, so getting to "Snooze" or "Save" means swiping past the time, seven days, eight challenges and every other choice. The editor has more than 45 controls, and Save is the very last.

Evidence: A search for heading(), paneTitle and isTraversalGroup in app/src/main finds nothing. Section() in ui/main/AlarmEditScreen.kt:289-296 is plain coloured text; the titles in SettingsScreen.kt:116 and 133 and StatsScreen.kt:100 and 127 are too. [editor-new-light-1](pictures/editor-new-light-1.png).xml alone has 25 focusable nodes on the first screenful.

Suggestion: Add semantics { heading() } to Section() and use that one component for the titles in settings and statistics. Give each screen a paneTitle, so changing screens is announced. Touches R-207.

### U-65 "Pick one" choices are announced as checkboxes without saying what they are for
Severity: medium · Size: small · Checked: seen in the accessibility dumps; the role is read in the library · Decision: do

Difficulty, backup, vibration, pre-alarm and snooze length allow one choice each, but are read as checkboxes, as if several could be ticked. The group's name isn't part of the choice. "Math" exists twice in the form, as challenge and as backup, and "5 min", "10 min" and "15 min" exist for snooze and for pre-alarm, all sounding the same.

Evidence: ui/main/AlarmEditScreen.kt:310-321: Choice() lays out FilterChips in a FlowRow without selectableGroup or a group label; Material's FilterChip has the checkbox role. "Math" is at [32,1230] in [editor-new-light-1](pictures/editor-new-light-1.png).xml as the challenge and at [32,766] in [editor-new-light-2](pictures/editor-new-light-2.png).xml as the backup. "5 min", "10 min" and "15 min" are at [314,1166], [462,1166] and [32,1262] in [editor-new-light-2](pictures/editor-new-light-2.png).xml for the snooze, and at [149,1003], [297,1003] and [461,1003] in [editor-new-light-3](pictures/editor-new-light-3.png).xml for the pre-alarm.

Suggestion: In Choice(), use Modifier.selectableGroup() and Role.RadioButton and speak the group with the option ("Backup: Math"). Keep checkboxes for days and for Chain and Random. Touches R-207.

### U-66 The "Tap to open the challenge" banner covers the clock on the ringing screen
Severity: medium · Size: small · Checked: seen on an emulator (two pictures); cause read in the code · Decision: do

When an alarm rings while the phone is in use, a notification banner lies over the top of the ringing screen and stays there. It hides the clock and asks the person to open the screen they are already on. After a crash only this banner comes back, not the ringing screen.

Evidence: [ringing-emergency-after-15-min](pictures/ringing-emergency-after-15-min.png) shows the banner over the clock 16 minutes into a ring; [notification-ringing-popup-light](pictures/notification-ringing-popup-light.png) shows the banner alone on the home screen; five seconds later the ringing screen had still not opened by itself. ring/Notifications.kt:98-117 posts a high-importance notification with a full-screen intent. RingingService.kt:73 and 126 post it again on every command and once the alarm has loaded, without setOnlyAlertOnce. The direct start of the screen (RingingService.kt:224-233) is one that Android can block in the background.

Suggestion: Once the ringing screen is in front, replace the notification with a quiet one without a full-screen intent, and switch back when the person leaves the screen. Touches R-140.

### U-67 The large clock on the ringing screen stands still
Severity: medium · Size: small · Checked: seen on an emulator; cause read in the code · Decision: do

The large clock keeps showing the minute in which the screen was opened. Someone who needs several minutes for the challenge believes that it is earlier than it is.

Evidence: Seen: 04:45 at 04:47. In [ringing-emergency-after-15-min](pictures/ringing-emergency-after-15-min.png).xml the large clock says 07:01 while the picture's status bar says 7:16. ui/ringing/RingingScreen.kt:93 reads LocalTime.now() once in the body. The one-second timer (74-81) changes 'now', but only the block with the buttons reads it (156), so only that block is redrawn.

Suggestion: Make the clock text from the ticking 'now' value, and add a test that moves the time forward by a minute.

### U-68 Color Hunt says 'too dark' when a dark target fills the picture
Severity: medium · Size: small · Checked: unit test · Decision: do

Charcoal is one of the Easy colours. If someone goes close enough that the right object fills the picture, the app says it is too dark and switches Lock in off, although the room is bright.

Evidence: domain/color/ColorHuntEngine.kt (onFrame, lockIn) compares the mean brightness of the whole picture with one fixed limit (Sampling.kt:87-92). In a test, a picture filled with the exact target #2E2E30 has brightness 0.027 and counts as too dark. Chocolate brown and Navy (both 0.034) are just above the limit, so slightly darker real objects fail too.

Suggestion: For dark targets, lower the limit to below the target's own brightness, or take Charcoal out of the palette (R-307, R-308).

### U-69 The edit page doesn't say which challenges get you out of bed
Severity: medium · Size: small · Checked: read in the code · Decision: do

Math, phrase, Memory and Shake can all be done lying down, and word hunt works with a book on the nightstand. The person choosing sees eight equal buttons and learns this only the next morning.

Evidence: ui/main/AlarmEditScreen.kt:189-205 lists the challenges by name only, and the help text (lines 181-188) explains only Single, Chain and Random.

Suggestion: Add one short line to each challenge, such as 'Gets you up' or 'Can be done in bed', and suggest a chain if only bed challenges are chosen.

### U-70 Shake doesn't tell you when you shake too gently
Severity: medium · Size: small · Checked: read in the code · Decision: do

Shakes that are too weak are ignored without a word. The number simply stays the same, so the person can't tell whether the app is broken or they need to shake harder.

Evidence: ui/challenge/MotionChallenges.kt:207 returns without any message for a shake that isn't counted, and the text on line 223 never changes. An existing test shows the case: shaking that counts about 40 times on Easy and Normal counts 0 times on Hard (domain/src/test/kotlin/com/ultimatealarm/domain/activity/TraceTest.kt, shakeCounter).

Suggestion: Show 'Harder!' when movement is there but stays below the limit, or show the strength as a bar (R-362).

### U-71 On Arabic, Hebrew and Persian phones the number pad is mirrored
Severity: medium · Size: small · Checked: seen on Android 17 in Hebrew, and in a unit test in Arabic, Hebrew and Persian · Decision: do

The keys read 3 2 1, 6 5 4, 9 8 7, with Delete at the left and minus at the right. Phone keypads are not mirrored in these countries, so half-asleep fingers hit the wrong key.

Evidence: ui/challenge/MathChallengeUi.kt:77-92 lays the keys out in rows that follow the layout direction. Measured at 390 dp: key 1 at x 255-358, key 3 at x 32-136. With the direction forced to left-to-right, 1 is at the left again. Picture: [ringing-math-hebrew](pictures/ringing-math-hebrew.png).

Suggestion: Keep the number pad left to right in every language. Also use this for the keypad planned for the emergency question (R-360, R-206).

### U-72 Counters, negative answers and snooze steps read backwards on right-to-left phones
Severity: medium · Size: small · Checked: unit test (screens and sample texts rendered in Hebrew and Arabic) · Decision: do

"0 / 40" shakes becomes "40 / 0", a typed answer of −23 is shown as "23−", and snooze lengths "10 → 7 → 5 min" look like 5, then 7, then 10. Full stops jump to the front of English sentences, and "10 d" becomes "d 10".

Evidence: ui/challenge/MotionChallenges.kt:57 (counter), ui/main/AlarmEditScreen.kt:262 (snooze lengths), ui/stats/StatsScreen.kt (tiles). Pure digits and signs have no direction of their own, so they follow the mirrored layout. A chain such as "Math → OCR" and the colour code stay correct.

Suggestion: Set the direction of these texts to left to right, or solve it for the whole app as in U-73.

### U-73 Screens are mirrored for right-to-left languages although every word is English
Severity: medium · Size: small · Checked: unit test (list, editor, statistics, settings, permissions, nap and ringing screens rendered in Arabic, Hebrew and Persian) · Decision: do

A phone set to Arabic, Hebrew or Persian gets English text aligned to the right in mirrored screens. That helps nobody and causes the reversed sums, keys and counters. It also swaps Snooze and the emergency stop.

Evidence: app/src/main/AndroidManifest.xml:35 has supportsRtl="true" and docs/STRINGS.md:13 presents this as ready. There is no translation in the app. On the ringing screen in Arabic the emergency stop is at x 16-189 and Snooze on the right. The statistics chart also turns round, with today at the left. No screenshot test uses a right-to-left language.

Suggestion: Until there is a translation, fix the layout direction to left to right in both themes (UltimateAlarmTheme and RingingTheme) or turn supportsRtl off. When Arabic or Hebrew is translated, switch it on together with the exceptions in U-08 to U-72 and picture tests. Correct docs/STRINGS.md.

### U-74 On phones not set to English, two languages are mixed on one screen
Severity: medium · Size: small · Checked: unit test (rendered in German, Japanese, Russian, Turkish, Thai, Arabic, Persian and Hebrew) · Decision: do

Days, dates and the words under the time picker follow the phone, everything else is English: "Repeat: Mo. Di. Mi.", "Stunde / Minute", "Work · 月 水 金". On an Arabic phone the editor shows the time as ٠٧:٠٠ while the list shows 07:00. A screen reader set to one language then reads both.

Evidence: ui/main/AlarmEditScreen.kt:161 (Material time picker, which brings its own translations and digits) and :168, ui/main/Format.kt:17, surfaces/NextAlarmSurfaces.kt:36, ui/stats/StatsScreen.kt:129. app/build.gradle.kts sets no language filter, so the libraries' translations are all packed in. In Arabic the nap window says "Nap alarm set for 2:16 ص."

Suggestion: Until the app is translated, keep only English library texts (androidResources.localeFilters) and use English day names; keep the phone's own date order and 12/24-hour setting. Drop both again with the first translation (docs/STRINGS.md).

### U-75 On an opened foldable or a tablet the camera box is so large that the controls fall off the screen
Severity: medium · Size: small · Checked: unit test (rendered without a camera picture) · Decision: do

The camera box is always a square as wide as the screen. On an opened foldable held upright, Color Hunt's match value, flashlight and Lock in are below the edge. On a tablet lying sideways only the top half of the picture is visible.

Evidence: ui/challenge/ScanPreview.kt:33-38 and ui/challenge/ColorHuntUi.kt:240-243. At 673x841 dp the match text is at 840-873 and Lock in at 948-972, with the visible area ending at 817. At 1280x800 dp the box is 1216 dp high and Lock in is at 1555. In the upper half of a split screen (411x450 dp) the match text starts at 578. The sideways phone is already described in U-52; this shows that keeping the phone upright does not solve it.

Suggestion: Limit the box to the free height minus the controls, and to about 400 dp, at every size and not only sideways (R-300, R-302, R-322).

### U-76 In a low window the emergency question loses its sum and its answer field
Severity: medium · Size: small · Checked: unit test with a copy of the dialog, a plain box standing in for the text field; the keyboard was only imitated by a lower window · Decision: do

When little height is left, the emergency window shows its title and "Stop alarm", but not the sum or the field to answer it. This probably happens on a sideways phone as soon as the keyboard opens, and in a small split screen with large text. The alarm then cannot be stopped this way.

Evidence: ui/ringing/RingingScreen.kt:246-275: the texts and the field are in a Column that does not scroll, and the window gives the buttons their room first. Measured: 844x190 and 411x200 dp at 100 % text: sum and field get 0 dp. 411x300 at 200 %: 20 of 47 dp of the sum, field 0. 360x340 at 200 %: 22 dp of the sum, field 0. Everything fits at 411x300 at 100 %, and at 844x390 at 100 % and 200 % without a keyboard.

Suggestion: Let the content scroll and shorten the sentence, or better ask the question on the ringing screen itself with the app's own number keys, so that no keyboard is needed (R-206, U-142).

### U-77 In a small split screen the nap window hides some or all of its times
Severity: medium · Size: small · Checked: unit test (nap window rendered at heights of 300 to 450 dp) · Decision: do

In a low window the lower buttons are missing without any hint that there are more. With the largest text only "Ring in:" is left, with no time to choose. The window cannot be scrolled.

Evidence: ui/extras/NapDialog.kt:31-38: Column and FlowRow without scrolling. With a nap already set: at 411x300 dp and 100 % 60 and 90 min get no height and 45 min is squeezed; at 200 % none of the six can be used. At 411x350 and 200 % 45, 60 and 90 are gone, at 411x400 and 200 % 90 is gone. From 411x450 dp and on all upright phones, also at 200 %, all six fit.

Suggestion: Make the content of the window scroll, or offer the times in a sheet from the bottom that scrolls (R-207).

### U-78 With large text the Color Hunt history breaks colour names into single letters
Severity: medium · Size: small · Checked: unit test (statistics rendered at 130, 150 and 200 % text) · Decision: do

The date keeps its full width and the colour name gets what is left. At the largest text "Leaf green: 88%" is split over many lines, one row becomes a third of the screen high, and the list gets endless.

Evidence: ui/stats/StatsScreen.kt:131-139: two dots, name with the remaining width, date, all in one row. At 200 %: 390x844 dp, name 72 dp wide and 210 dp high, ten entries make 2448 dp of scrolling; 360x640 dp, 42 dp wide and 294 dp high; 320x568 dp, one letter per line and the date printed over it. At 130 % the name already takes two lines. Same pattern as U-37 on the setup screen.

Suggestion: Put the date under the name, always or from about 130 % text, and add a picture test of the statistics at 200 % (R-310, R-207).

### U-79 Nothing says that the text challenge reads Latin letters only
Severity: medium · Size: small · Checked: read in the code · Decision: do

In a home where print is mostly Japanese, Russian, Greek or Arabic, a text challenge can be set up without a warning. When registering such a label the window should keep saying "No text in the middle yet." In the morning the way out is the backup challenge, offered only after about a minute, or the emergency stop.

Evidence: camera/ScanCamera.kt:118 loads the Latin model only. ui/main/AlarmEditScreen.kt:241-243 offers "Word hunt" and "Registered text" without a note; ui/main/ScanRegistrationDialog.kt:133 and ui/challenge/ScanChallenges.kt:216 ("Point the camera at printed text.") do not mention it either. Only the heading in docs/SPEC.md:121 names the Latin model. In Word hunt only the Easy digit rule, about a third of its rules, can be solved with numbers; Normal and Hard always need letters.

Suggestion: Add one sentence under the choice in the editor and in the registration window: "Reads Latin letters and numbers only." After about 10 seconds without text, repeat it there. Other scripts would need further models and a larger download, so decide that separately (R-320, R-321).

### U-80 Type a phrase does not ask for a Latin keyboard
Severity: medium · Size: small · Checked: read in the code; behaviour of real keyboards not tried · Decision: do

The sentences are English. If the phone's only keyboard is, for example, Russian or Arabic, the person may have no way to type them and must use the emergency stop. Letters from a Japanese full-width keyboard look the same but count as wrong.

Evidence: ui/challenge/ClassicChallenges.kt:73 asks for a password keyboard, which does not require Latin letters. PhraseChallenge compares the characters as typed and does not convert full-width letters, unlike the text scanner. The editor does not mention that the sentences are English. docs/STRINGS.md:14 relies on plain ASCII being enough.

Suggestion: Ask the keyboard for ASCII letters (the platform flag for this can be set through the text field's platform options), convert full-width letters before comparing, and offer the backup challenge when nothing fitting is typed for a minute (R-361, R-205). Fix it together with U-61.

### U-81 "Test my alarm" can pass although the real alarm screen would not open
Severity: medium · Size: medium · Checked: seen on Android 17 · Decision: do

The test is there to show that the alarm will work. But if you stay in the app, as nearly everyone will, the app opens the ringing screen itself, so the test looks fine even with notifications or the full-screen alarm switched off. On the locked phone at night the screen would not open.

Evidence: MainActivity.kt:46-53: while the app is in front, a ringing alarm makes it call RingRoute.openRinging, which starts RingingActivity directly, without notification or full-screen permission. Button and toast only say "rings in 10 s" and "Test alarm rings in 10 seconds" (ui/main/PermissionsScreen.kt:138, res/values/strings.xml:19): no word about locking the phone. The setup screen itself warns that without notifications the alarm screen may not open (PermissionsScreen.kt:130-136). With notifications refused, the test opened the ringing screen while the app was in front. With the phone locked the alarm sounded and the screen stayed dark.

Suggestion: Turn the test into a short guided step: "Lock your phone now, the alarm rings in 10 seconds", then ask whether the alarm screen came up, and lead to the missing permission if not (R-504).

### U-82 First launch never says what kind of alarm this is, or how to stop it in an emergency
Severity: medium · Size: medium · Checked: seen on Android 17 · Decision: do

The first screen is a list of permissions. It doesn't say that you can only stop the alarm by solving a challenge, and it names "Color Hunt, OCR and QR challenges" before anyone knows what they are. The emergency stop is mentioned only in a red warning that disappears once notifications are allowed. People may meet both for the first time while the alarm is blaring.

Evidence: Pictures [first-launch-light](pictures/first-launch-light.png), [first-launch-light-end](pictures/first-launch-light-end.png). Texts: ui/main/PermissionsScreen.kt:92 (introduction) and :130-136 (the only mention of the emergency stop, only without notifications); core/Permissions.kt:18-23. MainActivity.kt:60-66 goes from this screen straight to the list.

Suggestion: One short opening screen before the permissions: you stop the alarm by doing something, here is one example, and this is the emergency stop. Then the permissions (extends R-504, touches R-206).

### U-83 With the phone sideways, Math shows the sum but not one key
Severity: medium · Size: medium · Checked: seen on Android 17 · Decision: do

If the ringing screen is sideways, the clock and the sum fill it. The whole keypad is below the edge, with no sign that you can scroll. Type-a-phrase loses its Submit button the same way.

Evidence: [turned-ringing-math](pictures/turned-ringing-math.png): the dump ends with "Solve 3 problems"; no key, no Submit, no Snooze. [turned-ringing-phrase](pictures/turned-ringing-phrase.png): no Submit, Snooze or emergency stop. Layout is one column at every size: RingingScreen.kt:83-91, MathChallengeUi.kt:45-114.

Suggestion: Use two columns when the height is small: clock and sum left, keypad right; or keep the ringing screen upright, which also settles the lost progress (R-207).

### U-84 On Math the emergency stop is cut off at the bottom, and in several cases almost gone
Severity: medium · Size: medium · Checked: seen on Android 17 (390 x 844 dp) · Decision: do

Math is the default backup, so this is the screen most people meet when something went wrong. On a normal phone the line under the emergency stop is cut. With a notice above it or in a series of challenges, Snooze and the stop shrink to a sliver at the bottom edge.

Evidence: The visible area ends at y 1640. [ringing-math-start](pictures/ringing-math-start.png): "or tap in 14:56" at 1620-1640, cut. [ringing-chain-start](pictures/ringing-chain-start.png): Snooze text 1616-1640, no countdown. [ringing-backup-from-start](pictures/ringing-backup-from-start.png): only 20 px (10 dp) of "Hold 3 s for emergency stop", no Snooze text at all. [ringing-before-first-unlock](pictures/ringing-before-first-unlock.png) looks the same. The keypad has a fixed height (MathChallengeUi.kt:92, 113) and the controls come last (RingingScreen.kt:134-169).

Suggestion: The same pinned control bar as for Color Hunt, and let the clock or keys give way before the controls do (R-206).

### U-85 The sunrise shows only "Good morning": no time, and no way to say you are awake
Severity: medium · Size: medium · Checked: seen on Android 17 · Decision: do

If you wake during the sunrise, your first question is what time it is and how long you still have. The screen answers neither, and it says "Good morning" ten minutes early. If you are already awake there is no button; the alarm will ring anyway.

Evidence: wake/SunriseActivity.kt:51-56: a coloured box and one half-transparent text. Pictures [sunrise-start](pictures/sunrise-start.png), -middle, -end.

Suggestion: Show the time and "Alarm at 07:00", dim at first. An "I'm up" button should lead to the challenge early, never switch the alarm off without it (R-402, R-403).

### U-86 "Are you up?" shows for about four seconds and then hides in the notification list
Severity: medium · Size: medium · Checked: seen on Android 17 · Decision: do

One minute decides whether the alarm rings again, but the question slides in at the top for about four seconds only. After that it waits in the notification list. Someone in the bathroom at that moment misses it, and the alarm rings again although they are up.

Evidence: [wake-check-notification-popup](pictures/wake-check-notification-popup.png): the question over the home screen. In pictures about one second apart it was gone after the third. [wake-check-notification-shade](pictures/wake-check-notification-shade.png) shows it in the list afterwards. The limit is WakeUpCheckPolicy.confirmWindowSeconds = 60; the channel has high importance (ring/Notifications.kt:83).

Suggestion: Show the question as a full screen with one large button, as the alarm does, and count the 60 seconds down (R-403, R-140).

### U-87 The alarm keeps drowning out the screen reader until something is pressed
Severity: medium · Size: medium · Checked: read in the code; not heard on a phone · Decision: do

While ringing, the sound drops to 30 % only after a button is pressed, and goes back up after 30 seconds. A blind person first has to listen: swipe through the screen, hear the sum, or hear what the camera sees. None of that counts as being active, so the alarm plays at full volume over the speech they need. The spoken help in Color Hunt, text and code scanning suffers most, because there is hardly anything to press.

Evidence: domain audio/VolumePolicy.kt: the engaged fraction applies only within idleTimeout of lastInteraction. lastInteraction is set only by RingingSession.touch() (ring/RingingSession.kt:104), called through onInteract from button, text field and movement handlers. ChallengeInput.kt marks TEXT_RECOGNIZED, CODE_IN_VIEW, AUTO_LOCK and HOLD_PROGRESS as not engaged. Nothing in the app reacts to screen reader focus moving. ADR-026 says engagement is user input only; a swipe with a screen reader is user input.

Suggestion: While touch exploration is on, count moving the screen reader's focus on the ringing screen as input, as a new entry in ChallengeInput. Then swiping keeps the alarm at 30 %, and a phone lying still still gets full volume. Update R-203 and ADR-026.

### U-88 Opening a foldable, dragging the split or switching to dark mode restarts the running challenge
Severity: medium · Size: medium · Checked: read in the code; not tried on a foldable · Decision: do

Turning the phone is not the only thing that rebuilds the ringing screen. Unfolding, resizing the window or an automatic switch to dark mode in the morning should do the same and set the current step back to zero. Keeping the ringing screen upright would not prevent this.

Evidence: app/src/main/AndroidManifest.xml: RingingActivity has no configChanges, so Android recreates it for screen size, layout and night mode changes. The progress inside a step is kept in plain remember in ui/challenge/MathChallengeUi.kt, ClassicChallenges.kt and MotionChallenges.kt. U-11 describes the effect for turning.

Suggestion: Keep the progress of the running step in the ringing session or a ViewModel instead of the screen, so that any rebuild continues where it was. Test it by recreating the activity (R-204).

### U-89 "Test my alarm" doesn't test your alarm: always Math and the default sound
Severity: medium · Size: medium · Checked: read in the code · Decision: later

The button sits above your own alarms, but it rings a fixed test alarm with Math, normal difficulty, and no snooze. You can't try Color Hunt, a registered code or your vibration before the morning you depend on them. The first try at a camera challenge therefore happens half asleep.

Evidence: ui/main/MainViewModel.kt:56-59 schedules alarm id -2. ring/RingingService.kt:119 loads no alarm for ids below 0, and ring/RingingActivity.kt:126 and :131 then fall back to Single(MATH) with backup MATH. No other test or preview exists in the editor (ui/main/AlarmEditScreen.kt). SPEC R-504 only asks for a ring after 10 s. See also AlarmListScreen.kt:101-103, ui/main/AlarmListScreen.kt:102.

Suggestion: Offer "Try this alarm" for a saved alarm, or "Try the challenge" in the editor, and name today's button for what it is, for example "Test the ring" (extends R-504).

### U-90 No screen lets anyone choose the alarm sound
Severity: medium · Size: medium · Checked: read in the code (search) · Decision: later

The spec speaks of a chosen ringtone and the app can store one, but the alarm editor has no such setting. Every alarm plays the phone's default alarm sound.

Evidence: A search for soundUri in app/src/main and domain/src/main finds only storage, backup and playback (data/AlarmEntity.kt:29, data/AlarmMapper.kt:54 and 83, backup/Backup.kt:56, ring/AlarmPlayer.kt:66). ui/main/AlarmEditScreen.kt offers ramp and vibration but no sound, and ACTION_RINGTONE_PICKER appears nowhere. SPEC R-122 and R-143 assume a chosen sound. See also domain/model/Alarm.kt:51, ring/AlarmPlayer.kt:60-67, /backup/Backup.kt:182.

Suggestion: Add a sound choice with Android's own ringtone picker and a preview, or remove the wording from R-122 and R-143 until it exists.

### U-91 The ringing notification can be swiped away, which leaves no visible way back
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: later

If someone leaves the ringing screen, its notification can be swiped away. The alarm goes on, but then only the app icon leads back to the challenge.

Evidence: ring/Notifications.kt:104-116 sets setOngoing(true), which no longer prevents swiping on an unlocked phone from Android 14. There is no setDeleteIntent, so the app is not told and does not post it again. Swiped away in the notification list, it was gone and did not come back while watched ([notification-ringing-swiped](pictures/notification-ringing-swiped.png)).

Suggestion: Add a delete intent that posts the notification again while a ring is on. Touches R-140 and ADR-025.

### U-92 The emergency stop is the easiest way to stop the alarm from bed
Severity: medium · Size: small · Checked: read in the code and in the spec; largest possible sum is 9 + 9 · Decision: later

Holding a button for three seconds and solving one sum such as 4 + 5 stops every alarm at once, however hard its challenge is. It is easier than any challenge, and a wrong answer keeps the same sum.

Evidence: domain/challenge/EscapePolicy.kt (longPress 3 s, escapeProblem uses single-digit addition) and ui/ringing/RingingScreen.kt:246-275. This is what R-206 asks for, so it is a decision and not a mistake.

Suggestion: Decide whether the early emergency stop should cost more, for example three sums at the alarm's own difficulty, while the free stop after 15 minutes stays (R-206).

### U-93 You cannot check that a registered text or code will be recognised again
Severity: medium · Size: medium · Checked: read in the code · Decision: later

After registering, the window closes. Whether the same object is recognised again shows only when the alarm is ringing, and failing then means waiting for the backup.

Evidence: ScanRegistrationDialog.kt:134-143 and 157-175 end with the first tap. Dismissing needs 85 % similarity on Normal and 90 % on Hard (DifficultyPresets.kt, ocr()). The backup is offered after 60 s (docs/DECISIONS.md:193).

Suggestion: After registering, ask for one second scan with the alarm's real rule: "Scan it again to check". Warn if it does not match (R-320, R-363).

### U-94 There is no list of past wake-ups, although the spec promises a history
Severity: medium · Size: medium · Checked: spec compared with the code and pictures · Decision: later

The statistics show only totals and 14 bars. Nobody can look up when they got up on a certain day, or with which challenge, although the app stores both.

Evidence: docs/SPEC.md R-502: "Stats: wake-up history, …". data/AlarmEntity.kt:39-51 stores the stop time and challenge types; ui/stats/StatsScreen.kt:86-141 shows neither. Only Color Hunt has a list.

Suggestion: Make a bar tappable, or add a list by day: "Mon 7:04 · Math · 1 snooze" (R-502).

### U-95 The minus key in Math is never needed
Severity: low · Size: small · Checked: unit test · Decision: do

No sum in the app has a negative answer, but the keypad has a minus key right next to the 0. A tap on it by mistake makes a right answer wrong.

Evidence: 200000 random sums per level gave a smallest answer of 2 (Easy), 1 (Normal) and 36 (Hard); see domain/challenge/MathChallenge.kt, MathGenerator. The key is in ui/challenge/MathChallengeUi.kt:77,87. See also MathChallenge.kt:11-49, ui/challenge/MathChallengeUi.kt:77-102, domain/challenge/MathChallenge.kt:18-47, ui/challenge/MathChallengeUi.kt:95-96, [ringing-math-start](pictures/ringing-math-start.png).

Suggestion: Remove the key and give its place to the 0 or to delete; change section 12 of docs/DEMO.md with it (R-360).

### U-96 The flashlight button in Color Hunt reads out the opposite of its state
Severity: low · Size: small · Checked: read in the code; not heard with TalkBack · Decision: do

When the light is on, a screen reader gets the name 'Flashlight off' together with the state 'on'. A blind or half-awake listener can't tell which of the two is true.

Evidence: ui/challenge/ColorHuntUi.kt:266-284 uses a button with an on/off state and also changes its name between 'Flashlight off' and 'Flashlight on'. See also ui/challenge/ColorHuntUi.kt:266-283, camera/ColorCamera.kt:42, ScanChallenges.kt:122, ui/challenge/ScanChallenges.kt:122-131, [ringing-color-hunt-flashlight-on](pictures/ringing-color-hunt-flashlight-on.png), [ringing-color-hunt-start](pictures/ringing-color-hunt-start.png), [ringing-qr-start](pictures/ringing-qr-start.png).

Suggestion: Always call it 'Flashlight' and let the on/off state say the rest (R-207).

### U-97 The permissions page says "Set up", and its battery entry reads backwards
Severity: low · Size: small · Checked: texts and code read · Decision: do

Opened from the settings, the page is still titled "Set up Ultimate Alarm". Its battery entry is called "Battery optimisation", and a check mark there (read out as "Granted") means that battery saving is switched off for the app.

Evidence: ui/main/PermissionsScreen.kt:73 (one title for both uses) and 97-101 (icon and its description); core/Permissions.kt:23. Picture [permissions-from-settings-light](pictures/permissions-from-settings-light.png). See also ui/main/PermissionsScreen.kt:97-101, MainActivity.kt:67-69, ui/extras/SettingsScreen.kt:146, [first-launch-light-end](pictures/first-launch-light-end.png).

Suggestion: Use the title "Permissions and battery" when it is opened from the settings, and name the entry "Unrestricted battery use" (R-504).

### U-98 The notice about a replaced challenge gives no reason and is written like code
Severity: low · Size: small · Checked: seen on Android 17 · Decision: do

"color hunt isn't available right now — using math instead." starts in lower case and doesn't say what is missing. You can't fix a permission you don't know about, and it will be the same tomorrow.

Evidence: RingingScreen.kt:116-122 prints the internal name in lower case. The reason is known: RingingActivity.kt:134-136 writes `missing` to the log. Picture [ringing-backup-from-start](pictures/ringing-backup-from-start.png). See also ui/ringing/RingingScreen.kt:118, ui/main/Format.kt:30-40, ui/challenge/ChallengeHost.kt:63, ui/main/AlarmListScreen.kt:141, ui/main/AlarmEditScreen.kt:177,207,273, AlarmEditScreen.kt:202.

Suggestion: Use the names the editor uses, add the reason in plain words ("no camera permission"), and repeat it in the alarm list afterwards, when you are awake enough to fix it (R-205).

### U-99 A typing mistake is reported only as a number
Severity: low · Size: small · Checked: read in the code · Decision: do

After a wrong sentence the app says, for example, 'Mismatch at character 47'. Nobody who just woke up counts to 47, so finding the mistake takes longer than it should.

Evidence: domain/challenge/PhraseChallenge.kt:78 writes the message. The app already knows the right part of the text (correctPrefix), but ClassicChallenges.kt:56 uses it only for the bar. See also PhraseChallenge.kt:77-78, ClassicChallenges.kt:57-77, [ringing-phrase-wrong](pictures/ringing-phrase-wrong.png).

Suggestion: Mark the first wrong letter in the sentence and in the text field, and name the word it is in (R-361).

### U-100 The test button always takes the top place on the list
Severity: low · Size: small · Checked: seen in the pictures · Decision: do

"Test my alarm" stays full width above the alarms forever, although most people need it once. It is the first thing on the screen every day and pushes the alarms down.

Evidence: AlarmListScreen.kt:101-103 always shows it. In [list-light](pictures/list-light.png) it is the topmost item (y 232-328 px of a 1688 px high screen) and only three and a half alarms fit below. See also ui/main/AlarmListScreen.kt:101-106, [list-empty-light](pictures/list-empty-light.png), [list-empty-dark](pictures/list-empty-dark.png).

Suggestion: Show it prominently until the first successful test, then move it to Settings or to each alarm.

### U-101 The nap window may keep saying a nap is set after it has rung
Severity: low · Size: small · Checked: read in the code; not seen on a screen · Decision: do

After a nap has rung, the window can still say "Nap alarm set for 14:35" and offer "Cancel nap", because the app does not notice that the nap is over. That could make someone think another ring is coming.

Evidence: ExtrasViewModel.kt:85-86 reads the running nap once when it is created; only startNap (97) and cancelNap (103) change it afterwards. The object lives as long as the list screen does (MainActivity.kt:89). See also ui/extras/NapDialog.kt:33-35, MainActivity.kt:88-90.

Suggestion: Read the nap from the stored schedule each time the window opens and drop it once its time has passed. Add a unit test.

### U-102 The widget has no preview in the phone's widget list
Severity: low · Size: small · Checked: seen in the picture; resource file read · Decision: do

In the phone's widget list the app shows only its icon, so people cannot see what the widget looks like before adding it.

Evidence: Picture [widget-picker](pictures/widget-picker.png). app/src/main/res/xml/next_alarm_widget_info.xml has a description but neither android:previewLayout nor android:previewImage. See also surfaces/NextAlarmWidget.kt:36.

Suggestion: Add a preview with an example such as "7:00" / "Mon · Work": previewLayout for Android 12 and later, previewImage for older versions (R-501).

### U-103 The settings have no version, privacy text or licences
Severity: low · Size: small · Checked: seen in the pictures; code read · Decision: do

Nobody can find out which version they have, read the privacy policy or report a problem from inside the app.

Evidence: ui/extras/SettingsScreen.kt:108-147 ends with "Permissions and battery". PRIVACY.md exists but is not linked or shown. See also ui/extras/SettingsScreen.kt:116-146, docs/STORE.md:19, PRIVACY.md:27.

Suggestion: Add a short "About" part with the version, the privacy text (stored in the app because it has no internet access), open-source licences and where to report problems (R-004).

### U-104 A wrong answer in the emergency stop says nothing
Severity: low · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

Type a wrong answer to the emergency sum and only the field's outline turns red. No word says it was wrong, and a second wrong answer changes nothing at all, so it looks as if the button didn't work.

Evidence: RingingScreen.kt:245-275: `wrong` is set once and never reset (253, 271), the wrong digits stay in the field, isError is the only sign (266), and Stop alarm also answers an empty field with red. Picture [ringing-emergency-wrong](pictures/ringing-emergency-wrong.png). See also ui/ringing/RingingScreen.kt:261-271, ui/challenge/MathChallengeUi.kt:62-75.

Suggestion: Say "Not right, try again" under the field, clear the field, and take the message away with the next digit. Announce it to screen readers (R-206, R-207).

### U-105 The ringing screen never says why it is ringing
Severity: low · Size: small · Checked: read in the code · Decision: do

First ring, end of a snooze, a missed "Are you up?", a nap and a test all look the same: "Wake up!". If you had already got up and the alarm starts again, you can't tell that it is because you didn't answer the question.

Evidence: RingState carries the kind of ring and RingingActivity.kt:187 uses it to choose the reason that is stored when the ring ends, but RingingScreen.kt:93-98 shows only the clock and the label or "Wake up!". The nap in [ringing-nap-over-app-banner](pictures/ringing-nap-over-app-banner.png) says "Wake up!" too. See also ui/ringing/RingingScreen.kt:94-98, ring/RingingService.kt:398.

Suggestion: Add a short line: "Snooze is over", "You didn't answer 'Are you up?'", "Your nap is over", "This is a test" (R-403, R-501, R-504).

### U-106 Between two alarms it is silent for a moment, and nothing announces the second
Severity: low · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

If a second alarm is due while the first rings, it starts about two seconds after you solve the first. In between you see the home screen and think you are done, or put the phone down.

Evidence: ring/RingingService.kt:351-362 arms the next ring 2 s ahead (QUEUE_GAP_MS, 410) and ends the first. Pictures [ringing-two-alarms-first](pictures/ringing-two-alarms-first.png), -gap (home screen), -second. See also ring/RingingService.kt:172-185, ring/RingingSession.kt:14-24.

Suggestion: Keep the ringing screen open and say "Next alarm: Work" in the gap. The queue itself should stay as it is (ADR-023, ADR-028).

### U-107 Before the first unlock the ringing screen does not show the alarm's name
Severity: low · Size: small · Checked: read in the code; ringing-before-first-unlock.png shows "Wake up!", but it is not known whether that alarm had a name · Decision: do

After a restart and before the first unlock, the screen always says "Wake up!", even if the alarm has a name. The name is already stored where the app can read it.

Evidence: ui/ringing/RingingScreen.kt:95 takes the name only from the loaded alarm, which is null while locked (RingingService.kt:119). scheduling/DirectBootStore.kt:17 stores the label in the mirrored event. The notification title has the same gap (RingingService.kt:73, 398). See also RingingScreen.kt:82, RingingService.kt:259, [ringing-before-first-unlock](pictures/ringing-before-first-unlock.png).

Suggestion: Put the mirrored label into RingState when a ring starts, and use it for the screen and the notification. Touches R-122.

### U-108 Type a phrase has only three to six sentences per difficulty
Severity: low · Size: small · Checked: unit test · Decision: do

On Normal only three sentences can ever come up, on Hard four and on Easy six. After a week or two people type them by heart, half asleep.

Evidence: domain/challenge/PhraseChallenge.kt:8-39 holds 14 sentences and keeps only those within three words of the longest that fits. 5000 random picks per difficulty gave 6, 3 and 4 different sentences. See also PhraseChallenge.kt:7-23, DifficultyPresets.kt:59.

Suggestion: Add at least 20 sentences per difficulty and don't repeat the last few (R-361).

### U-109 'That looks like shaking' stays on the screen after you stop
Severity: low · Size: small · Checked: read in the code · Decision: do

In Activity, the red warnings about shaking or going too fast stay until the next counted move. Someone who has long stopped still reads that they are doing it wrong.

Evidence: domain/activity/Motion.kt:226-236 changes lastVetoed only when a new move is seen, and ui/challenge/MotionChallenges.kt:134 shows it with every sensor value. Steps do the same with lastRejection (lines 119-128,139). See also domain/activity/Motion.kt:226-243.

Suggestion: Take the warning away after about three seconds without a new refusal (R-343).

### U-110 The test promises to ring even when Android refuses to set it
Severity: low · Size: small · Checked: read in the code; affects Android 12 and 12L only · Decision: do

On Android 12 the permission for exact alarms can be missing. Then the test shows "Test alarm rings in 10 seconds" and stays silent. Alarm cards still count down "in 5 h 31 min" although nothing is set.

Evidence: MainActivity.kt:136-139 always shows the toast. scheduling/AlarmScheduler.kt catches the SecurityException, only writes SCHEDULE_DENIED to the log and returns nothing. The countdown is calculated from the schedule, not from what was really set (ui/main/AlarmListScreen.kt:126 and :142).

Suggestion: Check canScheduleExact() before the test and lead to the permission instead. While it is missing, show "will not ring" on the cards in place of the countdown (R-123).

### U-111 "Done" is the last thing on a long page and ignores what is still missing
Severity: low · Size: small · Checked: seen on Android 17 · Decision: do

On first launch the page ends in the middle of the battery card, and no button for going on is in sight. The red notice about missing notifications stands at the very end, far from the card it belongs to. "Done" then leaves without saying what is still open.

Evidence: Pictures [first-launch-light](pictures/first-launch-light.png) (no "Done" visible at 390x844 dp) and [first-launch-light-end](pictures/first-launch-light-end.png). ui/main/PermissionsScreen.kt:84-139: one scrolling column, notice at :130-136, buttons at :138-139. ADR-025 settles that setup is no hard gate; that can stay.

Suggestion: Keep the button fixed at the bottom, call it "Continue without notifications" while they are missing, and put the notice inside the notifications card (R-504, ADR-025).

### U-112 Solving the emergency sum does not turn the alarm down
Severity: low · Size: small · Checked: read in the code · Decision: do

Taps in the challenge and on Snooze turn the alarm down to 30 % for 30 seconds. Holding the emergency stop and typing the answer to its sum don't count. Someone who goes straight to the emergency exit does the sum at full volume, and for anyone else the sound comes back while they are still working on it.

Evidence: ui/ringing/RingingScreen.kt:175-241 (EscapeButton) and 245-275 (EscapeMathDialog) never call onInteract. Compare line 139 for Snooze and ui/challenge/MathChallengeUi.kt:83 and 106.

Suggestion: Call onInteract when the hold is complete and on each digit typed in the dialog (R-203, R-206).

### U-113 The ringing screen is empty until the alarm has loaded
Severity: low · Size: small · Checked: read in the code; on a fast emulator it isn't noticeable · Decision: do

The sound starts at once, but the screen draws nothing until the alarm has come from the database, not even the clock. On a slow phone that can be a dark, empty screen for up to 2.5 seconds with the alarm at work. It is also the time in which 3D would have to load, so the gap would grow.

Evidence: ring/RingingActivity.kt:114-161: setContent is called only after waiting for the loaded alarm, at most LOAD_WAIT_MS = 2_500 (line 210).

Suggestion: Draw the clock and a calm starting state immediately and add the challenge when it is loaded. Show the digits as plain text first and replace them with 3D only once it is ready (R-140).

### U-114 Editing an alarm that is off switches it on
Severity: low · Size: small · Checked: read in the code · Decision: do

Changing something in an alarm you had switched off, such as preparing next week's alarm, turns it on when you save. Nothing in the editor says so.

Evidence: AlarmEditScreen.kt:120 sets `enabled = true` on every save; the editor has no on/off switch.

Suggestion: Turning it on can be the right choice, but tell the user: "Saved and switched on", or show the on/off switch in the editor.

### U-115 Chain or Random with nothing selected is silently saved as Math
Severity: low · Size: small · Checked: read in the code · Decision: do

If you switch off every challenge in Chain or Random and save, the alarm gets Math although no challenge was marked on the screen.

Evidence: AlarmEditScreen.kt:111-113 replaces an empty selection with Math; no message is shown.

Suggestion: Do not allow the last challenge to be switched off, or show "Choose at least one" and block Save (R-201).

### U-116 After moving the step slider, the difficulty no longer changes the steps
Severity: low · Size: small · Checked: read in the code · Decision: do

Once the slider for steps has been touched, changing from Normal to Hard leaves the number of steps as it was. There is no way back to the number that belongs to the difficulty.

Evidence: AlarmEditScreen.kt:227-239 stores a number in activitySteps and never sets it back to empty. The presets are 30, 60 and 120 steps (domain/challenge/DifficultyPresets.kt, activity()).

Suggestion: Add "Use the difficulty's number (60)" beside the slider, and show when a custom number is in use (R-340).

### U-117 A challenge's own settings appear far below the challenge
Severity: low · Size: small · Checked: seen in the pictures and read in the code · Decision: do

After tapping OCR, QR or Activity, the settings that belong to it appear below Difficulty and Backup, often outside the visible part. It is easy to miss that a text or code still has to be scanned.

Evidence: Order in AlarmEditScreen.kt: challenge chips 190-205, difficulty 206-207, backup 208-213, then the Activity, OCR and QR settings at 214-256.

Suggestion: Put these settings directly under the challenge chips and scroll to them when they appear.

### U-118 There is no flashlight button while registering a text or code
Severity: low · Size: small · Checked: read in the code · Decision: do

When the alarm rings, the scan screen has a flashlight button; when you register the object it has none. People often set alarms in the evening, in a dim room, and may not get a reading.

Evidence: ui/challenge/ScanChallenges.kt has ScanControls with the light; ScanRegistrationDialog.kt:75-175 does not use it.

Suggestion: Use the same flashlight control in the registration window (R-320, R-363).

### U-119 The registration window says "No text" when the text is only too short
Severity: low · Size: small · Checked: read in the code · Decision: do

Pointing at a short word such as "Tea" gives "No text in the middle yet." People will keep moving the phone although the text is seen and just too short.

Evidence: camera/RegistrationText.kt:13 and 48 need at least 4 letters or digits; ScanRegistrationDialog.kt:124-133 shows the same message for both cases.

Suggestion: Say "This text is too short, choose one with at least 4 letters" in that case.

### U-120 Only a small word on the missing-permission card can be tapped
Severity: low · Size: small · Checked: seen in the pictures and read in the code · Decision: do

The warning that alarms may not work is narrower than the alarm cards and does nothing when tapped. Only the text "Fix now" at its end works, although this is the most important message on the screen.

Evidence: AlarmListScreen.kt:90-100: the card has no full width and no click action; only the button inside it does.

Suggestion: Make the card full width and tappable as a whole, with "Fix now" as a real button (R-131).

### U-121 The pre-alarm notification says only "Gentle wake-up", and says it twice with sunrise
Severity: low · Size: small · Checked: seen in the picture and its text dump; code read · Decision: do

When the soft pre-alarm starts, the notification does not say which alarm it belongs to or when the real alarm rings. With the sunrise screen on there are two identical lines. Tapping the pre-alarm one does nothing, and there is no button to stop the soft sound.

Evidence: Picture [notifications-sunrise](pictures/notifications-sunrise.png): group of 2, both lines "Gentle wake-up". wake/PreAlarmService.kt:50-56 sets only a title (no text, no content intent, no action); lines 74 and 88-90 post a second notification for the sunrise.

Suggestion: Show one notification with name and time, for example "Gentle wake-up" / "Work rings at 7:00", that opens the app when tapped and has a "Stop the soft sound" button; the main alarm stays set (R-401, R-402).

### U-122 The widget does not say that it shows an alarm
Severity: low · Size: small · Checked: seen in the pictures; code read · Decision: do

The widget shows only a large time and a day, so it can be mistaken for a clock. Only an alarm with a telling name gives it away.

Evidence: Pictures widget and [widget-dark](pictures/widget-dark.png). surfaces/NextAlarmWidget.kt:40-46 has two texts, no icon and no "Next alarm" caption.

Suggestion: Add a small alarm icon with the description "Next alarm" beside the time (R-501, R-207).

### U-123 Widget and tile name only the weekday, even for an alarm a week away
Severity: low · Size: small · Checked: read in code · Decision: do

"7:00 Mon" on a Monday evening means next Monday, but reads like today. A snoozed alarm looks the same as a normal one.

Evidence: surfaces/NextAlarmSurfaces.kt:35-37 joins the time, short weekday and label. No date, "today" or "tomorrow", and nothing marks a snooze. Naps and tests are recognisable by their label.

Suggestion: Write "Today", "Tomorrow", the weekday within six days, and otherwise the date; add "snoozed" for a snooze (R-501).

### U-124 The bedtime reminder text contradicts its setting and names no times
Severity: low · Size: small · Checked: seen in the picture; texts read · Decision: do

The setting says the reminder comes 15 minutes before sleep, but the notification says "Head to bed now". It mentions neither the alarm time nor how much sleep is planned.

Evidence: Picture [notification-bedtime](pictures/notification-bedtime.png). app/src/main/res/values/strings.xml:8-9; ui/extras/SettingsScreen.kt:118.

Suggestion: Write for example "Time to wind down" / "Asleep by 11:00 gives you 8 h before your 7:00 alarm" (R-500).

### U-125 Empty statistics show zeros and an unexplained gap
Severity: low · Size: small · Checked: seen in the picture; code read · Decision: do

Before the first alarm the page shows zeros, an empty space where the chart belongs and a legend for bars that are not there. Someone who has just tried "Test my alarm" or a nap is not told that these do not count.

Evidence: Picture [statistics-empty-light](pictures/statistics-empty-light.png). ui/stats/StatsScreen.kt:86-128 has an empty text only for Color Hunt. ring/RingStatsPlan.kt:30-35 leaves out tests, naps and rings before the first unlock.

Suggestion: Until the first wake-up show one sentence instead: "Your wake-ups appear here after your first alarm. Tests and naps don't count." (R-502)

### U-126 The same action is called "emergency stop" and "escape"
Severity: low · Size: small · Checked: texts read; seen in the pictures · Decision: do

While ringing, the button says "Emergency stop". In the statistics the same thing is called "escapes" and "red if escaped", which nobody can connect to it.

Evidence: ui/ringing/RingingScreen.kt:185 and 256; ui/stats/StatsScreen.kt:94, 108 and 125.

Suggestion: Use "emergency stop" everywhere: "1 emergency stop", "red: emergency stop used" (R-206, R-502).

### U-127 Wrong plurals such as "1 escapes" and "0 alarm(s)"
Severity: low · Size: small · Checked: seen in the pictures; code read · Decision: do

Counts are glued to fixed words, so one of something reads wrong: "1 escapes", "1 failed tries", "Imported 1 alarm(s)".

Evidence: Pictures [statistics-light](pictures/statistics-light.png) and [settings-import-partly-light](pictures/settings-import-partly-light.png). ui/stats/StatsScreen.kt:93-97 and 108; ui/extras/ExtrasViewModel.kt:131. docs/STRINGS.md lists plurals as work for the translation, but English is already wrong today.

Suggestion: Use plural resources for every count now; that also prepares the translation planned in ADR-031 (R-502, R-503).

### U-128 Times and percentages are written in several ways
Severity: low · Size: small · Checked: seen in the pictures; code read · Decision: do

The app writes "7 d", "71s", "8h 15m", "in 1 h 5 min" and "10 s", and both "91%" and "62 %". "71s" is also harder to read than "1 min 11 s".

Evidence: ui/stats/StatsScreen.kt:89, 93 and 138; ui/extras/SettingsScreen.kt:123; ui/main/Format.kt:20-28; ui/main/AlarmListScreen.kt:102; ui/challenge/ColorHuntUi.kt:257 and 287.

Suggestion: Use one shared formatter: "7 days", "1 min 11 s", "8 h 15 min" and "91%" (R-502).

### U-129 Nothing explains what keeps or breaks a streak
Severity: low · Size: small · Checked: rules read in code; screen seen · Decision: do

The streak is meant to motivate, but its rules are hidden: an emergency stop breaks it, a snooze does not, and days without an alarm do not count against it.

Evidence: domain/stats/WakeStats.kt: a good day has a stop by challenge and no emergency stop, and days without rings are neutral. ui/stats/StatsScreen.kt:89 and 98 show only "7 d" and "best 17". The color streak uses calendar days without that exception (domain/.../color/ColorHunt.kt, ColorStreaks).

Suggestion: Explain it in one line or when the tile is tapped: "Days in a row you stopped the alarm with a challenge. Days without an alarm don't break it." (R-502, R-310)

### U-130 The Color Hunt history does not say which dot is the target and which is yours
Severity: low · Size: small · Checked: seen in the pictures; code read · Decision: do

Each row has two dots without a label. A hunt that was given up before any try appears as "0%" with a grey dot, as if a grey object had been found.

Evidence: ui/stats/StatsScreen.kt:136-138 and 162 (grey when there is no color). ring/StatsChallengeServices.kt:27-40 stores an abandoned target with 0 percent and an empty color.

Suggestion: Add the headings "Target" and "Yours", and write "not tried" with an empty circle instead of 0% (R-310).

### U-131 Import changes the bedtime settings without mentioning it
Severity: low · Size: small · Checked: seen in the picture; code read · Decision: do

Importing a file also overwrites the bedtime reminder and target sleep, even when no alarm is added. The message speaks only of alarms and is hard to read: "Imported 0 alarm(s), 5 already present, 1 invalid skipped".

Evidence: Picture [settings-import-partly-light](pictures/settings-import-partly-light.png). ui/extras/ExtrasViewModel.kt:126 imports the settings, 131-133 build the message.

Suggestion: Write full sentences: "No new alarms: 5 are already here. 1 could not be read. Bedtime settings updated." (R-503)

### U-132 The backup texts use technical words
Severity: low · Size: small · Checked: texts read · Decision: do

"Export", "Import" and "JSON file" mean little to most people. The error "Not an Ultimate Alarm backup" does not say what to do next.

Evidence: ui/extras/SettingsScreen.kt:135-142; domain/.../backup/Backup.kt, decode (three error texts).

Suggestion: Use "Save to a file" and "Load from a file", and errors with a next step: "This file isn't an Ultimate Alarm backup. Choose the file you saved from this app." (R-503)

### U-133 "Backup" means three different things
Severity: low · Size: small · Checked: all texts compared · Decision: do

In the settings "Backup" is a saved file, in an alarm it is the replacement challenge, and in the phone's notification settings there is an "Alarm (backup sound)".

Evidence: ui/extras/SettingsScreen.kt:133; ui/main/AlarmEditScreen.kt:208; ui/ringing/RingingScreen.kt:101; ui/challenge/ColorHuntUi.kt:310; res/values/strings.xml:6.

Suggestion: Keep "backup" for the file, and say "replacement challenge" and "Alarm (emergency sound)" for the others (R-205, R-503).

### U-134 The notification types are hard to tell apart in the phone's settings
Severity: low · Size: small · Checked: texts and code read · Decision: do

In Android's notification settings the five entries have no explanation. "Reminders" covers both the bedtime reminder and the pre-alarm, so one cannot be switched off alone, and nothing warns against switching off "Ringing alarm".

Evidence: ring/Notifications.kt:46-88 creates five channels without a description; CHANNEL_REMINDERS is used at line 131 and in wake/PreAlarmService.kt:52. Names in res/values/strings.xml:3-7.

Suggestion: Give each type one sentence, for example "Needed to show the alarm. Keep this on.", and move the pre-alarm to its own type before 1.0 (R-401, R-500).

### U-135 The ringing notification does not say what is ringing
Severity: low · Size: small · Checked: seen in the picture; code read · Decision: do

Its title is only the alarm's name, for example "Work". Without the time or the word "alarm" it looks like a message or calendar entry.

Evidence: Picture [notification-ringing](pictures/notification-ringing.png). ring/Notifications.kt:107-108; ring/RingingService.kt:398.

Suggestion: Use "Alarm 7:00 · Work" as the title and keep "Tap to open the challenge" (R-140).

### U-136 Unclear words in the alarm editor
Severity: low · Size: small · Checked: texts read · Decision: do

Several labels need a second reading: "Max snoozes: no snooze", "Require the challenge to snooze", "Steps: 40 (difficulty preset)" and "Volume ramp-up: 30 s".

Evidence: ui/main/AlarmEditScreen.kt:259, 263, 230 and 270.

Suggestion: Use "Snooze: off" or "Snooze up to 3 times", "Solve a challenge before snoozing", "Steps: 40 (set by difficulty)" and "Reach full volume after 30 s" (R-400, R-404).

### U-137 One feature has several names
Severity: low · Size: small · Checked: all texts compared · Decision: do

The soft start is called "Gentle wake", "Pre-alarm" and "Gentle wake-up"; its light is "Sunrise screen" and "Sunrise wake-up light"; the statistics are "Statistics" and "your stats". This makes it hard to link a notification to its setting.

Evidence: ui/main/AlarmEditScreen.kt:266-269; res/values/strings.xml:7 and 18; ui/ringing/RingingScreen.kt:259; title of the statistics screen in ui/stats/StatsScreen.kt.

Suggestion: Choose one name for each and use it everywhere: "Gentle wake-up", "Sunrise screen", "Wake-up check", "Statistics"; write the list into docs/STRINGS.md (R-401, R-402).

### U-138 British and American spelling are mixed
Severity: low · Size: small · Checked: texts read · Decision: do

The app writes "Color" but also "optimisation", "optimise" and "grey". On an American phone the help text then names a menu that is spelled differently.

Evidence: core/Permissions.kt:23 and 96; domain/color/Palette.kt ("Light grey", "Stone grey") against "Color Hunt".

Suggestion: Use American spelling in all English texts, because the main feature is called Color Hunt, and note it in docs/STRINGS.md.

### U-139 The flashlight button in Color Hunt can shrink to nothing on a small phone with large text
Severity: low · Size: small · Checked: calculated from the code, not seen · Decision: do

The colour sample, "Match N %" and the flashlight button share one line that cannot wrap. At the largest text size the words push the button out, and in a dark bedroom that button is what you need.

Evidence: ColorHuntUi.kt:252-285: a row without weights or wrapping, text of 28 sp, then a 56 dp button. At 200 % text size on a 320 dp wide screen about 10 dp are left for the button with a one-digit match and nothing from 10 %; about 27 dp on 360 dp; about 41 dp on 320 dp with normal text.

Suggestion: Let the text take the remaining width, or move the flashlight button onto the camera picture, so that it always keeps at least 48 dp (R-207, R-308).

### U-140 Snooze doesn't say how many are left, and vanishes without a word when they are used up
Severity: low · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

The button says only "Snooze 10 min". You don't learn that it is the last one, and next time the button is simply missing.

Evidence: RingingScreen.kt:136 and 149-151: the text holds the length only, although alarm.snoozeCount and the maximum are known there. Picture [ringing-no-snooze-left](pictures/ringing-no-snooze-left.png): no button and no explanation.

Suggestion: Add the count, for example "Snooze 10 min, 1 left", and a quiet "No snoozes left" in its place afterwards (R-400).

### U-141 "or tap in 14:55" reads like a time of day
Severity: low · Size: small · Checked: seen on Android 17 · Decision: do

The line under the emergency stop counts down minutes and seconds until a single tap is enough. Next to a big clock, "14:55" looks like five to three in the afternoon.

Evidence: RingingScreen.kt:228-229 ("or tap in" plus the countdown). Every ringing picture, e.g. [ringing-shake-start](pictures/ringing-shake-start.png): "or tap in 14:56".

Suggestion: Write "or just tap, in 15 min" and switch to seconds only in the last minute (R-206).

### U-142 The emergency question makes you open the keyboard yourself while the alarm gets loud again
Severity: low · Size: small · Checked: seen on Android 17 (dialog); volume read in the code · Decision: do

After holding for 3 seconds you get a small text field, but no keyboard until you tap it. Nothing you type there counts as being busy, so the alarm can go back to full volume while you answer. Math, right behind it, has big keys of its own.

Evidence: RingingScreen.kt:246-275: no focus request and no keypad, and the dialog gets no onInteract, which is what keeps the volume at 30 % (RingingActivity.kt:150, SPEC R-203: full again after 30 s without interaction). Picture [ringing-emergency-asking](pictures/ringing-emergency-asking.png).

Suggestion: Use the app's own number keys in this question and report each key as activity (R-203, R-206).

### U-143 Type-a-phrase: the keyboard doesn't open by itself, hides the controls, and Enter adds a line
Severity: low · Size: small · Checked: seen on Android 17; Enter read in the code · Decision: do

You have to tap the field before you can type. Then the keyboard covers Snooze and the emergency stop. The Enter key starts a new line instead of submitting.

Evidence: ClassicChallenges.kt:62-76: no focus request, no singleLine, no action for the Enter key. Pictures [ringing-phrase-start](pictures/ringing-phrase-start.png) (no keyboard) and [ringing-phrase-keyboard](pictures/ringing-phrase-keyboard.png) (controls covered).

Suggestion: Open the keyboard with the challenge, make Enter submit, and keep the emergency stop above the keyboard (R-361, R-206).

### U-144 The emergency stop is read out twice and split into three stops
Severity: low · Size: small · Checked: seen in the accessibility dumps · Decision: do

Someone swiping through the ringing screen hears "Hold 3 s for emergency stop", then the same sentence again, then "or tap in 14:56" on its own. The last bit makes no sense alone, and only the first stop can be activated.

Evidence: [ringing-math-start](pictures/ringing-math-start.png).xml: View desc "Hold 3 s for emergency stop" [402,1508], TextView with the same text [402,1524] and TextView "or tap in 14:56" [493,1620] are three separate nodes. ui/ringing/RingingScreen.kt:190 uses semantics { } without mergeDescendants, and the inner Texts at 225-232 stay visible to accessibility.

Suggestion: Use clearAndSetSemantics on the box with one sentence: "Emergency stop. Double-tap and hold, or wait 14 minutes and tap." Update the minutes, not the seconds. Touches R-207.

### U-145 Dictated text vanishes in the typing challenge without a word
Severity: low · Size: small · Checked: read in the code; not tried with dictation · Decision: do

Paste is forbidden, so any input of more than 12 characters at once is thrown away. That can also hit people who dictate because they can't type. The text doesn't appear and nothing says why. With switches a sentence of up to 16 words has to be entered letter by letter while the alarm rings.

Evidence: ui/challenge/ClassicChallenges.kt:64-67: if acceptEdit is false, nothing happens and nothing is shown. domain challenge/PhraseChallenge.kt:107: MAX_INSERT = 12. The Hard limit is 16 words (DifficultyPresets.kt:60), and Hard picks sentences of 13 to 16 words from Phrases.all. AccessibleAlternative.kt:28 gives PHRASE no easier variant.

Suggestion: Show and speak "Please type it, pasting isn't allowed" when an insert is rejected. With switch access on, allow dictation or use the short Easy sentences. Changes R-361 and R-200.

### U-146 Voice control doesn't count as an aid, so Shake and Activity stay
Severity: low · Size: small · Checked: read in the code · Decision: do

Android's Voice Access is made for people who can't use their hands well. The app recognises only screen readers and switch control. Someone who runs the phone by voice still has to shake it or walk to stop an alarm set to Shake, Activity or Random.

Evidence: domain challenge/AccessibleAlternative.kt:64: SWITCH_ACCESS = listOf("switchaccess", "universalswitch"). ADR-025 leaves out password managers and automation on purpose but doesn't mention voice control; ADR-029 already widened the list once for Samsung's Universal Switch.

Suggestion: Add Google's Voice Access (service id containing "voiceaccess") to the list, with a case in AccessibleAlternativeTest. Note it beside ADR-025 and ADR-029. Touches R-200.

### U-147 "Delete" touches "Skip next" with no space between them
Severity: low · Size: small · Checked: measured in the accessibility dump · Decision: do

On a repeating alarm the button that removes it begins exactly where the harmless "Skip next" ends. A sleepy thumb or a shaking hand can hit the wrong one, and there is no question and no undo.

Evidence: [list-light](pictures/list-light.png).xml, 06:30 card: "Skip next" is 84 dp wide from x=64 px, so it ends at about 231 px; "Delete" begins at x=231 px. Both are 48 dp high. ui/main/AlarmListScreen.kt:143 is a Row without spacing.

Suggestion: Keep destructive and everyday actions apart in the new list: move delete into the editor or a menu, or put it at the other end of the row with at least 8 dp between.

### U-148 The ringing screen introduces itself only as "Ultimate Alarm"
Severity: low · Size: small · Checked: read in the code · Decision: do

Android names a new screen aloud when it opens. The ringing screen and the sunrise screen have no name of their own, so a blind person hears just the app's name. It should say at once that an alarm is ringing, and which one.

Evidence: app/src/main/AndroidManifest.xml: android:label is set on the application (line 34), the widget (111) and the tile (124), but on none of the three activities (39-66). RingingActivity and SunriseActivity never set a title, and no paneTitle exists in the app.

Suggestion: Set the title of RingingActivity to "Alarm ringing: Work" once the alarm is loaded, with "Alarm ringing" as the label in the manifest. Call the sunrise screen "Gentle wake-up". Touches R-140 and R-207.

### U-149 The flashlight button can say the light is on while it is off
Severity: low · Size: small · Checked: read in the code · Decision: do

Turning the screen off switches the light off, but after turning it on again the button still shows the light as on. The person has to tap twice in the dark to get light back.

Evidence: The button only remembers its own last tap: ui/challenge/ColorHuntUi.kt:140,266-272 and ui/challenge/ScanChallenges.kt:60,126. Color Hunt also shows the button on phones without a flash, because ColorCamera.hasFlash (ColorCamera.kt:42) is not used.

Suggestion: Read the light's real state from the camera, and hide the button in Color Hunt if there is no flash (R-308).

### U-150 The end of a chain shows 'Challenge 3 of 2'
Severity: low · Size: small · Checked: read in the code · Decision: do

After the last challenge of a chain, the screen counts one too far for a moment, until the alarm has stopped.

Evidence: ui/ringing/RingingScreen.kt:109 prints stepIndex + 1, and lines 128-130 raise stepIndex past the last step before the alarm is over.

Suggestion: Stop the number at the last step, or show a finished message instead (R-201).

### U-151 The setup screen shows ticked cards for permissions that do not exist on the phone's Android version
Severity: low · Size: small · Checked: read in the code. Android's rules per version are from the SDK and from memory · Decision: do

All six cards are always shown. On Android 8 and 9 four of them are ticked from the start although there is nothing to allow; only camera and battery can be changed. On Android 13 and later the exact-alarm card is always ticked, because the app gets that right when it is installed. A new user has to read through cards that ask for nothing and may think Android checked something for them.

Evidence: ui/main/PermissionsScreen.kt:91-92 lists every entry of AppPermission. core/Permissions.kt:32-42 returns "granted" for notifications below 33, exact alarms below 31, full-screen below 34 and physical activity below 29. Cards that can really be open: Android 8-9 camera, battery; 10-11 also physical activity; 12 also exact alarms; 13 notifications, physical activity, camera, battery; 14 and later also full-screen. The exact-alarm card matters only on Android 12, because the manifest limits SCHEDULE_EXACT_ALARM to 32 and uses USE_EXACT_ALARM from 33. How it was checked: the ticks for exact alarms and full-screen were seen on Android 17.

Suggestion: Show only the cards that can be missing on this Android version, and keep the notifications card everywhere once it checks the real setting. Touches R-130 and R-504.

### U-152 Sideways, the ringing screen runs under the camera hole at the side
Severity: low · Size: small · Checked: seen in the Android 17 pictures of a sideways phone, and rendered in a unit test with a side cut-out · Decision: do

With the phone sideways, buttons and tiles at the left start inside the strip of the camera hole. Part of Snooze or a number key can sit under it. The other screens keep clear of it.

Evidence: ui/ringing/RingingScreen.kt:88 uses systemBarsPadding, which leaves out the cut-out. In [turned-list](pictures/turned-list.png) the content starts at 131 px, which is the 50 dp strip plus its margin; in [turned-ringing-math](pictures/turned-ringing-math.png) the scroll area starts at 0 and the progress bar at 64 px (32 dp). In the test, with a 52 dp cut-out, Snooze starts at x 16 dp and the first tile at x 32 dp. Android 15 and later draw under the cut-out for apps with this target version.

Suggestion: Use safeDrawingPadding (bars, cut-out and keyboard together) on the ringing screen, and add a sideways picture test with a cut-out.

### U-153 Word hunt refuses words with an accent on the letter you are looking for
Severity: low · Size: small · Checked: unit test · Decision: do

Asked for a word starting with O, "Öl" does not count; "École" does not count for E, nor "Café" as ending in e. The person sees a fitting word and does not learn why it is refused. Such words are common on French, German, Spanish or Turkish packages.

Evidence: domain/ocr/WordHunt.kt:12-28 compares the exact character. Tried: StartsWith('o') with Öl, StartsWith('e') with École and EndsWith('e') with Café are all false. A capital Turkish İ becomes two characters, so "İçindekiler" (11 letters) also fails the rule "at least 7 letters", while "içindekiler" passes.

Suggestion: For word hunt, compare the letters without their accents (split into base letter and mark, drop the marks) before applying the rules. Registered text can stay as it is. Extend R-325 and OcrTest.

### U-154 The quick settings tile looks like a switch and does not name itself
Severity: low · Size: small · Checked: seen in the picture and its text dump; code read · Decision: later

The tile lights up like a switch that is on, although a tap only opens the app. In the small size it shows only an icon, and a screen reader says "7:15 AM Mon · Dentist" without saying it is the next alarm.

Evidence: Picture tile and its dump ("7:15 AM Mon · Dentist"). surfaces/NextAlarmTileService.kt:17 uses STATE_ACTIVE when an alarm is set; line 24 sets the description without the words "Next alarm". See also surfaces/NextAlarmTileService.kt:24, surfaces/NextAlarmSurfaces.kt:40.

Suggestion: Start the description with "Next alarm:" and add "opens the app"; keep the lit state only if it is meant as "an alarm is set" (R-501, R-207).

### U-155 The wake-up history cannot be deleted in the app
Severity: low · Size: small · Checked: read in code · Decision: later

The app stores when someone gets up, for as long as it is installed. The only way to remove this is to clear all app data, which also deletes the alarms.

Evidence: data/AlarmDao.kt:33-58 has no delete query for wake-ups or colors; the statistics screen has no such action. See also data/AlarmDao.kt:44-57, ui/extras/ExtrasViewModel.kt:54-83, data/StatsRecorder.kt:56.

Suggestion: Add "Clear statistics" with a confirmation to the statistics or settings screen (R-502).

### U-156 The phone's own "next alarm" can differ from the widget
Severity: low · Size: small · Checked: read in code · Decision: later

With a pre-alarm at 6:50 and the alarm at 7:00, the lock screen of the phone says 6:50 while the app's widget says 7:00. Wake-up checks also appear there as alarms.

Evidence: scheduling/AlarmScheduler.kt:55 uses setAlarmClock for every event except the bedtime reminder, as R-120 and ADR-003 ask; scheduling/AlarmEventKind.kt:58-65 leaves out pre-alarm and checks for the widget. See also scheduling/AlarmEventKind.kt:26, wake/WakeCheckNotifier.kt:34.

Suggestion: Keep the reliable call and explain it beside the pre-alarm setting: "Your phone may show the pre-alarm time as the next alarm" (R-120, R-401).

### U-157 Color Hunt talks in codes: ΔE 42.6 and #4A2C20
Severity: low · Size: small · Checked: seen on Android 17 · Decision: later

The screen shows a colour code under the name and a ΔE number in the result. Neither helps a sleepy person find something brown; they take space that the buttons lack.

Evidence: ColorHuntUi.kt:236 (code) and the result card at 294-302; [ringing-color-hunt-start](pictures/ringing-color-hunt-start.png): "#4A2C20", "Match 0 % · ΔE 42.6 — need 85 %". SPEC R-300 and R-306 ask for both. See also domain/color/ColorHuntText.kt:8, 17, ui/challenge/ColorHuntUi.kt:292.

Suggestion: Keep name, colour and percent while ringing; move code and ΔE to the Color Hunt history. Needs a small change to R-300 and R-306 and a new decision that replaces that part of ADR-026.

### U-158 After "I'm up" nothing confirms that the alarm won't come back
Severity: low · Size: small · Checked: read in the code · Decision: later

You tap "I'm up" and the notification disappears. That looks the same as wiping it away, which does not stop the second ring.

Evidence: wake/WakeCheckNotifier.kt:74-93: cancels the second ring and the notification, writes the log and the statistics; no message. Wiping it away has no handler (47-59: no delete intent), so the alarm still rings. See also wake/WakeCheckNotifier.kt:47-59.

Suggestion: Show "Good. The alarm stays off." for a few seconds, and make the notification one that can't be wiped away while it waits, as far as Android allows (R-403).

### U-159 Starting a second nap silently replaces the first
Severity: low · Size: small · Checked: read in the code · Decision: later

With a nap running, tapping another length replaces it without a word. A slip on 90 instead of "Close" makes a 20-minute nap much longer.

Evidence: ui/extras/ExtrasViewModel.kt:94-99 always uses the same id (NapTimer.ID), so the new time replaces the old one. NapDialog.kt:39 keeps all lengths active while a nap runs.

Suggestion: While a nap runs, show "Change to 90 min?" or offer only Cancel and "+5 min".

### U-160 A nap can only be 10, 20, 30, 45, 60 or 90 minutes
Severity: low · Size: small · Checked: seen in the pictures and read in the code · Decision: later

The requirements promise a nap of 5 to 90 minutes, but there are six fixed lengths. 5, 15 or 25 minutes cannot be chosen.

Evidence: docs/SPEC.md R-501 says "5-90 min". domain/wake/Extras.kt:26-37 allows 5 to 90 but lists only 10, 20, 30, 45, 60, 90. docs/ROADMAP.md says "presets".

Suggestion: Add minus and plus buttons in 5-minute steps, or correct R-501 to the fixed lengths.

### U-161 Trying "Single" loses the challenges chosen for a chain
Severity: low · Size: small · Checked: read in the code · Decision: later

If you built a chain of several challenges and tap "Single" to look at it, going back to "Chain" leaves only the first challenge.

Evidence: AlarmEditScreen.kt:177-180 cuts the list to its first entry when Single is chosen.

Suggestion: Remember the selection for each mode until the editor closes.

### U-162 The order of a chain can only be changed by starting over
Severity: low · Size: small · Checked: read in the code and seen in the pictures · Decision: later

The challenges of a chain run in the order you tapped them, and the editor says so. To change that order you must switch them off and tap them again in the right order.

Evidence: ui/main/AlarmEditScreen.kt:190-205 adds a tapped challenge at the end. The chips show the numbers and line 184 explains the order, but there is no control to move one. Picture [editor-chain-light](pictures/editor-chain-light.png).

Suggestion: Show the chosen challenges as a short list with up and down buttons (R-201).

### U-163 The week always starts on Monday
Severity: low · Size: small · Checked: read in the code and seen in the pictures · Decision: later

The day buttons always run from Monday to Sunday. Where the week starts on Sunday, it is easier to tap the wrong day.

Evidence: AlarmEditScreen.kt:164-171 lists DayOfWeek.entries in its fixed order; the phone's region is used only for the names.

Suggestion: Order the days by WeekFields.of(locale).firstDayOfWeek.

### U-164 Snooze lengths cannot be set freely
Severity: low · Size: small · Checked: read in the code · Decision: later

Only four fixed snooze patterns and at most 5 snoozes can be chosen. An alarm from a backup with other values shows no selected pattern, so you cannot see what it will do.

Evidence: AlarmEditScreen.kt:57 lists 10-7-5, 5, 10 and 15 minutes; the slider at 258-264 ends at 5. domain/schedule/SnoozePolicy.kt allows up to 10 snoozes of 1 to 60 minutes. SPEC R-400 speaks of a snooze length list per alarm.

Suggestion: Add a "Custom" pattern that also shows imported values, and let the slider cover what the engine allows.

### U-165 Setting snoozes to 0 forgets the other snooze choices
Severity: low · Size: small · Checked: read in the code · Decision: later

If you save an alarm with no snoozes and later allow them again, the lengths and "Require the challenge to snooze" are back to the defaults.

Evidence: AlarmEditScreen.kt:129 saves SnoozePolicy.NO_SNOOZE when the number is 0, dropping snoozeLengths and challengeToSnooze; line 94 falls back to 10-7-5 when the stored list is empty.

Suggestion: Store the chosen lengths and the switch together with maxSnoozes = 0.

### U-166 Vibration and volume ramp-up cannot be tried
Severity: low · Size: small · Checked: read in the code · Decision: later

"Heartbeat" or "Intense" are only words in the editor. You feel the difference for the first time when the alarm rings.

Evidence: AlarmEditScreen.kt:266-273 only stores the chosen pattern and the ramp seconds; nothing is played.

Suggestion: Play the pattern for about two seconds when its button is tapped (R-404).

### U-167 The "rings in" time can be out of date for up to half a minute
Severity: low · Size: small · Checked: read in the code · Decision: later

The countdown on the list is refreshed every 30 seconds by a timer that can stand still while the phone sleeps. After waking the phone it may show the old value for a while.

Evidence: AlarmListScreen.kt:67-73 updates `now` only through delay(30_000); there is no refresh when the screen comes back.

Suggestion: Also refresh when the screen is resumed, and time the update to the change of the minute.

### U-168 The 15 minutes until the easy emergency stop can't be changed
Severity: low · Size: small · Checked: read in the code and the specification · Decision: later

The specification names a setting for how long the alarm rings before one tap can stop it. The app always uses 15 minutes.

Evidence: docs/SPEC.md:101 (R-206) names `escapeAfterMinutes` (default 15). RingingActivity.kt:48 creates EscapePolicy() with its built-in values and is the only place that does; EscapePolicy.kt:12. No setting refers to it.

Suggestion: Either say in R-206 that 15 minutes is fixed, which is simpler and safer, or add the setting.

### U-169 Spoken camera feedback can change with every picture
Severity: low · Size: small · Checked: read in the code; whether speech is cut off is unverified, it needs a screen reader · Decision: later

In Color Hunt the match and the colour name, and in text scanning the "Seeing: …" line, are renewed with every camera picture and are meant to be spoken each time. A slightly moving hand could give a constant stream of half sentences. That would bury what matters, such as "Hold steady".

Evidence: ui/challenge/ColorHuntUi.kt:172-176 stores every analysed frame, and 260-264 is a live region with the exact percentage. ui/challenge/ScanChallenges.kt:218-222: two live regions under each other, fed by every recognised frame (line 174). Nothing limits how often they change.

Suggestion: Speak only when the colour name or the 10 % step changes, and at most every 2 seconds; for text, only when the words change. Let "Hold steady" go first. Touches R-207.

### U-170 The 14-day chart and the colour history are read as raw data
Severity: low · Size: small · Checked: seen in the accessibility dump · Decision: later

A screen reader has to go through 14 bars one by one, each like "2026-12-18: 1 wake-ups, 1 snoozes, 0 escapes". In the colour history a passed try ends in a tick sign and a failed one says nothing. The two colour circles have no words, so nobody hears which colour was found.

Evidence: [statistics-light](pictures/statistics-light.png).xml: 14 nodes of 22x96 dp with ISO dates, then "Blue: 91% ✓" and "Green: 74%". ui/stats/StatsScreen.kt:108 builds the text from d.date and fixed plurals; 136-138 draw Swatch() without description and mark only success.

Suggestion: Give the chart one summary ("Last 14 days: 11 wake-ups, 12 snoozes, 1 emergency stop") and speak each day as "Friday 18 December, 1 wake-up". Write "passed" or "not passed" in the history. Touches R-502.

### U-171 Turning on TalkBack while the alarm rings changes nothing
Severity: low · Size: small · Checked: read in the code · Decision: later

The app looks only once, when the challenge appears, whether a screen reader or switch control is on. Someone who turns it on with the volume keys because the alarm is ringing still gets Shake or the strict colour match until the screen is built anew.

Evidence: ui/challenge/ChallengeHost.kt:112-122: rememberAssistiveTechOn() reads the state inside remember { } without a listener. ui/challenge/ColorHuntUi.kt:98-102 and ui/challenge/ScanChallenges.kt:138-141 do the same.

Suggestion: Listen for changes (addTouchExplorationStateChangeListener, and check services again on resume) in one shared place, and hand the result to all challenges. Keep progress when nothing has to be swapped. Touches R-200 and ADR-025.

### U-172 An alarm that rings during a setup scan leaves the scan window without a camera
Severity: low · Size: small · Checked: seen on Android 17 · Decision: later

If an alarm with a camera challenge rings while someone is registering a text or a code, the scan window behind it loses the camera. After the alarm it says the camera is not available and has to be opened again.

Evidence: Both cameras release every camera use in the app, not only their own: camera/ColorCamera.kt:62,104 and ScanCamera.kt:95,104. The message is in ui/main/ScanRegistrationDialog.kt:129,154. Picture: [editor-scan-dialog-after-ring](pictures/editor-scan-dialog-after-ring.png).

Suggestion: Release only the camera uses that the screen started itself, and start the scan window's camera again when it comes back.

### U-173 It is not decided whether another app may stay open beside a ringing alarm
Severity: low · Size: small · Checked: read in the code · Decision: later

Nothing in the app rules out split screen or a small floating window while the alarm rings. The challenge could then shrink to half a screen, where Math and Memory do not fit, while another app stays in use beside it. The sound goes on either way.

Evidence: app/src/main/AndroidManifest.xml: RingingActivity sets no resizeableActivity, and apps are resizable by default. On large screens recent Android versions ignore such a ban for apps with this target version, so the layout has to cope anyway. Sizes are in V-01.

Suggestion: First see what Android does, then write the decision down in docs/DECISIONS.md. Do not rely on a ban: make the low layout from V-01 usable.

### U-174 A registered label with ß or accents can fail against the same words in capitals
Severity: low · Size: small · Checked: unit test of the comparison; how often the camera misses accents was not measured · Decision: later

If the camera reads "Straße" at setup and "STRASSE" in the morning, or drops the accents of a short word, the text is not accepted. This matters mainly for short labels: one missed accent in a five-letter word is already too much on Normal.

Evidence: domain/ocr/TextMatching.kt:6-17 keeps ß and accents. Similarity: Straße/STRASSE 0.71, Straße 12/STRASSE 12 0.80, Crème/Creme 0.80, Crème brûlée/CREME BRULEE 0.75; Normal needs 0.85 and Hard 0.90. İstanbul/ISTANBUL gives 0.89 and passes on Normal.

Suggestion: Compare a second time without accents and with ß as ss, and take the better result (R-320, R-325).

### U-175 Tips for phone makers are one block of text and stay forever
Severity: low · Size: medium · Checked: read in the code; not seen, the emulator is a Google phone · Decision: later

On Samsung, Xiaomi, OnePlus and Huawei the setup shows a paragraph with several menu paths. There is no button to get there and no way to tick it off. Oppo, Realme and Vivo owners get no tip at all, although those phones are also known for stopping apps in the background.

Evidence: core/Permissions.kt:86-102: plain strings with arrows, "else -> null" for all other makers. ui/main/PermissionsScreen.kt:122-129 shows the card under the title "Your phone maker", without a button. core/OemGuidanceTest.kt checks only that a text exists. SPEC R-132 asks for "OEM guidance pages".

Suggestion: Numbered steps with a button to the app's settings page and a "Done" tick, and add Oppo, Realme and Vivo (R-132).

### U-176 The backup file leaves out the statistics without saying so
Severity: low · Size: medium · Checked: read in code and ADR · Decision: later

Someone who moves to a new phone with the exported file loses their streak and history. The screen speaks of alarms and settings, but does not mention what is missing.

Evidence: ui/extras/ExtrasViewModel.kt:116-117 exports alarms and settings only; ADR-019 describes the same. The export text is ui/extras/SettingsScreen.kt:135.

Suggestion: Add "Statistics are not included" to the text now; consider including them in a later version of the format (R-503, ADR-019).

### U-177 On a grey or tinted screen Color Hunt's colour square means nothing, but the name remains
Severity: low · Size: small · Checked: read in the code; that bedtime mode turns the screen grey was read in Android 15's code; not seen · Decision: no

With bedtime mode's grey screen, Night Light or inverted colours, the square that shows the colour to find looks grey or wrong. The task can still be done, because the name is written next to it and the camera judges the real colour, not the screen. The app does not notice the setting.

Evidence: ui/challenge/ColorHuntUi.kt:226-238 shows the square together with "Find: Tomato red" and the colour code. Grading uses the camera picture only. Android 15's DefaultDeviceEffectsApplier sets the colour saturation of the whole display for modes such as bedtime. No search term for grey-scale or inversion occurs in app/src. What is really missing is the name of the colour in view, which is already U-59.

Suggestion: No separate change. When U-59 is done ("Looks like: Olive"), the challenge is fully playable on a grey screen; add one picture test in grey for it (R-302, R-306).

## 2e. Look and motion

43 findings.

### V-01 Sizes every ringing screen must fit, and the height left for large digits
Severity: high · Size: large · Checked: unit test (rendered at ten sizes); camera screens rendered without a picture and without the exits below · Decision: do

Today each challenge works only from a certain screen size on, because everything is stacked in one column. The large standing digits have to fit in what is left, or push the keys and exits out of view.

Evidence: Section 4 has the height left for digits in every window size. At 200 % text none of the five challenges fits without scrolling at 320x568, 844x390, 411x450 or 411x300; Steps comes closest. In Math all keys and Submit are visible from 390x844 on; at 360x640 Submit is outside, at 844x390 and 411x300 the first row of keys is outside or cut. In Color Hunt, Lock in is visible at 390x844, 411x891 and 800x1280 and outside at 320x568, 360x640, 673x841 and in every window wider than high. The other screens scroll and reach their last button at every size. Cause: one scrolling column in ui/ringing/RingingScreen.kt:83-91.

Suggestion: Design the ringing screen for three shapes: tall (one column), wide (clock and task left, keys or grid and exits right) and low (under about 480 dp high: small clock, no standing digits). Keep the exits pinned outside the scrolling part. Let the digits take only what is left after keys and exits, and use the sizes above as picture tests (R-207, R-206).

### V-02 Several challenges together show two nearly identical bars, and the upper one stands still
Severity: medium · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

In a chain, one bar shows the whole chain and right below it another shows the current challenge. They look the same, differ slightly in width and have no label. The upper one does not move until a whole challenge is finished, although the app could count within it.

Evidence: [ringing-chain-start](pictures/ringing-chain-start.png): two empty bars about 24 dp apart. ui/ringing/RingingScreen.kt:113 always calls chain.overall(0f), while ChallengeState.kt:48 in the domain takes the progress of the current challenge. The bars are as wide as the page minus 32 dp and minus 64 dp. An empty bar also has a bright dot at its far end (library default), the only coloured thing in it. See also RingingScreen.kt:107-114, MathChallengeUi.kt:46, ClassicChallenges.kt:56, domain/challenge/ChallengeState.kt:47-48, [ringing-chain-second](pictures/ringing-chain-second.png).

Suggestion: Show the chain as separate segments, one per challenge, that fill as you go. In the new look the standing digits can take over this role. Pass the real progress to overall(). Touches R-200 and R-201.

### V-03 Alarms that are on, off or skipped look almost the same
Severity: medium · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

An alarm that is off keeps its full strong digits; only the switch and the missing small line with the time left tell it apart. A skipped one keeps its switch on, and only a longer time left and the button "Undo skip" hint at it. Scrolling through the list, you cannot tell at a glance what will ring tomorrow.

Evidence: [list-light](pictures/list-light.png) (05:45 off), [list-skipped-light](pictures/list-skipped-light.png) (06:30 skipped: "in 1 d 5 h", "Undo skip"). ui/main/AlarmListScreen.kt:128-133 uses the same colours whatever the state; :142-149 leaves out the time left and the Skip button when the alarm is off and renames the button after a skip. A running snooze changes only the time left; no word says that the alarm is snoozed. See also AlarmListScreen.kt:127-142, AlarmListScreen.kt:142-150.

Suggestion: Give each state its own look plus a word: off dimmed, skipped with "Skips tomorrow" next to the time, snoozed with "Snoozed until 7:10". In the new look digits of an alarm that is off can lie down. Touches R-103 and R-104.

### V-04 In light mode the clock and icons at the top of the phone are white on white
Severity: medium · Size: small · Checked: seen on Android 17 in every light picture of the list, editor, settings, statistics and setup · Decision: do

With the phone in light mode, the strip at the top looks empty on every normal screen of the app: time, signal and Wi-Fi are there but white on white. Someone setting an alarm cannot check the current time without leaving the app.

Evidence: Pictures [list-light](pictures/list-light.png), [editor-new-light-1](pictures/editor-new-light-1.png), [settings-light](pictures/settings-light.png), [statistics-light-1](pictures/statistics-light-1.png): in the area x 20-320, y 40-66 px every pixel is #FFFFFF (1.00:1), only the green battery shows; [list-dark](pictures/list-dark.png) is fine. app/src/main/res/values/themes.xml:2-5 uses the dark Theme.Material.NoActionBar with a transparent status bar, and neither enableEdgeToEdge nor windowLightStatusBar occurs in app/src/main. Android 14 and older are said to be unaffected; that was not seen. See also ui/ringing/RingingScreen.kt:88.

Suggestion: Set the colour of the status bar icons from the theme in use: dark icons on light screens, white ones on the ringing screen, which is always dark. Check it for each of the three colour sets.

### V-05 In light mode a near-black window shows at every start and flashes grey between screens
Severity: medium · Size: small · Checked: seen on Android 17 in both film strips · Decision: do

The app starts on a black screen with the icon and then switches to a bright one. Going from the list to the editor or back, the page turns clearly grey for a moment, because the black window behind it shines through while both screens fade.

Evidence: [motion-cold-start-light](pictures/motion-cold-start-light.png): about five dark frames (10 a second) before the light list. [motion-list-to-editor-and-delete](pictures/motion-list-to-editor-and-delete.png): last frame of row 1, frames 1-2 of row 3 and frames 2-3 of row 4 are grey, and the white status bar icons become visible in them. app/src/main/res/values/themes.xml:3 and colors.xml:2 set #101114 for light and dark; there is no values-night folder. MainActivity.kt:60 puts the NavHost on that window without a background of its own.

Suggestion: Give the window a light and a dark background that match the page colour, and put one background behind the NavHost. With three colour sets, use a neutral start colour that suits all of them, or set it from the stored choice.

### V-06 The clock in the app icon is tiny and sits up and to the left
Severity: medium · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

In the app list, on notifications, in the widget list and on the start screen the app's icon looks broken: a small clock in the upper left of a dark circle. It is the first thing people see, and the Play Store picture is meant to be exported from it.

Evidence: [launcher-icon](pictures/launcher-icon.png), [notification-ringing](pictures/notification-ringing.png), [widget-picker](pictures/widget-picker.png), [motion-cold-start-light](pictures/motion-cold-start-light.png). app/src/main/res/drawable/ic_launcher_foreground.xml moves the 24-unit clock by 30 without enlarging it, so it fills 30 to 54 of 108 and its middle is near 42 instead of 54. A scale of 2 would fill 30 to 78 and centre it, so the scale was probably forgotten. The single-colour icon (mipmap-anydpi-v26/ic_launcher.xml) uses the same drawing. docs/STORE.md:118 exports the store icon from it.

Suggestion: Add scaleX and scaleY of 2 now, which is a one-line fix. Draw the final icon with the new digits later, and check it as circle, square, single colour and start screen.

### V-07 The aiming square and the frames around words vanish on white things
Severity: medium · Size: small · Checked: seen on Android 17 · Decision: do

Point Color Hunt at something white and the square that shows where the colour is measured is gone. In the text challenge, words on white paper get frames that cannot be seen, so nothing tells you that the phone is already reading.

Evidence: [ringing-color-hunt-on-white](pictures/ringing-color-hunt-on-white.png): no square, only the green arc. That arc can be made out by its hue, although it has just 1.25:1 on white. [ringing-ocr-word-hunt-start](pictures/ringing-ocr-word-hunt-start.png) and [ringing-ocr-registered-text](pictures/ringing-ocr-registered-text.png): the frames show only where they cut through the letters. Plain white without an edge: ui/challenge/ColorHuntUi.kt:355; arc :359; white at 80 % for words ui/challenge/ScanPreview.kt:48. 'Snow white' (#F4F4F2) is itself a target, and white on it has 1.10:1.

Suggestion: Draw everything that lies over the camera picture twice: a dark line and a light line next to it, on every colour set. Touches R-301 and R-322.

### V-08 The bars in the statistics hang from the top, and snoozes, wake-ups and emergency stops look alike
Severity: medium · Size: small · Checked: seen on Android 17 and measured · Decision: do

The chart is upside down: bars start at the top and end at different heights below. Its three kinds of block differ only by hue. If one of a day's alarms was ended with the emergency stop, the whole wake-up part of that day turns red.

Evidence: [statistics-light-1](pictures/statistics-light-1.png) and [statistics-dark](pictures/statistics-dark.png). ui/stats/StatsScreen.kt:114-121 puts the Spacer after the blocks, so it pushes them up. Contrast between touching blocks: snooze to wake-up 1.05:1 light and 1.00:1 dark; emergency to wake-up 1.04:1 light and 1.34:1 dark. Line 118 colours all wake-ups of the day red when escapes > 0. The key is one sentence in words, line 125, without colour samples.

Suggestion: Put the empty space above the blocks, separate the kinds by lightness plus a gap or pattern, draw an emergency stop as its own marked block, and add a key with samples. Touches R-502.

### V-09 The bar that shows how long you hold the emergency stop appears below the edge of the screen
Severity: medium · Size: small · Checked: calculated from the screen dump and the code; seen only without a Snooze button · Decision: do

While someone holds the emergency stop during Math, a small bar should fill up. With a Snooze button beside it, the box is already cut off at the bottom and the bar is added underneath, so nothing seems to happen and people may let go too early.

Evidence: [ringing-math-start](pictures/ringing-math-start.png): the box runs from 754 to about 834 dp, the visible area ends at 820. ui/ringing/RingingScreen.kt:234-238 adds the bar as a new last line, which also makes the box grow under the finger. In [ringing-emergency-holding](pictures/ringing-emergency-holding.png) there is no Snooze button, the box is only 56 dp high and the bar just fits.

Suggestion: Fill the button itself from left to right while it is held, so it needs no extra line and is visible around the finger. Touches R-206.

### V-10 In the camera challenges right, wrong and a plain hint all look the same
Severity: medium · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

Math, Memory and the phrase show a mistake in red. Color Hunt shows a match and a miss in the same grey card with the same kind of sentence, and QR says "That's a different code." in the same style as its instruction. The good news at the end is hard to tell from a failure.

Evidence: [ringing-color-hunt-done](pictures/ringing-color-hunt-done.png) ("Match 91 % · ΔE 4.1. You're up!") against [ringing-color-hunt-start](pictures/ringing-color-hunt-start.png) ("Match 0 % · ΔE 42.6 - need 85 %"); [ringing-qr-start](pictures/ringing-qr-start.png) against [ringing-qr-wrong-code](pictures/ringing-qr-wrong-code.png). ui/challenge/ColorHuntUi.kt:317-328 has one card for both results; ui/challenge/ScanChallenges.kt:218 and :278 have one text style for every status. Red for mistakes: ClassicChallenges.kt:163-175, MathChallengeUi.kt:62-76.

Suggestion: Use one feedback line for all eight challenges with three looks, hint, wrong and right, each with its own icon and not only its own colour. Touches R-306.

### V-11 The volume jumps from 30 % back to full with no warning
Severity: medium · Size: small · Checked: unit test and read in the code · Decision: do

The alarm gets quieter at your first tap and jumps back to full volume 30 seconds after the last one (20 seconds in Activity). Nothing on the screen explains either change. It hits people who are busy with the challenge: aiming the camera, walking to another room, working out a long sum.

Evidence: domain/audio/VolumePolicy.kt:25-35. A test gave 0.3 at 29.9 s after the last touch and 1.0 at 30 s. ring/RingingService.kt:215-222 applies the value every 500 ms with no transition. Camera work deliberately doesn't count as activity (ADR-026). R-344 says the volume 'ramps back to full', but it jumps.

Suggestion: Raise the volume over 3 to 5 seconds instead of in one step, and show the state on the ringing screen, for example 'Quieter while you work' with a line that runs out over the last 10 seconds. The 30 % and 30 s of R-203 can stay. The line needs a redraw only while it runs.

### V-12 Right and wrong differ only in one small line, and your answer vanishes
Severity: medium · Size: small · Checked: seen on Android 17 (ringing-math-start, ringing-math-wrong, ringing-math-nearly-done); read in the code · Decision: do; a wrong answer tilts the box instead of laying a digit down (spec.md, Findings)

In Math, 'Solve 3 problems', 'Correct! 1 to go' and 'Not quite — try this one' share the same spot and size. At the same moment the sum is replaced and your answer is cleared. Half asleep you see a new sum and may not notice that the last answer was wrong, or what you had typed. Two wrong answers in a row show the same line unchanged.

Evidence: ui/challenge/MathChallengeUi.kt:62-76 (the line) and 104-111 (submit clears the input at once). domain/challenge/MathChallenge.kt:67-82 always creates a new problem. A wrong answer changes the colour and wording of that line, the sum and nothing else; the bar stays where it was.

Suggestion: Let the answer itself respond where the eyes are, on the large digits: for about half a second keep the typed answer visible and marked right (a digit stands up) or wrong (it falls over), then show the next sum. Mark it with shape or a symbol as well as colour, and don't block typing in the meantime.

### V-13 The sunrise light goes out the moment the alarm rings
Severity: medium · Size: small · Checked: seen on Android 17 (sunrise-end, ringing-after-sunrise); read in the code · Decision: do

For minutes the screen gets brighter until it is full of warm white light. When the alarm starts, the almost black ringing screen takes over at the phone's normal brightness, which is often very low at night. It gets dark exactly when you're supposed to get up.

Evidence: wake/SunriseActivity.kt:46-47 raises the window brightness to 100 % and closes when a ring starts. That brightness applies only to its own window, and nothing in ring/RingingActivity.kt sets one: screenBrightness appears nowhere else in the app. The ringing screen always uses the dark theme.

Suggestion: After a sunrise, let the ringing screen begin in the light: bright background and brightness kept, then a transition of a second or two into the look of the ringing screen, with brightness staying up until the alarm is solved. The new look needs a bright version of the ringing screen for this (R-402).

### V-14 Buttons, chips, keys, tiles and empty bars barely stand out, because the theme defines only eight colours
Severity: medium · Size: medium · Checked: measured in the pictures · Decision: do

The colours nobody chose come from the library: lavender chips and a lavender Add button beside brown switches and orange buttons. They hardly differ from the page. A chosen weekday or challenge is marked by nothing but such a pale fill, and Memory's tiles by nothing but a dim square, so a sleepy person has to look twice.

Evidence: ui/theme/Theme.kt sets eight colours per scheme. Contrast with the page, light / dark: chosen chip 1.26 / 2.03; outline of an unchosen chip 1.66 / 2.02; minute field 1.26 / 1.54; alarm card 1.26 / 1.54; Add button 1.25 / 2.02. While ringing: number key 2.03, Memory tile 2.02, empty progress bar 2.03, Snooze outline 2.02, emergency stop box 1.11. Chips have no tick (AlarmEditScreen.kt:165, 192, 319).

Suggestion: Define every colour role the app uses in each of the three colour sets, and let a test check 3:1 for chosen states, tiles, keys and control outlines in every set. Give a chosen chip a second sign besides its fill, such as a tick. Keep a lit Memory tile at least 3:1 from an unlit one. Touches R-207 and R-364.

### V-15 Color Hunt says the same thing four times and leaves no clear thing to look at
Severity: medium · Size: medium · Checked: seen on Android 17 · Decision: do

After a try the screen shows a live match, a best match with the needed value, a bar, and a card with the match again. The needed value is in the small print, not beside the big live number. All this fills the space that Snooze and the emergency stop need.

Evidence: [ringing-color-hunt-start](pictures/ringing-color-hunt-start.png): "Match 0 %", "Best so far: 0 % · need 85 %", a progress bar, "Match 0 % · ΔE 42.6 - need 85 %. Try something closer.", four colour samples and the hex code. ui/challenge/ColorHuntUi.kt:252-302.

Suggestion: Show one scale with the live value, a mark at the needed value and a mark at the best try, and let the result card replace the live row for a moment instead of being added below. R-302 and R-306 stay met.

### V-16 In the editor it is hard to see which label belongs to which choices
Severity: medium · Size: medium · Checked: measured in the screen dumps · Decision: do

The editor is one long column in which almost everything has the same distance. A label such as "Difficulty" is as far from the choices above it as from its own below. Headings, labels and switch texts are all equally large. Finding one setting means reading everything.

Evidence: [editor-new-light-2](pictures/editor-new-light-2.png): visible edge of the challenge chips to "Difficulty" 20 dp, "Difficulty" to its own chips 20 dp; between two rows of the same choice 16 dp. "Difficulty", "Pre-alarm" and "Vibration" have the same style as the switch texts. ui/main/AlarmEditScreen.kt:159 sets 12 dp between all elements, :289-296 adds only 8 dp above a heading. The page is about two and a half screens long.

Suggestion: Group related settings in cards, with small gaps inside and large ones between, and three clear levels: group, setting, value. Show rarely changed settings as one line with their current value that opens on tap.

### V-17 Choices that take one answer and choices that take several look the same
Severity: medium · Size: medium · Checked: seen on Android 17 and read in the code · Decision: do

Weekdays (several), difficulty (one), the kind of challenge plan (one) and the challenges themselves (one or several, depending on the plan) all use the same chips. You learn only by tapping whether the previous choice stays.

Evidence: [editor-new-light-1](pictures/editor-new-light-1.png), [editor-chain-light](pictures/editor-chain-light.png). ui/main/AlarmEditScreen.kt:165, :192 and :319 all use FilterChip; only a small line of text says "Pick one challenge." (:181-188).

Suggestion: Use a joined row of segments for "one of few", round day buttons in one row of seven for the week, and chips with a tick only where several are allowed.

### V-18 The app adds no motion, touch or sound feedback of its own
Severity: medium · Size: medium · Checked: read in the code; seen on Android 17 in film strips and pictures · Decision: do

When you type an answer, tap a Memory tile, finish a step of a chain or switch an alarm off, the screen simply jumps to its new state. What does move (ripples, switches, the fade between screens) comes with the libraries. The app never asks whether the phone is set to 'Remove animations'. Compose's own animations follow that setting anyway, but timers written by hand and a 3D engine would not.

Evidence: A search of app/src/main/kotlin finds no animate*, AnimatedVisibility, Crossfade, animateItem, HapticFeedback or SoundPool. The only vibration calls are the alarm's, in ring/AlarmPlayer.kt:154-178. Bars and rings get the raw value: ui/challenge/MathChallengeUi.kt:46, ui/challenge/ClassicChallenges.kt:56 and 118, ui/challenge/MotionChallenges.kt:51-55. A tapped Memory tile gets no state of its own: the tile colour depends only on `lit`, which is set only while the sequence plays (ClassicChallenges.kt:126-144). Reduced motion: no code in the app reads the setting, but Compose UI 1.13.1 (WindowRecomposer_androidKt.getAnimationScaleFlowFor) reads `animator_duration_scale`. Pictures: [motion-list-to-editor-and-delete](pictures/motion-list-to-editor-and-delete.png), [ringing-math-start](pictures/ringing-math-start.png), [ringing-math-wrong](pictures/ringing-math-wrong.png), [ringing-math-nearly-done](pictures/ringing-math-nearly-done.png). How it was checked: the animation setting was checked in the Compose library the app uses.

Suggestion: Add a short motion section to docs/SPEC.md, which has no requirement on motion or haptics today: which events get a response (right, wrong, step done, all done, saved, switched), how long it lasts, and what replaces it when animations are off. Read the animation setting in one place and pass it to everything that uses its own timer or 3D. One-off animations of 150 to 400 ms cost only a few dozen frames each.

### V-19 While the alarm vibrates, short touch vibrations can't be felt
Severity: medium · Size: medium · Checked: seen on Android 17 · Decision: do

The alarm vibrates in an endless pattern, at the same strength while you type or solve. Android drops a short vibration while a repeating alarm vibration runs. So a small buzz for 'key pressed' or 'right answer' would do nothing on the ringing screen, the one place where it matters most, unless the vibration is off for that alarm.

Evidence: ring/AlarmPlayer.kt:167-174 starts createWaveform(timings, 0), which repeats for ever, with USAGE_ALARM. It is started once and ended only by stop(). ring/RingingService.kt:215-222 lowers only the sound during a challenge, never the vibration. Standard is 600 ms on, 600 ms off (domain/model/Alarm.kt:13-21). Android's vibration log lists touch vibrations sent during a ring as "ignored_for_higher_importance".

Suggestion: Decide this before designing touch feedback. One way: while someone is actively solving, AlarmPlayer switches to a softer pattern with long gaps and plays the feedback itself as part of its pattern, then returns to the chosen one. Only AlarmPlayer may touch the vibrator, so feedback can never end the alarm's vibration (R-143, R-203, R-404). Otherwise rely on what can be seen and heard.

### V-20 On tablets every card, row, key and button stretches over the full width
Severity: medium · Size: medium · Checked: unit test (rendered at 800x1280 and 1280x800 dp) · Decision: do

The switch of an alarm sits more than a thousand dp away from its time, so it is easy to switch the wrong one. Number keys are 400 dp wide, and Save is a bar across the whole tablet.

Evidence: At 1280x800 dp: alarm text ends at x 179, its switch starts at x 1196 (ui/main/AlarmListScreen.kt); permission text ends between x 318 and 609 while its button starts at x 1112 or 1164 (ui/main/PermissionsScreen.kt:96-119); number keys and Submit fill the width (ui/challenge/MathChallengeUi.kt:92). No screen sets a maximum width. The nap window is fine, it stays 340 dp wide.

Suggestion: Give the content of every screen a maximum width of about 600 dp and centre it; number pad about 360 dp. From 840 dp on the list could use two columns. Add one tablet size to the picture tests.

### V-21 The ringing screen has no spare room for large 3D digits in Math and the camera challenges
Severity: medium · Size: large · Checked: measured in the screen dumps of a 390 x 844 dp phone · Decision: do

On an ordinary phone Math already runs past the bottom edge with today's flat clock, and Color Hunt pushes Snooze and the emergency stop off the screen. Digits that need more height would push the ways out further away, or hide the keys.

Evidence: Usable height is 52 to 820 dp. [ringing-math-start](pictures/ringing-math-start.png): clock 68-143 (75 dp high), problem 219-271, empty answer line 279-326, keys 366-646, Submit 658-722, exits from 754; 66 of the 80 dp of the emergency stop fit. [ringing-chain-start](pictures/ringing-chain-start.png): exits start at 790, so only 30 dp are visible. By contrast Shake ends at 552 and Steps at 540, leaving about 270 dp empty. At 200 % text on a small phone Math does not even show its last key rows ([large-text-small-phone-ringing-math](pictures/large-text-small-phone-ringing-math.png)); sideways it shows no key ([turned-ringing-math](pictures/turned-ringing-math.png)). Everything is one scrolling column, ui/ringing/RingingScreen.kt:83-91.

Suggestion: Plan three sizes for the digits before drawing them: large where the challenge is short (Shake, Steps), a strip of about 75 dp with Math and Memory, and small beside the task with a camera, a keyboard, 200 % text or sideways. In all of them the current time must stay readable while the digits lie down. Exits and keys keep their place first, digits take what is left.

### V-22 Long texts are set too tight; Hard sums run into each other
Severity: low · Size: small · Checked: calculated for Hard sums; tight lines seen on Android 17 in other challenges · Decision: do

The big texts get their size but not the line spacing to go with it. When a Hard sum such as 12 x 7 + 8 x 9 needs two lines, the lines overlap. The sentence to type, the word rule and the exercise title are cramped for the same reason.

Evidence: MathChallengeUi.kt:47-56 sets fontSize 44.sp and no lineHeight, so the 24 sp of the default text style stays. By calculation a Hard sum wraps always at 360 dp width, in about 92 % of cases at 384-393 dp and in about half at 411 dp. Same pattern: ClassicChallenges.kt:57-61 (26 sp), MotionChallenges.kt:168-176 (24 sp). Tight lines visible in [ringing-phrase-start](pictures/ringing-phrase-start.png), [ringing-ocr-word-hunt-start](pictures/ringing-ocr-word-hunt-start.png), [ringing-activity-jumping-jacks-start](pictures/ringing-activity-jumping-jacks-start.png). See also ClassicChallenges.kt:59, MathChallengeUi.kt:49, RingingScreen.kt:93, AlarmListScreen.kt:132, ui/challenge/ColorHuntUi.kt:235, [large-text-small-phone-ringing-phrase](pictures/large-text-small-phone-ringing-phrase.png), [large-text-small-phone-ringing-color-hunt](pictures/large-text-small-phone-ringing-color-hunt.png), [ringing-phrase-wrong](pictures/ringing-phrase-wrong.png).

Suggestion: Give every large text a line height that grows with its size, best through named text styles in the theme, and let the sum shrink to fit one line (R-207, R-360).

### V-23 Turning the phone starts the sunrise again from dark
Severity: low · Size: small · Checked: read in the code; not tried · Decision: do

If the phone is turned during the sunrise, the light goes back to dark red and starts from the beginning. It then does not reach full brightness before the alarm rings.

Evidence: wake/SunriseActivity.kt:41-45 keeps the progress and the start time only in 'remember', which is lost when Android creates the screen again after a turn. See also wake/SunriseActivity.kt:41-43, AndroidManifest.xml:58-66.

Suggestion: Work out the progress from the alarm's planned time, passed in the intent, instead of from the moment the screen opened. Touches R-402.

### V-24 "Good morning" and the phone's clock fade away as the sunrise gets brighter
Severity: low · Size: small · Checked: seen on Android 17 and measured · Decision: do

The sunrise screen shows one small pale line of text. By the time the screen is bright enough to wake someone, the line has almost disappeared, and so has the time at the top of the screen, which is what a person waking up looks for first.

Evidence: Contrast of the text: [sunrise-start](pictures/sunrise-start.png) 5.88:1, [sunrise-middle](pictures/sunrise-middle.png) 2.39:1, [sunrise-end](pictures/sunrise-end.png) 1.10:1. Status bar icons in [sunrise-end](pictures/sunrise-end.png) are white on #FFE7C8, 1.20:1. wake/SunriseActivity.kt:56 always uses 0x88FFFFFF; the screen has no theme.

Suggestion: Switch text and status bar icons from light to dark halfway through, and show the time and when the alarm rings. In the new look this is a natural place for the lying digits. Touches R-402.

### V-25 The + button covers the switch of an alarm
Severity: low · Size: small · Checked: seen in the pictures · Decision: do

The round + button sits exactly over the column of switches. The switch of the lowest visible alarm is partly hidden, and a tap there opens a new alarm instead.

Evidence: [list-light](pictures/list-light.png): the + button takes x 636-748, y 1496-1608 px and the 08:00 switch x 612-716, y from 1569 px. [large-text-small-phone-list](pictures/large-text-small-phone-list.png) shows the same on another card. The space at the end of the list (AlarmListScreen.kt:110) helps only for the last card. See also ui/main/AlarmListScreen.kt:85-87, [list-dark](pictures/list-dark.png), [list-permission-missing-light](pictures/list-permission-missing-light.png).

Suggestion: Place + in the middle at the bottom or in a bottom bar, or keep the switches clear of it.

### V-26 The emergency stop doesn't look like something you can press
Severity: low · Size: small · Checked: seen on Android 17 and read in the code · Decision: do

It is a grey rectangle with text, next to a rounded button for Snooze. It doesn't react to a short tap in any way: no colour change, no hint that you have to keep holding. Someone in panic taps, sees nothing and gives up.

Evidence: RingingScreen.kt:186-221: a plain Box with its own gesture code, no press effect; the bar for holding appears only while the finger is down (234-238). Pictures [ringing-math-start](pictures/ringing-math-start.png), [ringing-emergency-holding](pictures/ringing-emergency-holding.png). See also ui/ringing/RingingScreen.kt:186-189, [ringing-emergency-after-15-min](pictures/ringing-emergency-after-15-min.png).

Suggestion: Give it the shape of a button, quieter than the challenge but clearly pressable, and answer a short tap with "Keep holding" (R-206).

### V-27 Titles jump to the left as soon as they need two lines
Severity: low · Size: small · Checked: seen on Android 17 · Decision: do

Everything on the ringing screen is centred, but texts that wrap onto a second line are aligned left. It looks broken and is harder to read at a glance.

Evidence: Word rule, jumping jacks, sentence and QR hint in [ringing-ocr-word-hunt-start](pictures/ringing-ocr-word-hunt-start.png), [ringing-activity-jumping-jacks-start](pictures/ringing-activity-jumping-jacks-start.png), [ringing-phrase-nearly-done](pictures/ringing-phrase-nearly-done.png), [ringing-qr-start](pictures/ringing-qr-start.png). No textAlign at MotionChallenges.kt:168-176 and ClassicChallenges.kt:57-61, while RingingScreen.kt:102 and 120 have it. See also ScanChallenges.kt:205, ColorHuntUi.kt:292, [ringing-too-dark-offer](pictures/ringing-too-dark-offer.png), [ringing-phrase-start](pictures/ringing-phrase-start.png).

Suggestion: Centre these texts through one shared title style, together with the line height.

### V-28 "Wake up!" and the task below it stick together
Severity: low · Size: small · Checked: measured in the screen dumps · Decision: do

In seven kinds of challenge screen the instruction starts exactly where the greeting ends, so two lines of similar size read as one block. In Color Hunt the colour sample touches the greeting. What to do should be the clearest thing on this screen.

Evidence: "Wake up!" ends at 175.0 dp and the task starts at 175.0 dp in [ringing-shake-start](pictures/ringing-shake-start.png), -activity-steps-start, -activity-squats-start, -activity-jumping-jacks-start, -qr-start, -ocr-word-hunt-start and -color-hunt-start. In Math the problem has 44 dp of space above it. ui/ringing/RingingScreen.kt:94-133 sets no spacing, and the challenges bring different paddings of their own.

Suggestion: Let the ringing screen set one fixed distance between greeting and task, and make the task clearly larger than the label. The greeting can go when space is short.

### V-29 Colour samples in the history have no edge, so white and dark ones disappear
Severity: low · Size: small · Checked: calculated from the colours in the code · Decision: do

The Color Hunt history shows target and result as two plain dots. For "Snow white" on the light page there is almost nothing to see. During the hunt the same samples are squares with an outline.

Evidence: ui/stats/StatsScreen.kt:161-164: a circle without a border. #F4F4F2 on the page colour #FFFBF7 has 1.07:1; "Snow white" is a target on every level (domain Palette.kt:26). With outline and rounded square: ui/challenge/ColorHuntUi.kt:332-342.

Suggestion: Use one sample element with an outline that works on light and dark, in the hunt and in the history. Touches R-310.

### V-30 After a wrong Memory tile the bar still shows the old progress
Severity: low · Size: small · Checked: unit test · Decision: do

A wrong tile starts a new sequence, so you're back at zero. The bar keeps showing how far you had got until the new sequence has been played, which takes about 4 to 7.5 seconds, and then drops. It says you still have something you've already lost.

Evidence: domain/challenge/MemoryChallenge.kt:54-59 sets entered = 0, but ChallengeState.failed (domain/challenge/ChallengeState.kt:18-19) keeps the progress. Test on Easy, two right tiles and then a wrong one: progress 0.5, entered 0, phase SHOWING. It returns to 0 only in shown() (MemoryChallenge.kt:27-32). Timing: 700 ms plus 850 ms per tile (ui/challenge/ClassicChallenges.kt:178-180), 4 tiles on Easy, 8 on Hard.

Suggestion: Set the progress to 0 together with the failure, and show the fall back to zero: the digits fall over (R-364). Add it to the Memory tests.

### V-31 The emergency button doesn't react to a short touch
Severity: low · Size: small · Checked: read in the code; seen on Android 17 (ringing-emergency-holding, ringing-emergency-after-15-min-tapped) · Decision: do

The emergency stop is a flat field with no pressed state. A short tap on 'Hold 3 s' gives no useful answer. While you hold it, a thin bar appears at the lower edge, where your thumb may cover it. After 15 minutes a single tap ends the alarm with no sign that the button was pressed.

Evidence: ui/ringing/RingingScreen.kt:186-221 uses its own pointerInput without a ripple or a pressed state. The bar exists only while pressProgress > 0 (lines 234-238) and makes the field taller when it appears. Line 200 ends the alarm when the finger is lifted.

Suggestion: Fill the whole field while it is held, show at once that it has been touched, and after a short tap point out 'Keep holding'. Reserve the space so that nothing moves (R-206).

### V-32 Nothing keeps colours inside the theme
Severity: low · Size: small · Checked: searched the app code outside ui/theme for fixed colours · Decision: do

With three colour sets to choose from, a colour written straight into a screen stays the same in all of them and can clash or become unreadable. No check looks for that.

Evidence: Eight fixed colours on seven lines outside ui/theme: ColorHuntUi.kt:245, 340, 355, 359, ScanPreview.kt:38 and 48 (two on this line), and wake/SunriseActivity.kt:56. StatsScreen.kt:162 also has a grey as a fallback for an unreadable colour. Some are right to stay, such as black behind the camera. Texts have a guard (HardcodedTextTest); colours have none.

Suggestion: Add a test like HardcodedTextTest for Color(0x...) and Color.White or Color.Black outside ui/theme, counted per colour, with a budget of 8 that may only fall.

### V-33 Memory's tiles barely stand out from the background
Severity: low · Size: small · Checked: measured in the picture · Decision: do

In the Memory challenge the nine unlit tiles are the only sign of where to tap; they have no outline and no text. Their contrast to the background is 2.0 to 1, where 3 to 1 is the usual minimum for controls. The tiles are big, so most people will find them, but weak eyesight or sunlight on the screen makes it hard.

Evidence: [ringing-memory-start](pictures/ringing-memory-start.png), rectangle 20,560 to 200,720: tile #49454F on #101114 = 2.02:1. ui/challenge/ClassicChallenges.kt:126-133: a tile has only a fill colour (surfaceVariant, which the theme does not set). The 3:1 rule for controls is WCAG 2.1, point 1.4.11, level AA; R-207 asks for "WCAG AA contrast" without naming a version.

Suggestion: In every new colour set, give unlit tiles at least 3:1 against the background or a 3:1 outline, and keep the lit tile at least 3:1 from the unlit ones (5.5:1 today by calculation). Pin both ratios in a unit test over all colour sets. Touches R-207 and R-364.

### V-34 The sunrise light does not fill the screen
Severity: low · Size: small · Checked: read in the code; seen on Android 17 with the status bar over the colour · Decision: do

The sunrise is meant to light the room by turning the whole screen into a lamp. The clock, the status icons and the navigation bar stay visible on every version, and on Android 8 to 14 they lie on two dark strips above and below the colour.

Evidence: wake/SunriseActivity.kt:28-62 sets the lock-screen, screen-on and brightness options but never hides the system bars and does not draw behind them; the Box fills only the area the window gives it. Below Android 15 that area ends at the bars. How it was checked: the dark strips on Android 8 to 14 are worked out, not seen.

Suggestion: Let the sunrise screen draw behind the bars and hide them while it runs; a swipe can bring them back. Touches R-402.

### V-35 The alarm cards take so much room that only three and a half fit
Severity: low · Size: medium · Checked: seen in the pictures · Decision: later

Each card is tall and nearly half empty, because the actions have their own row. With more than three alarms you must scroll to see what is on; sideways only one fits.

Evidence: In [list-light](pictures/list-light.png) (390x844 dp) an active card is 187 dp high, including 48 dp for "Skip next" and "Delete". [turned-list](pictures/turned-list.png) shows one alarm. See also [motion-list-to-editor-and-delete](pictures/motion-list-to-editor-and-delete.png).

Suggestion: Move the rare actions into a menu or swipe and join label, days and challenge into fewer lines. Use two columns when the screen is wide.

### V-36 The app's name is cut off under its icon
Severity: low · Size: small · Checked: seen on Android 17, on a 390 dp wide phone with four icons in a row · Decision: later

The app list shows "Ultimate Ala...", so the one word that says what the app is gets cut.

Evidence: Picture [launcher-icon](pictures/launcher-icon.png), last row. app/src/main/res/values/strings.xml, app_name = "Ultimate Alarm", used for the launcher as well.

Suggestion: Decide on a shorter launcher label, at most about 12 letters, and keep the full name inside the app and in the store.

### V-37 The text challenge never highlights the text you registered
Severity: low · Size: small · Checked: read in the code · Decision: later

In word hunt the matching word gets a green frame. When scanning a registered text, every word keeps the same pale frame, even at the moment it matches, so you do not see which part of the object the phone recognised.

Evidence: ui/challenge/ScanChallenges.kt:179 sets the match to the word "registered", and :209 leaves exactly that case out of the highlighting. R-322 asks for frames over the picture and does not mention highlighting.

Suggestion: Highlight the words that belong to the registered text, or the whole area once it matches.

### V-38 The answer you type in Math appears in empty space, not in a field
Severity: low · Size: small · Checked: seen on Android 17 · Decision: later

Below the sum is a gap with no outline. Digits you type show up there, while the sum still ends in a question mark. It costs almost 50 dp of a screen that is already too full.

Evidence: [ringing-math-start](pictures/ringing-math-start.png): empty line from 279 to 326 dp. ui/challenge/MathChallengeUi.kt:57-61 draws a single space until something is typed; :48 always adds " = ?".

Suggestion: Put the typed digits in place of the question mark, in a marked field. That frees about 60 dp for the new digits.

### V-39 Headings, page edges and sliders differ from screen to screen
Severity: low · Size: small · Checked: seen on Android 17 and measured · Decision: later

The same kind of element looks different depending on where you are, so the screens do not feel like one app. No single difference hurts, but together they make it look unfinished.

Evidence: Section headings are coloured in the editor (AlarmEditScreen.kt:289-296) and black in settings and statistics (SettingsScreen.kt:116, StatsScreen.kt:100). "Permissions and battery" has no heading at all. Content starts 24 dp below the top bar's icons in four screens but 8 dp below in the list (AlarmListScreen.kt:89 has no top padding). Sliders have no dots, 6 dots or a dense row of dots ([editor-new-light-3](pictures/editor-new-light-3.png), [editor-new-light-2](pictures/editor-new-light-2.png), [settings-bedtime-on-light](pictures/settings-bedtime-on-light.png)). In light mode the top bar is white and the page cream, 1.03:1, a faint seam that looks accidental.

Suggestion: Build the new look from a small set of shared elements (section, setting row, slider, page frame) and use them on every screen.

### V-40 In the statistics six equal boxes hide the one number people care about
Severity: low · Size: small · Checked: seen on Android 17 · Decision: later

The wake-up streak is what motivates people, yet it has the same size and look as "Wake-up checks". Emergency stops are hidden in small print under "Snoozes", although the emergency dialog says they are recorded.

Evidence: [statistics-light-1](pictures/statistics-light-1.png). ui/stats/StatsScreen.kt:88-99: six identical tiles in three rows, "1 escapes" is the small line of the Snoozes tile.

Suggestion: Make the streak the large opening of the page in the new digits, show the rest smaller, and give emergency stops their own entry. Touches R-502 and R-206.

### V-41 While scanning, the status line can flicker, and success is hardly seen
Severity: low · Size: small · Checked: seen on Android 17 (ringing-qr-wrong-code); the flicker is only read in the code · Decision: later

The line under the camera follows every single camera picture, so it can switch back and forth quickly when the code is briefly not recognised. When the right code is found, the screen closes almost at once, and you hardly get to see that it worked.

Evidence: ui/challenge/ScanChallenges.kt:248-264 sets the status anew for each analysed picture, with no minimum time. Two pictures in a row with the right code are enough to finish (line 284), so 'Got it — hold steady…' shows only for a moment. For text recognition the bar falls back to 0 as soon as one picture misses (lines 184-185).

Suggestion: Keep a result on screen for at least about half a second, and use the same 'solved' state as the other challenges (R-363, R-323).

### V-42 The aiming square may not show the area that is graded
Severity: low · Size: small · Checked: read in the code; needs a phone that delivers another picture size · Decision: later

The square in Color Hunt is drawn for one picture size. If a phone's camera delivers larger pictures, only a smaller spot inside the square is graded, so a small object can seem to be hit and still score low.

Evidence: ui/challenge/ColorHuntUi.kt:371 fixes the square at 24/240 of the width. camera/ColorCamera.kt:51,111 asks for 320 x 240 but accepts the closest other size. With 640 x 480 the graded spot is half as wide as the square.

Suggestion: Work out the square from the size of the picture that really arrives (R-301, ADR-016).

### V-43 The eight challenges have no pictures, only names
Severity: low · Size: medium · Checked: seen on Android 17 and read in the code · Decision: later

The challenges are what makes this app special, but they appear as words of equal weight, and names such as "OCR" or "Activity" say little. The list shows them in small print. There is nothing to recognise at a glance.

Evidence: [editor-new-light-1](pictures/editor-new-light-1.png) and [list-light](pictures/list-light.png). In the whole app there are ten different icons: nap, statistics, settings, add, back, tick, warning, flash on and off, and the alarm clock; none stands for a challenge. All kinds of notification share the same small icon (drawable ic_alarm, six places).

Suggestion: Draw one set of icons for the eight challenges in the style of the new look and use them in the editor, the list, the chain steps and the statistics.

## 3. Worth keeping

**Ringing and stopping**

- The sound starts before the screen opens and before anything is read from storage (ADR-013), so a slow or broken database
  delays the challenge, not the noise. Vibration starts first, then four sounds are tried in turn, down to a generated tone.
- A rescue alarm is renewed every minute. After a kill the alarm was back in 3.3 seconds, after "Stop" in the list of active
  apps in 90 seconds.
- Two alarms at the same time both ring, each with its own challenge (ADR-023). Alarms missed during a restart ring once
  afterwards, oldest first (ADR-027).
- A snooze that can't be stored is refused and the alarm keeps ringing.
- A wrong answer never stops or silences the alarm. Only real input lowers the volume, to 30 % and never to nothing; a camera
  that merely sees something does not (ADR-026).
- Opening the app during a ring always leads to the challenge.
- If a camera or sensor fails, a backup challenge takes its place, so there is always a way to finish. The emergency stop is
  always there: three seconds of holding and an easy sum, and one tap after 15 minutes.
- The volume keys can't turn a ringing alarm down: they changed the media volume and left the alarm at 6 of 7.
- The chosen challenge, the place in a series, the target colour and the backup choice survive a turn of the phone.

**On the screen**

- The ringing screen is always dark and doesn't dazzle. Its big clock is readable at once and the same everywhere.
- Math has its own keypad with keys 64 dp high. Keys and result line stay in place for right and wrong answers.
- One big ring with a count in Shake and Activity shows goal and progress at arm's length. The 3D digits should be as clear.
- Color Hunt names the colour in words, shows the match live, shows how long to hold still, and is the only challenge that
  celebrates. Its hints are friendly: "That looks like a screen. Find a real object."
- "Show again" in Memory costs nothing, and no tile lights up twice in a row.
- At 200 % text Snooze and the emergency stop stack at full width, and everything can be reached by scrolling.
- One strong button per screen stands out. Light and dark both work, and permission states differ by shape as well as colour.
- In the list the time is the largest thing, "in 5 h 56 min" says how long, and "Skip next" lets someone sleep in once.
- In the editor, options appear only when they matter, and a chain numbers its challenges.
- Shake and Activity turn into Math when a screen reader is on. Buttons have names, and results in Math, Phrase and Memory
  are spoken.
- A nap takes two taps. Import never deletes anything and skips single broken alarms.

**In the code and the build**

- `:domain` holds the rules without Android, with random-input tests, 34 published colour pairs and a coverage limit.
- Most screens receive values and callbacks, and nearly all ordinary screens use theme roles. `RingingTheme` is one place to
  change the ringing look.
- The ringing screen draws about once a second when nobody touches it. Camera and sensors stop as soon as their challenge
  leaves the screen.
- No internet permission, checked for debug and release. Camera pictures stay in memory, and the log holds no alarm names or
  scanned text.
- The place numbers of alarm events are pinned by a test (ADR-018), so an update can't orphan alarms that are already set.
- The emulator script does a real restart, Doze, a time zone change and a hard kill on four Android versions.
- Signing secrets never reach pull request runs. The retry script repeats failed downloads, never failed tests.
- Text matching gives the same results with Turkish, Arabic, Thai and Persian as the phone's language.

## 4. What a redesign touches

**What any look has to get right**

- What must stand out while ringing, in this order: what to do now, how far you are, the time, then Snooze, then the emergency stop. Today the clock is loudest and the task sticks to the greeting.
- The current time must stay readable while the 3D digits lie in a heap, for example as small plain text; the heap alone cannot tell the time.
- The digits need fixed room that never pushes the task or the ways out: about 75 dp beside Math on a 390 x 844 phone, and up to about 270 dp more in Shake and Activity. Plan a small version for camera, keyboard, 200 % text and sideways, and a flat one for reduced motion.
- Pin Snooze and the emergency stop to one place at the bottom; everything else adapts.
- States that need their own look: alarm on, off, skipped, snoozed; Memory watch and tap; emergency stop hold and tap; hint, wrong, right; challenge running and finished. Never by colour alone.
- Digits lying or standing can carry meaning beyond the ringing screen: off alarm lying, next alarm standing, empty list as a heap, sunrise slowly rising.
- Every colour set needs all roles defined for a light page, a dark page and the always-dark ringing screen, plus its own status bar icons, start screen and drawings over the camera picture.
- Red for danger and mistakes must stay distinct from the main colour in each set; today red, brown and plum have practically the same lightness.
- Color Hunt needs neutral surroundings: strong theme colours next to the samples change how the target colour looks.
- Set a type scale with line heights and digits of equal width before the new font goes in, and check characters such as minus, times, arrow, tick and the delete sign in that font.

**Room for large digits.** Height left below the exits at 100 % text, in dp, measured by drawing the screens in a unit test. A
minus means that much has to be scrolled. The flat clock (75 dp) can be added. See V-01.

| Window | Math | Memory | Phrase | Shake | Steps |
|---|---|---|---|---|---|
| 320 x 568 | -278 | -139 | -26 | +4 | +16 |
| 360 x 640 | -234 | -136 | +18 | +48 | +60 |
| 390 x 844 | -30 | +38 | +222 | +252 | +264 |
| 411 x 891 | +17 | +64 | – | – | – |
| 673 x 841 | +19 | -196 | +295 | +301 | +313 |
| 800 x 1280 | +458 | +117 | +734 | +740 | +752 |
| 1280 x 800 | -22 | -843 | +254 | +260 | +272 |
| 844 x 390 | -432 | -818 | -156 | -150 | -138 |
| 411 x 450 | -372 | -325 | -96 | -90 | -78 |
| 411 x 300 | -522 | -475 | -270 | -240 | -228 |

Camera screens need the window's width plus about 335 dp for Color Hunt.

**Screen by screen**

- **General:** paths below are under app/src/main/kotlin/com/ultimatealarm/app. Change first: picture tests, theme (roles, font, shapes, stored set), shared components, editor view model, challenges split into state and drawing with progress passed up. Every screen change also touches docs/DEMO.md (texts and picture names), scripts/screenshot.sh (same names), docs/STORE.md (store pictures), docs/STRINGS.md with HardcodedTextTest (limit 95), app/src/main/baseline-prof.txt with BaselineProfileTest, and docs/ROADMAP.md and DECISIONS.md. baseline-prof.txt does not list ui/extras, ui/stats, surfaces or wake today.
- **Navigation:** MainActivity.kt with text routes onboarding, permissions, list, edit/{id}, stats, settings. State: the "onboarded" flag in its own preferences file, read directly in the activity. Tests: MainActivityRingRouteTest, RingRouteTest, BaselineProfileTest.
- **List:** AlarmListScreen and AlarmCard in ui/main/AlarmListScreen.kt, texts in ui/main/Format.kt. State: MainViewModel.alarms, missing permissions worked out in MainActivity.kt:72, a 30 s clock inside the screen. Tests: FormatTest only, no picture. Documents: DEMO 00-alarm-list, 15-chain-list, 16-random-list; STORE.md.
- **Editor:** AlarmEditScreen with Section, Toggle and Choice in ui/main/AlarmEditScreen.kt; EditRoute in MainActivity.kt:116-134. State: about twenty remembered values in the screen, nothing in a view model. Tests: none. Documents: DEMO 22-large-text-edit and the set-up steps of nearly every section.
- **Nap:** NapDialog in ui/extras/NapDialog.kt, opened from the list. State: ExtrasViewModel.napUntil, read once from the device-protected mirror. Tests: none for the dialog. Documents: SPEC R-501, STORE.md.
- **Statistics:** StatsScreen with Tile and Swatch in ui/stats/StatsScreen.kt. State: ExtrasViewModel.stats from the database. Tests: rules in :domain and ColorHistoryMappingTest, none for the screen. Documents: DEMO 26-stats, 20-escape-stats; SPEC R-502.
- **Settings:** SettingsScreen in ui/extras/SettingsScreen.kt; the colour choice belongs here. State: ExtrasViewModel.bedtime and message, stored in data/SettingsStore.kt; file access is in the screen. Tests: SettingsStoreDirectBootTest and BackupCodecTest, none for the screen. Documents: DEMO 25-backup-export and 25-backup-import; SPEC R-500, R-503; PRIVACY.md.
- **Permissions and onboarding:** PermissionsScreen in ui/main/PermissionsScreen.kt; titles and reasons in core/Permissions.kt, steps in core/PermissionFlow.kt. State: a counter in the screen that refreshes on return. Tests: PermissionFlowTest, OemGuidanceTest, none for the screen. Documents: DEMO 00-onboarding-permissions; SPEC R-131, R-504; PLAY_POLICY.md. One screen serves both first start and later visits.
- **Registration dialogs:** TextRegistration and CodeRegistration in ui/main/ScanRegistrationDialog.kt, sharing ui/challenge/ScanPreview.kt and rememberScanPreview with the morning challenge. State: remembered in the dialog, handed to the editor. Tests: RegistrationTextTest (rules) and CameraPreviewBoundsTest (preview, on a device). Documents: DEMO 05-ocr-register-text, 07-qr-register; ADR-033.
- **Ringing frame:** RingingScreen in ui/ringing/RingingScreen.kt, RingingControlsLayout.kt and RingingTheme.kt, hosted by ring/RingingActivity.kt. State: RingingSession (RingState and ChallengeRun), with local copies of step, failures and snooze mode. Must work over the lock screen and before the first unlock. Tests: RingingThemeTest, RingingControlsLayoutTest, ChallengeRunTest, RingPlansTest, RingingScreenFontScaleTest, ChainStepStateTest, AlarmFiresTest. The font test looks for "Snooze", "or tap in" and "Hold 3 s for emergency stop". Documents: DEMO 15, 17, 22-large-text-ringing, 23, 24; ADR-034. The 3D digits replace RingingScreen.kt:93 and need progress from the challenge.
- **Snooze and emergency stop:** controls in RingingScreen.kt:134-169, EscapeButton :175-241, EscapeMathDialog :246-275. State: remembered in the screen; rules in EscapePolicy in :domain. Tests: rules in :domain and RingingScreenFontScaleTest. Documents: DEMO 17 and 20 with their pictures; SPEC R-140. Hold time, tap count and labels are behaviour, not decoration.
- **Challenge frame:** ChallengeHost in ui/challenge/ChallengeHost.kt chooses the challenge, the backup and the accessible alternative. State: ChallengeRun plus a remembered fallback flag. Tests: ChainStepStateTest, AccessibleAlternativeNoticeTest (looks for "Accessibility is on" and a progress bar). Documents: DEMO 21-camera-fallback-math, 22-talkback-color-hunt.
- **Math:** MathChallengeUi in ui/challenge/MathChallengeUi.kt. State: MathChallenge from :domain, remembered in ChallengeHost. Tests: ChallengeScreenshotTest with math.png, math_dark.png and math_font200.png. Documents: DEMO 12-math, 12-math-wrong. The easiest challenge to redraw first.
- **Phrase:** PhraseUi in ui/challenge/ClassicChallenges.kt:48-88. State: PhraseChallenge plus the typed text in the screen. Tests: ChallengeScreenshotTest with phrase.png and phrase_font200.png. Documents: DEMO 13-phrase.
- **Memory:** MemoryUi in ui/challenge/ClassicChallenges.kt:95-160. State: MemoryChallenge plus the playback position in the screen. Tests: ChallengeScreenshotTest with memory.png; ChainStepStateTest looks for "Show again". Documents: DEMO 14-memory.
- **Shake:** ShakeUi in ui/challenge/MotionChallenges.kt:190-225 with ProgressRing :45. State: counter from :domain and a sensor created in the screen. Tests: rules in :domain only. Documents: DEMO 11-shake.
- **Activity (steps, squats, jumping jacks):** ActivityUi in ui/challenge/MotionChallenges.kt:75-186 with ProgressRing. State: counters from :domain, sensor created in the screen, quiet period set through ChallengeServices. Tests: rules in :domain only. Documents: DEMO 08, 09 and 10.
- **Color Hunt:** ColorHuntUi, swatches and Reticle in ui/challenge/ColorHuntUi.kt. State: engine, camera, torch and dark timer in the function; target colours in ChallengeRun. Tests: engine rules in :domain, BoxTransformTest, CameraPreviewBoundsTest on a device. Documents: DEMO 01 to 04; ADR-016 (aiming mark) and ADR-033. Swatches must show the exact colour, untouched by the theme.
- **Text scan (OCR):** OcrUi and ScanControls in ui/challenge/ScanChallenges.kt:149-226, preview in ScanPreview.kt. State: tracker and progress in the function. Tests: rules in :domain, CameraPreviewBoundsTest. Documents: DEMO 05-ocr-registered-scan, 06-ocr-word-hunt.
- **Code scan:** CodeUi in ui/challenge/ScanChallenges.kt:230-281 with the same preview and controls. State: in the function; the registered code comes from the alarm. Tests: rules in :domain only. Documents: DEMO 07-qr-scan, 07-qr-wrong-code.
- **Sunrise:** SunriseActivity in wake/SunriseActivity.kt without the app's theme; colours and brightness from Sunrise.kt in :domain. State: progress in the screen, from the start time. Tests: colour ramp in :domain, none for the screen. Documents: DEMO 18-sunrise; SPEC R-402.
- **Widget:** NextAlarmWidget in surfaces/NextAlarmWidget.kt, content from surfaces/NextAlarmSurfaces.kt. State: device-protected mirror, refreshed by the coordinator. Tests: none for the drawing. Documents: ADR-018, SPEC R-501, STORE.md. Compose fonts and 3D drawing do not work here; it needs its own simple version.
- **Tile:** NextAlarmTileService in surfaces/NextAlarmTileService.kt, same source as the widget. The system draws it, so only icon and text can change. Tests: none. Documents: ADR-018, SPEC R-501.
- **Notifications:** ring/Notifications.kt (ringing :98, bedtime :120, fallback :146, sunrise :217), wake/PreAlarmService.kt:50-56 and wake/WakeCheckNotifier.kt. Texts are already in strings.xml. Tests: RingFallbackTest. Documents: DEMO 18-pre-alarm-notification, 19-wake-check-notification. Only icon, accent colour and text can follow the new look; channels and full-screen behaviour must stay.

## 5. Today's numbers

Measured on 31 December 2026 on one emulator with Android 17, 780 x 1688 pixels at 320 dpi (390 x 844 dp), started with
`-gpu host`, on a Mac that was partly busy (load 6.9 to 7.3). Compare only with runs on the same machine; a real phone is
slower. All with the release build, signed for testing.

| What | Result | How |
|---|---|---|
| Cold start | 150, 144, 142, 128, 134 ms; median **142 ms** | five times: `adb shell am force-stop com.ultimatealarm.app`, wait 2 s, `adb shell am start -W -n com.ultimatealarm.app/.MainActivity`, read `TotalTime` |
| Size of the APK | release **67,638,195 bytes**, debug 93,309,096 bytes; of it about 21 MB for one phone type, by adding up the parts for arm64 | `./gradlew :app:assembleRelease :app:assembleDebug`, `stat -f %z` on each APK |
| Scrolling the list | 440 frames, 20 late (**4.55 %**), 0 % by the older count; 50 % within 17 ms, 90 % 18, 95 % 19, 99 % 20 ms | six alarms (`tools/seed.py list`), `adb shell dumpsys gfxinfo com.ultimatealarm.app reset`, ten swipes up and down, `adb shell dumpsys gfxinfo com.ultimatealarm.app` |
| A ring with three sums | 130 frames, 14 late (**10.77 %**), 1 by the older count (0.77 %); 50 % within 17 ms, 90 % 17, 95 % 18, 99 % 19 ms | "Test my alarm", reset as above once the ringing screen is open, `tools/ui.py solve`, then `dumpsys gfxinfo` |
| Full check from `CLAUDE.md` | passes, 104 tasks | the command in `CLAUDE.md` |

Contrast, measured in the pictures with `tools/contrast.py` (text needs 4.5 to 1, controls and large text 3 to 1): the sum
while ringing 16.74; a number key 2.03; a Memory tile 2.02; a chosen chip 1.26 in light and 2.03 in dark. More in
V-14.

Battery use was not measured: an emulator can't.

## 6. Pictures

Each picture is 780 x 1688 pixels unless its name begins with `turned-` (1688 x 780) or `large-text-small-phone-` (720 x
1280, text at 200 %). Those a finding refers to are in `docs/review/pictures/`, 540 pixels wide, film strips 1400; the others
were only looked at. `tools/phone.sh` sets the emulator up and has the commands used below. `light` or `dark` in a name is the
phone's setting (`adb shell cmd uimode night yes`). `-1`, `-2`, `-end` are the same page scrolled down.

**Opened directly, with `tools/seed.py list` and `stats` or `clear` for the empty ones:** list-light, list-light-end,
list-dark, list-dark-end, list-empty-light, list-empty-dark, nap-dialog-light, nap-dialog-dark, settings-light,
settings-light-end, settings-dark, statistics-light, -light-1, -light-2, -light-end, -dark, -dark-end,
statistics-empty-light, statistics-empty-dark, permissions-from-settings-light, permissions-from-settings-dark,
editor-new-light-keyboard, -light-1, -light-2, -light-3, -light-end and the same for dark, editor-edit-light-1, -2, -end and
the same for dark (the 06:30 alarm), editor-chain, -random, -type-a-phrase, -memory, -shake, -color-hunt, -ocr, -qr-barcode and
-activity, each light and dark (that challenge tapped).

**Setting up**

| Picture | How it was reached |
|---|---|
| first-launch-light, -light-end, -dark, -dark-end | fresh install without `-g` |
| permission-dialog-notifications-light, -dark, permission-dialog-camera-light | "Allow" on that card |
| permissions-notifications-refused-light, -refused-tapped-again, -refused-for-good-light | refused once, tapped again, refused twice |
| permissions-granted-except-battery-light, -light-end | installed with `-g`, `dumpsys deviceidle whitelist -PACKAGE` |
| permissions-battery-page | the button on the battery card, then scrolled down |
| list-permission-missing-light, list-two-permissions-missing-light | `adb shell pm revoke` for notifications, and `appops set PACKAGE USE_FULL_SCREEN_INTENT deny` |
| list-ringing-channel-blocked-light | the notification type "Ringing alarm" switched off in Android's settings |
| list-skipped-light | "Skip next" on 06:30 |
| list-snoozed-light | `ring`, "Snooze", then the app opened |
| nap-running-light, -dark, nap-dialog-running-light, -dark, after-nap-back-in-app | nap of 20 minutes started; clock moved past its end, solved |
| editor-ocr-unregistered-save-light, list-after-unregistered-ocr-light | "Registered text" chosen and saved without a text |
| editor-ocr-scan-dialog-light, editor-qr-scan-dialog-light, -dark, editor-qr-barcode, editor-ocr-with-text-light | "Scan text" or the code window with a page or a barcode as the camera picture (`tools/words.py`) |
| editor-ocr-registered-light | meant to show a registered text, but shows "No text registered"; use editor-ocr-with-text-light |
| editor-scan-dialog-after-ring | scan window left open while a camera alarm rang and was solved |
| editor-save-tapped-twice | two taps on "Save" 0.12 s apart |
| settings-bedtime-on-light | bedtime reminder switched on |
| settings-export-picker, settings-exported-light, settings-imported-light, list-after-import-light | export to Downloads, import of the same file |
| settings-import-partly-light, settings-import-error-light | an exported file with one time changed to 99:30; a JSON file from elsewhere |
| large-text-small-phone-* | `adb shell wm size 720x1280`, `settings put system font_scale 2.0` |
| turned-* | `settings put system accelerometer_rotation 0` and `user_rotation 1` |

**Ringing**, all with `ring "{$(single TYPE)}"` or `chain`:

| Picture | How it was reached |
|---|---|
| ringing-math-start, -wrong, -nearly-done | `ui solve 2` for nearly done, `ui wrong` |
| ringing-math-hebrew | `adb shell cmd locale set-app-locales PACKAGE --user 0 --locales he` |
| ringing-phrase-start, -keyboard, -wrong, -nearly-done; ringing-memory-start, -wrong, -nearly-done | typed with `adb shell input text`; tiles read with `tools/memory.py` |
| ringing-shake-start, -nearly-done | `shake 18` |
| ringing-activity-steps-start, -nearly-done, -rejected | one step: `acc 0:13.5:0` 0.13 s, `acc 0:6.5:0` 0.13 s; rejected: quick shakes in between |
| ringing-activity-squats-*, ringing-activity-jumping-jacks-* | squat: `acc 0:6.5:0` 0.55 s, `0:13.2:0` 0.5 s, `0:9.8:0` 0.5 s; jumping jack: `acc 0:22:0` 0.09 s, `0:9.8:0` 0.65 s |
| ringing-color-hunt-start, -on-white, -black, -done, -flashlight-on, ringing-too-dark-offer | `hunt '#HEX'` and a plain camera picture of the right, a white or a black colour; the offer comes after 20 s in the dark |
| ringing-ocr-word-hunt-start, ringing-ocr-registered-text, -wrong, ringing-qr-start, -wrong-code | columns `ocrMode` REGISTERED_TEXT and `registeredText`; `registeredCode` and `registeredCodeFormat` 32; page or barcode as the camera picture |
| ringing-word-hunt-by-itself | Easy word hunt with MILK, COFFEE, BREAD as the camera picture; repeat until a fitting word is asked for |
| ringing-chain-start, ringing-chain-second | `chain MATH MEMORY` |
| ringing-backup-from-start, -halfway | camera permission revoked before, or given and the button for the backup tapped |
| ringing-emergency-asking, -wrong, -holding, -after-15-min, -after-15-min-tapped | button held 3 s; clock moved on by 15 minutes |
| ringing-snooze-needs-challenge-start, -asking, ringing-no-snooze-left | column `snoozeJson` with `challengeToSnooze`; column `snoozeCount` 3 |
| ringing-moment-after-success, ringing-two-alarms-first, -gap, -second | quick screenshots after the last answer; two alarms for 07:00 |
| ringing-before-first-unlock | PIN set, alarm three minutes ahead, `adb reboot`, not unlocked |
| ringing-nap-over-app-banner, notification-ringing-popup-light, notification-ringing, notification-ringing-swiped | nap due with the app open; "Test my alarm", then Home before it rings; notification list opened; swiped sideways |
| ringing-with-incoming-call | `adb emu gsm call 5551234` during a ring |
| ringing-left-with-home | Home, then 40 s |
| crash-keeps-stopping | `adb shell am crash com.ultimatealarm.app` twice during a ring |
| ringing-after-sunrise, sunrise-start, -middle, -end, notifications-sunrise | columns `preAlarmMinutes` 10 (5 for the first picture) and `sunrise` 1, screen off; clock at 06:50, 06:55 and 06:59:40 |
| wake-check-notification-popup, -shade | wake-up check after 1 minute; pop-up caught within four seconds |
| notification-bedtime | alarm at 07:00, reminder on, clock to 22:44:30, then 23:00 |

**On the home screen:** widget, widget-dark, widget-no-alarm, widget-picker, launcher-icon (widget added by hand), tile
(`adb shell cmd statusbar add-tile PACKAGE/.surfaces.NextAlarmTileService`).

**Film strips:** motion-list-to-editor-and-delete (7 pictures a second), motion-cold-start-light (10 a second), from
`adb shell screenrecord`.

**The same picture twice:** list-two-permissions-missing-light and list-permission-missing-light,
permission-dialog-notifications-light and permissions-notifications-refused-tapped-again, first-launch-light and
permissions-notifications-refused-light, list-light and nap-running-light, settings-light and settings-light-end,
statistics-light-1 and statistics-light-2.

**Not taken:** word hunt, registered text and code when nearly done (they finish with the first match); a film strip of a
ringing screen; dark mode with large text.

## 7. Not checked, and why

- **A real phone.** None was available. So loudness, vibration as felt, colours and light in a real room, real walking,
  squats and jumps, print and codes from paper, battery use and heat are open. An alarm during a call, with headphones or in a
  car needs one too (E-30, E-94).
- **Android 8 to 16 by eye.** Only an image with Android 17 was at hand, plus Android 8.0. Battery use "Restricted" on Android
  9 to 13 (E-06) was only read. CI rings on Android 8, 12, 14 and 17.
- **Phone makers.** Samsung, Xiaomi, OnePlus and Huawei have their own rules for background apps. Whether the app's advice
  matches their menus was not checked.
- **Hearing the app.** TalkBack, Switch Access and Voice Access were not run; what they say comes from the code and the
  element lists (U-61, U-169).
- **Real foldables, tablets and split screen.** The sizes were drawn in unit tests only.
- **An update at the moment of an alarm.** Five tries with updates of 0.1 to 0.2 seconds, four of them across the minute, all
  rang (E-18).
- **The widget after two quick changes** (E-43) and alarms in the same millisecond (E-23): read in the code only.
- **Google Play's current rules** and known security problems in the libraries: not looked up. Real signing, an upload and a
  real cloud backup were not tried.
- **Less than fully read:** `docs/IOS.md`, the release checklist in the README, `docs/TRACES.md`, the debug tools, the licence
  of the bundled alarm tone, and how the statistics treat midnight, a time zone change and the streak.
