package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.model.GunlukPlan
import com.okulevrak.app.domain.GunProgrami

/** Görüntülenecek plan: kapsadığı dersler, kural tabanlı taslak ve (varsa) öğretmenin düzenleyip kaydettiği hâli. */
data class HazirPlan(val blok: PlanBlogu, val taslak: GunlukPlanIcerik, val kayit: GunlukPlan?) {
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
        val taslak = GunlukPlanUretici.uret(
            blok, g.okulHaftasi, db.profilDao().getir(), db.yilDao().aktifYilGetir()?.ad.orEmpty(),
            satirlar, plan?.kaynak, depo.katalog.kitaplar,
        )
        val kayit = db.gunlukPlanDao().gunun(blok.tarih, sd.id).firstOrNull { it.dersSaatleri == blok.saatNolari }
        return PlanDurumu.Var(HazirPlan(blok, taslak, kayit))
    }
}
