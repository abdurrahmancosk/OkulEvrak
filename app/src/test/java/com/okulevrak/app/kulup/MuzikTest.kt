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
