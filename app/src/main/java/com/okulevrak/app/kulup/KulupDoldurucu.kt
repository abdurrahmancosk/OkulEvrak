package com.okulevrak.app.kulup

import androidx.room.withTransaction
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.Ayar
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek

/** Kulübün planını (yoksa) ve plandan üretilen etkinlik kayıtlarını hazırlar; öğretmen elle bir şey girmeden rapor alır. */
object KulupDoldurucu {
    fun gunAnahtari(kulupId: Long) = "kulup.$kulupId.gun"

    suspend fun kulupGunu(db: OkulEvrakDatabase, kulupId: Long): DayOfWeek =
        db.ayarDao().getir(gunAnahtari(kulupId))?.toIntOrNull()?.let { DayOfWeek.of(it.coerceIn(1, 5)) } ?: DayOfWeek.THURSDAY

    suspend fun kulupGunuKaydet(db: OkulEvrakDatabase, kulupId: Long, gun: DayOfWeek) =
        db.ayarDao().kaydet(Ayar(gunAnahtari(kulupId), gun.value.toString()))

    /** İlk açılışta: etkinlik kaydı yoksa plan (yoksa) ve etkinlikler hazırlanır; eski sürüm planları güncellenir. */
    suspend fun bosaDoldur(db: OkulEvrakDatabase, kulupId: Long) {
        val dao = db.kulupDao()
        if (dao.etkinlikSayisi(kulupId) == 0) doldur(db, kulupId)
        else if (mevzuataUyarla(db, kulupId)) doldur(db, kulupId)
    }

    /**
     * Önceki sürümlerin "genel kurul / yönetim kurulu" satırlarını yönetmelikteki kulüp temsilcisi ve EK-7/b
     * çalışmalarıyla değiştirir, "Başkan" görevini "Kulüp Temsilcisi" yapar. Plan değiştiyse true döner.
     */
    suspend fun mevzuataUyarla(db: OkulEvrakDatabase, kulupId: Long): Boolean {
        val dao = db.kulupDao()
        dao.ogrenciler(kulupId).first().filter { it.gorev != null && KulupBelgeleri.gorevDuzelt(it.gorev) != it.gorev }
            .forEach { dao.ogrenciKaydet(it.copy(gorev = KulupBelgeleri.gorevDuzelt(it.gorev))) }
        var degisti = false
        for (s in dao.planSatirlariGetir(kulupId)) {
            val etkinlik = KulupPlanUretici.guncelle(s.etkinlik)
            val sorumlu = if (s.sorumlu == KulupPlanUretici.ESKI_SORUMLU) KulupPlanUretici.SORUMLU else s.sorumlu
            if (etkinlik != s.etkinlik || sorumlu != s.sorumlu) {
                dao.planSatiriKaydet(s.copy(etkinlik = etkinlik, sorumlu = sorumlu))
                degisti = true
            }
        }
        return degisti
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
