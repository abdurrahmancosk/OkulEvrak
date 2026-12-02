package com.okulevrak.app.data.pansiyon

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Metin tanımanın bulduğu bir kelime: merkez, boyut (piksel), eğim (derece) ve metin tanımanın verdiği satır
 * numarası (eğim bilinmiyorsa satırlardan tahmin edilir).
 */
data class OcrKelime(
    val metin: String,
    val x: Float,
    val y: Float,
    val genislik: Float,
    val yukseklik: Float,
    val aci: Float = 0f,
    val satirNo: Int = -1,
) {
    val sol: Float get() = x - genislik / 2
    val sag: Float get() = x + genislik / 2
}

/**
 * Fotoğraf ya da PDF'ten metin tanımayla okunan kelimeleri tablo satırlarına dönüştürür.
 *
 * - Hafif eğik fotoğraflar kelimelerin eğimine göre düzeltilir.
 * - Satırlar, satır başındaki tarih hücrelerine göre bulunur; iki satıra taşan adlar da aynı satıra düşer.
 * - Sütunlar, bütün satırlarda boş kalan dikey şeritlerden çıkarılır.
 *
 * Çıktının başında tablonun üstündeki yazılar (tek hücreli satırlar), sonra varsa başlık satırı ve tarihli
 * satırlar gelir; [BelletmenListesi.tablo] bu biçimi okur.
 */
object OcrTablo {
    private val CIZGI = charArrayOf('|', '¦', '_', '[', ']', '{', '}', ' ')

    private class Cizgi(val kelimeler: List<OcrKelime>) {
        val y: Float = kelimeler.map { it.y }.average().toFloat()
        val metin: String get() = kelimeler.joinToString(" ") { it.metin }
    }

    fun satirlar(kelimeler: List<OcrKelime>, yil: Int?): List<List<String>> {
        // Tablo çizgilerinin okunduğu "|" gibi işaretler atılır
        val ham = kelimeler.map { it.copy(metin = it.metin.trim(*CIZGI)) }
            .filter { w -> w.yukseklik > 0f && w.metin.any { it.isLetterOrDigit() } }
        if (ham.isEmpty()) return emptyList()

        // 1) Eğim düzeltmesi
        val h0 = medyan(ham.map { it.yukseklik })
        val k = dondur(ham, egimBul(ham, h0))
        val h = medyan(k.map { it.yukseklik })

        // 2) Görsel satırlar ve satır başındaki tarihler
        val cizgiler = gorselSatirlar(k, h)
        val tarihler = cizgiler.mapNotNull { tarihKelimeleri(it, yil, h) }.sortedBy { w -> w.map { it.y }.average() }
        if (tarihler.isEmpty()) return cizgiler.map { listOf(it.metin) }
        val capalar = tarihler.map { w -> w.map { it.y }.average().toFloat() }

        // 3) Satır aralığı; her kelime en yakın tarih satırına
        val aralik = if (capalar.size >= 2) medyan(capalar.zipWithNext { a, b -> b - a }).coerceAtLeast(h) else 2.2f * h
        val satirKelimeleri = List(capalar.size) { mutableListOf<OcrKelime>() }
        for (w in k) {
            val i = capalar.indices.minBy { abs(capalar[it] - w.y) }
            if (abs(w.y - capalar[i]) <= 0.55f * aralik) satirKelimeleri[i] += w
        }

        // 4) Başlık satırı: ilk tarih satırının hemen üstünde, geniş boşluklarla hücrelere ayrılan satır.
        //    Üstünde ikinci bir başlık satırı olabilir ("Belletmen" / "(KIZ)").
        val ilkY = capalar.first()
        val ust = cizgiler.filter { it.y < ilkY - 0.55f * aralik }
        val baslik = ust.lastOrNull { it.y >= ilkY - 2.2f * aralik && hucrelereAyir(it.kelimeler, h).size >= 2 }
        val ekBaslik = baslik?.let { b ->
            ust.lastOrNull { it !== b && it.y < b.y && it.y >= b.y - aralik && hucrelereAyir(it.kelimeler, h).size >= 2 }
        }
        val baslikHucreleri = baslik?.let { hucrelereAyir(it.kelimeler, h) }.orEmpty()

        // 5) Sütun sınırları: başlık hücreleri arasından (boş şeritlere oturtularak); başlık yoksa boş şeritlerden.
        //    Tarih sütununun sağ sınırı tarih kelimelerinden kesin olarak belirlenir.
        val bosluklar = sutunSinirlari(satirKelimeleri, h)
        val sinirlar = tarihSiniriEkle(
            if (baslikHucreleri.size >= 2) basliklaBirlestir(baslikHucreleri, bosluklar, h) else bosluklar,
            tarihler, satirKelimeleri, h,
        )
        val sutunSayisi = sinirlar.size + 1
        fun sutun(x: Float) = sinirlar.count { it < x }
        fun hucreler(ws: List<OcrKelime>): List<String> = List(sutunSayisi) { i ->
            gorselSatirlar(ws.filter { sutun(it.x) == i }, h).joinToString(" ") { it.metin }
        }

        // 6) Üstteki yazılar (başlık satırlarının üstündeki tek parça satırlar)
        val ustSinir = (ekBaslik ?: baslik)?.y ?: ilkY
        val ustYazilar = ust.filter { it.y < ustSinir - 0.3f * h && it !== baslik && it !== ekBaslik }

        val sonuc = mutableListOf<List<String>>()
        ustYazilar.forEach { sonuc += listOf(it.metin) }
        if (baslik != null) {
            val ek = ekBaslik?.let { baslikMetinleri(hucrelereAyir(it.kelimeler, h), sinirlar, sutunSayisi) }
            val ana = baslikMetinleri(baslikHucreleri, sinirlar, sutunSayisi)
            sonuc += ana.mapIndexed { i, m -> listOfNotNull(ek?.get(i), m).filter { it.isNotEmpty() }.joinToString(" ") }
        }
        satirKelimeleri.forEach { sonuc += hucreler(it) }
        return sonuc
    }

    /** Satırdaki kelimeleri, aralarında belirgin boşluk (0,6 satır yüksekliği) olan hücrelere ayırır. */
    private fun hucrelereAyir(kelimeler: List<OcrKelime>, h: Float): List<List<OcrKelime>> {
        val sonuc = mutableListOf<MutableList<OcrKelime>>()
        for (w in kelimeler.sortedBy { it.x }) {
            val son = sonuc.lastOrNull()
            if (son != null && w.sol - son.last().sag < 0.6f * h) son += w else sonuc += mutableListOf(w)
        }
        return sonuc
    }

    /**
     * Başlık hücrelerinin arasına sınır koyar; aradaki boş şerit varsa sınır ona oturtulur. Birden çok veri sütununu
     * kaplayan birleşik bir başlığın altındaki ve başlığın dışında kalan boş şerit sınırları da eklenir.
     */
    private fun basliklaBirlestir(hucreler: List<List<OcrKelime>>, bosluklar: List<Float>, h: Float): List<Float> {
        val sinirlar = mutableListOf<Float>()
        for ((a, b) in hucreler.zipWithNext()) {
            val orta = (a.maxOf { it.sag } + b.minOf { it.sol }) / 2
            val aOrta = a.map { it.x }.average().toFloat()
            val bOrta = b.map { it.x }.average().toFloat()
            sinirlar += bosluklar.filter { it > aOrta && it < bOrta }.minByOrNull { abs(it - orta) } ?: orta
        }
        val sol = hucreler.first().minOf { it.sol }
        val sag = hucreler.last().maxOf { it.sag }
        for (b in bosluklar) {
            if (sinirlar.any { abs(it - b) < 1.5f * h }) continue
            val baslikIcinde = hucreler.any { c -> b > c.minOf { it.sol } && b < c.maxOf { it.sag } }
            if (baslikIcinde || b < sol - h || b > sag + h) sinirlar += b
        }
        return sinirlar.sorted()
    }

    /**
     * Başlık hücrelerinin metinleri sütunlara yazılır. İki sütunun sınırına ortalanmış (birleşik) bir başlık her iki
     * sütuna da yazılır.
     */
    private fun baslikMetinleri(hucreler: List<List<OcrKelime>>, sinirlar: List<Float>, sutunSayisi: Int): List<String> {
        val metinler = List(sutunSayisi) { mutableListOf<String>() }
        for (c in hucreler) {
            val orta = (c.minOf { it.sol } + c.maxOf { it.sag }) / 2
            val i = sinirlar.count { it < orta }
            metinler[i] += c.joinToString(" ") { it.metin }
            val solSinir = sinirlar.getOrNull(i - 1)
            val sagSinir = sinirlar.getOrNull(i)
            val genislik = if (solSinir != null && sagSinir != null) sagSinir - solSinir else continue
            if (orta - solSinir < 0.2f * genislik) metinler[i - 1] += c.joinToString(" ") { it.metin }
            else if (sagSinir - orta < 0.2f * genislik) metinler[i + 1] += c.joinToString(" ") { it.metin }
        }
        return metinler.map { it.joinToString(" ") }
    }

    /** Aynı yükseklikteki kelimeleri soldan sağa satırlar hâlinde toplar. */
    private fun gorselSatirlar(kelimeler: List<OcrKelime>, h: Float): List<Cizgi> {
        val gruplar = mutableListOf<MutableList<OcrKelime>>()
        var ortalama = 0f
        for (w in kelimeler.sortedBy { it.y }) {
            val son = gruplar.lastOrNull()
            if (son != null && abs(w.y - ortalama) <= 0.5f * h) {
                son += w
                ortalama += (w.y - ortalama) / son.size
            } else {
                gruplar += mutableListOf(w)
                ortalama = w.y
            }
        }
        return gruplar.map { g -> Cizgi(g.sortedBy { it.x }) }
    }

    /** Satırın en solundaki tarihi oluşturan kelimeler ("1.12.2026" ya da "3.12." + "2026" gibi bölünmüş). */
    private fun tarihKelimeleri(cizgi: Cizgi, yil: Int?, h: Float): List<OcrKelime>? {
        val w = cizgi.kelimeler
        for (i in w.indices) {
            for (n in 1..3) {
                if (i + n > w.size) break
                val pencere = w.subList(i, i + n)
                if (pencere.zipWithNext().any { (a, b) -> b.sol - a.sag > 1.2f * h }) break
                if (TarihOkuyucu.yalnizTarih(pencere.joinToString(" ") { it.metin }, yil) != null) return pencere
            }
        }
        return null
    }

    /**
     * Tarih sütununun sağına bir sınır koyar ve tarih sütununun içine düşen sınırları kaldırır. Metin tanıma bazı
     * hücreleri atladığında boş şeritlerden çıkan sınırlar eksik kalabilir; tarih hücresine ad karışmasın.
     */
    private fun tarihSiniriEkle(sinirlar: List<Float>, tarihler: List<List<OcrKelime>>, satirlar: List<List<OcrKelime>>, h: Float): List<Float> {
        val tarihKelimeleri = tarihler.flatten().toSet()
        val sol = yuzdelik(tarihler.map { w -> w.minOf { it.sol } }, 0.1f)
        val sag = yuzdelik(tarihler.map { w -> w.maxOf { it.sag } }, 0.9f)
        val sonrakiSol = satirlar.flatten().filter { it !in tarihKelimeleri && it.x > sag }.minOfOrNull { it.sol }
        val sinir = if (sonrakiSol != null && sonrakiSol > sag) (sag + sonrakiSol) / 2 else sag + 0.2f * h
        return (sinirlar.filter { it < sol || it > sinir + 0.5f * h } + sinir).sorted()
    }

    private fun yuzdelik(d: List<Float>, oran: Float): Float {
        val s = d.sorted()
        return s[((s.size - 1) * oran).toInt().coerceIn(0, s.lastIndex)]
    }

    /** Bütün satırlarda (en çok %8'inde dolu) boş kalan dikey şeritlerin ortaları. */
    private fun sutunSinirlari(satirlar: List<List<OcrKelime>>, h: Float): List<Float> {
        val hepsi = satirlar.flatten()
        if (hepsi.isEmpty()) return emptyList()
        val sol = hepsi.minOf { it.sol }
        val sag = hepsi.maxOf { it.sag }
        val kova = (h / 4f).coerceAtLeast(0.5f)
        val n = ((sag - sol) / kova).toInt() + 2
        val kapsam = IntArray(n)
        for (satir in satirlar) {
            val dolu = BooleanArray(n)
            for (w in satir) {
                val a = ((w.sol - sol) / kova).toInt().coerceIn(0, n - 1)
                val b = ((w.sag - sol) / kova).toInt().coerceIn(0, n - 1)
                for (j in a..b) dolu[j] = true
            }
            for (j in 0 until n) if (dolu[j]) kapsam[j]++
        }
        val esik = (satirlar.size * 0.08f).toInt()
        val enAzKova = maxOf(1, (0.35f * h / kova).toInt())
        val sinirlar = mutableListOf<Float>()
        var j = 0
        while (j < n) {
            if (kapsam[j] > esik) { j++; continue }
            var e = j
            while (e + 1 < n && kapsam[e + 1] <= esik) e++
            if (j > 0 && e < n - 1 && e - j + 1 >= enAzKova) sinirlar += sol + (j + e + 1) / 2f * kova
            j = e + 1
        }
        return sinirlar
    }

    /**
     * Eğim açısı (derece): kelime merkezleri döndürüldüğünde satırlara en sıkı toplandığı açı (projeksiyon profili).
     * Metin tanıma kelime eğimi verdiyse arama o açının çevresinde yapılır.
     */
    internal fun egimBul(kelimeler: List<OcrKelime>, h: Float): Float {
        if (kelimeler.size < 3 || h <= 0f) return 0f
        val verilen = if (kelimeler.any { abs(it.aci) > 0.01f }) medyan(kelimeler.map { it.aci }).coerceIn(-25f, 25f) else null
        fun puan(aci: Float): Double {
            val rad = Math.toRadians(-aci.toDouble())
            val c = cos(rad); val s = sin(rad)
            val kova = (h / 3.0).coerceAtLeast(0.5)
            val sayac = HashMap<Long, Int>()
            for (w in kelimeler) {
                val y = w.x * s + w.y * c
                sayac.merge(Math.floor(y / kova).toLong(), 1, Int::plus)
            }
            return sayac.values.sumOf { it.toDouble() * it }
        }
        fun ara(merkez: Float, yaricap: Float, adim: Float): Float {
            var enIyi = merkez
            var enIyiPuan = puan(merkez)
            var a = merkez - yaricap
            while (a <= merkez + yaricap + 1e-4f) {
                val p = puan(a)
                if (p > enIyiPuan + 1e-9) { enIyi = a; enIyiPuan = p }
                a += adim
            }
            return enIyi
        }
        val kaba = if (verilen != null) ara(verilen, 1.5f, 0.25f) else ara(0f, 8f, 0.25f)
        return ara(kaba, 0.3f, 0.05f)
    }

    private fun dondur(kelimeler: List<OcrKelime>, aci: Float): List<OcrKelime> {
        if (aci == 0f) return kelimeler
        val rad = Math.toRadians(-aci.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return kelimeler.map { it.copy(x = it.x * c - it.y * s, y = it.x * s + it.y * c) }
    }

    private fun medyan(d: List<Float>): Float {
        if (d.isEmpty()) return 0f
        val s = d.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }
}
