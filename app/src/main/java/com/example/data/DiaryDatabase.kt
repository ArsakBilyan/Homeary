package com.example.data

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

@Entity(tableName = "diary_weeks")
data class DiaryWeekEntity(
    @PrimaryKey val id: String,
    val monthLabel: String,
    val yearLabel: String,
    val notes: String,
    val homeroomSignature: String,
    val homeroomSignedAt: String,
    val homeroomInk: String,
    val parentSignature: String,
    val parentSignedAt: String,
    val parentInk: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey val id: String,
    val weekId: String,
    val dayIndex: Long,
    val slot: Long,
    val subject: String,
    val time: String,
    val homework: String,
    val completed: Boolean,
    val grade: String,
    val gradeNumeric: Double?,
    val teacherSigned: Boolean,
    val teacherInitials: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "schedule_slots")
data class ScheduleSlotEntity(
    @PrimaryKey val id: String,
    val dayIndex: Long,
    val slot: Long,
    val subject: String,
    val time: String,
    val room: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "student_profile")
data class StudentProfileEntity(
    @PrimaryKey val id: String = "info",
    val fullName: String,
    val schoolNumber: String,
    val classroom: String,
    val schoolPhone: String,
    val schoolAddress: String,
    val district: String,
    val clinic: String,
    val bloodType: String,
    val homeAddress: String,
    val homePhone: String,
    val updatedAtMillis: Long
)

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_weeks WHERE id = :weekId LIMIT 1")
    fun observeWeek(weekId: String): Flow<DiaryWeekEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeek(week: DiaryWeekEntity)

    @Query("SELECT * FROM diary_entries WHERE weekId = :weekId")
    fun observeWeekEntries(weekId: String): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries")
    fun observeAllEntries(): Flow<List<DiaryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: DiaryEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<DiaryEntryEntity>)

    @Query("DELETE FROM diary_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: String)

    @Query("SELECT * FROM schedule_slots")
    fun observeSchedule(): Flow<List<ScheduleSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScheduleSlot(slot: ScheduleSlotEntity)

    @Query("DELETE FROM schedule_slots WHERE id = :slotId")
    suspend fun deleteScheduleSlotById(slotId: String)

    @Query("SELECT * FROM student_profile WHERE id = 'info' LIMIT 1")
    fun observeProfile(): Flow<StudentProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: StudentProfileEntity)
}

@Database(
    entities = [
        DiaryWeekEntity::class,
        DiaryEntryEntity::class,
        ScheduleSlotEntity::class,
        StudentProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DiaryDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao

    companion object {
        @Volatile
        private var INSTANCE: DiaryDatabase? = null

        fun getInstance(context: Context): DiaryDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DiaryDatabase::class.java,
                    "school_diary.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
