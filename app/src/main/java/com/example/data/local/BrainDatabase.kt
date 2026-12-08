package com.example.data.local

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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val level: Int,
    val stars: Int,
    val bestScore: Int,
    val bestTimeMs: Long,
    val completedAt: Long
)

@Entity(tableName = "brain_sessions")
data class BrainSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameId: String,
    val domainId: String,
    val level: Int,
    val score: Int,
    val stars: Int,
    val durationMs: Long,
    val playedAt: Long
)

@Entity(tableName = "blitz_records")
data class BlitzRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val score: Int,
    val roundsSurvived: Int,
    val bestCombo: Int,
    val durationMs: Long,
    val playedAt: Long
)

@Entity(tableName = "daily_training_records")
data class DailyTrainingEntity(
    @PrimaryKey val dateKey: String,
    val stagesCompleted: Int,
    val totalScore: Int,
    val starsEarned: Int,
    val durationMs: Long,
    val completedAt: Long
)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM level_progress")
    fun observeAllLevelProgress(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress")
    suspend fun getAllLevelProgressOnce(): List<LevelProgressEntity>

    @Query("SELECT * FROM level_progress WHERE gameId = :gameId ORDER BY level ASC")
    fun observeGameProgress(gameId: String): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE id = :id LIMIT 1")
    suspend fun getLevelProgress(id: String): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelProgress(entity: LevelProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllLevelProgress(entities: List<LevelProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: BrainSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSessions(sessions: List<BrainSessionEntity>)

    @Query("SELECT * FROM brain_sessions ORDER BY playedAt DESC LIMIT 50")
    fun observeRecentSessions(): Flow<List<BrainSessionEntity>>

    @Query("SELECT * FROM brain_sessions ORDER BY playedAt ASC")
    fun observeAllSessions(): Flow<List<BrainSessionEntity>>

    @Query("SELECT * FROM brain_sessions ORDER BY playedAt DESC")
    suspend fun getAllSessionsOnce(): List<BrainSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlitzRecord(record: BlitzRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllBlitzRecords(records: List<BlitzRecordEntity>)

    @Query("SELECT * FROM blitz_records ORDER BY playedAt DESC")
    fun observeAllBlitzRecords(): Flow<List<BlitzRecordEntity>>

    @Query("SELECT * FROM blitz_records ORDER BY playedAt DESC")
    suspend fun getAllBlitzRecordsOnce(): List<BlitzRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyTraining(record: DailyTrainingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDailyTraining(records: List<DailyTrainingEntity>)

    @Query("SELECT * FROM daily_training_records ORDER BY dateKey DESC")
    fun observeAllDailyTrainings(): Flow<List<DailyTrainingEntity>>

    @Query("SELECT * FROM daily_training_records ORDER BY dateKey DESC")
    suspend fun getAllDailyTrainingsOnce(): List<DailyTrainingEntity>

    @Query("DELETE FROM level_progress")
    suspend fun clearAllLevelProgress()

    @Query("DELETE FROM brain_sessions")
    suspend fun clearAllSessions()

    @Query("DELETE FROM blitz_records")
    suspend fun clearAllBlitzRecords()

    @Query("DELETE FROM daily_training_records")
    suspend fun clearAllDailyTrainings()
}

@Database(
    entities = [
        LevelProgressEntity::class,
        BrainSessionEntity::class,
        BlitzRecordEntity::class,
        DailyTrainingEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blitz_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `score` INTEGER NOT NULL,
                        `roundsSurvived` INTEGER NOT NULL,
                        `bestCombo` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `playedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_training_records` (
                        `dateKey` TEXT NOT NULL,
                        `stagesCompleted` INTEGER NOT NULL,
                        `totalScore` INTEGER NOT NULL,
                        `starsEarned` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "neuro_challenge_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
