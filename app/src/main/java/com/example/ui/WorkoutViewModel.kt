package com.example.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CalendarLogEntity
import com.example.data.ExerciseEntity
import com.example.data.WorkoutRepository
import com.example.data.WorkoutSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = WorkoutRepository(db.workoutDao())

    // --- Active Day Navigation ---
    private val _selectedDayType = MutableStateFlow("push")
    val selectedDayType: StateFlow<String> = _selectedDayType.asStateFlow()

    // --- Exercises Flow for Active Day ---
    val activeExercises: StateFlow<List<ExerciseEntity>> = _selectedDayType
        .flatMapLatest { day -> repository.getExercisesForDay(day) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Calendar Logs Flow ---
    val calendarLogs: StateFlow<List<CalendarLogEntity>> = repository.allCalendarLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Toast / Message Events ---
    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    // --- Timer State ---
    private val _timerDuration = MutableStateFlow(90) // default 90 seconds (1:30)
    val timerDuration: StateFlow<Int> = _timerDuration.asStateFlow()

    private val _timerTimeLeft = MutableStateFlow(90)
    val timerTimeLeft: StateFlow<Int> = _timerTimeLeft.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private var timerJob: Job? = null

    init {
        // Ensure database is prepopulated with default lists on first start
        viewModelScope.launch {
            repository.prepopulateIfEmpty()
        }
    }

    // --- Day Switch Operations ---
    fun selectDayType(dayType: String) {
        _selectedDayType.value = dayType
    }

    // --- Exercise Modifiers ---
    fun addExercise() {
        viewModelScope.launch {
            val day = _selectedDayType.value
            val currentList = activeExercises.value
            val newIndex = currentList.size
            val newExercise = ExerciseEntity(
                dayType = day,
                name = "",
                weight = "",
                setsCsv = "", // Empty setsCsv defaults to 1 empty WorkoutSet
                orderIndex = newIndex
            )
            repository.saveExercise(newExercise)
        }
    }

    fun updateExerciseName(id: Long, name: String) {
        viewModelScope.launch {
            val currentList = activeExercises.value
            val ex = currentList.find { it.id == id } ?: return@launch
            val updated = ex.copy(name = name)
            repository.saveExercise(updated)
        }
    }

    fun updateExerciseWeight(id: Long, weight: String) {
        viewModelScope.launch {
            val currentList = activeExercises.value
            val ex = currentList.find { it.id == id } ?: return@launch
            val updated = ex.copy(weight = weight)
            repository.saveExercise(updated)
        }
    }

    fun updateSetReps(id: Long, setIndex: Int, reps: String) {
        viewModelScope.launch {
            val currentList = activeExercises.value
            val ex = currentList.find { it.id == id } ?: return@launch
            val sets = ex.getSets().toMutableList()
            if (setIndex in sets.indices) {
                sets[setIndex] = sets[setIndex].copy(reps = reps)
                val updated = ex.copy(setsCsv = ExerciseEntity.createSetsCsv(sets))
                repository.saveExercise(updated)
            }
        }
    }

    fun addSet(id: Long) {
        viewModelScope.launch {
            val currentList = activeExercises.value
            val ex = currentList.find { it.id == id } ?: return@launch
            val sets = ex.getSets().toMutableList()
            sets.add(WorkoutSet(""))
            val updated = ex.copy(setsCsv = ExerciseEntity.createSetsCsv(sets))
            repository.saveExercise(updated)
        }
    }

    fun removeLastSet(id: Long) {
        viewModelScope.launch {
            val currentList = activeExercises.value
            val ex = currentList.find { it.id == id } ?: return@launch
            val sets = ex.getSets().toMutableList()
            if (sets.size > 1) {
                sets.removeAt(sets.lastIndex)
                val updated = ex.copy(setsCsv = ExerciseEntity.createSetsCsv(sets))
                repository.saveExercise(updated)
            }
        }
    }

    fun deleteExercise(id: Long) {
        viewModelScope.launch {
            repository.deleteExerciseById(id)
        }
    }

    fun clearDayExercises() {
        viewModelScope.launch {
            repository.clearDay(_selectedDayType.value)
        }
    }

    fun saveSession() {
        viewModelScope.launch {
            val day = _selectedDayType.value
            val label = when (day) {
                "push" -> "Push day saved! 🔥"
                "pull" -> "Pull day saved! 💪"
                "legs" -> "Legs day saved! 🦵"
                else -> "Workout saved!"
            }
            _toastEvent.emit(label)
        }
    }

    // --- Calendar Logging Operations ---
    fun saveCalendarLabel(dateStr: String, type: String, label: String) {
        viewModelScope.launch {
            repository.saveCalendarLog(CalendarLogEntity(dateStr, type, label))
        }
    }

    fun deleteCalendarLabel(dateStr: String) {
        viewModelScope.launch {
            repository.deleteCalendarLogByDate(dateStr)
        }
    }

    // --- Rest Timer Operations ---
    fun toggleTimer() {
        if (_isTimerRunning.value) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        if (_isTimerRunning.value) return
        _isTimerRunning.value = true
        timerJob = viewModelScope.launch {
            if (_timerTimeLeft.value <= 0) {
                _timerTimeLeft.value = _timerDuration.value
            }
            while (_timerTimeLeft.value > 0) {
                delay(1000)
                _timerTimeLeft.value -= 1
            }
            _isTimerRunning.value = false
            triggerTimerAlert()
            _toastEvent.emit("Rest done — next set! 💪")
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _isTimerRunning.value = false
    }

    fun resetTimer() {
        pauseTimer()
        _timerTimeLeft.value = _timerDuration.value
    }

    fun setTimerPreset(seconds: Int) {
        pauseTimer()
        _timerDuration.value = seconds
        _timerTimeLeft.value = seconds
    }

    fun setTimerCustom(minutes: Int, seconds: Int) {
        val total = minutes * 60 + seconds
        if (total > 0) {
            setTimerPreset(total)
        }
    }

    private fun triggerTimerAlert() {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_PIP, 180) // beep 1
                delay(220)
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_PIP, 180) // beep 2
                delay(220)
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_HIGH_L, 400) // high beep
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
