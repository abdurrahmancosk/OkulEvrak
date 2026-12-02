package com.okulevrak.app.data.plan

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Eski ikili Excel (.xls, BIFF8) okuyucu: e-Okul raporları (Crystal Reports) bu biçimde iner. Harici kütüphane
 * kullanmaz; yalnızca hücre metinleri ve sayılar okunur. Her sayfa satır-hücre listesi olarak döner.
 */
object XlsOkuyucu {

    class Hata(mesaj: String) : Exception(mesaj)

    fun xlsMi(veri: ByteArray): Boolean =
        veri.size >= 8 && veri.take(8).map { it.toInt() and 0xFF } == listOf(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1)

    fun oku(veri: ByteArray): List<List<List<String>>> {
        val dosya = BilesikDosya(veri)
        return biff(dosya.akis("Workbook") ?: dosya.akis("Book") ?: throw Hata("Excel dosyasında çalışma kitabı bulunamadı"))
    }

    // ------------------------------------------------------------------ OLE2 bileşik dosya

    private class BilesikDosya(private val v: ByteArray) {
        private val b = ByteBuffer.wrap(v).order(ByteOrder.LITTLE_ENDIAN)
        private val sektor = 1 shl b.getShort(0x1E).toInt()
        private val mini = 1 shl b.getShort(0x20).toInt()
        private val miniSinir = b.getInt(0x38)
        private val fat: IntArray
        private val miniFat: IntArray
        private val girdiler: List<Triple<String, Int, Int>> // ad, başlangıç, boyut
        private val kokBaslangic: Int

        init {
            if (!xlsMi(v)) throw Hata("Geçerli bir .xls dosyası değil")
            val difat = mutableListOf<Int>()
            for (i in 0 until 109) b.getInt(0x4C + i * 4).takeIf { it >= 0 }?.let(difat::add)
            var s = b.getInt(0x44)
            var n = b.getInt(0x48)
            while (s >= 0 && n-- > 0) {
                val o = ofset(s)
                for (i in 0 until sektor / 4 - 1) b.getInt(o + i * 4).takeIf { it >= 0 }?.let(difat::add)
                s = b.getInt(o + sektor - 4)
            }
            fat = IntArray(difat.size * sektor / 4) { i -> b.getInt(ofset(difat[i / (sektor / 4)]) + (i % (sektor / 4)) * 4) }
            val dizin = zincir(b.getInt(0x30))
            girdiler = (0 until dizin.size / 128).map { i ->
                val o = i * 128
                val uzunluk = (ByteBuffer.wrap(dizin, o + 0x40, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() - 2).coerceIn(0, 62)
                val ad = String(dizin, o, uzunluk, Charsets.UTF_16LE)
                val bb = ByteBuffer.wrap(dizin).order(ByteOrder.LITTLE_ENDIAN)
                Triple(ad, bb.getInt(o + 0x74), bb.getInt(o + 0x78))
            }
            kokBaslangic = girdiler.firstOrNull()?.second ?: -2
            miniFat = zincir(b.getInt(0x3C)).let { m ->
                val mb = ByteBuffer.wrap(m).order(ByteOrder.LITTLE_ENDIAN)
                IntArray(m.size / 4) { mb.getInt(it * 4) }
            }
        }

        private fun ofset(s: Int) = (s + 1) * sektor

        private fun zincir(ilk: Int): ByteArray {
            val cikis = java.io.ByteArrayOutputStream()
            var s = ilk
            var adim = 0
            while (s >= 0 && adim++ < 1_000_000) {
                val o = ofset(s)
                if (o + sektor > v.size) break
                cikis.write(v, o, sektor)
                s = if (s < fat.size) fat[s] else -2
            }
            return cikis.toByteArray()
        }

        fun akis(ad: String): ByteArray? {
            val g = girdiler.firstOrNull { it.first.equals(ad, ignoreCase = true) } ?: return null
            val (_, ilk, boyut) = g
            if (boyut < miniSinir) {
                val kok = zincir(kokBaslangic)
                val cikis = java.io.ByteArrayOutputStream()
                var s = ilk
                var adim = 0
                while (s >= 0 && adim++ < 1_000_000) {
                    val o = s * mini
                    if (o + mini > kok.size) break
                    cikis.write(kok, o, mini)
                    s = if (s < miniFat.size) miniFat[s] else -2
                }
                return cikis.toByteArray().copyOf(boyut)
            }
            return zincir(ilk).copyOf(boyut)
        }
    }

    // ------------------------------------------------------------------ BIFF8 kayıtları

    private fun biff(w: ByteArray): List<List<List<String>>> {
        val b = ByteBuffer.wrap(w).order(ByteOrder.LITTLE_ENDIAN)
        // Kayıtları (tür, gövde) listesine çevir; SST'nin CONTINUE kayıtları ayrı tutulur
        data class Kayit(val tur: Int, val bas: Int, val uzunluk: Int)
        val kayitlar = mutableListOf<Kayit>()
        var i = 0
        while (i + 4 <= w.size) {
            val tur = b.getShort(i).toInt() and 0xFFFF
            val uzunluk = b.getShort(i + 2).toInt() and 0xFFFF
            if (i + 4 + uzunluk > w.size) break
            kayitlar += Kayit(tur, i + 4, uzunluk)
            i += 4 + uzunluk
        }
        val sst = mutableListOf<String>()
        val sayfalar = mutableListOf<MutableMap<Pair<Int, Int>, String>>()
        var sayfa: MutableMap<Pair<Int, Int>, String>? = null
        var k = 0
        while (k < kayitlar.size) {
            val r = kayitlar[k]
            when (r.tur) {
                0x0809 -> { // BOF: çalışma sayfası
                    val tip = b.getShort(r.bas + 2).toInt() and 0xFFFF
                    sayfa = if (tip == 0x10) mutableMapOf<Pair<Int, Int>, String>().also { sayfalar += it } else null
                }
                0x000A -> sayfa = null
                0x00FC -> { // SST + CONTINUE
                    val parcalar = mutableListOf(w.copyOfRange(r.bas, r.bas + r.uzunluk))
                    while (k + 1 < kayitlar.size && kayitlar[k + 1].tur == 0x003C) {
                        k++
                        parcalar += w.copyOfRange(kayitlar[k].bas, kayitlar[k].bas + kayitlar[k].uzunluk)
                    }
                    sst += sstOku(parcalar)
                }
                0x00FD -> sayfa?.let { s -> // LABELSST
                    s[konum(b, r.bas)] = sst.getOrElse(b.getInt(r.bas + 6)) { "" }
                }
                0x0204 -> sayfa?.let { s -> // LABEL
                    val n = b.getShort(r.bas + 6).toInt() and 0xFFFF
                    val genis = (w[r.bas + 8].toInt() and 1) == 1
                    s[konum(b, r.bas)] = if (genis) String(w, r.bas + 9, n * 2, Charsets.UTF_16LE)
                    else String(w, r.bas + 9, n, Charsets.ISO_8859_1)
                }
                0x0203 -> sayfa?.let { s -> s[konum(b, r.bas)] = sayi(b.getDouble(r.bas + 6)) } // NUMBER
                0x027E -> sayfa?.let { s -> s[konum(b, r.bas)] = sayi(rk(b.getInt(r.bas + 6))) } // RK
                0x00BD -> sayfa?.let { s -> // MULRK
                    val satir = b.getShort(r.bas).toInt() and 0xFFFF
                    val ilkSutun = b.getShort(r.bas + 2).toInt() and 0xFFFF
                    val adet = (r.uzunluk - 6) / 6
                    for (j in 0 until adet) s[satir to ilkSutun + j] = sayi(rk(b.getInt(r.bas + 4 + j * 6 + 2)))
                }
            }
            k++
        }
        return sayfalar.map { s ->
            if (s.isEmpty()) emptyList()
            else {
                val satirSayisi = s.keys.maxOf { it.first } + 1
                val sutunSayisi = s.keys.maxOf { it.second } + 1
                List(satirSayisi) { r -> List(sutunSayisi) { c -> s[r to c].orEmpty() } }
            }
        }
    }

    private fun konum(b: ByteBuffer, bas: Int) = (b.getShort(bas).toInt() and 0xFFFF) to (b.getShort(bas + 2).toInt() and 0xFFFF)

    private fun rk(d: Int): Double {
        val deger = if (d and 2 != 0) (d shr 2).toDouble() else java.lang.Double.longBitsToDouble((d.toLong() and 0xFFFFFFFCL) shl 32)
        return if (d and 1 != 0) deger / 100 else deger
    }

    private fun sayi(d: Double): String =
        if (d == Math.floor(d) && !d.isInfinite() && Math.abs(d) < 1e15) d.toLong().toString() else d.toString()

    /** Paylaşılan metin tablosu; metinler CONTINUE sınırlarında bölünebilir (her parçada yeni bayrak baytı). */
    private fun sstOku(parcalar: List<ByteArray>): List<String> {
        var p = 0
        var o = 8 // toplam ve benzersiz sayısı
        fun bayt(): Int {
            while (o >= parcalar[p].size) { p++; o = 0 }
            return parcalar[p][o++].toInt() and 0xFF
        }
        fun kisa() = bayt() or (bayt() shl 8)
        fun uzun() = kisa() or (kisa() shl 16)
        val sayi = ByteBuffer.wrap(parcalar[0], 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
        val sonuc = ArrayList<String>(sayi.coerceIn(0, 100_000))
        try {
            repeat(sayi) {
                val n = kisa()
                var bayrak = bayt()
                val zengin = if (bayrak and 0x08 != 0) kisa() else 0
                val ek = if (bayrak and 0x04 != 0) uzun() else 0
                val sb = StringBuilder(n)
                var kalan = n
                while (kalan > 0) {
                    if (o >= parcalar[p].size) { p++; o = 0; bayrak = bayt() } // CONTINUE: yeni bayrak
                    val c = if (bayrak and 1 != 0) kisa() else bayt()
                    sb.append(c.toChar())
                    kalan--
                }
                repeat(zengin * 4) { bayt() }
                repeat(ek) { bayt() }
                sonuc += sb.toString()
            }
        } catch (_: IndexOutOfBoundsException) {
            // Bozuk ya da eksik tablo: okunabilenlerle devam
        }
        return sonuc
    }
}
