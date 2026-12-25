package com.project365

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextField
import com.project365.audio.WorkoutAudio
import com.project365.storage.BackupExporter
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project365.animation.ExerciseFigure
import com.project365.model.Exercise
import com.project365.model.WorkoutPlan
import com.project365.storage.ProgressStorage
import com.project365.workout.SessionPhase
import com.project365.workout.WorkoutSessionController
import kotlinx.coroutines.delay
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

private val Background = Color(0xFF0C100A)
private val Sidebar = Color(0xFF10170E)
private val Panel = Color(0xFF151D12)
private val PanelRaised = Color(0xFF1A2415)
private val Accent = Color(0xFFB9E65A)
private val TextPrimary = Color(0xFFF0F4E9)
private val TextMuted = Color(0xFF9CA995)
private val Border = Color(0xFF2A3822)

private enum class AppTab(val label: String, val symbol: String) {
    CALENDAR("Calendar", "▦"),
    WORKOUT("Workout", "◉"),
    PROGRESS("Progress", "↗"),
    SETTINGS("Settings", "⚙")
}

@Composable
fun Project365App() {
    val windowInfo = LocalWindowInfo.current
    val session = remember { WorkoutSessionController() }
    var tab by remember { mutableStateOf(AppTab.CALENDAR) }
    var selectedDate by remember { mutableStateOf(LocalDate(2027, 1, 1)) }
    var month by remember { mutableStateOf(1) }
    var completedDays by remember {
        mutableStateOf(
            ProgressStorage.loadCompletedDates()
                .split('|')
                .filter(String::isNotBlank)
                .toSet()
        )
    }

    var achievements by remember {
        mutableStateOf(ProgressStorage.loadValue("achievements").split('|').filter(String::isNotBlank).toSet())
    }
    var measurements by remember { mutableStateOf(ProgressStorage.loadValue("measurements")) }
    var musicEnabled by remember { mutableStateOf(ProgressStorage.loadValue("musicEnabled", "true") == "true") }
    var musicVolume by remember { mutableStateOf(ProgressStorage.loadValue("musicVolume", "0.13").toFloatOrNull() ?: 0.13f) }
    var coachEnabled by remember { mutableStateOf(ProgressStorage.loadValue("coachEnabled", "true") == "true") }
    var coachVolume by remember { mutableStateOf(ProgressStorage.loadValue("coachVolume", "0.88").toFloatOrNull() ?: 0.88f) }
    var unlockedAchievement by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(session.state.isRunning, session.state.phase) {
        while (session.state.isRunning) {
            delay(1000)
            session.tick()
        }
    }

    LaunchedEffect(windowInfo.isWindowFocused, tab) {
        if (!windowInfo.isWindowFocused || tab != AppTab.WORKOUT) session.pause()
        else session.resume()
    }

    LaunchedEffect(windowInfo.isWindowFocused, tab, session.state.isRunning, musicEnabled, musicVolume) {
        if (windowInfo.isWindowFocused && tab == AppTab.WORKOUT && session.state.isRunning && musicEnabled) {
            WorkoutAudio.startMusic(musicVolume)
        } else {
            WorkoutAudio.stopMusic()
            WorkoutAudio.stopSpeech()
        }
    }

    LaunchedEffect(session.state.phase, session.state.exerciseIndex, session.state.setNumber, tab, windowInfo.isWindowFocused, coachEnabled) {
        if (tab != AppTab.WORKOUT || !windowInfo.isWindowFocused) return@LaunchedEffect
        val state = session.state
        when (state.phase) {
            SessionPhase.READY -> Unit
            SessionPhase.EXERCISE -> {
                val name = state.currentExercise?.name ?: "your exercise"
                val line = if (state.setNumber == 1) "Up next, " + name + ". Let's go."
                    else "Good work. Set " + state.setNumber + ". Keep it steady."
                if (coachEnabled) WorkoutAudio.speak(line, coachVolume, 0.92f)
            }
            SessionPhase.REST -> {
                WorkoutAudio.playServiceBell()
                if (coachEnabled) WorkoutAudio.speak(
                    if (state.restMovesToNextExercise) "Set complete. Breathe, reset, and get ready for the next movement."
                    else "Nice work. Take your break. Breathe and reset.",
                    coachVolume, 0.90f
                )
            }
            SessionPhase.COMPLETE -> {
                WorkoutAudio.stopMusic()
                WorkoutAudio.playServiceBell(true)
                if (coachEnabled) WorkoutAudio.speak("That's the session. Nice work today.", coachVolume, 0.90f)
            }
        }
    }

    LaunchedEffect(session.state.phase, selectedDate) {
        if (session.state.phase == SessionPhase.COMPLETE) {
            val key = selectedDate.toString()
            val updatedDates = if (key in completedDays) completedDays else completedDays + key
            if (updatedDates != completedDays) {
                completedDays = updatedDates
                ProgressStorage.saveCompletedDates(updatedDates.sorted().joinToString("|"))
            }
            val count = updatedDates.size
            val milestones = listOf(
                Triple("first", 1, "First Session"),
                Triple("seven", 7, "Seven Sessions"),
                Triple("thirty", 30, "Thirty Sessions"),
                Triple("hundred", 100, "Century Club"),
                Triple("year", 261, "Project 365 Finisher")
            )
            val fresh = milestones.firstOrNull { count >= it.second && it.first !in achievements }
            if (fresh != null) {
                val updatedAchievements = achievements + fresh.first
                achievements = updatedAchievements
                ProgressStorage.saveValue("achievements", updatedAchievements.sorted().joinToString("|"))
                unlockedAchievement = fresh.third
            }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Color(0xFF18210F),
            background = Background,
            surface = Panel,
            onSurface = TextPrimary,
            secondary = Accent
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Background) {
            Row(Modifier.fillMaxSize()) {
                NavigationPanel(tab) {
                    tab = it
                    if (it != AppTab.WORKOUT) session.pause()
                }
                Column(Modifier.fillMaxSize().weight(1f)) {
                    TopBar(selectedDate)
                    when (tab) {
                        AppTab.CALENDAR -> CalendarScreen(
                            selectedDate, month, completedDays,
                            onSelectDate = { selectedDate = it },
                            onMonthChange = { month = it },
                            onGoWorkout = { tab = AppTab.WORKOUT }
                        )
                        AppTab.WORKOUT -> WorkoutScreen(
                            selectedDate, session,
                            onBackToCalendar = { session.pause(); tab = AppTab.CALENDAR }
                        )
                        AppTab.PROGRESS -> ProgressScreen(
                            completedDays = completedDays,
                            measurements = measurements,
                            selectedDate = selectedDate,
                            achievements = achievements,
                            onSaveMeasurement = { measurements = it; ProgressStorage.saveValue("measurements", it) },
                            onBackup = { BackupExporter.export(makeBackupJson(completedDays, measurements, achievements)) }
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            musicEnabled = musicEnabled,
                            onMusicEnabled = { musicEnabled = it; ProgressStorage.saveValue("musicEnabled", it.toString()) },
                            musicVolume = musicVolume,
                            onMusicVolume = { musicVolume = it; ProgressStorage.saveValue("musicVolume", it.toString()); WorkoutAudio.setMusicVolume(it) },
                            coachEnabled = coachEnabled,
                            onCoachEnabled = { coachEnabled = it; ProgressStorage.saveValue("coachEnabled", it.toString()); if (!it) WorkoutAudio.stopSpeech() },
                            coachVolume = coachVolume,
                            onCoachVolume = { coachVolume = it; ProgressStorage.saveValue("coachVolume", it.toString()) }
                        )
                    }
                }
            }
        }
        if (unlockedAchievement != null) {
            AlertDialog(
                onDismissRequest = { unlockedAchievement = null },
                containerColor = Panel,
                title = { Text("ACHIEVEMENT UNLOCKED", color = Accent, fontWeight = FontWeight.Black) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("✦", color = Accent, fontSize = 48.sp, fontWeight = FontWeight.Black)
                        Text(unlockedAchievement ?: "", color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                        Text("Consistency is taking shape. Keep going.", color = TextMuted, textAlign = TextAlign.Center, fontSize = 12.sp)
                    }
                },
                confirmButton = { Button(onClick = { unlockedAchievement = null }) { Text("CONTINUE") } }
            )
        }
    }
}

@Composable
private fun NavigationPanel(tab: AppTab, onSelect: (AppTab) -> Unit) {
    Column(
        Modifier.width(226.dp).fillMaxHeight().background(Sidebar).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Accent), contentAlignment = Alignment.Center) {
                Text("365", color = Color(0xFF14200D), fontSize = 14.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(11.dp))
            Column {
                Text("PROJECT 365", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 16.sp)
                Text("NATIVE EDITION", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("YOUR SPACE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.padding(start = 9.dp))
        AppTab.entries.forEach { item ->
            val active = tab == item
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(if (active) PanelRaised else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(horizontal = 13.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item.symbol, color = if (active) Accent else TextMuted, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(12.dp))
                Text(item.label, color = if (active) TextPrimary else TextMuted, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, Border), shape = RoundedCornerShape(15.dp)) {
            Column(Modifier.padding(14.dp)) {
                Text("THE RULE", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(7.dp))
                Text("Show up. Do the work. Record the proof.", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TopBar(date: LocalDate) {
    Row(
        Modifier.fillMaxWidth().background(Background).padding(horizontal = 28.dp, vertical = 22.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("YOUR TRAINING YEAR", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("2027 · " + date.monthNumber.toString().padStart(2, '0') + "/" + date.dayOfMonth.toString().padStart(2, '0'), color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Surface(color = PanelRaised, shape = CircleShape, border = BorderStroke(1.dp, Border)) {
            Text("BODYWEIGHT · 30 MIN MAX", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp))
        }
    }
}

@Composable
private fun CalendarScreen(
    selectedDate: LocalDate,
    month: Int,
    completedDays: Set<String>,
    onSelectDate: (LocalDate) -> Unit,
    onMonthChange: (Int) -> Unit,
    onGoWorkout: () -> Unit
) {
    Row(Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.weight(1.35f).fillMaxHeight().verticalScroll(rememberScrollState())) {
            Text("YOUR 2027 CALENDAR", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("Consistency, made visible.", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(18.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Panel),
                border = BorderStroke(1.dp, Border),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(19.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(monthName(month), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onMonthChange(month - 1) }, enabled = month > 1) { Text("‹") }
                            OutlinedButton(onClick = { onMonthChange(month + 1) }, enabled = month < 12) { Text("›") }
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    Row(Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(it, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    val first = LocalDate(2027, month, 1)
                    val offset = first.dayOfWeek.ordinal
                    val cells = (0 until 42).map { first.plus(DatePeriod(days = it - offset)) }
                    cells.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { date ->
                                val inMonth = date.monthNumber == month
                                val selected = date == selectedDate
                                val done = date.toString() in completedDays
                                val training = !WorkoutPlan.isRecoveryDay(date)
                                Box(
                                    Modifier.weight(1f).aspectRatio(1f).padding(3.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) Accent else if (done) Color(0xFF2A3D1A) else Color.Transparent)
                                        .clickable(enabled = inMonth) { onSelectDate(date) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            date.dayOfMonth.toString(),
                                            color = if (!inMonth) Color(0xFF485242) else if (selected) Color(0xFF19230E) else TextPrimary,
                                            fontWeight = if (selected || done) FontWeight.Black else FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                        if (inMonth && (training || done)) {
                                            Box(Modifier.size(4.dp).clip(CircleShape).background(if (selected) Color(0xFF19230E) else if (done) Accent else TextMuted))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LegendDot(Accent, "Completed")
                        LegendDot(TextMuted, "Training day")
                    }
                }
            }
        }
        Column(Modifier.weight(.85f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("SELECTED DAY", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text(weekdayName(selectedDate) + ", " + monthName(selectedDate.monthNumber) + " " + selectedDate.dayOfMonth, color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Black)
            val exercises = WorkoutPlan.exercisesFor(selectedDate)
            Card(colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, Border), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(17.dp)) {
                    Text(if (exercises.isEmpty()) "RECOVERY DAY" else "TODAY'S SESSION", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
                    Spacer(Modifier.height(12.dp))
                    if (exercises.isEmpty()) {
                        Text("Rest is part of the plan.", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("No workout scheduled. Let your body recover.", color = TextMuted, fontSize = 12.sp)
                    } else {
                        exercises.forEachIndexed { index, exercise ->
                            ExerciseListItem(index + 1, exercise)
                            if (index != exercises.lastIndex) Spacer(Modifier.height(9.dp))
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = onGoWorkout, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF16210D)), shape = RoundedCornerShape(12.dp)) {
                            Text("OPEN WORKOUT", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        }
                    }
                }
            }
            Text("5 TRAINING DAYS · 2 RECOVERY DAYS", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, color = TextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun ExerciseListItem(number: Int, exercise: Exercise) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(27.dp).clip(RoundedCornerShape(8.dp)).background(PanelRaised), contentAlignment = Alignment.Center) {
            Text(number.toString().padStart(2, '0'), color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(exercise.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(exercise.group.label, color = TextMuted, fontSize = 10.sp)
        }
        Text(exercise.workSeconds.toString() + "s", color = TextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun WorkoutScreen(date: LocalDate, session: WorkoutSessionController, onBackToCalendar: () -> Unit) {
    val state = session.state
    val exercises = WorkoutPlan.exercisesFor(date)
    val current = state.currentExercise
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("WORKOUT MODE", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text(weekdayName(date) + ", " + monthName(date.monthNumber) + " " + date.dayOfMonth, color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Black)
            }
            OutlinedButton(onClick = onBackToCalendar) { Text("‹  Calendar", color = TextMuted) }
        }
        if (exercises.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, Border), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(24.dp)) {
                    Text("Recovery day", color = Accent, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text("No session is scheduled today. Enjoy the recovery.", color = TextMuted)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Card(
                    Modifier.weight(1.2f),
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    border = BorderStroke(1.dp, Border),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(current?.group?.label?.uppercase() ?: "MOVEMENT GUIDE", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                            Text(if (state.phase == SessionPhase.READY) "PREVIEW" else "LIVE DEMO", color = TextMuted, fontSize = 9.sp)
                        }
                        ExerciseFigure(current?.movement ?: exercises.first().movement)
                        Text(current?.name ?: exercises.first().name, color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                        Text(current?.note ?: "Animated movement preview", color = TextMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
                    }
                }
                Card(
                    Modifier.weight(.8f),
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    border = BorderStroke(1.dp, Border),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Text("AUTOMATIC SESSION", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                        Text(
                            when (state.phase) {
                                SessionPhase.READY -> "Ready when you are."
                                SessionPhase.EXERCISE -> "Set " + state.setNumber + " of " + WorkoutPlan.DEFAULT_SETS
                                SessionPhase.REST -> if (state.restMovesToNextExercise) "Next exercise" else "Take your break"
                                SessionPhase.COMPLETE -> "All done."
                            },
                            color = TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                        Surface(shape = CircleShape, color = PanelRaised, border = BorderStroke(8.dp, Border)) {
                            Box(Modifier.size(174.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(formatTime(state.secondsRemaining), color = Accent, fontSize = 47.sp, fontWeight = FontWeight.Black)
                                    Text(if (state.phase == SessionPhase.REST) "REST" else "TIME LEFT", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = Accent,
                            trackColor = PanelRaised
                        )
                        Text((state.progress * 100).toInt().toString() + "% SESSION COMPLETE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        when (state.phase) {
                            SessionPhase.READY -> Button(
                                onClick = { session.start(exercises) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)
                            ) { Text("START SESSION", fontWeight = FontWeight.Black) }
                            SessionPhase.EXERCISE -> if (!state.isRunning) {
                                Button(onClick = session::resume, modifier = Modifier.fillMaxWidth()) { Text("RESUME") }
                            } else {
                                Text("Hands-free set progression", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Sets advance automatically. No completion button.", color = TextMuted, fontSize = 11.sp)
                            }
                            SessionPhase.REST -> {
                                if (!state.isRunning) Button(onClick = session::resume, modifier = Modifier.fillMaxWidth()) { Text("RESUME") }
                                Button(onClick = session::skipBreak, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)) {
                                    Text("SKIP BREAK  →", fontWeight = FontWeight.Black)
                                }
                            }
                            SessionPhase.COMPLETE -> {
                                Text("Today's work is recorded in Progress.", color = TextMuted, fontSize = 11.sp)
                                Button(onClick = { session.reset() }, modifier = Modifier.fillMaxWidth()) { Text("DONE") }
                            }
                        }
                        Text("F11 · FULL SCREEN     ESC · EXIT FULL SCREEN", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                    }
                }
            }
            Text("UP NEXT", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
            val startIndex = if (state.phase == SessionPhase.READY) 0 else state.exerciseIndex
            exercises.drop(startIndex).take(4).forEachIndexed { index, exercise ->
                ExerciseListItem(startIndex + index + 1, exercise)
            }
        }
    }
}

@Composable
private fun ProgressScreen(
    completedDays: Set<String>,
    measurements: String,
    selectedDate: LocalDate,
    achievements: Set<String>,
    onSaveMeasurement: (String) -> Unit,
    onBackup: () -> Unit
) {
    val ordered = completedDays.sorted()
    val count = ordered.size
    val ratio = (count / 261f).coerceIn(0f, 1f)
    val monthKey = selectedDate.year.toString() + "-" + selectedDate.monthNumber.toString().padStart(2, '0')
    val latest = measurements.lineSequence().lastOrNull { it.startsWith(monthKey + "|") }
    val parts = latest?.split('|').orEmpty()
    var weight by remember(monthKey, measurements) { mutableStateOf(parts.getOrNull(1).orEmpty()) }
    var chest by remember(monthKey, measurements) { mutableStateOf(parts.getOrNull(2).orEmpty()) }
    var waist by remember(monthKey, measurements) { mutableStateOf(parts.getOrNull(3).orEmpty()) }
    var arms by remember(monthKey, measurements) { mutableStateOf(parts.getOrNull(4).orEmpty()) }
    var thighs by remember(monthKey, measurements) { mutableStateOf(parts.getOrNull(5).orEmpty()) }
    var calves by remember(monthKey, measurements) { mutableStateOf(parts.getOrNull(6).orEmpty()) }

    Column(Modifier.fillMaxSize().padding(28.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(17.dp)) {
        Text("PROGRESS", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("Proof of consistency.", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Black)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard("COMPLETED SESSIONS", count.toString(), Modifier.weight(1f))
            StatCard("YEARLY TARGET", "261", Modifier.weight(1f))
            StatCard("REMAINING", (261 - count).coerceAtLeast(0).toString(), Modifier.weight(1f))
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, Border), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(20.dp)) {
                Text("2027 TRAINING GOAL", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(10.dp))
                Text((ratio * 100).toInt().toString() + "%", color = TextPrimary, fontSize = 40.sp, fontWeight = FontWeight.Black)
                LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape), color = Accent, trackColor = PanelRaised)
                Spacer(Modifier.height(8.dp))
                Text("Five scheduled training days each week, with two recovery days.", color = TextMuted, fontSize = 12.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, Border), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MONTHLY MEASUREMENTS", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                Text(monthKey + " · Record your monthly check-in", color = TextMuted, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MeasureField("Weight kg", weight, { weight = it }, Modifier.weight(1f))
                    MeasureField("Chest cm", chest, { chest = it }, Modifier.weight(1f))
                    MeasureField("Waist cm", waist, { waist = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MeasureField("Arms cm", arms, { arms = it }, Modifier.weight(1f))
                    MeasureField("Thighs cm", thighs, { thighs = it }, Modifier.weight(1f))
                    MeasureField("Calves cm", calves, { calves = it }, Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        val row = listOf(monthKey, weight, chest, waist, arms, thighs, calves).joinToString("|")
                        val prior = measurements.lineSequence().filter { it.isNotBlank() && !it.startsWith(monthKey + "|") }.toList()
                        onSaveMeasurement((prior + row).joinToString("\n"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)
                ) { Text("SAVE MONTHLY CHECK-IN", fontWeight = FontWeight.Black) }

                val history = measurements.lineSequence().filter { it.isNotBlank() }.toList().takeLast(6).reversed()
                if (history.isNotEmpty()) {
                    Text("RECENT CHECK-INS", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    history.forEach { line ->
                        val fields = line.split('|')
                        Text(
                            fields.getOrNull(0).orEmpty() + "   ·   Weight " +
                                fields.getOrNull(1).orEmpty().ifBlank { "—" } + " kg   ·   Waist " +
                                fields.getOrNull(3).orEmpty().ifBlank { "—" } + " cm",
                            color = TextMuted, fontSize = 10.sp
                        )
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, Border), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ACHIEVEMENTS", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                listOf(
                    Triple("first", "First Session", 1),
                    Triple("seven", "Seven Sessions", 7),
                    Triple("thirty", "Thirty Sessions", 30),
                    Triple("hundred", "Century Club", 100),
                    Triple("year", "Project 365 Finisher", 261)
                ).forEach { item ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(item.second, color = if (item.first in achievements) TextPrimary else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(if (item.first in achievements) "UNLOCKED" else item.third.toString() + " completed sessions", color = TextMuted, fontSize = 9.sp)
                        }
                        Text(if (item.first in achievements) "✦" else "◇", color = if (item.first in achievements) Accent else TextMuted, fontSize = 20.sp)
                    }
                }
            }
        }

        Button(onClick = onBackup, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)) {
            Text("EMAIL / SHARE BACKUP", fontWeight = FontWeight.Black)
        }

        Text("RECENT COMPLETIONS", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
        if (ordered.isEmpty()) Text("Your completed sessions will appear here.", color = TextMuted, fontSize = 13.sp)
        else ordered.takeLast(12).reversed().forEach { Text("✓   " + it, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun MeasureField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
        label = { Text(label, fontSize = 9.sp) },
        singleLine = true,
        modifier = modifier,
        textStyle = MaterialTheme.typography.bodySmall,
        shape = RoundedCornerShape(11.dp)
    )
}

private fun makeBackupJson(completed: Set<String>, measurements: String, achievements: Set<String>): String {
    fun quote(value: String): String = "\"" + value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n") + "\""
    val dates = completed.sorted().joinToString(",") { quote(it) }
    val rows = measurements.lineSequence().filter { it.isNotBlank() }.joinToString(",") { quote(it) }
    val awards = achievements.sorted().joinToString(",") { quote(it) }
    return "{\"app\":\"PROJECT 365\",\"version\":\"3.1.0\",\"completedDates\":[" +
        dates + "],\"measurements\":[" + rows + "],\"achievements\":[" + awards + "]}"
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, Border), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(17.dp)) {
            Text(label, color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
            Text(value, color = Accent, fontSize = 30.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun SettingsScreen(
    musicEnabled: Boolean,
    onMusicEnabled: (Boolean) -> Unit,
    musicVolume: Float,
    onMusicVolume: (Float) -> Unit,
    coachEnabled: Boolean,
    onCoachEnabled: (Boolean) -> Unit,
    coachVolume: Float,
    onCoachVolume: (Float) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(28.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(17.dp)) {
        Text("SETTINGS", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("Keep it simple.", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Black)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, Border), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("WORKOUT SOUNDTRACK & COACH", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Motivational music", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Original instrumental loop during an active session.", color = TextMuted, fontSize = 10.sp)
                    }
                    Switch(checked = musicEnabled, onCheckedChange = onMusicEnabled)
                }
                Text("Music volume " + (musicVolume * 100).toInt().toString() + "%", color = TextMuted, fontSize = 10.sp)
                Slider(value = musicVolume, onValueChange = onMusicVolume, valueRange = 0f..0.30f)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Friendly coach cues", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Short English prompts only at exercise and rest transitions.", color = TextMuted, fontSize = 10.sp)
                    }
                    Switch(checked = coachEnabled, onCheckedChange = onCoachEnabled)
                }
                Text("Coach volume " + (coachVolume * 100).toInt().toString() + "%", color = TextMuted, fontSize = 10.sp)
                Slider(value = coachVolume, onValueChange = onCoachVolume, valueRange = 0f..1f)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { WorkoutAudio.playServiceBell() }, modifier = Modifier.weight(1f)) { Text("TEST SERVICE BELL") }
                    Button(onClick = { WorkoutAudio.speak("Good to have you here. Let's get to work.", coachVolume, .92f) }, modifier = Modifier.weight(1f), enabled = coachEnabled) { Text("PREVIEW COACH") }
                }
                Text("The voice uses the best available English voice on this device. Music and prompts pause when the app loses focus.", color = TextMuted, fontSize = 10.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), border = BorderStroke(1.dp, Border), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("WORKOUT BEHAVIOR", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
                SettingLine("Default sets", "2 sets per exercise")
                SettingLine("Work interval", "40 seconds")
                SettingLine("Recovery interval", "20 seconds")
                SettingLine("Session limit", "30 minutes maximum")
                SettingLine("Exercise progression", "Automatic")
                SettingLine("Manual workout action", "Skip break only")
                SettingLine("Window behavior", "Pause when the app loses focus")
                SettingLine("Storage", "Saved locally on this device")
                SettingLine("Backup", "Email or share from Progress")
            }
        }
        Text("PROJECT 365 · NATIVE EDITION · 3.1.0", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun SettingLine(title: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = TextMuted, fontSize = 11.sp)
    }
}

private fun monthName(month: Int): String = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)[month - 1]

private fun weekdayName(date: LocalDate): String = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)[date.dayOfWeek.ordinal]

private fun formatTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return (safe / 60).toString().padStart(2, '0') + ":" + (safe % 60).toString().padStart(2, '0')
}
