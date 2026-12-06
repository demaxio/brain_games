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

    @Query("DELETE FROM level_progress")
    suspend fun clearAllLevelProgress()

    @Query("DELETE FROM brain_sessions")
    suspend fun clearAllSessions()
}

@Database(
    entities = [LevelProgressEntity::class, BrainSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "neuro_challenge_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
