package com.okulevrak.app.data.plan

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Harici kütüphane gerektirmeyen küçük bir .xlsx okuyucu (yalnızca hücre metinleri ve birleştirilmiş hücreler).
 * Android'de ve JVM testlerinde aynı şekilde çalışır.
 */
object XlsxOkuyucu {

    class Sayfa(val ad: String, private val hucreler: Map<Long, String>, private val birlesikler: List<Birlesik>) {
        val satirSayisi: Int = (hucreler.keys.maxOfOrNull { (it shr 20).toInt() } ?: 0)
            .coerceAtLeast(birlesikler.maxOfOrNull { it.sonSatir } ?: 0)
        val sutunSayisi: Int = (hucreler.keys.maxOfOrNull { (it and 0xFFFFF).toInt() } ?: 0)
            .coerceAtLeast(birlesikler.maxOfOrNull { it.sonSutun } ?: 0)

        /** Hücrenin kendi değeri (birleştirmeyi dikkate almadan). 1 tabanlı satır/sütun. */
        fun ham(satir: Int, sutun: Int): String = hucreler[anahtar(satir, sutun)].orEmpty()

        /** Birleştirilmiş bir alanın içindeyse alanın sol üst hücresinin değeri. */
        fun deger(satir: Int, sutun: Int): String {
            val b = birlesikler.firstOrNull { satir in it.ilkSatir..it.sonSatir && sutun in it.ilkSutun..it.sonSutun }
            return if (b != null) ham(b.ilkSatir, b.ilkSutun) else ham(satir, sutun)
        }

        /** Hücre, birden çok sütunu kaplayan bir birleşik alanın parçası mı? */
        fun yatayBirlesik(satir: Int, sutun: Int): Birlesik? =
            birlesikler.firstOrNull { satir in it.ilkSatir..it.sonSatir && sutun in it.ilkSutun..it.sonSutun && it.sonSutun > it.ilkSutun }
    }

    data class Birlesik(val ilkSatir: Int, val ilkSutun: Int, val sonSatir: Int, val sonSutun: Int)

    fun oku(girdi: InputStream): List<Sayfa> {
        val dosyalar = mutableMapOf<String, ByteArray>()
        ZipInputStream(girdi).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (!e.isDirectory) dosyalar[e.name.trimStart('/')] = zip.readBytes()
            }
        }
        val ortak = dosyalar["xl/sharedStrings.xml"]?.let(::ortakMetinler) ?: emptyList()
        val calismaKitabi = xml(dosyalar["xl/workbook.xml"] ?: throw IllegalArgumentException("Geçerli bir .xlsx dosyası değil"))
        val iliskiler = dosyalar["xl/_rels/workbook.xml.rels"]?.let { iliski ->
            elemanlar(xml(iliski).documentElement, "Relationship").associate { it.getAttribute("Id") to it.getAttribute("Target") }
        } ?: emptyMap()

        return elemanlar(calismaKitabi.documentElement, "sheet").mapNotNull { s ->
            val hedef = iliskiler[s.getAttribute("r:id")] ?: return@mapNotNull null
            val yol = if (hedef.startsWith("/")) hedef.trimStart('/') else "xl/$hedef"
            val veri = dosyalar[yol] ?: return@mapNotNull null
            sayfaOku(s.getAttribute("name"), veri, ortak)
        }
    }

    private fun sayfaOku(ad: String, veri: ByteArray, ortak: List<String>): Sayfa {
        val kok = xml(veri).documentElement
        val hucreler = HashMap<Long, String>()
        for (c in elemanlar(kok, "c")) {
            val ref = c.getAttribute("r")
            if (ref.isEmpty()) continue
            val (satir, sutun) = referans(ref)
            val tur = c.getAttribute("t")
            val metin = when (tur) {
                "s" -> elemanlar(c, "v").firstOrNull()?.textContent?.trim()?.toIntOrNull()?.let { ortak.getOrNull(it) }
                "inlineStr" -> elemanlar(c, "t").joinToString("") { it.textContent }
                else -> elemanlar(c, "v").firstOrNull()?.textContent?.let(::sayiDuzelt)
            } ?: continue
            if (metin.isNotEmpty()) hucreler[anahtar(satir, sutun)] = metin
        }
        val birlesikler = elemanlar(kok, "mergeCell").mapNotNull { m ->
            val parca = m.getAttribute("ref").split(":")
            if (parca.size != 2) return@mapNotNull null
            val (s1, c1) = referans(parca[0])
            val (s2, c2) = referans(parca[1])
            Birlesik(s1, c1, s2, c2)
        }
        return Sayfa(ad, hucreler, birlesikler)
    }

    /** "6.0" → "6"; diğer sayılar olduğu gibi. */
    private fun sayiDuzelt(v: String): String {
        val d = v.trim().toDoubleOrNull() ?: return v
        return if (d == Math.floor(d) && !d.isInfinite() && kotlin.math.abs(d) < 1e15) d.toLong().toString() else v.trim()
    }

    private fun ortakMetinler(veri: ByteArray): List<String> =
        elemanlar(xml(veri).documentElement, "si").map { si ->
            // Fonetik (rPh) kısımlarını atla, kalan bütün <t> parçalarını birleştir
            val sb = StringBuilder()
            fun gez(n: Node) {
                if (n is Element && n.tagName.substringAfter(':') == "rPh") return
                if (n is Element && n.tagName.substringAfter(':') == "t") { sb.append(n.textContent); return }
                var c = n.firstChild
                while (c != null) { gez(c); c = c.nextSibling }
            }
            gez(si)
            sb.toString()
        }

    private fun referans(ref: String): Pair<Int, Int> {
        var sutun = 0
        var i = 0
        while (i < ref.length && ref[i].isLetter()) {
            sutun = sutun * 26 + (ref[i].uppercaseChar() - 'A' + 1)
            i++
        }
        return ref.substring(i).toInt() to sutun
    }

    private fun anahtar(satir: Int, sutun: Int): Long = (satir.toLong() shl 20) or sutun.toLong()

    private fun elemanlar(kok: Element, ad: String): List<Element> {
        val liste = kok.getElementsByTagName(ad)
        val sonuc = ArrayList<Element>(liste.length)
        for (i in 0 until liste.length) sonuc += liste.item(i) as Element
        if (sonuc.isEmpty()) {
            // Önekli etiketler (ör. x:c) için yedek arama
            val hepsi = kok.getElementsByTagName("*")
            for (i in 0 until hepsi.length) {
                val e = hepsi.item(i) as Element
                if (e.tagName.substringAfter(':') == ad) sonuc += e
            }
        }
        return sonuc
    }

    private fun xml(veri: ByteArray) = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        isExpandEntityReferences = false
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
    }.newDocumentBuilder().parse(ByteArrayInputStream(veri))
}
