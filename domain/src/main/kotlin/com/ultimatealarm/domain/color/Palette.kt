package com.ultimatealarm.domain.color

import com.ultimatealarm.domain.challenge.Difficulty
import java.time.Duration
import java.time.Instant
import kotlin.random.Random

/** A target color: everyday objects in most homes come close to it (R-307). */
data class NamedColor(
    val name: String,
    val hex: String,
    val difficulty: Difficulty,
) {
    val rgb: Rgb get() = Rgb.parse(hex)
}

/** Curated, findable palette. Easy = strong household colors; Hard = subtler tints and neutrals with a hue. */
object Palette {
    val colors: List<NamedColor> =
        listOf(
            NamedColor("Tomato red", "#D7322B", Difficulty.EASY),
            NamedColor("Banana yellow", "#F2D23C", Difficulty.EASY),
            NamedColor("Leaf green", "#3E8E41", Difficulty.EASY),
            NamedColor("Sky blue", "#4A90D9", Difficulty.EASY),
            NamedColor("Orange", "#F08A24", Difficulty.EASY),
            NamedColor("Snow white", "#F4F4F2", Difficulty.EASY),
            NamedColor("Charcoal", "#2E2E30", Difficulty.EASY),
            // 14 Easy colors so two Easy hunts a day never repeat a target within 7 days (R-307).
            NamedColor("Lime green", "#8CC63F", Difficulty.EASY),
            NamedColor("Hot pink", "#E0338A", Difficulty.EASY),
            NamedColor("Turquoise", "#1FB5C4", Difficulty.EASY),
            NamedColor("Royal blue", "#2A46DA", Difficulty.EASY),
            NamedColor("Light grey", "#B8B8B6", Difficulty.EASY),
            NamedColor("Chocolate brown", "#4A2C20", Difficulty.EASY),
            NamedColor("Cardboard brown", "#B48A5C", Difficulty.EASY),
            NamedColor("Navy", "#22325C", Difficulty.NORMAL),
            NamedColor("Forest green", "#24553A", Difficulty.NORMAL),
            NamedColor("Brick", "#9C3D2E", Difficulty.NORMAL),
            NamedColor("Mustard", "#C9A227", Difficulty.NORMAL),
            NamedColor("Denim", "#4B6584", Difficulty.NORMAL),
            NamedColor("Wood brown", "#8A5A35", Difficulty.NORMAL),
            NamedColor("Pink", "#E58FB0", Difficulty.NORMAL),
            NamedColor("Purple", "#6A4C93", Difficulty.NORMAL),
            NamedColor("Teal", "#2A8C8C", Difficulty.NORMAL),
            NamedColor("Beige", "#D8C3A0", Difficulty.HARD),
            NamedColor("Olive", "#7A7A3A", Difficulty.HARD),
            NamedColor("Burgundy", "#6D2333", Difficulty.HARD),
            NamedColor("Lavender", "#B7A6D6", Difficulty.HARD),
            NamedColor("Mint", "#A8D8B9", Difficulty.HARD),
            NamedColor("Stone grey", "#8E8E8A", Difficulty.HARD),
            NamedColor("Terracotta", "#C46A4A", Difficulty.HARD),
            NamedColor("Peach", "#F4B48C", Difficulty.HARD),
        )

    /** Colors usable at [difficulty]: that tier and every easier one. */
    fun forDifficulty(difficulty: Difficulty): List<NamedColor> = colors.filter { it.difficulty.ordinal <= difficulty.ordinal }
}

/** Picks targets so the same color does not repeat within [window] (R-307). */
object PaletteSelector {
    val DEFAULT_WINDOW: Duration = Duration.ofDays(7)

    /**
     * @param history when each hex was last used as a target (any extra entries are ignored).
     * If every candidate was used inside the window, the least recently used one is chosen.
     */
    fun pick(
        difficulty: Difficulty,
        history: Map<String, Instant>,
        now: Instant,
        random: Random = Random.Default,
        window: Duration = DEFAULT_WINDOW,
    ): NamedColor {
        val candidates = Palette.forDifficulty(difficulty)
        val cutoff = now.minus(window)
        val fresh = candidates.filter { c -> history[c.hex]?.let { !it.isAfter(cutoff) } ?: true }
        if (fresh.isNotEmpty()) return fresh.random(random)
        return candidates.minBy { history.getValue(it.hex) }
    }
}

/** Closest palette name for spoken feedback in the accessible mode (R-207), e.g. "close to Brick". */
fun Palette.nearest(rgb: Rgb): NamedColor {
    val lab = ColorConvert.toLab(rgb)
    return colors.minBy { DeltaE2000.between(lab, ColorConvert.toLab(it.rgb)) }
}
