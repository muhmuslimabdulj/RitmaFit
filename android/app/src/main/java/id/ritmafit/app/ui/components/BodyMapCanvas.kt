package id.ritmafit.app.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import id.ritmafit.app.engine.LoadAndPlateauEngine
import id.ritmafit.app.model.MuscleGroup
import id.ritmafit.app.ui.theme.RfColors

private val BodyMapDashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
private val SpotlightColors = listOf(Color(0x527C5CFF), Color(0x107C5CFF), Color.Transparent)

/**
 * Interactive Body Map 2D Vector (Depan / Belakang) berbasis Canvas ringan dengan drawWithCache.
 * Visualisasi beban latihan 7 hari — bukan body scan 3D medis.
 */
@Composable
fun BodyMapCanvas(
    regions: Map<MuscleGroup, LoadAndPlateauEngine.MuscleLoadItem>,
    isFront: Boolean,
    selectedMuscle: MuscleGroup?,
    onSelectMuscle: (MuscleGroup) -> Unit,
    modifier: Modifier = Modifier
        .width(206.dp)
        .height(276.dp)
) {
    fun colorsFor(mg: MuscleGroup): Pair<Color, Color> {
        val pct = regions[mg]?.pct ?: 0
        val sel = selectedMuscle == mg
        return when {
            sel -> Color(0xE6FF6A1A) to Color(0xFFFFB07A)
            pct >= 70 -> Color(0xCCFF6A1A) to Color(0xFFFF985C)
            pct >= 35 -> Color(0xBA8B5CF6) to Color(0xFFC4B5FD)
            pct > 0 -> Color(0x5E7C5CFF) to Color(0xFF8B74FF)
            else -> Color(0xBF2A2E3F) to Color(0x20FFFFFF)
        }
    }

    Spacer(
        modifier = modifier
            .pointerInput(isFront) {
                detectTapGestures { tap ->
                    val nx = (tap.x / size.width) * 200f
                    val ny = (tap.y / size.height) * 272f
                    val hit = when {
                        ny in 50f..70f && nx in 62f..138f && (nx < 82f || nx > 118f) -> MuscleGroup.BAHU
                        ny in 68f..142f && (nx < 77f || nx > 123f) -> MuscleGroup.LENGAN
                        isFront && ny in 52f..78f && nx in 82f..118f -> MuscleGroup.DADA
                        isFront && ny in 78f..120f && nx in 82f..118f -> MuscleGroup.CORE
                        !isFront && ny in 52f..115f && nx in 78f..122f -> MuscleGroup.PUNGGUNG
                        !isFront && ny in 115f..145f && nx in 78f..122f -> MuscleGroup.GLUTE
                        ny in 132f..190f && nx in 76f..124f -> MuscleGroup.PAHA
                        ny in 196f..244f && nx in 76f..124f -> MuscleGroup.BETIS
                        else -> null
                    }
                    if (hit != null) onSelectMuscle(hit)
                }
            }
            .drawWithCache {
                val sx = size.width / 200f
                val sy = size.height / 272f
                fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)
                fun sz(w: Float, h: Float) = Size(w * sx, h * sy)
                fun buildPoly(vararg pts: Pair<Float, Float>): Path = Path().apply {
                    pts.forEachIndexed { idx, (x, y) ->
                        if (idx == 0) moveTo(x * sx, y * sy) else lineTo(x * sx, y * sy)
                    }
                    close()
                }

                val spotlightBrush = Brush.radialGradient(
                    colors = SpotlightColors,
                    center = pt(100f, 132f),
                    radius = 112f * sx
                )
                val stroke11 = Stroke(width = 1.1.dp.toPx())
                val stroke10 = Stroke(width = 1.dp.toPx())
                val dashedOrbitStroke = Stroke(width = 0.9.dp.toPx(), pathEffect = BodyMapDashEffect)
                val coreLineW = 1.2.dp.toPx()
                val backLineW = 1.3.dp.toPx()
                val dotRadius = 3.2.dp.toPx()

                val shLeft = buildPoly(68f to 58f, 84f to 52f, 84f to 68f, 64f to 68f)
                val shRight = buildPoly(132f to 58f, 116f to 52f, 116f to 68f, 136f to 68f)
                val armUL = buildPoly(63f to 70f, 76f to 70f, 71f to 106f, 58f to 106f)
                val armUR = buildPoly(137f to 70f, 124f to 70f, 129f to 106f, 142f to 106f)
                val armLL = buildPoly(58f to 109f, 69f to 109f, 64f to 139f, 55f to 137f)
                val armLR = buildPoly(142f to 109f, 131f to 109f, 136f to 139f, 145f to 137f)

                val chestPath = if (isFront) buildPoly(84f to 53f, 116f to 53f, 118f to 76f, 100f to 80f, 82f to 76f) else null
                val pelvisPath = if (isFront) buildPoly(82f to 120f, 118f to 120f, 114f to 132f, 86f to 132f) else null
                val backPath = if (!isFront) buildPoly(84f to 53f, 116f to 53f, 121f to 76f, 113f to 114f, 87f to 114f, 79f to 76f) else null
                val glutePath = if (!isFront) buildPoly(81f to 117f, 119f to 117f, 122f to 141f, 100f to 145f, 78f to 141f) else null

                val thighTop = if (isFront) 132f else 144f
                val thighL = buildPoly(80f to thighTop, 98f to thighTop, 95f to 186f, 78f to 184f)
                val thighR = buildPoly(120f to thighTop, 102f to thighTop, 105f to 186f, 122f to 184f)
                val calfL = buildPoly(78f to 199f, 94f to 199f, 91f to 240f, 81f to 240f)
                val calfR = buildPoly(122f to 199f, 106f to 199f, 109f to 240f, 119f to 240f)

                onDrawBehind {
                    fun drawRegion(path: Path, fill: Color, stroke: Color) {
                        drawPath(path, color = fill)
                        drawPath(path, color = stroke, style = stroke11)
                    }

                    // Spotlight radial
                    drawOval(brush = spotlightBrush, topLeft = pt(14f, 14f), size = sz(172f, 236f))

                    // Orbit lantai
                    drawOval(Color(0x5CFF7A2F), topLeft = pt(24f, 232f), size = sz(152f, 32f), style = stroke11)
                    drawOval(Color(0x387C5CFF), topLeft = pt(46f, 238f), size = sz(108f, 20f), style = dashedOrbitStroke)
                    drawCircle(RfColors.Orange, radius = dotRadius, center = pt(100f, 264f))

                    // Kepala & leher
                    drawCircle(Color(0xFF2A2E3F), radius = 14f * sx, center = pt(100f, 30f))
                    drawCircle(Color(0x28FFFFFF), radius = 14f * sx, center = pt(100f, 30f), style = stroke10)
                    drawRoundRect(Color(0xFF262A39), pt(94f, 43f), sz(12f, 10f), CornerRadius(4f * sx, 4f * sy))

                    // Bahu
                    val (shF, shS) = colorsFor(MuscleGroup.BAHU)
                    drawRegion(shLeft, shF, shS)
                    drawRegion(shRight, shF, shS)

                    // Lengan kiri & kanan
                    val (arF, arS) = colorsFor(MuscleGroup.LENGAN)
                    drawRegion(armUL, arF, arS)
                    drawRegion(armUR, arF, arS)
                    drawRegion(armLL, arF, arS)
                    drawRegion(armLR, arF, arS)
                    drawCircle(Color(0xFF252836), 5f * sx, pt(58f, 144f))
                    drawCircle(Color(0xFF252836), 5f * sx, pt(142f, 144f))

                    if (isFront) {
                        val (chF, chS) = colorsFor(MuscleGroup.DADA)
                        chestPath?.let { drawRegion(it, chF, chS) }
                        val (coF, coS) = colorsFor(MuscleGroup.CORE)
                        drawRoundRect(coF, pt(83f, 79f), sz(34f, 39f), CornerRadius(8f * sx, 8f * sy))
                        drawRoundRect(coS, pt(83f, 79f), sz(34f, 39f), CornerRadius(8f * sx, 8f * sy), style = stroke11)
                        drawLine(Color(0x550B0C10), pt(90f, 92f), pt(110f, 92f), coreLineW)
                        drawLine(Color(0x550B0C10), pt(90f, 104f), pt(110f, 104f), coreLineW)
                        drawLine(Color(0x550B0C10), pt(100f, 82f), pt(100f, 115f), coreLineW)
                        pelvisPath?.let { drawRegion(it, Color(0xFF25293A), Color(0x18FFFFFF)) }
                    } else {
                        val (bkF, bkS) = colorsFor(MuscleGroup.PUNGGUNG)
                        backPath?.let { drawRegion(it, bkF, bkS) }
                        drawLine(Color(0x660B0C10), pt(100f, 58f), pt(100f, 110f), backLineW)
                        val (glF, glS) = colorsFor(MuscleGroup.GLUTE)
                        glutePath?.let { drawRegion(it, glF, glS) }
                        drawLine(Color(0x660B0C10), pt(100f, 119f), pt(100f, 141f), backLineW)
                    }

                    // Paha
                    val (thF, thS) = colorsFor(MuscleGroup.PAHA)
                    drawRegion(thighL, thF, thS)
                    drawRegion(thighR, thF, thS)

                    // Lutut
                    drawCircle(Color(0xFF232737), 5.5f * sx, pt(86f, 191f))
                    drawCircle(Color(0xFF232737), 5.5f * sx, pt(114f, 191f))

                    // Betis
                    val (caF, caS) = colorsFor(MuscleGroup.BETIS)
                    drawRegion(calfL, caF, caS)
                    drawRegion(calfR, caF, caS)

                    // Telapak kaki
                    drawOval(Color(0xFF252836), pt(75f, 242f), sz(16f, 8f))
                    drawOval(Color(0xFF252836), pt(109f, 242f), sz(16f, 8f))
                }
            }
    )
}
