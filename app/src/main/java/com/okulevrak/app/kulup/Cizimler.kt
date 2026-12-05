package com.okulevrak.app.kulup

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Konulara göre kodla çizilen görseller (hazır resim kullanılmaz): dalgalanan Türk bayrağı, ay-yıldız, 09.05'i gösteren
 * saat, defne çelengi, açık kitap, kalem, büyüteç, balon, flama, ışınlar, tepeler, koşu pisti, kareli kâğıt, altın spiral,
 * konuşma balonu, onay/çarpı işaretleri. Hepsi [Sekil] listesi döner; slayt, afiş ve video aynı çizimleri kullanır.
 */
object Cizimler {
    const val BAYRAK_KIRMIZI = 0xFFE30A17.toInt()
    private const val BEYAZ = 0xFFFFFFFF.toInt()
    private const val SIYAH = 0xFF000000.toInt()

    private fun s(r: Int, a: Int) = Renk.saydam(r, a)

    /** Döndürme ve ölçekleme: yerel (0,0) noktası (cx,cy)'ye gelir. */
    private fun don(cx: Float, cy: Float, aci: Float, olcek: Float = 1f): (Float, Float) -> Pair<Float, Float> {
        val r = Math.toRadians(aci.toDouble())
        val c = cos(r).toFloat(); val sn = sin(r).toFloat()
        return { x, y -> (cx + (x * c - y * sn) * olcek) to (cy + (x * sn + y * c) * olcek) }
    }

    private fun yildizNoktalari(cx: Float, cy: Float, r: Float, ilkAci: Float, ic: Float = 0.382f) = (0 until 10).map { i ->
        val a = Math.toRadians((ilkAci + i * 36f).toDouble())
        val yr = if (i % 2 == 0) r else r * ic
        (cx + yr * cos(a).toFloat()) to (cy + yr * sin(a).toFloat())
    }

    /** Hilal: dış daire (cx, r) ile sağa kaymış iç dairenin (cx + kayma, ir) farkı; ağzı sağa bakar. */
    private fun hilal(y: YolYapici, cx: Float, cy: Float, r: Float, kayma: Float, ir: Float) {
        val x = (r * r - ir * ir + (cx + kayma) * (cx + kayma) - cx * cx) / (2 * kayma)
        val dy = Math.sqrt((r * r - (x - cx) * (x - cx)).toDouble()).toFloat()
        val t1 = Math.toDegrees(Math.atan2(dy.toDouble(), (x - cx).toDouble())).toFloat()
        val t2 = Math.toDegrees(Math.atan2(dy.toDouble(), (x - cx - kayma).toDouble())).toFloat()
        y.yay(cx, cy, r, r, -t1, -360f + t1, baglan = false)
        y.yay(cx + kayma, cy, ir, ir, t2, 360f - t2)
        y.z()
    }

    /**
     * Türk bayrağı (Türk Bayrağı Kanunu oranları: en G, boy 1,5G; dış hilal çapı 0,5G, iç daire 0,4G, merkezler arası
     * 0,0625G, yıldız çemberi 0,25G). [dalga] 0 ise düz; değilse kumaş gibi dalgalanır, kıvrımlarda gölge ve ışık vardır.
     */
    fun bayrak(x: Float, y: Float, h: Float, dalga: Float = 1f, giris: Int = -1, golge: Boolean = true, faz: Float = 0f,
               hareketli: Boolean = false): List<Sekil> {
        val l = mutableListOf<Sekil>()
        val boy = 1.5f
        fun genlik(u: Float) = 0.05f * dalga * (0.2f + u / boy)
        fun aci(u: Float) = (u / boy * 2.2f * PI + faz).toFloat()
        val bukum: (Float, Float) -> Pair<Float, Float> = { u, v ->
            (x + u * h - 0.012f * h * dalga * sin(aci(u))) to (y + v * h + genlik(u) * h * sin(aci(u) - 0.5f))
        }
        fun alan(d: (Float, Float) -> Pair<Float, Float>) = YolYapici(d).m(0f, 0f).lParcali(boy, 0f, 30).lParcali(boy, 1f, 4)
            .lParcali(0f, 1f, 30).lParcali(0f, 0f, 4).z().bitir()
        if (golge) {
            val g: (Float, Float) -> Pair<Float, Float> = { u, v -> bukum(u, v).let { (a, b) -> (a + 0.03f * h) to (b + 0.05f * h) } }
            l += Sekil.Yol(alan(g), s(SIYAH, 55), giris = giris, hareketli = hareketli)
        }
        l += Sekil.Yol(alan(bukum), BAYRAK_KIRMIZI, giris = giris, hareketli = hareketli)
        val ay = YolYapici(bukum)
        hilal(ay, 0.5f, 0.5f, 0.25f, 0.0625f, 0.2f)
        l += Sekil.Yol(ay.bitir(), BEYAZ, giris = giris, hareketli = hareketli)
        l += Sekil.Yol(YolYapici(bukum).cokgen(yildizNoktalari(0.5f + 0.3229f, 0.5f, 0.125f, 180f)).bitir(), BEYAZ,
            giris = giris, hareketli = hareketli)
        if (dalga > 0f) {
            // Kıvrım gölgeleri: kumaşın eğimine göre ince şeritler
            val n = 30
            for (i in 0 until n) {
                val u0 = boy * i / n
                val u1 = boy * (i + 1) / n
                val e = cos(aci((u0 + u1) / 2) - 0.5f)
                val renk = if (e > 0) s(SIYAH, (e * 46).toInt()) else s(BEYAZ, (-e * 34).toInt())
                if (Math.abs(e) < 0.08f) continue
                val p = YolYapici(bukum).m(u0, 0f).lParcali(u1, 0f, 2).lParcali(u1, 1f, 4).lParcali(u0, 1f, 2).z().bitir()
                l += Sekil.Yol(p, renk, giris = giris, hareketli = hareketli)
            }
        }
        return l
    }

    /** Bayrak direği: gri çubuk ve altın top. */
    fun direk(x: Float, ust: Float, alt: Float, kalinlik: Float, giris: Int = -1): List<Sekil> = listOf(
        Sekil.Kutu(x - kalinlik / 2, ust, kalinlik, alt - ust, 0xFFE8E8E8.toInt(), renk2 = 0xFF8A8A8A.toInt(), aci = 0, giris = giris),
        Sekil.Elips(x - kalinlik * 1.1f, ust - kalinlik * 2f, kalinlik * 2.2f, kalinlik * 2.2f, 0xFFF6D36B.toInt(),
            renk2 = 0xFFB8860B.toInt(), aci = 45, giris = giris),
    )

    /** Ay-yıldız (bayraktaki oranlarla); [r] dış hilal yarıçapı. */
    fun ayYildiz(cx: Float, cy: Float, r: Float, renk: Int = BEYAZ, giris: Int = -1, hareketli: Boolean = false): List<Sekil> {
        val g = r / 0.25f
        val ay = YolYapici()
        hilal(ay, cx, cy, r, 0.0625f * g, 0.2f * g)
        return listOf(
            Sekil.Yol(ay.bitir(), renk, giris = giris, hareketli = hareketli),
            Sekil.Yol(YolYapici().cokgen(yildizNoktalari(cx + 0.3229f * g, cy, 0.125f * g, 180f)).bitir(), renk, giris = giris, hareketli = hareketli),
        )
    }

    /** Beş köşeli yıldız (yol). */
    fun yildiz(cx: Float, cy: Float, r: Float, renk: Int, giris: Int = -1, hareketli: Boolean = false) =
        Sekil.Yol(YolYapici().cokgen(yildizNoktalari(cx, cy, r, -90f)).bitir(), renk, giris = giris, hareketli = hareketli)

    /** Duvar saati, akrep ve yelkovan 09.05'te (10 Kasım). */
    fun saat(cx: Float, cy: Float, r: Float, kasa: Int, yuz: Int, cizgi: Int, vurgu: Int, giris: Int = -1): List<Sekil> {
        val l = mutableListOf<Sekil>()
        l += Sekil.Elips(cx - r * 1.04f, cy - r * 0.98f, r * 2.12f, r * 2.12f, s(SIYAH, 70), giris = giris)
        l += Sekil.Elips(cx - r, cy - r, 2 * r, 2 * r, kasa, renk2 = Renk.karis(kasa, SIYAH, 0.45f), aci = 45, giris = giris)
        val ir = r * 0.86f
        l += Sekil.Elips(cx - ir, cy - ir, 2 * ir, 2 * ir, yuz, renk2 = Renk.karis(yuz, 0xFFB0B0B0.toInt(), 0.35f), aci = 90, giris = giris)
        val isaret = YolYapici()
        for (i in 0 until 60) {
            val buyuk = i % 5 == 0
            val d = don(cx, cy, i * 6f - 90f)
            val w = if (buyuk) ir * 0.035f else ir * 0.012f
            val r1 = if (buyuk) ir * 0.78f else ir * 0.88f
            val y = YolYapici(d)
            y.cokgen(listOf(r1 to -w, ir * 0.94f to -w, ir * 0.94f to w, r1 to w))
            isaret.ekle(y.bitir())
        }
        l += Sekil.Yol(isaret.bitir(), cizgi, giris = giris)
        fun ibre(aciDerece: Float, uzun: Float, en: Float, renk: Int) {
            val y = YolYapici(don(cx, cy, aciDerece - 90f))
            y.cokgen(listOf(-uzun * 0.16f to -en * 0.6f, uzun * 0.9f to -en * 0.5f, uzun to 0f, uzun * 0.9f to en * 0.5f, -uzun * 0.16f to en * 0.6f))
            l += Sekil.Yol(y.bitir(), renk, giris = giris)
        }
        ibre(9 * 30f + 5 * 0.5f, ir * 0.52f, ir * 0.075f, cizgi) // akrep
        ibre(5 * 6f, ir * 0.8f, ir * 0.05f, cizgi) // yelkovan
        l += Sekil.Elips(cx - ir * 0.07f, cy - ir * 0.07f, ir * 0.14f, ir * 0.14f, vurgu, giris = giris)
        return l
    }

    /** Defne çelengi: iki dal, yapraklar yaya teğet; altta kurdele. */
    fun defne(cx: Float, cy: Float, r: Float, renk: Int, kurdele: Int, giris: Int = -1): List<Sekil> {
        val yapraklar = YolYapici()
        val dal = YolYapici()
        val koyu = Renk.karis(renk, SIYAH, 0.25f)
        val ikinci = YolYapici()
        for (taraf in listOf(-1, 1)) {
            // Sol dal 100°'den 235°'ye (saat yönünün tersi), sağ dal 80°'den -55°'ye
            val bas = if (taraf < 0) 100f else 80f
            val son = if (taraf < 0) 240f else -60f
            dal.yay(cx, cy, r, r, bas, son, baglan = false)
            val n = 11
            for (i in 0 until n) {
                val a = bas + (son - bas) * (i + 0.5f) / n
                val ar = Math.toRadians(a.toDouble())
                val px = cx + r * cos(ar).toFloat()
                val py = cy + r * sin(ar).toFloat()
                val teget = a + (if (taraf < 0) 90f else -90f)
                for ((k, yon) in listOf(-1, 1).withIndex()) {
                    val boy = r * (0.3f - 0.1f * i / n)
                    val d = don(px, py, teget + yon * 32f * (if (taraf < 0) 1 else -1))
                    val y = YolYapici(d)
                    y.m(0f, 0f).c(boy * 0.3f, -boy * 0.32f, boy * 0.75f, -boy * 0.26f, boy, 0f)
                        .c(boy * 0.75f, boy * 0.26f, boy * 0.3f, boy * 0.32f, 0f, 0f).z()
                    val hedef = if ((i + k) % 2 == 0) yapraklar else ikinci
                    hedef.ekle(y.bitir())
                }
            }
        }
        val l = mutableListOf<Sekil>()
        l += Sekil.Yol(dal.bitir(), 0, cizgi = koyu, kalinlik = r * 0.025f, giris = giris)
        l += Sekil.Yol(yapraklar.bitir(), renk, giris = giris)
        l += Sekil.Yol(ikinci.bitir(), koyu, giris = giris)
        // Kurdele
        val ky = cy + r * 0.98f
        val kurdeleYol = YolYapici()
            .cokgen(listOf(cx - r * 0.05f to ky - r * 0.02f, cx - r * 0.26f to ky + r * 0.3f, cx - r * 0.16f to ky + r * 0.27f, cx - r * 0.12f to ky + r * 0.36f, cx + r * 0.02f to ky + r * 0.02f))
            .cokgen(listOf(cx + r * 0.05f to ky - r * 0.02f, cx + r * 0.26f to ky + r * 0.3f, cx + r * 0.16f to ky + r * 0.27f, cx + r * 0.12f to ky + r * 0.36f, cx - r * 0.02f to ky + r * 0.02f))
        l += Sekil.Yol(kurdeleYol.bitir(), kurdele, giris = giris)
        l += Sekil.Elips(cx - r * 0.07f, ky - r * 0.07f, r * 0.14f, r * 0.12f, Renk.karis(kurdele, SIYAH, 0.2f), giris = giris)
        return l
    }

    /** Açık kitap; sayfalarda satırlar. [w] kitabın eni. */
    fun kitap(cx: Float, y: Float, w: Float, kapak: Int, sayfa: Int, satir: Int, giris: Int = -1): List<Sekil> {
        val h = w * 0.6f
        val l = mutableListOf<Sekil>()
        l += Sekil.Elips(cx - w * 0.52f, y + h * 0.95f, w * 1.04f, h * 0.2f, s(SIYAH, 50), giris = giris)
        val kapakYol = YolYapici().m(cx, y + h * 0.16f)
            .c(cx - w * 0.18f, y + h * 0.04f, cx - w * 0.36f, y + h * 0.06f, cx - w * 0.52f, y + h * 0.12f)
            .l(cx - w * 0.52f, y + h * 1.06f)
            .c(cx - w * 0.36f, y + h * 0.98f, cx - w * 0.18f, y + h * 0.98f, cx, y + h * 1.1f)
            .c(cx + w * 0.18f, y + h * 0.98f, cx + w * 0.36f, y + h * 0.98f, cx + w * 0.52f, y + h * 1.06f)
            .l(cx + w * 0.52f, y + h * 0.12f)
            .c(cx + w * 0.36f, y + h * 0.06f, cx + w * 0.18f, y + h * 0.04f, cx, y + h * 0.16f).z()
        l += Sekil.Yol(kapakYol.bitir(), kapak, renk2 = Renk.karis(kapak, SIYAH, 0.3f), giris = giris)
        for (taraf in listOf(-1f, 1f)) {
            val ys = YolYapici().m(cx, y + h * 0.1f)
                .c(cx + taraf * w * 0.16f, y - h * 0.02f, cx + taraf * w * 0.33f, y - h * 0.02f, cx + taraf * w * 0.48f, y + h * 0.04f)
                .l(cx + taraf * w * 0.48f, y + h * 0.98f)
                .c(cx + taraf * w * 0.33f, y + h * 0.9f, cx + taraf * w * 0.16f, y + h * 0.9f, cx, y + h * 1.02f).z()
            l += Sekil.Yol(ys.bitir(), sayfa, renk2 = Renk.karis(sayfa, 0xFFD8CFC0.toInt(), 0.6f), aci = if (taraf < 0) 0 else 180, giris = giris)
            val cizgiler = YolYapici()
            for (i in 0 until 7) {
                val t = 0.2f + i * 0.1f
                val x0 = cx + taraf * w * 0.07f
                val x1 = cx + taraf * w * (if (i == 6) 0.28f else 0.42f)
                val yy = y + h * t
                cizgiler.m(x0, yy + h * 0.02f).c(x0 + taraf * w * 0.1f, yy - h * 0.04f, x1 - taraf * w * 0.1f, yy - h * 0.04f, x1, yy)
            }
            l += Sekil.Yol(cizgiler.bitir(), 0, cizgi = satir, kalinlik = w * 0.008f, giris = giris)
        }
        l += Sekil.Yol(YolYapici().m(cx, y + h * 0.1f).l(cx, y + h * 1.02f).bitir(), 0, cizgi = s(SIYAH, 60), kalinlik = w * 0.006f, giris = giris)
        return l
    }

    /** Kalem: sarı gövde, ahşap uç, metal halka ve silgi. [aci] derece. */
    fun kalem(cx: Float, cy: Float, uzunluk: Float, aci: Float, giris: Int = -1): List<Sekil> {
        val d = don(cx, cy, aci)
        val en = uzunluk * 0.11f
        val u = uzunluk / 2
        fun p(vararg n: Pair<Float, Float>, renk: Int, renk2: Int? = null) =
            Sekil.Yol(YolYapici(d).cokgen(n.toList()).bitir(), renk, renk2 = renk2, giris = giris)
        val govdeSon = u - uzunluk * 0.2f
        return listOf(
            p(-u + uzunluk * 0.03f to -en / 2 + en * 0.25f, u to en * 0.3f, u to en * 0.75f, -u + uzunluk * 0.03f to en / 2 + en * 0.25f, renk = s(SIYAH, 45)),
            p(-u + uzunluk * 0.12f to -en / 2, govdeSon to -en / 2, govdeSon to en / 2, -u + uzunluk * 0.12f to en / 2,
                renk = 0xFFF9C846.toInt(), renk2 = 0xFFE0A21B.toInt()),
            p(-u + uzunluk * 0.12f to -en * 0.17f, govdeSon to -en * 0.17f, govdeSon to en * 0.17f, -u + uzunluk * 0.12f to en * 0.17f,
                renk = s(BEYAZ, 70)),
            p(govdeSon to -en / 2, u - uzunluk * 0.03f to -en * 0.08f, u - uzunluk * 0.03f to en * 0.08f, govdeSon to en / 2, renk = 0xFFF0D2A8.toInt()),
            p(u - uzunluk * 0.075f to -en * 0.17f, u to 0f, u - uzunluk * 0.075f to en * 0.17f, renk = 0xFF333333.toInt()),
            p(-u + uzunluk * 0.06f to -en / 2, -u + uzunluk * 0.12f to -en / 2, -u + uzunluk * 0.12f to en / 2, -u + uzunluk * 0.06f to en / 2,
                renk = 0xFFC9CED6.toInt(), renk2 = 0xFF8C939D.toInt()),
            p(-u to -en / 2 + en * 0.08f, -u + uzunluk * 0.06f to -en / 2, -u + uzunluk * 0.06f to en / 2, -u to en / 2 - en * 0.08f, renk = 0xFFF28B9A.toInt()),
        )
    }

    /** Büyüteç: çerçeve, cam parlaması ve sap. */
    fun buyutec(cx: Float, cy: Float, r: Float, cerceve: Int, sap: Int, giris: Int = -1): List<Sekil> {
        val d = don(cx, cy, 45f)
        return listOf(
            Sekil.Yol(YolYapici(d).cokgen(listOf(r * 1.05f to -r * 0.14f, r * 2.1f to -r * 0.18f, r * 2.1f to r * 0.18f, r * 1.05f to r * 0.14f)).bitir(),
                cerceve, giris = giris),
            Sekil.Yol(YolYapici(d).m(r * 1.35f, -r * 0.2f).l(r * 2.3f, -r * 0.24f).c(r * 2.45f, -r * 0.24f, r * 2.45f, r * 0.24f, r * 2.3f, r * 0.24f)
                .l(r * 1.35f, r * 0.2f).z().bitir(), sap, renk2 = Renk.karis(sap, SIYAH, 0.35f), aci = 0, giris = giris),
            Sekil.Elips(cx - r, cy - r, 2 * r, 2 * r, s(BEYAZ, 46), giris = giris),
            Sekil.Yol(YolYapici().yay(cx, cy, r * 0.72f, r * 0.72f, 200f, 260f, baglan = false).bitir(), 0, cizgi = s(BEYAZ, 170),
                kalinlik = r * 0.1f, giris = giris),
            Sekil.Yol(YolYapici().daire(cx, cy, r).bitir(), 0, cizgi = cerceve, kalinlik = r * 0.2f, giris = giris),
        )
    }

    /** Uçan balon: gövde, parlaklık, düğüm ve ip. */
    fun balon(cx: Float, cy: Float, r: Float, renk: Int, giris: Int = -1, hareketli: Boolean = false): List<Sekil> {
        val alt = cy + r * 1.15f
        val govde = YolYapici().m(cx, alt)
            .c(cx - r * 0.55f, alt - r * 0.2f, cx - r, cy + r * 0.2f, cx - r, cy - r * 0.15f)
            .c(cx - r, cy - r * 0.8f, cx - r * 0.55f, cy - r * 1.1f, cx, cy - r * 1.1f)
            .c(cx + r * 0.55f, cy - r * 1.1f, cx + r, cy - r * 0.8f, cx + r, cy - r * 0.15f)
            .c(cx + r, cy + r * 0.2f, cx + r * 0.55f, alt - r * 0.2f, cx, alt).z()
        return listOf(
            Sekil.Yol(YolYapici().m(cx, alt + r * 0.12f).c(cx - r * 0.3f, alt + r * 0.7f, cx + r * 0.35f, alt + r * 1.2f, cx - r * 0.05f, alt + r * 2.1f).bitir(),
                0, cizgi = s(BEYAZ, 200), kalinlik = maxOf(1.5f, r * 0.03f), giris = giris, hareketli = hareketli),
            Sekil.Yol(govde.bitir(), renk, renk2 = Renk.karis(renk, SIYAH, 0.3f), aci = 45, giris = giris, hareketli = hareketli),
            Sekil.Yol(YolYapici().cokgen(listOf(cx to alt - r * 0.02f, cx - r * 0.12f to alt + r * 0.14f, cx + r * 0.12f to alt + r * 0.14f)).bitir(),
                Renk.karis(renk, SIYAH, 0.25f), giris = giris, hareketli = hareketli),
            Sekil.Elips(cx - r * 0.6f, cy - r * 0.75f, r * 0.34f, r * 0.5f, s(BEYAZ, 110), giris = giris, hareketli = hareketli),
        )
    }

    /** Flama dizisi: sarkan ip ve üçgen bayrakçıklar (renkler sırayla). */
    fun flama(x0: Float, y0: Float, x1: Float, y1: Float, sarkma: Float, n: Int, renkler: List<Int>, giris: Int = -1): List<Sekil> {
        fun nokta(t: Float) = (x0 + (x1 - x0) * t) to (y0 + (y1 - y0) * t + 4 * sarkma * t * (1 - t))
        val ip = YolYapici()
        for (i in 0..40) { val (x, y) = nokta(i / 40f); if (i == 0) ip.m(x, y) else ip.l(x, y) }
        val l = mutableListOf<Sekil>(Sekil.Yol(ip.bitir(), 0, cizgi = s(BEYAZ, 210), kalinlik = 2.5f, giris = giris))
        val boy = Math.hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()).toFloat() / n
        for (i in 0 until n) {
            val (ax, ay) = nokta((i + 0.08f) / n)
            val (bx, by) = nokta((i + 0.92f) / n)
            val (mx, my) = nokta((i + 0.5f) / n)
            l += Sekil.Yol(YolYapici().cokgen(listOf(ax to ay, bx to by, mx to my + boy * 1.05f)).bitir(), renkler[i % renkler.size], giris = giris)
        }
        return l
    }

    /** Merkezden yayılan ışınlar (n üçgen). */
    fun isinlar(cx: Float, cy: Float, r: Float, n: Int, renk: Int, baslangic: Float = 0f, yay: Float = 360f,
                giris: Int = -1, hareketli: Boolean = false): Sekil.Yol {
        val y = YolYapici()
        val adim = yay / n
        for (i in 0 until n) {
            val a0 = Math.toRadians((baslangic + i * adim).toDouble())
            val a1 = Math.toRadians((baslangic + i * adim + adim * 0.5f).toDouble())
            y.cokgen(listOf(cx to cy, cx + r * cos(a0).toFloat() to cy + r * sin(a0).toFloat(), cx + r * cos(a1).toFloat() to cy + r * sin(a1).toFloat()))
        }
        return Sekil.Yol(y.bitir(), renk, giris = giris, hareketli = hareketli)
    }

    /** Ufukta sıra sıra tepeler (arkadan öne koyulaşan). */
    fun tepeler(w: Float, taban: Float, yukseklik: Float, renkler: List<Int>, giris: Int = -1): List<Sekil> =
        renkler.mapIndexed { i, renk ->
            val ust = taban - yukseklik * (1f - i * 0.28f)
            val y = YolYapici().m(-20f, taban)
            val n = 6
            y.l(-20f, ust + yukseklik * 0.2f)
            for (k in 0 until n) {
                val xa = -20f + (w + 40f) * k / n
                val xb = -20f + (w + 40f) * (k + 1) / n
                val tepe = ust + yukseklik * (0.15f * sin((k * 1.7f + i * 2.1f)))
                y.c(xa + (xb - xa) * 0.3f, tepe - yukseklik * 0.18f, xa + (xb - xa) * 0.7f, tepe - yukseklik * 0.18f, xb, ust + yukseklik * 0.2f * cos(k + i * 1.3f))
            }
            y.l(w + 20f, taban).z()
            Sekil.Yol(y.bitir(), renk, giris = giris)
        }

    /** Koşu pisti kulvarları (çeyrek elips çizgileri) ve kulvar numaraları için uygun çizgi takımı. */
    fun pist(cx: Float, cy: Float, rx: Float, ry: Float, kulvar: Int, aralik: Float, renk: Int, kalinlik: Float,
             bas: Float = 180f, son: Float = 300f, hareketli: Boolean = false): Sekil.Yol {
        val y = YolYapici()
        for (i in 0 until kulvar) y.yay(cx, cy, rx + i * aralik, ry + i * aralik, bas, son, baglan = false)
        return Sekil.Yol(y.bitir(), 0, cizgi = renk, kalinlik = kalinlik, hareketli = hareketli)
    }

    /** Kareli kâğıt: ince ve (her 5 karede) kalın çizgiler. */
    fun izgara(x: Float, y: Float, w: Float, h: Float, aralik: Float, ince: Int, kalin: Int, hareketli: Boolean = false): List<Sekil> {
        val a = YolYapici(); val b = YolYapici()
        var i = 0
        var xx = x
        while (xx <= x + w) { (if (i % 5 == 0) b else a).m(xx, y).l(xx, y + h); xx += aralik; i++ }
        i = 0
        var yy = y
        while (yy <= y + h) { (if (i % 5 == 0) b else a).m(x, yy).l(x + w, yy); yy += aralik; i++ }
        return listOf(Sekil.Yol(a.bitir(), 0, cizgi = ince, kalinlik = 1f, hareketli = hareketli),
            Sekil.Yol(b.bitir(), 0, cizgi = kalin, kalinlik = 1.6f, hareketli = hareketli))
    }

    /** Altın dikdörtgen içinde Fibonacci kareleri ve altın spiral; sol üst (x, y), kısa kenar [boy]. */
    fun spiral(x: Float, y: Float, boy: Float, renk: Int, kare: Int, giris: Int = -1, hareketli: Boolean = false): List<Sekil> {
        val kareler = YolYapici()
        val egri = YolYapici()
        // Kareler sırayla sol, üst, sağ, alt yönde yerleşir; spiral her karede çeyrek yay çizer
        var kx = x; var ky = y; var a = boy
        var w = boy * 1.618f; var h = boy
        var yon = 0
        var ilk = true
        repeat(9) {
            when (yon % 4) {
                0 -> { // sol kare
                    kareler.cokgen(listOf(kx to ky, kx + a to ky, kx + a to ky + a, kx to ky + a))
                    egri.yay(kx + a, ky + a, a, a, 180f, 270f, baglan = !ilk)
                    kx += a; w -= a
                }
                1 -> { // üst kare
                    kareler.cokgen(listOf(kx to ky, kx + a to ky, kx + a to ky + a, kx to ky + a))
                    egri.yay(kx, ky + a, a, a, 270f, 360f)
                    ky += a; h -= a
                }
                2 -> { // sağ kare
                    val sx = kx + w - a
                    kareler.cokgen(listOf(sx to ky, sx + a to ky, sx + a to ky + a, sx to ky + a))
                    egri.yay(sx, ky, a, a, 0f, 90f)
                    w -= a
                }
                else -> { // alt kare
                    val sy = ky + h - a
                    kareler.cokgen(listOf(kx to sy, kx + a to sy, kx + a to sy + a, kx to sy + a))
                    egri.yay(kx + a, sy, a, a, 90f, 180f)
                    h -= a
                }
            }
            ilk = false
            yon++
            a = minOf(w, h)
        }
        return listOf(
            Sekil.Yol(kareler.bitir(), 0, cizgi = kare, kalinlik = 1.6f, giris = giris, hareketli = hareketli),
            Sekil.Yol(egri.bitir(), 0, cizgi = renk, kalinlik = 4f, giris = giris, hareketli = hareketli),
        )
    }

    /** Konuşma balonu (kuyruğu sol altta). */
    fun konusma(x: Float, y: Float, w: Float, h: Float, renk: Int, giris: Int = -1, sagda: Boolean = false, hareketli: Boolean = false): Sekil.Yol {
        val r = minOf(w, h) * 0.22f
        val ky = y + h
        val kx = if (sagda) x + w * 0.72f else x + w * 0.22f
        val yon = if (sagda) 1f else -1f
        val p = YolYapici().m(x + r, y).l(x + w - r, y).yay(x + w - r, y + r, r, r, 270f, 360f)
            .l(x + w, ky - r).yay(x + w - r, ky - r, r, r, 0f, 90f)
            .l(kx + w * 0.1f, ky).l(kx + yon * w * 0.1f, ky + h * 0.32f).l(kx - w * 0.04f, ky)
            .l(x + r, ky).yay(x + r, ky - r, r, r, 90f, 180f).l(x, y + r).yay(x + r, y + r, r, r, 180f, 270f).z()
        return Sekil.Yol(p.bitir(), renk, giris = giris, hareketli = hareketli)
    }

    /** Daire içinde onay (doğru) ya da çarpı (yanlış) işareti. */
    fun isaret(cx: Float, cy: Float, r: Float, dogru: Boolean, giris: Int = -1, hareketli: Boolean = false): List<Sekil> {
        val renk = if (dogru) 0xFF2EAD6B.toInt() else 0xFFE5484D.toInt()
        val y = YolYapici()
        if (dogru) y.m(cx - r * 0.45f, cy + r * 0.02f).l(cx - r * 0.12f, cy + r * 0.34f).l(cx + r * 0.48f, cy - r * 0.3f)
        else { y.m(cx - r * 0.36f, cy - r * 0.36f).l(cx + r * 0.36f, cy + r * 0.36f); y.m(cx + r * 0.36f, cy - r * 0.36f).l(cx - r * 0.36f, cy + r * 0.36f) }
        return listOf(
            Sekil.Elips(cx - r, cy - r, 2 * r, 2 * r, renk, renk2 = Renk.karis(renk, SIYAH, 0.2f), giris = giris, hareketli = hareketli),
            Sekil.Yol(y.bitir(), 0, cizgi = BEYAZ, kalinlik = r * 0.2f, giris = giris, hareketli = hareketli),
        )
    }

    /** Akıllı telefon: gövde, ekran ve ekranda satırlar. */
    fun telefon(x: Float, y: Float, w: Float, govde: Int, ekran: Int, satir: Int, giris: Int = -1, hareketli: Boolean = false): List<Sekil> {
        val h = w * 2f
        val l = mutableListOf<Sekil>(
            Sekil.Kutu(x, y, w, h, govde, yuvarlak = w * 0.16f, golge = true, giris = giris, hareketli = hareketli),
            Sekil.Kutu(x + w * 0.07f, y + w * 0.16f, w * 0.86f, h - w * 0.32f, ekran, yuvarlak = w * 0.06f, giris = giris, hareketli = hareketli),
        )
        for (i in 0 until 5) {
            val yy = y + w * 0.32f + i * w * 0.28f
            l += Sekil.Kutu(x + w * 0.16f, yy, w * (if (i % 3 == 2) 0.42f else 0.68f), w * 0.07f, satir, yuvarlak = w * 0.035f, giris = giris, hareketli = hareketli)
        }
        l += Sekil.Kutu(x + w * 0.16f, y + w * 1.75f, w * 0.68f, w * 0.12f, Renk.saydam(satir, 255), yuvarlak = w * 0.06f, giris = giris, hareketli = hareketli)
        return l
    }

    /** Nokta deseni (tek yol). */
    fun noktalar(x: Float, y: Float, sutun: Int, satir: Int, aralik: Float, r: Float, renk: Int, hareketli: Boolean = false): Sekil.Yol {
        val p = YolYapici()
        for (i in 0 until sutun) for (j in 0 until satir) p.daire(x + i * aralik, y + j * aralik, r)
        return Sekil.Yol(p.bitir(), renk, hareketli = hareketli)
    }

    /** Konfeti: küçük dönük dikdörtgenler (sabit tohumla, her seferinde aynı). */
    fun konfeti(x: Float, y: Float, w: Float, h: Float, adet: Int, renkler: List<Int>, boy: Float, tohum: Long = 7,
                giris: Int = -1, hareketli: Boolean = true): List<Sekil> {
        val rnd = java.util.Random(tohum)
        val gruplar = renkler.map { YolYapici() }
        repeat(adet) {
            val g = rnd.nextInt(renkler.size)
            val d = don(x + rnd.nextFloat() * w, y + rnd.nextFloat() * h, rnd.nextFloat() * 180f)
            val b = boy * (0.6f + rnd.nextFloat() * 0.8f)
            val yy = YolYapici(d).cokgen(listOf(-b / 2 to -b / 5, b / 2 to -b / 5, b / 2 to b / 5, -b / 2 to b / 5))
            gruplar[g].ekle(yy.bitir())
        }
        return gruplar.mapIndexed { i, g -> Sekil.Yol(g.bitir(), renkler[i], giris = giris, hareketli = hareketli) }
    }

    /** Pürüzsüz dalga bandı (alt kenar süsü). */
    fun dalgaBandi(w: Float, ust: Float, alt: Float, genlik: Float, renk: Int, faz: Float = 0f, renk2: Int? = null, giris: Int = -1): Sekil.Yol {
        val y = YolYapici().m(-10f, alt).l(-10f, ust)
        val n = 4
        for (k in 0 until n) {
            val xa = -10f + (w + 20f) * k / n
            val xb = -10f + (w + 20f) * (k + 1) / n
            val ya = ust + genlik * sin(k * 2.4f + faz)
            val yb = ust + genlik * sin((k + 1) * 2.4f + faz)
            y.c(xa + (xb - xa) / 3, ya - genlik, xb - (xb - xa) / 3, yb + genlik, xb, yb)
        }
        y.l(w + 10f, alt).z()
        return Sekil.Yol(y.bitir(), renk, renk2 = renk2, giris = giris)
    }

    /** Matematik sembolleri ve formüller (soluk zemin yazısı). */
    fun formuller(alanlar: List<Triple<Float, Float, String>>, boy: Float, renk: Int): List<Sekil> = alanlar.map { (x, y, f) ->
        Sekil.Yazi(x, y, Metin.genislik(f, boy, false) * 1.2f + 20f, boy * 1.4f, f, boy, renk, italik = true, serif = true, hareketli = true)
    }

    /** Geometri cetvel takımı: gönye (üçgen) ve pergel izi (yay). */
    fun gonye(x: Float, y: Float, a: Float, renk: Int, giris: Int = -1, hareketli: Boolean = false): List<Sekil> {
        val dis = YolYapici().m(x, y).l(x, y + a).l(x + a * 1.2f, y + a).z()
        val ic = YolYapici().m(x + a * 0.15f, y + a * 0.38f).l(x + a * 0.15f, y + a * 0.87f).l(x + a * 0.56f, y + a * 0.87f).z()
        return listOf(
            Sekil.Yol(dis.bitir(), 0, cizgi = renk, kalinlik = 3f, giris = giris, hareketli = hareketli),
            Sekil.Yol(ic.bitir(), 0, cizgi = renk, kalinlik = 2f, giris = giris, hareketli = hareketli),
        )
    }
}
