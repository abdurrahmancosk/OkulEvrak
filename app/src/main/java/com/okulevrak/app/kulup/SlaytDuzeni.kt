package com.okulevrak.app.kulup

import com.okulevrak.app.belge.Logo
import com.okulevrak.app.belge.Logolar
import com.okulevrak.app.kulup.Renk.saydam
import java.util.Locale

/**
 * Slaytları şekillere çevirir (1280×720). Kapak, söz ve kapanış koyu renk geçişli zeminde konunun büyük çizimiyle;
 * içerik slaytları açık zeminde, köşede konu amblemiyle. Maddeler içeriğe göre zaman çizelgesi (tarihli maddeler),
 * kart ızgarası (dört madde), numaralı liste ya da tek bilgi paneli olarak dizilir. Altta beyaz şeritte MEB (sol) ve
 * okul (sağ) logoları, kulüp ve tarih.
 */
object SlaytDuzeni {
    const val W = 1280f
    const val H = 720f
    const val ALT = 84f
    private const val KENAR = 72f
    private const val BEYAZ = 0xFFFFFFFF.toInt()
    private const val KOYU_YAZI = 0xFF2B2B2B.toInt()
    private const val GRI = 0xFF5F6670.toInt()
    private const val ICERIK_UST = 172f
    private val ICERIK_ALT = H - ALT - 30f

    /** Koyu zemindeki vurgu yazısı: vurgu zeminden yeterince ayrışmıyorsa ikincil renk. */
    internal fun koyuVurgu(p: Palet): Int =
        if (Math.abs(Renk.parlaklik(p.vurgu) - Renk.parlaklik(p.zemin)) >= 0.25) p.vurgu else p.ikinci

    fun sekiller(sunum: Sunum, slayt: Slayt, logolar: Logolar?): List<Sekil> {
        val k = sunum.icerik
        val l = mutableListOf<Sekil>()
        when (slayt) {
            is Slayt.Kapak -> kapak(l, k, sunum.kapakBasligi)
            is Slayt.Maddeler -> { acikZemin(l, k, sunum, slayt.baslik); maddeler(l, k, slayt) }
            is Slayt.Soz -> soz(l, k, slayt)
            is Slayt.Bilgi -> { acikZemin(l, k, sunum, slayt.baslik); bilgi(l, k, slayt) }
            is Slayt.Kapanis -> kapanis(l, k, slayt)
        }
        altBilgi(l, k, sunum, logolar)
        return l
    }

    private fun koyuZemin(l: MutableList<Sekil>, k: AfisIcerigi, yogun: Boolean) {
        val p = k.palet
        l += Sekil.Kutu(0f, 0f, W, H, p.zemin, renk2 = p.zemin2, aci = 45)
        l += KonuSahnesi.zemin(k, W, H, ALT, yogun)
    }

    private fun kapak(l: MutableList<Sekil>, k: AfisIcerigi, baslik: String) {
        val p = k.palet
        koyuZemin(l, k, true)
        l += KonuSahnesi.cizim(k, W * 0.53f, 46f, W * 0.44f, H - ALT - 80f, giris = 0)
        val x = KENAR
        val w = W * 0.5f - KENAR
        l += Sekil.Kutu(x, 74f, 40f, 4f, p.vurgu, giris = 1)
        l += Sekil.Yazi(x + 54f, 62f, w - 54f, 28f, k.etiket, Metin.sigdir(k.etiket, (w - 54f) * 0.85f, 28f, 19f, 12f, true),
            saydam(BEYAZ, 225), kalin = true, ortaDikey = true, giris = 1, aralik = 0.12f)
        var y = 112f
        k.buyuk?.let {
            l += Sekil.Yazi(x, y, w, 150f, it, Metin.sigdir(it, w, 150f, 128f, 56f, true), BEYAZ, kalin = true, ortaDikey = true, giris = 1)
            y += 160f
        }
        if (k.buyuk == null) y = 150f
        l += Sekil.Kutu(x, y, 110f, 8f, p.vurgu, yuvarlak = 4f, giris = 2)
        y += 28f
        val baslikH = if (k.buyuk == null) 230f else 132f
        l += Sekil.Yazi(x, y, w, baslikH, baslik, Metin.sigdir(baslik, w, baslikH, if (k.buyuk == null) 62f else 50f, 26f, true), BEYAZ,
            kalin = true, giris = 2)
        y += baslikH + 14f
        k.altBaslik?.let {
            val h = (H - ALT - 30f - y).coerceAtLeast(40f)
            l += Sekil.Yazi(x, y, w, h, it, Metin.sigdir(it, w, h, 28f, 17f, false), saydam(BEYAZ, 230), giris = 3)
        }
    }

    /** Açık zeminli içerik slaydı: solda koyu şerit, küçük üst etiket, başlık, vurgu çizgisi ve köşede amblem. */
    private fun acikZemin(l: MutableList<Sekil>, k: AfisIcerigi, sunum: Sunum, baslik: String) {
        val p = k.palet
        l += Sekil.Kutu(0f, 0f, W, H, p.acik)
        l += Sekil.Elips(W - 330f, -260f, 560f, 560f, saydam(p.zemin, 12))
        l += Sekil.Kutu(0f, 0f, 16f, H - ALT, p.zemin, renk2 = p.zemin2)
        l += KonuSahnesi.amblem(k, W - 128f, 92f, 118f, giris = 0)
        val etiket = sunum.icerik.konuEtiketi()
        val tw = W - 2 * KENAR - 220f
        l += Sekil.Yazi(KENAR, 40f, tw, 24f, etiket, 16f, saydam(p.koyu, 170), kalin = true, giris = 0, aralik = 0.14f)
        l += Sekil.Yazi(KENAR, 66f, tw, 66f, baslik, Metin.sigdir(baslik, tw, 66f, 46f, 28f, true), p.koyu, kalin = true,
            ortaDikey = true, giris = 0)
        l += Sekil.Kutu(KENAR, 140f, 84f, 6f, p.vurgu, yuvarlak = 3f, giris = 0)
    }

    private fun AfisIcerigi.konuEtiketi(): String = when (konu) {
        Konu.GENEL, Konu.MATEMATIK, Konu.MEDYA -> etiket
        else -> listOfNotNull(buyuk, baslik).joinToString(" · ")
    }.uppercase(Locale("tr")).take(70)

    private fun maddeler(l: MutableList<Sekil>, k: AfisIcerigi, s: Slayt.Maddeler) {
        val tarihli = s.maddeler.count { tarihOnEki(it) != null }
        when {
            s.maddeler.size == 1 -> tekMadde(l, k, s.maddeler[0])
            s.maddeler.size in 3..5 && tarihli >= s.maddeler.size - 1 -> zamanCizelgesi(l, k, s.maddeler)
            s.maddeler.size == 4 -> izgara(l, k, s.maddeler)
            else -> liste(l, k, s.maddeler)
        }
    }

    /** "29 Ekim 1923: ..." ya da "1881: ..." → tarih kısmı; yoksa null. */
    internal fun tarihOnEki(m: String): String? {
        val n = Metin.onEk(m)
        if (n == 0) return null
        val on = m.substring(0, n - 1)
        return on.takeIf { Regex("\\b1[89]\\d\\d\\b|\\b20\\d\\d\\b").containsMatchIn(it) }
    }

    private var cizelgeBoyu = 24f

    private fun zamanCizelgesi(l: MutableList<Sekil>, k: AfisIcerigi, maddeler: List<String>) {
        val p = k.palet
        val n = maddeler.size
        val kolon = (W - 2 * KENAR) / n
        val eksen = 300f
        // Bütün kartlarda aynı yazı boyu: en sıkışık karta göre
        cizelgeBoyu = maddeler.minOf { m ->
            val t = if (tarihOnEki(m) != null) m.substring(Metin.onEk(m)).trim() else m
            Metin.sigdir(t, kolon - 60f, ICERIK_ALT - eksen - 34f - 46f, 30f, 16f, false)
        }
        l += Sekil.Kutu(KENAR, eksen - 2f, W - 2 * KENAR, 4f, saydam(p.koyu, 50), giris = 1)
        maddeler.forEachIndexed { i, m ->
            val g = i + 1
            val cx = KENAR + (i + 0.5f) * kolon
            val tarih = tarihOnEki(m)
            val metin = if (tarih != null) m.substring(Metin.onEk(m)).trim() else m
            if (tarih != null) {
                val pw = kolon - 24f
                l += Sekil.Kutu(cx - pw / 2, 196f, pw, 58f, p.zemin, yuvarlak = 29f, renk2 = p.zemin2, aci = 0, golge = true, giris = g)
                l += Sekil.Yazi(cx - pw / 2 + 10f, 196f, pw - 20f, 58f, tarih, Metin.sigdir(tarih, pw - 20f, 52f, 26f, 15f, true), BEYAZ,
                    kalin = true, hiza = Hiza.ORTA, ortaDikey = true, giris = g)
                l += Sekil.Kutu(cx - 1.5f, 254f, 3f, eksen - 254f, saydam(p.koyu, 80), giris = g)
            }
            l += Sekil.Elips(cx - 15f, eksen - 15f, 30f, 30f, BEYAZ, cizgi = p.zemin, kalinlik = 5f, giris = g)
            l += Sekil.Elips(cx - 6f, eksen - 6f, 12f, 12f, p.vurgu, giris = g)
            val ky = eksen + 34f
            val kw = kolon - 20f
            val enCok = ICERIK_ALT - ky
            val boy = cizelgeBoyu
            val metinH = Metin.satirSayisi(metin, (kw - 40f) * 0.97f, boy, false) * boy * Metin.SATIR
            val kh = minOf(enCok, metinH + 56f).coerceAtLeast(minOf(enCok, 150f))
            l += Sekil.Kutu(cx - 1.5f, eksen + 15f, 3f, 19f, saydam(p.koyu, 80), giris = g)
            l += Sekil.Kutu(cx - kw / 2, ky, kw, kh, BEYAZ, yuvarlak = 16f, golge = true, giris = g)
            l += Sekil.Kutu(cx - kw / 2, ky, kw, 6f, p.vurgu, giris = g)
            l += Sekil.Yazi(cx - kw / 2 + 20f, ky + 26f, kw - 40f, kh - 36f, metin, boy, KOYU_YAZI, giris = g)
        }
    }

    private fun izgara(l: MutableList<Sekil>, k: AfisIcerigi, maddeler: List<String>) {
        val p = k.palet
        val ara = 24f
        val kw = (W - 2 * KENAR - ara) / 2
        val kh = (ICERIK_ALT - ICERIK_UST - ara) / 2
        // Ortak yazı boyları: bütün kartlarda aynı
        val parcalar = maddeler.map { m -> val n = Metin.onEk(m); if (n > 0) m.substring(0, n - 1) to m.substring(n).trim() else null to m }
        val metinW = kw - 132f
        val baslikBoy = parcalar.mapNotNull { it.first }.minOfOrNull { Metin.sigdir(it, metinW, 44f, 33f, 20f, true) } ?: 33f
        val govdeBoy = parcalar.minOf { (b, g) -> Metin.sigdir(g, metinW, if (b != null) kh - 96f else kh - 48f, if (b != null) 28f else 32f, 15f, false) }
        parcalar.forEachIndexed { i, (bas, govde) ->
            val g = i + 1
            val x = KENAR + (i % 2) * (kw + ara)
            val y = ICERIK_UST + (i / 2) * (kh + ara)
            l += Sekil.Kutu(x, y, kw, kh, BEYAZ, yuvarlak = 18f, golge = true, giris = g)
            l += Sekil.Kutu(x, y + 18f, 7f, kh - 36f, p.vurgu, yuvarlak = 3f, giris = g)
            l += Sekil.Elips(x + 32f, y + 28f, 64f, 64f, p.zemin, renk2 = p.zemin2, aci = 45, giris = g)
            l += Sekil.Yazi(x + 32f, y + 28f, 64f, 64f, "%02d".format(i + 1), 26f, BEYAZ, kalin = true, hiza = Hiza.ORTA, ortaDikey = true, giris = g)
            if (bas != null) {
                l += Sekil.Yazi(x + 116f, y + 28f, metinW, 44f, bas, baslikBoy, p.koyu, kalin = true, ortaDikey = true, giris = g)
                l += Sekil.Yazi(x + 116f, y + 80f, metinW, kh - 96f, govde, govdeBoy, KOYU_YAZI, giris = g)
            } else {
                l += Sekil.Yazi(x + 116f, y + 24f, metinW, kh - 48f, govde, govdeBoy, KOYU_YAZI, ortaDikey = true, giris = g)
            }
        }
    }

    private fun liste(l: MutableList<Sekil>, k: AfisIcerigi, maddeler: List<String>) {
        val p = k.palet
        val n = maddeler.size.coerceAtLeast(1)
        val ara = 14f
        val sh = minOf(104f, (ICERIK_ALT - ICERIK_UST - ara * (n - 1)) / n)
        val metinX = KENAR + 136f
        val metinW = W - KENAR - 40f - metinX
        val boy = maddeler.minOf { Metin.sigdir(it, metinW, sh - 18f, 28f, 16f, false) }
        var y = ICERIK_UST + ((ICERIK_ALT - ICERIK_UST) - (sh * n + ara * (n - 1))) / 2
        maddeler.forEachIndexed { i, m ->
            val g = i + 1
            l += Sekil.Kutu(KENAR, y, W - 2 * KENAR, sh, BEYAZ, yuvarlak = 14f, golge = true, giris = g)
            l += Sekil.Kutu(KENAR, y, 108f, sh, p.zemin, yuvarlak = 14f, renk2 = p.zemin2, aci = 45, giris = g)
            l += Sekil.Kutu(KENAR + 90f, y, 18f, sh, p.zemin2, giris = g)
            l += Sekil.Yazi(KENAR, y, 108f, sh, "%02d".format(i + 1), minOf(40f, sh * 0.5f), koyuVurgu(p), kalin = true, hiza = Hiza.ORTA,
                ortaDikey = true, giris = g)
            l += Sekil.Yazi(metinX, y + 9f, metinW, sh - 18f, m, boy, KOYU_YAZI, ortaDikey = true, kalinOnEk = Metin.onEk(m), giris = g)
            y += sh + ara
        }
    }

    private fun tekMadde(l: MutableList<Sekil>, k: AfisIcerigi, m: String) {
        val p = k.palet
        val y = ICERIK_UST + 6f
        val h = ICERIK_ALT - y
        val pw = 400f
        l += Sekil.Kutu(KENAR, y, pw, h, p.zemin, yuvarlak = 22f, renk2 = p.zemin2, aci = 45, golge = true, giris = 1)
        l += KonuSahnesi.cizim(k, KENAR + 24f, y + 20f, pw - 48f, h - 40f, giris = 1)
        val x = KENAR + pw + 28f
        val w = W - KENAR - x
        l += Sekil.Kutu(x, y, w, h, BEYAZ, yuvarlak = 22f, golge = true, giris = 2)
        l += Sekil.Yazi(x + 36f, y + 6f, 120f, 120f, "“", 150f, saydam(p.vurgu, 200), kalin = true, serif = true, giris = 2)
        val boy = Metin.sigdir(m, w - 90f, h - 150f, 34f, 18f, false)
        l += Sekil.Yazi(x + 48f, y + 110f, w - 90f, h - 140f, m, boy, KOYU_YAZI, giris = 2)
    }

    private fun soz(l: MutableList<Sekil>, k: AfisIcerigi, s: Slayt.Soz) {
        val p = k.palet
        koyuZemin(l, k, false)
        l += KonuSahnesi.sozSusu(k, W, H - ALT)
        l += Sekil.Yazi(KENAR - 6f, 40f, 200f, 200f, "“", 260f, p.vurgu, kalin = true, serif = true, giris = 0)
        val w = W * 0.7f
        val x = KENAR + 40f
        l += Sekil.Yazi(x, 190f, w, 260f, s.soz, Metin.sigdir(s.soz, w, 260f, 56f, 28f, false, italik = true), BEYAZ,
            italik = true, serif = true, ortaDikey = true, giris = 1)
        s.sahibi?.let {
            l += Sekil.Kutu(x, 486f, 70f, 5f, koyuVurgu(p), yuvarlak = 2f, giris = 2)
            l += Sekil.Yazi(x + 90f, 470f, w - 90f, 38f, it.uppercase(Locale("tr")), 24f, koyuVurgu(p), kalin = true, ortaDikey = true,
                giris = 2, aralik = 0.12f)
        }
    }

    private fun bilgi(l: MutableList<Sekil>, k: AfisIcerigi, s: Slayt.Bilgi) {
        val p = k.palet
        val ust = ICERIK_UST
        val alt = ICERIK_ALT
        l += Sekil.Kutu(KENAR, ust, W - 2 * KENAR, alt - ust, BEYAZ, yuvarlak = 18f, golge = true, giris = 1)
        val etiketW = 250f
        val degerX = KENAR + etiketW + 40f
        val degerW = W - KENAR - 28f - degerX
        val ic = alt - ust - 24f
        var boy = 24f
        fun yukseklik(b: Float) = s.satirlar.sumOf { (_, d) -> (Metin.satirSayisi(d, degerW, b, false) * b * Metin.SATIR + 14f).toDouble() }.toFloat()
        while (boy > 12f && yukseklik(boy) > ic) boy -= 1f
        val fazla = (ic - yukseklik(boy)) / s.satirlar.size.coerceAtLeast(1)
        var y = ust + 12f
        s.satirlar.forEachIndexed { i, (e, d) ->
            val h = Metin.satirSayisi(d, degerW, boy, false) * boy * Metin.SATIR + 14f + fazla
            if (i % 2 == 0) l += Sekil.Kutu(KENAR + 12f, y, W - 2 * KENAR - 24f, h, saydam(p.zemin, 12), yuvarlak = 8f, giris = 1)
            l += Sekil.Kutu(KENAR + 12f, y + 6f, 5f, h - 12f, p.vurgu, giris = 1)
            l += Sekil.Yazi(KENAR + 32f, y + 7f + fazla / 2, etiketW, h - 14f - fazla, e, boy, p.koyu, kalin = true, giris = 1)
            l += Sekil.Yazi(degerX, y + 7f + fazla / 2, degerW, h - 14f - fazla, d, boy, KOYU_YAZI, giris = 1)
            y += h
        }
    }

    private fun kapanis(l: MutableList<Sekil>, k: AfisIcerigi, s: Slayt.Kapanis) {
        val p = k.palet
        koyuZemin(l, k, true)
        l += KonuSahnesi.cizim(k, W / 2 - 280f, 36f, 560f, 280f, giris = 0)
        val w = 1000f
        val x = (W - w) / 2
        l += Sekil.Yazi(x, 330f, w, 150f, s.baslik, Metin.sigdir(s.baslik, w, 150f, 70f, 36f, true), BEYAZ,
            kalin = true, hiza = Hiza.ORTA, ortaDikey = true, giris = 1)
        l += Sekil.Kutu(W / 2 - 60f, 492f, 120f, 7f, p.vurgu, yuvarlak = 3f, giris = 2)
        s.altBaslik?.let {
            l += Sekil.Yazi(x, 512f, w, 90f, it, Metin.sigdir(it, w, 90f, 30f, 18f, false), saydam(BEYAZ, 230), hiza = Hiza.ORTA, giris = 2)
        }
    }

    private const val LOGO_W = 170f
    private const val LOGO_H = 60f

    private fun altBilgi(l: MutableList<Sekil>, k: AfisIcerigi, sunum: Sunum, logolar: Logolar?) {
        val p = k.palet
        val ust = H - ALT
        l += Sekil.Kutu(0f, ust, W, ALT, BEYAZ)
        l += Sekil.Kutu(0f, ust - 4f, W, 4f, p.vurgu, renk2 = p.zemin, aci = 0)
        logolar?.sol?.let { l += logo(it, 36f, ust + (ALT - LOGO_H) / 2, sola = true) }
        logolar?.sag?.let { l += logo(it, W - 36f, ust + (ALT - LOGO_H) / 2, sola = false) }
        val ortaW = W - 2 * (36f + LOGO_W + 20f)
        l += Sekil.Yazi(W / 2 - ortaW / 2, ust + 13f, ortaW, 32f, sunum.kulup, Metin.sigdir(sunum.kulup, ortaW, 32f, 24f, 16f, true),
            p.koyu, kalin = true, hiza = Hiza.ORTA)
        l += Sekil.Yazi(W / 2 - ortaW / 2, ust + 47f, ortaW, 26f, sunum.tarih, 18f, GRI, hiza = Hiza.ORTA, aralik = 0.05f)
    }

    /** Logoyu kutuya oranı korunarak sığdırır; [sola] ise sol kenara, değilse sağ kenara hizalar. */
    internal fun logo(logo: Logo, kenar: Float, ust: Float, sola: Boolean, kutuW: Float = LOGO_W, kutuH: Float = LOGO_H): Sekil.Resim {
        val oran = minOf(kutuW / logo.gen, kutuH / logo.yuk)
        val w = logo.gen * oran
        val h = logo.yuk * oran
        return Sekil.Resim(if (sola) kenar else kenar - w, ust + (kutuH - h) / 2, w, h, logo)
    }
}
