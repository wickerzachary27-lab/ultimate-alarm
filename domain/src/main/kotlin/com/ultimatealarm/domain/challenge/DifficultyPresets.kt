package com.ultimatealarm.domain.challenge

/** Math parameters. */
data class MathParams(
    val problems: Int,
    val level: MathLevel,
)

enum class MathLevel { SINGLE_DIGIT_ADD, TWO_DIGIT_MIXED, MULTI_STEP }

data class PhraseParams(
    val caseSensitive: Boolean,
    val maxWords: Int,
)

data class ShakeParams(
    val shakes: Int,
    val thresholdG: Float,
)

data class MemoryParams(
    val sequenceLength: Int,
    val gridSize: Int = 3,
)

data class ColorParams(
    val passPercent: Int,
    val antiCheat: Boolean,
    val tier: Int,
) {
    /** The palette targets are drawn from: tier 1 is the Easy palette, 3 the Hard one (R-307). */
    val paletteDifficulty: Difficulty get() = Difficulty.entries[(tier - 1).coerceIn(0, Difficulty.entries.lastIndex)]
}

data class OcrParams(
    val similarity: Double,
    val stableFrames: Int,
)

data class ActivityParams(
    val steps: Int,
    val reps: Int,
)

/**
 * One table that maps an alarm's [Difficulty] to every challenge's parameters (R-202).
 */
object DifficultyPresets {
    fun math(d: Difficulty): MathParams =
        when (d) {
            Difficulty.EASY -> MathParams(3, MathLevel.SINGLE_DIGIT_ADD)
            Difficulty.NORMAL -> MathParams(3, MathLevel.TWO_DIGIT_MIXED)
            Difficulty.HARD -> MathParams(4, MathLevel.MULTI_STEP)
        }

    fun phrase(d: Difficulty): PhraseParams =
        when (d) {
            Difficulty.EASY -> PhraseParams(caseSensitive = false, maxWords = 6)
            Difficulty.NORMAL -> PhraseParams(caseSensitive = false, maxWords = 10)
            Difficulty.HARD -> PhraseParams(caseSensitive = true, maxWords = 16)
        }

    fun shake(d: Difficulty): ShakeParams =
        when (d) {
            Difficulty.EASY -> ShakeParams(20, 1.6f)
            Difficulty.NORMAL -> ShakeParams(40, 2.0f)
            Difficulty.HARD -> ShakeParams(70, 2.5f)
        }

    fun memory(d: Difficulty): MemoryParams =
        when (d) {
            Difficulty.EASY -> MemoryParams(4)
            Difficulty.NORMAL -> MemoryParams(6)
            Difficulty.HARD -> MemoryParams(8)
        }

    fun color(d: Difficulty): ColorParams =
        when (d) {
            Difficulty.EASY -> ColorParams(passPercent = 70, antiCheat = false, tier = 1)
            Difficulty.NORMAL -> ColorParams(passPercent = 85, antiCheat = false, tier = 2)
            Difficulty.HARD -> ColorParams(passPercent = 93, antiCheat = true, tier = 3)
        }

    fun ocr(d: Difficulty): OcrParams =
        when (d) {
            Difficulty.EASY -> OcrParams(similarity = 0.80, stableFrames = 3)
            Difficulty.NORMAL -> OcrParams(similarity = 0.85, stableFrames = 3)
            Difficulty.HARD -> OcrParams(similarity = 0.90, stableFrames = 3)
        }

    fun activity(d: Difficulty): ActivityParams =
        when (d) {
            Difficulty.EASY -> ActivityParams(steps = 30, reps = 10)
            Difficulty.NORMAL -> ActivityParams(steps = 60, reps = 15)
            Difficulty.HARD -> ActivityParams(steps = 120, reps = 25)
        }

    /** Accessible alternative (R-207): the easiest preset, with Color Hunt's tolerance relaxed further. */
    fun accessibleColor(): ColorParams = ColorParams(passPercent = 55, antiCheat = false, tier = 1)
}
