package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.model.GunlukPlan
import com.okulevrak.app.domain.GunProgrami
import kotlinx.coroutines.flow.first

/** Görüntülenecek plan: kapsadığı dersler, kural tabanlı taslak ve (varsa) öğretmenin düzenleyip kaydettiği hâli. */
data class HazirPlan(val blok: PlanBlogu, val taslak: GunlukPlanIcerik, val kayit: GunlukPlan?, val hazir: HazirEslesme? = null) {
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
        val hazir = hazirEslesme(depo, blok, plan?.kaynak)
        val taslak = GunlukPlanUretici.uret(
            blok, g.okulHaftasi, db.profilDao().getir(), db.yilDao().aktifYilGetir()?.ad.orEmpty(),
            satirlar, plan?.kaynak, depo.katalog.kitaplar, hazir,
        )
        val kayit = db.gunlukPlanDao().gunun(blok.tarih, sd.id).firstOrNull { it.dersSaatleri == blok.saatNolari }
        return PlanDurumu.Var(HazirPlan(blok, taslak, kayit, hazir))
    }

    /** Bloğun hazır ders planları (9. sınıf Matematik, Tema 2–7); yoksa null. */
    suspend fun hazirEslesme(depo: Depo, blok: PlanBlogu, planKaynagi: String?): HazirEslesme? {
        val hazirlar = depo.katalog.hazirDersler
        val temaNo = HazirPlanEslestirici.temaNo(blok.ilk.planSatiri) ?: return null
        if (hazirlar.tema(planKaynagi, temaNo) == null) return null
        val v = depo.yilVerisi.first() ?: return null
        val sd = blok.ilk.sinifDers
        val sira = HazirPlanEslestirici.takvimSirasi(v, sd, temaNo, blok.tarih, blok.ilk.saat.no)
        val kayma = depo.db.ayarDao().getir(HazirPlanEslestirici.kaymaAnahtari(sd.id, temaNo))?.toIntOrNull() ?: 0
        return HazirPlanEslestirici.eslestir(hazirlar, planKaynagi, blok, sira, kayma)
    }

    /** Öğretmenin "Bugün kaçıncı ders?" seçimini kaydeder. */
    suspend fun siraSec(depo: Depo, blok: PlanBlogu, e: HazirEslesme, secilen: Int) {
        val anahtar = HazirPlanEslestirici.kaymaAnahtari(blok.ilk.sinifDers.id, e.tema.no)
        val kayma = HazirPlanEslestirici.kayma(secilen, e.takvimSirasi)
        if (kayma == 0) depo.db.ayarDao().sil(anahtar)
        else depo.db.ayarDao().kaydet(com.okulevrak.app.data.model.Ayar(anahtar, kayma.toString()))
    }
}
