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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.engine.MetEngine
import id.ritmafit.app.engine.RecommendationEngine
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.MuscleGroup
import id.ritmafit.app.model.ReadinessLevel
import id.ritmafit.app.model.RoutinePreset
import id.ritmafit.app.model.WorkoutSegment
import id.ritmafit.app.model.WorkoutSession
import id.ritmafit.app.ui.DashboardMetrics
import id.ritmafit.app.ui.components.BodyMapCanvas
import id.ritmafit.app.ui.components.CoachAssistantCard
import id.ritmafit.app.ui.components.ConcentricRingsCanvas
import id.ritmafit.app.ui.components.DailyNutritionCard
import id.ritmafit.app.ui.components.SegmentedProgressBar
import id.ritmafit.app.ui.theme.BentoCard
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.FormulaBox
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.NoticeBanner
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfChip
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton
import id.ritmafit.app.ui.theme.tabularStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    metrics: DashboardMetrics,
    hasDemoData: Boolean,
    noiseDetectionEnabled: Boolean,
    simpleMode: Boolean,
    coachGoal: CoachGoal,
    showCoachReasons: Boolean,
    selectedPresetId: String,
    selectedScale: Double,
    bodyFront: Boolean,
    selectedMuscle: MuscleGroup?,
    showFormulaCard: Boolean,
    onClearDemo: () -> Unit,
    onToggleSimpleMode: () -> Unit,
    onSelectCoachGoal: (CoachGoal) -> Unit,
    onSelectReadiness: (ReadinessLevel) -> Unit,
    onExecuteCoachAction: (RecommendationEngine.CoachAction) -> Unit,
    onOpenSkipSheet: () -> Unit,
    onBrowseOtherWorkouts: () -> Unit,
    onOpenExerciseById: (String) -> Unit,
    onToggleCoachReasons: () -> Unit,
    onOpenWeightSheet: () -> Unit,
    onEditTodayWeight: () -> Unit,
    onOpenMealSheet: () -> Unit,
    onEditMeal: (IntakeLog) -> Unit,
    onDeleteMeal: (IntakeLog) -> Unit,
    onCopyYesterdayMeals: () -> Unit,
    onAdjustWater: (Int) -> Unit,
    onOpenWaistSheet: () -> Unit,
    onOpenManualWorkout: () -> Unit,
    onEditWorkout: (WorkoutSession) -> Unit,
    onDeleteWorkout: (WorkoutSession) -> Unit,
    onSelectPreset: (String) -> Unit,
    onSelectScale: (Double) -> Unit,
    onStartPreset: (RoutinePreset, Double) -> Unit,
    onBodySide: (Boolean) -> Unit,
    onSelectMuscle: (MuscleGroup) -> Unit,
    onFilterMuscleExercises: (MuscleGroup) -> Unit,
    onToggleFormulaCard: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues
) {
    val profile = metrics.profile
    val wUnit = profile.weightUnit
    val dUnit = profile.distanceUnit
    val activeWeightKg = if (metrics.trend.latest != null) metrics.trend.ema7 else metrics.latestWeight.weightKg
    val gapShort = activeWeightKg - profile.shortGoalKg
    val gapLong = activeWeightKg - profile.longGoalKg
    val totalSpan = max(0.5, abs(profile.startWeightKg - profile.longGoalKg))
    val cpRatio = when {
        profile.startWeightKg > profile.longGoalKg -> ((profile.startWeightKg - activeWeightKg) / totalSpan).coerceIn(0.0, 1.0)
        profile.startWeightKg < profile.longGoalKg -> ((activeWeightKg - profile.startWeightKg) / totalSpan).coerceIn(0.0, 1.0)
        else -> 1.0
    }.toFloat()

    val wGoal = max(1, profile.weeklyWeightLogsGoal)
    val sGoal = max(1, profile.weeklySessionsGoal)
    val dGoal = max(1.0, profile.weeklyDistanceGoalKm)
    val wPct = min(100, ((metrics.weekWeightDaysCount.toDouble() / wGoal) * 100).roundToInt())
    val sPct = min(100, ((metrics.weekSessionsCount.toDouble() / sGoal) * 100).roundToInt())
    val dPct = min(100, ((metrics.weekDistanceKm / dGoal) * 100).roundToInt())
    val avgPct = (wPct + sPct + dPct) / 3

    val preset = remember(selectedPresetId) { ExerciseCatalog.findPreset(selectedPresetId) }
    val estDurSec = remember(preset.id, selectedScale) { ExerciseCatalog.estimatePresetDurationSec(preset, selectedScale) }
    val estKcal = remember(preset.id, selectedScale, metrics.latestWeight.weightKg) {
        val segs = ExerciseCatalog.buildSessionSteps(preset, selectedScale)
            .map { WorkoutSegment(it.exerciseId, it.name, it.met, it.workSec * if (it.unilateral) 2 else 1) }
        MetEngine.calculateSessionCalories(segs, metrics.latestWeight.weightKg).kcal
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp, end = 14.dp,
            top = contentPadding.calculateTopPadding() + 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (hasDemoData) {
            item(key = "demo_banner") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x1A7C5CFF))
                        .border(1.dp, Color(0x3D7C5CFF), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        "Data contoh aktif",
                        color = RfColors.VioletText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x18FFFFFF))
                            .clickable(onClick = onClearDemo)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Hapus Data", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 1. Coach Pribadimu (Mentor Utama)
        item(key = "coach_assistant") {
            CoachAssistantCard(
                plan = metrics.dailyGuide,
                coachGoal = coachGoal,
                readiness = metrics.effectiveReadiness,
                showReasons = showCoachReasons,
                onSelectReadiness = onSelectReadiness,
                onSelectGoal = onSelectCoachGoal,
                onExecuteAction = onExecuteCoachAction,
                onOpenSkipSheet = onOpenSkipSheet,
                onBrowseOtherWorkouts = onBrowseOtherWorkouts,
                onOpenExercise = onOpenExerciseById,
                onToggleReasons = onToggleCoachReasons
            )
        }

        // 2. Catatan Hari Ini — semua langsung terlihat & bisa diedit kapan saja
        item(key = "today_quick_logs") {
            TodayQuickLogsCard(
                metrics = metrics,
                onEditTodayWeight = onEditTodayWeight,
                onOpenWeightSheet = onOpenWeightSheet,
                onOpenManualWorkout = onOpenManualWorkout,
                onEditWorkout = onEditWorkout,
                onDeleteWorkout = onDeleteWorkout,
                onOpenSkipSheet = onOpenSkipSheet
            )
        }

        // 3. Kalori Harian, Protein, Air Minum & Pinggang
        item(key = "daily_nutrition") {
            DailyNutritionCard(
                metrics = metrics,
                onAddMeal = onOpenMealSheet,
                onEditMeal = onEditMeal,
                onDeleteMeal = onDeleteMeal,
                onCopyYesterday = onCopyYesterdayMeals,
                onAdjustWater = onAdjustWater,
                onOpenWaist = onOpenWaistSheet
            )
        }

        // 4. Tombol Mode Ringkas / Statistik Lanjutan
        item(key = "advanced_stats_toggle") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(RfColors.CardDark)
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(18.dp))
                    .clickable(onClick = onToggleSimpleMode)
                    .padding(horizontal = 15.dp, vertical = 12.dp)
                    .testTag("toggle_advanced_stats")
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (simpleMode) "Lihat Statistik Lengkap & Peta Otot" else "Sembunyikan Statistik Lanjutan",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RfColors.TextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "EMA-7 ${UnitFormatter.formatWeight(activeWeightKg, wUnit, 1)} • Mingguan $avgPct% • Otot ${metrics.muscleLoad.activeCount}/${metrics.muscleLoad.totalGroups}",
                        fontSize = 11.5.sp,
                        color = RfColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    if (simpleMode) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = if (simpleMode) "Buka statistik lengkap" else "Tutup statistik lengkap",
                    tint = RfColors.OrangeBright,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (!simpleMode) {
        // Hero EMA-7 Card
        item(key = "hero_ema") {
            BentoCard(variant = "indigo") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(Modifier.weight(1f)) {
                        EyebrowText("Berat 7 Hari (EMA)")
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = metrics.trend.latest?.let {
                                "Log terbaru ${UnitFormatter.formatWeight(metrics.trend.latestRawKg, wUnit)} • ${UnitFormatter.formatShortDateId(it.dateKey)}"
                            } ?: "Belum ada timbangan tercatat",
                            fontSize = 12.sp,
                            color = RfColors.TextSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(RfColors.OrangeSoft)
                            .border(1.dp, Color(0x55FF6A1A), RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenWeightSheet)
                            .padding(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = RfColors.OrangeBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Catat Berat", color = RfColors.OrangeBright, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = UnitFormatter.formatWeightValue(activeWeightKg, wUnit, 2),
                        style = tabularStyle(48f, FontWeight.Light, RfColors.TextPrimary, -1.8f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = wUnit.label.uppercase(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = RfColors.TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val good = metrics.trend.delta7dEmaKg <= 0.0
                    MetricPill(
                        "${UnitFormatter.formatSignedWeight(metrics.trend.delta7dEmaKg, wUnit)} / 7 hr EMA",
                        bgColor = if (good) RfColors.GoodSoft else RfColors.WarnSoft,
                        textColor = if (good) RfColors.Good else RfColors.Warn
                    )
                    MetricPill("EMA-14: ${UnitFormatter.formatWeight(metrics.trend.ema14, wUnit)}", RfColors.PurpleSoft, Color(0xFFC4B5FD))
                    if (metrics.trend.previous != null) {
                        MetricPill("Δ hari: ${UnitFormatter.formatSignedWeight(metrics.trend.deltaDayKg, wUnit)}")
                    }
                }

                val latestNoise = metrics.trend.latest?.noise
                if (noiseDetectionEnabled && latestNoise?.isNoise == true) {
                    Spacer(Modifier.height(12.dp))
                    NoticeBanner(
                        title = latestNoise.label.orEmpty(),
                        subtitle = latestNoise.reasons.takeIf { it.isNotEmpty() }?.let { "Konteks: ${it.joinToString(" • ")}" },
                        icon = {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                null,
                                tint = RfColors.Warn,
                                modifier = Modifier.size(18.dp).padding(top = 1.dp)
                            )
                        }
                    )
                }
            }
        }

        // Checkpoint & Weekly Calories Dual Cards
        item(key = "dual_stats") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                BentoCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                    EyebrowText("Ke Checkpoint")
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            UnitFormatter.formatWeightValue(abs(gapShort), wUnit, 1),
                            style = tabularStyle(30f, FontWeight.Normal, RfColors.TextPrimary, -1f)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(wUnit.label, fontSize = 12.sp, color = RfColors.TextMuted, modifier = Modifier.padding(bottom = 5.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("CP1: ${UnitFormatter.formatWeight(profile.shortGoalKg, wUnit, 1)}", fontSize = 11.5.sp, color = RfColors.TextPrimary, maxLines = 1)
                    Text(
                        "CP2: ${UnitFormatter.formatWeight(profile.longGoalKg, wUnit, 1)} ${if (gapLong > 0) "(−${UnitFormatter.formatWeightValue(gapLong, wUnit, 1)})" else "✓"}",
                        fontSize = 11.5.sp, color = RfColors.TextSecondary, maxLines = 1
                    )
                    Spacer(Modifier.height(8.dp))
                    SegmentedProgressBar(ratio = cpRatio)
                }

                BentoCard(variant = "warm", modifier = Modifier.weight(1f), padding = 14.dp) {
                    EyebrowText("Kalori 7 Hari")
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            UnitFormatter.formatIntId(metrics.weekKcal),
                            style = tabularStyle(30f, FontWeight.Normal, RfColors.TextPrimary, -1f)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("kkal", fontSize = 12.sp, color = RfColors.TextMuted, modifier = Modifier.padding(bottom = 5.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${metrics.weekSessionsCount} sesi • ${metrics.weekDurationMin} mnt", fontSize = 11.5.sp, color = RfColors.TextSecondary, maxLines = 1)
                    Text("Berat aktif: ${UnitFormatter.formatWeight(metrics.latestWeight.weightKg, wUnit, 1)}", fontSize = 11.5.sp, color = RfColors.TextPrimary, maxLines = 1)
                    Spacer(Modifier.height(8.dp))
                    SecondaryDarkButton(
                        text = "+ Log Lari / Sesi",
                        onClick = onOpenManualWorkout,
                        modifier = Modifier.fillMaxWidth().height(36.dp)
                    )
                }
            }
        }

        // Multi-Ring Progress Card
        item(key = "rings") {
            BentoCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        EyebrowText("Akuntabilitas")
                        Text("Progres 7 Hari Terakhir", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                    }
                    MetricPill("$avgPct% rata-rata", RfColors.OrangeSoft, RfColors.OrangeBright)
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    RingRatioStat("${metrics.weekSessionsCount}", "/$sGoal", "Sesi ($sPct%)", RfColors.Orange, Modifier.weight(1f))
                    RingRatioStat("${metrics.weekWeightDaysCount}", "/$wGoal", "Log Berat ($wPct%)", RfColors.Violet, Modifier.weight(1f))
                    RingRatioStat(
                        String.format(java.util.Locale.US, "%.1f", UnitFormatter.fromKm(metrics.weekDistanceKm, dUnit)),
                        "/${UnitFormatter.fromKm(dGoal, dUnit).roundToInt()}",
                        "${dUnit.label} ($dPct%)",
                        RfColors.IndigoRing,
                        Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ConcentricRingsCanvas(sPct, wPct, dPct, avgPct)
                }
            }
        }

        // Quick Preset & Primary Orange CTA
        item(key = "quick_preset") {
            BentoCard(variant = "warm") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        EyebrowText("Preset Cepat")
                        Text(preset.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                    }
                    MetricPill(preset.badge, RfColors.PurpleSoft, Color(0xFFC4B5FD))
                }
                Spacer(Modifier.height(4.dp))
                Text(preset.description, fontSize = 12.5.sp, color = RfColors.TextSecondary, lineHeight = 17.5.sp)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    ExerciseCatalog.presets.forEach { p ->
                        RfChip(label = p.shortName, selected = p.id == preset.id, onClick = { onSelectPreset(p.id) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                EyebrowText("Skala Durasi Interval")
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(0.75 to "Ringkas", 1.0 to "Standar", 1.25 to "Ekstra", 1.5 to "Penuh").forEach { (sc, lbl) ->
                        RfChip(
                            label = lbl,
                            selected = selectedScale == sc,
                            onClick = { onSelectScale(sc) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${preset.steps.size} segmen • ±${UnitFormatter.formatDuration(estDurSec)}", fontSize = 12.sp, color = RfColors.TextSecondary)
                    Text("±$estKcal kkal", style = tabularStyle(12.5f, FontWeight.SemiBold, RfColors.OrangeBright))
                }
                Spacer(Modifier.height(12.dp))
                PrimaryOrangeButton(
                    text = "Mulai Sesi",
                    onClick = { onStartPreset(preset, selectedScale) },
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                )
            }
        }

        // Interactive Body Map Card (Front/Back)
        item(key = "bodymap") {
            BentoCard(variant = "indigo") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        EyebrowText("Peta Beban Latihan")
                        Text("Beban Otot 7 Hari", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x0EFFFFFF))
                            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(999.dp))
                            .padding(3.dp)
                    ) {
                        SideToggleBtn("Depan", bodyFront) { onBodySide(true) }
                        SideToggleBtn("Belakang", !bodyFront) { onBodySide(false) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column {
                        Text("${metrics.muscleLoad.activeCount}/${metrics.muscleLoad.totalGroups}", style = tabularStyle(24f, FontWeight.Normal, RfColors.TextPrimary))
                        Text("Kelompok Aktif", fontSize = 11.sp, color = RfColors.TextMuted)
                    }
                    Column {
                        Text("${metrics.muscleLoad.balanceScore}/100", style = tabularStyle(24f, FontWeight.Normal, RfColors.TextPrimary))
                        Text("Cakupan Latihan", fontSize = 11.sp, color = RfColors.TextMuted)
                    }
                }
                Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                    BodyMapCanvas(
                        regions = metrics.muscleLoad.regions,
                        isFront = bodyFront,
                        selectedMuscle = selectedMuscle,
                        onSelectMuscle = onSelectMuscle
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(Color(0xFF2A2E3F), "Istirahat")
                    Spacer(Modifier.width(12.dp))
                    LegendDot(Color(0xAA8B5CF6), "Ringan–Sedang")
                    Spacer(Modifier.width(12.dp))
                    LegendDot(RfColors.Orange, "Tinggi")
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MuscleGroup.entries.forEach { mg ->
                        val pct = metrics.muscleLoad.regions[mg]?.pct ?: 0
                        RfChip(
                            label = "${mg.labelId} $pct%",
                            selected = selectedMuscle == mg,
                            onClick = { onSelectMuscle(mg) }
                        )
                    }
                }
                if (selectedMuscle != null) {
                    val info = metrics.muscleLoad.regions[selectedMuscle]
                    if (info != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x0DFFFFFF))
                                .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${info.group.labelId} — ${info.pct}% (${info.level})", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                                Text("${info.sessions} sesi • ±${info.minutes} mnt tertimbang", fontSize = 11.5.sp, color = RfColors.TextMuted)
                            }
                            Text(
                                "Lihat Gerakan",
                                color = RfColors.OrangeBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onFilterMuscleExercises(info.group) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Visualisasi ilustratif beban latihan 7 hari terakhir (bukan scan tubuh 3D medis atau estimasi lemak tubuh).",
                    fontSize = 10.5.sp,
                    color = RfColors.TextMuted,
                    lineHeight = 14.5.sp
                )
            }
        }

        // Transparent Algorithm Card (TDEE Adaptive, ACWR, Plateau)
        item(key = "analysis") {
            BentoCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        EyebrowText("Beban & Kalori")
                        Text("Beban & TDEE Adaptif", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                    }
                    RfChip(
                        label = if (showFormulaCard) "Tutup Rumus" else "Cek Rumus",
                        selected = showFormulaCard,
                        accentPurple = true,
                        onClick = onToggleFormulaCard
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        EyebrowText("TDEE Adaptif")
                        Text("${metrics.tdee.adaptiveTdee} kkal", style = tabularStyle(22f, FontWeight.Normal, RfColors.TextPrimary))
                        Spacer(Modifier.height(4.dp))
                        MetricPill(
                            metrics.tdee.confidenceLabel,
                            bgColor = if (metrics.tdee.confidence == "high") RfColors.GoodSoft else RfColors.PurpleSoft,
                            textColor = if (metrics.tdee.confidence == "high") RfColors.Good else RfColors.VioletText
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        EyebrowText("ACWR (7h vs 28h)")
                        val ratioTxt = metrics.acwr.ratio?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "—"
                        Text(ratioTxt, style = tabularStyle(22f, FontWeight.Normal, RfColors.TextPrimary))
                        Spacer(Modifier.height(4.dp))
                        val (bg, fg) = when (metrics.acwr.status) {
                            "high_risk" -> RfColors.DangerSoft to RfColors.Danger
                            "caution" -> RfColors.WarnSoft to RfColors.Warn
                            "optimal" -> RfColors.GoodSoft to RfColors.Good
                            else -> RfColors.PurpleSoft to RfColors.VioletText
                        }
                        MetricPill(metrics.acwr.label, bg, fg)
                    }
                }
                Spacer(Modifier.height(10.dp))
                val acwrRatio = ((metrics.acwr.ratio ?: 0.4) / 1.8).toFloat()
                SegmentedProgressBar(ratio = acwrRatio, labelLeft = "0.0 Pemulihan", labelRight = "1.8 Deload")
                Spacer(Modifier.height(8.dp))
                Text(metrics.acwr.advice, fontSize = 12.sp, color = RfColors.TextSecondary, lineHeight = 17.sp)

                if (metrics.plateau.isPlateau) {
                    Spacer(Modifier.height(10.dp))
                    NoticeBanner(
                        title = "Plateau 14 Hari Terdeteksi",
                        subtitle = "${metrics.plateau.message}\nSaran: ${metrics.plateau.suggestion.orEmpty()}",
                        isPurple = true
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Status Tren 14 Hari", fontSize = 12.sp, color = RfColors.TextSecondary)
                        Text(
                            when (metrics.plateau.status) {
                                "progressing" -> "Bergerak searah target"
                                "near_target" -> "Dekat zona target"
                                else -> "Membangun data"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = RfColors.TextPrimary
                        )
                    }
                }

                if (showFormulaCard) {
                    Spacer(Modifier.height(10.dp))
                    FormulaBox(
                        "MET: ${MetEngine.FORMULA_LABEL}\n" +
                            "TDEE Adaptif: ${metrics.tdee.formulaText}\n" +
                            "ACWR: ${metrics.acwr.formula} (7h: ${metrics.acwr.acuteLoad7d} • 28h avg: ${metrics.acwr.chronicWeeklyAvg})"
                    )
                }
            }
        }
        } // end if (!simpleMode)
    }
}

@Composable
private fun TodayQuickLogsCard(
    metrics: DashboardMetrics,
    onEditTodayWeight: () -> Unit,
    onOpenWeightSheet: () -> Unit,
    onOpenManualWorkout: () -> Unit,
    onEditWorkout: (WorkoutSession) -> Unit,
    onDeleteWorkout: (WorkoutSession) -> Unit,
    onOpenSkipSheet: () -> Unit
) {
    val wUnit = metrics.profile.weightUnit
    val todayW = metrics.todayWeightLog
    val todayWorkouts = metrics.todayWorkouts
    val todaySkip = metrics.todaySkip

    BentoCard(variant = "indigo", padding = 15.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                EyebrowText("Catatan Hari Ini")
                Text(
                    "Salah input? Ketuk item untuk ubah",
                    fontSize = 11.5.sp,
                    color = RfColors.TextMuted
                )
            }
            MetricPill(
                text = UnitFormatter.formatShortDateId(metrics.todayKey),
                bgColor = Color(0x16FFFFFF),
                textColor = RfColors.TextSecondary
            )
        }

        Spacer(Modifier.height(10.dp))

        // Baris 1: Berat Badan Hari Ini
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x0DFFFFFF))
                .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(14.dp))
                .clickable { if (todayW != null) onEditTodayWeight() else onOpenWeightSheet() }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("today_weight_row")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RfColors.PurpleSoft)
            ) {
                Icon(Icons.Rounded.Scale, contentDescription = null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Berat Badan Hari Ini", fontSize = 11.5.sp, color = RfColors.TextMuted)
                if (todayW != null) {
                    Text(
                        "${UnitFormatter.formatWeight(todayW.weightKg, wUnit)} • jam ${UnitFormatter.toLocalTimeStr(todayW.timestampIso)}",
                        style = tabularStyle(14f, FontWeight.SemiBold, RfColors.TextPrimary)
                    )
                } else {
                    Text("Belum ditimbang", fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = RfColors.TextSecondary)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (todayW != null) Color(0x1AFFFFFF) else RfColors.OrangeSoft)
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Text(
                    if (todayW != null) "Ubah" else "+ Catat",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (todayW != null) RfColors.TextPrimary else RfColors.OrangeBright
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Baris 2: Aktivitas / Skip Hari Ini
        if (todayWorkouts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                todayWorkouts.forEach { w ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x1434D399))
                            .border(1.dp, Color(0x3634D399), RoundedCornerShape(14.dp))
                            .clickable { onEditWorkout(w) }
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x2834D399))
                        ) {
                            Icon(Icons.Rounded.FitnessCenter, null, tint = RfColors.Good, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                w.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RfColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${UnitFormatter.formatDuration(w.durationSec)} • ${w.kcal} kkal",
                                fontSize = 11.5.sp,
                                color = RfColors.Good
                            )
                        }
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit sesi",
                            tint = RfColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { onDeleteWorkout(w) }
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus sesi",
                                tint = RfColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "+ Catat sesi tambahan",
                    color = RfColors.OrangeBright,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenManualWorkout)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        } else if (todaySkip != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(RfColors.PurpleSoft)
                    .border(1.dp, Color(0x557C5CFF), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenSkipSheet)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x287C5CFF))
                ) {
                    Icon(Icons.Rounded.EventBusy, null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Izin / Istirahat Hari Ini", fontSize = 11.5.sp, color = Color(0xFFC4B5FD))
                    Text(
                        todaySkip.reason.labelId + if (todaySkip.note.isNotBlank()) " • ${todaySkip.note}" else "",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RfColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x22FFFFFF))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Ubah", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryDarkButton(
                    text = "+ Log Latihan",
                    onClick = onOpenManualWorkout,
                    modifier = Modifier.weight(1f)
                )
                SecondaryDarkButton(
                    text = "Skip / Istirahat",
                    onClick = onOpenSkipSheet,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RingRatioStat(num: String, den: String, label: String, dotColor: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(num, style = tabularStyle(20f, FontWeight.Medium, RfColors.TextPrimary))
            Text(den, style = tabularStyle(14f, FontWeight.Normal, RfColors.TextMuted), modifier = Modifier.padding(bottom = 2.dp))
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 10.5.sp, color = RfColors.TextSecondary, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SideToggleBtn(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) Color(0x477C5CFF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) Color.White else RfColors.TextSecondary
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 10.5.sp, color = RfColors.TextMuted)
    }
}
