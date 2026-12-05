package com.okulevrak.app.kulup

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.tanh

/**
 * Videonun arka plan müziği: konuya uygun, kodla bestelenen özgün müzik (telif içermez, hazır eser kullanılmaz).
 * Bayramlarda coşkulu marş havası, 10 Kasım'da ağır ve hüzünlü yaylılar ile piyano, Öğretmenler Günü'nde sıcak
 * piyano, medya okuryazarlığında çağdaş elektronik nabız, matematikte oyuncu marimba. Akor yürüyüşü, bas, eşlik,
 * ezgi ve vuruşlar notalardan sentezlenir; sonunda yankı ve yumuşak sınırlayıcı uygulanır. 44,1 kHz tek kanal.
 */
object VideoMuzigi {
    const val ORNEK = 44100

    enum class Tini { PIYANO, CAN, MARIMBA, PENA, BAKIR, YAYLI, BAS }

    /** Akor: kök (MIDI) ve aralıklar. */
    class Akor(val kok: Int, vararg val aralik: Int) {
        val notalar get() = aralik.map { kok + it }
    }

    private fun maj(k: Int) = Akor(k, 0, 4, 7)
    private fun min(k: Int) = Akor(k, 0, 3, 7)

    class Tarz(
        val tempo: Int,
        val akorlar: List<Akor>,
        /** Ezginin kullanacağı dizi (MIDI, artan). */
        val dizi: IntArray,
        val ezgi: Tini?,
        val eslik: Tini?,
        /** Eşlik notası süresi (vuruş cinsinden): 0.5 sekizlik, 0.25 onaltılık, 0 eşlik yok. */
        val eslikAdim: Float,
        val dolgu: Boolean,
        val davul: Davul,
        val bas: Boolean,
        /** Ezgi ritim kalıpları (vuruş süreleri; her biri bir ölçüyü doldurur). */
        val ritimler: List<FloatArray>,
        val ses: Float,
        val yanki: Float,
    )

    enum class Davul { YOK, MARS, HAFIF, ELEKTRONIK, TAHTA }

    private fun dizi(kok: Int, aralik: IntArray): IntArray =
        (0..2).flatMap { o -> aralik.map { kok + 12 * o + it } }.toIntArray()

    private val MAJOR = intArrayOf(0, 2, 4, 5, 7, 9, 11)
    private val MINOR = intArrayOf(0, 2, 3, 5, 7, 8, 10)
    private val PENTATONIK = intArrayOf(0, 2, 4, 7, 9)
    private val MINOR_PENTATONIK = intArrayOf(0, 3, 5, 7, 10)

    fun tarz(konu: Konu): Tarz = when (konu) {
        // Si bemol majör, I–V–vi–IV ve I–IV–V–I: törensel, coşkulu marş havası
        Konu.CUMHURIYET, Konu.ZAFER, Konu.GENCLIK -> Tarz(
            tempo = if (konu == Konu.GENCLIK) 120 else 112,
            akorlar = listOf(maj(58), maj(65), min(67), maj(63), maj(58), maj(63), maj(65), maj(58)),
            dizi = dizi(58, MAJOR), ezgi = Tini.BAKIR, eslik = Tini.CAN, eslikAdim = 1f, dolgu = true,
            davul = Davul.MARS, bas = true,
            ritimler = listOf(floatArrayOf(1.5f, 0.5f, 1f, 1f), floatArrayOf(1f, 1f, 2f), floatArrayOf(0.75f, 0.25f, 1f, 1f, 1f), floatArrayOf(2f, 1f, 1f)),
            ses = 0.9f, yanki = 0.22f,
        )
        // 23 Nisan: çocuk bayramı, daha neşeli ve parlak (Do majör, çan eşlik)
        Konu.ULUSAL_EGEMENLIK -> Tarz(
            tempo = 124,
            akorlar = listOf(maj(60), min(57), maj(65), maj(67), maj(60), maj(65), maj(67), maj(60)),
            dizi = dizi(60, MAJOR), ezgi = Tini.MARIMBA, eslik = Tini.CAN, eslikAdim = 0.5f, dolgu = true,
            davul = Davul.HAFIF, bas = true,
            ritimler = listOf(floatArrayOf(1f, 0.5f, 0.5f, 1f, 1f), floatArrayOf(0.5f, 0.5f, 1f, 2f), floatArrayOf(1f, 1f, 1f, 1f)),
            ses = 0.85f, yanki = 0.2f,
        )
        // Re minör, ağır: Dm–B♭–F–A; yaylılar ve seyrek piyano, vuruş yok
        Konu.ATATURK_ANMA -> Tarz(
            tempo = 58,
            akorlar = listOf(min(50), maj(46), maj(53), maj(45), min(50), min(55), maj(46), maj(45)),
            dizi = dizi(50, MINOR), ezgi = Tini.PIYANO, eslik = null, eslikAdim = 0f, dolgu = true,
            davul = Davul.YOK, bas = true,
            ritimler = listOf(floatArrayOf(2f, 2f), floatArrayOf(3f, 1f), floatArrayOf(4f)),
            ses = 0.62f, yanki = 0.4f,
        )
        // Sol majör, sıcak ve içten: piyano arpejleri
        Konu.OGRETMENLER -> Tarz(
            tempo = 80,
            akorlar = listOf(maj(55), maj(50), min(52), maj(48), maj(55), min(52), maj(48), maj(50)),
            dizi = dizi(55, MAJOR), ezgi = Tini.PIYANO, eslik = Tini.PIYANO, eslikAdim = 0.5f, dolgu = true,
            davul = Davul.YOK, bas = true,
            ritimler = listOf(floatArrayOf(1.5f, 0.5f, 2f), floatArrayOf(1f, 1f, 2f), floatArrayOf(2f, 1f, 1f)),
            ses = 0.75f, yanki = 0.32f,
        )
        // La minör, çağdaş: onaltılık pena nabzı, hafif elektronik vuruş
        Konu.MEDYA -> Tarz(
            tempo = 100,
            akorlar = listOf(min(57), maj(53), maj(60), maj(55)),
            dizi = dizi(57, MINOR_PENTATONIK), ezgi = Tini.CAN, eslik = Tini.PENA, eslikAdim = 0.25f, dolgu = true,
            davul = Davul.ELEKTRONIK, bas = true,
            ritimler = listOf(floatArrayOf(1f, 1f, 1.5f, 0.5f), floatArrayOf(2f, 2f), floatArrayOf(0.5f, 0.5f, 1f, 2f)),
            ses = 0.8f, yanki = 0.25f,
        )
        // Fa majör, oyuncu: marimba arpejleri, pizzicato bas, tahta vuruş
        Konu.MATEMATIK -> Tarz(
            tempo = 108,
            akorlar = listOf(maj(53), min(50), maj(58), maj(60)),
            dizi = dizi(65, PENTATONIK), ezgi = Tini.CAN, eslik = Tini.MARIMBA, eslikAdim = 0.5f, dolgu = false,
            davul = Davul.TAHTA, bas = true,
            ritimler = listOf(floatArrayOf(1f, 0.5f, 0.5f, 2f), floatArrayOf(0.5f, 0.5f, 0.5f, 0.5f, 2f), floatArrayOf(1f, 1f, 2f)),
            ses = 0.8f, yanki = 0.2f,
        )
        // Do majör, aydınlık ve sakin
        Konu.GENEL -> Tarz(
            tempo = 96,
            akorlar = listOf(maj(60), min(57), maj(53), maj(55)),
            dizi = dizi(60, MAJOR), ezgi = Tini.PIYANO, eslik = Tini.PENA, eslikAdim = 0.5f, dolgu = true,
            davul = Davul.HAFIF, bas = true,
            ritimler = listOf(floatArrayOf(1f, 1f, 2f), floatArrayOf(1.5f, 0.5f, 2f), floatArrayOf(1f, 0.5f, 0.5f, 2f)),
            ses = 0.75f, yanki = 0.25f,
        )
    }

    /** [sure] saniyelik müziği üretir (16 bit PCM, tek kanal); başta kısa açılış, sonda yavaşça kısılır. */
    fun uret(konu: Konu, sure: Float): ShortArray = when (konu) {
        Konu.MATEMATIK -> Eserler.bachPreludu(sure)
        Konu.ULUSAL_EGEMENLIK -> Eserler.neseyeOvgu(sure)
        Konu.OGRETMENLER -> Eserler.pachelbelKanonu(sure)
        else -> ozgun(konu, sure)
    }

    /** Kodla bestelenen özgün müzik (kamu malı bir eser düzenlenmemiş konular için). */
    private fun ozgun(konu: Konu, sure: Float): ShortArray {
        val t = tarz(konu)
        val n = (sure * ORNEK).toInt().coerceAtLeast(1)
        val tampon = FloatArray(n)
        val vurus = 60f / t.tempo
        val olcu = 4 * vurus
        val olcuSayisi = (sure / olcu).toInt() + 1
        val rnd = java.util.Random(konu.ordinal * 7919L + 17)

        // Ezgi cümlesi: dört ölçü üretilir, tekrarında son ölçü değişir (akılda kalır)
        val cumle = ezgiCumlesi(t, rnd)
        val cumle2 = ezgiCumlesi(t, rnd)

        for (o in 0 until olcuSayisi) {
            val bas = o * olcu
            val sonOlcu = o == olcuSayisi - 1
            val akor = if (sonOlcu) t.akorlar[0] else t.akorlar[o % t.akorlar.size]
            if (t.dolgu) for (m in akor.notalar) nota(tampon, Tini.YAYLI, m + 12, bas, olcu, 0.09f)
            if (t.bas) {
                if (t.davul == Davul.MARS) {
                    nota(tampon, Tini.BAS, akor.kok - 12, bas, vurus, 0.34f)
                    nota(tampon, Tini.BAS, akor.kok - 5, bas + vurus, vurus, 0.26f)
                    nota(tampon, Tini.BAS, akor.kok - 12, bas + 2 * vurus, vurus, 0.32f)
                    nota(tampon, Tini.BAS, akor.kok - 5, bas + 3 * vurus, vurus, 0.26f)
                } else if (t.tempo < 70) {
                    nota(tampon, Tini.BAS, akor.kok - 12, bas, olcu, 0.28f)
                } else {
                    nota(tampon, Tini.BAS, akor.kok - 12, bas, 1.5f * vurus, 0.32f)
                    nota(tampon, Tini.BAS, akor.kok - 12, bas + 2 * vurus, vurus, 0.26f)
                    nota(tampon, Tini.BAS, akor.kok - 5, bas + 3 * vurus, vurus, 0.22f)
                }
            }
            if (t.eslik != null && t.eslikAdim > 0f && !sonOlcu) {
                val adim = t.eslikAdim * vurus
                val ton = akor.notalar.map { it + 12 } + (akor.kok + 24)
                val sira = listOf(0, 1, 2, 3, 2, 1)
                var i = 0
                var z = 0f
                while (z < olcu - 1e-3f) {
                    val vurgulu = abs(z % vurus) < 1e-3f
                    nota(tampon, t.eslik, ton[sira[i % sira.size]], bas + z, adim * 1.6f, if (vurgulu) 0.16f else 0.11f)
                    i++; z += adim
                }
            }
            // Ezgi: ilk iki ölçü sessiz açılış (eşlik başlar), sonra cümleler
            if (o >= 2 && t.ezgi != null) {
                val c = if (((o - 2) / 4) % 2 == 0) cumle else cumle2
                if (sonOlcu) nota(tampon, t.ezgi, t.akorlar[0].kok + 12, bas, olcu, 0.3f)
                else for ((z, sureN, m) in c[(o - 2) % 4]) {
                    nota(tampon, t.ezgi, m, bas + z * vurus, sureN * vurus, if (t.ezgi == Tini.BAKIR) 0.2f else 0.26f)
                }
            }
            if (!sonOlcu) davul(tampon, t.davul, bas, vurus, o)
            else if (t.davul == Davul.MARS) { vurmak(tampon, ::tokmak, bas, 0.9f); vurmak(tampon, ::trampet, bas, 0.4f) }
        }

        return bitir(tampon, t.ses, t.yanki)
    }

    /** Yankı, ses düzeyi, açılış ve kapanış (video da son saniyede kararır), yumuşak sınırlayıcı. */
    internal fun bitir(tampon: FloatArray, ses: Float, yankiOrani: Float): ShortArray {
        val n = tampon.size
        yanki(tampon, yankiOrani)
        val acilis = (0.25f * ORNEK).toInt()
        val kapanis = (1.8f * ORNEK).toInt().coerceAtMost(n)
        var tepe = 1e-6f
        for (v in tampon) tepe = maxOf(tepe, abs(v))
        val kazanc = 0.9f / tepe * ses
        return ShortArray(n) { i ->
            var v = tampon[i] * kazanc
            if (i < acilis) v *= i.toFloat() / acilis
            if (i > n - kapanis) v *= ((n - i).toFloat() / kapanis).pow(1.5f)
            (tanh(v.toDouble() * 1.1) / tanh(1.1) * 32000).toInt().toShort()
        }
    }

    private data class EzgiNotasi(val baslangic: Float, val sure: Float, val midi: Int)

    /** Dört ölçülük ezgi: güçlü vuruşlarda akor notası, aralarda dizide komşu adım; önceki notaya yakın kalır. */
    private fun ezgiCumlesi(t: Tarz, rnd: java.util.Random): List<List<EzgiNotasi>> {
        val orta = t.akorlar[0].kok + 12
        var son = orta + 4
        return (0 until 4).map { o ->
            val akor = t.akorlar[(o + 2) % t.akorlar.size]
            val ritim = t.ritimler[rnd.nextInt(t.ritimler.size)]
            var z = 0f
            ritim.map { d ->
                val guclu = abs(z - Math.round(z)) < 1e-3f && Math.round(z) % 2 == 0
                val adaylar = if (guclu || o == 3 && z + d >= 4f) {
                    t.dizi.filter { m -> akor.notalar.any { (m - it) % 12 == 0 } }
                } else t.dizi.filter { abs(it - son) in 1..4 }
                val uygun = adaylar.filter { it in orta - 3..orta + 14 }.ifEmpty { listOf(son) }
                val secim = uygun.sortedBy { abs(it - son) + rnd.nextInt(4) }.first()
                son = secim
                EzgiNotasi(z, d, secim).also { z += d }
            }
        }
    }

    internal fun davul(b: FloatArray, d: Davul, bas: Float, vurus: Float, olcu: Int) {
        when (d) {
            Davul.YOK -> {}
            Davul.MARS -> {
                vurmak(b, ::tokmak, bas, 0.8f); vurmak(b, ::tokmak, bas + 2 * vurus, 0.7f)
                vurmak(b, ::trampet, bas + vurus, 0.45f); vurmak(b, ::trampet, bas + 3 * vurus, 0.45f)
                if (olcu % 4 == 3) for (i in 0 until 4) vurmak(b, ::trampet, bas + 3 * vurus + i * vurus / 4, 0.18f + 0.06f * i)
            }
            Davul.HAFIF -> {
                vurmak(b, ::tokmak, bas, 0.5f); vurmak(b, ::tokmak, bas + 2 * vurus, 0.4f)
                for (i in 0 until 8) vurmak(b, ::zil, bas + i * vurus / 2, if (i % 2 == 0) 0.12f else 0.07f)
            }
            Davul.ELEKTRONIK -> {
                vurmak(b, ::tokmak, bas, 0.6f); vurmak(b, ::tokmak, bas + 2.5f * vurus, 0.45f)
                vurmak(b, ::el, bas + vurus, 0.25f); vurmak(b, ::el, bas + 3 * vurus, 0.25f)
                for (i in 0 until 8) vurmak(b, ::zil, bas + i * vurus / 2 + vurus / 4, 0.08f)
            }
            Davul.TAHTA -> {
                vurmak(b, ::tokmak, bas, 0.35f)
                for (i in 0 until 4) vurmak(b, ::tahta, bas + i * vurus + if (i % 2 == 1) vurus / 2 else 0f, 0.16f)
            }
        }
    }

    // ---- Sentez ----

    private const val TABLO = 4096
    private val SINUS = FloatArray(TABLO) { kotlin.math.sin(2 * PI * it / TABLO).toFloat() }
    private fun sin(faz: Double): Float {
        val f = faz - Math.floor(faz)
        return SINUS[(f * TABLO).toInt() and (TABLO - 1)]
    }

    private fun frekans(midi: Int) = 440.0 * 2.0.pow((midi - 69) / 12.0)

    /** Bir notayı [b] tamponuna ekler; [bas] ve [sure] saniye. */
    fun nota(b: FloatArray, tini: Tini, midi: Int, bas: Float, sure: Float, genlik: Float) {
        val f = frekans(midi)
        val ilk = (bas * ORNEK).toInt()
        if (ilk >= b.size) return
        val (kismilar, sonum, atak, birakma) = when (tini) {
            Tini.PIYANO -> Tini4(doubleArrayOf(1.0, 0.5, 0.28, 0.14, 0.08, 0.04), 1.2, 0.004, 0.25)
            Tini.CAN -> Tini4(doubleArrayOf(1.0, 0.0, 0.0, 0.25), 2.2, 0.002, 0.6)
            Tini.MARIMBA -> Tini4(doubleArrayOf(1.0, 0.0, 0.0, 0.32), 6.0, 0.002, 0.15)
            Tini.PENA -> Tini4(doubleArrayOf(1.0, 0.6, 0.35, 0.2, 0.1), 5.0, 0.003, 0.08)
            Tini.BAKIR -> Tini4(doubleArrayOf(1.0, 0.7, 0.5, 0.35, 0.22, 0.14, 0.08), 0.0, 0.05, 0.12)
            Tini.YAYLI -> Tini4(doubleArrayOf(1.0, 0.3, 0.15), 0.0, 0.6, 0.6)
            Tini.BAS -> Tini4(doubleArrayOf(1.0, 0.35, 0.1), 2.5, 0.006, 0.08)
        }
        val tutma = sure.toDouble()
        val toplam = ((tutma + birakma) * ORNEK).toInt()
        val son = minOf(b.size, ilk + toplam)
        val kayma = if (tini == Tini.YAYLI) doubleArrayOf(1.0, 1.004, 0.996) else doubleArrayOf(1.0)
        // Çan: uyumsuz kısmi titreşimler (1; 2,76; 5,4) — tanıdık çan tınısı
        val oranlar = if (tini == Tini.CAN) doubleArrayOf(1.0, 2.76, 5.4, 2.0) else DoubleArray(kismilar.size) { it + 1.0 }
        val katsayi = if (tini == Tini.CAN) doubleArrayOf(1.0, 0.35, 0.12, 0.25) else kismilar
        for (i in ilk until son) {
            val zt = (i - ilk).toDouble() / ORNEK
            var zarf = if (zt < atak) zt / atak else 1.0
            if (sonum > 0) zarf *= exp(-zt * sonum)
            if (zt > tutma) zarf *= maxOf(0.0, 1 - (zt - tutma) / birakma)
            if (zarf < 1e-4) continue
            val titresim = if (tini == Tini.BAKIR && zt > 0.25) 1 + 0.003 * kotlin.math.sin(2 * PI * 5.5 * zt) else 1.0
            var v = 0f
            for (k in kayma) for (h in oranlar.indices) {
                val a = katsayi[h]
                if (a == 0.0) continue
                // Yüksek kısmiler daha çabuk söner (doğal tını)
                val hs = if (sonum > 0 && h > 0) exp(-zt * h * 1.5) else 1.0
                v += (a * hs).toFloat() * sin(f * oranlar[h] * k * titresim * zt)
            }
            b[i] += (v * zarf * genlik / kayma.size).toFloat()
        }
    }

    private data class Tini4(val kismilar: DoubleArray, val sonum: Double, val atak: Double, val birakma: Double)

    internal fun vurmak(b: FloatArray, ses: (Double) -> Float, bas: Float, genlik: Float, sure: Double = 0.4) {
        val ilk = (bas * ORNEK).toInt()
        val son = minOf(b.size, ilk + (sure * ORNEK).toInt())
        for (i in ilk until son) b[i] += ses((i - ilk).toDouble() / ORNEK) * genlik
    }

    private val gurultu = java.util.Random(42).let { r -> FloatArray(ORNEK) { r.nextFloat() * 2 - 1 } }
    private fun gurultu(t: Double) = gurultu[((t * ORNEK).toInt()) % gurultu.size]

    /** Büyük davul: frekansı düşen sinüs. */
    internal fun tokmak(t: Double): Float {
        val faz = 45 * t + 75 * (1 - exp(-t * 30)) / 30 // anlık frekans 120 Hz'den 45 Hz'e iner
        return (sin(faz) * exp(-t * 9)).toFloat()
    }

    /** Trampet: gürültü ve kısa ton. */
    internal fun trampet(t: Double): Float =
        (gurultu(t) * exp(-t * 22) * 0.7 + sin(190 * t) * exp(-t * 30) * 0.4).toFloat()

    internal fun zil(t: Double): Float = ((gurultu(t) - gurultu(t + 1.0 / ORNEK)) * 0.5 * exp(-t * 70)).toFloat()
    internal fun el(t: Double): Float = (gurultu(t) * (exp(-t * 35) + 0.5 * exp(-maxOf(0.0, t - 0.012) * 35)) * 0.5).toFloat()
    internal fun tahta(t: Double): Float = (sin(880 * t) * exp(-t * 45) + sin(1320 * t) * exp(-t * 60) * 0.4).toFloat()

    /** Basit yankı: dört tarak ve iki tüm geçiren süzgeç (Schroeder). */
    private fun yanki(b: FloatArray, oran: Float) {
        if (oran <= 0f) return
        val islak = FloatArray(b.size)
        for ((gecikme, geri) in listOf(1557 to 0.78f, 1617 to 0.77f, 1491 to 0.79f, 1422 to 0.8f)) {
            val tampon = FloatArray(gecikme)
            var i = 0
            var sonuc = 0f
            for (n in b.indices) {
                val y = tampon[i]
                sonuc = y * 0.6f + sonuc * 0.4f // sönümlü geri besleme
                tampon[i] = b[n] + sonuc * geri
                islak[n] += y
                i = (i + 1) % gecikme
            }
        }
        for (gecikme in intArrayOf(225, 556)) {
            val tampon = FloatArray(gecikme)
            var i = 0
            for (n in islak.indices) {
                val y = tampon[i]
                val x = islak[n]
                tampon[i] = x + y * 0.5f
                islak[n] = y - x * 0.5f
                i = (i + 1) % gecikme
            }
        }
        for (n in b.indices) b[n] = b[n] * (1 - oran * 0.5f) + islak[n] * oran * 0.25f
    }
}
