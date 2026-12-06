package com.ultimatealarm.app.core

import android.content.Context
import android.util.Log
import java.io.File
import java.time.Instant

/**
 * Local-only rotating log of the alarm path (ADR-008). Never uploaded, never contains frames or
 * personal content. Lives in device-protected storage so it also works before first unlock.
 */
object LocalLog {
    private const val TAG = "UltimateAlarm"
    private const val MAX_BYTES = 256 * 1024L
    private const val DIR = "logs"
    const val FILE_NAME: String = "ultimate-alarm.log"

    @Volatile private var dir: File? = null

    fun init(context: Context) {
        val storage = context.createDeviceProtectedStorageContext()
        dir = File(storage.filesDir, DIR).apply { mkdirs() }
    }

    fun i(
        event: String,
        detail: String = "",
    ) = write("I", event, detail, null)

    fun w(
        event: String,
        detail: String = "",
        t: Throwable? = null,
    ) = write("W", event, detail, t)

    fun e(
        event: String,
        detail: String = "",
        t: Throwable? = null,
    ) = write("E", event, detail, t)

    @Synchronized
    private fun write(
        level: String,
        event: String,
        detail: String,
        t: Throwable?,
    ) {
        val line = "${Instant.now()} $level $event ${detail.take(300)}${t?.let {
            " ${it.javaClass.simpleName}: ${it.message?.take(200)}"
        }.orEmpty()}"
        when (level) {
            "E" -> Log.e(TAG, line, t)
            "W" -> Log.w(TAG, line, t)
            else -> Log.i(TAG, line)
        }
        try {
            val d = dir ?: return
            val f = File(d, FILE_NAME)
            if (f.length() > MAX_BYTES) {
                File(d, "$FILE_NAME.1").delete()
                f.renameTo(File(d, "$FILE_NAME.1"))
            }
            File(d, FILE_NAME).appendText(line + "\n")
        } catch (_: Exception) {
            // Logging must never break the alarm path.
        }
    }
}
