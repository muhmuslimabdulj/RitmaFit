package id.ritmafit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton

/**
 * Halaman Bantuan & Panduan Aplikasi (100% hanya-baca).
 * Aman dibuka kapan saja lewat tombol "?" di bilah atas tanpa pernah mengubah atau menimpa profil.
 */
@Composable
fun HelpGuideSheetContent(
    onDismiss: () -> Unit
) {
    EyebrowText("Bantuan & Panduan Aplikasi")
    Spacer(Modifier.height(3.dp))
    Text(
        "Mengenal RitmaFit",
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = RfColors.TextPrimary
    )
    Spacer(Modifier.height(4.dp))
    Text(
        "Pelacak latihan, berat badan, dan kalori yang 100% offline, jujur secara sains, dan ramah pemula.",
        fontSize = 12.5.sp,
        color = RfColors.TextSecondary,
        lineHeight = 18.sp
    )

    Spacer(Modifier.height(10.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(RfColors.GoodSoft)
            .border(1.dp, Color(0x4434D399), RoundedCornerShape(14.dp))
            .padding(11.dp)
    ) {
        Icon(Icons.Rounded.Shield, contentDescription = null, tint = RfColors.Good, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Text(
            "Halaman ini hanya panduan baca — tidak akan mengubah atau menimpa profil maupun catatanmu.",
            fontSize = 11.5.sp,
            color = RfColors.TextPrimary,
            lineHeight = 16.sp
        )
    }

    Spacer(Modifier.height(14.dp))
    EyebrowText("Navigasi 3 Tab Utama")
    Spacer(Modifier.height(7.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HelpSectionCard(
            icon = Icons.Rounded.Home,
            iconTint = RfColors.OrangeBright,
            iconBg = RfColors.OrangeSoft,
            title = "Tab Hari Ini",
            body = "Pusat aktivitas harianmu. Berisi 1 rekomendasi latihan dari Coach sesuai kondisi badanmu hari ini, ditambah 4 checklist cepat: timbang pagi, latihan (atau skip), catat makan, dan minum air."
        )
        HelpSectionCard(
            icon = Icons.Rounded.FitnessCenter,
            iconTint = RfColors.VioletText,
            iconBg = RfColors.PurpleSoft,
            title = "Tab Latihan",
            body = "Berisi Katalog gerakan lengkap dengan panduan postur, Rutinitas Siap pakai dengan timer suara & jeda otomatis, serta Jadwal Mingguan Senin–Minggu yang bisa kamu atur sendiri."
        )
        HelpSectionCard(
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            iconTint = RfColors.Good,
            iconBg = RfColors.GoodSoft,
            title = "Tab Riwayat & Ekspor",
            body = "Pantau grafik tren berat badan, daftar sesi latihan, catatan makan, serta impor GPX/TCX dari smartwatch atau ekspor data ke CSV & JSON."
        )
    }

    Spacer(Modifier.height(14.dp))
    EyebrowText("Penjelasan Fitur Penting")
    Spacer(Modifier.height(7.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HelpSectionCard(
            icon = Icons.Rounded.AutoAwesome,
            iconTint = RfColors.VioletText,
            iconBg = RfColors.PurpleSoft,
            title = "Coach Pribadi, Fokus Tujuan & Skip",
            body = "• Fokus Tujuan (Seimbang, Turun Berat, Kekuatan, Santai) mengubah prioritas latihan dan target kalori.\n• Kondisi Badan (Bugar, Agak Lelah, Singkat) langsung menyesuaikan durasi & intensitas hari itu.\n• Sedang sibuk atau kurang fit? Gunakan tombol Skip / Istirahat — Coach akan otomatis menyesuaikan rencana besok tanpa menghukum."
        )
        HelpSectionCard(
            icon = Icons.Rounded.Info,
            iconTint = RfColors.OrangeBright,
            iconBg = RfColors.OrangeSoft,
            title = "Pratinjau Sesi, Alat & Estimasi Kalori",
            body = "• Mengetuk \"Lihat & Mulai\" akan membuka Pratinjau Sesi terlebih dahulu (timer belum jalan).\n• Kamu bisa menyalakan/mematikan alat (Dumbbell, Tali Skipping, Tummy Trimmer) — jika belum punya alat, semua gerakan dan judul sesi otomatis diganti ke versi tanpa alat.\n• Estimasi kalori dihitung jujur dari waktu kerja aktif & berat badan (rumus MET), sehingga sesi kekuatan singkat ~10 menit wajar bernilai ±35–60 kkal (waktu istirahat tidak dilebih-lebihkan)."
        )
        HelpSectionCard(
            icon = Icons.Rounded.Scale,
            iconTint = RfColors.Good,
            iconBg = RfColors.GoodSoft,
            title = "Timbang Berat & Garis Tren (EMA-7 / EMA-14)",
            body = "Berat badan harian wajar naik-turun 0,5–1 kg akibat air, garam, atau waktu makan. RitmaFit memakai rata-rata bergerak 7–14 hari agar kamu melihat arah perubahan yang sesungguhnya tanpa panik oleh fluktuasi sesaat."
        )
        HelpSectionCard(
            icon = Icons.Rounded.Restaurant,
            iconTint = RfColors.OrangeBright,
            iconBg = RfColors.OrangeSoft,
            title = "Catat Makan & Target Kalori Adaptif",
            body = "Target kalori awal dihitung dari rumus Mifflin-St Jeor, lalu perlahan menyesuaikan dari data berat & catatanmu. Kamu bisa ketik cepat kalori, tempel ringkasan teks menu, atau simpan ke Menu Favoritku."
        )
        HelpSectionCard(
            icon = Icons.Rounded.SaveAlt,
            iconTint = RfColors.VioletText,
            iconBg = RfColors.PurpleSoft,
            title = "Profil, Pengaturan & Backup Pindah HP",
            body = "• Untuk mengubah data diri, target berat, menambah profil keluarga, atau Ekspor/Impor Backup (.json), ketuk tombol nama Profil di pojok kiri atas.\n• Untuk mengubah satuan (kg/lb, km/mi), alat latihan, pengingat notifikasi, atau tampilan Ringkas/Lengkap, ketuk ikon Pengaturan (gerigi) di pojok kanan atas."
        )
        HelpSectionCard(
            icon = Icons.Rounded.Lock,
            iconTint = RfColors.Good,
            iconBg = RfColors.GoodSoft,
            title = "100% Offline & Privasi Terjaga",
            body = "RitmaFit tidak meminta izin internet, tidak mengirim datamu ke server mana pun, dan tidak butuh akun. Semua catatan dapat diedit/dihapus kapan saja dengan tombol Urungkan (Undo)."
        )
    }

    Spacer(Modifier.height(16.dp))
    SecondaryDarkButton(
        text = "Tutup Panduan",
        onClick = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("help_guide_close_button")
    )
}

@Composable
private fun HelpSectionCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    body: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0x0AFFFFFF))
            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(15.dp))
            .padding(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
            Text(body, fontSize = 12.sp, color = RfColors.TextSecondary, lineHeight = 17.5.sp)
        }
    }
}
