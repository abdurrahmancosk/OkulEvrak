package com.okulevrak.app.domain

import com.okulevrak.app.data.model.DersOturumu
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.data.model.YilHucresi
import java.time.LocalDate
import java.time.LocalDateTime

/** Ders defteri takibi: geçmiş dersler ve deftere yazılmamış olanlar. */
object DefterTakibi {

    data class GecmisDers(val tarih: LocalDate, val ders: GunDersi) {
        val yazildi: Boolean get() = ders.yazildi
        val islenemedi: Boolean get() = ders.islenemedi
    }

    /** Hesap için gereken yıl verileri. */
    data class Veri(
        val yil: EgitimYili,
        val saatler: List<DersSaati>,
        val surumler: List<ProgramSurumu>,
        val tatiller: List<Tatil>,
        val sinifDersler: List<SinifDersAyrinti>,
        val hucreler: List<YilHucresi>,
        val planlar: Map<Long, List<PlanSatiri>>,
        val oturumlar: List<DersOturumu>,
    )

    /**
     * [simdi] anına kadar yapılmış (bitmiş) dersler, en yeniden eskiye. Tatile denk gelenler dahil edilmez.
     * [tamamTarihi] verilirse o tarih ve öncesi listelenmez ("bu tarihe kadar hepsi yazıldı").
     */
    fun gecmisDersler(v: Veri, simdi: LocalDateTime, tamamTarihi: LocalDate? = null): List<GecmisDers> {
        val bas = listOfNotNull(v.yil.baslangic, tamamTarihi?.plusDays(1)).max()
        val bit = minOf(simdi.toLocalDate(), v.yil.bitis)
        if (bit.isBefore(bas)) return emptyList()
        val sonuc = ArrayList<GecmisDers>()
        var t = bit
        while (!t.isBefore(bas)) {
            val g = GunProgramiHesap.hesapla(t, v.yil, v.saatler, v.surumler, v.tatiller, v.sinifDersler, v.hucreler, v.planlar, v.oturumlar)
            if (g.durum == GunProgrami.Durum.NORMAL) {
                g.dersler.sortedByDescending { it.saat.no }
                    .filter { it.tatil == null }
                    .filter { t.isBefore(simdi.toLocalDate()) || !it.saat.bitis.isAfter(simdi.toLocalTime()) }
                    .forEach { sonuc += GecmisDers(t, it) }
            }
            t = t.minusDays(1)
        }
        return sonuc
    }

    /** Deftere yazılmamış (ve "işlenemedi" olarak işaretlenmemiş) geçmiş dersler. */
    fun yazilmayanlar(v: Veri, simdi: LocalDateTime, tamamTarihi: LocalDate? = null): List<GecmisDers> =
        gecmisDersler(v, simdi, tamamTarihi).filter { !it.yazildi && !it.islenemedi }
}
