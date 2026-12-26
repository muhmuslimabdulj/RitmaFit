package id.ritmafit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.engine.MetEngine
import id.ritmafit.app.engine.RecommendationEngine
import id.ritmafit.app.model.AppSettings
import id.ritmafit.app.model.ExerciseDef
import id.ritmafit.app.model.SessionTimelineStep
import id.ritmafit.app.model.WorkoutSegment
import id.ritmafit.app.ui.ActiveSheet
import id.ritmafit.app.ui.DashboardMetrics
import id.ritmafit.app.ui.components.ExerciseMotionData
import id.ritmafit.app.ui.components.ExercisePoseVisual
import id.ritmafit.app.ui.components.MotionType
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfChip
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton
import kotlin.math.max
import kotlin.math.roundToInt

private data class PreviewStepItem(
    val uid: Int,
    val originalExId: String,
    val exerciseId: String,
    val baseWorkSec: Int,
    val baseRestSec: Int,
    val autoSwappedFromName: String? = null,
    val manuallyEdited: Boolean = false
)

/**
 * Briefing Coach & Kostumisasi Latihan Sebelum Timer Dimulai.
 * Menampilkan alasan ilmiah sesi & tiap gerakan, adaptasi alat otomatis,
 * serta kebebasan mengganti, menghapus, atau menambah gerakan.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionPreviewSheetContent(
    sheet: ActiveSheet.SessionPreview,
    metrics: DashboardMetrics,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onStartCustomSession: (String, String, String?, List<SessionTimelineStep>) -> Unit
) {
    val preset = remember(sheet.presetId) {
        sheet.presetId?.let { ExerciseCatalog.findPreset(it) } ?: ExerciseCatalog.presets.first()
    }
    var scale by remember(sheet) { mutableDoubleStateOf(sheet.initialScale) }
    var nextUid by remember(sheet) { mutableIntStateOf(100) }
    var swappingUid by remember(sheet) { mutableStateOf<Int?>(null) }
    var demoUid by remember(sheet) { mutableStateOf<Int?>(null) }
    var showAllAlts by remember(sheet) { mutableStateOf(false) }
    var showAddPicker by remember(sheet) { mutableStateOf(false) }

    var items by remember(sheet) {
        mutableStateOf(
            preset.steps.mapIndexedNotNull { idx, step ->
                val rawEx = ExerciseCatalog.findById(step.exerciseId) ?: return@mapIndexedNotNull null
                val adapted = ExerciseCatalog.findSmartReplacement(
                    rawEx,
                    hasDumbbell = settings.hasDumbbell,
                    hasJumpRope = settings.hasJumpRope,
                    hasTummyTrimmer = settings.hasTummyTrimmer
                )
                PreviewStepItem(
                    uid = idx + 1,
                    originalExId = rawEx.id,
                    exerciseId = adapted.id,
                    baseWorkSec = step.workSec,
                    baseRestSec = step.restSec,
                    autoSwappedFromName = if (adapted.id != rawEx.id) rawEx.name else null
                )
            }
        )
    }

    fun applyEquipmentChange(hasDb: Boolean, hasJr: Boolean, hasTt: Boolean) {
        onUpdateSettings {
            it.copy(
                hasDumbbell = hasDb,
                hasJumpRope = hasJr,
                hasTummyTrimmer = hasTt
            )
        }
        items = items.map { item ->
            val currentEx = ExerciseCatalog.findById(item.exerciseId) ?: return@map item
            val origEx = ExerciseCatalog.findById(item.originalExId)
            // Jika alat baru dinyalakan & gerakan asli sekarang tersedia (dan belum diubah manual), kembalikan ke gerakan asli
            if (!item.manuallyEdited && origEx != null &&
                origEx.id != currentEx.id &&
                ExerciseCatalog.isAvailableForEquipment(origEx, hasDb, hasJr, hasTt)
            ) {
                item.copy(exerciseId = origEx.id, autoSwappedFromName = null)
            } else if (!ExerciseCatalog.isAvailableForEquipment(currentEx, hasDb, hasJr, hasTt)) {
                val rep = ExerciseCatalog.findSmartReplacement(currentEx, hasDb, hasJr, hasTt)
                item.copy(
                    exerciseId = rep.id,
                    autoSwappedFromName = if (rep.id != currentEx.id) currentEx.name else null
                )
            } else {
                item
            }
        }
    }

    val resolvedSteps = remember(items, scale) {
        items.mapNotNull { item ->
            val ex = ExerciseCatalog.findById(item.exerciseId) ?: return@mapNotNull null
            SessionTimelineStep(
                exerciseId = ex.id,
                name = ex.name,
                category = ex.category,
                met = ex.met,
                unilateral = ex.unilateral,
                workSec = max(10, (item.baseWorkSec * scale).roundToInt()),
                restSec = max(0, (item.baseRestSec * if (scale < 1.0) 0.85 else 1.0).roundToInt()),
                cue = ex.cue
            )
        }
    }

    val estDurationSec = remember(resolvedSteps) { ExerciseCatalog.estimateStepsDurationSec(resolvedSteps) }
    val estMinutes = max(1, (estDurationSec / 60.0).roundToInt())
    val estKcal = remember(resolvedSteps, metrics.latestWeight.weightKg) {
        val segs = resolvedSteps.map {
            WorkoutSegment(it.exerciseId, it.name, it.met, it.workSec * if (it.unilateral) 2 else 1)
        }
        MetEngine.calculateSessionCalories(segs, metrics.latestWeight.weightKg).kcal
    }

    val targetedMuscles = remember(items) {
        items.flatMap { ExerciseCatalog.findById(it.exerciseId)?.primaryMuscles.orEmpty() }
            .distinct()
            .take(5)
    }

    val hasAnyDumbbellStep = remember(items) {
        items.any { ExerciseCatalog.findById(it.exerciseId)?.let { ex -> ExerciseCatalog.requiredEquipmentKey(ex) == "dumbbell" } == true }
    }
    val hasAnyJumpRopeStep = remember(items) {
        items.any { ExerciseCatalog.findById(it.exerciseId)?.let { ex -> ExerciseCatalog.requiredEquipmentKey(ex) == "jump_rope" } == true }
    }
    val hasAnyTrimmerStep = remember(items) {
        items.any { ExerciseCatalog.findById(it.exerciseId)?.let { ex -> ExerciseCatalog.requiredEquipmentKey(ex) == "tummy_trimmer" } == true }
    }

    val effectiveTitle = remember(preset?.id, sheet.title, hasAnyDumbbellStep, hasAnyJumpRopeStep, hasAnyTrimmerStep) {
        if (preset != null) {
            ExerciseCatalog.adaptedPresetTitle(
                preset = preset,
                hasDumbbell = hasAnyDumbbellStep,
                hasJumpRope = hasAnyJumpRopeStep,
                hasTummyTrimmer = hasAnyTrimmerStep
            )
        } else {
            sheet.title
        }
    }

    val effectiveCoachHeadline = remember(
        sheet.coachHeadline,
        preset?.id,
        effectiveTitle,
        hasAnyDumbbellStep,
        hasAnyJumpRopeStep,
        hasAnyTrimmerStep
    ) {
        val raw = sheet.coachHeadline
        when {
            raw.isBlank() -> ""
            !hasAnyDumbbellStep && raw.contains("dumbbell", ignoreCase = true) ->
                if (raw.contains(":")) "${raw.substringBefore(":")}: Kekuatan Tanpa Alat" else effectiveTitle
            !hasAnyJumpRopeStep && (raw.contains("jump rope", ignoreCase = true) || raw.contains("skipping", ignoreCase = true)) ->
                if (raw.contains(":")) "${raw.substringBefore(":")}: Kardio Interval" else effectiveTitle
            !hasAnyTrimmerStep && raw.contains("trimmer", ignoreCase = true) ->
                if (raw.contains(":")) "${raw.substringBefore(":")}: Core & Postur" else effectiveTitle
            else -> raw
        }
    }

    val missingEquipCount = remember(items, settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer) {
        items.count { item ->
            val ex = ExerciseCatalog.findById(item.exerciseId) ?: return@count false
            !ExerciseCatalog.isAvailableForEquipment(ex, settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer)
        }
    }

    // Header
    EyebrowText("Pratinjau & Kustomisasi Sesi")
    Spacer(Modifier.height(3.dp))
    Text(
        text = effectiveTitle,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = RfColors.TextPrimary
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MetricPill("${resolvedSteps.size} gerakan", RfColors.PurpleSoft, RfColors.VioletText)
        MetricPill("±$estMinutes menit", Color(0x16FFFFFF), RfColors.TextPrimary)
        MetricPill("±$estKcal kkal", RfColors.OrangeSoft, RfColors.OrangeBright)
    }

    // Analisa & Alasan Coach
    Spacer(Modifier.height(12.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x187C5CFF))
            .border(1.dp, Color(0x407C5CFF), RoundedCornerShape(16.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RfColors.VioletText, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "Analisa Coach: Kenapa Sesi Ini Dipilih?",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = RfColors.VioletText
            )
        }
        if (effectiveCoachHeadline.isNotBlank()) {
            Text(
                effectiveCoachHeadline,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = RfColors.TextPrimary
            )
        }
        sheet.coachReasons.forEach { reason ->
            Text(
                "• $reason",
                fontSize = 12.sp,
                color = RfColors.TextSecondary,
                lineHeight = 17.sp
            )
        }
        if (targetedMuscles.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                "Otot utama terlatih: ${targetedMuscles.joinToString(", ") { it.labelId }}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = RfColors.Good
            )
        }
    }

    // Peralatan yang dimiliki (langsung bisa dinyalakan/matikan)
    Spacer(Modifier.height(12.dp))
    EyebrowText("Peralatan yang Kamu Punya (Ketuk untuk Ubah)")
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        EquipmentToggleChip(
            label = "Dumbbell",
            owned = settings.hasDumbbell,
            onClick = { applyEquipmentChange(!settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer) }
        )
        EquipmentToggleChip(
            label = "Tali Skipping",
            owned = settings.hasJumpRope,
            onClick = { applyEquipmentChange(settings.hasDumbbell, !settings.hasJumpRope, settings.hasTummyTrimmer) }
        )
        EquipmentToggleChip(
            label = "Tummy Trimmer",
            owned = settings.hasTummyTrimmer,
            onClick = { applyEquipmentChange(settings.hasDumbbell, settings.hasJumpRope, !settings.hasTummyTrimmer) }
        )
    }
    Text(
        "Jika alat tidak dicentang, Coach otomatis mengganti gerakan ber-alat ke gerakan tanpa alat dengan target otot serupa.",
        fontSize = 11.sp,
        color = RfColors.TextMuted,
        lineHeight = 15.5.sp,
        modifier = Modifier.padding(top = 5.dp)
    )

    if (missingEquipCount > 0) {
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(RfColors.WarnSoft)
                .border(1.dp, Color(0x55FBBF24), RoundedCornerShape(13.dp))
                .padding(horizontal = 11.dp, vertical = 9.dp)
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RfColors.Warn, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "$missingEquipCount gerakan butuh alat yang belum dicentang.",
                fontSize = 11.8.sp,
                color = RfColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0x33FBBF24))
                    .clickable {
                        applyEquipmentChange(settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer)
                    }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text("Sesuaikan", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = RfColors.Warn)
            }
        }
    }

    // Skala Durasi
    Spacer(Modifier.height(12.dp))
    EyebrowText("Durasi & Tempo")
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf(0.75 to "Ringkas", 1.0 to "Standar", 1.25 to "Ekstra").forEach { (sc, lbl) ->
            RfChip(
                label = lbl,
                selected = kotlin.math.abs(scale - sc) < 0.05,
                accentPurple = false,
                onClick = { scale = sc },
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Daftar Gerakan + Alasan Tiap Gerakan + Tombol Custom (Ganti / Hapus)
    Spacer(Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        EyebrowText("Daftar Gerakan (${items.size})")
        Text("Bisa diganti atau dihapus", fontSize = 11.sp, color = RfColors.TextMuted)
    }
    Spacer(Modifier.height(7.dp))

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        items.forEachIndexed { idx, item ->
            val ex = ExerciseCatalog.findById(item.exerciseId) ?: return@forEachIndexed
            val workSec = max(10, (item.baseWorkSec * scale).roundToInt())
            val restSec = max(0, (item.baseRestSec * if (scale < 1.0) 0.85 else 1.0).roundToInt())
            val equipKey = ExerciseCatalog.requiredEquipmentKey(ex)
            val isEquipOk = ExerciseCatalog.isAvailableForEquipment(
                ex, settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer
            )
            val whyText = remember(ex.id, idx, items.size, settings.coachGoal, item.autoSwappedFromName, metrics.muscleLoad) {
                RecommendationEngine.explainExerciseChoice(
                    ex = ex,
                    muscleLoad = metrics.muscleLoad,
                    stepIndex = idx,
                    totalSteps = items.size,
                    coachGoal = settings.coachGoal,
                    wasAutoSwappedFrom = item.autoSwappedFromName
                )
            }
            val isSwappingThis = swappingUid == item.uid
            val isDemoOpen = demoUid == item.uid
            val motionMeta = remember(ex.id) { ExerciseMotionData.metaFor(ex.id) }
            val (motionBg, motionFg) = when (motionMeta.type) {
                MotionType.ISOMETRIC -> RfColors.GoodSoft to RfColors.Good
                MotionType.CONTINUOUS -> RfColors.PurpleSoft to RfColors.VioletText
                MotionType.REPETITIVE -> RfColors.OrangeSoft to RfColors.OrangeBright
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color(0x0DFFFFFF))
                    .border(
                        1.dp,
                        if (!isEquipOk) Color(0x66FBBF24) else if (isSwappingThis || isDemoOpen) Color(0x70FF6A1A) else RfColors.BorderSubtle,
                        RoundedCornerShape(15.dp)
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(RfColors.OrangeSoft)
                    ) {
                        Text(
                            "${idx + 1}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RfColors.OrangeBright
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = ex.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RfColors.TextPrimary
                        )
                        Text(
                            text = buildString {
                                append("$workSec dtk kerja")
                                if (ex.unilateral) append(" (×2 sisi)")
                                if (restSec > 0) append(" • $restSec dtk istirahat")
                            },
                            fontSize = 11.5.sp,
                            color = RfColors.TextSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { demoUid = if (isDemoOpen) null else item.uid }
                            .testTag("preview_demo_toggle_${item.uid}")
                    ) {
                        ExercisePoseVisual(ex.id, modifier = Modifier.size(54.dp))
                    }
                }

                if (isDemoOpen) {
                    Spacer(Modifier.height(9.dp))
                    ExercisePoseVisual(
                        exerciseId = ex.id,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                        animated = true,
                        showMotionBadge = true,
                        showPhaseCaption = true
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = motionMeta.guideHint,
                        fontSize = 11.5.sp,
                        color = RfColors.TextSecondary,
                        lineHeight = 16.sp
                    )
                }

                Spacer(Modifier.height(7.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    MetricPill(motionMeta.type.badge, motionBg, motionFg)
                    ex.primaryMuscles.forEach { mg ->
                        MetricPill(mg.labelId, RfColors.PurpleSoft, RfColors.VioletText)
                    }
                    val equipLabel = when {
                        equipKey == null -> "Tanpa alat"
                        !isEquipOk -> "Butuh ${equipLabelId(equipKey)}"
                        else -> "Alat: ${equipLabelId(equipKey)}"
                    }
                    MetricPill(
                        text = equipLabel,
                        bgColor = when {
                            !isEquipOk -> RfColors.WarnSoft
                            equipKey == null -> RfColors.GoodSoft
                            else -> Color(0x18FFFFFF)
                        },
                        textColor = when {
                            !isEquipOk -> RfColors.Warn
                            equipKey == null -> RfColors.Good
                            else -> RfColors.TextSecondary
                        }
                    )
                }

                Spacer(Modifier.height(7.dp))
                Text(
                    text = whyText,
                    fontSize = 11.8.sp,
                    color = RfColors.TextSecondary,
                    lineHeight = 16.5.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x0AFFFFFF))
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isSwappingThis) RfColors.OrangeSoft else Color(0x10FFFFFF))
                            .border(
                                1.dp,
                                if (isSwappingThis) Color(0x70FF6A1A) else RfColors.BorderSubtle,
                                RoundedCornerShape(11.dp)
                            )
                            .clickable {
                                swappingUid = if (isSwappingThis) null else item.uid
                                showAllAlts = false
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("swap_exercise_btn_${idx + 1}")
                    ) {
                        Icon(
                            Icons.Rounded.SwapHoriz,
                            contentDescription = "Ganti gerakan ${ex.name}",
                            tint = if (isSwappingThis) RfColors.OrangeBright else RfColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (isSwappingThis) "Tutup Pilihan" else "Ganti Gerakan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSwappingThis) RfColors.OrangeBright else RfColors.TextPrimary
                        )
                    }
                    if (items.size > 1) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0x14FB7185))
                                .border(1.dp, Color(0x38FB7185), RoundedCornerShape(11.dp))
                                .clickable {
                                    if (swappingUid == item.uid) swappingUid = null
                                    items = items.filterNot { it.uid == item.uid }
                                }
                                .padding(horizontal = 12.dp)
                                .testTag("remove_exercise_btn_${idx + 1}")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus ${ex.name}",
                                tint = RfColors.Danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Panel Pengganti Cerdas (Otot serupa & sesuai alat di paling atas)
                if (isSwappingThis) {
                    val allAlts = remember(item.exerciseId, settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer) {
                        ExerciseCatalog.sortedAlternativesFor(
                            currentExId = item.exerciseId,
                            hasDumbbell = settings.hasDumbbell,
                            hasJumpRope = settings.hasJumpRope,
                            hasTummyTrimmer = settings.hasTummyTrimmer
                        )
                    }
                    val visibleAlts = if (showAllAlts) allAlts else allAlts.take(6)

                    Spacer(Modifier.height(9.dp))
                    Text(
                        "Pilih Gerakan Pengganti (otot mirip & sesuai alat ditaruh paling atas):",
                        fontSize = 11.2.sp,
                        fontWeight = FontWeight.Medium,
                        color = RfColors.OrangeBright
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        visibleAlts.forEach { cand ->
                            val candEquipKey = ExerciseCatalog.requiredEquipmentKey(cand)
                            val candOk = ExerciseCatalog.isAvailableForEquipment(
                                cand, settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer
                            )
                            AlternativeExerciseRow(
                                ex = cand,
                                equipTag = candEquipKey?.let { equipLabelId(it) } ?: "Tanpa alat",
                                isEquipOk = candOk,
                                onSelect = {
                                    items = items.map {
                                        if (it.uid == item.uid) {
                                            it.copy(
                                                exerciseId = cand.id,
                                                baseWorkSec = cand.defaultWorkSec.coerceIn(25, 60),
                                                baseRestSec = cand.defaultRestSec.coerceIn(10, 30),
                                                autoSwappedFromName = null,
                                                manuallyEdited = true
                                            )
                                        } else it
                                    }
                                    swappingUid = null
                                }
                            )
                        }
                    }
                    if (!showAllAlts && allAlts.size > 6) {
                        Spacer(Modifier.height(6.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x0DFFFFFF))
                                .clickable { showAllAlts = true }
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                "Tampilkan semua ${allAlts.size} gerakan lain",
                                fontSize = 11.8.sp,
                                fontWeight = FontWeight.Medium,
                                color = RfColors.VioletText
                            )
                        }
                    }
                }
            }
        }
    }

    // Tambah Gerakan ke Sesi
    Spacer(Modifier.height(10.dp))
    SecondaryDarkButton(
        text = if (showAddPicker) "Tutup Daftar Tambah Gerakan" else "+ Tambah Gerakan Lain ke Sesi",
        onClick = { showAddPicker = !showAddPicker },
        modifier = Modifier.fillMaxWidth().testTag("add_exercise_to_session_btn")
    )
    if (showAddPicker) {
        Spacer(Modifier.height(7.dp))
        val addCandidates = remember(settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer) {
            ExerciseCatalog.exercises.sortedByDescending {
                if (ExerciseCatalog.isAvailableForEquipment(it, settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer)) 1 else 0
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            addCandidates.forEach { cand ->
                val candEquipKey = ExerciseCatalog.requiredEquipmentKey(cand)
                val candOk = ExerciseCatalog.isAvailableForEquipment(
                    cand, settings.hasDumbbell, settings.hasJumpRope, settings.hasTummyTrimmer
                )
                AlternativeExerciseRow(
                    ex = cand,
                    equipTag = candEquipKey?.let { equipLabelId(it) } ?: "Tanpa alat",
                    isEquipOk = candOk,
                    trailingIconAdd = true,
                    onSelect = {
                        nextUid += 1
                        items = items + PreviewStepItem(
                            uid = nextUid,
                            originalExId = cand.id,
                            exerciseId = cand.id,
                            baseWorkSec = cand.defaultWorkSec.coerceIn(25, 60),
                            baseRestSec = cand.defaultRestSec.coerceIn(10, 30),
                            manuallyEdited = true
                        )
                        showAddPicker = false
                    }
                )
            }
        }
    }

    // Tombol Mulai Utama
    Spacer(Modifier.height(16.dp))
    PrimaryOrangeButton(
        text = "Mulai Latihan Sekarang (±$estMinutes mnt • ±$estKcal kkal)",
        onClick = {
            if (resolvedSteps.isNotEmpty()) {
                onStartCustomSession(effectiveTitle, sheet.category, sheet.presetId, resolvedSteps)
            }
        },
        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) },
        modifier = Modifier.testTag("start_custom_session_button")
    )
}

@Composable
private fun EquipmentToggleChip(
    label: String,
    owned: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (owned) RfColors.GoodSoft else Color(0x0EFFFFFF))
            .border(1.dp, if (owned) Color(0x6634D399) else RfColors.BorderSubtle, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (owned) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = RfColors.Good, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = if (owned) "Punya $label" else "Belum ada $label",
            fontSize = 11.8.sp,
            fontWeight = FontWeight.Medium,
            color = if (owned) RfColors.Good else RfColors.TextSecondary
        )
    }
}

@Composable
private fun AlternativeExerciseRow(
    ex: ExerciseDef,
    equipTag: String,
    isEquipOk: Boolean,
    trailingIconAdd: Boolean = false,
    onSelect: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFF10131C))
            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(11.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                ex.name,
                fontSize = 12.8.sp,
                fontWeight = FontWeight.SemiBold,
                color = RfColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${ex.primaryMuscles.joinToString(", ") { it.labelId }} • $equipTag",
                fontSize = 11.sp,
                color = if (isEquipOk) RfColors.TextMuted else RfColors.Warn,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(6.dp))
        if (trailingIconAdd) {
            Icon(Icons.Rounded.Add, contentDescription = "Tambah ${ex.name}", tint = RfColors.OrangeBright, modifier = Modifier.size(18.dp))
        } else {
            Text("Pilih", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = RfColors.OrangeBright)
        }
    }
}

private fun equipLabelId(key: String): String = when (key) {
    "dumbbell" -> "Dumbbell"
    "jump_rope" -> "Tali Skipping"
    "tummy_trimmer" -> "Tummy Trimmer"
    else -> key
}
