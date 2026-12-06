package com.ultimatealarm.app.debug

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.activity.AccelSample
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

/** The recorder must write exactly what TraceTest loads (ADR-017, scripts/gen_traces.py). */
class TraceCsvTest {
    @Test
    fun formatMatchesFixtures() {
        val csv = TraceCsv.format(listOf(AccelSample(0, 0.0187f, 0.1267f, 9.8614f), AccelSample(20, -0.0431f, -0.0559f, 9.8236f)))
        val expected = listOf("t_ms,x,y,z", "0,0.0187,0.1267,9.8614", "20,-0.0431,-0.0559,9.8236").joinToString("\n", postfix = "\n")
        assertThat(csv).isEqualTo(expected)
    }

    @Test
    fun formatIgnoresDefaultLocale() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertThat(TraceCsv.format(listOf(AccelSample(0, 1.5f, 0f, 9.8f)))).contains("0,1.5000,0.0000,9.8000\n")
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun resamplesIrregularSensorTimesOnto20MsGrid() {
        // Sensor timestamps are ms since boot and jitter around 20 ms.
        val raw =
            listOf(
                AccelSample(1_000_000, 0f, 0f, 10f),
                AccelSample(1_000_030, 3f, 0f, 10f),
                AccelSample(1_000_030, 99f, 99f, 99f), // duplicate timestamp: dropped
                AccelSample(1_000_045, 4.5f, 1f, 10f),
                AccelSample(1_000_040, 99f, 99f, 99f), // out of order: dropped
                AccelSample(1_000_061, 6f, 2f, 10f),
            )
        val out = TraceCsv.resample(raw)
        assertThat(out.map { it.tMillis }).containsExactly(0L, 20L, 40L, 60L).inOrder()
        assertThat(out[0].x).isWithin(1e-4f).of(0f)
        assertThat(out[1].x).isWithin(1e-4f).of(2f)
        assertThat(out[2].x).isWithin(1e-4f).of(4f)
        assertThat(out[2].y).isWithin(1e-4f).of(2f / 3f)
        assertThat(out[3].x).isWithin(1e-3f).of(4.5f + 1.5f * 15f / 16f)
        assertThat(out.all { it.z == 10f }).isTrue()
    }

    @Test
    fun tooFewSamplesGiveNoRows() {
        assertThat(TraceCsv.resample(emptyList())).isEmpty()
        assertThat(TraceCsv.resample(listOf(AccelSample(5, 0f, 0f, 9.8f)))).isEmpty()
        assertThat(TraceCsv.format(emptyList())).isEqualTo("t_ms,x,y,z\n")
    }

    @Test
    fun roundTripsThroughTheFixtureParser() {
        val samples = TraceCsv.resample((0..50).map { AccelSample(it * 19L, it * 0.1f, -it * 0.2f, 9.8f) })
        val parsed =
            TraceCsv.format(samples).lines().drop(1).filter { it.isNotEmpty() }.map { line ->
                // Same parsing as domain TraceTest.trace().
                val p = line.split(',')
                AccelSample(p[0].toLong(), p[1].toFloat(), p[2].toFloat(), p[3].toFloat())
            }
        assertThat(parsed.map { it.tMillis }).isEqualTo(samples.map { it.tMillis })
        assertThat(parsed.last().tMillis).isEqualTo(940L)
    }

    @Test
    fun fileNames() {
        val at = LocalDateTime.of(2026, 12, 6, 7, 15, 30)
        assertThat(TraceCsv.fileName(TraceKind.WALKING, at)).isEqualTo("walking-20261206-071530.csv")
        assertThat(TraceCsv.fileName(TraceKind.JUMPING_JACKS, at)).isEqualTo("jumping-jacks-20261206-071530.csv")
        assertThat(TraceKind.entries.map { it.slug }).containsExactly("walking", "shaking", "squats", "jumping-jacks", "still")
    }
}
