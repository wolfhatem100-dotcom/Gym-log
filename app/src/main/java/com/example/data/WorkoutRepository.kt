package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WorkoutRepository(private val workoutDao: WorkoutDao) {

    fun getExercisesForDay(dayType: String): Flow<List<ExerciseEntity>> {
        return workoutDao.getExercisesForDay(dayType)
    }

    val allCalendarLogs: Flow<List<CalendarLogEntity>> = workoutDao.getAllCalendarLogs()

    suspend fun saveExercise(exercise: ExerciseEntity) = withContext(Dispatchers.IO) {
        workoutDao.insertExercise(exercise)
    }

    suspend fun saveExercises(exercises: List<ExerciseEntity>) = withContext(Dispatchers.IO) {
        workoutDao.insertExercises(exercises)
    }

    suspend fun deleteExerciseById(id: Long) = withContext(Dispatchers.IO) {
        workoutDao.deleteExerciseById(id)
    }

    suspend fun clearDay(dayType: String) = withContext(Dispatchers.IO) {
        workoutDao.deleteExercisesForDay(dayType)
    }

    suspend fun saveCalendarLog(log: CalendarLogEntity) = withContext(Dispatchers.IO) {
        workoutDao.insertCalendarLog(log)
    }

    suspend fun deleteCalendarLogByDate(dateStr: String) = withContext(Dispatchers.IO) {
        workoutDao.deleteCalendarLogByDate(dateStr)
    }

    suspend fun prepopulateIfEmpty() = withContext(Dispatchers.IO) {
        val days = listOf("push", "pull", "legs")
        for (day in days) {
            val existing = workoutDao.getExercisesForDaySync(day)
            if (existing.isEmpty()) {
                val defaults = when (day) {
                    "push" -> listOf(
                        "Bench Press",
                        "Overhead Press",
                        "Incline Dumbbell Press",
                        "Lateral Raises",
                        "Tricep Pushdown"
                    )
                    "pull" -> listOf(
                        "Deadlift",
                        "Pull-Ups / Lat Pulldown",
                        "Barbell Row",
                        "Face Pulls",
                        "Barbell Curl"
                    )
                    "legs" -> listOf(
                        "Squat",
                        "Romanian Deadlift",
                        "Leg Press",
                        "Leg Curl",
                        "Calf Raises"
                    )
                    else -> emptyList()
                }
                val entities = defaults.mapIndexed { index, name ->
                    ExerciseEntity(
                        dayType = day,
                        name = name,
                        weight = "",
                        setsCsv = "", // 1 empty set (represented as empty string, which parses to a single empty set in getSets)
                        orderIndex = index
                    )
                }
                workoutDao.insertExercises(entities)
            }
        }
    }
}
