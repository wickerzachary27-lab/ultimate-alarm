package com.ultimatealarm.app

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File

/**
 * Robolectric's large jars come from Google's mirror of Maven Central, which answers them with HTTP 429 from CI
 * runners (ADR-031): Gradle resolves the org.robolectric group only there, and Robolectric's own download of
 * android-all at test time uses the same mirror.
 */
class RobolectricMirrorTest {
    private val mirror =
        File("../gradle.properties")
            .readLines()
            .single { it.startsWith("$MIRROR_PROPERTY=") }
            .substringAfter('=')

    @Test
    fun theMirrorIsGooglesMavenCentralMirror() {
        assertThat(mirror).isEqualTo("https://maven-central.storage-download.googleapis.com/maven2")
    }

    @Test
    fun gradleResolvesRobolectricOnlyFromTheMirror() {
        val settings = File("../settings.gradle.kts").readText()
        val exclusive = checkNotNull(Regex("""exclusiveContent \{(.*?)\n {8}\}""", RegexOption.DOT_MATCHES_ALL).find(settings))
        assertThat(exclusive.value).contains("\"$MIRROR_PROPERTY\"")
        assertThat(exclusive.value).contains("includeGroup(\"org.robolectric\")")
    }

    @Test
    fun robolectricDownloadsAndroidAllFromTheMirror() {
        assertThat(System.getProperty("robolectric.dependency.repo.url")).isEqualTo(mirror)
    }

    private companion object {
        const val MIRROR_PROPERTY = "ultimatealarm.mavenCentralMirror"
    }
}
