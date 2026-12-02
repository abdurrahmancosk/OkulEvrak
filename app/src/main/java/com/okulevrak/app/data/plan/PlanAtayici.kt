package com.okulevrak.app.data.plan

import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.YillikPlan

/** Sınıf-derslere yıllık plan bağlar; katalog planlarını gerektiğinde veritabanına kopyalar. */
class PlanAtayici(private val db: OkulEvrakDatabase, private val katalog: PlanKatalogu) {

    /** Katalog planını bu yıl için getirir; yoksa Excel'den okuyup kaydeder. Plan kimliğini döner. */
    suspend fun katalogPlani(yilId: Long, dersId: Long, kayit: PlanKatalogu.Kayit): Long {
        db.planDao().kaynakIleGetir(yilId, kayit.kaynak)?.let { return it.id }
        val sonuc = katalog.ayristir(kayit)
        val planId = db.planDao().planEkle(
            YillikPlan(yilId = yilId, dersId = dersId, seviye = kayit.seviye, baslik = kayit.baslik,
                kaynak = kayit.kaynak, haftalikSaat = sonuc.haftalikSaat)
        )
        db.planDao().satirlariEkle(sonuc.satirlar.mapIndexed { i, s ->
            PlanSatiri(
                planId = planId, sira = i, haftaNo = s.haftaNo, tarihAraligi = s.tarihAraligi, saat = s.saat,
                unite = s.unite, konu = s.konu, ciktiKodu = s.ciktiKodu, ciktiMetni = s.ciktiMetni,
                surecBilesenleri = s.surecBilesenleri, olcme = s.olcme, sdb = s.sdb, degerler = s.degerler,
                okuryazarlik = s.okuryazarlik, belirliGunler = s.belirliGunler, yontem = s.yontem,
                farklilastirma = s.farklilastirma,
            )
        })
        return planId
    }

    suspend fun katalogPlaniniBagla(sinifDersId: Long, yilId: Long, dersId: Long, kayit: PlanKatalogu.Kayit) {
        db.planDao().sinifDerseBagla(sinifDersId, katalogPlani(yilId, dersId, kayit))
    }

    suspend fun planiKaldir(sinifDersId: Long, yilId: Long) {
        db.planDao().sinifDerseBagla(sinifDersId, null)
        db.planDao().sahipsizleriSil(yilId)
    }

    /** Yeni eklenen bir sınıf-derse, uygun MEB planı varsa onu bağlar. */
    suspend fun varsayilaniBagla(sinifDersId: Long, yilId: Long, okulTuru: OkulTuru): Boolean {
        val sd = db.sinifDersDao().ayrintilariGetir(yilId).firstOrNull { it.id == sinifDersId } ?: return false
        val kayit = katalog.varsayilan(okulTuru, sd.seviye, sd.dersKod) ?: return false
        katalogPlaniniBagla(sd.id, yilId, sd.dersId, kayit)
        return true
    }

    /**
     * Planı olmayan sınıf-derslere okul türüne uygun MEB planını bağlar (ör. 9-C Matematik → 9. sınıf planı).
     * Uygun katalog planı olmayan dersler (seçmeliler) olduğu gibi bırakılır. Bağlanan kayıt sayısını döner.
     */
    suspend fun otomatikAta(yilId: Long, okulTuru: OkulTuru): Int {
        var sayi = 0
        for (sd in db.sinifDersDao().ayrintilariGetir(yilId)) {
            if (sd.yillikPlanId != null) continue
            val kayit = katalog.varsayilan(okulTuru, sd.seviye, sd.dersKod) ?: continue
            runCatching { katalogPlaniniBagla(sd.id, yilId, sd.dersId, kayit) }.onSuccess { sayi++ }
        }
        return sayi
    }
}
