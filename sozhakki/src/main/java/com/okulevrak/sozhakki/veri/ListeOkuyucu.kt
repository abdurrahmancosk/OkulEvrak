package com.okulevrak.sozhakki.veri

import java.util.Locale

/**
 * e-Okul'dan inen .xls öğrenci listelerini (ör. "Sınıf Puan Çizelgesi", OOK07003R091) sınıf sınıf ayırır.
 *
 * Öğrenci satırı: sıra no ve okul no (sayı) ile ad soyad. Sınıflar, öğrenci satırlarının arasına giren başka bir satırla
 * ("Toplam Öğrenci Sayısı", imza satırı…) ya da sıra numarasının yeniden 1'den başlamasıyla ayrılır.
 * Bu raporda sınıf adı yazmaz; sınıf adı bulunamazsa [Blok.ad] boş kalır ve kullanıcıya sorulur.
 */
object ListeOkuyucu {
    data class Ogr(val okulNo: String, val adSoyad: String)
    data class Blok(val ad: String?, val ogrenciler: List<Ogr>)

    class Hata(mesaj: String) : Exception(mesaj)

    private val TR = Locale.forLanguageTag("tr")

    fun dosyadan(veri: ByteArray): List<Blok> {
        if (!XlsOkuyucu.xlsMi(veri)) throw Hata("Bu dosya e-Okul'dan indirilen .xls biçiminde değil.")
        val sayfalar = runCatching { XlsOkuyucu.oku(veri) }.getOrElse { throw Hata("Excel dosyası okunamadı: ${it.message}") }
        val bloklar = sayfalar.flatMap { bloklar(it) }
        if (bloklar.isEmpty()) throw Hata("Dosyada öğrenci listesi bulunamadı.")
        return bloklar
    }

    private data class Satir(val sira: Int?, val ogr: Ogr, val sinif: String?)

    fun bloklar(satirlar: List<List<String>>): List<Blok> {
        val sonuc = mutableListOf<Blok>()
        var simdiki = mutableListOf<Ogr>()
        var simdikiAd: String? = null      // öğrenci satırındaki sınıf hücresinden
        var bekleyenAd: String? = null     // blok öncesindeki başlık satırından
        var sonSira: Int? = null

        fun kapat() {
            if (simdiki.isNotEmpty()) sonuc += Blok(simdikiAd ?: bekleyenAd, simdiki.distinctBy { it.okulNo.ifEmpty { it.adSoyad } })
            if (simdiki.isNotEmpty()) bekleyenAd = null
            simdiki = mutableListOf(); simdikiAd = null; sonSira = null
        }

        for (ham in satirlar) {
            val hucreler = ham.map { duz(it) }
            if (hucreler.all { it.isEmpty() }) continue
            val s = ogrenciSatiri(hucreler)
            if (s == null) {
                kapat()
                hucreler.firstNotNullOfOrNull { sinifAdi(it) }?.let { bekleyenAd = it }
                continue
            }
            val sira = s.sira
            val oncekiSira = sonSira
            val yeniBlok = (sira != null && oncekiSira != null && sira <= oncekiSira) ||
                (s.sinif != null && simdikiAd != null && s.sinif != simdikiAd)
            if (yeniBlok) kapat()
            if (simdiki.isEmpty()) simdikiAd = s.sinif
            simdiki += s.ogr
            sonSira = sira
        }
        kapat()
        return sonuc
    }

    private fun duz(s: String) = s.replace(Regex("\\s+"), " ").trim()

    private val SAYI = Regex("""\d{1,7}(\.0)?""")

    private fun ogrenciSatiri(h: List<String>): Satir? {
        val dolu = h.withIndex().filter { it.value.isNotEmpty() }
        val adIndeks = dolu.firstOrNull { (_, v) -> adMi(v) }?.index ?: return null
        val sayilar = dolu.filter { it.index < adIndeks && SAYI.matches(it.value) }.map { it.value.removeSuffix(".0") }
        // İlk dolu hücre sayı olmalı (sıra ya da okul no); başlık ve imza satırları böyle elenir
        if (dolu.first().index == adIndeks || sayilar.isEmpty() || !SAYI.matches(dolu.first().value)) return null
        val (sira, no) = when {
            sayilar.size >= 2 -> sayilar[0].toIntOrNull() to sayilar[1]
            else -> null to sayilar[0]
        }
        val sinif = dolu.filter { it.index > adIndeks }.firstNotNullOfOrNull { sinifAdi(it.value) }
        return Satir(sira, Ogr(no, h[adIndeks]), sinif)
    }

    /** En az iki sözcüklü, rakamsız, harfle başlayan ve bir sınıf adı olmayan hücre. */
    private fun adMi(v: String): Boolean {
        if (v.any { it.isDigit() } || ' ' !in v || !v.first().isLetter()) return false
        if (v.count { it.isLetter() } < 4) return false
        val b = v.uppercase(TR)
        return listOf("ADI SOYADI", "AD SOYAD", "TOPLAM", "ÖĞRETMEN", "MÜDÜR", "ORTALAMA", "DEVAMSIZ").none { it in b }
    }

    private val SINIF_SUBE = Regex("""(?iu)\b(\d{1,2})\s*\.?\s*(?:sınıf\p{L}*)?\s*[-/]?\s*\(?([A-ZÇĞİÖŞÜ])\)?\s*şube""")
    private val SINIF_KISA = Regex("""(?u)^(?:[A-ZÇĞİÖŞÜ]{2,6}\s*-\s*)?(9|10|11|12)\s*\.?\s*(?:sınıf\s*)?[-/ ]?\s*([A-ZÇĞİÖŞÜ])$""", RegexOption.IGNORE_CASE)

    /** "10. Sınıf / B Şubesi", "10/B", "10-B", "10B" → "10B". */
    fun sinifAdi(v: String): String? {
        val m = SINIF_SUBE.find(v) ?: SINIF_KISA.find(v.trim()) ?: return null
        return m.groupValues[1] + m.groupValues[2].uppercase(TR)
    }
}
