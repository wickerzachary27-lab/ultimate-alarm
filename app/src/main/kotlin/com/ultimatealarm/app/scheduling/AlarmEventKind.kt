package com.ultimatealarm.app.scheduling

/** Kinds of scheduled events. Ordinal participates in PendingIntent request codes: append only. */
enum class AlarmEventKind {
    MAIN,
    SNOOZE,
    PRE_ALARM,
    WAKE_CHECK,
    WAKE_CHECK_DEADLINE,
    TEST,
    NAP,
    BEDTIME,
    RESCUE,
    ;

    /** Whether this event starts the full ringing flow with a challenge. */
    val rings: Boolean get() =
        this == MAIN ||
            this == SNOOZE ||
            this == WAKE_CHECK_DEADLINE ||
            this == TEST ||
            this == NAP ||
            this == RESCUE

    /** Scheduled with setAlarmClock (ADR-003). Reminders are not alarms and must not show as the next alarm. */
    val isAlarmClock: Boolean get() = this != BEDTIME

    /** Scheduled outside [AlarmCoordinator.rescheduleAll]'s per-alarm pass, so the mirror must keep them. */
    val isOneOff: Boolean get() = this == WAKE_CHECK || this == WAKE_CHECK_DEADLINE || this == TEST || this == NAP || this == RESCUE

    companion object {
        /** Fixed so that appending a kind never changes existing request codes. */
        const val STRIDE: Int = 16

        fun requestCode(
            alarmId: Long,
            kind: AlarmEventKind,
        ): Int = (alarmId * STRIDE + kind.ordinal).toInt()
    }
}

/** Mirrored one-off events that are still upcoming; everything else is recomputed by a reschedule. */
fun retainedOneOffs(
    mirror: List<MirroredEvent>,
    nowMillis: Long,
): List<MirroredEvent> = mirror.filter { it.kind.isOneOff && it.atMillis > nowMillis }

/** Ids for events that belong to no stored alarm. Negative, so they never collide with Room ids. */
object NapTimer {
    const val ID: Long = -5L
}

object Bedtime {
    const val ID: Long = -6L
}

/** The next event that will actually ring, for the widget and Quick Settings tile (R-501). */
fun nextRinging(
    mirror: List<MirroredEvent>,
    nowMillis: Long,
): MirroredEvent? =
    mirror
        .filter {
            it.kind.rings && it.kind != AlarmEventKind.WAKE_CHECK_DEADLINE && it.kind != AlarmEventKind.RESCUE && it.atMillis > nowMillis
        }.minByOrNull { it.atMillis }

/**
 * Events to re-arm from the mirror, each with the time to arm it at. A past ringing event was missed while the
 * phone was off, so it rings right away, but only after a boot ([ringMissed]): on a clock or zone change it
 * already fired (or AlarmManager fires it anyway), and re-arming it would ring it a second time. A ring missed
 * more than [maxAgeMillis] ago is dropped, as in [missedRings] (ADR-027), whichever path the boot takes.
 */
fun mirrorRearm(
    mirror: List<MirroredEvent>,
    nowMillis: Long,
    ringMissed: Boolean,
    graceMillis: Long,
    maxAgeMillis: Long,
): List<Pair<MirroredEvent, Long>> =
    mirror
        .filter { it.atMillis > nowMillis || (ringMissed && it.kind.rings && it.atMillis >= nowMillis - maxAgeMillis) }
        .map { it to if (it.atMillis > nowMillis) it.atMillis else nowMillis + graceMillis }

/**
 * The mirror after the ring of [alarmId]/[kind] ended without a reschedule (before first unlock): the event that
 * rang is gone, so a later locked boot or clock change cannot ring it again. Upcoming events are kept.
 */
fun consumeFired(
    mirror: List<MirroredEvent>,
    alarmId: Long,
    kind: AlarmEventKind,
    nowMillis: Long,
): List<MirroredEvent> = mirror.filterNot { it.alarmId == alarmId && it.kind == kind && it.atMillis <= nowMillis }

/**
 * What a new boot does about rings it missed (R-120, ADR-027): [rescueFor] gets a rescue now, [queued] ring one
 * after another (oldest first), and [mirror] is the mirror without the missed events, so they ring once.
 */
data class MissedRings(
    val rescueFor: Long,
    val queued: List<RingingRecord>,
    val mirror: List<MirroredEvent>,
)

/**
 * Rings missed while the phone was off or rebooting: past ringing events in the mirror, and the ring a reboot cut
 * off ([ringing], resumed first by its rescue, see RingStart.carriedOn). Null when nothing was missed.
 * One ring per alarm; an alarm's real kind wins over its rescue's. A ring missed more than [maxAgeMillis] ago is
 * dropped, not rung: a force-stopped app gets no boot broadcast, so its first reschedule after a reboot can come
 * days later, when the user next opens it.
 */
fun missedRings(
    mirror: List<MirroredEvent>,
    ringing: RingingRecord?,
    nowMillis: Long,
    maxAgeMillis: Long,
): MissedRings? {
    val past = mirror.filter { it.kind.rings && it.atMillis <= nowMillis }
    val oldest = nowMillis - maxAgeMillis
    val interrupted = ringingAfterBoot(ringing, nowMillis, maxAgeMillis)
    val records =
        past
            .filter { it.atMillis >= oldest }
            .groupBy { it.alarmId }
            .map { (id, events) ->
                val first = events.minBy { it.atMillis }
                val kind = events.filter { it.kind != AlarmEventKind.RESCUE }.minByOrNull { it.atMillis }?.kind ?: first.kind
                first.atMillis to RingingRecord(id, kind, nowMillis)
            }.sortedBy { it.first }
            .map { it.second }
    val rescueFor = interrupted?.alarmId ?: records.firstOrNull()?.alarmId ?: return null
    return MissedRings(rescueFor, records.filterNot { it.alarmId == interrupted?.alarmId }, mirror - past.toSet())
}

/**
 * The interrupted-ring record a new boot keeps: a ring cut off more than [maxAgeMillis] ago is dropped with the
 * rings the phone missed (ADR-027). Kept, a later ring of another alarm would queue it (RingStart.displaced).
 */
fun ringingAfterBoot(
    ringing: RingingRecord?,
    nowMillis: Long,
    maxAgeMillis: Long,
): RingingRecord? = ringing?.takeIf { it.startedAtMillis >= nowMillis - maxAgeMillis }

/** The interrupted-ring record once alarm [deletedId] is deleted: a deleted alarm never rings again. */
fun ringingAfterDelete(
    ringing: RingingRecord?,
    deletedId: Long,
): RingingRecord? = ringing?.takeUnless { it.alarmId == deletedId }
