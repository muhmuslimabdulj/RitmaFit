package id.ritmafit.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.ui.PlayerState
import id.ritmafit.app.ui.components.ExercisePoseVisual
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton
import id.ritmafit.app.ui.theme.tabularStyle

@Composable
fun GuidedPlayerOverlay(
    player: PlayerState,
    soundEnabled: Boolean,
    onTogglePause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleSound: () -> Unit,
    onFinish: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val seg = player.current
    val ratio = (player.remainingSec.toFloat() / seg.durationSec.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val ringColor = when (seg.phase) {
        "work" -> RfColors.Orange
        "switch" -> RfColors.Warn
        else -> RfColors.Purple
    }
    val glowTop = when (seg.phase) {
        "work" -> Color(0x28FF6A1A)
        else -> Color(0x287C5CFF)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(glowTop, RfColors.BgRoot, RfColors.BgRoot)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CircleIconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup sesi", tint = RfColors.TextPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(player.title, fontSize = 12.sp, color = RfColors.TextMuted, maxLines = 1)
                Text(
                    "${player.liveKcal} kkal • ${player.index + 1}/${player.timeline.size}",
                    style = tabularStyle(14f, FontWeight.SemiBold, RfColors.TextPrimary)
                )
            }
            CircleIconButton(onClick = onToggleSound) {
                Icon(
                    if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = "Mute/Unmute",
                    tint = if (soundEnabled) RfColors.TextPrimary else RfColors.TextMuted
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { player.index.toFloat() / player.timeline.size.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = RfColors.Orange,
            trackColor = Color(0x1AFFFFFF)
        )

        Spacer(Modifier.weight(0.6f))

        MetricPill(
            text = when (seg.phase) {
                "work" -> seg.sideLabel?.let { "KERJA • $it" } ?: "KERJA"
                "switch" -> "GANTI SISI"
                else -> "ISTIRAHAT"
            },
            bgColor = if (seg.phase == "rest") RfColors.PurpleSoft else if (seg.phase == "switch") RfColors.WarnSoft else RfColors.OrangeSoft,
            textColor = if (seg.phase == "rest") RfColors.VioletText else if (seg.phase == "switch") RfColors.Warn else RfColors.OrangeBright
        )

        Spacer(Modifier.height(14.dp))
        ExercisePoseVisual(
            exerciseId = seg.exerciseId,
            modifier = Modifier.size(134.dp)
        )

        Spacer(Modifier.height(16.dp))
        // Clean countdown ring strictly separated below the pose visual
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(182.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 11.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    Color(0x16FFFFFF), 0f, 360f, false,
                    Offset(inset, inset), arcSize, style = Stroke(stroke)
                )
                drawArc(
                    ringColor, -90f, ratio * 360f, false,
                    Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = UnitFormatter.formatClock(player.remainingSec),
                    style = tabularStyle(44f, FontWeight.Light, RfColors.TextPrimary, -1.2f)
                )
                Text(
                    "TERSISA",
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    color = RfColors.TextMuted
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = seg.name,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = RfColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = seg.cue,
            fontSize = 13.5.sp,
            color = RfColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        player.next?.let { nxt ->
            Spacer(Modifier.height(10.dp))
            MetricPill("Berikutnya: ${nxt.name} (${nxt.durationSec} dtk)")
        }

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircleIconButton(onClick = onPrev, sizeDp = 54) {
                Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Sebelumnya", tint = RfColors.TextPrimary)
            }
            PrimaryOrangeButton(
                text = if (player.paused) "Lanjutkan" else "Jeda",
                onClick = onTogglePause,
                modifier = Modifier.weight(1f),
                leadingIcon = {
                    Icon(
                        if (player.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            )
            CircleIconButton(onClick = onNext, sizeDp = 54) {
                Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Lewati", tint = RfColors.TextPrimary)
            }
        }
        Spacer(Modifier.height(10.dp))
        SecondaryDarkButton(
            text = "Selesai & Simpan Log",
            onClick = onFinish,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CircleIconButton(
    onClick: () -> Unit,
    sizeDp: Int = 44,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0x14FFFFFF))
            .clickable(onClick = onClick)
    ) { content() }
}
