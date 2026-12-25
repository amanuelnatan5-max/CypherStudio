package com.project365

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import com.project365.data.AppSettings
import com.project365.data.DayPlan
import com.project365.data.Exercise
import com.project365.data.WorkoutPlan
import com.project365.ui.AnimatedExercise
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate

private val Bg = Color(0xFF090D09)
private val Side = Color(0xFF0E140D)
private val Panel = Color(0xFF151D13)
private val Panel2 = Color(0xFF1B2517)
private val Border = Color(0xFF2C3825)
private val Accent = Color(0xFFB9E65A)
private val AccentDim = Color(0xFF27351B)
private val TextMain = Color(0xFFE8EDDF)
private val TextMuted = Color(0xFF98A58D)
private val Amber = Color(0xFFE7B66C)

private enum class Page { CALENDAR, WORKOUT, PROGRESS, SETTINGS }
private enum class Phase { WORK, REST, DONE }

private data class Session(
    val date: LocalDate,
    val exercises: List<Exercise>,
    val index: Int,
    val setNumber: Int,
    val phase: Phase,
    val remaining: Int,
    val sets: Int,
    val restSeconds: Int,
    val restMovesToNext: Boolean = false
) {
    val current: Exercise get() = exercises[index]
}

@Composable
fun Project365App(isWindowFocused: Boolean, modifier: Modifier = Modifier) {
    var page by remember { mutableStateOf(Page.CALENDAR) }
    var selectedDate by remember { mutableStateOf(LocalDate(2027, 1, 1)) }
    var month by remember { mutableIntStateOf(1) }
    var settings by remember { mutableStateOf(AppSettings.decode(PlatformStore.read("settings"))) }
    val completed = remember { mutableStateListOf<String>().apply {
        addAll(PlatformStore.read("completed").split(",").filter { it.isNotBlank() }.distinct())
    } }
    val exerciseHistory = remember { mutableStateListOf<String>().apply {
        addAll(PlatformStore.read("exercise_history").split("~").filter { it.isNotBlank() })
    } }
    var session by remember { mutableStateOf<Session?>(null) }
    var measurements by remember { mutableStateOf(PlatformStore.read("measurements")) }
    var backupEmail by remember { mutableStateOf(PlatformStore.read("backup_email")) }
    var achievement by remember { mutableStateOf("") }
    var showAchievement by remember { mutableStateOf(false) }
    var savedSession by remember { mutableStateOf("") }

    fun saveSettings(next: AppSettings) {
        settings = next
        PlatformStore.write("settings", next.encode())
    }
    fun startWorkout(date: LocalDate) {
        val plan = WorkoutPlan.forDate(date)
        if (plan.isRecovery || plan.exercises.isEmpty()) return
        selectedDate = date
        session = Session(date, plan.exercises, 0, 1, Phase.WORK,
            plan.exercises.first().durationSeconds, settings.setsPerExercise, settings.restSeconds)
        page = Page.WORKOUT
    }
    fun advance(current: Session): Session = when (current.phase) {
        Phase.WORK -> when {
            current.setNumber < current.sets ->
                current.copy(phase=Phase.REST, remaining=current.restSeconds, restMovesToNext=false)
            current.index < current.exercises.lastIndex ->
                current.copy(phase=Phase.REST, remaining=current.restSeconds, restMovesToNext=true)
            else -> current.copy(phase=Phase.DONE, remaining=0)
        }
        Phase.REST -> if (current.restMovesToNext) {
            val nextIndex = current.index + 1
            current.copy(index=nextIndex, setNumber=1, phase=Phase.WORK,
                remaining=current.exercises[nextIndex].durationSeconds, restMovesToNext=false)
        } else {
            current.copy(setNumber=current.setNumber+1, phase=Phase.WORK,
                remaining=current.current.durationSeconds, restMovesToNext=false)
        }
        Phase.DONE -> current
    }

    LaunchedEffect(session?.phase, session?.index, session?.setNumber, session?.remaining, isWindowFocused, page) {
        val current = session ?: return@LaunchedEffect
        if (current.phase == Phase.DONE || !isWindowFocused || page != Page.WORKOUT) return@LaunchedEffect
        delay(1000)
        if (session == current) {
            if (current.remaining > 1) {
                session = current.copy(remaining=current.remaining-1)
            } else {
                val next = advance(current)
                session = next
                if (settings.soundEnabled) PlatformAudio.serviceBell()
                if (next.phase == Phase.DONE && savedSession != next.date.toString()) {
                    val key = next.date.toString()
                    if (!completed.contains(key)) completed.add(key)
                    PlatformStore.write("completed", completed.distinct().joinToString(","))
                    val rows = next.exercises.map { exercise ->
                        key + " · " + exercise.name + " · " + next.sets + " timed sets × " +
                            exercise.durationSeconds + "s · target " + exercise.target
                    }
                    exerciseHistory.addAll(rows)
                    if (exerciseHistory.size > 1200) {
                        repeat(exerciseHistory.size - 1200) { exerciseHistory.removeAt(0) }
                    }
                    PlatformStore.write("exercise_history", exerciseHistory.joinToString("~"))
                    savedSession = key
                    val title = when (completed.size) {
                        1 -> "First session"
                        7 -> "Seven sessions"
                        30 -> "30 sessions"
                        100 -> "Century club"
                        261 -> "PROJECT 365 finisher"
                        else -> ""
                    }
                    if (title.isNotBlank()) {
                        achievement = title
                        showAchievement = true
                    }
                }
            }
        }
    }

    LaunchedEffect(session?.phase, session?.index, session?.setNumber, settings.coachEnabled, isWindowFocused, page) {
        val current = session ?: return@LaunchedEffect
        if (!settings.coachEnabled || !isWindowFocused || page != Page.WORKOUT || current.phase == Phase.DONE) return@LaunchedEffect
        val line = when (current.phase) {
            Phase.WORK -> if (current.index == 0 && current.setNumber == 1)
                "Alright, let's get into it. One set at a time."
            else if (current.setNumber == 1) "Next up, " + current.current.name + ". Keep that rhythm."
            else "Good work. Set " + current.setNumber + ". Stay steady."
            Phase.REST -> if (current.restMovesToNext)
                "Nice work. Breathe, reset, and get ready for the next movement."
            else "Set complete. Take your rest. No rush."
            Phase.DONE -> ""
        }
        if (line.isNotBlank()) PlatformAudio.speak(line, settings.coachVolume)
    }

    LaunchedEffect(session != null, settings.musicEnabled, isWindowFocused, page) {
        val play = session != null && session?.phase != Phase.DONE &&
            settings.musicEnabled && isWindowFocused && page == Page.WORKOUT
        if (play) PlatformAudio.startMusic(settings.musicVolume) else PlatformAudio.stopMusic()
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background=Bg, surface=Panel, primary=Accent, onPrimary=Bg,
        onBackground=TextMain, onSurface=TextMain, secondary=TextMuted
    )) {
        Row(modifier.fillMaxSize().background(Bg)) {
            Sidebar(page, { next ->
                page = next
                if (next != Page.WORKOUT) PlatformAudio.stopMusic()
            }, completed.size)
            Column(Modifier.fillMaxSize().padding(horizontal=26.dp, vertical=21.dp)) {
                Header(page)
                Spacer(Modifier.height(18.dp))
                when (page) {
                    Page.CALENDAR -> CalendarPage(
                        month, selectedDate, completed,
                        { month = it.coerceIn(1, 12) },
                        { selectedDate = it },
                        { startWorkout(selectedDate) }
                    )
                    Page.WORKOUT -> WorkoutPage(
                        selectedDate, session, settings, isWindowFocused,
                        { startWorkout(selectedDate) },
                        {
                            val current = session
                            if (current != null && current.phase == Phase.REST) {
                                session = advance(current)
                                if (settings.soundEnabled) PlatformAudio.serviceBell()
                            }
                        },
                        { page = Page.CALENDAR; PlatformAudio.stopMusic() },
                        { startWorkout(selectedDate) }
                    )
                    Page.PROGRESS -> ProgressPage(
                        completed.size, completed.toList(), exerciseHistory.toList(), measurements,
                        {
                            measurements = it
                            PlatformStore.write("measurements", it)
                        }
                    )
                    Page.SETTINGS -> SettingsPage(
                        settings, ::saveSettings, backupEmail,
                        {
                            backupEmail = it
                            PlatformStore.write("backup_email", it)
                        },
                        {
                            val backup = "PROJECT 365 BACKUP\nVersion=3.0.0\nCompleted=" +
                                completed.joinToString(",") + "\nSettings=" + settings.encode() +
                                "\nMeasurements=" + measurements + "\nExerciseHistory=" +
                                exerciseHistory.joinToString("\n")
                            if (backupEmail.isBlank()) PlatformAudio.copyText(backup)
                            else PlatformAudio.composeEmail(backupEmail, "PROJECT 365 progress backup", backup)
                        }
                    )
                }
            }
        }
        AnimatedVisibility(
            visible=showAchievement,
            enter=fadeIn() + scaleIn(initialScale=.86f),
            exit=fadeOut(),
            modifier=Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize().background(Color(0xD9000000)).clickable { showAchievement=false }, contentAlignment=Alignment.Center) {
                Column(
                    Modifier.widthIn(max=450.dp).clip(RoundedCornerShape(25.dp))
                        .background(Panel2).border(1.dp, Accent.copy(alpha=.5f), RoundedCornerShape(25.dp))
                        .padding(34.dp),
                    horizontalAlignment=Alignment.CenterHorizontally
                ) {
                    Text("✦", fontSize=54.sp, color=Accent)
                    Text("ACHIEVEMENT UNLOCKED", color=Accent, fontSize=10.sp, fontWeight=FontWeight.ExtraBold, letterSpacing=2.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(achievement, color=TextMain, fontSize=30.sp, fontWeight=FontWeight.Black)
                    Text("Another session in the bank. Keep building.", color=TextMuted, textAlign=TextAlign.Center)
                    Spacer(Modifier.height(22.dp))
                    PrimaryButton("LET'S GO", { showAchievement=false }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Sidebar(page: Page, onNavigate: (Page)->Unit, completedCount: Int) {
    Column(Modifier.width(218.dp).fillMaxHeight().background(Side).padding(18.dp), verticalArrangement=Arrangement.SpaceBetween) {
        Column {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Accent), contentAlignment=Alignment.Center) {
                    Text("365", color=Bg, fontWeight=FontWeight.Black, fontSize=15.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("PROJECT", color=TextMain, fontWeight=FontWeight.Black, fontSize=15.sp, letterSpacing=1.2.sp)
                    Text("NATIVE EDITION", color=TextMuted, fontSize=8.sp, letterSpacing=1.3.sp)
                }
            }
            Spacer(Modifier.height(40.dp))
            Text("YOUR SPACE", color=TextMuted, fontSize=9.sp, letterSpacing=2.sp, fontWeight=FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            NavItem("▦","Calendar",Page.CALENDAR,page,onNavigate)
            NavItem("◉","Workout",Page.WORKOUT,page,onNavigate)
            NavItem("↗","Progress",Page.PROGRESS,page,onNavigate)
            NavItem("⚙","Settings",Page.SETTINGS,page,onNavigate)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Panel).padding(14.dp)) {
            Text("2027 COMMITMENT", color=TextMuted, fontSize=9.sp, letterSpacing=1.4.sp, fontWeight=FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment=Alignment.Bottom) {
                Text(completedCount.toString(), color=Accent, fontSize=30.sp, fontWeight=FontWeight.Black)
                Text(" / 261 sessions", color=TextMuted, fontSize=10.sp, modifier=Modifier.padding(bottom=5.dp,start=5.dp))
            }
            LinearProgressIndicator(
                progress={ (completedCount/261f).coerceIn(0f,1f) },
                modifier=Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color=Accent, trackColor=Border
            )
            Spacer(Modifier.height(8.dp))
            Text("Consistency over perfection.", color=TextMuted, fontSize=9.sp)
        }
    }
}

@Composable
private fun NavItem(icon:String,label:String,item:Page,selected:Page,onClick:(Page)->Unit) {
    val active = selected == item
    Row(
        Modifier.fillMaxWidth().padding(vertical=4.dp).clip(RoundedCornerShape(12.dp))
            .background(if(active) AccentDim else Color.Transparent)
            .clickable { onClick(item) }.padding(horizontal=13.dp, vertical=13.dp),
        verticalAlignment=Alignment.CenterVertically
    ) {
        Text(icon, color=if(active) Accent else TextMuted, fontSize=17.sp)
        Spacer(Modifier.width(12.dp))
        Text(label, color=if(active) TextMain else TextMuted, fontWeight=if(active) FontWeight.Bold else FontWeight.Medium, fontSize=13.sp)
        Spacer(Modifier.weight(1f))
        if(active) Box(Modifier.width(4.dp).height(20.dp).clip(CircleShape).background(Accent))
    }
}

@Composable
private fun Header(page:Page) {
    val title = when(page) {
        Page.CALENDAR -> "Your training year"
        Page.WORKOUT -> "Workout"
        Page.PROGRESS -> "Your progress"
        Page.SETTINGS -> "Settings"
    }
    val subtitle = when(page) {
        Page.CALENDAR -> "A clear view of every training and recovery day."
        Page.WORKOUT -> "Move with the timer. The app handles the sets."
        Page.PROGRESS -> "Track what you actually complete."
        Page.SETTINGS -> "Make the experience work the way you train."
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
        Column {
            Text(title, color=TextMain, fontSize=27.sp, fontWeight=FontWeight.Black, letterSpacing=(-.7).sp)
            Text(subtitle, color=TextMuted, fontSize=11.sp)
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Accent))
            Spacer(Modifier.width(7.dp))
            Text("2027 TRAINING SYSTEM", color=TextMuted, fontSize=9.sp, letterSpacing=1.2.sp, fontWeight=FontWeight.Bold)
        }
    }
}

@Composable
private fun CalendarPage(
    month:Int,
    selectedDate:LocalDate,
    completed:List<String>,
    onMonthChange:(Int)->Unit,
    onSelect:(LocalDate)->Unit,
    onStart:()->Unit
) {
    val first = LocalDate(2027,month,1)
    val days = WorkoutPlan.daysInMonth(month)
    val cells = buildList<Int?> {
        repeat(first.dayOfWeek.ordinal) { add(null) }
        repeat(days) { add(it+1) }
        while(size%7!=0) add(null)
    }
    val plan = WorkoutPlan.forDate(selectedDate)
    Row(Modifier.fillMaxSize(), horizontalArrangement=Arrangement.spacedBy(17.dp)) {
        Column(Modifier.weight(1.55f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                Text(WorkoutPlan.monthName(month),color=TextMain,fontWeight=FontWeight.Bold,fontSize=19.sp)
                Row {
                    TextButton(onClick={onMonthChange(month-1)},enabled=month>1){Text("‹",color=TextMain,fontSize=22.sp)}
                    TextButton(onClick={onMonthChange(month+1)},enabled=month<12){Text("›",color=TextMain,fontSize=22.sp)}
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical=6.dp)) {
                listOf("MON","TUE","WED","THU","FRI","SAT","SUN").forEach {
                    Text(it,Modifier.weight(1f),color=TextMuted,textAlign=TextAlign.Center,fontSize=9.sp,fontWeight=FontWeight.Bold)
                }
            }
            Column(Modifier.fillMaxWidth().weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        week.forEach { day ->
                            if(day==null) Box(Modifier.weight(1f).fillMaxHeight())
                            else {
                                val date=LocalDate(2027,month,day)
                                val dayPlan=WorkoutPlan.forDate(date)
                                val done=completed.contains(date.toString())
                                val chosen=selectedDate==date
                                Column(
                                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(11.dp))
                                        .background(if(chosen) AccentDim else Panel)
                                        .border(if(chosen) 1.dp else .6.dp,if(chosen) Accent.copy(alpha=.8f) else Border,RoundedCornerShape(11.dp))
                                        .clickable { onSelect(date) }.padding(7.dp),
                                    verticalArrangement=Arrangement.SpaceBetween
                                ) {
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                        Text(day.toString(),color=if(chosen) Accent else TextMain,fontWeight=FontWeight.Bold,fontSize=13.sp)
                                        if(done) Text("✓",color=Accent,fontWeight=FontWeight.Black,fontSize=13.sp)
                                    }
                                    Text(
                                        if(done) "DONE" else if(dayPlan.isRecovery) "REST" else dayPlan.title.substringBefore(" + ").uppercase(),
                                        color=if(done) Accent else if(dayPlan.isRecovery) TextMuted else Color(0xFFB9C9A9),
                                        fontSize=7.sp,lineHeight=9.sp,maxLines=2,overflow=TextOverflow.Ellipsis
                                    )
                                    Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(if(done) Accent else if(dayPlan.isRecovery) Border else Color(0xFF58733A)))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
                LegendDot(Accent,"Completed")
                LegendDot(Color(0xFF58733A),"Training")
                LegendDot(Border,"Recovery")
            }
        }
        Column(Modifier.weight(.8f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(Panel).padding(19.dp)) {
            Text("SELECTED DAY",color=Accent,fontSize=9.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.8.sp)
            Spacer(Modifier.height(12.dp))
            Text(selectedDate.dayOfMonth.toString().padStart(2,'0'),color=TextMain,fontSize=42.sp,fontWeight=FontWeight.Black)
            Text(WorkoutPlan.monthName(month)+" "+selectedDate.year,color=TextMuted,fontSize=12.sp)
            Spacer(Modifier.height(18.dp))
            Text(plan.title,color=TextMain,fontSize=20.sp,fontWeight=FontWeight.Bold,lineHeight=24.sp)
            Spacer(Modifier.height(7.dp))
            Text(plan.subtitle,color=TextMuted,fontSize=11.sp,lineHeight=17.sp)
            Spacer(Modifier.height(16.dp))
            if(plan.isRecovery) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AccentDim).padding(13.dp)) {
                    Text("Recovery is part of the plan. Let your body adapt.",color=TextMain,fontSize=11.sp,lineHeight=17.sp)
                }
            } else {
                Text(plan.exercises.size.toString()+" movements · 2–3 sets · Under 30 min",color=Accent,fontSize=10.sp,fontWeight=FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    items(plan.exercises.size) { i ->
                        val e=plan.exercises[i]
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Box(Modifier.size(25.dp).clip(RoundedCornerShape(8.dp)).background(Panel2),contentAlignment=Alignment.Center) {
                                Text((i+1).toString(),color=Accent,fontSize=9.sp,fontWeight=FontWeight.Bold)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(e.name,color=TextMain,fontSize=10.sp,fontWeight=FontWeight.SemiBold)
                                Text(e.focus+" · "+e.target,color=TextMuted,fontSize=8.sp)
                            }
                        }
                    }
                }
                PrimaryButton("OPEN WORKOUT  →",onStart,Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun LegendDot(color:Color,label:String) {
    Row(verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label,color=TextMuted,fontSize=9.sp)
    }
}

@Composable
private fun WorkoutPage(
    selectedDate:LocalDate,
    session:Session?,
    settings:AppSettings,
    windowFocused:Boolean,
    onStart:()->Unit,
    onSkipBreak:()->Unit,
    onBack:()->Unit,
    onRestart:()->Unit
) {
    if(session==null || session.phase==Phase.DONE) {
        val plan=WorkoutPlan.forDate(selectedDate)
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(Panel).padding(23.dp)) {
            Text(if(session?.phase==Phase.DONE) "SESSION COMPLETE" else "READY WHEN YOU ARE",color=Accent,fontSize=10.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=2.sp)
            Spacer(Modifier.height(12.dp))
            Text(if(session?.phase==Phase.DONE) "You showed up." else plan.title,color=TextMain,fontSize=30.sp,fontWeight=FontWeight.Black)
            Text(if(session?.phase==Phase.DONE) "Another day of proof. Your progress has been saved." else plan.subtitle,color=TextMuted,fontSize=12.sp)
            Spacer(Modifier.height(20.dp))
            if(plan.isRecovery) {
                Text("Today is scheduled for recovery. No workout is required.",color=TextMain,fontSize=14.sp)
            } else {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(20.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("TODAY'S MOVEMENTS",color=Accent,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(Modifier.heightIn(max=450.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                            items(plan.exercises.size) { i ->
                                val e=plan.exercises[i]
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Box(Modifier.size(33.dp).clip(RoundedCornerShape(10.dp)).background(Panel2),contentAlignment=Alignment.Center) {
                                        Text((i+1).toString().padStart(2,'0'),color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(e.name,color=TextMain,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
                                        Text(e.focus+" · "+e.target,color=TextMuted,fontSize=9.sp)
                                    }
                                }
                            }
                        }
                    }
                    Column(Modifier.weight(.8f).clip(RoundedCornerShape(16.dp)).background(Panel2).padding(18.dp)) {
                        Text("SESSION SETTINGS",color=Accent,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp)
                        Spacer(Modifier.height(14.dp))
                        Text(settings.setsPerExercise.toString()+" sets per movement",color=TextMain,fontSize=15.sp,fontWeight=FontWeight.Bold)
                        Text(settings.restSeconds.toString()+"s rest between sets",color=TextMuted,fontSize=10.sp)
                        Spacer(Modifier.height(15.dp))
                        Text("Automatic timing",color=TextMain,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
                        Text("Sets and rest periods advance on their own. You only need to skip a break when you're ready.",color=TextMuted,fontSize=10.sp,lineHeight=16.sp)
                        Spacer(Modifier.height(18.dp))
                        PrimaryButton(if(session?.phase==Phase.DONE) "REPEAT SESSION" else "START WORKOUT  →",if(session?.phase==Phase.DONE) onRestart else onStart,Modifier.fillMaxWidth())
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(onClick=onBack){Text("Back to calendar")}
        }
    } else {
        val exercise=session.current
        val progress=if(session.phase==Phase.WORK) 1f-session.remaining.toFloat()/exercise.durationSeconds else 1f-session.remaining.toFloat()/session.restSeconds
        Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(17.dp)) {
            Column(Modifier.weight(1.3f).fillMaxHeight()) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Column {
                        Text("LIVE SESSION · "+(session.index+1)+" / "+session.exercises.size,color=Accent,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.4.sp)
                        Text(exercise.name,color=TextMain,fontSize=24.sp,fontWeight=FontWeight.Black)
                    }
                    OutlinedButton(onClick=onBack){Text("← Calendar",color=TextMuted,fontSize=10.sp)}
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Panel2),contentAlignment=Alignment.Center) {
                    AnimatedExercise(exercise.motion,settings.reduceMotion,Modifier.fillMaxSize().padding(10.dp))
                    Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                        Text("ANIMATED MOVEMENT GUIDE",color=Accent,fontSize=9.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.5.sp)
                        Text(exercise.focus+" · "+exercise.target,color=TextMuted,fontSize=10.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(exercise.cue,color=TextMuted,fontSize=11.sp)
            }
            Column(Modifier.width(310.dp).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(Panel).padding(21.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text(if(session.phase==Phase.WORK) "WORK SET" else "RECOVERY",color=Accent,fontSize=9.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.4.sp)
                    Text(if(windowFocused) "● ACTIVE" else "Ⅱ PAUSED",color=if(windowFocused) Accent else Amber,fontSize=9.sp,fontWeight=FontWeight.Bold)
                }
                Spacer(Modifier.height(13.dp))
                Text(if(session.phase==Phase.WORK) "Set "+session.setNumber+" of "+session.sets else if(session.restMovesToNext) "Breathe & reset" else "Take your break",color=TextMain,fontSize=18.sp,fontWeight=FontWeight.Bold)
                Spacer(Modifier.height(20.dp))
                Box(contentAlignment=Alignment.Center,modifier=Modifier.size(210.dp)) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke=13.dp.toPx()
                        drawArc(Border,-90f,360f,false,style=Stroke(stroke))
                        drawArc(Accent,-90f,progress.coerceIn(0f,1f)*360f,false,style=Stroke(stroke,cap=StrokeCap.Round))
                    }
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Text(formatTime(session.remaining),color=Accent,fontSize=55.sp,fontWeight=FontWeight.Black,letterSpacing=(-2).sp)
                        Text(if(session.phase==Phase.WORK) "TIME REMAINING" else "RECOVER",color=TextMuted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.4.sp)
                    }
                }
                Spacer(Modifier.height(17.dp))
                LinearProgressIndicator(progress={progress.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),color=Accent,trackColor=Border)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text("SESSION",color=TextMuted,fontSize=9.sp)
                    Text((session.index+1).toString()+" of "+session.exercises.size,color=TextMain,fontSize=10.sp,fontWeight=FontWeight.Bold)
                }
                Spacer(Modifier.height(7.dp))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    repeat(session.exercises.size) { i ->
                        Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if(i<session.index) Accent else if(i==session.index) Accent.copy(alpha=.6f) else Border))
                    }
                }
                Spacer(Modifier.weight(1f))
                if(session.phase==Phase.REST) {
                    PrimaryButton("SKIP BREAK  →",onSkipBreak,Modifier.fillMaxWidth())
                    Spacer(Modifier.height(7.dp))
                    Text("Only manual workout control",color=TextMuted,fontSize=9.sp)
                } else {
                    Text("HANDS-FREE SET",color=Accent,fontSize=10.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.5.sp)
                    Text("No tapping needed. The next set starts automatically.",color=TextMuted,fontSize=9.sp,textAlign=TextAlign.Center,lineHeight=14.sp)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick=onBack,modifier=Modifier.fillMaxWidth()){Text("Go to another tab",color=TextMuted,fontSize=10.sp)}
            }
        }
    }
}

private fun formatTime(seconds:Int):String = (seconds/60).toString().padStart(2,'0') + ":" + (seconds%60).toString().padStart(2,'0')

@Composable
private fun ProgressPage(
    completedCount:Int,
    dates:List<String>,
    exerciseHistory:List<String>,
    measurements:String,
    onMeasurementsChange:(String)->Unit
) {
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(15.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(13.dp)) {
            StatCard("COMPLETED SESSIONS",completedCount.toString(),"of 261 scheduled",Modifier.weight(1f))
            StatCard("YEAR COMPLETION",(completedCount/261f*100).toInt().toString()+"%","Training consistency",Modifier.weight(1f))
            StatCard("NEXT MILESTONE",when { completedCount<7 -> (7-completedCount).toString()+" sessions"; completedCount<30 -> (30-completedCount).toString()+" sessions"; completedCount<100 -> (100-completedCount).toString()+" sessions"; else -> "Keep building" },"7 · 30 · 100 · 261",Modifier.weight(1f))
        }
        Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(13.dp)) {
            Column(Modifier.weight(.82f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Panel).padding(15.dp)) {
                Text("COMPLETED DAYS",color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.4.sp)
                Spacer(Modifier.height(10.dp))
                if(dates.isEmpty()) Text("Completed sessions will appear here.",color=TextMuted,fontSize=11.sp,lineHeight=17.sp)
                else LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    val recent=dates.sortedDescending().take(50)
                    items(recent.size) { i ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Panel2).padding(9.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                            Text(recent[i],color=TextMain,fontSize=10.sp)
                            Text("✓",color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold)
                        }
                    }
                }
            }
            Column(Modifier.weight(1.25f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Panel).padding(15.dp)) {
                Text("EXERCISE PERFORMANCE LOG",color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.3.sp)
                Text("Automatically recorded from completed timed sets.",color=TextMuted,fontSize=9.sp)
                Spacer(Modifier.height(10.dp))
                if(exerciseHistory.isEmpty()) Text("Finish a workout to start your exercise history.",color=TextMuted,fontSize=11.sp,lineHeight=17.sp)
                else LazyColumn(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    val recent=exerciseHistory.asReversed().take(100)
                    items(recent.size) { i ->
                        Text(recent[i],Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Panel2).padding(9.dp),color=TextMain,fontSize=9.sp,lineHeight=13.sp)
                    }
                }
            }
            Column(Modifier.weight(.9f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Panel).padding(15.dp)) {
                Text("MONTHLY MEASUREMENTS",color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.3.sp)
                Text("Record changes when you choose. No nutrition module.",color=TextMuted,fontSize=9.sp,lineHeight=13.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value=measurements,onValueChange=onMeasurementsChange,
                    modifier=Modifier.fillMaxWidth().weight(1f),
                    placeholder={Text("Date: …\nWeight: …\nCalves: …\nUpper leg: …\nForearms: …\nArms: …\nWaist: …",color=TextMuted,fontSize=10.sp)},
                    minLines=7,
                    colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Accent,unfocusedBorderColor=Border,focusedTextColor=TextMain,unfocusedTextColor=TextMain)
                )
                Text("Saved automatically on this device.",color=TextMuted,fontSize=9.sp)
            }
        }
    }
}

@Composable
private fun StatCard(label:String,value:String,note:String,modifier:Modifier=Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Panel).padding(17.dp)) {
        Text(label,color=TextMuted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.1.sp)
        Spacer(Modifier.height(9.dp))
        Text(value,color=Accent,fontSize=28.sp,fontWeight=FontWeight.Black)
        Text(note,color=TextMuted,fontSize=9.sp)
    }
}

@Composable
private fun SettingsPage(
    settings:AppSettings,
    onChange:(AppSettings)->Unit,
    backupEmail:String,
    onBackupEmail:(String)->Unit,
    onBackup:()->Unit
) {
    Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(15.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Panel).padding(19.dp)) {
            Text("WORKOUT BEHAVIOUR",color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
            Spacer(Modifier.height(12.dp))
            Text("Sets per exercise",color=TextMain,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
            Text("Two by default. Increase to three as your capacity grows.",color=TextMuted,fontSize=10.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                ChoiceButton("2 SETS",settings.setsPerExercise==2){onChange(settings.copy(setsPerExercise=2))}
                ChoiceButton("3 SETS",settings.setsPerExercise==3){onChange(settings.copy(setsPerExercise=3))}
            }
            Spacer(Modifier.height(15.dp))
            Text("Rest interval · "+settings.restSeconds+" seconds",color=TextMain,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
            Slider(value=settings.restSeconds.toFloat(),onValueChange={onChange(settings.copy(restSeconds=it.toInt().coerceIn(10,60)))},valueRange=10f..60f,steps=9)
            SettingSwitch("Service bell sounds","A bell at completed sets and transitions.",settings.soundEnabled){onChange(settings.copy(soundEnabled=it))}
            SettingSwitch("Motivational music","Original instrumental track during active workouts.",settings.musicEnabled){onChange(settings.copy(musicEnabled=it))}
            SettingSwitch("Male-style coach cues","Short, friendly prompts using an installed English voice.",settings.coachEnabled){onChange(settings.copy(coachEnabled=it))}
            SettingSwitch("Reduce motion","Use calm, still exercise illustrations.",settings.reduceMotion){onChange(settings.copy(reduceMotion=it))}
        }
        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Panel).padding(19.dp)) {
            Text("AUDIO MIX",color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
            Spacer(Modifier.height(10.dp))
            Text("Music volume · "+(settings.musicVolume*100).toInt()+"%",color=TextMain,fontSize=12.sp)
            Slider(value=settings.musicVolume,onValueChange={onChange(settings.copy(musicVolume=it))},valueRange=0f..0.35f)
            Text("Coach volume · "+(settings.coachVolume*100).toInt()+"%",color=TextMain,fontSize=12.sp)
            Slider(value=settings.coachVolume,onValueChange={onChange(settings.copy(coachVolume=it))},valueRange=0f..1f)
            Spacer(Modifier.height(12.dp))
            Text("BACKUP & EMAIL",color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
            Text("Enter your backup email. Copy a backup into an email whenever you want.",color=TextMuted,fontSize=10.sp,lineHeight=15.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value=backupEmail,onValueChange=onBackupEmail,modifier=Modifier.fillMaxWidth(),placeholder={Text("your@email.com")},colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Accent,unfocusedBorderColor=Border,focusedTextColor=TextMain,unfocusedTextColor=TextMain))
            Spacer(Modifier.height(10.dp))
            PrimaryButton("OPEN BACKUP EMAIL",onBackup,Modifier.fillMaxWidth())
            Spacer(Modifier.height(7.dp))
            Text("Your mail app opens with the progress backup filled in. Review it and press Send. If no mail app is available, the backup is copied to your clipboard.",color=TextMuted,fontSize=9.sp,lineHeight=14.sp)
            Spacer(Modifier.weight(1f))
            Text("PROJECT 365 · NATIVE EDITION 3.0.0",color=TextMuted,fontSize=9.sp,letterSpacing=1.1.sp)
        }
    }
}

@Composable
private fun SettingSwitch(title:String,detail:String,checked:Boolean,onChanged:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title,color=TextMain,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
            Text(detail,color=TextMuted,fontSize=9.sp,lineHeight=13.sp)
        }
        Switch(checked=checked,onCheckedChange=onChanged,colors=SwitchDefaults.colors(checkedThumbColor=Bg,checkedTrackColor=Accent))
    }
}

@Composable
private fun ChoiceButton(label:String,selected:Boolean,onClick:()->Unit) {
    if(selected) PrimaryButton(label,onClick)
    else OutlinedButton(onClick=onClick){Text(label,fontSize=10.sp,color=TextMuted)}
}

@Composable
private fun PrimaryButton(text:String,onClick:()->Unit,modifier:Modifier=Modifier) {
    Button(onClick=onClick,modifier=modifier.heightIn(min=44.dp),shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=Accent,contentColor=Bg)) {
        Text(text,fontSize=10.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=.8.sp)
    }
}
