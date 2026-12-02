package com.okulevrak.app.belge

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Belgeyi Word (.docx) dosyası olarak yazar. Harici kütüphane kullanmaz; düzen PDF ile aynıdır
 * (A4, aynı kenar boşlukları, gri etiket sütunu, aynı sütun genişlikleri).
 */
class DocxCizici(private val belge: Belge, private val yaziOlcegi: Float = 1f) {

    fun yaz(cikis: OutputStream) {
        val zip = ZipOutputStream(cikis)
        fun dosya(ad: String, icerik: String) {
            zip.putNextEntry(ZipEntry(ad))
            zip.write(icerik.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        dosya("[Content_Types].xml", TURLER)
        dosya("_rels/.rels", ILISKILER)
        dosya("word/_rels/document.xml.rels", BELGE_ILISKILERI)
        dosya("word/styles.xml", BICEMLER)
        dosya("word/document.xml", govde())
        zip.finish()
    }

    internal fun govde(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<w:document xmlns:w="$W"><w:body>""")
        for (o in belge.ogeler) {
            when (o) {
                is Oge.Baslik -> {
                    if (o.ust.isNotBlank()) append(paragraf(listOf(Parca(o.ust, true)), ortali = true, punto = 21))
                    append(paragraf(listOf(Parca(o.ana, true)), ortali = true, punto = 25))
                    if (o.alt.isNotBlank()) append(paragraf(listOf(Parca(o.alt)), ortali = true))
                    append(paragraf(emptyList(), punto = 8))
                }
                is Oge.Izgara -> {
                    val gen = ICERIK / o.sutun
                    append(tabloBasi(List(o.sutun) { gen }))
                    o.hucreler.chunked(o.sutun).forEach { satir ->
                        append("<w:tr>")
                        satir.forEach { (e, d) ->
                            append(hucre(gen, listOf(
                                paragraf(listOf(Parca(e)), punto = boy(14), renk = "555555"),
                                paragraf(listOf(Parca(d.ifBlank { "—" })), punto = boy(17)),
                            )))
                        }
                        append("</w:tr>")
                    }
                    append("</w:tbl>")
                    append(paragraf(emptyList(), punto = 8))
                }
                is Oge.Satir -> {
                    append(tabloBasi(listOf(ETIKET, ICERIK - ETIKET)))
                    append("<w:tr>")
                    append(hucre(ETIKET, listOf(etiket(o.etiket)), gri = true))
                    append(hucre(ICERIK - ETIKET, paragraflar(o.metin)))
                    append("</w:tr></w:tbl>")
                }
                is Oge.Ikili -> {
                    val e2 = 1560
                    val c = (ICERIK - ETIKET - e2) / 2
                    append(tabloBasi(listOf(ETIKET, c, e2, c)))
                    append("<w:tr>")
                    append(hucre(ETIKET, listOf(etiket(o.etiket1)), gri = true))
                    append(hucre(c, paragraflar(o.metin1)))
                    append(hucre(e2, listOf(etiket(o.etiket2)), gri = true))
                    append(hucre(c, paragraflar(o.metin2)))
                    append("</w:tr></w:tbl>")
                }
                is Oge.AraBaslik -> append(paragraf(listOf(Parca(o.metin, true)), punto = boy(16)))
                is Oge.Tablo -> {
                    val toplam = o.oranlar.sum()
                    val gen = o.oranlar.map { (ICERIK * it / toplam).toInt() }
                    append(tabloBasi(gen))
                    append("<w:tr><w:trPr><w:tblHeader/></w:trPr>")
                    o.basliklar.zip(gen).forEach { (b, w) -> append(hucre(w, listOf(etiket(b)), gri = true)) }
                    append("</w:tr>")
                    o.satirlar.forEach { satir ->
                        append("<w:tr><w:trPr><w:cantSplit/></w:trPr>")
                        satir.zip(gen).forEach { (m, w) -> append(hucre(w, paragraflar(Metin.duz(m.ifBlank { " " })))) }
                        append("</w:tr>")
                    }
                    append("</w:tbl>")
                    append(paragraf(emptyList(), punto = 8))
                }
                is Oge.Imza -> {
                    append(paragraf(emptyList()))
                    val sutun = ICERIK / o.sutunlar.size.coerceAtLeast(1)
                    append(tabloBasi(List(o.sutunlar.size) { sutun }, kenarlik = false))
                    append("<w:tr>")
                    o.sutunlar.forEach { satirlar ->
                        append(hucre(sutun, satirlar.mapIndexed { i, s ->
                            paragraf(listOf(Parca(s)), ortali = true, punto = if (i == satirlar.lastIndex) boy(14) else boy(17),
                                renk = if (i == satirlar.lastIndex) "555555" else null)
                        }))
                    }
                    append("</w:tr></w:tbl>")
                }
            }
        }
        append(paragraf(emptyList(), punto = 2)) // Word belgenin tabloyla bitmesini sevmez
        append("""<w:sectPr><w:pgSz w:w="11906" w:h="16838"/>""")
        append("""<w:pgMar w:top="$KENAR" w:right="$KENAR" w:bottom="$KENAR" w:left="$KENAR" w:header="0" w:footer="0" w:gutter="0"/></w:sectPr>""")
        append("</w:body></w:document>")
    }

    private fun tabloBasi(sutunlar: List<Int>, kenarlik: Boolean = true): String = buildString {
        append("<w:tbl><w:tblPr>")
        append("""<w:tblW w:w="${sutunlar.sum()}" w:type="dxa"/><w:tblLayout w:type="fixed"/>""")
        val tur = if (kenarlik) """w:val="single" w:sz="4" w:space="0" w:color="000000"""" else """w:val="nil""""
        append("<w:tblBorders>")
        listOf("top", "left", "bottom", "right", "insideH", "insideV").forEach { append("<w:$it $tur/>") }
        append("</w:tblBorders>")
        append("""<w:tblCellMar><w:top w:w="50" w:type="dxa"/><w:left w:w="80" w:type="dxa"/>""")
        append("""<w:bottom w:w="50" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tblCellMar>""")
        append("</w:tblPr><w:tblGrid>")
        sutunlar.forEach { append("""<w:gridCol w:w="$it"/>""") }
        append("</w:tblGrid>")
    }

    private fun hucre(genislik: Int, paragraflar: List<String>, gri: Boolean = false): String = buildString {
        append("""<w:tc><w:tcPr><w:tcW w:w="$genislik" w:type="dxa"/>""")
        if (gri) append("""<w:shd w:val="clear" w:color="auto" w:fill="EDEDED"/>""")
        append("</w:tcPr>")
        if (paragraflar.isEmpty()) append(paragraf(emptyList())) else paragraflar.forEach(::append)
        append("</w:tc>")
    }

    private fun etiket(metin: String) = paragraf(listOf(Parca(metin, true)), punto = boy(15))

    /** Yarım punto cinsinden boyut, PDF'teki yazı ölçeğiyle. */
    private fun boy(yarimPunto: Int): Int = Math.round(yarimPunto * yaziOlcegi).coerceAtLeast(10)

    private fun paragraflar(m: Metin): List<String> = m.paragraflar.map { paragraf(it, punto = boy(17)) }

    private fun paragraf(parcalar: List<Parca>, ortali: Boolean = false, punto: Int? = null, renk: String? = null): String = buildString {
        append("<w:p>")
        if (ortali) append("""<w:pPr><w:jc w:val="center"/></w:pPr>""")
        for (p in parcalar) {
            append("<w:r>")
            if (p.kalin || punto != null || renk != null) {
                append("<w:rPr>")
                if (p.kalin) append("<w:b/>")
                renk?.let { append("""<w:color w:val="$it"/>""") }
                punto?.let { append("""<w:sz w:val="$it"/><w:szCs w:val="$it"/>""") }
                append("</w:rPr>")
            }
            append("""<w:t xml:space="preserve">""").append(kacis(p.metin)).append("</w:t></w:r>")
        }
        append("</w:p>")
    }

    companion object {
        private const val W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
        /** Kenar boşluğu ve genişlikler twip cinsinden (1 punto = 20 twip); PDF'teki ölçülerle aynı. */
        private const val KENAR = 680
        private const val ICERIK = 11906 - 2 * KENAR
        private const val ETIKET = 2240

        internal fun kacis(s: String): String = buildString {
            for (c in s) when {
                c == '&' -> append("&amp;")
                c == '<' -> append("&lt;")
                c == '>' -> append("&gt;")
                c == '"' -> append("&quot;")
                c < ' ' && c != '\t' -> append(' ') // XML'de geçersiz denetim karakterleri
                else -> append(c)
            }
        }

        private val TURLER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

        private val ILISKILER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        private val BELGE_ILISKILERI = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        private val BICEMLER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="$W">
<w:docDefaults>
<w:rPrDefault><w:rPr><w:rFonts w:ascii="Arial" w:hAnsi="Arial" w:eastAsia="Arial" w:cs="Arial"/><w:sz w:val="17"/><w:szCs w:val="17"/><w:lang w:val="tr-TR"/></w:rPr></w:rPrDefault>
<w:pPrDefault><w:pPr><w:spacing w:after="0" w:line="252" w:lineRule="auto"/></w:pPr></w:pPrDefault>
</w:docDefaults>
<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>
<w:style w:type="table" w:default="1" w:styleId="TableNormal"><w:name w:val="Normal Table"/><w:tblPr><w:tblInd w:w="0" w:type="dxa"/></w:tblPr></w:style>
</w:styles>"""
    }
}
