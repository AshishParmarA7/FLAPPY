package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "high_scores")
data class HighScore(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val score: Int,
    val level: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface HighScoreDao {
    @Query("SELECT * FROM high_scores ORDER BY score DESC, timestamp DESC")
    fun getAllHighScores(): Flow<List<HighScore>>

    @Query("SELECT * FROM high_scores ORDER BY score DESC LIMIT 1")
    fun getTopScore(): Flow<HighScore?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: HighScore)

    @Query("DELETE FROM high_scores")
    suspend fun clearAll()
}

@Database(entities = [HighScore::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun highScoreDao(): HighScoreDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cyber_flap_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class ScoreRepository(private val dao: HighScoreDao) {
    val allScores: Flow<List<HighScore>> = dao.getAllHighScores()
    val topScore: Flow<HighScore?> = dao.getTopScore()

    suspend fun insertScore(score: Int, level: Int) {
        dao.insertScore(HighScore(score = score, level = level))
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
