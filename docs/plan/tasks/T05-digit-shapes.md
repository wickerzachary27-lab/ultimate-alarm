# T05 The digits as shapes, poses and springs

Status: open · Wave: 1 · Depends on: none · Size: medium

Goal: nothing to see yet. `:domain` knows what each digit looks like, how the digits of a time lie, tumble, get up, stand and wave, and when they have
come to rest. T15 draws that flat, T17 in 3D, and both show the same pose at the same moment.

Answers:
- Partly: V-21 (what a mistake and a new minute do to the digits is here; T25 starts it while ringing), Q-19 (every movement here has an end; T15 stops
  drawing then, T25 uses it, T57 measures it on a phone).

Design:
- `docs/design/spec.md`: "The idea", "Time", "Motion" (the rows with digits, and "The digits rest").
- `docs/design/assets/code/scene.js`: `LINES`, `arc`, `bezier`, `spring`, `PLACES`, `COLON`, `SLEEP`, `crowd`. The shader below them is T17's, `flat` is T15's.
- `docs/DECISIONS.md`: ADR-035, ADR-037, ADR-041.

Decided here:
- **Plain numbers.** No clock, no random numbers, nothing from Android or Compose. Whoever draws asks "where is everything at this moment?". So 3D can take over in the
  middle of a movement, and a test without a screen can prove that no digit leaves its place.
- **Steps of 1/240 s, counted from the first `at`.** So 60 and 120 pictures a second show the same movement, and pictures in tests are equal to the pixel.
- (seen) **Everything ends (Q-19).** `scene.js` sways for ever; here each movement fades out and lands exactly on the resting pose. While ringing, the digits tumble at full
  strength for 0.9 s and fade out until 1.5 s. They lie still after about 1.8 s, each in its own pose: −30°, 36°, −28°, 26°.
- (seen) The two dots of the colon lie side by side at rest, 14 units left and right of their place. In `scene.js` they never rest; at rest in one spot they would
  look like one dot.
- (seen) In a mistake a lying digit swings towards standing first. The other way the outer ones would leave the picture.
- (seen) In RISING the lying digits start a little closer to the middle than in `scene.js` (12, 4, −4, −12 units). On its page the outer two are cut off by 2 units.
- (seen) When the number of digits changes (9:59 to 10:00 in 12-hour form) everything stands in its new place at once. The first digit would otherwise fly in from
  outside the picture and far past its place.
- (seen) They tumble at the same height everywhere. The design's pages for a low place (a phone lying on its side, a chain, a phrase) halve it, but nothing needs that: `DigitField` always leaves 186 units of height, and no movement is higher.
- Standing digits are turned a little in depth, as `scene.js` shows them with motion off. Flat drawing doesn't show it; 3D needs it to look solid.
- After a stall the springs count at most 0.05 s, as in `scene.js`, so that nothing jumps. What has a length of its own (tumbling, turning, waving, breathing) goes
  on in real time, so that a slow phone doesn't tumble longer than the 2 s of ADR-037.

Change (all new; package `com.ultimatealarm.domain.digits`, folder `domain/src/main/kotlin/com/ultimatealarm/domain/digits/`). Units are those of `scene.js`: dp of a phone
390 wide, x to the right with the middle at 195, y up, the floor at 0, z towards you. Angles are in radians, in the tables below in degrees.
- **`DigitShapes.kt`**: `DigitPoint`, `DigitShapes`. `lines(d)` holds the finished points of `LINES`: `arc` in steps of at most 9°, `bezier` with 17 points, 9 is 6 turned by
  180°. Build them once.
- **`DigitPoses.kt`**: `CrowdPose`, `CrowdState`, `DigitPose`, `DigitField`, `DigitPoses`, and an internal function that gives a body's target for a moment, used by `resting` with
  every movement at zero and by `DigitCrowd` with the movements of the moment. One function for both, so that the end of a movement can't differ from the resting pose.

  | n digits | standing x | lying x while ringing | colon x |
  |---|---|---|---|
  | 4 | 65, 143, 247, 325 | 74, 146, 244, 316 | 195 |
  | 3 | −3000, 91, 195, 273 | −3000, 91, 190, 284 | 143 |

  With foot(a) = 29·|cos a| + 37.5, i = the body (0 to 3), p = i − (4 − n) = its place, k = 0 or 1 for the lower and upper dot, and ± = minus for even i, plus for odd i:
  - *Stands* (STANDING, or RINGING with p < floor(done·n + 0.0001)): y 66, z 0, rz 0, ry 9°·sin(0.32 + i). Dots, once all stand: y 40 + 52k, z 0.
  - *RINGING, lies*: t = seconds since the ring began, so every ring tumbles alike. a = (−30, 36, −28, 26)° + 24°·e·sin(w/2 + 0.7), w = 5.6·t + 1.9·i; x + 4·e·sin(w/2); hop = e·|sin w|; y foot(a) + 30·hop; z −37 or 37 (±);
    ry 11°·e·sin(0.37·w + i); rx 7°·e·sin(w/2); stretch 1 + e·(0.09·hop − 0.06). Dots: colon x − 14 or + 14, moved by e·5·sin(2.3·t + k) towards the middle and back, y 13 + 92·e·|sin(3.1·t + 1.3·k)|, z 0.
    e is 1 until 0.9 s after the ring began, then falls smoothly (q²·(3 − 2q)) to 0 at 1.5 s. At rest e = 0.
  - *RINGING with `between`, p = the next one*: q = done·n − floor(done·n); a = ±(86 − 70·q)°; standing x + (24, 8, −8, −24)·(1 − q); y foot(a); z 46·(1 − q).
  - *RISING*: q = clamp(1.25·done − 0.08·p); a = ±90°·(1 − q); standing x + (12, 4, −4, −12)·(1 − q); y foot(a); z ±36·(1 − q). Dots: q = clamp(1.25·done − 0.1);
    x −16 or + 16·(1 − q) from the colon; y 13 + (27 + 52k)·q; z 66·(1 − q).
  - *ASLEEP*, as x, y, angle, z (0 for y means foot(a)): four digits (88, 37, −90°, 0), (182, 0, 38°, 0), (301, 37, 90°, −6), (306, 111, −97°, 4); three digits
    (−3000), (112, 0, −38°, 0), (226, 37, 90°, −6), (236, 111, −97°, 4). ry 6° for even, −7° for odd i; rx −5°, the last one 9°. Dots: x 214 (three digits: 158) + 29k, y 13, z 54 − 8k.
    With breath b: angle + 1.6°·b, y + 0.8·b, stretch 1 + 0.018·b.
- **`DigitSprings.kt`**, internal: one spring for each of x, y, z, rz, ry, rx, stretch: v += ((target − x)·210 − 15·v)/240, x += v/240. ASLEEP 46 and 9.5. Floor after each step: a digit
  not below 0.93·foot(rz), then v = max(v, −0.3·v); a dot not below 13, then v = 0.4·|v|.
- **`DigitCrowd.kt`**: `DigitCrowd`. It begins at rest, except in RINGING, where it begins to tumble. Setting `state` from another pose to RINGING tumbles too; the other pose
  changes go by spring.
  - `rep()`: y of all four digits gets +300 units/s. `mistake()`: rz gets 7 rad/s, for a lying digit towards 0, for standing ones in turns left and right. Neither does anything in
    ASLEEP: no screen needs it there, and the softer spring of the heap would take longer than 1 s.
  - For `wave()` and `breathe()`, t = seconds since the call.
  - `wave()`, in STANDING only: w = sin(2.5·t − 0.55·i), h = max(0, w)²; y + 17·h, rz 3°·w, stretch + 0.05·h, all times a strength that rises for 0.3 s and falls from 1.5 to 2 s.
  - `breathe()`, in ASLEEP only: u = clamp((t − 0.2·i)/6), b = sin(2π·u)·sin(π·u).
  - A digit that changes turns once in 0.6 s: ry + 2π·s, y + 20·sin(π·turn), s = the smoothed share; from 90° on it is the new digit. Both
    are added to the finished body after its springs, not to their targets; through the springs it would rise higher than the field. If it changes again meanwhile, it turns once more afterwards.
  - An event begins with the next `at`. At rest means: no movement above is under way, every value is within 0.3 units or 0.005 rad of its target and slower than 6 units/s or 0.1 rad/s. Then
    all values are set to the target and `resting` becomes true, until something changes.
  - With `still`, `at` gives `resting(state)` and events do nothing, also later. Setting `still` during a movement ends it with the next `at`.
- The bodies are made for one thread. T17 draws on another one and takes the finished list, which never changes after it was given out.

Provides (to T15 and T17; every screen uses T15's `Digits` instead):

```kotlin
data class DigitPoint(val x: Float, val y: Float)
object DigitShapes { const val THICKNESS = 33.6f; const val DOT_RADIUS = 13f; fun lines(digit: Int): List<List<DigitPoint>> }
    // middle lines around (0, 0), within 24 x 52 to each side; drawn THICKNESS wide with round ends they are the digit

enum class CrowdPose { ASLEEP, RINGING, STANDING, RISING }
data class CrowdState(val digits: String, val pose: CrowdPose, val done: Float = 0f, val between: Boolean = false)        // digits: "0630" or "630"
data class DigitPose(val digit: Int?, val x: Float, val y: Float, val z: Float, val rz: Float, val ry: Float, val rx: Float, val stretch: Float)
    // digit: what this body shows right now (it changes in the middle of a turn); null: a dot of the colon. rz turns in the picture, ry and rx in depth
data class DigitField(val units: Float, val floor: Float) { companion object { fun of(width: Float, height: Float, least: Float = 390f): DigitField } }
    // units across the width = max(least, 208 * width / height); floor from the top edge = height * units / width - 22; the middle is always x = 195
object DigitPoses { fun resting(state: CrowdState): List<DigitPose>; fun colon(count: Int): Float }        // colon: its x with 3 or 4 digits

class DigitCrowd(start: CrowdState, still: Boolean = false) {
    var state: CrowdState; var still: Boolean
    fun at(seconds: Double): List<DigitPose>      // moves on to this moment; time never runs back
    val resting: Boolean                          // the next `at` would give the same list
    fun rep(); fun mistake(); fun wave(); fun breathe()
}
```

- Always six bodies: four digits, then two dots, the lower one first. With three digits the first body is far outside (x = −3000).
- `done` is cut to 0..1. While ringing floor(`done` × count) digits stand, so nobody has to round.
- At rest at most 2 s after a ring starts; 1 s after a step, a rep, a mistake or a new minute; 2 s after a change to RINGING, because it tumbles; 1.5 s after any other change of pose;
  3 s after `wave()`; 7 s after `breathe()`.
- With `least` 390 no body ever reaches more than 2 units over an edge of its field, and never over the top. With `least` 372 (x from 9 to 381) that holds while the pose is RINGING or STANDING or changes between
  the two; for RISING and ASLEEP take 390 or more.

Leave alone:
- Drawing, sizes on the screen, colours, battery saver, "Remove animations", spoken words: T15. The shader and its table of distances: T17.
- When a step, a rep or a mistake happens: T25 and the challenge tasks. The time's text and its digits: T07.
- The launcher icon uses the same shapes, but as finished files: T14.

Tests first (give the names empty bodies first, `at` returning six bodies at 0):
- **`domain/src/test/kotlin/com/ultimatealarm/domain/digits/DigitShapesTest.kt`**
  - `everyDigitHasItsShape`: for 0 to 9 the number of lines, and the first and last point of each, equal a table in the test, copied from `scene.js`. Fails: no lines.
  - `nineIsSixUpsideDown`; `linesStayInsideTheirBox` (|x| ≤ 24, |y| ≤ 52); `linesHaveNoGaps` (neighbours within a curve at most 8 apart; straight strokes are excepted). Each one first wants at least one line with two points for
    every digit it looks at, so they fail now; without that they would pass with no lines at all.
- **`domain/src/test/kotlin/com/ultimatealarm/domain/digits/DigitCrowdTest.kt`**. "For both" means "0630" and "630".
  - `restingPosesAreTheDesigns`: for both, the six bodies of ASLEEP, STANDING, RINGING with 0, 0.5 and 1, RISING with 0, 0.56 and 1, against a table of x, y and angle. Fails now.
  - `aRingTumblesAndRests` (Q-19): for both, at 0.5 s some digit is more than 10 units or 8° from its resting pose; at 2 s `resting` is true and `at` equals `DigitPoses.resting`. Fails now.
  - `everythingElseRests` (Q-19): from rest, each of step, rep, mistake, new minute, `between` step within 1 s; each change of pose within 1.5 s, to RINGING within 2 s; `wave` within 3 s, `breathe` within 7 s. Each
    one moves something first. In ASLEEP a rep and a mistake move nothing. Fails now.
  - `restIsExact`: 10 s later `at` returns an equal list and `resting` is still true. A guard, like `sixtyAndOneHundredTwentyAreEqual`, `aStallDoesNotJump` and `timeNeverRunsBack` below: six bodies that stay at 0 pass them. They guard the
    steps of 1/240 s, the limit of 0.05 s and the end of a movement against a later change.
  - `aStepStandsUp`: done 0 to 0.5 with "0630" makes the first two stand; 0.49 only one; with "630" 0.34 makes one; 0.9999 never four, 1 always all (the 0.0001 in the rule is room for
    rounding, so that 3 of 4 steps count as three). Done 0.5 to 0 lays them down (Memory's mistake). Fails now.
  - `betweenGrowsWithTheCount`: with `between`, done 0.05, 0.1, 0.2 give a growing height for the first digit, none of them standing. Fails now.
  - `aMistakeFellsNobody` (V-21): all standing, after `mistake()` each digit turns by more than 3° and none by more than 30°, and the same digits stand at rest. Fails now: nothing moves.
  - `aNewMinuteTurnsOnlyWhatChanged` (V-21): "0630" to "0631": only the last body's `ry` passes 90°; its `digit` is 0 before and 1 after that; the others stay. "0959" to "1000" turns all
    four; "959" to "1000" has all in place at the next `at`. Fails now.
  - `nothingLeavesItsPlace`: for both (with "630" without the first body, which is far outside), every 1/60 s for 4 s, with half the width of a body as 20·|cos rz| + 50·|sin rz| + 16.8 (dots 13) and half its height as 20·|sin rz| + 50·|cos rz| + 16.8. Every pose change, and ring, step, rep,
    mistake, minute (one digit and all four) each at 0.3, 0.6 and 3 s: within −2 and 392, and at most 186 high (that is `DigitField.of` at its lowest). Within 7 and 383 while the pose is RINGING or STANDING or changes between the two, `between`
    included. Fails now: bodies at 0 lie half outside. Later it fails if the mistake's first swing goes outwards.
  - `sixtyAndOneHundredTwentyAreEqual`: at each whole second the same lists. `aStallDoesNotJump`: a gap of 0.5 s in a step moves nobody more than 25 units. `timeNeverRunsBack`: an earlier moment returns the last list.
  - `stillMovesNothing`: with `still`, every event and every change gives the resting pose at the next `at`, `resting` is true, and setting `still` during a tumble does the same. The pose is compared with the table of
    `restingPosesAreTheDesigns`, so it fails now.
  - `theFieldFits`: 390 × 262 gives 390 units and floor 240; 172 × 84 gives 425.9 and 186; 411 × 120 gives 712.4 and 186; `least` 372 in 372 × 400 gives 372 and 378. Fails now.
- Numbers from a trial run with these formulas, to compare with: ring at rest after 1.77 s, step 0.60, rep 0.50, mistake 0.59, ringing to heap 1.07, rising to heap 1.39, wave 2.0, breath 6.6. RINGING and STANDING reach from 7.9 to 377.3; the
  widest are asleep to rising (391) and rising to ringing (2.9). Highest: 185.3, all four digits turning 0.6 s after a ring began; without a turn 171.3. Single tenths may differ.

Check by hand: nothing to see or hear in the app. What is drawn with these numbers is checked in T15.

Documents:
- This brief. Nothing for T58: the decision stands in `docs/DECISIONS.md` already, and no requirement is met before T15.

Done when:
- The full check from `CLAUDE.md` is green, `:domain:koverVerify` included.
- All tests above exist and pass; each one that isn't called a guard was seen failing first.
- `git diff --stat origin/main...HEAD` shows only files in the two `digits` folders and this brief; none of them imports `android`, `androidx` or `java.time`.

Found on the way:
