package org.rouyashiki.yukisu.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class YukiMotionTest {
    @Test
    fun defaultMotionIsEnabledWithCouiOvershootLimit() {
        val motion = YukiMotion()
        assertTrue(motion.enabled)
        assertTrue(motion.overshootDp > 0f)
    }

    @Test
    fun disabledMotionSnapsEveryRoleAndMaterialMotionChannelImmediately() {
        val motion = YukiMotion(enabled = false)
        assertFalse(motion.enabled)
        assertEquals(0f, motion.overshootDp)
        val specifications = MotionRole.entries.flatMap { role ->
            listOf(motion.spatial<Float>(role), motion.spatial<Float>(role, expanding = false))
        } + listOf<FiniteAnimationSpec<Float>>(
            motion.effects(),
            motion.defaultSpatialSpec(),
            motion.fastSpatialSpec(),
            motion.slowSpatialSpec(),
            motion.defaultEffectsSpec(),
            motion.fastEffectsSpec(),
            motion.slowEffectsSpec(),
        )
        specifications.forEach { specification ->
            assertTrue(specification is SnapSpec<*>)
            val animation = animation(specification, initial = 0.25f, target = 0.75f)
            assertEquals(0L, animation.durationNanos)
            assertEquals(0.75f, animation.getValueFromNanos(0L))
        }
    }

    @Test
    fun everyCouiSpatialRoleSettlesSmoothlyWithoutExcessiveBounce() {
        val motion = YukiMotion(enabled = true)
        MotionRole.entries.forEach { role ->
            val samples = sample(motion.spatial(role))
            val peak = samples.maxOf { it.value }
            assertEquals(0f, samples.first().value)
            assertEquals(1f, samples.last().value)
            assertTrue(peak in 1f..1.08f, "$role COUI peak out of range: $peak")
            assertTrue(samples.all { it.value.isFinite() && it.velocity.isFinite() })
        }
    }

    @Test
    fun effectsStayMonotonicAndInsideVisualRange() {
        val motion = YukiMotion(enabled = true)
        listOf(
            motion.effects<Float>(),
            motion.defaultEffectsSpec(),
            motion.fastEffectsSpec(),
            motion.slowEffectsSpec(),
        ).forEach { specification ->
            val values = sample(specification).map { it.value }
            assertTrue(values.all { it in 0f..1f }, "Effects must not overshoot opacity")
            assertTrue(values.zipWithNext().all { (previous, next) -> next >= previous })
            assertEquals(1f, values.last())
        }
    }

    @Test
    fun expansionBoundaryLatchesClosedAfterZeroAndClampsOvershoot() {
        val boundary = ExpansionBoundary()
        assertEquals(240, boundary.height(expanded = false, progress = 0.5f, height = 480, overshoot = 10f))
        assertFalse(boundary.closed)
        assertEquals(0, boundary.height(expanded = false, progress = 0f, height = 480, overshoot = 10f))
        assertTrue(boundary.closed)
        assertEquals(0, boundary.height(expanded = false, progress = 0.2f, height = 480, overshoot = 10f))

        val openingBoundary = ExpansionBoundary()
        val overshot = openingBoundary.height(expanded = true, progress = 1.5f, height = 1600, overshoot = 12f)
        assertTrue(overshot in 1601..1612, "Overshoot must be bounded by limit: $overshot")
    }

    private data class Sample(val value: Float, val velocity: Float)

    private fun animation(
        specification: FiniteAnimationSpec<Float>,
        initial: Float,
        target: Float,
    ) = TargetBasedAnimation(
        animationSpec = specification,
        typeConverter = Float.VectorConverter,
        initialValue = initial,
        targetValue = target,
    )

    private fun sample(
        specification: FiniteAnimationSpec<Float>,
        initial: Float = 0f,
        target: Float = 1f,
    ): List<Sample> {
        val animation = animation(specification, initial, target)
        assertTrue(animation.durationNanos in 1L..5_000_000_000L, "Spring must settle within 5 seconds")
        val times = (0L..animation.durationNanos step 2_000_000L).toList() + animation.durationNanos
        return times.distinct().map { time ->
            Sample(animation.getValueFromNanos(time), animation.getVelocityVectorFromNanos(time).value)
        }
    }
}
