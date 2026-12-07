package com.ultimatealarm.domain.challenge

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AccessibleAlternativeTest {
    @Test
    fun everyChallengeDeclaresAnAlternative() {
        // R-200 / R-207: the contract has an accessibleAlternative() for every challenge type.
        ChallengeType.entries.forEach { assertThat(it.accessibleAlternative()).isNotNull() }
    }

    @Test
    fun motionChallengesSubstituteANoMotionChallenge() {
        // Regression: Shake and Activity ran unchanged for users relying on assistive tech.
        listOf(ChallengeType.SHAKE, ChallengeType.ACTIVITY).forEach { type ->
            val alt = type.accessibleAlternative()
            assertThat(alt).isInstanceOf(AccessibleAlternative.Substitute::class.java)
            val substitute = (alt as AccessibleAlternative.Substitute).type
            assertThat(substitute.requirements).isEmpty()
            assertThat(substitute.accessibleAlternative()).isEqualTo(AccessibleAlternative.SameChallenge)
        }
    }

    @Test
    fun colorHuntUsesTheHighTolerancePreset() {
        assertThat(ChallengeType.COLOR_HUNT.accessibleAlternative())
            .isEqualTo(AccessibleAlternative.Relaxed(DifficultyPresets.accessibleColor()))
    }

    @Test
    fun scanChallengesUseSpokenGuidance() {
        assertThat(ChallengeType.OCR.accessibleAlternative()).isEqualTo(AccessibleAlternative.SpokenGuidance)
        assertThat(ChallengeType.QR_BARCODE.accessibleAlternative()).isEqualTo(AccessibleAlternative.SpokenGuidance)
    }

    @Test
    fun alreadyAccessibleChallengesKeepThemselves() {
        listOf(ChallengeType.MATH, ChallengeType.PHRASE, ChallengeType.MEMORY).forEach {
            assertThat(it.accessibleAlternative()).isEqualTo(AccessibleAlternative.SameChallenge)
        }
    }

    @Test
    fun effectiveTypeAppliesTheSubstituteOnlyWithAssistiveTech() {
        assertThat(AccessibleAlternatives.effectiveType(ChallengeType.SHAKE, assistive = true)).isEqualTo(ChallengeType.MATH)
        assertThat(AccessibleAlternatives.effectiveType(ChallengeType.ACTIVITY, assistive = true)).isEqualTo(ChallengeType.MATH)
        assertThat(AccessibleAlternatives.effectiveType(ChallengeType.SHAKE, assistive = false)).isEqualTo(ChallengeType.SHAKE)
        ChallengeType.entries.filterNot { it == ChallengeType.SHAKE || it == ChallengeType.ACTIVITY }.forEach {
            assertThat(AccessibleAlternatives.effectiveType(it, assistive = true)).isEqualTo(it)
        }
    }

    @Test
    fun assistiveTechIsScreenReaderOrSwitchAccess() {
        assertThat(AccessibleAlternatives.assistiveTechOn(touchExploration = true, enabledServiceIds = emptyList())).isTrue()
        assertThat(
            AccessibleAlternatives.assistiveTechOn(
                touchExploration = false,
                enabledServiceIds = listOf("com.google.android.accessibility.switchaccess/.SwitchAccessService"),
            ),
        ).isTrue()
        // Regression: Samsung's built-in switch access (Universal Switch) was not recognised, so its users got no
        // substitute for Shake and Activity (R-200).
        assertThat(
            AccessibleAlternatives.assistiveTechOn(
                touchExploration = false,
                enabledServiceIds = listOf("com.samsung.accessibility/.universalswitch.UniversalSwitchService"),
            ),
        ).isTrue()
        // A password manager's accessibility service is not assistive tech for motion or sight.
        assertThat(
            AccessibleAlternatives.assistiveTechOn(touchExploration = false, enabledServiceIds = listOf("com.example.pw/.Autofill")),
        ).isFalse()
        assertThat(AccessibleAlternatives.assistiveTechOn(touchExploration = false, enabledServiceIds = emptyList())).isFalse()
    }

    @Test
    fun switchAccessGetsTheRelaxedColorHunt() {
        // Regression: Color Hunt checked only touch exploration, so switch-access users got the full preset.
        val switchAccess = listOf("com.google.android.accessibility.switchaccess/.SwitchAccessService")
        val assistive = AccessibleAlternatives.assistiveTechOn(touchExploration = false, enabledServiceIds = switchAccess)
        Difficulty.entries.forEach { d ->
            assertThat(AccessibleAlternatives.colorParams(d, assistive)).isEqualTo(DifficultyPresets.accessibleColor())
            assertThat(AccessibleAlternatives.colorParams(d, assistive = false)).isEqualTo(DifficultyPresets.color(d))
        }
    }

    @Test
    fun theColorTierChoosesThePalette() {
        // Regression: tier was never read, so the accessible preset (tier 1) still drew Hard colors.
        assertThat(DifficultyPresets.accessibleColor().paletteDifficulty).isEqualTo(Difficulty.EASY)
        Difficulty.entries.forEach { d -> assertThat(DifficultyPresets.color(d).paletteDifficulty).isEqualTo(d) }
    }
}
