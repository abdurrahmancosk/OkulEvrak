package com.okulevrak.app.data.pansiyon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin

/**
 * Metin tanıma çıktısından tablo kurma. Fikstürler, `tools/ocr-ornek` ile uydurma adlarla üretilmiş bir liste
 * görüntüsünün Tesseract çıktılarıdır (2x, düşük çözünürlük ve 2° eğik).
 */
class OcrTabloTest {
    private fun t(g: Int) = LocalDate.of(2026, 12, g)

    /** Tesseract TSV çıktısındaki kelimeler (eğim verilmez; satır numaraları verilir). */
    private fun tsv(ad: String): List<OcrKelime> = javaClass.getResource("/ocr/$ad")!!.readText().lines().drop(1).mapNotNull { l ->
        val p = l.split('\t')
        if (p.size < 12 || p[0] != "5" || p[11].isBlank()) return@mapNotNull null
        val (sol, ust, gen, yuk) = p.subList(6, 10).map { it.toFloat() }
        OcrKelime(p[11], sol + gen / 2, ust + yuk / 2, gen, yuk, satirNo = (p[2].toInt() * 1000 + p[3].toInt()) * 1000 + p[4].toInt())
    }

    private fun oku(kelimeler: List<OcrKelime>): OkunanListe =
        OkunanListe(listOf(BelletmenListesi.tablo(OcrTablo.satirlar(kelimeler, null), 2026)!!))

    @Test
    fun egikFotograftanGunlerBulunur() {
        val liste = oku(tsv("belletmen-egik.tsv"))
        assertEquals(31, liste.gunSayisi)
        assertEquals(t(1), liste.baslangic)
        assertEquals(t(31), liste.bitis)
        assertEquals("2026 Aralık Ayı Belletmen Öğretmen Listesi", liste.baslik)
        val n = liste.nobetler("Abdullah Koçak")
        assertEquals(listOf(t(3), t(5), t(16), t(31)), n.map { it.tarih })
        assertTrue(n.toString(), n.all { it.gorev == "Belletmen (Erkek)" })
    }

    @Test
    fun eksikOkunanTablodaTarihlerKaybolmaz() {
        // Tesseract bu görüntüde orta sütunların çoğunu okuyamadı; okunanlardan doğru günler çıkmalı
        val liste = oku(tsv("belletmen-2x.tsv"))
        assertEquals(31, liste.gunSayisi)
        assertEquals("2026 Aralık Ayı Belletmen Öğretmen Listesi", liste.baslik)
        val n = liste.nobetler("Abdullah Koçak").map { it.tarih }
        assertTrue(n.toString(), n.containsAll(listOf(t(3), t(5), t(31))) && (n - setOf(t(16))).size == 3)
    }

    @Test
    fun egikVeBolunmusKelimelerleKurulanTablo() {
        // 3° eğik bir fotoğraf: tarih iki kelimeye bölünmüş, bir ad iki satıra taşmış
        val sutunX = listOf(40f, 160f, 300f, 440f)
        val satirlar = listOf(
            listOf("7.12. 2026", "Elif ARSLAN", "Ahmet YURT", "Deniz ÇAKIR"),
            listOf("8.12.2026", "Zeynep KAYA", "Deniz ÇAKIR", "Mehmet KARA"),
            listOf("9.12.2026", "Merve ŞAHİN", "Yusuf ŞEN", "Hasan TUNÇ"),
            listOf("10.12.2026", "Esra KOÇ", "Ali Rıza|AKBULUT", "Deniz ÇAKIR"),
        )
        val kelimeler = mutableListOf<OcrKelime>()
        fun ekle(metin: String, x: Float, y: Float) {
            val a = Math.toRadians(3.0)
            kelimeler += OcrKelime(metin, (x * cos(a) - y * sin(a)).toFloat(), (x * sin(a) + y * cos(a)).toFloat(),
                metin.length * 7f, 14f, aci = 3f)
        }
        // Başlık yazısı ve sütun başlıkları
        var baslikX = 160f
        for (k in "Aralık Ayı Belletmen Listesi".split(' ')) {
            ekle(k, baslikX + k.length * 3.5f, 10f)
            baslikX += k.length * 7f + 5f
        }
        listOf("Tarih", "Belletmen(KIZ)", "Belletmen(ERKEK)", "Belletmen(ERKEK)").forEachIndexed { i, k -> ekle(k, sutunX[i], 45f) }
        satirlar.forEachIndexed { r, hucreler ->
            val y = 80f + r * 30f
            hucreler.forEachIndexed { c, h ->
                val parcalar = h.split('|')
                parcalar.forEachIndexed { satir, parca ->
                    val kelime = parca.split(' ')
                    val genislik = kelime.sumOf { it.length * 7 + 5 }.toFloat()
                    var x = sutunX[c] - genislik / 2
                    for (k in kelime) {
                        ekle(k, x + k.length * 3.5f, y + (satir - (parcalar.size - 1) / 2f) * 12f)
                        x += k.length * 7f + 5f
                    }
                }
            }
        }
        val liste = oku(kelimeler.shuffled(java.util.Random(1)))
        assertEquals(t(7), liste.baslangic)
        assertEquals(4, liste.gunSayisi)
        assertEquals("Aralık Ayı Belletmen Listesi", liste.baslik)
        val n = liste.nobetler("Deniz Çakır")
        assertEquals(listOf(t(7), t(8), t(10)), n.map { it.tarih })
        assertEquals(listOf("Ahmet YURT", "Mehmet KARA", "Ali Rıza AKBULUT"), n.map { it.birlikte })
        assertTrue(n.all { it.gorev == "Belletmen (Erkek)" })
    }
}
