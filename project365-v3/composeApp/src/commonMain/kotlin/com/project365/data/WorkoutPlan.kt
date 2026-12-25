package com.project365.data

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

data class Exercise(val id:String,val name:String,val focus:String,val durationSeconds:Int,val target:String,val motion:String,val cue:String)
data class DayPlan(val title:String,val subtitle:String,val isRecovery:Boolean,val exercises:List<Exercise>)

private fun ex(id:String,name:String,focus:String,target:String,motion:String,cue:String,seconds:Int=35)=
    Exercise(id,name,focus,seconds,target,motion,cue)

object WorkoutPlan {
    const val YEAR=2027
    private val calf=listOf(
        ex("standing_calf_raise","Standing calf raises","Calves","18–25 reps","standing_calf_raise","Lift smoothly, pause, and lower with control."),
        ex("single_leg_calf_raise","Single-leg calf raises","Calves","12–18 each side","single_leg_calf_raise","Stay balanced and move through a comfortable range.")
    )
    private val legs=listOf(
        ex("squat","Bodyweight squats","Upper legs","15–20 reps","squat","Keep a steady rhythm and comfortable depth."),
        ex("reverse_lunge","Reverse lunges","Upper legs","10–12 each side","reverse_lunge","Alternate legs and keep the movement controlled."),
        ex("bulgarian_split_squat","Bulgarian split squats","Upper legs","8–10 each side","bulgarian_split_squat","Use a stable stance and alternate sides."),
        ex("glute_bridge","Glute bridges","Upper legs","15–20 reps","glute_bridge","Raise your hips smoothly and lower with control.")
    )
    private val forearms=listOf(
        ex("wrist_curl","Wrist curls","Forearms","15–20 reps","wrist_curl","Move through a comfortable wrist range."),
        ex("reverse_wrist_curl","Reverse wrist curls","Forearms","15–20 reps","reverse_wrist_curl","Keep the movement steady and controlled."),
        ex("hammer_curl","Hammer curls","Forearms","12–15 reps","hammer_curl","Use a slow curl and return."),
        ex("grip_hold","Grip holds","Forearms","20–30 sec","grip_hold","Squeeze steadily, then release.")
    )
    private val arms=listOf(
        ex("self_resisted_curl","Self-resisted curls","Biceps","10–12 each arm","self_resisted_curl","Resist the lifting arm with your opposite hand."),
        ex("diamond_pushup","Diamond push-ups","Triceps","6–12 reps","diamond_pushup","Use a comfortable hand position and controlled range."),
        ex("close_grip_pushup","Close-grip push-ups","Triceps","8–12 reps","close_grip_pushup","Keep elbows comfortable and lower steadily.")
    )
    private val abs=listOf(
        ex("reverse_crunch","Reverse crunches","Abs","12–15 reps","reverse_crunch","Curl your pelvis gently; avoid swinging."),
        ex("leg_raise","Leg raises","Abs","10–15 reps","leg_raise","Raise and lower slowly within your control."),
        ex("plank","Plank","Abs","20–40 sec","plank","Keep your body steady and breathe naturally.")
    )
    private val chest=listOf(ex("pushup","Regular push-ups","Chest","8–15 reps","regular_pushup","Lower and press smoothly at a controlled pace."))

    fun forDate(date:LocalDate):DayPlan=when(date.dayOfWeek) {
        DayOfWeek.MONDAY,DayOfWeek.WEDNESDAY -> DayPlan("Lower body + core + chest","Calves, upper legs, abs and chest",false,calf+legs+abs+chest)
        DayOfWeek.TUESDAY -> DayPlan("Forearms + arms","Forearms, biceps and triceps",false,forearms+arms)
        DayOfWeek.THURSDAY -> DayPlan("Recovery day","Rest, recover and let your body adapt",true,emptyList())
        DayOfWeek.FRIDAY -> DayPlan("Lower body + forearms + core","Calves, upper legs, forearms and abs",false,calf+legs+forearms+abs)
        DayOfWeek.SATURDAY -> DayPlan("Calves + arms + chest","Calves, forearms, arms and chest",false,calf+forearms+arms+chest)
        DayOfWeek.SUNDAY -> DayPlan("Full recovery","A complete rest day",true,emptyList())
    }
    fun monthName(month:Int)=listOf("January","February","March","April","May","June","July","August","September","October","November","December").getOrElse(month-1){"January"}
    fun daysInMonth(month:Int)=when(month) { 2->28; 4,6,9,11->30; else->31 }
}
