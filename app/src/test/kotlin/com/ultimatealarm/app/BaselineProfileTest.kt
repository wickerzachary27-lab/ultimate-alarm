package com.ultimatealarm.app

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.ring.RingingService
import org.junit.Test
import java.io.File

/** The Baseline Profile (src/main/baseline-prof.txt) is well formed and every rule points at real code. */
class BaselineProfileTest {
    private val rules =
        File("src/main/baseline-prof.txt")
            .readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }

    private val sourceRoots = listOf(File("src/main/kotlin"), File("../domain/src/main/kotlin"))

    @Test
    fun everyRuleIsAClassOrMethodRule() {
        assertThat(rules).isNotEmpty()
        rules.forEach { assertThat(it).matches(RULE) }
    }

    @Test
    fun everyRulePointsAtExistingCode() {
        rules.forEach { rule ->
            val type = checkNotNull(RULE.toRegex().matchEntire(rule)).groupValues[1]
            if ('*' in type) {
                val dir = type.substringBefore('*').trimEnd('/')
                val sources = sourceRoots.map { File(it, dir) }.filter { it.isDirectory }
                assertThat(sources.flatMap { root -> root.walk().filter { it.extension == "kt" }.toList() }).isNotEmpty()
            } else {
                Class.forName(type.replace('/', '.'))
            }
        }
    }

    @Test
    fun theStartAndRingPathsAreCovered() {
        val types = rules.map { checkNotNull(RULE.toRegex().matchEntire(it)).groupValues[1] }
        listOf(UltimateAlarmApp::class.java, MainActivity::class.java, RingingService::class.java)
            .forEach { cls -> assertThat(types.any { covers(it, cls.name.replace('.', '/')) }).isTrue() }
    }

    @Test
    fun profileInstallerShipsWithTheApp() {
        // Installs the profile on devices whose store does not (sideloads, older Play), through androidx.startup.
        Class.forName("androidx.profileinstaller.ProfileInstallerInitializer")
    }

    private fun covers(
        pattern: String,
        type: String,
    ): Boolean =
        when {
            pattern.endsWith("/**") -> type.startsWith(pattern.removeSuffix("**"))
            pattern.endsWith("/*") -> type.substringBeforeLast('/') == pattern.removeSuffix("/*")
            else -> type == pattern
        }

    private companion object {
        /** Optional flags (Hot, Startup, Post-startup) for method rules, then L<type>; and an optional method. */
        const val RULE = """(?:H?S?P?)L([\w/$*]+);(?:->[\w<>$*]+\([\w/$;\[*]*\)[\w/$;\[*]+)?"""
    }
}
