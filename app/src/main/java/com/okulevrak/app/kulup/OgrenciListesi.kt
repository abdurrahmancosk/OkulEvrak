package com.okulevrak.app.kulup

import com.okulevrak.app.data.pansiyon.TrMetin
import com.okulevrak.app.data.plan.XlsOkuyucu
import com.okulevrak.app.data.plan.XlsxOkuyucu
import java.io.ByteArrayInputStream

/**
 * Kulüp öğrenci listesini okur: e-Okul'dan alınan Excel (.xlsx ya da web sayfası biçimindeki .xls), CSV ya da
 * e-Okul ekranından kopyalanıp yapıştırılan metin. Liste telefonda işlenir, hiçbir yere gönderilmez.
 */
object OgrenciListesi {
    data class Ogrenci(val okulNo: String, val adSoyad: String, val sinif: String)

    class Hata(mesaj: String) : Exception(mesaj)

    /** Dosya içeriğini türüne göre okur. */
    fun dosyadan(ad: String, veri: ByteArray): List<Ogrenci> {
        val kucukAd = ad.lowercase()
        val bas = veri.take(8).map { it.toInt() and 0xFF }
        val sonuc = when {
            bas.take(2) == listOf(0x50, 0x4B) -> // zip: .xlsx
                XlsxOkuyucu.oku(ByteArrayInputStream(veri)).asSequence()
                    .map { s -> satirlardan((1..s.satirSayisi).map { r -> (1..s.sutunSayisi).map { c -> s.ham(r, c) } }) }
                    .firstOrNull { it.isNotEmpty() }.orEmpty()
            XlsOkuyucu.xlsMi(veri) -> // e-Okul raporları (eski .xls)
                runCatching { XlsOkuyucu.oku(veri) }.getOrElse { throw Hata("Excel dosyası okunamadı: ${it.message}") }
                    .asSequence().map { satirlardan(it) }.firstOrNull { it.isNotEmpty() }.orEmpty()
            else -> {
                val metin = metinCoz(veri)
                if ("<table" in metin.lowercase() || kucukAd.endsWith(".html") || kucukAd.endsWith(".htm")) satirlardan(htmlTablolari(metin))
                else metinden(metin)
            }
        }
        if (sonuc.isEmpty()) throw Hata("Dosyada öğrenci listesi bulunamadı. Listede \"Adı Soyadı\" sütunu olmalı.")
        return sonuc
    }

    /** Yapıştırılan metin ya da CSV: sekme, noktalı virgül, virgül ya da birden çok boşlukla ayrılmış sütunlar. */
    fun metinden(metin: String): List<Ogrenci> {
        val satirlar = metin.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { l ->
            when {
                '\t' in l -> l.split('\t')
                ';' in l -> l.split(';')
                l.count { it == ',' } >= 2 -> l.split(',')
                Regex("""\S\s{2,}\S""").containsMatchIn(l) -> l.split(Regex("""\s{2,}"""))
                else -> tekSatir(l)
            }.map { it.trim() }
        }
        return satirlardan(satirlar)
    }

    /** "123 Ali Veli 9-A" gibi tek boşluklu satırı sütunlara ayırır. */
    private fun tekSatir(l: String): List<String> {
        val m = Regex("""^(?:(\d{1,3})[.)]?\s+)?(\d{1,6})\s+(.+?)\s+((?:\d{1,2}|HZ|Hazırlık)\s*[-/.]?\s*\(?[A-ZÇĞİÖŞÜ]\)?)$""", RegexOption.IGNORE_CASE).find(l)
            ?: return listOf(l)
        return listOf(m.groupValues[2], m.groupValues[3], m.groupValues[4])
    }

    /** Başlık satırına göre ("Adı Soyadı", "Öğrenci No", "Sınıfı"...) ya da başlık yoksa hücre içeriğine göre. */
    fun satirlardan(satirlar: List<List<String>>): List<Ogrenci> {
        val temiz = satirlar.map { r -> r.map { TrMetin.duzBosluk(it) } }.filter { r -> r.any { it.isNotEmpty() } }
        val bi = temiz.take(15).indexOfFirst { r -> r.any { adSutunuMu(it) } }
        return if (bi >= 0) basliklaOku(temiz, bi) else temiz.mapNotNull(::tahminle)
    }

    private fun adSutunuMu(h: String): Boolean {
        val s = TrMetin.sade(h)
        return s == "ADI" || s == "AD" || s.startsWith("ADI SOYADI") || s.startsWith("AD SOYAD") ||
            s.endsWith("ADI SOYADI") || s == "OGRENCI" || s == "OGRENCININ ADI SOYADI"
    }

    private fun basliklaOku(satirlar: List<List<String>>, bi: Int): List<Ogrenci> {
        // e-Okul raporlarında başlık iki satıra bölünür ("Okul Numarası" üstte, "Adı Soyadı" altta)
        val ust = satirlar.getOrNull(bi - 1).orEmpty()
        val b = (0 until maxOf(satirlar[bi].size, ust.size)).map { c ->
            TrMetin.sade(satirlar[bi].getOrNull(c)?.takeIf { it.isNotBlank() } ?: ust.getOrNull(c).orEmpty())
        }
        fun bul(vararg kosul: (String) -> Boolean) = kosul.firstNotNullOfOrNull { k -> b.indexOfFirst(k).takeIf { it >= 0 } }
        val no = bul({ it.contains("OKUL NO") || it.contains("OGRENCI NO") || it.contains("NUMARA") || it == "OGR NO" },
            { it == "NO" || it == "NO SU" })
        val adSoyad = bul({ it.contains("ADI SOYADI") || it.contains("AD SOYAD") || it == "OGRENCI" })
        val ad = if (adSoyad == null) bul({ it == "ADI" || it == "AD" || it.endsWith(" ADI") }) else null
        val soyad = if (adSoyad == null) bul({ it == "SOYADI" || it == "SOYAD" || it.endsWith(" SOYADI") }) else null
        val sinif = bul({ it.startsWith("SINIF") || it.contains("SUBE") })
        return satirlar.drop(bi + 1).mapNotNull { r ->
            fun h(i: Int?) = i?.let { r.getOrNull(it) }.orEmpty()
            val isim = if (adSoyad != null) h(adSoyad) else listOf(h(ad), h(soyad)).filter { it.isNotEmpty() }.joinToString(" ")
            if (isim.count { it.isLetter() } < 3 || adSutunuMu(isim)) null
            else Ogrenci(h(no).removeSuffix(".0").filter(Char::isDigit), isim, sinifDuzelt(h(sinif)))
        }.distinctBy { it.okulNo.ifEmpty { it.adSoyad } }
    }

    /** Başlıksız satır: sınıf kalıbına uyan hücre sınıf, en uzun sayı okul no, harfli en uzun hücre ad soyad. */
    private fun tahminle(r: List<String>): Ogrenci? {
        val sinifHucresi = r.firstOrNull { SINIF.matches(it.trim()) }
        val sayilar = r.filter { it.matches(Regex("""\d{1,6}""")) }
        val isim = r.filter { it != sinifHucresi && it.count { c -> c.isLetter() } >= 3 && ' ' in it.trim() }.maxByOrNull { it.length }
            ?: return null
        return Ogrenci(sayilar.maxByOrNull { it.length }.orEmpty(), isim, sinifDuzelt(sinifHucresi.orEmpty()))
    }

    private val SINIF = Regex("""(?iu)(\d{1,2}|HZ|HAZIRLIK)\.?\s*(SINIF\p{L}*)?\s*[-/.]?\s*\(?([A-ZÇĞİÖŞÜ])\)?\s*(ŞUBE\p{L}*|SUBE\p{L}*)?""")

    /** "9. Sınıf / A Şubesi", "9/A", "9 A" → "9-A"; "Hazırlık / B" → "HZ-B". */
    fun sinifDuzelt(s: String): String {
        // "SBL - 9. Sınıf / A Şubesi": baştaki okul türü kısaltması atılır
        val t = s.trim().replace(Regex("""^[A-ZÇĞİÖŞÜ]{2,6}\s*-\s*"""), "")
        val m = SINIF.matchEntire(t) ?: return s.trim()
        val seviye = m.groupValues[1].uppercase(TrMetin.TR).let { if (it.startsWith("HAZ") || it == "HZ") "HZ" else it }
        return "$seviye-${m.groupValues[3].uppercase(TrMetin.TR)}"
    }

    /** Sınıf sırası: hazırlık, 9, 10, 11, 12, sonra diğerleri; aynı seviyede şube harfine göre. */
    fun sinifSirasi(sinif: String): String {
        val s = sinifDuzelt(sinif)
        val seviye = s.substringBefore('-')
        val n = if (seviye == "HZ") 0 else seviye.toIntOrNull() ?: 99
        return "%02d%s".format(n, s.substringAfter('-', s))
    }

    /** Basit HTML tablo okuyucu (e-Okul'un .xls uzantılı web sayfası çıktıları için). */
    fun htmlTablolari(html: String): List<List<String>> =
        Regex("""<tr\b[^>]*>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).findAll(html).map { tr ->
            Regex("""<t[dh]\b[^>]*>(.*?)</t[dh]>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .findAll(tr.groupValues[1]).map { varlikCoz(it.groupValues[1].replace(Regex("<[^>]+>"), " ")).trim() }.toList()
        }.toList()

    private fun varlikCoz(s: String): String = s
        .replace(Regex("""&#(\d+);""")) { it.groupValues[1].toInt().toChar().toString() }
        .replace(Regex("""&#x([0-9a-fA-F]+);""")) { it.groupValues[1].toInt(16).toChar().toString() }
        .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")

    /** UTF-8 geçersizse Türkçe Windows kodlamasıyla (windows-1254) çözer. */
    private fun metinCoz(veri: ByteArray): String {
        val utf8 = veri.toString(Charsets.UTF_8)
        if ('�' !in utf8) return utf8.removePrefix("﻿")
        return String(veri, charset("windows-1254"))
    }
}
