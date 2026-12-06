# Real-device demo script

This is the owner's walkthrough for "every challenge and the wake-up check demoed
end-to-end on a real device, screenshots in the PR" (SPEC §10, item 4). Each section
says how to set the alarm up, what to do when it rings, what you should see, and which
screenshot to take. Tick the checklist at the end as you go.

Screen and button names below are the exact labels the app shows. Requirement IDs
(`R-xxx`) point to [SPEC.md](SPEC.md).

## Prerequisites

1. **Build and install the debug app** as described in the [README](../README.md)
   ("Option B — command line": `./gradlew :app:installDebug`). The debug build is
   needed because the log commands below use `run-as`.
2. **adb** (Android platform-tools) on your computer, USB debugging on, phone
   authorised: `adb devices` must list it. If more than one device is connected, set
   `export ADB_SERIAL=<serial from adb devices>` for the screenshot script **and**
   `export ANDROID_SERIAL=$ADB_SERIAL` so the plain `adb …` commands below pick the same
   device (adb itself reads `ANDROID_SERIAL`, not `ADB_SERIAL`).
3. **Permissions via onboarding.** On first launch the **Set up Ultimate Alarm**
   screen lists Notifications, Exact alarms, Full-screen alarm, Camera, Physical
   activity and Battery optimisation, each with an explanation. Tap **Allow** on each,
   follow your phone maker's tips under **Your phone maker**, then **Done** (R-131,
   R-132, R-504). You can come back later via the alarm list's **Settings** (gear) →
   **Permissions and battery**. If anything critical is missing the alarm list shows
   **Alarms may not ring** with **Fix now**.
   - Screenshot: `00-onboarding-permissions.png` (all granted).
4. **Turn the alarm volume up** (alarm stream, not media). Alarms use the alarm stream,
   so they also ring in silent mode and Do Not Disturb (R-141).
5. **Taking screenshots:** from the repository root run
   `scripts/screenshot.sh <name>` (no `.png` needed). `scripts/screenshot.sh --list`
   prints all names. Files land in `docs/screenshots/`. The script only accepts the
   names in the checklist.

### How to set up a test alarm (used by every scenario)

On the alarm list (**Ultimate Alarm**) tap **+** (Add alarm). On **New alarm**:

- Type a time **2 minutes from now** in the time input (24-hour).
- Under **Repeat** the weekdays are pre-selected: tap them off for a one-shot alarm
  (the list then shows "Once").
- Optional **Label** (e.g. the scenario number) — it is shown on the ringing screen.
- Under **Challenge** pick **Single**, **Chain** or **Random**, then the challenge
  chip(s): **Math**, **Color Hunt**, **OCR**, **QR / barcode**, **Activity**, **Shake**,
  **Type a phrase**, **Memory**.
- **Difficulty**: **Easy** / **Normal** / **Hard** (R-202).
- **Backup if a challenge can't run (no camera, too dark, …)**: **Math** (default),
  **Memory** or **Type a phrase** (R-205).
- Tap **Save** at the bottom.

To reuse an alarm, tap it in the list to open **Edit alarm**. Saving re-enables it.
Lock the phone and wait. The alarm turns the screen on over the lock screen; if your
phone shows a notification instead, tap **Tap to open the challenge** (R-140, R-145).
You do not need to unlock the phone for any challenge.

- Screenshot: `00-alarm-list.png` (the list with a few configured alarms).

### What should happen in every ringing scenario (check it each time)

- The alarm **keeps ringing for the whole challenge**. It starts quieter and ramps up
  to full over the **Volume ramp-up** time (default 30 s, R-404).
- While you are actively doing the challenge (tapping, scanning, moving) it drops to
  about **30 % volume**. If you stop for **30 s** (Activity: **20 s**) it goes back to
  **full volume** (R-203, R-344). It never goes silent.
- A **wrong answer or failed attempt never silences or dismisses** the alarm; retry as
  often as you like (R-204).
- The ringing screen shows the time, the label (or "Wake up!"), the challenge, a snooze
  button if snoozing is allowed, and **Hold 3 s for emergency stop** with
  "or tap in m:ss" (R-206). Back does nothing.

---

## 1. Color Hunt — Normal (R-300…R-306, R-308)

**Setup:** Single → **Color Hunt**, Difficulty **Normal**.

**Do:** When it rings you see **Find: <name>**, a large swatch and its hex
(e.g. `#3A7BD5`). Point the centre reticle at a real object of that colour. The
sampled swatch and **Match N %** update live, and **Best so far: N % · need 85 %**
fills its bar. Either tap **Lock in** or hold the reticle still for about 1.5 s (it
locks in by itself). Try a wrong colour first.

**Expected:**
- A wrong colour shows a result card "Match N % — need 85 %. Try something closer."
  and the alarm keeps ringing.
- A close colour (≥ 85 %) shows "Match N %. You're up!" and the alarm stops.

**Screenshots:** `01-color-hunt-target.png` (target and live readout before locking in),
`01-color-hunt-match.png` (a failed result card), `01-color-hunt-pass.png` (pass card,
if you are quick enough before the screen closes).

## 2. Color Hunt — Easy (R-306)

**Setup:** as 1, Difficulty **Easy**.

**Expected:** "need 70 %"; targets are easier to find (tier 1 palette). Pass at ≥ 70 %.

**Screenshot:** `02-color-hunt-easy-pass.png`.

## 3. Color Hunt — Hard: screen rejection and scene change (R-306, R-309)

**Setup:** as 1, Difficulty **Hard** (anti-cheat is switched on by Hard; there is no
separate setting in this build).

**Do:**
1. Without moving from where the phone was when the alarm started, aim at a matching
   object right there and lock in.
2. Show the target colour on another screen (laptop/monitor/second phone showing a
   full-screen swatch of the hex) and lock in on it.
3. Walk somewhere else, find a real matching object and lock in.

**Expected:**
1. "Get up and find it somewhere else — this is where you started." (scene-change rule).
2. "That looks like a screen. Find a real object." (emissive/flicker/moiré rule).
3. Pass only at ≥ 93 %. Neither rejection silences the alarm.

The screen check runs before the scene check, so if step 2 is done at the starting spot
and the screen is *not* detected you will see the scene-change message instead; do step 2
away from the start to tell the two apart.

**Screenshots:** `03-color-hunt-hard-screen-rejected.png`,
`03-color-hunt-hard-same-scene.png`, `03-color-hunt-hard-pass.png`.

## 4. Color Hunt — too dark and torch (R-308, R-205)

**Setup:** as 1 (Normal). Darken the room.

**Do:** When it rings, cover the camera or point into the dark. Then tap the flashlight
button next to **Match N %** (TalkBack: "Flashlight on"). Then turn the torch off and
stay in the dark for more than 20 s.

**Expected:**
- "Too dark to grade — turn on a light or the flashlight." in red and **Lock in** is
  disabled.
- With the torch on, grading works again after a short metering pause.
- After ~20 s of darkness **Too dark? Do the backup challenge instead** appears; tapping
  it replaces Color Hunt with the backup challenge (Math by default) — the alarm keeps
  ringing.

**Screenshots:** `04-color-hunt-too-dark.png`, `04-color-hunt-torch-on.png`,
`04-color-hunt-dark-backup.png` (the button, or the backup challenge after tapping it).

## 5. OCR A — registered text (R-320, R-322, R-323, R-325)

**Setup:** Single → **OCR**. Under **OCR mode** pick **Registered text**, tap
**Scan text**. The dialog **Scan text to register** suggests text in another room (a
cereal box, a bottle label). Grant **Allow camera** if asked. Aim so the words are in
the middle; it shows "Reading: “…”". Tap **Use this text**. The edit screen now shows
**Registered: “…”**. Save. Difficulty Normal.

**Do:** When it rings you see **Scan the text you registered** and the stored text.
Scan a different label first, then the registered one.

**Expected:** recognised words are boxed on the preview, **Seeing: …** lists them, and
**Best match N % · need 85 %** rises. At ≥ 85 % (Easy 80 %, Hard 90 %) it says
"Hold steady…" and passes after 3 stable frames. Small differences in case,
punctuation and spacing do not matter.

**Screenshots:** `05-ocr-register-text.png` (registration dialog),
`05-ocr-registered-scan.png` (ringing scan with boxes and best match).

## 6. OCR B — word hunt (R-321, R-322, R-324)

**Setup:** Single → **OCR**, **OCR mode** → **Word hunt**. Save.

**Do:** When it rings the title is a random rule, e.g. "Find a word starting with “S”",
"Find a word with at least 7 letters", "Find a number containing the digit 4",
"Find a word ending in “e”" or "Find a word with a double letter (like “book”)". Point at
printed text (a book, a packet) containing a matching word.

**Expected:** matching words are highlighted; "Hold steady…" then pass after 3 stable
frames. Words from the ringing screen itself (the rule text, buttons) never count. If
nothing can be scanned, **Can't scan it? Do the backup challenge instead** switches to
the backup; **Too dark? Flashlight on** toggles the torch.

**Screenshot:** `06-ocr-word-hunt.png`.

## 7. QR / barcode (R-363)

**Setup:** Single → **QR / barcode**. Tap **Scan code** → dialog **Scan a QR code or
barcode** ("Pick a code away from your bed, e.g. on a product in the kitchen"). When it
shows "Found: …" tap **Use this code**. The edit screen shows **Registered code: …**.
Save.

**Do:** When it rings (**Scan your code**), scan some other barcode first, then the
registered one.

**Expected:** another code: "That's a different code." and it keeps ringing. The
registered code (same payload and format): "Got it — hold steady…", then dismiss.

**Screenshots:** `07-qr-register.png`, `07-qr-wrong-code.png`, `07-qr-scan.png`.

## 8. Activity — steps (R-340, R-341, R-343, R-344)

**Setup:** Single → **Activity**. Under **Activity** pick **Steps**. The slider shows
"Steps: 60 (difficulty preset)" for Normal; you can drag it (30–500 in tens). Save.

**Do:** When it rings ("Walk 60 steps") walk around with the phone. Then try to cheat:
shake the phone by hand quickly while standing still. Then stand still for 20 s.

**Expected:** the progress ring counts "N / 60". Shaking shows "Too fast — walk
normally." or "That looks like shaking. Walk with the phone." and is not counted. After
20 s without movement the volume returns to full (Activity uses a 20 s idle window).
Done at the target.

**Screenshots:** `08-activity-steps.png` (ring mid-way), `08-activity-too-fast.png`.

## 9. Activity — squats (R-342)

**Setup:** as 8, **Activity** → **Squats** (Normal: 15 reps; Easy 10, Hard 25).

**Do:** "Do 15 squats, phone in hand".

**Expected:** each squat increments the ring; it dismisses at the target.

**Screenshot:** `09-activity-squats.png`.

## 10. Activity — jumping jacks (R-342)

**Setup:** as 8, **Activity** → **Jumping jacks**.

**Do:** "Do 15 jumping jacks, phone in a pocket".

**Expected:** as 9.

**Screenshot:** `10-activity-jumping-jacks.png`.

## 11. Shake (R-362)

**Setup:** Single → **Shake**, Normal (40 shakes; Easy 20, Hard 70 with a stronger
threshold).

**Do:** "Shake the phone hard". Try gentle wiggles first, then firm back-and-forth
shakes.

**Expected:** gentle movement does not count; firm shakes advance "N / 40". Dismisses at
the target.

**Screenshot:** `11-shake.png`.

## 12. Math (R-360)

**Setup:** Single → **Math**. Try Easy (3 single-digit additions), Normal (3 problems,
each randomly a two-digit `+`, a two-digit `−` or a small `a × b`) and Hard (4 problems
like `a × b + c × d`).

**Do:** Use the on-screen keypad (**⌫** deletes, **−** toggles minus), tap **Submit**.
Enter a wrong answer once.

**Expected:** a wrong answer shows a red message and a retry — the alarm keeps ringing
at full volume once you pause for 30 s. Correct answers advance; the last one dismisses.

**Screenshots:** `12-math-wrong.png`, `12-math.png`.

## 13. Type a phrase (R-361)

**Setup:** Single → **Type a phrase**.

**Do:** "Type the sentence exactly" in **Type it here**, then **Submit**. Try pasting
text.

**Expected:** pasted text is rejected; a typo is a failed attempt (keeps ringing).
Case matters only on Hard.

**Screenshot:** `13-phrase.png`.

## 14. Memory (R-364)

**Setup:** Single → **Memory** (sequence length Easy 4, Normal 6, Hard 8).

**Do:** "Watch the sequence" on the 3×3 grid, then tap it back. Make one mistake on
purpose. **Show again** replays the sequence.

**Expected:** a mistake restarts with a new sequence; the alarm keeps ringing. The
correct sequence dismisses.

**Screenshot:** `14-memory.png`.

## 15. Chain (R-201)

**Setup:** **Chain**, then tap **Math**, **Shake**, **Memory** in that order — the chips
show "1. Math", "2. Shake", "3. Memory". Save. The list shows "Math → Shake → Memory".

**Expected:** ringing shows "Challenge 1 of 3" and an overall progress bar; each
completed challenge moves to the next; only the last one dismisses.

**Screenshots:** `15-chain-list.png` (alarm list row), `15-chain-step-2.png`.

## 16. Random set (R-201)

**Setup:** **Random**, select **Math**, **Type a phrase** and **Memory**. The list shows
"Random: …". Repeat the ring 2–3 times.

**Expected:** each ring picks one of the selected challenges.

**Screenshots:** `16-random-list.png`, `16-random-ring.png`.

## 17. Snooze rules (R-400)

**Setup:** Single → **Math**. Under **Snooze** set **Max snoozes** to 2 and pick the
length chip **10 → 7 → 5 min**. Leave **Require the challenge to snooze** off. Save.

**Do / Expected:**
1. Ring 1: the button reads **Snooze 10 min**. Tap it — the alarm stops and rings again
   10 minutes later.
2. Ring 2: the button reads **Snooze 7 min** (shrinking snooze). Tap it.
3. Ring 3: no snooze button (limit of 2 reached). Only the challenge or emergency stop
   ends it. Solve it.
4. Edit the alarm: turn **Require the challenge to snooze** on, save. On ring the button
   reads **Snooze (10 min, challenge)**; tapping it shows "Complete the challenge to
   snooze", and finishing the challenge snoozes instead of dismissing.
5. With **Max snoozes** at 0 ("no snooze") there is never a snooze button.

**Screenshots:** `17-snooze-button.png`, `17-snooze-shrinking.png`,
`17-snooze-limit-reached.png`, `17-snooze-challenge.png`.

## 18. Pre-alarm and sunrise screen (R-109, R-401, R-402)

**Setup:** set the alarm **at least 7 minutes** ahead (the pre-alarm only fires if its
time is still in the future). Under **Gentle wake** → **Pre-alarm** pick **5 min**, then
turn on **Sunrise screen during pre-alarm**. Save.

**Expected:** 5 min before the alarm a soft sound and light vibration start with a
**Gentle wake-up** notification; the sunrise screen opens and brightens from deep red to
warm white ("Good morning"). The pre-alarm stops after 60 s or when the main alarm
rings, whichever is first. The main alarm then rings normally.

**Screenshots:** `18-pre-alarm-notification.png`, `18-sunrise.png`.

## 19. Wake-up check re-ring (R-403)

**Setup:** Single → **Math**. Under **Wake-up check** turn on **Ask “Are you up?” after
dismissing** and pick **3 min later**. Save.

**Do:** Dismiss the alarm with the challenge. 3 minutes later the **Are you up?**
notification appears ("Tap within 60 seconds or the alarm rings again."). The first time
tap **I'm up**. Repeat and the second time ignore it.

**Expected:** **I'm up** ends it (counted as passed in Statistics → Wake-up checks).
Ignoring it for 60 s makes the alarm ring again with its challenge (counted as missed).
The Test-my-alarm ring never triggers a wake-up check.

**Screenshots:** `19-wake-check-notification.png`, `19-wake-check-rering.png`.

## 20. Emergency escape and its log (R-206, R-502)

**Setup:** any challenge, e.g. Single → **Color Hunt**.

**Do / Expected:**
1. Long-press **Hold 3 s for emergency stop**: a progress bar fills for 3 s, then the
   **Emergency stop** dialog asks a simple sum ("Solve to stop the alarm. This is logged
   in your stats."). A wrong **Answer** marks the field red and keeps ringing; **Cancel**
   returns to the challenge; the right answer and **Stop alarm** stops the alarm.
   A shorter press does nothing.
2. Time limit: let a second alarm ring for 15 minutes without solving. The countdown
   "or tap in m:ss" reaches 0 and the button becomes **Emergency stop** — a single tap
   stops it.
3. Open **Statistics** (bar-chart icon): the **Snoozes** tile shows "N escapes" and the
   day's bar is red. The local log records the reason:

   ```bash
   adb shell run-as com.ultimatealarm.app cat /data/user_de/0/com.ultimatealarm.app/files/logs/ultimate-alarm.log | grep -E "DISMISS_REQUEST|RING_STOP"
   ```

   Expect `reason=ESCAPE_LONG_PRESS` and `reason=ESCAPE_TIMEOUT`. The log stays on the
   phone and is never uploaded (R-144).

**Screenshots:** `20-escape-hold.png` (progress bar while holding),
`20-escape-math.png`, `20-escape-timeout.png` (**Emergency stop** after 15 min),
`20-escape-stats.png`.

## 21. Missing camera → backup Math (R-205)

**Setup:** Single → **Color Hunt** (backup **Math**). Then revoke the camera:

```bash
adb shell pm revoke com.ultimatealarm.app android.permission.CAMERA
```

**Expected:** the alarm rings and says "color hunt isn't available right now — using
math instead." and shows Math. It never dismisses on its own. Restore afterwards:

```bash
adb shell pm grant com.ultimatealarm.app android.permission.CAMERA
```

**Screenshot:** `21-camera-fallback-math.png`.

## 22. TalkBack and large text pass (R-207)

1. Turn on TalkBack. Ring a **Color Hunt** alarm: the swatch reads as "Find something
   <name>. Color …", the match is announced ("Match N percent, close to …") and the pass
   threshold is relaxed to 55 % (accessible alternative). Ring **Math**, **Memory**
   ("Tile N, row R, column C"), **Activity**: every control is announced; the emergency
   stop is reachable via the TalkBack actions menu (**Emergency stop**). Turn TalkBack off.
2. Set font size to the maximum (Settings → Display → Font size; or
   `adb shell settings put system font_scale 2.0`). Check that the ringing screen
   scrolls and nothing is cut off, and the **Edit alarm** screen is usable. Reset with
   `adb shell settings put system font_scale 1.0`.

**Screenshots:** `22-talkback-color-hunt.png`, `22-large-text-ringing.png`,
`22-large-text-edit.png`.

## 23. Reboot — alarm re-armed (R-121, R-122)

**Setup:** an alarm **6 minutes** ahead (Single → **Color Hunt**, backup **Math**).

**Do:** `adb reboot`. Do **not** unlock the phone after it starts.

**Expected:** the alarm still rings on time, before the first unlock, showing "Phone
hasn't been unlocked since restart: using the backup challenge." with Math. Check the
re-arm:

```bash
adb shell run-as com.ultimatealarm.app cat /data/user_de/0/com.ultimatealarm.app/files/logs/ultimate-alarm.log | grep -E "RESCHEDULE|RING_START" | tail
```

**Screenshot:** `23-reboot-locked-ring.png`.

## 24. Doze (R-601)

**Setup:** an alarm 3 minutes ahead (any challenge). Turn the screen off, then:

```bash
adb shell dumpsys battery unplug
adb shell dumpsys deviceidle force-idle
adb shell dumpsys deviceidle get deep   # expect IDLE
```

**Expected:** the alarm rings on time despite Doze (it uses `setAlarmClock`, R-003).
Afterwards:

```bash
adb shell dumpsys deviceidle unforce
adb shell dumpsys battery reset
```

**Screenshot:** `24-doze-ring.png`.

## 25. Backup and restore (R-503)

**Do:**
1. Alarm list → **Settings** (gear) → **Backup** → **Export**. Pick a folder; the
   suggested name is `ultimate-alarm-<date>.json`. Expect "Backup saved".
2. Delete one alarm from the list (**Delete**).
3. **Import** and pick the file. Expect "Imported 1 alarm(s), N already present" and the
   deleted alarm back in the list, scheduled again.

The file contains alarms and settings only — no logs, no images.

**Screenshots:** `25-backup-export.png` (message after export), `25-backup-import.png`.

## 26. Statistics (R-310, R-502)

**Do:** after the scenarios above, open **Statistics**.

**Expected:** tiles **Wake-up streak**, **Wake-ups** ("N by challenge"),
**Avg. challenge** ("N failed tries"), **Snoozes** ("N escapes"), **Wake-up checks**
("N missed"), **Color streak**; a bar chart for the last days (red if escaped); and the
**Color Hunt history** with target, % and ✓ for passes.

**Screenshot:** `26-stats.png`.

---

## Checklist

| ID | Scenario | Screenshot | Pass/fail |
|----|----------|------------|-----------|
| 0 | Onboarding permissions | `00-onboarding-permissions.png` | |
| 0 | Alarm list | `00-alarm-list.png` | |
| 1 | Color Hunt Normal — target | `01-color-hunt-target.png` | |
| 1 | Color Hunt Normal — failed match | `01-color-hunt-match.png` | |
| 1 | Color Hunt Normal — pass | `01-color-hunt-pass.png` | |
| 2 | Color Hunt Easy | `02-color-hunt-easy-pass.png` | |
| 3 | Color Hunt Hard — screen rejected | `03-color-hunt-hard-screen-rejected.png` | |
| 3 | Color Hunt Hard — same scene | `03-color-hunt-hard-same-scene.png` | |
| 3 | Color Hunt Hard — pass | `03-color-hunt-hard-pass.png` | |
| 4 | Color Hunt too dark | `04-color-hunt-too-dark.png` | |
| 4 | Color Hunt torch | `04-color-hunt-torch-on.png` | |
| 4 | Color Hunt dark → backup | `04-color-hunt-dark-backup.png` | |
| 5 | OCR A — register text | `05-ocr-register-text.png` | |
| 5 | OCR A — re-scan | `05-ocr-registered-scan.png` | |
| 6 | OCR B — word hunt | `06-ocr-word-hunt.png` | |
| 7 | QR — register | `07-qr-register.png` | |
| 7 | QR — wrong code | `07-qr-wrong-code.png` | |
| 7 | QR — scan | `07-qr-scan.png` | |
| 8 | Activity steps | `08-activity-steps.png` | |
| 8 | Activity steps — anti-cheat | `08-activity-too-fast.png` | |
| 9 | Squats | `09-activity-squats.png` | |
| 10 | Jumping jacks | `10-activity-jumping-jacks.png` | |
| 11 | Shake | `11-shake.png` | |
| 12 | Math — wrong answer | `12-math-wrong.png` | |
| 12 | Math | `12-math.png` | |
| 13 | Type a phrase | `13-phrase.png` | |
| 14 | Memory | `14-memory.png` | |
| 15 | Chain — list | `15-chain-list.png` | |
| 15 | Chain — step 2 | `15-chain-step-2.png` | |
| 16 | Random — list | `16-random-list.png` | |
| 16 | Random — ring | `16-random-ring.png` | |
| 17 | Snooze button | `17-snooze-button.png` | |
| 17 | Shrinking snooze | `17-snooze-shrinking.png` | |
| 17 | Snooze limit reached | `17-snooze-limit-reached.png` | |
| 17 | Snooze challenge | `17-snooze-challenge.png` | |
| 18 | Pre-alarm | `18-pre-alarm-notification.png` | |
| 18 | Sunrise | `18-sunrise.png` | |
| 19 | Wake-up check notification | `19-wake-check-notification.png` | |
| 19 | Wake-up check re-ring | `19-wake-check-rering.png` | |
| 20 | Escape — hold 3 s | `20-escape-hold.png` | |
| 20 | Escape — math | `20-escape-math.png` | |
| 20 | Escape — time limit | `20-escape-timeout.png` | |
| 20 | Escape — stats/log | `20-escape-stats.png` | |
| 21 | Missing camera → Math | `21-camera-fallback-math.png` | |
| 22 | TalkBack | `22-talkback-color-hunt.png` | |
| 22 | Large text — ringing | `22-large-text-ringing.png` | |
| 22 | Large text — edit | `22-large-text-edit.png` | |
| 23 | Reboot, rings before unlock | `23-reboot-locked-ring.png` | |
| 24 | Doze | `24-doze-ring.png` | |
| 25 | Backup export | `25-backup-export.png` | |
| 25 | Backup import | `25-backup-import.png` | |
| 26 | Statistics | `26-stats.png` | |
