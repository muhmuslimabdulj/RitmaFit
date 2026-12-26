package id.ritmafit.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AppMetaEntity::class,
        ProfileEntity::class,
        WeightLogEntity::class,
        WorkoutSessionEntity::class,
        IntakeLogEntity::class,
        WaterLogEntity::class,
        WaistLogEntity::class,
        WeeklyScheduleEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class RitmaFitDatabase : RoomDatabase() {
    abstract fun dao(): RitmaFitDao

    companion object {
        private const val DB_NAME = "ritmafit_native.db"

        /**
         * Migrasi eksplisit v1 -> v2 tanpa menghapus data pengguna yang sudah ada.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profiles ADD COLUMN dailyCalorieTargetKcal INTEGER")
                db.execSQL("ALTER TABLE profiles ADD COLUMN dailyProteinGoalG INTEGER")
                db.execSQL("ALTER TABLE profiles ADD COLUMN dailyWaterGoalMl INTEGER NOT NULL DEFAULT 2000")

                db.execSQL("ALTER TABLE intake_logs ADD COLUMN mealType TEXT NOT NULL DEFAULT 'OTHER'")
                db.execSQL("ALTER TABLE intake_logs ADD COLUMN label TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE intake_logs ADD COLUMN proteinG REAL")
                db.execSQL("ALTER TABLE intake_logs ADD COLUMN timestampIso TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `water_logs` (
                        `id` TEXT NOT NULL,
                        `profileId` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `amountMl` INTEGER NOT NULL,
                        `isDemo` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_water_logs_profileId` ON `water_logs` (`profileId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_water_logs_profileId_dateKey` ON `water_logs` (`profileId`, `dateKey`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `waist_logs` (
                        `id` TEXT NOT NULL,
                        `profileId` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `waistCm` REAL NOT NULL,
                        `note` TEXT NOT NULL,
                        `isDemo` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_waist_logs_profileId` ON `waist_logs` (`profileId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_waist_logs_profileId_dateKey` ON `waist_logs` (`profileId`, `dateKey`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profiles ADD COLUMN activityLevel TEXT NOT NULL DEFAULT 'LIGHT'")
            }
        }

        @Volatile
        private var INSTANCE: RitmaFitDatabase? = null

        fun getInstance(context: Context): RitmaFitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RitmaFitDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
