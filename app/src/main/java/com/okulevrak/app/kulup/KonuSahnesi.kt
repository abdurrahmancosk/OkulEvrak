package com.okulevrak.app.kulup

import com.okulevrak.app.kulup.Renk.saydam

/**
 * Konuya göre görsel dil: koyu zeminin süsleri ([zemin]), ana çizim ([cizim], verilen kutuya sığdırılır) ve
 * içerik slaytlarının köşesindeki küçük amblem ([amblem]). Slayt, afiş ve video aynı fonksiyonları kullanır.
 */
object KonuSahnesi {
    private const val BEYAZ = 0xFFFFFFFF.toInt()
    private const val SIYAH = 0xFF000000.toInt()

    /** Koyu zeminin süsleri: tuval boyutuna ([w]×[h], altta [alt] piksel bilgi şeridi) uyar. */
    fun zemin(k: AfisIcerigi, w: Float, h: Float, alt: Float, yogun: Boolean = true): List<Sekil> {
        val p = k.palet
        val l = mutableListOf<Sekil>()
        val taban = h - alt
        when (k.konu) {
            Konu.CUMHURIYET -> {
                l += Cizimler.isinlar(w * 0.78f, -h * 0.1f, h * 1.6f, 28, saydam(BEYAZ, 14), hareketli = true)
                l += Cizimler.dalgaBandi(w, taban - h * 0.09f, taban, h * 0.025f, saydam(SIYAH, 40))
                l += Cizimler.dalgaBandi(w, taban - h * 0.05f, taban, h * 0.02f, saydam(p.vurgu, 70), faz = 1.3f)
            }
            Konu.ULUSAL_EGEMENLIK -> {
                for ((x, y, s) in listOf(Triple(0.12f, 0.86f, 1.1f), Triple(0.9f, 0.08f, 0.8f), Triple(0.62f, 0.86f, 1.2f), Triple(0.95f, 0.62f, 0.9f)))
                    l += bulut(w * x, h * y, h * 0.09f * s)
                if (yogun) {
                    l += Cizimler.flama(w * 0.5f, -h * 0.01f, w + 10f, h * 0.02f, h * 0.05f, 9, listOf(Cizimler.BAYRAK_KIRMIZI, BEYAZ))
                    l += Cizimler.konfeti(w * 0.5f, h * 0.1f, w * 0.5f, taban - h * 0.15f, 40, listOf(0xFFFFC107.toInt(), 0xFFE30A17.toInt(), BEYAZ, 0xFF43A047.toInt()), h * 0.018f)
                }
            }
            Konu.GENCLIK -> {
                l += Cizimler.dalgaBandi(w, taban - h * 0.1f, taban, h * 0.015f, saydam(0xFF4FC3F7.toInt(), 40))
                l += Cizimler.dalgaBandi(w, taban - h * 0.06f, taban, h * 0.012f, saydam(0xFF4FC3F7.toInt(), 55), faz = 2f)
                l += Cizimler.pist(w * 0.1f, taban + h * 0.55f, w * 0.85f, h * 0.55f, 6, h * 0.05f, saydam(BEYAZ, 34), 2.5f, 200f, 340f, hareketli = true)
                for (i in 0 until 3) {
                    val x = w * (0.5f + i * 0.06f)
                    l += Sekil.Yol(YolYapici().cokgen(listOf(x to 0f, x + w * 0.025f to 0f, x - w * 0.22f to taban, x - w * 0.245f to taban)).bitir(),
                        saydam(p.vurgu, 40 - i * 10), hareketli = true)
                }
            }
            Konu.ZAFER -> {
                l += Cizimler.isinlar(w * 0.72f, taban - h * 0.02f, h * 1.3f, 22, saydam(p.vurgu, 22), 180f, 180f, hareketli = true)
                l += Sekil.Elips(w * 0.72f - h * 0.32f, taban - h * 0.34f, h * 0.64f, h * 0.64f, saydam(p.vurgu, 50))
                l += Cizimler.tepeler(w, taban, h * 0.16f, listOf(saydam(SIYAH, 70), saydam(SIYAH, 110), saydam(SIYAH, 160)))
            }
            Konu.ATATURK_ANMA -> {
                l += Sekil.Elips(w * 0.55f, -h * 0.4f, w * 0.7f, h * 1.3f, saydam(BEYAZ, 10))
                l += Sekil.Elips(w * 0.63f, -h * 0.2f, w * 0.5f, h * 0.95f, saydam(BEYAZ, 10))
                l += Sekil.Kutu(0f, taban - 5f, w, 5f, saydam(p.vurgu, 230))
            }
            Konu.OGRETMENLER -> {
                l += Cizimler.noktalar(w * 0.04f, h * 0.08f, 6, 5, h * 0.035f, h * 0.004f, saydam(BEYAZ, 60), hareketli = true)
                l += Sekil.Elips(w * 0.62f, h * 0.05f, h * 0.9f, h * 0.9f, saydam(p.vurgu, 22))
                l += Cizimler.dalgaBandi(w, taban - h * 0.06f, taban, h * 0.02f, saydam(p.vurgu, 60))
            }
            Konu.MEDYA -> {
                l += Cizimler.noktalar(w * 0.03f, h * 0.06f, 30, 4, h * 0.04f, h * 0.0035f, saydam(BEYAZ, 40), hareketli = true)
                for (i in 1..4) l += Sekil.Yol(YolYapici().yay(w, taban, h * 0.2f * i, h * 0.2f * i, 180f, 270f, baglan = false).bitir(), 0,
                    cizgi = saydam(p.ikinci, 60 - i * 10), kalinlik = 3f)
            }
            Konu.MATEMATIK -> {
                l += Cizimler.izgara(0f, 0f, w, taban, h * 0.04f, saydam(BEYAZ, 14), saydam(BEYAZ, 28))
                l += Cizimler.formuller(listOf(
                    Triple(w * 0.05f, h * 0.05f, "a² + b² = c²"), Triple(w * 0.52f, h * 0.03f, "e^(iπ) + 1 = 0"),
                    Triple(w * 0.06f, taban - h * 0.14f, "φ = (1 + √5) / 2"), Triple(w * 0.6f, taban - h * 0.12f, "∑ 1/n² = π²/6"),
                ), h * 0.04f, saydam(BEYAZ, 46))
            }
            Konu.GENEL -> {
                l += Sekil.Elips(w * 0.7f, -h * 0.3f, h * 0.9f, h * 0.9f, saydam(p.vurgu, 40), renk2 = saydam(p.ikinci, 20), aci = 45, hareketli = true)
                l += Sekil.Elips(-h * 0.2f, taban - h * 0.35f, h * 0.6f, h * 0.6f, saydam(p.ikinci, 34), hareketli = true)
                l += Cizimler.noktalar(w * 0.04f, h * 0.06f, 8, 4, h * 0.035f, h * 0.004f, saydam(BEYAZ, 60), hareketli = true)
            }
        }
        return l
    }

    private fun bulut(cx: Float, cy: Float, r: Float): List<Sekil> {
        val renk = saydam(BEYAZ, 46)
        return listOf(
            Sekil.Elips(cx - r * 1.6f, cy - r * 0.5f, r * 3.2f, r * 1.1f, renk, hareketli = true),
            Sekil.Elips(cx - r * 0.9f, cy - r * 1.1f, r * 1.4f, r * 1.4f, renk, hareketli = true),
            Sekil.Elips(cx - r * 0.1f, cy - r * 1.4f, r * 1.6f, r * 1.6f, renk, hareketli = true),
        )
    }

    /** Ana çizim, [x],[y],[w],[h] kutusuna ortalanır. */
    fun cizim(k: AfisIcerigi, x: Float, y: Float, w: Float, h: Float, giris: Int = 0): List<Sekil> {
        val p = k.palet
        val cx = x + w / 2
        val cy = y + h / 2
        val l = mutableListOf<Sekil>()
        when (k.konu) {
            Konu.GENCLIK -> {
                // Samsun kıyısı madalyonda: gün doğumu, ufukta vapur, önde dalgalanan bayrak
                val r = minOf(w, h) * 0.4f
                val mx = cx - r * 0.34f
                val my = cy + r * 0.1f
                val ufuk = my + r * 0.28f
                l += Sekil.Elips(mx - r * 1.04f, my - r * 1.04f + 10f, r * 2.08f, r * 2.08f, saydam(SIYAH, 70), giris = giris)
                l += Sekil.Elips(mx - r, my - r, 2 * r, 2 * r, 0xFF2B3A7A.toInt(), renk2 = 0xFFFF9E57.toInt(), giris = giris)
                l += Sekil.Elips(mx - r * 0.32f, ufuk - r * 0.3f, r * 0.64f, r * 0.64f, 0xFFFFE29A.toInt(), renk2 = 0xFFFF8A3D.toInt(), giris = giris)
                val d = Math.toDegrees(Math.asin(((ufuk - my) / r).toDouble())).toFloat()
                l += Sekil.Yol(YolYapici().yay(mx, my, r, r, d, 180f - d, baglan = false).z().bitir(), 0xFF123A73.toInt(),
                    renk2 = 0xFF06142E.toInt(), giris = giris)
                for (i in 0 until 4) l += Sekil.Kutu(mx - r * (0.3f - i * 0.06f), ufuk + r * (0.07f + i * 0.09f), r * (0.6f - i * 0.12f), r * 0.025f,
                    saydam(0xFFFFC27A.toInt(), 170 - i * 35), yuvarlak = 2f, giris = giris)
                l += vapur(mx - r * 0.45f, ufuk, r * 0.62f, giris + 1)
                l += Sekil.Yol(YolYapici().daire(mx, my, r).bitir(), 0, cizgi = saydam(BEYAZ, 200), kalinlik = r * 0.035f, giris = giris)
                val fh = r * 0.62f
                val dx = mx + r * 0.62f
                l += Cizimler.direk(dx, my - r * 1.02f, my + r * 1.08f, r * 0.035f, giris + 1)
                l += Cizimler.bayrak(dx + r * 0.02f, my - r * 0.98f, fh, 1f, giris + 1)
                k.rozet?.let { l += rozet(mx - r * 0.78f, my - r * 0.78f, r * 0.24f, it, p, giris + 2) }
            }
            Konu.CUMHURIYET -> {
                val fh = minOf(h * 0.6f, w / 1.62f)
                val fx = cx - fh * 0.75f + fh * 0.04f
                val fy = y + h * 0.08f
                l += Cizimler.direk(fx - fh * 0.03f, fy - fh * 0.06f, y + h, fh * 0.035f, giris)
                l += Cizimler.bayrak(fx, fy, fh, 1f, giris)
                k.rozet?.let { l += rozet(fx + fh * 1.32f, fy + fh * 1.22f, fh * 0.24f, it, p, giris + 1) }
            }
            Konu.ULUSAL_EGEMENLIK -> {
                val r = minOf(w, h) * 0.12f
                val renkler = listOf(Cizimler.BAYRAK_KIRMIZI, 0xFFFFC107.toInt(), BEYAZ, 0xFF43A047.toInt(), 0xFFFB8C00.toInt(), 0xFF8E24AA.toInt())
                val yerler = listOf(0.28f to 0.28f, 0.52f to 0.2f, 0.75f to 0.3f, 0.38f to 0.47f, 0.63f to 0.46f, 0.17f to 0.52f)
                yerler.forEachIndexed { i, (a, b) ->
                    l += Cizimler.balon(x + w * a, y + h * b, r * (if (i % 2 == 0) 1f else 0.9f), renkler[i], giris = giris + i % 2, hareketli = true)
                }
                k.rozet?.let { l += rozet(x + w * 0.82f, y + h * 0.78f, r * 0.95f, it, p.copy(vurgu = Cizimler.BAYRAK_KIRMIZI), giris + 2) }
            }
            Konu.ZAFER -> {
                val r = minOf(w, h) * 0.36f
                l += Cizimler.defne(cx, cy - r * 0.08f, r, p.vurgu, Cizimler.BAYRAK_KIRMIZI, giris)
                l += Cizimler.ayYildiz(cx - r * 0.12f, cy - r * 0.2f, r * 0.3f, BEYAZ, giris + 1)
                l += Sekil.Yazi(cx - r, cy + r * 0.25f, 2 * r, r * 0.3f, "1922", r * 0.22f, p.vurgu, kalin = true, hiza = Hiza.ORTA, giris = giris + 1, aralik = 0.15f)
            }
            Konu.ATATURK_ANMA -> {
                val r = minOf(w, h * 0.82f) * 0.4f
                l += Cizimler.saat(cx, y + r * 1.1f, r, 0xFF4A4D55.toInt(), 0xFFF5F2EA.toInt(), 0xFF1A1A1A.toInt(), p.vurgu, giris)
                l += Sekil.Yazi(cx - r * 1.2f, y + r * 2.35f, r * 2.4f, r * 0.4f, "09.05", r * 0.3f, p.ikinci, kalin = true,
                    hiza = Hiza.ORTA, giris = giris + 1, aralik = 0.3f)
            }
            Konu.OGRETMENLER -> {
                val bw = minOf(w * 0.85f, h * 0.98f)
                val by = y + (h - bw * 0.8f) / 2 + bw * 0.06f
                l += Cizimler.isinlar(cx, by + bw * 0.06f, bw * 0.75f, 13, saydam(p.vurgu, 70), 190f, 160f, giris)
                l += Sekil.Elips(cx - bw * 0.3f, by - bw * 0.25f, bw * 0.6f, bw * 0.5f, saydam(0xFFFFE8B0.toInt(), 50), giris = giris)
                l += Cizimler.kitap(cx, by, bw, p.ikinci, 0xFFFFFBF2.toInt(), 0xFFB8AFA0.toInt(), giris)
                l += Cizimler.kalem(cx + bw * 0.12f, by + bw * 0.74f, bw * 0.62f, -18f, giris + 1)
                for ((a, b, r) in listOf(Triple(-0.42f, -0.2f, 0.035f), Triple(0.44f, -0.12f, 0.028f), Triple(0.3f, -0.34f, 0.022f)))
                    l += Cizimler.yildiz(cx + bw * a, by + bw * b, bw * r, p.vurgu, giris + 1, hareketli = true)
            }
            Konu.MEDYA -> {
                val pw = minOf(h * 0.36f, w * 0.3f)
                val px = cx - pw * 0.55f
                val py = cy - pw
                l += Cizimler.telefon(px, py, pw, 0xFF1B1F24.toInt(), 0xFFEFF6F7.toInt(), saydam(p.zemin, 90), giris)
                l += Cizimler.konusma(px - pw * 1.1f, py + pw * 0.1f, pw * 0.95f, pw * 0.55f, p.vurgu, giris + 1)
                l += Cizimler.konusma(px + pw * 1.15f, py + pw * 0.45f, pw * 0.9f, pw * 0.5f, BEYAZ, giris + 1, sagda = true)
                l += Cizimler.isaret(px - pw * 0.62f, py + pw * 0.38f, pw * 0.16f, true, giris + 1)
                l += Cizimler.isaret(px + pw * 1.6f, py + pw * 0.7f, pw * 0.15f, false, giris + 1)
                l += Cizimler.buyutec(px + pw * 0.95f, py + pw * 1.25f, pw * 0.42f, p.vurgu, 0xFF3A2A1A.toInt(), giris + 2)
            }
            Konu.MATEMATIK -> {
                val b = minOf(h * 0.78f, w / 1.618f * 0.92f)
                val sx = cx - b * 1.618f / 2
                val sy = cy - b / 2
                l += Sekil.Kutu(sx, sy, b * 1.618f, b, saydam(BEYAZ, 14), giris = giris)
                l += Cizimler.spiral(sx, sy, b, p.vurgu, saydam(BEYAZ, 120), giris)
                l += Sekil.Yazi(sx, sy + b + 8f, b * 1.618f, b * 0.14f, "φ ≈ 1,618", b * 0.1f, saydam(BEYAZ, 200), italik = true, serif = true,
                    hiza = Hiza.SAG, giris = giris + 1)
            }
            Konu.GENEL -> {
                val r = minOf(w, h) * 0.34f
                l += Sekil.Elips(cx - r, cy - r, 2 * r, 2 * r, p.vurgu, renk2 = saydam(p.vurgu, 120), aci = 45, giris = giris)
                l += Sekil.Elips(cx + r * 0.2f, cy - r * 0.2f, r * 1.2f, r * 1.2f, saydam(p.ikinci, 200), giris = giris + 1)
                l += Sekil.Yol(YolYapici().daire(cx - r * 0.2f, cy + r * 0.1f, r * 1.25f).bitir(), 0, cizgi = saydam(BEYAZ, 160), kalinlik = 3f, giris = giris + 1)
                l += Cizimler.noktalar(cx - r * 1.3f, cy + r * 0.7f, 5, 4, r * 0.15f, r * 0.03f, saydam(BEYAZ, 180))
            }
        }
        return l
    }

    /** Buharlı gemi silueti (Bandırma Vapuru'nu anımsatan sade çizim); [taban] su çizgisi, [boy] uzunluk. */
    private fun vapur(cx: Float, taban: Float, boy: Float, giris: Int): List<Sekil> {
        val koyu = 0xFF121212.toInt()
        val g = boy
        val govde = YolYapici().m(cx - g * 0.5f, taban - g * 0.1f).l(cx + g * 0.5f, taban - g * 0.12f)
            .l(cx + g * 0.42f, taban + g * 0.02f).l(cx - g * 0.44f, taban + g * 0.02f).z()
        return listOf(
            Sekil.Yol(govde.bitir(), koyu, giris = giris),
            Sekil.Kutu(cx - g * 0.28f, taban - g * 0.17f, g * 0.5f, g * 0.07f, 0xFF2A2A2A.toInt(), giris = giris),
            Sekil.Kutu(cx - g * 0.04f, taban - g * 0.36f, g * 0.07f, g * 0.2f, koyu, giris = giris),
            Sekil.Kutu(cx - g * 0.04f, taban - g * 0.32f, g * 0.07f, g * 0.03f, Cizimler.BAYRAK_KIRMIZI, giris = giris),
            Sekil.Kutu(cx - g * 0.3f, taban - g * 0.42f, g * 0.012f, g * 0.3f, koyu, giris = giris),
            Sekil.Kutu(cx + g * 0.24f, taban - g * 0.38f, g * 0.012f, g * 0.27f, koyu, giris = giris),
            Sekil.Yol(YolYapici().m(cx - g * 0.3f, taban - g * 0.42f).l(cx + g * 0.24f, taban - g * 0.38f).l(cx + g * 0.48f, taban - g * 0.12f)
                .bitir(), 0, cizgi = koyu, kalinlik = maxOf(1f, g * 0.006f), giris = giris),
            Sekil.Elips(cx + g * 0.02f, taban - g * 0.5f, g * 0.12f, g * 0.08f, saydam(0xFFBDBDBD.toInt(), 120), giris = giris),
            Sekil.Elips(cx + g * 0.1f, taban - g * 0.6f, g * 0.16f, g * 0.1f, saydam(0xFFBDBDBD.toInt(), 80), giris = giris),
        )
    }

    /** Yıl rozeti: vurgu renginde daire, içinde yazı. */
    private fun rozet(cx: Float, cy: Float, r: Float, yazi: String, p: Palet, giris: Int): List<Sekil> {
        val ust = if (Renk.parlaklik(p.vurgu) > 0.55) 0xFF1A1A1A.toInt() else BEYAZ
        val parca = yazi.split(' ')
        return listOf(
            Sekil.Elips(cx - r, cy - r + r * 0.08f, 2 * r, 2 * r, saydam(SIYAH, 60), giris = giris),
            Sekil.Elips(cx - r, cy - r, 2 * r, 2 * r, p.vurgu, renk2 = Renk.karis(p.vurgu, SIYAH, 0.25f), aci = 45, giris = giris),
            Sekil.Yol(YolYapici().daire(cx, cy, r * 0.86f).bitir(), 0, cizgi = saydam(ust, 120), kalinlik = r * 0.03f, giris = giris),
            Sekil.Yazi(cx - r, cy - r * 0.5f, 2 * r, r * 0.6f, parca.first(), r * 0.52f, ust, kalin = true, hiza = Hiza.ORTA, ortaDikey = true, giris = giris),
            Sekil.Yazi(cx - r, cy + r * 0.08f, 2 * r, r * 0.4f, parca.drop(1).joinToString(" "), r * 0.3f, ust, kalin = true, hiza = Hiza.ORTA,
                ortaDikey = true, giris = giris, aralik = 0.2f),
        )
    }

    /** İçerik slaydının köşesindeki küçük amblem (yaklaşık [s] piksellik kare). */
    fun amblem(k: AfisIcerigi, cx: Float, cy: Float, s: Float, giris: Int = 0): List<Sekil> {
        val p = k.palet
        return when (k.konu) {
            Konu.CUMHURIYET, Konu.GENCLIK -> Cizimler.bayrak(cx - s * 0.6f, cy - s * 0.4f, s * 0.8f, 0.8f, giris, golge = false)
            Konu.ULUSAL_EGEMENLIK -> Cizimler.balon(cx - s * 0.2f, cy - s * 0.12f, s * 0.24f, Cizimler.BAYRAK_KIRMIZI, giris) +
                Cizimler.balon(cx + s * 0.22f, cy - s * 0.2f, s * 0.22f, 0xFFFFC107.toInt(), giris)
            Konu.ZAFER -> Cizimler.defne(cx, cy, s * 0.4f, p.vurgu, Cizimler.BAYRAK_KIRMIZI, giris) +
                Cizimler.ayYildiz(cx - s * 0.05f, cy - s * 0.02f, s * 0.13f, p.koyu, giris)
            Konu.ATATURK_ANMA -> Cizimler.saat(cx, cy, s * 0.45f, 0xFF4A4D55.toInt(), 0xFFF5F2EA.toInt(), 0xFF1A1A1A.toInt(), p.vurgu, giris)
            Konu.OGRETMENLER -> Cizimler.kitap(cx, cy - s * 0.3f, s * 1.1f, p.ikinci, 0xFFFFFBF2.toInt(), 0xFFB8AFA0.toInt(), giris)
            Konu.MEDYA -> Cizimler.buyutec(cx - s * 0.15f, cy - s * 0.15f, s * 0.28f, p.ikinci, 0xFF3A2A1A.toInt(), giris)
            Konu.MATEMATIK -> Cizimler.spiral(cx - s * 0.65f, cy - s * 0.4f, s * 0.8f, p.vurgu, saydam(p.koyu, 90), giris)
            Konu.GENEL -> listOf(
                Sekil.Elips(cx - s * 0.45f, cy - s * 0.45f, s * 0.7f, s * 0.7f, p.vurgu, giris = giris),
                Sekil.Elips(cx - s * 0.05f, cy - s * 0.1f, s * 0.5f, s * 0.5f, saydam(p.ikinci, 220), giris = giris),
            )
        }
    }

    /** Söz slaytının sağındaki büyük soluk süs. */
    fun sozSusu(k: AfisIcerigi, w: Float, h: Float): List<Sekil> {
        val s = h * 0.7f
        return when (k.konu) {
            Konu.CUMHURIYET, Konu.ULUSAL_EGEMENLIK, Konu.GENCLIK, Konu.ZAFER, Konu.ATATURK_ANMA ->
                Cizimler.ayYildiz(w - s * 0.55f, h * 0.42f, s * 0.45f, saydam(BEYAZ, 22), hareketli = true)
            else -> emptyList()
        }
    }
}
