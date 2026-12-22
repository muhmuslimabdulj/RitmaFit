package id.ritmafit.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton

data class TourStepInfo(
    val title: String,
    val body: String,
    val hint: String,
    val icon: ImageVector,
    val cardAlignment: Alignment
)

val RITMAFIT_TOUR_STEPS: List<TourStepInfo> = listOf(
    TourStepInfo(
        title = "Profil & Pengaturan",
        body = "Ketuk nama profil di kanan atas untuk menambah atau berpindah profil pengguna di satu HP. Ikon roda gigi untuk mengubah satuan (kg/lb, km/mi) dan target mingguan.",
        hint = "Bagian atas layar",
        icon = Icons.Rounded.Person,
        cardAlignment = Alignment.TopCenter
    ),
    TourStepInfo(
        title = "Rekomendasi Hari Ini",
        body = "Bingung mau mulai dari mana? Pilih kondisi harianmu (Bugar, Agak Lelah, atau Singkat) dan target latihan. Kartu ini langsung memilihkan olahraga terbaik lengkap dengan checklist 3 langkah.",
        hint = "Tab Hari Ini • Paling atas",
        icon = Icons.Rounded.CheckCircle,
        cardAlignment = Alignment.Center
    ),
    TourStepInfo(
        title = "Catat Berat & Peta Otot",
        body = "Gunakan + Catat Berat (±0,05 kg) dan tandai jika belum BAB/BAK atau habis makan tinggi garam. Di bawahnya ada cincin progres 7 hari dan peta beban otot depan–belakang yang bisa diketuk.",
        hint = "Tab Hari Ini • Gulir ke bawah",
        icon = Icons.Rounded.Home,
        cardAlignment = Alignment.Center
    ),
    TourStepInfo(
        title = "Katalog Latihan & Timer",
        body = "Pilih dari 20 gerakan lengkap dengan panduan langkah, 5 rutinitas siap pakai, dan jadwal Senin–Minggu. Saat dimulai, timer otomatis memberi hitungan kerja/istirahat dan ganti sisi kiri–kanan.",
        hint = "Tab Latihan",
        icon = Icons.Rounded.FitnessCenter,
        cardAlignment = Alignment.BottomCenter
    ),
    TourStepInfo(
        title = "Grafik Tren & Riwayat",
        body = "Sentuh titik pada grafik berat untuk melihat angka asli, EMA-7, dan EMA-14. Kamu juga bisa mengedit atau menghapus sesi serta log berat — lengkap dengan tombol Urungkan bila salah tekan.",
        hint = "Tab Riwayat & Ekspor",
        icon = Icons.AutoMirrored.Rounded.TrendingUp,
        cardAlignment = Alignment.BottomCenter
    ),
    TourStepInfo(
        title = "Impor, Ekspor & Ringkasan",
        body = "Impor rute lari GPX/TCX, ekspor CSV atau cadangan JSON, dan gunakan tombol Salin Ringkasan Prompt bila ingin menempel progresmu ke chat lain. Catatan pribadi tersembunyi secara default.",
        hint = "Tab Riwayat & Ekspor → Ekspor & Prompt",
        icon = Icons.Rounded.Share,
        cardAlignment = Alignment.BottomCenter
    )
)

/**
 * Interactive UI Tour overlay yang otomatis berpindah tab saat pengguna menekan Lanjut.
 */
@Composable
fun UiTourOverlay(
    stepIndex: Int,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSkip: () -> Unit
) {
    val safeIdx = stepIndex.coerceIn(0, RITMAFIT_TOUR_STEPS.lastIndex)
    val step = RITMAFIT_TOUR_STEPS[safeIdx]
    val isFirst = safeIdx == 0
    val isLast = safeIdx == RITMAFIT_TOUR_STEPS.lastIndex

    BackHandler { onSkip() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA606070B))
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {} // cegah klik tembus ke UI di belakang
            )
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (step.cardAlignment == Alignment.TopCenter) 74.dp else 16.dp,
                bottom = if (step.cardAlignment == Alignment.BottomCenter) 86.dp else 16.dp
            )
    ) {
        Column(
            modifier = Modifier
                .align(step.cardAlignment)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF171A24))
                .border(1.dp, Color(0x55FF6A1A), RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(RfColors.OrangeSoft)
                    ) {
                        Icon(step.icon, contentDescription = null, tint = RfColors.OrangeBright, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "PANDUAN ${safeIdx + 1}/${RITMAFIT_TOUR_STEPS.size}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            color = RfColors.OrangeBright
                        )
                        Text(step.hint, fontSize = 11.sp, color = RfColors.TextMuted)
                    }
                }
                Text(
                    text = "Lewati",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = RfColors.TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onSkip)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = step.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = RfColors.TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = step.body,
                fontSize = 13.5.sp,
                color = RfColors.TextSecondary,
                lineHeight = 20.sp
            )

            Spacer(Modifier.height(16.dp))
            // Progress indicator dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RITMAFIT_TOUR_STEPS.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (i == safeIdx) 20.dp else 6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (i == safeIdx) RfColors.Orange else Color(0x30FFFFFF))
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isFirst) {
                    SecondaryDarkButton(
                        text = "Kembali",
                        onClick = onPrev,
                        modifier = Modifier.weight(0.85f)
                    )
                }
                PrimaryOrangeButton(
                    text = if (isLast) "Mulai Pakai" else "Lanjut",
                    onClick = onNext,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
