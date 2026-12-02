package com.okulevrak.app.gunlukplan

import com.okulevrak.app.belge.Belge
import com.okulevrak.app.belge.Metin
import com.okulevrak.app.belge.Oge
import com.okulevrak.app.belge.Parca
import java.util.Locale

/** Günlük planın sabit şablonu (`docs/PLAN.md` §8): içerikten belge öğeleri. */
object GunlukPlanBelgesi {
    private val TR = Locale.forLanguageTag("tr")

    fun belge(i: GunlukPlanIcerik): Belge = Belge(listOf(
        Oge.Baslik(
            ust = i.okul.uppercase(TR),
            ana = "GÜNLÜK DERS PLANI",
            alt = i.egitimYili.takeIf { it.isNotBlank() }?.let { "$it Eğitim-Öğretim Yılı" }.orEmpty(),
        ),
        Oge.Izgara(listOf(
            "Ders" to i.ders, "Sınıf / Şube" to i.sinif, "Tarih" to i.tarih,
            "Hafta" to i.hafta, "Ders saati" to i.dersSaati, "Süre" to i.sure,
        )),
        Oge.Satir("ÜNİTE / TEMA", Metin.duz(i.unite)),
        Oge.Satir("KONU (İÇERİK ÇERÇEVESİ)", Metin.duz(i.konu)),
        Oge.Satir(i.ciktiEtiketi, cikti(i)),
        // Eski müfredatta süreç bileşeni yoktur; o sütunda kazanım açıklaması bulunur
        Oge.Satir(if (i.ciktiEtiketi == "KAZANIM") "KAZANIM AÇIKLAMASI" else "SÜREÇ BİLEŞENLERİ", Metin.duz(i.surecBilesenleri)),
        Oge.Satir("BECERİLER", Metin.duz(i.beceriler, etiketleriKalin = true)),
        Oge.Satir("KAYNAK", Metin.duz(i.kaynak)),
        Oge.Satir("ÖĞRENME-ÖĞRETME YAŞANTILARI", Metin(listOf(
            adim("Ön bilgi / köprü kurma", i.onBilgiSure, i.onBilgi),
            adim("Giriş (dikkat çekme)", i.girisSure, i.giris),
            adim("Gelişme (işleniş)", i.gelismeSure, i.gelisme),
            adim("Sonuç (özet, pekiştirme)", i.sonucSure, i.sonuc),
        ))),
        Oge.Ikili("YÖNTEM VE TEKNİKLER", Metin.duz(i.yontem), "ARAÇ-GEREÇ", Metin.duz(i.aracGerec)),
        Oge.Satir("ÖLÇME VE DEĞERLENDİRME", Metin.duz(i.olcme)),
        Oge.Satir("FARKLILAŞTIRMA", Metin.duz(i.farklilastirma, etiketleriKalin = true)),
        Oge.Satir("ÖDEV / AÇIKLAMA", Metin.duz(i.odev)),
        Oge.Imza(listOf(
            listOf("Ders Öğretmeni", i.ogretmen.ifBlank { " " }, "İmza"),
            listOf("Uygundur", i.onayTarihi, "Okul Müdürü", i.mudur.ifBlank { " " }, "İmza"),
        )),
    ), enKucukYazi = 0.8f)

    private fun cikti(i: GunlukPlanIcerik): Metin = when {
        i.ciktiKodu.isBlank() -> Metin.duz(i.ciktiMetni)
        else -> Metin(listOf(listOf(Parca(i.ciktiKodu + " ", kalin = true), Parca(i.ciktiMetni.trim()))))
    }

    private fun adim(ad: String, dakika: Int, metin: String) =
        listOf(Parca("$ad ($dakika dk): ", kalin = true), Parca(metin.trim().ifEmpty { "—" }))

    /** Dosya adı: "Günlük plan 9-C 2026-12-02 (3-4. ders)". */
    fun dosyaAdi(i: GunlukPlanIcerik, tarih: java.time.LocalDate, saatler: List<Int>): String {
        val ders = if (saatler.size == 1) "${saatler.first()}. ders" else "${saatler.first()}-${saatler.last()}. ders"
        return "Günlük plan ${i.sinif} $tarih ($ders)".replace(Regex("""[\\/:*?"<>|]"""), "-")
    }
}
