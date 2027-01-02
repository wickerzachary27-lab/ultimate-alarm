# T31 Type a phrase and Memory in the new look

Status: open · Wave: 5 · Depends on: T22, T25 · Size: large

Goal: In Type a phrase the sentence itself is the field: what is typed right turns light, and the first wrong letter stands on a dark plate. In Memory all nine tiles are in sight in every position of the phone, and one look tells whether to watch or to tap.

Answers:
- U-61, U-99, U-108, U-143, U-145, U-07, U-25, V-30, V-33, M13.
- Partly: U-80 (Latin letters are asked for and full-width ones count. Whoever has a keyboard without any Latin letters ends the alarm with the emergency stop: R-213 offers the replacement only with camera and movement).
- R-361, R-364. It touches R-147, R-154, R-155, R-204, R-207 and R-503.

Design:
- Phrase: `docs/design/screens/ringing-phrase-start.png`, `ringing-phrase-typing.png`, `ringing-phrase-wrong.png`, `ringing-phrase-paste.png`, `turned-ringing-phrase.png`, `still-ringing-phrase.png`, `large-text-small-phone-ringing-phrase.png`, `large-text-small-phone-ringing-phrase-wrong.png`.
- Memory: `ringing-memory-watch.png`, `ringing-memory-tap.png`, `ringing-memory-wrong.png`, `turned-ringing-memory.png`, `still-ringing-memory-watch.png`, `large-text-small-phone-ringing-memory.png`, `large-text-small-phone-ringing-memory-end.png` in the same folder.
- `docs/design/spec.md`: "Type a phrase", "Memory", and in "Motion" the lines "A mistake" and "A Memory tile lights up". Page code: `UA.screens.phrase` and `UA.screens.memory` in `docs/design/assets/code/screens-ring.js`, `.type` and `.tiles` in `look.css` beside it.
- Clock, name, digits, chain and ways out in these pictures are T25's.

Decided here:
- (seen) The cursor always stands at the end, and a mistake is corrected with Delete. A cursor in the middle of a sentence that is half typed and half still to do can't be placed half asleep.
- (seen) "5 words to go" counts the words that aren't finished. The design's page counts a word as done with its first letter and then says "0 words to go" during the last one.
- (seen) Enter with only right letters so far does nothing. It is no mistake to press it.
- (seen) A refused insert is no mistake either: the digits don't shiver and nothing is counted.
- (seen) At most 20 letters more than the sentence are taken, so that a book lying on the keyboard doesn't push the sentence away.
- (seen) The 64 sentences below. They have no apostrophes, because some keyboards replace them by another sign.
- (seen) In Memory the next tap counts at once, even while the last tile is still lit. The design's page drops it, and a fast finger would then make a mistake.
- (seen) "Show again" goes with a wrong tile and comes back on your turn. The picture of the wrong tile still has it, but there is nothing to show again at that moment.
- (seen) On small or split windows the tiles get smaller, down to 48 dp. Under a height of about 350 dp they scroll.
- (heard) With a screen reader, switches or voice control the line stays "Type this sentence" and doesn't count words. The design wants only mistakes to be spoken, and the line speaks each new text.
- A sentence counts as shown when it comes up, not when it is solved. Otherwise the same one would come after an emergency stop.
- If the last five sentences can't be read, any sentence comes. Nothing waits for them.

Change:

**First commit, before anything else:** in `PhraseScreenshotTest.kt` and `MemoryScreenshotTest.kt`, both in `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/`, the pictures `phrase_start`, `phrase_typing`, `memory_watch` and `memory_turn` in `Shape.PHONE`, `TURNED` and `SMALL`, still with the old look. They show the whole screen: `RingingScreen` (T16) called as `RingingRoot` calls it, with `ringState(clock)` from `RingingScreenBehaviourTest.kt`, `clock = ScreenRig.clockAt("06:31")`, in `LookTheme(LookSet.DAYBREAK, LookGround.RINGING)`. `Ring(run)` is the name of that function in each of the two test files. The older pictures without the frame (`phrase`, `phrase_font200`, `phrase_half`, `memory`, `memory_half` and their shapes) go with their tests in the last commit.

Then two halves that don't touch each other: 1 to 5 Phrase, 6 and 7 Memory. Each can be one commit.

1. New `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/Phrases.kt`; the object leaves `PhraseChallenge.kt`.
   - `object Phrases { val easy; val normal; val hard; fun of(level: Difficulty): List<String>; fun pick(level: Difficulty, recent: List<String>, random: Random): String; fun wordCount(phrase: String): Int }`. `pick`: one of the level that isn't in `recent`; if none is left, any of the level. `all` and `forMaxWords` go.
   - Easy, 4 to 6 words: I am awake and ready · Small steps every morning add up · Coffee first, then conquer the world · Get up, stretch, and breathe deeply · Every sunrise is a fresh start · I choose to rise and shine · Open the window and say hello · My feet are on the floor · The day is waiting for me · Up is the only way out · One good breath, then one more · Light in, sleep out · I can rest again tonight · The shower is calling my name · First water, then the news · Today gets my best shot · I am stronger than my pillow · Good things start before noon · My bed has had its turn · Stand tall and smile once · Breakfast tastes better than dreams · The kettle will not fill itself
   - Normal, 7 to 10 words: Today is a good day to start · The bed will still be here tonight · My future self will thank me for getting up now · A quiet morning is worth more than ten more minutes · I open the curtains and let the whole day in · The hardest part of every run is the front door · Nobody has ever missed a bus by being early · I drink a glass of water before anything else · The birds have been awake for more than an hour · My shoes are by the door and so am I · Small plans made at breakfast often last until evening · The first ten minutes decide how the morning goes · I get up once, and then I stay up · A warm blanket is a friend, but not a boss · Fresh air works faster than the second alarm · I said I would get up, and here I am · The sun never asks for five more minutes · Good mornings are made in the kitchen, not in bed · Today I will be early and a little bit proud · Every step away from the bed is a good one · The world looks better from a standing position
   - Hard, 11 to 16 words: the five sentences of today with 12 words and more ("Discipline is …", "The best way …", "Winners wake up …", "Motivation gets …", "Success is …") · Before I look at any message, I will wash my face and open the window · When I get up at the first ring, the rest of the day follows along · On Monday I was tired, on Tuesday I was late, and today I am neither · If the morning feels heavy, I carry it to the kitchen and make some tea · The city is still quiet, and that makes this the best hour of my day · I have never once regretted getting up, only the mornings when I did not · My plan for today is simple: stand up, get dressed, and then see what happens · Anyone can sleep until noon, but it takes some courage to meet the morning early · The night was long enough, the coffee is strong enough, and I am awake enough · By the time the others open their eyes, I will have had my breakfast in peace · Two things I can choose every morning are my socks and the mood I put on · In the time it takes to argue with an alarm, I could have been up twice · The road to the bathroom is short, and every journey begins with a single step · Somewhere a rooster is doing this without any help, and so can I from now on · April or November, rain or sunshine, I put both feet on the floor and stand up · Yesterday is over, tomorrow can wait, and right now I am going to get up

2. `PhraseChallenge.kt` and `DifficultyPresets.kt` in the same folder
   - `PhraseParams` gets `val level: Difficulty` as its third field; `caseSensitive` and `maxWords` keep their values.
   - `class PhraseChallenge(params: PhraseParams, recent: List<String> = emptyList(), random: Random = Random.Default, private val dictation: Boolean = false)`, `phrase = Phrases.pick(params.level, recent, random)`.
   - `fun clean(input: String): String`: U+FF01 to U+FF5E become the normal sign (code minus 0xFEE0), U+3000 a space; runs of white space become one space; none at the start. What `correctPrefix` and `submit` compare goes through it too.
   - `fun firstWrong(input: String): Int?`: place in `clean(input)` of the first letter that isn't the one in `phrase`, capitals as today; null while all is right.
   - `fun wordAt(place: Int): String`: the word of `phrase` with as many spaces before it as `phrase` has before `place`, without comma and colon. At a space it is the word before it, beyond the end the last one.
   - `fun wordsLeft(input: String): Int`: words of `phrase` minus the spaces in the right part of the input.
   - `typing(input)` (T22): share as before; if the input is the whole sentence, it calls `submit`. So it counts as soon as it is right (R-361).
   - `acceptEdit(old, new)`: always true with `dictation`, otherwise as today (at most 12 letters at once). No word above is longer than 11 letters, so a keyboard that enters whole words still works.

3. The last five sentences
   - `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ChallengeServices.kt`: `fun recentPhrases(): List<String> = emptyList()`, `fun keepPhrase(phrase: String) = Unit`. Default bodies, so that no fake in a test breaks.
   - `app/src/main/kotlin/com/ultimatealarm/app/ring/StatsChallengeServices.kt`: new `class RecentPhrases(private val prefs: () -> SharedPreferences)` with `read()` and `keep(phrase)`: key `recent_phrases`, newest first, at most five, each once, one on a line, `apply()`. Everything in `runCatching`: before the first unlock Android throws here. `StatsChallengeServices(stats, scope, phrases: RecentPhrases? = null)` (T26 made `scope`) hands both calls on, and reads once in `scope` when it is made, so that the file is loaded before the sentence is asked for.
   - `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingActivity.kt`, only the line that makes the services: `StatsChallengeServices(stats, phrases = RecentPhrases { getSharedPreferences("challenges", MODE_PRIVATE) })`.
   - The file `challenges` holds only the app's own sentences. It is in no backup, because `backup_rules.xml` and `data_extraction_rules.xml` name what is saved. What somebody types is never stored or logged.

4. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/PhraseTask.kt`, drawn anew. `PhraseTask(args)` calls `internal fun PhraseTask(args: TaskArgs, hands: Boolean)`.
   - `hands`: `args.assistive` and a switch-access service is on: `AccessibleAlternatives.assistiveTechOn(touchExploration = false, enabledServiceIds = …)`, ids as `rememberAssistiveTechOn` in `ChallengeHost.kt` reads them. Voice control counts here too as soon as T51 adds it to that function. With `hands` the challenge is `PhraseChallenge(DifficultyPresets.phrase(EASY), recent, args.run.random, dictation = true)`, otherwise with the alarm's difficulty and without dictation.
   - Made inside `args.run.challenge(args.step, PHRASE) { … }`, and `keepPhrase` is called there, so once for each step and not for each turn of the phone. `FinishWhenSolved(args, challenge)` as before; `RingingTheme` goes.
   - One call: `FrameSlots(FrameLayout.TYPING, message = …) { Sentence(…) }` (T25).
   - **The field** is a `BasicTextField` with a `TextFieldValue`, `singleLine = true`, `readOnly` once solved. Its own text is transparent and its own cursor too; `decorationBox` draws the sentence. Don't use a `VisualTransformation` for the sentence: it would hand the letters that aren't typed yet to the screen reader and to tests as if somebody had typed them.
   - Each change: `args.onInteract()`; the same text: only put the cursor back to the end, keeping the `composition`; `acceptEdit` false: keep the old value, `refused += 1`; longer than the sentence by more than 20: keep the old value; otherwise `refused = 0`, store it in `args.run.typed(args.step)`, then `challenge.typing(text)`.
   - Enter (`ImeAction.Done`, `onDone`): `onInteract()`, and `challenge.submit` only if `firstWrong` isn't null. Giving `onDone` also keeps the keyboard open, which the default would close.
   - Keyboard: `KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, KeyboardType.PasswordVisible, ImeAction.Done, hintLocales = LocaleList("en"))`. `PasswordVisible` means no suggestions, and a screen reader still speaks the keys (U-61).
   - Latin letters: Compose has no option that asks for them together with `PasswordVisible`, so around the field stands `InterceptPlatformTextInput { request, next -> next.startInputMethod(LatinKeyboard(request)) }`. `internal class LatinKeyboard(request: PlatformTextInputMethodRequest) : PlatformTextInputMethodRequest` calls the one it got and adds `EditorInfo.IME_FLAG_FORCE_ASCII` to `imeOptions`.
   - Open from the start: each time `LocalWindowInfo.current.isWindowFocused` becomes true, `requestFocus()` and `LocalSoftwareKeyboardController.current?.show()`. Without waiting for the window the request is lost over the lock screen. Whoever closes the keyboard gets it back with a tap on the sentence.
   - Message, the first that fits: solved: `Right` "Good morning!" · `refused > 0`: `Wrong("Please type it, pasting isn’t allowed", times = refused)` · `firstWrong` isn't null: `Wrong("Check the word “will”", times = failures)` · nothing typed, or `args.assistive`: `Plain` "Type this sentence" · otherwise `Plain` "5 words to go".
   - From a font scale of 1.3 the line stands beside the clock and is short: "“will”", "No pasting", "5 to go", and nothing at the start.

5. The sentence, in `LayoutDirection.Ltr` with `textDirection = TextDirection.Ltr`, from the left
   - Text drawn: `clean(typed)`, then `phrase` from that length on. `Look.type.text36`, line height 1.24; `text24` in WIDE and LOW (`LocalFrameShape`), from a font scale of 1.3, and for more than 60 letters.
   - Right letters: on a bar in `lit` for each line, 1.14 em high, corner 8 dp, text in `litInk`. The first wrong letter: on a plate in `error`, 3 dp wider at both sides, corner 8 dp, text in `errorInk`; a wrong space is drawn as "␣". What was typed after it: underlined, 3 dp thick, 5 dp below. The rest: `ink`. Draw bars and plates behind the text from the `TextLayoutResult`.
   - The cursor: a box of 4 dp × 1 em in `ink`, corner 2 dp, after the last typed letter, with the tag `PhraseTags.CARET`. It doesn't blink, so the screen can rest (Q-19). After each letter it is brought into view with one line below it (`BringIntoViewRequester`), because with large text and a keyboard only two lines are in sight.
   - Screen reader: the field is one stop, `contentDescription` "Type: My future self will thank me for getting up now". The drawn text has `clearAndSetSemantics { }`.
   - New `app/src/main/res/values/strings_phrase.xml`: `phrase_start` "Type this sentence" · `phrase_to_go` (plural) "%1$d word to go", "%1$d words to go" · `phrase_to_go_short` "%1$d to go" · `phrase_wrong` "Check the word “%1$s”" · `phrase_wrong_short` "“%1$s”" · `phrase_paste` "Please type it, pasting isn’t allowed" · `phrase_paste_short` "No pasting" · `phrase_done` "Good morning!" · `phrase_spoken` "Type: %1$s".

6. `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/MemoryChallenge.kt`: a wrong tile sets the progress to 0 in the same new value of `state` as the failure, `state.value.copy(progress = 0f).failed(…)`. Two values one after the other would let the digits move twice.

7. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/MemoryTask.kt`, drawn anew
   - Local state, only for the eye: `lit: Int?`, `wrong: Int?`. Everything that counts is in the challenge.
   - The effect that shows the sequence, as T22 left it (a new sequence, a replay, a new screen): while the phase is SHOWING: if `wrong` isn't null, wait 1,300 ms and clear it; 700 ms; for each tile 600 ms on and 250 ms off; `challenge.shown()`.
   - A tap: `args.onInteract()`; compare `failures` before and after `challenge.tap(n)`. Higher: `wrong = n`. Otherwise the tile is `lit` for 220 ms; the next tap takes the light with it. A tap while the sequence is shown changes nothing, also the one of a second finger right after a mistake.
   - `FrameSlots(FrameLayout.KEYS, …, fresh = challenge.sequence)`. Where things stand:

     | `LocalFrameShape` | Message | Tiles | "Show again" |
     |---|---|---|---|
     | TALL | `message` | `side` | `side`, 12 dp below |
     | WIDE | `message` | `side`, centred | `task` |
     | LOW | `title`, as `MessageLine(…, size = LARGE)` of T21, with `message = null` | `task` | `task`, 12 dp below |

     In LOW the frame would put the message below the tiles. There it would be out of sight.
   - Side of the square of nine: TALL: the width, at most 359 dp (three tiles of 113 and two gaps of 10). WIDE: the smallest of width, height minus 16 dp, and 359 dp, or 282 dp in a window under 480 dp high. LOW: the smallest of width, 359 dp, and 0.42 × the height of the window without bars, but at least 160 dp. Gap 10 dp, under 300 dp 8 dp.
   - Tiles, corner 24 dp. Watching: outline 3 dp in `edge`. Your turn, and while `wrong` is shown: filled with `pad`. Lit: `lit` with an outline of 3 dp in `ink`, 5 % larger. Wrong: `lit` with that outline, `icon_cross` 44 dp in `litInk`, turned by −8°. Size and tilt only with `LocalMotion` (T04). No ripple and nothing that shrinks. Nothing vibrates (R-147).
   - Names: "Tile 5, row 2, column 2", role button, `disabled()` while watching. Tags `RingingTags.tile(n)` and `Lit` (T22) stay; `Lit` is true for a tapped tile too. What is shown is spoken as "Tile 5" by an assertive live region, as today.
   - "Show again": `SecondButton` (T13), at most 360 dp wide, tag `SHOW_AGAIN`, only there on your turn. Its place stays empty otherwise, so that nothing jumps.
   - Message: watching `Plain` "Watch"; your turn `Plain` "Your turn, 3 to go"; after a mistake, for 1.3 s, `Wrong("Wrong tile. Here is a new sequence", times = failures)`; solved `Right` "Perfect memory!". `largeMessage = true` except for the mistake. From a font scale of 1.3: "Watch", "3 to go", "Wrong tile", "Done".
   - New `app/src/main/res/values/strings_memory.xml`: `memory_watch` "Watch" · `memory_turn` "Your turn, %1$d to go" · `memory_turn_short` "%1$d to go" · `memory_wrong` "Wrong tile. Here is a new sequence" · `memory_wrong_short` "Wrong tile" · `memory_done` "Perfect memory!" · `memory_done_short` "Done" · `memory_again` "Show again" · `memory_tile` "Tile %1$d, row %2$d, column %3$d" · `memory_shown` "Tile %1$d".

Provides:

    // com.ultimatealarm.domain.challenge
    object Phrases { val easy: List<String>;  val normal: List<String>;  val hard: List<String>;  fun pick(level: Difficulty, recent: List<String>, random: Random): String }
    class PhraseChallenge(params: PhraseParams, recent: List<String> = emptyList(), random: Random = Random.Default, dictation: Boolean = false) : Challenge {
        fun clean(input: String): String;  fun firstWrong(input: String): Int?;  fun wordAt(place: Int): String;  fun wordsLeft(input: String): Int }
    // ChallengeServices
    fun recentPhrases(): List<String> = emptyList();  fun keepPhrase(phrase: String) = Unit

- Stored: preferences `challenges` in normal storage, key `recent_phrases`, five sentences at most, in no backup. The privacy text needn't name it: it says nothing about a person.
- `PhraseParams.maxWords` stays the longest sentence of its level (T46 shows it in the editor).
- After a wrong tile `share` is 0 in the same moment. `SHOW_AGAIN` is there only on your turn, never disabled.

Leave alone: `ChallengeHost.kt`, `RingingTags.kt`, `AccessibleAlternative.kt`, everything in `ui/ringing/`. "Getting louder" is T51's. Both challenges never run before the first unlock: there it is always Math (R-205).

Tests first:

`domain/src/test/kotlin/com/ultimatealarm/domain/challenge/PhraseChallengeTest.kt`
- `atLeastTwentyForEachLevel`: each list has 20 or more; 4 to 6, 7 to 10, 11 to 16 words; only A to Z, a to z, space, comma, colon; no word longer than 11 signs; no sentence twice in all three lists, capitals ignored. R-361, U-108. Today 6, 3 and 4 can come. It takes the place of `phraseLengthGrowsWithDifficulty`.
- `noneOfTheLastFiveComesAgain`: 300 times `pick` for each level, with the last five as `recent`: never one of them, always one of the level. With all sentences as `recent` one still comes. R-361.
- `itCountsWithTheLastLetter`: type "My future self …" letter by letter through `typing`: not solved before the last one, solved with it, `share` 1. R-361. It takes the place of T22's `typingMovesTheShareButNeverEnds`, whose rule ends here.
- `fullWidthLettersCount`: "Ｍｙ　ｆｕｔｕｒｅ": `firstWrong` null, `clean` "My future". R-361, U-80. Today the first letter is wrong.
- `theWrongWordIsNamed`: "my future self wull" → 16, `wordAt(16)` "will"; "my futuree" → 9, "future"; `wordAt(100)` "now". `wordsLeft("my future self w")` is 7, `wordsLeft("")` 10. U-99.
- `withSwitchAccessAWholeSentenceIsTaken`: `dictation = true`: `acceptEdit("", phrase)` is true; without: false. R-361.
- Guards, as they are: `phraseCaseSensitiveOnHard`, `phraseCaseInsensitiveOnNormalAndToleratesSpaces`, `pasteIsRejected`.

`domain/src/test/kotlin/com/ultimatealarm/domain/challenge/MemoryChallengeTest.kt`
- `aMistakeTakesTheProgressAtOnce`: Easy, two right tiles, a wrong one, all values of `state` collected: the last has `failures` 1 and progress 0, and none has `failures` 1 with more. V-30, R-364. Today 0.5.
- Guards: `memoryLengthsPerDifficulty` (4, 6, 8 on nine tiles), `memoryMistakeRestartsWithNewSequence`, `memoryReplayKeepsSequence`.

`PhraseScreenshotTest.kt`, with `Ring(run)` and `run.challenge(0, PHRASE) { PhraseChallenge(DifficultyPresets.phrase(NORMAL), random = pick(text)) }`; `pick(text)` is a `Random` whose `nextInt(until)` gives the place of the sentence. Typing goes word by word into the node with `hasSetTextAction()`.
- `theKeyboardHasTheFieldAtOnce`: the field has the focus without a tap. U-143. Today it hasn't.
- `itEndsWithTheLastLetter`: after the last word `onSolved` was called once, without Enter. Today nothing happens before "Submit".
- `itNamesTheWrongWord`: "my future self wu": MESSAGE says "Check the word “will”"; one delete: "7 words to go". U-99.
- `enterIsAMistakeOnlyIfSomethingIsWrong`: "my fut", `performImeAction()`: `failures` 0; "my fux", again: 1, and the text stays.
- `pastingIsRefusedAndSaid`: the whole sentence at once: the field is empty, MESSAGE says "Please type it, pasting isn’t allowed", `failures` 0; then "m": "10 words to go". U-145. Today nothing is said.
- `withSwitchAccessItIsShortAndMayBeDictated`: `PhraseTask(taskArgs(PHRASE, HARD), hands = true)`: the sentence is in `Phrases.easy`, and entering it at once in small letters solves it. R-361.
- `theCursorStaysAtTheEnd`: "my", `performTextInputSelection(TextRange(0))`, " f": the field holds "my f".
- `theCursorIsInSight`: a Hard sentence in `Shape.SMALL` with 250 dp of `ime()` (insets as in T25's `theWaysOutStandAboveTheKeyboard`), 50 letters typed: `CARET` lies between clock and ways out.
- `onlyMistakesAreSpoken`: with `assistive`: the field is called "Type: " and the sentence, and after "my future " MESSAGE is still "Type this sentence"; after "x" it names the word.
- `latinLettersAreAskedFor`: `LatinKeyboard` around a request that sets `inputType` 145: the connection is the same, `inputType` is 145, `IME_FLAG_FORCE_ASCII` is set. U-80, U-61.
- `theLastFiveAreKept`: `RecentPhrases` with real preferences: six kept: `read()` gives the last five, newest first. With `prefs` that throws: empty, and `keep` doesn't throw.

`MemoryScreenshotTest.kt`, with `Ring(run)`, Normal, `Random(1)`, `mainClock.autoAdvance = false`. The turn begins after 5,800 ms.
- `allNineTilesAreInSight`: in `Shape.ALL` and in 360 × 592, 411 × 450 and 568 × 320 dp: each tile lies whole inside the window without scrolling, is square and at least 48 dp. U-07, R-364. Today rows two and three are outside in TURNED.
- `youSeeWhoseTurnItIs`: at 3,000 ms "Watch", no `SHOW_AGAIN`, every tile disabled; at 6,000 ms "Your turn, 6 to go", `SHOW_AGAIN`, every tile enabled. U-25.
- `aTappedTileLightsUp`: after a right tap `Lit` is true at 100 ms and false at 300. Two right taps 50 ms apart: "Your turn, 4 to go". U-25. Today a tap never lights.
- `aWrongTileStartsAgainFromZero`: two right, one wrong: at once `share` 0, "Wrong tile. Here is a new sequence", no `SHOW_AGAIN`; no tile lit at 1,900 ms; at 2,100 ms the first one of the new `sequence`. Today it starts after 700 ms.
- `showAgainCostsNothing`: three right, `SHOW_AGAIN`: "Watch", the same `sequence`, `failures` 0. R-364. Guard for the last two.
- `turnedDuringAMistake`: wrong, 500 ms, `recreate(Shape.TURNED)`, 7,000 ms: it is your turn. Guard: a sequence that stands still would leave the tiles closed.

`LookContrastTest` (T04) already holds `pad` on `ground` and `lit` on `pad` in all three sets (V-33). Nothing is added.

Pictures in `app/src/test/screenshots/`: `phrase_start` and `phrase_wrong` in `Shape.ALL`, `phrase_typing`, `phrase_paste`, `phrase_hard`; `memory_watch` and `memory_turn` in `Shape.ALL`, `memory_tap`, `memory_wrong` (400 ms after the tap), `memory_wrong_still` with `Phone(noAnimations = true)`, `memory_turn_cobalt`, `memory_turn_graphite`. Those of Phrase get 290 dp of `ime()` upright, 206 turned and 250 in SMALL. Every picture that shows Phrase or Memory is recorded anew with its own test and looked at; only sentence or tiles, message and "Show again" may differ. Merge `main` in first, whichever of T30 and T32 came before: they change other parts of the same pictures, and a picture that is new here would fail only after the merge.

Check by hand, beyond step 6 of `docs/prompts/4-build.md`, on the emulator with Gboard:
1. Ring with Type a phrase over the lock screen with a PIN: the keyboard is open by itself, both ways out stand above it. `adb shell dumpsys input_method | grep -m1 "imeOptions"`: `inputType=0x91 imeOptions=0x82000006`. Type with `adb shell input text "my%sfuture"`, make a mistake, press Enter, correct it, finish: silent at once.
2. Close the keyboard with Back: the alarm goes on; a tap on the sentence opens it again. Turn the phone in the middle of a word and go on typing.
3. Hold down the emergency stop, answer the sum wrong, go back: the sentence is as it was and the keyboard opens.
4. Gboard's clipboard with a long text: it is refused, and the line says so.
5. Two alarms in a row with Type a phrase: two different sentences. `adb shell run-as com.ultimatealarm.app.debug cat shared_prefs/challenges.xml` has both and nothing that was typed.
6. Memory upright, turned and in split screen: all nine tiles are in sight. Record a mistake (`adb shell screenrecord`) and look at single frames: tile, line and digits change together.
7. TalkBack or Switch Access, if the image has the Android Accessibility Suite. If it hasn't, only the tests hold it, and nobody hears the keyboard speak before 1.0. Keyboards without Latin letters can't be shown on the emulator either.

Documents: only this brief. R-361 and R-364 in `docs/SPEC.md` are written. For T58 to collect: `CHANGELOG.md` "Type a phrase has 64 sentences and ends with the last right letter. Memory shows all nine tiles in every position."; the new names for `docs/STRINGS.md`; the number in `HardcodedTextTest` can go down.

Done when:
- All tests above are green, and each but the guards was seen failing for the reason given.
- `ChainStepStateTest` and `ChainStepOnceTest` (T22) are green on an emulator with 320 × 640 and unchanged.
- `grep -rn "RingingTheme\|OutlinedTextField\|LinearProgressIndicator" app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/PhraseTask.kt app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/MemoryTask.kt` finds nothing.
- In `RingingActivity.kt` one line has changed, and no file of `ui/ringing/`.
- Steps 1 to 6 by hand ended as described; the line of step 1 and the file of step 5 are in the pull request, with the pictures beside the design's.

Found on the way: (filled in by the builder)
