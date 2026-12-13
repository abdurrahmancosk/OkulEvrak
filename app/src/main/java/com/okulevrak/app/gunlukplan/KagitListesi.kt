package com.okulevrak.app.gunlukplan

import android.content.Context
import com.okulevrak.app.belge.DersKagitlari
import com.okulevrak.app.belge.DersKitaplari

/**
 * Bir dersin (ya da birleşik bloğun) açılabilen kâğıtları ve ders kitabı sayfaları: Günlük plan ekranındaki kart ile
 * Ders ayrıntısındaki "Kâğıtlar ve kitap" sayfası aynı listeyi kullanır.
 */
object KagitListesi {
    /** Bir düğme: 9–12. sınıf kâğıtlarında [tur] dolu (öğrenci/cevap), hazırlık kâğıtlarında [hazirlik] doğru ve [tur] boştur. */
    data class Eylem(val etiket: String, val tur: CalismaKagitlari.Tur?, val kod: String, val hazirlik: Boolean = false)

    /** Bir kâğıt (ya da kâğıt çifti) ve varsa ders kitabı sayfaları; [ana] dersin asıl kâğıdı, değilse ek kâğıttır. */
    data class Grup(val baslik: String, val ana: Boolean, val eylemler: List<Eylem>, val kitapKod: String?, val kitapMetin: String?)

    fun olustur(baglam: Context, hz: HazirPlan): List<Grup> {
        fun kitap(kod: String) = if (DersKitaplari.acilabilir(baglam, kod)) DersKitaplari.bul(baglam, kod)?.metin else null
        val sonuc = mutableListOf<Grup>()
        if (hz.hazirPlanUygun) {
            val dersler = hz.hazirDersler
            dersler.forEach { d ->
                val onek = if (dersler.size > 1) "${d.sira}. ders · " else ""
                val turler = CalismaKagitlari.Tur.entries.filter { CalismaKagitlari.varMi(baglam, d.id, it) }
                val km = kitap(d.id)
                if (turler.isNotEmpty() || km != null) {
                    sonuc += Grup(onek + "Çalışma kâğıdı", true, turler.map { Eylem(kisaAd(it), it, d.id) }, if (km != null) d.id else null, km)
                }
                CalismaKagitlari.ekler(baglam, d.id).forEach { ek ->
                    val ekTurler = CalismaKagitlari.Tur.entries.filter { CalismaKagitlari.varMi(baglam, ek.id, it) }
                    val ekKitap = kitap(ek.id)
                    if (ekTurler.isNotEmpty() || ekKitap != null) {
                        sonuc += Grup(onek + ek.ad, false, ekTurler.map { Eylem(kisaAd(it), it, ek.id) }, if (ekKitap != null) ek.id else null, ekKitap)
                    }
                }
            }
        } else if (hz.hazirlikSira.isNotEmpty()) {
            val liste = DersKagitlari.liste(baglam)
            hz.hazirlikSira.flatMap { HazirlikKagitSirasi.kagitlar(liste, it) }.forEachIndexed { i, k ->
                val km = kitap(k.kod)
                sonuc += Grup("${k.tur} · ${k.baslik}", i == 0, listOf(Eylem("Kâğıdı aç", null, k.kod, hazirlik = true)), if (km != null) k.kod else null, km)
            }
        }
        return sonuc
    }

    private fun kisaAd(t: CalismaKagitlari.Tur) = if (t == CalismaKagitlari.Tur.OGRENCI) "Öğrenci" else "Cevap"
}
