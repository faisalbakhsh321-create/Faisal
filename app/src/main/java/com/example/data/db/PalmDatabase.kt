package com.example.data.db

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "palm_readings")
data class PalmReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val headline: String,
    val handType: String,
    val personality: String,
    val relationships: String,
    val career: String,
    val dailyGuidance: String,
    val luckyElementsJoined: String, // Comma separated list of lucky elements
    val isFavorite: Boolean = false,
    val presetId: String? = null // For identifying which hand template icon or preset was used
)

@Dao
interface PalmReadingDao {
    @Query("SELECT * FROM palm_readings ORDER BY timestamp DESC")
    fun getAllReadings(): Flow<List<PalmReadingEntity>>

    @Query("SELECT * FROM palm_readings WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteReadings(): Flow<List<PalmReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: PalmReadingEntity): Long

    @Update
    suspend fun updateReading(reading: PalmReadingEntity)

    @Delete
    suspend fun deleteReading(reading: PalmReadingEntity)

    @Query("DELETE FROM palm_readings WHERE id = :id")
    suspend fun deleteReadingById(id: Int)
}

@Database(entities = [PalmReadingEntity::class], version = 1, exportSchema = false)
abstract class PalmDatabase : RoomDatabase() {
    abstract fun palmReadingDao(): PalmReadingDao

    companion object {
        @Volatile
        private var INSTANCE: PalmDatabase? = null

        fun getDatabase(context: Context): PalmDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PalmDatabase::class.java,
                    "palm_ai_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class PalmReadingRepository(private val dao: PalmReadingDao) {
    val allReadings: Flow<List<PalmReadingEntity>> = dao.getAllReadings()
    val favoriteReadings: Flow<List<PalmReadingEntity>> = dao.getFavoriteReadings()

    suspend fun insert(reading: PalmReadingEntity): Long = dao.insertReading(reading)

    suspend fun update(reading: PalmReadingEntity) = dao.updateReading(reading)

    suspend fun delete(reading: PalmReadingEntity) = dao.deleteReading(reading)

    suspend fun deleteById(id: Int) = dao.deleteReadingById(id)
}
