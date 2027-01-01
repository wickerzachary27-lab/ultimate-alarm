# The design of every screen

How Ultimate Alarm looks and behaves from 1.0 on, in the look "Get up" (ADR-035). Session 3 onwards builds from this
file. The pictures are in [screens/](screens/), at 2 px per dp, in Daybreak unless the name says otherwise. The code that
draws them is in [assets/code/](assets/code/): `page.html` opens any screen in any state, and its first lines say how.

**Where it stands:** every screen on the list below is drawn and waits for approval. Graphite and Cobalt have one sheet each
with every screen small: [all-graphite.jpg](screens/all-graphite.jpg) and [all-cobalt.jpg](screens/all-cobalt.jpg).

## Every screen and state

A name in bold has its picture. `-light` and `-dark` only appear where a screen has both; ringing, sunrise and "You're up"
have one version, whatever the phone is set to.

<!-- list:start -->
167 screens and states, 167 drawn.

**Alarm list**

- **[list-light](screens/list-light.png)**: Light mode, before the first successful test
- **[list-dark](screens/list-dark.png)**: Dark mode
- **[list-tested-light](screens/list-tested-light.png)**: After the first successful test: one button, “New alarm”
- **[list-empty-light](screens/list-empty-light.png)**: No alarm yet
- **[list-empty-dark](screens/list-empty-dark.png)**: The same in the dark
- **[list-all-off-light](screens/list-all-off-light.png)**: Every alarm is off
- **[list-all-off-dark](screens/list-all-off-dark.png)**: The same in the dark
- **[list-skipped-light](screens/list-skipped-light.png)**: The next alarm skips tomorrow
- **[list-snoozed-light](screens/list-snoozed-light.png)**: An alarm is snoozed
- **[list-snoozed-switch-off-light](screens/list-snoozed-switch-off-light.png)**: Switching off a snoozed alarm
- **[nap-running-light](screens/nap-running-light.png)**: A nap is running
- **[nap-running-dark](screens/nap-running-dark.png)**: The same in the dark
- **[list-permission-missing-light](screens/list-permission-missing-light.png)**: Alarms can’t ring: a needed permission is missing
- **[list-permission-missing-dark](screens/list-permission-missing-dark.png)**: The same in the dark
- **[list-two-permissions-missing-light](screens/list-two-permissions-missing-light.png)**: Two are missing
- **[list-ringing-channel-blocked-light](screens/list-ringing-channel-blocked-light.png)**: The notification type is switched off in Android
- **[list-alarm-problem-light](screens/list-alarm-problem-light.png)**: One alarm can’t use its camera; another used its replacement this morning
- **[list-missed-light](screens/list-missed-light.png)**: The phone cut the last alarm off
- **[list-low-volume-light](screens/list-low-volume-light.png)**: The alarm volume is very low
- **[list-do-not-disturb-dark](screens/list-do-not-disturb-dark.png)**: Do Not Disturb blocks alarms
- **[list-deleted-light](screens/list-deleted-light.png)**: An alarm was deleted, with “Undo”
- **[list-saved-light](screens/list-saved-light.png)**: An alarm was saved and switched on

**Alarm editor**

- **[editor-edit-light](screens/editor-edit-light.png)**: Editing an alarm
- **[editor-edit-dark](screens/editor-edit-dark.png)**: The same in the dark
- **[editor-edit-light-2](screens/editor-edit-light-2.png)**: Scrolled: challenge and difficulty
- **[editor-edit-dark-2](screens/editor-edit-dark-2.png)**: The same in the dark
- **[editor-edit-light-end](screens/editor-edit-light-end.png)**: Scrolled to the end: the rows that open
- **[editor-edit-dark-end](screens/editor-edit-dark-end.png)**: The same in the dark
- **[editor-time-dark](screens/editor-time-dark.png)**: Setting the time with the app’s own keys
- **[editor-time-light](screens/editor-time-light.png)**: The same in light mode
- **[editor-12-hour-light](screens/editor-12-hour-light.png)**: Phone on 12-hour time
- **[editor-keyboard-light](screens/editor-keyboard-light.png)**: Typing the label
- **[editor-keyboard-dark](screens/editor-keyboard-dark.png)**: The same in the dark
- **[editor-snooze-light](screens/editor-snooze-light.png)**: Snooze opened
- **[editor-snooze-dark](screens/editor-snooze-dark.png)**: The same in the dark
- **[editor-sound-light](screens/editor-sound-light.png)**: Sound and vibration opened
- **[editor-gentle-wake-light](screens/editor-gentle-wake-light.png)**: Gentle wake opened
- **[editor-wake-up-check-light](screens/editor-wake-up-check-light.png)**: Wake-up check opened
- **[editor-replacement-light](screens/editor-replacement-light.png)**: Replacement challenge opened
- **[editor-camera-missing-light](screens/editor-camera-missing-light.png)**: A chosen challenge needs the camera
- **[editor-camera-missing-dark](screens/editor-camera-missing-dark.png)**: The same in the dark
- **[editor-new-light](screens/editor-new-light.png)**: A new alarm: no days yet
- **[editor-skipped-light](screens/editor-skipped-light.png)**: An alarm that skips its next day
- **[editor-choose-challenge-light](screens/editor-choose-challenge-light.png)**: Choosing a challenge
- **[editor-choose-challenge-dark](screens/editor-choose-challenge-dark.png)**: The same in the dark
- **[editor-random-light](screens/editor-random-light.png)**: One of several, at random
- **[editor-activity-light](screens/editor-activity-light.png)**: Activity: kind and number of steps
- **[editor-scan-text-light](screens/editor-scan-text-light.png)**: Scan text: a word or your own label
- **[editor-qr-barcode-light](screens/editor-qr-barcode-light.png)**: QR / barcode: no code scanned yet
- **[editor-qr-barcode-scanned-light](screens/editor-qr-barcode-scanned-light.png)**: A code is scanned
- **[editor-cannot-save-light](screens/editor-cannot-save-light.png)**: Saving isn’t possible yet, and why
- **[editor-save-changes-light](screens/editor-save-changes-light.png)**: “Save changes?”
- **[editor-save-changes-dark](screens/editor-save-changes-dark.png)**: The same in the dark

**Registering a code or text**

- **[register-text-light](screens/register-text-light.png)**: Pointing at a label
- **[register-text-dark](screens/register-text-dark.png)**: The same in the dark
- **[register-text-nothing-light](screens/register-text-nothing-light.png)**: No text found for a while
- **[register-text-found-light](screens/register-text-found-light.png)**: A label was read
- **[register-text-test-light](screens/register-text-test-light.png)**: One test scan before it counts
- **[register-text-works-light](screens/register-text-works-light.png)**: The test scan worked
- **[register-text-too-short-light](screens/register-text-too-short-light.png)**: Too few letters
- **[register-code-light](screens/register-code-light.png)**: Pointing at a code
- **[register-code-found-light](screens/register-code-found-light.png)**: A code was read
- **[register-no-camera-light](screens/register-no-camera-light.png)**: The camera isn’t allowed

**First launch and permissions**

- **[first-launch-light](screens/first-launch-light.png)**: The first screen
- **[first-launch-dark](screens/first-launch-dark.png)**: The same in the dark
- **[permissions-light](screens/permissions-light.png)**: What alarms need, and what some challenges need
- **[permissions-dark](screens/permissions-dark.png)**: The same in the dark
- **[permissions-light-end](screens/permissions-light-end.png)**: Scrolled to the end
- **[permissions-refused-light](screens/permissions-refused-light.png)**: Refused for good: the way goes through Android’s settings
- **[permissions-ready-light](screens/permissions-ready-light.png)**: Everything needed is there: “Set your first alarm”
- **[permissions-ready-dark](screens/permissions-ready-dark.png)**: The same in the dark

**Nap timer**

- **[nap-light](screens/nap-light.png)**: Choosing a length
- **[nap-dark](screens/nap-dark.png)**: The same in the dark
- **[nap-open-running-light](screens/nap-open-running-light.png)**: Opened while a nap runs

**Statistics**

- **[statistics-light](screens/statistics-light.png)**: Streak, averages, last 14 days
- **[statistics-dark](screens/statistics-dark.png)**: The same in the dark
- **[statistics-light-end](screens/statistics-light-end.png)**: Scrolled: colours and days
- **[statistics-dark-end](screens/statistics-dark-end.png)**: The same in the dark
- **[statistics-empty-light](screens/statistics-empty-light.png)**: Nothing to show yet
- **[statistics-empty-dark](screens/statistics-empty-dark.png)**: The same in the dark

**Settings**

- **[settings-light](screens/settings-light.png)**: Settings
- **[settings-dark](screens/settings-dark.png)**: The same in the dark
- **[settings-light-end](screens/settings-light-end.png)**: Scrolled to the end
- **[settings-colors-light](screens/settings-colors-light.png)**: Choosing a colour set, with a preview
- **[settings-colors-dark](screens/settings-colors-dark.png)**: The same in the dark
- **[settings-bedtime-light](screens/settings-bedtime-light.png)**: Bedtime reminder on
- **[settings-saved-file-light](screens/settings-saved-file-light.png)**: Alarms saved to a file
- **[settings-loaded-partly-light](screens/settings-loaded-partly-light.png)**: A file loaded, one alarm skipped
- **[settings-file-error-light](screens/settings-file-error-light.png)**: The wrong file

**Ringing with Math**

- **[ringing-loading](screens/ringing-loading.png)**: The first moment, before the alarm is read
- **[ringing-math-start](screens/ringing-math-start.png)**: The first sum
- **[ringing-math-typed](screens/ringing-math-typed.png)**: An answer typed
- **[ringing-math-right](screens/ringing-math-right.png)**: Right
- **[ringing-math-wrong](screens/ringing-math-wrong.png)**: Wrong
- **[ringing-math-nearly-done](screens/ringing-math-nearly-done.png)**: One to go
- **[ringing-math-3d-not-yet](screens/ringing-math-3d-not-yet.png)**: Before 3D has started
- **[ringing-math-3d-dropped-out](screens/ringing-math-3d-dropped-out.png)**: After 3D has stopped
- **[ringing-math-getting-louder](screens/ringing-math-getting-louder.png)**: Nobody has touched it for 20 seconds

**Ringing with the other challenges**

- **[ringing-phrase-start](screens/ringing-phrase-start.png)**: Type a phrase, keyboard open
- **[ringing-phrase-typing](screens/ringing-phrase-typing.png)**: Halfway
- **[ringing-phrase-wrong](screens/ringing-phrase-wrong.png)**: A mistake
- **[ringing-phrase-paste](screens/ringing-phrase-paste.png)**: Pasting isn’t allowed
- **[ringing-memory-watch](screens/ringing-memory-watch.png)**: Memory: watch
- **[ringing-memory-tap](screens/ringing-memory-tap.png)**: Memory: your turn
- **[ringing-memory-wrong](screens/ringing-memory-wrong.png)**: Memory: wrong tile
- **[ringing-shake-start](screens/ringing-shake-start.png)**: Shake
- **[ringing-shake-nearly-done](screens/ringing-shake-nearly-done.png)**: Shake, nearly done
- **[ringing-activity-squats-start](screens/ringing-activity-squats-start.png)**: Squats
- **[ringing-activity-squats-nearly-done](screens/ringing-activity-squats-nearly-done.png)**: Squats, nearly done
- **[ringing-activity-steps-start](screens/ringing-activity-steps-start.png)**: Steps
- **[ringing-activity-steps-500](screens/ringing-activity-steps-500.png)**: 500 steps, a third of the way
- **[ringing-activity-jumping-jacks](screens/ringing-activity-jumping-jacks.png)**: Jumping jacks
- **[ringing-activity-rejected](screens/ringing-activity-rejected.png)**: Shaking instead of walking
- **[ringing-activity-done](screens/ringing-activity-done.png)**: All done
- **[ringing-activity-offer](screens/ringing-activity-offer.png)**: After 2 minutes without success: the replacement
- **[ringing-color-hunt-start](screens/ringing-color-hunt-start.png)**: Color Hunt
- **[ringing-color-hunt-wrong](screens/ringing-color-hunt-wrong.png)**: Locked in, but not close enough
- **[ringing-color-hunt-hold](screens/ringing-color-hunt-hold.png)**: Close enough, holding still
- **[ringing-color-hunt-done](screens/ringing-color-hunt-done.png)**: Found
- **[ringing-color-hunt-too-dark](screens/ringing-color-hunt-too-dark.png)**: Too dark to grade
- **[ringing-color-hunt-too-dark-offer](screens/ringing-color-hunt-too-dark-offer.png)**: Still too dark after 20 seconds
- **[ringing-color-hunt-flashlight](screens/ringing-color-hunt-flashlight.png)**: Flashlight on
- **[ringing-ocr-word-hunt-start](screens/ringing-ocr-word-hunt-start.png)**: Scan text: find a word
- **[ringing-ocr-word-hunt-wrong](screens/ringing-ocr-word-hunt-wrong.png)**: Words found, none fits
- **[ringing-ocr-registered-text](screens/ringing-ocr-registered-text.png)**: Scan text: your own label
- **[ringing-ocr-done](screens/ringing-ocr-done.png)**: The word was found
- **[ringing-qr-start](screens/ringing-qr-start.png)**: QR / barcode
- **[ringing-qr-wrong-code](screens/ringing-qr-wrong-code.png)**: Another code
- **[ringing-qr-done](screens/ringing-qr-done.png)**: The right code

**Ringing, whatever the challenge**

- **[ringing-chain-start](screens/ringing-chain-start.png)**: First of several
- **[ringing-chain-second](screens/ringing-chain-second.png)**: The second one
- **[ringing-backup-from-start](screens/ringing-backup-from-start.png)**: The replacement from the start, and why
- **[ringing-backup-halfway](screens/ringing-backup-halfway.png)**: The replacement takes over halfway
- **[ringing-snooze-needs-challenge](screens/ringing-snooze-needs-challenge.png)**: Solving for a snooze
- **[ringing-no-snooze-left](screens/ringing-no-snooze-left.png)**: No snoozes left
- **[ringing-snooze-failed](screens/ringing-snooze-failed.png)**: The snooze couldn’t be stored: it keeps ringing
- **[ringing-emergency-short-tap](screens/ringing-emergency-short-tap.png)**: Emergency stop tapped: “Keep holding”
- **[ringing-emergency-holding](screens/ringing-emergency-holding.png)**: Held for two seconds
- **[ringing-emergency-asking](screens/ringing-emergency-asking.png)**: The question
- **[ringing-emergency-wrong](screens/ringing-emergency-wrong.png)**: A wrong answer there
- **[ringing-emergency-after-15-min](screens/ringing-emergency-after-15-min.png)**: After 15 minutes one tap is enough
- **[ringing-screen-reader](screens/ringing-screen-reader.png)**: Shake with a screen reader on: Math instead
- **[ringing-before-first-unlock](screens/ringing-before-first-unlock.png)**: After a restart, before the phone is unlocked
- **[ringing-after-sunrise](screens/ringing-after-sunrise.png)**: Right after the sunrise screen
- **[ringing-why](screens/ringing-why.png)**: Why it rings: “Snooze is over”

**When it’s over**

- **[up-solved](screens/up-solved.png)**: You’re up
- **[up-wake-up-check](screens/up-wake-up-check.png)**: You’re up, a wake-up check follows
- **[up-snoozed](screens/up-snoozed.png)**: Snoozed
- **[up-emergency](screens/up-emergency.png)**: After the emergency stop
- **[up-nap](screens/up-nap.png)**: After a nap
- **[up-test](screens/up-test.png)**: After a test
- **[up-next-alarm](screens/up-next-alarm.png)**: A second alarm rings in two seconds

**Before and after the alarm**

- **[sunrise-start](screens/sunrise-start.png)**: Sunrise, start
- **[sunrise-middle](screens/sunrise-middle.png)**: Sunrise, middle
- **[sunrise-end](screens/sunrise-end.png)**: Sunrise, end
- **[wake-check](screens/wake-check.png)**: “Are you up?”
- **[wake-check-last-seconds](screens/wake-check-last-seconds.png)**: The last ten seconds

**Outside the app**

- **[notifications-light](screens/notifications-light.png)**: All notifications, light
- **[notifications-dark](screens/notifications-dark.png)**: All notifications, dark
- **[notification-ringing-popup](screens/notification-ringing-popup.png)**: The ringing notification over another app
- **[widget-light](screens/widget-light.png)**: Widget in two sizes, light
- **[widget-dark](screens/widget-dark.png)**: Widget, dark
- **[widget-no-alarm](screens/widget-no-alarm.png)**: Widget without an alarm
- **[tile](screens/tile.png)**: Quick settings tile, on and off
- **[launcher-icon](screens/launcher-icon.png)**: Launcher icon: circle, square, one colour
- **[start-screen-light](screens/start-screen-light.png)**: Start screen, light
- **[start-screen-dark](screens/start-screen-dark.png)**: Start screen, dark

**Once more, for what changes**

- **[large-text-small-phone-list-light](screens/large-text-small-phone-list-light.png)**
- **[large-text-small-phone-list-light-end](screens/large-text-small-phone-list-light-end.png)**
- **[large-text-small-phone-editor-dark](screens/large-text-small-phone-editor-dark.png)**
- **[large-text-small-phone-editor-dark-2](screens/large-text-small-phone-editor-dark-2.png)**
- **[large-text-small-phone-editor-dark-end](screens/large-text-small-phone-editor-dark-end.png)**
- **[large-text-small-phone-ringing-color-hunt](screens/large-text-small-phone-ringing-color-hunt.png)**
- **[large-text-small-phone-ringing-color-hunt-end](screens/large-text-small-phone-ringing-color-hunt-end.png)**
- **[large-text-small-phone-ringing-activity](screens/large-text-small-phone-ringing-activity.png)**
- **[large-text-small-phone-ringing-activity-end](screens/large-text-small-phone-ringing-activity-end.png)**
- **[turned-list-light](screens/turned-list-light.png)**
- **[turned-editor-dark](screens/turned-editor-dark.png)**
- **[turned-editor-time-light](screens/turned-editor-time-light.png)**
- **[turned-ringing-color-hunt](screens/turned-ringing-color-hunt.png)**
- **[turned-ringing-activity](screens/turned-ringing-activity.png)**
- **[still-list-dark](screens/still-list-dark.png)**
- **[still-editor-light](screens/still-editor-light.png)**
- **[still-ringing-color-hunt](screens/still-ringing-color-hunt.png)**
- **[still-ringing-activity](screens/still-ringing-activity.png)**
- **[without-3d-list-light](screens/without-3d-list-light.png)**
- **[without-3d-editor-dark](screens/without-3d-editor-dark.png)**
- **[without-3d-ringing-color-hunt](screens/without-3d-ringing-color-hunt.png)**
- **[without-3d-ringing-activity](screens/without-3d-ringing-activity.png)**
- **[large-text-small-phone-ringing-math](screens/large-text-small-phone-ringing-math.png)**
- **[large-text-small-phone-ringing-math-end](screens/large-text-small-phone-ringing-math-end.png)**
- **[large-text-small-phone-ringing-emergency-asking](screens/large-text-small-phone-ringing-emergency-asking.png)**
- **[large-text-small-phone-ringing-phrase](screens/large-text-small-phone-ringing-phrase.png)**
- **[large-text-small-phone-ringing-phrase-wrong](screens/large-text-small-phone-ringing-phrase-wrong.png)**
- **[large-text-small-phone-ringing-memory](screens/large-text-small-phone-ringing-memory.png)**
- **[large-text-small-phone-ringing-memory-end](screens/large-text-small-phone-ringing-memory-end.png)**
- **[large-text-small-phone-ringing-shake](screens/large-text-small-phone-ringing-shake.png)**
- **[large-text-small-phone-ringing-scan-text](screens/large-text-small-phone-ringing-scan-text.png)**
- **[large-text-small-phone-ringing-scan-text-end](screens/large-text-small-phone-ringing-scan-text-end.png)**
- **[large-text-small-phone-ringing-qr](screens/large-text-small-phone-ringing-qr.png)**
- **[large-text-small-phone-ringing-loading](screens/large-text-small-phone-ringing-loading.png)**
- **[large-text-small-phone-up-wake-up-check](screens/large-text-small-phone-up-wake-up-check.png)**
- **[large-text-small-phone-up-snoozed](screens/large-text-small-phone-up-snoozed.png)**
- **[large-text-small-phone-up-emergency](screens/large-text-small-phone-up-emergency.png)**
- **[large-text-small-phone-up-test](screens/large-text-small-phone-up-test.png)**
- **[large-text-small-phone-sunrise](screens/large-text-small-phone-sunrise.png)**
- **[large-text-small-phone-wake-check](screens/large-text-small-phone-wake-check.png)**
- **[large-text-small-phone-list-empty-dark](screens/large-text-small-phone-list-empty-dark.png)**
- **[large-text-small-phone-list-permission-missing-light](screens/large-text-small-phone-list-permission-missing-light.png)**
- **[large-text-small-phone-list-snoozed-switch-off-light](screens/large-text-small-phone-list-snoozed-switch-off-light.png)**
- **[large-text-small-phone-list-saved-light](screens/large-text-small-phone-list-saved-light.png)**
- **[large-text-small-phone-editor-choose-challenge-light](screens/large-text-small-phone-editor-choose-challenge-light.png)**
- **[large-text-small-phone-editor-save-changes-light](screens/large-text-small-phone-editor-save-changes-light.png)**
- **[large-text-small-phone-editor-activity-light](screens/large-text-small-phone-editor-activity-light.png)**
- **[large-text-small-phone-editor-cannot-save-light](screens/large-text-small-phone-editor-cannot-save-light.png)**
- **[large-text-small-phone-register-text-light](screens/large-text-small-phone-register-text-light.png)**
- **[large-text-small-phone-register-text-found-light](screens/large-text-small-phone-register-text-found-light.png)**
- **[large-text-small-phone-first-launch-light](screens/large-text-small-phone-first-launch-light.png)**
- **[large-text-small-phone-first-launch-light-end](screens/large-text-small-phone-first-launch-light-end.png)**
- **[large-text-small-phone-permissions-light](screens/large-text-small-phone-permissions-light.png)**
- **[large-text-small-phone-permissions-light-end](screens/large-text-small-phone-permissions-light-end.png)**
- **[large-text-small-phone-nap-light](screens/large-text-small-phone-nap-light.png)**
- **[large-text-small-phone-nap-light-end](screens/large-text-small-phone-nap-light-end.png)**
- **[large-text-small-phone-statistics-light](screens/large-text-small-phone-statistics-light.png)**
- **[large-text-small-phone-statistics-dark-middle](screens/large-text-small-phone-statistics-dark-middle.png)**
- **[large-text-small-phone-settings-light](screens/large-text-small-phone-settings-light.png)**
- **[large-text-small-phone-settings-colors-light](screens/large-text-small-phone-settings-colors-light.png)**
- **[large-text-small-phone-widget-light](screens/large-text-small-phone-widget-light.png)**
- **[twelve-hour-clock-list-light](screens/twelve-hour-clock-list-light.png)**
- **[twelve-hour-clock-ringing-math](screens/twelve-hour-clock-ringing-math.png)**
- **[twelve-hour-clock-up-solved](screens/twelve-hour-clock-up-solved.png)**
- **[twelve-hour-clock-widget-light](screens/twelve-hour-clock-widget-light.png)**
- **[turned-ringing-math](screens/turned-ringing-math.png)**
- **[turned-ringing-emergency-asking](screens/turned-ringing-emergency-asking.png)**
- **[turned-ringing-phrase](screens/turned-ringing-phrase.png)**
- **[turned-ringing-memory](screens/turned-ringing-memory.png)**
- **[turned-ringing-shake](screens/turned-ringing-shake.png)**
- **[turned-ringing-scan-text](screens/turned-ringing-scan-text.png)**
- **[turned-up-solved](screens/turned-up-solved.png)**
- **[turned-sunrise](screens/turned-sunrise.png)**
- **[turned-wake-check](screens/turned-wake-check.png)**
- **[turned-list-empty-light](screens/turned-list-empty-light.png)**
- **[turned-register-text-light](screens/turned-register-text-light.png)**
- **[turned-nap-dark](screens/turned-nap-dark.png)**
- **[turned-first-launch-light](screens/turned-first-launch-light.png)**
- **[turned-settings-colors-light](screens/turned-settings-colors-light.png)**
- **[still-ringing-math-wrong](screens/still-ringing-math-wrong.png)**
- **[still-ringing-memory-watch](screens/still-ringing-memory-watch.png)**
- **[still-ringing-shake](screens/still-ringing-shake.png)**
- **[still-ringing-phrase](screens/still-ringing-phrase.png)**
- **[still-ringing-scan-text](screens/still-ringing-scan-text.png)**
- **[still-up-solved](screens/still-up-solved.png)**
- **[still-up-snoozed](screens/still-up-snoozed.png)**
- **[still-sunrise](screens/still-sunrise.png)**
- **[still-wake-check](screens/still-wake-check.png)**
- **[still-nap-light](screens/still-nap-light.png)**
- **[still-first-launch-light](screens/still-first-launch-light.png)**
- **[without-3d-up-solved](screens/without-3d-up-solved.png)**
- **[without-3d-up-snoozed](screens/without-3d-up-snoozed.png)**
- **[without-3d-sunrise](screens/without-3d-sunrise.png)**
- **[without-3d-wake-check](screens/without-3d-wake-check.png)**
- **[without-3d-nap-light](screens/without-3d-nap-light.png)**
- **[without-3d-settings-colors-light](screens/without-3d-settings-colors-light.png)**
<!-- list:end -->

## The idea

**A digit that stands is done. A digit that lies down is still to do.** That holds on every screen:

| Where | What the digits show |
|---|---|
| List | The next alarm, asleep in a heap. With no alarm on there is nobody to wake. |
| Editor | The time being set, standing. |
| Math, Type a phrase, Memory | Each right answer stands up its share of the four. |
| 15 squats, 70 shakes, 500 steps | Count ÷ total × 4 stand. The next one gets up slowly as the count grows, so the picture changes even within 125 steps. Every rep makes all of them hop. |
| Color Hunt | Best match so far ÷ match needed. A worse match never lays one down again. |
| Scanning a code or a text | Nothing to count: all four tumble until the scan fits, then all stand up at once. |
| A mistake | All shiver once. Nobody falls over: a mistake costs nothing. |
| The minute changes | The digit that changed turns round once and comes back as the new one. |
| You're up | All stand and wave. |

The current time is always there as plain text too, because a heap of digits can't be read.

## Time

Every time in the app follows the phone's own 12- or 24-hour setting. 24-hour: `06:30`. 12-hour: `6:30` with a smaller
`AM` or `PM` after it; the heap then has three digits for 1:00 to 9:59. In the editor, AM and PM are two buttons.

## Values

### Colours

Screens use the names only. `dark` and `light` are the ordinary screens, `ring` is ringing, `up` is "You're up", `hunt` is
the neutral grey around a camera picture, the same in every set, so that no colour next to the target misleads the eye.

<!-- colours:start -->
**Daybreak**

| | dark | light | ring | up |
|---|---|---|---|---|
| ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| quiet | `#9dbcc0` | `#31545d` | `#0a1c28` | `#31545d` |
| accent | `#ffb45c` | `#8f3a00` | `#0a1c28` | `#8f3a00` |
| soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| line | `#1d3a49` | `#afd0cd` | `#e37c2c` | `#afd0cd` |
| edge | `#6a8e99` | `#4a7079` | `#0a1c28` | `#4a7079` |
| main | `#ffb45c` | `#0f2a3a` | `#0f2a3a` | `#0f2a3a` |
| mainInk | `#1a0f06` | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` |
| chosen | `#ffb45c` | `#0f2a3a` | `#0f2a3a` | `#0f2a3a` |
| chosenInk | `#1a0f06` | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` |
| on | `#ffb45c` | `#b84c05` | `#0a1c28` | `#b84c05` |
| off | `#5f828d` | `#5d828a` | `#8a4511` | `#5d828a` |
| error | `#ff8087` | `#a50f2d` | `#0a1c28` | `#a50f2d` |
| errorInk | `#2b0508` | `#fff1f1` | `#fff3e2` | `#fff1f1` |
| pad | `#16303f` | `#0f2a3a` | `#0f2a3a` | – |
| padInk | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` | – |
| hot | `#ffb45c` | `#ffb45c` | `#ffb45c` | – |
| hotInk | `#1a0f06` | `#1a0f06` | `#1a0f06` | – |
| lit | – | – | `#fff6e9` | – |
| litInk | – | – | `#0a1c28` | – |
| idle | – | – | `#0f2a3a` | – |
| idleInk | – | – | `#9dbcc0` | – |

**Graphite**

| | dark | light | ring | up |
|---|---|---|---|---|
| ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| quiet | `#a7adb2` | `#4b5157` | `#131517` | `#4b5157` |
| accent | `#ffd21a` | `#131517` | `#131517` | `#131517` |
| soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| line | `#2b2f33` | `#c6c9c8` | `#dfb400` | `#c6c9c8` |
| edge | `#7f878e` | `#6b7177` | `#131517` | `#6b7177` |
| main | `#ffd21a` | `#131517` | `#1b1e21` | `#131517` |
| mainInk | `#131517` | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` |
| chosen | `#ffd21a` | `#131517` | `#1b1e21` | `#131517` |
| chosenInk | `#131517` | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` |
| on | `#ffd21a` | `#131517` | `#131517` | `#131517` |
| off | `#727a81` | `#757b81` | `#7d6500` | `#757b81` |
| error | `#ff7f7a` | `#ad1220` | `#131517` | `#ad1220` |
| errorInk | `#2b0606` | `#fff1f1` | `#ffffff` | `#fff1f1` |
| pad | `#272b2f` | `#1b1e21` | `#1b1e21` | – |
| padInk | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` | – |
| hot | `#ffd21a` | `#ffd21a` | `#ffd21a` | – |
| hotInk | `#131517` | `#131517` | `#131517` | – |
| lit | – | – | `#ffffff` | – |
| litInk | – | – | `#131517` | – |
| idle | – | – | `#1b1e21` | – |
| idleInk | – | – | `#a7adb2` | – |

**Cobalt**

| | dark | light | ring | up |
|---|---|---|---|---|
| ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| quiet | `#a6b1d0` | `#414e7c` | `#ffffff` | `#414e7c` |
| accent | `#8fb0ff` | `#1c44cf` | `#ffffff` | `#1c44cf` |
| soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| line | `#1f2948` | `#becced` | `#1a45d1` | `#becced` |
| edge | `#6f7fae` | `#5f6da0` | `#ffffff` | `#5f6da0` |
| main | `#5b86ff` | `#0c1740` | `#0c1740` | `#0c1740` |
| mainInk | `#070b18` | `#edf1fc` | `#edf1fc` | `#edf1fc` |
| chosen | `#5b86ff` | `#0c1740` | `#ffffff` | `#0c1740` |
| chosenInk | `#070b18` | `#edf1fc` | `#0a1233` | `#edf1fc` |
| on | `#5b86ff` | `#2456f5` | `#ffffff` | `#2456f5` |
| off | `#66749e` | `#6b79a8` | `#b3c4ff` | `#6b79a8` |
| error | `#ff8a8a` | `#a80f2b` | `#0a1233` | `#a80f2b` |
| errorInk | `#2b0606` | `#fff1f1` | `#ffffff` | `#fff1f1` |
| pad | `#1b2443` | `#0c1740` | `#0c1740` | – |
| padInk | `#edf1fc` | `#edf1fc` | `#edf1fc` | – |
| hot | `#5b86ff` | `#ffffff` | `#ffffff` | – |
| hotInk | `#070b18` | `#0a1233` | `#0a1233` | – |
| lit | – | – | `#ffffff` | – |
| litInk | – | – | `#0a1233` | – |
| idle | – | – | `#0c1740` | – |
| idleInk | – | – | `#a6b1d0` | – |

**Around a camera picture, in every set**

| ground | ink | quiet | accent | soft | line | edge | main | mainInk | chosen | chosenInk | on | off | error | errorInk | pad | padInk | hot | hotInk | lit | litInk | idle | idleInk |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `#c4c4c4` | `#121212` | `#3a3a3a` | `#121212` | `#adadad` | `#9d9d9d` | `#4f4f4f` | `#121212` | `#f4f4f4` | `#121212` | `#f4f4f4` | `#121212` | `#666666` | `#121212` | `#f4f4f4` | `#1e1e1e` | `#f4f4f4` | `#f4f4f4` | `#121212` | `#f6f6f6` | `#121212` | `#adadad` | `#3a3a3a` |
<!-- colours:end -->

What each name is for: `ground`/`ink` background and text · `quiet` second lines · `accent` the one line that matters most,
and icons · `soft` a plate · `line` between rows, never the only sign of anything · `edge` the outline of a button or field
· `main` the one main button · `chosen` the picked segment or day · `on`/`off` the switch · `error` always with an icon and
words · `pad` number keys, `hot` a key being pressed · `lit`/`idle` "Submit" when it can and can't be used · `…Ink` the text
on it. `scene` colours the digits, `awake` colours them where they stand on an ordinary screen (the editor).

### Type

M PLUS Rounded 1c, 500, 700 and 800, in the app as [three files](assets/fonts/) of about 160 KB each (SIL Open Font
License 1.1, cut down with `hb-subset`; they keep all Latin letters with accents and − × ÷ → Δ ⌫ · … “ ”). Status bar and
keyboard belong to Android.

| sp | Weight | For |
|---|---|---|
| 200, 164 | 800 | the count in Activity, two and three digits; 120 with the phone turned, 104 at 200 % text |
| 62 | 800 | the next alarm in the list |
| 36 | 800 | other alarms, the clock while ringing, number keys |
| 24 | 800 | headings, what to do, big buttons |
| 20 | 700, 800 | screen titles, second buttons, messages |
| 16 | 500, 700, 800 | everything else. Nothing is smaller. |

Above 20 sp letters stand 2 % closer. Lines that could leave one word alone are balanced, and a number stays with its unit.

### Space and shape

Side margin 24 dp, 16 dp for pinned buttons and around a camera picture. Steps of 4, 8, 12, 18 and 30 dp. Corners: main
buttons 26, buttons 22, fields and segments 18, messages 16, camera picture 20, number keys 34. Outlines 2 dp. Nothing
casts a shadow except the digits. Widest content 600 dp, widest keypad 360 dp, both centred (V-20).

Three window shapes (V-01): **tall**; **wide**, when it's wider than high: two columns, digits left, things to do right; and
**big text**, from 130 % font size: digits shrink into the strip beside the clock, buttons stack, segments become a list.

### Icons

24 × 24 dp, lines 2.4 dp with round ends, drawn for this app (`icons.js`).

## Shared parts

| Part | Size | States |
|---|---|---|
| Main button | at least 68 dp high, full width, pinned at the bottom | pressed: 97 % size; not available: outline only, with a line that says why |
| Second button | at least 56 dp, outline `edge` | pressed: 97 % size |
| Icon button | 48 × 48 dp | pressed: filled with `soft` |
| Switch | 56 × 56 dp to tap | on: a bar standing up, `on`; off: a bar lying down, `off`. The shape says it without the colour. |
| Segments | at least 48 dp, outline | picked: filled `chosen`; more than four wrap to a second line |
| Days | seven circles of 46 dp, 52 dp to tap | on: filled; off: outline |
| Field | at least 60 dp, outline, name above the text | typing: outline 3 dp in `accent` |
| Row that opens | at least 64 dp, icon, name, what's set | open: the arrow turns, the controls appear below it |
| Number keys | 3 × 4, 62 dp high | pressed: `hot` for 0.19 s |
| Message while ringing | icon and text, one place under the task | wrong: dark plate and ✕; right: light plate, outline and ✓; hint: no plate |
| Two ways out | outlined, side by side, always at the bottom while ringing | see below |
| Progress | four segments, one for each digit | empty: outline; done: filled; the current one fills from the left |

**Two ways out.** "Snooze 10 min, 2 left" and "Hold 3 s for emergency stop, or just tap, in 15 min". Holding fills the whole
button from the left and the words become "Keep holding". In challenges that need movement, snooze is held too, so that a
hand in a pocket can't press it. With no snoozes left the button loses its outline and says so.

## Motion

Nothing vibrates on its own while the alarm rings: the alarm is already vibrating and that must not stop.

| What starts it | Movement | With motion off |
|---|---|---|
| List or editor opens | digits breathe, 1.8 % in size | they lie or stand still |
| Alarm rings | digits that are still to do tumble and hop, without an end | each keeps its own lying pose |
| A step is done | the next digit gets up, spring, about 0.6 s | it stands |
| A rep counts | all hop once; the number changes | the number changes, the segment grows |
| A mistake | all shiver; the message appears | the message appears |
| The minute changes | the digit turns round once, 0.6 s | it is replaced |
| Hold for emergency stop | the button fills, 3 s | the same: it shows time and isn't decoration |
| Color Hunt holds still | a ring closes around the square, 1.5 s | the same |
| A switch is tapped | the bar stands up or lies down, 0.25 s | it is replaced |
| A key is pressed | it lights up, 0.19 s | the same |

## 3D

The digits are one shader (`scene.js`). They rest whenever nothing moves (Q-19). Without 3D the same digits are drawn flat, in the same
places, with the same movement. While ringing, the flat digits come first; 3D replaces them once the challenge works, and
if it fails the flat ones are back in the next picture. Nothing else on the screen moves when that happens.

## Each screen

### Alarm list

Top bar 56 dp with nap, statistics and settings. Then "Next: tomorrow, in 7 h 12 min", the heap (390 × 262 dp), the next
alarm large with its challenges and "Skip next", and the others in rows of 74 dp. Until the first successful test, "Test my alarm" stands beside +;
afterwards there's only "New alarm". Tapping an alarm opens it. Deleting moves into the editor, skipping an alarm
that isn't next as well.

TalkBack: the heap is one picture, "Next alarm 06:30, asleep". Each row reads as one: time, label, days, challenges,
then the switch. Wide: heap left, alarms right. Big text: label below the time.

### Editor

The time stands on top. Tapping the hour or the minute opens the app's own number keys, and the line under it marks which one is
being set. Below it, one sentence says what will happen: "Rings every weekday, next tomorrow at 06:30, in 7 h 12 min".
Then days, label, challenge, difficulty with what it means for the chosen challenges, and five rows that open: Snooze, Sound and
vibration, Gentle wake, Wake-up check, Replacement challenge. Each row already says what's set. Each challenge says "Gets
you up" or "Can be done in bed". Save is always in reach, and so is the label while typing.

### Color Hunt

The strip on top keeps the set's colour: clock, label and small digits. Below it everything is neutral: the target and what the camera sees,
half and half without a gap; the match with the mark it has to reach and a dot for the best so far; one message; and the camera picture, which
gets the rest. The square is exactly the graded area: 10 % of the picture's width or 7.5 % of its height, whichever is more. It has a white and a black line, so it
shows on anything. Turned: picture left.

Message when found: "Found it: 96 %", not "You're up!", because a chain may go on.

### Activity

Made to be read from two metres: the number still to go is the biggest thing in the app. Below it, four segments. Above it, what to do and
where the phone should be. "Quieter while you work" says why the alarm got softer.

### Math

The sum with an empty box behind it, then the number keys, then "Submit". The box is an outline, dark while you type, light with
✓ when right, tilted and dark with ✕ for 0.7 s when wrong. Then comes a new sum. The message line always says how many are left: "3 sums to go",
"Correct! 2 to go", "Not quite. Still 2 to go". "Submit" has quiet text until something is typed. From 130 % text on, a ✓
key in the keypad's empty corner replaces "Submit", so that the sum stays in sight, and a long sum puts its box on a second line.

### Type a phrase

The sentence is the field: what's typed is marked light, the first wrong letter stands on a dark plate, the rest after it is
underlined. It counts as soon as it is right; Enter checks it earlier. Capitals only matter on Hard (R-361). Big text shows
the word to check beside the clock, because the keyboard leaves no room elsewhere.

### Memory

While you watch, the tiles are outlines; when it's your turn they are dark. A lit tile is light in both. "Show again" only
appears on your turn. At 200 % text it is reached by scrolling.

### Shake, Scan text and QR / barcode

Shake is Activity with one more bar, "How hard", with its mark at 60 %. Scan text and QR / barcode are one screen: what to find, one message,
the camera picture with a frame around everything that was read and ✓ at what fits, and the flashlight.

### Emergency stop

Holding for 3 s opens "Solve this to stop the alarm" with one sum, "This will show in your statistics.", "Stop the alarm" and
"Back to the challenge". The alarm keeps ringing until the sum is right. A short tap says "Keep holding". After 15 minutes a tap
opens it.

### When it's over

One big word, one sentence, up to three facts, one button: "You're up", "Alarm stopped", "Nap's over", "It rang" after a test,
"Next alarm" when another one follows at once. "Snoozed" is dark and the digits sleep again.

### Sunrise and "Are you up?"

The sunrise is the same in all sets and goes from almost black to almost white. Its text is light up to 51 % and black
above, so that it can be read at every moment. If the alarm rings after it, the first two seconds keep the bright ground. In "Are you up?" the
digits slowly lie down during the 60 seconds, and "I'm up" is the biggest button in the app.

### Registering, first launch, permissions, nap, statistics, settings

A code or text is scanned twice: once to register it, once to prove that it works. The first launch is one screen, and it names the emergency stop
before the first alarm exists. Permissions come in two groups, needed by every alarm and needed by some challenges, and use the
switch's shape: standing is allowed, lying is missing. Nap offers six lengths with 20 minutes picked. Statistics show one column for
each of the last 14 days: a standing bar for getting up, a lying one for an emergency stop, a ring for each snooze. The colour set is picked in the
settings from three cards that each show dark, light and ringing, and the whole page changes at once.

### Outside the app

Notifications and the quick settings tile keep Android's own look. The widget uses the set's colours. The launcher icon and the start
screen are the same for every set: a 0 that has fallen over and a 7 that stands.

## What to avoid

Besides the brief's own list, these kept coming back while drawing: a row of three small icon lines under every big word; a
large empty area above the digits; an outlined box for every second button.
