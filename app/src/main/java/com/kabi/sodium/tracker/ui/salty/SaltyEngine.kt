package com.kabi.sodium.tracker.ui.salty

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Which load-in reveal a block belongs to; the value is its delay in seconds. */
enum class SaltyReveal(val delay: Double) {
    BUBBLE(0.95), CARDS(1.15), SECTION_HEADER(1.30), CHIPS(1.38)
}

/** A flying "+610 mg" pill or one sparkle glyph, in screen space (px). */
class SaltyParticle(
    val id: Long,
    val born: Double,
    val life: Double,
    // fly
    val source: Offset = Offset.Zero,
    val control: Offset = Offset.Zero,
    val target: Offset = Offset.Zero,
    val label: String? = null,
    // spark
    val colorIndex: Int = 0,
    val size: Float = 0f,
    val onArrive: (() -> Unit)? = null,
) {
    val isFly: Boolean get() = label != null
    var position: Offset = source
    var velocity: Offset = Offset.Zero
    var rotation: Double = 0.0
    var spin: Double = 0.0
}

/**
 * The Salty screen's motion engine: one clock, six springs, and the blink /
 * wave / mood / particle bookkeeping. Hoisted to the app shell for the whole
 * session — exactly like the prototype's persistent screen — so returning to
 * the Today tab never replays the load-in or resets the mascot.
 *
 * Mirror of `SaltyEngine.swift`.
 * Spec: docs/superpowers/specs/2026-08-09-salty-dashboard-design.md §7, §8, §10
 */
class SaltyEngine {

    // ---- Inputs ----------------------------------------------------------

    /** consumed / goal for the selected day. The ring springs to this. */
    var fracTarget: Double = 0.0
        set(value) {
            field = value
            if (kicked || reducedMotion) frac.target = value
        }

    /** `false` disables hops, waves and lean (design's `mascotEnergy: "subtle"`). */
    var energyFull: Boolean = true

    var reducedMotion: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            if (value) {
                frac.k = SaltySpring.FRAC_REDUCED_K
                frac.c = SaltySpring.FRAC_REDUCED_C
                frac.settle(fracTarget)
                kicked = true
            } else {
                frac.k = SaltySpring.FRAC_K
                frac.c = SaltySpring.FRAC_C
            }
        }

    // ---- Observable outputs ---------------------------------------------
    // Only values views actually read per frame are snapshot state; the springs
    // themselves are plain fields so stepping them doesn't thrash the snapshot.

    var t by mutableDoubleStateOf(0.0)
        private set
    var fraction by mutableDoubleStateOf(0.0)
        private set
    var hopOffset by mutableDoubleStateOf(0.0)
        private set
    var tilt by mutableDoubleStateOf(0.0)
        private set
    var capOffset by mutableDoubleStateOf(0.0)
        private set
    var pulseScale by mutableDoubleStateOf(1.0)
        private set
    var armAngle by mutableDoubleStateOf(SaltySpring.ARM_REST)
        private set
    var eyeRy by mutableDoubleStateOf(2.7)
        private set
    var features by mutableStateOf(SaltyMood.HAPPY.features)
        private set

    val particles = mutableStateListOf<SaltyParticle>()

    /** Blue arc sweep, 0…1. */
    val arcFraction: Double get() = min(fraction, 1.0)
    /** Amber overflow sweep, 0…1. */
    val overFraction: Double get() = min(max(0.0, fraction - 1.0), 1.0)
    /** The counter under the ring — the spring *is* the count-up. */
    fun shown(budget: Int): Int = (fraction * budget).roundToInt()

    /** Mascot position in the design's 320-unit ring space. */
    val mascotPoint: Offset
        get() {
            val ang = (fraction % 1.0) * 2 * PI
            return Offset((160 + 134 * sin(ang)).toFloat(), (160 - 134 * cos(ang)).toFloat())
        }

    // ---- Springs ---------------------------------------------------------

    private val frac = SpringValue(0.0, SaltySpring.FRAC_K, SaltySpring.FRAC_C)
    private val hop = SpringValue(0.0, SaltySpring.HOP_K, SaltySpring.HOP_C)
    private val pulse = SpringValue(1.0, SaltySpring.PULSE_K, SaltySpring.PULSE_C)
    private val tiltS = SpringValue(0.0, SaltySpring.TILT_K, SaltySpring.TILT_C)
    private val capS = SpringValue(0.0, SaltySpring.CAP_K, SaltySpring.CAP_C)
    private val armS = SpringValue(SaltySpring.ARM_REST, SaltySpring.ARM_K, SaltySpring.ARM_C)

    private var kicked = false

    // ---- Mood ------------------------------------------------------------

    var restingMood: SaltyMood = SaltyMood.HAPPY
        private set
    private var flashMood: SaltyMood? = null
    private var flashUntil = 0.0
    private var moodFrom = SaltyMood.HAPPY.features
    private var moodTo = SaltyMood.HAPPY.features
    private var moodStart = -1.0

    // ---- Blink / wave ----------------------------------------------------

    private var blinkAt = 1.8
    private var blinking = false
    private var blinkT0 = 0.0
    private var waveUntil = 0.0

    private var nextParticleId = 0L

    // ---- Integration (pure — tests drive this directly) ------------------

    fun advance(dtRaw: Double) {
        val dt = min(dtRaw, SaltySpring.MAX_TIMESTEP)
        t += dt

        // Load-in: the ring holds at zero, then springs to the live value.
        if (!kicked && !reducedMotion && t > SaltySpring.LOAD_IN_DELAY) {
            kicked = true
            frac.target = fracTarget
        }

        // Lean into travel — a function of arc *velocity* (spec §7.2).
        tiltS.target = if (energyFull) max(-16.0, min(16.0, frac.v * 260)) else 0.0
        armS.target = if (t < waveUntil) -58 + sin(t * 13) * 28 else SaltySpring.ARM_REST

        frac.step(dt); hop.step(dt); pulse.step(dt)
        tiltS.step(dt); capS.step(dt); armS.step(dt)

        fraction = max(0.0, frac.x)
        hopOffset = hop.x + sin(t * 2.2) * 1.6
        tilt = tiltS.x
        capOffset = capS.x
        pulseScale = pulse.x
        armAngle = armS.x

        stepBlink()
        stepMood()
        stepParticles(dt)
    }

    private fun stepBlink() {
        if (!blinking && t >= blinkAt) {
            blinking = true
            blinkT0 = t
        }
        if (!blinking) return
        val p = (t - blinkT0) / 0.16
        if (p >= 1) {
            blinking = false
            blinkAt = t + 2.6 + Random.nextDouble() * 2.4
            eyeRy = 2.7
        } else {
            eyeRy = if (p < 0.5) 2.7 - 4.8 * p else 0.3 + 4.8 * (p - 0.5)
        }
    }

    private fun stepMood() {
        if (flashMood != null && t >= flashUntil) {
            flashMood = null
            retarget(restingMood)
        }
        if (moodStart >= 0) {
            val u = min(1.0, max(0.0, (t - moodStart) / MOOD_CROSSFADE))
            features = if (u >= 1.0) moodTo else MoodFeatures.lerp(moodFrom, moodTo, u)
        }
    }

    private fun stepParticles(dt: Double) {
        if (particles.isEmpty()) return
        val done = mutableListOf<SaltyParticle>()
        for (p in particles) {
            if ((t - p.born) / p.life >= 1.0) {
                done += p
                continue
            }
            if (!p.isFly) {
                // Prototype order: x uses the old vx, then gravity, then y uses
                // the new vy. Reordering visibly changes the arc.
                val x = p.position.x + (p.velocity.x * dt).toFloat()
                val vy = p.velocity.y + (560 * dt).toFloat()
                p.velocity = Offset(p.velocity.x, vy)
                p.position = Offset(x, p.position.y + (vy * dt).toFloat())
                p.rotation += p.spin * dt
            }
        }
        for (p in done) {
            particles.remove(p)
            p.onArrive?.invoke()
        }
        // Nudge the snapshot so the particle layer repaints on spark motion.
        if (particles.isNotEmpty()) particleTick++
    }

    var particleTick by mutableStateOf(0)
        private set

    /** Progress 0…1 of a particle, for the render layer. */
    fun progress(p: SaltyParticle): Double = min(1.0, max(0.0, (t - p.born) / p.life))

    // ---- Commands --------------------------------------------------------

    /** Sets the face the mascot returns to (spec §6 resting-mood rule). */
    fun setRestingMood(mood: SaltyMood) {
        if (mood == restingMood) return
        restingMood = mood
        if (flashMood == null) retarget(mood)
    }

    /** Show [mood] for [seconds], then revert to the resting face. */
    fun flash(mood: SaltyMood, seconds: Double) {
        flashMood = mood
        flashUntil = t + seconds
        retarget(mood)
    }

    private fun retarget(mood: SaltyMood) {
        moodFrom = features
        moodTo = mood.features
        moodStart = t
    }

    fun wave(seconds: Double) {
        if (!energyFull) return
        waveUntil = t + seconds
    }

    fun impulse(hopDv: Double = 0.0, capDv: Double = 0.0, tiltDv: Double = 0.0, pulseDv: Double = 0.0) {
        if (hopDv != 0.0) hop.impulse(hopDv)
        if (capDv != 0.0) capS.impulse(capDv)
        if (tiltDv != 0.0) tiltS.impulse(tiltDv)
        if (pulseDv != 0.0) pulse.impulse(pulseDv)
    }

    /**
     * Snap the ring to the live value without a spring — used when the day
     * changes, so the new day's arc doesn't sweep across from the old value.
     */
    fun settleFraction() {
        frac.settle(fracTarget)
        kicked = true
        fraction = max(0.0, frac.x)
    }

    /** A "+N mg" pill arcing from a chip to the ring centre (spec §10.1). */
    fun spawnFly(source: Offset, target: Offset, label: String, onArrive: () -> Unit) {
        if (reducedMotion) { onArrive(); return }
        val control = Offset(
            (source.x + target.x) / 2 + if (source.x > target.x) 70f else -70f,
            min(source.y, target.y) - 60f,
        )
        particles += SaltyParticle(
            id = nextParticleId++, born = t, life = 0.62,
            source = source, control = control, target = target,
            label = label, onArrive = onArrive,
        )
    }

    /** A radial ✦ burst (spec §10.2). */
    fun burst(center: Offset, count: Int) {
        if (reducedMotion) return
        repeat(count) { i ->
            val p = SaltyParticle(
                id = nextParticleId++, born = t,
                life = 0.7 + Random.nextDouble() * 0.35,
                colorIndex = i % 3,
                size = (9 + Random.nextDouble() * 9).toFloat(),
            )
            p.position = center
            p.velocity = Offset(
                ((Random.nextDouble() - 0.5) * 300).toFloat(),
                (-90 - Random.nextDouble() * 200).toFloat(),
            )
            p.rotation = Random.nextDouble() * 360
            p.spin = (Random.nextDouble() - 0.5) * 720
            particles += p
        }
    }

    private companion object {
        const val MOOD_CROSSFADE = 0.25
    }
}
