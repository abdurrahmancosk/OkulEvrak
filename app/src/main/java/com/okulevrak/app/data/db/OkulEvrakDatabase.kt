package com.okulevrak.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.okulevrak.app.data.model.*

@Database(
    entities = [
        Profil::class, EgitimYili::class, Tatil::class, DersSaati::class,
        Ders::class, Sinif::class, YillikPlan::class, SinifDers::class,
        ProgramSurumu::class, ProgramHucresi::class,
        PlanSatiri::class, DersOturumu::class, GunlukPlan::class,
        NobetDuzeni::class, NobetIstisna::class, PansiyonNobeti::class,
        Kulup::class, KulupOgretmeni::class, KulupOgrencisi::class,
        KulupPlanSatiri::class, KulupEtkinlik::class,
        Belge::class, Ayar::class,
    ],
    version = OkulEvrakDatabase.SURUM,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class OkulEvrakDatabase : RoomDatabase() {
    abstract fun profilDao(): ProfilDao
    abstract fun yilDao(): YilDao
    abstract fun tatilDao(): TatilDao
    abstract fun dersDao(): DersDao
    abstract fun sinifDao(): SinifDao
    abstract fun sinifDersDao(): SinifDersDao
    abstract fun programDao(): ProgramDao
    abstract fun nobetDao(): NobetDao
    abstract fun kulupDao(): KulupDao
    abstract fun planDao(): PlanDao
    abstract fun ayarDao(): AyarDao
    abstract fun gunlukPlanDao(): GunlukPlanDao
    abstract fun belgeDao(): BelgeDao

    companion object {
        const val SURUM = 5

        /** 2 → 3: plan satırlarına yöntem, araç-gereç ve farklılaştırma; YillikPlan.yilId indeksi. */
        val GOC_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE PlanSatiri ADD COLUMN yontem TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE PlanSatiri ADD COLUMN aracGerec TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE PlanSatiri ADD COLUMN farklilastirma TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_YillikPlan_yilId ON YillikPlan (yilId)")
            }
        }

        /** 3 → 4: anahtar-değer ayar tablosu. */
        val GOC_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `Ayar` (`anahtar` TEXT NOT NULL, `deger` TEXT NOT NULL, PRIMARY KEY(`anahtar`))")
            }
        }

        /** 4 → 5: pansiyon (belletmen) nöbetleri. */
        val GOC_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `PansiyonNobeti` (`tarih` INTEGER NOT NULL, `gorev` TEXT NOT NULL, " +
                        "`birlikte` TEXT NOT NULL, `kaynak` TEXT NOT NULL, PRIMARY KEY(`tarih`))"
                )
            }
        }

        val GOCLER = arrayOf(GOC_2_3, GOC_3_4, GOC_4_5)

        fun olustur(context: Context): OkulEvrakDatabase =
            Room.databaseBuilder(context, OkulEvrakDatabase::class.java, "okulevrak.db")
                .addMigrations(*GOCLER)
                // Sürüm 1 yalnızca ilk deneme APK'sındaydı ve kullanıcı verisi içermiyordu.
                // Bundan sonraki her şema değişikliği gerçek Migration ile yapılmalıdır.
                .fallbackToDestructiveMigrationFrom(1)
                .build()
    }
}
