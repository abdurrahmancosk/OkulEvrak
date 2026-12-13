package com.okulevrak.app.domain

import com.okulevrak.app.data.model.DavranisTuru
import com.okulevrak.app.data.model.KitapDurumu
import com.okulevrak.app.data.model.OdevDurumu
import com.okulevrak.app.data.model.TahtaSonucu

/**
 * Bir öğrencinin bir dönemdeki notunu oluşturan faktörler: her kaynaktan kaç puan alındığı ve kaç puan kırıldığı.
 * [DonemNotuHesaplayici] notu bu sınıftan hesaplar; ekran ve ölçek belgeleri de aynı sayıları gösterir.
 *
 * 1. performans (20–100): her kaynak ölçütlerinin bir bölümünü belirler (tahta 10, ödev 6, kitap 4 ölçüt); kaynağın
 * puanı = o ölçütlerin düzeylerinin toplamıdır. Kaynağın en çok puanı ölçüt sayısı × 5, kırılan puan = en çok − alınan.
 * 2. performans (0–100): tema sınavı ortalaması (0–50) + davranış (50 − olumsuz kayıt kesintileri).
 */
class NotAyrintisi(
    val tahtaKalkis: Int,
    val tahtaPuani: Int,
    val ozgunSoru: Int,
    val odevSayilan: Int,
    val odevPuani: Double,
    val kitapSayilan: Int,
    val kitapGetirdi: Int,
    /** [OnBesOlcek.OLUMSUZ_TURLER] sırasıyla beş türün kayıt sayısı. */
    val kayitSayilari: List<Int>,
    /** (tema no, puan 0–50), tema sırasıyla. */
    val sinavlar: List<Pair<Int, Int>>,
) {
    val tahtaOrani: Double? =
        if (tahtaKalkis == 0) null else ((tahtaPuani + ozgunSoru * OnBesOlcek.OZGUN_SORU_PUANI).toDouble() / (3.0 * tahtaKalkis)).coerceAtMost(1.0)
    val odevOrani: Double? = if (odevSayilan == 0) null else odevPuani / odevSayilan
    val kitapOrani: Double? = if (kitapSayilan == 0) null else kitapGetirdi.toDouble() / kitapSayilan

    private fun oran(k: OnBesOlcek.Kaynak) = when (k) {
        OnBesOlcek.Kaynak.TAHTA -> tahtaOrani
        OnBesOlcek.Kaynak.ODEV -> odevOrani
        OnBesOlcek.Kaynak.KITAP -> kitapOrani
    }

    /** 20 ölçütün düzeyleri (verisi olmayan kaynağın ölçütleri Orta sayılır). */
    val birinciDuzeyler: List<Int> = OnBesOlcek.duzeyler(
        OnBesOlcek.Kaynak.entries.mapNotNull { k -> oran(k)?.let { k to OnBesOlcek.oranDuzeyi(it) } }.toMap(),
        OnBesOlcek.BIRINCI_PERFORMANS,
    )

    /** En az bir kaynakta veri varsa 1. performans yazılır. */
    val birinciVar: Boolean get() = OnBesOlcek.Kaynak.entries.any { oran(it) != null }
    val birinciToplam: Int get() = OnBesOlcek.puan(birinciDuzeyler)

    /** Bir kaynağın bu öğrenciden aldığı puan. */
    fun kaynakPuani(k: OnBesOlcek.Kaynak): Int = OnBesOlcek.BIRINCI_PERFORMANS.getValue(k).sumOf { birinciDuzeyler[it] }
    fun kaynakEnCok(k: OnBesOlcek.Kaynak): Int = OnBesOlcek.BIRINCI_PERFORMANS.getValue(k).size * OnBesOlcek.EN_COK_DUZEY
    fun kaynakKirilan(k: OnBesOlcek.Kaynak): Int = kaynakEnCok(k) - kaynakPuani(k)
    fun kaynakDuzeyi(k: OnBesOlcek.Kaynak): Int? = oran(k)?.let { OnBesOlcek.oranDuzeyi(it) }
    fun kaynakOrani(k: OnBesOlcek.Kaynak): Double? = oran(k)

    /** Tema sınavlarının ortalaması (0–50); sınav girilmemişse null. */
    val sinavPuani: Int? = OnBesOlcek.sinavPuani(sinavlar.map { it.second })
    val davranisPuani: Int = OnBesOlcek.davranisPuani(kayitSayilari)
    val ikinciVar: Boolean get() = sinavPuani != null
    val ikinciToplam: Int get() = (sinavPuani ?: 0) + davranisPuani

    /** Bir olumsuz türden kırılan puan (10 puanlık payın içinden). */
    fun turKirilan(i: Int): Int = OnBesOlcek.TUR_PUANI - OnBesOlcek.turPuani(kayitSayilari.getOrElse(i) { 0 })
    fun turKalan(i: Int): Int = OnBesOlcek.turPuani(kayitSayilari.getOrElse(i) { 0 })
    val davranisKirilan: Int get() = OnBesOlcek.DAVRANIS_EN_COK - davranisPuani

    companion object {
        /** Beş olumsuz kayıt türünün adları ([OnBesOlcek.OLUMSUZ_TURLER] sırasıyla). */
        val TUR_ADLARI = listOf("Geç gelme", "Dersin akışını bozma", "Derste uyuma", "Öğretmene saygısızlık", "Arkadaşa saygısızlık")

        fun olustur(
            tahtaSonuclari: List<TahtaSonucu>,
            ozgunSoru: Int,
            odevDurumlari: List<OdevDurumu>,
            kitapDurumlari: List<KitapDurumu>,
            davranislar: List<DavranisTuru>,
            sinavlar: List<Pair<Int, Int>>,
        ): NotAyrintisi {
            val tahtaPuanlari = tahtaSonuclari.mapNotNull { it.puan }
            val odevler = odevDurumlari.filter { it != OdevDurumu.KONTROLDE_YOK && it != OdevDurumu.VERILISTE_YOK }
            val kitaplar = kitapDurumlari.filter { it != KitapDurumu.OKULDA_YOK }
            return NotAyrintisi(
                tahtaKalkis = tahtaPuanlari.size, tahtaPuani = tahtaPuanlari.sum(), ozgunSoru = ozgunSoru,
                odevSayilan = odevler.size,
                odevPuani = odevler.sumOf { if (it == OdevDurumu.YAPTI) 1.0 else if (it == OdevDurumu.YARIM) 0.5 else 0.0 },
                kitapSayilan = kitaplar.size, kitapGetirdi = kitaplar.count { it == KitapDurumu.GETIRDI },
                kayitSayilari = OnBesOlcek.OLUMSUZ_TURLER.map { t -> davranislar.count { it == t } },
                sinavlar = sinavlar.sortedBy { it.first },
            )
        }
    }
}
