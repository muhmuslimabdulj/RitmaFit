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

    data class QuickMealItem(
        val label: String,
        val kcal: Int,
        val proteinG: Double
    )

    /** Pilihan cepat menu harian Indonesia (100% opsional — bisa dipakai, diubah, atau diketik manual saja). */
    val QUICK_MEALS_ID: List<QuickMealItem> = listOf(
        QuickMealItem("Nasi Putih (1 piring)", 205, 4.0),
        QuickMealItem("Telur Rebus / Dadar", 95, 7.0),
        QuickMealItem("Dada Ayam Panggang", 165, 31.0),
        QuickMealItem("Ayam Goreng (1 ptg)", 260, 22.0),
        QuickMealItem("Tempe Goreng (2 ptg)", 140, 10.0),
        QuickMealItem("Tahu Kukus / Goreng (2)", 110, 9.0),
        QuickMealItem("Nasi Goreng", 480, 14.0),
        QuickMealItem("Bubur Ayam", 370, 15.0),
        QuickMealItem("Gado-gado / Pecel", 340, 14.0),
        QuickMealItem("Soto / Bakso", 350, 18.0),
        QuickMealItem("Mie Instan", 380, 8.0),
        QuickMealItem("Oatmeal (1 mangkuk)", 180, 6.0),
        QuickMealItem("Roti Tawar + Selai", 210, 6.0),
        QuickMealItem("Pisang (1 buah)", 105, 1.0),
        QuickMealItem("Susu / Yogurt (1 gls)", 140, 8.0),
        QuickMealItem("Kopi Susu Gula Aren", 190, 3.0)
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

    /**
     * Target kalori harian (manual bila diisi user, atau otomatis dari TDEE adaptif & target latihan).
     */
    fun computeDailyCalorieTarget(
        profile: Profile,
        adaptiveTdee: Int,
        goal: CoachGoal,
        defaultDeficitKcal: Int = 400
    ): Pair<Int, Boolean> {
        val manual = profile.dailyCalorieTargetKcal
        if (manual != null && manual >= 900) return manual to true
        val floor = if (profile.sex == id.ritmafit.app.model.Sex.FEMALE) 1200 else 1450
        val target = when (goal) {
            CoachGoal.WEIGHT_LOSS -> max(floor, adaptiveTdee - defaultDeficitKcal.coerceIn(150, 750))
            CoachGoal.STRENGTH -> adaptiveTdee + 100
            CoachGoal.BALANCED, CoachGoal.RECOVERY -> adaptiveTdee
        }
        return target to false
    }

    /**
     * Target protein harian (manual bila diisi, atau saran ringan ~1.6 g/kg untuk turun/kekuatan, 1.3 g/kg seimbang).
     */
    fun computeDailyProteinGoalG(
        profile: Profile,
        activeWeightKg: Double,
        goal: CoachGoal
    ): Int {
        val manual = profile.dailyProteinGoalG
        if (manual != null && manual >= 30) return manual
        val mult = when (goal) {
            CoachGoal.STRENGTH, CoachGoal.WEIGHT_LOSS -> 1.6
            CoachGoal.BALANCED, CoachGoal.RECOVERY -> 1.3
        }
        return (activeWeightKg.coerceIn(35.0, 180.0) * mult).roundToInt()
    }
}
