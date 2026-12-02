package com.okulevrak.app.data.pansiyon

import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

/** Türkçe ad ve başlık karşılaştırması için metin yardımcıları. */
object TrMetin {
    val TR: Locale = Locale.forLanguageTag("tr")
    private val HARF = mapOf('Ç' to 'C', 'Ğ' to 'G', 'İ' to 'I', 'Ö' to 'O', 'Ş' to 'S', 'Ü' to 'U', 'Â' to 'A', 'Î' to 'I', 'Û' to 'U')

    /** Metin tanımanın harf yerine okuyabildiği işaretler (yalnızca ad hücrelerinde kullanılır). */
    private val OCR = mapOf('0' to 'O', '1' to 'I', '5' to 'S', '8' to 'B', '$' to 'S', '|' to 'I', '€' to 'E')

    /** Büyük harfe çevirip Türkçe harfleri sadeleştirir ("Koçak" → "KOCAK"); harf dışındakiler boşluk olur. */
    fun sade(metin: String, ocr: Boolean = false): String {
        val b = StringBuilder(metin.length)
        for (c0 in metin.uppercase(TR)) {
            val c = HARF[c0] ?: (if (ocr) OCR[c0] else null) ?: c0
            b.append(if (c in 'A'..'Z') c else ' ')
        }
        return b.toString().trim().replace(BOSLUK, " ")
    }

    fun kelimeler(metin: String, ocr: Boolean = false): List<String> = sade(metin, ocr).split(' ').filter { it.isNotEmpty() }

    /** Levenshtein uzaklığı. */
    fun uzaklik(a: String, b: String): Int {
        if (a == b) return 0
        var onceki = IntArray(b.length + 1) { it }
        var simdiki = IntArray(b.length + 1)
        for (i in 1..a.length) {
            simdiki[0] = i
            for (j in 1..b.length) {
                val bedel = if (a[i - 1] == b[j - 1]) 0 else 1
                simdiki[j] = minOf(simdiki[j - 1] + 1, onceki[j] + 1, onceki[j - 1] + bedel)
            }
            val t = onceki; onceki = simdiki; simdiki = t
        }
        return onceki[b.length]
    }

    /** "Belletmen(KIZ)" → "Belletmen (Kız)": boşlukları düzeltir, tamamı büyük harf kelimeleri Türkçe başlık biçimine çevirir. */
    fun basligiDuzenle(metin: String): String {
        val t = metin.replace(BOSLUK_HER, " ").trim().replace(Regex("""(?<=\S)\("""), " (")
        return t.split(' ').joinToString(" ") { k ->
            val harfler = k.filter { it.isLetter() }
            if (harfler.length >= 2 && harfler == harfler.uppercase(TR)) ilkHarfiBuyut(k.lowercase(TR)) else k
        }
    }

    private fun ilkHarfiBuyut(k: String): String {
        val i = k.indexOfFirst { it.isLetter() }
        return if (i < 0) k else k.substring(0, i) + k[i].titlecase(TR) + k.substring(i + 1)
    }

    fun duzBosluk(metin: String): String = metin.replace(BOSLUK_HER, " ").trim()

    private val BOSLUK = Regex(" +")
    private val BOSLUK_HER = Regex("""\s+""")
}

/** Liste hücrelerindeki tarihleri okur: "1.12.2026", "01/12/26", "1 Aralık 2026 Salı", Excel seri sayısı, "1.12" (yıl verilirse). */
object TarihOkuyucu {
    data class Bulunan(val tarih: LocalDate, val aralik: IntRange)

    private val SAYISAL = Regex("""(?<!\d)(\d{1,2})\s*[./,\-]\s*(\d{1,2})\s*[./,\-]\s*(\d{4}|\d{2})(?!\d)""")
    private val EXCEL = Regex("""^\s*(\d{5})(\.0+)?\s*$""")
    private val AYLI = Regex("""(?<!\d)(\d{1,2})\s*\.?\s+(\p{L}{3,})\.?(?:\s+(\d{4}))?(?!\d)""")
    private val YILSIZ = Regex("""(?<!\d)(\d{1,2})\s*[./]\s*(\d{1,2})(?!\d)(?!\s*[./,\-]\s*\d)""")
    private val AYLAR = listOf("OCAK", "SUBAT", "MART", "NISAN", "MAYIS", "HAZIRAN", "TEMMUZ", "AGUSTOS", "EYLUL", "EKIM", "KASIM", "ARALIK")

    fun bul(metin: String, yil: Int?): Bulunan? {
        SAYISAL.find(metin)?.let { m ->
            val y = m.groupValues[3].toInt().let { if (it < 100) 2000 + it else it }
            gecerli(y, m.groupValues[2].toInt(), m.groupValues[1].toInt())?.let { return Bulunan(it, m.range) }
        }
        EXCEL.find(metin)?.let { m ->
            val n = m.groupValues[1].toLong()
            if (n in 30000..80000) return Bulunan(LocalDate.of(1899, 12, 30).plusDays(n), m.range)
        }
        for (m in AYLI.findAll(metin)) {
            val ay = ayNo(m.groupValues[2]) ?: continue
            val y = m.groupValues[3].toIntOrNull() ?: yil ?: continue
            gecerli(y, ay, m.groupValues[1].toInt())?.let { return Bulunan(it, m.range) }
        }
        if (yil != null) {
            YILSIZ.find(metin)?.let { m ->
                gecerli(yil, m.groupValues[2].toInt(), m.groupValues[1].toInt())?.let { return Bulunan(it, m.range) }
            }
        }
        return null
    }

    fun oku(metin: String, yil: Int?): LocalDate? = bul(metin, yil)?.tarih

    /** Metin tarihten ve en çok bir kelimeden (ör. gün adı) oluşuyorsa tarihi verir; başlık gibi uzun yazılarda null. */
    fun yalnizTarih(metin: String, yil: Int?): LocalDate? {
        val b = bul(metin, yil) ?: return null
        val kalan = metin.removeRange(b.aralik).split(Regex("""\s+""")).count { k -> k.any { it.isLetterOrDigit() } }
        return if (kalan <= 1) b.tarih else null
    }

    private fun ayNo(ad: String): Int? {
        val s = TrMetin.sade(ad)
        if (s.length < 3) return null
        val i = AYLAR.indexOfFirst { it == s || (s.length >= 3 && it.startsWith(s)) }
        return if (i >= 0) i + 1 else null
    }

    private fun gecerli(yil: Int, ay: Int, gun: Int): LocalDate? =
        if (yil !in 2000..2100) null else runCatching { LocalDate.of(yil, ay, gun) }.getOrNull()
}

/**
 * Öğretmenin adını liste hücrelerinde arar. Büyük/küçük harf, Türkçe harfler ("KOCAK" = "Koçak"), göbek adı ya da
 * baş harfi ("Mustafa K. Doğan"), soyadının önce yazılması ve metin tanımanın küçük okuma hataları tolere edilir.
 * Kısa adlarda ("Kara"/"Kaya") yalnızca tam eşleşme kabul edilir.
 */
class AdEslestirici(ad: String) {
    private val parcalar = TrMetin.kelimeler(ad)
    private val bitisik = parcalar.joinToString("")
    val gecerli: Boolean = bitisik.length >= 3

    /**
     * Kelime dizisinde adın kapladığı aralık (ilk ve son kelime) ya da null. [tersSira] açıksa dizinin başında
     * "SOYADI Ad" biçimi de kabul edilir.
     */
    fun bul(kelimeler: List<String>, tersSira: Boolean = false): IntRange? {
        if (!gecerli || kelimeler.isEmpty()) return null
        val ilk = parcalar.first()
        val son = parcalar.last()
        if (parcalar.size == 1) {
            val i = kelimeler.indexOfFirst { benzer(ilk, it) }
            return if (i >= 0) i..i else null
        }
        // Ad ile soyadı arasında en çok bir fazla kelime (göbek adı, baş harf) olabilir.
        for (i in kelimeler.indices) {
            if (!benzer(ilk, kelimeler[i])) continue
            for (j in i + 1..minOf(kelimeler.lastIndex, i + parcalar.size)) {
                if (benzer(son, kelimeler[j])) return i..j
            }
        }
        if (tersSira && kelimeler.size >= 2 && benzer(son, kelimeler[0]) && benzer(ilk, kelimeler[1])) return 0..1
        return null
    }

    /** Hücre metni bu ada ait mi? */
    fun eslesir(hucre: String): Boolean {
        val k = TrMetin.kelimeler(hucre, ocr = true)
        if (bul(k, tersSira = true) != null) return true
        // Bitişik okunmuş ad ("AbdullahKOÇAK"): hücrede addan az kelime varsa harfler birleşik karşılaştırılır.
        if (k.isEmpty() || k.size >= parcalar.size || bitisik.length < 6) return false
        val b = k.joinToString("")
        val izin = if (bitisik.length >= 14) 2 else 1
        return b == bitisik || (abs(b.length - bitisik.length) <= izin && TrMetin.uzaklik(b, bitisik) <= izin)
    }

    private fun benzer(adParcasi: String, kelime: String): Boolean {
        if (adParcasi == kelime) return true
        val uzun = maxOf(adParcasi.length, kelime.length)
        val izin = when {
            minOf(adParcasi.length, kelime.length) < 6 -> 0
            uzun >= 9 -> 2
            else -> 1
        }
        return izin > 0 && abs(adParcasi.length - kelime.length) <= izin && TrMetin.uzaklik(adParcasi, kelime) <= izin
    }
}
