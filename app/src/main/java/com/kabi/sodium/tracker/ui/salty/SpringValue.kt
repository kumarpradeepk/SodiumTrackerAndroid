package com.kabi.sodium.tracker.ui.salty

/**
 * The prototype's spring integrator, ported literally. The design drives every
 * motion through `accel = k(target − x) − c·v`, integrated with semi-implicit
 * Euler at a capped timestep — and it both injects raw velocity impulses and
 * reads velocity back out (the mascot's lean is a function of arc velocity).
 * Neither is expressible with Compose's `spring()`, so we run the same loop.
 *
 * Mirror of `SpringValue.swift` — constants must stay identical.
 * Spec: docs/superpowers/specs/2026-08-09-salty-dashboard-design.md §7
 */
class SpringValue(initial: Double, var k: Double, var c: Double) {
    /** Current position. */
    var x: Double = initial
    /** Current velocity. */
    var v: Double = 0.0
    /** Where the spring is pulling toward. */
    var target: Double = initial

    /**
     * One integration step. Order matters — accel, then velocity, then
     * position (semi-implicit Euler), exactly as the prototype's rAF loop.
     */
    fun step(dt: Double) {
        val a = k * (target - x) - c * v
        v += a * dt
        x += v * dt
    }

    /** Kick the spring without moving it — the design's `S.hop.v -= 230` idiom. */
    fun impulse(dv: Double) {
        v += dv
    }

    /** Jump straight to a value, killing motion (reduced motion / day switch). */
    fun settle(value: Double) {
        x = value
        target = value
        v = 0.0
    }
}

/** Spring constants (spec §7.2). */
object SaltySpring {
    const val FRAC_K = 40.0
    const val FRAC_C = 8.5
    const val FRAC_REDUCED_K = 300.0
    const val FRAC_REDUCED_C = 34.0
    const val HOP_K = 190.0
    const val HOP_C = 12.0
    const val PULSE_K = 160.0
    const val PULSE_C = 10.0
    const val TILT_K = 120.0
    const val TILT_C = 11.0
    const val CAP_K = 200.0
    const val CAP_C = 12.0
    const val ARM_K = 90.0
    const val ARM_C = 7.0

    /** The arm's resting angle; waving swings it to −58° ± 28°. */
    const val ARM_REST = 30.0
    /** Largest timestep the integrator will accept (prototype caps at 33 ms). */
    const val MAX_TIMESTEP = 0.033
    /** The ring holds at zero for this long before springing to the live value. */
    const val LOAD_IN_DELAY = 0.42
}

/** The mouth quadratic, in the mascot's local (ring-320) space. */
data class MouthCurve(
    val x0: Double, val y0: Double,
    val cx: Double, val cy: Double,
    val x1: Double, val y1: Double,
) {
    companion object {
        fun lerp(a: MouthCurve, b: MouthCurve, u: Double): MouthCurve {
            fun l(p: Double, q: Double) = p + (q - p) * u
            return MouthCurve(
                l(a.x0, b.x0), l(a.y0, b.y0),
                l(a.cx, b.cx), l(a.cy, b.cy),
                l(a.x1, b.x1), l(a.y1, b.y1),
            )
        }
    }
}

/**
 * Everything that varies between faces. Interpolated during a mood change so
 * features cross-fade rather than snap (spec §6, §15.4).
 */
data class MoodFeatures(
    val mouth: MouthCurve,
    val mouthOp: Double,
    val eyeOp: Double,
    val joyOp: Double,
    val browOp: Double,
    val blushOp: Double,
    val sweatOp: Double,
    val shockOp: Double,
) {
    companion object {
        fun lerp(a: MoodFeatures, b: MoodFeatures, u: Double): MoodFeatures {
            fun l(p: Double, q: Double) = p + (q - p) * u
            return MoodFeatures(
                MouthCurve.lerp(a.mouth, b.mouth, u),
                l(a.mouthOp, b.mouthOp), l(a.eyeOp, b.eyeOp), l(a.joyOp, b.joyOp),
                l(a.browOp, b.browOp), l(a.blushOp, b.blushOp),
                l(a.sweatOp, b.sweatOp), l(a.shockOp, b.shockOp),
            )
        }
    }
}

/**
 * The mascot's expression. Distinct from `Mood` (percent-banded, used by the
 * rest of the app) — Salty's five faces are event-driven.
 */
enum class SaltyMood {
    HAPPY, JOY, CONCERN, WORRIED, SHOCK;

    val features: MoodFeatures
        get() = when (this) {
            HAPPY -> MoodFeatures(
                MouthCurve(-6.0, 5.0, 0.0, 10.5, 6.0, 5.0),
                mouthOp = 1.0, eyeOp = 1.0, joyOp = 0.0, browOp = 0.0,
                blushOp = 0.45, sweatOp = 0.0, shockOp = 0.0,
            )
            JOY -> MoodFeatures(
                MouthCurve(-7.5, 4.0, 0.0, 13.0, 7.5, 4.0),
                mouthOp = 1.0, eyeOp = 0.0, joyOp = 1.0, browOp = 0.0,
                blushOp = 0.8, sweatOp = 0.0, shockOp = 0.0,
            )
            CONCERN -> MoodFeatures(
                MouthCurve(-5.5, 8.0, 0.0, 5.5, 5.5, 8.0),
                mouthOp = 1.0, eyeOp = 1.0, joyOp = 0.0, browOp = 0.9,
                blushOp = 0.3, sweatOp = 0.0, shockOp = 0.0,
            )
            WORRIED -> MoodFeatures(
                MouthCurve(-5.5, 8.0, 0.0, 5.5, 5.5, 8.0),
                mouthOp = 1.0, eyeOp = 1.0, joyOp = 0.0, browOp = 0.9,
                blushOp = 0.25, sweatOp = 0.9, shockOp = 0.0,
            )
            SHOCK -> MoodFeatures(
                MouthCurve(-5.5, 8.0, 0.0, 5.5, 5.5, 8.0),
                mouthOp = 0.0, eyeOp = 1.0, joyOp = 0.0, browOp = 0.9,
                blushOp = 0.2, sweatOp = 0.9, shockOp = 1.0,
            )
        }
}
