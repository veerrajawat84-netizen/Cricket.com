package com.example.core.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "career_players")
data class CareerPlayerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val roleName: String,
    val battingHandName: String,
    val bowlingStyleName: String,
    val battingRating: Int,
    val powerRating: Int,
    val bowlingRating: Int,
    val fieldingRating: Int,
    val skinToneHex: Long,
    val hairColorHex: Long,
    val hairStyleName: String,
    val facePreset: Int,
    val batWoodName: String,
    val shoeColorHex: Long,
    val gloveColorHex: Long,
    val jerseyAccentHex: Long,
    val matches: Int,
    val runs: Int,
    val ballsFaced: Int,
    val fours: Int,
    val sixes: Int,
    val fifties: Int,
    val hundreds: Int,
    val highScore: Int,
    val wickets: Int,
    val runsConceded: Int,
    val ballsBowled: Int,
    val catches: Int,
    val xp: Int,
    val level: Int
)

@Entity(tableName = "custom_teams")
data class CustomTeamEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortCode: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val accentColorHex: Long,
    val stadiumName: String,
    val squadCsv: String // simple serialized player names
)

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey val id: String,
    val modeName: String,
    val formatName: String,
    val teamA: String,
    val scoreA: String,
    val teamB: String,
    val scoreB: String,
    val resultText: String,
    val playerOfMatch: String,
    val playedAtMs: Long
)

@Entity(tableName = "tournament_states")
data class TournamentStateEntity(
    @PrimaryKey val modeKey: String, // "IPL", "WORLD_CUP", "TOURNAMENT"
    val title: String,
    val currentRound: Int,
    val championName: String,
    val serializedStandings: String,
    val serializedFixtures: String,
    val updatedAtMs: Long
)

@Dao
interface CricketDao {
    @Query("SELECT * FROM career_players")
    fun observeCareerPlayers(): Flow<List<CareerPlayerEntity>>

    @Query("SELECT * FROM career_players WHERE id = :id LIMIT 1")
    suspend fun getCareerPlayer(id: String): CareerPlayerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCareerPlayer(player: CareerPlayerEntity)

    @Query("SELECT * FROM custom_teams")
    fun observeCustomTeams(): Flow<List<CustomTeamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomTeam(team: CustomTeamEntity)

    @Query("DELETE FROM custom_teams WHERE id = :teamId")
    suspend fun deleteCustomTeam(teamId: String)

    @Query("SELECT * FROM match_records ORDER BY playedAtMs DESC LIMIT 30")
    fun observeMatchRecords(): Flow<List<MatchRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchRecord(record: MatchRecordEntity)

    @Query("SELECT * FROM tournament_states")
    fun observeTournaments(): Flow<List<TournamentStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTournament(tournament: TournamentStateEntity)

    @Query("DELETE FROM tournament_states WHERE modeKey = :modeKey")
    suspend fun deleteTournament(modeKey: String)
}

@Database(
    entities = [
        CareerPlayerEntity::class,
        CustomTeamEntity::class,
        MatchRecordEntity::class,
        TournamentStateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cricketDao(): CricketDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "strike3d_cricket_local.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
