# Play Store listing — draft for 1.0.0

A draft for the owner to paste into Play Console (Grow → Store presence → Main store listing, and
Policy → App content). Text limits are Play's: title 30, short description 80, full description 4 000
characters. Permission wording follows docs/PLAY_POLICY.md; privacy follows PRIVACY.md.

## App details

| Field | Value |
|-------|-------|
| App name (≤ 30) | Ultimate Alarm |
| Package | `com.ultimatealarm.app` |
| Category | Tools (alternative: Lifestyle) |
| Tags | Alarm clock, Productivity |
| Contains ads | No |
| In-app purchases | No |
| Content rating | Questionnaire: no violence, no user-generated content, no sharing, no location → expected "Everyone" / PEGI 3 |
| Target audience | 13+ (an alarm clock for teens and adults; not designed for children) |
| Privacy policy URL | `https://github.com/wickerzachary27-lab/ultimate-alarm/blob/main/PRIVACY.md` |
| Contact email | the owner's support address (not in this repo) |

## Short description (≤ 80)

> An alarm you can only stop by getting up: find a color, scan text, walk steps.

(78 characters.)

## Full description (≤ 4 000)

> **Ultimate Alarm won't let you turn it off from bed.** To stop it, you get up and do something real:
> find an object of the right color, scan the text on your cereal box, or walk 40 steps. Snoozing and
> falling back asleep stop working.
>
> **Challenges**
> • **Color Hunt**: the alarm shows a color. Find a real object that matches it and hold the camera on
>   it. Easy, Normal and Hard difficulty; on Hard, screens and photos are rejected.
> • **Scan text**: register a label in another room (a shampoo bottle, a cereal box) and scan it to
>   stop the alarm. Or play word hunt: find a given word on any packaging.
> • **QR / barcode**: register a code in the kitchen or bathroom and scan it to dismiss.
> • **Activity**: walk a number of steps, or do squats or jumping jacks. Shaking the phone in bed doesn't count.
> • **Shake, Math, Type a phrase, Memory**: classic challenges that need no camera.
> • Combine them: one challenge, a chain of several, or a random one each morning.
>
> **Built to wake you, not to fail you**
> • Rings at the exact time through Do Not Disturb, over the lock screen, after a reboot, and with the
>   phone in deep sleep.
> • Failing a challenge never stops the alarm. If the camera or a sensor is missing, a backup
>   challenge takes over.
> • If the app is killed while ringing, it rings again.
>
> **Wake up gently, stay up**
> • Snooze rules: limit snoozes, shorten each one, or require a challenge to snooze.
> • Pre-alarm and sunrise screen a few minutes before the alarm, with a slowly rising volume and vibration patterns.
> • Wake-up check: a few minutes after you dismiss the alarm, it asks "Are you up?". No answer, and it
>   rings again.
> • An emergency escape for real emergencies; each use is logged in your stats.
>
> **Extras**
> Wake-up statistics and streaks, nap timer, bedtime reminder, home-screen widget, Quick Settings
> tile, and backup to a file.
>
> **Accessible**
> Every challenge has an alternative that works with TalkBack and switch access, and the ringing
> screen stays usable at large font sizes.
>
> **Private by design**
> No account, no ads, no analytics, and no internet permission, so the app cannot send anything
> anywhere. Camera frames are analysed on your device in memory and never saved.

## Feature list (for "What's new" and the website)

- Ten challenges: Color Hunt, Scan text (registered or word hunt), QR/barcode, Steps, Squats,
  Jumping jacks, Shake, Math, Type a phrase, Memory; single, chain or random.
- Easy / Normal / Hard difficulty; anti-cheat on Hard (screens, photos, shaking, bouncing).
- Reliable ringing: exact alarm clock, Do Not Disturb, lock screen, reboot and Doze safe, rescue re-ring.
- Snooze rules, pre-alarm, sunrise screen, wake-up check, emergency escape.
- Statistics and streaks, nap timer, bedtime reminder, widget, Quick Settings tile, JSON backup.
- Works offline; no data collected.

"What's new" for 1.0.0 (≤ 500):

> First release. Ten wake-up challenges, reliable ringing, snooze rules, a gentle wake and a wake-up check, all offline.

## Permission rationale (Play Console declarations)

| Permission | Why (as declared) |
|------------|-------------------|
| `USE_EXACT_ALARM` (API 33+), `SCHEDULE_EXACT_ALARM` (API 31–32) | The app is an alarm clock: alarms must ring at the exact time the user set. Scheduled with `setAlarmClock()`, shown as the system's next alarm. |
| `USE_FULL_SCREEN_INTENT` | Shows the ringing alarm (and the optional sunrise screen the user enabled) over the lock screen. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | The alarm sound plays from a foreground service only while an alarm rings, so it keeps sounding during the challenge. Foreground service type declaration: media playback, "alarm sound while the alarm rings". |
| `FOREGROUND_SERVICE_SYSTEM_EXEMPTED` | The same service, for an alarm that rings again right after the phone restarted: Android 15+ refuses media playback for a short time then, and allows this type for alarm clocks (ADR-035). |
| `POST_NOTIFICATIONS` | The ringing notification, pre-alarm, wake-up check and bedtime reminder. |
| `CAMERA` | Only while a camera challenge runs (Color Hunt, Scan text, QR/barcode) and when registering text or a code. Frames are processed in memory on device, never stored or sent. Optional: devices without a camera use another challenge. |
| `ACTIVITY_RECOGNITION` | Only during the Steps challenge, to read the step detector/counter. Requested at alarm setup, never at ring time. |
| `RECEIVE_BOOT_COMPLETED` | Re-arms alarms after a reboot, including before the first unlock. |
| `WAKE_LOCK`, `VIBRATE` | Keep the device awake and vibrate while the alarm rings. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | **Not requested.** Removed from the merged manifest; CI fails if either appears. |

## Data safety answers

| Question | Answer |
|----------|--------|
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | Not applicable (nothing is collected or transmitted; no network permission) |
| Do you provide a way for users to request that their data is deleted? | Not applicable (nothing is collected). Uninstalling or clearing app data deletes everything stored on the device. |
| Data types collected | None |
| Data types shared | None |
| Security practices | No network access; on-device processing only |

Notes for the reviewer field, if asked: camera frames and sensor readings are processed on device in
memory and never leave it. Android Auto Backup may copy alarms and settings to the user's own Google
backup under the user's control, which Play does not count as collection by the developer. Diagnostic logs
stay on the device and are excluded from backup.

## Graphics

| Asset | Spec | Source |
|-------|------|--------|
| App icon | 512 × 512 PNG, 32-bit | export from the adaptive launcher icon (`app/src/main/res/mipmap-anydpi-v26/`) — **needs owner** |
| Feature graphic | 1 024 × 500 PNG/JPG | **needs owner** |
| Phone screenshots | 2–8, 16:9 or 9:16, 320–3 840 px per side | real-device captures from docs/DEMO.md, below |

### Screenshot slots (from docs/DEMO.md; files land in `docs/screenshots/`)

Play shows the first two or three in search, so the order matters:

| # | Slot | DEMO file | Caption (optional overlay, ≤ 30) |
|---|------|-----------|-----------------------------------|
| 1 | Color Hunt target | `01-color-hunt-target.png` | Find this color to stop it |
| 2 | Color Hunt pass | `01-color-hunt-pass.png` | A real object, a real match |
| 3 | Scan registered text | `05-ocr-registered-scan.png` | Scan the label in the kitchen |
| 4 | Steps | `08-activity-steps.png` | Walk it off |
| 5 | Chain in the alarm list | `15-chain-list.png` | Chain challenges |
| 6 | Wake-up check | `19-wake-check-notification.png` | Are you up? |
| 7 | Statistics | `26-stats.png` | Streaks and stats |
| 8 | Alarm list | `00-alarm-list.png` | Offline. No account. |

Capture them with `scripts/screenshot.sh <name>` while following the DEMO scenario of the same number.
