package com.okulevrak.app.kulup

import com.okulevrak.app.belge.Logo

/**
 * Slayt, afiş ve video karelerinin yapı taşı. Konumlar tuval pikselidir (slayt 1280×720, afiş 595×842);
 * PowerPoint'te 1 px = 9525 EMU. Aynı şekiller [SlaytCizici] ile Android tuvaline, [PptxYazici] ile .pptx'e yazılır.
 */
sealed class Sekil {
    /** Videoda görünme sırası: -1 hep görünür (zemin, alt bilgi), 0, 1, 2... sırayla belirir. */
    abstract val giris: Int
    /** Videoda zemin deseni gibi yavaşça kayar. */
    open val hareketli: Boolean get() = false

    /**
     * Dikdörtgen. [renk2] verilirse [aci] yönünde renk geçişi (0: soldan sağa, 90: yukarıdan aşağı, 45: çapraz).
     * [cizgi] (kenar rengi, 0 = yok) ve [kalinlik] kenar çizgisidir; [golge] yumuşak gölge verir.
     */
    data class Kutu(
        val x: Float, val y: Float, val w: Float, val h: Float, val renk: Int, val yuvarlak: Float = 0f,
        override val giris: Int = -1, override val hareketli: Boolean = false,
        val renk2: Int? = null, val aci: Int = 90, val golge: Boolean = false, val cizgi: Int = 0, val kalinlik: Float = 0f,
    ) : Sekil()

    data class Elips(
        val x: Float, val y: Float, val w: Float, val h: Float, val renk: Int,
        override val giris: Int = -1, override val hareketli: Boolean = false,
        val renk2: Int? = null, val aci: Int = 90, val cizgi: Int = 0, val kalinlik: Float = 0f, val golge: Boolean = false,
    ) : Sekil()

    data class Yildiz(val cx: Float, val cy: Float, val r: Float, val renk: Int,
                      override val giris: Int = -1, override val hareketli: Boolean = false) : Sekil()

    /**
     * Serbest çizim (eğri ve doğrulardan yol, bkz. [YolYapici]). [renk] dolgu (0 = dolgusuz), [cizgi] ve [kalinlik] çizgi.
     * Alt yollar birbirinin üstüne binmemelidir (PowerPoint ile Android'in dolgu kuralı aynı sonucu versin diye).
     */
    class Yol(
        val veri: FloatArray, val renk: Int, val cizgi: Int = 0, val kalinlik: Float = 0f,
        val renk2: Int? = null, val aci: Int = 90,
        override val giris: Int = -1, override val hareketli: Boolean = false,
    ) : Sekil() {
        /** Kontrol noktaları dahil sınır kutusu: sol, üst, sağ, alt. */
        val sinir: FloatArray by lazy {
            var x0 = Float.MAX_VALUE; var y0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var y1 = -Float.MAX_VALUE
            YolYapici.gez(veri) { _, n ->
                for (i in 0 until n.size / 2) {
                    x0 = minOf(x0, n[2 * i]); x1 = maxOf(x1, n[2 * i]); y0 = minOf(y0, n[2 * i + 1]); y1 = maxOf(y1, n[2 * i + 1])
                }
            }
            if (x0 > x1) floatArrayOf(0f, 0f, 1f, 1f) else floatArrayOf(x0, y0, maxOf(x1, x0 + 1f), maxOf(y1, y0 + 1f))
        }
    }

    data class Yazi(
        val x: Float, val y: Float, val w: Float, val h: Float, val metin: String, val boy: Float, val renk: Int,
        val kalin: Boolean = false, val italik: Boolean = false, val hiza: Hiza = Hiza.SOL, val ortaDikey: Boolean = false,
        /** Baştaki bu kadar karakter kalın yazılır (ör. "29 Ekim 1923:"). */
        val kalinOnEk: Int = 0,
        override val giris: Int = -1, override val hareketli: Boolean = false,
        /** Tırnaklı yazı (sözler) için. */
        val serif: Boolean = false,
        /** Harf aralığı (em); küçük etiketlerde. */
        val aralik: Float = 0f,
    ) : Sekil()

    data class Resim(val x: Float, val y: Float, val w: Float, val h: Float, val logo: Logo, override val giris: Int = -1) : Sekil()
}

enum class Hiza { SOL, ORTA, SAG }

/** Renk yardımcıları. */
object Renk {
    fun saydam(renk: Int, alfa: Int) = (renk and 0x00FFFFFF) or (alfa.coerceIn(0, 255) shl 24)

    /** İki rengin karışımı (t = 0 → a, 1 → b). */
    fun karis(a: Int, b: Int, t: Float): Int {
        fun k(s: Int) = ((((a shr s) and 0xFF) * (1 - t) + ((b shr s) and 0xFF) * t).toInt() and 0xFF) shl s
        return k(24) or k(16) or k(8) or k(0)
    }

    fun parlaklik(r: Int): Double = (0.299 * ((r shr 16) and 0xFF) + 0.587 * ((r shr 8) and 0xFF) + 0.114 * (r and 0xFF)) / 255
}

/**
 * Yol kurucu. Veri dizisi: 0 x y (başla), 1 x y (doğru), 2 x1 y1 x2 y2 x y (eğri), 3 (kapat).
 * [donustur] verilirse her nokta ondan geçirilir (dalgalanan bayrak gibi bükülmeler için).
 */
class YolYapici(private val donustur: ((Float, Float) -> Pair<Float, Float>)? = null) {
    private val v = ArrayList<Float>(256)
    private var sonX = 0f
    private var sonY = 0f
    private var bos = true

    private fun nokta(x: Float, y: Float) {
        val (a, b) = donustur?.invoke(x, y) ?: (x to y)
        v += a; v += b
    }

    fun m(x: Float, y: Float) = apply { v += 0f; nokta(x, y); sonX = x; sonY = y; bos = false }
    fun l(x: Float, y: Float) = apply { if (bos) m(x, y) else { v += 1f; nokta(x, y); sonX = x; sonY = y } }
    fun c(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) = apply {
        v += 2f; nokta(x1, y1); nokta(x2, y2); nokta(x, y); sonX = x; sonY = y
    }
    fun z() = apply { v += 3f; bos = true }

    /** Bükülmede düz çizgi de eğilsin diye doğruyu [parca] parçaya böler. */
    fun lParcali(x: Float, y: Float, parca: Int = 16) = apply {
        val x0 = sonX; val y0 = sonY
        for (i in 1..parca) l(x0 + (x - x0) * i / parca, y0 + (y - y0) * i / parca)
    }

    /**
     * Yay (derece; y aşağı doğru, açı saat yönünde artar). [baglan] ise başlangıca doğruyla gelinir, değilse yeni alt yol başlar.
     * 90°'yi aşan yaylar parçalanır (kübik eğri yaklaşımı).
     */
    fun yay(cx: Float, cy: Float, rx: Float, ry: Float, a0: Float, a1: Float, baglan: Boolean = true) = apply {
        val r0 = Math.toRadians(a0.toDouble())
        val sx = cx + rx * Math.cos(r0).toFloat()
        val sy = cy + ry * Math.sin(r0).toFloat()
        if (baglan && !bos) l(sx, sy) else m(sx, sy)
        val toplam = a1 - a0
        val n = maxOf(1, Math.ceil(Math.abs(toplam) / 90.0).toInt())
        val adim = Math.toRadians(toplam.toDouble() / n)
        val k = (4.0 / 3.0 * Math.tan(adim / 4)).toFloat()
        var a = r0
        repeat(n) {
            val b = a + adim
            val ca = Math.cos(a).toFloat(); val sa = Math.sin(a).toFloat()
            val cb = Math.cos(b).toFloat(); val sb = Math.sin(b).toFloat()
            c(cx + rx * (ca - k * sa), cy + ry * (sa + k * ca),
                cx + rx * (cb + k * sb), cy + ry * (sb - k * cb),
                cx + rx * cb, cy + ry * sb)
            a = b
        }
    }

    fun daire(cx: Float, cy: Float, r: Float) = yay(cx, cy, r, r, 0f, 360f, baglan = false).z()

    fun cokgen(noktalar: List<Pair<Float, Float>>) = apply {
        noktalar.forEachIndexed { i, (x, y) -> if (i == 0) m(x, y) else l(x, y) }
        z()
    }

    /** Başka bir yapıcıda kurulmuş (dönüştürülmüş) veriyi olduğu gibi ekler. */
    fun ekle(veri: FloatArray) = apply { for (f in veri) v += f; bos = true }

    fun bitir(): FloatArray = v.toFloatArray()

    companion object {
        /** Veriyi gezer: komut (0–3) ve noktaları (kapatmada boş). */
        fun gez(veri: FloatArray, f: (Int, FloatArray) -> Unit) {
            var i = 0
            while (i < veri.size) {
                val k = veri[i].toInt()
                val n = when (k) { 0, 1 -> 2; 2 -> 6; else -> 0 }
                f(k, veri.copyOfRange(i + 1, i + 1 + n))
                i += 1 + n
            }
        }
    }
}

/** Yazı ölçümü: harf genişliği tahminiyle satır sayısı ve kutuya sığan yazı boyu (PowerPoint ve Android'de aynı sonuç). */
object Metin {
    const val SATIR = 1.22f

    private fun harf(c: Char, kalin: Boolean): Float {
        val o = when {
            c == ' ' -> 0.28f
            c.isUpperCase() || c.isDigit() -> 0.66f
            c in ".,:;'!|ıil" -> 0.30f
            c in "mwMW" -> 0.85f
            else -> 0.53f
        }
        return if (kalin) o * 1.07f else o
    }

    fun genislik(s: String, boy: Float, kalin: Boolean): Float = s.sumOf { harf(it, kalin).toDouble() }.toFloat() * boy

    fun satirSayisi(metin: String, w: Float, boy: Float, kalin: Boolean): Int =
        metin.split('\n').sumOf { p ->
            var satir = 1
            var x = 0f
            val bosluk = genislik(" ", boy, kalin)
            for (kelime in p.split(' ').filter { it.isNotEmpty() }) {
                val kw = genislik(kelime, boy, kalin)
                if (x > 0f && x + bosluk + kw > w) { satir++; x = kw } else x += (if (x > 0f) bosluk else 0f) + kw
                while (x > w) { satir++; x -= w } // kutudan uzun kelime
            }
            satir
        }

    /** Kutuya sığan en büyük yazı boyu ([enBuyuk] ile [enKucuk] arasında). */
    fun sigdir(metin: String, w: Float, h: Float, enBuyuk: Float, enKucuk: Float, kalin: Boolean, italik: Boolean = false): Float {
        var b = enBuyuk
        val kw = if (italik) w * 0.94f else w * 0.97f
        while (b > enKucuk && satirSayisi(metin, kw, b, kalin) * b * SATIR > h) b -= 1f
        return b
    }

    /** "29 Ekim 1923: ..." ya da "Mimaride: ..." gibi maddelerde iki noktaya kadar olan kısım (kalın yazılır). */
    fun onEk(m: String): Int {
        val i = m.indexOf(": ")
        return if (i in 1..34) i + 1 else 0
    }
}
