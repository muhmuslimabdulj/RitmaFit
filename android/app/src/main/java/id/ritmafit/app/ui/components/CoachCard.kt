package id.ritmafit.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import id.ritmafit.app.engine.RecommendationEngine
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.ReadinessLevel
import id.ritmafit.app.ui.theme.BentoCard
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.FormulaBox
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfChip
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.tabularStyle

/**
 * Kartu Coach Pribadi Hari Ini — ramping, fokus pada 1 aksi utama yang jelas,
 * dengan pengaturan Kondisi/Tujuan serta Evaluasi 7 Hari yang dapat dibuka 1 ketuk.
 */
@Composable
fun CoachAssistantCard(
    plan: RecommendationEngine.DailyGuidePlan,
    coachGoal: CoachGoal,
    readiness: ReadinessLevel,
    showReasons: Boolean,
    onSelectReadiness: (ReadinessLevel) -> Unit,
    onSelectGoal: (CoachGoal) -> Unit,
    onExecuteAction: (RecommendationEngine.CoachAction) -> Unit,
    onOpenSkipSheet: () -> Unit,
    onBrowseOtherWorkouts: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onToggleReasons: () -> Unit
) {
    var showModePicker by rememberSaveable { mutableStateOf(false) }
    var showCoachDetails by rememberSaveable { mutableStateOf(false) }

    val (modeBg, modeFg) = when (plan.mode) {
        RecommendationEngine.CoachMode.RECOVERY_DELOAD,
        RecommendationEngine.CoachMode.CAUTION_LIGHT -> RfColors.WarnSoft to RfColors.Warn
        RecommendationEngine.CoachMode.PLATEAU_BOOST -> RfColors.OrangeSoft to RfColors.OrangeBright
        RecommendationEngine.CoachMode.ON_TRACK -> RfColors.GoodSoft to RfColors.Good
        RecommendationEngine.CoachMode.SKIPPED_TODAY -> RfColors.PurpleSoft to Color(0xFFC4B5FD)
        RecommendationEngine.CoachMode.COMEBACK_AFTER_SKIP -> Color(0x2434D399) to RfColors.Good
        else -> RfColors.PurpleSoft to Color(0xFFC4B5FD)
    }

    val doneSteps = plan.todayChecklist.count { it.done }
    val totalSteps = plan.todayChecklist.size.coerceAtLeast(1)

    BentoCard(variant = "warm", padding = 16.dp) {
        // Header ringkas
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                EyebrowText("Rencana Hari Ini")
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(plan.mode.badgeId)
                        if (plan.consecutiveActiveDays > 0) append(" • ${plan.consecutiveActiveDays} hr aktif")
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = modeFg
                )
            }
            MetricPill(
                text = "$doneSteps/$totalSteps selesai",
                bgColor = if (doneSteps == totalSteps) RfColors.GoodSoft else modeBg,
                textColor = if (doneSteps == totalSteps) RfColors.Good else modeFg
            )
        }

        // Bar ringkas Tujuan & Kondisi (bisa dibuka 1 ketuk untuk ubah)
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x0DFFFFFF))
                .border(1.dp, if (showModePicker) Color(0x667C5CFF) else RfColors.BorderSubtle, RoundedCornerShape(12.dp))
                .clickable { showModePicker = !showModePicker }
                .padding(horizontal = 11.dp, vertical = 8.dp)
                .testTag("coach_mode_bar")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "${coachGoal.labelId} • Kondisi ${readiness.labelId}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = RfColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (showModePicker) "Tutup" else "Ubah",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFC4B5FD)
                )
                Icon(
                    if (showModePicker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = Color(0xFFC4B5FD),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        AnimatedVisibility(visible = showModePicker) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color(0x0AFFFFFF))
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(13.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EyebrowText("Kondisi Badan Hari Ini")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ReadinessLevel.entries.forEach { lvl ->
                        RfChip(
                            label = lvl.labelId,
                            selected = readiness == lvl,
                            accentPurple = true,
                            onClick = { onSelectReadiness(lvl) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                EyebrowText("Fokus Tujuan")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CoachGoal.entries.forEach { g ->
                        CompactPill(
                            label = g.labelId,
                            selected = coachGoal == g,
                            onClick = { onSelectGoal(g) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (plan.goalStrategySummary.isNotBlank()) {
                    Text(
                        text = plan.goalStrategySummary,
                        fontSize = 11.2.sp,
                        color = RfColors.TextMuted,
                        lineHeight = 15.5.sp
                    )
                }
            }
        }

        // Rekomendasi utama
        Spacer(Modifier.height(12.dp))
        Text(
            text = plan.headline,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = RfColors.TextPrimary,
            lineHeight = 23.5.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = plan.summary,
            fontSize = 13.sp,
            color = RfColors.TextSecondary,
            lineHeight = 19.sp
        )

        Spacer(Modifier.height(11.dp))
        if (plan.previewExerciseNames.isNotEmpty() || plan.primaryAction.estimatedMinutes > 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color(0x0DFFFFFF))
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(13.dp))
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isNoEquip = plan.equipmentNeededLabel.startsWith("Tanpa alat")
                    MetricPill(
                        text = plan.equipmentNeededLabel,
                        bgColor = if (isNoEquip) RfColors.GoodSoft else RfColors.PurpleSoft,
                        textColor = if (isNoEquip) RfColors.Good else RfColors.VioletText
                    )
                    if (plan.primaryAction.estimatedMinutes > 0 || plan.primaryAction.estimatedKcal > 0) {
                        Text(
                            "±${plan.primaryAction.estimatedMinutes} mnt • ±${plan.primaryAction.estimatedKcal} kkal",
                            style = tabularStyle(11.5f, FontWeight.SemiBold, RfColors.OrangeBright)
                        )
                    }
                }
                if (plan.previewExerciseNames.isNotEmpty()) {
                    val shown = plan.previewExerciseNames.take(4).joinToString(" • ")
                    val more = (plan.previewExerciseNames.size - 4).coerceAtLeast(0)
                    Text(
                        text = "Isi sesi: $shown${if (more > 0) " +$more lainnya" else ""}",
                        fontSize = 11.8.sp,
                        color = RfColors.TextPrimary,
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(Modifier.height(9.dp))
        }

        // Ikon CTA jujur sesuai jenis aksi (Play hanya untuk timer terpandu!)
        val primaryIcon = when (plan.primaryAction.type) {
            RecommendationEngine.ActionType.START_PRESET -> Icons.Rounded.PlayArrow
            RecommendationEngine.ActionType.LOG_RUN -> Icons.AutoMirrored.Rounded.DirectionsRun
            RecommendationEngine.ActionType.LOG_WEIGHT,
            RecommendationEngine.ActionType.EDIT_WEIGHT -> Icons.Rounded.Scale
            RecommendationEngine.ActionType.LOG_MEAL -> Icons.Rounded.Restaurant
            RecommendationEngine.ActionType.LOG_WATER -> Icons.Rounded.WaterDrop
            else -> Icons.Rounded.Edit
        }
        PrimaryOrangeButton(
            text = plan.primaryAction.buttonLabel,
            onClick = { onExecuteAction(plan.primaryAction) },
            leadingIcon = { Icon(primaryIcon, null, tint = Color.White, modifier = Modifier.size(19.dp)) },
            modifier = Modifier.testTag("coach_primary_cta")
        )

        // Baris 2 tombol pendamping: Skip/Istirahat + Pilih Latihan Lain
        Spacer(Modifier.height(8.dp))
        val skipped = plan.todaySkip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1.05f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (skipped != null) RfColors.PurpleSoft else Color(0x0BFFFFFF))
                    .border(
                        1.dp,
                        if (skipped != null) Color(0x667C5CFF) else RfColors.BorderSubtle,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable(onClick = onOpenSkipSheet)
                    .padding(horizontal = 10.dp, vertical = 9.dp)
                    .testTag("skip_workout_button")
            ) {
                Icon(
                    if (skipped != null) Icons.Rounded.Edit else Icons.Rounded.EventBusy,
                    contentDescription = null,
                    tint = if (skipped != null) Color(0xFFC4B5FD) else RfColors.TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (skipped != null) "Skip: ${skipped.reason.shortTag}" else "Skip / Istirahat",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (skipped != null) Color(0xFFDCD3FF) else RfColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(0.95f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x0BFFFFFF))
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(14.dp))
                    .clickable(onClick = onBrowseOtherWorkouts)
                    .padding(horizontal = 10.dp, vertical = 9.dp)
                    .testTag("browse_other_workouts_button")
            ) {
                Text(
                    text = "Pilih Latihan Lain",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = RfColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Toggle detail Coach (Evaluasi 7 hari, Rencana besok, Saran & Alasan)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 42.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0x08FFFFFF))
                .clickable { showCoachDetails = !showCoachDetails }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("coach_details_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = RfColors.TextMuted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Status: ${plan.loadStatusLabel} • Evaluasi & Saran Coach",
                    fontSize = 11.4.sp,
                    color = RfColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                if (showCoachDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (showCoachDetails) "Tutup detail Coach" else "Buka detail Coach",
                tint = Color(0xFFC4B5FD),
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = showCoachDetails) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                // Pratinjau dinamis Rencana Besok
                if (plan.tomorrowPreview.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0x167C5CFF))
                            .border(1.dp, Color(0x367C5CFF), RoundedCornerShape(13.dp))
                            .padding(horizontal = 11.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = Color(0xFFC4B5FD),
                            modifier = Modifier.size(16.dp).padding(top = 1.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Rencana Coach untuk Besok",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFC4B5FD)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                plan.tomorrowPreview,
                                fontSize = 11.8.sp,
                                color = RfColors.TextPrimary,
                                lineHeight = 16.5.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Evaluasi 7 Hari Terakhir (faktual & realistis)
                val wr = plan.weeklyReview
                if (wr != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x0BFFFFFF))
                            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EyebrowText("Evaluasi 7 Hari Terakhir")
                            Text(wr.trend7dText, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = RfColors.VioletText)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WeeklyStatMini(
                                label = "Sesi",
                                value = "${wr.sessionsDone}/${wr.sessionsGoal}",
                                modifier = Modifier.weight(1f)
                            )
                            WeeklyStatMini(
                                label = "Otot Aktif",
                                value = "${wr.activeMuscleGroups}/${wr.totalMuscleGroups}",
                                modifier = Modifier.weight(1f)
                            )
                            WeeklyStatMini(
                                label = "Rata² Makan",
                                value = wr.avgDailyIntakeKcal?.let { "$it kkal" } ?: "—",
                                modifier = Modifier.weight(1.15f)
                            )
                        }
                        Text(
                            text = wr.takeaway,
                            fontSize = 11.6.sp,
                            color = RfColors.TextSecondary,
                            lineHeight = 16.5.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Saran Pintar Coach
                if (plan.gaps.isNotEmpty()) {
                    EyebrowText("Catatan & Saran Coach")
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        plan.gaps.forEach { gap ->
                            val dotColor = when (gap.severity) {
                                RecommendationEngine.GapSeverity.HIGH -> RfColors.Danger
                                RecommendationEngine.GapSeverity.MEDIUM -> RfColors.Warn
                                RecommendationEngine.GapSeverity.GOOD -> RfColors.Good
                                RecommendationEngine.GapSeverity.INFO -> RfColors.Purple
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0x09FFFFFF))
                                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(13.dp))
                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(gap.title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                                    Text(gap.detail, fontSize = 11.5.sp, color = RfColors.TextSecondary, lineHeight = 16.sp)
                                }
                                if (gap.fixLabel != null && gap.fixAction != null) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(RfColors.OrangeSoft)
                                            .clickable { onExecuteAction(gap.fixAction) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(gap.fixLabel, color = RfColors.OrangeBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Gerakan Pilihan
                if (plan.recommendedExercises.isNotEmpty() && plan.mode != RecommendationEngine.CoachMode.SKIPPED_TODAY) {
                    EyebrowText("Gerakan Pilihan Untukmu")
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        plan.recommendedExercises.forEach { ex ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x0BFFFFFF))
                                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(12.dp))
                                    .clickable { onOpenExercise(ex.exerciseId) }
                                    .padding(horizontal = 11.dp, vertical = 8.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(ex.name, fontSize = 12.8.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                                    Text(ex.reason, fontSize = 11.2.sp, color = RfColors.TextMuted)
                                }
                                MetricPill("±${ex.estimatedKcal10Min} kkal/10m", RfColors.PurpleSoft, Color(0xFFC4B5FD))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Alasan transparan ringkas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        if (showReasons) "Tutup dasar pertimbangan" else "Lihat dasar pertimbangan",
                        color = Color(0xFFC4B5FD),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleReasons)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                if (showReasons) {
                    Spacer(Modifier.height(6.dp))
                    FormulaBox(
                        buildString {
                            plan.reasons.forEach { append("• $it\n") }
                            append("Saran 7 hari: ${plan.next7DaysTip}")
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyStatMini(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x0DFFFFFF))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 10.sp, color = RfColors.TextMuted, maxLines = 1)
        Spacer(Modifier.height(1.dp))
        Text(
            value,
            style = tabularStyle(12.2f, FontWeight.SemiBold, RfColors.TextPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) RfColors.OrangeSoft else Color(0x0DFFFFFF))
            .border(1.dp, if (selected) Color(0x88FF6A1A) else Color(0x16FFFFFF), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.2.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) RfColors.OrangeBright else RfColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
