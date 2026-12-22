package id.ritmafit.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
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
 * Kartu "Asisten RitmaFit" — Pemandu & Analisis Kekurangan 100% Lokal (Deterministik, Tanpa AI Cloud).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachAssistantCard(
    plan: RecommendationEngine.DailyGuidePlan,
    coachGoal: CoachGoal,
    readiness: ReadinessLevel,
    showReasons: Boolean,
    onSelectReadiness: (ReadinessLevel) -> Unit,
    onSelectGoal: (CoachGoal) -> Unit,
    onExecuteAction: (RecommendationEngine.CoachAction) -> Unit,
    onOpenExercise: (String) -> Unit,
    onToggleReasons: () -> Unit
) {
    val (modeBg, modeFg) = when (plan.mode) {
        RecommendationEngine.CoachMode.RECOVERY_DELOAD -> RfColors.WarnSoft to RfColors.Warn
        RecommendationEngine.CoachMode.CAUTION_LIGHT -> RfColors.WarnSoft to RfColors.Warn
        RecommendationEngine.CoachMode.PLATEAU_BOOST -> RfColors.OrangeSoft to RfColors.OrangeBright
        RecommendationEngine.CoachMode.ON_TRACK -> RfColors.GoodSoft to RfColors.Good
        else -> RfColors.PurpleSoft to Color(0xFFC4B5FD)
    }

    BentoCard(variant = "warm", padding = 16.dp) {
        // Header: badge mode + readiness score + alasan toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(RfColors.OrangeSoft)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RfColors.OrangeBright, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    EyebrowText("Asisten Lokal • Tanpa AI Cloud")
                    Text(
                        text = buildString {
                            append(plan.mode.badgeId)
                            if (plan.consecutiveActiveDays > 0) append(" • ${plan.consecutiveActiveDays} hr streak")
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = modeFg
                    )
                }
            }
            MetricPill(
                text = "Siap ${plan.readinessScore}/100",
                bgColor = modeBg,
                textColor = modeFg
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = plan.headline,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = RfColors.TextPrimary,
            lineHeight = 23.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = plan.summary,
            fontSize = 12.8.sp,
            color = RfColors.TextSecondary,
            lineHeight = 18.sp
        )

        Spacer(Modifier.height(10.dp))
        // Mood / Readiness selector (instant adapt)
        EyebrowText("Kondisi Hari Ini")
        Spacer(Modifier.height(6.dp))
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

        Spacer(Modifier.height(8.dp))
        // Goal focus selector
        EyebrowText("Fokus Asisten")
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CoachGoal.entries.forEach { g ->
                RfChip(
                    label = g.labelId,
                    selected = coachGoal == g,
                    onClick = { onSelectGoal(g) }
                )
            }
        }

        // Primary 1-tap CTA with estimated minutes & calories
        Spacer(Modifier.height(12.dp))
        if (plan.primaryAction.estimatedMinutes > 0 || plan.primaryAction.estimatedKcal > 0) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Estimasi durasi: ±${plan.primaryAction.estimatedMinutes} mnt",
                    fontSize = 11.5.sp,
                    color = RfColors.TextSecondary
                )
                Text(
                    "±${plan.primaryAction.estimatedKcal} kkal (MET)",
                    style = tabularStyle(12f, FontWeight.SemiBold, RfColors.OrangeBright)
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        PrimaryOrangeButton(
            text = plan.primaryAction.buttonLabel,
            onClick = { onExecuteAction(plan.primaryAction) },
            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        )

        // Checklist 3 Langkah Hari Ini (auto-tick dari Room)
        Spacer(Modifier.height(14.dp))
        EyebrowText("Panduan 3 Langkah Hari Ini")
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            plan.todayChecklist.forEach { step ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (step.done) Color(0x1434D399) else Color(0x0AFFFFFF))
                        .border(1.dp, if (step.done) Color(0x3334D399) else RfColors.BorderSubtle, RoundedCornerShape(13.dp))
                        .clickable(enabled = step.action != null) { step.action?.let(onExecuteAction) }
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                ) {
                    Icon(
                        if (step.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (step.done) RfColors.Good else RfColors.TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "${step.number}. ${step.title}",
                            fontSize = 12.8.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (step.done) RfColors.Good else RfColors.TextPrimary,
                            textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Text(step.subtitle, fontSize = 11.2.sp, color = RfColors.TextMuted)
                    }
                    if (!step.done && step.action != null) {
                        Text(
                            step.action.buttonLabel.split(" ").first(),
                            color = RfColors.OrangeBright,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }

        // Analisis Kekurangan Terdeteksi (Gaps)
        if (plan.gaps.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            EyebrowText("Analisis Kekurangan & Perhatian")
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
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0x09FFFFFF))
                            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(13.dp))
                            .padding(horizontal = 11.dp, vertical = 9.dp)
                    ) {
                        Box(
                            Modifier
                                .padding(top = 5.dp)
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
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(RfColors.OrangeSoft)
                                    .clickable { onExecuteAction(gap.fixAction) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(gap.fixLabel, color = RfColors.OrangeBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Gerakan Pilihan Asisten (1-tap buka detail / mulai timer)
        if (plan.recommendedExercises.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            EyebrowText("Gerakan Disarankan Hari Ini")
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                plan.recommendedExercises.forEach { ex ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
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
                        MetricPill("MET ${String.format(java.util.Locale.US, "%.1f", ex.met)} • ~${ex.estimatedKcal10Min} kkal", RfColors.PurpleSoft, Color(0xFFC4B5FD))
                    }
                }
            }
        }

        // Transparansi aturan + saran 7 hari ke depan
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Estimasi aturan lokal (bukan saran medis)",
                fontSize = 10.5.sp,
                color = RfColors.TextMuted
            )
            Text(
                if (showReasons) "Tutup Alasan" else "Kenapa ini?",
                color = Color(0xFFC4B5FD),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleReasons)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
        if (showReasons) {
            Spacer(Modifier.height(6.dp))
            FormulaBox(
                buildString {
                    plan.reasons.forEach { append("• $it\n") }
                    append("7 hr ke depan: ${plan.next7DaysTip}")
                }
            )
        }
    }
}
