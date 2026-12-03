package com.okulevrak.app.kulup

import androidx.room.withTransaction
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.data.pansiyon.TrMetin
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
        else if (mevzuataUyarla(db, kulupId) or toplumHizmetiniTamamla(db, kulupId)) doldur(db, kulupId)
        else aciklamalariDuzelt(db, kulupId)
    }

    /**
     * Bir kez: önceki sürümlerde başlığında "ve okul" geçen çalışmalara yanlışlıkla yazılan "e-Okul'a işlendi"
     * açıklamasını düzeltir (yalnız plandan üretilen ve açıklaması bu cümle olan kayıtlar; elle yazılanlara dokunmaz).
     */
    suspend fun aciklamalariDuzelt(db: OkulEvrakDatabase, kulupId: Long) {
        val anahtar = "kulup.$kulupId.aciklama2"
        if (db.ayarDao().getir(anahtar) != null) return
        val dao = db.kulupDao()
        dao.etkinlikler(kulupId).first()
            .filter { it.planSatiriId != null && it.aciklama == KulupEtkinlikUretici.EOKUL_ACIKLAMA && !KulupEtkinlikUretici.eOkul(TrMetin.sade(it.baslik)) }
            .forEach { dao.etkinlikKaydet(it.copy(aciklama = KulupEtkinlikUretici.aciklama(it.baslik))) }
        db.ayarDao().kaydet(Ayar(anahtar, "1"))
    }

    private fun thAnahtari(kulupId: Long) = "kulup.$kulupId.th10"

    /**
     * Bir kez: yıllık 10 saatlik toplum hizmeti için eski planlara şablondaki toplum hizmeti çalışmalarını ekler
     * (planda üçten az varsa) ve etkinliklerin yeniden üretilmesini ister (saatler yeniden dağıtılır).
     */
    suspend fun toplumHizmetiniTamamla(db: OkulEvrakDatabase, kulupId: Long): Boolean {
        if (db.ayarDao().getir(thAnahtari(kulupId)) != null) return false
        val dao = db.kulupDao()
        val kulup = dao.kulupGetir(kulupId) ?: return false
        val plan = dao.planSatirlariGetir(kulupId)
        val mevcut = plan.sumOf { s -> s.etkinlik.lines().count { KulupEtkinlikUretici.toplumHizmetiMi(it.trim().removePrefix("•").trim()) } }
        if (mevcut < 3) {
            for ((ay, satirlar) in KulupPlanUretici.toplumHizmetiSatirlari(kulup.ad)) {
                val s = plan.firstOrNull { it.ay == ay } ?: continue
                val eksik = satirlar.filter { it !in s.etkinlik }
                if (eksik.isNotEmpty()) dao.planSatiriKaydet(s.copy(etkinlik = (listOf(s.etkinlik.trimEnd()) + eksik).filter { it.isNotBlank() }.joinToString("\n")))
            }
        }
        db.ayarDao().kaydet(Ayar(thAnahtari(kulupId), "1"))
        return true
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
            db.ayarDao().kaydet(Ayar(thAnahtari(kulupId), "1"))
        }
        val plan = dao.planSatirlariGetir(kulupId)
        val tatiller = db.tatilDao().tatillerGetir(yil.id)
        dao.planEtkinlikleriniSil(kulupId)
        dao.etkinlikleriEkle(KulupEtkinlikUretici.uret(kulupId, plan, yil, tatiller, dao.ogrenciSayisi(kulupId), kulupGunu(db, kulupId)))
    }
}
