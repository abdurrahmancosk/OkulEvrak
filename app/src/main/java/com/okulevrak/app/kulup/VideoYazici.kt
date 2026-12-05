package com.okulevrak.app.kulup

import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File

/**
 * Kareleri tuvale çizdirip telefonun donanım kodlayıcısıyla H.264 MP4 dosyası yazar (ses yok).
 * Kareler YUV 4:2:0'a (BT.709, sınırlı aralık) çevrilip açık zaman damgasıyla verilir; böylece video süresi
 * çizim hızından bağımsızdır. Robolectric'te MediaCodec çalışmaz; çizim ve renk dönüşümü ayrı sınanır.
 */
object VideoYazici {
    const val GENISLIK = 1280
    const val YUKSEKLIK = 720
    const val FPS = 25
    private const val BIT_HIZI = 6_000_000
    private const val BEKLEME = 10_000L

    fun yaz(cikis: File, kareSayisi: Int, ciz: (Canvas, Int) -> Unit, ilerleme: (Float) -> Unit = {}) {
        val w = GENISLIK
        val h = YUKSEKLIK
        val tur = MediaFormat.MIMETYPE_VIDEO_AVC
        val bicim = MediaFormat.createVideoFormat(tur, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_HIZI)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
            setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
            setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
        }
        cikis.delete()
        val kodlayici = MediaCodec.createEncoderByType(tur)
        var muxer: MediaMuxer? = null
        var basladi = false
        var basarili = false
        try {
            kodlayici.configure(bicim, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            kodlayici.start()
            muxer = MediaMuxer(cikis.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val tuval = Canvas(bmp)
            val px = IntArray(w * h)
            val yuv = Yuv(w, h)
            val bilgi = MediaCodec.BufferInfo()
            var iz = -1
            var kare = 0
            var girisBitti = false
            var bitti = false
            var sonIlerleme = System.currentTimeMillis()
            while (!bitti) {
                if (!girisBitti) {
                    val i = kodlayici.dequeueInputBuffer(BEKLEME)
                    if (i >= 0) {
                        val zaman = kare * 1_000_000L / FPS
                        if (kare >= kareSayisi) {
                            kodlayici.queueInputBuffer(i, 0, 0, zaman, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            girisBitti = true
                        } else {
                            tuval.drawColor(android.graphics.Color.BLACK)
                            ciz(tuval, kare)
                            bmp.getPixels(px, 0, w, 0, 0, w, h)
                            yuv.cevir(px)
                            val goruntu = kodlayici.getInputImage(i) ?: error("Kodlayıcı görüntü vermedi")
                            yuv.yaz(goruntu)
                            kodlayici.queueInputBuffer(i, 0, w * h * 3 / 2, zaman, 0)
                            kare++
                            ilerleme(kare.toFloat() / kareSayisi)
                        }
                    }
                }
                while (true) {
                    val o = kodlayici.dequeueOutputBuffer(bilgi, if (girisBitti) BEKLEME else 0L)
                    if (o == MediaCodec.INFO_TRY_AGAIN_LATER) break
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        check(!basladi) { "Video biçimi iki kez değişti" }
                        iz = muxer.addTrack(kodlayici.outputFormat)
                        muxer.start()
                        basladi = true
                        continue
                    }
                    if (o < 0) continue
                    sonIlerleme = System.currentTimeMillis()
                    val tampon = kodlayici.getOutputBuffer(o)
                    if (bilgi.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) bilgi.size = 0
                    if (bilgi.size > 0 && basladi && tampon != null) {
                        tampon.position(bilgi.offset)
                        tampon.limit(bilgi.offset + bilgi.size)
                        muxer.writeSampleData(iz, tampon, bilgi)
                    }
                    kodlayici.releaseOutputBuffer(o, false)
                    if (bilgi.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) { bitti = true; break }
                }
                if (girisBitti && System.currentTimeMillis() - sonIlerleme > 10_000) error("Kodlayıcı yanıt vermiyor")
            }
            basarili = basladi
        } finally {
            runCatching { kodlayici.stop() }
            kodlayici.release()
            if (basladi) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            if (!basarili) cikis.delete()
        }
        check(basarili) { "Video yazılamadı" }
    }

    /** ARGB pikselleri YUV 4:2:0 düzlemlerine çevirir (BT.709, sınırlı aralık; renkler 2×2 bloğun ortalaması). */
    class Yuv(private val w: Int, private val h: Int) {
        val y = ByteArray(w * h)
        val u = ByteArray((w / 2) * (h / 2))
        val v = ByteArray((w / 2) * (h / 2))

        fun cevir(px: IntArray) {
            for (i in 0 until w * h) {
                val c = px[i]
                val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
                y[i] = (((47 * r + 157 * g + 16 * b + 128) shr 8) + 16).toByte()
            }
            val cw = w / 2
            for (j in 0 until h / 2) for (i in 0 until cw) {
                val a = (2 * j) * w + 2 * i
                var r = 0; var g = 0; var b = 0
                for (p in intArrayOf(px[a], px[a + 1], px[a + w], px[a + w + 1])) {
                    r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF
                }
                r /= 4; g /= 4; b /= 4
                u[j * cw + i] = (((-26 * r - 86 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255).toByte()
                v[j * cw + i] = (((112 * r - 102 * g - 10 * b + 128) shr 8) + 128).coerceIn(0, 255).toByte()
            }
        }

        /** Düzlemleri kodlayıcının görüntüsüne, satır ve piksel adımlarına uyarak yazar. */
        fun yaz(g: Image) {
            val d = g.planes
            duzlem(d[0], y, w, h)
            duzlem(d[1], u, w / 2, h / 2)
            duzlem(d[2], v, w / 2, h / 2)
        }

        private fun duzlem(p: Image.Plane, kaynak: ByteArray, en: Int, boy: Int) {
            val t = p.buffer
            val satir = p.rowStride
            val adim = p.pixelStride
            if (adim == 1) {
                for (j in 0 until boy) { t.position(j * satir); t.put(kaynak, j * en, en) }
            } else {
                for (j in 0 until boy) {
                    val bas = j * satir
                    for (i in 0 until en) t.put(bas + i * adim, kaynak[j * en + i])
                }
            }
        }
    }
}
