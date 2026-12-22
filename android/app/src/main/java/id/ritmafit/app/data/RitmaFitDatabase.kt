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
        WeeklyScheduleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RitmaFitDatabase : RoomDatabase() {
    abstract fun dao(): RitmaFitDao

    companion object {
        private const val DB_NAME = "ritmafit_native.db"

        /**
         * Contoh pola migrasi eksplisit untuk evolusi skema masa depan (tanpa menghapus data pengguna).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Disediakan untuk penambahan kolom/indeks aman di rilis berikutnya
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
                    .addMigrations(MIGRATION_1_2)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
