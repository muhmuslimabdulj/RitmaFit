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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.TimePickerDialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.SaveAlt
import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.data.LocalDatabaseSnapshot
import id.ritmafit.app.engine.MealTextParser
import id.ritmafit.app.engine.MetEngine
import id.ritmafit.app.engine.TdeeAdaptiveEngine
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.engine.WeightTrendEngine
import id.ritmafit.app.model.ActivityLevel
import id.ritmafit.app.model.AppSettings
import id.ritmafit.app.model.BackupPayload
import id.ritmafit.app.model.DistanceUnit
import id.ritmafit.app.model.ExerciseDef
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.MealType
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.SessionTimelineStep
import id.ritmafit.app.model.Sex
import id.ritmafit.app.model.SkipReason
import id.ritmafit.app.model.WaistLog
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WeightUnit
import id.ritmafit.app.model.WorkoutSession
import id.ritmafit.app.ui.ActiveSheet
import id.ritmafit.app.ui.DashboardMetrics
import id.ritmafit.app.ui.components.ExerciseMotionData
import id.ritmafit.app.ui.components.ExercisePoseVisual
import id.ritmafit.app.ui.components.RouteMiniMap
import id.ritmafit.app.ui.theme.AvatarCircle
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.FormulaBox
import id.ritmafit.app.ui.theme.MetricPill
import id.ritmafit.app.ui.theme.NoticeBanner
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfChip
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton
import id.ritmafit.app.ui.theme.tabularStyle
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RitmaFitBottomSheetHost(
    sheet: ActiveSheet,
    metrics: DashboardMetrics,
    snapshot: LocalDatabaseSnapshot,
    allProfiles: List<Profile>,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSaveWeight: (WeightLog?, Double, String, String, Boolean, Boolean, Boolean, String) -> Unit,
    onDeleteWeight: (WeightLog) -> Unit,
    onSaveMeal: (IntakeLog?, MealType, String, Int, Double?, String) -> Unit,
    onSaveParsedMeals: (List<MealTextParser.ParsedMealItem>, MealType, String) -> Unit,
    onDeleteMeal: (IntakeLog) -> Unit,
    onSaveFavoriteMeal: (String, Int, Double?) -> Unit,
    onDeleteFavoriteMeal: (String) -> Unit,
    onSaveWaist: (WaistLog?, Double, String, String) -> Unit,
    onDeleteWaist: (WaistLog) -> Unit,
    onStartExercise: (ExerciseDef) -> Unit,
    onLogManualExercise: (ExerciseDef) -> Unit,
    onStartCustomSession: (String, String, String?, List<SessionTimelineStep>) -> Unit,
    onSaveManualWorkout: (WorkoutSession?, String, String, String, Int, Double, Int, Int?, String) -> Unit,
    onSaveWorkoutFeedback: (WorkoutSession, Int, String) -> Unit,
    onDeleteWorkout: (WorkoutSession) -> Unit,
    onSaveSkip: (SkipReason, String) -> Unit,
    onClearSkip: () -> Unit,
    onSwitchProfile: (String) -> Unit,
    onEditProfile: (Profile) -> Unit,
    onNewProfile: () -> Unit,
    onDeleteProfile: (String) -> Unit,
    onSaveProfile: (Profile?, String, Int, Sex, ActivityLevel, Double, Double, Double, Double, Int, Int?) -> Unit,
    onOpenBackupExport: (profileId: String?) -> Unit,
    onSaveBackupToDevice: (profileId: String?) -> Unit,
    onShareBackupFile: (profileId: String?) -> Unit,
    onTriggerImportJson: () -> Unit,
    onSetWeightUnit: (WeightUnit) -> Unit,
    onSetDistanceUnit: (DistanceUnit) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onSaveWeeklyGoals: (Int, Int, Double, Int?, Int?, Int?, Int) -> Unit,
    onResetTdee: () -> Unit,
    onClearDemo: () -> Unit,
    onConfirmImportActivity: (WorkoutSession) -> Unit,
    onConfirmRestoreJson: (BackupPayload, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = RfColors.CardElevated,
        contentColor = RfColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .padding(bottom = 18.dp)
        ) {
            when (sheet) {
                is ActiveSheet.WeightEditor -> WeightEditorSheetContent(sheet.existing, metrics, onSaveWeight, onDeleteWeight)
                is ActiveSheet.MealEditor -> MealEditorSheetContent(
                    sheet.existing, sheet.defaultMealType, metrics, settings.favoriteMeals,
                    onSaveMeal, onSaveParsedMeals, onDeleteMeal, onSaveFavoriteMeal, onDeleteFavoriteMeal
                )
                is ActiveSheet.WaistEditor -> WaistEditorSheetContent(sheet.existing, metrics, onSaveWaist, onDeleteWaist)
                is ActiveSheet.ExerciseDetail -> ExerciseDetailContent(sheet.exercise, metrics, onStartExercise, onLogManualExercise)
                is ActiveSheet.SessionPreview -> SessionPreviewSheetContent(
                    sheet, metrics, settings, onUpdateSettings, onStartCustomSession
                )
                is ActiveSheet.ManualWorkout -> ManualWorkoutContent(
                    existing = sheet.existing,
                    runOnly = sheet.runOnly,
                    initialExerciseId = sheet.initialExerciseId,
                    suggestedDurationMin = sheet.suggestedDurationMin,
                    suggestedDistanceKm = sheet.suggestedDistanceKm,
                    metrics = metrics,
                    onSave = onSaveManualWorkout,
                    onDelete = onDeleteWorkout
                )
                is ActiveSheet.WorkoutFeedback -> WorkoutFeedbackSheetContent(sheet.session, onSaveWorkoutFeedback)
                ActiveSheet.SkipWorkout -> SkipWorkoutSheetContent(metrics, onSaveSkip, onClearSkip)
                is ActiveSheet.ProfileManager -> ProfileManagerContent(
                    sheet = sheet,
                    metrics = metrics,
                    allProfiles = allProfiles,
                    onSwitch = onSwitchProfile,
                    onEdit = onEditProfile,
                    onNew = onNewProfile,
                    onDelete = onDeleteProfile,
                    onSave = onSaveProfile,
                    onExportProfile = onOpenBackupExport,
                    onImportJson = onTriggerImportJson
                )
                is ActiveSheet.BackupExport -> BackupExportSheetContent(
                    defaultProfileId = sheet.profileId,
                    snapshot = snapshot,
                    onSaveToDevice = onSaveBackupToDevice,
                    onShareFile = onShareBackupFile,
                    onOpenImport = onTriggerImportJson
                )
                ActiveSheet.HelpGuide -> HelpGuideSheetContent(onDismiss = onDismiss)
                ActiveSheet.Settings -> SettingsContent(
                    metrics, settings, onSetWeightUnit, onSetDistanceUnit, onUpdateSettings,
                    onToggleNotifications, onSendTestNotification, onSaveWeeklyGoals, onResetTdee, onClearDemo
                )
                is ActiveSheet.ImportActivityPreview -> ImportActivityContent(sheet, metrics, onConfirmImportActivity)
                is ActiveSheet.ImportJsonPreview -> ImportJsonPreviewContent(
                    payload = sheet.payload,
                    existingProfiles = allProfiles,
                    onConfirm = onConfirmRestoreJson
                )
            }
        }
    }
}

@Composable
private fun RfTextField(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeightEditorSheetContent(
    existing: WeightLog?,
    metrics: DashboardMetrics,
    onSave: (WeightLog?, Double, String, String, Boolean, Boolean, Boolean, String) -> Unit,
    onDelete: (WeightLog) -> Unit
) {
    val wUnit = metrics.profile.weightUnit
    val stepFine = if (wUnit == WeightUnit.LB) 0.1 else 0.05
    val stepBig = if (wUnit == WeightUnit.LB) 1.0 else 0.5
    var draftKg by remember(existing?.id) { mutableStateOf(existing?.weightKg ?: metrics.latestWeight.weightKg) }
    var textVal by remember(existing?.id) { mutableStateOf(UnitFormatter.formatWeightValue(draftKg, wUnit, 2)) }
    var dateKey by remember(existing?.id) { mutableStateOf(existing?.dateKey ?: metrics.todayKey) }
    var timeStr by remember(existing?.id) { mutableStateOf(existing?.let { UnitFormatter.toLocalTimeStr(it.timestampIso) } ?: UnitFormatter.toLocalTimeStr(UnitFormatter.nowIso())) }
    var bm by remember(existing?.id) { mutableStateOf(existing?.bowelMovement ?: true) }
    var ur by remember(existing?.id) { mutableStateOf(existing?.urinated ?: true) }
    var hs by remember(existing?.id) { mutableStateOf(existing?.highSaltCarb ?: false) }
    var note by remember(existing?.id) { mutableStateOf(existing?.note.orEmpty()) }

    fun nudge(deltaDisp: Double) {
        val curDisp = UnitFormatter.parseDoubleSafe(textVal, UnitFormatter.fromKg(draftKg, wUnit))
        val nextDisp = (curDisp + deltaDisp).coerceIn(20.0, 700.0)
        draftKg = UnitFormatter.toKg(nextDisp, wUnit)
        textVal = String.format(java.util.Locale.US, "%.2f", nextDisp)
    }

    val previewNoise = remember(existing, draftKg, dateKey, bm, ur, hs, metrics.weightLogs) {
        if (existing != null) null
        else WeightTrendEngine.previewNoise(
            WeightLog("preview", metrics.profile.id, dateKey, UnitFormatter.nowIso(), draftKg, bm, ur, hs),
            metrics.weightLogs
        )
    }

    Text(if (existing != null) "Edit Log Berat Badan" else "Catat Berat Cepat", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(12.dp))

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x88080A0F))
            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
            Text(textVal, style = tabularStyle(40f, FontWeight.Light, RfColors.TextPrimary))
            Spacer(Modifier.width(6.dp))
            Text(wUnit.label.uppercase(), color = RfColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf(-stepBig to "−$stepBig", -stepFine to "−$stepFine", stepFine to "+$stepFine", stepBig to "+$stepBig").forEach { (d, lbl) ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x10FFFFFF))
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .clickable { nudge(d) }
            ) {
                Text(lbl, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    RfTextField("Atau ketik manual (${wUnit.label})", textVal, {
        textVal = it
        val n = UnitFormatter.parseDoubleSafe(it)
        if (n.isFinite() && n > 10.0) draftKg = UnitFormatter.toKg(n, wUnit)
    }, keyboardType = KeyboardType.Decimal)
    Spacer(Modifier.height(10.dp))
    DateQuickPickerRow(dateKey = dateKey, todayKey = metrics.todayKey, onDateChange = { dateKey = it })
    Spacer(Modifier.height(8.dp))
    RfTextField("Jam (HH:mm)", timeStr, { timeStr = it })
    Spacer(Modifier.height(10.dp))
    EyebrowText("Konteks Cepat (Deteksi Fluktuasi)")
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        RfChip("${if (bm) "✓ " else ""}Sudah BAB", bm, accentPurple = true, onClick = { bm = !bm })
        RfChip("${if (ur) "✓ " else ""}Baru BAK", ur, accentPurple = true, onClick = { ur = !ur })
        RfChip("${if (hs) "✓ " else ""}Tinggi Garam/Karbo", hs, onClick = { hs = !hs })
    }
    if (previewNoise?.isNoise == true) {
        Spacer(Modifier.height(10.dp))
        NoticeBanner(
            title = previewNoise.label.orEmpty(),
            icon = { Icon(Icons.Rounded.WarningAmber, null, tint = RfColors.Warn, modifier = Modifier.size(16.dp)) }
        )
    }
    Spacer(Modifier.height(10.dp))
    RfTextField("Catatan (opsional)", note, { note = it }, placeholder = "mis. bangun pagi, habis lari…")
    Spacer(Modifier.height(14.dp))
    PrimaryOrangeButton(
        text = if (existing != null) "Simpan Perubahan" else "Simpan Berat Badan",
        onClick = { onSave(existing, draftKg, dateKey, timeStr, bm, ur, hs, note) }
    )
    if (existing != null) {
        Spacer(Modifier.height(8.dp))
        SecondaryDarkButton(
            text = "Hapus Log Berat Ini",
            onClick = { onDelete(existing) },
            isDanger = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseDetailContent(
    ex: ExerciseDef,
    metrics: DashboardMetrics,
    onStart: (ExerciseDef) -> Unit,
    onLogManual: (ExerciseDef) -> Unit
) {
    val isGeneralSport = remember(ex.id) { ExerciseCatalog.isGeneralSport(ex.id) }
    val calSet = MetEngine.calculateCalories(ex.met, metrics.latestWeight.weightKg, ex.defaultWorkSec)
    val cal10 = MetEngine.calculateCalories(ex.met, metrics.latestWeight.weightKg, 600)
    val motionMeta = remember(ex.id) { ExerciseMotionData.metaFor(ex.id) }
    var posePaused by remember(ex.id) { mutableStateOf(false) }

    Text(ex.name, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(10.dp))
    ExercisePoseVisual(
        exerciseId = ex.id,
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp),
        animated = true,
        paused = posePaused,
        showMotionBadge = true,
        showPhaseCaption = true,
        onTogglePause = { posePaused = !posePaused }
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = motionMeta.guideHint,
        fontSize = 12.sp,
        color = RfColors.TextSecondary,
        lineHeight = 17.sp
    )
    Spacer(Modifier.height(10.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MetricPill("MET ${String.format(java.util.Locale.US, "%.1f", ex.met)}", RfColors.PurpleSoft, Color(0xFFC4B5FD))
        MetricPill("~${cal10.kcal} kkal / 10 mnt", RfColors.OrangeSoft, RfColors.OrangeBright)
        MetricPill(ex.difficulty)
        if (isGeneralSport) MetricPill("Olahraga Umum", RfColors.PurpleSoft, RfColors.VioletText)
        if (ex.unilateral) MetricPill("Ganti Sisi Kiri/Kanan", RfColors.GoodSoft, RfColors.Good)
    }
    Spacer(Modifier.height(10.dp))
    Text("Peralatan: ${ex.equipment}", fontSize = 12.5.sp, color = RfColors.TextSecondary)
    Text("Otot Utama: ${ex.primaryMuscles.joinToString { it.labelId }}", fontSize = 12.5.sp, color = RfColors.TextSecondary)
    Spacer(Modifier.height(10.dp))
    EyebrowText("Langkah Singkat")
    Spacer(Modifier.height(4.dp))
    ex.steps.forEachIndexed { idx, step ->
        Text("${idx + 1}. $step", fontSize = 13.sp, color = RfColors.TextPrimary, lineHeight = 19.sp)
    }
    Spacer(Modifier.height(10.dp))
    val unitLabel = if (isGeneralSport) {
        "${ex.defaultWorkSec / 60} menit"
    } else {
        "${ex.defaultWorkSec} dtk"
    }
    FormulaBox("Cue: ${ex.cue}\nMET: ${calSet.formula} ≈ ${calSet.kcal} kkal ($unitLabel)")
    Spacer(Modifier.height(14.dp))
    if (isGeneralSport) {
        PrimaryOrangeButton(
            text = "Catat Sesi ${ex.name}",
            onClick = { onLogManual(ex) },
            modifier = Modifier.testTag("log_general_sport_button")
        )
    } else {
        PrimaryOrangeButton(
            text = "Mulai Latihan (3 Set)",
            onClick = { onStart(ex) },
            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualWorkoutContent(
    existing: WorkoutSession?,
    runOnly: Boolean,
    initialExerciseId: String?,
    suggestedDurationMin: Int?,
    suggestedDistanceKm: Double?,
    metrics: DashboardMetrics,
    onSave: (WorkoutSession?, String, String, String, Int, Double, Int, Int?, String) -> Unit,
    onDelete: (WorkoutSession) -> Unit
) {
    val dUnit = metrics.profile.distanceUnit
    var exId by remember(existing?.id, runOnly, initialExerciseId) {
        mutableStateOf(
            existing?.exerciseId ?: initialExerciseId ?: if (runOnly) "jogging-lari" else "push-up"
        )
    }
    val selectedEx = remember(exId) { ExerciseCatalog.findById(exId) ?: ExerciseCatalog.exercises.first() }
    val isRunningActivity = selectedEx.id == "jogging-lari" || selectedEx.id == "brisk-walk"
    val supportsDistance = runOnly || isRunningActivity || selectedEx.id == "cycling"

    fun defaultTitleFor(ex: ExerciseDef): String = when (ex.id) {
        "jogging-lari" -> "Jogging / Lari"
        "brisk-walk" -> "Jalan Cepat"
        else -> ex.name
    }

    fun defaultDurationFor(ex: ExerciseDef): Int = when {
        ex.id == "jogging-lari" || ex.id == "brisk-walk" -> suggestedDurationMin ?: 25
        ExerciseCatalog.isGeneralSport(ex.id) -> suggestedDurationMin ?: 30
        else -> 10
    }

    var title by remember(existing?.id, runOnly, initialExerciseId) {
        mutableStateOf(existing?.title ?: defaultTitleFor(selectedEx))
    }
    var userEditedTitle by remember(existing?.id) { mutableStateOf(existing != null) }
    var dateKey by remember(existing?.id) { mutableStateOf(existing?.dateKey ?: metrics.todayKey) }
    var durMin by remember(existing?.id, runOnly, initialExerciseId) {
        mutableStateOf(((existing?.durationSec ?: (defaultDurationFor(selectedEx) * 60)) / 60).toString())
    }
    var userEditedDur by remember(existing?.id) { mutableStateOf(existing != null) }
    var dist by remember(existing?.id, runOnly, initialExerciseId) {
        val initKm = existing?.distanceKm?.takeIf { it > 0.0 } ?: if (runOnly) suggestedDistanceKm else null
        mutableStateOf(
            if (initKm != null && initKm > 0.0) {
                UnitFormatter.formatWeightValue(UnitFormatter.fromKm(initKm, dUnit), WeightUnit.KG, 1)
            } else ""
        )
    }
    var rpe by remember(existing?.id) { mutableStateOf(existing?.rpe ?: 6) }
    var hrOverride by remember(existing?.id) { mutableStateOf(existing?.hrOverrideKcal?.toString().orEmpty()) }
    var notes by remember(existing?.id) { mutableStateOf(existing?.notes.orEmpty()) }
    var exMenu by remember { mutableStateOf(false) }

    val parsedDurMin = durMin.toIntOrNull()?.coerceAtLeast(1) ?: defaultDurationFor(selectedEx)
    val parsedDistKm = if (supportsDistance) {
        UnitFormatter.parseDoubleSafe(dist, 0.0).takeIf { it > 0 }?.let { UnitFormatter.toKm(it, dUnit) } ?: 0.0
    } else 0.0
    val parsedHrOverride = hrOverride.trim().toIntOrNull()
    val liveEstimateKcal = remember(selectedEx.id, parsedDurMin, parsedDistKm, parsedHrOverride, metrics.latestWeight.weightKg) {
        val durSec = parsedDurMin * 60
        if (isRunningActivity && parsedDistKm > 0.0 && parsedHrOverride == null) {
            MetEngine.estimateRunCalories(parsedDistKm, durSec, metrics.latestWeight.weightKg).kcal
        } else {
            MetEngine.calculateCalories(selectedEx.met, metrics.latestWeight.weightKg, durSec, parsedHrOverride).kcal
        }
    }

    Text(
        when {
            existing != null -> "Edit Sesi Latihan"
            runOnly -> "Catat Lari / Jalan Cepat"
            else -> "Catat Latihan Manual"
        },
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(4.dp))
    Text(
        if (runOnly) {
            "Pilih Jogging atau Jalan Cepat, lalu sesuaikan durasi dan jarak yang kamu tempuh."
        } else {
            "Catat olahraga yang dilakukan tanpa timer aplikasi — judul & kolom menyesuaikan otomatis."
        },
        fontSize = 12.sp,
        color = RfColors.TextSecondary,
        lineHeight = 17.sp
    )
    Spacer(Modifier.height(10.dp))

    if (runOnly) {
        Text("Jenis Aktivitas", fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("jogging-lari" to "Jogging / Lari", "brisk-walk" to "Jalan Cepat").forEach { (id, label) ->
                RfChip(
                    label = label,
                    selected = exId == id,
                    accentPurple = true,
                    onClick = {
                        exId = id
                        val nextEx = ExerciseCatalog.findById(id)
                        if (nextEx != null && !userEditedTitle) title = defaultTitleFor(nextEx)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    } else {
        Text("Jenis Latihan", fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Box {
            SecondaryDarkButton(
                text = "${selectedEx.name} • ${selectedEx.category.labelId}",
                onClick = { exMenu = true },
                modifier = Modifier.fillMaxWidth()
            )
            DropdownMenu(expanded = exMenu, onDismissRequest = { exMenu = false }, containerColor = RfColors.CardElevated) {
                ExerciseCatalog.exercises.forEach { ex ->
                    DropdownMenuItem(
                        text = { Text("${ex.name} (${ex.category.labelId})", color = RfColors.TextPrimary, fontSize = 13.sp) },
                        onClick = {
                            exId = ex.id
                            if (!userEditedTitle) title = defaultTitleFor(ex)
                            if (!userEditedDur) durMin = defaultDurationFor(ex).toString()
                            if (ex.id != "jogging-lari" && ex.id != "brisk-walk" && ex.id != "cycling") dist = ""
                            exMenu = false
                        }
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    RfTextField(
        label = "Judul Sesi",
        value = title,
        onValueChange = {
            title = it
            userEditedTitle = it.isNotBlank()
        },
        placeholder = defaultTitleFor(selectedEx)
    )

    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RfTextField(
            label = "Durasi (menit)",
            value = durMin,
            onValueChange = {
                durMin = it
                userEditedDur = it.isNotBlank()
            },
            modifier = Modifier.weight(1f),
            keyboardType = KeyboardType.Number
        )
        if (supportsDistance) {
            RfTextField(
                label = "Jarak (${dUnit.label}, ops.)",
                value = dist,
                onValueChange = { dist = it },
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Decimal,
                placeholder = "mis. 3.5"
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    Text("Seberapa berat rasanya? (RPE)", fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
    Spacer(Modifier.height(5.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf(
            4 to "Ringan (4)",
            6 to "Pas (6)",
            8 to "Berat (8)",
            9 to "Maksimal (9)"
        ).forEach { (valRpe, lbl) ->
            RfChip(lbl, rpe == valRpe, accentPurple = true, onClick = { rpe = valRpe })
        }
    }

    Spacer(Modifier.height(10.dp))
    RfTextField(
        label = "Kalori dari Smartwatch (opsional)",
        value = hrOverride,
        onValueChange = { hrOverride = it },
        keyboardType = KeyboardType.Number,
        placeholder = "Kosongkan → otomatis ~$liveEstimateKcal kkal"
    )
    Spacer(Modifier.height(6.dp))
    MetricPill(
        "Perkiraan terbakar: ~$liveEstimateKcal kkal (berat ${UnitFormatter.formatWeight(metrics.latestWeight.weightKg, metrics.profile.weightUnit)})",
        RfColors.OrangeSoft,
        RfColors.OrangeBright
    )

    Spacer(Modifier.height(10.dp))
    DateQuickPickerRow(dateKey = dateKey, todayKey = metrics.todayKey, onDateChange = { dateKey = it })
    Spacer(Modifier.height(8.dp))
    RfTextField(
        label = "Catatan (opsional)",
        value = notes,
        onValueChange = { notes = it },
        placeholder = if (supportsDistance) "mis. lari santai di taman" else "mis. 3 set × 12 repetisi"
    )
    Spacer(Modifier.height(12.dp))
    PrimaryOrangeButton(
        text = if (existing != null) "Simpan Perubahan" else "Simpan Sesi (~$liveEstimateKcal kkal)",
        onClick = {
            onSave(existing, title, exId, dateKey, parsedDurMin, parsedDistKm, rpe, parsedHrOverride, notes)
        }
    )
    if (existing != null) {
        Spacer(Modifier.height(8.dp))
        SecondaryDarkButton(
            text = "Hapus Sesi Ini",
            onClick = { onDelete(existing) },
            isDanger = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun WorkoutFeedbackSheetContent(
    session: WorkoutSession,
    onConfirm: (WorkoutSession, Int, String) -> Unit
) {
    var selectedRpe by remember(session.id) { mutableStateOf(session.rpe ?: 6) }
    var note by remember(session.id) { mutableStateOf("") }

    val rpeOptions = listOf(
        Triple(4, "Ringan (RPE 4)", "Napas santai, tubuh masih terasa segar"),
        Triple(6, "Pas / Moderat (RPE 6)", "Terasa bekerja, tempo tetap terkontrol"),
        Triple(8, "Cukup Berat (RPE 8)", "Napas cukup cepat, otot terasa menantang"),
        Triple(9, "Maksimal (RPE 9)", "Hampir habis tenaga, perlu pemulihan ekstra")
    )

    EyebrowText("Sesi Selesai & Tercatat")
    Text(session.title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = RfColors.TextPrimary)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        MetricPill(UnitFormatter.formatDuration(session.durationSec), RfColors.PurpleSoft, Color(0xFFC4B5FD))
        MetricPill("${session.kcal} kkal", RfColors.OrangeSoft, RfColors.OrangeBright)
        if (session.exercises.isNotEmpty()) {
            MetricPill("${session.exercises.size} gerakan", RfColors.GoodSoft, RfColors.Good)
        }
    }
    Spacer(Modifier.height(14.dp))
    Text(
        "Seberapa berat rasanya sesi ini?",
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = RfColors.TextPrimary
    )
    Text(
        "Pilihanmu membantu Coach menilai beban tubuh sebenarnya, bukan sekadar tebakan rumus.",
        fontSize = 12.sp,
        color = RfColors.TextSecondary,
        lineHeight = 17.sp
    )
    Spacer(Modifier.height(10.dp))

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        rpeOptions.forEach { (rpeVal, label, desc) ->
            val selected = selectedRpe == rpeVal
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) RfColors.OrangeSoft else Color(0x0BFFFFFF))
                    .border(
                        1.dp,
                        if (selected) Color(0x80FF6A1A) else RfColors.BorderSubtle,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { selectedRpe = rpeVal }
                    .padding(horizontal = 13.dp, vertical = 10.dp)
                    .testTag("workout_rpe_$rpeVal")
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        label,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) RfColors.OrangeBright else RfColors.TextPrimary
                    )
                    Text(desc, fontSize = 11.5.sp, color = RfColors.TextSecondary)
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    RfTextField(
        label = "Catatan singkat (opsional)",
        value = note,
        onValueChange = { note = it },
        placeholder = "mis. lutut nyaman, napas lebih stabil…"
    )
    Spacer(Modifier.height(14.dp))
    PrimaryOrangeButton(
        text = "Simpan Evaluasi (RPE $selectedRpe/10)",
        onClick = { onConfirm(session, selectedRpe, note) },
        modifier = Modifier.testTag("workout_feedback_save_button")
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkipWorkoutSheetContent(
    metrics: DashboardMetrics,
    onSaveSkip: (SkipReason, String) -> Unit,
    onClearSkip: () -> Unit
) {
    val existing = metrics.todaySkip
    var selectedReason by remember(existing) { mutableStateOf(existing?.reason ?: SkipReason.BUSY) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }

    Text(
        if (existing != null) "Ubah Izin / Istirahat Hari Ini" else "Berhalangan Olahraga Hari Ini?",
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(4.dp))
    Text(
        "Tidak apa-apa! Catat alasannya supaya Coach bisa menyesuaikan rencana latihan besok secara otomatis dan mematikan pengingat latihan hari ini.",
        fontSize = 12.5.sp,
        color = RfColors.TextSecondary,
        lineHeight = 18.sp
    )
    Spacer(Modifier.height(12.dp))
    EyebrowText("Pilih Alasan")
    Spacer(Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        SkipReason.entries.forEach { reason ->
            RfChip(
                label = reason.labelId,
                selected = selectedReason == reason,
                accentPurple = true,
                onClick = { selectedReason = reason }
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    NoticeBanner(
        title = "Rencana Coach untuk Besok",
        subtitle = selectedReason.nextDayHint,
        isPurple = true
    )
    Spacer(Modifier.height(10.dp))
    RfTextField(
        label = "Catatan singkat (opsional)",
        value = note,
        onValueChange = { note = it },
        placeholder = "mis. lembur sampai malam, hujan deras…"
    )
    Spacer(Modifier.height(14.dp))
    PrimaryOrangeButton(
        text = if (existing != null) "Perbarui Izin / Istirahat" else "Simpan Izin / Istirahat Hari Ini",
        onClick = { onSaveSkip(selectedReason, note) }
    )
    if (existing != null) {
        Spacer(Modifier.height(8.dp))
        SecondaryDarkButton(
            text = "Batalkan Skip (Tetap Mau Latihan)",
            onClick = onClearSkip,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileManagerContent(
    sheet: ActiveSheet.ProfileManager,
    metrics: DashboardMetrics,
    allProfiles: List<Profile>,
    onSwitch: (String) -> Unit,
    onEdit: (Profile) -> Unit,
    onNew: () -> Unit,
    onDelete: (String) -> Unit,
    onSave: (Profile?, String, Int, Sex, ActivityLevel, Double, Double, Double, Double, Int, Int?) -> Unit,
    onExportProfile: (String?) -> Unit,
    onImportJson: () -> Unit
) {
    if (sheet.editing != null || sheet.creatingNew) {
        val base = sheet.editing
        val wUnit = metrics.profile.weightUnit
        var name by remember(base?.id) { mutableStateOf(base?.name.orEmpty()) }
        var age by remember(base?.id) { mutableStateOf((base?.age ?: 28).toString()) }
        var sex by remember(base?.id) { mutableStateOf(base?.sex ?: Sex.MALE) }
        var activityLevel by remember(base?.id) { mutableStateOf(base?.activityLevel ?: ActivityLevel.LIGHT) }
        var height by remember(base?.id) { mutableStateOf((base?.heightCm ?: 170.0).roundToInt().toString()) }
        var startW by remember(base?.id) { mutableStateOf(UnitFormatter.formatWeightValue(base?.startWeightKg ?: 70.0, wUnit, 1)) }
        var cp1 by remember(base?.id) { mutableStateOf(UnitFormatter.formatWeightValue(base?.shortGoalKg ?: 67.0, wUnit, 1)) }
        var cp2 by remember(base?.id) { mutableStateOf(UnitFormatter.formatWeightValue(base?.longGoalKg ?: 64.0, wUnit, 1)) }
        var tdee by remember(base?.id) { mutableStateOf((base?.baselineTdee ?: 2150).toString()) }
        var intake by remember(base?.id) { mutableStateOf(base?.estimatedDailyIntakeKcal?.toString().orEmpty()) }

        fun recalcBaseline(nextSex: Sex = sex, nextAct: ActivityLevel = activityLevel) {
            val wKg = UnitFormatter.toKg(UnitFormatter.parseDoubleSafe(startW, base?.startWeightKg ?: 70.0), wUnit)
            val hCm = UnitFormatter.parseDoubleSafe(height, base?.heightCm ?: 170.0)
            val aYr = age.toIntOrNull() ?: base?.age ?: 28
            tdee = TdeeAdaptiveEngine.calculateBaselineTdee(wKg, hCm, aYr, nextSex, nextAct).toString()
        }

        Text(if (base == null) "Tambah Profil Baru" else "Edit Profil", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        RfTextField("Nama Profil", name, { name = it }, placeholder = "mis. Budi / Ibu")
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RfTextField("Usia (th)", age, { age = it }, Modifier.weight(1f), KeyboardType.Number)
            RfTextField("Tinggi (cm)", height, { height = it }, Modifier.weight(1f), KeyboardType.Decimal)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Sex.entries.forEach { s ->
                RfChip(
                    s.labelId,
                    sex == s,
                    accentPurple = true,
                    onClick = {
                        sex = s
                        recalcBaseline(nextSex = s)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Tingkat Aktivitas Harian", fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(5.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ActivityLevel.entries.forEach { lvl ->
                val selected = activityLevel == lvl
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) RfColors.PurpleSoft else Color(0x0BFFFFFF))
                        .border(
                            1.dp,
                            if (selected) Color(0x887C5CFF) else RfColors.BorderSubtle,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            activityLevel = lvl
                            recalcBaseline(nextAct = lvl)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            lvl.labelId,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color(0xFFE0D4FF) else RfColors.TextPrimary
                        )
                        Text(lvl.shortDesc, fontSize = 11.sp, color = RfColors.TextMuted)
                    }
                    Text(
                        "×${lvl.multiplier}",
                        style = tabularStyle(11.5f, FontWeight.SemiBold, if (selected) RfColors.VioletText else RfColors.TextMuted)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RfTextField("Berat Awal (${wUnit.label})", startW, { startW = it }, Modifier.weight(1f), KeyboardType.Decimal)
            RfTextField("CP1 (${wUnit.label})", cp1, { cp1 = it }, Modifier.weight(1f), KeyboardType.Decimal)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RfTextField("CP2 (${wUnit.label})", cp2, { cp2 = it }, Modifier.weight(1f), KeyboardType.Decimal)
            RfTextField("Baseline TDEE", tdee, { tdee = it }, Modifier.weight(1f), KeyboardType.Number)
        }
        Spacer(Modifier.height(8.dp))
        RfTextField("Estimasi Asupan/Hari (ops.)", intake, { intake = it }, keyboardType = KeyboardType.Number, placeholder = "mis. 1850")
        Spacer(Modifier.height(14.dp))
        PrimaryOrangeButton(
            text = "Simpan Profil",
            onClick = {
                onSave(
                    base,
                    name,
                    age.toIntOrNull() ?: 28,
                    sex,
                    activityLevel,
                    UnitFormatter.parseDoubleSafe(height, 170.0),
                    UnitFormatter.toKg(UnitFormatter.parseDoubleSafe(startW, 70.0), wUnit),
                    UnitFormatter.toKg(UnitFormatter.parseDoubleSafe(cp1, 67.0), wUnit),
                    UnitFormatter.toKg(UnitFormatter.parseDoubleSafe(cp2, 64.0), wUnit),
                    tdee.toIntOrNull() ?: 2150,
                    intake.trim().toIntOrNull()
                )
            }
        )
        return
    }

    Text("Profil Pengguna", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    Text("Setiap profil menyimpan catatan berat, latihan, dan target secara terpisah di perangkat ini.", fontSize = 12.sp, color = RfColors.TextSecondary)
    Spacer(Modifier.height(12.dp))
    allProfiles.forEach { p ->
        val isAct = p.id == metrics.profile.id
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(if (isAct) Color(0x16FF6A1A) else Color(0x09FFFFFF))
                .border(1.dp, if (isAct) Color(0x70FF6A1A) else RfColors.BorderSubtle, RoundedCornerShape(15.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarCircle(UnitFormatter.initialsOf(p.name), 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(p.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = RfColors.TextPrimary)
                        if (isAct) MetricPill("Aktif", RfColors.OrangeSoft, RfColors.OrangeBright)
                    }
                    Text(
                        "Target ${UnitFormatter.formatWeight(p.longGoalKg, p.weightUnit, 1)} • ${p.baselineTdee} kkal",
                        fontSize = 11.5.sp,
                        color = RfColors.TextMuted
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isAct) {
                    RfChip("Aktifkan", false, onClick = { onSwitch(p.id) })
                }
                RfChip("Edit", isAct, onClick = { onEdit(p) })
                RfChip("Backup", false, accentPurple = true, onClick = { onExportProfile(p.id) })
                if (allProfiles.size > 1) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(RfColors.DangerSoft)
                            .clickable { onDelete(p.id) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text("Hapus", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = RfColors.Danger)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    PrimaryOrangeButton("+ Tambah Profil Baru", onClick = onNew)

    Spacer(Modifier.height(14.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x0BFFFFFF))
            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        EyebrowText("Backup & Pindah Perangkat")
        Text(
            "Simpan cadangan file .json atau pulihkan profil dari perangkat lain dengan cepat tanpa login.",
            fontSize = 12.sp,
            color = RfColors.TextSecondary,
            lineHeight = 17.sp
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryDarkButton(
                text = "Ekspor Backup",
                onClick = { onExportProfile(metrics.profile.id) },
                leadingIcon = { Icon(Icons.Rounded.SaveAlt, null, tint = RfColors.TextPrimary, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f).testTag("profile_export_backup_button")
            )
            SecondaryDarkButton(
                text = "Impor Profil",
                onClick = onImportJson,
                leadingIcon = { Icon(Icons.Rounded.FileUpload, null, tint = RfColors.VioletText, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f).testTag("profile_import_backup_button")
            )
        }
    }
}

@Composable
private fun SettingsContent(
    metrics: DashboardMetrics,
    settings: AppSettings,
    onSetWeightUnit: (WeightUnit) -> Unit,
    onSetDistanceUnit: (DistanceUnit) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onSaveGoals: (Int, Int, Double, Int?, Int?, Int?, Int) -> Unit,
    onResetTdee: () -> Unit,
    onClearDemo: () -> Unit
) {
    val context = LocalContext.current
    val p = metrics.profile
    val bmr = TdeeAdaptiveEngine.calculateBmrMifflin(metrics.latestWeight.weightKg, p.heightCm, p.age, p.sex)
    var wGoal by remember(p.id) { mutableStateOf(p.weeklyWeightLogsGoal.toString()) }
    var sGoal by remember(p.id) { mutableStateOf(p.weeklySessionsGoal.toString()) }
    var dGoal by remember(p.id) { mutableStateOf(String.format(Locale.US, "%.1f", UnitFormatter.fromKm(p.weeklyDistanceGoalKm, p.distanceUnit))) }
    var intake by remember(p.id) { mutableStateOf(p.estimatedDailyIntakeKcal?.toString().orEmpty()) }
    var calTarget by remember(p.id) { mutableStateOf(p.dailyCalorieTargetKcal?.toString().orEmpty()) }
    var protGoal by remember(p.id) { mutableStateOf(p.dailyProteinGoalG?.toString().orEmpty()) }
    var waterGoal by remember(p.id) { mutableStateOf(p.dailyWaterGoalMl.toString()) }

    fun pickTime(curH: Int, curM: Int, onPicked: (Int, Int) -> Unit) {
        TimePickerDialog(context, { _, h, m -> onPicked(h, m) }, curH, curM, true).show()
    }

    Text("Pengaturan", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(10.dp))
    EyebrowText("Satuan Tampilan")
    Spacer(Modifier.height(6.dp))
    ToggleRow("Satuan Berat") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RfChip("kg", p.weightUnit == WeightUnit.KG, accentPurple = true, onClick = { onSetWeightUnit(WeightUnit.KG) })
            RfChip("lb", p.weightUnit == WeightUnit.LB, accentPurple = true, onClick = { onSetWeightUnit(WeightUnit.LB) })
        }
    }
    ToggleRow("Satuan Jarak & Pace") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RfChip("km", p.distanceUnit == DistanceUnit.KM, accentPurple = true, onClick = { onSetDistanceUnit(DistanceUnit.KM) })
            RfChip("mi", p.distanceUnit == DistanceUnit.MI, accentPurple = true, onClick = { onSetDistanceUnit(DistanceUnit.MI) })
        }
    }

    Spacer(Modifier.height(10.dp))
    EyebrowText("Notifikasi Pengingat")
    SwitchRow("Aktifkan Pengingat", settings.notifEnabled, onToggleNotifications)
    if (settings.notifEnabled) {
        ReminderTimeRow(
            label = "Timbang Pagi",
            checked = settings.notifMorningEnabled,
            hour = settings.notifMorningHour,
            minute = settings.notifMorningMin,
            onToggle = { v -> onUpdateSettings { it.copy(notifMorningEnabled = v) } },
            onPickTime = {
                pickTime(settings.notifMorningHour, settings.notifMorningMin) { h, m ->
                    onUpdateSettings { it.copy(notifMorningHour = h, notifMorningMin = m) }
                }
            }
        )
        ReminderTimeRow(
            label = "Jadwal Latihan",
            checked = settings.notifWorkoutEnabled,
            hour = settings.notifWorkoutHour,
            minute = settings.notifWorkoutMin,
            onToggle = { v -> onUpdateSettings { it.copy(notifWorkoutEnabled = v) } },
            onPickTime = {
                pickTime(settings.notifWorkoutHour, settings.notifWorkoutMin) { h, m ->
                    onUpdateSettings { it.copy(notifWorkoutHour = h, notifWorkoutMin = m) }
                }
            }
        )
        ReminderTimeRow(
            label = "Catatan Makan",
            checked = settings.notifMealEnabled,
            hour = settings.notifMealHour,
            minute = settings.notifMealMin,
            onToggle = { v -> onUpdateSettings { it.copy(notifMealEnabled = v) } },
            onPickTime = {
                pickTime(settings.notifMealHour, settings.notifMealMin) { h, m ->
                    onUpdateSettings { it.copy(notifMealHour = h, notifMealMin = m) }
                }
            }
        )
        ReminderTimeRow(
            label = "Evaluasi Minggu",
            checked = settings.notifWeeklyEnabled,
            hour = settings.notifWeeklyHour,
            minute = settings.notifWeeklyMin,
            onToggle = { v -> onUpdateSettings { it.copy(notifWeeklyEnabled = v) } },
            onPickTime = {
                pickTime(settings.notifWeeklyHour, settings.notifWeeklyMin) { h, m ->
                    onUpdateSettings { it.copy(notifWeeklyHour = h, notifWeeklyMin = m) }
                }
            }
        )
        Spacer(Modifier.height(6.dp))
        SecondaryDarkButton("Kirim Tes Notifikasi", onClick = onSendTestNotification, modifier = Modifier.fillMaxWidth())
    }

    Spacer(Modifier.height(10.dp))
    EyebrowText("Peralatan Latihan yang Dimiliki")
    Text(
        "Coach otomatis menyesuaikan rekomendasi latihan agar tidak memaksa gerakan dengan alat yang belum kamu miliki.",
        fontSize = 11.5.sp,
        color = RfColors.TextMuted,
        lineHeight = 16.sp
    )
    SwitchRow("Punya Dumbbell", settings.hasDumbbell) { v -> onUpdateSettings { it.copy(hasDumbbell = v) } }
    SwitchRow("Punya Tali Skipping", settings.hasJumpRope) { v -> onUpdateSettings { it.copy(hasJumpRope = v) } }
    SwitchRow("Punya Tummy Trimmer / Ab Roller", settings.hasTummyTrimmer) { v -> onUpdateSettings { it.copy(hasTummyTrimmer = v) } }

    Spacer(Modifier.height(10.dp))
    EyebrowText("Timer & Perhitungan")
    SwitchRow("Suara Timer", settings.soundEnabled) { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
    SwitchRow("TDEE Adaptif Otomatis", settings.adaptiveTdeeEnabled) { v -> onUpdateSettings { it.copy(adaptiveTdeeEnabled = v) } }
    SwitchRow("Deteksi Fluktuasi / Retensi Air", settings.noiseDetectionEnabled) { v -> onUpdateSettings { it.copy(noiseDetectionEnabled = v) } }

    Spacer(Modifier.height(10.dp))
    EyebrowText("Target Harian & Mingguan")
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RfTextField("Target Kalori (ops.)", calTarget, { calTarget = it }, Modifier.weight(1f), KeyboardType.Number, "Otomatis")
        RfTextField("Target Protein (g)", protGoal, { protGoal = it }, Modifier.weight(1f), KeyboardType.Number, "Otomatis")
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RfTextField("Target Air (ml)", waterGoal, { waterGoal = it }, Modifier.weight(1f), KeyboardType.Number)
        RfTextField("Asupan Est. (kkal)", intake, { intake = it }, Modifier.weight(1f), KeyboardType.Number)
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RfTextField("Log Berat/mgg", wGoal, { wGoal = it }, Modifier.weight(1f), KeyboardType.Number)
        RfTextField("Sesi/mgg", sGoal, { sGoal = it }, Modifier.weight(1f), KeyboardType.Number)
        RfTextField("Jarak (${p.distanceUnit.label})", dGoal, { dGoal = it }, Modifier.weight(1f), KeyboardType.Decimal)
    }
    Spacer(Modifier.height(10.dp))
    SecondaryDarkButton("Simpan Target", onClick = {
        onSaveGoals(
            wGoal.toIntOrNull() ?: 5,
            sGoal.toIntOrNull() ?: 4,
            UnitFormatter.toKm(UnitFormatter.parseDoubleSafe(dGoal, 10.0), p.distanceUnit),
            intake.trim().toIntOrNull(),
            calTarget.trim().toIntOrNull(),
            protGoal.trim().toIntOrNull(),
            waterGoal.toIntOrNull() ?: 2000
        )
    }, modifier = Modifier.fillMaxWidth())

    Spacer(Modifier.height(12.dp))
    FormulaBox(
        "Detail Perhitungan\n" +
            "• Kalori: ${MetEngine.FORMULA_LABEL}\n" +
            "• BMR Mifflin-St Jeor: $bmr kkal/hr\n" +
            "• Aktivitas: ${p.activityLevel.labelId} (×${p.activityLevel.multiplier})\n" +
            "• Baseline TDEE: ${p.baselineTdee} kkal/hr\n" +
            "• EMA-7 α=0.25 | EMA-14 α≈0.133\n" +
            "• Penyimpanan: Tersimpan di perangkat ini"
    )
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        SecondaryDarkButton("Reset TDEE", onClick = onResetTdee, modifier = Modifier.weight(1f))
        SecondaryDarkButton("Hapus Data Demo", onClick = onClearDemo, modifier = Modifier.weight(1f), isDanger = true)
    }
}

@Composable
private fun ReminderTimeRow(
    label: String,
    checked: Boolean,
    hour: Int,
    minute: Int,
    onToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = RfColors.TextSecondary, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x14FFFFFF))
                .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(10.dp))
                .clickable(enabled = checked, onClick = onPickTime)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                String.format(Locale.US, "%02d:%02d", hour, minute),
                style = tabularStyle(12.5f, FontWeight.SemiBold, if (checked) RfColors.TextPrimary else RfColors.TextMuted)
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RfColors.Orange)
        )
    }
}

@Composable
private fun ImportActivityContent(
    sheet: ActiveSheet.ImportActivityPreview,
    metrics: DashboardMetrics,
    onConfirm: (WorkoutSession) -> Unit
) {
    val d = sheet.session
    val dUnit = metrics.profile.distanceUnit
    Text("Pratinjau Impor ${sheet.format.uppercase()}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    Text(d.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = RfColors.TextPrimary)
    if (d.trackpoints.size >= 2) {
        Spacer(Modifier.height(10.dp))
        RouteMiniMap(d.trackpoints, modifier = Modifier.fillMaxWidth().height(98.dp))
    }
    Spacer(Modifier.height(10.dp))
    Text("Tanggal: ${UnitFormatter.formatShortDateId(d.dateKey)}", fontSize = 13.sp, color = RfColors.TextSecondary)
    Text("Jarak: ${UnitFormatter.formatDistance(d.distanceKm, dUnit)}", fontSize = 13.sp, color = RfColors.TextSecondary)
    Text("Durasi: ${UnitFormatter.formatDuration(d.durationSec)}${if (sheet.durationEstimated) " (est.)" else ""}", fontSize = 13.sp, color = RfColors.TextSecondary)
    Text("Pace: ${UnitFormatter.formatPace(d.durationSec, d.distanceKm, dUnit)}", fontSize = 13.sp, color = RfColors.TextSecondary)
    Text("Elevasi Naik: ↑${d.elevationGainM} m", fontSize = 13.sp, color = RfColors.TextSecondary)
    Text("Estimasi Kalori (MET ${d.avgMet}): ${d.kcal} kkal", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RfColors.OrangeBright)
    Spacer(Modifier.height(14.dp))
    PrimaryOrangeButton(
        text = "Simpan ke Riwayat Latihan",
        onClick = { onConfirm(d) }
    )
}

@Composable
private fun ToggleRow(label: String, control: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.5.sp, color = RfColors.TextSecondary)
        control()
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ToggleRow(label) {
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RfColors.Orange)
        )
    }
}
