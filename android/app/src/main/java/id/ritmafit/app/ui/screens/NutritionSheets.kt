package id.ritmafit.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ritmafit.app.engine.MealTextParser
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.MealType
import id.ritmafit.app.model.SavedMealTemplate
import id.ritmafit.app.model.WaistLog
import id.ritmafit.app.ui.DashboardMetrics
import id.ritmafit.app.ui.theme.EyebrowText
import id.ritmafit.app.ui.theme.PrimaryOrangeButton
import id.ritmafit.app.ui.theme.RfChip
import id.ritmafit.app.ui.theme.RfColors
import id.ritmafit.app.ui.theme.SecondaryDarkButton
import id.ritmafit.app.ui.theme.tabularStyle
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pemilih tanggal praktis: 1 ketuk "Hari Ini", "Kemarin", atau buka Kalender Android.
 */
@Composable
fun DateQuickPickerRow(
    dateKey: String,
    todayKey: String,
    onDateChange: (String) -> Unit,
    label: String = "Tanggal"
) {
    val context = LocalContext.current
    val yesterdayKey = remember(todayKey) { UnitFormatter.addDays(todayKey, -1) }
    val isToday = dateKey == todayKey
    val isYesterday = dateKey == yesterdayKey

    fun openCalendar() {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance()
        val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, py, pm, pd ->
            onDateChange(String.format(Locale.US, "%04d-%02d-%02d", py, pm + 1, pd))
        }, y, m, d).show()
    }

    Column(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = RfColors.TextSecondary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RfChip(
                label = "Hari Ini",
                selected = isToday,
                accentPurple = true,
                onClick = { onDateChange(todayKey) }
            )
            RfChip(
                label = "Kemarin",
                selected = isYesterday,
                accentPurple = true,
                onClick = { onDateChange(yesterdayKey) }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (!isToday && !isYesterday) RfColors.OrangeSoft else Color(0x0DFFFFFF))
                    .border(
                        1.dp,
                        if (!isToday && !isYesterday) Color(0x88FF6A1A) else RfColors.BorderSubtle,
                        RoundedCornerShape(999.dp)
                    )
                    .clickable(onClick = ::openCalendar)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Icon(
                    Icons.Rounded.CalendarToday,
                    contentDescription = "Pilih tanggal",
                    tint = if (!isToday && !isYesterday) RfColors.OrangeBright else RfColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = UnitFormatter.formatShortDateId(dateKey),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (!isToday && !isYesterday) RfColors.OrangeBright else RfColors.TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealEditorSheetContent(
    existing: IntakeLog?,
    defaultMealType: MealType?,
    metrics: DashboardMetrics,
    favoriteMeals: List<SavedMealTemplate>,
    onSaveSingle: (IntakeLog?, MealType, String, Int, Double?, String) -> Unit,
    onSaveBatch: (List<MealTextParser.ParsedMealItem>, MealType, String) -> Unit,
    onDelete: (IntakeLog) -> Unit,
    onSaveFavorite: (String, Int, Double?) -> Unit,
    onDeleteFavorite: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val initialMealType = existing?.mealType
        ?: defaultMealType
        ?: MealTextParser.suggestMealTypeByHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    val initialDateKey = existing?.dateKey ?: metrics.todayKey
    val initialAutoLog = remember(existing?.id) {
        existing ?: metrics.intakeLogs
            .filter { it.dateKey == initialDateKey && it.mealType == initialMealType }
            .sortedBy { it.timestampIso }
            .lastOrNull()
    }

    var mealType by remember(existing?.id) { mutableStateOf(initialMealType) }
    var dateKey by remember(existing?.id) { mutableStateOf(initialDateKey) }
    var activeLog by remember(existing?.id) { mutableStateOf(initialAutoLog) }
    var label by remember(existing?.id) { mutableStateOf(initialAutoLog?.label.orEmpty()) }
    var kcalText by remember(existing?.id) { mutableStateOf(initialAutoLog?.kcal?.toString().orEmpty()) }
    var proteinText by remember(existing?.id) {
        mutableStateOf(initialAutoLog?.proteinG?.let { String.format(Locale.US, "%.0f", it) }.orEmpty())
    }
    var pasteText by remember(existing?.id) { mutableStateOf("") }
    var parsedPreview by remember(existing?.id) { mutableStateOf<List<MealTextParser.ParsedMealItem>>(emptyList()) }
    var saveAsFavorite by remember(existing?.id) { mutableStateOf(false) }

    val filledTypesForDate = remember(metrics.intakeLogs, dateKey) {
        metrics.intakeLogs.asSequence()
            .filter { it.dateKey == dateKey }
            .map { it.mealType }
            .toSet()
    }
    val slotLogs = remember(metrics.intakeLogs, dateKey, mealType) {
        metrics.intakeLogs
            .filter { it.dateKey == dateKey && it.mealType == mealType }
            .sortedBy { it.timestampIso }
    }
    val yesterdayKey = remember(metrics.todayKey) { UnitFormatter.addDays(metrics.todayKey, -1) }
    val dateLabelShort = when (dateKey) {
        metrics.todayKey -> "Hari Ini"
        yesterdayKey -> "Kemarin"
        else -> UnitFormatter.formatShortDateId(dateKey)
    }

    fun applyLogToForm(target: IntakeLog?) {
        activeLog = target
        pasteText = ""
        parsedPreview = emptyList()
        saveAsFavorite = false
        if (target != null) {
            label = target.label
            kcalText = target.kcal.toString()
            proteinText = target.proteinG?.let { String.format(Locale.US, "%.0f", it) }.orEmpty()
        } else {
            label = ""
            kcalText = ""
            proteinText = ""
        }
    }

    fun switchSlot(nextDate: String, nextType: MealType) {
        dateKey = nextDate
        mealType = nextType
        if (existing != null && activeLog?.id == existing.id) {
            // Pengguna sedang mengedit log tertentu secara eksplisit (boleh memindah tanggal/waktu makan tanpa menghapus ketikan)
            return
        }
        val latestInSlot = metrics.intakeLogs
            .filter { it.dateKey == nextDate && it.mealType == nextType }
            .sortedBy { it.timestampIso }
            .lastOrNull()
        applyLogToForm(latestInSlot)
    }

    val editing = activeLog

    Text(
        text = if (editing != null) "Edit Catatan ${mealType.labelId}" else "Catat Kalori Makan",
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(10.dp))

    // Pemilih Waktu Makan (dengan titik hijau bila sudah terisi pada tanggal terpilih)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            MealType.BREAKFAST to "Sarapan",
            MealType.LUNCH to "Siang",
            MealType.DINNER to "Malam",
            MealType.SNACK to "Camilan"
        ).forEach { (mt, shortLabel) ->
            val selected = mealType == mt
            val hasData = filledTypesForDate.contains(mt)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minHeight = 42.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) RfColors.PurpleSoft else Color(0x0DFFFFFF))
                    .border(
                        1.dp,
                        when {
                            selected -> Color(0x887C5CFF)
                            hasData -> RfColors.Good.copy(alpha = 0.45f)
                            else -> RfColors.BorderSubtle
                        },
                        RoundedCornerShape(999.dp)
                    )
                    .clickable { switchSlot(dateKey, mt) }
                    .padding(horizontal = 4.dp, vertical = 7.dp)
            ) {
                if (hasData) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(RfColors.Good)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = shortLabel,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) Color(0xFFC4B5FD) else RfColors.TextSecondary,
                    maxLines = 1
                )
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    DateQuickPickerRow(
        dateKey = dateKey,
        todayKey = metrics.todayKey,
        onDateChange = { switchSlot(it, mealType) }
    )

    // Riwayat yang sudah terisi pada slot (Tanggal + Waktu Makan) terpilih
    if (slotLogs.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        val slotTotalKcal = slotLogs.sumOf { it.kcal }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x1434D399))
                .border(1.dp, Color(0x3D34D399), RoundedCornerShape(14.dp))
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Sudah diisi • ${mealType.labelId} ($dateLabelShort)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RfColors.Good
                    )
                    Text(
                        text = "${slotLogs.size} catatan • Total $slotTotalKcal kkal",
                        fontSize = 11.sp,
                        color = RfColors.TextSecondary
                    )
                }
                val isAddingNew = editing == null
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isAddingNew) RfColors.OrangeSoft else Color(0x18FFFFFF))
                        .border(
                            1.dp,
                            if (isAddingNew) Color(0x88FF6A1A) else RfColors.BorderSubtle,
                            RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            if (isAddingNew) {
                                applyLogToForm(slotLogs.lastOrNull())
                            } else {
                                applyLogToForm(null)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isAddingNew) "Lihat Riwayat" else "+ Tambah Menu",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAddingNew) RfColors.OrangeBright else RfColors.TextPrimary
                    )
                }
            }

            slotLogs.forEach { item ->
                val isSelected = editing?.id == item.id
                val itemTitle = item.label.ifBlank { item.mealType.labelId }
                val proteinTxt = item.proteinG?.let { " • ${it.roundToInt()}g protein" }.orEmpty()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) Color(0x22FF6A1A) else Color(0x440B0D14))
                        .border(
                            1.dp,
                            if (isSelected) Color(0x88FF6A1A) else Color(0x1EFFFFFF),
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { applyLogToForm(item) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = itemTitle,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RfColors.TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "${item.kcal} kkal$proteinTxt",
                            fontSize = 11.sp,
                            color = if (isSelected) RfColors.OrangeBright else RfColors.TextSecondary
                        )
                    }
                    Text(
                        text = if (isSelected) "Sedang diedit" else "Ketuk edit",
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) RfColors.OrangeBright else RfColors.TextMuted
                    )
                }
            }
        }
    }

    // 1. Tempel Ringkasan Kalori (paling praktis untuk input baru / tambah menu)
    if (editing == null) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            EyebrowText("Tempel Ringkasan Kalori")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .background(RfColors.PurpleSoft)
                    .clickable {
                        val clip = clipboard.getText()?.text.orEmpty()
                        if (clip.isNotBlank()) {
                            pasteText = clip
                            val res = MealTextParser.parse(clip)
                            parsedPreview = res
                            if (res.size == 1) {
                                label = res.first().label.ifBlank { label }
                                kcalText = res.first().kcal.toString()
                                res.first().proteinG?.let { proteinText = it.roundToInt().toString() }
                            }
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.ContentPaste, null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tempel", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFC4B5FD))
            }
        }
        Spacer(Modifier.height(5.dp))
        OutlinedTextField(
            value = pasteText,
            onValueChange = {
                pasteText = it
                val res = MealTextParser.parse(it)
                parsedPreview = res
                if (res.size == 1) {
                    if (res.first().label.isNotBlank()) label = res.first().label
                    kcalText = res.first().kcal.toString()
                    res.first().proteinG?.let { p -> proteinText = p.roundToInt().toString() }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Tempel hasil hitung kalori (mis. Nasi 200 kkal, Ayam 250 kkal)", color = RfColors.TextMuted, fontSize = 12.sp) },
            maxLines = 4,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RfColors.Purple,
                unfocusedBorderColor = RfColors.BorderSubtle,
                focusedContainerColor = Color(0xFF0E1017),
                unfocusedContainerColor = Color(0xFF0E1017),
                focusedTextColor = RfColors.TextPrimary,
                unfocusedTextColor = RfColors.TextPrimary
            )
        )
        if (parsedPreview.size >= 2) {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x147C5CFF))
                    .border(1.dp, Color(0x3D7C5CFF), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Terdeteksi ${parsedPreview.size} item • Total ${parsedPreview.sumOf { it.kcal }} kkal",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFC4B5FD)
                )
                parsedPreview.forEach { item ->
                    val pTxt = item.proteinG?.let { " • ${it.roundToInt()}g P" }.orEmpty()
                    Text(
                        "• ${item.label.ifBlank { "Menu" }} — ${item.kcal} kkal$pTxt",
                        fontSize = 12.sp,
                        color = RfColors.TextPrimary
                    )
                }
                Spacer(Modifier.height(4.dp))
                PrimaryOrangeButton(
                    text = "Simpan Semua (${parsedPreview.size} Item)",
                    onClick = { onSaveBatch(parsedPreview, mealType, dateKey) }
                )
            }
        }
    }

    // 2. Template Favorit buatan pengguna sendiri (hanya tampil saat menambah catatan baru)
    if (editing == null && favoriteMeals.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Star, null, tint = RfColors.OrangeBright, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            EyebrowText("Template Favoritku")
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            favoriteMeals.forEach { fav ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(RfColors.OrangeSoft)
                        .border(1.dp, Color(0x55FF6A1A), RoundedCornerShape(999.dp))
                        .clickable {
                            label = fav.label
                            kcalText = fav.kcal.toString()
                            proteinText = fav.proteinG?.roundToInt()?.toString().orEmpty()
                        }
                        .padding(start = 11.dp, end = 4.dp, top = 5.dp, bottom = 5.dp)
                ) {
                    Text(
                        "${fav.label} (${fav.kcal})",
                        fontSize = 11.8.sp,
                        fontWeight = FontWeight.Medium,
                        color = RfColors.OrangeBright
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable { onDeleteFavorite(fav.id) }
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Hapus favorit ${fav.label}",
                            tint = RfColors.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }

    // 3. Input Bebas (otomatis terisi riwayat bila slot sudah pernah dicatat)
    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        EyebrowText(if (editing != null) "Ubah Isian Tercatat" else "Input Cepat Kalori")
        Text(
            text = if (editing != null) "Terisi dari riwayat" else "Cukup isi kalori saja boleh!",
            fontSize = 10.5.sp,
            color = if (editing != null) RfColors.OrangeBright else RfColors.Good
        )
    }
    Spacer(Modifier.height(5.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1.2f)) {
            Text("Kalori (kkal)", fontSize = 12.sp, color = RfColors.TextSecondary)
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = kcalText,
                onValueChange = { kcalText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text("mis. 450", color = RfColors.TextMuted) },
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
        Column(Modifier.weight(0.9f)) {
            Text("Protein (g, ops.)", fontSize = 12.sp, color = RfColors.TextSecondary)
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = proteinText,
                onValueChange = { proteinText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                placeholder = { Text("opsional", color = RfColors.TextMuted) },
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
    Spacer(Modifier.height(8.dp))
    Column(Modifier.fillMaxWidth()) {
        Text("Nama / catatan makan (opsional)", fontSize = 12.sp, color = RfColors.TextSecondary)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Boleh dikosongkan jika hanya lapor kalori", color = RfColors.TextMuted, fontSize = 12.5.sp) },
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

    if (editing == null && label.isNotBlank() && (kcalText.trim().toIntOrNull() ?: 0) > 0) {
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (saveAsFavorite) RfColors.PurpleSoft else Color(0x0AFFFFFF))
                .border(1.dp, if (saveAsFavorite) Color(0x707C5CFF) else RfColors.BorderSubtle, RoundedCornerShape(12.dp))
                .clickable { saveAsFavorite = !saveAsFavorite }
                .padding(horizontal = 11.dp, vertical = 8.dp)
        ) {
            Icon(
                Icons.Rounded.BookmarkAdd,
                contentDescription = null,
                tint = if (saveAsFavorite) Color(0xFFC4B5FD) else RfColors.TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                if (saveAsFavorite) "✓ Akan disimpan ke Template Favoritku" else "Simpan jadi Template Favoritku (opsional)",
                fontSize = 12.sp,
                fontWeight = if (saveAsFavorite) FontWeight.SemiBold else FontWeight.Normal,
                color = if (saveAsFavorite) Color(0xFFC4B5FD) else RfColors.TextSecondary
            )
        }
    }

    Spacer(Modifier.height(14.dp))
    if (editing != null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            SecondaryDarkButton(
                text = "Hapus",
                onClick = { onDelete(editing) },
                modifier = Modifier.weight(0.48f),
                isDanger = true
            )
            PrimaryOrangeButton(
                text = "Simpan Perubahan",
                onClick = {
                    val kcal = kcalText.trim().toIntOrNull() ?: 0
                    val p = UnitFormatter.parseDoubleSafe(proteinText).takeIf { it.isFinite() && it > 0 }
                    onSaveSingle(editing, mealType, label, kcal, p, dateKey)
                },
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        PrimaryOrangeButton(
            text = "Simpan Catatan Makan",
            onClick = {
                val kcal = kcalText.trim().toIntOrNull() ?: 0
                val p = UnitFormatter.parseDoubleSafe(proteinText).takeIf { it.isFinite() && it > 0 }
                if (saveAsFavorite && label.isNotBlank() && kcal > 0) {
                    onSaveFavorite(label, kcal, p)
                }
                onSaveSingle(null, mealType, label, kcal, p, dateKey)
            }
        )
    }
}

@Composable
fun WaistEditorSheetContent(
    existing: WaistLog?,
    metrics: DashboardMetrics,
    onSave: (WaistLog?, Double, String, String) -> Unit,
    onDelete: (WaistLog) -> Unit
) {
    val startVal = existing?.waistCm ?: metrics.latestWaist?.waistCm ?: 85.0
    var draftCm by remember(existing?.id) { mutableStateOf(startVal) }
    var textVal by remember(existing?.id) { mutableStateOf(String.format(Locale.US, "%.1f", startVal)) }
    var dateKey by remember(existing?.id) { mutableStateOf(existing?.dateKey ?: metrics.todayKey) }
    var note by remember(existing?.id) { mutableStateOf(existing?.note.orEmpty()) }

    fun nudge(delta: Double) {
        val cur = UnitFormatter.parseDoubleSafe(textVal, draftCm)
        val next = (cur + delta).coerceIn(40.0, 200.0)
        draftCm = (next * 10.0).roundToInt() / 10.0
        textVal = String.format(Locale.US, "%.1f", draftCm)
    }

    Text(if (existing != null) "Edit Lingkar Pinggang" else "Catat Lingkar Pinggang", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    Text("Ukur seminggu sekali pagi sebelum makan untuk melacak progres saat berat terlihat stagnan.", fontSize = 12.sp, color = RfColors.TextSecondary)
    Spacer(Modifier.height(12.dp))

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x88080A0F))
            .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(textVal, style = tabularStyle(38f, FontWeight.Light, RfColors.TextPrimary))
            Spacer(Modifier.width(6.dp))
            Text("CM", color = RfColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf(-0.5 to "−0.5", -0.1 to "−0.1", 0.1 to "+0.1", 0.5 to "+0.5").forEach { (d, lbl) ->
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
    DateQuickPickerRow(
        dateKey = dateKey,
        todayKey = metrics.todayKey,
        onDateChange = { dateKey = it }
    )
    Spacer(Modifier.height(8.dp))
    Column(Modifier.fillMaxWidth()) {
        Text("Catatan (opsional)", fontSize = 12.sp, color = RfColors.TextSecondary)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("mis. bangun pagi sebelum sarapan", color = RfColors.TextMuted, fontSize = 12.5.sp) },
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
    Spacer(Modifier.height(14.dp))
    PrimaryOrangeButton(
        text = "Simpan Lingkar Pinggang",
        onClick = { onSave(existing, UnitFormatter.parseDoubleSafe(textVal, draftCm), dateKey, note) }
    )

    if (metrics.waistLogs.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        EyebrowText("Riwayat Pinggang")
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            metrics.waistLogs.take(5).forEach { w ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x09FFFFFF))
                        .border(1.dp, RfColors.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(start = 11.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${String.format(Locale.US, "%.1f", w.waistCm)} cm", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text(UnitFormatter.formatShortDateId(w.dateKey) + if (w.note.isNotBlank()) " • ${w.note}" else "", fontSize = 11.sp, color = RfColors.TextMuted)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { onDelete(w) }
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus",
                            tint = RfColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
