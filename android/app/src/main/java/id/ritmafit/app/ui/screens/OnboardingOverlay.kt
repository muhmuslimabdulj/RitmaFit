package id.ritmafit.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.engine.TdeeAdaptiveEngine
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.ActivityLevel
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.Sex
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfChip
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton

/**
 * Panduan Interaktif 3 Langkah untuk Pemula — muncul saat pertama kali pakai
 * atau kapan saja lewat tombol "?" di bilah atas.
 */
@Composable
fun OnboardingOverlay(
    profile: Profile,
    currentWeightKg: Double,
    coachGoal: CoachGoal,
    initialHasDumbbell: Boolean,
    initialHasJumpRope: Boolean,
    initialHasTummyTrimmer: Boolean,
    hasDemoData: Boolean,
    notifEnabled: Boolean,
    isReplayGuide: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onComplete: (
        name: String,
        age: Int,
        heightCm: Double,
        sex: Sex,
        activityLevel: ActivityLevel,
        currentWeightKg: Double,
        goalWeightKg: Double,
        coachGoal: CoachGoal,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean,
        clearDemo: Boolean
    ) -> Unit,
    onImportBackup: () -> Unit,
    onSkip: () -> Unit
) {
    val wUnit = profile.weightUnit
    var step by remember { mutableIntStateOf(0) }
    var name by remember(profile.id) { mutableStateOf(if (profile.name == "Raka (Demo)") "" else profile.name) }
    var ageText by remember(profile.id) { mutableStateOf(profile.age.toString()) }
    var heightText by remember(profile.id) { mutableStateOf(profile.heightCm.toInt().toString()) }
    var sex by remember(profile.id) { mutableStateOf(profile.sex) }
    var activityLevel by remember(profile.id) { mutableStateOf(profile.activityLevel) }
    var currentWText by remember(profile.id) { mutableStateOf(UnitFormatter.formatWeightValue(currentWeightKg, wUnit, 1)) }
    var goalWText by remember(profile.id) { mutableStateOf(UnitFormatter.formatWeightValue(profile.longGoalKg, wUnit, 1)) }
    var selectedGoal by remember(coachGoal) { mutableStateOf(coachGoal) }
    var hasDumbbell by remember(initialHasDumbbell) { mutableStateOf(initialHasDumbbell) }
    var hasJumpRope by remember(initialHasJumpRope) { mutableStateOf(initialHasJumpRope) }
    var hasTummyTrimmer by remember(initialHasTummyTrimmer) { mutableStateOf(initialHasTummyTrimmer) }
    var startClean by remember(hasDemoData) { mutableStateOf(false) }

    BackHandler {
        if (step > 0) step-- else onSkip()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E1019), RfColors.BgRoot, Color(0xFF090A0E))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Top bar: progress dots + Lewati
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    (0..2).forEach { idx ->
                        val active = idx == step
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> RfColors.Orange
                                        idx < step -> RfColors.Good
                                        else -> Color(0x28FFFFFF)
                                    }
                                )
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Langkah ${step + 1}/3", fontSize = 11.5.sp, color = RfColors.TextMuted)
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSkip)
                        .padding(horizontal = 10.dp)
                        .testTag("onboarding_skip_button")
                ) {
                    Text(
                        if (isReplayGuide) "Tutup" else "Lewati",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = RfColors.TextSecondary
                    )
                }
            }

            // Scrollable step body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    0 -> StepWelcomeGuide(
                        hasDemoData = hasDemoData,
                        startClean = startClean,
                        onSelectStartClean = { startClean = it },
                        onImportBackup = onImportBackup
                    )
                    1 -> StepProfileSetup(
                        wUnit = wUnit,
                        wUnitLabel = wUnit.label,
                        name = name,
                        onNameChange = { name = it },
                        ageText = ageText,
                        onAgeChange = { ageText = it },
                        heightText = heightText,
                        onHeightChange = { heightText = it },
                        sex = sex,
                        onSexChange = { sex = it },
                        activityLevel = activityLevel,
                        onActivityLevelChange = { activityLevel = it },
                        currentWText = currentWText,
                        onCurrentWChange = { currentWText = it },
                        goalWText = goalWText,
                        onGoalWChange = { goalWText = it },
                        selectedGoal = selectedGoal,
                        onGoalChange = { selectedGoal = it },
                        hasDumbbell = hasDumbbell,
                        onToggleDumbbell = { hasDumbbell = !hasDumbbell },
                        hasJumpRope = hasJumpRope,
                        onToggleJumpRope = { hasJumpRope = !hasJumpRope },
                        hasTummyTrimmer = hasTummyTrimmer,
                        onToggleTummyTrimmer = { hasTummyTrimmer = !hasTummyTrimmer }
                    )
                    2 -> StepSmartReminders(
                        notifEnabled = notifEnabled,
                        onToggleNotifications = onToggleNotifications
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Footer action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    SecondaryDarkButton(
                        text = "Kembali",
                        onClick = { step-- },
                        modifier = Modifier.weight(0.42f)
                    )
                }
                PrimaryOrangeButton(
                    text = when (step) {
                        0 -> "Atur Profilku"
                        1 -> "Lanjut ke Pengingat"
                        else -> if (isReplayGuide) "Simpan & Kembali" else "Mulai Pakai RitmaFit"
                    },
                    onClick = {
                        if (step < 2) {
                            step++
                        } else {
                            val curKg = UnitFormatter.toKg(
                                UnitFormatter.parseDoubleSafe(currentWText, UnitFormatter.fromKg(currentWeightKg, wUnit)),
                                wUnit
                            )
                            val goalKg = UnitFormatter.toKg(
                                UnitFormatter.parseDoubleSafe(goalWText, UnitFormatter.fromKg(profile.longGoalKg, wUnit)),
                                wUnit
                            )
                            val parsedAge = ageText.trim().toIntOrNull() ?: profile.age
                            val parsedHeight = UnitFormatter.parseDoubleSafe(heightText, profile.heightCm)
                            onComplete(
                                name.ifBlank { profile.name },
                                parsedAge,
                                parsedHeight,
                                sex,
                                activityLevel,
                                curKg,
                                goalKg,
                                selectedGoal,
                                hasDumbbell,
                                hasJumpRope,
                                hasTummyTrimmer,
                                startClean
                            )
                        }
                    },
                    leadingIcon = {
                        Icon(
                            if (step < 2) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(if (step > 0) 0.58f else 1f)
                        .testTag("onboarding_next_button")
                )
            }
        }
    }
}

@Composable
private fun StepWelcomeGuide(
    hasDemoData: Boolean,
    startClean: Boolean,
    onSelectStartClean: (Boolean) -> Unit,
    onImportBackup: () -> Unit
) {
    EyebrowText("Selamat Datang di RitmaFit")
    Text(
        "Cukup ikuti 4 langkah ringan bareng Coach setiap hari",
        fontSize = 23.sp,
        fontWeight = FontWeight.SemiBold,
        color = RfColors.TextPrimary,
        lineHeight = 29.sp
    )
    Text(
        "Tidak perlu pusing dengan istilah teknis. Di halaman Hari Ini, Coach akan memberi tahu persis apa yang perlu dilakukan.",
        fontSize = 13.5.sp,
        color = RfColors.TextSecondary,
        lineHeight = 19.5.sp
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GuideHabitRow(
            icon = Icons.Rounded.Scale,
            tint = RfColors.VioletText,
            title = "1. Timbang pagi (10 detik)",
            desc = "Catat berat bangun tidur. Kalau salah ketik, tinggal ketuk tombol Ubah kapan saja."
        )
        GuideHabitRow(
            icon = Icons.Rounded.FitnessCenter,
            tint = RfColors.OrangeBright,
            title = "2. Latihan 10 menit — atau Skip kalau berhalangan",
            desc = "Sibuk, lelah, atau kurang sehat? Tekan tombol Skip Hari Ini dan Coach akan menyesuaikan rencana besok secara otomatis."
        )
        GuideHabitRow(
            icon = Icons.Rounded.Restaurant,
            tint = RfColors.Good,
            title = "3. Catat kalori super fleksibel",
            desc = "Tempel ringkasan kalori (mis. dari Gemini AI), simpan template favoritmu sendiri, atau cukup ketik angka kalorinya saja."
        )
        GuideHabitRow(
            icon = Icons.Rounded.WaterDrop,
            tint = Color(0xFF60A5FA),
            title = "4. Tambah air minum (+250 ml)",
            desc = "Cukup ketuk tombol + setiap selesai minum segelas air."
        )
    }

    // Reassurance badge
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x1634D399))
            .border(1.dp, Color(0x3834D399), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Icon(Icons.Rounded.EditNote, contentDescription = null, tint = RfColors.Good, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "Takut salah input? Semua catatan hari ini (berat, makan, latihan, skip) bisa langsung diedit atau dihapus + ada tombol Urungkan.",
            fontSize = 12.sp,
            color = RfColors.TextPrimary,
            lineHeight = 17.sp
        )
    }

    if (hasDemoData) {
        Spacer(Modifier.height(2.dp))
        EyebrowText("Pilih Data Awal")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RfChip(
                label = "Pakai Data Contoh Dulu",
                selected = !startClean,
                accentPurple = true,
                onClick = { onSelectStartClean(false) },
                modifier = Modifier.weight(1f)
            )
            RfChip(
                label = "Mulai Bersih (Kosong)",
                selected = startClean,
                accentPurple = false,
                onClick = { onSelectStartClean(true) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    Spacer(Modifier.height(4.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(RfColors.PurpleSoft)
            .border(1.dp, Color(0x557C5CFF), RoundedCornerShape(15.dp))
            .clickable(onClick = onImportBackup)
            .padding(horizontal = 13.dp, vertical = 11.dp)
            .testTag("onboarding_import_backup_button")
    ) {
        Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = RfColors.VioletText, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Sudah punya file backup RitmaFit?",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = RfColors.VioletText
            )
            Text(
                "Ketuk di sini untuk langsung memulihkan profil & riwayatmu (.json).",
                fontSize = 11.5.sp,
                color = RfColors.TextSecondary,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun StepProfileSetup(
    wUnit: id.ritmafit.app.model.WeightUnit,
    wUnitLabel: String,
    name: String,
    onNameChange: (String) -> Unit,
    ageText: String,
    onAgeChange: (String) -> Unit,
    heightText: String,
    onHeightChange: (String) -> Unit,
    sex: Sex,
    onSexChange: (Sex) -> Unit,
    activityLevel: ActivityLevel,
    onActivityLevelChange: (ActivityLevel) -> Unit,
    currentWText: String,
    onCurrentWChange: (String) -> Unit,
    goalWText: String,
    onGoalWChange: (String) -> Unit,
    selectedGoal: CoachGoal,
    onGoalChange: (CoachGoal) -> Unit,
    hasDumbbell: Boolean,
    onToggleDumbbell: () -> Unit,
    hasJumpRope: Boolean,
    onToggleJumpRope: () -> Unit,
    hasTummyTrimmer: Boolean,
    onToggleTummyTrimmer: () -> Unit
) {
    val previewTdee = remember(ageText, heightText, currentWText, sex, activityLevel, wUnit) {
        val wKg = UnitFormatter.toKg(UnitFormatter.parseDoubleSafe(currentWText, 70.0), wUnit).coerceIn(30.0, 250.0)
        val hCm = UnitFormatter.parseDoubleSafe(heightText, 170.0).coerceIn(110.0, 230.0)
        val aYr = (ageText.trim().toIntOrNull() ?: 28).coerceIn(12, 100)
        TdeeAdaptiveEngine.calculateBaselineTdee(wKg, hCm, aYr, sex, activityLevel)
    }

    EyebrowText("Kenali Dirimu")
    Text(
        "Supaya target kalori & latihan pas untukmu",
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = RfColors.TextPrimary,
        lineHeight = 28.sp
    )
    Text(
        "Cukup isi singkat saja — semuanya tersimpan aman di perangkatmu dan bisa diubah kapan pun.",
        fontSize = 13.sp,
        color = RfColors.TextSecondary,
        lineHeight = 18.5.sp
    )

    OnboardingField("Nama Panggilan", name, onNameChange, placeholder = "mis. Dika / Sinta")

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Jenis Kelamin", fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Sex.entries.forEach { s ->
                RfChip(
                    label = s.labelId,
                    selected = sex == s,
                    accentPurple = true,
                    onClick = { onSexChange(s) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OnboardingField(
            label = "Usia (tahun)",
            value = ageText,
            onValueChange = onAgeChange,
            keyboardType = KeyboardType.Number,
            placeholder = "28",
            modifier = Modifier.weight(1f)
        )
        OnboardingField(
            label = "Tinggi Badan (cm)",
            value = heightText,
            onValueChange = onHeightChange,
            keyboardType = KeyboardType.Number,
            placeholder = "170",
            modifier = Modifier.weight(1f)
        )
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OnboardingField(
            label = "Berat Sekarang ($wUnitLabel)",
            value = currentWText,
            onValueChange = onCurrentWChange,
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.weight(1f)
        )
        OnboardingField(
            label = "Target Berat ($wUnitLabel)",
            value = goalWText,
            onValueChange = onGoalWChange,
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.weight(1f)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Aktivitas Harian", fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
            MetricPill("Est. TDEE ~$previewTdee kkal", RfColors.PurpleSoft, Color(0xFFC4B5FD))
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ActivityLevel.entries.forEach { lvl ->
                val isSelected = activityLevel == lvl
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (isSelected) RfColors.PurpleSoft else Color(0x0BFFFFFF))
                        .border(
                            1.dp,
                            if (isSelected) Color(0x887C5CFF) else RfColors.BorderSubtle,
                            RoundedCornerShape(13.dp)
                        )
                        .clickable { onActivityLevelChange(lvl) }
                        .padding(horizontal = 13.dp, vertical = 9.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            lvl.labelId,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color(0xFFE0D4FF) else RfColors.TextPrimary
                        )
                        Text(lvl.shortDesc, fontSize = 11.2.sp, color = RfColors.TextSecondary)
                    }
                    if (isSelected) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = RfColors.VioletText, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Fokus Utama Bersama Coach", fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            val goalDescriptions = listOf(
                CoachGoal.WEIGHT_LOSS to "Fokus bakar kalori stabil & jaga defisit sehat",
                CoachGoal.BALANCED to "Campuran kardio & kekuatan agar badan bugar",
                CoachGoal.STRENGTH to "Bangun otot tubuh atas, core, dan kaki merata",
                CoachGoal.RECOVERY to "Tempo santai, peregangan, dan jaga kebiasaan"
            )
            goalDescriptions.forEach { (g, desc) ->
                val isSelected = selectedGoal == g
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) RfColors.OrangeSoft else Color(0x0BFFFFFF))
                        .border(
                            1.dp,
                            if (isSelected) Color(0x80FF6A1A) else RfColors.BorderSubtle,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onGoalChange(g) }
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            g.labelId,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) RfColors.OrangeBright else RfColors.TextPrimary
                        )
                        Text(desc, fontSize = 11.5.sp, color = RfColors.TextSecondary)
                    }
                    if (isSelected) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = RfColors.OrangeBright, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Peralatan di Rumah (Opsional)", fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
        Text(
            "Kosongkan jika hanya ingin latihan berat badan tanpa alat.",
            fontSize = 11.2.sp,
            color = RfColors.TextMuted
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            RfChip(
                label = "${if (hasDumbbell) "✓ " else ""}Dumbbell",
                selected = hasDumbbell,
                accentPurple = true,
                onClick = onToggleDumbbell,
                modifier = Modifier.weight(1f)
            )
            RfChip(
                label = "${if (hasJumpRope) "✓ " else ""}Skipping",
                selected = hasJumpRope,
                accentPurple = true,
                onClick = onToggleJumpRope,
                modifier = Modifier.weight(1f)
            )
            RfChip(
                label = "${if (hasTummyTrimmer) "✓ " else ""}Ab Roller",
                selected = hasTummyTrimmer,
                accentPurple = true,
                onClick = onToggleTummyTrimmer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StepSmartReminders(
    notifEnabled: Boolean,
    onToggleNotifications: (Boolean) -> Unit
) {
    EyebrowText("Pengingat Pintar Anti-Spam")
    Text(
        "Coach hanya mengingatkan kalau kamu benar-benar lupa",
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = RfColors.TextPrimary,
        lineHeight = 28.sp
    )
    Text(
        "Tenang, notifikasi RitmaFit dirancang pintar — tidak akan mengganggu kalau sudah dicatat atau kalau kamu sedang izin istirahat.",
        fontSize = 13.sp,
        color = RfColors.TextSecondary,
        lineHeight = 19.sp
    )

    // Master switch card
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (notifEnabled) Color(0x18FF6A1A) else Color(0x0DFFFFFF))
            .border(1.dp, if (notifEnabled) Color(0x66FF6A1A) else RfColors.BorderSubtle, RoundedCornerShape(18.dp))
            .clickable { onToggleNotifications(!notifEnabled) }
            .padding(14.dp)
    ) {
        Icon(
            Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = if (notifEnabled) RfColors.OrangeBright else RfColors.TextMuted,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (notifEnabled) "Pengingat Pintar Aktif" else "Aktifkan Pengingat Pintar",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = RfColors.TextPrimary
            )
            Text(
                "Jam bisa diubah kapan saja di Pengaturan.",
                fontSize = 11.5.sp,
                color = RfColors.TextSecondary
            )
        }
        Switch(
            checked = notifEnabled,
            onCheckedChange = onToggleNotifications,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RfColors.Orange)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GuideHabitRow(
            icon = Icons.Rounded.Scale,
            tint = RfColors.VioletText,
            title = "06:30 • Timbang Pagi",
            desc = "Otomatis batal jika pagi ini kamu sudah menimbang."
        )
        GuideHabitRow(
            icon = Icons.Rounded.SelfImprovement,
            tint = RfColors.OrangeBright,
            title = "17:00 • Pengingat Latihan Adaptif",
            desc = "Otomatis diam saat kamu sudah latihan ATAU mencatat Skip/Istirahat hari ini. Besoknya menyesuaikan alasan skip-mu!"
        )
        GuideHabitRow(
            icon = Icons.Rounded.Restaurant,
            tint = RfColors.Good,
            title = "20:30 • Cek Catatan Makan & Air",
            desc = "Hanya muncul jika makan malam atau air minum hari ini masih kurang tercatat."
        )
    }
}

@Composable
private fun GuideHabitRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    desc: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0x0BFFFFFF))
            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(15.dp))
            .padding(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f))
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
            Spacer(Modifier.height(2.dp))
            Text(desc, fontSize = 12.sp, color = RfColors.TextSecondary, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun OnboardingField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    placeholder: String = ""
) {
    Column(modifier) {
        Text(label, fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = if (placeholder.isNotEmpty()) ({ Text(placeholder, color = RfColors.TextMuted, fontSize = 13.sp) }) else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RfColors.Orange,
                unfocusedBorderColor = RfColors.BorderSubtle,
                focusedContainerColor = Color(0xFF0E1017),
                unfocusedContainerColor = Color(0xFF0E1017),
                focusedTextColor = RfColors.TextPrimary,
                unfocusedTextColor = RfColors.TextPrimary
            )
        )
    }
}
