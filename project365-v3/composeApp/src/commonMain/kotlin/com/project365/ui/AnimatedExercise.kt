package com.project365.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlinx.coroutines.isActive

private data class Pose(
    val head:Offset,val neck:Offset,val shL:Offset,val shR:Offset,
    val elL:Offset,val elR:Offset,val wrL:Offset,val wrR:Offset,
    val handL:Offset,val handR:Offset,val hip:Offset,
    val knL:Offset,val knR:Offset,val anL:Offset,val anR:Offset,
    val toeL:Offset,val toeR:Offset
)
private fun mid(a:Offset,b:Offset,t:Float)=Offset(a.x+(b.x-a.x)*t,a.y+(b.y-a.y)*t)
private fun move(a:Pose,b:Pose,t:Float)=Pose(
    mid(a.head,b.head,t),mid(a.neck,b.neck,t),mid(a.shL,b.shL,t),mid(a.shR,b.shR,t),
    mid(a.elL,b.elL,t),mid(a.elR,b.elR,t),mid(a.wrL,b.wrL,t),mid(a.wrR,b.wrR,t),
    mid(a.handL,b.handL,t),mid(a.handR,b.handR,t),mid(a.hip,b.hip,t),
    mid(a.knL,b.knL,t),mid(a.knR,b.knR,t),mid(a.anL,b.anL,t),mid(a.anR,b.anR,t),
    mid(a.toeL,b.toeL,t),mid(a.toeR,b.toeR,t)
)

private val stand=Pose(
    Offset(.50f,.105f),Offset(.50f,.235f),Offset(.42f,.27f),Offset(.58f,.27f),
    Offset(.35f,.395f),Offset(.65f,.395f),Offset(.32f,.51f),Offset(.68f,.51f),
    Offset(.295f,.55f),Offset(.705f,.55f),Offset(.50f,.515f),
    Offset(.445f,.715f),Offset(.555f,.715f),Offset(.43f,.91f),Offset(.57f,.91f),
    Offset(.375f,.925f),Offset(.625f,.925f)
)
private val squat=stand.copy(
    head=Offset(.50f,.255f),neck=Offset(.50f,.365f),
    shL=Offset(.42f,.39f),shR=Offset(.58f,.39f),
    elL=Offset(.34f,.435f),elR=Offset(.66f,.435f),
    wrL=Offset(.285f,.49f),wrR=Offset(.715f,.49f),
    handL=Offset(.26f,.51f),handR=Offset(.74f,.51f),
    hip=Offset(.50f,.635f),knL=Offset(.345f,.69f),knR=Offset(.655f,.69f),
    anL=Offset(.265f,.91f),anR=Offset(.735f,.91f),toeL=Offset(.205f,.925f),toeR=Offset(.795f,.925f)
)
private val calfUp=stand.copy(
    head=Offset(.50f,.065f),neck=Offset(.50f,.195f),hip=Offset(.50f,.475f),
    knL=Offset(.445f,.665f),knR=Offset(.555f,.665f),
    anL=Offset(.43f,.815f),anR=Offset(.57f,.815f)
)
private val singleCalf=stand.copy(
    head=Offset(.49f,.075f),neck=Offset(.49f,.205f),hip=Offset(.49f,.49f),
    knL=Offset(.435f,.675f),knR=Offset(.575f,.655f),
    anL=Offset(.43f,.825f),anR=Offset(.625f,.60f),toeR=Offset(.69f,.61f)
)
private val lunge=stand.copy(
    head=Offset(.50f,.21f),neck=Offset(.50f,.335f),shL=Offset(.42f,.36f),shR=Offset(.58f,.36f),
    hip=Offset(.50f,.585f),knL=Offset(.315f,.735f),knR=Offset(.705f,.675f),
    anL=Offset(.20f,.92f),anR=Offset(.84f,.92f),toeL=Offset(.14f,.935f),toeR=Offset(.90f,.935f)
)
private val bulgarian=stand.copy(
    head=Offset(.50f,.22f),neck=Offset(.50f,.345f),hip=Offset(.50f,.58f),
    knL=Offset(.32f,.755f),knR=Offset(.72f,.665f),
    anL=Offset(.20f,.92f),anR=Offset(.84f,.755f),toeL=Offset(.14f,.935f),toeR=Offset(.90f,.755f)
)
private val bridgeDown=Pose(
    Offset(.12f,.735f),Offset(.21f,.75f),Offset(.25f,.745f),Offset(.28f,.745f),
    Offset(.31f,.81f),Offset(.34f,.81f),Offset(.37f,.875f),Offset(.40f,.875f),
    Offset(.40f,.90f),Offset(.43f,.90f),Offset(.535f,.785f),
    Offset(.655f,.68f),Offset(.665f,.68f),Offset(.80f,.875f),Offset(.82f,.875f),
    Offset(.86f,.89f),Offset(.88f,.89f)
)
private val bridgeUp=bridgeDown.copy(hip=Offset(.535f,.575f),knL=Offset(.66f,.625f),knR=Offset(.67f,.625f))
private val pushTop=Pose(
    Offset(.115f,.515f),Offset(.19f,.535f),Offset(.235f,.55f),Offset(.255f,.565f),
    Offset(.335f,.595f),Offset(.355f,.61f),Offset(.425f,.635f),Offset(.445f,.65f),
    Offset(.455f,.65f),Offset(.475f,.665f),Offset(.585f,.655f),
    Offset(.735f,.675f),Offset(.745f,.685f),Offset(.91f,.705f),Offset(.91f,.725f),
    Offset(.945f,.71f),Offset(.945f,.73f)
)
private val pushBottom=pushTop.copy(
    shL=Offset(.235f,.635f),shR=Offset(.255f,.645f),elL=Offset(.33f,.675f),elR=Offset(.35f,.685f),
    wrL=Offset(.425f,.695f),wrR=Offset(.445f,.705f),hip=Offset(.585f,.675f),
    knL=Offset(.735f,.695f),knR=Offset(.745f,.705f)
)
private val diamondTop=pushTop.copy(elL=Offset(.345f,.58f),elR=Offset(.36f,.595f),wrL=Offset(.415f,.635f),wrR=Offset(.43f,.65f))
private val diamondBottom=pushBottom.copy(elL=Offset(.345f,.67f),elR=Offset(.36f,.68f),wrL=Offset(.415f,.695f),wrR=Offset(.43f,.705f))
private val closeTop=pushTop.copy(elL=Offset(.325f,.585f),elR=Offset(.35f,.60f),wrL=Offset(.42f,.635f),wrR=Offset(.44f,.65f))
private val closeBottom=pushBottom.copy(elL=Offset(.325f,.665f),elR=Offset(.35f,.68f),wrL=Offset(.42f,.695f),wrR=Offset(.44f,.705f))
private val curlDown=stand.copy(
    elL=Offset(.345f,.42f),elR=Offset(.655f,.42f),wrL=Offset(.32f,.535f),wrR=Offset(.68f,.535f),
    handL=Offset(.295f,.56f),handR=Offset(.705f,.56f)
)
private val curlUp=curlDown.copy(wrL=Offset(.385f,.305f),wrR=Offset(.615f,.305f),handL=Offset(.39f,.275f),handR=Offset(.61f,.275f))
private val wristDown=curlDown.copy(wrL=Offset(.31f,.52f),wrR=Offset(.69f,.52f),handL=Offset(.275f,.555f),handR=Offset(.725f,.555f))
private val wristUp=wristDown.copy(handL=Offset(.305f,.485f),handR=Offset(.695f,.485f))
private val reverseWristUp=wristDown.copy(handL=Offset(.30f,.475f),handR=Offset(.70f,.475f))
private val resistUp=curlDown.copy(
    elL=Offset(.365f,.43f),wrL=Offset(.405f,.31f),handL=Offset(.41f,.28f),
    elR=Offset(.64f,.46f),wrR=Offset(.47f,.40f),handR=Offset(.44f,.38f)
)
private val floor=Pose(
    Offset(.11f,.73f),Offset(.20f,.75f),Offset(.25f,.755f),Offset(.27f,.765f),
    Offset(.30f,.81f),Offset(.32f,.82f),Offset(.35f,.875f),Offset(.37f,.885f),
    Offset(.38f,.90f),Offset(.40f,.91f),Offset(.51f,.78f),
    Offset(.66f,.78f),Offset(.67f,.79f),Offset(.88f,.80f),Offset(.89f,.81f),
    Offset(.93f,.81f),Offset(.94f,.82f)
)
private val crunchUp=floor.copy(hip=Offset(.51f,.66f),knL=Offset(.64f,.59f),knR=Offset(.65f,.60f),anL=Offset(.72f,.52f),anR=Offset(.74f,.53f))
private val legRaise=floor.copy(knL=Offset(.66f,.55f),knR=Offset(.67f,.56f),anL=Offset(.78f,.235f),anR=Offset(.80f,.245f),toeL=Offset(.81f,.21f),toeR=Offset(.83f,.22f))
private val plankBreath=pushTop.copy(head=Offset(.115f,.505f),neck=Offset(.19f,.525f),hip=Offset(.585f,.645f))
private val grip=stand.copy(handL=Offset(.30f,.565f),handR=Offset(.70f,.565f))

private fun posesFor(motion:String):Pair<Pose,Pose> = when(motion) {
    "standing_calf_raise" -> stand to calfUp
    "single_leg_calf_raise" -> stand to singleCalf
    "squat" -> stand to squat
    "reverse_lunge" -> stand to lunge
    "bulgarian_split_squat" -> stand to bulgarian
    "glute_bridge" -> bridgeDown to bridgeUp
    "wrist_curl" -> wristDown to wristUp
    "reverse_wrist_curl" -> reverseWristUp to wristDown
    "hammer_curl" -> curlDown to curlUp
    "self_resisted_curl" -> curlDown to resistUp
    "diamond_pushup" -> diamondTop to diamondBottom
    "close_grip_pushup" -> closeTop to closeBottom
    "regular_pushup" -> pushTop to pushBottom
    "reverse_crunch" -> floor to crunchUp
    "leg_raise" -> floor to legRaise
    "plank" -> plankBreath to pushTop
    "grip_hold" -> stand to grip
    else -> stand to squat
}

@Composable
fun AnimatedExercise(motion:String,reducedMotion:Boolean,modifier:Modifier=Modifier) {
    val isHold=motion=="plank" || motion=="grip_hold"
    val progress=remember(motion) { Animatable(0f) }
    var cycles by remember(motion) { mutableIntStateOf(0) }

    LaunchedEffect(motion,reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(.5f)
        } else {
            while (isActive) {
                progress.animateTo(1f,tween(950,easing=FastOutSlowInEasing))
                progress.animateTo(0f,tween(950,easing=FastOutSlowInEasing))
                if(!isHold) cycles++
            }
        }
    }

    val (from,to)=posesFor(motion)
    val current=move(from,to,if(reducedMotion) .5f else progress.value)
    Box(modifier) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val side=min(size.width,size.height)
            val left=(size.width-side)/2f
            val top=(size.height-side)/2f
            fun p(v:Offset)=Offset(left+v.x*side,top+v.y*side)
            val ivory=Color(0xFFE9ECDD)
            val lime=Color(0xFFB9E65A)
            val muted=Color(0xFF9DAF91)
            val limb=side*.034f
            fun line(a:Offset,b:Offset,active:Boolean=false,w:Float=limb) {
                drawLine(if(active) lime else ivory,p(a),p(b),w*(if(active) 1.2f else 1f),cap=StrokeCap.Round)
            }

            drawCircle(lime.copy(alpha=.065f),side*.39f,Offset(size.width/2f,size.height/2f))
            drawLine(muted.copy(alpha=.25f),Offset(left+side*.08f,top+side*.955f),Offset(left+side*.92f,top+side*.955f),side*.003f)

            line(current.neck,current.hip,false,limb*1.65f)
            line(current.shL,current.shR,false,limb*1.35f)
            val arms=motion.contains("curl") || motion.contains("wrist") || motion.contains("pushup")
            val legs=motion.contains("squat") || motion.contains("lunge") || motion.contains("calf") ||
                motion=="glute_bridge" || motion.contains("raise") || motion=="reverse_crunch"
            line(current.shL,current.elL,arms)
            line(current.elL,current.wrL,arms)
            line(current.wrL,current.handL,arms,limb*.65f)
            line(current.shR,current.elR,arms)
            line(current.elR,current.wrR,arms)
            line(current.wrR,current.handR,arms,limb*.65f)
            line(current.hip,current.knL,legs,limb*1.1f)
            line(current.knL,current.anL,legs)
            line(current.anL,current.toeL,legs,limb*.58f)
            line(current.hip,current.knR,legs,limb*1.1f)
            line(current.knR,current.anR,legs)
            line(current.anR,current.toeR,legs,limb*.58f)

            drawCircle(ivory,side*.052f,p(current.head))
            drawCircle(Color(0xFF182014),side*.054f,p(current.head.copy(y=current.head.y-.018f)))
            drawCircle(ivory,side*.047f,p(current.head))
            drawCircle(Color(0xFF11180E),side*.0038f,p(current.head.copy(x=current.head.x-.022f)))
            listOf(current.shL,current.shR,current.elL,current.elR,current.hip,current.knL,current.knR).forEach {
                drawCircle(lime,side*.013f,p(it))
            }
            listOf(current.handL,current.handR).forEach { drawCircle(ivory,side*.015f,p(it)) }
            if(motion=="plank") drawCircle(lime.copy(alpha=.18f),side*.25f,p(current.hip),style=Stroke(width=side*.005f))
        }
        Row(
            Modifier.align(Alignment.TopEnd).padding(12.dp).clip(RoundedCornerShape(20.dp))
                .background(Color(0xB010160D)).padding(horizontal=10.dp,vertical=6.dp),
            verticalAlignment=Alignment.CenterVertically
        ) {
            Box(Modifier.size(5.dp).clip(RoundedCornerShape(50)).background(Color(0xFFB9E65A)))
            Spacer(Modifier.width(6.dp))
            Text(
                if(isHold) "HOLD DEMO" else "DEMO CYCLE " + (cycles+1).toString().padStart(2,'0'),
                color=Color(0xFFE8EDDF),fontSize=8.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.sp
            )
        }
    }
}
