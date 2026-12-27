package com.example.core.engine

import com.example.core.model.BallRecord
import com.example.core.model.BatterLine
import com.example.core.model.BowlerLine
import com.example.core.model.CricketTeam
import com.example.core.model.DeliveryType
import com.example.core.model.Difficulty
import com.example.core.model.DismissalType
import com.example.core.model.DrsData
import com.example.core.model.GameMode
import com.example.core.model.InningsState
import com.example.core.model.MatchFormat
import com.example.core.model.MatchPhase
import com.example.core.model.MatchState
import com.example.core.model.PitchType
import com.example.core.model.ReplayFrame
import com.example.core.model.ShotType
import com.example.core.model.TimeOfDay
import com.example.core.model.TimingQuality
import com.example.core.model.UmpireSignal
import com.example.core.model.Vec3
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Complete cricket rules, AI, replay buffer, and match loop engine.
 * Driven by a coroutine ticker in GameViewModel so physics stays smooth & deterministic.
 */
class MatchEngine(
    private val onBatCrack: (Float) -> Unit = {},
    private val onEdgeSnick: () -> Unit = {},
    private val onPitchBounce: () -> Unit = {},
    private val onStumpShatter: () -> Unit = {},
    private val onCrowdCheer: (Float) -> Unit = {},
    private val onUmpireChime: () -> Unit = {},
    private val onCommentary: (String, String) -> Unit = { _, _ -> }
) {
    val physics = CricketPhysicsEngine()

    private val _state = MutableStateFlow<MatchState?>(null)
    val state: StateFlow<MatchState?> = _state.asStateFlow()

    // Circular replay buffer (240 frames @ ~30 Hz = 8 seconds of slow-mo replay)
    private val replayFrames = ArrayList<ReplayFrame>(240)
    private var replayCursor = 0f

    // Fielder base positions (9 outfielders in world coordinates, keeper separate)
    val fielderPositions = arrayOf(
        Vec3(12f, 0f, -15f),   // Slip / Gully
        Vec3(22f, 0f, -4f),    // Point
        Vec3(24f, 0f, 16f),    // Cover
        Vec3(14f, 0f, 34f),    // Mid-off
        Vec3(-14f, 0f, 34f),   // Mid-on
        Vec3(-26f, 0f, 16f),   // Mid-wicket
        Vec3(-22f, 0f, -6f),   // Square leg
        Vec3(-12f, 0f, -24f),  // Fine leg
        Vec3(34f, 0f, 40f)     // Long-off / deep
    )

    private var phaseTimer = 0f
    private var pendingUserShot = false
    private var userShotType = ShotType.COVER_DRIVE
    private var userShotAngle = 25f
    private var userTiming = TimingQuality.GOOD
    private var shotWindowOpened = false
    private var ballBouncedPlayed = false
    private var outcomeResolved = false
    private var runsTakenThisBall = 0
    private var currentOverRuns = 0
    private var deliveryIsWide = false
    private var deliveryIsNoBall = false
    private var padImpactForLbw: Vec3? = null
    private var replayRecordTick = 0
    private var activeFielderTarget = fielderPositions[2]
    private var activeFielderIdx = 2
    private var prevPhaseBeforeReplay = MatchPhase.DELIVERY_AIM

    fun startNewMatch(
        mode: GameMode,
        format: MatchFormat,
        oversLimit: Int,
        userTeam: CricketTeam,
        opponentTeam: CricketTeam,
        stadiumName: String,
        timeOfDay: TimeOfDay,
        pitchType: PitchType,
        difficulty: Difficulty,
        isPractice: Boolean = false
    ) {
        replayFrames.clear()
        physics.resetForDelivery()
        val effectiveOvers = if (isPractice) 99 else oversLimit.coerceIn(1, 90)
        val initialPhase = if (isPractice) MatchPhase.DELIVERY_AIM else MatchPhase.INTRO
        val initialInnings = buildInnings(userTeam, opponentTeam, null)
        _state.value = MatchState(
            mode = mode,
            format = format,
            totalOvers = effectiveOvers,
            timeOfDay = timeOfDay,
            pitchType = pitchType,
            difficulty = difficulty,
            stadiumName = stadiumName,
            userTeam = userTeam,
            opponentTeam = opponentTeam,
            userBattingFirst = true,
            currentInningsNumber = 1,
            inningsList = listOf(initialInnings),
            phase = initialPhase,
            isPracticeMode = isPractice,
            commentaryEn = if (isPractice) {
                "Welcome to Practice Nets! Swipe to hit shots against the bowling machine."
            } else {
                "Welcome live from $stadiumName for this ${format.label} clash between ${userTeam.name} and ${opponentTeam.name}!"
            },
            commentaryHi = if (isPractice) {
                "प्रैक्टिस नेट्स में आपका स्वागत है! स्वाइप करके शानदार शॉट खेलें।"
            } else {
                "$stadiumName से लाइव! ${userTeam.name} बनाम ${opponentTeam.name}, शानदार मुकाबला शुरू होने वाला है।"
            }
        )
        phaseTimer = 0f
        if (isPractice) {
            prepareAiDeliveryAndRunUp()
        } else {
            val s = _state.value!!
            onCommentary(s.commentaryEn, s.commentaryHi)
        }
    }

    private fun buildInnings(
        batting: CricketTeam,
        bowling: CricketTeam,
        target: Int?
    ): InningsState {
        return InningsState(
            battingTeam = batting,
            bowlingTeam = bowling,
            targetRuns = target,
            strikerIdx = 0,
            nonStrikerIdx = 1,
            nextBatterIdx = 2,
            currentBowlerIdx = bowling.squad.lastIndex.coerceAtLeast(0),
            batters = batting.squad.map { BatterLine(player = it) },
            bowlers = bowling.squad.map { BowlerLine(player = it) }
        )
    }

    fun proceedToToss() {
        val s = _state.value ?: return
        _state.value = s.copy(phase = MatchPhase.TOSS)
    }

    fun performToss(userCalledHeads: Boolean, userWantsToBatIfWon: Boolean? = null) {
        val s = _state.value ?: return
        val coinHeads = Random.nextBoolean()
        val userWon = (coinHeads == userCalledHeads)
        val userBatsFirst = if (userWon) {
            userWantsToBatIfWon ?: true
        } else {
            Random.nextBoolean() // AI decides
        }
        val winnerName = if (userWon) s.userTeam.name else s.opponentTeam.name
        val decisionText = when {
            userWon && userBatsFirst -> "BAT"
            userWon && !userBatsFirst -> "BOWL"
            !userWon && !userBatsFirst -> "BAT"
            else -> "BOWL"
        }
        val battingTeam = if (userBatsFirst) s.userTeam else s.opponentTeam
        val bowlingTeam = if (userBatsFirst) s.opponentTeam else s.userTeam
        val commEn = "$winnerName won the toss and elected to $decisionText first!"
        val commHi = "$winnerName ने टॉस जीता और पहले ${if (decisionText == "BAT") "बल्लेबाजी" else "गेंदबाजी"} का फैसला किया!"

        _state.value = s.copy(
            userBattingFirst = userBatsFirst,
            tossWinnerName = winnerName,
            tossDecision = decisionText,
            inningsList = listOf(buildInnings(battingTeam, bowlingTeam, null)),
            phase = MatchPhase.DELIVERY_AIM,
            commentaryEn = commEn,
            commentaryHi = commHi
        )
        onUmpireChime()
        onCommentary(commEn, commHi)
        if (userBatsFirst) {
            phaseTimer = 0f
            prepareAiDeliveryAndRunUp()
        }
    }

    fun selectDelivery(delivery: DeliveryType) {
        val s = _state.value ?: return
        if (s.phase != MatchPhase.DELIVERY_AIM || s.isUserBatting) return
        _state.value = s.copy(
            selectedDelivery = delivery,
            aimZ = delivery.targetZ,
            ballSpeedKmh = delivery.speedKmhBase
        )
    }

    fun updateBowlingAim(aimX: Float, aimZ: Float) {
        val s = _state.value ?: return
        if (s.phase != MatchPhase.DELIVERY_AIM || s.isUserBatting) return
        _state.value = s.copy(
            aimX = aimX.coerceIn(-1.15f, 1.15f),
            aimZ = aimZ.coerceIn(-9.5f, 2.5f)
        )
    }

    fun toggleLoftMode() {
        val s = _state.value ?: return
        _state.value = s.copy(loftMode = !s.loftMode)
    }

    fun togglePause() {
        val s = _state.value ?: return
        _state.value = s.copy(isPaused = !s.isPaused)
    }

    /**
     * Triggered when user bowls with their release meter accuracy (0f..1f).
     */
    fun bowlUserDelivery(meterAccuracy: Float) {
        val s = _state.value ?: return
        if (s.phase != MatchPhase.DELIVERY_AIM || s.isUserBatting) return
        val acc = meterAccuracy.coerceIn(0.25f, 1f)
        val speed = s.selectedDelivery.speedKmhBase * (0.94f + acc * 0.1f)
        deliveryIsNoBall = acc < 0.31f && Random.nextFloat() < 0.55f
        deliveryIsWide = abs(s.aimX) > 0.92f && s.selectedDelivery != DeliveryType.BOUNCER
        startRunUp(s.selectedDelivery, s.aimX, s.aimZ, speed, acc)
    }

    /**
     * AI picks tactical delivery when user is batting or in Practice Nets.
     */
    fun prepareAiDeliveryAndRunUp() {
        val s = _state.value ?: return
        if (s.phase != MatchPhase.DELIVERY_AIM) return
        val inv = s.activeInnings ?: return
        val bowler = inv.bowlers.getOrNull(inv.currentBowlerIdx)?.player
        val deliveryPool = if (bowler?.bowlingStyle?.isSpin == true) {
            listOf(DeliveryType.OFF_SPIN, DeliveryType.LEG_SPIN, DeliveryType.SLOWER)
        } else {
            listOf(DeliveryType.INSWING, DeliveryType.OUTSWING, DeliveryType.YORKER, DeliveryType.BOUNCER, DeliveryType.SLOWER)
        }
        val chosen = deliveryPool.random()
        val aimX = (Random.nextFloat() - 0.5f) * 0.58f
        val aimZ = (chosen.targetZ + (Random.nextFloat() - 0.5f) * 1.4f).coerceIn(-9.4f, 2.2f)
        val speed = chosen.speedKmhBase + (Random.nextFloat() - 0.5f) * 6f
        deliveryIsWide = Random.nextFloat() < 0.045f
        deliveryIsNoBall = !s.isPracticeMode && Random.nextFloat() < 0.025f
        val effAimX = if (deliveryIsWide) (if (Random.nextBoolean()) 1.05f else -1.05f) else aimX
        startRunUp(chosen, effAimX, aimZ, speed, s.difficulty.aiBowlingSkill)
    }

    private fun startRunUp(
        delivery: DeliveryType,
        aimX: Float,
        aimZ: Float,
        speedKmh: Float,
        accuracy: Float
    ) {
        val s = _state.value ?: return
        physics.resetForDelivery()
        replayFrames.clear()
        pendingUserShot = false
        shotWindowOpened = false
        ballBouncedPlayed = false
        outcomeResolved = false
        runsTakenThisBall = 0
        padImpactForLbw = null

        _state.value = s.copy(
            phase = MatchPhase.BOWL_RUNUP,
            selectedDelivery = delivery,
            aimX = aimX,
            aimZ = aimZ,
            ballSpeedKmh = speedKmh,
            bowlerRunProgress = 0f,
            batterSwingProgress = 0f,
            stumpsBroken = false,
            bailLeftPos = Vec3(-0.07f, 0.72f, CricketPhysicsEngine.STUMP_Z_STRIKER),
            bailRightPos = Vec3(0.07f, 0.72f, CricketPhysicsEngine.STUMP_Z_STRIKER),
            ballTrail = emptyList(),
            bounceMarker = Vec3(aimX, 0.02f, aimZ),
            umpSignal = UmpireSignal.NONE,
            lastBannerText = "",
            lastBannerSub = "",
            canAppealLbw = false,
            keeperDiveX = 0f,
            runsRunning = false,
            runAttemptCount = 0
        )
        phaseTimer = 0f
        pendingAccuracy = accuracy
    }

    private var pendingAccuracy = 0.85f

    /**
     * Triggered by landscape swipe gesture while batting.
     */
    fun onUserSwipeShot(dx: Float, dy: Float) {
        val s = _state.value ?: return
        if (!s.isUserBatting) return
        if (s.phase != MatchPhase.BALL_IN_FLIGHT && s.phase != MatchPhase.BOWL_RUNUP) return
        if (pendingUserShot || physics.hitBat) return

        val (shot, angleDeg) = physics.classifySwipeShot(dx, dy, s.selectedDelivery.isShort, s.loftMode)
        userShotType = shot
        userShotAngle = angleDeg
        pendingUserShot = true

        // Compute timing relative to arrival at batting crease
        val etaMs = if (s.phase == MatchPhase.BOWL_RUNUP) {
            550f
        } else {
            physics.estimateArrivalTimeAtCrease() * 1000f
        }
        val window = s.difficulty.timingWindowMs
        userTiming = when {
            etaMs in 30f..window -> TimingQuality.PERFECT
            etaMs in 0f..(window * 1.9f) -> TimingQuality.GOOD
            etaMs in (window * 1.9f)..390f -> TimingQuality.EARLY
            etaMs < 30f -> TimingQuality.LATE
            else -> TimingQuality.MISSED
        }

        // Execute swing immediately if ball is close enough, else queue for crease
        if (s.phase == MatchPhase.BALL_IN_FLIGHT && etaMs < 240f) {
            executeBatContact(shot, angleDeg, userTiming)
        }
    }

    /**
     * Optional quick tap button to trigger a defensive block or straight lofted shot.
     */
    fun triggerQuickShot(shotType: ShotType) {
        when (shotType) {
            ShotType.DEFENCE -> onUserSwipeShot(0f, 90f)
            ShotType.COVER_DRIVE -> onUserSwipeShot(110f, -120f)
            ShotType.STRAIGHT_DRIVE -> onUserSwipeShot(0f, -180f)
            ShotType.PULL -> onUserSwipeShot(-120f, -100f)
            ShotType.HOOK -> onUserSwipeShot(-160f, -45f)
            ShotType.SWEEP -> onUserSwipeShot(-150f, 40f)
            else -> onUserSwipeShot(15f, -190f)
        }
    }

    private fun executeBatContact(shot: ShotType, angleDeg: Float, timing: TimingQuality) {
        val s = _state.value ?: return
        val inv = s.activeInnings ?: return
        val batter = inv.batters.getOrNull(inv.strikerIdx)?.player ?: return
        if (physics.hitBat) return

        val launchSpeed = physics.applyBatShot(
            shotType = shot,
            swipeAngleDeg = angleDeg,
            timing = timing,
            powerRating = batter.powerRating,
            battingRating = batter.battingRating,
            loftMode = s.loftMode || shot == ShotType.LOFTED
        )

        if (timing == TimingQuality.MISSED) {
            onEdgeSnick()
        } else {
            onBatCrack((launchSpeed / 36f).coerceIn(0.4f, 1f))
            // Choose nearest fielder to ball trajectory direction
            val targetX = physics.vel.x * 1.4f
            val targetZ = physics.vel.z * 1.4f
            var bestIdx = 0
            var bestDist = Float.MAX_VALUE
            for (i in fielderPositions.indices) {
                val fp = fielderPositions[i]
                val d = hypot(fp.x - targetX, fp.z - targetZ)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = i
                }
            }
            activeFielderIdx = bestIdx
            activeFielderTarget = fielderPositions[bestIdx]
        }

        _state.value = s.copy(
            phase = if (timing == TimingQuality.MISSED) MatchPhase.BALL_IN_FLIGHT else MatchPhase.FIELDING,
            activeShot = shot,
            lastTiming = timing,
            batterSwingProgress = 0.2f,
            activeFielderIdx = activeFielderIdx,
            fielderChasePos = activeFielderTarget,
            lastBannerText = if (timing == TimingQuality.PERFECT) "PERFECT TIMING!" else timing.label,
            lastBannerSub = shot.label
        )
    }

    fun requestExtraRun() {
        val s = _state.value ?: return
        if (s.phase != MatchPhase.FIELDING || !s.isUserBatting) return
        if (s.runAttemptCount < 3) {
            _state.value = s.copy(runsRunning = true, runAttemptCount = s.runAttemptCount + 1)
        }
    }

    fun triggerLbwDrsReview() {
        val s = _state.value ?: return
        if (!s.canAppealLbw && s.drsData.remainingReviews <= 0) return
        val impact = padImpactForLbw ?: Vec3(0.02f, 0.42f, -8.5f)
        val drs = physics.computeHawkEyeDrs(s.drsData.remainingReviews, impact)
        onUmpireChime()
        val verdictText = if (drs.verdictOut) "DRS: OUT!" else "DRS: NOT OUT!"
        val commEn = if (drs.verdictOut) "Ball tracking confirms three reds! It's OUT on review!" else "Review overturned! Saved by Hawk-Eye!"
        val commHi = if (drs.verdictOut) "हॉक-आई में तीनों लाल! डीआरएस के बाद आउट!" else "अंपायर का फैसला बदला! नॉट आउट!"
        _state.value = s.copy(
            phase = MatchPhase.DRS_REVIEW,
            drsData = drs,
            umpSignal = if (drs.verdictOut) UmpireSignal.OUT else UmpireSignal.NOT_OUT,
            lastBannerText = verdictText,
            lastBannerSub = if (drs.hittingStumps) "HITTING STUMPS" else "MISSING",
            commentaryEn = commEn,
            commentaryHi = commHi,
            canAppealLbw = false
        )
        onCommentary(commEn, commHi)
    }

    fun dismissDrsAndContinue() {
        val s = _state.value ?: return
        if (s.phase != MatchPhase.DRS_REVIEW) return
        if (s.drsData.verdictOut) {
            physics.shatterStumps()
            onStumpShatter()
            recordBallOutcome(
                runs = 0,
                isWicket = true,
                dismissalType = DismissalType.LBW,
                isWide = false,
                isNoBall = false,
                distance = 0
            )
        } else {
            recordBallOutcome(
                runs = 0,
                isWicket = false,
                dismissalType = DismissalType.NONE,
                isWide = false,
                isNoBall = false,
                distance = 0
            )
        }
    }

    fun startInstantReplay() {
        val s = _state.value ?: return
        if (replayFrames.isEmpty()) return
        prevPhaseBeforeReplay = s.phase
        replayCursor = 0f
        _state.value = s.copy(
            phase = MatchPhase.REPLAY,
            replayFrameIndex = 0,
            replayFrameCount = replayFrames.size,
            replaySpeed = 0.5f
        )
    }

    fun setReplaySpeed(speed: Float) {
        val s = _state.value ?: return
        _state.value = s.copy(replaySpeed = speed.coerceIn(0.25f, 1.5f))
    }

    fun scrubReplay(fraction: Float) {
        val s = _state.value ?: return
        if (replayFrames.isEmpty()) return
        replayCursor = (fraction.coerceIn(0f, 1f) * (replayFrames.size - 1))
        val f = replayFrames[replayCursor.toInt().coerceIn(0, replayFrames.lastIndex)]
        _state.value = s.copy(
            replayFrameIndex = replayCursor.toInt(),
            ballPos = f.ballPos,
            stumpsBroken = f.stumpsBroken,
            bailLeftPos = f.bailLeftPos,
            bailRightPos = f.bailRightPos,
            bowlerRunProgress = f.bowlerRunProgress,
            batterSwingProgress = f.batterSwingProgress,
            activeShot = f.shotType,
            fielderChasePos = f.fielderChasePos,
            keeperDiveX = f.keeperDiveX,
            umpSignal = f.umpSignal
        )
    }

    fun exitReplay() {
        val s = _state.value ?: return
        if (s.phase != MatchPhase.REPLAY) return
        _state.value = s.copy(phase = prevPhaseBeforeReplay)
    }

    fun nextInnings() {
        val s = _state.value ?: return
        if (s.phase != MatchPhase.INNINGS_BREAK) return
        val prevInv = s.activeInnings ?: return
        val target = if (s.currentInningsNumber == 1) prevInv.runs + 1 else null
        val nextInv = buildInnings(prevInv.bowlingTeam, prevInv.battingTeam, target)
        currentOverRuns = 0
        val newList = s.inningsList + nextInv
        _state.value = s.copy(
            currentInningsNumber = s.currentInningsNumber + 1,
            inningsList = newList,
            phase = MatchPhase.DELIVERY_AIM,
            commentaryEn = "Innings break complete! ${nextInv.battingTeam.name} need ${target ?: "runs"} to win!",
            commentaryHi = "दूसरी पारी शुरू! ${nextInv.battingTeam.name} को जीत के लिए ${target ?: "रन"} चाहिए।"
        )
        if (_state.value?.isUserBatting == true) {
            prepareAiDeliveryAndRunUp()
        }
    }

    /**
     * Advance match simulation by dt seconds (called from Choreographer/Coroutine ~60Hz).
     */
    fun tick(dtRaw: Float) {
        val s = _state.value ?: return
        if (s.isPaused) return
        val dt = dtRaw.coerceIn(0f, 0.05f)
        phaseTimer += dt

        when (s.phase) {
            MatchPhase.INTRO -> {
                if (phaseTimer > 4.2f) {
                    _state.value = s.copy(phase = MatchPhase.TOSS)
                    phaseTimer = 0f
                }
            }
            MatchPhase.BOWL_RUNUP -> {
                val p = (phaseTimer / 0.85f).coerceIn(0f, 1f)
                if (p >= 1f) {
                    physics.launchDelivery(
                        delivery = s.selectedDelivery,
                        targetX = s.aimX,
                        targetZ = s.aimZ,
                        speedKmh = s.ballSpeedKmh,
                        pitch = s.pitchType,
                        accuracyFactor = pendingAccuracy
                    )
                    _state.value = s.copy(
                        phase = MatchPhase.BALL_IN_FLIGHT,
                        bowlerRunProgress = 1f,
                        ballPos = physics.pos,
                        ballTrail = listOf(physics.pos)
                    )
                    phaseTimer = 0f
                } else {
                    _state.value = s.copy(bowlerRunProgress = p)
                }
            }
            MatchPhase.BALL_IN_FLIGHT -> {
                val hitStumpsNow = physics.step(dt)
                if (physics.bounced && !ballBouncedPlayed) {
                    ballBouncedPlayed = true
                    onPitchBounce()
                }
                if (hitStumpsNow) {
                    onStumpShatter()
                }

                // Trigger pending user shot or AI batting when ball reaches batting crease
                if (!physics.hitBat && physics.pos.z <= -8.1f && physics.pos.z >= -9.8f) {
                    if (s.isUserBatting && pendingUserShot) {
                        executeBatContact(userShotType, userShotAngle, userTiming)
                        return
                    } else if (!s.isUserBatting && !shotWindowOpened) {
                        shotWindowOpened = true
                        performAiBattingDecision(s)
                        return
                    }
                }

                val trail = (s.ballTrail + physics.pos).takeLast(24)
                recordReplayFrame(s)
                _state.value = s.copy(
                    ballPos = physics.pos,
                    ballTrail = trail,
                    stumpsBroken = physics.hitStumps,
                    bailLeftPos = physics.bailLeftPos,
                    bailRightPos = physics.bailRightPos,
                    keeperDiveX = if (abs(physics.pos.x) > 0.6f) physics.pos.x * 0.7f else 0f
                )

                // Check delivery finished passing batter / stumps / wide / lbw
                if (physics.hitStumps) {
                    val isFreeHit = s.activeInnings?.freeHitActive == true
                    recordBallOutcome(
                        runs = 0,
                        isWicket = !isFreeHit && !s.isPracticeMode,
                        dismissalType = DismissalType.BOWLED,
                        isWide = false,
                        isNoBall = deliveryIsNoBall,
                        distance = 0
                    )
                } else if (physics.pos.z < -12.6f || phaseTimer > 2.2f) {
                    // Check LBW possibility on balls pitching inline and hitting pad height
                    val closeLbw = abs(physics.pos.x) < 0.28f && physics.pos.y in 0.12f..0.78f && !deliveryIsWide
                    if (closeLbw && !s.isPracticeMode && Random.nextFloat() < 0.34f) {
                        padImpactForLbw = Vec3(physics.pos.x, physics.pos.y, -8.8f)
                        val isOutLbw = Random.nextFloat() < 0.55f
                        if (isOutLbw) {
                            _state.value = _state.value?.copy(
                                canAppealLbw = true,
                                lastBannerText = "BIG APPEAL!",
                                lastBannerSub = "Tap DRS or Continue",
                                umpSignal = UmpireSignal.OUT,
                                commentaryEn = "Huge shout for LBW! Dead plumb in front?",
                                commentaryHi = "एलबीडब्ल्यू की जोरदार अपील! क्या ये आउट है?"
                            )
                            onUmpireChime()
                            recordBallOutcome(0, true, DismissalType.LBW, false, deliveryIsNoBall, 0, allowDrs = true)
                        } else {
                            recordBallOutcome(0, false, DismissalType.NONE, deliveryIsWide, deliveryIsNoBall, 0)
                        }
                    } else if (deliveryIsWide) {
                        recordBallOutcome(1, false, DismissalType.NONE, isWide = true, isNoBall = false, distance = 0)
                    } else if (deliveryIsNoBall) {
                        recordBallOutcome(1, false, DismissalType.NONE, isWide = false, isNoBall = true, distance = 0)
                    } else {
                        recordBallOutcome(0, false, DismissalType.NONE, false, false, 0)
                    }
                }
            }
            MatchPhase.FIELDING -> {
                physics.step(dt)
                val swing = (s.batterSwingProgress + dt * 3.8f).coerceAtMost(1f)
                val chaseSpeed = 8.4f
                val fx = s.fielderChasePos.x
                val fz = s.fielderChasePos.z
                val dx = physics.pos.x - fx
                val dz = physics.pos.z - fz
                val distToBall = hypot(dx, dz)
                val newFielderPos = if (distToBall > 0.4f) {
                    Vec3(
                        fx + (dx / distToBall) * chaseSpeed * dt,
                        0f,
                        fz + (dz / distToBall) * chaseSpeed * dt
                    )
                } else {
                    s.fielderChasePos
                }

                val trail = (s.ballTrail + physics.pos).takeLast(32)
                recordReplayFrame(s)
                _state.value = s.copy(
                    ballPos = physics.pos,
                    ballTrail = trail,
                    batterSwingProgress = swing,
                    fielderChasePos = newFielderPos
                )

                // Check caught in the air
                if (!physics.hitGroundAfterBat && distToBall < 1.55f && physics.pos.y in 0.35f..2.3f && phaseTimer > 0.35f) {
                    val isFreeHit = s.activeInnings?.freeHitActive == true
                    val catchOk = Random.nextFloat() < 0.78f
                    if (catchOk) {
                        onCrowdCheer(0.95f)
                        recordBallOutcome(
                            runs = 0,
                            isWicket = !isFreeHit && !s.isPracticeMode,
                            dismissalType = DismissalType.CAUGHT,
                            isWide = false,
                            isNoBall = deliveryIsNoBall,
                            distance = physics.maxDistance.toInt()
                        )
                        return
                    }
                }

                // Boundary check
                if (physics.crossedBoundary) {
                    val isSix = !physics.hitGroundAfterBat
                    onCrowdCheer(if (isSix) 1.0f else 0.78f)
                    recordBallOutcome(
                        runs = if (isSix) 6 else 4,
                        isWicket = false,
                        dismissalType = DismissalType.NONE,
                        isWide = false,
                        isNoBall = deliveryIsNoBall,
                        distance = physics.maxDistance.toInt().coerceAtLeast(if (isSix) 68 else 62)
                    )
                    return
                }

                // Fielder intercepted on the ground or ball stopped
                if ((physics.hitGroundAfterBat && distToBall < 1.35f && phaseTimer > 0.45f) || physics.isBallResting() || phaseTimer > 3.2f) {
                    val dist = physics.maxDistance.toInt()
                    val autoRuns = when {
                        s.activeShot == ShotType.DEFENCE -> 0
                        dist < 10 -> 0
                        dist < 26 -> 1
                        dist < 42 -> 2
                        else -> 3
                    }
                    val runs = (autoRuns + s.runAttemptCount).coerceIn(0, 4)
                    val riskyRunOut = s.runAttemptCount >= 2 && Random.nextFloat() < 0.25f && !s.isPracticeMode
                    if (riskyRunOut) {
                        physics.shatterStumps()
                        onStumpShatter()
                    }
                    recordBallOutcome(
                        runs = if (riskyRunOut) (runs - 1).coerceAtLeast(0) else runs,
                        isWicket = riskyRunOut,
                        dismissalType = if (riskyRunOut) DismissalType.RUN_OUT else DismissalType.NONE,
                        isWide = false,
                        isNoBall = deliveryIsNoBall,
                        distance = dist
                    )
                }
            }
            MatchPhase.BALL_OUTCOME -> {
                if (phaseTimer > 2.3f) {
                    advanceToNextBall()
                }
            }
            MatchPhase.REPLAY -> {
                if (replayFrames.isNotEmpty()) {
                    replayCursor += dt * 30f * s.replaySpeed
                    if (replayCursor >= replayFrames.size) {
                        replayCursor = 0f
                    }
                    val f = replayFrames[replayCursor.toInt().coerceIn(0, replayFrames.lastIndex)]
                    _state.value = s.copy(
                        replayFrameIndex = replayCursor.toInt(),
                        ballPos = f.ballPos,
                        stumpsBroken = f.stumpsBroken,
                        bailLeftPos = f.bailLeftPos,
                        bailRightPos = f.bailRightPos,
                        bowlerRunProgress = f.bowlerRunProgress,
                        batterSwingProgress = f.batterSwingProgress,
                        activeShot = f.shotType,
                        fielderChasePos = f.fielderChasePos,
                        keeperDiveX = f.keeperDiveX,
                        umpSignal = f.umpSignal
                    )
                }
            }
            else -> Unit
        }
    }

    private fun performAiBattingDecision(s: MatchState) {
        val skill = s.difficulty.aiBattingSkill
        val roll = Random.nextFloat()
        val timing = when {
            roll < skill * 0.28f -> TimingQuality.PERFECT
            roll < skill * 0.72f -> TimingQuality.GOOD
            roll < 0.86f -> TimingQuality.EARLY
            roll < 0.94f -> TimingQuality.LATE
            else -> TimingQuality.MISSED
        }
        val shot = ShotType.entries.filter { it != ShotType.DEFENCE }.random()
        val angleDeg = when (shot) {
            ShotType.COVER_DRIVE -> 42f
            ShotType.CUT -> 85f
            ShotType.PULL -> -55f
            ShotType.HOOK -> -90f
            ShotType.SWEEP -> -78f
            ShotType.FLICK -> -34f
            else -> (Random.nextFloat() - 0.5f) * 32f
        }
        executeBatContact(shot, angleDeg, timing)
    }

    private fun recordReplayFrame(s: MatchState) {
        replayRecordTick++
        if (replayRecordTick % 2 != 0) return
        if (replayFrames.size >= 240) replayFrames.removeAt(0)
        replayFrames.add(
            ReplayFrame(
                ballPos = physics.pos,
                ballVisible = true,
                stumpsBroken = physics.hitStumps,
                bailLeftPos = physics.bailLeftPos,
                bailRightPos = physics.bailRightPos,
                bowlerRunProgress = s.bowlerRunProgress,
                batterSwingProgress = s.batterSwingProgress,
                shotType = s.activeShot,
                fielderChasePos = s.fielderChasePos,
                keeperDiveX = s.keeperDiveX,
                umpSignal = s.umpSignal
            )
        )
    }

    private fun recordBallOutcome(
        runs: Int,
        isWicket: Boolean,
        dismissalType: DismissalType,
        isWide: Boolean,
        isNoBall: Boolean,
        distance: Int,
        allowDrs: Boolean = false
    ) {
        if (outcomeResolved) return
        outcomeResolved = true
        val s = _state.value ?: return
        val inv = s.activeInnings ?: return

        val legalDelivery = !isWide && !isNoBall
        val newLegalBalls = inv.legalBalls + if (legalDelivery) 1 else 0
        val newRuns = inv.runs + runs
        val newWickets = inv.wickets + if (isWicket) 1 else 0
        val newExtras = inv.extras + if (isWide || isNoBall) runs else 0
        if (legalDelivery) currentOverRuns += runs else currentOverRuns += runs

        val batterLine = inv.batters[inv.strikerIdx]
        val bowlerLine = inv.bowlers[inv.currentBowlerIdx]
        val batterRunsAdd = if (isWide) 0 else runs
        val batterBallsAdd = if (isWide) 0 else 1
        val outDesc = when (dismissalType) {
            DismissalType.BOWLED -> "b ${bowlerLine.player.name.substringAfterLast(' ')}"
            DismissalType.CAUGHT -> "c Fielder b ${bowlerLine.player.name.substringAfterLast(' ')}"
            DismissalType.LBW -> "lbw b ${bowlerLine.player.name.substringAfterLast(' ')}"
            DismissalType.RUN_OUT -> "run out"
            DismissalType.STUMPED -> "st Keeper b ${bowlerLine.player.name.substringAfterLast(' ')}"
            else -> batterLine.outText
        }

        val updatedBatters = inv.batters.toMutableList()
        updatedBatters[inv.strikerIdx] = batterLine.copy(
            runs = batterLine.runs + batterRunsAdd,
            balls = batterLine.balls + batterBallsAdd,
            fours = batterLine.fours + if (batterRunsAdd == 4) 1 else 0,
            sixes = batterLine.sixes + if (batterRunsAdd == 6) 1 else 0,
            isOut = isWicket || batterLine.isOut,
            outText = if (isWicket) outDesc else batterLine.outText
        )

        val updatedBowlers = inv.bowlers.toMutableList()
        updatedBowlers[inv.currentBowlerIdx] = bowlerLine.copy(
            legalBalls = bowlerLine.legalBalls + if (legalDelivery) 1 else 0,
            runsConceded = bowlerLine.runsConceded + runs,
            wickets = bowlerLine.wickets + if (isWicket && dismissalType != DismissalType.RUN_OUT) 1 else 0,
            wides = bowlerLine.wides + if (isWide) 1 else 0,
            noBalls = bowlerLine.noBalls + if (isNoBall) 1 else 0
        )

        val (commEn, commHi) = buildCommentary(runs, isWicket, dismissalType, isWide, isNoBall, distance, s.activeShot)
        val record = BallRecord(
            overNumber = newLegalBalls / 6,
            ballInOver = newLegalBalls % 6,
            runs = runs,
            isWicket = isWicket,
            isWide = isWide,
            isNoBall = isNoBall,
            dismissalType = dismissalType,
            shotLabel = s.activeShot.label,
            deliveryLabel = s.selectedDelivery.label,
            timing = s.lastTiming,
            commentaryEn = commEn,
            commentaryHi = commHi,
            distanceMeters = distance
        )

        val overCompleted = legalDelivery && (newLegalBalls % 6 == 0)
        val updatedRunsPerOver = inv.runsPerOver.toMutableList()
        if (overCompleted) {
            updatedRunsPerOver.add(currentOverRuns)
            currentOverRuns = 0
        }

        // Rotate strike on odd runs and end of over
        var striker = inv.strikerIdx
        var nonStriker = inv.nonStrikerIdx
        var nextBatter = inv.nextBatterIdx
        if (isWicket && nextBatter < inv.batters.size) {
            striker = nextBatter
            nextBatter += 1
        } else if (runs % 2 == 1) {
            val tmp = striker; striker = nonStriker; nonStriker = tmp
        }
        var bowlerIdx = inv.currentBowlerIdx
        if (overCompleted) {
            val tmp = striker; striker = nonStriker; nonStriker = tmp
            // Rotate bowlers from tail/all-rounders
            bowlerIdx = if (bowlerIdx <= 6) inv.bowlers.lastIndex else bowlerIdx - 1
        }

        val updatedInv = inv.copy(
            runs = newRuns,
            wickets = newWickets,
            legalBalls = newLegalBalls,
            extras = newExtras,
            strikerIdx = striker,
            nonStrikerIdx = nonStriker,
            nextBatterIdx = nextBatter,
            currentBowlerIdx = bowlerIdx,
            batters = updatedBatters,
            bowlers = updatedBowlers,
            recentBalls = (inv.recentBalls + record).takeLast(6),
            allBalls = inv.allBalls + record,
            runsPerOver = updatedRunsPerOver,
            freeHitActive = isNoBall
        )

        val inningsList = s.inningsList.toMutableList()
        inningsList[s.currentInningsNumber - 1] = updatedInv

        val signal = when {
            isWicket -> UmpireSignal.OUT
            runs == 6 -> UmpireSignal.SIX
            runs == 4 -> UmpireSignal.FOUR
            isWide -> UmpireSignal.WIDE
            isNoBall -> UmpireSignal.NO_BALL
            else -> UmpireSignal.NONE
        }
        val banner = when {
            isWicket -> "OUT! ${dismissalType.name.replace('_', ' ')}"
            runs == 6 -> "SIX! ${distance}m"
            runs == 4 -> "FOUR!"
            isWide -> "WIDE BALL"
            isNoBall -> "NO BALL • FREE HIT"
            runs == 0 -> "DOT BALL"
            else -> "$runs RUN${if (runs > 1) "S" else ""}"
        }
        val excitement = when {
            isWicket || runs == 6 -> 1f
            runs == 4 -> 0.8f
            else -> 0.25f
        }

        onCommentary(commEn, commHi)
        _state.value = s.copy(
            inningsList = inningsList,
            phase = MatchPhase.BALL_OUTCOME,
            umpSignal = signal,
            lastBannerText = banner,
            lastBannerSub = if (isWicket) outDesc else s.activeShot.label,
            commentaryEn = commEn,
            commentaryHi = commHi,
            crowdExcitement = excitement,
            canAppealLbw = allowDrs && s.drsData.remainingReviews > 0,
            replayFrameCount = replayFrames.size
        )
        phaseTimer = 0f
    }

    private fun advanceToNextBall() {
        val s = _state.value ?: return
        val inv = s.activeInnings ?: return

        if (s.isPracticeMode) {
            _state.value = s.copy(phase = MatchPhase.DELIVERY_AIM, lastBannerText = "", lastBannerSub = "")
            prepareAiDeliveryAndRunUp()
            return
        }

        val inningsEnded = inv.wickets >= 10 || inv.legalBalls >= s.totalOvers * 6 ||
            (inv.targetRuns != null && inv.runs >= inv.targetRuns)

        if (!inningsEnded) {
            _state.value = s.copy(
                phase = MatchPhase.DELIVERY_AIM,
                umpSignal = UmpireSignal.NONE,
                lastBannerText = "",
                lastBannerSub = "",
                crowdExcitement = 0.2f
            )
            phaseTimer = 0f
            if (_state.value?.isUserBatting == true) {
                prepareAiDeliveryAndRunUp()
            }
            return
        }

        if (s.currentInningsNumber == 1) {
            _state.value = s.copy(
                phase = MatchPhase.INNINGS_BREAK,
                lastBannerText = "INNINGS BREAK",
                lastBannerSub = "${inv.battingTeam.shortCode} ${inv.runs}/${inv.wickets}"
            )
            onUmpireChime()
        } else {
            // Compute final match result
            val first = s.inningsList[0]
            val second = s.inningsList[1]
            val result = when {
                second.runs >= first.runs + 1 -> "${second.battingTeam.name} won by ${10 - second.wickets} wickets"
                first.runs > second.runs -> "${first.battingTeam.name} won by ${first.runs - second.runs} runs"
                else -> "Match Tied!"
            }
            val topBatter = (first.batters + second.batters).maxByOrNull { it.runs }?.player?.name ?: "MVP"
            onCrowdCheer(1f)
            onCommentary("Match over! $result!", "मैच समाप्त! $result!")
            _state.value = s.copy(
                phase = MatchPhase.MATCH_OVER,
                resultSummary = result,
                playerOfTheMatch = topBatter,
                lastBannerText = "MATCH OVER",
                lastBannerSub = result
            )
        }
    }

    private fun buildCommentary(
        runs: Int,
        isWicket: Boolean,
        dismissalType: DismissalType,
        isWide: Boolean,
        isNoBall: Boolean,
        distance: Int,
        shot: ShotType
    ): Pair<String, String> = when {
        isWicket && dismissalType == DismissalType.BOWLED ->
            "Clean bowled! Timbers rattled across the pitch!" to "क्लीन बोल्ड! स्टंप्स उड़ गए, क्या जबरदस्त गेंद!"
        isWicket && dismissalType == DismissalType.CAUGHT ->
            "In the air and taken! Big breakthrough for the bowling side!" to "हवा में गेंद और शानदार कैच! गेंदबाज को मिली बड़ी सफलता!"
        isWicket && dismissalType == DismissalType.LBW ->
            "Plumb in front! Umpire raises the finger, out LBW!" to "पैड पर सीधी गेंद! अंपायर ने उंगली उठाई, एलबीडब्ल्यू आउट!"
        isWicket ->
            "Direct hit! Caught short of the crease, run out!" to "डायरेक्ट हिट! बल्लेबाज क्रीज से बाहर, रन आउट!"
        isWide -> "Wide ball signalled by the umpire." to "अंपायर ने वाइड गेंद का इशारा किया।"
        isNoBall -> "Overstepped! No ball called, free hit coming up!" to "नो बॉल! अगली गेंद पर फ्री हिट!"
        runs == 6 -> "HUGE SIX! Launched ${distance}m into the night sky with a ${shot.label}!" to "गगनचुंबी छक्का! ${distance} मीटर दूर दर्शकों के बीच!"
        runs == 4 -> "Cracking ${shot.label}! Races away to the boundary rope for four!" to "शानदार ${shot.label}! गेंद सीमा रेखा के पार चार रन!"
        runs == 0 -> "Tight delivery, well defended dot ball." to "बढ़िया गेंद, बल्लेबाज ने सम्मान दिया, डॉट बॉल।"
        else -> "Played cleanly for $runs quick run${if (runs > 1) "s" else ""}." to "सिंगल-डबल के साथ $runs रन बटोरे।"
    }
}
