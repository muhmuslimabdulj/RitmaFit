package id.ritmafit.app.engine

import id.ritmafit.app.model.DistanceUnit
import id.ritmafit.app.model.WeightUnit
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

object UnitFormatter {
    const val KG_TO_LB = 2.2046226218
    const val KM_TO_MI = 0.6213711922

    private val MONTHS_ID = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    val DAY_NAMES_ID = listOf(
        "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"
    )

    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

    fun fromKg(kg: Double, unit: WeightUnit): Double =
        if (!kg.isFinite()) 0.0 else if (unit == WeightUnit.LB) kg * KG_TO_LB else kg

    fun toKg(value: Double, unit: WeightUnit): Double =
        if (!value.isFinite()) 0.0 else if (unit == WeightUnit.LB) value / KG_TO_LB else value

    fun fromKm(km: Double, unit: DistanceUnit): Double =
        if (!km.isFinite()) 0.0 else if (unit == DistanceUnit.MI) km * KM_TO_MI else km

    fun toKm(value: Double, unit: DistanceUnit): Double =
        if (!value.isFinite()) 0.0 else if (unit == DistanceUnit.MI) value / KM_TO_MI else value

    fun formatWeightValue(kg: Double, unit: WeightUnit, decimals: Int = 2): String {
        if (!kg.isFinite()) return "—"
        return String.format(Locale.US, "%.${decimals}f", fromKg(kg, unit))
    }

    fun formatWeight(kg: Double, unit: WeightUnit, decimals: Int = 2): String {
        if (!kg.isFinite()) return "—"
        return "${formatWeightValue(kg, unit, decimals)} ${unit.label}"
    }

    fun formatSignedWeight(deltaKg: Double, unit: WeightUnit, decimals: Int = 2): String {
        if (!deltaKg.isFinite()) return "—"
        val v = fromKg(deltaKg, unit)
        val rounded = if (abs(v) < 0.005) 0.0 else v
        val sign = when {
            rounded > 0 -> "+"
            rounded < 0 -> "−"
            else -> ""
        }
        return "$sign${String.format(Locale.US, "%.${decimals}f", abs(rounded))} ${unit.label}"
    }

    fun formatDistance(km: Double, unit: DistanceUnit, decimals: Int = 2): String {
        if (!km.isFinite()) return "—"
        return "${String.format(Locale.US, "%.${decimals}f", fromKm(km, unit))} ${unit.label}"
    }

    fun formatPace(durationSec: Int, distanceKm: Double, unit: DistanceUnit): String {
        if (durationSec <= 0 || !distanceKm.isFinite() || distanceKm <= 0.01) return "—"
        val dist = fromKm(distanceKm, unit)
        val secPerUnit = durationSec.toDouble() / dist
        var mins = floor(secPerUnit / 60.0).toInt()
        var secs = (secPerUnit % 60.0).roundToInt()
        if (secs == 60) {
            mins += 1
            secs = 0
        }
        return "$mins:${secs.toString().padStart(2, '0')} /${unit.label}"
    }

    fun formatPaceCompact(durationSec: Int, distanceKm: Double, unit: DistanceUnit): String {
        if (durationSec <= 0 || !distanceKm.isFinite() || distanceKm <= 0.01) return "-"
        val dist = fromKm(distanceKm, unit)
        val secPerUnit = durationSec.toDouble() / dist
        var mins = floor(secPerUnit / 60.0).toInt()
        var secs = (secPerUnit % 60.0).roundToInt()
        if (secs == 60) {
            mins += 1
            secs = 0
        }
        return "$mins:${secs.toString().padStart(2, '0')}/${unit.label}"
    }

    fun formatDuration(totalSec: Int): String {
        if (totalSec <= 0) return "0 dtk"
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return when {
            h > 0 -> "${h}j ${m}m"
            m > 0 && s > 0 -> "${m}m ${s}d"
            m > 0 -> "${m} mnt"
            else -> "${s} dtk"
        }
    }

    fun formatRunDurationCompact(totalSec: Int): String {
        val sec = totalSec.coerceAtLeast(0)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) {
            "${h}h${m.toString().padStart(2, '0')}m${s.toString().padStart(2, '0')}s"
        } else {
            "${m}m${s.toString().padStart(2, '0')}s"
        }
    }

    fun formatClock(totalSec: Int): String {
        val sec = totalSec.coerceAtLeast(0)
        val m = sec / 60
        val s = sec % 60
        return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    }

    fun formatIntId(num: Int): String = String.format(Locale("id", "ID"), "%,d", num)

    fun todayDateKey(): String = LocalDate.now().toString()

    fun nowIso(): String = Instant.now().toString()

    fun toLocalDateKey(iso: String?): String {
        if (iso.isNullOrBlank()) return todayDateKey()
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(iso)) return iso
        return runCatching {
            Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        }.getOrElse { todayDateKey() }
    }

    fun toLocalTimeStr(iso: String?): String {
        if (iso.isNullOrBlank()) return LocalTime.now().format(TIME_FMT)
        return runCatching {
            Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalTime().format(TIME_FMT)
        }.getOrElse { LocalTime.now().format(TIME_FMT) }
    }

    fun combineLocalDateTimeIso(dateKey: String, timeStr: String = "07:00"): String {
        val date = runCatching { LocalDate.parse(dateKey) }.getOrElse { LocalDate.now() }
        val time = runCatching { LocalTime.parse(timeStr.take(5)) }.getOrElse { LocalTime.of(7, 0) }
        return LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant().toString()
    }

    fun addDays(dateKey: String, deltaDays: Long): String {
        val date = runCatching { LocalDate.parse(dateKey) }.getOrElse { LocalDate.now() }
        return date.plusDays(deltaDays).toString()
    }

    fun daysBetween(startKey: String, endKey: String): Int {
        val start = runCatching { LocalDate.parse(startKey) }.getOrNull() ?: return 0
        val end = runCatching { LocalDate.parse(endKey) }.getOrNull() ?: return 0
        return ChronoUnit.DAYS.between(start, end).toInt()
    }

    fun formatShortDateId(dateKey: String): String {
        val d = runCatching { LocalDate.parse(dateKey) }.getOrNull() ?: return dateKey
        return "${d.dayOfMonth} ${MONTHS_ID.getOrElse(d.monthValue - 1) { "" }}"
    }

    fun weekdayIndexMon0(dateKey: String): Int {
        val d = runCatching { LocalDate.parse(dateKey) }.getOrElse { LocalDate.now() }
        return d.dayOfWeek.value - 1 // 0 = Senin .. 6 = Minggu
    }

    fun parseDoubleSafe(raw: String, fallback: Double = Double.NaN): Double {
        val cleaned = raw.trim().replace(',', '.')
        if (cleaned.isEmpty()) return fallback
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() } ?: fallback
    }

    fun createId(prefix: String = "rf"): String {
        val short = UUID.randomUUID().toString().replace("-", "").take(10)
        return "${prefix}_$short"
    }

    fun initialsOf(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "RF"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }
}
