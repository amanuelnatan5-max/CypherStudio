package com.project365.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.min

private data class RigPose(
    val head: Offset, val neck: Offset,
    val shoulderL: Offset, val shoulderR: Offset,
    val elbowL: Offset, val elbowR: Offset,
    val wristL: Offset, val wristR: Offset,
    val hip: Offset, val kneeL: Offset, val kneeR: Offset,
    val ankleL: Offset, val ankleR: Offset
)

private fun mix(a: Offset,b: Offset,t: Float)=Offset(a.x+(b.x-a.x)*t,a.y+(b.y-a.y)*t)
private fun interpolate(a:RigPose,b:RigPose,t:Float)=RigPose(
    mix(a.head,b.head,t),mix(a.neck,b.neck,t),
    mix(a.shoulderL,b.shoulderL,t),mix(a.shoulderR,b.shoulderR,t),
    mix(a.elbowL,b.elbowL,t),mix(a.elbowR,b.elbowR,t),
    mix(a.wristL,b.wristL,t),mix(a.wristR,b.wristR,t),
    mix(a.hip,b.hip,t),mix(a.kneeL,b.kneeL,t),mix(a.kneeR,b.kneeR,t),
    mix(a.ankleL,b.ankleL,t),mix(a.ankleR,b.ankleR,t)
)

private val standing=RigPose(
    Offset(.50f,.13f),Offset(.50f,.25f),
    Offset(.42f,.28f),Offset(.58f,.28f),
    Offset(.35f,.40f),Offset(.65f,.40f),
    Offset(.32f,.53f),Offset(.68f,.53f),
    Offset(.50f,.53f),
    Offset(.44f,.72f),Offset(.56f,.72f),
    Offset(.43f,.92f),Offset(.57f,.92f)
)
private val squat=RigPose(
    Offset(.50f,.27f),Offset(.50f,.38f),
    Offset(.42f,.40f),Offset(.58f,.40f),
    Offset(.32f,.48f),Offset(.68f,.48f),
    Offset(.28f,.58f),Offset(.72f,.58f),
    Offset(.50f,.64f),
    Offset(.34f,.70f),Offset(.66f,.70f),
    Offset(.28f,.92f),Offset(.72f,.92f)
)
private val lunge=RigPose(
    Offset(.50f,.25f),Offset(.50f,.36f),
    Offset(.42f,.38f),Offset(.58f,.38f),
    Offset(.32f,.50f),Offset(.68f,.50f),
    Offset(.28f,.60f),Offset(.72f,.60f),
    Offset(.50f,.61f),
    Offset(.35f,.73f),Offset(.67f,.68f),
    Offset(.18f,.92f),Offset(.82f,.92f)
)
private val calfUp=RigPose(
    Offset(.50f,.08f),Offset(.50f,.20f),
    Offset(.42f,.23f),Offset(.58f,.23f),
    Offset(.35f,.35f),Offset(.65f,.35f),
    Offset(.32f,.48f),Offset(.68f,.48f),
    Offset(.50f,.48f),
    Offset(.44f,.68f),Offset(.56f,.68f),
    Offset(.43f,.83f),Offset(.57f,.83f)
)
private val bridgeDown=RigPose(
    Offset(.14f,.70f),Offset(.22f,.72f),
    Offset(.27f,.70f),Offset(.29f,.70f),
    Offset(.34f,.78f),Offset(.34f,.78f),
    Offset(.38f,.86f),Offset(.38f,.86f),
    Offset(.53f,.77f),
    Offset(.66f,.72f),Offset(.66f,.72f),
    Offset(.80f,.88f),Offset(.80f,.88f)
)
private val bridgeUp=bridgeDown.copy(hip=Offset(.53f,.55f),kneeL=Offset(.66f,.58f),kneeR=Offset(.66f,.58f))
private val pushTop=RigPose(
    Offset(.12f,.52f),Offset(.19f,.53f),
    Offset(.24f,.55f),Offset(.26f,.55f),
    Offset(.34f,.59f),Offset(.34f,.59f),
    Offset(.43f,.64f),Offset(.43f,.64f),
    Offset(.57f,.65f),
    Offset(.72f,.66f),Offset(.72f,.66f),
    Offset(.91f,.70f),Offset(.91f,.70f)
)
private val pushBottom=pushTop.copy(
    shoulderL=Offset(.23f,.63f),shoulderR=Offset(.25f,.63f),
    elbowL=Offset(.34f,.68f),elbowR=Offset(.34f,.68f),
    wristL=Offset(.43f,.69f),wristR=Offset(.43f,.69f),
    hip=Offset(.57f,.70f),kneeL=Offset(.72f,.71f),kneeR=Offset(.72f,.71f)
)
private val curlDown=standing.copy(
    elbowL=Offset(.34f,.43f),elbowR=Offset(.66f,.43f),
    wristL=Offset(.29f,.55f),wristR=Offset(.71f,.55f)
)
private val curlUp=curlDown.copy(
    elbowL=Offset(.35f,.42f),elbowR=Offset(.65f,.42f),
    wristL=Offset(.40f,.31f),wristR=Offset(.60f,.31f)
)
private val floorBase=RigPose(
    Offset(.13f,.72f),Offset(.22f,.75f),
    Offset(.26f,.74f),Offset(.28f,.74f),
    Offset(.34f,.81f),Offset(.34f,.81f),
    Offset(.39f,.90f),Offset(.39f,.90f),
    Offset(.53f,.78f),
    Offset(.66f,.72f),Offset(.66f,.72f),
    Offset(.88f,.87f),Offset(.88f,.87f)
)
private val crunchUp=floorBase.copy(
    head=Offset(.18f,.52f),neck=Offset(.25f,.59f),
    shoulderL=Offset(.31f,.64f),shoulderR=Offset(.33f,.64f)
)
private val legRaiseDown=floorBase.copy(
    hip=Offset(.49f,.78f),kneeL=Offset(.65f,.78f),kneeR=Offset(.65f,.78f),
    ankleL=Offset(.88f,.80f),ankleR=Offset(.88f,.80f)
)
private val legRaiseUp=legRaiseDown.copy(
    kneeL=Offset(.66f,.55f),kneeR=Offset(.66f,.55f),
    ankleL=Offset(.79f,.26f),ankleR=Offset(.79f,.26f)
)
private val plank=pushTop

private fun posesFor(motion:String):Pair<RigPose,RigPose> = when(motion) {
    "squat" -> standing to squat
    "lunge" -> standing to lunge
    "calf" -> standing to calfUp
    "bridge" -> bridgeDown to bridgeUp
    "pushup" -> pushTop to pushBottom
    "wrist_curl","reverse_wrist_curl","hammer_curl","self_resisted_curl" -> curlDown to curlUp
    "reverse_crunch" -> floorBase to crunchUp
    "leg_raise" -> legRaiseDown to legRaiseUp
    "plank","grip_hold" -> plank to plank
    else -> standing to squat
}

@Composable
fun AnimatedExercise(motion:String,reducedMotion:Boolean,modifier:Modifier=Modifier) {
    val infinite=rememberInfiniteTransition()
    val phase by infinite.animateFloat(
        initialValue=0f,targetValue=1f,
        animationSpec=infiniteRepeatable(
            animation=tween(if(motion=="plank" || motion=="grip_hold") 3800 else 1550),
            repeatMode=RepeatMode.Reverse
        )
    )
    val pair=posesFor(motion)
    val rig=interpolate(pair.first,pair.second,if(reducedMotion) .5f else phase)
    Canvas(modifier.padding(8.dp)) {
        val side=min(size.width,size.height)
        val left=(size.width-side)/2f
        val top=(size.height-side)/2f
        fun at(p:Offset)=Offset(left+p.x*side,top+p.y*side)
        val ivory=Color(0xFFE9ECDD)
        val lime=Color(0xFFB9E65A)
        val stroke=side*.043f
        fun segment(a:Offset,b:Offset,active:Boolean=false) {
            drawLine(if(active) lime else ivory,at(a),at(b),strokeWidth=stroke*(if(active) 1.18f else 1f),cap=StrokeCap.Round)
        }
        drawCircle(lime.copy(alpha=.075f),side*.39f,Offset(size.width/2f,size.height/2f))
        drawLine(lime.copy(alpha=.25f),Offset(left+side*.10f,top+side*.95f),Offset(left+side*.90f,top+side*.95f),side*.003f)
        segment(rig.head,rig.neck)
        segment(rig.shoulderL,rig.shoulderR)
        segment(rig.neck,rig.hip,true)
        val armActive=motion.contains("curl") || motion.contains("wrist")
        segment(rig.shoulderL,rig.elbowL,armActive)
        segment(rig.elbowL,rig.wristL,armActive)
        segment(rig.shoulderR,rig.elbowR,armActive)
        segment(rig.elbowR,rig.wristR,armActive)
        val legActive=motion=="squat" || motion=="lunge" || motion=="calf"
        segment(rig.hip,rig.kneeL,legActive)
        segment(rig.kneeL,rig.ankleL,legActive)
        segment(rig.hip,rig.kneeR,legActive)
        segment(rig.kneeR,rig.ankleR,legActive)
        drawCircle(ivory,side*.055f,at(rig.head))
        listOf(rig.shoulderL,rig.shoulderR,rig.elbowL,rig.elbowR,rig.hip,rig.kneeL,rig.kneeR).forEach {
            drawCircle(lime,side*.014f,at(it))
        }
        if(motion=="plank" || motion=="grip_hold") {
            drawCircle(lime.copy(alpha=.18f),side*.26f,at(rig.hip),style=Stroke(width=side*.006f))
        }
    }
}
