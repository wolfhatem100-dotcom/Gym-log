package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    // --- Exercises Queries ---
    
    @Query("SELECT * FROM exercises WHERE dayType = :dayType ORDER BY orderIndex ASC")
    fun getExercisesForDay(dayType: String): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE dayType = :dayType ORDER BY orderIndex ASC")
    suspend fun getExercisesForDaySync(dayType: String): List<ExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun deleteExerciseById(id: Long)

    @Query("DELETE FROM exercises WHERE dayType = :dayType")
    suspend fun deleteExercisesForDay(dayType: String)

    // --- Calendar Logs Queries ---

    @Query("SELECT * FROM calendar_logs")
    fun getAllCalendarLogs(): Flow<List<CalendarLogEntity>>

    @Query("SELECT * FROM calendar_logs")
    suspend fun getAllCalendarLogsSync(): List<CalendarLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendarLog(log: CalendarLogEntity)

    @Query("DELETE FROM calendar_logs WHERE dateStr = :dateStr")
    suspend fun deleteCalendarLogByDate(dateStr: String)
}
