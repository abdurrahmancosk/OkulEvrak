package com.okulevrak.app.domain

import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.DersOturumu
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.OturumDurumu
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.data.model.YilHucresi
import java.time.LocalDate

/** Bir günün ders listesi ve durumu. */
data class GunProgrami(
    val tarih: LocalDate,
    val durum: Durum,
    val okulHaftasi: Int?,
    val surum: ProgramSurumu?,
    val tatil: Tatil?,
    val dersler: List<GunDersi>,
) {
    enum class Durum { YIL_YOK, DERS_YILI_DISINDA, HAFTA_SONU, TATIL, PROGRAM_YOK, NORMAL }
}

data class GunDersi(
    val saat: DersSaati,
    val sinifDers: SinifDersAyrinti,
    /** Doluysa bu ders tatile denk geliyor (yarım gün tatil gibi). */
    val tatil: Tatil?,
    /** Bu derste işlenecek yıllık plan satırı (plan bağlı değilse ya da hafta planda yoksa null). */
    val planSatiri: PlanSatiri? = null,
    /** Defter/işlenme kaydı (yoksa null). */
    val oturum: DersOturumu? = null,
) {
    val yazildi: Boolean get() = oturum?.defterYazildi == true
    val islenemedi: Boolean get() = oturum?.durum == OturumDurumu.ISLENEMEDI
}

object GunProgramiHesap {

    fun hesapla(
        tarih: LocalDate,
        yil: EgitimYili?,
        saatler: List<DersSaati>,
        surumler: List<ProgramSurumu>,
        tatiller: List<Tatil>,
        sinifDersler: List<SinifDersAyrinti>,
        hucreler: List<YilHucresi>,
        planSatirlari: Map<Long, List<PlanSatiri>> = emptyMap(),
        oturumlar: List<DersOturumu> = emptyList(),
        islenemeyenler: Set<PlanEslestirme.Ders> = oturumlar.filter { it.durum == OturumDurumu.ISLENEMEDI }
            .map { PlanEslestirme.Ders(it.tarih, it.dersSaatiNo) }.toSet(),
    ): GunProgrami {
        fun bos(durum: GunProgrami.Durum, surum: ProgramSurumu? = null, tatil: Tatil? = null, hafta: Int? = null) =
            GunProgrami(tarih, durum, hafta, surum, tatil, emptyList())

        if (yil == null) return bos(GunProgrami.Durum.YIL_YOK)
        if (tarih.isBefore(yil.baslangic) || tarih.isAfter(yil.bitis)) return bos(GunProgrami.Durum.DERS_YILI_DISINDA)
        if (OkulTakvimi.haftaSonuMu(tarih)) return bos(GunProgrami.Durum.HAFTA_SONU)

        val hafta = OkulTakvimi.okulHaftasi(yil, tatiller, tarih)
        val surum = ProgramZamani.gecerliSurum(surumler, tarih)
        OkulTakvimi.tamGunTatil(tatiller, tarih)?.let { return bos(GunProgrami.Durum.TATIL, surum, it, hafta) }
        if (surum == null) return bos(GunProgrami.Durum.PROGRAM_YOK, hafta = hafta)

        val gun = tarih.dayOfWeek.value
        val sdMap = sinifDersler.associateBy { it.id }
        val saatMap = saatler.associateBy { it.no }
        val atamalar = mutableMapOf<Long, Map<PlanEslestirme.Ders, PlanSatiri>>()
        fun atama(sd: SinifDersAyrinti): Map<PlanEslestirme.Ders, PlanSatiri> = atamalar.getOrPut(sd.id) {
            val satirlar = sd.yillikPlanId?.let { planSatirlari[it] } ?: return@getOrPut emptyMap()
            PlanEslestirme.haftalikAtama(sd.id, satirlar, tarih, yil, tatiller, surumler, hucreler, islenemeyenler)
        }
        val dersler = hucreler
            .filter { it.surumId == surum.id && it.gun == gun }
            .sortedBy { it.dersSaatiNo }
            .mapNotNull { h ->
                val sd = sdMap[h.sinifDersId] ?: return@mapNotNull null
                val saat = saatMap[h.dersSaatiNo] ?: return@mapNotNull null
                val tatil = OkulTakvimi.dersTatilde(tatiller, tarih, h.dersSaatiNo)
                val planSatiri = if (tatil == null) atama(sd)[PlanEslestirme.Ders(tarih, h.dersSaatiNo)] else null
                val oturum = oturumlar.firstOrNull { it.tarih == tarih && it.dersSaatiNo == h.dersSaatiNo }
                GunDersi(saat, sd, tatil, planSatiri, oturum)
            }
        val kismiTatil = OkulTakvimi.tatil(tatiller, tarih)
        return GunProgrami(tarih, GunProgrami.Durum.NORMAL, hafta, surum, kismiTatil, dersler)
    }
}
