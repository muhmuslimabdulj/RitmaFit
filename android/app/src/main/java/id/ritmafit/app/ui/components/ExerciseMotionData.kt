package id.ritmafit.app.ui.components

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MotionType(val badge: String) {
    REPETITIVE("Gerak Berulang"),
    CONTINUOUS("Gerak Bergantian"),
    ISOMETRIC("Tahan Diam")
}

data class ExerciseMotionMeta(
    val type: MotionType,
    val cycleMs: Int,
    val phaseA: String,
    val phaseB: String,
    val guideHint: String
)

enum class ActiveZone {
    CHEST_ARMS,
    BACK_SHOULDERS,
    CORE,
    LEGS_GLUTES
}

enum class PoseProp {
    NONE,
    DUMBBELL_BOTH,
    DUMBBELL_FRONT_ONLY,
    DUMBBELL_GOBLET,
    JUMP_ROPE,
    AB_WHEEL,
    INCLINE_BENCH
}

data class MotionArrow(
    val from: Offset,
    val to: Offset,
    val bidirectional: Boolean = true
)

/**
 * Pose kerangka manusia anatomis dalam koordinat kanvas terstandar 0..120 (X) × 0..120 (Y).
 * Lantai berada di y = 104.
 *
 * Untuk frontView = true:
 *   - backArm / backLeg bertindak sebagai SISI KIRI tubuh,
 *   - frontArm / frontLeg bertindak sebagai SISI KANAN tubuh,
 *   - torso digambar menghadap depan (lebar bahu & pinggul proporsional).
 * Untuk frontView = false (tampak samping):
 *   - backArm / backLeg digambar lebih gelap di belakang untuk kedalaman 3D,
 *   - frontArm / frontLeg digambar terang di depan.
 */
data class HumanPose(
    val head: Offset,
    val neck: Offset,
    val shoulder: Offset,
    val hip: Offset,
    val backElbow: Offset,
    val backHand: Offset,
    val frontElbow: Offset,
    val frontHand: Offset,
    val backKnee: Offset,
    val backFoot: Offset,
    val frontKnee: Offset,
    val frontFoot: Offset,
    val frontView: Boolean = false,
    val shoulderHalfWidth: Float = 10.5f,
    val hipHalfWidth: Float = 7.2f,
    val spineBend: Offset = Offset.Zero,
    val activeZone: ActiveZone = ActiveZone.LEGS_GLUTES,
    val prop: PoseProp = PoseProp.NONE,
    val arrows: List<MotionArrow> = emptyList(),
    val isIsometric: Boolean = false,
    val ropePhase: Float = 0f,
    val breathPulse: Float = 0f
)

object ExerciseMotionData {

    fun metaFor(exerciseId: String): ExerciseMotionMeta = when (exerciseId) {
        "jump-rope" -> ExerciseMotionMeta(
            MotionType.CONTINUOUS, 700,
            "Lompat kecil saat tali lewat bawah",
            "Mendarat ringan di ujung kaki",
            "Putar pergelangan tangan, lompat rendah 2–3 cm."
        )
        "jogging-lari" -> ExerciseMotionMeta(
            MotionType.CONTINUOUS, 900,
            "Ayun kaki kanan ke depan",
            "Ganti dorong kaki kiri bergantian",
            "Langkah ringan, bahu rileks, siku ditekuk 90°."
        )
        "brisk-walk" -> ExerciseMotionMeta(
            MotionType.CONTINUOUS, 1200,
            "Langkahkan kaki kanan mantap",
            "Ayun lengan & ganti kaki kiri",
            "Tegakkan badan, langkah cepat & teratur."
        )
        "high-knees" -> ExerciseMotionMeta(
            MotionType.CONTINUOUS, 800,
            "Angkat lutut kanan setinggi pinggul",
            "Ganti angkat lutut kiri cepat",
            "Mendarat di bola kaki, jaga dada tetap tegak."
        )
        "jumping-jacks" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 1050,
            "Lompat buka kaki & angkat tangan ke atas",
            "Lompat tutup kaki & turunkan tangan",
            "Ritme stabil, lutut sedikit lentur saat mendarat."
        )
        "shadow-boxing" -> ExerciseMotionMeta(
            MotionType.CONTINUOUS, 950,
            "Lontarkan pukulan lurus ke depan",
            "Tarik jaga dagu & ganti tangan",
            "Putar sedikit pinggul, jaga siku dekat rusuk."
        )
        "mountain-climbers" -> ExerciseMotionMeta(
            MotionType.CONTINUOUS, 900,
            "Tarik lutut kanan ke arah dada",
            "Ganti tarik lutut kiri cepat",
            "Bahu sejajar pergelangan tangan, pinggul tetap rata."
        )
        "burpee-low-impact" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2600,
            "Turun ke posisi plank tanpa lompat",
            "Berdiri tegak & raih tangan ke atas",
            "Ramah lutut: langkahkan kaki satu per satu."
        )
        "tummy-trimmer" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2300,
            "Dorong alat ke depan dengan perut kencang",
            "Tarik kembali ke posisi awal perlahan",
            "Jaga punggung bawah rata, jangan melengkung."
        )
        "push-up" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2100,
            "Turunkan dada mendekati lantai",
            "Dorong tubuh naik hingga lengan lurus",
            "Tubuh lurus dari kepala sampai tumit."
        )
        "incline-knee-push-up" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2100,
            "Turunkan dada ke arah tumpuan",
            "Dorong naik perlahan & terkontrol",
            "Versi ramah pemula dengan tumpuan lebih tinggi."
        )
        "bodyweight-squat" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2200,
            "Turun jongkok (dorong pinggul ke belakang)",
            "Dorong tumit untuk berdiri tegak",
            "Dada tetap tegak, lutut searah ujung kaki."
        )
        "reverse-lunge" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2300,
            "Langkahkan kaki ke belakang & turunkan lutut",
            "Dorong kaki depan kembali berdiri tegak",
            "Jaga tubuh tegak, lutut depan sejajar pergelangan."
        )
        "glute-bridge" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2200,
            "Angkat pinggul ke atas & kencangkan bokong",
            "Turunkan pinggul perlahan ke matras",
            "Bahu tetap menempel lantai, tekan lewat tumit."
        )
        "plank" -> ExerciseMotionMeta(
            MotionType.ISOMETRIC, 3200,
            "Tahan tubuh lurus • Tarik napas",
            "Kencangkan perut & bokong • Hembuskan",
            "Gerakan diam (isometrik): jangan biarkan pinggul turun."
        )
        "side-plank" -> ExerciseMotionMeta(
            MotionType.ISOMETRIC, 3200,
            "Angkat pinggul & tahan garis lurus",
            "Tahan pinggang samping tetap tinggi",
            "Gerakan diam (isometrik): siku tepat di bawah bahu."
        )
        "dead-bug" -> ExerciseMotionMeta(
            MotionType.CONTINUOUS, 2700,
            "Luruskan tangan & kaki berlawanan",
            "Kembali ke tengah lalu ganti sisi",
            "Punggung bawah wajib selalu menempel lantai."
        )
        "superman-hold" -> ExerciseMotionMeta(
            MotionType.ISOMETRIC, 3000,
            "Angkat dada & kaki sedikit • Tahan posisi",
            "Jaga punggung bawah aktif • Napas stabil",
            "Gerakan diam (isometrik): pandangan ke matras."
        )
        "cat-cow" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 3000,
            "Lengkungkan punggung ke atas (Cat)",
            "Turunkan perut & buka dada ke depan (Cow)",
            "Gerak lambat mengikuti irama tarikan napas."
        )
        "worlds-greatest-stretch" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2900,
            "Putar dada & raih lengan ke atas langit",
            "Turunkan siku mendekati kaki depan",
            "Peregangan lembut untuk pinggul & punggung atas."
        )
        "dumbbell-bicep-curl" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2100,
            "Tekuk siku angkat dumbbell ke bahu",
            "Turunkan perlahan sampai lengan lurus",
            "Siku rapat di samping tubuh, jangan ayun punggung."
        )
        "dumbbell-shoulder-press" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2200,
            "Dorong dumbbell lurus ke atas kepala",
            "Turunkan terkontrol sejajar telinga",
            "Kencangkan perut agar punggung tidak melengkung."
        )
        "dumbbell-bent-over-row" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2100,
            "Tarik dumbbell ke samping pinggang",
            "Turunkan lengan lurus perlahan",
            "Punggung rata condong ~45°, jepit tulang belikat."
        )
        "dumbbell-floor-press" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2100,
            "Dorong dumbbell lurus ke atas dada",
            "Turunkan sampai siku menyentuh lantai",
            "Punggung & kaki mantap di lantai, siku ~45°."
        )
        "dumbbell-goblet-squat" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2300,
            "Turun jongkok sambil peluk dumbbell di dada",
            "Dorong naik lewat tumit sampai tegak",
            "Siku masuk di antara lutut saat posisi bawah."
        )
        "dumbbell-rdl" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2400,
            "Dorong pinggul ke belakang & turunkan beban",
            "Berdiri tegak & kencangkan glute",
            "Lutut sedikit tekuk, dumbbell dekat depan paha."
        )
        "dumbbell-lateral-raise" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2200,
            "Angkat dumbbell ke samping sejajar bahu",
            "Turunkan perlahan ke samping paha",
            "Siku sedikit rileks, hindari mengangkat bahu ke telinga."
        )
        "dumbbell-tricep-extension" -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2100,
            "Luruskan lengan dorong dumbbell ke atas",
            "Tekuk siku turunkan beban ke belakang kepala",
            "Jaga lengan atas tetap dekat telinga."
        )
        else -> ExerciseMotionMeta(
            MotionType.REPETITIVE, 2200,
            "Gerakkan ke posisi puncak",
            "Kembali ke posisi awal perlahan",
            "Jaga tempo terkontrol dan napas teratur."
        )
    }

    /**
     * Menghitung label fase aktif saat ini berdasarkan phase01 (0f..1f).
     */
    fun currentPhaseLabel(exerciseId: String, phase01: Float): String {
        val m = metaFor(exerciseId)
        val p = ((phase01 % 1f) + 1f) % 1f
        return if (p < 0.5f) m.phaseA else m.phaseB
    }

    /**
     * Menghitung pose manusia lengkap untuk `exerciseId` pada fase `phase01` (0f..1f).
     * Untuk thumbnail statis, gunakan default peak phase (0.35f).
     */
    fun evaluatePose(exerciseId: String, phase01: Float): HumanPose {
        val p = ((phase01 % 1f) + 1f) % 1f
        // Gelombang bolak-balik halus 0 -> 1 -> 0
        val pingPong = (1f - cos(p * 2f * PI.toFloat())) * 0.5f
        val breath = (1f - cos(p * 2f * PI.toFloat())) * 0.5f

        return when (exerciseId) {
            "bodyweight-squat" -> lerpPose(
                standSidePose(ActiveZone.LEGS_GLUTES, armsForward = false),
                squatDownPose(PoseProp.NONE),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(26f, 44f), Offset(26f, 76f), bidirectional = true))
            )

            "dumbbell-goblet-squat" -> lerpPose(
                gobletStandPose(),
                squatDownPose(PoseProp.DUMBBELL_GOBLET),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(26f, 44f), Offset(26f, 76f), bidirectional = true))
            )

            "push-up" -> lerpPose(
                pushUpTopPose(),
                pushUpBottomPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(96f, 52f), Offset(96f, 84f), bidirectional = true))
            )

            "incline-knee-push-up" -> lerpPose(
                inclinePushUpTopPose(),
                inclinePushUpBottomPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(102f, 34f), Offset(102f, 64f), bidirectional = true))
            )

            "plank" -> plankHoldPose(breath)

            "side-plank" -> sidePlankHoldPose(breath)

            "superman-hold" -> supermanHoldPose(breath)

            "jumping-jacks" -> lerpPose(
                frontStandClosedPose(ActiveZone.LEGS_GLUTES),
                jumpingJackOpenPose(),
                pingPong
            ).copy(
                arrows = listOf(
                    MotionArrow(Offset(24f, 62f), Offset(32f, 22f), bidirectional = true),
                    MotionArrow(Offset(96f, 62f), Offset(88f, 22f), bidirectional = true)
                )
            )

            "jump-rope" -> jumpRopePose(p)

            "jogging-lari" -> lerpPose(
                jogStridePose(rightForward = true),
                jogStridePose(rightForward = false),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(32f, 22f), Offset(86f, 22f), bidirectional = false))
            )

            "brisk-walk" -> lerpPose(
                walkStridePose(rightForward = true),
                walkStridePose(rightForward = false),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(34f, 22f), Offset(84f, 22f), bidirectional = false))
            )

            "high-knees" -> lerpPose(
                highKneePose(frontUp = true),
                highKneePose(frontUp = false),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(86f, 86f), Offset(86f, 52f), bidirectional = true))
            )

            "shadow-boxing" -> lerpPose(
                boxingPunchPose(frontPunch = true),
                boxingPunchPose(frontPunch = false),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(76f, 36f), Offset(104f, 36f), bidirectional = true))
            )

            "mountain-climbers" -> lerpPose(
                mountainClimberPose(frontKneeIn = true),
                mountainClimberPose(frontKneeIn = false),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(28f, 88f), Offset(64f, 82f), bidirectional = true))
            )

            "burpee-low-impact" -> {
                // 3-keyframe smooth sequence: Stand Reach -> Squat Hands Down -> Plank -> Stand Reach
                val reach = burpeeStandReachPose()
                val crouch = burpeeCrouchPose()
                val plank = pushUpTopPose().copy(activeZone = ActiveZone.LEGS_GLUTES)
                val base = when {
                    p < 0.25f -> lerpPose(reach, crouch, smooth(p / 0.25f))
                    p < 0.55f -> lerpPose(crouch, plank, smooth((p - 0.25f) / 0.30f))
                    p < 0.78f -> lerpPose(plank, crouch, smooth((p - 0.55f) / 0.23f))
                    else -> lerpPose(crouch, reach, smooth((p - 0.78f) / 0.22f))
                }
                base.copy(arrows = listOf(MotionArrow(Offset(22f, 24f), Offset(22f, 80f), bidirectional = true)))
            }

            "tummy-trimmer" -> lerpPose(
                abWheelNearPose(),
                abWheelExtendedPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(64f, 92f), Offset(102f, 92f), bidirectional = true))
            )

            "reverse-lunge" -> lerpPose(
                standSidePose(ActiveZone.LEGS_GLUTES, armsForward = false),
                reverseLungeDownPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(26f, 48f), Offset(26f, 80f), bidirectional = true))
            )

            "glute-bridge" -> lerpPose(
                gluteBridgeDownPose(),
                gluteBridgeUpPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(62f, 86f), Offset(62f, 54f), bidirectional = true))
            )

            "dead-bug" -> lerpPose(
                deadBugPose(frontExtends = true),
                deadBugPose(frontExtends = false),
                pingPong
            ).copy(
                arrows = listOf(
                    MotionArrow(Offset(44f, 58f), Offset(20f, 74f), bidirectional = true),
                    MotionArrow(Offset(76f, 58f), Offset(104f, 78f), bidirectional = true)
                )
            )

            "cat-cow" -> lerpPose(
                catArchPose(),
                cowDipPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(58f, 40f), Offset(58f, 68f), bidirectional = true))
            )

            "worlds-greatest-stretch" -> lerpPose(
                wgsDownPose(),
                wgsOpenPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(76f, 70f), Offset(74f, 24f), bidirectional = true))
            )

            "dumbbell-bicep-curl" -> lerpPose(
                bicepCurlDownPose(),
                bicepCurlUpPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(26f, 68f), Offset(26f, 38f), bidirectional = true))
            )

            "dumbbell-shoulder-press" -> lerpPose(
                shoulderPressDownPose(),
                shoulderPressUpPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(22f, 44f), Offset(22f, 16f), bidirectional = true))
            )

            "dumbbell-bent-over-row" -> lerpPose(
                bentRowDownPose(),
                bentRowUpPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(86f, 84f), Offset(86f, 56f), bidirectional = true))
            )

            "dumbbell-floor-press" -> lerpPose(
                floorPressDownPose(),
                floorPressUpPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(48f, 76f), Offset(48f, 44f), bidirectional = true))
            )

            "dumbbell-rdl" -> lerpPose(
                rdlStandPose(),
                rdlHingePose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(88f, 52f), Offset(88f, 84f), bidirectional = true))
            )

            "dumbbell-lateral-raise" -> lerpPose(
                lateralRaiseDownPose(),
                lateralRaiseUpPose(),
                pingPong
            ).copy(
                arrows = listOf(
                    MotionArrow(Offset(22f, 66f), Offset(18f, 36f), bidirectional = true),
                    MotionArrow(Offset(98f, 66f), Offset(102f, 36f), bidirectional = true)
                )
            )

            "dumbbell-tricep-extension" -> lerpPose(
                tricepDownPose(),
                tricepUpPose(),
                pingPong
            ).copy(
                arrows = listOf(MotionArrow(Offset(84f, 34f), Offset(84f, 14f), bidirectional = true))
            )

            else -> lerpPose(standSidePose(ActiveZone.LEGS_GLUTES, false), squatDownPose(PoseProp.NONE), pingPong)
        }
    }

    private fun smooth(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    private fun lerp(a: Offset, b: Offset, t: Float) =
        Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

    private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun lerpPose(a: HumanPose, b: HumanPose, t: Float): HumanPose = HumanPose(
        head = lerp(a.head, b.head, t),
        neck = lerp(a.neck, b.neck, t),
        shoulder = lerp(a.shoulder, b.shoulder, t),
        hip = lerp(a.hip, b.hip, t),
        backElbow = lerp(a.backElbow, b.backElbow, t),
        backHand = lerp(a.backHand, b.backHand, t),
        frontElbow = lerp(a.frontElbow, b.frontElbow, t),
        frontHand = lerp(a.frontHand, b.frontHand, t),
        backKnee = lerp(a.backKnee, b.backKnee, t),
        backFoot = lerp(a.backFoot, b.backFoot, t),
        frontKnee = lerp(a.frontKnee, b.frontKnee, t),
        frontFoot = lerp(a.frontFoot, b.frontFoot, t),
        frontView = a.frontView,
        shoulderHalfWidth = lerpF(a.shoulderHalfWidth, b.shoulderHalfWidth, t),
        hipHalfWidth = lerpF(a.hipHalfWidth, b.hipHalfWidth, t),
        spineBend = lerp(a.spineBend, b.spineBend, t),
        activeZone = b.activeZone,
        prop = if (b.prop != PoseProp.NONE) b.prop else a.prop,
        arrows = b.arrows,
        isIsometric = a.isIsometric || b.isIsometric,
        ropePhase = lerpF(a.ropePhase, b.ropePhase, t),
        breathPulse = lerpF(a.breathPulse, b.breathPulse, t)
    )

    // ==================== KEYFRAME POSES ====================

    private fun standSidePose(zone: ActiveZone, armsForward: Boolean) = HumanPose(
        head = Offset(58f, 23f),
        neck = Offset(58f, 32f),
        shoulder = Offset(58f, 37f),
        hip = Offset(58f, 64f),
        backElbow = if (armsForward) Offset(68f, 44f) else Offset(55f, 52f),
        backHand = if (armsForward) Offset(78f, 46f) else Offset(58f, 64f),
        frontElbow = if (armsForward) Offset(70f, 45f) else Offset(57f, 53f),
        frontHand = if (armsForward) Offset(82f, 45f) else Offset(61f, 65f),
        backKnee = Offset(56f, 84f),
        backFoot = Offset(55f, 102f),
        frontKnee = Offset(61f, 84f),
        frontFoot = Offset(61f, 102f),
        activeZone = zone
    )

    private fun gobletStandPose() = standSidePose(ActiveZone.LEGS_GLUTES, armsForward = false).copy(
        backElbow = Offset(64f, 50f),
        backHand = Offset(72f, 42f),
        frontElbow = Offset(64f, 51f),
        frontHand = Offset(73f, 42f),
        prop = PoseProp.DUMBBELL_GOBLET
    )

    private fun squatDownPose(prop: PoseProp) = HumanPose(
        head = Offset(66f, 39f),
        neck = Offset(62f, 47f),
        shoulder = Offset(59f, 51f),
        hip = Offset(42f, 75f),
        backElbow = if (prop == PoseProp.DUMBBELL_GOBLET) Offset(65f, 63f) else Offset(74f, 51f),
        backHand = if (prop == PoseProp.DUMBBELL_GOBLET) Offset(74f, 54f) else Offset(88f, 50f),
        frontElbow = if (prop == PoseProp.DUMBBELL_GOBLET) Offset(66f, 64f) else Offset(76f, 52f),
        frontHand = if (prop == PoseProp.DUMBBELL_GOBLET) Offset(75f, 54f) else Offset(90f, 51f),
        backKnee = Offset(67f, 77f),
        backFoot = Offset(58f, 102f),
        frontKnee = Offset(72f, 77f),
        frontFoot = Offset(63f, 102f),
        activeZone = ActiveZone.LEGS_GLUTES,
        prop = prop
    )

    private fun pushUpTopPose() = HumanPose(
        head = Offset(94f, 55f),
        neck = Offset(87f, 60f),
        shoulder = Offset(82f, 63f),
        hip = Offset(50f, 78f),
        backElbow = Offset(80f, 82f),
        backHand = Offset(81f, 101f),
        frontElbow = Offset(84f, 82f),
        frontHand = Offset(85f, 102f),
        backKnee = Offset(34f, 89f),
        backFoot = Offset(19f, 101f),
        frontKnee = Offset(37f, 90f),
        frontFoot = Offset(22f, 102f),
        activeZone = ActiveZone.CHEST_ARMS
    )

    private fun pushUpBottomPose() = HumanPose(
        head = Offset(98f, 78f),
        neck = Offset(90f, 82f),
        shoulder = Offset(84f, 84f),
        hip = Offset(51f, 91f),
        backElbow = Offset(74f, 84f),
        backHand = Offset(81f, 101f),
        frontElbow = Offset(76f, 85f),
        frontHand = Offset(85f, 102f),
        backKnee = Offset(34f, 96f),
        backFoot = Offset(19f, 101f),
        frontKnee = Offset(37f, 96f),
        frontFoot = Offset(22f, 102f),
        activeZone = ActiveZone.CHEST_ARMS
    )

    private fun inclinePushUpTopPose() = HumanPose(
        head = Offset(88f, 36f),
        neck = Offset(82f, 43f),
        shoulder = Offset(78f, 47f),
        hip = Offset(52f, 69f),
        backElbow = Offset(82f, 60f),
        backHand = Offset(86f, 74f),
        frontElbow = Offset(85f, 61f),
        frontHand = Offset(89f, 74f),
        backKnee = Offset(36f, 85f),
        backFoot = Offset(20f, 101f),
        frontKnee = Offset(39f, 86f),
        frontFoot = Offset(24f, 102f),
        activeZone = ActiveZone.CHEST_ARMS,
        prop = PoseProp.INCLINE_BENCH
    )

    private fun inclinePushUpBottomPose() = HumanPose(
        head = Offset(94f, 52f),
        neck = Offset(87f, 57f),
        shoulder = Offset(82f, 61f),
        hip = Offset(54f, 78f),
        backElbow = Offset(74f, 66f),
        backHand = Offset(86f, 74f),
        frontElbow = Offset(76f, 67f),
        frontHand = Offset(89f, 74f),
        backKnee = Offset(37f, 90f),
        backFoot = Offset(20f, 101f),
        frontKnee = Offset(40f, 91f),
        frontFoot = Offset(24f, 102f),
        activeZone = ActiveZone.CHEST_ARMS,
        prop = PoseProp.INCLINE_BENCH
    )

    private fun plankHoldPose(breath: Float): HumanPose {
        val micro = (breath - 0.5f) * 1.4f
        return HumanPose(
            head = Offset(95f, 70f + micro),
            neck = Offset(88f, 73f + micro),
            shoulder = Offset(83f, 75f + micro),
            hip = Offset(51f, 84f + micro * 0.6f),
            backElbow = Offset(79f, 98f),
            backHand = Offset(92f, 99f),
            frontElbow = Offset(82f, 99f),
            frontHand = Offset(96f, 100f),
            backKnee = Offset(34f, 92f),
            backFoot = Offset(19f, 101f),
            frontKnee = Offset(37f, 93f),
            frontFoot = Offset(22f, 102f),
            activeZone = ActiveZone.CORE,
            isIsometric = true,
            breathPulse = breath
        )
    }

    private fun sidePlankHoldPose(breath: Float): HumanPose {
        val micro = (breath - 0.5f) * 1.3f
        return HumanPose(
            head = Offset(92f, 51f + micro),
            neck = Offset(85f, 56f + micro),
            shoulder = Offset(80f, 60f + micro),
            hip = Offset(53f, 78f + micro * 0.7f),
            backElbow = Offset(80f, 98f),
            backHand = Offset(92f, 99f),
            frontElbow = Offset(74f, 43f + micro),
            frontHand = Offset(72f, 24f + micro),
            backKnee = Offset(38f, 89f),
            backFoot = Offset(22f, 101f),
            frontKnee = Offset(40f, 87f),
            frontFoot = Offset(24f, 99f),
            activeZone = ActiveZone.CORE,
            isIsometric = true,
            breathPulse = breath
        )
    }

    private fun supermanHoldPose(breath: Float): HumanPose {
        val lift = (breath - 0.5f) * 2.2f
        return HumanPose(
            head = Offset(84f, 72f - lift),
            neck = Offset(78f, 78f - lift * 0.7f),
            shoulder = Offset(73f, 82f - lift * 0.5f),
            hip = Offset(48f, 91f),
            backElbow = Offset(88f, 72f - lift),
            backHand = Offset(102f, 64f - lift),
            frontElbow = Offset(90f, 75f - lift),
            frontHand = Offset(105f, 67f - lift),
            backKnee = Offset(32f, 84f - lift * 0.6f),
            backFoot = Offset(17f, 74f - lift),
            frontKnee = Offset(34f, 86f - lift * 0.6f),
            frontFoot = Offset(19f, 77f - lift),
            spineBend = Offset(0f, 6f),
            activeZone = ActiveZone.BACK_SHOULDERS,
            isIsometric = true,
            breathPulse = breath
        )
    }

    private fun frontStandClosedPose(zone: ActiveZone, prop: PoseProp = PoseProp.NONE) = HumanPose(
        head = Offset(60f, 23f),
        neck = Offset(60f, 32f),
        shoulder = Offset(60f, 37f),
        hip = Offset(60f, 64f),
        backElbow = Offset(47f, 52f),
        backHand = Offset(46f, 67f),
        frontElbow = Offset(73f, 52f),
        frontHand = Offset(74f, 67f),
        backKnee = Offset(55f, 84f),
        backFoot = Offset(54f, 102f),
        frontKnee = Offset(65f, 84f),
        frontFoot = Offset(66f, 102f),
        frontView = true,
        activeZone = zone,
        prop = prop
    )

    private fun jumpingJackOpenPose() = HumanPose(
        head = Offset(60f, 20f),
        neck = Offset(60f, 29f),
        shoulder = Offset(60f, 34f),
        hip = Offset(60f, 61f),
        backElbow = Offset(41f, 26f),
        backHand = Offset(48f, 12f),
        frontElbow = Offset(79f, 26f),
        frontHand = Offset(72f, 12f),
        backKnee = Offset(46f, 80f),
        backFoot = Offset(37f, 98f),
        frontKnee = Offset(74f, 80f),
        frontFoot = Offset(83f, 98f),
        frontView = true,
        activeZone = ActiveZone.LEGS_GLUTES
    )

    private fun jumpRopePose(phase01: Float): HumanPose {
        val jumpArc = sin(phase01 * PI.toFloat()).coerceAtLeast(0f) * 8.5f
        val wristSwing = sin(phase01 * 2f * PI.toFloat()) * 3.5f
        return HumanPose(
            head = Offset(60f, 25f - jumpArc),
            neck = Offset(60f, 34f - jumpArc),
            shoulder = Offset(60f, 39f - jumpArc),
            hip = Offset(60f, 65f - jumpArc),
            backElbow = Offset(46f, 52f - jumpArc),
            backHand = Offset(38f, 57f - jumpArc + wristSwing),
            frontElbow = Offset(74f, 52f - jumpArc),
            frontHand = Offset(82f, 57f - jumpArc + wristSwing),
            backKnee = Offset(55f, 83f - jumpArc * 1.05f),
            backFoot = Offset(54f, 100f - jumpArc * 1.15f),
            frontKnee = Offset(65f, 83f - jumpArc * 1.05f),
            frontFoot = Offset(66f, 100f - jumpArc * 1.15f),
            frontView = true,
            activeZone = ActiveZone.LEGS_GLUTES,
            prop = PoseProp.JUMP_ROPE,
            ropePhase = phase01
        )
    }

    private fun jogStridePose(rightForward: Boolean): HumanPose {
        val f = if (rightForward) 1f else -1f
        return HumanPose(
            head = Offset(64f, 23f),
            neck = Offset(62f, 32f),
            shoulder = Offset(60f, 37f),
            hip = Offset(56f, 64f),
            backElbow = Offset(60f - 10f * f, 50f),
            backHand = Offset(60f - 2f * f, 44f + 6f * f),
            frontElbow = Offset(60f + 10f * f, 50f),
            frontHand = Offset(60f + 20f * f, 44f - 6f * f),
            backKnee = Offset(56f - 14f * f, 79f),
            backFoot = Offset(56f - 26f * f, 94f + 4f * f),
            frontKnee = Offset(56f + 16f * f, 76f),
            frontFoot = Offset(56f + 18f * f, 97f - 3f * f),
            activeZone = ActiveZone.LEGS_GLUTES
        )
    }

    private fun walkStridePose(rightForward: Boolean): HumanPose {
        val f = if (rightForward) 1f else -1f
        return HumanPose(
            head = Offset(61f, 23f),
            neck = Offset(60f, 32f),
            shoulder = Offset(59f, 37f),
            hip = Offset(58f, 64f),
            backElbow = Offset(59f - 8f * f, 51f),
            backHand = Offset(59f - 13f * f, 62f),
            frontElbow = Offset(59f + 9f * f, 50f),
            frontHand = Offset(59f + 16f * f, 57f),
            backKnee = Offset(58f - 8f * f, 83f),
            backFoot = Offset(58f - 15f * f, 102f),
            frontKnee = Offset(58f + 9f * f, 82f),
            frontFoot = Offset(58f + 16f * f, 102f),
            activeZone = ActiveZone.LEGS_GLUTES
        )
    }

    private fun highKneePose(frontUp: Boolean): HumanPose {
        return if (frontUp) {
            HumanPose(
                head = Offset(58f, 22f),
                neck = Offset(58f, 31f),
                shoulder = Offset(58f, 36f),
                hip = Offset(56f, 63f),
                backElbow = Offset(70f, 47f),
                backHand = Offset(77f, 36f),
                frontElbow = Offset(46f, 51f),
                frontHand = Offset(44f, 62f),
                backKnee = Offset(55f, 83f),
                backFoot = Offset(53f, 102f),
                frontKnee = Offset(76f, 62f),
                frontFoot = Offset(74f, 84f),
                activeZone = ActiveZone.LEGS_GLUTES
            )
        } else {
            HumanPose(
                head = Offset(58f, 22f),
                neck = Offset(58f, 31f),
                shoulder = Offset(58f, 36f),
                hip = Offset(56f, 63f),
                backElbow = Offset(46f, 51f),
                backHand = Offset(44f, 62f),
                frontElbow = Offset(70f, 47f),
                frontHand = Offset(77f, 36f),
                backKnee = Offset(76f, 62f),
                backFoot = Offset(74f, 84f),
                frontKnee = Offset(55f, 83f),
                frontFoot = Offset(53f, 102f),
                activeZone = ActiveZone.LEGS_GLUTES
            )
        }
    }

    private fun boxingPunchPose(frontPunch: Boolean) = HumanPose(
        head = Offset(54f, 25f),
        neck = Offset(53f, 34f),
        shoulder = Offset(53f, 39f),
        hip = Offset(50f, 66f),
        backElbow = if (frontPunch) Offset(61f, 48f) else Offset(73f, 41f),
        backHand = if (frontPunch) Offset(64f, 35f) else Offset(92f, 39f),
        frontElbow = if (frontPunch) Offset(75f, 41f) else Offset(61f, 49f),
        frontHand = if (frontPunch) Offset(96f, 40f) else Offset(64f, 36f),
        backKnee = Offset(41f, 84f),
        backFoot = Offset(34f, 102f),
        frontKnee = Offset(63f, 83f),
        frontFoot = Offset(68f, 102f),
        activeZone = ActiveZone.CHEST_ARMS
    )

    private fun mountainClimberPose(frontKneeIn: Boolean) = HumanPose(
        head = Offset(94f, 55f),
        neck = Offset(87f, 60f),
        shoulder = Offset(82f, 63f),
        hip = Offset(48f, 75f),
        backElbow = Offset(80f, 82f),
        backHand = Offset(81f, 101f),
        frontElbow = Offset(84f, 82f),
        frontHand = Offset(85f, 102f),
        backKnee = if (frontKneeIn) Offset(33f, 88f) else Offset(66f, 77f),
        backFoot = if (frontKneeIn) Offset(18f, 101f) else Offset(56f, 96f),
        frontKnee = if (frontKneeIn) Offset(68f, 77f) else Offset(35f, 89f),
        frontFoot = if (frontKneeIn) Offset(58f, 96f) else Offset(20f, 102f),
        activeZone = ActiveZone.CORE
    )

    private fun burpeeStandReachPose() = HumanPose(
        head = Offset(58f, 27f),
        neck = Offset(58f, 36f),
        shoulder = Offset(58f, 41f),
        hip = Offset(58f, 66f),
        backElbow = Offset(62f, 25f),
        backHand = Offset(66f, 11f),
        frontElbow = Offset(64f, 26f),
        frontHand = Offset(69f, 12f),
        backKnee = Offset(56f, 84f),
        backFoot = Offset(55f, 102f),
        frontKnee = Offset(61f, 84f),
        frontFoot = Offset(61f, 102f),
        activeZone = ActiveZone.LEGS_GLUTES
    )

    private fun burpeeCrouchPose() = HumanPose(
        head = Offset(74f, 56f),
        neck = Offset(67f, 61f),
        shoulder = Offset(63f, 65f),
        hip = Offset(42f, 78f),
        backElbow = Offset(70f, 82f),
        backHand = Offset(76f, 101f),
        frontElbow = Offset(73f, 83f),
        frontHand = Offset(80f, 102f),
        backKnee = Offset(61f, 82f),
        backFoot = Offset(47f, 101f),
        frontKnee = Offset(65f, 83f),
        frontFoot = Offset(52f, 102f),
        activeZone = ActiveZone.LEGS_GLUTES
    )

    private fun abWheelNearPose() = HumanPose(
        head = Offset(64f, 48f),
        neck = Offset(58f, 55f),
        shoulder = Offset(54f, 60f),
        hip = Offset(38f, 77f),
        backElbow = Offset(61f, 77f),
        backHand = Offset(68f, 96f),
        frontElbow = Offset(64f, 78f),
        frontHand = Offset(71f, 97f),
        backKnee = Offset(39f, 99f),
        backFoot = Offset(20f, 100f),
        frontKnee = Offset(42f, 100f),
        frontFoot = Offset(23f, 101f),
        spineBend = Offset(0f, -4f),
        activeZone = ActiveZone.CORE,
        prop = PoseProp.AB_WHEEL
    )

    private fun abWheelExtendedPose() = HumanPose(
        head = Offset(82f, 64f),
        neck = Offset(75f, 70f),
        shoulder = Offset(70f, 73f),
        hip = Offset(47f, 85f),
        backElbow = Offset(84f, 84f),
        backHand = Offset(97f, 96f),
        frontElbow = Offset(87f, 85f),
        frontHand = Offset(99f, 97f),
        backKnee = Offset(39f, 99f),
        backFoot = Offset(20f, 100f),
        frontKnee = Offset(42f, 100f),
        frontFoot = Offset(23f, 101f),
        activeZone = ActiveZone.CORE,
        prop = PoseProp.AB_WHEEL
    )

    private fun reverseLungeDownPose() = HumanPose(
        head = Offset(60f, 34f),
        neck = Offset(60f, 43f),
        shoulder = Offset(60f, 48f),
        hip = Offset(58f, 73f),
        backElbow = Offset(54f, 61f),
        backHand = Offset(59f, 70f),
        frontElbow = Offset(56f, 62f),
        frontHand = Offset(63f, 70f),
        backKnee = Offset(40f, 96f),
        backFoot = Offset(22f, 99f),
        frontKnee = Offset(80f, 76f),
        frontFoot = Offset(81f, 102f),
        activeZone = ActiveZone.LEGS_GLUTES
    )

    private fun gluteBridgeDownPose() = HumanPose(
        head = Offset(26f, 93f),
        neck = Offset(34f, 95f),
        shoulder = Offset(40f, 96f),
        hip = Offset(66f, 96f),
        backElbow = Offset(52f, 98f),
        backHand = Offset(67f, 100f),
        frontElbow = Offset(54f, 99f),
        frontHand = Offset(70f, 101f),
        backKnee = Offset(82f, 72f),
        backFoot = Offset(88f, 101f),
        frontKnee = Offset(85f, 73f),
        frontFoot = Offset(92f, 102f),
        activeZone = ActiveZone.LEGS_GLUTES
    )

    private fun gluteBridgeUpPose() = HumanPose(
        head = Offset(26f, 93f),
        neck = Offset(34f, 94f),
        shoulder = Offset(40f, 93f),
        hip = Offset(67f, 68f),
        backElbow = Offset(52f, 98f),
        backHand = Offset(68f, 100f),
        frontElbow = Offset(54f, 99f),
        frontHand = Offset(71f, 101f),
        backKnee = Offset(85f, 72f),
        backFoot = Offset(88f, 101f),
        frontKnee = Offset(88f, 73f),
        frontFoot = Offset(92f, 102f),
        activeZone = ActiveZone.LEGS_GLUTES
    )

    private fun deadBugPose(frontExtends: Boolean) = HumanPose(
        head = Offset(32f, 93f),
        neck = Offset(39f, 95f),
        shoulder = Offset(46f, 95f),
        hip = Offset(72f, 95f),
        backElbow = if (frontExtends) Offset(46f, 76f) else Offset(33f, 84f),
        backHand = if (frontExtends) Offset(47f, 58f) else Offset(18f, 82f),
        frontElbow = if (frontExtends) Offset(33f, 84f) else Offset(46f, 76f),
        frontHand = if (frontExtends) Offset(18f, 82f) else Offset(47f, 58f),
        backKnee = if (frontExtends) Offset(88f, 92f) else Offset(73f, 70f),
        backFoot = if (frontExtends) Offset(104f, 90f) else Offset(90f, 69f),
        frontKnee = if (frontExtends) Offset(73f, 70f) else Offset(88f, 92f),
        frontFoot = if (frontExtends) Offset(90f, 69f) else Offset(104f, 90f),
        activeZone = ActiveZone.CORE
    )

    private fun catArchPose() = HumanPose(
        head = Offset(87f, 70f),
        neck = Offset(81f, 64f),
        shoulder = Offset(76f, 62f),
        hip = Offset(42f, 65f),
        backElbow = Offset(74f, 81f),
        backHand = Offset(75f, 101f),
        frontElbow = Offset(78f, 82f),
        frontHand = Offset(79f, 102f),
        backKnee = Offset(40f, 99f),
        backFoot = Offset(22f, 100f),
        frontKnee = Offset(44f, 100f),
        frontFoot = Offset(25f, 101f),
        spineBend = Offset(0f, -15f),
        activeZone = ActiveZone.BACK_SHOULDERS
    )

    private fun cowDipPose() = HumanPose(
        head = Offset(90f, 54f),
        neck = Offset(82f, 62f),
        shoulder = Offset(76f, 66f),
        hip = Offset(42f, 64f),
        backElbow = Offset(74f, 83f),
        backHand = Offset(75f, 101f),
        frontElbow = Offset(78f, 84f),
        frontHand = Offset(79f, 102f),
        backKnee = Offset(40f, 99f),
        backFoot = Offset(22f, 100f),
        frontKnee = Offset(44f, 100f),
        frontFoot = Offset(25f, 101f),
        spineBend = Offset(0f, 13f),
        activeZone = ActiveZone.BACK_SHOULDERS
    )

    private fun wgsDownPose() = HumanPose(
        head = Offset(80f, 55f),
        neck = Offset(74f, 61f),
        shoulder = Offset(69f, 65f),
        hip = Offset(48f, 76f),
        backElbow = Offset(74f, 83f),
        backHand = Offset(78f, 101f),
        frontElbow = Offset(76f, 84f),
        frontHand = Offset(80f, 94f),
        backKnee = Offset(34f, 89f),
        backFoot = Offset(19f, 101f),
        frontKnee = Offset(82f, 75f),
        frontFoot = Offset(84f, 102f),
        activeZone = ActiveZone.BACK_SHOULDERS
    )

    private fun wgsOpenPose() = HumanPose(
        head = Offset(78f, 49f),
        neck = Offset(72f, 57f),
        shoulder = Offset(68f, 61f),
        hip = Offset(48f, 75f),
        backElbow = Offset(73f, 82f),
        backHand = Offset(78f, 101f),
        frontElbow = Offset(68f, 42f),
        frontHand = Offset(70f, 22f),
        backKnee = Offset(34f, 89f),
        backFoot = Offset(19f, 101f),
        frontKnee = Offset(82f, 75f),
        frontFoot = Offset(84f, 102f),
        activeZone = ActiveZone.BACK_SHOULDERS
    )

    private fun bicepCurlDownPose() = frontStandClosedPose(ActiveZone.CHEST_ARMS, PoseProp.DUMBBELL_BOTH).copy(
        backElbow = Offset(46f, 54f),
        backHand = Offset(44f, 70f),
        frontElbow = Offset(74f, 54f),
        frontHand = Offset(76f, 70f)
    )

    private fun bicepCurlUpPose() = frontStandClosedPose(ActiveZone.CHEST_ARMS, PoseProp.DUMBBELL_BOTH).copy(
        backElbow = Offset(45f, 55f),
        backHand = Offset(46f, 38f),
        frontElbow = Offset(75f, 55f),
        frontHand = Offset(74f, 38f)
    )

    private fun shoulderPressDownPose() = frontStandClosedPose(ActiveZone.BACK_SHOULDERS, PoseProp.DUMBBELL_BOTH).copy(
        head = Offset(60f, 29f),
        neck = Offset(60f, 38f),
        shoulder = Offset(60f, 43f),
        hip = Offset(60f, 68f),
        backElbow = Offset(39f, 45f),
        backHand = Offset(38f, 31f),
        frontElbow = Offset(81f, 45f),
        frontHand = Offset(82f, 31f)
    )

    private fun shoulderPressUpPose() = frontStandClosedPose(ActiveZone.BACK_SHOULDERS, PoseProp.DUMBBELL_BOTH).copy(
        head = Offset(60f, 29f),
        neck = Offset(60f, 38f),
        shoulder = Offset(60f, 43f),
        hip = Offset(60f, 68f),
        backElbow = Offset(46f, 28f),
        backHand = Offset(48f, 13f),
        frontElbow = Offset(74f, 28f),
        frontHand = Offset(72f, 13f)
    )

    private fun bentRowDownPose() = HumanPose(
        head = Offset(87f, 39f),
        neck = Offset(80f, 45f),
        shoulder = Offset(74f, 49f),
        hip = Offset(46f, 64f),
        backElbow = Offset(72f, 66f),
        backHand = Offset(73f, 83f),
        frontElbow = Offset(75f, 67f),
        frontHand = Offset(76f, 85f),
        backKnee = Offset(52f, 82f),
        backFoot = Offset(47f, 101f),
        frontKnee = Offset(55f, 83f),
        frontFoot = Offset(51f, 102f),
        activeZone = ActiveZone.BACK_SHOULDERS,
        prop = PoseProp.DUMBBELL_FRONT_ONLY
    )

    private fun bentRowUpPose() = bentRowDownPose().copy(
        backElbow = Offset(59f, 48f),
        backHand = Offset(61f, 62f),
        frontElbow = Offset(61f, 49f),
        frontHand = Offset(64f, 64f)
    )

    private fun floorPressDownPose() = HumanPose(
        head = Offset(26f, 92f),
        neck = Offset(34f, 94f),
        shoulder = Offset(42f, 95f),
        hip = Offset(69f, 95f),
        backElbow = Offset(42f, 97f),
        backHand = Offset(45f, 78f),
        frontElbow = Offset(46f, 98f),
        frontHand = Offset(49f, 79f),
        backKnee = Offset(83f, 74f),
        backFoot = Offset(92f, 101f),
        frontKnee = Offset(86f, 75f),
        frontFoot = Offset(96f, 102f),
        activeZone = ActiveZone.CHEST_ARMS,
        prop = PoseProp.DUMBBELL_FRONT_ONLY
    )

    private fun floorPressUpPose() = floorPressDownPose().copy(
        backElbow = Offset(43f, 74f),
        backHand = Offset(45f, 53f),
        frontElbow = Offset(46f, 75f),
        frontHand = Offset(48f, 54f)
    )

    private fun rdlStandPose() = standSidePose(ActiveZone.LEGS_GLUTES, armsForward = false).copy(
        backElbow = Offset(60f, 52f),
        backHand = Offset(64f, 68f),
        frontElbow = Offset(62f, 53f),
        frontHand = Offset(66f, 69f),
        prop = PoseProp.DUMBBELL_FRONT_ONLY
    )

    private fun rdlHingePose() = HumanPose(
        head = Offset(88f, 42f),
        neck = Offset(81f, 47f),
        shoulder = Offset(75f, 50f),
        hip = Offset(44f, 63f),
        backElbow = Offset(73f, 68f),
        backHand = Offset(72f, 86f),
        frontElbow = Offset(76f, 69f),
        frontHand = Offset(75f, 87f),
        backKnee = Offset(51f, 82f),
        backFoot = Offset(49f, 101f),
        frontKnee = Offset(54f, 83f),
        frontFoot = Offset(53f, 102f),
        activeZone = ActiveZone.LEGS_GLUTES,
        prop = PoseProp.DUMBBELL_FRONT_ONLY
    )

    private fun lateralRaiseDownPose() = frontStandClosedPose(ActiveZone.BACK_SHOULDERS, PoseProp.DUMBBELL_BOTH).copy(
        backElbow = Offset(45f, 54f),
        backHand = Offset(43f, 69f),
        frontElbow = Offset(75f, 54f),
        frontHand = Offset(77f, 69f)
    )

    private fun lateralRaiseUpPose() = frontStandClosedPose(ActiveZone.BACK_SHOULDERS, PoseProp.DUMBBELL_BOTH).copy(
        backElbow = Offset(34f, 40f),
        backHand = Offset(19f, 40f),
        frontElbow = Offset(86f, 40f),
        frontHand = Offset(101f, 40f)
    )

    private fun tricepDownPose() = frontStandClosedPose(ActiveZone.CHEST_ARMS, PoseProp.DUMBBELL_GOBLET).copy(
        head = Offset(60f, 30f),
        neck = Offset(60f, 39f),
        shoulder = Offset(60f, 44f),
        hip = Offset(60f, 68f),
        backElbow = Offset(51f, 24f),
        backHand = Offset(60f, 33f),
        frontElbow = Offset(69f, 24f),
        frontHand = Offset(60f, 33f)
    )

    private fun tricepUpPose() = frontStandClosedPose(ActiveZone.CHEST_ARMS, PoseProp.DUMBBELL_GOBLET).copy(
        head = Offset(60f, 30f),
        neck = Offset(60f, 39f),
        shoulder = Offset(60f, 44f),
        hip = Offset(60f, 68f),
        backElbow = Offset(53f, 26f),
        backHand = Offset(59f, 12f),
        frontElbow = Offset(67f, 26f),
        frontHand = Offset(61f, 12f)
    )
}
