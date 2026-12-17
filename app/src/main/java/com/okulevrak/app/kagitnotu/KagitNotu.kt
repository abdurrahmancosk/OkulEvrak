package com.okulevrak.app.kagitnotu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** KALEM: tükenmez (hafif basınç), FOSFORLU: yarı saydam, DOLMA: basınca çok duyarlı. */
enum class VurusTuru { KALEM, FOSFORLU, DOLMA }

/**
 * Bir kalem vuruşu. Koordinatlar sayfa genişliğine oranlanmıştır (x: 0..1, y: sayfa genişliği biriminde),
 * böylece her ekran boyutunda ve yakınlaştırmada aynı yere oturur. [kalinlik] de sayfa genişliğine oranlıdır.
 */
class Vurus(
    val tur: VurusTuru,
    val renk: Int,
    val kalinlik: Float,
    val x: FloatArray,
    val y: FloatArray,
    val basinc: FloatArray,
    /** Kesikli çizgi (doğru, şekil kenarları). */
    val kesik: Boolean = false,
    /** Aynı şekle ait vuruşların ortak numarası (0: grupsuz); dokununca bütün şekil seçilir. */
    val grup: Int = 0,
) {
    val nokta: Int get() = x.size

    /** Çizim önbelleği ([Egri.kontur]); veri değildir. */
    internal var onbellek: FloatArray? = null
    internal var onbellekG: Float = 0f

    /** Yumuşatılıp dolu çokgen olarak çizilen serbest çizgi mi (şekiller ve kesikli çizgiler düz çizilir)? */
    val serbest: Boolean get() = grup == 0 && !kesik && tur != VurusTuru.FOSFORLU && nokta >= 1

    /** Vuruşun sınırlayıcı kutusu; silgi için hızlı eleme. */
    fun yakin(px: Float, py: Float, yaricap: Float): Boolean {
        if (nokta == 0) return false
        val pay = yaricap + kalinlik
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        for (i in 0 until nokta) { minX = min(minX, x[i]); maxX = max(maxX, x[i]); minY = min(minY, y[i]); maxY = max(maxY, y[i]) }
        if (px < minX - pay || px > maxX + pay || py < minY - pay || py > maxY + pay) return false
        if (nokta == 1) return hypot(px - x[0], py - y[0]) <= pay
        for (i in 0 until nokta - 1) if (kesmeUzakligi(px, py, x[i], y[i], x[i + 1], y[i + 1]) <= pay) return true
        return false
    }

    private fun kesmeUzakligi(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = bx - ax; val dy = by - ay
        val u2 = dx * dx + dy * dy
        val t = if (u2 == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / u2).coerceIn(0f, 1f)
        return hypot(px - (ax + t * dx), py - (ay + t * dy))
    }
}

/** Sayfaya konan metin kutusu ve resim. Konum sayfa genişliğine oranlıdır (sol üst köşe). */
sealed class Nesne {
    abstract val x: Float
    abstract val y: Float
    abstract fun tasinmis(dx: Float, dy: Float): Nesne

    /** [boyut]: yazı yüksekliği (sayfa genişliğine oran). */
    class Metin(
        override val x: Float, override val y: Float, val metin: String, val boyut: Float, val renk: Int,
        val kalin: Boolean = false, val egik: Boolean = false,
        /** Zemin rengi (ARGB; 0: zemin yok). */
        val zemin: Int = 0,
        /** Satır kaydırma genişliği (sayfa genişliğine oran); 0: yazı kadar geniş, kaydırma yok. */
        val genislik: Float = 0f,
    ) : Nesne() {
        override fun tasinmis(dx: Float, dy: Float) = Metin(x + dx, y + dy, metin, boyut, renk, kalin, egik, zemin, genislik)
        fun degisik(
            metin: String = this.metin, boyut: Float = this.boyut, renk: Int = this.renk, kalin: Boolean = this.kalin,
            egik: Boolean = this.egik, zemin: Int = this.zemin, genislik: Float = this.genislik,
        ) = Metin(x, y, metin, boyut, renk, kalin, egik, zemin, genislik)
    }

    /** [genislik]: sayfa genişliğine oran; [oran]: yükseklik/genişlik; [veri]: JPEG. */
    class Resim(override val x: Float, override val y: Float, val genislik: Float, val oran: Float, val veri: ByteArray) : Nesne() {
        override fun tasinmis(dx: Float, dy: Float) = Resim(x + dx, y + dy, genislik, oran, veri)
        fun boyutlu(g: Float) = Resim(x, y, g.coerceIn(0.05f, 1.2f), oran, veri)
    }
}

/** Kâğıda eklenen boş (not) sayfası: [sonra] numaralı PDF sayfasından sonra gelir; içeriği sayfa anahtarı [ANAHTAR_TABAN] + [id] altındadır. */
class BosSayfa(val id: Int, val sonra: Int) { val anahtar: Int get() = ANAHTAR_TABAN + id }
const val ANAHTAR_TABAN = 1000

/**
 * Soru çözüm penceresi: sayfadaki soru bölgesi ([x], [y], [w], [h]; sayfa genişliği biriminde) ve o soruya ait
 * ayrı çözüm kâğıdı ([durum], tek sayfa: 0). [yon]: 0 sorunun altında, 1 sağında; [alan]: çözüm alanının yükseklik/genişlik oranı.
 */
class Cozum(
    val id: Int, val sayfa: Int, val x: Float, val y: Float, val w: Float, val h: Float,
    val yon: Int, val alan: Float, val durum: NotDurumu = NotDurumu(),
)

/**
 * Bir kâğıdın tüm sayfalarındaki notlar (vuruşlar, metin kutuları, resimler) ve geri al/yinele geçmişi.
 * Saf Kotlin; çizim ve saklama dışarıdadır.
 */
class NotDurumu(
    baslangic: Map<Int, List<Vurus>> = emptyMap(), baslangicNesne: Map<Int, List<Nesne>> = emptyMap(),
    baslangicCozum: List<Cozum> = emptyList(),
    baslangicBos: List<BosSayfa> = emptyList(),
) {
    private class Sayfa(val v: List<Vurus>, val n: List<Nesne>)

    private val sayfalar = HashMap<Int, Sayfa>().apply {
        (baslangic.keys + baslangicNesne.keys).forEach { put(it, Sayfa(baslangic[it].orEmpty(), baslangicNesne[it].orEmpty())) }
    }
    private val cozumListe = ArrayList<Cozum>(baslangicCozum)
    private val bosListe = ArrayList<BosSayfa>(baslangicBos)
    private val geri = ArrayDeque<Pair<Int, Sayfa>>()
    private val ileri = ArrayDeque<Pair<Int, Sayfa>>()

    /** Her değişiklikte artar; Compose'un yeniden çizmesi için. */
    var surum by mutableIntStateOf(0)
        private set

    fun vuruslar(sayfa: Int): List<Vurus> = sayfalar[sayfa]?.v.orEmpty()
    fun nesneler(sayfa: Int): List<Nesne> = sayfalar[sayfa]?.n.orEmpty()
    fun tumu(): Map<Int, List<Vurus>> = sayfalar.mapValues { it.value.v }.filterValues { it.isNotEmpty() }
    fun tumNesneler(): Map<Int, List<Nesne>> = sayfalar.mapValues { it.value.n }.filterValues { it.isNotEmpty() }
    val bos: Boolean get() = tumu().isEmpty() && tumNesneler().isEmpty() && cozumListe.isEmpty() && bosListe.isEmpty()

    fun cozumler(sayfa: Int? = null): List<Cozum> = if (sayfa == null) cozumListe.toList() else cozumListe.filter { it.sayfa == sayfa }
    fun bosSayfalar(sonra: Int? = null): List<BosSayfa> = (if (sonra == null) bosListe.toList() else bosListe.filter { it.sonra == sonra }).sortedBy { it.id }
    fun bosSayfaEkle(sonra: Int): BosSayfa {
        val b = BosSayfa((bosListe.maxOfOrNull { it.id } ?: 0) + 1, sonra); bosListe.add(b); surum++; return b
    }
    /** Boş sayfayı içeriğiyle birlikte siler (geri alma geçmişine girmez). */
    fun bosSayfaSil(id: Int) {
        bosListe.removeAll { it.id == id }; sayfalar.remove(ANAHTAR_TABAN + id)
        geri.removeAll { it.first == ANAHTAR_TABAN + id }; ileri.removeAll { it.first == ANAHTAR_TABAN + id }; surum++
    }
    fun cozum(id: Int): Cozum? = cozumListe.firstOrNull { it.id == id }
    fun sonrakiCozumNo(): Int = (cozumListe.maxOfOrNull { it.id } ?: 0) + 1
    /** Çözüm ekleme/silme geri alma geçmişine girmez (çözümün kendi geçmişi vardır). */
    fun cozumEkle(c: Cozum) { cozumListe.add(c); surum++ }
    fun cozumSil(id: Int) { cozumListe.removeAll { it.id == id }; surum++ }
    val geriAlinabilir: Boolean get() = geri.isNotEmpty()
    val yinelenebilir: Boolean get() = ileri.isNotEmpty()

    private fun degistir(sayfa: Int, yeniV: List<Vurus> = vuruslar(sayfa), yeniN: List<Nesne> = nesneler(sayfa)) {
        geri.addLast(sayfa to (sayfalar[sayfa] ?: Sayfa(emptyList(), emptyList())))
        if (geri.size > GECMIS) geri.removeFirst()
        ileri.clear()
        sayfalar[sayfa] = Sayfa(yeniV, yeniN)
        surum++
    }

    fun ekle(sayfa: Int, v: Vurus) = degistir(sayfa, vuruslar(sayfa) + v)

    /** Birkaç vuruştan oluşan nesne (koordinat sistemi gibi) tek geri al adımı. */
    fun ekleCok(sayfa: Int, v: List<Vurus>) { if (v.isNotEmpty()) degistir(sayfa, vuruslar(sayfa) + v) }

    /** [silinecek] sırasındaki vuruşları siler (tek geri al adımı). */
    fun sil(sayfa: Int, silinecek: Set<Int>) {
        if (silinecek.isEmpty()) return
        degistir(sayfa, vuruslar(sayfa).filterIndexed { i, _ -> i !in silinecek })
    }

    /** Toplu değişiklik (alan silgi, taşıma) tek geri al adımı olarak. */
    fun topluDegistir(sayfa: Int, yeni: List<Vurus>) = degistir(sayfa, yeni)

    fun nesneEkle(sayfa: Int, n: Nesne) = degistir(sayfa, yeniN = nesneler(sayfa) + n)
    fun nesneDegistir(sayfa: Int, sira: Int, yeni: Nesne) =
        degistir(sayfa, yeniN = nesneler(sayfa).mapIndexed { i, n -> if (i == sira) yeni else n })
    fun nesneSil(sayfa: Int, sira: Int) = degistir(sayfa, yeniN = nesneler(sayfa).filterIndexed { i, _ -> i != sira })

    fun sayfayiTemizle(sayfa: Int) { if (vuruslar(sayfa).isNotEmpty() || nesneler(sayfa).isNotEmpty()) degistir(sayfa, emptyList(), emptyList()) }

    fun geriAl(): Int? {
        val (sayfa, onceki) = geri.removeLastOrNull() ?: return null
        ileri.addLast(sayfa to (sayfalar[sayfa] ?: Sayfa(emptyList(), emptyList()))); sayfalar[sayfa] = onceki; surum++
        return sayfa
    }

    fun yinele(): Int? {
        val (sayfa, sonraki) = ileri.removeLastOrNull() ?: return null
        geri.addLast(sayfa to (sayfalar[sayfa] ?: Sayfa(emptyList(), emptyList()))); sayfalar[sayfa] = sonraki; surum++
        return sayfa
    }

    /** Silgi: (px, py) çevresindeki vuruşların sırası. */
    fun silgiVurusu(sayfa: Int, px: Float, py: Float, yaricap: Float, uygun: (Vurus) -> Boolean = { true }): Set<Int> =
        vuruslar(sayfa).withIndex().filter { uygun(it.value) && it.value.yakin(px, py, yaricap) }.map { it.index }.toSet()

    companion object {
        const val GECMIS = 200

        /**
         * Alan silgisi: (px, py) merkezli [r] yarıçaplı daire içinde kalan çizgi parçaları kesilip atılır; vuruş iki (ya da daha çok)
         * parçaya bölünür. Kesim noktaları doğru üzerinde hesaplanır (seyrek noktalı çizgilerde de yarısı silinebilir).
         * [uygun] false dönen vuruşlara dokunulmaz.
         */
        fun alanSil(liste: List<Vurus>, px: Float, py: Float, r: Float, uygun: (Vurus) -> Boolean = { true }): List<Vurus> {
            if (liste.none { uygun(it) && it.yakin(px, py, r) }) return liste
            val sonuc = ArrayList<Vurus>()
            for (v in liste) {
                if (!uygun(v) || !v.yakin(px, py, r)) { sonuc.add(v); continue }
                if (v.nokta == 1) { if (hypot(v.x[0] - px, v.y[0] - py) > r) sonuc.add(v); continue }
                var ax = ArrayList<Float>(); var ay = ArrayList<Float>(); var ap = ArrayList<Float>()
                fun bitir() {
                    if (ax.size >= 2) sonuc.add(Vurus(v.tur, v.renk, v.kalinlik, ax.toFloatArray(), ay.toFloatArray(), ap.toFloatArray(), v.kesik, v.grup))
                    ax = ArrayList(); ay = ArrayList(); ap = ArrayList()
                }
                fun ekle(x: Float, y: Float, p: Float) { ax.add(x); ay.add(y); ap.add(p) }
                for (i in 0 until v.nokta - 1) {
                    val x0 = v.x[i]; val y0 = v.y[i]; val x1 = v.x[i + 1]; val y1 = v.y[i + 1]
                    val dx = x1 - x0; val dy = y1 - y0
                    val a2 = dx * dx + dy * dy
                    val b2 = 2 * (dx * (x0 - px) + dy * (y0 - py))
                    val c2 = (x0 - px) * (x0 - px) + (y0 - py) * (y0 - py) - r * r
                    var t1 = 2f; var t2 = -2f      // daire içindeki aralık [t1, t2]; boşsa t1 > t2
                    if (a2 < 1e-12f) { if (c2 <= 0f) { t1 = 0f; t2 = 1f } }
                    else {
                        val disc = b2 * b2 - 4 * a2 * c2
                        if (disc >= 0f) { val sq = kotlin.math.sqrt(disc); t1 = (-b2 - sq) / (2 * a2); t2 = (-b2 + sq) / (2 * a2) }
                    }
                    val p0 = v.basinc[i]; val p1 = v.basinc[i + 1]
                    fun nok(t: Float) = Triple(x0 + dx * t, y0 + dy * t, p0 + (p1 - p0) * t)
                    if (t1 > 1f || t2 < 0f || t1 > t2) {
                        // Parça dairenin dışında: tümü kalır
                        if (ax.isEmpty()) ekle(x0, y0, p0)
                        ekle(x1, y1, p1)
                    } else {
                        if (t1 > 0f) { // başı kalır
                            if (ax.isEmpty()) ekle(x0, y0, p0)
                            nok(t1).let { ekle(it.first, it.second, it.third) }
                        }
                        bitir()
                        if (t2 < 1f) { // sonu kalır, yeni parça başlar
                            nok(t2).let { ekle(it.first, it.second, it.third) }
                            ekle(x1, y1, p1)
                        }
                    }
                }
                bitir()
            }
            return sonuc
        }

        fun tasi(liste: List<Vurus>, secim: Set<Int>, dx: Float, dy: Float): List<Vurus> = liste.mapIndexed { i, v ->
            if (i !in secim) v else Vurus(v.tur, v.renk, v.kalinlik, FloatArray(v.nokta) { v.x[it] + dx }, FloatArray(v.nokta) { v.y[it] + dy }, v.basinc, v.kesik, v.grup)
        }

        /** Kement çokgeninin içinde en az yarısı kalan vuruşlar. */
        fun kementSec(liste: List<Vurus>, cokgenX: FloatArray, cokgenY: FloatArray): Set<Int> {
            fun icinde(x: Float, y: Float): Boolean {
                var ic = false; var j = cokgenX.size - 1
                for (i in cokgenX.indices) {
                    if ((cokgenY[i] > y) != (cokgenY[j] > y) && x < (cokgenX[j] - cokgenX[i]) * (y - cokgenY[i]) / (cokgenY[j] - cokgenY[i]) + cokgenX[i]) ic = !ic
                    j = i
                }
                return ic
            }
            if (cokgenX.size < 3) return emptySet()
            return liste.withIndex().filter { (_, v) -> (0 until v.nokta).count { icinde(v.x[it], v.y[it]) } * 2 >= v.nokta }.map { it.index }.toSet()
        }
    }
}

/**
 * Kâğıt notlarının diskte saklanması: `notlar/<eğitim yılı>/<sınıf-ders>/<kâğıt>.json`. Anahtar sınıf-ders
 * olduğundan her şubenin notu ayrıdır (Hazırlık A'da yazılan not B'de görünmez).
 */
class KagitNotlari(private val kok: File) {
    private fun dosya(yilId: Long, sinifDersId: Long, kagit: String): File {
        require(kagit.matches(Regex("[A-Za-z0-9._-]+"))) { "Geçersiz kâğıt kimliği" }
        return File(kok, "$yilId/$sinifDersId/$kagit.json")
    }

    fun yukle(yilId: Long, sinifDersId: Long, kagit: String): NotDurumu {
        val f = dosya(yilId, sinifDersId, kagit)
        if (!f.exists()) return NotDurumu()
        return runCatching { durumCoz(f.readText()) }.getOrDefault(NotDurumu())
    }

    fun kaydet(yilId: Long, sinifDersId: Long, kagit: String, d: NotDurumu) {
        val f = dosya(yilId, sinifDersId, kagit)
        if (d.bos) { f.delete(); return }
        f.parentFile?.mkdirs()
        val gecici = File(f.path + ".tmp")
        gecici.writeText(durumJson(d).toString())
        if (!gecici.renameTo(f)) { f.delete(); gecici.renameTo(f) }
    }

    fun sifirla(yilId: Long, sinifDersId: Long, kagit: String) { dosya(yilId, sinifDersId, kagit).delete() }

    fun notluMu(yilId: Long, sinifDersId: Long, kagit: String) = dosya(yilId, sinifDersId, kagit).exists()

    companion object {
        const val KLASOR = "notlar"

        fun yaz(sayfalar: Map<Int, List<Vurus>>): String {
            val s = JSONObject()
            sayfalar.toSortedMap().forEach { (no, liste) ->
                s.put(no.toString(), JSONArray().also { a ->
                    liste.forEach { v ->
                        val n = JSONArray()
                        for (i in 0 until v.nokta) { n.put(v.x[i].toDouble()); n.put(v.y[i].toDouble()); n.put(v.basinc[i].toDouble()) }
                        a.put(JSONObject().put("t", v.tur.ordinal).put("r", v.renk).put("k", v.kalinlik.toDouble()).put("n", n).put("d", v.kesik).put("g", v.grup))
                    }
                })
            }
            return JSONObject().put("surum", 1).put("sayfalar", s).toString()
        }

        fun coz(metin: String): Map<Int, List<Vurus>> {
            val s = JSONObject(metin).getJSONObject("sayfalar")
            return s.keys().asSequence().associate { anahtar ->
                val a = s.getJSONArray(anahtar)
                anahtar.toInt() to List(a.length()) { i ->
                    val o = a.getJSONObject(i)
                    val n = o.getJSONArray("n")
                    val say = n.length() / 3
                    Vurus(
                        VurusTuru.entries.getOrElse(o.getInt("t")) { VurusTuru.KALEM }, o.getInt("r"), o.getDouble("k").toFloat(),
                        FloatArray(say) { n.getDouble(it * 3).toFloat() }, FloatArray(say) { n.getDouble(it * 3 + 1).toFloat() },
                        FloatArray(say) { n.getDouble(it * 3 + 2).toFloat() }, o.optBoolean("d", false), o.optInt("g", 0),
                    )
                }
            }
        }

        fun durumJson(d: NotDurumu): JSONObject = JSONObject(yaz(d.tumu())).put("nesneler", nesneJson(d.tumNesneler())).put("bos", JSONArray().also { a -> d.bosSayfalar().forEach { a.put(JSONObject().put("id", it.id).put("sonra", it.sonra)) } }).put("cozumler",
            JSONArray().also { a -> d.cozumler().forEach { c ->
                a.put(JSONObject().put("id", c.id).put("s", c.sayfa).put("x", c.x.toDouble()).put("y", c.y.toDouble())
                    .put("w", c.w.toDouble()).put("h", c.h.toDouble()).put("yon", c.yon).put("alan", c.alan.toDouble()).put("ic", durumJson(c.durum)))
            } })

        fun durumCoz(metin: String): NotDurumu {
            val j = JSONObject(metin)
            val c = j.optJSONArray("cozumler")
            val cozumler = if (c == null) emptyList() else List(c.length()) { i ->
                val o = c.getJSONObject(i)
                Cozum(o.getInt("id"), o.getInt("s"), o.getDouble("x").toFloat(), o.getDouble("y").toFloat(), o.getDouble("w").toFloat(),
                    o.getDouble("h").toFloat(), o.optInt("yon", 0), o.optDouble("alan", 1.0).toFloat(), durumCoz(o.getJSONObject("ic").toString()))
            }
            val bj = j.optJSONArray("bos")
            val bos = if (bj == null) emptyList() else List(bj.length()) { i -> bj.getJSONObject(i).let { BosSayfa(it.getInt("id"), it.getInt("sonra")) } }
            return NotDurumu(coz(metin), nesneCoz(metin), cozumler, bos)
        }

        fun nesneJson(sayfalar: Map<Int, List<Nesne>>): JSONObject {
            val o = JSONObject()
            sayfalar.toSortedMap().forEach { (no, liste) ->
                o.put(no.toString(), JSONArray().also { a ->
                    liste.forEach { n ->
                        a.put(when (n) {
                            is Nesne.Metin -> JSONObject().put("t", "m").put("x", n.x.toDouble()).put("y", n.y.toDouble())
                                .put("s", n.metin).put("b", n.boyut.toDouble()).put("r", n.renk)
                                .put("k", n.kalin).put("e", n.egik).put("z", n.zemin).put("w", n.genislik.toDouble())
                            is Nesne.Resim -> JSONObject().put("t", "r").put("x", n.x.toDouble()).put("y", n.y.toDouble())
                                .put("g", n.genislik.toDouble()).put("o", n.oran.toDouble())
                                .put("d", java.util.Base64.getEncoder().encodeToString(n.veri))
                        })
                    }
                })
            }
            return o
        }

        fun nesneCoz(metin: String): Map<Int, List<Nesne>> {
            val s = JSONObject(metin).optJSONObject("nesneler") ?: return emptyMap()
            return s.keys().asSequence().associate { anahtar ->
                val a = s.getJSONArray(anahtar)
                anahtar.toInt() to List(a.length()) { i ->
                    val o = a.getJSONObject(i)
                    if (o.getString("t") == "m") Nesne.Metin(o.getDouble("x").toFloat(), o.getDouble("y").toFloat(), o.getString("s"),
                        o.getDouble("b").toFloat(), o.getInt("r"), o.optBoolean("k", false), o.optBoolean("e", false),
                        o.optInt("z", 0), o.optDouble("w", 0.0).toFloat())
                    else Nesne.Resim(o.getDouble("x").toFloat(), o.getDouble("y").toFloat(), o.getDouble("g").toFloat(),
                        o.getDouble("o").toFloat(), java.util.Base64.getDecoder().decode(o.getString("d")))
                }
            }
        }
    }
}
