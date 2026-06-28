package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "diagnosis_records")
data class DiagnosisRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val age: Int,
    val gender: String,
    val symptoms: String, // Comma-separated or JSON
    val severity: Int,    // 1-10
    val duration: String,
    val additionalNotes: String,
    val generatedPrompt: String,
    val aiReport: String,
    val urgency: String   // LOW, MEDIUM, HIGH
)

@Dao
interface DiagnosisDao {
    @Query("SELECT * FROM diagnosis_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<DiagnosisRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: DiagnosisRecord)

    @Delete
    suspend fun deleteRecord(record: DiagnosisRecord)

    @Query("DELETE FROM diagnosis_records WHERE id = :id")
    suspend fun deleteRecordById(id: Int)
}

@Database(entities = [DiagnosisRecord::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun diagnosisDao(): DiagnosisDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sina_health_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class DiagnosisRepository(private val diagnosisDao: DiagnosisDao) {
    val allRecords: Flow<List<DiagnosisRecord>> = diagnosisDao.getAllRecords()

    suspend fun insert(record: DiagnosisRecord) {
        diagnosisDao.insertRecord(record)
    }

    suspend fun delete(record: DiagnosisRecord) {
        diagnosisDao.deleteRecord(record)
    }

    suspend fun deleteById(id: Int) {
        diagnosisDao.deleteRecordById(id)
    }
}
