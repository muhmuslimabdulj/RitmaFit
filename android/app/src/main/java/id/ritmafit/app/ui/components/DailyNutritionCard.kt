package id.ritmafit.app.ui.components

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.ui.DashboardMetrics
import id.ritmafit.app.ui.theme.BentoCard
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.tabularStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Kartu Kalori Harian, Protein, Air Minum (+250 ml), dan Lingkar Pinggang.
 */
@Composable
fun DailyNutritionCard(
    metrics: DashboardMetrics,
    coachGoal: CoachGoal,
    onAddMeal: () -> Unit,
    onEditMeal: (IntakeLog) -> Unit,
    onDeleteMeal: (IntakeLog) -> Unit,
    onCopyYesterday: () -> Unit,
    onAdjustWater: (Int) -> Unit,
    onOpenWaist: () -> Unit
) {
    val strategy = metrics.calorieStrategy
    val target = strategy.targetKcal
    val eaten = metrics.todayIntakeKcal
    val diff = target - eaten
    val ratio = if (target > 0) (eaten.toFloat() / target).coerceIn(0f, 1f) else 0f
    val over = diff < -strategy.toleranceKcal
    val inZone = eaten > 0 && abs(diff) <= strategy.toleranceKcal

    BentoCard(variant = "warm") {
        // Header + CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                EyebrowText(
                    when (coachGoal) {
                        CoachGoal.WEIGHT_LOSS -> "Kuota Kalori Defisit"
                        CoachGoal.BALANCED -> "Keseimbangan Kalori"
                        CoachGoal.STRENGTH -> "Energi & Protein Otot"
                        CoachGoal.RECOVERY -> "Energi & Hidrasi"
                    }
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$eaten",
                        style = tabularStyle(32f, FontWeight.Light, RfColors.TextPrimary, -1.0f)
                    )
                    Text(
                        text = " / $target kkal",
                        style = tabularStyle(14f, FontWeight.Normal, RfColors.TextSecondary),
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(RfColors.OrangeSoft)
                    .border(1.dp, Color(0x55FF6A1A), RoundedCornerShape(999.dp))
                    .clickable(onClick = onAddMeal)
                    .padding(horizontal = 13.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Add, null, tint = RfColors.OrangeBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Catat Makan", color = RfColors.OrangeBright, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(6.dp))
        MetricPill(
            text = strategy.modeBadge,
            bgColor = if (coachGoal == CoachGoal.WEIGHT_LOSS) RfColors.OrangeSoft else RfColors.PurpleSoft,
            textColor = if (coachGoal == CoachGoal.WEIGHT_LOSS) RfColors.OrangeBright else RfColors.VioletText
        )

        Spacer(Modifier.height(8.dp))
        SegmentedProgressBar(
            ratio = ratio,
            labelLeft = if (strategy.isManual) "Acuan manual" else "Acuan otomatis (TDEE ${metrics.tdee.adaptiveTdee})",
            labelRight = if (metrics.todayBurnKcal > 0) "Aktivitas: ${metrics.todayBurnKcal} kkal" else "Belum ada aktivitas"
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusPillText = when {
                inZone && coachGoal != CoachGoal.WEIGHT_LOSS -> "Dalam zona stabil"
                diff < 0 -> "Lebih +${abs(diff)} kkal"
                else -> "Sisa $diff kkal"
            }
            val statusBg = when {
                over && coachGoal != CoachGoal.RECOVERY -> RfColors.WarnSoft
                else -> RfColors.GoodSoft
            }
            val statusFg = when {
                over && coachGoal != CoachGoal.RECOVERY -> RfColors.Warn
                else -> RfColors.Good
            }
            MetricPill(text = statusPillText, bgColor = statusBg, textColor = statusFg)
            if (coachGoal != CoachGoal.STRENGTH && (metrics.todayProteinG > 0.0 || metrics.profile.dailyProteinGoalG != null)) {
                MetricPill(
                    text = "Protein ${metrics.todayProteinG.roundToInt()}/${metrics.dailyProteinGoalG} g",
                    bgColor = RfColors.PurpleSoft,
                    textColor = Color(0xFFC4B5FD)
                )
            }
        }

        // Progress bar Protein menonjol khusus Mode Kekuatan
        if (coachGoal == CoachGoal.STRENGTH) {
            val pGoal = metrics.dailyProteinGoalG.coerceAtLeast(30)
            val pRatio = (metrics.todayProteinG.toFloat() / pGoal.toFloat()).coerceIn(0f, 1f)
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x147C5CFF))
                    .border(1.dp, Color(0x367C5CFF), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Target Protein Harian", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = RfColors.VioletText)
                    Text(
                        "${metrics.todayProteinG.roundToInt()} / $pGoal g",
                        style = tabularStyle(11.8f, FontWeight.SemiBold, RfColors.TextPrimary)
                    )
                }
                Spacer(Modifier.height(5.dp))
                SegmentedProgressBar(ratio = pRatio)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = strategy.explanation,
            fontSize = 11.2.sp,
            color = RfColors.TextMuted,
            lineHeight = 15.5.sp
        )
        if (!strategy.estimatedWeeklyRateNote.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = strategy.estimatedWeeklyRateNote,
                fontSize = 11.sp,
                color = RfColors.TextSecondary,
                lineHeight = 15.sp
            )
        }

        // Quick water & waist row
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Water tile
            val waterGoal = metrics.profile.dailyWaterGoalMl.coerceAtLeast(500)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1.25f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x0BFFFFFF))
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Icon(Icons.Rounded.WaterDrop, null, tint = Color(0xFF60A5FA), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    Text("Air Minum", fontSize = 10.5.sp, color = RfColors.TextMuted, maxLines = 1)
                    Text(
                        "${metrics.todayWaterMl}/${waterGoal} ml",
                        style = tabularStyle(12.5f, FontWeight.SemiBold, RfColors.TextPrimary),
                        maxLines = 1
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0x14FFFFFF))
                        .clickable { onAdjustWater(-250) }
                ) {
                    Icon(Icons.Rounded.Remove, "Kurang 250 ml", tint = RfColors.TextSecondary, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0x2860A5FA))
                        .clickable { onAdjustWater(250) }
                ) {
                    Icon(Icons.Rounded.Add, "Tambah 250 ml", tint = Color(0xFF93C5FD), modifier = Modifier.size(16.dp))
                }
            }

            // Waist tile
            val lw = metrics.latestWaist
            val pw = metrics.previousWaist
            val waistDeltaTxt = when {
                metrics.todayWaistLog != null -> "Ketuk utk ubah"
                lw != null && pw != null -> {
                    val d = lw.waistCm - pw.waistCm
                    val sign = if (d > 0.04) "+" else ""
                    "$sign${String.format(Locale.US, "%.1f", d)} cm"
                }
                else -> "Catat"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(0.95f)
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x0BFFFFFF))
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenWaist)
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Icon(Icons.Rounded.Straighten, null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    Text("Pinggang", fontSize = 10.5.sp, color = RfColors.TextMuted, maxLines = 1)
                    Text(
                        lw?.let { "${String.format(Locale.US, "%.1f", it.waistCm)} cm" } ?: "—",
                        style = tabularStyle(12.5f, FontWeight.SemiBold, RfColors.TextPrimary),
                        maxLines = 1
                    )
                    Text(
                        waistDeltaTxt,
                        fontSize = 10.sp,
                        color = if (metrics.todayWaistLog != null) Color(0xFFC4B5FD)
                        else if (lw != null && pw != null && lw.waistCm < pw.waistCm) RfColors.Good
                        else RfColors.TextMuted,
                        maxLines = 1
                    )
                }
            }
        }

        // Today's logged meals (ketuk langsung untuk edit / hapus)
        if (metrics.todayMeals.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EyebrowText("Makan Hari Ini (${metrics.todayMeals.size})")
                Text("Ketuk item untuk ubah", fontSize = 10.5.sp, color = RfColors.TextMuted)
            }
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                metrics.todayMeals.forEach { m ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x09FFFFFF))
                            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(12.dp))
                            .clickable { onEditMeal(m) }
                            .padding(start = 11.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = m.label.ifBlank { m.mealType.labelId },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = RfColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(m.mealType.labelId)
                                    if (m.proteinG != null) append(" • ${m.proteinG.roundToInt()}g protein")
                                },
                                fontSize = 11.sp,
                                color = RfColors.TextMuted,
                                maxLines = 1
                            )
                        }
                        Text(
                            "${m.kcal} kkal",
                            style = tabularStyle(12.5f, FontWeight.SemiBold, RfColors.OrangeBright)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Ubah makan",
                            tint = RfColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { onDeleteMeal(m) }
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus makan",
                                tint = RfColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        } else if (metrics.yesterdayMeals.any { !it.isDemo }) {
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x0CFFFFFF))
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .clickable(onClick = onCopyYesterday)
                    .padding(vertical = 9.dp, horizontal = 12.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, null, tint = RfColors.TextSecondary, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Salin makan kemarin (${metrics.yesterdayMeals.sumOf { it.kcal }} kkal)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = RfColors.TextSecondary
                )
            }
        }
    }
}
