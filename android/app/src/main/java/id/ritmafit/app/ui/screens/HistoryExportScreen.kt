package id.ritmafit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.engine.SnapshotRange
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.DaySkipLog
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.WaistLog
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSession
import id.ritmafit.app.ui.DashboardMetrics
import id.ritmafit.app.ui.components.RouteMiniMap
import id.ritmafit.app.ui.components.WaistTrendChart
import id.ritmafit.app.ui.components.WeeklyCaloriesBarChart
import id.ritmafit.app.ui.components.WeightTrendChart
import id.ritmafit.app.ui.theme.BentoCard
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfChip
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.tabularStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryExportScreen(
    metrics: DashboardMetrics,
    subView: Int,
    rangeDays: Int,
    showSma: Boolean,
    chartSelectedIdx: Int?,
    sessionFilter: String,
    snapshotRange: SnapshotRange,
    snapshotIncludeNotes: Boolean,
    buildSnapshotText: () -> String,
    onSelectSubView: (Int) -> Unit,
    onSelectRangeDays: (Int) -> Unit,
    onToggleSma: () -> Unit,
    onSelectChartIdx: (Int) -> Unit,
    onSelectSessionFilter: (String) -> Unit,
    onSelectSnapshotRange: (SnapshotRange) -> Unit,
    onToggleSnapshotNotes: () -> Unit,
    onSnapshotCopied: () -> Unit,
    onOpenWeightSheet: () -> Unit,
    onEditWeight: (WeightLog) -> Unit,
    onDeleteWeight: (WeightLog) -> Unit,
    onOpenMealSheet: () -> Unit,
    onEditMeal: (IntakeLog) -> Unit,
    onDeleteMeal: (IntakeLog) -> Unit,
    onOpenManualWorkout: () -> Unit,
    onEditWorkout: (WorkoutSession) -> Unit,
    onDeleteWorkout: (WorkoutSession) -> Unit,
    onOpenWaistSheet: () -> Unit,
    onEditWaist: (WaistLog) -> Unit,
    onDeleteSkipLog: (DaySkipLog) -> Unit,
    onImportGpx: () -> Unit,
    onImportTcx: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsvWeights: () -> Unit,
    onExportCsvWorkouts: () -> Unit,
    onExportCsvIntakes: () -> Unit,
    onExportCsvSummary: () -> Unit,
    onExportLatestGpx: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onShareWorkoutGpx: (WorkoutSession) -> Unit,
    onShareWorkoutTcx: (WorkoutSession) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues
) {
    val wUnit = metrics.profile.weightUnit
    val dUnit = metrics.profile.distanceUnit
    val clipboard = LocalClipboardManager.current

    val filteredSessions = remember(metrics.workouts, sessionFilter) {
        metrics.workouts.filter {
            sessionFilter == "semua" || it.category == sessionFilter || (sessionFilter == "run" && it.type == "run")
        }
    }
    val noiseMap = remember(metrics.trend.points) {
        metrics.trend.points.associate { it.dateKey to it.noise }
    }
    val sortedW = remember(metrics.weightLogs) {
        metrics.weightLogs.sortedWith(compareByDescending<WeightLog> { it.dateKey }.thenByDescending { it.timestampIso })
    }
    val mealsByDayList = remember(metrics.intakeLogs) {
        metrics.intakeLogs
            .groupBy { it.dateKey }
            .entries
            .sortedByDescending { it.key }
            .map { (dk, list) -> dk to list.sortedBy { it.mealType.ordinal } }
    }
    val waterByDay = remember(metrics.waterLogs) {
        metrics.waterLogs.associateBy { it.dateKey }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp, end = 14.dp,
            top = contentPadding.calculateTopPadding() + 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item(key = "subtabs") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                RfChip("Grafik Tren", subView == 0, onClick = { onSelectSubView(0) })
                RfChip("Sesi (${metrics.workouts.size})", subView == 1, onClick = { onSelectSubView(1) })
                RfChip("Berat (${metrics.weightLogs.size})", subView == 2, onClick = { onSelectSubView(2) })
                RfChip("Makan (${metrics.intakeLogs.size})", subView == 3, onClick = { onSelectSubView(3) })
                RfChip("Ekspor & Prompt", subView == 4, onClick = { onSelectSubView(4) })
            }
        }

        when (subView) {
            0 -> {
                item(key = "trend_chart") {
                    val allPts = metrics.trend.points
                    val filteredPts = remember(allPts, rangeDays) {
                        if (rangeDays <= 0 || allPts.isEmpty()) allPts
                        else allPts.filter { UnitFormatter.daysBetween(it.dateKey, allPts.last().dateKey) <= rangeDays }
                    }
                    val selPt = chartSelectedIdx?.let { filteredPts.getOrNull(it) } ?: filteredPts.lastOrNull()

                    BentoCard(variant = "indigo") {
                        EyebrowText("Tren Berat Badan")
                        Text("Kurva EMA-7, EMA-14 & SMA-7", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(14 to "14H", 30 to "30H", 90 to "90H", 0 to "Semua").forEach { (d, lbl) ->
                                RfChip(lbl, rangeDays == d, onClick = { onSelectRangeDays(d) })
                            }
                            RfChip("SMA-7", showSma, accentPurple = true, onClick = onToggleSma)
                        }
                        Spacer(Modifier.height(8.dp))
                        WeightTrendChart(
                            points = filteredPts,
                            unit = wUnit,
                            shortGoalKg = metrics.profile.shortGoalKg,
                            showSma = showSma,
                            selectedIndex = chartSelectedIdx,
                            onSelectIndex = onSelectChartIdx
                        )
                        if (selPt != null) {
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x0DFFFFFF))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(UnitFormatter.formatShortDateId(selPt.dateKey), fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary, fontSize = 12.sp)
                                Text("Mentah: ${UnitFormatter.formatWeight(selPt.weightKg, wUnit)}", color = RfColors.TextSecondary, fontSize = 12.sp)
                                Text("EMA-7: ${UnitFormatter.formatWeight(selPt.ema7, wUnit)}", color = RfColors.OrangeBright, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text("EMA-14: ${UnitFormatter.formatWeight(selPt.ema14, wUnit)}", color = Color(0xFFC4B5FD), fontSize = 12.sp)
                                if (selPt.noise.isNoise) {
                                    MetricPill("Fluktuasi cairan", RfColors.WarnSoft, RfColors.Warn)
                                }
                            }
                        }
                    }
                }
                item(key = "waist_trend_chart") {
                    val chronoWaist = remember(metrics.waistLogs) { metrics.waistLogs.sortedBy { it.dateKey } }
                    var selectedWaistIdx by remember(chronoWaist.size) { mutableStateOf<Int?>(null) }
                    val selWaist = selectedWaistIdx?.let { chronoWaist.getOrNull(it) } ?: chronoWaist.lastOrNull()
                    val totalDelta = if (chronoWaist.size >= 2) {
                        chronoWaist.last().waistCm - chronoWaist.first().waistCm
                    } else null

                    BentoCard(variant = "default") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                EyebrowText("Indikator Komposisi Tubuh")
                                Text("Tren Lingkar Pinggang", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                            }
                            RfChip("+ Catat", true, accentPurple = true, onClick = onOpenWaistSheet)
                        }
                        if (chronoWaist.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetricPill(
                                    "Terbaru ${String.format(java.util.Locale.US, "%.1f", chronoWaist.last().waistCm)} cm",
                                    RfColors.GoodSoft,
                                    RfColors.Good
                                )
                                if (totalDelta != null) {
                                    val sign = if (totalDelta > 0) "+" else ""
                                    MetricPill(
                                        "$sign${String.format(java.util.Locale.US, "%.1f", totalDelta)} cm sejak awal",
                                        if (totalDelta <= 0.0) RfColors.GoodSoft else RfColors.WarnSoft,
                                        if (totalDelta <= 0.0) RfColors.Good else RfColors.Warn
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        WaistTrendChart(
                            logs = chronoWaist,
                            selectedIndex = selectedWaistIdx,
                            onSelectIndex = { selectedWaistIdx = it }
                        )
                        if (selWaist != null) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x0DFFFFFF))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${UnitFormatter.formatShortDateId(selWaist.dateKey)} • ${String.format(java.util.Locale.US, "%.1f", selWaist.waistCm)} cm",
                                        fontWeight = FontWeight.SemiBold,
                                        color = RfColors.TextPrimary,
                                        fontSize = 12.5.sp
                                    )
                                    if (selWaist.note.isNotBlank()) {
                                        Text(selWaist.note, fontSize = 11.sp, color = RfColors.TextMuted)
                                    }
                                }
                                MiniActionChip("Edit") { onEditWaist(selWaist) }
                            }
                        }
                    }
                }
                item(key = "weekly_bars") {
                    BentoCard {
                        EyebrowText("Energi Tercatat")
                        Text("Kalori Terbakar (4 Minggu)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        WeeklyCaloriesBarChart(metrics.fourWeeksBurn)
                    }
                }
                item(key = "quick_copy_link") {
                    PrimaryOrangeButton(
                        text = "Buka Salin Ringkasan Prompt",
                        onClick = { onSelectSubView(4) },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = Color.White) }
                    )
                }
            }
            1 -> {
                item(key = "session_filters") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("semua" to "Semua", "run" to "Lari/GPX", "kardio" to "Kardio", "kekuatan" to "Kekuatan", "mobilitas" to "Mobilitas")
                            .forEach { (k, lbl) ->
                                RfChip(lbl, sessionFilter == k, onClick = { onSelectSessionFilter(k) })
                            }
                        RfChip("+ Catat Baru", true, accentPurple = true, onClick = onOpenManualWorkout)
                    }
                }
                if (metrics.profileSkipLogs.isNotEmpty()) {
                    item(key = "skip_history") {
                        BentoCard(variant = "indigo", padding = 13.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EyebrowText("Catatan Izin / Istirahat (${metrics.profileSkipLogs.size})")
                                MetricPill("Evaluasi Coach", RfColors.PurpleSoft, Color(0xFFC4B5FD))
                            }
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                metrics.profileSkipLogs.take(10).forEach { sk ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0x0DFFFFFF))
                                            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "${UnitFormatter.formatShortDateId(sk.dateKey)} • ${sk.reason.labelId}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = RfColors.TextPrimary
                                            )
                                            if (sk.note.isNotBlank()) {
                                                Text(sk.note, fontSize = 11.5.sp, color = RfColors.TextMuted)
                                            }
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        MiniActionChip("Hapus", danger = true) { onDeleteSkipLog(sk) }
                                    }
                                }
                            }
                        }
                    }
                }
                if (filteredSessions.isEmpty()) {
                    item(key = "no_sess") {
                        BentoCard {
                            Text("Belum ada sesi latihan", fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                            Text("Mulai dari tab Latihan atau impor GPX/TCX lari Anda.", fontSize = 12.5.sp, color = RfColors.TextSecondary)
                        }
                    }
                } else {
                    items(filteredSessions, key = { it.id }) { w ->
                        BentoCard(padding = 13.dp) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(w.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "${UnitFormatter.formatShortDateId(w.dateKey)} • ${UnitFormatter.formatDuration(w.durationSec)} • ${w.kcal} kkal",
                                        style = tabularStyle(12f, FontWeight.Medium, RfColors.OrangeBright)
                                    )
                                    if (w.distanceKm > 0.0) {
                                        Text(
                                            "${UnitFormatter.formatDistance(w.distanceKm, dUnit)} (${UnitFormatter.formatPace(w.durationSec, w.distanceKm, dUnit)})${if (w.elevationGainM > 0) " • ↑${w.elevationGainM}m" else ""}",
                                            fontSize = 11.5.sp, color = RfColors.TextSecondary
                                        )
                                    }
                                    if (w.notes.isNotBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(w.notes, fontSize = 11.5.sp, color = RfColors.TextMuted)
                                    }
                                }
                                if (w.trackpoints.size >= 2) {
                                    Spacer(Modifier.width(8.dp))
                                    RouteMiniMap(w.trackpoints)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetricPill("MET ${String.format(java.util.Locale.US, "%.1f", w.avgMet)}")
                                w.rpe?.let { MetricPill("RPE $it", RfColors.PurpleSoft, Color(0xFFC4B5FD)) }
                                if (w.trackpoints.size >= 2) {
                                    MiniActionChip("GPX") { onShareWorkoutGpx(w) }
                                }
                                MiniActionChip("TCX") { onShareWorkoutTcx(w) }
                                MiniActionChip("Edit") { onEditWorkout(w) }
                                MiniActionChip("Hapus", danger = true) { onDeleteWorkout(w) }
                            }
                        }
                    }
                }
            }
            2 -> {
                item(key = "add_weight") {
                    PrimaryOrangeButton(text = "+ Catat Berat Badan Baru", onClick = onOpenWeightSheet)
                }
                if (sortedW.isEmpty()) {
                    item(key = "no_w") {
                        BentoCard {
                            Text("Belum ada log berat badan", fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                            Text("Catat timbangan pertama untuk melihat tren EMA.", fontSize = 12.5.sp, color = RfColors.TextSecondary)
                        }
                    }
                } else {
                    items(sortedW, key = { it.id }) { l ->
                        val nz = noiseMap[l.dateKey]
                        BentoCard(padding = 13.dp) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(UnitFormatter.formatWeight(l.weightKg, wUnit, 2), style = tabularStyle(17f, FontWeight.SemiBold, RfColors.TextPrimary))
                                    Text("${UnitFormatter.formatShortDateId(l.dateKey)} • ${UnitFormatter.toLocalTimeStr(l.timestampIso)}", fontSize = 11.5.sp, color = RfColors.TextMuted)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MiniActionChip("Edit") { onEditWeight(l) }
                                    MiniActionChip("Hapus", danger = true) { onDeleteWeight(l) }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (l.bowelMovement) MetricPill("Sudah BAB", RfColors.GoodSoft, RfColors.Good)
                                if (l.urinated) MetricPill("Baru BAK", RfColors.PurpleSoft, Color(0xFFC4B5FD))
                                if (l.highSaltCarb) MetricPill("Tinggi Garam/Karbo", RfColors.WarnSoft, RfColors.Warn)
                                if (nz?.isNoise == true) MetricPill("Fluktuasi cairan", RfColors.WarnSoft, RfColors.Warn)
                            }
                            if (l.note.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(l.note, fontSize = 11.5.sp, color = RfColors.TextSecondary)
                            }
                        }
                    }
                }
            }
            3 -> {
                item(key = "add_meal") {
                    PrimaryOrangeButton(text = "+ Catat Makan Baru", onClick = onOpenMealSheet)
                }
                if (mealsByDayList.isEmpty() && metrics.waterLogs.isEmpty()) {
                    item(key = "no_meals") {
                        BentoCard {
                            Text("Belum ada catatan makan", fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                            Text("Ketuk + Catat Makan atau tempel ringkasan kalori dari hasil foto.", fontSize = 12.5.sp, color = RfColors.TextSecondary)
                        }
                    }
                } else {
                    items(mealsByDayList, key = { "meal_day_${it.first}" }) { (dk, list) ->
                        val totalKcal = remember(list) { list.sumOf { it.kcal } }
                        val totalP = remember(list) { list.mapNotNull { it.proteinG }.sum() }
                        val waterMl = waterByDay[dk]?.amountMl ?: 0
                        BentoCard(padding = 13.dp) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(UnitFormatter.formatShortDateId(dk), fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = RfColors.TextPrimary)
                                Text("$totalKcal kkal", style = tabularStyle(14f, FontWeight.SemiBold, RfColors.OrangeBright))
                            }
                            if (totalP > 0.0 || waterMl > 0) {
                                Spacer(Modifier.height(4.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (totalP > 0.0) MetricPill("Protein ${totalP.roundToInt()} g", RfColors.PurpleSoft, Color(0xFFC4B5FD))
                                    if (waterMl > 0) MetricPill("Air $waterMl ml", Color(0x2260A5FA), Color(0xFF93C5FD))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                list.forEach { m ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(Color(0x09FFFFFF))
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(m.label.ifBlank { m.mealType.labelId }, fontSize = 12.8.sp, color = RfColors.TextPrimary, fontWeight = FontWeight.Medium)
                                                Text(
                                                    buildString {
                                                        append(m.mealType.labelId)
                                                        if (m.proteinG != null) append(" • ${m.proteinG.roundToInt()}g P")
                                                    },
                                                    fontSize = 10.8.sp,
                                                    color = RfColors.TextMuted
                                                )
                                            }
                                            Text("${m.kcal} kkal", style = tabularStyle(12f, FontWeight.SemiBold, RfColors.TextSecondary))
                                            Spacer(Modifier.width(8.dp))
                                            MiniActionChip("Edit") { onEditMeal(m) }
                                            Spacer(Modifier.width(4.dp))
                                            MiniActionChip("Hapus", danger = true) { onDeleteMeal(m) }
                                        }
                                    }
                            }
                        }
                    }
                }
            }
            else -> {
                // Copy-to-Chat Snapshot Card (only generated when Export tab is active)
                item(key = "copy_prompt") {
                    val snapshotText = remember(snapshotRange, snapshotIncludeNotes, metrics) {
                        buildSnapshotText()
                    }
                    BentoCard(variant = "warm") {
                        EyebrowText("Ringkasan Cepat")
                        Text("Salin Ringkasan Prompt", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Teks ringkas siap tempel ke chat lain untuk evaluasi progres.", fontSize = 12.sp, color = RfColors.TextSecondary)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            SnapshotRange.entries.forEach { rk ->
                                RfChip(rk.labelId, snapshotRange == rk, onClick = { onSelectSnapshotRange(rk) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sertakan catatan pribadi", fontSize = 13.sp, color = RfColors.TextSecondary)
                            Switch(
                                checked = snapshotIncludeNotes,
                                onCheckedChange = { onToggleSnapshotNotes() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = RfColors.Orange
                                )
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xB806070B))
                                .border(1.dp, Color(0x3D7C5CFF), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = snapshotText,
                                color = Color(0xFFDDE2F2),
                                fontSize = 11.5.sp,
                                lineHeight = 16.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        PrimaryOrangeButton(
                            text = "Salin Ringkasan Prompt",
                            onClick = {
                                clipboard.setText(AnnotatedString(snapshotText))
                                onSnapshotCopied()
                            },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }

                // Import GPX / TCX
                item(key = "import_gps") {
                    BentoCard(variant = "indigo") {
                        EyebrowText("Aktivitas Lari")
                        Text("Impor GPX & TCX", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Otomatis menghitung jarak, pace, elevasi, dan estimasi kalori berdasarkan berat terbaru (${UnitFormatter.formatWeight(metrics.latestWeight.weightKg, wUnit)}).", fontSize = 12.sp, color = RfColors.TextSecondary)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            IoTile("Impor GPX", "File .gpx rute lari", onImportGpx, Modifier.weight(1f))
                            IoTile("Impor TCX", "File .tcx aktivitas", onImportTcx, Modifier.weight(1f))
                        }
                    }
                }

                // Export CSV & GPX
                item(key = "export_open") {
                    BentoCard {
                        EyebrowText("Ekspor File")
                        Text("CSV & GPX", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            IoTile("CSV Log Berat", "Raw, EMA-7/14, flag", onExportCsvWeights, Modifier.weight(1f))
                            IoTile("CSV Sesi Latihan", "Durasi, MET, kalori", onExportCsvWorkouts, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(9.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            IoTile("CSV Asupan Makan", "Menu, kkal, protein", onExportCsvIntakes, Modifier.weight(1f))
                            IoTile("CSV Ringkasan", "Gabungan harian", onExportCsvSummary, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(9.dp))
                        IoTile("GPX Terbaru", "Sesi lari GPS", onExportLatestGpx, Modifier.fillMaxWidth())
                    }
                }

                // Backup & Restore Profil / Data JSON
                item(key = "backup_json") {
                    BentoCard(variant = "warm") {
                        EyebrowText("Cadangan & Pindah Perangkat")
                        Text("Backup & Pulihkan Profil", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Ekspor 1 profil atau semua profil ke file .json (simpan ke HP atau kirim ke Drive/WA/Telegram), lalu pulihkan kapan saja.", fontSize = 12.sp, color = RfColors.TextSecondary)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            IoTile("Ekspor Backup", "Simpan / Share .json", onExportJsonBackup, Modifier.weight(1f))
                            IoTile("Impor / Pulihkan", "Buka file .json", onImportJson, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IoTile(title: String, sub: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0x0DFFFFFF))
            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
        Text(sub, fontSize = 11.sp, color = RfColors.TextMuted)
    }
}

@Composable
private fun MiniActionChip(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (danger) RfColors.DangerSoft else Color(0x12FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = if (danger) RfColors.Danger else RfColors.TextSecondary)
    }
}
