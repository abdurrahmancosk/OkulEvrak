package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.model.GunlukPlan
import com.okulevrak.app.domain.GunProgrami
import kotlinx.coroutines.flow.first

/** Görüntülenecek plan: kapsadığı dersler, taslak ve (varsa) öğretmenin düzenleyip kaydettiği hâli. */
data class HazirPlan(
    val blok: PlanBlogu,
    val taslak: GunlukPlanIcerik,
    val kayit: GunlukPlan?,
    /** Taslak hazır ders planından doldurulduysa kullanılan dersler (birleşik blokta birden çok). */
    val hazirDersler: List<HazirDersPlanlari.HazirDers> = emptyList(),
    /** Hazır plan kullanılabilen bir derste öğretmenin girdiği kayma (sınıf takvimin önünde/gerisinde). */
    val kayma: Int = 0,
    /** Hazır plan bu ders için mümkün mü (9. sınıf Maarif matematik planı)? */
    val hazirPlanUygun: Boolean = false,
    /** Hazırlık sınıfı: bloktaki derslerin ders kâğıtları listesindeki sırası (kayma dahil); hazırlık planı değilse boş. */
    val hazirlikSira: List<Int> = emptyList(),
) {
    val icerik: GunlukPlanIcerik
        get() = kayit?.let { runCatching { GunlukPlanIcerik.json(it.icerikJson) }.getOrNull() } ?: taslak
}

sealed interface PlanDurumu {
    data object Yukleniyor : PlanDurumu
    data class Yok(val neden: String) : PlanDurumu
    data class Var(val plan: HazirPlan) : PlanDurumu
}

object GunlukPlanHazirlayici {
    /** [g] gününün [dersNo]. dersi için planı hazırlar. */
    suspend fun hazirla(depo: Depo, g: GunProgrami, dersNo: Int, birlesik: Boolean): PlanDurumu {
        val ders = g.dersler.firstOrNull { it.saat.no == dersNo } ?: return PlanDurumu.Yok("Bu saatte ders bulunamadı")
        if (ders.tatil != null) return PlanDurumu.Yok("Bu ders tatile denk geliyor (${ders.tatil.ad}); günlük plan gerekmez.")
        val blok = GunlukPlanUretici.blok(g, dersNo, birlesik) ?: return PlanDurumu.Yok("Bu saatte ders bulunamadı")
        val sd = blok.ilk.sinifDers
        val db = depo.db
        val plan = sd.yillikPlanId?.let { db.planDao().planGetir(it) }
        val satirlar = sd.yillikPlanId?.let { db.planDao().satirlariGetir(it) }.orEmpty()
        var taslak = GunlukPlanUretici.uret(
            blok, g.okulHaftasi, db.profilDao().getir(), db.yilDao().aktifYilGetir()?.ad.orEmpty(),
            satirlar, plan?.kaynak, depo.katalog.kitaplar,
        )

        // Hazır ders planı: 9. sınıf Maarif matematik planına bağlı sınıflarda yıllık ders sırasına göre
        val planlar = depo.katalog.dersPlanlari
        var hazir = emptyList<HazirDersPlanlari.HazirDers>()
        var kayma = 0
        val uygun = HazirPlanSirasi.uygunMu(satirlar, planlar)
        if (uygun) {
            kayma = db.ayarDao().getir(HazirPlanSirasi.kaymaAnahtari(sd.id))?.toIntOrNull() ?: 0
            val v = depo.yilVerisi.first()
            if (v != null) {
                hazir = blok.dersler.mapNotNull { d ->
                    HazirPlanSirasi.yillikSira(v, sd, blok.tarih, d.saat.no)?.let { planlar.bul(it + kayma) }
                }.distinctBy { it.id }
                if (hazir.isNotEmpty()) {
                    taslak = HazirPlanUygulayici.uygula(taslak, hazir.mapNotNull { h -> planlar.tema(h.temaNo)?.let { h to it } }, blok.ilk.planSatiri)
                }
            }
        }
        var hazirlikSira = emptyList<Int>()
        if (!uygun && HazirlikKagitSirasi.uygunMu(satirlar)) {
            kayma = db.ayarDao().getir(HazirPlanSirasi.kaymaAnahtari(sd.id))?.toIntOrNull() ?: 0
            val v = depo.yilVerisi.first()
            if (v != null) hazirlikSira = blok.dersler.mapNotNull { d ->
                HazirPlanSirasi.yillikSira(v, sd, blok.tarih, d.saat.no)?.plus(kayma)
            }.distinct()
        }
        val kayit = db.gunlukPlanDao().gunun(blok.tarih, sd.id).firstOrNull { it.dersSaatleri == blok.saatNolari }
        return PlanDurumu.Var(HazirPlan(blok, taslak, kayit, hazir, kayma, uygun, hazirlikSira))
    }
}
