package com.kabi.sodium.tracker.ui.splash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing

/**
 * Timing primitives for the launch splash — mirror of `SplashTimeline.swift`.
 *
 * The design is a pile of CSS keyframe animations on one shared clock, so the
 * port drives everything from a single elapsed time. Two details matter:
 *  * CSS applies the timing function between *each adjacent pair* of keyframes,
 *    not once across the whole animation. [Keyframes.value] does the same.
 *  * `both` fill mode holds the first keyframe before the delay and the last
 *    after the end — which every track in the design uses.
 */
object SplashEase {
    val Linear: Easing = LinearEasing
    val EaseIn = CubicBezierEasing(0.42f, 0f, 1f, 1f)
    val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

    /** The design's signature curves. */
    val OutQuint = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val InOutSine = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)
    val CapBounce = CubicBezierEasing(0.3f, 0.7f, 0.4f, 1f)
    val GrainOut = CubicBezierEasing(0.5f, 0f, 0.8f, 0.4f)
    val PourIn = CubicBezierEasing(0.4f, 0f, 0.9f, 0.6f)
}

/** A CSS `@keyframes` value track: stop fractions (0..1) paired with values. */
class Keyframes(private vararg val stops: Pair<Double, Double>) {

    /** Value at overall progress [p], easing each interval independently. */
    fun value(p: Double, easing: Easing): Double {
        if (stops.isEmpty()) return 0.0
        val first = stops.first()
        if (p <= first.first) return first.second
        val last = stops.last()
        if (p >= last.first) return last.second

        for (i in 0 until stops.size - 1) {
            val (p0, v0) = stops[i]
            val (p1, v1) = stops[i + 1]
            if (p < p0 || p > p1) continue
            if (p1 <= p0) return v1
            val local = ((p - p0) / (p1 - p0)).toFloat()
            return v0 + (v1 - v0) * easing.transform(local)
        }
        return last.second
    }
}

/** One `animation: name duration easing delay fill` declaration. */
class Track(
    private val start: Double,
    private val duration: Double,
    private val easing: Easing = SplashEase.Linear,
    private val repeats: Boolean = false,
) {
    /** Progress 0..1 at elapsed time [t], honouring `both` fill. */
    fun progress(t: Double): Double {
        if (duration <= 0) return 1.0
        val e = t - start
        if (e <= 0) return 0.0
        return if (repeats) (e / duration) % 1.0 else minOf(e / duration, 1.0)
    }

    /** A simple 0→1 eased ramp. */
    fun ramp(t: Double): Double = easing.transform(progress(t).toFloat()).toDouble()

    /** Evaluate a keyframe track at [t]. */
    fun at(t: Double, frames: Keyframes): Double = frames.value(progress(t), easing)
}
