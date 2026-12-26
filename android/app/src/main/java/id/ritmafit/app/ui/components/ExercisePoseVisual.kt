package id.ritmafit.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.ui.theme.RfColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private val PoseContainerShape = RoundedCornerShape(18.dp)
private val PoseBgBrush = Brush.radialGradient(listOf(Color(0x2E7C5CFF), Color(0xCC0A0C12)))
private val ArrowDashEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))

private val SilhouetteFront = Color(0xFFE9EDF8)
private val SilhouetteTorso = Color(0xFFD5DCEF)
private val SilhouetteBack = Color(0xFF646E8E)
private val ActiveMuscleColor = Color(0xFFFF7A2F)
private val ActiveMuscleSoft = Color(0x40FF7A2F)
private val IsometricPulseColor = Color(0xFF34D399)
private val ArrowGuideColor = Color(0xAA9B85FF)
private val DumbbellBarColor = Color(0xFF9EA7C2)
private val DumbbellPlateColor = Color(0xFFFF6A1A)
private val DumbbellPlateRim = Color(0xFF3A243B)

/**
 * Visualisasi figur manusia proporsional (bukan stickman kawat) untuk 40 gerakan inti RitmaFit.
 *
 * - Di katalog (animated = false): statis, super ringan, tetap 60–120 fps saat scroll.
 * - Di Detail Gerakan & Player (animated = true): bergerak halus 60 fps sesuai fase gerakan asli,
 *   lengkap dengan panah arah, badge jenis gerak (Gerak Berulang / Gerak Bergantian / Tahan Diam),
 *   dan keterangan fase yang sinkron dengan animasi.
 */
@Composable
fun ExercisePoseVisual(
    exerciseId: String,
    modifier: Modifier = Modifier,
    animated: Boolean = false,
    paused: Boolean = false,
    showMotionBadge: Boolean = false,
    showPhaseCaption: Boolean = false,
    onTogglePause: (() -> Unit)? = null
) {
    val meta = remember(exerciseId) { ExerciseMotionData.metaFor(exerciseId) }

    val phase01: Float = if (animated && !paused) {
        val transition = rememberInfiniteTransition(label = "pose_$exerciseId")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = meta.cycleMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase_$exerciseId"
        )
        value
    } else {
        // Pose paling ikonik saat diam (thumbnail katalog atau saat dijeda)
        0.38f
    }

    val pose = ExerciseMotionData.evaluatePose(exerciseId, phase01)
    val badgeColors = when (meta.type) {
        MotionType.ISOMETRIC -> RfColors.GoodSoft to RfColors.Good
        MotionType.CONTINUOUS -> RfColors.PurpleSoft to RfColors.VioletText
        MotionType.REPETITIVE -> RfColors.OrangeSoft to RfColors.OrangeBright
    }

    Box(
        modifier = modifier
            .clip(PoseContainerShape)
            .background(PoseBgBrush)
            .border(1.dp, Color(0x1EFFFFFF), PoseContainerShape)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = if (showMotionBadge) 22.dp else 4.dp,
                    bottom = if (showPhaseCaption) 28.dp else 4.dp,
                    start = 6.dp,
                    end = 6.dp
                )
        ) {
            val scale = min(size.width, size.height) / 120f
            val ox = (size.width - 120f * scale) * 0.5f
            val oy = (size.height - 120f * scale) * 0.5f
            drawProportionalHuman(pose, scale, ox, oy, showGuides = animated || showMotionBadge)
        }

        if (showMotionBadge) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeColors.first)
                    .border(1.dp, badgeColors.second.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(badgeColors.second)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = meta.type.badge,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeColors.second
                )
            }
        }

        if (onTogglePause != null && animated) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0x9912141E))
                    .border(1.dp, Color(0x28FFFFFF), CircleShape)
                    .clickable(onClick = onTogglePause)
                    .testTag("pose_animation_toggle")
            ) {
                Icon(
                    imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (paused) "Putar animasi gerakan" else "Jeda animasi gerakan",
                    tint = RfColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (showPhaseCaption) {
            val caption = if (paused) {
                "Animasi dijeda • Ketuk ▶ untuk lanjut"
            } else {
                ExerciseMotionData.currentPhaseLabel(exerciseId, phase01)
            }
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xBB0D0F18))
                    .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(999.dp))
                    .padding(horizontal = 11.dp, vertical = 4.dp)
            ) {
                Text(
                    text = caption,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = RfColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun DrawScope.drawProportionalHuman(
    pose: HumanPose,
    s: Float,
    ox: Float,
    oy: Float,
    showGuides: Boolean
) {
    fun pt(o: Offset) = Offset(ox + o.x * s, oy + o.y * s)
    fun pt(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)

    // 1. Lantai / matras + bayangan lembut (atau permukaan air saat berenang)
    if (pose.prop == PoseProp.WATER_WAVES) {
        drawWaterWaves(pose.ropePhase, s, ox, oy, frontLayer = false)
    } else {
        drawOval(
            color = Color(0x287C5CFF),
            topLeft = pt(18f, 99f),
            size = Size(84f * s, 9.5f * s)
        )
        drawLine(
            color = Color(0x26FFFFFF),
            start = pt(12f, 104f),
            end = pt(108f, 104f),
            strokeWidth = 1.4f * s,
            cap = StrokeCap.Round
        )
    }

    // 2. Properti latar belakang (Incline bench, Chair bench, Wall, Bike)
    when (pose.prop) {
        PoseProp.INCLINE_BENCH -> {
            drawRoundRect(
                color = Color(0x367C5CFF),
                topLeft = pt(79f, 75f),
                size = Size(26f * s, 29f * s),
                cornerRadius = CornerRadius(4f * s, 4f * s)
            )
            drawRoundRect(
                color = Color(0x999B85FF),
                topLeft = pt(79f, 75f),
                size = Size(26f * s, 29f * s),
                cornerRadius = CornerRadius(4f * s, 4f * s),
                style = Stroke(width = 1.6f * s)
            )
        }
        PoseProp.CHAIR_BENCH_LEFT -> {
            drawRoundRect(
                color = Color(0x367C5CFF),
                topLeft = pt(12f, 71f),
                size = Size(28f * s, 33f * s),
                cornerRadius = CornerRadius(4f * s, 4f * s)
            )
            drawRoundRect(
                color = Color(0x999B85FF),
                topLeft = pt(12f, 71f),
                size = Size(28f * s, 33f * s),
                cornerRadius = CornerRadius(4f * s, 4f * s),
                style = Stroke(width = 1.6f * s)
            )
        }
        PoseProp.WALL -> {
            drawRoundRect(
                color = Color(0x2C7C5CFF),
                topLeft = pt(17f, 18f),
                size = Size(14f * s, 86f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s)
            )
            drawLine(
                color = Color(0xAA9B85FF),
                start = pt(31f, 18f),
                end = pt(31f, 104f),
                strokeWidth = 2.0f * s,
                cap = StrokeCap.Round
            )
        }
        PoseProp.BIKE -> {
            drawBicycle(pose.ropePhase, s, ox, oy)
        }
        else -> Unit
    }

    // 3. Panah panduan arah gerak (hanya saat ukuran besar / animasi)
    if (showGuides) {
        pose.arrows.forEach { arrow ->
            drawMotionArrow(pt(arrow.from), pt(arrow.to), arrow.bidirectional, s)
        }
    }

    // 4. Efek napas & stabilitas khusus gerakan Tahan Diam (Isometrik)
    if (pose.isIsometric) {
        val midCore = Offset(
            (pose.shoulder.x + pose.hip.x) * 0.5f,
            (pose.shoulder.y + pose.hip.y) * 0.5f
        )
        val pulseR = (13f + pose.breathPulse * 5.5f) * s
        val pulseAlpha = 0.28f - pose.breathPulse * 0.14f
        drawCircle(
            color = IsometricPulseColor.copy(alpha = pulseAlpha.coerceIn(0.06f, 0.3f)),
            radius = pulseR,
            center = pt(midCore)
        )
        drawCircle(
            color = IsometricPulseColor.copy(alpha = 0.55f),
            radius = (11.5f + pose.breathPulse * 2.5f) * s,
            center = pt(midCore),
            style = Stroke(width = 1.3f * s, pathEffect = ArrowDashEffect)
        )
    }

    // 5. Tali Skipping di belakang tubuh saat lewat atas
    if (pose.prop == PoseProp.JUMP_ROPE && pose.ropePhase >= 0.5f) {
        drawJumpRopeArc(pt(pose.backHand), pt(pose.frontHand), pose.ropePhase, s, front = false)
    }

    val legsHighlight = pose.activeZone == ActiveZone.LEGS_GLUTES
    val armsHighlight = pose.activeZone == ActiveZone.CHEST_ARMS || pose.activeZone == ActiveZone.BACK_SHOULDERS
    val torsoHighlight = pose.activeZone == ActiveZone.CORE || pose.activeZone == ActiveZone.BACK_SHOULDERS

    val frontLegColor = if (legsHighlight) ActiveMuscleColor else SilhouetteFront
    val frontArmColor = if (armsHighlight) ActiveMuscleColor else SilhouetteFront
    val backLegColor = if (pose.frontView) frontLegColor else SilhouetteBack
    val backArmColor = if (pose.frontView) frontArmColor else SilhouetteBack

    val leftShoulder = if (pose.frontView) {
        Offset(pose.shoulder.x - pose.shoulderHalfWidth, pose.shoulder.y + 1.5f)
    } else pose.shoulder
    val rightShoulder = if (pose.frontView) {
        Offset(pose.shoulder.x + pose.shoulderHalfWidth, pose.shoulder.y + 1.5f)
    } else pose.shoulder
    val leftHip = if (pose.frontView) {
        Offset(pose.hip.x - pose.hipHalfWidth, pose.hip.y + 2f)
    } else pose.hip
    val rightHip = if (pose.frontView) {
        Offset(pose.hip.x + pose.hipHalfWidth, pose.hip.y + 2f)
    } else pose.hip

    // 6. Anggota tubuh BELAKANG (atau KIRI pada tampak depan)
    if (!pose.frontView) {
        drawLeg(pt(leftHip), pt(pose.backKnee), pt(pose.backFoot), backLegColor, s, isBack = true)
        drawArm(pt(leftShoulder), pt(pose.backElbow), pt(pose.backHand), backArmColor, s, isBack = true)
    } else {
        drawLeg(pt(leftHip), pt(pose.backKnee), pt(pose.backFoot), backLegColor, s, isBack = false)
        drawLeg(pt(rightHip), pt(pose.frontKnee), pt(pose.frontFoot), frontLegColor, s, isBack = false)
    }

    // 7. TORSO & PINGGUL anatomis (berisi, bukan garis tipis!)
    if (pose.frontView) {
        drawFrontTorso(pose, s, ox, oy, torsoHighlight)
    } else {
        drawSideTorso(pose, s, ox, oy, torsoHighlight)
    }

    // 8. LEHER & KEPALA solid proporsional
    drawTaperedLimb(pt(pose.shoulder), pt(pose.neck), 3.4f * s, 2.8f * s, SilhouetteTorso)
    val headCenter = pt(pose.head)
    val headR = 7.4f * s
    drawCircle(color = SilhouetteFront, radius = headR, center = headCenter)
    // Highlight halus di bagian atas kepala agar tampak berdimensi
    drawCircle(
        color = Color(0x38FFFFFF),
        radius = headR * 0.48f,
        center = Offset(headCenter.x - headR * 0.2f, headCenter.y - headR * 0.25f)
    )

    // 9. Anggota tubuh DEPAN (atau kedua lengan pada tampak depan)
    if (pose.frontView) {
        drawArm(pt(leftShoulder), pt(pose.backElbow), pt(pose.backHand), backArmColor, s, isBack = false)
        drawArm(pt(rightShoulder), pt(pose.frontElbow), pt(pose.frontHand), frontArmColor, s, isBack = false)
    } else {
        drawLeg(pt(rightHip), pt(pose.frontKnee), pt(pose.frontFoot), frontLegColor, s, isBack = false)
        drawArm(pt(rightShoulder), pt(pose.frontElbow), pt(pose.frontHand), frontArmColor, s, isBack = false)
    }

    // 10. Peralatan di tangan (Dumbbell / Ab Wheel / Jump Rope depan)
    when (pose.prop) {
        PoseProp.DUMBBELL_BOTH -> {
            drawDumbbell(pt(pose.backHand), s, horizontal = true)
            drawDumbbell(pt(pose.frontHand), s, horizontal = true)
        }
        PoseProp.DUMBBELL_FRONT_ONLY -> {
            drawDumbbell(pt(pose.frontHand), s, horizontal = true)
        }
        PoseProp.DUMBBELL_GOBLET -> {
            val midHand = Offset(
                (pose.backHand.x + pose.frontHand.x) * 0.5f,
                (pose.backHand.y + pose.frontHand.y) * 0.5f
            )
            drawDumbbell(pt(midHand), s, horizontal = false)
        }
        PoseProp.AB_WHEEL -> {
            val wheelPos = pt(pose.frontHand)
            drawCircle(color = Color(0xFF1F2436), radius = 6.2f * s, center = wheelPos)
            drawCircle(
                color = Color(0xFF9B85FF),
                radius = 6.2f * s,
                center = wheelPos,
                style = Stroke(width = 2.4f * s)
            )
            drawCircle(color = ActiveMuscleColor, radius = 2.2f * s, center = wheelPos)
        }
        PoseProp.JUMP_ROPE -> {
            if (pose.ropePhase < 0.5f) {
                drawJumpRopeArc(pt(pose.backHand), pt(pose.frontHand), pose.ropePhase, s, front = true)
            }
        }
        PoseProp.RACKET -> {
            drawBadmintonRacket(pt(pose.frontElbow), pt(pose.frontHand), s)
        }
        PoseProp.BALL -> {
            drawSoccerBall(pose.frontFoot, s, ox, oy)
        }
        PoseProp.WATER_WAVES -> {
            drawWaterWaves(pose.ropePhase, s, ox, oy, frontLayer = true)
        }
        else -> Unit
    }
}

private fun DrawScope.drawFrontTorso(
    pose: HumanPose,
    s: Float,
    ox: Float,
    oy: Float,
    highlightCore: Boolean
) {
    fun pt(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    val sx = pose.shoulder.x
    val sy = pose.shoulder.y
    val hx = pose.hip.x
    val hy = pose.hip.y
    val sw = pose.shoulderHalfWidth
    val hw = pose.hipHalfWidth
    val ww = hw * 0.84f
    val wy = sy + (hy - sy) * 0.62f

    val torsoPath = Path().apply {
        moveTo(pt(sx - sw, sy).x, pt(sx - sw, sy).y)
        lineTo(pt(sx + sw, sy).x, pt(sx + sw, sy).y)
        quadraticTo(
            pt(sx + ww + 1f, wy).x, pt(sx + ww + 1f, wy).y,
            pt(hx + hw, hy + 2f).x, pt(hx + hw, hy + 2f).y
        )
        quadraticTo(
            pt(hx, hy + 6.5f).x, pt(hx, hy + 6.5f).y,
            pt(hx - hw, hy + 2f).x, pt(hx - hw, hy + 2f).y
        )
        quadraticTo(
            pt(sx - ww - 1f, wy).x, pt(sx - ww - 1f, wy).y,
            pt(sx - sw, sy).x, pt(sx - sw, sy).y
        )
        close()
    }
    drawPath(torsoPath, color = SilhouetteTorso)
    // Bahu bulat atletis
    drawCircle(SilhouetteTorso, radius = 4.4f * s, center = pt(sx - sw + 1.2f, sy + 1.8f))
    drawCircle(SilhouetteTorso, radius = 4.4f * s, center = pt(sx + sw - 1.2f, sy + 1.8f))
    if (highlightCore) {
        drawCircle(
            color = ActiveMuscleSoft,
            radius = 9f * s,
            center = pt((sx + hx) * 0.5f, (sy + hy) * 0.52f)
        )
    }
}

private fun DrawScope.drawSideTorso(
    pose: HumanPose,
    s: Float,
    ox: Float,
    oy: Float,
    highlightCore: Boolean
) {
    fun pt(o: Offset) = Offset(ox + o.x * s, oy + o.y * s)
    val sh = pt(pose.shoulder)
    val hp = pt(pose.hip)
    val ctrl = Offset(
        (sh.x + hp.x) * 0.5f + pose.spineBend.x * s,
        (sh.y + hp.y) * 0.5f + pose.spineBend.y * s
    )
    if (pose.spineBend == Offset.Zero) {
        drawTaperedLimb(sh, hp, 7.2f * s, 6.2f * s, SilhouetteTorso)
    } else {
        val spine = Path().apply {
            moveTo(sh.x, sh.y)
            quadraticTo(ctrl.x, ctrl.y, hp.x, hp.y)
        }
        drawPath(
            path = spine,
            color = SilhouetteTorso,
            style = Stroke(width = 11.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    // Sorotan otot inti / punggung saat aktif
    if (highlightCore) {
        drawCircle(
            color = if (pose.isIsometric) IsometricPulseColor.copy(alpha = 0.34f) else ActiveMuscleSoft,
            radius = 8.8f * s,
            center = ctrl
        )
    }
}

private fun DrawScope.drawLeg(
    hip: Offset,
    knee: Offset,
    foot: Offset,
    color: Color,
    s: Float,
    isBack: Boolean
) {
    val alphaFactor = if (isBack) 0.92f else 1f
    val c = color.copy(alpha = alphaFactor)
    // Paha (lebih lebar di pangkal pinggul, meruncing ke lutut)
    drawTaperedLimb(hip, knee, 5.2f * s, 3.8f * s, c)
    // Betis (meruncing dari lutut ke pergelangan kaki)
    drawTaperedLimb(knee, foot, 3.6f * s, 2.4f * s, c)
    // Sepatu / telapak kaki membulat
    drawOval(
        color = c,
        topLeft = Offset(foot.x - 3.6f * s, foot.y - 2.2f * s),
        size = Size(8.2f * s, 4.4f * s)
    )
}

private fun DrawScope.drawArm(
    shoulder: Offset,
    elbow: Offset,
    hand: Offset,
    color: Color,
    s: Float,
    isBack: Boolean
) {
    val c = color.copy(alpha = if (isBack) 0.9f else 1f)
    drawTaperedLimb(shoulder, elbow, 3.8f * s, 2.9f * s, c)
    drawTaperedLimb(elbow, hand, 2.8f * s, 2.1f * s, c)
    drawCircle(color = c, radius = 2.6f * s, center = hand)
}

/**
 * Menggambar segmen anggota tubuh meruncing (kapsul anatomis) dari `from` ke `to`
 * dengan ketebalan `rStart` -> `rEnd` sehingga tampil seperti siluet manusia solid.
 */
private fun DrawScope.drawTaperedLimb(
    from: Offset,
    to: Offset,
    rStart: Float,
    rEnd: Float,
    color: Color
) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val dist = hypot(dx, dy)
    if (dist < 0.01f) {
        drawCircle(color = color, radius = rStart, center = from)
        return
    }
    val nx = -dy / dist
    val ny = dx / dist
    val path = Path().apply {
        moveTo(from.x + nx * rStart, from.y + ny * rStart)
        lineTo(to.x + nx * rEnd, to.y + ny * rEnd)
        lineTo(to.x - nx * rEnd, to.y - ny * rEnd)
        lineTo(from.x - nx * rStart, from.y - ny * rStart)
        close()
    }
    drawPath(path, color = color)
    drawCircle(color = color, radius = rStart, center = from)
    drawCircle(color = color, radius = rEnd, center = to)
}

private fun DrawScope.drawDumbbell(center: Offset, s: Float, horizontal: Boolean) {
    if (horizontal) {
        val half = 5.4f * s
        drawLine(
            color = DumbbellBarColor,
            start = Offset(center.x - half, center.y),
            end = Offset(center.x + half, center.y),
            strokeWidth = 2.4f * s,
            cap = StrokeCap.Round
        )
        val pw = 3.2f * s
        val ph = 6.8f * s
        listOf(center.x - half, center.x + half).forEach { px ->
            drawRoundRect(
                color = DumbbellPlateColor,
                topLeft = Offset(px - pw * 0.5f, center.y - ph * 0.5f),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(1.2f * s, 1.2f * s)
            )
            drawRoundRect(
                color = DumbbellPlateRim,
                topLeft = Offset(px - pw * 0.5f, center.y - ph * 0.5f),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(1.2f * s, 1.2f * s),
                style = Stroke(width = 0.8f * s)
            )
        }
    } else {
        val half = 5.0f * s
        drawLine(
            color = DumbbellBarColor,
            start = Offset(center.x, center.y - half),
            end = Offset(center.x, center.y + half),
            strokeWidth = 2.4f * s,
            cap = StrokeCap.Round
        )
        val pw = 7.4f * s
        val ph = 3.2f * s
        listOf(center.y - half, center.y + half).forEach { py ->
            drawRoundRect(
                color = DumbbellPlateColor,
                topLeft = Offset(center.x - pw * 0.5f, py - ph * 0.5f),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(1.2f * s, 1.2f * s)
            )
        }
    }
}

private fun DrawScope.drawJumpRopeArc(
    leftHand: Offset,
    rightHand: Offset,
    ropePhase: Float,
    s: Float,
    front: Boolean
) {
    // 0 -> 0.5 tali mengayun lewat bawah kaki; 0.5 -> 1.0 mengayun lewat atas kepala
    val swing = sin(ropePhase * 2f * PI.toFloat())
    val midX = (leftHand.x + rightHand.x) * 0.5f
    val apexY = (leftHand.y + rightHand.y) * 0.5f + swing * 52f * s
    val path = Path().apply {
        moveTo(leftHand.x, leftHand.y)
        quadraticTo(midX, apexY, rightHand.x, rightHand.y)
    }
    drawPath(
        path = path,
        color = if (front) Color(0xCC9B85FF) else Color(0x559B85FF),
        style = Stroke(width = 2.1f * s, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawMotionArrow(
    from: Offset,
    to: Offset,
    bidirectional: Boolean,
    s: Float
) {
    drawLine(
        color = ArrowGuideColor,
        start = from,
        end = to,
        strokeWidth = 1.6f * s,
        cap = StrokeCap.Round,
        pathEffect = ArrowDashEffect
    )
    drawArrowHead(from, to, s)
    if (bidirectional) {
        drawArrowHead(to, from, s)
    }
}

private fun DrawScope.drawArrowHead(tail: Offset, tip: Offset, s: Float) {
    val angle = atan2((tip.y - tail.y).toDouble(), (tip.x - tail.x).toDouble())
    val headLen = 5.2f * s
    val spread = 0.52
    val p1 = Offset(
        tip.x - (headLen * cos(angle - spread)).toFloat(),
        tip.y - (headLen * sin(angle - spread)).toFloat()
    )
    val p2 = Offset(
        tip.x - (headLen * cos(angle + spread)).toFloat(),
        tip.y - (headLen * sin(angle + spread)).toFloat()
    )
    drawLine(ArrowGuideColor, tip, p1, strokeWidth = 1.7f * s, cap = StrokeCap.Round)
    drawLine(ArrowGuideColor, tip, p2, strokeWidth = 1.7f * s, cap = StrokeCap.Round)
}

private fun DrawScope.drawBicycle(phase01: Float, s: Float, ox: Float, oy: Float) {
    fun pt(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    val rearHub = pt(34f, 88f)
    val frontHub = pt(88f, 88f)
    val crank = pt(58f, 84f)
    val saddle = pt(44f, 64f)
    val headTube = pt(79f, 58f)
    val handlebar = pt(84f, 50f)
    val wheelR = 14.5f * s

    val tireColor = Color(0xAA9EA7C2)
    val spokeColor = Color(0x449B85FF)
    val frameColor = Color(0xCC9B85FF)

    // Roda belakang & depan + jari-jari berputar sesuai kayuhan
    val spin = phase01 * 2f * PI.toFloat()
    listOf(rearHub, frontHub).forEach { hub ->
        drawCircle(color = Color(0x220A0C12), radius = wheelR, center = hub)
        drawCircle(color = tireColor, radius = wheelR, center = hub, style = Stroke(width = 2.2f * s))
        for (i in 0 until 4) {
            val a = spin + i * (PI.toFloat() / 2f)
            drawLine(
                color = spokeColor,
                start = Offset(hub.x + cos(a) * wheelR * 0.9f, hub.y + sin(a) * wheelR * 0.9f),
                end = Offset(hub.x - cos(a) * wheelR * 0.9f, hub.y - sin(a) * wheelR * 0.9f),
                strokeWidth = 1.0f * s
            )
        }
        drawCircle(color = frameColor, radius = 2.2f * s, center = hub)
    }

    // Rangka sepeda
    drawLine(frameColor, rearHub, crank, strokeWidth = 2.1f * s, cap = StrokeCap.Round)
    drawLine(frameColor, rearHub, saddle, strokeWidth = 2.0f * s, cap = StrokeCap.Round)
    drawLine(frameColor, saddle, crank, strokeWidth = 2.2f * s, cap = StrokeCap.Round)
    drawLine(frameColor, saddle, headTube, strokeWidth = 2.2f * s, cap = StrokeCap.Round)
    drawLine(frameColor, crank, headTube, strokeWidth = 2.2f * s, cap = StrokeCap.Round)
    drawLine(frameColor, headTube, frontHub, strokeWidth = 2.0f * s, cap = StrokeCap.Round)
    drawLine(frameColor, headTube, handlebar, strokeWidth = 2.2f * s, cap = StrokeCap.Round)
    // Sadel & stang
    drawLine(ActiveMuscleColor, pt(39f, 64f), pt(49f, 64f), strokeWidth = 2.8f * s, cap = StrokeCap.Round)
    drawLine(ActiveMuscleColor, pt(81f, 50f), pt(88f, 50f), strokeWidth = 2.6f * s, cap = StrokeCap.Round)
    drawCircle(color = ActiveMuscleColor, radius = 2.6f * s, center = crank)
}

private fun DrawScope.drawWaterWaves(phase01: Float, s: Float, ox: Float, oy: Float, frontLayer: Boolean) {
    val shift = phase01 * 2f * PI.toFloat()
    val rows = if (frontLayer) listOf(76f to 0.55f, 88f to 0.42f) else listOf(69f to 0.34f, 82f to 0.25f)
    rows.forEachIndexed { idx, (baseY, alpha) ->
        val path = Path()
        val steps = 16
        for (i in 0..steps) {
            val x = 10f + (100f * i / steps)
            val y = baseY + sin(shift + i * 0.85f + idx * 1.4f) * 2.4f
            val px = ox + x * s
            val py = oy + y * s
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(
            path = path,
            color = Color(0xFF38BDF8).copy(alpha = alpha),
            style = Stroke(width = if (frontLayer) 2.2f * s else 1.7f * s, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawBadmintonRacket(elbow: Offset, hand: Offset, s: Float) {
    val dx = hand.x - elbow.x
    val dy = hand.y - elbow.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / dist
    val uy = dy / dist
    val shaftEnd = Offset(hand.x + ux * 10.5f * s, hand.y + uy * 10.5f * s)
    val headCenter = Offset(hand.x + ux * 16.5f * s, hand.y + uy * 16.5f * s)
    val headR = 5.6f * s

    drawLine(
        color = Color(0xFFD5DCEF),
        start = hand,
        end = shaftEnd,
        strokeWidth = 1.9f * s,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = Color(0x249B85FF),
        radius = headR,
        center = headCenter
    )
    drawCircle(
        color = ActiveMuscleColor,
        radius = headR,
        center = headCenter,
        style = Stroke(width = 1.8f * s)
    )
    // Senar raket tipis
    drawLine(
        color = Color(0x66FFFFFF),
        start = Offset(headCenter.x - headR * 0.7f, headCenter.y),
        end = Offset(headCenter.x + headR * 0.7f, headCenter.y),
        strokeWidth = 0.8f * s
    )
    drawLine(
        color = Color(0x66FFFFFF),
        start = Offset(headCenter.x, headCenter.y - headR * 0.7f),
        end = Offset(headCenter.x, headCenter.y + headR * 0.7f),
        strokeWidth = 0.8f * s
    )
}

private fun DrawScope.drawSoccerBall(frontFoot: Offset, s: Float, ox: Float, oy: Float) {
    val kickProgress = ((frontFoot.x - 54f) / 28f).coerceIn(0f, 1f)
    val cx = ox + (89f + kickProgress * 12f) * s
    val cy = oy + (97.5f - kickProgress * 5.5f) * s
    val r = 6.2f * s
    val center = Offset(cx, cy)

    drawCircle(color = Color(0xFFF3F5FC), radius = r, center = center)
    drawCircle(color = Color(0xFF2B3148), radius = r * 0.34f, center = center)
    drawCircle(color = Color(0xFF2B3148), radius = r * 0.22f, center = Offset(cx + r * 0.58f, cy - r * 0.38f))
    drawCircle(color = Color(0xFF2B3148), radius = r * 0.22f, center = Offset(cx - r * 0.56f, cy - r * 0.32f))
    drawCircle(color = Color(0xFF2B3148), radius = r * 0.22f, center = Offset(cx + r * 0.2f, cy + r * 0.66f))
    drawCircle(
        color = ActiveMuscleColor.copy(alpha = 0.85f),
        radius = r,
        center = center,
        style = Stroke(width = 1.3f * s)
    )
}
