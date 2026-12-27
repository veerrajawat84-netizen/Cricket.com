package com.example.core.engine

import com.example.core.model.DeliveryType
import com.example.core.model.DrsData
import com.example.core.model.PitchType
import com.example.core.model.ShotType
import com.example.core.model.TimingQuality
import com.example.core.model.Vec3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic 120 Hz fixed-timestep 3D cricket ball physics solver.
 * Coordinate system (meters):
 *   Origin (0, 0, 0) = center of pitch.
 *   +Z = bowler end stumps at z = +10.06m (release ~ z = +9.6m).
 *   -Z = striker end stumps at z = -10.06m (batter crease ~ z = -8.84m).
 *   +X = off side for right-handed batter facing bowler (+Z).
 *   Y  = up (ground = 0).
 */
class CricketPhysicsEngine {
    companion object {
        const val GRAVITY = -9.81f
        const val FIXED_DT = 1f / 120f
        const val BALL_RADIUS = 0.036f
        const val STUMP_Z_STRIKER = -10.06f
        const val STUMP_Z_BOWLER = 10.06f
        const val STUMP_HALF_WIDTH = 0.145f // ~22.86cm + ball radius forgiveness
        const val STUMP_HEIGHT = 0.74f
        const val BOUNDARY_RADIUS = 62f
        const val PITCH_HALF_WIDTH = 1.52f
        const val PITCH_HALF_LENGTH = 10.2f
    }

    var pos = Vec3(0f, 1.88f, 9.6f)
        private set
    var vel = Vec3(0f, 0f, -36f)
        private set
    var spinX = 0f // sideways curve / turn m/s^2 before bounce & kick on bounce
        private set
    var swingAccelX = 0f
        private set
    var bounced = false
        private set
    var bouncePos: Vec3? = null
        private set
    var hitBat = false
        private set
    var hitStumps = false
        private set
    var pitchType = PitchType.FLAT_BATTING
    var maxDistance = 0f
        private set
    var crossedBoundary = false
        private set
    var hitGroundAfterBat = false
        private set

    // Bails rigid-body state
    var bailLeftPos = Vec3(-0.07f, 0.72f, STUMP_Z_STRIKER)
        private set
    var bailRightPos = Vec3(0.07f, 0.72f, STUMP_Z_STRIKER)
        private set
    private var bailLeftVel = Vec3()
    private var bailRightVel = Vec3()

    val trajectoryLog = ArrayList<Vec3>(180)

    fun resetForDelivery() {
        pos = Vec3(0.32f, 1.98f, 9.6f)
        vel = Vec3(0f, 0f, 0f)
        spinX = 0f
        swingAccelX = 0f
        bounced = false
        bouncePos = null
        hitBat = false
        hitStumps = false
        hitGroundAfterBat = false
        maxDistance = 0f
        crossedBoundary = false
        bailLeftPos = Vec3(-0.07f, 0.72f, STUMP_Z_STRIKER)
        bailRightPos = Vec3(0.07f, 0.72f, STUMP_Z_STRIKER)
        bailLeftVel = Vec3()
        bailRightVel = Vec3()
        trajectoryLog.clear()
    }

    /**
     * Launch a realistic delivery so it pitches near (targetX, targetZ) with swing/spin/pace.
     */
    fun launchDelivery(
        delivery: DeliveryType,
        targetX: Float,
        targetZ: Float,
        speedKmh: Float,
        pitch: PitchType,
        accuracyFactor: Float = 1f,
        overTheWicketSign: Float = 1f
    ) {
        resetForDelivery()
        pitchType = pitch
        val releasePos = Vec3(0.38f * overTheWicketSign, 2.02f, 9.6f)
        pos = releasePos

        val clampedSpeedMs = (speedKmh / 3.6f).coerceIn(20f, 44f)
        val clampedZ = targetZ.coerceIn(-9.6f, 3.0f)
        val dz = clampedZ - releasePos.z // negative
        val estFlightTime = abs(dz) / clampedSpeedMs

        val accuracyJitter = (1f - accuracyFactor.coerceIn(0f, 1f)) * 0.28f
        val effectiveTargetX = targetX + (if (delivery.isShort) 0.05f else 0f) * accuracyJitter

        // Include swing drift compensation so accurate balls land near the reticle
        swingAccelX = delivery.swingX * pitch.seamFactor * (if (delivery == DeliveryType.OFF_SPIN || delivery == DeliveryType.LEG_SPIN) 0f else 1f)
        spinX = delivery.spinX * pitch.spinFactor

        val dx = effectiveTargetX - releasePos.x - 0.5f * swingAccelX * estFlightTime * estFlightTime
        val vx = dx / estFlightTime
        val vz = dz / estFlightTime
        // y(t) = y0 + vy*t + 0.5*g*t^2 = BALL_RADIUS
        val vy = (BALL_RADIUS - releasePos.y - 0.5f * GRAVITY * estFlightTime * estFlightTime) / estFlightTime

        vel = Vec3(vx, vy, vz)
        trajectoryLog.add(pos)
    }

    /**
     * Estimate when the current delivery reaches the batting crease (z = -8.7m).
     */
    fun estimateArrivalTimeAtCrease(creaseZ: Float = -8.75f): Float {
        if (vel.z >= -0.1f) return 0f
        return ((creaseZ - pos.z) / vel.z).coerceAtLeast(0f)
    }

    /**
     * Convert a landscape swipe vector (dx, dy in screen px where up is negative dy)
     * into a cricket shot type and ground direction vector (world X, Z).
     */
    fun classifySwipeShot(
        dx: Float,
        dy: Float,
        isShortBall: Boolean,
        loftMode: Boolean
    ): Pair<ShotType, Float> {
        val len = hypot(dx, dy)
        if (len < 16f) return ShotType.DEFENCE to 0f
        // Angle in degrees: 0 = straight down pitch (+Z), +90 = off side (+X), -90 = leg side (-X)
        val angleDeg = Math.toDegrees(atan2(dx.toDouble(), (-dy).toDouble())).toFloat()
        val shot = when {
            loftMode && abs(angleDeg) < 60f -> ShotType.LOFTED
            abs(angleDeg) <= 18f -> if (dy > 0) ShotType.DEFENCE else ShotType.STRAIGHT_DRIVE
            angleDeg in 18f..68f -> ShotType.COVER_DRIVE
            angleDeg > 68f && angleDeg <= 125f -> if (isShortBall) ShotType.CUT else ShotType.COVER_DRIVE
            angleDeg in -68f..-18f -> if (isShortBall) ShotType.PULL else ShotType.FLICK
            angleDeg < -68f && angleDeg >= -125f -> if (isShortBall) ShotType.HOOK else ShotType.SWEEP
            else -> ShotType.DEFENCE
        }
        return shot to angleDeg
    }

    /**
     * Apply bat-ball collision physics based on swipe direction, timing quality, batter ratings & loft.
     */
    fun applyBatShot(
        shotType: ShotType,
        swipeAngleDeg: Float,
        timing: TimingQuality,
        powerRating: Int,
        battingRating: Int,
        loftMode: Boolean
    ): Float {
        hitBat = true
        hitGroundAfterBat = false
        swingAccelX = 0f
        spinX = 0f

        if (timing == TimingQuality.MISSED) {
            return 0f
        }

        val rad = (swipeAngleDeg * PI / 180.0).toFloat()
        val ratingBoost = 0.72f + ((powerRating + battingRating) / 200f) * 0.56f
        val baseSpeed = when (shotType) {
            ShotType.DEFENCE -> 5.8f
            ShotType.STRAIGHT_DRIVE, ShotType.COVER_DRIVE -> 26.5f
            ShotType.PULL, ShotType.HOOK -> 28.5f
            ShotType.CUT -> 25.0f
            ShotType.FLICK, ShotType.SWEEP -> 23.0f
            ShotType.LOFTED -> 32.0f
        }
        val loftBoost = if (loftMode || shotType == ShotType.LOFTED || shotType == ShotType.HOOK) 1.18f else 0.96f
        val launchSpeed = (baseSpeed * timing.multiplier * ratingBoost * loftBoost).coerceIn(4f, 40f)

        val elevationDeg = when {
            shotType == ShotType.DEFENCE -> 4f
            loftMode || shotType == ShotType.LOFTED -> when (timing) {
                TimingQuality.PERFECT -> 31f
                TimingQuality.GOOD -> 34f
                TimingQuality.EARLY -> 42f
                TimingQuality.LATE -> 38f
                else -> 0f
            }
            shotType == ShotType.HOOK || shotType == ShotType.PULL -> 21f
            shotType == ShotType.SWEEP -> 14f
            else -> 9f
        }
        val elevRad = (elevationDeg * PI / 180.0).toFloat()

        // Slight edge deflection for early/late timing
        val timingAngleJitter = when (timing) {
            TimingQuality.EARLY -> -0.18f
            TimingQuality.LATE -> 0.22f
            else -> 0f
        }
        val horizSpeed = launchSpeed * cos(elevRad)
        val vx = horizSpeed * sin(rad + timingAngleJitter)
        val vz = horizSpeed * cos(rad + timingAngleJitter)
        val vy = launchSpeed * sin(elevRad)

        vel = Vec3(vx, vy, vz)
        return launchSpeed
    }

    /**
     * Step physics forward by dt (internally sub-stepped at FIXED_DT).
     */
    fun step(dt: Float): Boolean {
        val steps = (dt / FIXED_DT).toInt().coerceIn(1, 16)
        val h = dt / steps
        var justHitStumps = false

        repeat(steps) {
            // Air drag + Magnus swing
            val drag = if (hitBat) 0.22f else 0.08f
            val ax = (if (!bounced && !hitBat) swingAccelX else 0f) - vel.x * drag
            val ay = GRAVITY - vel.y * (drag * 0.6f)
            val az = -vel.z * drag

            vel = Vec3(vel.x + ax * h, vel.y + ay * h, vel.z + az * h)
            pos = Vec3(pos.x + vel.x * h, pos.y + vel.y * h, pos.z + vel.z * h)

            // Ground collision (pitch vs outfield)
            if (pos.y <= BALL_RADIUS) {
                pos = Vec3(pos.x, BALL_RADIUS, pos.z)
                val onPitch = abs(pos.x) <= PITCH_HALF_WIDTH && abs(pos.z) <= PITCH_HALF_LENGTH
                val restitution = if (hitBat) 0.42f else if (onPitch) pitchType.bounceFactor else 0.36f
                val friction = if (hitBat) (if (onPitch) 0.94f else 0.89f) else 0.93f

                if (!bounced && !hitBat) {
                    bounced = true
                    bouncePos = pos
                    // Spin turns sharply off the pitch on bounce; seam jags subtly
                    val kickX = if (abs(spinX) > 0.2f) spinX * 1.45f else swingAccelX * 0.22f
                    vel = Vec3(vel.x * friction + kickX, -vel.y * restitution, vel.z * friction)
                } else {
                    if (hitBat) hitGroundAfterBat = true
                    val nextVy = -vel.y * restitution
                    vel = Vec3(
                        vel.x * friction,
                        if (abs(nextVy) < 0.65f) 0f else nextVy,
                        vel.z * friction
                    )
                    if (abs(vel.y) < 0.05f) {
                        vel = Vec3(vel.x * 0.992f, 0f, vel.z * 0.992f)
                    }
                }
            }

            // Stumps collision check at striker end
            if (!hitBat && !hitStumps && abs(pos.z - STUMP_Z_STRIKER) < 0.14f) {
                if (abs(pos.x) <= STUMP_HALF_WIDTH && pos.y in 0f..STUMP_HEIGHT) {
                    hitStumps = true
                    justHitStumps = true
                    bailLeftVel = Vec3(-1.8f, 3.6f, -3.2f)
                    bailRightVel = Vec3(2.0f, 3.9f, -2.8f)
                    vel = Vec3(vel.x * 0.25f + 0.8f, 1.4f, -vel.z * 0.22f)
                }
            }

            // Update flying bails if shattered
            if (hitStumps) {
                bailLeftVel = Vec3(bailLeftVel.x, bailLeftVel.y + GRAVITY * h, bailLeftVel.z)
                bailRightVel = Vec3(bailRightVel.x, bailRightVel.y + GRAVITY * h, bailRightVel.z)
                bailLeftPos = Vec3(
                    bailLeftPos.x + bailLeftVel.x * h,
                    (bailLeftPos.y + bailLeftVel.y * h).coerceAtLeast(0.02f),
                    bailLeftPos.z + bailLeftVel.z * h
                )
                bailRightPos = Vec3(
                    bailRightPos.x + bailRightVel.x * h,
                    (bailRightPos.y + bailRightVel.y * h).coerceAtLeast(0.02f),
                    bailRightPos.z + bailRightVel.z * h
                )
            }

            if (hitBat) {
                val dist = hypot(pos.x, pos.z - STUMP_Z_STRIKER)
                if (dist > maxDistance) maxDistance = dist
                if (dist >= BOUNDARY_RADIUS) crossedBoundary = true
            }
        }

        if (trajectoryLog.size < 220) {
            trajectoryLog.add(pos)
        }
        return justHitStumps
    }

    /**
     * Predict Hawk-Eye LBW ball-tracking data from the recorded pitch/flight trajectory.
     */
    fun computeHawkEyeDrs(remainingReviews: Int, padImpactPos: Vec3): DrsData {
        val pitchPoint = bouncePos ?: Vec3(padImpactPos.x, 0f, -5f)
        val pitchedInLine = pitchPoint.x >= -STUMP_HALF_WIDTH - 0.08f // allows outside-off for RHB
        val impactInLine = abs(padImpactPos.x) <= STUMP_HALF_WIDTH + 0.05f

        // Simple ballistic continuation to stump plane
        val dz = STUMP_Z_STRIKER - padImpactPos.z
        val tToStumps = if (vel.z < -0.5f) (dz / vel.z).coerceIn(0f, 0.5f) else 0.08f
        val projectedX = padImpactPos.x + vel.x * tToStumps + spinX * tToStumps * 0.4f
        val projectedY = (padImpactPos.y + vel.y * tToStumps + 0.5f * GRAVITY * tToStumps * tToStumps).coerceAtLeast(0.05f)
        val hittingStumps = abs(projectedX) <= STUMP_HALF_WIDTH + 0.02f && projectedY <= STUMP_HEIGHT + 0.02f

        val pts = ArrayList<Vec3>(trajectoryLog.takeLast(60))
        val samples = 10
        for (i in 1..samples) {
            val f = i.toFloat() / samples
            val t = tToStumps * f
            pts.add(
                Vec3(
                    padImpactPos.x + vel.x * t + spinX * t * 0.4f * f,
                    (padImpactPos.y + vel.y * t + 0.5f * GRAVITY * t * t).coerceAtLeast(0.04f),
                    padImpactPos.z + vel.z * t
                )
            )
        }

        return DrsData(
            active = true,
            pitchedInLine = pitchedInLine,
            impactInLine = impactInLine,
            hittingStumps = hittingStumps,
            verdictOut = pitchedInLine && impactInLine && hittingStumps,
            trajectoryPoints = pts,
            remainingReviews = (remainingReviews - 1).coerceAtLeast(0)
        )
    }

    fun isBallResting(): Boolean {
        val speed = sqrt(vel.x * vel.x + vel.y * vel.y + vel.z * vel.z)
        return speed < 0.7f && pos.y <= BALL_RADIUS + 0.05f
    }

    fun ballSpeedKmh(): Float = sqrt(vel.x * vel.x + vel.y * vel.y + vel.z * vel.z) * 3.6f

    /**
     * Trigger shattered stumps externally (e.g., on direct-hit run-out).
     */
    fun shatterStumps() {
        hitStumps = true
        bailLeftVel = Vec3(-1.6f, 3.3f, -2.5f)
        bailRightVel = Vec3(1.8f, 3.5f, -2.2f)
    }
}
