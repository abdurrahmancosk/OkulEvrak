package com.okulevrak.app.kulup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.abs
import kotlin.math.sqrt

/** Video müziği: her konu için süre, ses düzeyi, açılış ve kapanış. Örnekler app/build/ekranlar/muzik-*.wav. */
class MuzikTest {
    @Test
    fun herKonuIcinMuzik() {
        File("build/ekranlar").mkdirs()
        for (k in Konu.entries) {
            val sure = 30f
            val m = VideoMuzigi.uret(k, sure)
            assertEquals((sure * VideoMuzigi.ORNEK).toInt(), m.size)
            val rms = sqrt(m.sumOf { it.toDouble() * it } / m.size)
            assertTrue("$k sessiz", rms > 1500)
            assertTrue("$k çok yüksek", rms < 16000)
            assertTrue(abs(m[0].toInt()) < 100)
            assertTrue(abs(m.last().toInt()) < 200)
            wav(File("build/ekranlar/muzik-${k.name.lowercase()}.wav"), m)
        }
    }

    @Test
    fun eserNotalari() {
        assertEquals(64f, Eserler.NESE.sumOf { it.second.toDouble() }.toFloat())
        assertEquals(32f, Eserler.NESE.take(30).sumOf { it.second.toDouble() }.toFloat())
        assertEquals(67, Eserler.NESE.last().first)
        assertEquals(32, Eserler.NESE_AKOR.size)
        assertEquals(19, Eserler.BACH.size)
        assertEquals(listOf(0, 1, 2, 3, 4, 16, 17, 18), Eserler.bachOlculeri(8))
        assertEquals(18, Eserler.bachOlculeri(30).last())
        // Kanon: her ezgi iki ölçü (8 vuruş), bas dizisi sekiz dörtlük
        Eserler.KANON_EZGI.forEach { assertEquals(8f, it.sumOf { n -> n.second.toDouble() }.toFloat()) }
        assertEquals(8, Eserler.KANON_BAS.size)
        val (devir, vurus) = Eserler.kanonDevri(40f)
        assertTrue(devir * 8 * vurus <= 37.5f + 1e-3f)
    }

    private fun wav(f: File, m: ShortArray) {
        RandomAccessFile(f, "rw").use { d ->
            d.setLength(0)
            fun le32(v: Int) { d.write(byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte())) }
            fun le16(v: Int) { d.write(byteArrayOf(v.toByte(), (v shr 8).toByte())) }
            d.writeBytes("RIFF"); le32(36 + m.size * 2); d.writeBytes("WAVEfmt "); le32(16); le16(1); le16(1)
            le32(VideoMuzigi.ORNEK); le32(VideoMuzigi.ORNEK * 2); le16(2); le16(16); d.writeBytes("data"); le32(m.size * 2)
            val b = ByteArray(m.size * 2)
            for (i in m.indices) { b[2 * i] = m[i].toByte(); b[2 * i + 1] = (m[i].toInt() shr 8).toByte() }
            d.write(b)
        }
    }
}
