package id.ritmafit.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val PoseContainerShape = RoundedCornerShape(16.dp)
private val PoseBgBrush = Brush.radialGradient(listOf(Color(0x287C5CFF), Color(0xAA0B0C10)))
private val PoseDashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
private val PoseBodyColor = Color(0xFFE8EAF3)
private val PoseDimColor = Color(0xFF6E748D)
private val PoseOrangeColor = Color(0xFFFF7A2F)
private val PosePurpleColor = Color(0xFF9B7BFF)

/**
 * Ilustrasi pose ringan berbasis Compose Canvas untuk 20 gerakan inti.
 * Sengaja statis (tanpa animasi infinite) agar scroll katalog 20 gerakan tetap 60–120 fps.
 */
@Composable
fun ExercisePoseVisual(
    exerciseId: String,
    modifier: Modifier = Modifier
) {
    val body = PoseBodyColor
    val dim = PoseDimColor
    val orange = PoseOrangeColor
    val purple = PosePurpleColor

    Box(
        modifier = modifier
            .clip(PoseContainerShape)
            .background(PoseBgBrush)
            .border(1.dp, Color(0x14FFFFFF), PoseContainerShape)
            .padding(4.dp)
    ) {
        Spacer(modifier = Modifier.fillMaxSize().drawWithCache {
            val sx = size.width / 120f
            val sy = size.height / 120f
            val cachedPath: Path? = when (exerciseId) {
                "jump-rope" -> Path().apply {
                    moveTo(40f * sx, 56f * sy)
                    cubicTo(22f * sx, 104f * sy, 98f * sx, 104f * sy, 80f * sx, 56f * sy)
                }
                "tummy-trimmer" -> Path().apply {
                    moveTo(68f * sx, 60f * sy)
                    quadraticTo(50f * sx, 56f * sy, 38f * sx, 78f * sy)
                }
                "superman-hold" -> Path().apply {
                    moveTo(22f * sx, 72f * sy)
                    quadraticTo(60f * sx, 98f * sy, 96f * sx, 66f * sy)
                }
                "cat-cow" -> Path().apply {
                    moveTo(80f * sx, 66f * sy)
                    quadraticTo(58f * sx, 46f * sy, 38f * sx, 66f * sy)
                }
                else -> null
            }
            val headStroke = Stroke(width = 2.8f * sx)
            val ropeStroke = Stroke(2f * sx, pathEffect = PoseDashEffect)
            val spineStroke = Stroke(3.4f * sx, cap = StrokeCap.Round)
            val arcStroke = Stroke(3.6f * sx, cap = StrokeCap.Round)
            val wheelStroke = Stroke(2.4f * sx)
            val boxStroke = Stroke(1.5f * sx)

            onDrawBehind {
            fun p(x: Float, y: Float) = Offset(x * sx, y * sy)
            val w = 3.2f * sx
            fun seg(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = body, sw: Float = w) {
                drawLine(c, p(x1, y1), p(x2, y2), strokeWidth = sw, cap = StrokeCap.Round)
            }
            fun head(x: Float, y: Float, r: Float = 7.5f) {
                drawCircle(body, r * sx, p(x, y), style = headStroke)
            }

            // Garis lantai
            drawOval(Color(0x247C5CFF), p(26f, 97f), Size(68f * sx, 10f * sy))
            drawLine(Color(0x1FFFFFFF), p(18f, 102f), p(102f, 102f), 1.4f * sx, StrokeCap.Round)

            when (exerciseId) {
                "jump-rope" -> {
                    head(60f, 28f); seg(60f, 36f, 60f, 66f)
                    seg(60f, 44f, 44f, 56f, orange); seg(60f, 44f, 76f, 56f, orange)
                    seg(60f, 66f, 50f, 92f); seg(60f, 66f, 70f, 92f)
                    cachedPath?.let { drawPath(it, purple, style = ropeStroke) }
                }
                "jogging-lari" -> {
                    head(64f, 28f); seg(62f, 36f, 56f, 66f)
                    seg(60f, 44f, 78f, 50f, orange); seg(78f, 50f, 85f, 42f, orange)
                    seg(60f, 44f, 42f, 56f, dim)
                    seg(56f, 66f, 74f, 78f, orange); seg(74f, 78f, 70f, 98f, orange)
                    seg(56f, 66f, 42f, 84f); seg(42f, 84f, 28f, 90f)
                }
                "brisk-walk" -> {
                    head(60f, 28f); seg(60f, 36f, 58f, 67f)
                    seg(59f, 44f, 73f, 58f, purple); seg(59f, 44f, 45f, 58f, dim)
                    seg(58f, 67f, 72f, 98f, orange); seg(58f, 67f, 44f, 98f)
                }
                "high-knees" -> {
                    head(58f, 26f); seg(58f, 34f, 58f, 65f)
                    seg(58f, 43f, 74f, 52f, purple); seg(74f, 52f, 74f, 41f, purple)
                    seg(58f, 43f, 44f, 54f, dim)
                    seg(58f, 65f, 78f, 65f, orange); seg(78f, 65f, 78f, 88f, orange)
                    seg(58f, 65f, 52f, 98f)
                }
                "jumping-jacks" -> {
                    head(60f, 29f); seg(60f, 37f, 60f, 66f)
                    seg(60f, 44f, 36f, 24f, orange); seg(60f, 44f, 84f, 24f, orange)
                    seg(60f, 66f, 38f, 98f, purple); seg(60f, 66f, 82f, 98f, purple)
                }
                "shadow-boxing" -> {
                    head(52f, 29f); seg(52f, 37f, 50f, 67f)
                    seg(52f, 44f, 88f, 42f, orange)
                    drawCircle(orange, 4.2f * sx, p(90f, 42f))
                    seg(52f, 46f, 62f, 48f, purple); seg(62f, 48f, 58f, 36f, purple)
                    seg(50f, 67f, 38f, 98f); seg(50f, 67f, 68f, 98f)
                }
                "mountain-climbers" -> {
                    head(88f, 60f, 6.5f); seg(82f, 64f, 40f, 74f)
                    seg(80f, 66f, 82f, 100f, purple)
                    seg(40f, 74f, 60f, 80f, orange); seg(60f, 80f, 50f, 100f, orange)
                    seg(40f, 74f, 22f, 100f, dim)
                }
                "burpee-low-impact" -> {
                    head(60f, 30f); seg(60f, 38f, 54f, 68f)
                    seg(58f, 45f, 44f, 24f, orange); seg(58f, 45f, 74f, 24f, orange)
                    seg(54f, 68f, 68f, 82f, purple); seg(68f, 82f, 64f, 100f, purple)
                    seg(54f, 68f, 40f, 84f, purple); seg(40f, 84f, 46f, 100f, purple)
                }
                "tummy-trimmer" -> {
                    head(72f, 54f, 7f)
                    cachedPath?.let { drawPath(it, body, style = spineStroke) }
                    seg(62f, 60f, 88f, 94f, orange)
                    drawCircle(purple, 5.2f * sx, p(88f, 95f), style = wheelStroke)
                    seg(38f, 78f, 42f, 98f, dim); seg(42f, 98f, 22f, 98f, dim)
                }
                "push-up" -> {
                    head(92f, 64f, 6.5f); seg(85f, 68f, 26f, 86f)
                    seg(80f, 70f, 84f, 86f, orange); seg(84f, 86f, 80f, 100f, orange)
                    seg(26f, 86f, 22f, 100f, purple)
                }
                "incline-knee-push-up" -> {
                    drawRoundRect(Color(0x287C5CFF), p(76f, 76f), Size(26f * sx, 26f * sy))
                    drawRoundRect(purple, p(76f, 76f), Size(26f * sx, 26f * sy), style = boxStroke)
                    head(88f, 44f, 6.5f); seg(83f, 49f, 34f, 82f)
                    seg(78f, 54f, 84f, 76f, orange)
                    seg(34f, 82f, 26f, 98f, dim); seg(26f, 98f, 40f, 98f, dim)
                }
                "bodyweight-squat" -> {
                    head(62f, 34f); seg(60f, 42f, 46f, 68f)
                    seg(58f, 48f, 84f, 48f, purple)
                    seg(46f, 68f, 70f, 74f, orange); seg(70f, 74f, 60f, 100f, orange)
                }
                "reverse-lunge" -> {
                    head(60f, 30f); seg(60f, 38f, 60f, 66f)
                    seg(60f, 46f, 48f, 56f, dim); seg(60f, 46f, 72f, 56f, dim)
                    seg(60f, 66f, 80f, 68f, orange); seg(80f, 68f, 80f, 100f, orange)
                    seg(60f, 66f, 44f, 86f, purple); seg(44f, 86f, 28f, 96f, purple)
                }
                "glute-bridge" -> {
                    head(28f, 90f, 6.5f)
                    seg(34f, 92f, 66f, 64f, orange, 3.6f * sx)
                    seg(66f, 64f, 88f, 72f, purple, 3.6f * sx)
                    seg(88f, 72f, 90f, 100f)
                    seg(38f, 96f, 72f, 96f, dim, 2.4f * sx)
                }
                "plank" -> {
                    head(92f, 70f, 6.5f); seg(86f, 74f, 26f, 86f, orange, 3.6f * sx)
                    seg(82f, 76f, 80f, 96f, purple); seg(80f, 96f, 94f, 96f, purple)
                    seg(26f, 86f, 24f, 100f)
                }
                "side-plank" -> {
                    head(88f, 52f, 6.5f); seg(82f, 56f, 28f, 96f, orange, 3.6f * sx)
                    seg(78f, 62f, 78f, 98f, purple); seg(76f, 60f, 68f, 30f)
                }
                "dead-bug" -> {
                    head(32f, 88f, 6.5f); seg(38f, 90f, 78f, 90f)
                    seg(48f, 88f, 48f, 54f, purple); seg(52f, 88f, 76f, 72f, orange)
                    seg(78f, 90f, 78f, 64f, purple); seg(78f, 64f, 96f, 64f, purple)
                    seg(78f, 90f, 102f, 84f, orange)
                }
                "superman-hold" -> {
                    head(82f, 70f, 6.5f)
                    cachedPath?.let { drawPath(it, orange, style = arcStroke) }
                    seg(78f, 74f, 98f, 62f, purple)
                }
                "cat-cow" -> {
                    head(86f, 60f, 6.5f)
                    cachedPath?.let { drawPath(it, purple, style = arcStroke) }
                    seg(78f, 68f, 80f, 100f); seg(38f, 66f, 38f, 100f, orange); seg(38f, 98f, 22f, 98f, dim)
                }
                "dumbbell-bicep-curl" -> {
                    fun db(x: Float, y: Float) {
                        seg(x - 5f, y, x + 5f, y, purple, 2.2f * sx)
                        drawCircle(orange, 2.8f * sx, p(x - 5f, y))
                        drawCircle(orange, 2.8f * sx, p(x + 5f, y))
                    }
                    head(60f, 26f); seg(60f, 34f, 60f, 66f)
                    seg(60f, 43f, 46f, 56f, orange); seg(46f, 56f, 48f, 41f, orange); db(48f, 39f)
                    seg(60f, 43f, 74f, 56f, orange); seg(74f, 56f, 72f, 41f, orange); db(72f, 39f)
                    seg(60f, 66f, 50f, 98f); seg(60f, 66f, 70f, 98f)
                }
                "dumbbell-shoulder-press" -> {
                    fun db(x: Float, y: Float) {
                        seg(x - 5f, y, x + 5f, y, purple, 2.2f * sx)
                        drawCircle(orange, 2.8f * sx, p(x - 5f, y))
                        drawCircle(orange, 2.8f * sx, p(x + 5f, y))
                    }
                    head(60f, 32f); seg(60f, 40f, 60f, 68f)
                    seg(60f, 46f, 42f, 36f, orange); seg(42f, 36f, 42f, 18f, orange); db(42f, 16f)
                    seg(60f, 46f, 78f, 36f, orange); seg(78f, 36f, 78f, 18f, orange); db(78f, 16f)
                    seg(60f, 68f, 50f, 98f); seg(60f, 68f, 70f, 98f)
                }
                "dumbbell-bent-over-row" -> {
                    fun db(x: Float, y: Float) {
                        seg(x - 4f, y, x + 4f, y, purple, 2.2f * sx)
                        drawCircle(orange, 3f * sx, p(x - 4f, y))
                        drawCircle(orange, 3f * sx, p(x + 4f, y))
                    }
                    head(84f, 38f, 6.5f); seg(79f, 44f, 48f, 64f, orange, 3.6f * sx)
                    seg(70f, 50f, 64f, 74f, purple); db(64f, 77f)
                    seg(48f, 64f, 54f, 82f); seg(54f, 82f, 48f, 99f)
                }
                "dumbbell-floor-press" -> {
                    fun db(x: Float, y: Float) {
                        seg(x - 6f, y, x + 6f, y, purple, 2.4f * sx)
                        drawCircle(orange, 3f * sx, p(x - 6f, y))
                        drawCircle(orange, 3f * sx, p(x + 6f, y))
                    }
                    head(30f, 88f, 6.5f); seg(36f, 91f, 72f, 91f)
                    seg(48f, 91f, 48f, 54f, orange, 3.4f * sx); db(48f, 51f)
                    seg(72f, 91f, 84f, 74f); seg(84f, 74f, 96f, 99f)
                }
                "dumbbell-goblet-squat" -> {
                    head(62f, 34f); seg(60f, 42f, 46f, 68f)
                    seg(58f, 48f, 74f, 48f, purple)
                    drawCircle(orange, 3.6f * sx, p(76f, 45f))
                    drawCircle(orange, 3.6f * sx, p(76f, 53f))
                    seg(76f, 45f, 76f, 53f, purple, 2.4f * sx)
                    seg(46f, 68f, 70f, 74f, orange); seg(70f, 74f, 60f, 100f, orange)
                }
                "dumbbell-rdl" -> {
                    fun db(x: Float, y: Float) {
                        seg(x - 5f, y, x + 5f, y, purple, 2.2f * sx)
                        drawCircle(orange, 2.8f * sx, p(x - 5f, y))
                        drawCircle(orange, 2.8f * sx, p(x + 5f, y))
                    }
                    head(88f, 40f, 6.5f); seg(82f, 45f, 46f, 62f, orange, 3.6f * sx)
                    seg(74f, 48f, 72f, 82f, purple); db(72f, 85f)
                    seg(46f, 62f, 52f, 99f)
                }
                "dumbbell-lateral-raise" -> {
                    fun db(x: Float, y: Float) {
                        seg(x, y - 4f, x, y + 4f, purple, 2.2f * sx)
                        drawCircle(orange, 2.6f * sx, p(x, y - 4f))
                        drawCircle(orange, 2.6f * sx, p(x, y + 4f))
                    }
                    head(60f, 28f); seg(60f, 36f, 60f, 66f)
                    seg(60f, 44f, 26f, 44f, orange); db(23f, 44f)
                    seg(60f, 44f, 94f, 44f, orange); db(97f, 44f)
                    seg(60f, 66f, 50f, 98f); seg(60f, 66f, 70f, 98f)
                }
                "dumbbell-tricep-extension" -> {
                    head(60f, 34f); seg(60f, 42f, 60f, 68f)
                    seg(60f, 46f, 52f, 24f, orange); seg(60f, 46f, 68f, 24f, orange)
                    seg(52f, 24f, 60f, 18f, purple); seg(68f, 24f, 60f, 18f, purple)
                    drawCircle(orange, 3.2f * sx, p(56f, 16f))
                    drawCircle(orange, 3.2f * sx, p(64f, 16f))
                    seg(60f, 68f, 50f, 98f); seg(60f, 68f, 70f, 98f)
                }
                else -> { // worlds-greatest-stretch
                    head(72f, 48f, 6.5f); seg(68f, 54f, 46f, 74f)
                    seg(66f, 56f, 66f, 26f, orange); seg(66f, 56f, 76f, 98f, dim)
                    seg(46f, 74f, 84f, 74f, purple); seg(84f, 74f, 84f, 100f, purple)
                    seg(46f, 74f, 22f, 98f)
                }
            }
            }
        })
    }
}
