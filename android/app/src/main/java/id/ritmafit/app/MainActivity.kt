package id.ritmafit.app

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import id.ritmafit.app.engine.GpxTcxCodec
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.notifications.ReminderScheduler
import id.ritmafit.app.ui.ActiveSheet
import id.ritmafit.app.ui.AppTab
import id.ritmafit.app.ui.MainViewModel
import id.ritmafit.app.ui.screens.GuidedPlayerOverlay
import id.ritmafit.app.ui.screens.HistoryExportScreen
import id.ritmafit.app.ui.screens.OnboardingOverlay
import id.ritmafit.app.ui.screens.RitmaFitBottomSheetHost
import id.ritmafit.app.ui.screens.TodayScreen
import id.ritmafit.app.ui.screens.TrainScreen
import id.ritmafit.app.ui.theme.AvatarCircle
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.RitmaFitTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var pendingImportMode: String = "gpx"
    private var pendingExportContent: String = ""
    private var pendingExportMime: String = "text/plain"

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateSettings { it.copy(notifEnabled = true) }
            viewModel.notifyMessage("Pengingat diaktifkan.")
        } else {
            viewModel.updateSettings { it.copy(notifEnabled = false) }
            viewModel.notifyMessage("Izin notifikasi ditolak di perangkat.")
        }
    }

    private fun handleToggleNotifications(enable: Boolean) {
        if (!enable) {
            viewModel.updateSettings { it.copy(notifEnabled = false) }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderScheduler.hasPermission(this)) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.updateSettings { it.copy(notifEnabled = true) }
            viewModel.notifyMessage("Pengingat diaktifkan.")
        }
    }

    private fun dispatchReminderIntent(intent: Intent?) {
        val sheet = intent?.getStringExtra(ReminderScheduler.EXTRA_OPEN_SHEET)
        val tab = intent?.getStringExtra(ReminderScheduler.EXTRA_OPEN_TAB)
        if (sheet != null || tab != null) {
            viewModel.handleNotificationIntent(sheet, tab)
            intent?.removeExtra(ReminderScheduler.EXTRA_OPEN_SHEET)
            intent?.removeExtra(ReminderScheduler.EXTRA_OPEN_TAB)
        }
    }

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            if (content == null) {
                viewModel.notifyMessage("Gagal membaca file terpilih.")
            } else {
                viewModel.handleImportedText(content, pendingImportMode)
            }
        }
    }

    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val text = pendingExportContent
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(text) }
                    true
                }.getOrDefault(false)
            }
            viewModel.notifyMessage(if (ok) "File berhasil disimpan ke perangkat." else "Gagal menyimpan file.")
        }
    }

    private fun launchImport(mode: String) {
        pendingImportMode = mode
        val mimeTypes = if (mode == "json") {
            arrayOf(
                "application/json",
                "text/plain",
                "application/octet-stream",
                "*/*"
            )
        } else {
            arrayOf(
                "application/gpx+xml",
                "application/vnd.garmin.tcx+xml",
                "application/json",
                "text/xml",
                "application/xml",
                "text/plain",
                "application/octet-stream",
                "*/*"
            )
        }
        openDocumentLauncher.launch(mimeTypes)
    }

    private fun launchSaveFile(filename: String, content: String, mimeType: String) {
        pendingExportContent = content
        pendingExportMime = mimeType
        createDocumentLauncher.launch(filename)
    }

    private fun shareViaFileProvider(filename: String, content: String, mimeType: String) {
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val safeName = filename.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    val dir = File(cacheDir, "exports").apply { mkdirs() }
                    val file = File(dir, safeName)
                    file.writeText(content, Charsets.UTF_8)
                    val uri = FileProvider.getUriForFile(this@MainActivity, "${packageName}.fileprovider", file)
                    withContext(Dispatchers.Main) {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = mimeType
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_TITLE, safeName)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(Intent.createChooser(intent, "Bagikan $safeName"))
                    }
                    true
                }.getOrDefault(false)
            }
            if (!ok) viewModel.notifyMessage("Gagal membuka menu bagikan file.")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchReminderIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val bgDark = Color.parseColor("#0B0C10")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(bgDark),
            navigationBarStyle = SystemBarStyle.dark(bgDark)
        )
        super.onCreate(savedInstanceState)
        ReminderScheduler.ensureChannel(this)
        dispatchReminderIntent(intent)

        setContent {
            RitmaFitTheme {
                val ui by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    viewModel.toasts.collect { ev ->
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val res = snackbarHostState.showSnackbar(
                            message = ev.message,
                            actionLabel = if (ev.undoAction != null) "Urungkan" else null,
                            duration = if (ev.undoAction != null) SnackbarDuration.Long else SnackbarDuration.Short
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            ev.undoAction?.invoke()
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.requestEnableNotifications.collect {
                        handleToggleNotifications(true)
                    }
                }

                val metrics = ui.metrics
                val snapshot = ui.snapshot
                if (ui.loading || metrics == null || snapshot == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(RfColors.BgRoot),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = RfColors.Orange)
                            Spacer(Modifier.height(12.dp))
                            Text("Memuat RitmaFit…", color = RfColors.TextSecondary, fontSize = 13.sp)
                        }
                    }
                    return@RitmaFitTheme
                }

                val todayListState = rememberLazyListState()
                val trainListState = rememberLazyListState()
                val historyListState = rememberLazyListState()

                Box(Modifier.fillMaxSize().background(RfColors.BgRoot)) {
                    Scaffold(
                        containerColor = RfColors.BgRoot,
                        topBar = {
                            RitmaTopBar(
                                profileName = metrics.profile.name,
                                onOpenGuide = { viewModel.openSheet(ActiveSheet.HelpGuide) },
                                onOpenProfiles = { viewModel.openSheet(ActiveSheet.ProfileManager()) },
                                onOpenSettings = { viewModel.openSheet(ActiveSheet.Settings) }
                            )
                        },
                        bottomBar = {
                            RitmaBottomBar(
                                activeTab = ui.tab,
                                onSelectTab = viewModel::selectTab
                            )
                        }
                    ) { innerPadding ->
                        when (ui.tab) {
                            AppTab.TODAY -> TodayScreen(
                                metrics = metrics,
                                hasDemoData = snapshot.hasDemoData,
                                noiseDetectionEnabled = snapshot.settings.noiseDetectionEnabled,
                                simpleMode = snapshot.settings.simpleMode,
                                hasDumbbell = snapshot.settings.hasDumbbell,
                                hasJumpRope = snapshot.settings.hasJumpRope,
                                hasTummyTrimmer = snapshot.settings.hasTummyTrimmer,
                                coachGoal = snapshot.settings.coachGoal,
                                showCoachReasons = ui.showCoachReasons,
                                selectedPresetId = ui.selectedPresetId,
                                selectedScale = ui.selectedScale,
                                bodyFront = ui.bodyFront,
                                selectedMuscle = ui.selectedMuscle,
                                showFormulaCard = ui.showFormulaCard,
                                onClearDemo = viewModel::clearDemoData,
                                onToggleSimpleMode = viewModel::toggleSimpleMode,
                                onSelectCoachGoal = viewModel::setCoachGoal,
                                onSelectReadiness = viewModel::setTodayReadiness,
                                onExecuteCoachAction = viewModel::executeCoachAction,
                                onOpenSkipSheet = { viewModel.openSheet(ActiveSheet.SkipWorkout) },
                                onBrowseOtherWorkouts = viewModel::openTrainPresets,
                                onOpenExerciseById = viewModel::openExerciseById,
                                onToggleCoachReasons = viewModel::toggleCoachReasons,
                                onOpenWeightSheet = { viewModel.openSheet(ActiveSheet.WeightEditor()) },
                                onEditTodayWeight = { viewModel.openSheet(ActiveSheet.WeightEditor(metrics.todayWeightLog)) },
                                onOpenMealSheet = { viewModel.openSheet(ActiveSheet.MealEditor()) },
                                onEditMeal = { viewModel.openSheet(ActiveSheet.MealEditor(it)) },
                                onDeleteMeal = viewModel::deleteMeal,
                                onCopyYesterdayMeals = viewModel::copyYesterdayMeals,
                                onAdjustWater = viewModel::adjustWater,
                                onOpenWaistSheet = { viewModel.openSheet(ActiveSheet.WaistEditor(metrics.todayWaistLog)) },
                                onOpenManualWorkout = { viewModel.openSheet(ActiveSheet.ManualWorkout()) },
                                onEditWorkout = { viewModel.openSheet(ActiveSheet.ManualWorkout(it)) },
                                onDeleteWorkout = viewModel::deleteWorkout,
                                onSelectPreset = viewModel::selectPreset,
                                onSelectScale = viewModel::selectScale,
                                onStartPreset = viewModel::openPresetPreview,
                                onBodySide = viewModel::setBodySide,
                                onSelectMuscle = viewModel::selectMuscle,
                                onFilterMuscleExercises = viewModel::jumpToMuscleExercises,
                                onToggleFormulaCard = viewModel::toggleFormulaCard,
                                listState = todayListState,
                                contentPadding = innerPadding
                            )
                            AppTab.TRAIN -> TrainScreen(
                                metrics = metrics,
                                hasDumbbell = snapshot.settings.hasDumbbell,
                                hasJumpRope = snapshot.settings.hasJumpRope,
                                hasTummyTrimmer = snapshot.settings.hasTummyTrimmer,
                                subView = ui.trainSubView,
                                filter = ui.trainFilter,
                                searchQuery = ui.trainSearch,
                                muscleFilter = ui.trainMuscleFilter,
                                onSelectSubView = viewModel::setTrainSubView,
                                onSelectFilter = viewModel::setTrainFilter,
                                onSearchChange = viewModel::setTrainSearch,
                                onClearMuscleFilter = viewModel::clearMuscleFilter,
                                onOpenExercise = { viewModel.openSheet(ActiveSheet.ExerciseDetail(it)) },
                                onStartPreset = { viewModel.openPresetPreview(it, 1.0) },
                                onUpdateSchedule = viewModel::updateScheduleDay,
                                onOpenManualWorkout = { viewModel.openSheet(ActiveSheet.ManualWorkout()) },
                                listState = trainListState,
                                contentPadding = innerPadding
                            )
                            AppTab.HISTORY -> HistoryExportScreen(
                                metrics = metrics,
                                subView = ui.historySubView,
                                rangeDays = ui.historyRangeDays,
                                showSma = ui.showSmaLine,
                                chartSelectedIdx = ui.chartSelectedIdx,
                                sessionFilter = ui.sessionFilter,
                                snapshotRange = ui.snapshotRange,
                                snapshotIncludeNotes = ui.snapshotIncludeNotes,
                                buildSnapshotText = viewModel::buildSnapshotText,
                                onSelectSubView = viewModel::setHistorySubView,
                                onSelectRangeDays = viewModel::setHistoryRangeDays,
                                onToggleSma = viewModel::toggleSmaLine,
                                onSelectChartIdx = viewModel::selectChartPoint,
                                onSelectSessionFilter = viewModel::setSessionFilter,
                                onSelectSnapshotRange = viewModel::setSnapshotRange,
                                onToggleSnapshotNotes = viewModel::toggleSnapshotIncludeNotes,
                                onSnapshotCopied = viewModel::notifyCopied,
                                onOpenWeightSheet = { viewModel.openSheet(ActiveSheet.WeightEditor()) },
                                onEditWeight = { viewModel.openSheet(ActiveSheet.WeightEditor(it)) },
                                onDeleteWeight = viewModel::deleteWeight,
                                onOpenMealSheet = { viewModel.openSheet(ActiveSheet.MealEditor()) },
                                onEditMeal = { viewModel.openSheet(ActiveSheet.MealEditor(it)) },
                                onDeleteMeal = viewModel::deleteMeal,
                                onOpenManualWorkout = { viewModel.openSheet(ActiveSheet.ManualWorkout()) },
                                onEditWorkout = { viewModel.openSheet(ActiveSheet.ManualWorkout(it)) },
                                onDeleteWorkout = viewModel::deleteWorkout,
                                onOpenWaistSheet = { viewModel.openSheet(ActiveSheet.WaistEditor(metrics.todayWaistLog)) },
                                onEditWaist = { viewModel.openSheet(ActiveSheet.WaistEditor(it)) },
                                onDeleteSkipLog = viewModel::deleteSkipLog,
                                onImportGpx = { launchImport("gpx") },
                                onImportTcx = { launchImport("tcx") },
                                onImportJson = { launchImport("json") },
                                onExportCsvWeights = {
                                    launchSaveFile("ritmafit_berat_${metrics.todayKey}.csv", viewModel.buildWeightsCsv(), "text/csv")
                                },
                                onExportCsvWorkouts = {
                                    launchSaveFile("ritmafit_sesi_${metrics.todayKey}.csv", viewModel.buildWorkoutsCsv(), "text/csv")
                                },
                                onExportCsvIntakes = {
                                    launchSaveFile("ritmafit_makan_${metrics.todayKey}.csv", viewModel.buildIntakesCsv(), "text/csv")
                                },
                                onExportCsvSummary = {
                                    launchSaveFile("ritmafit_ringkasan_${metrics.todayKey}.csv", viewModel.buildSummaryCsv(), "text/csv")
                                },
                                onExportLatestGpx = {
                                    val run = viewModel.findLatestGpsRun()
                                    if (run == null) viewModel.notifyMessage("Belum ada sesi lari GPS untuk diekspor.")
                                    else shareViaFileProvider("ritmafit_${run.dateKey}.gpx", GpxTcxCodec.generateGpx(run), "application/gpx+xml")
                                },
                                onExportJsonBackup = {
                                    viewModel.openSheet(ActiveSheet.BackupExport(metrics.profile.id))
                                },
                                onShareWorkoutGpx = { w ->
                                    shareViaFileProvider("ritmafit_${w.dateKey}_${w.id}.gpx", GpxTcxCodec.generateGpx(w), "application/gpx+xml")
                                },
                                onShareWorkoutTcx = { w ->
                                    shareViaFileProvider("ritmafit_${w.dateKey}_${w.id}.tcx", GpxTcxCodec.generateTcx(w), "application/vnd.garmin.tcx+xml")
                                },
                                listState = historyListState,
                                contentPadding = innerPadding
                            )
                        }
                    }

                    // Setup Profil Pertama Kali (HANYA muncul saat pertama kali install sebelum onboardingCompleted)
                    if (!snapshot.settings.onboardingCompleted) {
                        OnboardingOverlay(
                            profile = metrics.profile,
                            currentWeightKg = metrics.latestWeight.weightKg,
                            coachGoal = snapshot.settings.coachGoal,
                            initialHasDumbbell = snapshot.settings.hasDumbbell,
                            initialHasJumpRope = snapshot.settings.hasJumpRope,
                            initialHasTummyTrimmer = snapshot.settings.hasTummyTrimmer,
                            hasDemoData = snapshot.hasDemoData,
                            notifEnabled = snapshot.settings.notifEnabled,
                            isReplayGuide = false,
                            onToggleNotifications = ::handleToggleNotifications,
                            onComplete = viewModel::completeOnboarding,
                            onImportBackup = { launchImport("json") },
                            onSkip = viewModel::skipOnboarding
                        )
                    }

                    // Bottom Sheet native (dirender setelah onboarding agar preview restore dari onboarding selalu tampil di atas)
                    val sheet = ui.activeSheet
                    if (sheet != null) {
                        RitmaFitBottomSheetHost(
                            sheet = sheet,
                            metrics = metrics,
                            snapshot = snapshot,
                            allProfiles = snapshot.profiles,
                            settings = snapshot.settings,
                            onDismiss = { viewModel.openSheet(null) },
                            onSaveWeight = viewModel::saveWeight,
                            onDeleteWeight = viewModel::deleteWeight,
                            onSaveMeal = viewModel::saveMeal,
                            onSaveParsedMeals = viewModel::saveParsedMeals,
                            onDeleteMeal = viewModel::deleteMeal,
                            onSaveFavoriteMeal = viewModel::saveFavoriteMeal,
                            onDeleteFavoriteMeal = viewModel::deleteFavoriteMeal,
                            onSaveWaist = viewModel::saveWaist,
                            onDeleteWaist = viewModel::deleteWaist,
                            onStartExercise = viewModel::startSingleExercise,
                            onLogManualExercise = { ex ->
                                viewModel.openSheet(
                                    ActiveSheet.ManualWorkout(
                                        runOnly = ex.id == "jogging-lari" || ex.id == "brisk-walk",
                                        initialExerciseId = ex.id
                                    )
                                )
                            },
                            onStartCustomSession = viewModel::startCustomSession,
                            onSaveManualWorkout = viewModel::saveManualWorkout,
                            onSaveWorkoutFeedback = viewModel::saveWorkoutFeedback,
                            onDeleteWorkout = viewModel::deleteWorkout,
                            onSaveSkip = viewModel::saveTodaySkip,
                            onClearSkip = viewModel::clearTodaySkip,
                            onSwitchProfile = viewModel::switchProfile,
                            onEditProfile = { viewModel.openSheet(ActiveSheet.ProfileManager(editing = it)) },
                            onNewProfile = { viewModel.openSheet(ActiveSheet.ProfileManager(creatingNew = true)) },
                            onDeleteProfile = viewModel::deleteProfile,
                            onSaveProfile = viewModel::saveProfile,
                            onOpenBackupExport = { pid -> viewModel.openSheet(ActiveSheet.BackupExport(pid)) },
                            onSaveBackupToDevice = { pid ->
                                lifecycleScope.launch {
                                    val (filename, json) = viewModel.buildBackupBundle(pid)
                                    viewModel.openSheet(null)
                                    launchSaveFile(filename, json, "application/json")
                                }
                            },
                            onShareBackupFile = { pid ->
                                lifecycleScope.launch {
                                    val (filename, json) = viewModel.buildBackupBundle(pid)
                                    viewModel.openSheet(null)
                                    shareViaFileProvider(filename, json, "application/json")
                                }
                            },
                            onTriggerImportJson = {
                                viewModel.openSheet(null)
                                launchImport("json")
                            },
                            onSetWeightUnit = viewModel::setWeightUnit,
                            onSetDistanceUnit = viewModel::setDistanceUnit,
                            onUpdateSettings = viewModel::updateSettings,
                            onToggleNotifications = ::handleToggleNotifications,
                            onSendTestNotification = viewModel::sendTestNotification,
                            onSaveWeeklyGoals = viewModel::saveWeeklyGoals,
                            onResetTdee = viewModel::resetBaselineTdee,
                            onClearDemo = viewModel::clearDemoData,
                            onConfirmImportActivity = viewModel::confirmImportActivity,
                            onConfirmRestoreJson = viewModel::confirmRestoreJson
                        )
                    }

                    // Full-screen Guided Session Player (isolated state collection so 1s ticks don't recompose main UI)
                    GuidedPlayerHost(
                        viewModel = viewModel,
                        soundEnabled = snapshot.settings.soundEnabled
                    )

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 72.dp, start = 12.dp, end = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GuidedPlayerHost(
    viewModel: MainViewModel,
    soundEnabled: Boolean
) {
    val player by viewModel.playerState.collectAsStateWithLifecycle()
    if (player != null) {
        GuidedPlayerOverlay(
            player = player!!,
            soundEnabled = soundEnabled,
            onTogglePause = viewModel::togglePlayerPause,
            onPrev = { viewModel.advanceSegment(-1) },
            onNext = { viewModel.advanceSegment(1) },
            onToggleSound = { viewModel.updateSettings { it.copy(soundEnabled = !it.soundEnabled) } },
            onFinish = { viewModel.finishPlayer(discard = false) },
            onClose = viewModel::closePlayerWithGuard
        )
    }
}

@Composable
private fun RitmaTopBar(
    profileName: String,
    onOpenGuide: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RfColors.BgRoot)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher),
            contentDescription = "RitmaFit",
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.width(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(RfColors.CardDark)
                    .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenProfiles)
                    .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
            ) {
                AvatarCircle(UnitFormatter.initialsOf(profileName), 28.dp)
                Spacer(Modifier.width(7.dp))
                Text(
                    profileName,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = RfColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 115.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(RfColors.CardDark)
                    .border(1.dp, RfColors.BorderSubtle, CircleShape)
                    .clickable(onClick = onOpenGuide)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = "Bantuan & Panduan Aplikasi",
                    tint = RfColors.VioletText,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(RfColors.CardDark)
                    .border(1.dp, RfColors.BorderSubtle, CircleShape)
                    .clickable(onClick = onOpenSettings)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan", tint = RfColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun RitmaBottomBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RfColors.BgRoot)
            .border(1.dp, RfColors.BorderSubtle)
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val icon = when (tab) {
                AppTab.TODAY -> Icons.Rounded.Home
                AppTab.TRAIN -> Icons.Rounded.FitnessCenter
                AppTab.HISTORY -> Icons.AutoMirrored.Rounded.TrendingUp
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) RfColors.OrangeSoft else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 6.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = tab.label,
                    tint = if (selected) RfColors.OrangeBright else RfColors.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) RfColors.OrangeBright else RfColors.TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}
