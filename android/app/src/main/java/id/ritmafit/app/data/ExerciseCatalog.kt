package id.ritmafit.app.data

import id.ritmafit.app.model.DaySchedule
import id.ritmafit.app.model.ExerciseCategory
import id.ritmafit.app.model.ExerciseDef
import id.ritmafit.app.model.MuscleGroup
import id.ritmafit.app.model.PresetStep
import id.ritmafit.app.model.RoutinePreset
import id.ritmafit.app.model.SessionTimelineStep
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Katalog 20 gerakan inti offline + 5 preset rutinitas + jadwal mingguan bawaan.
 */
object ExerciseCatalog {

    val exercises: List<ExerciseDef> = listOf(
        // === KARDIO (8) ===
        ExerciseDef(
            id = "jump-rope",
            name = "Jump Rope / Skipping",
            category = ExerciseCategory.KARDIO,
            met = 10.0,
            metNote = "Skipping ritme sedang–cepat",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.BETIS, MuscleGroup.PAHA),
            secondaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.LENGAN, MuscleGroup.CORE),
            equipment = "Tali skipping (atau simulasi)",
            difficulty = "Menengah",
            steps = listOf(
                "Pegang gagang tali sejajar pinggul, siku dekat rusuk.",
                "Putar tali dengan pergelangan tangan, bukan ayunan bahu lebar.",
                "Lompat rendah 2–3 cm dan mendarat lembut di bola kaki."
            ),
            cue = "Lutut sedikit menekuk dan napas ritmis."
        ),
        ExerciseDef(
            id = "jogging-lari",
            name = "Jogging / Lari",
            category = ExerciseCategory.KARDIO,
            met = 8.3,
            metNote = "Jogging santai ~7:15/km",
            indoor = false, rainyDay = false, unilateral = false,
            defaultWorkSec = 300, defaultRestSec = 60,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.BETIS, MuscleGroup.GLUTE),
            secondaryMuscles = listOf(MuscleGroup.CORE),
            equipment = "Sepatu lari",
            difficulty = "Semua Level",
            steps = listOf(
                "Tegakkan postur tubuh dengan condong sangat ringan ke depan.",
                "Ayunkan lengan 90° sejajar badan.",
                "Gunakan ritme bicara (masih bisa kalimat pendek)."
            ),
            cue = "Langkah pendek & ritme stabil mengurangi benturan lutut."
        ),
        ExerciseDef(
            id = "brisk-walk",
            name = "Brisk Walk",
            category = ExerciseCategory.KARDIO,
            met = 4.3,
            metNote = "Jalan cepat ~5.6 km/jam",
            indoor = false, rainyDay = false, unilateral = false,
            defaultWorkSec = 600, defaultRestSec = 0,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.BETIS),
            secondaryMuscles = listOf(MuscleGroup.GLUTE, MuscleGroup.CORE),
            equipment = "Tanpa alat",
            difficulty = "Pemula",
            steps = listOf(
                "Berjalan mantap hingga napas sedikit meningkat.",
                "Dorong langkah dari tumit ke jari kaki secara mulus.",
                "Ayunkan tangan aktif untuk menjaga tempo."
            ),
            cue = "Pilihan ramah sendi untuk pembakaran harian."
        ),
        ExerciseDef(
            id = "high-knees",
            name = "High Knees",
            category = ExerciseCategory.KARDIO,
            met = 8.0,
            metNote = "Lari di tempat lutut tinggi",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 35, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.BETIS, MuscleGroup.GLUTE),
            equipment = "Tanpa alat",
            difficulty = "Menengah",
            steps = listOf(
                "Berdiri tegak, aktifkan perut bawah.",
                "Angkat lutut bergantian setinggi pinggang dengan cepat.",
                "Imbangi dengan ayunan tangan aktif."
            ),
            cue = "Turunkan ke march cepat jika butuh low-impact."
        ),
        ExerciseDef(
            id = "jumping-jacks",
            name = "Jumping Jacks",
            category = ExerciseCategory.KARDIO,
            met = 7.5,
            metNote = "Kalistenik kardio tempo sedang",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.BETIS, MuscleGroup.BAHU),
            secondaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.CORE, MuscleGroup.LENGAN),
            equipment = "Tanpa alat",
            difficulty = "Pemula",
            steps = listOf(
                "Mulai kaki rapat dan tangan di samping tubuh.",
                "Lompat buka kaki selebar bahu sambil angkat lengan ke atas.",
                "Kembali ke awal dengan pendaratan ringan."
            ),
            cue = "Rilekskan bahu agar tidak tegang."
        ),
        ExerciseDef(
            id = "shadow-boxing",
            name = "Shadow Boxing",
            category = ExerciseCategory.KARDIO,
            met = 7.8,
            metNote = "Kombinasi pukulan ritme aktif",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 60, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.LENGAN, MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.BETIS, MuscleGroup.PAHA),
            equipment = "Tanpa alat",
            difficulty = "Semua Level",
            steps = listOf(
                "Kuda-kuda ringan, kepalan tangan melindungi dagu.",
                "Kombinasikan jab–cross–hook dengan rotasi pinggul.",
                "Selipkan langkah kecil di antara kombinasi."
            ),
            cue = "Jangan kunci siku penuh saat memukul."
        ),
        ExerciseDef(
            id = "mountain-climbers",
            name = "Mountain Climbers",
            category = ExerciseCategory.KARDIO,
            met = 8.2,
            metNote = "Kardio plank dinamis",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 35, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.BAHU),
            secondaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.DADA, MuscleGroup.LENGAN),
            equipment = "Matras (opsional)",
            difficulty = "Menengah",
            steps = listOf(
                "Mulai high plank, tangan tepat di bawah bahu.",
                "Tarik lutut kanan ke dada lalu ganti kiri ritmis.",
                "Jaga pinggul sejajar dan stabil."
            ),
            cue = "Tekan telapak tangan kuat ke lantai."
        ),
        ExerciseDef(
            id = "burpee-low-impact",
            name = "Burpee Low-Impact",
            category = ExerciseCategory.KARDIO,
            met = 6.5,
            metNote = "Burpee langkah tanpa lompat keras",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.DADA, MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.LENGAN, MuscleGroup.GLUTE),
            equipment = "Tanpa alat",
            difficulty = "Semua Level",
            steps = listOf(
                "Jongkok dan letakkan telapak tangan di lantai.",
                "Langkahkan kaki satu per satu ke posisi plank.",
                "Langkahkan kembali ke depan lalu berdiri tegak."
            ),
            cue = "Ramah lutut & minim suara di dalam kamar."
        ),

        // === KEKUATAN & CORE (10) ===
        ExerciseDef(
            id = "tummy-trimmer",
            name = "Tummy Trimmer / Ab Roller",
            category = ExerciseCategory.KEKUATAN,
            met = 5.5,
            metNote = "Penguatan core dengan resistensi/rollout",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.BAHU, MuscleGroup.LENGAN),
            equipment = "Tummy trimmer / ab roller",
            difficulty = "Menengah",
            steps = listOf(
                "Kunci perut (brace) dan selipkan tulang ekor sedikit masuk.",
                "Tarik/dorong perlahan sesuai rentang aman pinggang.",
                "Tahan 1 detik di puncak lalu kembali terkontrol."
            ),
            cue = "Hentikan ekstensi bila pinggang mulai melengkung."
        ),
        ExerciseDef(
            id = "push-up",
            name = "Push-Up",
            category = ExerciseCategory.KEKUATAN,
            met = 5.0,
            metNote = "Latihan dorong berat badan standar",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.DADA, MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.CORE),
            equipment = "Tanpa alat",
            difficulty = "Menengah",
            steps = listOf(
                "Posisi plank kokoh, tangan sedikit lebih lebar dari bahu.",
                "Turunkan dada dekat lantai, siku miring ±45°.",
                "Dorong kembali hingga lengan lurus stabil."
            ),
            cue = "Garis lurus dari kepala hingga tumit."
        ),
        ExerciseDef(
            id = "incline-knee-push-up",
            name = "Incline / Knee Push-Up",
            category = ExerciseCategory.KEKUATAN,
            met = 3.8,
            metNote = "Push-up progresif pemula",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.DADA, MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.CORE),
            equipment = "Matras / kursi kokoh",
            difficulty = "Pemula",
            steps = listOf(
                "Letakkan tangan di bidang tinggi atau bertumpu pada lutut.",
                "Jaga perut aktif agar pinggul tidak turun.",
                "Turunkan dada terkontrol dan dorong naik."
            ),
            cue = "Progresi ideal sebelum push-up penuh."
        ),
        ExerciseDef(
            id = "bodyweight-squat",
            name = "Bodyweight Squat",
            category = ExerciseCategory.KEKUATAN,
            met = 5.0,
            metNote = "Kekuatan kaki dasar terkontrol",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.GLUTE),
            secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.BETIS),
            equipment = "Tanpa alat",
            difficulty = "Semua Level",
            steps = listOf(
                "Buka kaki selebar bahu, jari sedikit mengarah keluar.",
                "Dorong pinggul ke belakang sambil tekuk lutut.",
                "Dorong tumit dan telapak untuk berdiri kembali."
            ),
            cue = "Dada terbuka dan tumpuan merata di kedua kaki."
        ),
        ExerciseDef(
            id = "reverse-lunge",
            name = "Reverse Lunge",
            category = ExerciseCategory.KEKUATAN,
            met = 4.8,
            metNote = "Kekuatan kaki unilateral",
            indoor = true, rainyDay = true, unilateral = true,
            defaultWorkSec = 40, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.GLUTE),
            secondaryMuscles = listOf(MuscleGroup.BETIS, MuscleGroup.CORE),
            equipment = "Tanpa alat",
            difficulty = "Menengah",
            steps = listOf(
                "Langkahkan satu kaki ke belakang dengan kontrol.",
                "Turunkan lutut belakang hampir menyentuh lantai (~90°).",
                "Dorong kaki depan untuk kembali berdiri."
            ),
            cue = "Timer otomatis membagi sisi kiri dan kanan."
        ),
        ExerciseDef(
            id = "glute-bridge",
            name = "Glute Bridge",
            category = ExerciseCategory.KEKUATAN,
            met = 3.8,
            metNote = "Aktivasi glute dan rantai belakang",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.GLUTE),
            secondaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.PUNGGUNG, MuscleGroup.CORE),
            equipment = "Matras",
            difficulty = "Pemula",
            steps = listOf(
                "Telentang, lutut ditekuk, tumit dekat bokong.",
                "Angkat pinggul hingga lutut–pinggul–bahu segaris.",
                "Tahan 2 detik lalu turunkan perlahan."
            ),
            cue = "Dorong lewat tumit, hindari lengkungan berlebih."
        ),
        ExerciseDef(
            id = "plank",
            name = "Plank",
            category = ExerciseCategory.KEKUATAN,
            met = 3.5,
            metNote = "Isometrik stabilisasi inti",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.PUNGGUNG, MuscleGroup.GLUTE),
            equipment = "Matras",
            difficulty = "Semua Level",
            steps = listOf(
                "Bertumpu pada lengan bawah, siku di bawah bahu.",
                "Kencangkan perut, paha, dan bokong segaris.",
                "Bernapas teratur tanpa menahan napas."
            ),
            cue = "Kualitas garis tubuh lebih penting dari durasi."
        ),
        ExerciseDef(
            id = "side-plank",
            name = "Side Plank",
            category = ExerciseCategory.KEKUATAN,
            met = 3.5,
            metNote = "Stabilisasi oblique kiri/kanan",
            indoor = true, rainyDay = true, unilateral = true,
            defaultWorkSec = 30, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.GLUTE),
            equipment = "Matras",
            difficulty = "Menengah",
            steps = listOf(
                "Berbaring miring, siku bawah sejajar bahu.",
                "Angkat pinggul hingga badan lurus.",
                "Tahan lalu ganti sisi saat chime berbunyi."
            ),
            cue = "Tekuk lutut bawah untuk variasi lebih ringan."
        ),
        ExerciseDef(
            id = "dead-bug",
            name = "Dead Bug",
            category = ExerciseCategory.KEKUATAN,
            met = 3.5,
            metNote = "Kontrol core anti-ekstensi",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.BAHU),
            equipment = "Matras",
            difficulty = "Pemula",
            steps = listOf(
                "Telentang, lengan ke atas dan lutut menekuk 90°.",
                "Tempelkan punggung bawah lembut ke matras.",
                "Turunkan tangan kanan & kaki kiri bergantian."
            ),
            cue = "Embuskan napas pelan saat memanjangkan tungkai."
        ),
        ExerciseDef(
            id = "superman-hold",
            name = "Superman Hold",
            category = ExerciseCategory.KEKUATAN,
            met = 3.2,
            metNote = "Penguatan punggung bawah & postur",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 35, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.GLUTE),
            secondaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.CORE),
            equipment = "Matras",
            difficulty = "Pemula",
            steps = listOf(
                "Berbaring tengkurap, lengan lurus ke depan.",
                "Angkat dada, lengan, dan paha ringan dari lantai.",
                "Pandangan ke bawah agar leher tetap netral."
            ),
            cue = "Tahan terkontrol lalu turunkan tenang."
        ),

        // === MOBILITAS & COOLDOWN (2) ===
        ExerciseDef(
            id = "cat-cow",
            name = "Cat-Cow Stretch",
            category = ExerciseCategory.MOBILITAS,
            met = 2.5,
            metNote = "Mobilitas tulang belakang",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 50, defaultRestSec = 10,
            primaryMuscles = listOf(MuscleGroup.PUNGGUNG),
            secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.BAHU),
            equipment = "Matras",
            difficulty = "Pemula",
            steps = listOf(
                "Posisi merangkak, tangan di bawah bahu.",
                "Tarik napas saat melengkungkan punggung turun (Cow).",
                "Embuskan napas saat membulatkan punggung atas (Cat)."
            ),
            cue = "Sinkronkan dengan ritme napas 4 detik."
        ),
        ExerciseDef(
            id = "worlds-greatest-stretch",
            name = "World's Greatest Stretch",
            category = ExerciseCategory.MOBILITAS,
            met = 2.8,
            metNote = "Mobilitas pinggul & rotasi dada",
            indoor = true, rainyDay = true, unilateral = true,
            defaultWorkSec = 45, defaultRestSec = 15,
            primaryMuscles = listOf(MuscleGroup.GLUTE, MuscleGroup.PAHA, MuscleGroup.PUNGGUNG),
            secondaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.CORE, MuscleGroup.BETIS),
            equipment = "Matras (opsional)",
            difficulty = "Semua Level",
            steps = listOf(
                "Dari lunge panjang, taruh tangan berlawanan di samping kaki depan.",
                "Putar dada ke arah lutut depan dan raih tangan ke atas.",
                "Tahan 2–3 napas sebelum beralih sisi otomatis."
            ),
            cue = "Cocok untuk pemanasan lari atau pelemasan sore."
        ),
        // === Latihan Dumbbell ===
        ExerciseDef(
            id = "dumbbell-bicep-curl",
            name = "Dumbbell Bicep Curl",
            category = ExerciseCategory.KEKUATAN,
            met = 3.5,
            metNote = "Latihan lengan beban sedang",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.BAHU),
            equipment = "Sepasang dumbbell",
            difficulty = "Pemula",
            steps = listOf(
                "Berdiri tegak dengan siku rapat di sisi tubuh, telapak tangan menghadap depan.",
                "Angkat kedua dumbbell ke arah bahu tanpa mengayunkan punggung.",
                "Turunkan perlahan selama 2–3 detik ke posisi awal."
            ),
            cue = "Kunci bahu dan bahu atas tetap diam; fokus di otot lengan."
        ),
        ExerciseDef(
            id = "dumbbell-shoulder-press",
            name = "Dumbbell Shoulder Press",
            category = ExerciseCategory.KEKUATAN,
            met = 4.2,
            metNote = "Tekanan bahu vertikal beban sedang",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.CORE),
            equipment = "Sepasang dumbbell",
            difficulty = "Menengah",
            steps = listOf(
                "Pegang dumbbell sejajar telinga, siku sedikit di depan garis bahu.",
                "Dorong ke atas hingga lengan hampir lurus sambil mengencangkan perut.",
                "Turunkan terkendali kembali ke sejajar telinga."
            ),
            cue = "Jangan melengkungkan punggung bawah saat mendorong beban."
        ),
        ExerciseDef(
            id = "dumbbell-bent-over-row",
            name = "Dumbbell Bent-Over Row",
            category = ExerciseCategory.KEKUATAN,
            met = 4.8,
            metNote = "Tarikan punggung beban majemuk",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.CORE),
            equipment = "Sepasang dumbbell",
            difficulty = "Menengah",
            steps = listOf(
                "Tekuk pinggul ke depan ±45°, punggung lurus, lutut sedikit ditekuk.",
                "Tarik kedua dumbbell ke arah pinggang sambil merapatkan tulang belikat.",
                "Tahan sejenak di atas lalu turunkan perlahan."
            ),
            cue = "Pandangan ke lantai depan agar leher tetap netral."
        ),
        ExerciseDef(
            id = "dumbbell-floor-press",
            name = "Dumbbell Floor Press",
            category = ExerciseCategory.KEKUATAN,
            met = 4.5,
            metNote = "Dorongan dada aman tanpa bench",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.DADA, MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.BAHU),
            equipment = "Sepasang dumbbell + matras",
            difficulty = "Pemula",
            steps = listOf(
                "Berbaring telentang dengan lutut ditekuk, siku di lantai membentuk sudut ±45°.",
                "Dorong kedua dumbbell lurus ke atas dada sampai lengan lurus.",
                "Turunkan terkendali hingga bagian belakang lengan menyentuh lantai."
            ),
            cue = "Jeda 1 detik di lantai untuk menjaga bahu tetap aman."
        ),
        ExerciseDef(
            id = "dumbbell-goblet-squat",
            name = "Dumbbell Goblet Squat",
            category = ExerciseCategory.KEKUATAN,
            met = 5.5,
            metNote = "Squat beban depan kaki & inti",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 30,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.GLUTE),
            secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG),
            equipment = "1 dumbbell",
            difficulty = "Menengah",
            steps = listOf(
                "Pegang satu dumbbell vertikal di depan dada dengan kedua tangan.",
                "Turunkan pinggul ke belakang dan bawah dengan dada tetap tegak.",
                "Dorong lantai lewat tumit untuk berdiri kembali."
            ),
            cue = "Jaga lutut sejajar dengan arah ujung jari kaki."
        ),
        ExerciseDef(
            id = "dumbbell-rdl",
            name = "Dumbbell Romanian Deadlift",
            category = ExerciseCategory.KEKUATAN,
            met = 5.0,
            metNote = "Hip hinge paha belakang & glute",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.GLUTE, MuscleGroup.PAHA, MuscleGroup.PUNGGUNG),
            secondaryMuscles = listOf(MuscleGroup.CORE),
            equipment = "Sepasang dumbbell",
            difficulty = "Menengah",
            steps = listOf(
                "Berdiri dengan kaki selebar bahu, pegang dumbbell di depan paha.",
                "Dorong pinggul ke belakang sambil meluncurkan dumbbell dekat tulang kering.",
                "Berhenti saat punggung bawah masih lurus dan terasa tarikan hamstring, lalu naik."
            ),
            cue = "Fokus mendorong pinggul ke belakang, bukan membungkukkan punggung."
        ),
        ExerciseDef(
            id = "dumbbell-lateral-raise",
            name = "Dumbbell Lateral Raise",
            category = ExerciseCategory.KEKUATAN,
            met = 3.5,
            metNote = "Isolasi bahu samping",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 35, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.BAHU),
            secondaryMuscles = listOf(MuscleGroup.LENGAN),
            equipment = "Sepasang dumbbell ringan",
            difficulty = "Pemula",
            steps = listOf(
                "Berdiri tegak dengan dumbbell di samping paha dan siku sedikit ditekuk.",
                "Angkat lengan ke samping hingga sejajar bahu.",
                "Turunkan perlahan tanpa menjatuhkan beban."
            ),
            cue = "Pakai beban ringan agar tidak mengangkat bahu ke telinga."
        ),
        ExerciseDef(
            id = "dumbbell-tricep-extension",
            name = "Dumbbell Tricep Extension",
            category = ExerciseCategory.KEKUATAN,
            met = 3.5,
            metNote = "Isolasi lengan belakang",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 20,
            primaryMuscles = listOf(MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.CORE),
            equipment = "1 dumbbell",
            difficulty = "Pemula",
            steps = listOf(
                "Pegang satu dumbbell di atas kepala dengan kedua tangan.",
                "Tekuk siku untuk menurunkan dumbbell ke belakang kepala sambil menjaga siku diam.",
                "Luruskan kembali ke atas dengan kontrol."
            ),
            cue = "Jaga siku tetap dekat ke sisi kepala."
        ),
        // ==================== MOBILITAS & PEREGANGAN TAMBAHAN ====================
        ExerciseDef(
            id = "childs-pose",
            name = "Child's Pose",
            category = ExerciseCategory.MOBILITAS,
            met = 2.0,
            metNote = "Compendium 02101 — peregangan restoratif punggung & bahu",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 50, defaultRestSec = 10,
            primaryMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.BAHU),
            secondaryMuscles = listOf(MuscleGroup.GLUTE),
            equipment = "Matras",
            difficulty = "Pemula",
            steps = listOf(
                "Berlutut di matras lalu turunkan bokong mendekati tumit.",
                "Panjangkan kedua lengan lurus ke depan dan istirahatkan dahi di lantai.",
                "Tarik napas dalam perlahan untuk melemaskan punggung bawah & bahu."
            ),
            cue = "Rilekskan bahu dan leher, rasakan punggung bawah memanjang."
        ),
        ExerciseDef(
            id = "bird-dog",
            name = "Bird-Dog",
            category = ExerciseCategory.MOBILITAS,
            met = 3.0,
            metNote = "Stabilitas tulang belakang & aktivasi core lembut",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 15,
            primaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG),
            secondaryMuscles = listOf(MuscleGroup.GLUTE, MuscleGroup.BAHU),
            equipment = "Matras",
            difficulty = "Pemula",
            steps = listOf(
                "Mulai dari posisi merangkak (tangan sejajar bahu, lutut sejajar pinggul).",
                "Luruskan lengan kanan ke depan bersamaan dengan kaki kiri ke belakang.",
                "Tahan 1 detik tanpa memiringkan pinggul, kembali ke tengah, lalu ganti sisi."
            ),
            cue = "Bayangkan ada gelas air di punggungmu agar pinggul tetap rata."
        ),
        ExerciseDef(
            id = "standing-hamstring-stretch",
            name = "Standing Hamstring Stretch",
            category = ExerciseCategory.MOBILITAS,
            met = 2.3,
            metNote = "Peregangan paha belakang & betis ramah sendi",
            indoor = true, rainyDay = true, unilateral = true,
            defaultWorkSec = 35, defaultRestSec = 10,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.BETIS),
            secondaryMuscles = listOf(MuscleGroup.PUNGGUNG),
            equipment = "Tanpa alat",
            difficulty = "Pemula",
            steps = listOf(
                "Berdiri tegak lalu langkahkan satu tumit ke depan dengan kaki lurus dan jari mengarah ke atas.",
                "Tekuk sedikit lutut kaki tumpuan sambil condongkan tubuh ke depan dari pinggul.",
                "Tahan tarikan lembut di belakang paha sambil bernapas tenang."
            ),
            cue = "Jaga punggung tetap rata, jangan memaksa tangan menyentuh lantai."
        ),
        ExerciseDef(
            id = "shoulder-arm-stretch",
            name = "Peregangan Bahu & Dada",
            category = ExerciseCategory.MOBILITAS,
            met = 2.2,
            metNote = "Pelemasan bahu & dada bagi pekerja duduk lama",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 10,
            primaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.DADA),
            secondaryMuscles = listOf(MuscleGroup.LENGAN, MuscleGroup.PUNGGUNG),
            equipment = "Tanpa alat",
            difficulty = "Pemula",
            steps = listOf(
                "Berdiri atau duduk tegak, rentangkan kedua tangan lebar ke samping sambil membuka dada.",
                "Tarik tulang belikat perlahan ke belakang lalu bawa lengan menyilang lembut di depan dada.",
                "Ulangi buka-tutup pelan mengikuti ritme napas tanpa menyentak."
            ),
            cue = "Jauhkan bahu dari telinga, fokus membuka area dada depan."
        ),
        // ==================== KEKUATAN TANPA ALAT TAMBAHAN ====================
        ExerciseDef(
            id = "chair-tricep-dip",
            name = "Chair Tricep Dip",
            category = ExerciseCategory.KEKUATAN,
            met = 4.5,
            metNote = "Kekuatan lengan belakang & dada pakai kursi kokoh",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 35, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.LENGAN, MuscleGroup.DADA),
            secondaryMuscles = listOf(MuscleGroup.BAHU),
            equipment = "Kursi kokoh / tepi tempat tidur",
            difficulty = "Pemula",
            steps = listOf(
                "Letakkan kedua telapak tangan di tepi kursi kokoh, jari menghadap ke depan, lutut ditekuk.",
                "Turunkan pinggul perlahan di dekat tepi kursi hingga siku menekuk sekitar 90°.",
                "Dorong kembali naik menggunakan otot belakang lengan (tricep)."
            ),
            cue = "Jaga punggung dekat dengan kursi, jangan biarkan bahu naik ke telinga."
        ),
        ExerciseDef(
            id = "pike-push-up",
            name = "Pike Push-Up",
            category = ExerciseCategory.KEKUATAN,
            met = 5.0,
            metNote = "Penguatan bahu & tricep tanpa dumbbell",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 35, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.BAHU, MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.DADA, MuscleGroup.CORE),
            equipment = "Tanpa alat",
            difficulty = "Menengah",
            steps = listOf(
                "Dari posisi push-up, angkat pinggul tinggi ke atas membentuk huruf V terbalik.",
                "Tekuk siku untuk menurunkan bagian atas kepala mendekati lantai di antara kedua tangan.",
                "Dorong kembali ke atas hingga lengan lurus."
            ),
            cue = "Arahkan pandangan ke kaki dan tekuk siku sedikit ke belakang."
        ),
        ExerciseDef(
            id = "wall-sit",
            name = "Wall Sit",
            category = ExerciseCategory.KEKUATAN,
            met = 3.8,
            metNote = "Isometrik paha depan ramah lutut",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 40, defaultRestSec = 25,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.GLUTE),
            secondaryMuscles = listOf(MuscleGroup.BETIS, MuscleGroup.CORE),
            equipment = "Dinding kokoh",
            difficulty = "Pemula",
            steps = listOf(
                "Sandarkan punggung rata ke dinding dengan kaki melangkah maju sekitar 45 cm.",
                "Turunkan badan hingga lutut menekuk mendekati 90° seperti duduk di kursi tak terlihat.",
                "Tahan posisi sambil menekan tumit kuat ke lantai dan bernapas teratur."
            ),
            cue = "Jaga lutut sejajar di atas pergelangan kaki, jangan bertumpu di paha."
        ),
        ExerciseDef(
            id = "standing-calf-raise",
            name = "Standing Calf Raise",
            category = ExerciseCategory.KEKUATAN,
            met = 3.5,
            metNote = "Penguatan otot betis & stabilitas pergelangan kaki",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 45, defaultRestSec = 15,
            primaryMuscles = listOf(MuscleGroup.BETIS),
            secondaryMuscles = listOf(MuscleGroup.PAHA),
            equipment = "Tanpa alat",
            difficulty = "Pemula",
            steps = listOf(
                "Berdiri tegak dengan kaki selebar pinggul (boleh berpegangan ringan ke dinding).",
                "Angkat tumit setinggi mungkin bertumpu di ujung kaki dan tahan 1 detik di puncak.",
                "Turunkan tumit perlahan ke lantai tanpa menghentak."
            ),
            cue = "Naik penuh dengan kontrol dan rasakan kontraksi kuat di betis."
        ),
        // ==================== OLAHRAGA UMUM (CATAT MANUAL & KATALOG) ====================
        ExerciseDef(
            id = "cycling",
            name = "Bersepeda",
            category = ExerciseCategory.KARDIO,
            met = 6.8,
            metNote = "Compendium 01015 — bersepeda santai–moderat (16–19 km/jam)",
            indoor = false, rainyDay = false, unilateral = false,
            defaultWorkSec = 1800, defaultRestSec = 0,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.BETIS),
            secondaryMuscles = listOf(MuscleGroup.GLUTE, MuscleGroup.CORE),
            equipment = "Sepeda / sepeda statis",
            difficulty = "Pemula",
            steps = listOf(
                "Atur tinggi sadel agar lutut sedikit menekuk saat pedal di titik terbawah.",
                "Kayuh dengan irama stabil (cadence nyaman) dan bahu rileks.",
                "Bisa dicatat bersama jarak tempuh lewat Catat Latihan Manual."
            ),
            cue = "Kayuhan ringan dan cepat lebih ramah lutut dibanding gigi terlalu berat."
        ),
        ExerciseDef(
            id = "badminton",
            name = "Bulu Tangkis (Badminton)",
            category = ExerciseCategory.KARDIO,
            met = 5.5,
            metNote = "Compendium 15030 — permainan bulu tangkis rekreasional/umum",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 1800, defaultRestSec = 0,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.BAHU, MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.BETIS, MuscleGroup.CORE),
            equipment = "Raket & shuttlecock",
            difficulty = "Pemula",
            steps = listOf(
                "Lakukan pemanasan bahu, pergelangan tangan, dan lutut 5 menit sebelum bermain.",
                "Jaga posisi siap dengan lutut sedikit tekuk untuk langkah cepat ke segala arah.",
                "Catat total durasi bermain aktif lewat Catat Latihan Manual."
            ),
            cue = "Gunakan langkah kaki ringan agar pukulan lebih bertenaga dan minim cedera."
        ),
        ExerciseDef(
            id = "swimming",
            name = "Berenang",
            category = ExerciseCategory.KARDIO,
            met = 7.0,
            metNote = "Compendium 18310 — berenang gaya bebas/dada tempo moderat",
            indoor = false, rainyDay = false, unilateral = false,
            defaultWorkSec = 1800, defaultRestSec = 0,
            primaryMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.BAHU, MuscleGroup.LENGAN),
            secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.PAHA),
            equipment = "Kolam renang",
            difficulty = "Pemula",
            steps = listOf(
                "Mulai dengan 2–4 lintasan pelan untuk adaptasi napas dan suhu air.",
                "Jaga tubuh tetap mendatar (streamline) dengan kayuhan lengan panjang & teratur.",
                "Olahraga low-impact terbaik untuk melatih seluruh tubuh tanpa membebani sendi."
            ),
            cue = "Hembuskan napas perlahan di dalam air agar ritme renang tetap tenang."
        ),
        ExerciseDef(
            id = "futsal-soccer",
            name = "Futsal / Sepak Bola",
            category = ExerciseCategory.KARDIO,
            met = 7.5,
            metNote = "Compendium 15610 — permainan futsal / sepak bola kasual",
            indoor = true, rainyDay = true, unilateral = false,
            defaultWorkSec = 1800, defaultRestSec = 0,
            primaryMuscles = listOf(MuscleGroup.PAHA, MuscleGroup.BETIS),
            secondaryMuscles = listOf(MuscleGroup.GLUTE, MuscleGroup.CORE),
            equipment = "Sepatu futsal / bola",
            difficulty = "Menengah",
            steps = listOf(
                "Lakukan pemanasan dinamis pinggul, paha belakang, dan engkel sebelum kick-off.",
                "Kombinasikan lari pendek, perubahan arah terkontrol, dan peregangan setelah selesai.",
                "Catat durasi bermain aktif (tanpa jeda duduk panjang) untuk estimasi kalori akurat."
            ),
            cue = "Jangan lewatkan pendinginan paha & betis setelah main untuk cegah kram."
        )
    )

    private val byId = exercises.associateBy { it.id }

    fun findById(id: String): ExerciseDef? = byId[id]

    val presets: List<RoutinePreset> = listOf(
        RoutinePreset(
            id = "preset-jump-rope",
            name = "Jump Rope / Skipping",
            shortName = "Jump Rope",
            badge = "Kardio Cepat",
            description = "Interval skipping bertempo untuk pembakaran efisien dan stamina betis.",
            category = ExerciseCategory.KARDIO,
            rainyDay = true,
            steps = listOf(
                PresetStep("jumping-jacks", 40, 15, "Pemanasan"),
                PresetStep("jump-rope", 60, 25, "Set 1"),
                PresetStep("jump-rope", 60, 25, "Set 2"),
                PresetStep("high-knees", 35, 25, "Akselerasi"),
                PresetStep("jump-rope", 60, 25, "Set 3"),
                PresetStep("shadow-boxing", 50, 20, "Pemulihan Aktif"),
                PresetStep("cat-cow", 45, 10, "Pendinginan")
            )
        ),
        RoutinePreset(
            id = "preset-dumbbell-full",
            name = "Dumbbell Full Body",
            shortName = "Latihan Dumbbell",
            badge = "Beban",
            description = "Sirkuit dumbbell seimbang untuk dada, punggung, bahu, lengan, paha, dan glute.",
            category = ExerciseCategory.KEKUATAN,
            rainyDay = true,
            steps = listOf(
                PresetStep("jumping-jacks", 35, 15, "Pemanasan"),
                PresetStep("dumbbell-goblet-squat", 45, 25, "Kaki & Inti"),
                PresetStep("dumbbell-floor-press", 45, 25, "Dada"),
                PresetStep("dumbbell-bent-over-row", 45, 25, "Punggung"),
                PresetStep("dumbbell-rdl", 45, 25, "Glute & Hamstring"),
                PresetStep("dumbbell-shoulder-press", 40, 25, "Bahu"),
                PresetStep("dumbbell-bicep-curl", 40, 20, "Bicep"),
                PresetStep("dumbbell-tricep-extension", 40, 20, "Tricep"),
                PresetStep("cat-cow", 45, 10, "Pendinginan")
            )
        ),
        RoutinePreset(
            id = "preset-core-trimer",
            name = "Core & Tummy Trimmer",
            shortName = "Core & Trimmer",
            badge = "Kekuatan Inti",
            description = "Tummy Trimmer, plank, dead bug, dan aktivasi glute untuk postur kokoh.",
            category = ExerciseCategory.KEKUATAN,
            rainyDay = true,
            steps = listOf(
                PresetStep("cat-cow", 40, 10, "Aktivasi"),
                PresetStep("tummy-trimmer", 45, 25, "Core 1"),
                PresetStep("plank", 45, 20, "Isometrik"),
                PresetStep("dead-bug", 45, 20, "Anti-Ekstensi"),
                PresetStep("side-plank", 30, 15, "Oblique"),
                PresetStep("tummy-trimmer", 40, 25, "Core 2"),
                PresetStep("glute-bridge", 45, 15, "Rantai Belakang"),
                PresetStep("superman-hold", 35, 10, "Punggung")
            )
        ),
        RoutinePreset(
            id = "preset-mobility-10",
            name = "Mobilitas 10 Menit",
            shortName = "Mobilitas 10m",
            badge = "Pemulihan",
            description = "Pelemasan sendi pinggul, tulang belakang, paha belakang, dan bahu untuk hari istirahat.",
            category = ExerciseCategory.MOBILITAS,
            rainyDay = true,
            steps = listOf(
                PresetStep("cat-cow", 55, 10),
                PresetStep("bird-dog", 45, 15),
                PresetStep("worlds-greatest-stretch", 45, 15),
                PresetStep("standing-hamstring-stretch", 35, 10),
                PresetStep("shoulder-arm-stretch", 45, 10),
                PresetStep("childs-pose", 55, 10)
            )
        ),
        RoutinePreset(
            id = "preset-quick-10",
            name = "Quick 10 Min",
            shortName = "Quick 10 Min",
            badge = "Super Cepat",
            description = "Sirkuit seluruh tubuh saat waktu terbatas namun tetap jaga ritme.",
            category = ExerciseCategory.KARDIO,
            rainyDay = true,
            steps = listOf(
                PresetStep("jumping-jacks", 40, 15),
                PresetStep("bodyweight-squat", 45, 20),
                PresetStep("incline-knee-push-up", 40, 20),
                PresetStep("mountain-climbers", 35, 20),
                PresetStep("reverse-lunge", 40, 20),
                PresetStep("plank", 45, 15),
                PresetStep("burpee-low-impact", 40, 15)
            )
        ),
        RoutinePreset(
            id = "preset-rainy-day",
            name = "Indoor Rainy Day",
            shortName = "Indoor Hujan",
            badge = "Dalam Ruang",
            description = "Latihan penuh di kamar tanpa sepatu & ramah lantai saat hujan turun.",
            category = ExerciseCategory.KEKUATAN,
            rainyDay = true,
            steps = listOf(
                PresetStep("shadow-boxing", 60, 20),
                PresetStep("bodyweight-squat", 45, 20),
                PresetStep("push-up", 40, 25),
                PresetStep("burpee-low-impact", 45, 25),
                PresetStep("reverse-lunge", 40, 20),
                PresetStep("mountain-climbers", 35, 20),
                PresetStep("dead-bug", 45, 20),
                PresetStep("worlds-greatest-stretch", 45, 15)
            )
        )
    )

    val defaultScheduleDays: List<DaySchedule> = listOf(
        DaySchedule(0, "preset-core-trimer", "Core & postur"),
        DaySchedule(1, "preset-jump-rope", "Kardio interval"),
        DaySchedule(2, "preset-mobility-10", "Pemulihan aktif"),
        DaySchedule(3, "preset-rainy-day", "Kekuatan penuh"),
        DaySchedule(4, "preset-jump-rope", "Stamina akhir pekan"),
        DaySchedule(5, "preset-quick-10", "Ritme ringan"),
        DaySchedule(6, "preset-mobility-10", "Peregangan")
    )

    fun findPreset(id: String): RoutinePreset = presets.firstOrNull { it.id == id } ?: presets.first()

    fun buildSessionSteps(preset: RoutinePreset, scale: Double = 1.0): List<SessionTimelineStep> =
        preset.steps.mapNotNull { s ->
            val ex = byId[s.exerciseId] ?: return@mapNotNull null
            SessionTimelineStep(
                exerciseId = ex.id,
                name = ex.name,
                category = ex.category,
                met = ex.met,
                unilateral = ex.unilateral,
                workSec = max(10, (s.workSec * scale).roundToInt()),
                restSec = max(0, (s.restSec * if (scale < 1.0) 0.85 else 1.0).roundToInt()),
                cue = ex.cue
            )
        }

    /** Aktivitas olahraga umum/lapangan (cocok dicatat manual, bukan pengisi sirkuit 45 dtk di kamar). */
    val generalSportIds: Set<String> = setOf(
        "jogging-lari", "brisk-walk", "cycling", "badminton", "swimming", "futsal-soccer"
    )

    fun isGeneralSport(exerciseId: String): Boolean = exerciseId in generalSportIds

    /** Mengembalikan kunci alat khusus yang dibutuhkan ("dumbbell", "jump_rope", "tummy_trimmer"), atau null jika tanpa alat. */
    fun requiredEquipmentKey(ex: ExerciseDef): String? = when {
        ex.id.startsWith("dumbbell-") || ex.equipment.contains("dumbbell", ignoreCase = true) -> "dumbbell"
        ex.id == "jump-rope" -> "jump_rope"
        ex.id == "tummy-trimmer" -> "tummy_trimmer"
        else -> null
    }

    fun isAvailableForEquipment(
        ex: ExerciseDef,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean
    ): Boolean = when (requiredEquipmentKey(ex)) {
        "dumbbell" -> hasDumbbell
        "jump_rope" -> hasJumpRope
        "tummy_trimmer" -> hasTummyTrimmer
        else -> true
    }

    /**
     * Memilih gerakan pengganti terbaik tanpa alat (atau sesuai alat yang dimiliki) dengan target otot utama paling mirip.
     */
    fun findSmartReplacement(
        ex: ExerciseDef,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean
    ): ExerciseDef {
        if (isAvailableForEquipment(ex, hasDumbbell, hasJumpRope, hasTummyTrimmer)) return ex
        val directMap = mapOf(
            "jump-rope" to "high-knees",
            "tummy-trimmer" to "dead-bug",
            "dumbbell-goblet-squat" to "bodyweight-squat",
            "dumbbell-floor-press" to "incline-knee-push-up",
            "dumbbell-bent-over-row" to "superman-hold",
            "dumbbell-rdl" to "glute-bridge",
            "dumbbell-shoulder-press" to "pike-push-up",
            "dumbbell-bicep-curl" to "plank",
            "dumbbell-tricep-extension" to "chair-tricep-dip"
        )
        directMap[ex.id]?.let { byId[it] }?.let { cand ->
            if (isAvailableForEquipment(cand, hasDumbbell, hasJumpRope, hasTummyTrimmer)) return cand
        }
        val pool = exercises.filter {
            it.id != ex.id &&
                !isGeneralSport(it.id) &&
                isAvailableForEquipment(it, hasDumbbell, hasJumpRope, hasTummyTrimmer)
        }
        return pool.maxByOrNull { cand ->
            val overlap = cand.primaryMuscles.count { it in ex.primaryMuscles } * 3 +
                cand.secondaryMuscles.count { it in ex.primaryMuscles }
            val sameCat = if (cand.category == ex.category) 2 else 0
            overlap + sameCat
        } ?: byId["bodyweight-squat"] ?: exercises.first()
    }

    /** Judul rutinitas yang jujur mengikuti peralatan yang dimiliki pengguna. */
    fun adaptedPresetTitle(
        preset: RoutinePreset,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean
    ): String = when (preset.id) {
        "preset-dumbbell-full" -> if (hasDumbbell) preset.name else "Kekuatan Full Body (Tanpa Alat)"
        "preset-jump-rope" -> if (hasJumpRope) preset.name else "Kardio Interval (Tanpa Alat)"
        "preset-core-trimer" -> if (hasTummyTrimmer) preset.name else "Latihan Core & Postur"
        else -> preset.name
    }

    /** Nama ringkas rutinitas untuk headline & tombol Coach agar selalu natural & sesuai alat. */
    fun adaptedPresetShortName(
        preset: RoutinePreset,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean
    ): String = when (preset.id) {
        "preset-dumbbell-full" -> if (hasDumbbell) "Latihan Dumbbell" else "Kekuatan Tanpa Alat"
        "preset-jump-rope" -> if (hasJumpRope) "Skipping" else "Kardio Interval"
        "preset-core-trimer" -> if (hasTummyTrimmer) "Core & Trimmer" else "Core & Postur"
        else -> preset.shortName
    }

    /** Deskripsi rutinitas yang menyesuaikan peralatan aktif. */
    fun adaptedPresetDescription(
        preset: RoutinePreset,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean
    ): String = when (preset.id) {
        "preset-dumbbell-full" -> if (hasDumbbell) preset.description else
            "Sirkuit kekuatan tanpa alat untuk dada, punggung, bahu, kaki, dan inti tubuh."
        "preset-jump-rope" -> if (hasJumpRope) preset.description else
            "Interval kardio tanpa alat (high knees, jumping jacks, shadow boxing) untuk stamina & bakar kalori."
        "preset-core-trimer" -> if (hasTummyTrimmer) preset.description else
            "Plank, dead bug, glute bridge, dan superman hold tanpa alat untuk perut & postur kokoh."
        else -> preset.description
    }

    /**
     * Membangun daftar langkah sesi yang otomatis menyesuaikan peralatan yang dimiliki pengguna.
     */
    fun buildAdaptedSessionSteps(
        preset: RoutinePreset,
        scale: Double = 1.0,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean
    ): List<SessionTimelineStep> = preset.steps.mapNotNull { s ->
        val rawEx = byId[s.exerciseId] ?: return@mapNotNull null
        val ex = findSmartReplacement(rawEx, hasDumbbell, hasJumpRope, hasTummyTrimmer)
        SessionTimelineStep(
            exerciseId = ex.id,
            name = ex.name,
            category = ex.category,
            met = ex.met,
            unilateral = ex.unilateral,
            workSec = max(10, (s.workSec * scale).roundToInt()),
            restSec = max(0, (s.restSec * if (scale < 1.0) 0.85 else 1.0).roundToInt()),
            cue = ex.cue
        )
    }

    /** Urutkan kandidat pengganti terbaik (otot mirip & sesuai alat ditaruh paling atas). */
    fun sortedAlternativesFor(
        currentExId: String,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean
    ): List<ExerciseDef> {
        val current = byId[currentExId]
        return exercises
            .filter { it.id != currentExId && !isGeneralSport(it.id) }
            .sortedByDescending { cand ->
                val availScore = if (isAvailableForEquipment(cand, hasDumbbell, hasJumpRope, hasTummyTrimmer)) 100 else 0
                val muscleScore = if (current != null) {
                    cand.primaryMuscles.count { it in current.primaryMuscles } * 12 +
                        cand.secondaryMuscles.count { it in current.primaryMuscles } * 4 +
                        if (cand.category == current.category) 6 else 0
                } else 0
                availScore + muscleScore
            }
    }

    fun estimateStepsDurationSec(steps: List<SessionTimelineStep>): Int =
        steps.sumOf { step ->
            val active = if (step.unilateral) step.workSec * 2 + 3 else step.workSec
            active + step.restSec
        }

    fun estimatePresetDurationSec(preset: RoutinePreset, scale: Double = 1.0): Int =
        estimateStepsDurationSec(buildSessionSteps(preset, scale))
}
