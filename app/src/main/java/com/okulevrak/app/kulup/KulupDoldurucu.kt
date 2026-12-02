package com.okulevrak.app.kulup

import androidx.room.withTransaction
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.Ayar
import java.time.DayOfWeek

/** Kulübün planını (yoksa) ve plandan üretilen etkinlik kayıtlarını hazırlar; öğretmen elle bir şey girmeden rapor alır. */
object KulupDoldurucu {
    fun gunAnahtari(kulupId: Long) = "kulup.$kulupId.gun"

    suspend fun kulupGunu(db: OkulEvrakDatabase, kulupId: Long): DayOfWeek =
        db.ayarDao().getir(gunAnahtari(kulupId))?.toIntOrNull()?.let { DayOfWeek.of(it.coerceIn(1, 5)) } ?: DayOfWeek.THURSDAY

    suspend fun kulupGunuKaydet(db: OkulEvrakDatabase, kulupId: Long, gun: DayOfWeek) =
        db.ayarDao().kaydet(Ayar(gunAnahtari(kulupId), gun.value.toString()))

    /** İlk açılışta: etkinlik kaydı yoksa plan (yoksa) ve etkinlikler hazırlanır. */
    suspend fun bosaDoldur(db: OkulEvrakDatabase, kulupId: Long) {
        val dao = db.kulupDao()
        if (dao.etkinlikSayisi(kulupId) == 0) doldur(db, kulupId)
    }

    /** Plandan üretilmiş etkinlikleri yeniden oluşturur; [planiYenile] ya da plan yoksa plan da şablondan hazırlanır. */
    suspend fun doldur(db: OkulEvrakDatabase, kulupId: Long, planiYenile: Boolean = false) = db.withTransaction {
        val dao = db.kulupDao()
        val kulup = dao.kulupGetir(kulupId) ?: return@withTransaction
        val yil = db.yilDao().aktifYilGetir() ?: return@withTransaction
        if (planiYenile || dao.planSatirlariGetir(kulupId).isEmpty()) {
            dao.planiSil(kulupId)
            dao.planSatirlariEkle(KulupPlanUretici.uret(kulup.ad, kulupId))
        }
        val plan = dao.planSatirlariGetir(kulupId)
        val tatiller = db.tatilDao().tatillerGetir(yil.id)
        dao.planEtkinlikleriniSil(kulupId)
        dao.etkinlikleriEkle(KulupEtkinlikUretici.uret(kulupId, plan, yil, tatiller, dao.ogrenciSayisi(kulupId), kulupGunu(db, kulupId)))
    }
}
