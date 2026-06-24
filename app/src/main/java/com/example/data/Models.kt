package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a single set in an exercise.
 */
data class WorkoutSet(
    val reps: String = ""
)

/**
 * Room entity representing an exercise in a specific day's workout (Push, Pull, Legs).
 */
@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayType: String, // "push", "pull", "legs"
    val name: String,
    val weight: String, // Weight is stored as String to allow empty inputs nicely
    val setsCsv: String, // Semicolon-separated reps: e.g., "10;;12"
    val orderIndex: Int
) {
    /**
     * Converts the setsCsv representation to a list of WorkoutSet.
     */
    fun getSets(): List<WorkoutSet> {
        if (setsCsv.isEmpty()) return listOf(WorkoutSet())
        return setsCsv.split(";").map { WorkoutSet(it) }
    }

    companion object {
        /**
         * Creates a setsCsv from a list of WorkoutSet.
         */
        fun createSetsCsv(sets: List<WorkoutSet>): String {
            return sets.joinToString(";") { it.reps }
        }
    }
}

/**
 * Room entity representing an entry in the calendar (labeled day).
 */
@Entity(tableName = "calendar_logs")
data class CalendarLogEntity(
    @PrimaryKey val dateStr: String, // "YYYY-MM-DD"
    val type: String, // "push", "pull", "legs", "rest", "custom"
    val label: String
)
