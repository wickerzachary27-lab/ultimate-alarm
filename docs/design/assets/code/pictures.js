/* Every screen and state, in the order of the app, with the name of its picture in ../../screens.
   [name, what it shows, how page.html draws it]. No third entry: not drawn yet. L: light mode. */
(function () {
  const L = { light: true };
  const WRONG = { live: 62, best: 71, seen: '#8A5A35', px: 300, py: 640, say: ['wrong', '62 %, looks like wood brown. Try something closer.'], misses: 1 };
  const pic = (screen, state, more) => ({ screen, ...(state ? { state } : {}), ...more });
  window.PICTURES = {
    'Alarm list': [
      ['list-light', 'Light mode, before the first successful test', pic('list', null, L)], ['list-dark', 'Dark mode', pic('list')],
      ['list-tested-light', 'After the first successful test: one button, “New alarm”', pic('list', { tested: true }, L)],
      ['list-empty-light', 'No alarm yet'], ['list-empty-dark', 'The same in the dark'], ['list-all-off-light', 'Every alarm is off'], ['list-all-off-dark', 'The same in the dark'],
      ['list-skipped-light', 'The next alarm skips tomorrow'], ['list-snoozed-light', 'An alarm is snoozed'], ['nap-running-light', 'A nap is running'], ['nap-running-dark', 'The same in the dark'],
      ['list-permission-missing-light', 'Alarms can’t ring: a needed permission is missing'], ['list-permission-missing-dark', 'The same in the dark'], ['list-two-permissions-missing-light', 'Two are missing'], ['list-ringing-channel-blocked-light', 'The notification type is switched off in Android'],
      ['list-alarm-problem-light', 'One alarm can’t use its camera; another used its replacement this morning'], ['list-deleted-light', 'An alarm was deleted, with “Undo”'], ['list-saved-light', 'An alarm was saved and switched on'],
    ],
    'Alarm editor': [
      ['editor-edit-light', 'Editing an alarm', pic('editor', null, L)], ['editor-edit-dark', 'The same in the dark', pic('editor')], ['editor-edit-light-2', 'Scrolled: challenge and difficulty', pic('editor', null, { ...L, scroll: 430 })], ['editor-edit-dark-2', 'The same in the dark', pic('editor', null, { scroll: 430 })],
      ['editor-edit-light-end', 'Scrolled to the end: the rows that open', pic('editor', null, { ...L, scroll: 2000 })], ['editor-edit-dark-end', 'The same in the dark', pic('editor', null, { scroll: 2000 })],
      ['editor-time-dark', 'Setting the time with the app’s own keys', pic('editor', { picking: 'h' })], ['editor-time-light', 'The same in light mode', pic('editor', { picking: 'm' }, L)], ['editor-12-hour-light', 'Phone on 12-hour time', pic('editor', null, { ...L, clock: '12' })],
      ['editor-keyboard-light', 'Typing the label', pic('editor', { focus: true }, L)], ['editor-keyboard-dark', 'The same in the dark', pic('editor', { focus: true })],
      ['editor-snooze-light', 'Snooze opened', pic('editor', { open: 'snooze' }, { ...L, scroll: 760 })], ['editor-snooze-dark', 'The same in the dark', pic('editor', { open: 'snooze' }, { scroll: 760 })],
      ['editor-sound-light', 'Sound and vibration opened', pic('editor', { open: 'sound' }, { ...L, scroll: 820 })], ['editor-gentle-wake-light', 'Gentle wake opened', pic('editor', { open: 'pre', pre: '10', sun: true }, { ...L, scroll: 900 })],
      ['editor-wake-up-check-light', 'Wake-up check opened', pic('editor', { open: 'check' }, { ...L, scroll: 2000 })], ['editor-replacement-light', 'Replacement challenge opened', pic('editor', { open: 'instead' }, { ...L, scroll: 2000 })],
      ['editor-camera-missing-light', 'A chosen challenge needs the camera', pic('editor', { noCamera: true }, { ...L, scroll: 380 })], ['editor-camera-missing-dark', 'The same in the dark', pic('editor', { noCamera: true }, { scroll: 380 })],
      ['editor-new-light', 'A new alarm: no days yet'], ['editor-skipped-light', 'An alarm that skips its next day'], ['editor-choose-challenge-light', 'Choosing a challenge'], ['editor-choose-challenge-dark', 'The same in the dark'],
      ['editor-random-light', 'One of several, at random'], ['editor-activity-light', 'Activity: kind and number of steps'], ['editor-scan-text-light', 'Scan text: a word or your own label'], ['editor-qr-barcode-light', 'QR / barcode: no code scanned yet'], ['editor-qr-barcode-scanned-light', 'A code is scanned'],
      ['editor-cannot-save-light', 'Saving isn’t possible yet, and why'], ['editor-save-changes-light', '“Save changes?”'], ['editor-save-changes-dark', 'The same in the dark'],
    ],
    'Registering a code or text': [
      ['register-text-light', 'Pointing at a label'], ['register-text-dark', 'The same in the dark'], ['register-text-nothing-light', 'No text found for a while'], ['register-code-light', 'Pointing at a code'], ['register-code-found-light', 'A code was read'], ['register-no-camera-light', 'The camera isn’t allowed'],
    ],
    'First launch and permissions': [
      ['first-launch-light', 'The first screen'], ['first-launch-dark', 'The same in the dark'], ['permissions-light', 'What alarms need, and what some challenges need'], ['permissions-dark', 'The same in the dark'], ['permissions-light-end', 'Scrolled to the end'],
      ['permissions-refused-light', 'Refused for good: the way goes through Android’s settings'], ['permissions-ready-light', 'Everything needed is there: “Set your first alarm”'], ['permissions-ready-dark', 'The same in the dark'],
    ],
    'Nap timer': [['nap-light', 'Choosing a length'], ['nap-dark', 'The same in the dark'], ['nap-open-running-light', 'Opened while a nap runs']],
    Statistics: [['statistics-light', 'Streak, averages, last 14 days'], ['statistics-dark', 'The same in the dark'], ['statistics-light-end', 'Scrolled: colours and days'], ['statistics-dark-end', 'The same in the dark'], ['statistics-empty-light', 'Nothing to show yet'], ['statistics-empty-dark', 'The same in the dark']],
    Settings: [
      ['settings-light', 'Settings'], ['settings-dark', 'The same in the dark'], ['settings-light-end', 'Scrolled to the end'], ['settings-colors-light', 'Choosing a colour set, with a preview'], ['settings-colors-dark', 'The same in the dark'],
      ['settings-bedtime-light', 'Bedtime reminder on'], ['settings-saved-file-light', 'Alarms saved to a file'], ['settings-loaded-partly-light', 'A file loaded, one alarm skipped'], ['settings-file-error-light', 'The wrong file'],
    ],
    'Ringing with Math': [
      ['ringing-loading', 'The first moment, before the alarm is read'], ['ringing-math-start', 'The first sum'], ['ringing-math-typed', 'An answer typed'], ['ringing-math-right', 'Right'], ['ringing-math-wrong', 'Wrong'], ['ringing-math-nearly-done', 'One to go'],
      ['ringing-math-3d-not-yet', 'Before 3D has started'], ['ringing-math-3d-dropped-out', 'After 3D has stopped'], ['ringing-math-getting-louder', 'Nobody has touched it for 20 seconds'],
    ],
    'Ringing with the other challenges': [
      ['ringing-phrase-start', 'Type a phrase, keyboard open'], ['ringing-phrase-typing', 'Halfway'], ['ringing-phrase-wrong', 'A mistake'], ['ringing-phrase-paste', 'Pasting isn’t allowed'],
      ['ringing-memory-watch', 'Memory: watch'], ['ringing-memory-tap', 'Memory: your turn'], ['ringing-memory-wrong', 'Memory: wrong tile'],
      ['ringing-shake-start', 'Shake'], ['ringing-shake-nearly-done', 'Shake, nearly done'],
      ['ringing-activity-squats-start', 'Squats', pic('activity')], ['ringing-activity-squats-nearly-done', 'Squats, nearly done', pic('activity', { n: 13, quiet: true })], ['ringing-activity-steps-start', 'Steps', pic('activity', { kind: 'steps', total: 60 })], ['ringing-activity-steps-500', '500 steps, a third of the way', pic('activity', { kind: 'steps', total: 500, n: 160, quiet: true })],
      ['ringing-activity-jumping-jacks', 'Jumping jacks', pic('activity', { kind: 'jacks', n: 4, quiet: true })], ['ringing-activity-rejected', 'Shaking instead of walking', pic('activity', { kind: 'steps', total: 60, n: 21, misses: 1, say: ['wrong', 'That looks like shaking. Walk with the phone.'] })],
      ['ringing-activity-done', 'All done', pic('activity', { n: 15, say: ['right', 'Done'] })], ['ringing-activity-offer', 'After 2 minutes without success: the replacement', pic('activity', { n: 2, offer: 'Math' })],
      ['ringing-color-hunt-start', 'Color Hunt', pic('hunt', { px: 640, py: 640, seen: '#7b5336', live: 34 })], ['ringing-color-hunt-wrong', 'Locked in, but not close enough', pic('hunt', WRONG)], ['ringing-color-hunt-hold', 'Close enough, holding still', pic('hunt', { live: 91, best: 71, seen: '#d8362e', px: 450, py: 455, hold: 60, say: ['hint', 'Hold still'] })],
      ['ringing-color-hunt-done', 'Found', pic('hunt', { live: 96, best: 96, seen: '#d8362e', px: 450, py: 455, hold: 100, done: true, say: ['right', 'Found it: 96 %'] })],
      ['ringing-color-hunt-too-dark', 'Too dark to grade', pic('hunt', { dark: true, best: 71, seen: '#1a1512', px: 450, py: 455, say: ['wrong', 'Too dark to grade. Turn on a light or the flashlight.'] })], ['ringing-color-hunt-too-dark-offer', 'Still too dark after 20 seconds', pic('hunt', { dark: true, best: 71, seen: '#1a1512', px: 450, py: 455, offer: 'Math', say: ['wrong', 'Too dark to grade. Turn on a light or the flashlight.'] })],
      ['ringing-color-hunt-flashlight', 'Flashlight on', pic('hunt', { torch: true, live: 88, best: 71, seen: '#dd4037', px: 430, py: 470, hold: 25, say: ['hint', 'Hold still'] })],
      ['ringing-ocr-word-hunt-start', 'Scan text: find a word'], ['ringing-ocr-word-hunt-wrong', 'Words found, none fits'], ['ringing-ocr-registered-text', 'Scan text: your own label'], ['ringing-ocr-done', 'The word was found'],
      ['ringing-qr-start', 'QR / barcode'], ['ringing-qr-wrong-code', 'Another code'], ['ringing-qr-done', 'The right code'],
    ],
    'Ringing, whatever the challenge': [
      ['ringing-chain-start', 'First of several'], ['ringing-chain-second', 'The second one'], ['ringing-backup-from-start', 'The replacement from the start, and why'], ['ringing-backup-halfway', 'The replacement takes over halfway'],
      ['ringing-snooze-needs-challenge', 'Solving for a snooze'], ['ringing-no-snooze-left', 'No snoozes left'], ['ringing-snooze-failed', 'The snooze couldn’t be stored: it keeps ringing'],
      ['ringing-emergency-short-tap', 'Emergency stop tapped: “Keep holding”'], ['ringing-emergency-holding', 'Held for two seconds'], ['ringing-emergency-asking', 'The question'], ['ringing-emergency-wrong', 'A wrong answer there'], ['ringing-emergency-after-15-min', 'After 15 minutes one tap is enough'],
      ['ringing-screen-reader', 'Shake with a screen reader on: Math instead'], ['ringing-before-first-unlock', 'After a restart, before the phone is unlocked'], ['ringing-after-sunrise', 'Right after the sunrise screen'], ['ringing-why', 'Why it rings: “Snooze is over”'],
    ],
    'When it’s over': [['up-solved', 'You’re up'], ['up-wake-up-check', 'You’re up, a wake-up check follows'], ['up-snoozed', 'Snoozed'], ['up-emergency', 'After the emergency stop'], ['up-nap', 'After a nap'], ['up-test', 'After a test'], ['up-next-alarm', 'A second alarm rings in two seconds']],
    'Before and after the alarm': [['sunrise-start', 'Sunrise, start'], ['sunrise-middle', 'Sunrise, middle'], ['sunrise-end', 'Sunrise, end'], ['wake-check', '“Are you up?”'], ['wake-check-last-seconds', 'The last ten seconds']],
    'Outside the app': [
      ['notifications-light', 'All notifications, light'], ['notifications-dark', 'All notifications, dark'], ['notification-ringing-popup', 'The ringing notification over another app'], ['widget-light', 'Widget in two sizes, light'], ['widget-dark', 'Widget, dark'], ['widget-no-alarm', 'Widget without an alarm'],
      ['tile', 'Quick settings tile, on and off'], ['launcher-icon', 'Launcher icon: circle, square, one colour'], ['start-screen-light', 'Start screen, light'], ['start-screen-dark', 'Start screen, dark'],
    ],
  };
  /* Once more: at 200 % text on a small phone, with the phone turned, with motion off and without 3D. */
  const small = { w: 360, h: 640, font: 2 }, turned = { w: 844, h: 390 };
  window.AGAIN = {
    'large-text-small-phone-list-light': pic('list', null, { ...L, ...small }), 'large-text-small-phone-list-light-end': pic('list', null, { ...L, ...small, scroll: 9999 }), 'large-text-small-phone-editor-dark': pic('editor', null, small), 'large-text-small-phone-editor-dark-2': pic('editor', null, { ...small, scroll: 520 }), 'large-text-small-phone-editor-dark-end': pic('editor', null, { ...small, scroll: 9999 }),
    'large-text-small-phone-ringing-color-hunt': pic('hunt', WRONG, small), 'large-text-small-phone-ringing-color-hunt-end': pic('hunt', WRONG, { ...small, scroll: 9999 }), 'large-text-small-phone-ringing-activity': pic('activity', { kind: 'jacks', total: 25, n: 9, quiet: true }, small), 'large-text-small-phone-ringing-activity-end': pic('activity', { kind: 'steps', total: 500, n: 160, misses: 1, offer: 'Math', say: ['wrong', 'That looks like shaking. Walk with the phone.'] }, { ...small, scroll: 9999 }),
    'turned-list-light': pic('list', null, { ...L, ...turned }), 'turned-editor-dark': pic('editor', null, turned), 'turned-editor-time-light': pic('editor', { picking: 'h' }, { ...L, ...turned }), 'turned-ringing-color-hunt': pic('hunt', WRONG, turned), 'turned-ringing-activity': pic('activity', { n: 7, quiet: true }, turned),
    'still-list-dark': pic('list', null, { still: true }), 'still-editor-light': pic('editor', null, { ...L, still: true }), 'still-ringing-color-hunt': pic('hunt', WRONG, { still: true }), 'still-ringing-activity': pic('activity', { n: 7, quiet: true }, { still: true }),
    'without-3d-list-light': pic('list', null, { ...L, flat: true }), 'without-3d-editor-dark': pic('editor', null, { flat: true }), 'without-3d-ringing-color-hunt': pic('hunt', WRONG, { flat: true }), 'without-3d-ringing-activity': pic('activity', { n: 7, quiet: true }, { flat: true }),
  };
})();
