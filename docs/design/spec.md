# The design of every screen

How Ultimate Alarm looks and behaves from 1.0 on, in the look "Get up" (ADR-035). Session 3 onwards builds from this
file. The pictures are in [screens/](screens/), at 2 px per dp, in Daybreak unless the name says otherwise. The code that
draws them is in [assets/code/](assets/code/): `page.html` opens any screen in any state, and its first lines say how.

**Where it stands:** every screen on the list below is drawn and approved (31 December 2026). Graphite and Cobalt have one sheet each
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
- **[settings-bedtime-light](screens/settings-bedtime-light.png)**: Bedtime reminder on, usual bedtime set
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
| List | The next alarm, asleep in a heap. With no alarm on, the current time, as in the pictures. |
| Editor | The time being set, standing. |
| Math, Type a phrase, Memory | Each right answer stands up its share of the four. |
| 15 squats, 70 shakes, 500 steps | Count ÷ total × 4 stand. The next one gets up slowly as the count grows, so the picture changes even within 125 steps. Every rep makes all of them hop. |
| Color Hunt | Best match so far ÷ match needed. A worse match never lays one down again. |
| Scanning a code or a text | Nothing to count: all four tumble until the scan fits, then all stand up at once. |
| A mistake | All shiver once. Nobody falls over: a mistake costs nothing. Only Memory starts over, so there they lie down again. |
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

**Every Material 3 role.** What comes from Material, such as ripples and the marking of selected text, takes its colour from
these, so its own purple never shows. While ringing, `error` is only ever a plate with `onError` on it, never a text on the
ground. Each `on…` colour reaches at least 4.5 to 1 on its partner; `tools/spec.js` stops if one doesn't.

<details><summary>The table, set by set</summary>

<!-- material:start -->
**Daybreak**

| Material 3 | Ours | dark | light | ring | up |
|---|---|---|---|---|---|
| primary | main | `#ffb45c` | `#0f2a3a` | `#0f2a3a` | `#0f2a3a` |
| onPrimary | mainInk | `#1a0f06` | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` |
| primaryContainer | chosen | `#ffb45c` | `#0f2a3a` | `#0f2a3a` | `#0f2a3a` |
| onPrimaryContainer | chosenInk | `#1a0f06` | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` |
| inversePrimary | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| secondary | accent | `#ffb45c` | `#8f3a00` | `#0a1c28` | `#8f3a00` |
| onSecondary | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| secondaryContainer | soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| onSecondaryContainer | ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| tertiary | accent | `#ffb45c` | `#8f3a00` | `#0a1c28` | `#8f3a00` |
| onTertiary | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| tertiaryContainer | soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| onTertiaryContainer | ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| background | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| onBackground | ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| surface | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| onSurface | ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| surfaceVariant | soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| onSurfaceVariant | quiet | `#9dbcc0` | `#31545d` | `#0a1c28` | `#31545d` |
| surfaceTint | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| surfaceBright | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| surfaceDim | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| surfaceContainerLowest | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| surfaceContainerLow | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| surfaceContainer | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| surfaceContainerHigh | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| surfaceContainerHighest | soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| inverseSurface | ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| inverseOnSurface | ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| error | error | `#ff8087` | `#a50f2d` | `#0a1c28` | `#a50f2d` |
| onError | errorInk | `#2b0508` | `#fff1f1` | `#fff3e2` | `#fff1f1` |
| errorContainer | error | `#ff8087` | `#a50f2d` | `#0a1c28` | `#a50f2d` |
| onErrorContainer | errorInk | `#2b0508` | `#fff1f1` | `#fff3e2` | `#fff1f1` |
| outline | edge | `#6a8e99` | `#4a7079` | `#0a1c28` | `#4a7079` |
| outlineVariant | line | `#1d3a49` | `#afd0cd` | `#e37c2c` | `#afd0cd` |
| scrim | black | `#000000` | `#000000` | `#000000` | `#000000` |
| primaryFixed | main | `#ffb45c` | `#0f2a3a` | `#0f2a3a` | `#0f2a3a` |
| primaryFixedDim | main | `#ffb45c` | `#0f2a3a` | `#0f2a3a` | `#0f2a3a` |
| onPrimaryFixed | mainInk | `#1a0f06` | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` |
| onPrimaryFixedVariant | mainInk | `#1a0f06` | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` |
| secondaryFixed | soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| secondaryFixedDim | soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| onSecondaryFixed | ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| onSecondaryFixedVariant | ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| tertiaryFixed | soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| tertiaryFixedDim | soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| onTertiaryFixed | ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| onTertiaryFixedVariant | ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |

**Graphite**

| Material 3 | Ours | dark | light | ring | up |
|---|---|---|---|---|---|
| primary | main | `#ffd21a` | `#131517` | `#1b1e21` | `#131517` |
| onPrimary | mainInk | `#131517` | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` |
| primaryContainer | chosen | `#ffd21a` | `#131517` | `#1b1e21` | `#131517` |
| onPrimaryContainer | chosenInk | `#131517` | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` |
| inversePrimary | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| secondary | accent | `#ffd21a` | `#131517` | `#131517` | `#131517` |
| onSecondary | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| secondaryContainer | soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| onSecondaryContainer | ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| tertiary | accent | `#ffd21a` | `#131517` | `#131517` | `#131517` |
| onTertiary | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| tertiaryContainer | soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| onTertiaryContainer | ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| background | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| onBackground | ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| surface | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| onSurface | ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| surfaceVariant | soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| onSurfaceVariant | quiet | `#a7adb2` | `#4b5157` | `#131517` | `#4b5157` |
| surfaceTint | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| surfaceBright | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| surfaceDim | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| surfaceContainerLowest | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| surfaceContainerLow | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| surfaceContainer | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| surfaceContainerHigh | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| surfaceContainerHighest | soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| inverseSurface | ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| inverseOnSurface | ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| error | error | `#ff7f7a` | `#ad1220` | `#131517` | `#ad1220` |
| onError | errorInk | `#2b0606` | `#fff1f1` | `#ffffff` | `#fff1f1` |
| errorContainer | error | `#ff7f7a` | `#ad1220` | `#131517` | `#ad1220` |
| onErrorContainer | errorInk | `#2b0606` | `#fff1f1` | `#ffffff` | `#fff1f1` |
| outline | edge | `#7f878e` | `#6b7177` | `#131517` | `#6b7177` |
| outlineVariant | line | `#2b2f33` | `#c6c9c8` | `#dfb400` | `#c6c9c8` |
| scrim | black | `#000000` | `#000000` | `#000000` | `#000000` |
| primaryFixed | main | `#ffd21a` | `#131517` | `#1b1e21` | `#131517` |
| primaryFixedDim | main | `#ffd21a` | `#131517` | `#1b1e21` | `#131517` |
| onPrimaryFixed | mainInk | `#131517` | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` |
| onPrimaryFixedVariant | mainInk | `#131517` | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` |
| secondaryFixed | soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| secondaryFixedDim | soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| onSecondaryFixed | ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| onSecondaryFixedVariant | ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| tertiaryFixed | soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| tertiaryFixedDim | soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| onTertiaryFixed | ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| onTertiaryFixedVariant | ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |

**Cobalt**

| Material 3 | Ours | dark | light | ring | up |
|---|---|---|---|---|---|
| primary | main | `#5b86ff` | `#0c1740` | `#0c1740` | `#0c1740` |
| onPrimary | mainInk | `#070b18` | `#edf1fc` | `#edf1fc` | `#edf1fc` |
| primaryContainer | chosen | `#5b86ff` | `#0c1740` | `#ffffff` | `#0c1740` |
| onPrimaryContainer | chosenInk | `#070b18` | `#edf1fc` | `#0a1233` | `#edf1fc` |
| inversePrimary | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| secondary | accent | `#8fb0ff` | `#1c44cf` | `#ffffff` | `#1c44cf` |
| onSecondary | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| secondaryContainer | soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| onSecondaryContainer | ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| tertiary | accent | `#8fb0ff` | `#1c44cf` | `#ffffff` | `#1c44cf` |
| onTertiary | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| tertiaryContainer | soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| onTertiaryContainer | ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| background | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| onBackground | ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| surface | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| onSurface | ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| surfaceVariant | soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| onSurfaceVariant | quiet | `#a6b1d0` | `#414e7c` | `#ffffff` | `#414e7c` |
| surfaceTint | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| surfaceBright | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| surfaceDim | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| surfaceContainerLowest | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| surfaceContainerLow | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| surfaceContainer | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| surfaceContainerHigh | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| surfaceContainerHighest | soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| inverseSurface | ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| inverseOnSurface | ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| error | error | `#ff8a8a` | `#a80f2b` | `#0a1233` | `#a80f2b` |
| onError | errorInk | `#2b0606` | `#fff1f1` | `#ffffff` | `#fff1f1` |
| errorContainer | error | `#ff8a8a` | `#a80f2b` | `#0a1233` | `#a80f2b` |
| onErrorContainer | errorInk | `#2b0606` | `#fff1f1` | `#ffffff` | `#fff1f1` |
| outline | edge | `#6f7fae` | `#5f6da0` | `#ffffff` | `#5f6da0` |
| outlineVariant | line | `#1f2948` | `#becced` | `#1a45d1` | `#becced` |
| scrim | black | `#000000` | `#000000` | `#000000` | `#000000` |
| primaryFixed | main | `#5b86ff` | `#0c1740` | `#0c1740` | `#0c1740` |
| primaryFixedDim | main | `#5b86ff` | `#0c1740` | `#0c1740` | `#0c1740` |
| onPrimaryFixed | mainInk | `#070b18` | `#edf1fc` | `#edf1fc` | `#edf1fc` |
| onPrimaryFixedVariant | mainInk | `#070b18` | `#edf1fc` | `#edf1fc` | `#edf1fc` |
| secondaryFixed | soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| secondaryFixedDim | soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| onSecondaryFixed | ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| onSecondaryFixedVariant | ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| tertiaryFixed | soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| tertiaryFixedDim | soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| onTertiaryFixed | ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| onTertiaryFixedVariant | ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
<!-- material:end -->

</details>

What each name is for: `ground`/`ink` background and text · `quiet` second lines · `accent` the one line that matters most,
and icons · `soft` a plate · `line` between rows, never the only sign of anything · `edge` the outline of a button or field
· `main` the one main button · `chosen` the picked segment or day · `on`/`off` the switch · `error` always with an icon and
words · `pad` number keys, `hot` a key being pressed · `lit`/`idle` "Submit" when it can and can't be used · `…Ink` the text
on it. `scene` colours the digits, `awake` colours them where they stand on an ordinary screen (the editor).

### Type

M PLUS Rounded 1c, 500, 700 and 800, in the app as [three files](assets/fonts/) of about 160 KB each (SIL Open Font
License 1.1, cut down with `hb-subset`; they keep all Latin letters with accents and − × ÷ → Δ · … “ ”). Status bar and
keyboard belong to Android.

| sp | Weight | For |
|---|---|---|
| 200, 164 | 800 | the count in Activity, two and three digits; 120 with the phone turned, 104 at 200 % text |
| 78 | 800 | the streak in the statistics |
| 62 | 800 | the next alarm in the list, the big word when it's over |
| 50 | 800 | sums; 36 for a long one and at 200 % text |
| 36 | 800 | other alarms, the clock while ringing, number keys |
| 24 | 800 | headings, what to do, big buttons |
| 20 | 700, 800 | screen titles, second buttons, messages, the headings of problem cards |
| 16 | 500, 700, 800 | everything else. Nothing is smaller. |

Line heights: 1.35 at 16 sp, 1.25 at 20, 1.2 at 24, 1.1 at 36 and 50, 1 above that, so two lines never touch. Letters stand 1 %
closer, from 36 sp on 3 to 5 %. Lines that could leave one word alone are balanced, and a number stays with its unit.

### Space and shape

Side margin 24 dp, 16 dp for pinned buttons and around a camera picture. Steps of 4, 8, 12, 18 and 30 dp. Corners: main
buttons 26, buttons 22, fields and segments 18, messages 16, camera picture 20, number keys 34. Outlines 2 dp. Nothing
casts a shadow except the digits. Widest content 600 dp, widest keypad 360 dp, both centred (V-20).

Three window shapes (V-01): **tall**; **wide**, when it's wider than high: two columns, digits left, things to do right; and
**big text**, from 130 % font size: digits shrink into the strip beside the clock, buttons stack, segments become a list.

### Icons

24 × 24 dp, lines 2.4 dp with round ends, drawn for this app: 41 SVG files in [assets/icons/](assets/icons/), made from
`icons.js` by `tools/icons.js`. An icon stands alone only in the top bar, on the number keys and on the flashlight button, and
there TalkBack says its name.

The launcher icon is "07": a 0 that has fallen over and a 7 that stands. Android puts it together from three layers of
108 × 108 dp: [background](assets/icons/launcher-background.svg), [foreground](assets/icons/launcher-foreground.svg) and
[one colour](assets/icons/launcher-one-colour.svg), which is also the small icon of every notification. Everything that
matters lies inside the middle 66 dp, which every shape leaves visible. It is the same for all three sets, and so is the start
screen behind it: `#e3e8e9` in light mode, `#14181b` in dark (V-05, V-06).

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
| Small button | at least 48 dp, corner 18, 16 sp | pressed: 97 % size; "Delete" has text and outline in `error` |
| Allowed or missing | the switch's bar, 16 × 36 dp, only to look at | standing, `on`: allowed; lying, `error`: missing, with the word beside it |
| Steps (− and +) | two icon buttons around the value | at the end of the range the button is off |
| Problem card | margins 16 dp, corner 26, padding 16; heading 20 sp with an icon, one sentence, one main button | needs action: outline 3 dp `error`, warning icon; only to know: outline 2 dp `edge`, information icon |
| Sheet (every dialog) | from the bottom edge, top corners 34, at most 560 dp wide, buttons one below the other, 55 % black behind it | Back, or a tap beside it, means the harmless answer: "Keep editing", "Leave it on" |
| Snack (one short message) | margins 16 dp, corner 20, at least 56 dp, above the lowest button, `ink` with text in `ground` | stays 6 s, 10 s with "Undo", twice as long with a screen reader |
| Chain | a segment of 10 dp for each challenge, under the clock, and "1 of 2: Math, then Color Hunt" | as Progress |
| Note while ringing | a plate in `soft`, 16 sp, under the clock | says once why something is different today |
| Quieter while you work | icon and a bar of 48 × 10 dp beside the clock | runs empty in the last 10 s, then the message says "Getting louder" |
| Number keys | 3 × 4, 62 dp high, at most 360 dp wide | pressed: `hot` for 0.19 s |
| Message while ringing | icon and text, 20 sp, one place under the task | wrong: dark plate and ✕; right: light plate, outline and ✓; hint: no plate |
| Two ways out | outlined, side by side, always at the bottom while ringing | see below |
| Progress | four segments, one for each digit | empty: outline; done: filled; the current one fills from the left |

**Two ways out.** "Snooze 10 min, 2 left" and "Hold 3 s for emergency stop, or just tap, in 15 min". Holding fills the whole
button from the left and the words become "Keep holding". In challenges that need movement, snooze is held for 1 s too, so that a
hand in a pocket can't press it. With no snoozes left the button loses its outline and says so. For 0.4 s after a new challenge or a
new sum appears, neither of them reacts, so that a tap meant for what was there before does nothing (U-32).

**When space runs out,** things give way in this order: digits, name of the alarm, message, task. The two ways out and the keys
never do.

## Motion

**Nothing adds a vibration while the alarm rings.** The alarm is already vibrating, Android drops a short vibration while a
repeating one runs, and the repeating one must not stop (V-19). Everywhere else vibrations are Android's own patterns, so the
phone's setting for touch feedback applies to them.

Springs are given as stiffness and damping ratio, as Compose's `spring()` takes them. *Digits:* 210 and 0.52, at rest after about
0.6 s. *Sleeping digits:* 46 and 0.7.

| What starts it | Movement | Vibration | With motion off |
|---|---|---|---|
| The list opens | the heap breathes once, 1.8 % in size, 6 s, then rests | none | it lies still |
| The editor opens | the digits stand | none | the same |
| The alarm rings | digits that are still to do tumble and hop for 2 s, then lie still, each in its own pose | the alarm's own | they lie still from the start |
| A step is done | the next digit gets up: spring *digits* | none | it stands |
| A rep counts | all hop once, 0.6 s (300 units/s upwards); the number changes | none | the number changes, the segment grows |
| A mistake | all shiver once, 0.6 s (7 rad/s); in Memory the standing ones lie down | none | the message appears; in Memory they lie |
| The minute changes | the digit that changed turns round once, 0.6 s | none | it is replaced |
| The challenge is done | all stand up: spring *digits*. On "You're up" they wave for 2 s, then stand still | none | they stand |
| An answer is right or wrong | the box turns light with ✓ for 0.5 s, or dark with ✕ and tilted by 9° for 0.7 s. A key pressed meanwhile starts the next answer | none | the same without the tilt |
| Hold for emergency stop, hold to snooze | the button fills, 3 s and 1 s | none | the same: it shows time and isn't decoration |
| A short tap on a button that wants holding | it moves 5 dp left and right, 0.3 s, and says "Keep holding" for 2.5 s | none | only the words |
| Color Hunt holds still | a ring closes around the square, 1.5 s | none | the same |
| A Memory tile lights up | 0.6 s on and 0.25 s off while you watch, 0.22 s when you tap it, 5 % larger | none | the same, not larger |
| The ring after a sunrise | the bright ground stays for 2 s, then turns into the set's colour within 1 s | the alarm's own | it is replaced after 2 s |
| "Are you up?" appears | the digits lie down a little further each second, for 60 s | one | the same: it shows time |
| A switch is tapped | the bar stands up or lies down, 0.45 s, going slightly too far | toggle on, toggle off | it is replaced |
| A day or a segment is picked | its fill appears, 0.3 s | one tick | it is replaced |
| A number key is pressed | it lights up, 0.19 s | keyboard tap, in the editor only | the same |
| A button is pressed | 97 % size, 0.12 s | none | none |
| A row opens, a sheet comes up | 0.2 s below the row, 0.25 s from the bottom edge | none | at once |
| A new screen opens | it fades in, 0.2 s, on the same ground, so nothing flashes in between (V-05) | none | at once |
| Saved; scanned, and it works | the message appears | confirm | the same |
| Scanned, and it can't be used | the message appears | reject | the same |

**The digits rest (Q-19).** While ringing, something moves only for 2 s at the start and for about a second after each step, rep,
mistake or new minute. Beside a camera picture the digits change without moving. So an untouched minute of ringing draws about one
picture a second, as it does today. The pages in `assets/code/` keep the digits tumbling so that the movement can be looked at; the
app doesn't.

"Motion off" is the phone's "Remove animations". It is read in one place and given to everything that has its own clock (V-18).

## Sound and volume

| When | What is heard |
|---|---|
| The alarm starts | the lowest step of its rise, never first full volume (E-45). Without a rise, the set volume at once. |
| Someone works on the challenge | 30 %, or the rise if that is still lower, so the first tap never makes it louder (E-67, R-203) |
| 10 s before it gets louder | nothing yet, but the bar beside the clock runs out |
| 30 s without input, 20 s in Activity | "Getting louder", and the volume goes up over 4 s (V-11) |
| Solved | silence at once; "You're up" comes after it |
| Gentle wake | its own soft sound for at most 60 s; "Stop the soft sound" ends it (E-22, E-74, U-121) |
| "Are you up?" | a short, gentle sound on the alarm channel, so that it is heard on a silent phone (E-34) |
| Music or a podcast is playing | it pauses while the alarm rings (E-48) |
| During a phone call | the alarm uses the loudspeaker, and vibrates even if its vibration is "None" (E-30) |

The alarm's vibration starts again after the power button or a call has stopped it (E-46, E-55).

## 3D

The digits are one shader for OpenGL ES 3.0 (`scene.js`). Without 3D the same digits are drawn flat, in the same places, with the same
springs. Nothing else on the screen changes with it.

| State | With 3D | Without |
|---|---|---|
| List, Snoozed | a heap of four, one leaning on another, lit from above, with a shadow on the ground | the same four shapes lying |
| Editor | standing, in the colours of `awake` | standing |
| Ringing, still to do | lying and leaning, each in its own pose | the same poses |
| Ringing, done | standing, turned by at most 9° | standing |
| Ringing beside a camera picture or with big text | the same in a strip of 62 to 84 dp | the same strip |
| You're up | standing, in the light colours of the set | standing |
| Sunrise, "Are you up?" | getting up, or lying down, with the time that has passed | the same |
| Widget, notifications, launcher icon | never | drawn in advance |

**It is off** until the challenge works, on phones without OpenGL ES 3.0, in battery saver, and with "Remove animations".

**While ringing it can do no harm (A-01).** The time stands there as text from the first picture, and the flat digits come with it. 3D
starts once the challenge can be used, and replaces the flat digits after its first good picture. If that takes longer than a second,
or reports any error, it stays off for this ring. After a crash while a 3D scene was open, on any screen, the phone stays flat until
the next update of the app. The pictures
[before it starts](screens/ringing-math-3d-not-yet.png) and [after it dropped out](screens/ringing-math-3d-dropped-out.png) show that
nothing else moves.

## Each screen

Sizes are for 390 × 844 dp, with 32 dp for the status bar and 24 dp for the gesture bar, both in the colour of the page. Content starts
beside a camera hole at the side (U-152). Every screen has a title that TalkBack announces, and titles inside it are headings (U-64).
The list at the top names every state and its picture; what follows says what the pictures can't. The findings each screen answers
stand under its name in the [table at the end](#findings).

**In every text.** Durations and percentages are written one way: "7 h 12 min", "1 min 11 s", "5 days", "91 %" (U-128). Counts use plural
forms (U-127). Until there is a translation, everything is in English and runs from left to right, whatever the phone is set to (U-73,
U-74); sums, answers, keys and counters stay left to right even after that (U-08, U-71, U-72).

### Alarm list

Top bar 56 dp with nap, statistics and settings. Then "Next: tomorrow, in 7 h 12 min", the heap (390 × 262 dp), the next
alarm large with its challenges and "Skip next", and the others in rows of 74 dp. Until the first successful test, "Test my alarm" stands beside +;
afterwards there's only "New alarm". Tapping an alarm opens it. Deleting moves into the editor, skipping an alarm
that isn't next as well.

**States**
- *Loading:* top bar and empty ground until the list has really been read, so "No alarm yet" never flashes up. *Empty* and *all
  off:* the heap shows the current time. A line in `quiet` under the top bar, or under "No alarm is on", says it in words too: "It's 23:18.
  Bedtime in 27 min". The bedtime is the usual one from the settings; without one, or while a nap runs, that half or the whole line is left
  out. For four hours after it: "It's 23:18, past your bedtime".
- *Off:* text in `quiet`, the bar lies. *Skipped:* "Skips tomorrow" and "Don't skip". *Snoozed:* "Snoozed until 07:10".
- *Switching off, changing or deleting a snoozed alarm* asks first: "Solve the challenge" or "Leave it on". Only the solved challenge
  or the emergency stop ends it. For changing and deleting, the sentence says that word.
- *A nap is running:* a card on top with "Cancel"; it also counts as "Next".
- *One alarm has a problem:* a line below it, "No camera allowed: rings with Math", or afterwards "Used Math this morning".
  If part of a stored alarm couldn't be read: "Part of this alarm couldn't be read. Check it." This one comes first.
- *Messages:* "Saved and switched on. Rings tomorrow at 06:30, in 7 h 12 min"; "Alarm 07:15 deleted" with "Undo", which brings back
  everything.
- *Something is wrong:* one problem card, fixed above the list; at 200 % text it scrolls with the list. The worst comes first. As long as
  an alarm can't ring, its line says "Won't ring" in place of "in 7 h 12 min". It is checked each time the app comes to the front.

| Problem | Heading | Sentence | Button |
|---|---|---|---|
| Exact alarms not allowed | Alarms won't ring | Android has to allow "Alarms & reminders" first. | Fix now |
| That and notifications | Alarms won't ring | "Alarms & reminders" and notifications are missing. | Fix both |
| Notifications missing | The alarm screen won't open | The alarm rings, but you have to open the app to stop it. | Fix now |
| Type "Ringing alarm" off | The alarm screen won't open | The notification type "Ringing alarm" is switched off in Android. | Switch it on |
| Full-screen alarms missing | The alarm screen won't open by itself | You get a notification to tap instead. | Fix now |
| Battery use restricted | Alarms may stay silent | Android may stop this app in the background. | Fix now |
| Do Not Disturb blocks alarms | You won't hear your alarms | Do Not Disturb is set to block them. | Change it |
| App paused, or in Focus mode | Alarms won't ring while the app is paused | Take Ultimate Alarm out of Focus mode. | Open settings |
| Alarm volume very low | Alarm volume is very low | You may not hear your next alarm. | Turn it up |
| The alarm file was damaged | Your alarms were restored | The file they were in was damaged. They ring with Math until you choose again, and your statistics start over. | OK |
| A ring was cut off | Work was cut off at 06:34 | The phone stopped the app before you solved the challenge. | See what helps |

**TalkBack.** The heap is one picture, "Next alarm 06:30, asleep". A problem card is read first. Each row reads as one, "06:30, Work,
weekdays, Math then Color Hunt, Normal. Edit", then its switch, "Alarm at 06:30, Work, on". "Skip next" and "Delete" are also actions of
the row and name their alarm. **200 %.** Label below the time, a smaller heap. **Turned.** Heap left, alarms right; the same two columns
from 840 dp width on.

**Changes to `docs/SPEC.md`.** R-103: a skip stays when time and days don't change. R-104: a snoozed alarm is only switched off, changed
or deleted through its challenge or the emergency stop. R-123: the fixed card, and the question at the first save. New: warnings about
volume, Do Not Disturb, a paused app and restricted battery use.

### Editor

The time stands on top. Tapping the hour or the minute opens the app's own number keys, and the line under it marks which one is
being set. Below it, one sentence says what will happen: "Rings every weekday, next tomorrow at 06:30, in 7 h 12 min".
Then days, label, challenge, difficulty with what it means for the chosen challenges, and five rows that open: Snooze, Sound and
vibration, Gentle wake, Wake-up check, Replacement challenge. Each row already says what's set. Each challenge says "Gets
you up" or "Can be done in bed". Save is always in reach, and so is the label while typing.
Groups stand 30 dp apart, things inside a group 12 dp.

**States**
- *New:* 07:00, no day picked, "Rings once, tomorrow at 07:00, in 7 h 42 min". Nothing has the focus, so no keyboard opens.
- *Setting the time:* two digits for the hour, then it moves on to the minute. A digit that can't be right starts the number again, so a
  wrong time can't come about.
- *Challenges:* a sheet lists all eight in two groups, each with an icon and one sentence. If only bed challenges are picked, a line
  suggests adding one that gets you up. The last challenge can't be removed. What belongs to one challenge stands right below it.
- *Difficulty:* "Math: 3 sums like 24 + 15", taken from `DifficultyPresets`. Steps say "set by difficulty", or "your own number" with "Use
  60".
- *A permission is missing:* "Color Hunt needs the camera." with "Allow camera". Saving still works; the alarm then uses its replacement.
  Switching an alarm on asks as well.
- *Can't be saved yet:* Save is an outline, and the line above it says why. *Saving failed:* "Saving didn't work. Try again.", and
  everything stays.
- *Going back with changes:* "Save changes?" with "Save", "Discard" and "Keep editing". Without changes it closes at once. Save and Back
  react once.
- *Skips tomorrow:* said in the sentence, with "Don't skip". If time or days change: "The skip for tomorrow was removed".
- *The alarm no longer exists:* the editor closes, and the list says "This alarm no longer exists".
- *Turned, or closed by Android meanwhile:* everything entered is still there.

**TalkBack.** The time is two buttons, "Hour, 6" and "Minute, 30". Days read "Monday, on"; segments "Challenge, Single, 1 of 3"; steps
"Snoozes, up to 3". A row reads "Snooze, up to 3 times, 10, then 7, then 5 minutes, closed". The sentence under the time is spoken after
each change. **200 %.** Segments become a list, and names stand above their values. **Turned.** Time and days left, the rest right.

**Wording.** "OCR" and "Registered text" are now "Scan text" and "My own label", "Backup challenge" is "Replacement challenge", "Max
snoozes" is "Up to 3 times", "Require the challenge to snooze" is "Solve a challenge before snoozing". One name each, everywhere: Gentle
wake, Sunrise screen, Wake-up check, Statistics.

**Changes to `docs/SPEC.md`.** R-101: a new alarm has no days. R-131: a permission is asked for when its challenge is chosen or the alarm
is saved or switched on. R-201: at least one challenge. R-340: the difficulty's number or your own.

### Ringing: what all challenges share

**Layout,** from top to bottom: the clock in 36 sp on the left, the alarm's name on the right with one line that says why it rings; the
chain; a note; the digits; the message; the task; keys, tiles or camera picture; the two ways out. There is no "Wake up!": the task is the
largest text.

**Why it rings:** "Snooze is over", "You didn't answer “Are you up?”", "Your nap is over", "This is a test".

| Why it's another challenge | Note |
|---|---|
| No camera permission | Math instead of Color Hunt: the app isn't allowed to use the camera. |
| The camera or a sensor fails halfway | The camera gave no picture. Here is your replacement. |
| Not unlocked since the restart | It's always Math until you've unlocked the phone after a restart. |
| A screen reader, switch access or voice control is on | Math instead of Shake, because a screen reader is on. |
| You asked for it | Your replacement challenge |

**When the replacement is offered.** "Do Math instead" appears above the two ways out: in Color Hunt after 20 s of darkness, which one
brighter moment doesn't start again; in every challenge with camera or movement after 2 minutes without success; with switch access
from the start. It is a challenge too, so nobody gets out without one.

**States**
- *First moment:* clock, "Alarm", "Getting your challenge" and the emergency stop are in the first picture. When the alarm has been read,
  the rest appears and nothing of this moves.
- *Solving for a snooze:* "Solve this to snooze for 10 min", and "Switch it off instead" in place of snooze. *No snoozes left* is said where
  the button was. *The snooze couldn't be saved:* it says so, and the alarm keeps ringing.
- *After a restart, before the phone is unlocked:* "Unlock to snooze" in place of snooze, if the alarm has a snooze left. A tap opens the
  phone's own page for the PIN while the alarm goes on sounding; going back changes nothing. Once the phone is unlocked, the alarm's
  own snooze is there, and its own challenge takes the place of Math as long as nothing was solved. Math and the emergency stop never
  need the phone unlocked. (Decided on 1 January 2027; the two sheets in Graphite and Cobalt still show the old button.)
- *Solved:* both ways out stop reacting, so a late tap on Snooze can't bring the alarm back.
- *Turned, unfolded, or dark mode switched on:* count, sum and typed text stay.
- *Left, or the display went off:* the screen opens again after 20 s, or at once. While it is in front, its notification is silent and
  small and covers nothing.

**TalkBack.** The screen is called "Alarm ringing: Work", the digits "2 of 3 done". Messages are spoken when they change. The emergency stop is
one stop: "Emergency stop. Double-tap and hold for 3 seconds, or wait 14 minutes and tap." After 15 minutes it is a normal button, also for
a keyboard and switches. Moving the reading focus counts as input, so the alarm stays at 30 % meanwhile.

**200 %.** Clock and digits share a strip of 64 dp, the name moves below the task, the two ways out stand one below the other. **Turned,** and
in windows under 480 dp high: digits and task left, keys, tiles or picture right. **From 600 dp width:** one column in the middle, the camera
picture at most 400 dp high.

**Changes to `docs/SPEC.md`.** R-140: the first picture, and that the screen comes back. R-200: each challenge reports its progress. R-203:
louder over 4 s, and what counts as input. R-205: the reasons, and when the replacement is offered. R-206: the same place in all eight. New:
motion and vibration, from the table above.

### Color Hunt

The strip on top keeps the set's colour: clock, label and small digits. Below it everything is neutral: the target and what the camera sees,
half and half without a gap; the match with the mark it has to reach and a dot for the best so far; one message; and the camera picture, which
gets the rest. The square is exactly the graded area: 10 % of the picture's width or 7.5 % of its height, whichever is more. It has a white and a black line, so it
shows on anything. Turned: picture left.

Strip 88 dp, target and seen colour 62 dp, "Lock in" and the flashlight on the picture, 56 dp each.

**States.** *Close enough:* "Hold still", and a ring closes around the square. *Not close enough:* "62 %, looks like wood brown. Try something
closer." *Found:* "Found it: 96 %", not "You're up!", because a chain may go on. *Too dark:* "Too dark to grade. Turn on a light or the
flashlight."; for a dark target the limit lies below the target's own brightness. *On Hard, a screen or something shiny:* "That looks like a
screen. Find a real object, or go closer." *On Hard, still in the same place:* "Get up first, then look for the color."

It locks in by itself only after someone has touched the screen or picked the phone up since the alarm began. A try is a tap on "Lock in",
or a new steady aim after the picture has moved.

**TalkBack.** "Left the color to find, tomato red. Right what the camera sees, wood brown." The match is spoken at most every 2 s, and when it
passes the mark; in the dark, "Too dark" instead. The flashlight is a switch, "Flashlight, on", and shows what the light really does.
Without a flash it isn't there. **200 %.** The picture is 220 dp high and scrolls with the rest above the ways out.

**Changes to `docs/SPEC.md`.** R-301: the square. R-302: the seen colour has a name. R-305: touched or picked up first. R-306: a message in place
of the result card. R-308: measures again when it gets lighter.

### Activity

Made to be read from two metres: the number still to go is the biggest thing in the app. Below it, four segments. Above it, what to do and
where the phone should be. "Quieter while you work" says why the alarm got softer.

**States.** Steps, squats and jumping jacks differ only in words. *Doesn't count:* "That looks like shaking. Walk with the phone.", for 3 s.
*No progress for 2 minutes:* "Do Math instead". *Done:* "All done". While the phone's proximity sensor is covered, the screen ignores every
touch. Repetitions don't vibrate (see Motion), so nothing tells the count while the phone is in a pocket.

**TalkBack.** With a screen reader on, this becomes Math. **200 %.** The number is 104 sp. **Turned.** Digits left, number (120 sp) and the
rest right.

**Changes to `docs/SPEC.md`.** R-342: squats and jumping jacks count as such, also where the phone has a step sensor. R-344: segments in
place of the ring, and no touches in a pocket.

### Math

The sum with an empty box behind it, then the number keys, then "Submit". The box is an outline, dark while you type, light with
✓ when right, tilted and dark with ✕ for 0.7 s when wrong. Then comes a new sum. The message line always says how many are left: "3 sums to go",
"Correct! 2 to go", "Not quite. Still 2 to go". "Submit" has quiet text until something is typed. From 130 % text on, a ✓
key in the keypad's empty corner replaces "Submit", so that the sum stays in sight, and a long sum puts its box on a second line.

No sum has a negative answer, so there is no minus key. **TalkBack.** "24 plus 15 equals", then "Your answer: 40" after each key and "empty"
after deleting. **Turned.** Sum left, keys right. **Changes to `docs/SPEC.md`.** R-360: no negative answers.

### Type a phrase

The sentence is the field: what's typed is marked light, the first wrong letter stands on a dark plate, the rest after it is
underlined. It counts as soon as it is right; Enter checks it earlier. Capitals only matter on Hard (R-361). Big text shows
the word to check beside the clock, because the keyboard leaves no room elsewhere.

**States.** "5 words to go", "Check the word “will”", "Please type it, pasting isn't allowed". There are at least 20 sentences for each
difficulty, and the last few don't come again. **The keyboard** is open from the start, with the two ways out above it. It is asked for Latin
letters, without suggestions and without hiding what is typed (`PasswordVisible`), so a screen reader speaks each key. Full-width letters
count as normal ones. With switch access, dictation is allowed and the sentence is a short one from Easy.

**TalkBack.** "Type: my future self will thank me…", then only what is wrong. **Turned.** Sentence and message left, the ways out right.
**Changes to `docs/SPEC.md`.** R-361: dictation with switch access, and no repeats.

### Memory

While you watch, the tiles are outlines; when it's your turn they are dark. A lit tile is light in both. "Show again" only
appears on your turn, and costs nothing. At 200 % text it is reached by scrolling.

Nine tiles of at most 113 dp, 10 dp apart. **States.** "Watch"; "Your turn, 3 to go", where a tapped tile lights up; "Wrong tile. Here is a new
sequence", where the tile tilts and the digits lie down in the same moment. **TalkBack.** "Tile 5, row 2, column 2". **Turned.** Tiles right.

### Shake, Scan text and QR / barcode

Shake is Activity with one more bar, "How hard", with its mark at 60 %. Scan text and QR / barcode are one screen: what to find, one message,
the camera picture with a frame around everything that was read and ✓ at what fits, and the flashlight.

**Shake.** Moving, but too gently: "Harder!". With a screen reader, switch access or voice control it becomes Math. The rest is as in Activity.

**Scanning.** *Find a word:* "I can read milk, whole, litre and fresh. None of them fits.", "Got it: milk". *My own label:* the match with its mark,
and "Move closer and keep it level". *Code:* "That's a different code", "Got it". A word counts only after the phone has been touched or picked up,
and accents don't matter when looking for a letter. **TalkBack.** What was read is spoken at most every 3 s. **200 %.** The picture is 220 dp high.
**Turned.** Picture left. **Changes to `docs/SPEC.md`.** R-321: accents. R-323: touched or picked up first, and any fitting word that is in all
three pictures.

### Emergency stop

Holding for 3 s opens "Solve this to stop the alarm" with one sum, "This will show in your statistics.", "Stop the alarm" and
"Back to the challenge". The alarm keeps ringing until the sum is right. A short tap says "Keep holding". After 15 minutes
one tap stops the alarm, without the sum, and the button says so.

The sum is answered with the app's own number keys, and the alarm is at 30 % from the moment the hold is complete. Wrong: "Not right, try
again", and the box is empty again. The time is written "in 15 min", and in seconds only for the last minute. 200 % and turned are as in
Math. **Changes to `docs/SPEC.md`.** R-206: the app's own keys, and one name, "emergency stop", in the statistics too.

### When it's over

One big word, one sentence, up to three facts, one button: "You're up", "Alarm stopped", "Nap's over", "It rang" after a test,
"Next alarm" when another one follows at once. "Snoozed" is dark and the digits sleep again.
The sound has stopped before any of them appears.

| Screen | When | Says | Closes by itself |
|---|---|---|---|
| You're up | solved | the time, what you did, the streak, the next alarm | after 10 s |
| You're up, with a check | solved, and a wake-up check is set | also "I'll ask if you're up at 06:37" | after 20 s |
| Alarm stopped | emergency stop | that it was used and is marked in the statistics | after 10 s |
| Snoozed | snoozed | when it rings again, and how many snoozes are left | after 5 s |
| Nap's over | a nap was solved | how long it was | after 10 s |
| It rang | the test was solved | "Did this screen open by itself on the locked phone?" | never |
| Next alarm | another one is waiting | "Class rings in 2 seconds", no button | when it rings |

If a second alarm is waiting, only the last one gets "You're up". With a screen reader on, none closes by itself except "Next alarm".
"No, I had to open it" leads to the permission that is missing. **TalkBack** speaks word and sentence at once. **200 %.** The word is 36 sp, the
digits are smaller. **Turned.** Digits left. **Changes to `docs/SPEC.md`.** R-400: what a snooze shows. R-504: the question after the test.
New: these screens.

### Sunrise and "Are you up?"

The sunrise is the same in all sets and goes from almost black to almost white. Its text is light up to 51 % and black
above, so that it can be read at every moment. If the alarm rings after it, the first two seconds keep the bright ground. In "Are you up?" the
digits slowly lie down during the 60 seconds, and "I'm up" is the biggest button in the app.

**Sunrise.** The light fills the whole screen, the bars included. The time, "Work rings at 06:30" and "I'm up" are there from the start, and the
status bar icons change colour with the text. "I'm up" leads to the challenge early, and never switches the alarm off without it. How far it
is follows the planned time, so turning the phone changes nothing. If the alarm doesn't ring, the screen closes two minutes after its time.

**Are you up?** A full screen, as the alarm has: "52 seconds left, then Work rings again", and a warning icon for the last 10. With a screen reader or
switch access there are 3 minutes, and the text says so. One answer counts for every open check. If another alarm is ringing, the question
waits until that is over. A check missed while the phone was off is asked after the restart, up to 30 minutes late.

**TalkBack.** The time left is spoken at the start, at 30 s and at 10 s. **200 %.** Smaller digits, the button 72 dp. **Turned.** Digits left.
**Changes to `docs/SPEC.md`.** R-402: time, button, and when it closes. R-403: a full screen, 60 s or 3 minutes, and missed checks.

### Registering, first launch, permissions, nap, statistics, settings

A code or text is scanned twice: once to register it, once to prove that it works. The first launch is one screen, and it names the emergency stop
before the first alarm exists. Permissions come in two groups, needed by every alarm and needed by some challenges, and use the
switch's shape: standing is allowed, lying is missing. Nap offers six lengths with 20 minutes picked. Statistics show one column for
each of the last 14 days: a standing bar for getting up, a lying one for an emergency stop, a ring for each snooze. The colour set is picked in the
settings from three cards that each show dark, light and ringing, and the whole page changes at once.

**Registering.** Buttons pinned at the bottom, the camera picture takes what is left, the flashlight is on it.
- "Point at a barcode or QR code. Choose one far from your bed, for example in the kitchen." Then the picture stops: "Use this?" with "Use this"
  and "Scan again". Of several codes it takes the one nearest the middle. Then "Scan it once more", "It works", "Done". Labels are stored line
  by line.
- "This text is too short. Choose a text with at least 4 letters." After 10 s without text: "No text found yet. Reads Latin letters and
  numbers only." Without the camera permission: why it is needed, and "Allow camera".
- TalkBack speaks each message once, and a found code with its kind and last four characters. 200 %: text and picture scroll above the
  buttons. Turned: picture left. `docs/SPEC.md`, R-320 and R-363: a second scan before anything is stored.

**First launch and permissions.** Allowed ones take one line; missing ones open up with their reason and a button that names them.
- The button at the bottom says "Set your first alarm", or "Continue without notifications". Opened from the settings, the title is
  "Permissions and battery" and there is Back instead.
- Camera: "Choose “While using the app”", because "Only this time" is gone by the morning. Battery: "Choose “All apps”, find Ultimate Alarm
  and choose “Don’t optimize”." On Xiaomi, Redmi and POCO also "Show on Lock screen" and "Display pop-up windows while running in the
  background". The last line: "Don't choose Ultimate Alarm in Focus mode, and keep it as an essential app in Extreme Battery Saver."
- Refused for good: the way leads through Android's settings. If a phone lacks a page, the app's own page there opens. What an Android
  version doesn't have isn't shown. After moving to a new phone, the screen comes once if a stored alarm lacks something.
- TalkBack: "Notifications, missing. Shows the ringing alarm.", then "Allow notifications". 200 %: buttons below the text. Turned: one
  column of at most 600 dp. `docs/SPEC.md`, R-130 to R-132: two groups, the steps. R-504: the first screen, and that setting up ends in the
  editor.

**Nap timer.** "Rings at 23:38, with Math", six lengths of at least 92 dp height, "Nap for 20 min": two taps, as today. While one runs: "A nap is
running. Rings at 23:36, in 18 min" with "Cancel nap"; once it has rung, that is gone. TalkBack: "20 minutes, picked, 2 of 6". 200 % and low
windows: the lengths scroll, the button stays. Turned: lengths right.

**Statistics.** The streak with its rule, "Time to stop the alarm", "Average color match", the 14 days with a key and today marked, and the colours
hunted so far with "Target" and "Yours", both outlined. No alarm that day: a dash. Color not found: a crossed-out outline and "not found".
Empty: "Your wake-ups appear here after your first alarm. Tests and naps don't count." TalkBack: "Friday: got up with a challenge, 1 snooze",
one stop for each day. 200 %: the 14 columns stay side by side, everything else goes one below the other. Turned: one column of at most
600 dp. `docs/SPEC.md`, R-502: the time counts from the start of the ring, and is called that.

**Settings.** Colors, Bedtime reminder, Permissions and battery, Test my alarm, "Your alarms as a file", About. Dark or light follows the phone.
- *Bedtime reminder:* "Next reminder: tomorrow at 22:15, for your alarm at 06:30". Only the first alarm between 3:00 and 12:00 counts. If there
  is none, or something is missing, it says so and offers to fix it.
- *Usual bedtime:* "Your list counts down to it while no alarm is on". A switch; on, − and + move the time by 15 minutes, starting at 22:30.
- *File:* "4 alarms saved to …. The file includes your registered texts and codes."; "2 alarms added. 3 were already here. 1 couldn't be read.
  Bedtime reminder updated."; "This file isn't an Ultimate Alarm backup. Choose the file you saved from this app." If an alarm in the file
  has other settings, a sheet asks "Use the file's version?".
- *Test:* "Rings 10 seconds later. Lock your phone first." *About:* "The app has no internet access. Your phone's own backup may include your
  alarms and history.", licences, where to report a problem, the version.
- TalkBack: "Graphite, 2 of 3". 200 %: values below names, the three cards one below the other. Turned: one column of at most 600 dp.
  `docs/SPEC.md`, new: three colour sets, chosen here, kept in device-protected storage (ADR-035). R-500: which alarms count. R-503: alarms
  that differ.

### Outside the app

Notifications and the quick settings tile keep Android's own look. The widget uses the set's colours. The launcher icon and the start
screen are the same for every set: a 0 that has fallen over and a 7 that stands.

| Notification | Title | Text | Button |
|---|---|---|---|
| Ringing | Alarm 06:30 · Work | Tap to open the challenge | |
| Are you up? | Are you up? | Tap within 52 seconds or Work rings again. (it counts down) | I'm up |
| Snoozed | Work is snoozed | Rings again at 06:41 | none: there is no way out without the challenge |
| Gentle wake, with or without sunrise | Gentle wake-up | Work rings at 06:30 | Stop the soft sound |
| Bedtime | Time to wind down | Asleep by 22:30 gives you 8 h before your 06:30 alarm. | |
| Missed | Missed alarm 07:15 · Class | The phone was switched off. Tap for details. | |

Each type has one sentence in Android's settings, for example "Needed to show the alarm. Keep this on.", and gentle wake has its own type.

**Widget.** An alarm icon named "Next alarm", the time, and "Today", "Tomorrow", the weekday within six days, or else the date. At 4 × 2 it carries
the heap; at 2 × 1, and with big text, only time and day. "No alarm" fits on one line. If an alarm can't ring: "Won't ring: permission missing".
The phone's widget list shows an example. **Tile.** "Next alarm, Tomorrow 06:30", "Snoozed, Rings 06:41", "No alarm set", "Won't ring".
**Changes to `docs/SPEC.md`.** R-401: one notification for gentle wake and sunrise. R-501: what widget and tile say.

## Contrast

**The rule (R-207).** At least 4.5 to 1 for text. At least 3 to 1 for large text (from 24 sp, or bold from 19 sp), for icons, charts and every edge
or fill that is the only sign of a control, its state or your progress. The phone's status bar icons count too. Only what can't be used
right now is exempt. What is drawn on a camera picture shows on white and on black. No state is told by colour alone, and a mistake never
looks like the set's own orange, yellow or blue.

**How it was measured.** From the pictures: `tools/contrast.js` photographs each screen with and without its text and compares each letter's colour
with the worst ground behind it, digits and camera pictures included. Each value is the lowest of all states of a screen, in tall and turned
windows, with motion off, without 3D and with 12-hour time; "200 %" is the small phone with the largest text. Values are rounded down. All 263
pictures were measured in all three sets, and nothing is below its limit. To measure again: `node tools/contrast.js values.json`, then
`node tools/spec.js values.json`.

"One version" means that the screen ignores light and dark mode. Not in the table: lines between rows, which are never the only sign of
anything, and buttons that can't be used.

<!-- contrast:start -->
| Screen | Version | What | At least | Daybreak | Graphite | Cobalt |
|---|---|---|---|---|---|---|
| Alarm list | dark | text 62 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| Alarm list | dark | text 36 sp, 800 | 3 | 8.8 | 8.0 | 8.8 |
| Alarm list | dark | text 24 sp, 800 | 3 | 10.7 | 12.6 | 5.8 |
| Alarm list | dark | text 20 sp, 800 | 3 | 10.2 | 12.6 | 8.8 |
| Alarm list | dark | text 16 sp, 500 | 4.5 | 8.8 | 8.0 | 8.8 |
| Alarm list | dark | text 16 sp, 700 | 4.5 | 8.8 | 8.0 | 8.8 |
| Alarm list | dark | text 16 sp, 800 | 4.5 | 8.8 | 8.0 | 5.8 |
| Alarm list | dark | text 14 sp, 600 | 4.5 | 16.7 | 16.3 | 16.7 |
| Alarm list | dark | buttons | 3 | 5.0 | 5.0 | 4.7 |
| Alarm list | dark | icons | 3 | 7.4 | 7.4 | 5.8 |
| Alarm list | dark | problem card | 3 | 7.4 | 7.4 | 8.3 |
| Alarm list | dark | status bar icons | 3 | 16.7 | 16.3 | 16.7 |
| Alarm list | dark | switches | 3 | 4.3 | 4.1 | 4.1 |
| Alarm list | dark | 200 %: icons, edges and fills | 3 | 10.2 | 12.6 | 5.6 |
| Alarm list | dark | 200 %: large text | 3 | 10.7 | 12.6 | 5.8 |
| Alarm list | dark | 200 %: text | 4.5 | 16.7 | 16.3 | 16.7 |
| Alarm list | light | text 62 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Alarm list | light | text 36 sp, 800 | 3 | 6.2 | 6.4 | 6.6 |
| Alarm list | light | text 26 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Alarm list | light | text 24 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Alarm list | light | text 20 sp, 800 | 3 | 5.7 | 14.5 | 6.2 |
| Alarm list | light | text 16 sp, 500 | 4.5 | 6.2 | 6.4 | 6.6 |
| Alarm list | light | text 16 sp, 700 | 4.5 | 6.2 | 6.4 | 6.6 |
| Alarm list | light | text 16 sp, 800 | 4.5 | 5.7 | 5.8 | 6.2 |
| Alarm list | light | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| Alarm list | light | buttons | 3 | 4.1 | 3.9 | 4.1 |
| Alarm list | light | icons | 3 | 5.7 | 5.8 | 6.2 |
| Alarm list | light | problem card | 3 | 4.1 | 3.9 | 4.1 |
| Alarm list | light | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| Alarm list | light | switches | 3 | 3.1 | 3.4 | 3.5 |
| Alarm list | light | 200 %: icons, edges and fills | 3 | 3.1 | 3.4 | 3.5 |
| Alarm list | light | 200 %: large text | 3 | 5.7 | 6.4 | 6.2 |
| Alarm list | light | 200 %: text | 4.5 | 6.2 | 6.4 | 6.6 |
| Editor | dark | text 36 sp, 800 | 3 | 12.8 | 12.7 | 13.4 |
| Editor | dark | text 24 sp, 800 | 3 | 10.7 | 12.6 | 5.8 |
| Editor | dark | text 20 sp, 400 | 4.5 | 7.8 | 7.8 | 7.8 |
| Editor | dark | text 20 sp, 800 | 3 | 10.2 | 12.6 | 5.8 |
| Editor | dark | text 16 sp, 500 | 4.5 | 8.8 | 8.0 | 8.8 |
| Editor | dark | text 16 sp, 700 | 4.5 | 16.7 | 16.3 | 16.7 |
| Editor | dark | text 16 sp, 800 | 4.5 | 10.2 | 12.6 | 5.8 |
| Editor | dark | text 14 sp, 600 | 4.5 | 16.7 | 16.3 | 16.7 |
| Editor | dark | buttons | 3 | 5.0 | 5.0 | 4.7 |
| Editor | dark | days of the week | 3 | 5.0 | 5.0 | 4.7 |
| Editor | dark | fields | 3 | 5.0 | 5.0 | 4.7 |
| Editor | dark | icons | 3 | 7.4 | 7.4 | 8.3 |
| Editor | dark | segments | 3 | 5.0 | 5.0 | 4.7 |
| Editor | dark | status bar icons | 3 | 16.7 | 16.3 | 16.7 |
| Editor | dark | switches | 3 | 4.3 | 4.1 | 4.1 |
| Editor | dark | 200 %: icons, edges and fills | 3 | 5.0 | 5.0 | 4.7 |
| Editor | dark | 200 %: large text | 3 | 10.2 | 12.6 | 5.8 |
| Editor | dark | 200 %: text | 4.5 | 8.8 | 8.0 | 5.8 |
| Editor | light | text 36 sp, 800 | 3 | 13.8 | 14.9 | 15.3 |
| Editor | light | text 24 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Editor | light | text 20 sp, 400 | 4.5 | 16.4 | 16.4 | 16.4 |
| Editor | light | text 20 sp, 800 | 3 | 5.7 | 14.5 | 6.2 |
| Editor | light | text 16 sp, 500 | 4.5 | 6.2 | 6.4 | 6.6 |
| Editor | light | text 16 sp, 700 | 4.5 | 12.1 | 14.5 | 14.2 |
| Editor | light | text 16 sp, 800 | 4.5 | 5.7 | 5.8 | 6.2 |
| Editor | light | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| Editor | light | buttons | 3 | 4.1 | 3.9 | 4.1 |
| Editor | light | days of the week | 3 | 4.1 | 3.9 | 4.1 |
| Editor | light | fields | 3 | 4.1 | 3.9 | 4.1 |
| Editor | light | icons | 3 | 5.7 | 5.8 | 6.2 |
| Editor | light | segments | 3 | 4.1 | 3.9 | 4.1 |
| Editor | light | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| Editor | light | switches | 3 | 3.1 | 3.4 | 3.5 |
| Editor | light | 200 %: icons, edges and fills | 3 | 4.1 | 3.9 | 4.1 |
| Editor | light | 200 %: large text | 3 | 5.7 | 5.8 | 6.2 |
| Editor | light | 200 %: text | 4.5 | 6.2 | 6.4 | 6.6 |
| Registering | dark | text 24 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| Registering | dark | text 20 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| Registering | dark | text 16 sp, 700 | 4.5 | 16.7 | 16.3 | 16.7 |
| Registering | dark | text 14 sp, 600 | 4.5 | 16.7 | 16.3 | 16.7 |
| Registering | dark | frames around what was read | 3 | 21.0 | 21.0 | 21.0 |
| Registering | dark | icons | 3 | 16.7 | 16.3 | 16.7 |
| Registering | dark | status bar icons | 3 | 16.7 | 16.3 | 16.7 |
| Registering | light | text 24 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Registering | light | text 20 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Registering | light | text 16 sp, 700 | 4.5 | 12.1 | 14.5 | 14.2 |
| Registering | light | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| Registering | light | buttons | 3 | 4.1 | 3.9 | 4.1 |
| Registering | light | frames around what was read | 3 | 21.0 | 21.0 | 21.0 |
| Registering | light | icons | 3 | 12.1 | 14.5 | 14.2 |
| Registering | light | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| Registering | light | tick on what fits | 3 | 17.0 | 17.0 | 17.0 |
| Registering | light | 200 %: icons, edges and fills | 3 | 4.1 | 3.9 | 4.1 |
| Registering | light | 200 %: large text | 3 | 12.1 | 14.5 | 14.2 |
| Registering | light | 200 %: text | 4.5 | 12.1 | 14.5 | 14.2 |
| First launch | dark | text 50 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| First launch | dark | text 24 sp, 800 | 3 | 10.7 | 12.6 | 5.8 |
| First launch | dark | text 16 sp, 700 | 4.5 | 16.7 | 16.3 | 16.7 |
| First launch | dark | text 16 sp, 800 | 4.5 | 16.7 | 16.3 | 16.7 |
| First launch | dark | text 14 sp, 600 | 4.5 | 16.7 | 16.3 | 16.7 |
| First launch | dark | buttons | 3 | 10.2 | 12.6 | 5.6 |
| First launch | dark | status bar icons | 3 | 16.7 | 16.3 | 16.7 |
| First launch | light | text 50 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| First launch | light | text 24 sp, 800 | 3 | 13.8 | 16.3 | 15.3 |
| First launch | light | text 20 sp, 800 | 3 | 13.8 | 16.3 | 15.3 |
| First launch | light | text 16 sp, 700 | 4.5 | 12.1 | 14.5 | 14.2 |
| First launch | light | text 16 sp, 800 | 4.5 | 12.1 | 14.5 | 14.2 |
| First launch | light | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| First launch | light | buttons | 3 | 11.3 | 14.5 | 14.2 |
| First launch | light | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| First launch | light | 200 %: icons, edges and fills | 3 | 11.3 | 14.5 | 14.2 |
| First launch | light | 200 %: large text | 3 | 12.1 | 14.5 | 14.2 |
| First launch | light | 200 %: text | 4.5 | 12.1 | 14.5 | 14.2 |
| Permissions | dark | text 24 sp, 800 | 3 | 10.7 | 12.6 | 5.8 |
| Permissions | dark | text 20 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| Permissions | dark | text 16 sp, 500 | 4.5 | 7.4 | 7.4 | 8.3 |
| Permissions | dark | text 16 sp, 700 | 4.5 | 16.7 | 16.3 | 16.7 |
| Permissions | dark | text 16 sp, 800 | 4.5 | 10.2 | 12.6 | 5.8 |
| Permissions | dark | text 14 sp, 600 | 4.5 | 16.7 | 16.3 | 16.7 |
| Permissions | dark | allowed or missing | 3 | 7.4 | 7.4 | 5.6 |
| Permissions | dark | buttons | 3 | 10.2 | 12.6 | 5.6 |
| Permissions | dark | icons | 3 | 16.7 | 16.3 | 16.7 |
| Permissions | dark | status bar icons | 3 | 16.7 | 16.3 | 16.7 |
| Permissions | light | text 24 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Permissions | light | text 20 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Permissions | light | text 16 sp, 500 | 4.5 | 5.9 | 5.8 | 6.2 |
| Permissions | light | text 16 sp, 700 | 4.5 | 12.1 | 14.5 | 14.2 |
| Permissions | light | text 16 sp, 800 | 4.5 | 5.7 | 14.5 | 6.2 |
| Permissions | light | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| Permissions | light | allowed or missing | 3 | 3.9 | 5.8 | 4.6 |
| Permissions | light | buttons | 3 | 4.1 | 3.9 | 4.1 |
| Permissions | light | icons | 3 | 12.1 | 14.5 | 14.2 |
| Permissions | light | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| Permissions | light | 200 %: icons, edges and fills | 3 | 3.9 | 3.9 | 4.1 |
| Permissions | light | 200 %: large text | 3 | 5.7 | 14.5 | 6.2 |
| Permissions | light | 200 %: text | 4.5 | 6.2 | 6.4 | 6.6 |
| Nap timer | dark | text 36 sp, 800 | 3 | 10.7 | 12.6 | 5.8 |
| Nap timer | dark | text 24 sp, 800 | 3 | 10.7 | 12.6 | 5.8 |
| Nap timer | dark | text 20 sp, 800 | 3 | 10.2 | 12.6 | 5.8 |
| Nap timer | dark | text 16 sp, 500 | 4.5 | 10.7 | 12.6 | 5.8 |
| Nap timer | dark | text 14 sp, 600 | 4.5 | 16.7 | 16.3 | 16.7 |
| Nap timer | dark | buttons | 3 | 10.2 | 12.6 | 5.6 |
| Nap timer | dark | icons | 3 | 16.7 | 16.3 | 16.7 |
| Nap timer | dark | lengths | 3 | 5.0 | 5.0 | 4.7 |
| Nap timer | dark | status bar icons | 3 | 16.7 | 16.3 | 16.7 |
| Nap timer | light | text 36 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Nap timer | light | text 24 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Nap timer | light | text 20 sp, 800 | 3 | 5.7 | 14.5 | 6.2 |
| Nap timer | light | text 16 sp, 500 | 4.5 | 12.1 | 14.5 | 14.2 |
| Nap timer | light | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| Nap timer | light | buttons | 3 | 4.1 | 3.9 | 4.1 |
| Nap timer | light | icons | 3 | 12.1 | 14.5 | 14.2 |
| Nap timer | light | lengths | 3 | 4.1 | 3.9 | 4.1 |
| Nap timer | light | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| Nap timer | light | 200 %: icons, edges and fills | 3 | 4.1 | 3.9 | 4.1 |
| Nap timer | light | 200 %: large text | 3 | 5.7 | 14.5 | 6.2 |
| Nap timer | light | 200 %: text | 4.5 | 12.1 | 14.5 | 14.2 |
| Statistics | dark | text 36 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| Statistics | dark | text 24 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| Statistics | dark | text 20 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| Statistics | dark | text 16 sp, 500 | 4.5 | 8.8 | 8.0 | 8.8 |
| Statistics | dark | text 16 sp, 700 | 4.5 | 16.7 | 16.3 | 16.7 |
| Statistics | dark | text 16 sp, 800 | 4.5 | 10.7 | 12.6 | 5.8 |
| Statistics | dark | text 14 sp, 600 | 4.5 | 16.7 | 16.3 | 16.7 |
| Statistics | dark | chart | 3 | 5.0 | 5.0 | 4.7 |
| Statistics | dark | color samples | 3 | 5.0 | 5.0 | 4.7 |
| Statistics | dark | icons | 3 | 16.7 | 16.3 | 16.7 |
| Statistics | dark | status bar icons | 3 | 16.7 | 16.3 | 16.7 |
| Statistics | dark | 200 %: icons, edges and fills | 3 | 5.0 | 5.0 | 4.7 |
| Statistics | dark | 200 %: large text | 3 | 16.7 | 16.3 | 16.7 |
| Statistics | dark | 200 %: text | 4.5 | 8.8 | 8.0 | 5.8 |
| Statistics | light | text 36 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Statistics | light | text 24 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Statistics | light | text 20 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Statistics | light | text 16 sp, 500 | 4.5 | 6.2 | 6.4 | 6.6 |
| Statistics | light | text 16 sp, 700 | 4.5 | 12.1 | 14.5 | 14.2 |
| Statistics | light | text 16 sp, 800 | 4.5 | 12.1 | 14.5 | 14.2 |
| Statistics | light | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| Statistics | light | chart | 3 | 3.9 | 3.9 | 4.1 |
| Statistics | light | color samples | 3 | 4.1 | 3.9 | 4.1 |
| Statistics | light | icons | 3 | 12.1 | 14.5 | 14.2 |
| Statistics | light | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| Statistics | light | 200 %: icons, edges and fills | 3 | 12.1 | 14.5 | 14.2 |
| Statistics | light | 200 %: large text | 3 | 12.1 | 14.5 | 14.2 |
| Statistics | light | 200 %: text | 4.5 | 6.2 | 6.4 | 6.6 |
| Settings | dark | text 24 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| Settings | dark | text 20 sp, 800 | 3 | 16.7 | 16.3 | 16.7 |
| Settings | dark | text 16 sp, 500 | 4.5 | 8.8 | 8.0 | 8.8 |
| Settings | dark | text 16 sp, 800 | 4.5 | 16.7 | 16.3 | 16.7 |
| Settings | dark | text 14 sp, 600 | 4.5 | 16.7 | 16.3 | 16.7 |
| Settings | dark | icons | 3 | 10.2 | 12.6 | 8.8 |
| Settings | dark | set cards | 3 | 14.3 | 13.9 | 14.4 |
| Settings | dark | status bar icons | 3 | 16.7 | 16.3 | 16.7 |
| Settings | dark | switches | 3 | 4.3 | 4.1 | 4.1 |
| Settings | light | text 24 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Settings | light | text 20 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| Settings | light | text 16 sp, 500 | 4.5 | 6.2 | 6.4 | 6.6 |
| Settings | light | text 16 sp, 800 | 4.5 | 5.7 | 5.8 | 6.2 |
| Settings | light | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| Settings | light | icons | 3 | 5.7 | 5.8 | 6.2 |
| Settings | light | set cards | 3 | 4.3 | 3.9 | 4.1 |
| Settings | light | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| Settings | light | switches | 3 | 3.1 | 3.4 | 3.5 |
| Settings | light | 200 %: icons, edges and fills | 3 | 3.9 | 3.9 | 4.1 |
| Settings | light | 200 %: large text | 3 | 5.7 | 14.5 | 6.2 |
| Settings | light | 200 %: text | 4.5 | 6.2 | 6.4 | 6.6 |
| Color Hunt | dark | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Color Hunt | dark | text 24 sp, 800 | 3 | 10.7 | 10.7 | 10.7 |
| Color Hunt | dark | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Color Hunt | dark | text 16 sp, 500 | 4.5 | 6.5 | 6.5 | 6.5 |
| Color Hunt | dark | text 16 sp, 700 | 4.5 | 10.7 | 10.7 | 10.7 |
| Color Hunt | dark | text 16 sp, 800 | 4.5 | 10.7 | 10.7 | 10.7 |
| Color Hunt | dark | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Color Hunt | dark | aiming square | 3 | 21.0 | 21.0 | 21.0 |
| Color Hunt | dark | buttons | 3 | 4.6 | 4.6 | 4.6 |
| Color Hunt | dark | icons | 3 | 17.0 | 17.0 | 17.0 |
| Color Hunt | dark | scales and their marks | 3 | 10.7 | 10.7 | 10.7 |
| Color Hunt | dark | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Color Hunt | dark | target and camera color | 3 | 10.7 | 10.7 | 10.7 |
| Color Hunt | dark | two ways out | 3 | 4.6 | 4.6 | 4.6 |
| Color Hunt | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Color Hunt | one version | text 24 sp, 800 | 3 | 10.7 | 10.7 | 10.7 |
| Color Hunt | one version | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Color Hunt | one version | text 16 sp, 500 | 4.5 | 6.5 | 6.5 | 6.5 |
| Color Hunt | one version | text 16 sp, 700 | 4.5 | 10.7 | 10.7 | 10.7 |
| Color Hunt | one version | text 16 sp, 800 | 4.5 | 10.7 | 10.7 | 10.7 |
| Color Hunt | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Color Hunt | one version | aiming square | 3 | 21.0 | 21.0 | 21.0 |
| Color Hunt | one version | buttons | 3 | 17.0 | 17.0 | 17.0 |
| Color Hunt | one version | icons | 3 | 10.7 | 10.7 | 10.7 |
| Color Hunt | one version | scales and their marks | 3 | 10.7 | 10.7 | 10.7 |
| Color Hunt | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Color Hunt | one version | target and camera color | 3 | 10.7 | 10.7 | 10.7 |
| Color Hunt | one version | two ways out | 3 | 4.6 | 4.6 | 4.6 |
| Color Hunt | one version | 200 %: icons, edges and fills | 3 | 4.6 | 4.6 | 4.6 |
| Color Hunt | one version | 200 %: large text | 3 | 7.9 | 10.7 | 5.6 |
| Color Hunt | one version | 200 %: text | 4.5 | 7.9 | 10.7 | 5.6 |
| Chain | one version | text 50 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Chain | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Chain | one version | text 24 sp, 800 | 3 | 10.7 | 10.7 | 10.7 |
| Chain | one version | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Chain | one version | text 16 sp, 500 | 4.5 | 6.5 | 6.5 | 5.6 |
| Chain | one version | text 16 sp, 700 | 4.5 | 7.9 | 10.7 | 5.6 |
| Chain | one version | text 16 sp, 800 | 4.5 | 7.9 | 10.7 | 5.6 |
| Chain | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Chain | one version | aiming square | 3 | 21.0 | 21.0 | 21.0 |
| Chain | one version | buttons | 3 | 17.0 | 17.0 | 17.0 |
| Chain | one version | chain | 3 | 7.9 | 12.6 | 5.6 |
| Chain | one version | icons | 3 | 10.7 | 10.7 | 10.7 |
| Chain | one version | place for the answer | 3 | 7.9 | 12.6 | 5.6 |
| Chain | one version | scales and their marks | 3 | 10.7 | 10.7 | 10.7 |
| Chain | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Chain | one version | target and camera color | 3 | 10.7 | 10.7 | 10.7 |
| Chain | one version | two ways out | 3 | 4.6 | 4.6 | 4.6 |
| Activity | one version | text 200 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | text 164 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | text 120 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | text 84 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | text 24 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | text 16 sp, 500 | 4.5 | 7.9 | 12.6 | 5.6 |
| Activity | one version | text 16 sp, 800 | 4.5 | 7.9 | 12.6 | 5.6 |
| Activity | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Activity | one version | buttons | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | icons | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | progress | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | two ways out | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | 200 %: icons, edges and fills | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | 200 %: large text | 3 | 7.9 | 12.6 | 5.6 |
| Activity | one version | 200 %: text | 4.5 | 7.9 | 12.6 | 5.6 |
| Shake | one version | text 200 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | text 120 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | text 24 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | text 16 sp, 500 | 4.5 | 7.9 | 12.6 | 5.6 |
| Shake | one version | text 16 sp, 800 | 4.5 | 7.9 | 12.6 | 5.6 |
| Shake | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Shake | one version | icons | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | progress | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | scales and their marks | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | two ways out | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | 200 %: icons, edges and fills | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | 200 %: large text | 3 | 7.9 | 12.6 | 5.6 |
| Shake | one version | 200 %: text | 4.5 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 3.2 |
| Type a phrase | one version | text 24 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | text 20 sp, 400 | 4.5 | 7.8 | 7.8 | 7.8 |
| Type a phrase | one version | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | text 16 sp, 500 | 4.5 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | text 16 sp, 800 | 4.5 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | icons | 3 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | quieter for how long | 3 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | two ways out | 3 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | 200 %: icons, edges and fills | 3 | 7.9 | 12.6 | 5.6 |
| Type a phrase | one version | 200 %: large text | 3 | 7.9 | 12.6 | 3.2 |
| Type a phrase | one version | 200 %: text | 4.5 | 7.8 | 7.8 | 5.6 |
| Memory | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Memory | one version | text 24 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Memory | one version | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Memory | one version | text 16 sp, 500 | 4.5 | 7.9 | 12.6 | 5.6 |
| Memory | one version | text 16 sp, 800 | 4.5 | 7.9 | 12.6 | 5.6 |
| Memory | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Memory | one version | buttons | 3 | 7.9 | 12.6 | 5.6 |
| Memory | one version | icons | 3 | 7.9 | 12.6 | 5.6 |
| Memory | one version | quieter for how long | 3 | 7.9 | 12.6 | 5.6 |
| Memory | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Memory | one version | tiles | 3 | 6.7 | 11.5 | 3.0 |
| Memory | one version | two ways out | 3 | 7.9 | 12.6 | 5.6 |
| Memory | one version | 200 %: icons, edges and fills | 3 | 6.7 | 11.5 | 3.0 |
| Memory | one version | 200 %: large text | 3 | 7.9 | 12.6 | 5.6 |
| Memory | one version | 200 %: text | 4.5 | 7.9 | 12.6 | 5.6 |
| Scan text, QR / barcode | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Scan text, QR / barcode | one version | text 24 sp, 800 | 3 | 10.7 | 10.7 | 10.7 |
| Scan text, QR / barcode | one version | text 20 sp, 800 | 3 | 7.9 | 10.7 | 5.6 |
| Scan text, QR / barcode | one version | text 16 sp, 500 | 4.5 | 10.7 | 10.7 | 10.7 |
| Scan text, QR / barcode | one version | text 16 sp, 700 | 4.5 | 10.7 | 10.7 | 10.7 |
| Scan text, QR / barcode | one version | text 16 sp, 800 | 4.5 | 10.7 | 10.7 | 10.7 |
| Scan text, QR / barcode | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Scan text, QR / barcode | one version | buttons | 3 | 4.6 | 4.6 | 4.6 |
| Scan text, QR / barcode | one version | frames around what was read | 3 | 21.0 | 21.0 | 21.0 |
| Scan text, QR / barcode | one version | icons | 3 | 10.7 | 10.7 | 10.7 |
| Scan text, QR / barcode | one version | scales and their marks | 3 | 10.7 | 10.7 | 10.7 |
| Scan text, QR / barcode | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Scan text, QR / barcode | one version | tick on what fits | 3 | 17.0 | 17.0 | 17.0 |
| Scan text, QR / barcode | one version | two ways out | 3 | 4.6 | 4.6 | 4.6 |
| Scan text, QR / barcode | one version | 200 %: icons, edges and fills | 3 | 4.6 | 4.6 | 4.6 |
| Scan text, QR / barcode | one version | 200 %: large text | 3 | 7.9 | 10.7 | 5.6 |
| Scan text, QR / barcode | one version | 200 %: text | 4.5 | 7.9 | 10.7 | 5.6 |
| Emergency stop | one version | text 50 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | text 24 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | text 16 sp, 500 | 4.5 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | text 16 sp, 800 | 4.5 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | buttons | 3 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | icons | 3 | 13.8 | 14.9 | 15.3 |
| Emergency stop | one version | place for the answer | 3 | 6.7 | 11.5 | 3.0 |
| Emergency stop | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | two ways out | 3 | 7.9 | 12.6 | 5.6 |
| Emergency stop | one version | 200 %: icons, edges and fills | 3 | 7.3 | 7.3 | 5.6 |
| Emergency stop | one version | 200 %: large text | 3 | 7.9 | 12.6 | 4.9 |
| Emergency stop | one version | 200 %: text | 4.5 | 7.9 | 12.6 | 5.6 |
| Math | one version | text 50 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Math | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Math | one version | text 24 sp, 800 | 3 | 7.3 | 7.3 | 8.1 |
| Math | one version | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Math | one version | text 16 sp, 500 | 4.5 | 7.9 | 12.6 | 5.6 |
| Math | one version | text 16 sp, 700 | 4.5 | 7.9 | 12.6 | 5.6 |
| Math | one version | text 16 sp, 800 | 4.5 | 7.9 | 12.6 | 5.6 |
| Math | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Math | one version | buttons | 3 | 6.7 | 11.5 | 3.0 |
| Math | one version | chain | 3 | 7.9 | 12.6 | 5.6 |
| Math | one version | icons | 3 | 7.9 | 12.6 | 5.6 |
| Math | one version | place for the answer | 3 | 6.7 | 11.5 | 3.0 |
| Math | one version | quieter for how long | 3 | 7.9 | 12.6 | 5.6 |
| Math | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Math | one version | two ways out | 3 | 7.9 | 12.6 | 5.6 |
| Math | one version | 200 %: icons, edges and fills | 3 | 6.7 | 11.5 | 3.0 |
| Math | one version | 200 %: large text | 3 | 7.9 | 12.6 | 5.6 |
| Math | one version | 200 %: text | 4.5 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | text 50 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | text 36 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | text 24 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | text 20 sp, 800 | 3 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | text 16 sp, 500 | 4.5 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | text 16 sp, 700 | 4.5 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | text 16 sp, 800 | 4.5 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | text 14 sp, 600 | 4.5 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | icons | 3 | 9.8 | 14.2 | 7.4 |
| Ringing, other moments | one version | place for the answer | 3 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | status bar icons | 3 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | two ways out | 3 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | 200 %: icons, edges and fills | 3 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | 200 %: large text | 3 | 7.9 | 12.6 | 5.6 |
| Ringing, other moments | one version | 200 %: text | 4.5 | 7.9 | 12.6 | 5.6 |
| When it’s over | one version | text 78 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| When it’s over | one version | text 62 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| When it’s over | one version | text 50 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| When it’s over | one version | text 24 sp, 800 | 3 | 10.7 | 12.6 | 5.8 |
| When it’s over | one version | text 20 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| When it’s over | one version | text 16 sp, 700 | 4.5 | 12.1 | 14.5 | 14.2 |
| When it’s over | one version | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| When it’s over | one version | buttons | 3 | 4.1 | 3.9 | 4.1 |
| When it’s over | one version | icons | 3 | 12.1 | 14.5 | 14.2 |
| When it’s over | one version | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| When it’s over | one version | 200 %: icons, edges and fills | 3 | 4.1 | 3.9 | 4.1 |
| When it’s over | one version | 200 %: large text | 3 | 10.7 | 12.6 | 5.8 |
| When it’s over | one version | 200 %: text | 4.5 | 12.1 | 14.5 | 14.2 |
| Sunrise | one version | text 78 sp, 800 | 3 | 4.7 | 4.7 | 4.7 |
| Sunrise | one version | text 24 sp, 800 | 3 | 4.7 | 4.7 | 4.7 |
| Sunrise | one version | text 20 sp, 800 | 3 | 4.7 | 4.7 | 4.7 |
| Sunrise | one version | buttons | 3 | 4.7 | 4.7 | 4.7 |
| Sunrise | one version | 200 %: icons, edges and fills | 3 | 4.7 | 4.7 | 4.7 |
| Sunrise | one version | 200 %: large text | 3 | 4.7 | 4.7 | 4.7 |
| “Are you up?” | one version | text 62 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| “Are you up?” | one version | text 36 sp, 800 | 3 | 13.8 | 16.3 | 15.3 |
| “Are you up?” | one version | text 20 sp, 800 | 3 | 12.1 | 14.5 | 14.2 |
| “Are you up?” | one version | text 14 sp, 600 | 4.5 | 12.1 | 14.5 | 14.2 |
| “Are you up?” | one version | buttons | 3 | 11.3 | 14.5 | 14.2 |
| “Are you up?” | one version | icons | 3 | 12.1 | 14.5 | 14.2 |
| “Are you up?” | one version | status bar icons | 3 | 12.1 | 14.5 | 14.2 |
| “Are you up?” | one version | 200 %: icons, edges and fills | 3 | 11.3 | 14.5 | 14.2 |
| “Are you up?” | one version | 200 %: large text | 3 | 12.1 | 14.5 | 14.2 |
| “Are you up?” | one version | 200 %: text | 4.5 | 12.1 | 14.5 | 14.2 |
| Notifications | dark | text 16 sp, 500 | 4.5 | 13.7 | 13.7 | 13.7 |
| Notifications | dark | text 14 sp, 400 | 4.5 | 8.2 | 8.2 | 8.2 |
| Notifications | dark | text 14 sp, 500 | 4.5 | 9.6 | 9.6 | 9.6 |
| Notifications | dark | text 14 sp, 600 | 4.5 | 16.3 | 16.3 | 16.3 |
| Notifications | dark | text 12 sp, 400 | 4.5 | 8.2 | 8.2 | 8.2 |
| Notifications | dark | status bar icons | 3 | 16.3 | 16.3 | 16.3 |
| Notifications | light | text 16 sp, 500 | 4.5 | 16.2 | 16.2 | 16.2 |
| Notifications | light | text 14 sp, 400 | 4.5 | 7.9 | 7.9 | 7.9 |
| Notifications | light | text 14 sp, 500 | 4.5 | 8.8 | 8.8 | 8.8 |
| Notifications | light | text 14 sp, 600 | 4.5 | 13.1 | 13.1 | 13.1 |
| Notifications | light | text 12 sp, 400 | 4.5 | 7.9 | 7.9 | 7.9 |
| Notifications | light | status bar icons | 3 | 13.1 | 13.1 | 13.1 |
| Notifications | one version | text 16 sp, 500 | 4.5 | 16.2 | 16.2 | 16.2 |
| Notifications | one version | text 14 sp, 400 | 4.5 | 7.9 | 7.9 | 7.9 |
| Notifications | one version | text 14 sp, 600 | 4.5 | 14.5 | 14.5 | 14.5 |
| Notifications | one version | text 12 sp, 400 | 4.5 | 7.9 | 7.9 | 7.9 |
| Notifications | one version | status bar icons | 3 | 14.4 | 14.4 | 14.4 |
| Widget | dark | text 50 sp, 700 | 3 | 16.7 | 16.3 | 16.7 |
| Widget | dark | text 40 sp, 700 | 3 | 16.7 | 16.3 | 16.7 |
| Widget | dark | text 40 sp, 900 | 3 | 16.7 | 16.3 | 16.7 |
| Widget | dark | text 16 sp, 500 | 4.5 | 16.7 | 16.3 | 16.7 |
| Widget | dark | text 14 sp, 500 | 4.5 | 11.2 | 11.2 | 11.2 |
| Widget | dark | text 14 sp, 600 | 4.5 | 11.2 | 11.2 | 11.2 |
| Widget | dark | icons | 3 | 10.2 | 12.6 | 8.8 |
| Widget | dark | status bar icons | 3 | 11.2 | 11.2 | 11.2 |
| Widget | light | text 50 sp, 700 | 3 | 12.1 | 14.5 | 14.2 |
| Widget | light | text 40 sp, 700 | 3 | 12.1 | 14.5 | 14.2 |
| Widget | light | text 40 sp, 900 | 3 | 12.1 | 14.5 | 14.2 |
| Widget | light | text 16 sp, 500 | 4.5 | 12.1 | 14.5 | 14.2 |
| Widget | light | text 14 sp, 500 | 4.5 | 7.4 | 7.4 | 7.4 |
| Widget | light | text 14 sp, 600 | 4.5 | 7.4 | 7.4 | 7.4 |
| Widget | light | icons | 3 | 5.7 | 14.5 | 6.2 |
| Widget | light | status bar icons | 3 | 7.4 | 7.4 | 7.4 |
| Widget | light | 200 %: icons, edges and fills | 3 | 7.4 | 7.4 | 7.4 |
| Widget | light | 200 %: large text | 3 | 12.1 | 14.5 | 14.2 |
| Widget | light | 200 %: text | 4.5 | 7.4 | 7.4 | 7.4 |
| Widget | one version | text 24 sp, 700 | 3 | 12.1 | 14.5 | 14.2 |
| Widget | one version | text 18 sp, 500 | 4.5 | 12.1 | 14.5 | 14.2 |
| Widget | one version | text 16 sp, 700 | 4.5 | 12.1 | 14.5 | 14.2 |
| Widget | one version | text 14 sp, 500 | 4.5 | 7.4 | 7.4 | 7.4 |
| Widget | one version | text 14 sp, 600 | 4.5 | 7.4 | 7.4 | 7.4 |
| Widget | one version | icons | 3 | 5.7 | 14.5 | 6.2 |
| Widget | one version | status bar icons | 3 | 7.4 | 7.4 | 7.4 |
| Quick settings tile | one version | text 15 sp, 500 | 4.5 | 10.1 | 10.1 | 10.1 |
| Quick settings tile | one version | text 14 sp, 400 | 4.5 | 10.1 | 10.1 | 10.1 |
| Quick settings tile | one version | text 14 sp, 600 | 4.5 | 16.3 | 16.3 | 16.3 |
| Quick settings tile | one version | icons | 3 | 10.1 | 10.1 | 10.1 |
| Quick settings tile | one version | status bar icons | 3 | 16.3 | 16.3 | 16.3 |
| Launcher icon (captions) | one version | text 14 sp, 500 | 4.5 | 10.6 | 10.6 | 10.6 |
| Start screen | dark | text 14 sp, 600 | 4.5 | 15.5 | 15.5 | 15.5 |
| Start screen | dark | status bar icons | 3 | 15.5 | 15.5 | 15.5 |
| Start screen | light | text 14 sp, 600 | 4.5 | 12.9 | 12.9 | 12.9 |
| Start screen | light | status bar icons | 3 | 12.9 | 12.9 | 12.9 |
<!-- contrast:end -->

## Findings

What the design does about [the review](../review/findings.md). `tools/spec.js` writes this part from `answers.txt` and stops if an
answer belongs to no open finding.

<!-- findings:start -->
310 findings are decided "do" and still open. 242 of them change what someone sees, hears or does; each stands once, under the screen where it shows.

**Alarm list**

| Finding | Answer |
|---|---|
| E-01 | A snoozed alarm says so, and switching it off, changing or deleting it asks for the challenge first |
| E-05 | Problem card "You won't hear your alarms" |
| E-06 | Problem card "Alarms may stay silent" |
| E-12 | Problem card for a paused app or Focus mode; the last line of Permissions |
| E-17 | Problem card "Alarm volume is very low" |
| E-19 | Problem card for the type "Ringing alarm"; "Missing" in Permissions |
| E-42 | "Won't ring" in the alarm's line, in the widget and in the tile; the question at the first save |
| E-58 | Card "Work was cut off at 06:34", or the ring comes back |
| A-12 | Empty ground while loading; "No alarm yet" only when that is known |
| U-03 | Delete is no longer on the list; "Skip next" and "Don't skip" share one place |
| U-04 | "Alarm 07:15 deleted" with "Undo", 10 s |
| U-16 | One button, "Set your first alarm", on the empty list and at the end of setting up |
| U-17 | The card is checked again each time the app comes to the front |
| U-19 | The sentence under the time in the editor; the snack after saving |
| U-20 | Card for a running nap, also counted in "Next" |
| U-21 | Every time follows the phone's 12- or 24-hour setting (section Time) |
| U-22 | The line "Next: tomorrow, in 7 h 12 min" or "No alarm is on" |
| U-35 | The card stays above the list and has a filled button; the question at the first save |
| U-36 | Each problem has its own heading and sentence |
| U-45 | "Snoozed until 07:10" under the time, "Work rings again in 4 min" on top |
| U-54 | The switch says "Alarm at 06:30, Work, on"; "Off" and "Skips tomorrow" can be seen as well |
| U-63 | Skip and delete name their alarm and are actions of the row |
| U-98 | "Used Math this morning" in the alarm's line; the note while ringing in plain words |
| U-100 | "Test my alarm" is there until the first success, then in the settings |
| U-110 | While the permission is missing the card comes before the test, and the alarm's line says "Won't ring" |
| U-120 | The whole card is as wide as the page and has a real button |
| U-147 | Delete and skip are on different screens |
| V-03 | Off: quiet text and a lying bar; skipped and snoozed: words under the time |
| V-25 | The + stands in a bar below the list and covers nothing |

**Editor**

| Finding | Answer |
|---|---|
| E-41 | "Saving didn't work. Try again.", and everything stays |
| E-54 | The permission is asked for when an alarm is saved or switched on |
| A-16 | The editor closes and the list says "This alarm no longer exists" |
| U-01 | Back and Save react once; the page that leaves takes no more taps |
| U-02 | Save is an outline, and the line above it says what is missing |
| U-09 | Everything entered stays when the phone is turned |
| U-14 | The whole row is the switch and carries its name |
| U-18 | A new alarm has no days and says "Rings once, tomorrow at 07:00" |
| U-28 | "Color Hunt needs the camera." with "Allow camera"; "No camera allowed" in the list |
| U-29 | The sheet "Choose a challenge": icon, name and one sentence for each |
| U-41 | No keyboard at the start, own number keys, Save pinned at the bottom |
| U-42 | A wrong time can't be typed |
| U-43 | Sheet "Save changes?" |
| U-44 | The skip stays; if time or days change, a sentence says that it was removed |
| U-46 | One line for each chosen challenge under Difficulty |
| U-51 | "Scan text", "My own label", "Find a word", "No label scanned yet" |
| U-56 | − and + with a name and a value in place of sliders |
| U-64 | Headings and screen titles for the screen reader, on every screen |
| U-65 | Segments are one group of single choices; days are ticked |
| U-69 | "Gets you up" or "Can be done in bed" at each challenge |
| U-79 | "Reads Latin letters and numbers only." here and while registering |
| U-114 | "Saved and switched on" |
| U-115 | The last challenge can't be removed |
| U-116 | "set by difficulty" or "your own number", with "Use 60" |
| U-117 | A challenge's own settings stand right below it |
| U-136 | "Up to 3 times", "Solve a challenge before snoozing", "Steps: 60, set by difficulty", "Full volume after 30 s" |
| V-16 | Groups 30 dp apart, 12 dp inside; rare settings in rows that open |
| V-17 | Segments for one of few, seven circles for the week, a list for several challenges |

**Registering**

| Finding | Answer |
|---|---|
| E-29 | Labels are stored line by line; the second scan proves it |
| U-05 | The buttons are pinned, the picture takes what is left |
| U-47 | The picture stops at "Use this?"; the code nearest the middle counts |
| U-118 | The same flashlight button as while ringing |
| U-119 | "This text is too short" |
| Q-36 | Pictures of this screen: upright, turned and at 200 % |

**First launch and permissions**

| Finding | Answer |
|---|---|
| E-21 | The two more steps for Xiaomi, Redmi and POCO |
| U-13 | If a permission for a stored alarm is missing after moving to a new phone, this screen comes once |
| U-26 | One stop for each permission: name, state, reason; buttons with names |
| U-34 | "Choose “While using the app”"; checked again when the app opens |
| U-37 | The button always stands below the text |
| U-38 | Two groups; the second has no warning in front of the first alarm |
| U-39 | The steps for the battery setting on the card |
| U-40 | The app's own page in Android's settings, if a phone lacks the exact one |
| U-82 | The first screen: what ends the alarm, and the emergency stop |
| U-97 | "Permissions and battery" and "Unrestricted battery use" |
| U-111 | The button is pinned and names what is missing |
| U-151 | Only what this Android version has |

**Nap timer**

| Finding | Answer |
|---|---|
| U-77 | The lengths scroll, the button stays |
| U-101 | Once the nap has rung, the page offers a new one |

**Statistics**

| Finding | Answer |
|---|---|
| U-23 | Letters, today, one column for each day, and a sentence for the screen reader |
| U-50 | The tile is called "Time to stop the alarm" |
| U-78 | The date stands below the colour's name |
| U-125 | One sentence in place of zeros |
| U-126 | "Emergency stop" everywhere |
| U-127 | Plural forms for every count |
| U-128 | One way to write durations and percentages |
| U-129 | The rule stands below the streak |
| U-130 | "Target" and "Yours"; "not found" with a crossed-out outline |
| V-08 | Columns stand on one line; standing bar, lying bar and ring differ in shape; a key |
| V-29 | Every sample has an outline |

**Settings**

| Finding | Answer |
|---|---|
| E-35 | "Use the file's version?" for alarms that differ |
| E-36 | Comes on time; "Asleep by 22:30" |
| E-44 | Only the first alarm between 3:00 and 12:00 counts |
| E-71 | The next reminder that is still ahead, and the page shows which |
| A-06 | Settings, Colors: three cards, changes at once, kept for the time before the first unlock |
| Q-06 | The sentence about the phone's own backup |
| E-66 | − and + for the hours of sleep, in place of a slider that saves at every step |
| Q-27 | "The file includes your registered texts and codes." |
| U-49 | "Next reminder: tomorrow at 22:15", or why there is none |
| U-81 | "Lock your phone first", then "Did this screen open by itself?" |
| U-103 | About: privacy, licences, where to report, version |
| U-131 | Whole sentences, and "Bedtime reminder updated." |
| U-132 | "Save to a file", "Load from a file", errors with the next step |
| U-133 | "Replacement challenge"; "Your alarms as a file"; the notification type "Alarm (emergency sound)" |
| U-137 | One name each: Gentle wake, Sunrise screen, Wake-up check, Statistics |
| U-138 | American spelling in all texts of the app |

**Ringing, shared**

| Finding | Answer |
|---|---|
| E-16 | After the last right answer both ways out stop reacting |
| E-28 | The chosen challenge appears as soon as the alarm has been read; the first picture waits without showing another one |
| E-30 | Loudspeaker and vibration during a call (Sound and volume) |
| E-37 | Silence at once, before anything is saved |
| E-45 | Starts at the lowest step of the rise |
| E-46 | The vibration goes on after the power button |
| E-48 | Music pauses |
| E-55 | The vibration goes on after a call |
| E-56 | The screen comes back after 20 s, and when the display goes off |
| E-67 | The first tap never makes it louder |
| E-74 | Gentle wake has its own sound and starts quietly |
| A-01 | Text first, then flat digits, then 3D; what switches it off (section 3D) |
| A-02 | The digits and the segments show the progress of every challenge |
| A-04 | The rule and the table under Contrast; names for every control |
| A-05 | `hunt`, `lit`, `edge` and the rest of the roles; only target and seen colour are free |
| A-07 | Type, Space and shape |
| A-15 | A snooze that couldn't be saved, and a new name, show at once |
| Q-12 | Contrast is measured from pictures of the real screen |
| Q-19 | The digits move for 2 s at the start and about a second after each step, then rest (section Motion) |
| U-08 | Sums and answers run left to right |
| U-11 | Count, sum and typed text stay when the phone is turned |
| U-12 | "Do Math instead" after 2 minutes in every challenge with camera or movement |
| U-24 | Snooze is held for 1 s while movement counts |
| U-27 | The note: "The camera gave no picture. Here is your replacement." |
| U-32 | Both at the bottom in all eight; no reaction for 0.4 s after a change |
| U-53 | "Switch it off instead" in place of snooze |
| U-62 | With switch access the replacement is offered from the start |
| U-66 | The notification turns silent and small while the screen is in front |
| U-67 | The clock goes on, and its digit turns round |
| U-71 | Keys stay left to right |
| U-72 | Counters and steps stay left to right |
| U-73 | No mirroring until there is a translation |
| U-74 | English everywhere until there is a translation |
| U-87 | Moving the reading focus counts as input |
| U-88 | The progress stays when a phone is unfolded or dark mode comes on |
| U-105 | One line under the name: why it rings |
| U-107 | The name is there before the first unlock |
| U-113 | Clock, name and emergency stop in the first picture |
| U-140 | "2 left", and "No snoozes left" in its place |
| U-146 | With voice control, Shake and Activity become Math too |
| U-148 | The screen is called "Alarm ringing: Work" |
| U-150 | The last challenge stays "2 of 2" |
| U-152 | Content starts beside a camera hole |
| V-01 | Three window shapes (Space and shape); ways out and keys keep their place |
| V-02 | One segment for each challenge; the digits count the whole chain |
| V-04 | Status bar icons take the colour `ink` |
| V-05 | The start screen has a light and a dark ground; all pages share one ground |
| V-07 | Everything on a camera picture has a white and a black line |
| V-10 | One message with three looks: hint, wrong, right |
| V-11 | The bar beside the clock, "Getting louder", a rise over 4 s |
| V-13 | The bright ground stays for 2 s after a sunrise |
| V-14 | `edge`, `off`, `pad` and the rest, measured at 3 to 1 or more |
| V-18 | The table under Motion, as a new requirement |
| V-19 | No touch vibration while ringing |
| V-20 | At most 600 dp wide, keys 360 dp; two columns from 840 dp |
| V-21 | Three sizes: open space, a strip of 62 to 84 dp, and none beside the keyboard with the phone turned |
| V-22 | A line height for each text size; a long sum goes on two lines |
| V-27 | Everything about the task is centred and balanced, on two lines as well |
| V-28 | No greeting; the task is the largest text |
| V-32 | Screens use names of roles only |

**Color Hunt**

| Finding | Answer |
|---|---|
| E-09 | Locks in by itself only after the phone was touched or picked up |
| E-24 | Measures again when it gets lighter |
| E-25 | "Get up first, then look for the color." |
| E-38 | A try is a tap or a new steady aim |
| E-50 | Measures again each time the camera comes back |
| E-51 | "Find a real object, or go closer." |
| U-06 | The replacement after 20 s of darkness, also with a brighter moment in between |
| U-10 | The ways out are pinned, the picture takes what is left |
| U-33 | Target and seen colour touch each other, above the picture |
| U-52 | Turned: picture left, the rest right |
| U-55 | "Too dark" and the offer are spoken |
| U-59 | "looks like wood brown" |
| U-68 | The limit for darkness lies below a dark target |
| U-75 | The picture is at most 400 dp high |
| U-96 | "Flashlight", on or off |
| U-139 | The flashlight is on the picture, 56 dp |
| U-149 | Shows what the light really does; not there without a flash |
| V-15 | One number, one scale, one message |

**Activity**

| Finding | Answer |
|---|---|
| E-07 | Squats and jumping jacks count only as such |
| U-15 | Touches are ignored in a pocket. The vibration for each move is dropped: nothing vibrates on its own while ringing. |
| U-109 | The warning goes after 3 s |

**Math**

| Finding | Answer |
|---|---|
| U-60 | The answer is spoken after each key |
| U-83 | Turned: sum left, keys right |
| U-84 | The ways out keep their place, the digits give way |
| U-95 | No minus key |
| V-12 | The answer stays for 0.5 or 0.7 s with ✓ or ✕; a right one stands a digit up, a wrong one tilts the box |

**Type a phrase**

| Finding | Answer |
|---|---|
| U-61 | A keyboard that hides nothing |
| U-80 | Latin letters asked for; full-width letters count |
| U-99 | The first wrong letter is marked and its word is named |
| U-108 | At least 20 sentences for each difficulty |
| U-143 | The keyboard is open, Enter checks, the ways out stand above it |
| U-145 | "Please type it, pasting isn't allowed"; dictation with switch access |

**Memory**

| Finding | Answer |
|---|---|
| U-07 | Tiles of at most 113 dp; beside the digits with the phone turned |
| U-25 | "Watch": outlines. "Your turn": dark tiles. A tapped one lights up. |
| V-30 | The digits lie down in the moment of the wrong tile |
| V-33 | Tiles at 3 to 1 or more against the ground and the lit one |

**Shake**

| Finding | Answer |
|---|---|
| U-70 | "How hard" with its mark, and "Harder!" |

**Scan text and QR / barcode**

| Finding | Answer |
|---|---|
| E-10 | A word counts only after the phone was touched or picked up |
| E-53 | Any fitting word that is in all three pictures |
| U-153 | Accents don't matter when looking for a letter |

**Emergency stop**

| Finding | Answer |
|---|---|
| U-57 | After 15 minutes a normal button, also for keyboards and switches |
| U-76 | The question is on the ringing screen, with the app's own keys |
| U-104 | "Not right, try again", and an empty box |
| U-112 | The hold and each key count as input |
| U-141 | "or just tap, in 15 min" |
| U-142 | The app's own number keys |
| U-144 | One stop, one sentence |
| V-09 | The button itself fills |
| V-26 | A button with an outline, and "Keep holding" |
| V-31 | Reacts at once; the words change in place |

**When it's over**

| Finding | Answer |
|---|---|
| U-30 | "You're up", with the time of the check |
| U-31 | "Snoozed. Rings again at 06:41", and the notification |
| U-106 | "Next alarm: Class rings in 2 seconds" |

**Sunrise and "Are you up?"**

| Finding | Answer |
|---|---|
| E-31 | Closes two minutes after the planned time |
| E-32 | One answer counts for every open check; the text names the alarm |
| E-34 | Its own short sound |
| E-39 | Asked after the restart, up to 30 minutes late |
| E-40 | Waits until the other alarm has ended |
| A-17 | In the look's own type; the same light in all sets |
| U-58 | 3 minutes with a screen reader or switch access |
| U-85 | Time, "Work rings at 06:30", "I'm up" |
| U-86 | A full screen that counts down |
| V-23 | Follows the planned time |
| V-24 | Text and status bar icons change from light to black at 51 % |
| V-34 | The light fills the screen |

**Outside the app**

| Finding | Answer |
|---|---|
| E-22 | One soft sound at a time, and a button that ends it |
| E-27 | "Missed alarm 07:15 · Class", with the reason |
| E-43 | The widget shows the last change |
| A-13 | The widget has the set's colours and changes with it |
| U-48 | "No alarm" fits in one line |
| U-102 | An example in the phone's widget list |
| U-121 | One notification with name, time and "Stop the soft sound" |
| U-122 | Alarm icon with the name "Next alarm" |
| U-123 | "Today", "Tomorrow", the weekday or the date, and "Snoozed" |
| U-124 | "Time to wind down. Asleep by 22:30 gives you 8 h before your 06:30 alarm." |
| U-134 | One sentence for each type; gentle wake has its own |
| U-135 | "Alarm 06:30 · Work" |
| V-06 | The new launcher icon in three layers, checked as circle, square, one colour and start screen |

**No answer needed here.** These 68 change how the app is built, tested or described in the store, not what is on a screen: E-03, E-04, E-11, E-13, E-14, E-18, E-20, E-23, E-26, E-33, E-47, E-49, E-52, E-57, E-68, E-69, E-70, E-72, E-73, E-75, A-03, A-08, A-09, A-10, A-11, A-14, A-18, A-19, A-20, A-21, Q-01, Q-02, Q-03, Q-04, Q-05, Q-07, Q-08, Q-09, Q-10, Q-11, Q-13, Q-14, Q-15, Q-16, Q-17, Q-18, Q-20, Q-21, Q-22, Q-23, Q-26, Q-28, Q-29, Q-30, Q-31, Q-32, Q-33, Q-34, Q-35, Q-37, Q-38, Q-39, Q-40, Q-41, Q-42, Q-43, Q-44, Q-45.
<!-- findings:end -->

**Changed on the way.** The Decision in `findings.md` says the same.

- U-15: no vibration for each counted move, because nothing vibrates on its own while the alarm rings. Touches in a pocket are still
  ignored.
- V-12: a wrong answer doesn't lay a digit down. A mistake in Math costs nothing, so only the answer's box tilts. In Memory a mistake
  does start over, and there the digits lie down (V-30).

## What to avoid

Besides the brief's own list, these kept coming back while drawing: a row of three small icon lines under every big word; a
large empty area above the digits; an outlined box for every second button.
