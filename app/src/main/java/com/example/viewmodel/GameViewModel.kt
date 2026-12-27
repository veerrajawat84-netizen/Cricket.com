package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.CricketAudioEngine
import com.example.core.data.AppDatabase
import com.example.core.data.CareerPlayerEntity
import com.example.core.data.CustomTeamEntity
import com.example.core.data.DefaultTeams
import com.example.core.data.MatchRecordEntity
import com.example.core.data.SettingsStore
import com.example.core.engine.MatchEngine
import com.example.core.engine.TournamentBracket
import com.example.core.engine.TournamentEngine
import com.example.core.model.AppScreen
import com.example.core.model.BatWood
import com.example.core.model.BattingHand
import com.example.core.model.BowlingStyle
import com.example.core.model.CameraMode
import com.example.core.model.CommentaryLanguage
import com.example.core.model.CricketPlayer
import com.example.core.model.CricketTeam
import com.example.core.model.DeliveryType
import com.example.core.model.Difficulty
import com.example.core.model.GameMode
import com.example.core.model.GraphicsPreset
import com.example.core.model.GraphicsSettings
import com.example.core.model.HairStyle
import com.example.core.model.MatchFormat
import com.example.core.model.MatchPhase
import com.example.core.model.MatchState
import com.example.core.model.PitchType
import com.example.core.model.PlayerAppearance
import com.example.core.model.PlayerRole
import com.example.core.model.PlayerStats
import com.example.core.model.ShotType
import com.example.core.model.TimeOfDay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val dao = db.cricketDao()
    private val settingsStore = SettingsStore(application)
    private val audio = CricketAudioEngine(application)

    val matchEngine = MatchEngine(
        onBatCrack = { audio.playBatCrack(it) },
        onEdgeSnick = { audio.playEdgeSnick() },
        onPitchBounce = { audio.playPitchBounce() },
        onStumpShatter = { audio.playStumpShatter() },
        onCrowdCheer = { audio.playCrowdCheer(it) },
        onUmpireChime = { audio.playUmpireChime() },
        onCommentary = { en, hi -> audio.speakCommentary(en, hi) }
    )

    val matchState: StateFlow<MatchState?> = matchEngine.state

    val settings: StateFlow<GraphicsSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GraphicsSettings())

    private val _screen = MutableStateFlow(AppScreen.LOADING)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.QUICK_MATCH)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _careerPlayer = MutableStateFlow(defaultCareerPlayer())
    val careerPlayer: StateFlow<CricketPlayer> = _careerPlayer.asStateFlow()

    private val _customTeams = MutableStateFlow<List<CricketTeam>>(emptyList())
    val customTeams: StateFlow<List<CricketTeam>> = _customTeams.asStateFlow()

    val matchRecords: StateFlow<List<MatchRecordEntity>> = dao.observeMatchRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeTournament = MutableStateFlow<TournamentBracket?>(null)
    val activeTournament: StateFlow<TournamentBracket?> = _activeTournament.asStateFlow()

    private var lastSavedMatchResult = ""

    init {
        // Boot splash loading transition
        viewModelScope.launch {
            delay(1350L)
            if (_screen.value == AppScreen.LOADING) {
                _screen.value = AppScreen.HOME
            }
        }

        // Sync audio settings live
        viewModelScope.launch {
            settings.collect { gfx ->
                audio.updateSettings(
                    language = gfx.commentaryLanguage,
                    sfxEnabled = gfx.sfxEnabled,
                    sfxVolume = gfx.sfxVolume,
                    hapticsEnabled = gfx.hapticsEnabled
                )
            }
        }

        // Load saved career player from Room
        viewModelScope.launch {
            dao.observeCareerPlayers().collect { list ->
                val saved = list.firstOrNull { it.id == "career_hero" }
                if (saved != null) {
                    _careerPlayer.value = saved.toDomain()
                } else {
                    dao.upsertCareerPlayer(defaultCareerPlayer().toEntity())
                }
            }
        }

        // Load custom teams from Room
        viewModelScope.launch {
            dao.observeCustomTeams().collect { entities ->
                _customTeams.value = entities.map { it.toDomain() }
            }
        }

        // 60 Hz match simulation loop decoupled from GL rendering
        viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now
                if (_screen.value == AppScreen.MATCH) {
                    matchEngine.tick(dt)
                    checkMatchCompletionPersistence()
                }
                delay(16L)
            }
        }
    }

    fun allAvailableTeams(): List<CricketTeam> = DefaultTeams.allBuiltInTeams + _customTeams.value

    fun navigate(target: AppScreen) {
        _screen.value = target
    }

    fun openMode(mode: GameMode) {
        _selectedMode.value = mode
        when (mode) {
            GameMode.ONLINE -> _screen.value = AppScreen.ONLINE_LOBBY
            GameMode.PRACTICE -> {
                val heroTeam = buildCareerInjectedTeam(DefaultTeams.internationalTeams.first())
                matchEngine.startNewMatch(
                    mode = GameMode.PRACTICE,
                    format = MatchFormat.T20,
                    oversLimit = 99,
                    userTeam = heroTeam,
                    opponentTeam = DefaultTeams.internationalTeams[1],
                    stadiumName = DefaultTeams.stadiums.first(),
                    timeOfDay = TimeOfDay.EVENING,
                    pitchType = PitchType.FLAT_BATTING,
                    difficulty = Difficulty.ROOKIE,
                    isPractice = true
                )
                _screen.value = AppScreen.MATCH
            }
            GameMode.IPL_MODE -> {
                if (_activeTournament.value?.mode != GameMode.IPL_MODE) {
                    _activeTournament.value = TournamentEngine.createNew(GameMode.IPL_MODE, DefaultTeams.iplTeams)
                }
                _screen.value = AppScreen.CAREER_TOURNAMENT
            }
            GameMode.WORLD_CUP -> {
                if (_activeTournament.value?.mode != GameMode.WORLD_CUP) {
                    _activeTournament.value = TournamentEngine.createNew(GameMode.WORLD_CUP, DefaultTeams.internationalTeams)
                }
                _screen.value = AppScreen.CAREER_TOURNAMENT
            }
            GameMode.TOURNAMENT -> {
                if (_activeTournament.value?.mode != GameMode.TOURNAMENT) {
                    _activeTournament.value = TournamentEngine.createNew(GameMode.TOURNAMENT, DefaultTeams.internationalTeams)
                }
                _screen.value = AppScreen.CAREER_TOURNAMENT
            }
            GameMode.CAREER -> _screen.value = AppScreen.CAREER_TOURNAMENT
            else -> _screen.value = AppScreen.PRE_MATCH
        }
    }

    fun startConfiguredMatch(
        format: MatchFormat,
        overs: Int,
        userTeam: CricketTeam,
        opponentTeam: CricketTeam,
        stadium: String,
        timeOfDay: TimeOfDay,
        pitchType: PitchType,
        difficulty: Difficulty
    ) {
        lastSavedMatchResult = ""
        val injectedUserTeam = buildCareerInjectedTeam(userTeam)
        matchEngine.startNewMatch(
            mode = _selectedMode.value,
            format = format,
            oversLimit = overs,
            userTeam = injectedUserTeam,
            opponentTeam = opponentTeam,
            stadiumName = stadium,
            timeOfDay = timeOfDay,
            pitchType = pitchType,
            difficulty = difficulty,
            isPractice = false
        )
        _screen.value = AppScreen.MATCH
    }

    private fun buildCareerInjectedTeam(team: CricketTeam): CricketTeam {
        val hero = _careerPlayer.value
        val updatedSquad = team.squad.toMutableList()
        if (updatedSquad.isNotEmpty()) {
            updatedSquad[0] = hero
        }
        return team.copy(squad = updatedSquad)
    }

    private fun checkMatchCompletionPersistence() {
        val s = matchState.value ?: return
        if (s.phase != MatchPhase.MATCH_OVER || s.isPracticeMode) return
        val key = "${s.resultSummary}_${s.inningsList.sumOf { it.runs }}"
        if (key == lastSavedMatchResult) return
        lastSavedMatchResult = key

        viewModelScope.launch {
            val inv1 = s.inningsList.getOrNull(0)
            val inv2 = s.inningsList.getOrNull(1)
            dao.insertMatchRecord(
                MatchRecordEntity(
                    id = UUID.randomUUID().toString(),
                    modeName = s.mode.label,
                    formatName = s.format.label,
                    teamA = inv1?.battingTeam?.shortCode ?: s.userTeam.shortCode,
                    scoreA = "${inv1?.runs ?: 0}/${inv1?.wickets ?: 0}",
                    teamB = inv2?.battingTeam?.shortCode ?: s.opponentTeam.shortCode,
                    scoreB = "${inv2?.runs ?: 0}/${inv2?.wickets ?: 0}",
                    resultText = s.resultSummary,
                    playerOfMatch = s.playerOfTheMatch,
                    playedAtMs = System.currentTimeMillis()
                )
            )
            // Update Career Player stats & XP from match performance
            val userBat = s.inningsList.flatMap { it.batters }.firstOrNull { it.player.id == "career_hero" }
            val userBowl = s.inningsList.flatMap { it.bowlers }.firstOrNull { it.player.id == "career_hero" }
            val cur = _careerPlayer.value
            val addRuns = userBat?.runs ?: 0
            val addWkts = userBowl?.wickets ?: 0
            val newXp = cur.stats.xp + 60 + addRuns * 4 + addWkts * 25
            val newLevel = (1 + newXp / 250).coerceAtMost(99)
            val updatedHero = cur.copy(
                stats = cur.stats.copy(
                    matches = cur.stats.matches + 1,
                    runs = cur.stats.runs + addRuns,
                    ballsFaced = cur.stats.ballsFaced + (userBat?.balls ?: 0),
                    fours = cur.stats.fours + (userBat?.fours ?: 0),
                    sixes = cur.stats.sixes + (userBat?.sixes ?: 0),
                    fifties = cur.stats.fifties + if (addRuns in 50..99) 1 else 0,
                    hundreds = cur.stats.hundreds + if (addRuns >= 100) 1 else 0,
                    highScore = maxOf(cur.stats.highScore, addRuns),
                    wickets = cur.stats.wickets + addWkts,
                    runsConceded = cur.stats.runsConceded + (userBowl?.runsConceded ?: 0),
                    ballsBowled = cur.stats.ballsBowled + (userBowl?.legalBalls ?: 0),
                    xp = newXp,
                    level = newLevel
                )
            )
            saveCareerPlayer(updatedHero)
        }
    }

    fun saveCareerPlayer(player: CricketPlayer) {
        _careerPlayer.value = player
        viewModelScope.launch {
            dao.upsertCareerPlayer(player.toEntity())
        }
    }

    fun upgradeCareerAttribute(attribute: String) {
        val cur = _careerPlayer.value
        if (cur.stats.xp < 80) return
        val updated = when (attribute) {
            "batting" -> cur.copy(battingRating = (cur.battingRating + 2).coerceAtMost(99), stats = cur.stats.copy(xp = cur.stats.xp - 80))
            "power" -> cur.copy(powerRating = (cur.powerRating + 2).coerceAtMost(99), stats = cur.stats.copy(xp = cur.stats.xp - 80))
            "bowling" -> cur.copy(bowlingRating = (cur.bowlingRating + 2).coerceAtMost(99), stats = cur.stats.copy(xp = cur.stats.xp - 80))
            else -> cur.copy(fieldingRating = (cur.fieldingRating + 2).coerceAtMost(99), stats = cur.stats.copy(xp = cur.stats.xp - 80))
        }
        saveCareerPlayer(updated)
    }

    fun saveCustomTeam(
        name: String,
        shortCode: String,
        primaryHex: Long,
        secondaryHex: Long,
        accentHex: Long,
        stadium: String,
        playerNames: List<String>
    ) {
        val id = "custom_${System.currentTimeMillis()}"
        val cleanShort = shortCode.trim().uppercase().take(3).ifBlank { "CST" }
        val cleanName = name.trim().ifBlank { "Custom XI" }.take(24)
        val csv = playerNames.take(11).joinToString("|") { it.trim().ifBlank { "Player" } }
        viewModelScope.launch {
            dao.upsertCustomTeam(
                CustomTeamEntity(
                    id = id,
                    name = cleanName,
                    shortCode = cleanShort,
                    primaryColorHex = primaryHex,
                    secondaryColorHex = secondaryHex,
                    accentColorHex = accentHex,
                    stadiumName = stadium,
                    squadCsv = csv
                )
            )
        }
    }

    fun deleteCustomTeam(teamId: String) {
        viewModelScope.launch { dao.deleteCustomTeam(teamId) }
    }

    fun simulateNextTournamentFixture() {
        val cur = _activeTournament.value ?: return
        _activeTournament.value = TournamentEngine.simulateNextFixture(cur, "ind")
    }

    fun resetTournament(mode: GameMode) {
        val teams = if (mode == GameMode.IPL_MODE) DefaultTeams.iplTeams else DefaultTeams.internationalTeams
        _activeTournament.value = TournamentEngine.createNew(mode, teams)
    }

    // Graphics & Audio Settings
    fun applyGraphicsPreset(preset: GraphicsPreset) {
        val cur = settings.value
        updateSettings(
            cur.copy(
                preset = preset,
                resolutionScale = preset.resolutionScale,
                shadowQuality = preset.shadowQuality,
                crowdQuality = preset.crowdQuality,
                textureQuality = preset.textureQuality,
                antiAliasing = preset.antiAliasing,
                targetFps = preset.targetFps
            )
        )
    }

    fun updateSettings(updated: GraphicsSettings) {
        viewModelScope.launch {
            settingsStore.saveSettings(updated)
        }
    }

    fun cycleCommentaryLanguage() {
        val cur = settings.value
        val next = when (cur.commentaryLanguage) {
            CommentaryLanguage.ENGLISH -> CommentaryLanguage.HINDI
            CommentaryLanguage.HINDI -> CommentaryLanguage.OFF
            CommentaryLanguage.OFF -> CommentaryLanguage.ENGLISH
        }
        updateSettings(cur.copy(commentaryLanguage = next))
    }

    fun cycleCameraMode() {
        val cur = settings.value
        val entries = CameraMode.entries
        val next = entries[(entries.indexOf(cur.cameraMode) + 1) % entries.size]
        updateSettings(cur.copy(cameraMode = next))
    }

    override fun onCleared() {
        audio.release()
        super.onCleared()
    }

    // Helper mappers
    private fun defaultCareerPlayer() = CricketPlayer(
        id = "career_hero",
        name = "Aarav Striker",
        role = PlayerRole.ALL_ROUNDER,
        battingHand = BattingHand.RIGHT,
        bowlingStyle = BowlingStyle.FAST,
        battingRating = 82,
        powerRating = 84,
        bowlingRating = 76,
        fieldingRating = 80,
        appearance = PlayerAppearance(),
        stats = PlayerStats(xp = 160, level = 1),
        isCustom = true
    )

    private fun CricketPlayer.toEntity() = CareerPlayerEntity(
        id = id,
        name = name,
        roleName = role.name,
        battingHandName = battingHand.name,
        bowlingStyleName = bowlingStyle.name,
        battingRating = battingRating,
        powerRating = powerRating,
        bowlingRating = bowlingRating,
        fieldingRating = fieldingRating,
        skinToneHex = appearance.skinToneHex,
        hairColorHex = appearance.hairColorHex,
        hairStyleName = appearance.hairStyle.name,
        facePreset = appearance.facePreset,
        batWoodName = appearance.batWood.name,
        shoeColorHex = appearance.shoeColorHex,
        gloveColorHex = appearance.gloveColorHex,
        jerseyAccentHex = appearance.jerseyAccentHex,
        matches = stats.matches,
        runs = stats.runs,
        ballsFaced = stats.ballsFaced,
        fours = stats.fours,
        sixes = stats.sixes,
        fifties = stats.fifties,
        hundreds = stats.hundreds,
        highScore = stats.highScore,
        wickets = stats.wickets,
        runsConceded = stats.runsConceded,
        ballsBowled = stats.ballsBowled,
        catches = stats.catches,
        xp = stats.xp,
        level = stats.level
    )

    private fun CareerPlayerEntity.toDomain() = CricketPlayer(
        id = id,
        name = name,
        role = PlayerRole.entries.firstOrNull { it.name == roleName } ?: PlayerRole.ALL_ROUNDER,
        battingHand = BattingHand.entries.firstOrNull { it.name == battingHandName } ?: BattingHand.RIGHT,
        bowlingStyle = BowlingStyle.entries.firstOrNull { it.name == bowlingStyleName } ?: BowlingStyle.FAST,
        battingRating = battingRating,
        powerRating = powerRating,
        bowlingRating = bowlingRating,
        fieldingRating = fieldingRating,
        appearance = PlayerAppearance(
            skinToneHex = skinToneHex,
            hairColorHex = hairColorHex,
            hairStyle = HairStyle.entries.firstOrNull { it.name == hairStyleName } ?: HairStyle.FADE,
            facePreset = facePreset,
            batWood = BatWood.entries.firstOrNull { it.name == batWoodName } ?: BatWood.ENGLISH_WILLOW,
            shoeColorHex = shoeColorHex,
            gloveColorHex = gloveColorHex,
            jerseyAccentHex = jerseyAccentHex
        ),
        stats = PlayerStats(
            matches = matches, runs = runs, ballsFaced = ballsFaced, fours = fours, sixes = sixes,
            fifties = fifties, hundreds = hundreds, highScore = highScore, wickets = wickets,
            runsConceded = runsConceded, ballsBowled = ballsBowled, catches = catches, xp = xp, level = level
        ),
        isCustom = true
    )

    private fun CustomTeamEntity.toDomain(): CricketTeam {
        val names = squadCsv.split("|").filter { it.isNotBlank() }
        val padded = (0 until 11).map { i ->
            val pName = names.getOrNull(i) ?: "Player ${i + 1}"
            CricketPlayer(
                id = "${id}_p$i",
                name = pName,
                role = when {
                    i <= 3 -> PlayerRole.BATSMAN
                    i == 4 -> PlayerRole.WICKETKEEPER
                    i in 5..6 -> PlayerRole.ALL_ROUNDER
                    else -> PlayerRole.BOWLER
                },
                battingRating = 78 + (i % 5) * 2,
                powerRating = 78 + (i % 4) * 3,
                bowlingRating = if (i >= 6) 80 else 58
            )
        }
        return CricketTeam(
            id = id,
            name = name,
            shortCode = shortCode,
            primaryColorHex = primaryColorHex,
            secondaryColorHex = secondaryColorHex,
            accentColorHex = accentColorHex,
            stadiumName = stadiumName,
            isCustom = true,
            squad = padded
        )
    }

    // Convenience wrappers for UI
    fun proceedToToss() = matchEngine.proceedToToss()
    fun performToss(heads: Boolean, batFirst: Boolean?) = matchEngine.performToss(heads, batFirst)
    fun selectDelivery(d: DeliveryType) = matchEngine.selectDelivery(d)
    fun updateBowlingAim(x: Float, z: Float) = matchEngine.updateBowlingAim(x, z)
    fun bowlUserDelivery(acc: Float) = matchEngine.bowlUserDelivery(acc)
    fun onSwipeShot(dx: Float, dy: Float) = matchEngine.onUserSwipeShot(dx, dy)
    fun triggerQuickShot(shot: ShotType) = matchEngine.triggerQuickShot(shot)
    fun toggleLoftMode() = matchEngine.toggleLoftMode()
    fun requestExtraRun() = matchEngine.requestExtraRun()
    fun triggerDrsReview() = matchEngine.triggerLbwDrsReview()
    fun dismissDrs() = matchEngine.dismissDrsAndContinue()
    fun togglePause() = matchEngine.togglePause()
    fun startReplay() = matchEngine.startInstantReplay()
    fun setReplaySpeed(spd: Float) = matchEngine.setReplaySpeed(spd)
    fun scrubReplay(f: Float) = matchEngine.scrubReplay(f)
    fun exitReplay() = matchEngine.exitReplay()
    fun nextInnings() = matchEngine.nextInnings()
}
