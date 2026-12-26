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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.data.LocalDatabaseSnapshot
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.BackupPayload
import id.ritmafit.app.model.Profile
import id.ritmafit.app.ui.theme.AvatarCircle
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.NoticeBanner
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfChip
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BackupExportSheetContent(
    defaultProfileId: String?,
    snapshot: LocalDatabaseSnapshot,
    onSaveToDevice: (profileId: String?) -> Unit,
    onShareFile: (profileId: String?) -> Unit,
    onOpenImport: () -> Unit
) {
    val profiles = snapshot.profiles
    val hasMultipleProfiles = profiles.size > 1
    var exportAll by remember(defaultProfileId, hasMultipleProfiles) {
        mutableStateOf(defaultProfileId == null && hasMultipleProfiles)
    }
    var selectedProfileId by remember(defaultProfileId, snapshot.activeProfileId) {
        mutableStateOf(
            defaultProfileId?.takeIf { id -> profiles.any { it.id == id } }
                ?: snapshot.activeProfileId
        )
    }
    val activeProfile = profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.first()
    val targetProfileId: String? = if (exportAll && hasMultipleProfiles) null else activeProfile.id

    val weightCount = remember(snapshot.weightLogs, targetProfileId) {
        if (targetProfileId == null) snapshot.weightLogs.size
        else snapshot.weightLogs.count { it.profileId == targetProfileId }
    }
    val workoutCount = remember(snapshot.workouts, targetProfileId) {
        if (targetProfileId == null) snapshot.workouts.size
        else snapshot.workouts.count { it.profileId == targetProfileId }
    }
    val intakeCount = remember(snapshot.intakeLogs, targetProfileId) {
        if (targetProfileId == null) snapshot.intakeLogs.size
        else snapshot.intakeLogs.count { it.profileId == targetProfileId }
    }
    val waterCount = remember(snapshot.waterLogs, targetProfileId) {
        if (targetProfileId == null) snapshot.waterLogs.size
        else snapshot.waterLogs.count { it.profileId == targetProfileId }
    }
    val waistCount = remember(snapshot.waistLogs, targetProfileId) {
        if (targetProfileId == null) snapshot.waistLogs.size
        else snapshot.waistLogs.count { it.profileId == targetProfileId }
    }
    val skipCount = remember(snapshot.settings.skipLogs, targetProfileId) {
        if (targetProfileId == null) snapshot.settings.skipLogs.size
        else snapshot.settings.skipLogs.count { it.profileId == targetProfileId }
    }

    EyebrowText("Cadangan & Pindah Perangkat")
    Text(
        "Ekspor Backup Profil",
        fontSize = 19.sp,
        fontWeight = FontWeight.SemiBold,
        color = RfColors.TextPrimary
    )
    Spacer(Modifier.height(4.dp))
    Text(
        "Semua data dikemas dalam 1 file .json yang bisa dipulihkan kapan saja tanpa login dan tanpa internet.",
        fontSize = 12.5.sp,
        color = RfColors.TextSecondary,
        lineHeight = 18.sp
    )

    if (hasMultipleProfiles) {
        Spacer(Modifier.height(12.dp))
        EyebrowText("Cakupan Backup")
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RfChip(
                label = "1 Profil Saja",
                selected = !exportAll,
                accentPurple = true,
                onClick = { exportAll = false },
                modifier = Modifier.weight(1f)
            )
            RfChip(
                label = "Semua Profil (${profiles.size})",
                selected = exportAll,
                accentPurple = true,
                onClick = { exportAll = true },
                modifier = Modifier.weight(1f)
            )
        }
        if (!exportAll) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                profiles.forEach { p ->
                    RfChip(
                        label = p.name,
                        selected = p.id == activeProfile.id,
                        onClick = { selectedProfileId = p.id }
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x0DFFFFFF))
            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarCircle(
                if (targetProfileId == null) "${profiles.size}" else UnitFormatter.initialsOf(activeProfile.name),
                34.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (targetProfileId == null) "Semua Profil (${profiles.size})" else activeProfile.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RfColors.TextPrimary
                )
                Text(
                    "Termasuk jadwal mingguan, alat latihan, fokus Coach & menu favorit",
                    fontSize = 11.2.sp,
                    color = RfColors.TextMuted
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetricPill("Berat: $weightCount", RfColors.PurpleSoft, Color(0xFFC4B5FD))
            MetricPill("Latihan: $workoutCount", RfColors.OrangeSoft, RfColors.OrangeBright)
            MetricPill("Makan: $intakeCount", RfColors.GoodSoft, RfColors.Good)
            if (waterCount > 0) MetricPill("Air: $waterCount")
            if (waistCount > 0) MetricPill("Pinggang: $waistCount")
            if (skipCount > 0) MetricPill("Izin/Skip: $skipCount")
        }
    }

    Spacer(Modifier.height(14.dp))
    PrimaryOrangeButton(
        text = "Simpan File Backup ke HP",
        onClick = { onSaveToDevice(targetProfileId) },
        leadingIcon = { Icon(Icons.Rounded.SaveAlt, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
        modifier = Modifier.testTag("backup_save_device_button")
    )
    Spacer(Modifier.height(8.dp))
    SecondaryDarkButton(
        text = "Kirim / Simpan ke Drive, WA, Telegram…",
        onClick = { onShareFile(targetProfileId) },
        leadingIcon = { Icon(Icons.Rounded.Share, null, tint = RfColors.TextPrimary, modifier = Modifier.size(17.dp)) },
        modifier = Modifier.fillMaxWidth().testTag("backup_share_button")
    )

    Spacer(Modifier.height(12.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0x09FFFFFF))
            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(13.dp))
            .clickable(onClick = onOpenImport)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("backup_switch_to_import_button")
    ) {
        Icon(Icons.Rounded.FileUpload, null, tint = RfColors.VioletText, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            "Punya file backup? Impor / Pulihkan sekarang",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = RfColors.VioletText
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImportJsonPreviewContent(
    payload: BackupPayload,
    existingProfiles: List<Profile>,
    onConfirm: (BackupPayload, Boolean) -> Unit
) {
    val existingIds = remember(existingProfiles) { existingProfiles.map { it.id }.toSet() }
    val onlyDemoLocally = remember(existingProfiles) {
        existingProfiles.isNotEmpty() && existingProfiles.all { it.isDemo }
    }
    val isSingleProfile = payload.backupScope == "profile" && payload.profiles.size == 1
    val exportedLabel = remember(payload.exportedAtIso) {
        if (payload.exportedAtIso.isBlank()) null
        else {
            val dk = UnitFormatter.toLocalDateKey(payload.exportedAtIso)
            val tm = UnitFormatter.toLocalTimeStr(payload.exportedAtIso)
            "${UnitFormatter.formatShortDateId(dk)} • $tm"
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            EyebrowText("Pulihkan Data")
            Text(
                if (isSingleProfile) "Impor Profil Backup" else "Pulihkan Backup Lengkap",
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = RfColors.TextPrimary
            )
        }
        MetricPill(
            if (isSingleProfile) "1 Profil" else "${payload.profiles.size} Profil",
            RfColors.PurpleSoft,
            Color(0xFFC4B5FD)
        )
    }

    if (exportedLabel != null) {
        Spacer(Modifier.height(4.dp))
        Text("Dibuat pada $exportedLabel", fontSize = 12.sp, color = RfColors.TextMuted)
    }

    Spacer(Modifier.height(12.dp))
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        payload.profiles.forEach { p ->
            val alreadyExists = p.id in existingIds
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x0DFFFFFF))
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                AvatarCircle(UnitFormatter.initialsOf(p.name), 34.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
                    Text(
                        "${p.age} th • ${p.heightCm.toInt()} cm • Target ${UnitFormatter.formatWeight(p.longGoalKg, p.weightUnit, 1)}",
                        fontSize = 11.5.sp,
                        color = RfColors.TextMuted
                    )
                }
                MetricPill(
                    if (alreadyExists) "Perbarui" else "Baru",
                    if (alreadyExists) RfColors.OrangeSoft else RfColors.GoodSoft,
                    if (alreadyExists) RfColors.OrangeBright else RfColors.Good
                )
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MetricPill("Log Berat: ${payload.weightLogs.size}", RfColors.PurpleSoft, Color(0xFFC4B5FD))
        MetricPill("Sesi Latihan: ${payload.workouts.size}", RfColors.OrangeSoft, RfColors.OrangeBright)
        MetricPill("Catatan Makan: ${payload.intakeLogs.size}", RfColors.GoodSoft, RfColors.Good)
        MetricPill("Air: ${payload.waterLogs.size}")
        MetricPill("Pinggang: ${payload.waistLogs.size}")
        if (payload.settings.skipLogs.isNotEmpty()) {
            MetricPill("Izin/Skip: ${payload.settings.skipLogs.size}")
        }
        if (payload.settings.favoriteMeals.isNotEmpty()) {
            MetricPill("Menu Favorit: ${payload.settings.favoriteMeals.size}")
        }
    }

    Spacer(Modifier.height(12.dp))
    NoticeBanner(
        title = when {
            onlyDemoLocally -> "Siap langsung dipakai"
            isSingleProfile -> "Aman untuk profil lain"
            else -> "Bisa dibatalkan (Urungkan)"
        },
        subtitle = when {
            onlyDemoLocally -> "Data contoh (demo) akan otomatis diganti dengan profil backup ini."
            isSingleProfile -> "Profil ini akan diimpor & langsung diaktifkan tanpa menghapus profil lain di perangkat."
            else -> "Pilih Gabungkan untuk menjaga profil lain tetap ada, atau Ganti Penuh untuk menimpa seluruh data lokal."
        },
        isPurple = !onlyDemoLocally
    )

    Spacer(Modifier.height(14.dp))
    when {
        isSingleProfile -> {
            PrimaryOrangeButton(
                text = "Pulihkan & Aktifkan Profil",
                onClick = { onConfirm(payload, false) },
                leadingIcon = { Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("import_json_confirm_profile_button")
            )
        }
        onlyDemoLocally -> {
            PrimaryOrangeButton(
                text = "Pulihkan Semua Data",
                onClick = { onConfirm(payload, true) },
                leadingIcon = { Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("import_json_confirm_clean_button")
            )
        }
        else -> {
            PrimaryOrangeButton(
                text = "Gabungkan & Aktifkan (Aman)",
                onClick = { onConfirm(payload, false) },
                leadingIcon = { Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("import_json_merge_button")
            )
            Spacer(Modifier.height(8.dp))
            SecondaryDarkButton(
                text = "Ganti Penuh Semua Data di HP",
                onClick = { onConfirm(payload, true) },
                isDanger = true,
                modifier = Modifier.fillMaxWidth().testTag("import_json_replace_button")
            )
        }
    }
}
