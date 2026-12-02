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
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class OkulEvrakDatabase : RoomDatabase() {
    abstract fun profilDao(): ProfilDao
    abstract fun yilDao(): YilDao

    companion object {
        fun olustur(context: Context): OkulEvrakDatabase =
            Room.databaseBuilder(context, OkulEvrakDatabase::class.java, "okulevrak.db").build()
    }
}
