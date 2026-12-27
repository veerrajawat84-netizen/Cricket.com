package com.example.core.model

enum class AppScreen {
    LOADING,
    HOME,
    PRE_MATCH,
    MATCH,
    CUSTOMIZE,
    CAREER_TOURNAMENT,
    GRAPHICS_SETTINGS,
    ONLINE_LOBBY
}

enum class GameMode(val label: String, val badge: String) {
    QUICK_MATCH("Quick Match", "LIVE"),
    TOURNAMENT("Tournament", "CUP"),
    IPL_MODE("IPL League", "T20"),
    WORLD_CUP("World Cup", "INTL"),
    CAREER("Career Mode", "PRO"),
    PRACTICE("Practice Nets", "NET"),
    OFFLINE("Offline Match", "LOCAL"),
    ONLINE("Online MP", "PVP")
}

enum class MatchFormat(val label: String, val defaultOvers: Int, val maxInnings: Int, val usesRedBall: Boolean, val whiteKit: Boolean) {
    T20("T20", 20, 2, false, false),
    ODI("ODI", 50, 2, false, false),
    TEST("TEST", 90, 4, true, true)
}

enum class TimeOfDay(val label: String) {
    DAY("Day"),
    EVENING("Evening"),
    NIGHT("Night")
}

enum class PitchType(val label: String, val bounceFactor: Float, val spinFactor: Float, val seamFactor: Float) {
    FLAT_BATTING("Flat Batting", 0.56f, 0.85f, 0.8f),
    GREEN_SEAM("Green Seam", 0.62f, 0.9f, 1.45f),
    DUSTY_SPIN("Dusty Spin", 0.48f, 1.55f, 0.95f)
}

enum class Difficulty(val label: String, val aiBattingSkill: Float, val aiBowlingSkill: Float, val timingWindowMs: Float) {
    ROOKIE("Rookie", 0.55f, 0.55f, 220f),
    PRO("Pro", 0.72f, 0.74f, 165f),
    LEGEND("Legend", 0.88f, 0.89f, 125f)
}

enum class GraphicsPreset(
    val label: String,
    val resolutionScale: Float,
    val shadowQuality: Int, // 0=Off, 1=Blob, 2=SoftLow, 3=SoftHigh
    val crowdQuality: Int,  // 0=Minimal, 1=Low, 2=Medium, 3=High
    val textureQuality: Int, // 512, 1024, 2048
    val antiAliasing: Int,  // 0=Off, 2=2x, 4=4x
    val targetFps: Int      // 30, 45, 60, 0=Auto
) {
    LOW("Low", 0.68f, 0, 0, 512, 0, 30),
    MEDIUM("Medium", 0.82f, 1, 1, 1024, 0, 45),
    HIGH("High", 0.92f, 2, 2, 1024, 2, 60),
    ULTRA("Ultra", 1.00f, 3, 3, 2048, 4, 60)
}

enum class CommentaryLanguage(val label: String, val code: String) {
    ENGLISH("English", "en"),
    HINDI("हिन्दी", "hi"),
    OFF("Off", "off")
}

enum class CameraMode(val label: String) {
    BROADCAST("Broadcast"),
    BATTING_BEHIND("Behind Bat"),
    CLOSE_BOWL("Close Bowler"),
    STADIUM_HIGH("High Cam")
}

data class GraphicsSettings(
    val preset: GraphicsPreset = GraphicsPreset.HIGH,
    val resolutionScale: Float = GraphicsPreset.HIGH.resolutionScale,
    val shadowQuality: Int = GraphicsPreset.HIGH.shadowQuality,
    val crowdQuality: Int = GraphicsPreset.HIGH.crowdQuality,
    val textureQuality: Int = GraphicsPreset.HIGH.textureQuality,
    val antiAliasing: Int = GraphicsPreset.HIGH.antiAliasing,
    val targetFps: Int = GraphicsPreset.HIGH.targetFps,
    val commentaryLanguage: CommentaryLanguage = CommentaryLanguage.ENGLISH,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val hapticsEnabled: Boolean = true,
    val cameraMode: CameraMode = CameraMode.BROADCAST
)

enum class PlayerRole(val label: String) {
    BATSMAN("Batsman"),
    BOWLER("Bowler"),
    ALL_ROUNDER("All-Rounder"),
    WICKETKEEPER("Keeper")
}

enum class BattingHand(val label: String) { RIGHT("RHB"), LEFT("LHB") }
enum class BowlingStyle(val label: String, val isSpin: Boolean) {
    FAST("Fast Pace", false),
    MEDIUM("Medium Swing", false),
    OFF_SPIN("Off Spin", true),
    LEG_SPIN("Leg Spin", true)
}

enum class HairStyle(val label: String) { SHORT("Short"), FADE("Fade"), LONG("Flow"), SPIKY("Spiky"), BUZZ("Buzz") }
enum class BatWood(val label: String, val colorHex: Long, val gripHex: Long) {
    ENGLISH_WILLOW("English Willow", 0xFFE3C28DL, 0xFF22C55EL),
    KASHMIR_GOLD("Kashmir Gold", 0xFFD4A76AL, 0xFFF59E0BL),
    CARBON_EDITION("Carbon Edition", 0xFF334155L, 0xFFEF4444L),
    ROYAL_ASH("Royal Ash", 0xFFF1E4CCL, 0xFF38BDF8L)
}

data class PlayerAppearance(
    val skinToneHex: Long = 0xFFC68652L,
    val hairColorHex: Long = 0xFF1F1A17L,
    val hairStyle: HairStyle = HairStyle.FADE,
    val facePreset: Int = 0, // 0..3
    val batWood: BatWood = BatWood.ENGLISH_WILLOW,
    val shoeColorHex: Long = 0xFFF8FAFC,
    val gloveColorHex: Long = 0xFFFFFFFFL,
    val jerseyAccentHex: Long = 0xFFF59E0BL
)

data class PlayerStats(
    val matches: Int = 0,
    val runs: Int = 0,
    val ballsFaced: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val fifties: Int = 0,
    val hundreds: Int = 0,
    val highScore: Int = 0,
    val wickets: Int = 0,
    val runsConceded: Int = 0,
    val ballsBowled: Int = 0,
    val catches: Int = 0,
    val xp: Int = 0,
    val level: Int = 1
) {
    val strikeRate: Float get() = if (ballsFaced > 0) runs * 100f / ballsFaced else 0f
    val economy: Float get() = if (ballsBowled > 0) runsConceded * 6f / ballsBowled else 0f
    val average: Float get() = if (matches > 0) runs.toFloat() / matches else 0f
}

data class CricketPlayer(
    val id: String,
    val name: String,
    val role: PlayerRole,
    val battingHand: BattingHand = BattingHand.RIGHT,
    val bowlingStyle: BowlingStyle = BowlingStyle.FAST,
    val battingRating: Int = 80, // 50..99
    val powerRating: Int = 78,
    val bowlingRating: Int = 72,
    val fieldingRating: Int = 80,
    val appearance: PlayerAppearance = PlayerAppearance(),
    val stats: PlayerStats = PlayerStats(),
    val isCustom: Boolean = false
)

data class CricketTeam(
    val id: String,
    val name: String,
    val shortCode: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val accentColorHex: Long,
    val stadiumName: String,
    val isFranchise: Boolean = false,
    val isCustom: Boolean = false,
    val squad: List<CricketPlayer>
)

enum class DeliveryType(val label: String, val speedKmhBase: Float, val swingX: Float, val spinX: Float, val targetZ: Float, val isShort: Boolean = false) {
    YORKER("Yorker", 143f, 0.25f, 0f, -8.8f),
    BOUNCER("Bouncer", 145f, 0f, 0f, 2.2f, isShort = true),
    SLOWER("Slower", 112f, 0.1f, -0.15f, -4.4f),
    INSWING("Inswing", 138f, -1.6f, -0.3f, -5.2f),
    OUTSWING("Outswing", 137f, 1.6f, 0.3f, -5.0f),
    OFF_SPIN("Off Spin", 86f, 0f, -2.5f, -5.8f),
    LEG_SPIN("Leg Spin", 84f, 0f, 2.7f, -6.0f)
}

enum class ShotType(val label: String) {
    COVER_DRIVE("Cover Drive"),
    STRAIGHT_DRIVE("Straight Drive"),
    PULL("Pull Shot"),
    HOOK("Hook Shot"),
    SWEEP("Sweep Shot"),
    DEFENCE("Defence"),
    LOFTED("Lofted Shot"),
    CUT("Square Cut"),
    FLICK("Leg Flick")
}

enum class TimingQuality(val label: String, val multiplier: Float) {
    PERFECT("PERFECT", 1.25f),
    GOOD("GOOD", 0.98f),
    EARLY("EARLY", 0.72f),
    LATE("LATE", 0.68f),
    MISSED("MISS", 0f)
}

enum class DismissalType(val label: String) {
    NONE(""),
    BOWLED("b"),
    CAUGHT("c"),
    LBW("lbw b"),
    RUN_OUT("run out"),
    STUMPED("st")
}

enum class UmpireSignal {
    NONE,
    FOUR,
    SIX,
    OUT,
    WIDE,
    NO_BALL,
    NOT_OUT
}

enum class MatchPhase {
    INTRO,
    TOSS,
    DELIVERY_AIM,
    BOWL_RUNUP,
    BALL_IN_FLIGHT,
    FIELDING,
    BALL_OUTCOME,
    DRS_REVIEW,
    REPLAY,
    INNINGS_BREAK,
    MATCH_OVER
}

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f)

data class BallRecord(
    val overNumber: Int,
    val ballInOver: Int,
    val runs: Int,
    val isWicket: Boolean = false,
    val isWide: Boolean = false,
    val isNoBall: Boolean = false,
    val dismissalType: DismissalType = DismissalType.NONE,
    val shotLabel: String = "",
    val deliveryLabel: String = "",
    val timing: TimingQuality = TimingQuality.GOOD,
    val commentaryEn: String = "",
    val commentaryHi: String = "",
    val distanceMeters: Int = 0
) {
    val pillText: String
        get() = when {
            isWicket -> "W"
            isWide -> "${runs}Wd"
            isNoBall -> "${runs}Nb"
            else -> runs.toString()
        }
}

data class BatterLine(
    val player: CricketPlayer,
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val outText: String = "not out",
    val isOut: Boolean = false
) {
    val strikeRate: Float get() = if (balls > 0) runs * 100f / balls else 0f
}

data class BowlerLine(
    val player: CricketPlayer,
    val legalBalls: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0
) {
    val oversText: String get() = "${legalBalls / 6}.${legalBalls % 6}"
    val economy: Float get() = if (legalBalls > 0) runsConceded * 6f / legalBalls else 0f
}

data class InningsState(
    val battingTeam: CricketTeam,
    val bowlingTeam: CricketTeam,
    val runs: Int = 0,
    val wickets: Int = 0,
    val legalBalls: Int = 0,
    val extras: Int = 0,
    val targetRuns: Int? = null,
    val strikerIdx: Int = 0,
    val nonStrikerIdx: Int = 1,
    val nextBatterIdx: Int = 2,
    val currentBowlerIdx: Int = 10,
    val batters: List<BatterLine> = emptyList(),
    val bowlers: List<BowlerLine> = emptyList(),
    val recentBalls: List<BallRecord> = emptyList(),
    val allBalls: List<BallRecord> = emptyList(),
    val runsPerOver: List<Int> = emptyList(),
    val freeHitActive: Boolean = false
) {
    val oversText: String get() = "${legalBalls / 6}.${legalBalls % 6}"
    val crr: Float get() = if (legalBalls > 0) runs * 6f / legalBalls else 0f
    fun rrr(totalOvers: Int): Float {
        val t = targetRuns ?: return 0f
        val remainingBalls = (totalOvers * 6 - legalBalls).coerceAtLeast(1)
        return ((t - runs).coerceAtLeast(0)) * 6f / remainingBalls
    }
}

data class DrsData(
    val active: Boolean = false,
    val pitchedInLine: Boolean = true,
    val impactInLine: Boolean = true,
    val hittingStumps: Boolean = true,
    val verdictOut: Boolean = true,
    val trajectoryPoints: List<Vec3> = emptyList(),
    val remainingReviews: Int = 2
)

data class ReplayFrame(
    val ballPos: Vec3,
    val ballVisible: Boolean,
    val stumpsBroken: Boolean,
    val bailLeftPos: Vec3,
    val bailRightPos: Vec3,
    val bowlerRunProgress: Float,
    val batterSwingProgress: Float,
    val shotType: ShotType,
    val fielderChasePos: Vec3,
    val keeperDiveX: Float,
    val umpSignal: UmpireSignal
)

data class MatchState(
    val mode: GameMode = GameMode.QUICK_MATCH,
    val format: MatchFormat = MatchFormat.T20,
    val totalOvers: Int = 2,
    val timeOfDay: TimeOfDay = TimeOfDay.NIGHT,
    val pitchType: PitchType = PitchType.FLAT_BATTING,
    val difficulty: Difficulty = Difficulty.PRO,
    val stadiumName: String = "Emerald Oval Arena",
    val userTeam: CricketTeam,
    val opponentTeam: CricketTeam,
    val userBattingFirst: Boolean = true,
    val tossWinnerName: String = "",
    val tossDecision: String = "BAT",
    val currentInningsNumber: Int = 1,
    val inningsList: List<InningsState> = emptyList(),
    val phase: MatchPhase = MatchPhase.INTRO,
    val selectedDelivery: DeliveryType = DeliveryType.INSWING,
    val aimX: Float = 0.0f, // -1.2 .. 1.2m around stumps
    val aimZ: Float = -5.2f, // -9.5 (yorker) .. 2.5 (bouncer)
    val loftMode: Boolean = false,
    val ballSpeedKmh: Float = 136f,
    val ballPos: Vec3 = Vec3(0f, 1.85f, 10.2f),
    val ballTrail: List<Vec3> = emptyList(),
    val bounceMarker: Vec3? = null,
    val stumpsBroken: Boolean = false,
    val bailLeftPos: Vec3 = Vec3(-0.07f, 0.72f, -10.06f),
    val bailRightPos: Vec3 = Vec3(0.07f, 0.72f, -10.06f),
    val bowlerRunProgress: Float = 0f,
    val batterSwingProgress: Float = 0f,
    val activeShot: ShotType = ShotType.COVER_DRIVE,
    val lastTiming: TimingQuality = TimingQuality.GOOD,
    val activeFielderIdx: Int = 0,
    val fielderChasePos: Vec3 = Vec3(12f, 0f, -16f),
    val keeperDiveX: Float = 0f,
    val umpSignal: UmpireSignal = UmpireSignal.NONE,
    val lastBannerText: String = "",
    val lastBannerSub: String = "",
    val commentaryEn: String = "Welcome to Strike 3D Cricket!",
    val commentaryHi: String = "स्ट्राइक 3D क्रिकेट में आपका स्वागत है!",
    val drsData: DrsData = DrsData(),
    val canAppealLbw: Boolean = false,
    val runsRunning: Boolean = false,
    val runAttemptCount: Int = 0,
    val replaySpeed: Float = 0.5f,
    val replayFrameIndex: Int = 0,
    val replayFrameCount: Int = 0,
    val resultSummary: String = "",
    val playerOfTheMatch: String = "",
    val isPaused: Boolean = false,
    val crowdExcitement: Float = 0.15f,
    val isPracticeMode: Boolean = false
) {
    val activeInnings: InningsState? get() = inningsList.getOrNull(currentInningsNumber - 1)
    val isUserBatting: Boolean
        get() {
            val inv = activeInnings ?: return true
            return inv.battingTeam.id == userTeam.id
        }
}
