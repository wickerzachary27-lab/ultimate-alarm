# Ultimate Alarm — Product & Engineering Specification

Status: living document. Owner: project maintainers. Last major revision: 2027-01-01.

Ultimate Alarm is an Android alarm clock that can only be dismissed by completing
real-world challenges. The headline challenges are **Color Hunt**, **OCR** and
**Activity**, backed by a library of classic challenges, smart snooze rules,
gentle-wake features and a wake-up check that makes sure the user actually stays up.

This document expands the project goal into testable requirements. Each
requirement has an ID (`R-xxx`) that tests, ADRs (`docs/DECISIONS.md`) and the
roadmap (`docs/ROADMAP.md`) refer to.

A row that ends with a task (" · T28") says what that task builds for release 1.0; its
brief is in `docs/plan/tasks/`. Until the task is merged, the app behaves as before.
A row without a task holds today.

---

## 1. Scope and platform

| ID | Requirement |
|----|-------------|
| R-001 | Android first. Native Kotlin, Jetpack Compose UI, `minSdk 26`, `targetSdk`/`compileSdk` = latest stable API supported by the build toolchain (see ADR-002). |
| R-002 | Libraries: CameraX, ML Kit (on-device models only, bundled — no Play-services download path for text), Room, Hilt, kotlinx-serialization. |
| R-003 | Alarms are scheduled with `AlarmManager.setAlarmClock()` only. WorkManager, `setExact*` and inexact alarms are never used for the user-facing alarm. |
| R-004 | Fully offline, single user. No backend, no accounts, no third-party analytics or crash reporting SDKs. The app does not request the `INTERNET` permission. |
| R-005 | Camera frames are processed in memory only. They are never written to disk, logged, or transmitted. Only derived values (a color, recognised text, a barcode payload) may be stored, and only when the feature needs them. |
| R-006 | The repository is public. No secrets, keystores or signing passwords are ever committed. Release signing uses CI secrets. |
| R-007 | iOS (optional, phase 8) uses AlarmKit; a document lists which challenges iOS cannot support before the system alarm UI. |

## 2. Architecture overview

```
:domain  (pure Kotlin/JVM, no Android deps)
   schedule/   next-fire computation, snooze math, pre-alarm, wake-up check timing
   challenge/  Challenge contract, difficulty presets, chain/random composition,
               math, phrase, memory, shake counting, escape logic
   color/      sRGB↔CIELAB, CIEDE2000, score curve, palette, anti-cheat heuristics
   ocr/        text normalisation, Levenshtein, word-hunt rules, frame stabiliser
   activity/   step validation, accelerometer step detector, rep detectors
   audio/      volume policy (engaged vs idle), ramp curves
   stats/      streaks and aggregates
   backup/     backup document model + migration
:app     (Android) Room, Hilt, AlarmManager, receivers, foreground service,
         ringing activity, Compose screens, CameraX/ML Kit/sensor adapters
```

* Everything that decides *whether* or *when* something happens lives in `:domain`
  and is unit tested (≥ 90 % line coverage, enforced by Kover).
* Android adapters (camera, sensors, audio, alarm manager, clock) sit behind
  interfaces so tests can feed recorded frames, images and sensor traces.

## 3. Reliable alarm core (must ship before any challenge)

### 3.1 Next-fire computation (`:domain/schedule`)
| ID | Requirement |
|----|-------------|
| R-100 | An alarm has: local time (hour, minute), a set of repeat weekdays (empty = one-shot), enabled flag, optional skipped date, optional snooze state, pre-alarm offset, and a reference time zone policy (wall-clock: always local zone of the device). · T20 |
| R-101 | One-shot alarm: fires at the next occurrence of `hh:mm` strictly after "now". After it fires and is dismissed it is disabled. A new alarm starts as a one-shot at 07:00, with no days chosen. · T41 |
| R-102 | Repeating alarm: fires at the next occurrence on an enabled weekday strictly after "now". |
| R-103 | Skip-next: the next day the alarm would ring on is skipped, and the one after it rings. What is stored is the date, so the skip holds when the phone changes its time zone or its clock. The skip stays when the alarm is saved with the same time and days, and goes when one of them changes. · T20 |
| R-104 | Snooze: while snoozed, the next fire is the snooze end instant, regardless of the schedule. A snoozed alarm can't simply be switched off, changed or deleted: the app asks, and after "Solve the challenge" the alarm rings at once (R-156). Only its challenge or the emergency stop carries the change out; snoozing again drops it. What was asked for survives a crash and a restart. The same holds while an alarm rings, waits for another one to end, or was cut off and is about to ring again, and while its snooze is due but hasn't rung yet. A loaded file leaves such an alarm as it is. If the phone's clock is set back, the snooze is at most as far ahead as the alarm's longest snooze. · T28 |
| R-105 | DST gap (local time does not exist): fire at the first valid instant after the gap (e.g. 02:30 on a spring-forward day where 02:00→03:00 fires at 03:00). |
| R-106 | DST overlap (local time exists twice): fire once, at the **earlier** offset. |
| R-107 | Time-zone change: alarms are wall-clock; on `TIMEZONE_CHANGED` the next fire is recomputed in the new zone. |
| R-108 | Leap days and month boundaries are handled by `java.time` arithmetic; a property test asserts the result is always strictly after now, always within 8 days (repeating) or 1 day + DST shift (one-shot), always on an enabled weekday, and has local time equal to the alarm time unless in a DST gap. |
| R-109 | Pre-alarm (gentle wake) fires `preAlarmMinutes` before the main alarm, only if that instant is still in the future. |
| R-110 | A ring at the alarm's own time starts with the full number of snoozes, also if an earlier snooze was never answered, for example because the phone was switched off. · T28 |

### 3.2 Scheduling & rescheduling (`:app`)
| ID | Requirement |
|----|-------------|
| R-120 | Every pending event (main, pre-alarm, snooze, wake-up check) has one `setAlarmClock()`; each main and each snooze has a second one 90 s later (R-127). The show-intent opens the app's alarm list. · T08 |
| R-121 | Reschedule all alarms on `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`, and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`. |
| R-122 | Direct boot: device-protected storage holds a copy of each alarm's schedule (time, days, skip, snooze, gentle wake, name, sound) and of the events that are set. Before the first unlock every alarm rings on every day it is set for, not only the first, with its name and the Math challenge; snoozing needs the unlock (R-170). After the unlock the database counts alone; only if its file was lost, the copy brings the alarms back (R-136). · T36 |
| R-123 | If Android doesn't allow exact alarms, a card with the reason and a button to fix it stands fixed above the alarm list (at 200 % text it scrolls with the list), and every alarm that is on says "Won't ring" in place of the time left. The app never silently falls back to inexact alarms. · T33 |
| R-124 | Saving, deleting, switching and skipping an alarm run to their end even if the page or the app is left in that moment. An alarm that was stored and is on is also set at Android, and a deleted one is not. If setting fails, the app tries again by itself: at once, after 10 s and after 60 s. The same holds for alarms loaded from a file. · T03 |
| R-125 | If an alarm can't be stored or set, the app says "Saving didn't work. Try again." The editor stays open with everything entered, and trying again never stores the alarm twice. · T03 |
| R-126 | A stored alarm that can't be read in full still rings, at its time and on its days, with Math if its challenge can't be read, and never keeps the other alarms from being listed and set. The list says below it that part of it couldn't be read, until it is saved or switched again. Neither a ring nor "Skip next" nor Undo overwrites the part that couldn't be read. If a stored chain or random set names a challenge this version doesn't know, the others stay. · T06, T19, T20, T53 |
| R-127 | If the alarm clock of an alarm or a snooze doesn't get through, the second one rings it 90 s later as what it was, so a snooze stays a snooze. If the list of planned events can't be read, it rings as an ordinary alarm. Once its ring has started, or the alarm was moved, skipped, switched off or deleted, the second one is gone: after an alarm was solved nothing rings 90 s later. Widget, tile and the report of missed alarms never show it. · T08 |
| R-128 | A ring that Android dropped, for example during an update of the app, rings a few seconds after the app next sets its alarms, if it is at most 6 h late. This needs no restart of the phone. An alarm that rang, waits its turn, was solved or was snoozed never counts as dropped. · T44 |
| R-129 | An alarm missed by more than 6 h doesn't ring. A notification names it with its time and the likely reason, and a one-shot alarm is then switched off. · T44 |
| R-136 | If the file that holds the alarms is damaged and Android deletes it, the app puts every alarm back from its second copy (R-122) and sets it again, with its time, days, name, sound, gentle wake, skip and snoozes. It rings with Math until another challenge is chosen. The list says so until someone has answered the card. This happens only when the file had to be made anew, so a deleted alarm never comes back. · T53, T59 |

### 3.3 Permissions
| ID | Requirement |
|----|-------------|
| R-130 | `SCHEDULE_EXACT_ALARM` (API 31–32) / `USE_EXACT_ALARM` (API 33+), `POST_NOTIFICATIONS` (33+), `USE_FULL_SCREEN_INTENT` (checked with `NotificationManager.canUseFullScreenIntent()` on 34+; guide to settings if denied), `CAMERA`, `ACTIVITY_RECOGNITION` (29+), `WAKE_LOCK`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`/`MEDIA_PLAYBACK` per ADR. Notifications count as allowed only if the type "Ringing alarm" is on and loud too (T11). The page "Permissions and battery" has two groups, needed by every alarm and needed only by some challenges, and shows only what this Android version can refuse (T42). · T11, T42 |
| R-131 | Before Android asks for a permission, the app says what it is for: on the permissions page (T42), when a challenge that needs it is chosen (T46), or when an alarm is saved or switched on (T53). It never asks while an alarm rings. After a final no, the button opens Android's settings instead. · T42, T46, T53 |
| R-132 | Battery use and "Don't pause this app when unused" (from Android 11) belong to what every alarm needs. The page says step by step what to choose in Android's list and then opens that list. For phones by Samsung, Xiaomi, OnePlus and Huawei it adds the steps for that maker; for Xiaomi, Redmi and POCO these include "Show on Lock screen" and "Display pop-up windows while running in the background". · T42 |
| R-133 | Each time the alarm list comes to the front, the app checks what could keep an alarm silent or hide its screen: exact alarms, notifications, the notification type "Ringing alarm", full-screen alarms, restricted battery use, Do Not Disturb that blocks alarms, a paused app, and a very low alarm volume. The list shows the worst of them, says what will happen, and has one button that leads to the place where it can be changed. What an Android version can't answer counts as all right. · T11 |
| R-134 | If a phone lacks a page of Android's settings, the app's own page there opens instead, or else Android's settings. The app never crashes over it. · T11 |
| R-135 | When an alarm is saved or switched on and a permission it needs is missing, the app asks for it then, and says what happens without it. The answer never undoes the saving or switching on. · T53 |

### 3.4 Ringing
| ID | Requirement |
|----|-------------|
| R-140 | `AlarmReceiver` → starts `RingingService` (foreground, Android 14+ type declared per ADR-004) → posts a full-screen-intent notification → `RingingActivity` (`showWhenLocked`, `turnScreenOn`, keeps screen on). |
| R-141 | The sound plays as an alarm (`AudioAttributes.USAGE_ALARM`), so it is heard in silent mode, and during Do Not Disturb as long as that lets alarms through. The alarm stream sets how loud it is. If Do Not Disturb blocks alarms, the sound is muted and the app warns beforehand. · T11 |
| R-142 | A partial wake lock is held only while ringing. Whoever starts the ring takes it with a timeout, and the service takes it or extends it at every start, also when Android restarts the service by itself. It is released when the ring ends, unless a new ring has just started. · T02, T19 |
| R-143 | If the chosen sound can't be opened, doesn't play within 2 s or stops in the middle, the next one plays: the phone's alarm sound, a bundled one (`res/raw/fallback_alarm`), and at last `ToneGenerator` on the alarm stream. This is checked as long as the alarm rings. The vibration is started again every 10 s and when the display goes off. **An alarm is never silent.** · T12 |
| R-144 | Crash-safe path: every step (receiver, service start, notification, activity launch, player) is wrapped; on failure it falls back to the next most basic mechanism and writes a local-only log entry (`files/logs`, rotated, no PII, never uploaded). If the app itself crashes or is killed while an alarm rings, it sounds again, each time, also after several crashes in a row: within 10 s after an error in the app's own code, otherwise within 25 s. Only "Force stop" in Android's settings can't be prevented (R-514). · T02 |
| R-145 | The camera works from the lock screen without unlocking (activity shown over keyguard; camera permission granted at setup). |
| R-146 | If the app crashed while an alarm rang, that ring goes on with a plain screen: the time, three sums as in Math on Normal, number keys and the emergency stop, and no Snooze. If the phone or a person closed the app, the normal screen comes back (Android 11 and later; before that, a ring whose screen was open comes back plain). The next ring, and every ring after a restart of the phone, has the normal screen again. · T02 |
| R-147 | While an alarm rings the app adds no vibration to the alarm's own: not for a tap, an answer, a counted movement or a mistake. · T14 |
| R-148 | The digits move for at most 2 s when the alarm starts to ring, and for at most 1 s after each step, counted movement, mistake or new minute. In between they draw nothing. Beside a camera picture, with "Remove animations" on and in battery saver they show the new state at once. · T15 |
| R-149 | After the last right answer and after the emergency stop, sound and vibration end at once, at most half a second later: only the note that the alarm is over is written before. If the app is killed after that note, the alarm stays ended and its next ring is set all the same. · T19 |
| R-150 | If the stored alarms can't be read when a ring ends, its next ring is set from the alarm that was ringing, and all alarms are set again a minute later. · T19 |
| R-151 | A snooze ends the sound only once its ring is set. If that fails or takes longer than 5 s, the alarm goes on ringing and can still be solved or stopped. A tap on Snooze that comes after the alarm was solved does nothing. · T19 |
| R-152 | An alarm that comes due in the moment another ring ends still rings. · T19 |
| R-153 | A button that has to be held shows how far the hold is. Letting go early, or moving the finger away, empties it and says "Keep holding". Holding Enter or Space does the same. With a screen reader or switch access its action works at once. · T21 |
| R-154 | Snooze and the emergency stop stand at the bottom of the ringing screen in the same place during every challenge, without scrolling, up to 200 % text and with the keyboard open. They belong to the screen and not to the challenge, so they work even if the challenge can't be shown. · T25 |
| R-155 | For 0.4 s after another challenge or another question appears, snooze and the emergency stop ignore touches. The challenge itself doesn't. · T25 |
| R-156 | An alarm can be made to ring before its time: from the question about a snoozed alarm (R-104), and from "I'm up" on the sunrise (R-402). It is the alarm's real ring, with its challenge, and starts at 30 % volume. Its planned ring is taken back only once the early one sounds. If the early one doesn't start, the planned ring comes at its time. · T28 |
| R-157 | The first picture of the ringing screen has the time, the alarm's name (or "Alarm") and the emergency stop, and says "Getting your challenge" until the alarm has been read. After 2.5 s Math takes that place. If the alarm is read later, its own challenge replaces Math only as long as nothing has been solved. · T43 |
| R-158 | If an alarm doesn't ring at its own time, the screen says why: a snooze is over, "Are you up?" wasn't answered, a nap is over, or it is a test. If someone made it ring early, the screen says what solving does: "Solve this to switch the alarm off" (or "to delete the alarm", "to change the alarm"), or after the sunrise "Solve this and the alarm won't ring". A screen reader hears the alarm's name as the title of the screen. · T43 |
| R-159 | Music and podcasts of other apps pause while an alarm rings. If Android refuses this, or another app takes the sound back, the alarm goes on sounding at the same volume. · T45 |
| R-160 | While a phone or internet call is under way the alarm sounds from the loudspeaker (Android 9 and later, if the phone lets the app choose one) and vibrates even if its vibration is set to "None". A call that only rings changes nothing. · T45 |
| R-161 | When an alarm, a nap or a test has ended, a screen says how it ended and what comes next: solved, stopped by the emergency stop, snoozed, nap over, test rang, or another alarm follows. It appears only after sound and vibration have stopped, and nothing keeps running for it. A new ring replaces it at once. · T52 |
| R-162 | That screen closes by itself: after 5 s when snoozed, 20 s when a wake-up check follows, otherwise 10 s. After a test it waits for an answer. With a screen reader or switch access on it stays until it is closed, except when another alarm follows; that screen closes after 10 s if nothing rings. Only the last of several waiting alarms shows "You're up", unless the phone's storage hangs and nobody knows yet that another one waits. · T52 |
| R-163 | If the ringing screen is left while an alarm rings, the app opens it again after 20 s, and every 20 s until it is in front; if the display goes off, at once. While the phone's own unlock page is open for a snooze (R-170), it waits. On a phone in use Android may show a banner in its place. Sound, vibration and the progress of the challenge are not touched by this. · T56 |
| R-164 | While the ringing screen is in front, the ring's notification is silent and small and covers nothing. It names the alarm by time and name, and a tap on it opens the challenge. · T56 |
| R-165 | Each type of notification has one sentence in Android's settings that says what it is for. The types the alarm needs say "Keep this on." · T56 |
| R-166 | The first picture of the ringing screen shows the time as text and the digits flat. 3D digits start only once the challenge can be used, and take the place of the flat ones after their first good picture. Nothing else on the screen moves. · T57 |
| R-167 | If the first 3D picture takes longer than a second, or 3D reports an error or draws too slowly, the digits go on flat and 3D stays off at least until this ring ends. Sound, challenge and both ways out go on unchanged. · T57 |
| R-168 | If the app ends unexpectedly while 3D digits are open on any screen, every screen shows flat digits until the app is updated. The same holds when the app can't read or write its note about it. · T57 |
| R-169 | 3D digits are drawn only while a digit moves, and close when the screen goes off or another app comes to the front. In battery saver, with "Remove animations" and on phones without OpenGL ES 3.0 the digits are flat on every screen. · T57 |
| R-170 | If an alarm rings after a restart before the phone was unlocked, and it has a snooze left, "Unlock to snooze" stands in place of Snooze. It opens the phone's own unlock page while the alarm goes on sounding. Once the phone is unlocked, the alarm's own snooze is there within 2 s, and its own challenge takes the place of Math as long as nothing was solved. Solving and the emergency stop never need the phone unlocked, and unlocking alone neither ends nor snoozes an alarm. · T36, T51 |

### 3.5 Alarm list and pages
| ID | Requirement |
|----|-------------|
| R-171 | With "Remove animations" on, switches, choices, opening rows, sheets and messages show their end state at once. · T14 |
| R-172 | A short message stays for 6 s, or 10 s with "Undo", and twice as long with a screen reader. A newer message takes its place. "Undo" works once. · T14 |
| R-173 | Every question comes as a sheet from the bottom edge. Back, or a tap beside it, gives the answer that changes nothing. · T14 |
| R-174 | A page reacts once to Save, Delete and Back. A second tap while it closes stores nothing again and never leaves the app without a page. · T18 |
| R-175 | If the alarm to be edited no longer exists, the editor closes and the list says "This alarm no longer exists". It never opens as a new alarm, and the app never says that it was saved. · T18, T24 |
| R-176 | Until there is a translation, every screen runs from left to right, whatever language the phone is set to. · T18 |
| R-177 | What was entered in the editor is still there after the phone is turned and after Android closed the app in the background, including a label or code that was scanned. · T24 |
| R-178 | Saving keeps every setting that wasn't changed, also one the editor doesn't show. It switches the alarm on. · T24 |
| R-179 | The list says which alarm rings next and in how long, or that no alarm is on. It says "No alarm yet" only after the stored alarms have been read. Off, skipped and snoozed are each said in words or by shape, never by colour alone. While no alarm is on and no nap runs, its digits show the current time, and a line says it in words, so that nobody takes it for an alarm. · T33 |
| R-180 | Before saving, the editor says when the alarm will ring and in how long, or which day is skipped. The sentence follows every change of time and days. · T41 |
| R-181 | The time is entered with number keys. No order of digits can give a time that doesn't exist, with 12 and with 24 hours. Half a number is still there after the phone is turned. · T41 |
| R-182 | Leaving the editor with changes asks "Save changes?". Without changes it closes at once. · T41 |
| R-183 | After saving, the list says when the alarm rings. A deleted alarm can be brought back with "Undo" as long as its message stays (R-172); it then has all its settings and is armed as before. · T53 |
| R-184 | A running nap is shown on the list with its time and a way to cancel it. If it rings before every alarm, it counts as the next one. · T53 |
| R-185 | A ring that was missed or cut off is named on the list, with the time and the reason, until the person has answered the card. · T53 |

## 4. Challenge framework

| ID | Requirement |
|----|-------------|
| R-200 | Every challenge reports while it runs how far it is (0 to 1), how many answers were wrong, and whether it is solved. It reaches 1 only when it is solved, a wrong answer never solves it, and a solved challenge is counted once. Each type names what it needs (camera, step sensor, accelerometer, registered text or code) and its accessible alternative. · T22 |
| R-201 | Per alarm the challenge plan is one of: `Single(type)`, `Chain(list)` (all in order), `RandomOf(set)` (one picked at ring time, uniformly, deterministic given a seed for tests). It always has at least one challenge: the last one can't be removed. · T46 |
| R-202 | Difficulty presets `EASY`, `NORMAL`, `HARD` per alarm, mapped to each challenge's parameters in one table (`DifficultyPresets`). |
| R-203 | While someone works on a challenge the alarm goes on sounding at 30 % of its volume, or at the volume its rise has reached if that is still lower, so the first touch never makes it louder. After 30 s without input, 20 s in an Activity challenge, it rises within 4 s to where it would be without input. · T12 |
| R-204 | Failing a challenge never silences or dismisses the alarm. The user may retry indefinitely. |
| R-205 | If a challenge can't run (camera not allowed or not there, no picture, no movement sensor, too dark, nothing registered, text or code recognition not available, phone not unlocked since its restart), its replacement challenge runs instead (default Math; before the first unlock always Math). One line on the screen says what was replaced and why, or "Your replacement challenge" if the person asked for it (R-213). Never silent dismissal. · T43, T51 |
| R-206 | Emergency stop: holding its button for 3 s puts one easy sum in the challenge's place, and the right answer stops the alarm. A wrong answer changes nothing but the message. After `escapeAfterMinutes` (default 15) of ringing one tap stops it, also from a keyboard or a switch; changing the phone's clock while the screen is open doesn't bring that closer. The completed hold counts as input, so from then on the alarm is at 30 % as in R-203. The open sum and what has been typed survive turning the phone. It is called "emergency stop" everywhere, and every use is recorded in the statistics. · T32 |
| R-207 | Every challenge declares an accessible alternative (e.g. high-tolerance Color Hunt, OCR with spoken feedback, Math with large keypad). Every control has a name for the screen reader and is at least 48 dp high and wide to the finger; only the seven days of the week, which stand in one row, may be 46 dp wide where the row has less than 328 dp, and a seventh of the row where it has less than 314 dp. Every screen can be used with 200 % text. Text has a contrast of at least 4.5 to 1; large text (from 24 sp, or bold from 19 sp), icons, charts, and every edge or fill that is the only sign of a control, its state or progress have at least 3 to 1. This holds in all three colour sets and on every ground: dark, light, ringing, after a sunrise, and the grey around a camera picture. Only what can't be used at the moment may have less, and then words say so. No state is told by colour alone. · T04 |
| R-208 | No challenge solves itself. What could be met without a person (Color Hunt's steady aim, a word, registered text, a code) counts only after someone has touched the ringing screen or picked the phone up since the ring began. Picked up means turned by at least 30° for 0.5 s; the alarm's own vibration isn't enough. One touch is always enough, also without an accelerometer, and holds for the rest of the ring. · T10 |
| R-209 | Turning or unfolding the phone, another window size and dark mode change nothing in a running Math, Type a phrase or Memory: what is solved stays solved, the sum, sentence or sequence stays the same, and so does what has been typed. The count of wrong answers stays too. · T22 |
| R-210 | Turning or unfolding the phone, or a change to dark mode, keeps the colour to find, the best try and the starting scene of Color Hunt, and the rule or best match of a scan. The camera starts again. · T26, T27 |
| R-211 | An alarm with Scan text and "My own label", or with QR / barcode, can't be saved while the label or code is missing, and the editor says what is missing. If it is missing when the alarm rings, the replacement challenge comes, never a different task of the same challenge. · T41 |
| R-212 | The editor says of every challenge what has to be done and whether it gets you up or can be done in bed. Under the difficulty it says what it means for each chosen challenge, with the numbers from `DifficultyPresets`. · T46 |
| R-213 | In every challenge with camera or movement the screen offers the replacement challenge ("Do Math instead") after 2 minutes without progress, and from the start while switch access or voice control is on. In the dark Color Hunt offers it sooner (R-308). A screen reader says once that it is there. The replacement has to be solved like any other challenge. · T51 |
| R-214 | Voice control counts as an accessibility aid: with it, Shake and Activity become Math, as they do with a screen reader. · T51 |
| R-215 | Moving a screen reader's focus counts as input, so the alarm stays at 30 % meanwhile, for at most 5 minutes without a touch. · T51 |
| R-216 | While the alarm is quieter, the screen shows it, and shows the last 10 s of it running out. When it gets louder again, the screen says "Getting louder". · T51 |
| R-217 | Once the last challenge is solved, snooze and the emergency stop no longer react, so a late tap can't bring the alarm back. If a snooze can't be saved, the screen says so and both work again. The emergency stop also works again if the alarm still rings after 8 s. · T51 |
| R-218 | If an alarm will ring with its replacement challenge because the camera isn't allowed, its line on the list says so. If it did ring with another challenge today, the line says which. · T53 |

## 5. Headline challenges

### 5.1 Color Hunt
| ID | Requirement |
|----|-------------|
| R-300 | On ring: show the target colour and the colour the camera sees as two large fields next to each other without a gap, with the target's friendly name and its hex, e.g. `#3A7BD5 – Ocean blue`. From 130 % text size on the hex is left out. · T39 |
| R-301 | The reticle samples a 24×24 px region at the preview centre (in analysis-image coordinates) and takes the per-channel **median**. The square on the picture shows exactly this region, in every size and shape of the picture. · T39 |
| R-302 | Live readout: the sampled colour next to the target, its friendly name, the live match %, the needed % and the best try so far on one scale. It changes at most ten times a second. · T39 |
| R-303 | Scoring: sRGB (gamma-decoded) → XYZ (D65) → CIELAB → **CIEDE2000 ΔE** (kL=kC=kH=1). Score curve `S(ΔE)`: monotone, `S(0)=100`, `S(5)=90`, `S(≥40)=0`. Curve (ADR-006): `100 − 2·ΔE` for ΔE ≤ 5; `90·((40 − ΔE)/35)^1.2` for 5 < ΔE < 40; `0` for ΔE ≥ 40. Continuous and strictly decreasing on [0, 40]. Reference points: ΔE 3.5 → 93 %, ΔE ≈ 6.6 → 85 %, ΔE ≈ 11.6 → 70 %. |
| R-304 | Verified against the 34 Sharma, Wu & Dalal (2005) CIEDE2000 reference pairs to 4 decimal places. |
| R-305 | A try in Color Hunt is a tap on **Lock in**, or a steady aim (ΔE between successive samples < 2 for 1.5 s). The steady aim counts only once someone is there (R-208) and, after any try, only when the picture has moved since. A tap always counts. · T10 |
| R-306 | One message says what a try gave: found, with its %; or not close enough, with its % and the name of the colour seen; or why it was refused. Pass thresholds: Easy 70 %, Normal 85 %, Hard 93 %. Unlimited retries; the best try stays marked on the scale. · T39 |
| R-307 | Targets come from a curated palette of realistically findable colours, each tagged with a difficulty tier; no target repeats within 7 days (history-based) while the tier has an unused colour (always at up to two Easy hunts a day); beyond that, the least recently used target is chosen, so a target repeats only after every other colour of its tier (ADR-028). If the history can't be read within 1 s, any colour of the tier may come. The result is stored after the challenge was reported as solved, so storing never delays the end of the alarm. · T26 |
| R-308 | Camera: AE and AWB are locked (Camera2 interop `CONTROL_AE_LOCK`, `CONTROL_AWB_LOCK`) after 1 s of metering. Metering starts once someone is there (R-208) and it is light enough to grade; it starts again when dark turns to light, when the flashlight is switched and when the camera comes back. The lock is removed when the camera stops. The flashlight switch shows what the light really does; without a flash there is none. "Too dark to grade" stands in place of the match and blocks every try below the limit. The limit is a mean luminance of 0.03, or 60 % of the target's own luminance if that is lower. After 20 s of darkness the replacement is offered, also when no new picture comes; a brighter moment of less than 3 s doesn't start this time again. · T10, T26, T39 |
| R-309 | Anti-cheat (configured through the alarm's difficulty: on for Hard, off for Easy, Normal and the accessible preset; ADR-028): a try is refused as a screen when two of three signs are there: a saturated middle much brighter than the edge, temporal flicker (frame-to-frame luminance oscillation), moiré (high-frequency periodic energy in the patch). It is refused as the same place while the picture still resembles the starting scene: the first picture of the hunt that wasn't too dark, taken once more after the first metering. · T10, T26 |
| R-310 | History of the last 20 colour hunts: the target, the own colour, the match in percent and the day. A colour that wasn't found says "not found" and has no percent. · T35 |
| R-311 | With a screen reader the match is spoken at most every 2 s, and at once when it passes the needed value. While it is too dark, "Too dark" is spoken instead of the match. The colour in view is spoken by its name. · T39 |

### 5.2 OCR challenge (ML Kit Text Recognition v2, bundled Latin model)
| ID | Requirement |
|----|-------------|
| R-320 | Mode A – registered text: at setup, scan a printed label. Once the same text was read in three pictures in a row the app asks whether to use it; it is stored only after a second scan has reached a similarity of 0.90. Stored are whole printed lines, the one nearest the middle of the picture and its neighbours, at most three. To dismiss, scan again; pass when normalised Levenshtein similarity ≥ 0.85 (Hard 0.90, Easy 0.80). Texts registered by earlier versions stay valid. · T47 |
| R-321 | Mode B – word hunt: a random rule, e.g. starts-with letter, min length ≥ N, contains number N, ends-with, contains double letters. Any recognised word that satisfies it passes. Accents don't matter: É counts as E, Ö as O. · T10 |
| R-322 | Show a box around every word or code that was read, over the preview, drawn in a light and a dark line. What fits gets a thicker box and a tick. · T40 |
| R-323 | Require a stable result across 3 consecutive analysed frames: for a word hunt any fitting word that is in all three, for registered text a similarity above the threshold. Frames count only once someone is there (R-208). · T10 |
| R-324 | Ignore the phone's own UI: every text the ringing screen can show during a word hunt, the alarm's name and the clock are excluded from matches. · T27 |
| R-325 | Normalisation: Unicode NFKC, lowercase, collapse whitespace, strip punctuation. |
| R-326 | With a screen reader, what was read is spoken at most every 3 s; a result is spoken at once. · T40 |
| R-327 | A word hunt names up to four of the words it can read when none of them fits. A different code is called wrong; text or codes that were not read are not. · T40 |
| R-328 | Registering a label or a code says why it can't go on: the text has fewer than 4 letters or digits; nothing was found for 10 s, with the note that only Latin letters and numbers are read; the camera isn't allowed, with the way to allow it; the camera gives no picture. · T47 |
| R-329 | Leaving the registration of a label or a code before its end keeps the one that the alarm had. Turning the phone keeps the step it was at. · T47 |

### 5.3 Activity challenge
| ID | Requirement |
|----|-------------|
| R-340 | N steps: the number of the difficulty (Easy 30, Normal 60, Hard 120), which follows when the difficulty changes, or a number of your own from 30 to 500, which stays until you go back to the difficulty's. · T46 |
| R-341 | Sources in priority: `TYPE_STEP_DETECTOR`, then `TYPE_STEP_COUNTER` deltas, then a tested accelerometer step detector (`AccelStepDetector`). |
| R-342 | Optional rep modes: squats and jumping jacks, detected from accelerometer magnitude/axis patterns; tested on traces in `domain/src/test/resources/traces`. The phone's own step sensor is used only for steps, so walking never adds a repetition through it. · T10 |
| R-343 | Anti-cheat: reject cadence > 4 steps/s (over a 2 s window) and hand-shake patterns (high-frequency, low-amplitude vertical periodicity with dominant non-vertical axis). The screen says why a movement didn't count, until 3 s after the last one that was refused. · T38 |
| R-344 | The screen shows how many are still to go; the count survives turning the phone. After 20 s without a counted movement the volume rises as in R-203. While the proximity sensor is covered, no touch does anything, the emergency stop included, but for at most 30 s after the last counted movement, or after it was covered if nothing was counted since. This holds for Shake too. · T38 |

## 6. Classic challenges
| ID | Requirement |
|----|-------------|
| R-360 | Math: Easy single-digit addition (3 problems), Normal two-digit +/− and single multiplication (3), Hard multi-step `a × b + c × d` (4). No answer is negative. A wrong answer brings a new sum and takes nothing away. Default backup challenge. · T30 |
| R-361 | Type-a-phrase: type an English sentence exactly (case-sensitive on Hard, case-insensitive otherwise). It counts as soon as it is right. At least 20 sentences for each difficulty, and none of the last five comes again. Pasting is refused and the app says so. Full-width letters count as normal ones. With switch access on, the sentence comes from Easy and dictation is allowed. · T31 |
| R-362 | Shake: N shakes (Easy 20, Normal 40, Hard 70) with intensity threshold scaled by difficulty; debounced peak detector. A bar shows how hard the phone is shaken and where the limit is, and the app says "Harder!" while it moves without reaching it. The count survives turning the phone. · T38 |
| R-363 | QR/Barcode: register a code at setup (ML Kit Barcode via CameraX); of several codes the one nearest the middle counts, and it is stored only after a second scan gave the same payload and format. At ring time the same payload and format in 2 consecutive frames solves it, once someone is there (R-208). The app shows a code by its kind and its last four characters, never in full, because a QR code can hold a password. · T10, T47 |
| R-364 | Memory: repeat a tile sequence on a 3×3 grid; length Easy 4, Normal 6, Hard 8. A mistake restarts with a new sequence, and the progress is 0 at that moment. All nine tiles are on the screen at once, in every position of the phone. Watching the sequence again costs nothing. · T31 |

## 7. Wake-up system
| ID | Requirement |
|----|-------------|
| R-400 | Snooze rules per alarm: max snooze count (0 = no snooze), snooze length list (e.g. 10 → 7 → 5 min; last value repeats), optional challenge required to snooze. The snooze button says how long the next snooze is and how many are left. With none left, "No snoozes left" stands in its place. While steps, repetitions or shakes are counted it has to be held for 1 s. While someone solves a challenge to snooze, one tap changes that to switching the alarm off, and what is solved stays solved. · T51 |
| R-401 | Gentle wake: X minutes before the alarm a soft sound of its own, not the alarm's, rises from silence to 15 % of the alarm volume, with a light vibration unless the alarm's vibration is "None" (before the first unlock that isn't known, so it vibrates then). It ends after 60 s, when the alarm rings, or with "Stop the soft sound". Stopping it changes nothing about the alarm. One notification, with the alarm's name and time, stands for gentle wake and sunrise. · T45 |
| R-402 | Sunrise screen: in the last X minutes before the alarm's planned time a screen brightens from deep red to warm white over the whole display. It shows the time and when the alarm rings. "I'm up" starts the alarm's ring early, with its challenge (R-156), and never switches the alarm off without it. Before the first unlock after a restart the button is missing. How far the light is follows the planned time, so a turned or reopened screen goes on where it was. The screen closes when the alarm rings, or two minutes after its planned time if it doesn't. · T55 |
| R-403 | Wake-up check: N minutes after an alarm was solved or stopped, the app asks "Are you up?", as a full screen on a locked or dark phone (T37) and as a notification on one in use (T29). Without an answer within 60 s, or 3 minutes with a screen reader or switch access, the alarm rings again with its challenge. One answer counts for every check that is open. Leaving the screen or swiping the notification away is no answer. A check that couldn't be asked at its time, because the phone was off or the app was being updated, is asked afterwards if it is at most 30 minutes late; an older one is dropped. · T29, T37 |
| R-404 | Volume rise (duration per alarm, 0–120 s) and vibration pattern per alarm. A ring begins at the lowest step of its rise, never with a moment of full volume, and is at full volume at the end of the rise, also if the phone's clock is changed meanwhile. A ring that goes on after an interruption begins at full volume, and one that was started early at 30 % (R-156). · T12 |
| R-405 | While any alarm rings, "Are you up?" waits: it is asked a minute after its time, and again each minute until nothing rings. If its time runs out while another alarm rings, it is asked anew afterwards instead of ringing at once. · T29 |
| R-406 | "Are you up?" makes one short, gentle sound on the alarm channel and one short vibration, so it is heard on a phone set to silent. · T29 |
| R-407 | While an alarm is snoozed, a silent notification says which one and when it rings again. It has no button, because there is no way out without the challenge, and it is gone once the alarm rings or is no longer snoozed. · T52 |

## 8. Extras
| ID | Requirement |
|----|-------------|
| R-500 | Bedtime reminder: a notification at `ring − sleep − 15 min`, with sleep between 4 and 12 hours. For each day only the first alarm that rings from 3:00 until before 12:00 counts, and the next reminder is the earliest one still ahead. It names the time to be asleep by, the length of sleep and the time of the alarm. It comes to the minute if the phone allows exact alarms, otherwise up to an hour late, and never shows as an alarm clock. The settings say when the next one comes and for which alarm, or why there is none. · T48 |
| R-501 | The home-screen widget and the Quick Settings tile name the next ring: its time, and "Today", "Tomorrow", the weekday within six days, or else the date. A snoozed alarm says "Snoozed", and a running nap counts like an alarm. If alarms can't ring, both say "Won't ring"; without an alarm they say that none is set. Both change with every change of the alarms, and a tap opens the app. The widget has the colours of the chosen set. If widget or tile fails, arming goes on. · T50 |
| R-502 | Statistics: the days in a row on which the alarm was stopped with a challenge, with the rule beside it; "Time to stop the alarm", the average from the start of the ring to the solved challenge; the average colour match; and the last 14 days, each with how it ended and its snoozes. An emergency stop breaks the row of days; a day without an alarm doesn't. Tests and naps don't count. Until the first alarm has ended, one sentence stands there instead. · T35 |
| R-503 | Backup: Android's own backup holds database and settings, without logs. Alarms and settings can also be saved to a file and loaded from one through Android's file picker. Loading adds alarms and removes none. It says how many were added, were already here and couldn't be read, and whether settings changed. An alarm with the same time, days and name but other settings is changed only after a yes. Every loaded alarm that is on is armed, even if the page is left at once. Next to saving, the app says that the file holds registered texts and codes. · T49 |
| R-504 | The first launch says what ends an alarm and how the emergency stop works, and then shows the permissions page. The button there always leads on, names what is still missing, and ends in the editor for the first alarm. "Test my alarm" rings 10 s later. · T42 |
| R-505 | Every time the app shows or sends in a notification follows the phone's 12- or 24-hour setting: `06:30`, or `6:30 AM`. A change of that setting shows as soon as the app comes back to the front. · T07 |
| R-506 | Every time still to go is rounded up to whole minutes, from a day on to whole hours ("7 h 12 min", "8 h", "1 day 7 h"), so the app never promises less than there is. Only a countdown shows seconds, and only in its last minute. A day is called "today", "tomorrow", by its weekday within six days, and by its date after that. · T07 |
| R-507 | Until the app is translated, all its texts are English, also day names and those of the system's libraries. The order of day and month and the 12- or 24-hour setting are the phone's. · T09 |
| R-508 | The app keeps one of three colour sets: Daybreak, Cobalt or Graphite. The chosen set can be read before the first unlock, and is part of Android's backup and of the file. A set that is missing, unknown or can't be read counts as Daybreak. · T18 |
| R-509 | Nap timer: six lengths from 10 to 90 minutes. Before the start the page says when the nap rings and with which challenge. While a nap runs it says when it rings and how long that is, and offers to cancel it; once the nap is due, it offers a new one. A nap is not started while alarms can't ring. · T23 |
| R-510 | "Test my alarm" stands on the list until a test has succeeded on this phone. The result is in no backup, so a new phone asks for a test again. · T33 |
| R-511 | The colour set is chosen in the settings, on a page that shows each set in dark, light and ringing. A choice takes effect at once and changes or re-arms no alarm. · T34 |
| R-512 | The settings show the version, the privacy text and the licences of the libraries and the font, all without internet access, and a way to report a problem in the browser. The privacy text in the app is the same as `PRIVACY.md`. · T34 |
| R-513 | That setup was done is noted on this phone only and is in no backup. After moving to a new phone with stored alarms, the permissions page comes once if something they need is missing. After an app update nobody sees setup again. · T42 |
| R-514 | A ring that was stopped from outside the app, such as with "Force stop", counts in the statistics like an emergency stop, even if it comes back and is solved. A ring that Android's own record says the system ended doesn't count as one. · T44 |
| R-515 | After the test the app asks whether the screen opened by itself on the locked phone. "Yes" is remembered as a passed test (R-510), "no" opens the setting that is most likely in the way. · T52 |
| R-516 | Usual bedtime: a time of day in steps of 15 minutes, switched on and set in the settings. While no alarm is on and no nap runs, the list says how long it is until then, and for four hours after it that it is past. It rings nothing and sends no reminder. Until it is set, the list names only the current time. It is part of Android's backup and of the file. · T33, T48, T49, T53 |

## 9. Engineering & pipeline
| ID | Requirement |
|----|-------------|
| R-600 | Gradle Kotlin DSL + version catalog; ktlint and detekt gates. |
| R-601 | GitHub Actions run for every pull request, for `main` and for each release tag: ktlint, detekt, unit tests, coverage of `:domain`, the pictures of the screens, Android lint, no network permission, the debug and release builds, the committed database schemas and the size of the release APK (at most 5 MB over the size in `app/apk-size.txt`). An emulator job on API 26, 31, 34 and the latest runs the device tests, and end to end: an alarm fires, fires in Doze, keeps its time across a time-zone change, comes back after a restart of the phone and after its process was killed. On API 34 the end-to-end checks also run on the code that ships, after R8. · T09 |
| R-602 | Dependabot for Gradle and Actions. |
| R-603 | Release workflow on a tag `v<major>.<minor>.<patch>`: R8, `versionCode` from the tag (`v1.2.3` gives 10203), signed AAB using the keystore from CI secrets (base64), uploaded as an artifact. It is attached to the GitHub release only after all checks of R-601 are green for that tag. · T09 |
| R-604 | Docs: README (dev running in < 10 min), CLAUDE.md, docs/DECISIONS.md (ADRs), docs/ROADMAP.md, LICENSE, PRIVACY.md, docs/PLAY_POLICY.md. |
| R-605 | Process: small PRs, CI green, no skipped tests, regression test before each bug fix, review pass at the end of each phase (correctness, reliability, privacy, accessibility). |
| R-606 | The checks on emulators count a ring as a ring only if a player with alarm usage is running. Where the phone was dark and locked before, the ringing screen has to be in front as well. · T01 |
| R-607 | Test builds have their own app id (`com.ultimatealarm.app.debug`) and name ("Ultimate Alarm (test)"), so they stand beside the released app and never touch its alarms. · T09 |
| R-608 | On each Android version of R-601 a whole morning runs end to end: snoozed and rung again; gentle wake, then the ring; "Are you up?" without an answer, rung again, and with an answer, not; the ringing screen left and back in front; the process killed twice in one ring; the phone restarted while ringing. · T56 |

## 10. Definition of done
1. CI green on `main`.
2. `:domain` (scheduling, ΔE, OCR matching, step/rep validation, snooze rules) ≥ 90 % line coverage.
3. Emulator tests pass on API 26/31/34/latest: fires after reboot, in Doze, across a time-zone change.
4. Every challenge and the wake-up check demoed end-to-end on a real device, screenshots in the PR.
5. A signed release AAB builds from a tag.
6. README gets a new developer running in < 10 minutes.
