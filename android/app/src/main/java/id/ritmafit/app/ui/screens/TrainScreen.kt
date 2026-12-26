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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.engine.MetEngine
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.ExerciseCategory
import id.ritmafit.app.model.ExerciseDef
import id.ritmafit.app.model.MuscleGroup
import id.ritmafit.app.model.RoutinePreset
import id.ritmafit.app.model.WorkoutSegment
import id.ritmafit.app.ui.DashboardMetrics
import id.ritmafit.app.ui.components.ExerciseMotionData
import id.ritmafit.app.ui.components.ExercisePoseVisual
import id.ritmafit.app.ui.components.MotionType
import id.ritmafit.app.ui.theme.BentoCard
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfChip
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton
import id.ritmafit.app.ui.theme.tabularStyle

private val TrainFilterOptions = listOf(
    "semua" to "Semua (${ExerciseCatalog.exercises.size})",
    "dumbbell" to "Dumbbell",
    "kardio" to "Kardio",
    "kekuatan" to "Kekuatan",
    "mobilitas" to "Mobilitas",
    "olahraga" to "Olahraga Umum",
    "hujan" to "Indoor Hujan"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainScreen(
    metrics: DashboardMetrics,
    hasDumbbell: Boolean,
    hasJumpRope: Boolean,
    hasTummyTrimmer: Boolean,
    subView: Int,
    filter: String,
    searchQuery: String,
    muscleFilter: MuscleGroup?,
    onSelectSubView: (Int) -> Unit,
    onSelectFilter: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onClearMuscleFilter: () -> Unit,
    onOpenExercise: (ExerciseDef) -> Unit,
    onStartPreset: (RoutinePreset) -> Unit,
    onUpdateSchedule: (Int, String) -> Unit,
    onOpenManualWorkout: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues
) {
    val filtered = remember(filter, searchQuery, muscleFilter) {
        val q = searchQuery.trim().lowercase()
        ExerciseCatalog.exercises.filter { ex ->
            val catOk = when (filter) {
                "kardio" -> ex.category == ExerciseCategory.KARDIO
                "kekuatan" -> ex.category == ExerciseCategory.KEKUATAN
                "mobilitas" -> ex.category == ExerciseCategory.MOBILITAS
                "dumbbell" -> ex.id.startsWith("dumbbell-") || ex.equipment.contains("dumbbell", ignoreCase = true)
                "olahraga" -> ExerciseCatalog.isGeneralSport(ex.id)
                "hujan" -> ex.rainyDay
                else -> true
            }
            val muscleOk = muscleFilter == null || ex.primaryMuscles.contains(muscleFilter) || ex.secondaryMuscles.contains(muscleFilter)
            val searchOk = q.isEmpty() || "${ex.name} ${ex.category.labelId} ${ex.equipment} ${ex.primaryMuscles.joinToString { it.labelId }}".lowercase().contains(q)
            catOk && muscleOk && searchOk
        }
    }

    val todayIdx = remember(metrics.todayKey) { UnitFormatter.weekdayIndexMon0(metrics.todayKey) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp, end = 14.dp,
            top = contentPadding.calculateTopPadding() + 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "subtabs") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                RfChip("Katalog (${ExerciseCatalog.exercises.size})", subView == 0, onClick = { onSelectSubView(0) })
                RfChip("Rutinitas Siap", subView == 1, onClick = { onSelectSubView(1) })
                RfChip("Jadwal Mingguan", subView == 2, onClick = { onSelectSubView(2) })
            }
        }

        when (subView) {
            1 -> {
                items(ExerciseCatalog.presets, key = { it.id }) { p ->
                    val steps = remember(p.id, hasDumbbell, hasJumpRope, hasTummyTrimmer) {
                        ExerciseCatalog.buildAdaptedSessionSteps(p, 1.0, hasDumbbell, hasJumpRope, hasTummyTrimmer)
                    }
                    val adaptedTitle = remember(p.id, hasDumbbell, hasJumpRope, hasTummyTrimmer) {
                        ExerciseCatalog.adaptedPresetTitle(p, hasDumbbell, hasJumpRope, hasTummyTrimmer)
                    }
                    val adaptedShort = remember(p.id, hasDumbbell, hasJumpRope, hasTummyTrimmer) {
                        ExerciseCatalog.adaptedPresetShortName(p, hasDumbbell, hasJumpRope, hasTummyTrimmer)
                    }
                    val adaptedDesc = remember(p.id, hasDumbbell, hasJumpRope, hasTummyTrimmer) {
                        ExerciseCatalog.adaptedPresetDescription(p, hasDumbbell, hasJumpRope, hasTummyTrimmer)
                    }
                    val dur = remember(steps) { ExerciseCatalog.estimateStepsDurationSec(steps) }
                    val kcal = remember(steps, metrics.latestWeight.weightKg) {
                        val segs = steps.map { WorkoutSegment(it.exerciseId, it.name, it.met, it.workSec * if (it.unilateral) 2 else 1) }
                        MetEngine.calculateSessionCalories(segs, metrics.latestWeight.weightKg).kcal
                    }
                    val equipLabel = remember(steps) {
                        val keys = steps.mapNotNull { st ->
                            ExerciseCatalog.findById(st.exerciseId)?.let { ExerciseCatalog.requiredEquipmentKey(it) }
                        }.distinct()
                        if (keys.isEmpty()) "Tanpa alat"
                        else "Alat: " + keys.joinToString(", ") {
                            when (it) {
                                "dumbbell" -> "Dumbbell"
                                "jump_rope" -> "Tali Skipping"
                                "tummy_trimmer" -> "Tummy Trimmer"
                                else -> it
                            }
                        }
                    }
                    BentoCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                EyebrowText("${p.badge} • ${steps.size} gerakan")
                                Text(adaptedTitle, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                            }
                            MetricPill("±$kcal kkal", RfColors.OrangeSoft, RfColors.OrangeBright)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(adaptedDesc, fontSize = 12.5.sp, color = RfColors.TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Estimasi ±${UnitFormatter.formatDuration(dur)}", fontSize = 12.sp, color = RfColors.TextMuted)
                            Text(equipLabel, fontSize = 12.sp, color = if (equipLabel == "Tanpa alat") RfColors.Good else RfColors.VioletText)
                        }
                        Spacer(Modifier.height(10.dp))
                        PrimaryOrangeButton(
                            text = "Lihat & Mulai $adaptedShort",
                            onClick = { onStartPreset(p) },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(19.dp)) }
                        )
                    }
                }
            }
            2 -> {
                item(key = "schedule_card") {
                    BentoCard {
                        EyebrowText("Jadwal Rutin")
                        Text("Senin–Minggu", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        metrics.schedule.days.forEachIndexed { idx, d ->
                            val isToday = idx == todayIdx
                            val isRest = d.presetId == "rest"
                            val selectedPreset = remember(d.presetId) { if (isRest) null else ExerciseCatalog.findPreset(d.presetId) }
                            var menuExpanded by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isToday) Color(0x18FF6A1A) else Color(0x09FFFFFF))
                                    .border(1.dp, if (isToday) Color(0x66FF6A1A) else RfColors.BorderSubtle, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(UnitFormatter.DAY_NAMES_ID[idx], fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                                        if (isToday) {
                                            Spacer(Modifier.width(6.dp))
                                            MetricPill("Hari Ini", RfColors.OrangeSoft, RfColors.OrangeBright)
                                        }
                                    }
                                    Text(
                                        if (isRest) "Hari Istirahat (Rest)"
                                        else selectedPreset?.let {
                                            ExerciseCatalog.adaptedPresetShortName(it, hasDumbbell, hasJumpRope, hasTummyTrimmer)
                                        }.orEmpty(),
                                        fontSize = 12.sp,
                                        color = if (isRest) Color(0xFFC4B5FD) else RfColors.TextMuted
                                    )
                                }
                                Box {
                                    SecondaryDarkButton(text = "Ganti", onClick = { menuExpanded = true })
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false },
                                        containerColor = RfColors.CardElevated
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Hari Istirahat (Rest)", color = Color(0xFFC4B5FD), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold) },
                                            onClick = {
                                                menuExpanded = false
                                                onUpdateSchedule(idx, "rest")
                                            }
                                        )
                                        ExerciseCatalog.presets.forEach { pr ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        ExerciseCatalog.adaptedPresetTitle(pr, hasDumbbell, hasJumpRope, hasTummyTrimmer),
                                                        color = RfColors.TextPrimary,
                                                        fontSize = 13.5.sp
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onUpdateSchedule(idx, pr.id)
                                                }
                                            )
                                        }
                                    }
                                }
                                if (selectedPreset != null) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(RfColors.OrangeSoft)
                                            .clickable { onStartPreset(selectedPreset) }
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Mulai", tint = RfColors.OrangeBright)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                item(key = "search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Cari gerakan (Squat, Plank, Sepeda, Badminton…)", color = RfColors.TextMuted, fontSize = 13.5.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = RfColors.TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RfColors.Orange,
                            unfocusedBorderColor = RfColors.BorderSubtle,
                            focusedContainerColor = RfColors.CardDark,
                            unfocusedContainerColor = RfColors.CardDark,
                            focusedTextColor = RfColors.TextPrimary,
                            unfocusedTextColor = RfColors.TextPrimary
                        )
                    )
                }
                item(key = "filters") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        TrainFilterOptions.forEach { (k, lbl) ->
                            RfChip(lbl, filter == k, onClick = { onSelectFilter(k) })
                        }
                        if (muscleFilter != null) {
                            RfChip("Otot: ${muscleFilter.labelId} ✕", true, accentPurple = true, onClick = onClearMuscleFilter)
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        BentoCard {
                            Text("Tidak ada gerakan yang cocok", fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                            Text("Ubah kata kunci pencarian atau reset filter otot.", fontSize = 12.5.sp, color = RfColors.TextSecondary)
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { ex ->
                        val est10 = remember(ex.id, metrics.latestWeight.weightKg) {
                            MetEngine.calculateCalories(ex.met, metrics.latestWeight.weightKg, 600).kcal
                        }
                        val motionMeta = remember(ex.id) { ExerciseMotionData.metaFor(ex.id) }
                        val (motionBg, motionFg) = when (motionMeta.type) {
                            MotionType.ISOMETRIC -> RfColors.GoodSoft to RfColors.Good
                            MotionType.CONTINUOUS -> RfColors.PurpleSoft to RfColors.VioletText
                            MotionType.REPETITIVE -> RfColors.OrangeSoft to RfColors.OrangeBright
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(RfColors.CardDark)
                                .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(18.dp))
                                .clickable { onOpenExercise(ex) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExercisePoseVisual(ex.id, modifier = Modifier.size(72.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ex.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                                Spacer(Modifier.height(4.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MetricPill(motionMeta.type.badge, motionBg, motionFg)
                                    MetricPill("MET ${String.format(java.util.Locale.US, "%.1f", ex.met)}", RfColors.PurpleSoft, Color(0xFFC4B5FD))
                                    Text("~$est10 kkal/10m", style = tabularStyle(11.5f, FontWeight.Normal, RfColors.TextSecondary))
                                    if (ex.unilateral) {
                                        Text("Ki/Ka", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = RfColors.OrangeBright)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${ex.primaryMuscles.joinToString { it.labelId }} • ${ex.difficulty}",
                                    fontSize = 11.5.sp,
                                    color = RfColors.TextMuted
                                )
                            }
                        }
                    }
                }
                item(key = "manual_cta") {
                    Spacer(Modifier.height(4.dp))
                    SecondaryDarkButton(
                        text = "+ Catat Sesi / Lari Manual",
                        onClick = onOpenManualWorkout,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
