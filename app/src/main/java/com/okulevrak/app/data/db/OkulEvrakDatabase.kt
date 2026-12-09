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
        SinifOgrencisi::class, Odev::class, OdevKontrolu::class, KitapKontrolu::class, KitapKontrolKaydi::class,
        DavranisKaydi::class, OdevAtamasi::class, TahtaKaydi::class, ProjeKonusu::class, ProjeDegerlendirmesi::class, DonemNotu::class, TemaSinavi::class,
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
    abstract fun odevDao(): OdevDao

    companion object {
        const val SURUM = 12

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

        /** 5 → 6: sınıf öğrencileri, ödevler, ödev kontrol listeleri ve kitap kontrolleri. */
        val GOC_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "CREATE TABLE IF NOT EXISTS `SinifOgrencisi` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sinifId` INTEGER NOT NULL, `okulNo` TEXT NOT NULL, `adSoyad` TEXT NOT NULL, FOREIGN KEY(`sinifId`) REFERENCES `Sinif`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_SinifOgrencisi_sinifId` ON `SinifOgrencisi` (`sinifId`)",
                    "CREATE TABLE IF NOT EXISTS `Odev` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `yilId` INTEGER NOT NULL, `sinifId` INTEGER NOT NULL, `icerik` TEXT NOT NULL, `verilis` INTEGER NOT NULL, `verilisDersNo` INTEGER, `teslim` INTEGER NOT NULL, `teslimDersNo` INTEGER, FOREIGN KEY(`sinifId`) REFERENCES `Sinif`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_Odev_sinifId` ON `Odev` (`sinifId`)",
                    "CREATE INDEX IF NOT EXISTS `index_Odev_teslim` ON `Odev` (`teslim`)",
                    "CREATE TABLE IF NOT EXISTS `OdevKontrolu` (`odevId` INTEGER NOT NULL, `ogrenciId` INTEGER NOT NULL, `durum` TEXT NOT NULL, PRIMARY KEY(`odevId`, `ogrenciId`), FOREIGN KEY(`odevId`) REFERENCES `Odev`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`ogrenciId`) REFERENCES `SinifOgrencisi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_OdevKontrolu_ogrenciId` ON `OdevKontrolu` (`ogrenciId`)",
                    "CREATE TABLE IF NOT EXISTS `KitapKontrolu` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `yilId` INTEGER NOT NULL, `sinifId` INTEGER NOT NULL, `tarih` INTEGER NOT NULL, `dersNo` INTEGER, `not` TEXT NOT NULL, FOREIGN KEY(`sinifId`) REFERENCES `Sinif`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_KitapKontrolu_sinifId` ON `KitapKontrolu` (`sinifId`)",
                    "CREATE TABLE IF NOT EXISTS `KitapKontrolKaydi` (`kontrolId` INTEGER NOT NULL, `ogrenciId` INTEGER NOT NULL, `durum` TEXT NOT NULL, PRIMARY KEY(`kontrolId`, `ogrenciId`), FOREIGN KEY(`kontrolId`) REFERENCES `KitapKontrolu`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`ogrenciId`) REFERENCES `SinifOgrencisi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_KitapKontrolKaydi_ogrenciId` ON `KitapKontrolKaydi` (`ogrenciId`)",
                ).forEach(db::execSQL)
            }
        }

        val GOC_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "CREATE TABLE IF NOT EXISTS `DavranisKaydi` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `yilId` INTEGER NOT NULL, `sinifId` INTEGER NOT NULL, `ogrenciId` INTEGER NOT NULL, `tarih` INTEGER NOT NULL, `dersNo` INTEGER, `tur` TEXT NOT NULL, FOREIGN KEY(`sinifId`) REFERENCES `Sinif`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`ogrenciId`) REFERENCES `SinifOgrencisi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_DavranisKaydi_sinifId_tarih` ON `DavranisKaydi` (`sinifId`, `tarih`)",
                    "CREATE INDEX IF NOT EXISTS `index_DavranisKaydi_ogrenciId` ON `DavranisKaydi` (`ogrenciId`)",
                ).forEach(db::execSQL)
            }
        }

        val GOC_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "ALTER TABLE `Odev` ADD COLUMN `tur` TEXT NOT NULL DEFAULT 'EV'",
                    "CREATE TABLE IF NOT EXISTS `OdevAtamasi` (`odevId` INTEGER NOT NULL, `ogrenciId` INTEGER NOT NULL, `konu` TEXT NOT NULL, PRIMARY KEY(`odevId`, `ogrenciId`), FOREIGN KEY(`odevId`) REFERENCES `Odev`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`ogrenciId`) REFERENCES `SinifOgrencisi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_OdevAtamasi_ogrenciId` ON `OdevAtamasi` (`ogrenciId`)",
                ).forEach(db::execSQL)
            }
        }

        val GOC_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "ALTER TABLE `SinifOgrencisi` ADD COLUMN `tahtaBaslangic` INTEGER NOT NULL DEFAULT 0",
                    "CREATE TABLE IF NOT EXISTS `TahtaKaydi` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `yilId` INTEGER NOT NULL, `sinifId` INTEGER NOT NULL, `ogrenciId` INTEGER NOT NULL, `tarih` INTEGER NOT NULL, `dersNo` INTEGER, `sonuc` TEXT, FOREIGN KEY(`sinifId`) REFERENCES `Sinif`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`ogrenciId`) REFERENCES `SinifOgrencisi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_TahtaKaydi_sinifId_tarih` ON `TahtaKaydi` (`sinifId`, `tarih`)",
                    "CREATE INDEX IF NOT EXISTS `index_TahtaKaydi_ogrenciId` ON `TahtaKaydi` (`ogrenciId`)",
                ).forEach(db::execSQL)
            }
        }

        val GOC_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "CREATE TABLE IF NOT EXISTS `ProjeKonusu` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `seviye` TEXT NOT NULL, `ad` TEXT NOT NULL, `aciklama` TEXT NOT NULL)",
                    "CREATE INDEX IF NOT EXISTS `index_ProjeKonusu_seviye` ON `ProjeKonusu` (`seviye`)",
                    "CREATE TABLE IF NOT EXISTS `ProjeDegerlendirmesi` (`odevId` INTEGER NOT NULL, `ogrenciId` INTEGER NOT NULL, `duzeyler` TEXT NOT NULL, `yorum` TEXT NOT NULL, PRIMARY KEY(`odevId`, `ogrenciId`), FOREIGN KEY(`odevId`) REFERENCES `Odev`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`ogrenciId`) REFERENCES `SinifOgrencisi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_ProjeDegerlendirmesi_ogrenciId` ON `ProjeDegerlendirmesi` (`ogrenciId`)",
                ).forEach(db::execSQL)
            }
        }

        val GOC_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "CREATE TABLE IF NOT EXISTS `DonemNotu` (`yilId` INTEGER NOT NULL, `ogrenciId` INTEGER NOT NULL, `donem` INTEGER NOT NULL, `olcek` TEXT NOT NULL, `toplam` INTEGER NOT NULL, `duzeyler` TEXT NOT NULL, `elleGirildi` INTEGER NOT NULL, `eokulIslendi` INTEGER NOT NULL, PRIMARY KEY(`yilId`, `ogrenciId`, `donem`, `olcek`), FOREIGN KEY(`ogrenciId`) REFERENCES `SinifOgrencisi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_DonemNotu_ogrenciId` ON `DonemNotu` (`ogrenciId`)",
                ).forEach(db::execSQL)
            }
        }

        /**
         * 11 → 12: tema sonu sınavı puanları (2. performans notunun yarısı). 2. performansın hesabı değiştiği için
         * eski ölçekle hesaplanmış ders içi notları silinir; not yalnız kayıtlardan hesaplanır ve ekran açılınca yeniden yazılır.
         */
        val GOC_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "CREATE TABLE IF NOT EXISTS `TemaSinavi` (`yilId` INTEGER NOT NULL, `ogrenciId` INTEGER NOT NULL, `temaNo` INTEGER NOT NULL, `donem` INTEGER NOT NULL, `puan` INTEGER NOT NULL, PRIMARY KEY(`yilId`, `ogrenciId`, `temaNo`), FOREIGN KEY(`ogrenciId`) REFERENCES `SinifOgrencisi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS `index_TemaSinavi_ogrenciId` ON `TemaSinavi` (`ogrenciId`)",
                    "DELETE FROM `DonemNotu` WHERE `olcek` = 'DERS_ICI'",
                ).forEach(db::execSQL)
            }
        }

        val GOCLER = arrayOf(GOC_2_3, GOC_3_4, GOC_4_5, GOC_5_6, GOC_6_7, GOC_7_8, GOC_8_9, GOC_9_10, GOC_10_11, GOC_11_12)

        fun olustur(context: Context): OkulEvrakDatabase =
            Room.databaseBuilder(context, OkulEvrakDatabase::class.java, "okulevrak.db")
                .addMigrations(*GOCLER)
                // Sürüm 1 yalnızca ilk deneme APK'sındaydı ve kullanıcı verisi içermiyordu.
                // Bundan sonraki her şema değişikliği gerçek Migration ile yapılmalıdır.
                .fallbackToDestructiveMigrationFrom(1)
                .build()
    }
}
