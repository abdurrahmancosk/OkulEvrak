package com.okulevrak.app.yedek

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class YedeklemeTest {
    @get:Rule val gecici = TemporaryFolder()

    @Test
    fun yedekYazilipAcilir() {
        val vt = gecici.newFile("okulevrak.db").apply { writeText("veritabani") }
        val belge = gecici.newFile("a.pdf").apply { writeText("pdf") }
        val tercih = gecici.newFile("okulevrak.xml").apply { writeText("<map/>") }
        val cikis = ByteArrayOutputStream()
        Yedekleme.yaz(cikis, Yedekleme.Bilgi("2026-12-03T10:00", "0.8.0", 5, 1), vt, listOf(belge), tercih)
        val hedef = gecici.newFolder("acilan")
        val b = Yedekleme.ac(ByteArrayInputStream(cikis.toByteArray()), hedef, 5)
        assertEquals(1, b.tutanakSayisi)
        assertEquals("veritabani", hedef.resolve("okulevrak.db").readText())
        assertEquals("pdf", hedef.resolve("belgeler/a.pdf").readText())
        assertEquals("<map/>", hedef.resolve("okulevrak.xml").readText())
        // Uygulamadan yeni bir şemayla alınmış yedek reddedilir
        assertThrows(Yedekleme.Hata::class.java) { Yedekleme.ac(ByteArrayInputStream(cikis.toByteArray()), gecici.newFolder("eski"), 4) }
    }

    @Test
    fun yabanciVeBozukDosyalarReddedilir() {
        fun zip(vararg girdiler: Pair<String, String>) = ByteArrayOutputStream().also { o ->
            ZipOutputStream(o).use { z -> girdiler.forEach { (ad, m) -> z.putNextEntry(ZipEntry(ad)); z.write(m.toByteArray()); z.closeEntry() } }
        }.toByteArray()
        assertThrows(Yedekleme.Hata::class.java) { Yedekleme.ac(ByteArrayInputStream(zip("x.txt" to "a")), gecici.newFolder("h1"), 5) }
        assertThrows(Yedekleme.Hata::class.java) {
            Yedekleme.ac(ByteArrayInputStream(zip("../../kotu.txt" to "a")), gecici.newFolder("h2"), 5)
        }
    }
}
