package id.ritmafit.app.ui.components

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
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
import id.ritmafit.app.model.WaistLog
import id.ritmafit.app.model.WeightUnit
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.tabularStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val RingTrackOrange = RfColors.Orange.copy(alpha = 0.14f)
private val RingTrackViolet = RfColors.Violet.copy(alpha = 0.14f)
private val RingTrackIndigo = RfColors.IndigoRing.copy(alpha = 0.14f)

private val GoalDashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
private val SmaDashEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f))
private val GuideDashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
private val BarCornerShape = RoundedCornerShape(8.dp)
private val MiniMapShape = RoundedCornerShape(10.dp)
private val AreaGradientColors = listOf(RfColors.Orange.copy(alpha = 0.24f), Color.Transparent)

/**
 * 3 Cincin Konsentris Ringan (Canvas native dengan drawWithCache).
 */
@Composable
fun ConcentricRingsCanvas(
    outerPct: Int,
    middlePct: Int,
    innerPct: Int,
    centerAvgPct: Int,
    size: Dp = 186.dp
) {
    val sweep0 = (outerPct.coerceIn(0, 100) / 100f) * 360f
    val sweep1 = (middlePct.coerceIn(0, 100) / 100f) * 360f
    val sweep2 = (innerPct.coerceIn(0, 100) / 100f) * 360f

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Spacer(
            modifier = Modifier
                .size(size)
                .drawWithCache {
                    val strokeW = this.size.minDimension * 0.074f
                    val ringStroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                    val inset0 = strokeW * 0.7f
                    val inset1 = strokeW * (0.7f + 1.38f)
                    val inset2 = strokeW * (0.7f + 2.76f)
                    val tl0 = Offset(inset0, inset0)
                    val tl1 = Offset(inset1, inset1)
                    val tl2 = Offset(inset2, inset2)
                    val sz0 = Size(this.size.width - inset0 * 2, this.size.height - inset0 * 2)
                    val sz1 = Size(this.size.width - inset1 * 2, this.size.height - inset1 * 2)
                    val sz2 = Size(this.size.width - inset2 * 2, this.size.height - inset2 * 2)

                    onDrawBehind {
                        drawArc(RingTrackOrange, 0f, 360f, false, tl0, sz0, style = ringStroke)
                        if (sweep0 > 0f) drawArc(RfColors.Orange, -90f, sweep0, false, tl0, sz0, style = ringStroke)

                        drawArc(RingTrackViolet, 0f, 360f, false, tl1, sz1, style = ringStroke)
                        if (sweep1 > 0f) drawArc(RfColors.Violet, -90f, sweep1, false, tl1, sz1, style = ringStroke)

                        drawArc(RingTrackIndigo, 0f, 360f, false, tl2, sz2, style = ringStroke)
                        if (sweep2 > 0f) drawArc(RfColors.IndigoRing, -90f, sweep2, false, tl2, sz2, style = ringStroke)
                    }
                }
        )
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
 * Segmented Progress Bar bergaya kartu "Fitness Test" dengan drawWithCache.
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
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .drawWithCache {
                    val gap = 4.dp.toPx()
                    val segW = (size.width - gap * (segments - 1)) / segments
                    val barH = 11.dp.toPx()
                    val topY = 8.dp.toPx()
                    val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    val segSize = Size(segW, barH)
                    val orangeLimit = (segments * 0.45f).toInt()
                    val purpleLimit = (segments * 0.78f).toInt()

                    val cx = activeIdx * (segW + gap) + segW / 2f
                    val triPath = Path().apply {
                        moveTo(cx - 4.dp.toPx(), 1.dp.toPx())
                        lineTo(cx + 4.dp.toPx(), 1.dp.toPx())
                        lineTo(cx, 6.dp.toPx())
                        close()
                    }

                    onDrawBehind {
                        for (i in 0 until segments) {
                            val x = i * (segW + gap)
                            val col = when {
                                i > activeIdx -> Color(0x14FFFFFF)
                                i < orangeLimit -> RfColors.Orange
                                i < purpleLimit -> RfColors.Purple
                                else -> RfColors.Warn
                            }
                            drawRoundRect(
                                color = col,
                                topLeft = Offset(x, topY),
                                size = segSize,
                                cornerRadius = corner
                            )
                        }
                        drawPath(triPath, color = RfColors.OrangeBright)
                    }
                }
        )
        if (labelLeft != null || labelRight != null) {
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(labelLeft.orEmpty(), fontSize = 10.5.sp, color = RfColors.TextMuted)
                Text(labelRight.orEmpty(), fontSize = 10.5.sp, color = RfColors.TextMuted)
            }
        }
    }
}

private data class ChartBounds(
    val minV: Double,
    val maxV: Double,
    val spanV: Double,
    val goalVal: Double?
)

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

    val bounds = remember(points, unit, shortGoalKg) {
        var lo = Double.POSITIVE_INFINITY
        var hi = Double.NEGATIVE_INFINITY
        points.forEach {
            val w = UnitFormatter.fromKg(it.weightKg, unit)
            val e7 = UnitFormatter.fromKg(it.ema7, unit)
            val e14 = UnitFormatter.fromKg(it.ema14, unit)
            lo = min(lo, min(w, min(e7, e14)))
            hi = max(hi, max(w, max(e7, e14)))
        }
        if (!lo.isFinite()) lo = 60.0
        if (!hi.isFinite()) hi = 80.0
        val goalVal = shortGoalKg?.let { UnitFormatter.fromKg(it, unit) }
        if (goalVal != null && points.size >= 3) {
            val maxSpan = if (unit == WeightUnit.LB) 14.0 else 6.5
            if (abs(goalVal - lo) <= maxSpan || abs(goalVal - hi) <= maxSpan) {
                lo = min(lo, goalVal)
                hi = max(hi, goalVal)
            }
        }
        val margin = max(if (unit == WeightUnit.LB) 1.0 else 0.45, (hi - lo) * 0.16)
        val minV = lo - margin
        val maxV = hi + margin
        ChartBounds(minV, maxV, max(0.5, maxV - minV), goalVal)
    }

    val rangeLabel = remember(bounds.minV, bounds.maxV, unit) {
        "Rentang ${String.format(java.util.Locale.US, "%.1f", bounds.minV)}–${String.format(java.util.Locale.US, "%.1f", bounds.maxV)} ${unit.label}"
    }

    Column(Modifier.fillMaxWidth()) {
        Spacer(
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
                .drawWithCache {
                    val padL = 42.dp.toPx()
                    val padR = 12.dp.toPx()
                    val padT = 14.dp.toPx()
                    val padB = 18.dp.toPx()
                    val innerW = max(1f, size.width - padL - padR)
                    val innerH = max(1f, size.height - padT - padB)
                    val stroke1 = 1.dp.toPx()
                    val smaStroke = Stroke(width = 1.3.dp.toPx(), pathEffect = SmaDashEffect)
                    val ema14Stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val ema7Stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val dotStroke = Stroke(width = 1.3.dp.toPx())
                    val rSel = 5.5.dp.toPx()
                    val rNoise = 4.2.dp.toPx()
                    val rNorm = 2.8.dp.toPx()

                    fun xOf(i: Int): Float =
                        if (points.size == 1) padL + innerW / 2f
                        else padL + (i.toFloat() / (points.size - 1)) * innerW

                    fun yOf(rawKg: Double): Float {
                        val v = UnitFormatter.fromKg(rawKg, unit)
                        return padT + (((bounds.maxV - v) / bounds.spanV).toFloat()) * innerH
                    }

                    val ema7Path = Path()
                    val areaPath = Path()
                    val ema14Path = Path()
                    val sma7Path = Path()
                    val dotPositions = Array(points.size) { Offset.Zero }

                    points.forEachIndexed { i, pt ->
                        val x = xOf(i)
                        val y7 = yOf(pt.ema7)
                        val y14 = yOf(pt.ema14)
                        val ySma = yOf(pt.sma7)
                        dotPositions[i] = Offset(x, yOf(pt.weightKg))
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

                    val areaBrush = Brush.verticalGradient(
                        AreaGradientColors,
                        startY = padT,
                        endY = padT + innerH
                    )
                    val goalY = bounds.goalVal?.takeIf { it in bounds.minV..bounds.maxV }?.let { gv ->
                        padT + (((bounds.maxV - gv) / bounds.spanV).toFloat()) * innerH
                    }

                    onDrawBehind {
                        for (g in 0..3) {
                            val y = padT + (innerH * g) / 3f
                            drawLine(Color(0x11FFFFFF), Offset(padL, y), Offset(size.width - padR, y), stroke1)
                        }

                        if (goalY != null) {
                            drawLine(
                                color = RfColors.Orange.copy(alpha = 0.45f),
                                start = Offset(padL, goalY),
                                end = Offset(size.width - padR, goalY),
                                strokeWidth = stroke1,
                                pathEffect = GoalDashEffect
                            )
                        }

                        drawPath(areaPath, brush = areaBrush)
                        if (showSma) {
                            drawPath(sma7Path, color = Color(0x66FFFFFF), style = smaStroke)
                        }
                        drawPath(ema14Path, color = RfColors.Violet, style = ema14Stroke)
                        drawPath(ema7Path, color = RfColors.OrangeBright, style = ema7Stroke)

                        if (selectedIndex != null && selectedIndex in dotPositions.indices) {
                            val sx = dotPositions[selectedIndex].x
                            drawLine(
                                color = Color(0x40FFFFFF),
                                start = Offset(sx, padT),
                                end = Offset(sx, padT + innerH),
                                strokeWidth = stroke1,
                                pathEffect = GuideDashEffect
                            )
                        }

                        for (i in points.indices) {
                            val pos = dotPositions[i]
                            val isSel = selectedIndex == i
                            val isNoise = points[i].noise.isNoise
                            val r = if (isSel) rSel else if (isNoise) rNoise else rNorm
                            drawCircle(
                                color = if (isNoise) RfColors.Warn else Color(0xFFE6E9F4),
                                radius = r,
                                center = pos
                            )
                            drawCircle(
                                color = if (isNoise) RfColors.Orange else RfColors.BgRoot,
                                radius = r,
                                center = pos,
                                style = dotStroke
                            )
                        }
                    }
                }
        )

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
                rangeLabel,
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

/**
 * Grafik Tren Lingkar Pinggang (cm) untuk melihat progres penurunan lemak secara objektif.
 */
@Composable
fun WaistTrendChart(
    logs: List<WaistLog>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit
) {
    val chronological = remember(logs) { logs.sortedBy { it.dateKey } }
    if (chronological.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            Text(
                "Belum ada catatan lingkar pinggang. Ukur 1× seminggu di sekitar pusar untuk melihat tren objektif.",
                color = RfColors.TextMuted,
                fontSize = 12.sp
            )
        }
        return
    }

    val bounds = remember(chronological) {
        val lo = chronological.minOf { it.waistCm }
        val hi = chronological.maxOf { it.waistCm }
        val margin = max(1.0, (hi - lo) * 0.22)
        Triple(lo - margin, hi + margin, max(1.0, (hi + margin) - (lo - margin)))
    }
    val (minV, maxV, spanV) = bounds

    Column(Modifier.fillMaxWidth()) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .pointerInput(chronological) {
                    detectTapGestures { offset ->
                        val padL = 28.dp.toPx()
                        val padR = 14.dp.toPx()
                        val innerW = max(1f, size.width - padL - padR)
                        val ratio = ((offset.x - padL) / innerW).coerceIn(0f, 1f)
                        val idx = if (chronological.size <= 1) 0 else (ratio * (chronological.size - 1)).roundToInt()
                        onSelectIndex(idx.coerceIn(0, chronological.lastIndex))
                    }
                }
                .drawWithCache {
                    val padL = 28.dp.toPx()
                    val padR = 14.dp.toPx()
                    val padT = 14.dp.toPx()
                    val padB = 16.dp.toPx()
                    val innerW = max(1f, size.width - padL - padR)
                    val innerH = max(1f, size.height - padT - padB)
                    val stroke1 = 1.dp.toPx()
                    val lineStroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val dotStroke = Stroke(width = 1.4.dp.toPx())
                    val rSel = 5.5.dp.toPx()
                    val rNorm = 3.5.dp.toPx()

                    fun xOf(i: Int): Float =
                        if (chronological.size == 1) padL + innerW / 2f
                        else padL + (i.toFloat() / (chronological.size - 1)) * innerW

                    fun yOf(cm: Double): Float =
                        padT + (((maxV - cm) / spanV).toFloat()) * innerH

                    val linePath = Path()
                    val areaPath = Path()
                    val dots = Array(chronological.size) { Offset.Zero }
                    chronological.forEachIndexed { i, item ->
                        val x = xOf(i)
                        val y = yOf(item.waistCm)
                        dots[i] = Offset(x, y)
                        if (i == 0) {
                            linePath.moveTo(x, y)
                            areaPath.moveTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            areaPath.lineTo(x, y)
                        }
                    }
                    areaPath.lineTo(xOf(chronological.lastIndex), padT + innerH)
                    areaPath.lineTo(xOf(0), padT + innerH)
                    areaPath.close()

                    val areaBrush = Brush.verticalGradient(
                        listOf(RfColors.Good.copy(alpha = 0.22f), Color.Transparent),
                        startY = padT,
                        endY = padT + innerH
                    )

                    onDrawBehind {
                        for (g in 0..2) {
                            val y = padT + (innerH * g) / 2f
                            drawLine(Color(0x11FFFFFF), Offset(padL, y), Offset(size.width - padR, y), stroke1)
                        }
                        if (chronological.size >= 2) {
                            drawPath(areaPath, brush = areaBrush)
                            drawPath(linePath, color = RfColors.Good, style = lineStroke)
                        }
                        if (selectedIndex != null && selectedIndex in dots.indices) {
                            val sx = dots[selectedIndex].x
                            drawLine(
                                color = Color(0x40FFFFFF),
                                start = Offset(sx, padT),
                                end = Offset(sx, padT + innerH),
                                strokeWidth = stroke1,
                                pathEffect = GuideDashEffect
                            )
                        }
                        for (i in dots.indices) {
                            val isSel = selectedIndex == i
                            val r = if (isSel) rSel else rNorm
                            drawCircle(color = RfColors.Good, radius = r, center = dots[i])
                            drawCircle(color = RfColors.BgRoot, radius = r, center = dots[i], style = dotStroke)
                        }
                    }
                }
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                UnitFormatter.formatShortDateId(chronological.first().dateKey),
                fontSize = 10.5.sp,
                color = RfColors.TextMuted
            )
            Text(
                "Rentang ${String.format(java.util.Locale.US, "%.1f", minV)}–${String.format(java.util.Locale.US, "%.1f", maxV)} cm",
                fontSize = 10.sp,
                color = RfColors.TextMuted
            )
            Text(
                UnitFormatter.formatShortDateId(chronological.last().dateKey),
                fontSize = 10.5.sp,
                color = RfColors.TextMuted
            )
        }
    }
}

@Composable
fun WeeklyCaloriesBarChart(bars: List<Pair<String, Int>>) {
    val maxVal = remember(bars) { max(400, bars.maxOfOrNull { it.second } ?: 400) }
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
                            .clip(BarCornerShape)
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
    val bounds = remember(trackpoints) {
        var minLat = Double.POSITIVE_INFINITY
        var maxLat = Double.NEGATIVE_INFINITY
        var minLon = Double.POSITIVE_INFINITY
        var maxLon = Double.NEGATIVE_INFINITY
        for (p in trackpoints) {
            if (p.lat < minLat) minLat = p.lat
            if (p.lat > maxLat) maxLat = p.lat
            if (p.lon < minLon) minLon = p.lon
            if (p.lon > maxLon) maxLon = p.lon
        }
        doubleArrayOf(minLat, maxLat, minLon, maxLon)
    }

    Spacer(
        modifier = modifier
            .clip(MiniMapShape)
            .background(Color(0xB80B0C10))
            .border(1.dp, Color(0x387C5CFF), MiniMapShape)
            .drawWithCache {
                val pad = 7.dp.toPx()
                val minLat = bounds[0]
                val maxLat = bounds[1]
                val minLon = bounds[2]
                val maxLon = bounds[3]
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
                val routeStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val dotR = 2.8.dp.toPx()

                onDrawBehind {
                    drawPath(path, color = RfColors.OrangeBright, style = routeStroke)
                    drawCircle(RfColors.Good, radius = dotR, center = startPt)
                    drawCircle(RfColors.Violet, radius = dotR, center = endPt)
                }
            }
    )
}
