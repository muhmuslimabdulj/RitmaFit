package id.ritmafit.app.engine

import id.ritmafit.app.model.BackupPayload
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.TrackPoint
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSession
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Parser & Generator GPX 1.1, TCX v2, CSV (RFC 4180 + BOM), dan Backup JSON (kotlinx.serialization).
 * Murni Kotlin (tanpa android.org.json / xmlpull) sehingga 100% bisa diuji di JVM unit test.
 */
object GpxTcxCodec {
    private const val EARTH_RADIUS_M = 6371000.0

    val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    sealed class ParseResult {
        data class Success(val format: String, val session: WorkoutSession, val durationEstimated: Boolean) : ParseResult()
        data class Error(val code: String, val message: String) : ParseResult()
    }

    fun haversineDistanceM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = (lat2 - lat1) * PI / 180.0
        val dLon = (lon2 - lon1) * PI / 180.0
        val rLat1 = lat1 * PI / 180.0
        val rLat2 = lat2 * PI / 180.0
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(max(0.0, 1.0 - a)))
        return EARTH_RADIUS_M * c
    }

    private fun escapeXml(str: String): String = str
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun decodeXml(str: String): String = str
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")

    private fun extractTag(block: String, tagName: String): String? {
        val regex = Regex("<$tagName(?:\\s[^>]*)?>([\\s\\S]*?)</$tagName>", RegexOption.IGNORE_CASE)
        return regex.find(block)?.groupValues?.getOrNull(1)?.trim()?.let(::decodeXml)
    }

    private fun extractAttr(attrText: String, attrName: String): String? {
        val regex = Regex("""$attrName\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        return regex.find(attrText)?.groupValues?.getOrNull(1)?.trim()
    }

    fun downsamplePoints(points: List<TrackPoint>, maxPoints: Int = 250): List<TrackPoint> {
        if (points.size <= maxPoints || maxPoints < 2) return points
        val out = ArrayList<TrackPoint>(maxPoints)
        val step = (points.size - 1).toDouble() / (maxPoints - 1)
        for (i in 0 until maxPoints) {
            out.add(points[(i * step).roundToInt().coerceIn(0, points.lastIndex)])
        }
        return out
    }

    private data class TrackSummary(
        val distanceKm: Double,
        val durationSec: Int,
        val durationEstimated: Boolean,
        val elevationGainM: Int,
        val elevationLossM: Int,
        val avgSpeedKmh: Double,
        val kcal: Int,
        val avgMet: Double,
        val startTimeIso: String?,
        val storedPoints: List<TrackPoint>
    )

    private fun summarizePoints(points: List<TrackPoint>, weightKg: Double, fallbackDurSec: Int = 0): TrackSummary {
        var distanceM = 0.0
        var gainM = 0.0
        var lossM = 0.0
        var firstMs: Long? = null
        var lastMs: Long? = null

        for (i in points.indices) {
            val pt = points[i]
            val tMs = pt.timeIso?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            if (tMs != null) {
                if (firstMs == null || tMs < firstMs) firstMs = tMs
                if (lastMs == null || tMs > lastMs) lastMs = tMs
            }
            if (i > 0) {
                val prev = points[i - 1]
                val seg = haversineDistanceM(prev.lat, prev.lon, pt.lat, pt.lon)
                if (seg.isFinite() && seg >= 0.0 && seg < 5000.0) {
                    distanceM += seg
                }
                if (prev.ele != null && pt.ele != null) {
                    val dEle = pt.ele - prev.ele
                    if (dEle >= 0.8) gainM += dEle
                    else if (dEle <= -0.8) lossM += abs(dEle)
                }
            }
        }

        val distanceKm = ((distanceM / 1000.0) * 1000.0).roundToInt() / 1000.0
        val rawDur = if (firstMs != null && lastMs != null && lastMs > firstMs) {
            ((lastMs - firstMs) / 1000.0).roundToInt()
        } else fallbackDurSec

        val durEstimated = rawDur <= 0 && distanceKm > 0.0
        val durationSec = if (rawDur > 0) rawDur else if (distanceKm > 0.0) (distanceKm * 390.0).roundToInt() else 0
        val avgSpeed = if (durationSec > 0) ((distanceKm / (durationSec / 3600.0)) * 100.0).roundToInt() / 100.0 else 0.0
        val cal = MetEngine.estimateRunCalories(distanceKm, durationSec, weightKg, gainM.roundToInt())

        val stored = downsamplePoints(points, 250).map { p ->
            TrackPoint(
                lat = ((p.lat * 1_000_000.0).roundToInt() / 1_000_000.0),
                lon = ((p.lon * 1_000_000.0).roundToInt() / 1_000_000.0),
                ele = p.ele?.let { (it * 10.0).roundToInt() / 10.0 },
                timeIso = p.timeIso
            )
        }

        return TrackSummary(
            distanceKm = distanceKm,
            durationSec = durationSec,
            durationEstimated = durEstimated,
            elevationGainM = gainM.roundToInt(),
            elevationLossM = lossM.roundToInt(),
            avgSpeedKmh = avgSpeed,
            kcal = cal.kcal,
            avgMet = cal.metUsed,
            startTimeIso = firstMs?.let { Instant.ofEpochMilli(it).toString() },
            storedPoints = stored
        )
    }

    fun parseGpx(xmlString: String, weightKg: Double = 70.0, profileId: String = ""): ParseResult {
        val raw = xmlString.trim()
        if (raw.isEmpty()) return ParseResult.Error("empty", "File GPX kosong.")
        if (!raw.contains("<gpx", ignoreCase = true) &&
            !raw.contains("<trkpt", ignoreCase = true) &&
            !raw.contains("<rtept", ignoreCase = true)
        ) {
            return ParseResult.Error("invalid_format", "Format file bukan GPX yang valid (<gpx>/<trkpt> tidak ditemukan).")
        }
        if (raw.contains("<!ENTITY", ignoreCase = true) ||
            (raw.contains("<trkpt", ignoreCase = true) && !raw.contains("lat=", ignoreCase = true))
        ) {
            return ParseResult.Error("corrupt_xml", "Struktur XML GPX korup atau koordinat tidak lengkap.")
        }

        val name = extractTag(raw, "name") ?: "Lari / Jalan GPX"
        val typeTag = extractTag(raw, "type")?.lowercase(Locale.ROOT).orEmpty()

        val ptRegex = Regex("""<(trkpt|rtept)\b([^>]*?)(?:/>|>([\s\S]*?)</\1>)""", RegexOption.IGNORE_CASE)
        val pts = mutableListOf<TrackPoint>()
        for (m in ptRegex.findAll(raw)) {
            val attrs = m.groupValues[2]
            val body = m.groupValues.getOrElse(3) { "" }
            val lat = extractAttr(attrs, "lat")?.toDoubleOrNull() ?: continue
            val lon = extractAttr(attrs, "lon")?.toDoubleOrNull() ?: continue
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue

            val ele = extractTag(body, "ele")?.toDoubleOrNull()
            val timeStr = extractTag(body, "time")
            val validTime = timeStr?.let { runCatching { Instant.parse(it).toString() }.getOrNull() }
            pts.add(TrackPoint(lat, lon, ele, validTime))
        }

        if (pts.isEmpty()) {
            return ParseResult.Error("no_points", "Tidak ditemukan titik koordinat GPS valid di file GPX.")
        }

        val s = summarizePoints(pts, weightKg)
        val startIso = s.startTimeIso ?: UnitFormatter.nowIso()
        val isWalk = typeTag.contains("walk") || typeTag.contains("jalan") || (s.avgSpeedKmh > 0.0 && s.avgSpeedKmh < 6.4)

        val session = WorkoutSession(
            id = UnitFormatter.createId("imp"),
            profileId = profileId,
            dateKey = UnitFormatter.toLocalDateKey(startIso),
            timestampIso = startIso,
            title = name,
            type = "run",
            category = "kardio",
            exerciseId = if (isWalk) "brisk-walk" else "jogging-lari",
            durationSec = s.durationSec,
            distanceKm = s.distanceKm,
            elevationGainM = s.elevationGainM,
            elevationLossM = s.elevationLossM,
            kcal = s.kcal,
            avgMet = s.avgMet,
            weightKgUsed = weightKg,
            rpe = 7,
            trackpoints = s.storedPoints,
            notes = "Impor GPX (${pts.size} titik${if (s.durationEstimated) ", durasi estimasi" else ""})",
            source = "import_gpx"
        )
        return ParseResult.Success("gpx", session, s.durationEstimated)
    }

    fun parseTcx(xmlString: String, weightKg: Double = 70.0, profileId: String = ""): ParseResult {
        val raw = xmlString.trim()
        if (raw.isEmpty()) return ParseResult.Error("empty", "File TCX kosong.")
        if (!raw.contains("<TrainingCenterDatabase", ignoreCase = true) &&
            !raw.contains("<Trackpoint", ignoreCase = true) &&
            !raw.contains("<Activity", ignoreCase = true)
        ) {
            return ParseResult.Error("invalid_format", "Format file bukan TCX yang valid.")
        }
        if (raw.contains("<!ENTITY", ignoreCase = true)) {
            return ParseResult.Error("corrupt_xml", "Struktur XML TCX tidak aman/korup.")
        }

        val actMatch = Regex("""<Activity\b([^>]*)>""", RegexOption.IGNORE_CASE).find(raw)
        val sport = actMatch?.let { extractAttr(it.groupValues[1], "Sport") } ?: "Running"
        val idTag = extractTag(raw, "Id")
        val lapDur = extractTag(raw, "TotalTimeSeconds")?.toDoubleOrNull()?.roundToInt() ?: 0
        val lapDistM = extractTag(raw, "DistanceMeters")?.toDoubleOrNull() ?: 0.0
        val lapKcal = extractTag(raw, "Calories")?.toDoubleOrNull()?.roundToInt()

        val tpRegex = Regex("""<Trackpoint\b[^>]*>([\s\S]*?)</Trackpoint>""", RegexOption.IGNORE_CASE)
        val pts = mutableListOf<TrackPoint>()
        for (m in tpRegex.findAll(raw)) {
            val body = m.groupValues[1]
            val lat = extractTag(body, "LatitudeDegrees")?.toDoubleOrNull() ?: continue
            val lon = extractTag(body, "LongitudeDegrees")?.toDoubleOrNull() ?: continue
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue
            val ele = extractTag(body, "AltitudeMeters")?.toDoubleOrNull()
            val validTime = extractTag(body, "Time")?.let { runCatching { Instant.parse(it).toString() }.getOrNull() }
            pts.add(TrackPoint(lat, lon, ele, validTime))
        }

        if (pts.isEmpty() && lapDur <= 0 && lapDistM <= 0.0) {
            return ParseResult.Error("no_points", "File TCX tidak memiliki trackpoint maupun ringkasan durasi/jarak.")
        }

        val summary = if (pts.size >= 2) {
            val base = summarizePoints(pts, weightKg, lapDur)
            if (base.distanceKm < 0.01 && lapDistM > 0.0) base.copy(distanceKm = lapDistM / 1000.0) else base
        } else {
            val dKm = ((lapDistM / 1000.0) * 1000.0).roundToInt() / 1000.0
            val cal = MetEngine.estimateRunCalories(dKm, lapDur, weightKg)
            TrackSummary(
                distanceKm = dKm,
                durationSec = lapDur,
                durationEstimated = false,
                elevationGainM = 0,
                elevationLossM = 0,
                avgSpeedKmh = if (lapDur > 0) dKm / (lapDur / 3600.0) else 0.0,
                kcal = cal.kcal,
                avgMet = cal.metUsed,
                startTimeIso = idTag?.let { runCatching { Instant.parse(it).toString() }.getOrNull() },
                storedPoints = pts
            )
        }

        val startIso = summary.startTimeIso
            ?: idTag?.let { runCatching { Instant.parse(it).toString() }.getOrNull() }
            ?: UnitFormatter.nowIso()
        val isWalk = sport.contains("walk", ignoreCase = true)
        val title = when {
            isWalk -> "Jalan Cepat TCX"
            sport.contains("bik", ignoreCase = true) || sport.contains("cycl", ignoreCase = true) -> "Bersepeda TCX"
            else -> "Lari / Jogging TCX"
        }

        val session = WorkoutSession(
            id = UnitFormatter.createId("imp"),
            profileId = profileId,
            dateKey = UnitFormatter.toLocalDateKey(startIso),
            timestampIso = startIso,
            title = title,
            type = if (summary.distanceKm > 0.0) "run" else "workout",
            category = "kardio",
            exerciseId = if (isWalk) "brisk-walk" else "jogging-lari",
            durationSec = summary.durationSec,
            distanceKm = summary.distanceKm,
            elevationGainM = summary.elevationGainM,
            elevationLossM = summary.elevationLossM,
            kcal = summary.kcal,
            avgMet = summary.avgMet,
            weightKgUsed = weightKg,
            hrOverrideKcal = lapKcal?.takeIf { it > 0 },
            rpe = 7,
            trackpoints = summary.storedPoints,
            notes = "Impor TCX ($sport)",
            source = "import_tcx"
        )
        return ParseResult.Success("tcx", session, summary.durationEstimated)
    }

    fun generateGpx(session: WorkoutSession): String {
        val name = escapeXml(session.title)
        val startIso = session.timestampIso.ifBlank { UnitFormatter.nowIso() }
        val trkpts = session.trackpoints.joinToString("\n") { p ->
            val ele = p.ele?.let { "\n        <ele>${String.format(Locale.US, "%.1f", it)}</ele>" }.orEmpty()
            val time = p.timeIso?.let { "\n        <time>${escapeXml(it)}</time>" }.orEmpty()
            "      <trkpt lat=\"${String.format(Locale.US, "%.6f", p.lat)}\" lon=\"${String.format(Locale.US, "%.6f", p.lon)}\">$ele$time\n      </trkpt>"
        }
        return """<?xml version="1.0" encoding="UTF-8"?>
<gpx version="1.1" creator="RitmaFit Native Android" xmlns="http://www.topografix.com/GPX/1/1">
  <metadata>
    <name>$name</name>
    <time>${escapeXml(startIso)}</time>
  </metadata>
  <trk>
    <name>$name</name>
    <type>${escapeXml(session.category)}</type>
    <trkseg>
$trkpts
    </trkseg>
  </trk>
</gpx>"""
    }

    fun generateTcx(session: WorkoutSession): String {
        val startIso = session.timestampIso.ifBlank { UnitFormatter.nowIso() }
        val totalSec = max(1, session.durationSec)
        val totalDistM = (max(0.0, session.distanceKm) * 1000.0).roundToInt()
        val sport = when {
            session.title.contains("walk", true) || session.title.contains("jalan", true) -> "Walking"
            session.type == "run" -> "Running"
            else -> "Other"
        }
        val baseMs = runCatching { Instant.parse(startIso).toEpochMilli() }.getOrElse { System.currentTimeMillis() }
        var cumDist = 0.0
        val tps = session.trackpoints.mapIndexed { idx, p ->
            if (idx > 0) {
                cumDist += haversineDistanceM(session.trackpoints[idx - 1].lat, session.trackpoints[idx - 1].lon, p.lat, p.lon)
            }
            val tIso = p.timeIso ?: Instant.ofEpochMilli(
                baseMs + (idx.toDouble() / max(1, session.trackpoints.lastIndex) * totalSec * 1000.0).toLong()
            ).toString()
            val alt = p.ele?.let { "\n            <AltitudeMeters>${String.format(Locale.US, "%.1f", it)}</AltitudeMeters>" }.orEmpty()
            """          <Trackpoint>
            <Time>${escapeXml(tIso)}</Time>
            <Position>
              <LatitudeDegrees>${String.format(Locale.US, "%.6f", p.lat)}</LatitudeDegrees>
              <LongitudeDegrees>${String.format(Locale.US, "%.6f", p.lon)}</LongitudeDegrees>
            </Position>$alt
            <DistanceMeters>${String.format(Locale.US, "%.1f", cumDist)}</DistanceMeters>
          </Trackpoint>"""
        }.joinToString("\n")
        val trackXml = if (tps.isNotEmpty()) "\n        <Track>\n$tps\n        </Track>" else ""

        return """<?xml version="1.0" encoding="UTF-8"?>
<TrainingCenterDatabase xmlns="http://www.garmin.com/xmlschemas/TrainingCenterDatabase/v2">
  <Activities>
    <Activity Sport="$sport">
      <Id>${escapeXml(startIso)}</Id>
      <Lap StartTime="${escapeXml(startIso)}">
        <TotalTimeSeconds>$totalSec</TotalTimeSeconds>
        <DistanceMeters>$totalDistM</DistanceMeters>
        <Calories>${max(0, session.kcal)}</Calories>
        <Intensity>Active</Intensity>
        <TriggerMethod>Manual</TriggerMethod>$trackXml
      </Lap>
      <Notes>${escapeXml(session.notes.ifBlank { session.title })}</Notes>
    </Activity>
  </Activities>
</TrainingCenterDatabase>"""
    }

    private fun csvCell(raw: String): String =
        if (raw.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${raw.replace("\"", "\"\"")}\""
        } else raw

    private fun toCsv(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder("\uFEFF")
        sb.append(headers.joinToString(",") { csvCell(it) })
        for (row in rows) {
            sb.append("\r\n").append(row.joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    fun exportWeightsCsv(points: List<WeightTrendEngine.TrendPoint>, profileName: String): String {
        val headers = listOf(
            "profil", "tanggal", "berat_kg", "ema_7_hari_kg", "ema_14_hari_kg", "sma_7_hari_kg",
            "delta_hari_kg", "sudah_bab", "baru_bak", "tinggi_garam_karbo", "fluktuasi", "catatan"
        )
        val rows = points.map { p ->
            listOf(
                profileName, p.dateKey,
                String.format(Locale.US, "%.2f", p.weightKg),
                String.format(Locale.US, "%.2f", p.ema7),
                String.format(Locale.US, "%.2f", p.ema14),
                String.format(Locale.US, "%.2f", p.sma7),
                String.format(Locale.US, "%.2f", p.noise.deltaFromPrevKg),
                if (p.bowelMovement) "Ya" else "Tidak",
                if (p.urinated) "Ya" else "Tidak",
                if (p.highSaltCarb) "Ya" else "Tidak",
                if (p.noise.isNoise) p.noise.label.orEmpty() else "Normal",
                p.note
            )
        }
        return toCsv(headers, rows)
    }

    fun exportWorkoutsCsv(workouts: List<WorkoutSession>, profileName: String): String {
        val headers = listOf(
            "profil", "tanggal", "judul", "kategori", "tipe", "durasi_detik",
            "jarak_km", "elevasi_naik_m", "kalori_kkal", "met_rata_rata",
            "berat_aktif_kg", "rpe", "sumber", "catatan"
        )
        val rows = workouts.sortedByDescending { it.dateKey }.map { w ->
            listOf(
                profileName, w.dateKey, w.title, w.category, w.type, w.durationSec.toString(),
                String.format(Locale.US, "%.2f", w.distanceKm), w.elevationGainM.toString(),
                w.kcal.toString(), String.format(Locale.US, "%.2f", w.avgMet),
                String.format(Locale.US, "%.2f", w.weightKgUsed), w.rpe?.toString().orEmpty(),
                w.source, w.notes
            )
        }
        return toCsv(headers, rows)
    }

    fun exportIntakesCsv(intakes: List<IntakeLog>, profileName: String): String {
        val headers = listOf("profil", "tanggal", "waktu_makan", "nama_menu", "kalori_kkal", "protein_g")
        val rows = intakes
            .sortedWith(compareByDescending<IntakeLog> { it.dateKey }.thenByDescending { it.timestampIso })
            .map { log ->
                listOf(
                    profileName,
                    log.dateKey,
                    log.mealType.labelId,
                    log.label,
                    log.kcal.toString(),
                    log.proteinG?.let { String.format(Locale.US, "%.1f", it) }.orEmpty()
                )
            }
        return toCsv(headers, rows)
    }

    fun exportDailySummaryCsv(
        points: List<WeightTrendEngine.TrendPoint>,
        workouts: List<WorkoutSession>,
        intakes: List<IntakeLog>,
        profileName: String,
        waterLogs: List<id.ritmafit.app.model.WaterLog> = emptyList(),
        waistLogs: List<id.ritmafit.app.model.WaistLog> = emptyList()
    ): String {
        val dates = (points.map { it.dateKey } +
            workouts.map { it.dateKey } +
            intakes.map { it.dateKey } +
            waterLogs.map { it.dateKey } +
            waistLogs.map { it.dateKey }).toSortedSet()
        val pByDate = points.associateBy { it.dateKey }
        val wByDate = workouts.groupBy { it.dateKey }
        val iByDate = intakes.groupBy { it.dateKey }
        val waterByDate = waterLogs.associateBy { it.dateKey }
        val waistByDate = waistLogs.groupBy { it.dateKey }.mapValues { (_, list) -> list.last().waistCm }

        val headers = listOf(
            "profil", "tanggal", "berat_kg", "ema7_kg", "sesi_latihan",
            "durasi_menit", "jarak_km", "kalori_latihan_kkal", "asupan_kkal",
            "protein_g", "air_ml", "pinggang_cm"
        )
        val rows = dates.map { dk ->
            val p = pByDate[dk]
            val ws = wByDate[dk].orEmpty()
            val dayIntakes = iByDate[dk].orEmpty()
            val intakeSum = dayIntakes.sumOf { it.kcal }
            val proteinSum = dayIntakes.mapNotNull { it.proteinG }.takeIf { it.isNotEmpty() }?.sum()
            val waterMl = waterByDate[dk]?.amountMl
            val waistCm = waistByDate[dk]
            listOf(
                profileName, dk,
                p?.let { String.format(Locale.US, "%.2f", it.weightKg) }.orEmpty(),
                p?.let { String.format(Locale.US, "%.2f", it.ema7) }.orEmpty(),
                ws.size.toString(),
                (ws.sumOf { it.durationSec } / 60).toString(),
                String.format(Locale.US, "%.2f", ws.sumOf { it.distanceKm }),
                ws.sumOf { it.kcal }.toString(),
                if (dayIntakes.isEmpty()) "" else intakeSum.toString(),
                proteinSum?.let { String.format(Locale.US, "%.1f", it) }.orEmpty(),
                waterMl?.toString().orEmpty(),
                waistCm?.let { String.format(Locale.US, "%.1f", it) }.orEmpty()
            )
        }
        return toCsv(headers, rows)
    }

    fun buildBackupFilename(scope: String, profileName: String?, dateKey: String): String {
        val safeDate = dateKey.replace(Regex("[^0-9-]"), "").ifBlank { "backup" }
        return if (scope == "profile" && !profileName.isNullOrBlank()) {
            val slug = profileName.lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(24)
                .ifBlank { "profil" }
            "ritmafit_profil_${slug}_${safeDate}.json"
        } else {
            "ritmafit_backup_${safeDate}.json"
        }
    }

    fun encodeBackupJson(payload: BackupPayload): String = json.encodeToString(payload)

    fun decodeBackupJson(rawJson: String): Result<BackupPayload> {
        val cleaned = rawJson.removePrefix("\uFEFF").trim()
        if (cleaned.isBlank()) return Result.failure(IllegalArgumentException("File backup kosong."))
        return runCatching {
            val decoded = json.decodeFromString<BackupPayload>(cleaned)
            require(decoded.app.isBlank() || decoded.app.equals("RitmaFit", ignoreCase = true)) {
                "File ini bukan file backup RitmaFit."
            }
            val uniqueProfiles = decoded.profiles
                .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                .distinctBy { it.id }
            require(uniqueProfiles.isNotEmpty()) { "File backup tidak memiliki profil valid." }

            val validIds = uniqueProfiles.map { it.id }.toSet()
            val safeActiveId = decoded.activeProfileId.takeIf { it in validIds } ?: uniqueProfiles.first().id
            val normalizedScope = if (decoded.backupScope == "profile" && uniqueProfiles.size == 1) "profile" else "all"

            decoded.copy(
                app = "RitmaFit",
                backupScope = normalizedScope,
                activeProfileId = safeActiveId,
                profiles = uniqueProfiles,
                weightLogs = decoded.weightLogs.filter { it.profileId in validIds }.distinctBy { it.id },
                workouts = decoded.workouts.filter { it.profileId in validIds }.distinctBy { it.id },
                intakeLogs = decoded.intakeLogs.filter { it.profileId in validIds }.distinctBy { it.id },
                schedules = decoded.schedules.filter { it.profileId in validIds }.distinctBy { it.profileId },
                waterLogs = decoded.waterLogs.filter { it.profileId in validIds }.distinctBy { it.id },
                waistLogs = decoded.waistLogs.filter { it.profileId in validIds }.distinctBy { it.id },
                settings = decoded.settings.copy(
                    skipLogs = decoded.settings.skipLogs.filter { it.profileId in validIds }
                )
            )
        }.recoverCatching { ex ->
            throw IllegalArgumentException(
                when {
                    ex is IllegalArgumentException && !ex.message.isNullOrBlank() -> ex.message
                    else -> "File backup rusak atau bukan format JSON RitmaFit."
                }
            )
        }
    }
}
