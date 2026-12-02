package com.okulevrak.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.okulevrak.app.data.model.*

@Database(
    entities = [
        Profil::class, EgitimYili::class, Tatil::class, DersSaati::class,
        Ders::class, Sinif::class, YillikPlan::class, SinifDers::class,
        ProgramSurumu::class, ProgramHucresi::class,
        PlanSatiri::class, DersOturumu::class, GunlukPlan::class,
        NobetDuzeni::class, NobetIstisna::class,
        Kulup::class, KulupOgretmeni::class, KulupOgrencisi::class,
        KulupPlanSatiri::class, KulupEtkinlik::class,
        Belge::class,
    ],
    version = 2,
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

    companion object {
        fun olustur(context: Context): OkulEvrakDatabase =
            Room.databaseBuilder(context, OkulEvrakDatabase::class.java, "okulevrak.db")
                // Sürüm 1 yalnızca ilk deneme APK'sındaydı ve kullanıcı verisi içermiyordu.
                // Bundan sonraki şema değişiklikleri gerçek Migration ile yapılmalıdır.
                .fallbackToDestructiveMigrationFrom(1)
                .build()
    }
}
