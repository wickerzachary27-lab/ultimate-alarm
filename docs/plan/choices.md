# Choices made while planning

Where the approved design says nothing, the briefs had to decide, with the alarm's safety first. This list has each such
choice that someone would see or hear, in short, with the task that builds it. The brief of that task has the exact
words and the reason, under "Decided here", marked "(seen)" or "(heard)". If the two differ, the brief counts.

To change one, say so before its task is built. The look stays as approved. In a few places a choice differs from an
approved picture, because the picture was wrong, left something out or couldn't show it. The brief says where.

## An alarm starts and sounds

- A ring begins at 20 % and gets louder for 30 s, until the alarm's own settings have been read. That takes a moment.
  Before the first unlock after a restart it stays that way until the phone is unlocked. Two kinds differ: a ring that
  was started early begins at 30 %, and one that comes back after a crash is as loud as it would be by then, so mostly
  at full volume. (T12, T28)
- A sound that stops in the middle is started once more; the second time the next sound takes over. One that gives no
  answer for 2 s is started anew, and for a while two sounds may be heard. (T12)
- The emergency tone, and a sound that the ringing screen has to play by itself, are always at full volume. (T12)
- If the phone's clock is set back during a ring, the alarm still gets to full volume. (T12)
- The vibration starts again after a whole number of patterns, after 10 s at the latest, so that no break is felt. (T12)
- If Android drops an alarm or a snooze, it rings 90 s later. One that never rang is tried every 20 s for up to 6 hours.
  Naps, test alarms and the ring after an unanswered "Are you up?" have no second try. (T08)
- If the app can't read its list of planned alarms, the second try rings all the same: rather once too often. (T08)
- After a dropped ring the phone's own "next alarm" shows a time 90 s later for that minute and a half. (T08)
- A tap on the notification of such a second try always rings. (T08)

## After a crash

- After an error in the app's own code the alarm is silent for up to 10 s, after a harder crash, or if the phone closed
  the app, for up to 25 s. If the alarm can't start, the next try comes after 15 s, and from the second try on a
  notification sounds in between. (T02)
- After a crash that ring goes on with a plain screen: black, light grey letters, large keys, one sum at a time,
  "Emergency stop", no Snooze, no name. The next ring has the normal screen again. On Android 8 to 10 the plain screen
  also comes when the phone closed the app to save memory. (T02)
- Android's window "keeps stopping" doesn't appear during a ring, and such a crash isn't reported to Google Play. (T02)
- A try that finds nothing to ring shows a silent notification for less than a second. (T02)
- A ring that nobody has solved for more than 6 hours goes on, also if the app was closed in between. (T44)
- In one rare moment a ring that was cut off comes back 3 s later than it could. (T44)

## The ringing screen

- It opens dark for a moment in light mode too, as today. (T14)
- The digits tumble at full strength for 0.9 s and lie still after about 1.8 s, each at its own angle, and the two dots
  of the colon lie side by side. They tumble at the same height on every screen. In a mistake a digit swings up first.
  When a clock goes from 9:59 to 10:00, everything stands in its new place at once. (T05)
- If the phone is turned during a ring, the digits lie still and don't tumble again. In battery saver they don't move at
  all. (T15)
- In low windows the digits become a strip, and under 96 dp they stand small beside the clock. In very wide windows both
  halves together are at most 1,000 dp wide, and centred. (T25)
- One note is shown at a time: first a snooze that couldn't be saved, then what solving does now, then why another
  challenge came, last an early ring. (T43, T51)
- Four new sentences say why another challenge came: no camera in the phone, text or codes can't be read, a movement
  can't be counted, nothing scanned yet. If Math is there only because the alarm loads slowly, nothing is said. (T43)
- "2 left, solve first" stands under Snooze when a challenge has to be solved for it. (T51)
- After the last right answer Snooze and the emergency stop look the same but don't react. The emergency stop works
  again if it still rings after 8 s. (T51)
- After the last right answer it can take up to half a second until it is quiet. (T19)
- After Snooze it sounds until the snooze is set, 5 s at most. If that fails, it rings on, and from T51 on it says so.
  In one rare case it is silent for up to 10 s first. (T19)
- An alarm that comes due once more in the half second in which it ends doesn't ring again. (T19)
- The notification of a ring can stay for up to 5 s after it. (T19)
- With a screen reader, moving the reading focus keeps the alarm quiet for at most 5 minutes. (T51)

## Leaving the ringing screen

- It comes back after 20 s, and again every 20 s. If the display goes off, it comes back at once. The notification
  shade, a question from Android and turning the phone don't count as leaving. (T56)
- Without the permission for notifications it can't come back by itself from Android 10 on. The alarm rings on, and the
  app's icon leads to the challenge. (T56)
- While the page for PIN, pattern or password is open after "Unlock to snooze", it waits, 60 s at most. (T56)
- On a phone in use Android shows a banner in place of the screen. A tap on it opens the challenge. (T56)
- The notification is silent and small while the screen is open. It is called "Alarm 06:30 · Work", "Nap" or "Test
  alarm". A snoozed alarm keeps the time it is set for. (T56)
- In Android's settings "Alarm (backup sound)" becomes "Alarm (emergency sound)" and "Reminders" becomes "Bedtime
  reminder". (T56)

## Before the first unlock after a restart

- The alarm's own sound plays if Android lets the app read it; otherwise the phone's alarm sound. The notification has
  the alarm's name. (T36)
- After unlocking, Snooze appears and the alarm's own challenge takes over from Math. Digits typed but not sent are
  gone; what was solved counts. (T36, T43)

## The emergency stop

- Letting go too early moves the button a little and says "Keep holding" for 2.5 s. The finger may slide off by 24 dp.
  (T21)
- While its sum is open, Snooze, the chain and the note are hidden, and "Back to the challenge" stands there. A wrong
  answer keeps the same sum. A tick or a cross shows for 0.7 s. (T32)
- If the 15 minutes end meanwhile, the stop with one tap appears beside it. (T32)
- The alarm goes down to 30 % once the hold is complete and with each key. (T32)

## Challenges

**Math**

- The digit gets up in the moment of the right answer, and the last right answer ends the challenge at once. The same
  sum never comes twice in a row. On an upright phone the sums of Hard take two lines. The box takes three digits. (T30)
- A screen reader says the next sum at once. (T30)

**Type a phrase**

- The cursor stays at the end, also after turning the phone. "5 words to go" counts words that aren't finished. Enter
  without a mistake does nothing, and a refused paste is no mistake. At most 20 letters too many are taken. The 64
  sentences have no apostrophes. (T22, T31)
- With a screen reader, switches or voice control the line doesn't count words. (T31)
- No other challenge is offered here after two minutes, nor in Math and Memory. The way out is the emergency stop. (T51)

**Memory**

- A tap counts while the last tile is still lit. "Show again" goes with a wrong tile and comes back on your turn. Tiles
  get smaller in small windows, down to 48 dp. (T31)
- If the phone is turned while the tiles are shown, they are shown again from the first. (T22)

**Steps, squats, jumping jacks and Shake**

- "Uncover the top of the phone to tap" while it is covered. A warning stays 3 s and counts as one mistake. "Harder!"
  comes after 1.5 s of movement without a shake that counts. (T38)
- The large number doesn't grow with the phone's text size. The last movement ends the alarm at once. (T38)
- If no sensor says anything for 5 s, the replacement comes. (T38)

**All camera challenges**

- A finger on the picture, or anywhere else, makes the alarm quieter for 30 s, like a key in Math. (T10)
- Without a flash on the phone there is no flashlight button. Its words follow the light itself. (T26, T27)
- A screen reader finds the picture as "Camera picture". (T10)

**Color Hunt**

- The picture is at most 400 dp high on a tablet or an unfolded phone. Before the first picture the right half is grey.
  "Hold still" stays as long as the colour fits. (T39)
- A short bright moment doesn't start the 20 s of darkness again, and an offered replacement stays. (T39)
- A screen reader says "Match 62 %, wood brown", and not the hex code. (T39)
- Until T39, a refused try shows only the colour to be found. (T26)

**Scan text and QR / barcode**

- "Tap the picture first" stands there while the right thing is in view and nobody has touched the phone. (T10)
- A number right before "min", "minutes", "s", "seconds" or "left" never counts: "Bake 12 min" doesn't solve the digit
  1. (T27)
- "Do Math instead" comes two minutes after the scan began, today after one. (T40)
- "Got it: milk" and the picture stay for 1.2 s. Before that, "Hold still" while something fits, or "I can read milk. It
  doesn’t fit." The message changes at most once a second, for a screen reader every 3 s. (T40)
- Every word that fits gets the thick frame, and one of them the ✓. How well an own label fits isn't written. (T40)

**With a screen reader, switches or voice control**

- Shake and steps, squats and jumping jacks are Math from the start. (T51)
- With switches or voice control "Do Math instead" is there from the start in the camera challenges. With a screen
  reader it comes after two minutes. (T51)
- A screen reader says "You can do Math instead." once when the offer comes. In the dark of Color Hunt "Too dark. You
  can do Math instead." can still follow. (T39, T40, T51)

## Snoozed alarms

- Switching off, deleting and opening a snoozed alarm ask for its challenge. Every change counts, the name too. Skipping
  and switching on are free. (T28)
- A snoozed alarm stands as switched on, also one that rings only once. (T28)
- The alarm then starts at 30 % and goes to full volume after 30 s without a touch. If it can't start: "The alarm
  couldn’t start. It rings again at 07:10." (T28)
- If the snooze ends while the question is open, the question closes. (T28)
- While an alarm rings, waits for another one, or is about to come back, it can't be changed: "Saving didn’t work. Try
  again." In one rare moment a change takes 3 s longer. (T28)
- A snooze is over once it has rung, or once its second try is gone. Then the alarm can be changed freely. (T28)

## Missed alarms

- Each missed alarm has its own notification; the list has one card, for the latest. Up to 6 hours late it still rings.
  A clock set forward counts like a phone that was off. (T44)
- A ring that the phone cut off has only the card. One that a person stopped from outside the app is mentioned nowhere,
  and counts as an emergency stop. A restart during a ring doesn't. (T44)
- The notification has a fifth sentence: "The phone had stopped the app. Tap for details." (T44)
- The card's button is "See what helps" if the page behind it can help, otherwise "OK". Its sentence begins with the day
  if it wasn't today. (T53)

## Gentle wake, music and calls

- The sound: four soft tones like glass bowls, 3 s apart, rising for 20 s. **The owner hears it before T45 is merged.**
  If it can't play, there is only vibration, never the emergency tone. (T45)
- A second gentle wake keeps the sound going and starts its 60 s again. (T45)
- Before the first unlock it vibrates lightly, even if the alarm has no vibration. (T45)
- Swiping its notification away stops the sound, a tap opens the app. Without the permission for notifications there is
  no button, and the sound ends after 60 s. (T45)
- After the ring, music goes on by itself, also after Snooze. (T45)
- During a call through a headset the alarm comes from the phone's loudspeaker only. A phone that is only being called
  isn't in a call yet. (T45)

## Sunrise

- "I’m up" starts the real alarm early, at 30 % and with its challenge. Until it sounds, up to 10 s, more taps do
  nothing. If it can't start, there is no message and the button works again. (T55)
- If the alarm was switched off, skipped, deleted or moved meanwhile, "I’m up" only closes the screen. (T55)
- The phone's status bar stays visible. The screen closes two minutes after the planned time. (T55)
- Before the first unlock after a restart there is no sunrise, as today. The soft sound and the alarm come all the same.
  (T55)
- After a sunrise the brightness stays full until the ring is over; only the coloured ground fades. (T43)

## "Are you up?"

- The sound: two rising notes, 0.8 s, and one short vibration, on a silent phone too. **The owner hears it before T29 is
  merged.** (T29)
- Whoever had switched the old notification type off has to do it once more. (T29)
- The text says "Tap within 60 seconds or Work rings again.", and Android counts down in the header. With a screen
  reader or switches it is 3 minutes. A tap on the text means "I’m up", like the button. (T29)
- On a locked phone a screen opens, on one in use only a banner. The display stays on meanwhile. "I’m up" closes the
  screen, and no "You’re up" follows. At the end it says "0 seconds left" until the alarm rings, at most 10 s. (T37)
- An open question stays while another alarm rings. If its time runs out then, it is asked again up to a minute after
  that ring. (T29, T37)
- After a restart or an update a question up to 30 minutes late is asked again, an older one isn't. (T29)

## When a ring is over

- A streak is shown from two mornings on. Results read "2 challenges in 1 min 11 s" or "Color Hunt in 48 seconds". (T52)
- After an emergency stop "I’ll ask if you’re up at 06:37" comes too. Stopping a nap shows no line about the statistics.
  (T52)
- "Next alarm" also says what became of the first: "Work is done", "Work was stopped", "Work rings again at 06:41".
  (T52)
- "That was the last snooze" when none is left. After a restart the notification "Work is snoozed" doesn't come back.
  (T52)
- After a test the question about the screen always comes, also after an emergency stop. Back counts as no answer. "No,
  I had to open it" leads to the first thing that hides the screen. (T52)
- The display may go dark on this screen. (T52)
- Whoever wanted to change a snoozed alarm gets the editor in place of this screen. (T52)
- If the phone's storage hangs, the screen first says only how the ring ended, and the rest follows. (T52)

## The list

- With no alarm on, the large digits show the current time, and a line says "It’s 23:18." If a usual bedtime is set, it
  goes on: "Bedtime in 27 min", and for four hours from then on "past your bedtime". (T33, T53)
- While alarms can't ring, it says "Won’t ring tomorrow at 06:30", and "Won’t ring" stands under each alarm that is on.
  "Test my alarm" then leads to what has to be fixed. The digits say nothing to a screen reader then, nor with no alarm
  on. (T33)
- For 0.7 s after another alarm has moved to the top, taps do nothing. The others stand by time of day, also those that
  are off. (T33)
- An alarm without days has no "Skip next". (T33)
- In low windows the card scrolls with the list. On an empty list a card about a problem stands on top too. On low
  phones the digits get smaller first. (T33)
- Time to go is rounded up: "7 h 12 min", from one day on "1 day 7 h". A nap's countdown shows seconds only in its last
  minute. Days are "today", "tomorrow", a weekday, then a date without a year. (T07)
- "Saved and switched on." comes after every saving, or "Saved, but it can’t ring yet". Switching on in the list and a
  working "Undo" say nothing. (T53)
- A deleted alarm can come back only while its message with "Undo" is there: 10 s, or 20 s with a screen reader. A newer
  message ends it sooner. If "Undo" fails, it is offered again. (T14, T20, T53)
- "Saving didn’t work. Try again." also comes if an alarm was stored but not set, or if a switch, a skip or a deletion
  failed. (T03)
- A missing permission is asked for each time an alarm is saved or switched on. (T53)
- Under an alarm every line that applies is shown. "No camera allowed: rings with Math" stands only under alarms that
  are on, "Part of this alarm couldn’t be read. Check it." also under others. "Used Math this morning" is gone the next
  day. (T53)
- Of several problems only the worst is shown; the next comes when it is fixed. "Very low" volume means the lowest step
  or up to 15 %. Do Not Disturb is warned about only while it is on: the app can't see that a schedule will switch it on
  tonight. While Do Not Disturb blocks alarms, no volume warning comes. Restricted battery use warns from Android 9 on.
  (T11)
- Opening the app again shows it as it was left. "This alarm no longer exists" is a short message. (T18)

## The editor

- A wrong second digit starts the number again. Delete goes back to the hour. Back first closes the keys, then asks.
  (T41)
- "Save changes?" has no "Save" while a label or code is missing. If an alarm was stored but not set, Back doesn't ask.
  (T41)
- "Skip next" stands under the sentence, in low windows above the days. In the editor it counts only with Save. Changing
  time or days removes a skip and says so. (T24, T41)
- "Delete" deletes at once and goes back to the list, with "Undo" from T53 on. (T24)
- "Backup if a challenge can’t run" moves to the end of the page. (T24)
- AM and PM are 48 dp high each. The digits are at most 480 dp wide. A long label stands on several lines. (T41)
- "a sentence of up to 10 words", "your own label", and for Random "One of these, picked at random each morning." The
  same challenge can come twice in a row. (T46)
- Squats and jumping jacks show their number without − and +. In "Single" the whole row opens the sheet. The last
  challenge of a chain can be exchanged, not removed. If everything can be done in bed, the sheet says so. (T46)
- One card about the camera names the first challenge that needs it. After a final no its button is "Open settings".
  (T46)
- Snooze shows only lengths that can be reached: "Up to 2 times, 10 → 7 min". "Full volume at once" and "no vibration"
  replace odd sentences. Volume goes in full tens. (T54)

## Registering a text or a code

- The picture stands still at "Use this?" and "It works". If the phone is turned, the question stays over the live
  picture. (T47)
- After "Use this" or "Scan again" nothing counts for 1.5 s. If the second scan doesn't work within 10 s, the page says
  so. (T47)
- New sentences: "“1L” is only 2 characters. Choose a text with at least 4 letters.", "No code found yet", "The camera
  gave no picture". (T47)
- A long label is cut after 60 characters on this page only. "It works" gives a short vibration, "This text is too
  short" the one for a mistake. (T47)
- A code is shown as "Barcode ending in 3457", one of four characters or fewer only as "Barcode" or "QR code". Until T46
  the editor shows more of it. (T27, T46)

## Nap, bedtime, settings and statistics

- A nap can't be started while alarms can't ring. 20 minutes are always picked first. Starting leads back to the list.
  In low narrow windows the digits are left out. The nap window stays open when the phone is turned. (T18, T23)
- If alarms can't ring, a nap that is already running says "Won’t ring at 23:38". Low volume and missing notifications
  are only the list's business. (T23)
- A nap's line isn't read aloud every minute. Its digits say "Nap at 23:36, asleep". (T23, T53)
- The bedtime reminder counts only the first alarm of a day between 3:00 and 12:00, even if it has rung. The settings
  say when the next reminder comes, or why none does. None comes after the alarm's own time. (T48)
- "Usual bedtime" is a row of its own. It starts at 22:30, goes in steps of 15 minutes and sends nothing. (T48)
- Answers in the settings stand below their row. "Private by design" opens the whole text. "Test my alarm" says "Lock
  your phone now, the alarm rings in 10 seconds", or why it can't. (T34)
- Best streak, number of wake-ups, failed tries, wake-up checks and the colour streak are no longer shown. A day without
  a known end has a dash. Snoozes are never cut off. A colour that wasn't found has a crossed-out "Yours". (T35)

## First launch

- "Continue without notifications" leads to the first alarm too. Only what this Android version can refuse is shown, six
  things at most. "Test my alarm" is in the list instead, until it has worked once, and always in the settings. (T42)
- On a new phone that brought its alarms along there is no welcome. (T42)

## Files and a damaged store

- One question for all alarms that differ, with a list. "Keep mine" is the main button. An alarm that is snoozed or
  rings isn't replaced, and the page says so. (T49)
- It says how many added alarms are off. The sentence about registered texts and codes always stands there. After half a
  second "Saving…" or "Loading…" appears. A file that was cut off is called damaged. (T49)
- If loading stops halfway, what was stored by then stays. (T03)
- An alarm that comes back after the alarms' file was damaged rings with Math until its challenge is chosen again. It
  has no sunrise and no "Are you up?", and its snoozes are 10, 7 and 5 minutes. (T59)

## Widget, tile and test build

- The widget's digits are flat. Its example is always Daybreak in light. Below Android 12 its corners are square. A
  snooze reads "Snoozed · Work". (T50)
- On Android 12 the widget can be wrong for up to an hour after the permission for alarms was taken away. (T50)
- The test build is called "Ultimate Alarm (test)". An older one stays until someone uninstalls it. (T09)

## 3D digits, if the trial says yes

- Beside a camera picture the digits never move. They are 3D there if the trial's answer is "yes", and flat there if it
  is "yes, flat beside a camera", because only the numbers beside the camera failed. In that case every strip is flat,
  also the small one with Math in a low window. (T17, T57)
- While ringing, 3D waits until the alarm has been seen to play. With only the emergency tone the digits stay flat.
  (T57)
- 3D replaces the flat digits without a fade. Coming back to a page shows them flat for a moment. (T57)
- On a phone that is too slow (more than half of the last 30 pictures took over 32 ms), or after an error, they stay
  flat until the app's process ends. (T57)
- After a crash in 3D, or if the phone ran empty while 3D was open, they stay flat until the next update. (T57)
- First launch, nap, statistics, the page Colors, the plain screen, widget, notifications and icon are always flat.
  (T57)

## Everywhere

- The outline for a keyboard shows only while a keyboard or a switch is used. A pressed row gets a tint, a button
  shrinks; with "Remove animations" nothing shrinks. (T13)
- A main button that can't be used is an outline with its reason above it. (T13)
- With large text, segments stand one below the other and cards about a problem scroll with the page. (T13, T14)
- The seven days stay in one row on the narrowest phones too, where each is 46 dp wide to tap, or a little less. Their
  text grows to 22 sp at most, number keys stay at 36 dp. (T13)
- A sheet comes up within 0.25 s and goes away at once. While it comes up, a tap beside it does nothing. (T14)
- On Android 14 and older the pages reach behind the bars, as they already do on newer ones. (T18)
- Where a phone doesn't know a vibration, it plays the nearest older one. (T04)

## What nobody can check before a real phone is there

What the trial measures: speed, warmth and battery with 3D. An alarm during a real call, real labels and codes, the
camera in real light, movements with a real body, and how loud and bright it is in a dark bedroom (all in `plan.md`,
"For the borrowed phone"). Besides that, how the vibrations feel, what TalkBack, Voice Access and switch access really
do, phone makers' battery savers, a real move to a new phone, and the widget on other makers' home screens.
