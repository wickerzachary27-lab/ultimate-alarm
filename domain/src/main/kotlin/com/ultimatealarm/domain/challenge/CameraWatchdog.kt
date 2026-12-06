package com.ultimatealarm.domain.challenge

/**
 * Decides when a camera challenge is unusable even though the camera "started" (R-205): no first frame, frames
 * that stop, or a recognizer that keeps failing. The caller then switches to the backup challenge. It also says
 * when to offer the backup voluntarily, for text or codes that just will not scan.
 */
class CameraWatchdog(
    private val startedAt: Long,
) {
    enum class Status { OK, STALLED }

    private var consecutiveFailures = 0

    /** Records one finished analysis (OCR or barcode pass). */
    @Synchronized
    fun onAnalysis(ok: Boolean) {
        consecutiveFailures = if (ok) 0 else consecutiveFailures + 1
    }

    /** @param lastFrameAt wall time of the latest delivered frame, or 0 if none yet. */
    @Synchronized
    fun check(
        now: Long,
        lastFrameAt: Long,
    ): Status {
        // Frames from before this watchdog started (e.g. before the screen went off) say nothing about now.
        val since = maxOf(lastFrameAt, startedAt)
        return when {
            consecutiveFailures >= MAX_CONSECUTIVE_FAILURES -> Status.STALLED
            now - since > STALL_MS -> Status.STALLED
            else -> Status.OK
        }
    }

    /** True once the recognizer has failed too many times in a row. */
    @Synchronized
    fun isFailing(): Boolean = consecutiveFailures >= MAX_CONSECUTIVE_FAILURES

    fun offerBackup(now: Long): Boolean = now - startedAt >= OFFER_BACKUP_AFTER_MS

    companion object {
        const val STALL_MS: Long = 5_000
        const val MAX_CONSECUTIVE_FAILURES: Int = 10
        const val OFFER_BACKUP_AFTER_MS: Long = 60_000
        const val CHECK_INTERVAL_MS: Long = 1_000
    }
}
