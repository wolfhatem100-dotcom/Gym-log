package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CalendarLogEntity
import com.example.data.ExerciseEntity
import com.example.data.WorkoutSet
import com.example.ui.theme.*
import kotlinx.coroutines.flow.collectLatest
import java.util.Calendar
import java.util.Locale

@Composable
fun GymLogApp(
    viewModel: WorkoutViewModel,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf("workout") }
    val keyboardController = LocalSoftwareKeyboardController.current

    val selectedDayType by viewModel.selectedDayType.collectAsStateWithLifecycle()
    val exercises by viewModel.activeExercises.collectAsStateWithLifecycle()
    val calendarLogs by viewModel.calendarLogs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(key1 = true) {
        viewModel.toastEvent.collectLatest { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground),
        containerColor = DarkBackground,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = when (selectedDayType) {
                        "push" -> PushPrimary
                        "pull" -> PullPrimary
                        "legs" -> LegsPrimary
                        else -> CalPrimary
                    },
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        topBar = {
            // High-fidelity header tabs as defined in HTML
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    listOf(
                        "workout" to "🏋️ WORKOUT",
                        "timer" to "⏱️ TIMER",
                        "cal" to "📅 CALENDAR"
                    ).forEach { (tab, label) ->
                        val isActive = activeTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    keyboardController?.hide()
                                    activeTab = tab
                                }
                                .padding(vertical = 16.dp)
                                .testTag("${tab}_tab"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp,
                                    color = if (isActive) Color.White else TextMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isActive) {
                                                when (selectedDayType) {
                                                    "push" -> PushPrimary
                                                    "pull" -> PullPrimary
                                                    "legs" -> LegsPrimary
                                                    else -> CalPrimary
                                                }
                                            } else Color.Transparent
                                        )
                                )
                            }
                        }
                    }
                }
                Divider(color = BorderColor, thickness = 1.dp)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                "workout" -> {
                    WorkoutTabContent(
                        viewModel = viewModel,
                        selectedDayType = selectedDayType,
                        exercises = exercises
                    )
                }
                "timer" -> {
                    TimerTabContent(viewModel = viewModel)
                }
                "cal" -> {
                    CalendarTabContent(
                        viewModel = viewModel,
                        calendarLogs = calendarLogs
                    )
                }
            }
        }
    }
}

// ==========================================
// WORKOUT TAB CONTENT
// ==========================================
@Composable
fun WorkoutTabContent(
    viewModel: WorkoutViewModel,
    selectedDayType: String,
    exercises: List<ExerciseEntity>
) {
    val isTimerRunning by viewModel.isTimerRunning.collectAsStateWithLifecycle()
    val timerTimeLeft by viewModel.timerTimeLeft.collectAsStateWithLifecycle()
    val timerDuration by viewModel.timerDuration.collectAsStateWithLifecycle()

    // Determine theme accent colors
    val accentColor = when (selectedDayType) {
        "push" -> PushPrimary
        "pull" -> PullPrimary
        "legs" -> LegsPrimary
        else -> CalPrimary
    }

    val bannerBg = when (selectedDayType) {
        "push" -> PushContainer
        "pull" -> PullContainer
        "legs" -> LegsContainer
        else -> CalContainer
    }

    // Calculate overall stats
    val totalExercises = exercises.size
    val totalSets = exercises.sumOf { it.getSets().size }
    val totalVolume = exercises.sumOf { ex ->
        ex.getSets().sumOf { set ->
            val w = ex.weight.toDoubleOrNull() ?: 0.0
            val r = set.reps.toIntOrNull() ?: 0
            w * r
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Active Day Tab Selector (PUSH, PULL, LEGS)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("push" to "🔥 PUSH", "pull" to "💪 PULL", "legs" to "🦵 LEGS").forEach { (day, label) ->
                val isSelected = selectedDayType == day
                val dayColor = when (day) {
                    "push" -> PushPrimary
                    "pull" -> PullPrimary
                    "legs" -> LegsPrimary
                    else -> CalPrimary
                }
                Button(
                    onClick = { viewModel.selectDayType(day) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) dayColor else DarkSurface,
                        contentColor = if (isSelected) Color.White else TextMuted
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isSelected) dayColor else BorderColor),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        text = label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        // Stats Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = bannerBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Exercises Count
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = totalExercises.toString(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = "Exercises",
                        fontSize = 11.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Divider(
                    modifier = Modifier
                        .height(30.dp)
                        .width(1.dp),
                    color = BorderColor
                )
                // Total Sets
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = totalSets.toString(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = "Total Sets",
                        fontSize = 11.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Divider(
                    modifier = Modifier
                        .height(30.dp)
                        .width(1.dp),
                    color = BorderColor
                )
                // Total Volume
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${totalVolume.toInt()} kg",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = "Volume",
                        fontSize = 11.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Section label
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${selectedDayType.uppercase(Locale.ROOT)} EXERCISES",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Divider(color = BorderColor, modifier = Modifier.weight(1f))
        }

        // Exercises Dynamic List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                QuoteHeaderCard(selectedDayType = selectedDayType, accentColor = accentColor)
            }

            itemsIndexed(exercises, key = { _, ex -> ex.id }) { index, exercise ->
                ExerciseCard(
                    exercise = exercise,
                    index = index + 1,
                    accentColor = accentColor,
                    onUpdateName = { name -> viewModel.updateExerciseName(exercise.id, name) },
                    onUpdateWeight = { weight -> viewModel.updateExerciseWeight(exercise.id, weight) },
                    onUpdateReps = { setIdx, reps -> viewModel.updateSetReps(exercise.id, setIdx, reps) },
                    onAddSet = { viewModel.addSet(exercise.id) },
                    onRemoveSet = { viewModel.removeLastSet(exercise.id) },
                    onDelete = { viewModel.deleteExercise(exercise.id) }
                )
            }

            item {
                // Dashed 'Add Exercise' Button
                OutlinedButton(
                    onClick = { viewModel.addExercise() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("add_exercise_button"),
                    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMuted)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Exercise",
                        tint = accentColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add Exercise",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }

    // Floating action bar at bottom of workout page
    Box(
        modifier = Modifier
            .fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column {
            if (isTimerRunning || (timerTimeLeft > 0 && timerTimeLeft < timerDuration)) {
                val formattedTime = remember(timerTimeLeft) {
                    val m = timerTimeLeft / 60
                    val s = timerTimeLeft % 60
                    String.format("%02d:%02d", m, s)
                }
                val progress = if (timerDuration > 0) timerTimeLeft.toFloat() / timerDuration.toFloat() else 1f

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.95f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CalPrimary.copy(alpha = 0.4f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "⏱️ REST ACTIVE:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMuted,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formattedTime,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CalPrimary
                                )
                            }

                            IconButton(
                                onClick = { viewModel.toggleTimer() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (isTimerRunning) Icons.Default.Close else Icons.Default.PlayArrow,
                                    contentDescription = "Toggle Timer",
                                    tint = if (isTimerRunning) Color(0xFFF87171) else CalPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Bottom progress line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(2.dp)
                                .align(Alignment.BottomStart)
                                .background(CalPrimary)
                        )
                    }
                }
            }

            Divider(color = BorderColor, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface)
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.clearDayExercises() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("clear_day_button"),
                    border = BorderStroke(1.dp, BorderColor),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text(
                        text = "Clear Day",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Button(
                    onClick = { viewModel.saveSession() },
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("save_session_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Save Session",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun QuoteHeaderCard(selectedDayType: String, accentColor: Color) {
    val quote = remember(selectedDayType) {
        when (selectedDayType) {
            "push" -> listOf(
                "Push harder than yesterday if you want a different tomorrow.",
                "The only way to define your limits is by going beyond them.",
                "Leave excuses at the door. Lock in and push your limits."
            ).random()
            "pull" -> listOf(
                "What hurts today makes you stronger tomorrow.",
                "Pull yourself up, no matter how heavy the weight of the world.",
                "Focus on the contraction. Build depth and power."
            ).random()
            "legs" -> listOf(
                "Squat deep. Build your foundation from the ground up.",
                "If your legs aren't shaking, you aren't doing it right.",
                "The ground is your limit. Stand tall, squat deep."
            ).random()
            else -> listOf(
                "Keep moving, keep growing, stay disciplined.",
                "Every session is a step closer to your ultimate self.",
                "Consistency is the magic key to all progress."
            ).random()
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.15f),
                            DarkSurface
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(accentColor.copy(alpha = 0.4f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(18.dp)
        ) {
            Column {
                Text(
                    text = when(selectedDayType) {
                        "push" -> "ENGAGE THE PUSH"
                        "pull" -> "PULL THE WEIGHT"
                        "legs" -> "SQUAT THE DEPTHS"
                        else -> "STAY ACTIVE"
                    }.uppercase(Locale.ROOT),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp,
                    color = accentColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "\"$quote\"",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun ExerciseCard(
    exercise: ExerciseEntity,
    index: Int,
    accentColor: Color,
    onUpdateName: (String) -> Unit,
    onUpdateWeight: (String) -> Unit,
    onUpdateReps: (Int, String) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: () -> Unit,
    onDelete: () -> Unit
) {
    // Keep local smooth text state to prevent jumping / cursor resets during typing
    var localName by remember(exercise.id) { mutableStateOf(exercise.name) }
    var localWeight by remember(exercise.id) { mutableStateOf(exercise.weight) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accentColor, accentColor.copy(alpha = 0.1f))
                        )
                    )
            )
            Column(modifier = Modifier.padding(16.dp).weight(1f)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${String.format("%02d", index)}",
                    color = accentColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete exercise",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Inputs Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Exercise Name TextField
                Column(modifier = Modifier.weight(1.5f)) {
                    Text(
                        text = "EXERCISE NAME",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = localName,
                        onValueChange = {
                            localName = it
                            onUpdateName(it)
                        },
                        placeholder = { Text("e.g. Bench Press...", color = TextMuted, fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 14.sp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = BorderColor,
                            focusedContainerColor = DarkBackground,
                            unfocusedContainerColor = DarkBackground
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                // Weight TextField
                Column(modifier = Modifier.width(96.dp)) {
                    Text(
                        text = "WEIGHT (KG)",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = localWeight,
                        onValueChange = {
                            localWeight = it
                            onUpdateWeight(it)
                        },
                        placeholder = { Text("0", color = TextMuted, fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 14.sp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = BorderColor,
                            focusedContainerColor = DarkBackground,
                            unfocusedContainerColor = DarkBackground
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sets & Reps Section
            Text(
                text = "SETS & REPS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            val sets = exercise.getSets()
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sets.forEachIndexed { sIdx, set ->
                    var localReps by remember(exercise.id, sIdx) { mutableStateOf(set.reps) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkBackground, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "S${sIdx + 1}",
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                            fontSize = 13.sp
                        )

                        // Reps input
                        OutlinedTextField(
                            value = localReps,
                            onValueChange = {
                                localReps = it
                                onUpdateReps(sIdx, it)
                            },
                            placeholder = { Text("reps", color = TextMuted, fontSize = 12.sp) },
                            modifier = Modifier
                                .width(90.dp)
                                .height(42.dp),
                            textStyle = LocalTextStyle.current.copy(
                                color = Color.White,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            )
                        )

                        // Set Volume column (reps * weight)
                        val w = localWeight.toDoubleOrNull() ?: 0.0
                        val r = localReps.toIntOrNull() ?: 0
                        val vol = w * r
                        Text(
                            text = if (vol > 0) "${vol.toInt()} kg" else "—",
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            fontSize = 12.sp,
                            modifier = Modifier.width(64.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Add/Remove Sets actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAddSet,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, BorderColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMuted),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    Text("+ Add Set", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                if (sets.size > 1) {
                    OutlinedButton(
                        onClick = onRemoveSet,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, BorderColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMuted),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        Text("- Remove Set", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = BorderColor)
            Spacer(modifier = Modifier.height(12.dp))

            // Footer (Total sets and volume for this exercise)
            val wVal = exercise.weight.toDoubleOrNull() ?: 0.0
            val volSum = exercise.getSets().sumOf {
                val rVal = it.reps.toIntOrNull() ?: 0
                wVal * rVal
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${sets.size} sets",
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Row {
                    Text(text = "Volume: ", color = TextMuted, fontSize = 12.sp)
                    Text(
                        text = if (volSum > 0) "${volSum.toInt()} kg" else "—",
                        color = accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
}

// ==========================================
// REST TIMER TAB CONTENT
// ==========================================
@Composable
fun TimerTabContent(viewModel: WorkoutViewModel) {
    val duration by viewModel.timerDuration.collectAsStateWithLifecycle()
    val timeLeft by viewModel.timerTimeLeft.collectAsStateWithLifecycle()
    val isRunning by viewModel.isTimerRunning.collectAsStateWithLifecycle()

    var customMinStr by remember { mutableStateOf("1") }
    var customSecStr by remember { mutableStateOf("30") }

    val formattedTime = remember(timeLeft) {
        val m = timeLeft / 60
        val s = timeLeft % 60
        String.format("%02d:%02d", m, s)
    }

    // Determine circular progress
    val progressFraction = if (duration > 0) timeLeft.toFloat() / duration.toFloat() else 1.0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 1000)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "REST TIMER",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 3.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Large visual circular ring timer
        Box(
            modifier = Modifier.size(240.dp),
            contentAlignment = Alignment.Center
        ) {
            // Visual glow backdrop
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(CalPrimary.copy(alpha = 0.15f), Color.Transparent)
                        )
                    )
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseStrokeWidth = 14f
                val activeStrokeWidth = 22f
                // Grey base ring
                drawCircle(
                    color = BorderColor.copy(alpha = 0.5f),
                    style = Stroke(width = baseStrokeWidth)
                )

                // Foreground progress arc
                val accentArc = if (animatedProgress > 0.5f) CalPrimary
                else if (animatedProgress > 0.2f) Color(0xFFFACC15)
                else Color(0xFFF87171)

                drawArc(
                    color = accentArc,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = activeStrokeWidth, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formattedTime,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (timeLeft <= 0) "done! 💪" else if (isRunning) "running" else if (timeLeft < duration) "paused" else "ready",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (timeLeft <= 0) CalPrimary else TextMuted,
                    letterSpacing = 1.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Preset Duration Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                30 to "30s",
                60 to "1 min",
                90 to "1:30",
                120 to "2 min",
                180 to "3 min"
            ).forEach { (secs, label) ->
                val isActive = duration == secs
                OutlinedButton(
                    onClick = { viewModel.setTimerPreset(secs) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isActive) CalPrimary.copy(alpha = 0.12f) else DarkSurface,
                        contentColor = if (isActive) CalPrimary else TextMuted
                    ),
                    border = BorderStroke(1.dp, if (isActive) CalPrimary else BorderColor),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Custom Timer Fields Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customMinStr,
                onValueChange = { customMinStr = it },
                modifier = Modifier.width(60.dp),
                textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CalPrimary,
                    unfocusedBorderColor = BorderColor,
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface
                )
            )
            Text("min", color = TextMuted, fontSize = 12.sp)

            OutlinedTextField(
                value = customSecStr,
                onValueChange = { customSecStr = it },
                modifier = Modifier.width(60.dp),
                textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CalPrimary,
                    unfocusedBorderColor = BorderColor,
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface
                )
            )
            Text("sec", color = TextMuted, fontSize = 12.sp)

            Button(
                onClick = {
                    val m = customMinStr.toIntOrNull() ?: 0
                    val s = customSecStr.toIntOrNull() ?: 0
                    viewModel.setTimerCustom(m, s)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CalPrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Set", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        Spacer(modifier = Modifier.height(36.dp))

        // Play/Pause + Reset Controls Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Reset Button
            IconButton(
                onClick = { viewModel.resetTimer() },
                modifier = Modifier
                    .size(56.dp)
                    .background(DarkSurface, CircleShape)
                    .border(1.dp, BorderColor, CircleShape)
                    .testTag("timer_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset Timer",
                    tint = TextMuted
                )
            }

            // Play/Pause button
            IconButton(
                onClick = { viewModel.toggleTimer() },
                modifier = Modifier
                    .size(72.dp)
                    .background(if (isRunning) Color(0xFFF59E0B) else CalPrimary, CircleShape)
                    .shadow(4.dp, CircleShape)
                    .testTag("timer_start_pause_button")
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Close else Icons.Default.PlayArrow,
                    contentDescription = if (isRunning) "Pause" else "Play",
                    tint = if (isRunning) Color.Black else Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

// ==========================================
// CALENDAR TAB CONTENT
// ==========================================
data class CalendarDay(
    val dayNum: Int,
    val dateStr: String,
    val isToday: Boolean,
    val isEmpty: Boolean = false
)

@Composable
fun CalendarTabContent(
    viewModel: WorkoutViewModel,
    calendarLogs: List<CalendarLogEntity>
) {
    var calendarYear by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var calendarMonth by remember { mutableStateOf(Calendar.getInstance().get(Calendar.MONTH)) }

    val monthName = remember(calendarMonth) {
        listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )[calendarMonth]
    }

    val daysList = remember(calendarYear, calendarMonth) {
        val list = mutableListOf<CalendarDay>()
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, calendarYear)
        cal.set(Calendar.MONTH, calendarMonth)
        cal.set(Calendar.DAY_OF_MONTH, 1)

        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sunday, 2=Monday...
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        // Empty items before 1st of month
        val emptySpaces = firstDayOfWeek - 1
        for (i in 0 until emptySpaces) {
            list.add(CalendarDay(0, "", isToday = false, isEmpty = true))
        }

        val today = Calendar.getInstance()
        val tYear = today.get(Calendar.YEAR)
        val tMonth = today.get(Calendar.MONTH)
        val tDay = today.get(Calendar.DAY_OF_MONTH)

        for (d in 1..maxDays) {
            val dateStr = String.format("%04d-%02d-%02d", calendarYear, calendarMonth + 1, d)
            val isToday = (calendarYear == tYear && calendarMonth == tMonth && d == tDay)
            list.add(CalendarDay(d, dateStr, isToday, isEmpty = false))
        }
        list
    }

    var selectedDayKeyForDialog by remember { mutableStateOf<String?>(null) }
    var selectedDayNumForDialog by remember { mutableStateOf(1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Calendar Navigation Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    if (calendarMonth == 0) {
                        calendarMonth = 11
                        calendarYear -= 1
                    } else {
                        calendarMonth -= 1
                    }
                },
                border = BorderStroke(1.dp, BorderColor),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("‹", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Text(
                text = "$monthName $calendarYear",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 1.sp
            )

            OutlinedButton(
                onClick = {
                    if (calendarMonth == 11) {
                        calendarMonth = 0
                        calendarYear += 1
                    } else {
                        calendarMonth += 1
                    }
                },
                border = BorderStroke(1.dp, BorderColor),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("›", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Days of week header labels
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dow ->
                Text(
                    text = dow.uppercase(Locale.ROOT),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Grid representation
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val rows = daysList.chunked(7)
            rows.forEach { rowDays ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowDays.forEach { day ->
                        if (day.isEmpty) {
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val log = calendarLogs.find { it.dateStr == day.dateStr }
                            val hasLabel = log != null
                            val logColor = if (log != null) {
                                when (log.type) {
                                    "push" -> PushPrimary
                                    "pull" -> PullPrimary
                                    "legs" -> LegsPrimary
                                    "rest" -> RestPrimary
                                    else -> CalPrimary
                                }
                            } else null

                            val cellBorderColor = if (day.isToday) CalPrimary else (logColor ?: BorderColor)
                            val cellBackground = if (day.isToday) DarkSurface else if (hasLabel) (logColor?.copy(alpha = 0.08f) ?: DarkSurface) else DarkSurface

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(cellBackground, RoundedCornerShape(8.dp))
                                    .border(
                                        width = if (day.isToday) 1.5.dp else 1.dp,
                                        color = cellBorderColor,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        selectedDayKeyForDialog = day.dateStr
                                        selectedDayNumForDialog = day.dayNum
                                    }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = day.dayNum.toString(),
                                        color = if (day.isToday) CalPrimary else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    if (hasLabel && log != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val (tagBg, tagText) = when (log.type) {
                                            "push" -> PushPrimary.copy(alpha = 0.2f) to PushPrimary
                                            "pull" -> PullPrimary.copy(alpha = 0.2f) to PullPrimary
                                            "legs" -> LegsPrimary.copy(alpha = 0.2f) to LegsPrimary
                                            "rest" -> RestPrimary.copy(alpha = 0.2f) to TextMuted
                                            else -> CalPrimary.copy(alpha = 0.2f) to CalPrimary
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(tagBg)
                                                .padding(vertical = 1.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = log.label.uppercase(Locale.ROOT),
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tagText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // If row has fewer than 7 days, add spacers
                    if (rowDays.size < 7) {
                        for (i in 0 until (7 - rowDays.size)) {
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Legend details
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface, RoundedCornerShape(12.dp))
                .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                LegendItem(color = PushPrimary, label = "Push Day")
                LegendItem(color = PullPrimary, label = "Pull Day")
                LegendItem(color = LegsPrimary, label = "Legs Day")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                LegendItem(color = RestPrimary, label = "Rest")
                LegendItem(color = CalPrimary, label = "Custom")
            }
        }
    }

    // Modal dialog when tapping a day
    selectedDayKeyForDialog?.let { dateKey ->
        CalendarLabelDialog(
            dateStr = dateKey,
            dayNum = selectedDayNumForDialog,
            monthName = monthName,
            year = calendarYear,
            currentLog = calendarLogs.find { it.dateStr == dateKey },
            onDismiss = { selectedDayKeyForDialog = null },
            onSave = { type, label ->
                viewModel.saveCalendarLabel(dateKey, type, label)
                selectedDayKeyForDialog = null
            },
            onClear = {
                viewModel.deleteCalendarLabel(dateKey)
                selectedDayKeyForDialog = null
            }
        )
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun CalendarLabelDialog(
    dateStr: String,
    dayNum: Int,
    monthName: String,
    year: Int,
    currentLog: CalendarLogEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onClear: () -> Unit
) {
    var selectedType by remember { mutableStateOf(currentLog?.type ?: "") }
    var customText by remember { mutableStateOf(if (currentLog?.type == "custom") currentLog.label else "") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, BorderColor)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "LABEL DAY",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color.White,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "$monthName $dayNum, $year".uppercase(Locale.ROOT),
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                // Label options grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "push" to "🔥 Push",
                        "pull" to "💪 Pull"
                    ).forEach { (type, name) ->
                        val isSelected = selectedType == type
                        val activeColor = if (type == "push") PushPrimary else PullPrimary
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    selectedType = type
                                    customText = ""
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) activeColor.copy(alpha = 0.15f) else DarkBackground
                            ),
                            border = BorderStroke(1.dp, if (isSelected) activeColor else BorderColor),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = name,
                                color = if (isSelected) activeColor else Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "legs" to "🦵 Legs",
                        "rest" to "😴 Rest"
                    ).forEach { (type, name) ->
                        val isSelected = selectedType == type
                        val activeColor = if (type == "legs") LegsPrimary else RestPrimary
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    selectedType = type
                                    customText = ""
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) activeColor.copy(alpha = 0.15f) else DarkBackground
                            ),
                            border = BorderStroke(1.dp, if (isSelected) activeColor else BorderColor),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = name,
                                color = if (isSelected) activeColor else Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom input field
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "OR TYPE A CUSTOM LABEL",
                        fontSize = 9.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customText,
                        onValueChange = {
                            customText = it
                            selectedType = "custom"
                        },
                        placeholder = { Text("e.g. Cardio, Yoga...", color = TextMuted, fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 14.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CalPrimary,
                            unfocusedBorderColor = BorderColor,
                            focusedContainerColor = DarkBackground,
                            unfocusedContainerColor = DarkBackground
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Actions row: Save, Cancel, Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }

                    if (currentLog != null) {
                        Button(
                            onClick = onClear,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x33F87171)),
                            border = BorderStroke(1.dp, Color(0x66F87171)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Clear", color = Color(0xFFF87171), fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            if (customText.isNotBlank()) {
                                onSave("custom", customText.trim())
                            } else if (selectedType.isNotBlank()) {
                                val nameMap = mapOf(
                                    "push" to "Push Day",
                                    "pull" to "Pull Day",
                                    "legs" to "Legs Day",
                                    "rest" to "Rest"
                                )
                                onSave(selectedType, nameMap[selectedType] ?: selectedType)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CalPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
