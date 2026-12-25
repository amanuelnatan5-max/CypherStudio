package com.project365.animation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.project365.model.Movement
import kotlin.math.PI
import kotlin.math.cos

private data class Pose(
    val head: Offset, val neck: Offset,
    val leftShoulder: Offset, val leftElbow: Offset, val leftHand: Offset,
    val rightShoulder: Offset, val rightElbow: Offset, val rightHand: Offset,
    val hip: Offset,
    val leftKnee: Offset, val leftFoot: Offset,
    val rightKnee: Offset, val rightFoot: Offset
)

private fun standing(squat: Float = 0f, heel: Float = 0f, curl: Float = 0f, lunge: Float = 0f): Pose {
    val hipY = .54f + squat * .12f
    val kneeY = .73f + squat * .015f
    return Pose(
        Offset(.50f, .12f - squat * .025f), Offset(.50f, .24f - squat * .02f),
        Offset(.39f, .28f - squat * .02f), Offset(.31f + curl * .02f, .40f - curl * .12f), Offset(.29f + curl * .10f, .51f - curl * .25f),
        Offset(.61f, .28f - squat * .02f), Offset(.69f - curl * .02f, .40f - curl * .12f), Offset(.71f - curl * .10f, .51f - curl * .25f),
        Offset(.50f, hipY),
        Offset(.42f - squat * .10f - lunge * .08f, kneeY), Offset(.36f - lunge * .12f, .92f - heel),
        Offset(.58f + squat * .10f + lunge * .08f, kneeY), Offset(.64f + lunge * .12f, .92f - heel)
    )
}

private fun floor(pushUp: Float = 0f, bridge: Float = 0f, legsUp: Float = 0f, crunch: Float = 0f): Pose = Pose(
    Offset(.14f + crunch * .07f, .52f - crunch * .15f), Offset(.23f, .55f - crunch * .12f),
    Offset(.27f, .56f - crunch * .12f), Offset(.28f, .68f - pushUp * .07f), Offset(.38f, .73f - pushUp * .07f),
    Offset(.31f, .56f - crunch * .12f), Offset(.32f, .68f - pushUp * .07f), Offset(.42f, .73f - pushUp * .07f),
    Offset(.55f, .58f - bridge * .17f),
    Offset(.70f - legsUp * .16f, .66f - bridge * .12f - legsUp * .21f), Offset(.88f - legsUp * .25f, .69f - bridge * .08f - legsUp * .38f),
    Offset(.74f - legsUp * .16f, .65f - bridge * .12f - legsUp * .21f), Offset(.92f - legsUp * .25f, .68f - bridge * .08f - legsUp * .38f)
)

private fun mix(a: Pose, b: Pose, t: Float): Pose {
    fun p(x: Offset, y: Offset) = Offset(x.x + (y.x - x.x) * t, x.y + (y.y - x.y) * t)
    return Pose(
        p(a.head, b.head), p(a.neck, b.neck),
        p(a.leftShoulder, b.leftShoulder), p(a.leftElbow, b.leftElbow), p(a.leftHand, b.leftHand),
        p(a.rightShoulder, b.rightShoulder), p(a.rightElbow, b.rightElbow), p(a.rightHand, b.rightHand),
        p(a.hip, b.hip),
        p(a.leftKnee, b.leftKnee), p(a.leftFoot, b.leftFoot),
        p(a.rightKnee, b.rightKnee), p(a.rightFoot, b.rightFoot)
    )
}

private fun movementPose(movement: Movement, phase: Float): Pose {
    val eased = ((1f - cos(phase * PI.toFloat())) / 2f).coerceIn(0f, 1f)
    val a: Pose
    val b: Pose
    when (movement) {
        Movement.CALF_RAISE -> { a = standing(); b = standing(heel = .085f) }
        Movement.SINGLE_LEG_CALF_RAISE -> {
            a = standing()
            b = standing(heel = .085f).copy(leftKnee = Offset(.43f, .76f), leftFoot = Offset(.38f, .84f))
        }
        Movement.SQUAT -> {
            a = standing()
            b = standing(squat = 1f).copy(leftHand = Offset(.38f, .43f), rightHand = Offset(.62f, .43f))
        }
        Movement.LUNGE -> {
            a = standing()
            b = standing(lunge = 1f).copy(
                leftKnee = Offset(.31f, .69f), leftFoot = Offset(.20f, .92f),
                rightKnee = Offset(.69f, .70f), rightFoot = Offset(.86f, .92f)
            )
        }
        Movement.BULGARIAN_SPLIT_SQUAT -> {
            a = standing(lunge = .65f)
            b = standing(squat = .8f, lunge = .65f).copy(rightKnee = Offset(.74f, .79f), rightFoot = Offset(.88f, .88f))
        }
        Movement.GLUTE_BRIDGE -> { a = floor(); b = floor(bridge = 1f) }
        Movement.WRIST_CURL, Movement.REVERSE_WRIST_CURL, Movement.HAMMER_CURL, Movement.SELF_RESISTED_CURL -> {
            a = standing(); b = standing(curl = 1f)
        }
        Movement.GRIP_HOLD -> {
            a = standing()
            b = standing().copy(leftHand = Offset(.27f, .48f), rightHand = Offset(.73f, .48f))
        }
        Movement.DIAMOND_PUSH_UP, Movement.CLOSE_GRIP_PUSH_UP, Movement.PUSH_UP -> {
            a = floor(); b = floor(pushUp = 1f)
        }
        Movement.REVERSE_CRUNCH -> { a = floor(); b = floor(crunch = 1f) }
        Movement.LEG_RAISE -> { a = floor(); b = floor(legsUp = 1f) }
        Movement.PLANK -> { a = floor(pushUp = .7f); b = floor(pushUp = .7f, crunch = .025f) }
    }
    return mix(a, b, eased)
}

@Composable
fun ExerciseFigure(movement: Movement, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "exercise-animation")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "joint-phase"
    )
    Canvas(modifier.fillMaxWidth().height(310.dp)) {
        val pose = movementPose(movement, phase)
        val pale = Color(0xFFE4EBD9)
        val lime = Color(0xFFB9E65A)
        val strokeMain = 15.dp.toPx()
        val strokeJoint = 11.dp.toPx()
        fun at(p: Offset) = Offset(p.x * size.width, p.y * size.height)
        fun limb(from: Offset, to: Offset, color: Color = pale, width: Float = strokeMain) {
            drawLine(color, at(from), at(to), strokeWidth = width, cap = StrokeCap.Round)
        }
        fun joint(p: Offset) {
            drawCircle(lime, 7.dp.toPx(), at(p))
            drawCircle(Color(0xFF202A18), 3.dp.toPx(), at(p))
        }

        drawCircle(Color(0x182BEB72), size.minDimension * .34f, Offset(size.width * .5f, size.height * .55f))
        drawLine(Color(0x446A7B4B), Offset(size.width * .10f, size.height * .92f), Offset(size.width * .90f, size.height * .92f), 2.dp.toPx(), cap = StrokeCap.Round)

        limb(pose.head, pose.neck, pale, strokeJoint)
        limb(pose.neck, pose.hip, pale, 19.dp.toPx())
        limb(pose.neck, pose.leftShoulder, pale, strokeJoint)
        limb(pose.leftShoulder, pose.leftElbow, lime)
        limb(pose.leftElbow, pose.leftHand, pale, strokeJoint)
        limb(pose.neck, pose.rightShoulder, pale, strokeJoint)
        limb(pose.rightShoulder, pose.rightElbow, lime)
        limb(pose.rightElbow, pose.rightHand, pale, strokeJoint)
        limb(pose.hip, pose.leftKnee, lime, 17.dp.toPx())
        limb(pose.leftKnee, pose.leftFoot, pale)
        limb(pose.hip, pose.rightKnee, lime, 17.dp.toPx())
        limb(pose.rightKnee, pose.rightFoot, pale)

        listOf(
            pose.neck, pose.leftShoulder, pose.leftElbow, pose.rightShoulder, pose.rightElbow,
            pose.hip, pose.leftKnee, pose.rightKnee
        ).forEach(::joint)
        drawCircle(pale, size.minDimension * .038f, at(pose.head))
        drawCircle(lime, size.minDimension * .038f, at(pose.head), style = Stroke(width = 2.5.dp.toPx()))
    }
}
