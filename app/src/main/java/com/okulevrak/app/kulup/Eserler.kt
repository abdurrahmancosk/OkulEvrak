package com.okulevrak.app.kulup

import com.okulevrak.app.kulup.VideoMuzigi.Akor
import com.okulevrak.app.kulup.VideoMuzigi.Tini
import com.okulevrak.app.kulup.VideoMuzigi.nota

/**
 * Kamu malı eserlerin video için düzenlemeleri. Notalar kaynağından alınmıştır (Vikipedi'deki LilyPond notaları);
 * eser videonun süresine tempo ayarlanarak sığdırılır, bitişte tonik akorla kapanır.
 *
 * - J. S. Bach, Do majör Prelüd BWV 846 (1722): matematik — düzenli arpej kalıbı, akor dizisi ölçü ölçü.
 * - L. van Beethoven, 9. Senfoni "Neşeye Övgü" ezgisi (1824): 23 Nisan — dünya çocuklarının kardeşliği.
 * - J. Pachelbel, Re majör Kanon (y. 1680–1706): Öğretmenler Günü — üç keman ikişer ölçü arayla aynı ezgiyi izler,
 *   altta sekiz notalık bas dizisi (Re–La–Si–Fa#–Sol–Re–Sol–La).
 */
object Eserler {
    private const val ORNEK = VideoMuzigi.ORNEK

    private fun tampon(sure: Float) = FloatArray((sure * ORNEK).toInt().coerceAtLeast(1))

    // ---------------- Bach, Prelüd BWV 846 ----------------

    /** Ölçü başına beş nota (MIDI): sol el iki uzun nota, sağ el üç notalık arpej. Ölçü 1–19. */
    internal val BACH: List<IntArray> = listOf(
        intArrayOf(60, 64, 67, 72, 76), // C
        intArrayOf(60, 62, 69, 74, 77), // Dm7/C
        intArrayOf(59, 62, 67, 74, 77), // G7/B
        intArrayOf(60, 64, 67, 72, 76), // C
        intArrayOf(60, 64, 69, 76, 81), // Am/C
        intArrayOf(60, 62, 66, 69, 74), // D7/C
        intArrayOf(59, 62, 67, 74, 79), // G/B
        intArrayOf(59, 60, 64, 67, 72), // Cmaj7/B
        intArrayOf(57, 60, 64, 67, 72), // Am7
        intArrayOf(50, 57, 62, 66, 72), // D7/A
        intArrayOf(55, 59, 62, 67, 71), // G
        intArrayOf(55, 58, 64, 67, 73), // C#°7/G
        intArrayOf(53, 57, 62, 69, 74), // Dm/F
        intArrayOf(53, 56, 62, 65, 71), // B°7/F
        intArrayOf(52, 55, 60, 67, 72), // C/E
        intArrayOf(52, 53, 57, 60, 65), // Fmaj7/E
        intArrayOf(50, 53, 57, 60, 65), // Dm7
        intArrayOf(43, 50, 55, 59, 65), // G7
        intArrayOf(48, 52, 55, 60, 64), // C
    )

    /** Çalınacak ölçüler: süreye göre baştan [n] ölçü; 19'dan azsa son üç ölçü kadansla (Dm7–G7–C) biter. */
    internal fun bachOlculeri(n: Int): List<Int> = when {
        n >= 19 -> (0 until 19).toList()
        n <= 4 -> listOf(0, 16, 17, 18).takeLast(n.coerceAtLeast(2))
        else -> (0 until n - 3).toList() + listOf(16, 17, 18)
    }

    fun bachPreludu(sure: Float): ShortArray {
        val b = tampon(sure)
        val kullanilir = sure - 1.2f // son akorun çınlaması için pay
        // 72 vuruş/dk civarında ölçü sayısı; tempo süreye tam oturur (60–84 arası)
        val n = (kullanilir / (4 * 60f / 72)).toInt().coerceIn(2, 19)
        val vurus = (kullanilir / (n * 4)).coerceIn(60f / 84, 60f / 60)
        val olculer = bachOlculeri(n)
        olculer.forEachIndexed { i, o ->
            val t0 = i * 4 * vurus
            val m = BACH[o]
            val son = i == olculer.size - 1
            if (son) {
                // Kapanış: arpej bir kez, ardından akor uzun çınlar
                for ((k, nota) in listOf(m[0], m[1], m[2], m[3], m[4]).withIndex())
                    nota(b, Tini.PIYANO, nota, t0 + k * vurus / 4, 4 * vurus, 0.22f)
                nota(b, Tini.PIYANO, m[0] - 12, t0, 4 * vurus, 0.2f)
                nota(b, Tini.YAYLI, m[0], t0, 4 * vurus, 0.06f)
                return@forEachIndexed
            }
            for (yarim in 0..1) {
                val t = t0 + yarim * 2 * vurus
                nota(b, Tini.PIYANO, m[0], t, 2 * vurus, 0.2f)
                nota(b, Tini.PIYANO, m[1], t + vurus / 4, 1.75f * vurus, 0.16f)
                for (k in 0 until 6) nota(b, Tini.PIYANO, m[2 + k % 3], t + (2 + k) * vurus / 4, vurus / 4 * 1.8f, if (k % 3 == 0) 0.17f else 0.14f)
            }
            // Hafif yaylı dolgu: akorun sesleri
            for (x in m.distinct()) nota(b, Tini.YAYLI, x, t0, 4 * vurus, 0.035f)
        }
        return VideoMuzigi.bitir(b, 0.8f, 0.35f)
    }

    // ---------------- Beethoven, Neşeye Övgü ----------------

    /** Ezgi (Sol majör): (MIDI, vuruş). 16 ölçü; 12. ölçünün son vuruşundaki si, 13. ölçüye bağlıdır. */
    internal val NESE: List<Pair<Int, Float>> = run {
        val l = mutableListOf<Pair<Int, Float>>()
        fun e(vararg x: Any) { var i = 0; while (i < x.size) { l += (x[i] as Int) to (x[i + 1] as Number).toFloat(); i += 2 } }
        val ilk = arrayOf<Any>(71, 1, 71, 1, 72, 1, 74, 1, 74, 1, 72, 1, 71, 1, 69, 1, 67, 1, 67, 1, 69, 1, 71, 1)
        e(*ilk); e(71, 1.5, 69, 0.5, 69, 2)
        e(*ilk); e(69, 1.5, 67, 0.5, 67, 2)
        e(69, 1, 69, 1, 71, 1, 67, 1)
        e(69, 1, 71, 0.5, 72, 0.5, 71, 1, 67, 1)
        e(69, 1, 71, 0.5, 72, 0.5, 71, 1, 69, 1)
        e(67, 1, 69, 1, 62, 1, 71, 2) // bağlı si 13. ölçünün ilk vuruşunu da kaplar
        e(71, 1, 72, 1, 74, 1, 74, 1, 72, 1, 71, 1, 69, 1, 67, 1, 67, 1, 69, 1, 71, 1)
        e(69, 1.5, 67, 0.5, 67, 2)
        l
    }

    private fun g() = Akor(55, 0, 4, 7)
    private fun d() = Akor(50, 0, 4, 7, 10)
    private fun c() = Akor(48, 0, 4, 7)

    /** Yarım ölçü başına akor (16 ölçü × 2). */
    internal val NESE_AKOR: List<Akor> = listOf(
        g(), g(), g(), d(), g(), g(), d(), d(),
        g(), g(), g(), d(), g(), g(), d(), g(),
        d(), g(), d(), g(), d(), d(), g(), d(),
        g(), g(), g(), d(), c(), g(), d(), g(),
    )

    fun neseyeOvgu(sure: Float): ShortArray {
        val b = tampon(sure)
        // Giriş 1 ölçü + ezgi (16 ya da kısa sürede ilk 8 ölçü) + kapanış 1 ölçü
        val tam = (sure / ((1 + 16 + 1) * 4)) >= 60f / 144
        val ezgiOlcu = if (tam) 16 else 8
        val vurus = (sure / ((1 + ezgiOlcu + 1) * 4)).coerceIn(60f / 144, 60f / 100)
        val akorlar = if (tam) NESE_AKOR else NESE_AKOR.take(16)
        val ezgi = if (tam) NESE else NESE.take(30) // ilk 8 ölçü = 30 nota, Sol ile biter
        // Giriş: tonik akor, sekizlik çan
        eslik(b, g(), 0f, vurus, 2)
        eslik(b, g(), 2 * vurus, vurus, 2)
        val bas = 4 * vurus
        akorlar.forEachIndexed { i, a -> eslik(b, a, bas + i * 2 * vurus, vurus, 2) }
        var t = bas
        for ((m, s) in ezgi) {
            nota(b, Tini.CAN, m + 12, t, s * vurus, 0.13f)
            nota(b, Tini.PIYANO, m, t, s * vurus, 0.26f)
            t += s * vurus
        }
        // Davul: ölçü başına hafif vuruş (giriş dahil)
        val toplamOlcu = 1 + ezgiOlcu
        for (o in 0 until toplamOlcu) VideoMuzigi.davul(b, VideoMuzigi.Davul.HAFIF, o * 4 * vurus, vurus, o)
        // Kapanış: Sol majör akor, büyük davul ve zil
        val son = (1 + ezgiOlcu) * 4 * vurus
        for (x in g().notalar) { nota(b, Tini.YAYLI, x + 12, son, 4 * vurus, 0.09f); nota(b, Tini.PIYANO, x + 12, son, 4 * vurus, 0.18f) }
        nota(b, Tini.BAS, 43, son, 4 * vurus, 0.34f)
        VideoMuzigi.vurmak(b, VideoMuzigi::tokmak, son, 0.7f)
        return VideoMuzigi.bitir(b, 0.85f, 0.22f)
    }

    /** Yarım ölçülük eşlik: yaylı dolgu, bas (ilk vuruş) ve ikinci vuruşta piyano akoru. */
    private fun eslik(b: FloatArray, a: Akor, t: Float, vurus: Float, vurusSayisi: Int) {
        for (x in a.notalar.take(3)) nota(b, Tini.YAYLI, x + 12, t, vurusSayisi * vurus, 0.05f)
        nota(b, Tini.BAS, a.kok - 12, t, vurus, 0.3f)
        for (x in a.notalar) nota(b, Tini.PIYANO, x + 12, t + vurus, vurus * 0.6f, 0.07f)
    }

    // ---------------- Pachelbel, Kanon ----------------

    /** Bas dizisi (iki ölçü, dörtlükler): Re La Si Fa# Sol Re Sol La. */
    internal val KANON_BAS = intArrayOf(50, 45, 47, 42, 43, 38, 43, 45)

    /** Kanonun ilk dört ezgisi (her biri iki ölçü = 8 vuruş), (MIDI, vuruş). */
    internal val KANON_EZGI: List<List<Pair<Int, Float>>> = listOf(
        listOf(78, 76, 74, 73, 71, 69, 71, 73).map { it to 1f },
        listOf(74, 73, 71, 69, 67, 66, 67, 64).map { it to 1f },
        listOf(62, 66, 69, 67, 66, 62, 66, 64, 62, 59, 62, 69, 67, 71, 69, 67).map { it to 0.5f },
        listOf(66, 62, 64, 73, 74, 78, 81, 69, 71, 67, 69, 66, 62, 74).map { it to 0.5f } + listOf(74 to 0.75f, 73 to 0.25f),
    )

    private val KANON_AKOR = listOf(
        Akor(50, 0, 4, 7), Akor(45, 0, 4, 7), Akor(47, 0, 3, 7), Akor(42, 0, 3, 7),
        Akor(43, 0, 4, 7), Akor(50, 0, 4, 7), Akor(43, 0, 4, 7), Akor(45, 0, 4, 7),
    )

    /** Çalınacak devir sayısı (her devir iki ölçü); ilk devir yalnız bas ve akorlar. */
    internal fun kanonDevri(sure: Float): Pair<Int, Float> {
        val kullanilir = sure - 2.5f
        val n = (kullanilir / (8 * 60f / 62)).toInt().coerceIn(2, 7)
        val vurus = (kullanilir / (n * 8)).coerceIn(60f / 76, 60f / 50)
        return n to vurus
    }

    fun pachelbelKanonu(sure: Float): ShortArray {
        val b = tampon(sure)
        val (n, vurus) = kanonDevri(sure)
        for (d in 0 until n) {
            val t0 = d * 8 * vurus
            // Bas (çello ve piyano) ve sürekli bas akorları (yaylı dolgu, vuruşta hafif piyano)
            for (i in 0 until 8) {
                val t = t0 + i * vurus
                nota(b, Tini.YAYLI, KANON_BAS[i], t, vurus * 1.05f, 0.16f)
                nota(b, Tini.BAS, KANON_BAS[i], t, vurus, 0.2f)
                val a = KANON_AKOR[i]
                for (x in a.notalar) nota(b, Tini.YAYLI, x + 12, t, vurus, 0.028f)
                if (d > 0) for ((k, x) in a.notalar.withIndex()) nota(b, Tini.PIYANO, x + 12, t + k * vurus / 6, vurus * 0.9f, 0.05f)
            }
            // Üç keman: ikinci ve üçüncü ses ikişer ölçü geriden aynı ezgileri çalar
            for (ses in 0 until 3) {
                val sira = d - 1 - ses
                if (sira < 0) continue
                val ezgi = KANON_EZGI[if (sira < 4) sira else 2 + sira % 2]
                var t = t0
                val genlik = 0.13f - ses * 0.025f
                for ((m, sv) in ezgi) {
                    nota(b, Tini.YAYLI, m, t, sv * vurus * 1.02f, genlik)
                    if (ses == 0) nota(b, Tini.PIYANO, m, t, sv * vurus, 0.06f)
                    t += sv * vurus
                }
            }
        }
        // Kapanış: Re majör akor
        val son = n * 8 * vurus
        for (x in listOf(50, 57, 62, 66, 69, 74)) nota(b, Tini.YAYLI, x, son, 2.4f, 0.07f)
        nota(b, Tini.BAS, 38, son, 2.4f, 0.24f)
        for (x in listOf(62, 66, 69, 74)) nota(b, Tini.PIYANO, x, son, 2.4f, 0.12f)
        return VideoMuzigi.bitir(b, 0.82f, 0.4f)
    }
}
