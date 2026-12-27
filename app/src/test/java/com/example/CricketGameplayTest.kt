package com.example

import com.example.core.data.DefaultTeams
import com.example.core.engine.CricketPhysicsEngine
import com.example.core.engine.MatchEngine
import com.example.core.engine.TournamentEngine
import com.example.core.model.DeliveryType
import com.example.core.model.Difficulty
import com.example.core.model.GameMode
import com.example.core.model.MatchFormat
import com.example.core.model.MatchPhase
import com.example.core.model.PitchType
import com.example.core.model.ShotType
import com.example.core.model.TimeOfDay
import com.example.core.model.TimingQuality
import com.example.core.model.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CricketGameplayTest {

    @Test
    fun physics_yorkerBounceAndSwing_travelsTowardStumps() {
        val physics = CricketPhysicsEngine()
        physics.launchDelivery(
            delivery = DeliveryType.INSWING,
            targetX = 0f,
            targetZ = -5.0f,
            speedKmh = 138f,
            pitch = PitchType.GREEN_SEAM,
            accuracyFactor = 1f
        )
        repeat(90) { physics.step(1f / 60f) }
        assertTrue("Ball should travel down pitch toward striker end", physics.pos.z < 0f)
        assertTrue("Ball trajectory log should record frames", physics.trajectoryLog.size > 10)
    }

    @Test
    fun physics_coverDrivePerfectTiming_launchesBallFast() {
        val physics = CricketPhysicsEngine()
        physics.launchDelivery(DeliveryType.OUTSWING, 0.1f, -5.2f, 132f, PitchType.FLAT_BATTING)
        val (shot, angle) = physics.classifySwipeShot(dx = 120f, dy = -140f, isShortBall = false, loftMode = false)
        assertEquals(ShotType.COVER_DRIVE, shot)
        val speed = physics.applyBatShot(shot, angle, TimingQuality.PERFECT, powerRating = 88, battingRating = 86, loftMode = true)
        assertTrue("Perfect lofted cover drive should launch fast", speed > 26f)
        repeat(120) { physics.step(1f / 60f) }
        assertTrue("Ball should travel well downfield", physics.maxDistance > 25f)
    }

    @Test
    fun physics_hawkEyeDrs_returnsTrajectoryAndVerdict() {
        val physics = CricketPhysicsEngine()
        physics.launchDelivery(DeliveryType.OFF_SPIN, 0f, -5.5f, 88f, PitchType.DUSTY_SPIN)
        repeat(35) { physics.step(1f / 60f) }
        val drs = physics.computeHawkEyeDrs(remainingReviews = 2, padImpactPos = Vec3(0.01f, 0.42f, -8.5f))
        assertTrue("DRS trajectory should contain projected points", drs.trajectoryPoints.isNotEmpty())
        assertEquals(1, drs.remainingReviews)
    }

    @Test
    fun matchEngine_tossAndDelivery_updatesState() {
        val engine = MatchEngine()
        val teamA = DefaultTeams.internationalTeams[0]
        val teamB = DefaultTeams.internationalTeams[1]
        engine.startNewMatch(
            mode = GameMode.QUICK_MATCH,
            format = MatchFormat.T20,
            oversLimit = 2,
            userTeam = teamA,
            opponentTeam = teamB,
            stadiumName = "Test Arena",
            timeOfDay = TimeOfDay.NIGHT,
            pitchType = PitchType.FLAT_BATTING,
            difficulty = Difficulty.PRO
        )
        assertEquals(MatchPhase.INTRO, engine.state.value?.phase)
        engine.proceedToToss()
        assertEquals(MatchPhase.TOSS, engine.state.value?.phase)
        engine.performToss(userCalledHeads = true, userWantsToBatIfWon = true)
        val state = engine.state.value
        assertNotNull(state)
        assertTrue(state!!.phase == MatchPhase.DELIVERY_AIM || state.phase == MatchPhase.BOWL_RUNUP)
        assertNotNull(state.activeInnings)
    }

    @Test
    fun tournamentEngine_simulatesFixturesAndUpdatesPoints() {
        var bracket = TournamentEngine.createNew(GameMode.IPL_MODE, DefaultTeams.iplTeams)
        assertEquals(6, bracket.standings.size)
        assertTrue(bracket.fixtures.isNotEmpty())
        bracket = TournamentEngine.simulateNextFixture(bracket, "ipl_mum")
        val totalPlayed = bracket.standings.sumOf { it.played }
        assertEquals(2, totalPlayed)
        val totalPts = bracket.standings.sumOf { it.points }
        assertEquals(2, totalPts)
    }
}
