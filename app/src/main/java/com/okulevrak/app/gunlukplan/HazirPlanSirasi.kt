package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.domain.GunProgramiHesap
import com.okulevrak.app.domain.YilVerisi
import java.time.LocalDate

/**
 * Bir dersin hazır plandaki yeri: yıllık ders sırası. Sınıfın yıl başından bu derse kadar **işlenen** (tatile
 * denk gelmeyen, öğrenme çıktısı olan plan satırına düşen) dersleri sayılır. Okul temelli planlama ve sosyal
 * etkinlik satırları sayılmaz. Öğretmen sınıfın gerçek yerine göre bir kayma girebilir (Ayar [kaymaAnahtari]).
 *
 * Hazır planların kazanım dağılımı MEB çerçeve planından farklıdır; tema toplamları ise aynıdır. Bu yüzden
 * eşleştirme kazanım koduyla değil sırayla yapılır.
 */
object HazirPlanSirasi {

    fun kaymaAnahtari(sinifDersId: Long) = "hazirplan.kayma.$sinifDersId"

    /** Öğrenme çıktısı kodunun tema numarası: "9.2.1" ve "MAT.9.2.1" → 2. */
    fun temaNo(kod: String): Int? {
        val s = Regex("""\d+""").findAll(kod).map { it.value.toInt() }.toList()
        return if (s.size >= 2) s[s.size - 2] else null
    }

    private fun sayilir(p: PlanSatiri?) = p != null && !p.ozelSatir && !p.tatilMi

    /**
     * Yıllık plan hazır planlarla aynı sırayı izliyor mu? Hazır planın ilk temasından önceki saatler
     * (Tema 1 başlıyorsa 0) ve toplam saat (206) tutmalı. Başka sınıf/ders planlarında (ör. Matematik Uygulamaları) hazır plan kullanılmaz.
     */
    fun uygunMu(satirlar: List<PlanSatiri>, planlar: HazirDersPlanlari): Boolean {
        if (planlar.dersler.isEmpty()) return false
        val ilkTema = planlar.temalar.minOf { it.no }
        val s = satirlar.filter { sayilir(it) }.sortedBy { it.sira }
        if (s.isEmpty() || s.any { !it.ciktiKodu.contains("9.") }) return false
        val oncesi = s.takeWhile { (temaNo(it.ciktiKodu) ?: 0) < ilkTema }.sumOf { it.saat }
        return oncesi == planlar.ilkYillikNo - 1 && s.sumOf { it.saat } == planlar.sonYillikNo
    }

    /**
     * [tarih] günündeki [saatNo]. dersin yıllık sırası (1'den başlar); ders sayılmayan bir satıra düşüyorsa
     * (okul temelli planlama, tatil) null.
     */
    fun yillikSira(v: YilVerisi, sd: SinifDersAyrinti, tarih: LocalDate, saatNo: Int): Int? {
        val planId = sd.yillikPlanId ?: return null
        val satirlar = v.planlar[planId] ?: return null
        val planlar = mapOf(planId to satirlar)
        val hucreler = v.hucreler.filter { it.sinifDersId == sd.id }
        var sayac = 0
        var gun = v.yil.baslangic
        while (!gun.isAfter(tarih)) {
            val g = GunProgramiHesap.hesapla(gun, v.yil, v.saatler, v.surumler, v.tatiller, listOf(sd), hucreler, planlar)
            for (d in g.dersler) {
                if (d.sinifDers.id != sd.id) continue
                val hedef = gun == tarih && d.saat.no == saatNo
                if (gun == tarih && d.saat.no > saatNo) break
                val say = d.tatil == null && sayilir(d.planSatiri)
                if (say) sayac++
                if (hedef) return if (say) sayac else null
            }
            gun = gun.plusDays(1)
        }
        return null
    }
}
