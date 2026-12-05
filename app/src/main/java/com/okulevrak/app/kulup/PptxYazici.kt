package com.okulevrak.app.kulup

import com.okulevrak.app.belge.DocxCizici
import com.okulevrak.app.belge.Logo
import com.okulevrak.app.belge.Logolar
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Sunumu PowerPoint (.pptx, 16:9) dosyası olarak yazar. Harici kütüphane kullanmaz; slaytlar [SlaytDuzeni] şekillerinden
 * düzenlenebilir metin kutuları, şekiller ve resimler olarak kurulur (uygulama içi önizleme ve videoyla aynı düzen).
 * Slaytlar arasında solma geçişi vardır.
 */
object PptxYazici {
    private const val EMU = 9525L // 1 px (1280×720 tuvalde) = 9525 EMU
    private const val YAZI_TIPI = "Calibri"
    private const val SERIF = "Georgia"

    fun yaz(cikis: OutputStream, sunum: Sunum, logolar: Logolar?) {
        val zip = ZipOutputStream(cikis)
        fun dosya(ad: String, icerik: String) {
            zip.putNextEntry(ZipEntry(ad)); zip.write(icerik.toByteArray(Charsets.UTF_8)); zip.closeEntry()
        }
        val l = logolar?.takeIf { !it.bos }
        val n = sunum.slaytlar.size
        dosya("[Content_Types].xml", turler(n))
        dosya("_rels/.rels", KOK_ILISKILER)
        dosya("docProps/core.xml", cekirdek(sunum))
        dosya("docProps/app.xml", UYGULAMA)
        dosya("ppt/presentation.xml", sunumXml(n))
        dosya("ppt/_rels/presentation.xml.rels", sunumIliskileri(n))
        dosya("ppt/theme/theme1.xml", TEMA)
        dosya("ppt/slideMasters/slideMaster1.xml", ASIL)
        dosya("ppt/slideMasters/_rels/slideMaster1.xml.rels", ASIL_ILISKILER)
        dosya("ppt/slideLayouts/slideLayout1.xml", YERLESIM)
        dosya("ppt/slideLayouts/_rels/slideLayout1.xml.rels", YERLESIM_ILISKILER)
        l?.sol?.let { zip.putNextEntry(ZipEntry("ppt/media/logo1.png")); zip.write(it.png); zip.closeEntry() }
        l?.sag?.let { zip.putNextEntry(ZipEntry("ppt/media/logo2.png")); zip.write(it.png); zip.closeEntry() }
        sunum.slaytlar.forEachIndexed { i, s ->
            val sekiller = SlaytDuzeni.sekiller(sunum, s, l)
            dosya("ppt/slides/slide${i + 1}.xml", slaytXml(sekiller, l))
            dosya("ppt/slides/_rels/slide${i + 1}.xml.rels", slaytIliskileri(l))
        }
        zip.finish()
    }

    private fun e(px: Float): Long = Math.round(px * EMU.toDouble())
    private fun x(s: String) = DocxCizici.kacis(s)

    private fun renk(argb: Int): String {
        val hex = String.format("%06X", argb and 0xFFFFFF)
        val a = (argb ushr 24) and 0xFF
        return if (a >= 255) """<a:srgbClr val="$hex"/>""" else """<a:srgbClr val="$hex"><a:alpha val="${a * 100000 / 255}"/></a:srgbClr>"""
    }

    private fun konum(x: Float, y: Float, w: Float, h: Float) =
        """<a:xfrm><a:off x="${e(x)}" y="${e(y)}"/><a:ext cx="${e(w).coerceAtLeast(1)}" cy="${e(h).coerceAtLeast(1)}"/></a:xfrm>"""

    internal fun slaytXml(sekiller: List<Sekil>, l: Logolar?): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<p:sld xmlns:a="$A" xmlns:r="$R" xmlns:p="$P"><p:cSld><p:spTree>""")
        append("""<p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>""")
        append("""<p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>""")
        var id = 2
        for (s in sekiller) {
            val no = id++
            when (s) {
                is Sekil.Kutu -> {
                    val geo = if (s.yuvarlak > 0f) {
                        val adj = (s.yuvarlak / minOf(s.w, s.h) * 100000).toInt().coerceIn(0, 50000)
                        """<a:prstGeom prst="roundRect"><a:avLst><a:gd name="adj" fmla="val $adj"/></a:avLst></a:prstGeom>"""
                    } else """<a:prstGeom prst="rect"><a:avLst/></a:prstGeom>"""
                    append(sekil(no, "Kutu $no", konum(s.x, s.y, s.w, s.h), geo, dolgu(s.renk, s.renk2, s.aci), cizgi(s.cizgi, s.kalinlik), s.golge))
                }
                is Sekil.Elips -> append(sekil(no, "Elips $no", konum(s.x, s.y, s.w, s.h),
                    """<a:prstGeom prst="ellipse"><a:avLst/></a:prstGeom>""", dolgu(s.renk, s.renk2, s.aci), cizgi(s.cizgi, s.kalinlik), s.golge))
                is Sekil.Yildiz -> append(sekil(no, "Yıldız $no", konum(s.cx - s.r, s.cy - s.r, 2 * s.r, 2 * s.r),
                    """<a:prstGeom prst="star5"><a:avLst/></a:prstGeom>""", dolgu(s.renk, null, 0), cizgi(0, 0f), false))
                is Sekil.Yol -> {
                    val b = s.sinir
                    append(sekil(no, "Çizim $no", konum(b[0], b[1], b[2] - b[0], b[3] - b[1]), ozelGeometri(s),
                        dolgu(s.renk, s.renk2, s.aci), cizgi(s.cizgi, s.kalinlik), false))
                }
                is Sekil.Yazi -> append(yazi(no, s))
                is Sekil.Resim -> {
                    val rid = if (l?.sol != null && s.logo === l.sol) "rId2" else "rId3"
                    append("""<p:pic><p:nvPicPr><p:cNvPr id="$no" name="Logo $no"/><p:cNvPicPr><a:picLocks noChangeAspect="1"/></p:cNvPicPr><p:nvPr/></p:nvPicPr>""")
                    append("""<p:blipFill><a:blip r:embed="$rid"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>""")
                    append("""<p:spPr>${konum(s.x, s.y, s.w, s.h)}<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr></p:pic>""")
                }
            }
        }
        append("""</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>""")
        append("""<p:transition spd="slow"><p:fade/></p:transition></p:sld>""")
    }

    private fun sekil(id: Int, ad: String, konum: String, geo: String, dolgu: String, cizgi: String, golge: Boolean) =
        """<p:sp><p:nvSpPr><p:cNvPr id="$id" name="$ad"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr><p:spPr>$konum$geo$dolgu$cizgi""" +
            (if (golge) GOLGE else "") + """</p:spPr></p:sp>"""

    private const val GOLGE = """<a:effectLst><a:outerShdw blurRad="177800" dist="57150" dir="5400000" algn="t" rotWithShape="0">""" +
        """<a:srgbClr val="000000"><a:alpha val="20000"/></a:srgbClr></a:outerShdw></a:effectLst>"""

    /** Düz dolgu ya da renk geçişi (aci: 0 soldan sağa, 90 yukarıdan aşağı, 45 çapraz, 180 sağdan sola); renk 0 ise dolgusuz. */
    private fun dolgu(r: Int, r2: Int?, aci: Int): String = when {
        r == 0 && r2 == null -> "<a:noFill/>"
        r2 == null -> "<a:solidFill>${renk(r)}</a:solidFill>"
        else -> """<a:gradFill rotWithShape="1"><a:gsLst><a:gs pos="0">${renk(r)}</a:gs><a:gs pos="100000">${renk(r2)}</a:gs></a:gsLst>""" +
            """<a:lin ang="${aci * 60000}" scaled="0"/></a:gradFill>"""
    }

    private fun cizgi(r: Int, k: Float): String =
        if (r == 0 || k <= 0f) "<a:ln><a:noFill/></a:ln>"
        else """<a:ln w="${e(k)}" cap="rnd"><a:solidFill>${renk(r)}</a:solidFill><a:round/></a:ln>"""

    /** Serbest çizim: yol noktaları sınır kutusuna göre EMU olarak. */
    private fun ozelGeometri(s: Sekil.Yol): String = buildString {
        val b = s.sinir
        val w = e(b[2] - b[0]).coerceAtLeast(1)
        val h = e(b[3] - b[1]).coerceAtLeast(1)
        fun pt(x: Float, y: Float) = """<a:pt x="${e(x - b[0])}" y="${e(y - b[1])}"/>"""
        append("""<a:custGeom><a:avLst/><a:gdLst/><a:ahLst/><a:cxnLst/><a:rect l="0" t="0" r="r" b="b"/><a:pathLst>""")
        append("""<a:path w="$w" h="$h"""")
        if (s.renk == 0) append(""" fill="none"""")
        append(">")
        YolYapici.gez(s.veri) { k, n ->
            when (k) {
                0 -> append("<a:moveTo>${pt(n[0], n[1])}</a:moveTo>")
                1 -> append("<a:lnTo>${pt(n[0], n[1])}</a:lnTo>")
                2 -> append("<a:cubicBezTo>${pt(n[0], n[1])}${pt(n[2], n[3])}${pt(n[4], n[5])}</a:cubicBezTo>")
                else -> append("<a:close/>")
            }
        }
        append("</a:path></a:pathLst></a:custGeom>")
    }

    private fun yazi(id: Int, s: Sekil.Yazi): String = buildString {
        append("""<p:sp><p:nvSpPr><p:cNvPr id="$id" name="Metin $id"/><p:cNvSpPr txBox="1"/><p:nvPr/></p:nvSpPr>""")
        append("""<p:spPr>${konum(s.x, s.y, s.w, s.h)}<a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/></p:spPr>""")
        val dikey = if (s.ortaDikey) "ctr" else "t"
        append("""<p:txBody><a:bodyPr wrap="square" lIns="0" tIns="0" rIns="0" bIns="0" anchor="$dikey" rtlCol="0"><a:normAutofit/></a:bodyPr><a:lstStyle/>""")
        val hiza = when (s.hiza) { Hiza.SOL -> "l"; Hiza.ORTA -> "ctr"; Hiza.SAG -> "r" }
        val boy = Math.round(s.boy * 75).coerceIn(100, 400000) // px → punto×100 (1 px = 0,75 pt)
        val tip = if (s.serif) SERIF else YAZI_TIPI
        // Harf aralığı (spc) yazılmaz: LibreOffice'te metni bölüp kesiyor
        val aralik = ""
        fun parca(metin: String, kalin: Boolean) = """<a:r><a:rPr lang="tr-TR" sz="$boy" b="${if (kalin) 1 else 0}" i="${if (s.italik) 1 else 0}"$aralik dirty="0">""" +
            """<a:solidFill>${renk(s.renk)}</a:solidFill><a:latin typeface="$tip"/><a:cs typeface="$tip"/></a:rPr><a:t>${x(metin)}</a:t></a:r>"""
        s.metin.split('\n').forEachIndexed { i, p ->
            append("""<a:p><a:pPr algn="$hiza"><a:lnSpc><a:spcPct val="100000"/></a:lnSpc></a:pPr>""")
            if (i == 0 && s.kalinOnEk in 1 until p.length) {
                append(parca(p.substring(0, s.kalinOnEk), true)); append(parca(p.substring(s.kalinOnEk), s.kalin))
            } else if (p.isNotEmpty()) append(parca(p, s.kalin))
            append("""<a:endParaRPr lang="tr-TR" sz="$boy"/></a:p>""")
        }
        append("</p:txBody></p:sp>")
    }

    private fun slaytIliskileri(l: Logolar?) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="$PR">""")
        append("""<Relationship Id="rId1" Type="$RT/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>""")
        if (l?.sol != null) append("""<Relationship Id="rId2" Type="$RT/image" Target="../media/logo1.png"/>""")
        if (l?.sag != null) append("""<Relationship Id="rId3" Type="$RT/image" Target="../media/logo2.png"/>""")
        append("</Relationships>")
    }

    private fun turler(n: Int) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/><Default Extension="png" ContentType="image/png"/>""")
        append("""<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
        append("""<Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>""")
        append("""<Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>""")
        append("""<Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>""")
        for (i in 1..n) append("""<Override PartName="/ppt/slides/slide$i.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
        append("""<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>""")
        append("""<Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>""")
        append("</Types>")
    }

    private fun sunumXml(n: Int) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><p:presentation xmlns:a="$A" xmlns:r="$R" xmlns:p="$P" saveSubsetFonts="1">""")
        append("""<p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst><p:sldIdLst>""")
        for (i in 1..n) append("""<p:sldId id="${255 + i}" r:id="rId${9 + i}"/>""")
        append("""</p:sldIdLst><p:sldSz cx="12192000" cy="6858000"/><p:notesSz cx="6858000" cy="9144000"/></p:presentation>""")
    }

    private fun sunumIliskileri(n: Int) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="$PR">""")
        append("""<Relationship Id="rId1" Type="$RT/slideMaster" Target="slideMasters/slideMaster1.xml"/>""")
        append("""<Relationship Id="rId2" Type="$RT/theme" Target="theme/theme1.xml"/>""")
        for (i in 1..n) append("""<Relationship Id="rId${9 + i}" Type="$RT/slide" Target="slides/slide$i.xml"/>""")
        append("</Relationships>")
    }

    private fun cekirdek(s: Sunum) = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" """ +
        """xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">""" +
        """<dc:title>${x(s.icerik.baslik)}</dc:title><dc:creator>${x(s.kulup)}</dc:creator></cp:coreProperties>"""

    private const val A = "http://schemas.openxmlformats.org/drawingml/2006/main"
    private const val R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val P = "http://schemas.openxmlformats.org/presentationml/2006/main"
    private const val PR = "http://schemas.openxmlformats.org/package/2006/relationships"
    private const val RT = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

    private const val KOK_ILISKILER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="$PR">""" +
        """<Relationship Id="rId1" Type="$RT/officeDocument" Target="ppt/presentation.xml"/>""" +
        """<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>""" +
        """<Relationship Id="rId3" Type="$RT/extended-properties" Target="docProps/app.xml"/></Relationships>"""

    private const val UYGULAMA = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties"><Application>OkulEvrak</Application></Properties>"""

    private const val BOS_AGAC = """<p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>""" +
        """<p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr></p:spTree>"""

    private const val ASIL = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><p:sldMaster xmlns:a="$A" xmlns:r="$R" xmlns:p="$P">""" +
        """<p:cSld><p:bg><p:bgRef idx="1001"><a:schemeClr val="bg1"/></p:bgRef></p:bg>$BOS_AGAC</p:cSld>""" +
        """<p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>""" +
        """<p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst>""" +
        """<p:txStyles><p:titleStyle><a:lvl1pPr><a:defRPr sz="4400"><a:latin typeface="+mj-lt"/></a:defRPr></a:lvl1pPr></p:titleStyle>""" +
        """<p:bodyStyle><a:lvl1pPr><a:defRPr sz="2400"><a:latin typeface="+mn-lt"/></a:defRPr></a:lvl1pPr></p:bodyStyle>""" +
        """<p:otherStyle><a:lvl1pPr><a:defRPr sz="1800"><a:latin typeface="+mn-lt"/></a:defRPr></a:lvl1pPr></p:otherStyle></p:txStyles></p:sldMaster>"""

    private const val ASIL_ILISKILER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="$PR">""" +
        """<Relationship Id="rId1" Type="$RT/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>""" +
        """<Relationship Id="rId2" Type="$RT/theme" Target="../theme/theme1.xml"/></Relationships>"""

    private const val YERLESIM = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><p:sldLayout xmlns:a="$A" xmlns:r="$R" xmlns:p="$P" type="blank" preserve="1">""" +
        """<p:cSld name="Boş">$BOS_AGAC</p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sldLayout>"""

    private const val YERLESIM_ILISKILER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="$PR">""" +
        """<Relationship Id="rId1" Type="$RT/slideMaster" Target="../slideMasters/slideMaster1.xml"/></Relationships>"""

    private fun dolgu(vararg renk: String) = renk.joinToString("") { """<a:solidFill><a:schemeClr val="$it"/></a:solidFill>""" }

    private val TEMA = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><a:theme xmlns:a="$A" name="OkulEvrak"><a:themeElements>""" +
        """<a:clrScheme name="OkulEvrak"><a:dk1><a:srgbClr val="222222"/></a:dk1><a:lt1><a:srgbClr val="FFFFFF"/></a:lt1>""" +
        """<a:dk2><a:srgbClr val="1F3A6E"/></a:dk2><a:lt2><a:srgbClr val="EEF2F8"/></a:lt2>""" +
        """<a:accent1><a:srgbClr val="1F3A6E"/></a:accent1><a:accent2><a:srgbClr val="F28C28"/></a:accent2>""" +
        """<a:accent3><a:srgbClr val="C8102E"/></a:accent3><a:accent4><a:srgbClr val="0F6E78"/></a:accent4>""" +
        """<a:accent5><a:srgbClr val="FFC857"/></a:accent5><a:accent6><a:srgbClr val="2E8B57"/></a:accent6>""" +
        """<a:hlink><a:srgbClr val="0563C1"/></a:hlink><a:folHlink><a:srgbClr val="954F72"/></a:folHlink></a:clrScheme>""" +
        """<a:fontScheme name="OkulEvrak"><a:majorFont><a:latin typeface="$YAZI_TIPI"/><a:ea typeface=""/><a:cs typeface=""/></a:majorFont>""" +
        """<a:minorFont><a:latin typeface="$YAZI_TIPI"/><a:ea typeface=""/><a:cs typeface=""/></a:minorFont></a:fontScheme>""" +
        """<a:fmtScheme name="OkulEvrak"><a:fillStyleLst>${dolgu("phClr", "phClr", "phClr")}</a:fillStyleLst>""" +
        """<a:lnStyleLst>""" + (1..3).joinToString("") { """<a:ln w="${6350 * it}">${dolgu("phClr")}</a:ln>""" } + """</a:lnStyleLst>""" +
        """<a:effectStyleLst>""" + "<a:effectStyle><a:effectLst/></a:effectStyle>".repeat(3) + """</a:effectStyleLst>""" +
        """<a:bgFillStyleLst>${dolgu("phClr", "phClr", "phClr")}</a:bgFillStyleLst></a:fmtScheme>""" +
        """</a:themeElements><a:objectDefaults/><a:extraClrSchemeLst/></a:theme>"""
}
