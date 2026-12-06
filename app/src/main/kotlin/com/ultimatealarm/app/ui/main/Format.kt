package com.ultimatealarm.app.ui.main

import com.ultimatealarm.domain.challenge.ChallengePlan
import com.ultimatealarm.domain.challenge.ChallengeType
import java.time.DayOfWeek
import java.time.Duration
import java.time.format.TextStyle
import java.util.Locale

object Format {
    fun days(days: Set<DayOfWeek>): String =
        when {
            days.isEmpty() -> "Once"
            days.size == 7 -> "Every day"
            days == setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) -> "Weekends"
            days == DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) -> "Weekdays"
            else -> DayOfWeek.entries.filter { it in days }.joinToString(" ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
        }

    fun until(d: Duration): String {
        val h = d.toHours()
        val m = d.toMinutes() % 60
        return when {
            h >= 24 -> "in ${h / 24} d ${h % 24} h"
            h > 0 -> "in $h h $m min"
            else -> "in ${m.coerceAtLeast(1)} min"
        }
    }

    fun type(t: ChallengeType): String =
        when (t) {
            ChallengeType.MATH -> "Math"
            ChallengeType.PHRASE -> "Type a phrase"
            ChallengeType.MEMORY -> "Memory"
            ChallengeType.SHAKE -> "Shake"
            ChallengeType.QR_BARCODE -> "QR / barcode"
            ChallengeType.COLOR_HUNT -> "Color Hunt"
            ChallengeType.OCR -> "OCR"
            ChallengeType.ACTIVITY -> "Activity"
        }

    fun plan(p: ChallengePlan): String =
        when (p) {
            is ChallengePlan.Single -> type(p.type)
            is ChallengePlan.Chain -> p.types.joinToString(" → ") { type(it) }
            is ChallengePlan.RandomOf -> "Random: " + p.types.joinToString(", ") { type(it) }
        }
}
