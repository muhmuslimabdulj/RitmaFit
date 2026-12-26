package id.ritmafit.app.engine

import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.MealType
import id.ritmafit.app.model.Profile
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Parser teks ringan untuk mengekstrak item makanan & kalori dari teks tempelan
 * (mis. ringkasan hasil foto makanan dari Gemini/chat) tanpa koneksi internet atau API key.
 */
object MealTextParser {

    data class ParsedMealItem(
        val label: String,
        val kcal: Int,
        val proteinG: Double? = null
    )

    private val TOTAL_PREFIX = Regex(
        """^\s*(?:total|jumlah|subtotal|estimasi\s+total|grand\s+total|ringkasan)\b""",
        RegexOption.IGNORE_CASE
    )
    private val BULLET_PREFIX = Regex("""^[\s\-*•·—–+]+|\s*\d+[.)]\s+""")
    private val RANGE_KCAL = Regex(
        """~?\s*(\d{1,4}(?:[.,]\d{3})?)\s*[-–—~]\s*(\d{1,4}(?:[.,]\d{3})?)\s*(?:kkal|kcal|kal|cal)\b""",
        RegexOption.IGNORE_CASE
    )
    private val SINGLE_KCAL = Regex(
        """~?\s*(\d{1,4}(?:[.,]\d{3})?)\s*(?:kkal|kcal|kal|cal)\b""",
        RegexOption.IGNORE_CASE
    )
    private val PROTEIN_REGEX = Regex(
        """(?:protein\s*[:=]?\s*~?\s*(\d{1,3}(?:[.,]\d+)?)\s*(?:g|gr|gram)?|~?\s*(\d{1,3}(?:[.,]\d+)?)\s*(?:g|gr|gram)\s*(?:protein|p)\b|\bp\s*[:=]\s*~?\s*(\d{1,3}(?:[.,]\d+)?)\s*(?:g|gr)?)""",
        RegexOption.IGNORE_CASE
    )
    private val BARE_NUMBER = Regex("""^\s*~?\s*(\d{2,4})\s*$""")

    fun parse(raw: String): List<ParsedMealItem> {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return emptyList()

        // Angka tunggal langsung (mis. "550")
        BARE_NUMBER.matchEntire(cleaned)?.let { m ->
            val v = m.groupValues[1].toIntOrNull() ?: return emptyList()
            if (v in 1..6000) return listOf(ParsedMealItem(label = "", kcal = v))
        }

        // Pecah baris dulu; jika hanya 1 baris berisi beberapa item dipisah koma/titik koma, pecah lagi
        val rawLines = cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val candidates = mutableListOf<String>()
        for (line in rawLines) {
            val commaChunks = splitByDelimiterIfMultipleKcal(line)
            candidates.addAll(commaChunks)
        }

        val items = mutableListOf<ParsedMealItem>()
        val totalFallback = mutableListOf<ParsedMealItem>()

        for (rawLine in candidates) {
            val isTotalLine = TOTAL_PREFIX.containsMatchIn(rawLine)
            val parsed = parseSingleLine(rawLine) ?: continue
            if (isTotalLine) {
                totalFallback.add(parsed.copy(label = parsed.label.ifBlank { "Total makan" }))
            } else {
                items.add(parsed)
            }
        }

        return when {
            items.isNotEmpty() -> items
            totalFallback.isNotEmpty() -> listOf(totalFallback.first())
            else -> emptyList()
        }
    }

    private fun splitByDelimiterIfMultipleKcal(line: String): List<String> {
        val count = SINGLE_KCAL.findAll(line).count() + RANGE_KCAL.findAll(line).count()
        if (count <= 1) return listOf(line)
        // Pecah hanya pada koma/titik koma/dan jika menghasilkan beberapa fragmen kalori
        val parts = line.split(Regex("""\s*[;|]\s*|\s*,\s*(?=(?:[^\d,]*\d))"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (parts.size >= 2 && parts.count { SINGLE_KCAL.containsMatchIn(it) || RANGE_KCAL.containsMatchIn(it) } >= 2) {
            parts
        } else {
            listOf(line)
        }
    }

    private fun parseSingleLine(line: String): ParsedMealItem? {
        val noMd = line.replace("**", "").replace("__", "").trim()
        val rangeMatch = RANGE_KCAL.find(noMd)
        val singleMatch = if (rangeMatch == null) SINGLE_KCAL.find(noMd) else null

        val kcalVal: Int
        val matchRange: IntRange
        when {
            rangeMatch != null -> {
                val a = parseThousandNumber(rangeMatch.groupValues[1]) ?: return null
                val b = parseThousandNumber(rangeMatch.groupValues[2]) ?: return null
                kcalVal = ((a + b) / 2.0).roundToInt()
                matchRange = rangeMatch.range
            }
            singleMatch != null -> {
                kcalVal = parseThousandNumber(singleMatch.groupValues[1]) ?: return null
                matchRange = singleMatch.range
            }
            else -> return null
        }

        if (kcalVal !in 1..6000) return null

        val proteinMatch = PROTEIN_REGEX.find(noMd)
        val proteinG = proteinMatch?.let { m ->
            val rawP = m.groupValues[1].ifBlank { m.groupValues[2].ifBlank { m.groupValues[3] } }
            rawP.replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.1..300.0 }
        }

        // Bangun nama menu dari teks sebelum angka kalori (tanpa bullet/simbol sisa)
        val beforeKcal = noMd.substring(0, matchRange.first)
        val cleanedLabel = beforeKcal
            .replace(BULLET_PREFIX, "")
            .replace(Regex("""\([^)]*\)\s*$"""), { m ->
                if (PROTEIN_REGEX.containsMatchIn(m.value)) "" else m.value
            })
            .replace(Regex("""[\s:;=~—–\-•(]+$"""), "")
            .replace(Regex("""^[\s:;=~—–\-•(]+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(48)

        return ParsedMealItem(
            label = cleanedLabel,
            kcal = kcalVal,
            proteinG = proteinG
        )
    }

    private fun parseThousandNumber(raw: String): Int? {
        val cleaned = raw.trim()
        return if (Regex("""^\d{1,3}[.,]\d{3}$""").matches(cleaned)) {
            cleaned.replace(".", "").replace(",", "").toIntOrNull()
        } else {
            cleaned.replace(",", "").toIntOrNull()
        }
    }

    /**
     * Saran waktu makan otomatis berdasarkan jam lokal saat ini.
     */
    fun suggestMealTypeByHour(hour24: Int): MealType = when (hour24) {
        in 4..10 -> MealType.BREAKFAST
        in 11..14 -> MealType.LUNCH
        in 15..17 -> MealType.SNACK
        in 18..22 -> MealType.DINNER
        else -> MealType.SNACK
    }

    data class CalorieStrategyInfo(
        val targetKcal: Int,
        val isManual: Boolean,
        val modeBadge: String,
        val explanation: String,
        val toleranceKcal: Int,
        val estimatedWeeklyRateNote: String? = null
    )

    /**
     * Strategi kalori harian berbasis sains gizi (BMR/TDEE adaptif, batas aman kalori minimum,
     * rekomposisi tubuh untuk mode Kekuatan jika berat masih di atas target, dan rentang estimasi realistis).
     */
    fun computeCalorieStrategy(
        profile: Profile,
        adaptiveTdee: Int,
        goal: CoachGoal,
        activeWeightKg: Double = profile.startWeightKg,
        defaultDeficitKcal: Int = 400
    ): CalorieStrategyInfo {
        val manual = profile.dailyCalorieTargetKcal
        val floor = if (profile.sex == id.ritmafit.app.model.Sex.FEMALE) 1200 else 1450
        if (manual != null && manual >= 900) {
            val delta = manual - adaptiveTdee
            val deltaTxt = when {
                delta <= -100 -> "Defisit ~${-delta} kkal dari TDEE ($adaptiveTdee kkal)"
                delta >= 100 -> "Surplus ~+$delta kkal dari TDEE ($adaptiveTdee kkal)"
                else -> "Mendekati kebutuhan harian TDEE ($adaptiveTdee kkal)"
            }
            return CalorieStrategyInfo(
                targetKcal = manual,
                isManual = true,
                modeBadge = "Target Manual",
                explanation = "$deltaTxt. Kalori olahraga dicatat terpisah sebagai progres aktivitas.",
                toleranceKcal = 150
            )
        }

        return when (goal) {
            CoachGoal.WEIGHT_LOSS -> {
                val requestedDeficit = defaultDeficitKcal.coerceIn(200, 600)
                val target = max(floor, adaptiveTdee - requestedDeficit)
                val actualDeficit = max(0, adaptiveTdee - target)
                val estKgPerWeek = (actualDeficit * 7.0) / 7700.0
                val lowRate = max(0.1, ((estKgPerWeek - 0.08) * 10.0).roundToInt() / 10.0)
                val highRate = max(lowRate + 0.1, ((estKgPerWeek + 0.08) * 10.0).roundToInt() / 10.0)
                val rateNote = if (actualDeficit >= 150) {
                    "Estimasi kisaran turun ~${String.format(java.util.Locale.US, "%.1f", lowRate)}–${String.format(java.util.Locale.US, "%.1f", highRate)} kg/mgg (bukan angka pasti; dipengaruhi tidur, cairan & aktivitas harian)."
                } else {
                    "Dibatasi batas aman minimum ($floor kkal) agar kebutuhan gizi tetap terjaga."
                }
                CalorieStrategyInfo(
                    targetKcal = target,
                    isManual = false,
                    modeBadge = if (actualDeficit > 0) "Defisit −$actualDeficit kkal/hr" else "Batas Aman ($floor kkal)",
                    explanation = "TDEE $adaptiveTdee − $actualDeficit = $target kkal. Kalori olahraga tidak otomatis ditambah ke jatah makan agar defisit tetap akurat.",
                    toleranceKcal = 100,
                    estimatedWeeklyRateNote = rateNote
                )
            }
            CoachGoal.BALANCED -> {
                CalorieStrategyInfo(
                    targetKcal = adaptiveTdee,
                    isManual = false,
                    modeBadge = "Maintenance (Jaga Berat)",
                    explanation = "Sejajar kebutuhan energi harian (~$adaptiveTdee kkal ±150). Fokus menjaga berat stabil & kebugaran rutin.",
                    toleranceKcal = 150
                )
            }
            CoachGoal.STRENGTH -> {
                // Secara ilmiah, jika berat saat ini masih di atas target akhir, rekomposisi (maintenance + protein tinggi)
                // lebih tepat daripada surplus kalori agar otot berkembang tanpa menambah lemak berlebih.
                val needsRecomp = activeWeightKg > profile.longGoalKg + 1.5
                if (needsRecomp) {
                    CalorieStrategyInfo(
                        targetKcal = adaptiveTdee,
                        isManual = false,
                        modeBadge = "Rekomposisi (Maintenance + Protein)",
                        explanation = "Berat saat ini masih di atas target; kalori dijaga setara TDEE (~$adaptiveTdee kkal) dengan protein tinggi agar otot tetap berkembang tanpa menumpuk lemak.",
                        toleranceKcal = 150
                    )
                } else {
                    val target = adaptiveTdee + 100
                    CalorieStrategyInfo(
                        targetKcal = target,
                        isManual = false,
                        modeBadge = "Surplus Tipis (+100 kkal)",
                        explanation = "Tambahan ringan +100 kkal di atas TDEE ($adaptiveTdee kkal) + protein tinggi untuk mendukung pemulihan & kekuatan otot.",
                        toleranceKcal = 150
                    )
                }
            }
            CoachGoal.RECOVERY -> {
                CalorieStrategyInfo(
                    targetKcal = adaptiveTdee,
                    isManual = false,
                    modeBadge = "Pemulihan (Cukup Energi)",
                    explanation = "Prioritas hidrasi, tidur cukup, dan energi harian seimbang (~$adaptiveTdee kkal) tanpa tekanan diet ketat.",
                    toleranceKcal = 250
                )
            }
        }
    }

    /**
     * Target kalori harian (manual bila diisi user, atau otomatis dari TDEE adaptif & target latihan).
     */
    fun computeDailyCalorieTarget(
        profile: Profile,
        adaptiveTdee: Int,
        goal: CoachGoal,
        defaultDeficitKcal: Int = 400,
        activeWeightKg: Double = profile.startWeightKg
    ): Pair<Int, Boolean> {
        val strategy = computeCalorieStrategy(profile, adaptiveTdee, goal, activeWeightKg, defaultDeficitKcal)
        return strategy.targetKcal to strategy.isManual
    }

    /**
     * Target protein harian (manual bila diisi, atau saran berbasis ISSN ~1.6 g/kg untuk turun berat/kekuatan, 1.3 g/kg seimbang).
     */
    fun computeDailyProteinGoalG(
        profile: Profile,
        activeWeightKg: Double,
        goal: CoachGoal
    ): Int {
        val manual = profile.dailyProteinGoalG
        if (manual != null && manual >= 30) return manual
        // Gunakan berat referensi lebih dekat ke target jika BMI/berat sangat tinggi agar target protein tetap realistis
        val refKg = if (goal == CoachGoal.WEIGHT_LOSS && activeWeightKg > profile.longGoalKg + 15.0) {
            ((activeWeightKg + profile.longGoalKg) / 2.0).coerceIn(40.0, 140.0)
        } else {
            activeWeightKg.coerceIn(35.0, 140.0)
        }
        val mult = when (goal) {
            CoachGoal.STRENGTH, CoachGoal.WEIGHT_LOSS -> 1.6
            CoachGoal.BALANCED, CoachGoal.RECOVERY -> 1.3
        }
        return (refKg * mult).roundToInt()
    }
}
