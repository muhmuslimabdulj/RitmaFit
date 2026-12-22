package id.ritmafit.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.engine.WeightTrendEngine
import id.ritmafit.app.model.TrackPoint
import id.ritmafit.app.model.WeightUnit
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.tabularStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 3 Cincin Konsentris Ringan (Canvas native, tanpa animasi berat berulang).
 */
@Composable
fun ConcentricRingsCanvas(
    outerPct: Int,
    middlePct: Int,
    innerPct: Int,
    centerAvgPct: Int,
    size: Dp = 186.dp
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeW = this.size.minDimension * 0.074f
            val rings = listOf(
                Triple(outerPct, RfColors.Orange, RfColors.Orange.copy(alpha = 0.14f)),
                Triple(middlePct, RfColors.Violet, RfColors.Violet.copy(alpha = 0.14f)),
                Triple(innerPct, RfColors.IndigoRing, RfColors.IndigoRing.copy(alpha = 0.14f))
            )
            rings.forEachIndexed { i, (pct, color, track) ->
                val inset = strokeW * (0.7f + i * 1.38f)
                val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = track,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                val sweep = (pct.coerceIn(0, 100) / 100f) * 360f
                if (sweep > 0f) {
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "$centerAvgPct%", style = tabularStyle(22f, FontWeight.Medium, RfColors.TextPrimary))
            Text(
                text = "7 HARI",
                fontSize = 10.sp,
                letterSpacing = 0.9.sp,
                color = RfColors.TextMuted
            )
        }
    }
}

/**
 * Segmented Progress Bar bergaya kartu "Fitness Test" dari referensi UI.
 */
@Composable
fun SegmentedProgressBar(
    ratio: Float,
    segments: Int = 12,
    labelLeft: String? = null,
    labelRight: String? = null,
    modifier: Modifier = Modifier
) {
    val clamped = ratio.coerceIn(0f, 1f)
    val activeIdx = min(segments - 1, (clamped * segments).toInt())

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
        ) {
            val gap = 4.dp.toPx()
            val segW = (size.width - gap * (segments - 1)) / segments
            val barH = 11.dp.toPx()
            val topY = 8.dp.toPx()
            for (i in 0 until segments) {
                val x = i * (segW + gap)
                val col = when {
                    i > activeIdx -> Color(0x14FFFFFF)
                    i < (segments * 0.45f).toInt() -> RfColors.Orange
                    i < (segments * 0.78f).toInt() -> RfColors.Purple
                    else -> RfColors.Warn
                }
                drawRoundRect(
                    color = col,
                    topLeft = Offset(x, topY),
                    size = Size(segW, barH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                if (i == activeIdx) {
                    val cx = x + segW / 2f
                    val tri = Path().apply {
                        moveTo(cx - 4.dp.toPx(), 1.dp.toPx())
                        lineTo(cx + 4.dp.toPx(), 1.dp.toPx())
                        lineTo(cx, 6.dp.toPx())
                        close()
                    }
                    drawPath(tri, color = RfColors.OrangeBright)
                }
            }
        }
        if (labelLeft != null || labelRight != null) {
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(labelLeft.orEmpty(), fontSize = 10.5.sp, color = RfColors.TextMuted)
                Text(labelRight.orEmpty(), fontSize = 10.5.sp, color = RfColors.TextMuted)
            }
        }
    }
}

/**
 * Grafik Tren Berat Interaktif (Raw dots, EMA-7 oranye, EMA-14 ungu, SMA-7 putus-putus, target line).
 */
@Composable
fun WeightTrendChart(
    points: List<WeightTrendEngine.TrendPoint>,
    unit: WeightUnit,
    shortGoalKg: Double?,
    showSma: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit
) {
    if (points.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            Text(
                "Belum ada data berat untuk digambar.",
                color = RfColors.TextMuted,
                fontSize = 13.sp
            )
        }
        return
    }

    val allVals = mutableListOf<Double>()
    points.forEach {
        allVals.add(UnitFormatter.fromKg(it.weightKg, unit))
        allVals.add(UnitFormatter.fromKg(it.ema7, unit))
        allVals.add(UnitFormatter.fromKg(it.ema14, unit))
    }
    val goalVal = shortGoalKg?.let { UnitFormatter.fromKg(it, unit) }
    if (goalVal != null && points.size >= 3) {
        val lo = allVals.minOrNull() ?: goalVal
        val hi = allVals.maxOrNull() ?: goalVal
        val maxSpan = if (unit == WeightUnit.LB) 14.0 else 6.5
        if (abs(goalVal - lo) <= maxSpan || abs(goalVal - hi) <= maxSpan) allVals.add(goalVal)
    }

    var minV = allVals.minOrNull() ?: 60.0
    var maxV = allVals.maxOrNull() ?: 80.0
    val margin = max(if (unit == WeightUnit.LB) 1.0 else 0.45, (maxV - minV) * 0.16)
    minV -= margin
    maxV += margin
    val spanV = max(0.5, maxV - minV)

    Column(Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val padL = 42.dp.toPx()
                        val padR = 12.dp.toPx()
                        val innerW = max(1f, size.width - padL - padR)
                        val ratio = ((offset.x - padL) / innerW).coerceIn(0f, 1f)
                        val idx = if (points.size <= 1) 0 else (ratio * (points.size - 1)).roundToInt()
                        onSelectIndex(idx.coerceIn(0, points.lastIndex))
                    }
                }
        ) {
            val padL = 42.dp.toPx()
            val padR = 12.dp.toPx()
            val padT = 14.dp.toPx()
            val padB = 18.dp.toPx()
            val innerW = max(1f, size.width - padL - padR)
            val innerH = max(1f, size.height - padT - padB)

            fun xOf(i: Int): Float =
                if (points.size == 1) padL + innerW / 2f
                else padL + (i.toFloat() / (points.size - 1)) * innerW

            fun yOf(rawKg: Double): Float {
                val v = UnitFormatter.fromKg(rawKg, unit)
                return padT + (((maxV - v) / spanV).toFloat()) * innerH
            }

            // Gridlines
            for (g in 0..3) {
                val y = padT + (innerH * g) / 3f
                drawLine(Color(0x11FFFFFF), Offset(padL, y), Offset(size.width - padR, y), 1.dp.toPx())
            }

            // Short goal dashed line
            if (goalVal != null && goalVal in minV..maxV) {
                val gy = padT + (((maxV - goalVal) / spanV).toFloat()) * innerH
                drawLine(
                    color = RfColors.Orange.copy(alpha = 0.45f),
                    start = Offset(padL, gy),
                    end = Offset(size.width - padR, gy),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            }

            // Area fill under EMA-7
            val ema7Path = Path()
            val areaPath = Path()
            val ema14Path = Path()
            val sma7Path = Path()

            points.forEachIndexed { i, pt ->
                val x = xOf(i)
                val y7 = yOf(pt.ema7)
                val y14 = yOf(pt.ema14)
                val ySma = yOf(pt.sma7)
                if (i == 0) {
                    ema7Path.moveTo(x, y7)
                    areaPath.moveTo(x, y7)
                    ema14Path.moveTo(x, y14)
                    sma7Path.moveTo(x, ySma)
                } else {
                    ema7Path.lineTo(x, y7)
                    areaPath.lineTo(x, y7)
                    ema14Path.lineTo(x, y14)
                    sma7Path.lineTo(x, ySma)
                }
            }
            areaPath.lineTo(xOf(points.lastIndex), padT + innerH)
            areaPath.lineTo(xOf(0), padT + innerH)
            areaPath.close()

            drawPath(
                areaPath,
                brush = Brush.verticalGradient(
                    listOf(RfColors.Orange.copy(alpha = 0.24f), Color.Transparent),
                    startY = padT,
                    endY = padT + innerH
                )
            )
            if (showSma) {
                drawPath(
                    sma7Path,
                    color = Color(0x66FFFFFF),
                    style = Stroke(width = 1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f)))
                )
            }
            drawPath(
                ema14Path,
                color = RfColors.Violet,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                ema7Path,
                color = RfColors.OrangeBright,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Selected guide
            if (selectedIndex != null && selectedIndex in points.indices) {
                val sx = xOf(selectedIndex)
                drawLine(
                    color = Color(0x40FFFFFF),
                    start = Offset(sx, padT),
                    end = Offset(sx, padT + innerH),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
            }

            // Raw dots
            points.forEachIndexed { i, pt ->
                val cx = xOf(i)
                val cy = yOf(pt.weightKg)
                val isSel = selectedIndex == i
                val isNoise = pt.noise.isNoise
                drawCircle(
                    color = if (isNoise) RfColors.Warn else Color(0xFFE6E9F4),
                    radius = (if (isSel) 5.5f else if (isNoise) 4.2f else 2.8f).dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = if (isNoise) RfColors.Orange else RfColors.BgRoot,
                    radius = (if (isSel) 5.5f else if (isNoise) 4.2f else 2.8f).dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.3.dp.toPx())
                )
            }
        }

        // Axis min/max labels
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                UnitFormatter.formatShortDateId(points.first().dateKey),
                fontSize = 10.5.sp,
                color = RfColors.TextMuted
            )
            Text(
                "Rentang ${String.format(java.util.Locale.US, "%.1f", minV)}–${String.format(java.util.Locale.US, "%.1f", maxV)} ${unit.label}",
                fontSize = 10.sp,
                color = RfColors.TextMuted
            )
            Text(
                UnitFormatter.formatShortDateId(points.last().dateKey),
                fontSize = 10.5.sp,
                color = RfColors.TextMuted
            )
        }
    }
}

@Composable
fun WeeklyCaloriesBarChart(bars: List<Pair<String, Int>>) {
    val maxVal = max(400, bars.maxOfOrNull { it.second } ?: 400)
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEachIndexed { idx, (label, kcal) ->
                val isLast = idx == bars.lastIndex
                val frac = (kcal.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = kcal.toString(),
                        style = tabularStyle(
                            11f,
                            FontWeight.SemiBold,
                            if (isLast) RfColors.OrangeBright else RfColors.TextSecondary
                        )
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((frac * 68f).dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isLast) RfColors.Orange else Color(0xFF3C3665))
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(text = label, fontSize = 10.sp, color = RfColors.TextMuted, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun RouteMiniMap(
    trackpoints: List<TrackPoint>,
    modifier: Modifier = Modifier
        .width(110.dp)
        .height(52.dp)
) {
    if (trackpoints.size < 2) return
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xB80B0C10))
            .border(1.dp, Color(0x387C5CFF), RoundedCornerShape(10.dp))
    ) {
        val pad = 7.dp.toPx()
        val minLat = trackpoints.minOf { it.lat }
        val maxLat = trackpoints.maxOf { it.lat }
        val minLon = trackpoints.minOf { it.lon }
        val maxLon = trackpoints.maxOf { it.lon }
        val latSpan = max(0.0001, maxLat - minLat)
        val lonSpan = max(0.0001, maxLon - minLon)
        val innerW = max(8f, size.width - pad * 2)
        val innerH = max(8f, size.height - pad * 2)
        val scale = min(innerW / lonSpan.toFloat(), innerH / latSpan.toFloat())
        val offX = pad + (innerW - lonSpan.toFloat() * scale) / 2f
        val offY = pad + (innerH - latSpan.toFloat() * scale) / 2f

        val path = Path()
        var startPt = Offset.Zero
        var endPt = Offset.Zero
        trackpoints.forEachIndexed { idx, p ->
            val x = offX + (p.lon - minLon).toFloat() * scale
            val y = offY + (maxLat - p.lat).toFloat() * scale
            if (idx == 0) {
                path.moveTo(x, y)
                startPt = Offset(x, y)
            } else {
                path.lineTo(x, y)
                endPt = Offset(x, y)
            }
        }
        drawPath(
            path,
            color = RfColors.OrangeBright,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(RfColors.Good, radius = 2.8.dp.toPx(), center = startPt)
        drawCircle(RfColors.Violet, radius = 2.8.dp.toPx(), center = endPt)
    }
}
