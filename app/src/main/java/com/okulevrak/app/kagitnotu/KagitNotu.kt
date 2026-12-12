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
) {
    val nokta: Int get() = x.size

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

/**
 * Bir kâğıdın tüm sayfalarındaki notlar ve geri al/yinele geçmişi. Saf Kotlin; çizim ve saklama dışarıdadır.
 */
class NotDurumu(baslangic: Map<Int, List<Vurus>> = emptyMap()) {
    private val sayfalar = HashMap<Int, List<Vurus>>().apply { putAll(baslangic) }
    private val geri = ArrayDeque<Pair<Int, List<Vurus>>>()
    private val ileri = ArrayDeque<Pair<Int, List<Vurus>>>()

    /** Her değişiklikte artar; Compose'un yeniden çizmesi için. */
    var surum by mutableIntStateOf(0)
        private set

    fun vuruslar(sayfa: Int): List<Vurus> = sayfalar[sayfa].orEmpty()
    fun tumu(): Map<Int, List<Vurus>> = sayfalar.filterValues { it.isNotEmpty() }
    val bos: Boolean get() = tumu().isEmpty()
    val geriAlinabilir: Boolean get() = geri.isNotEmpty()
    val yinelenebilir: Boolean get() = ileri.isNotEmpty()

    private fun degistir(sayfa: Int, yeni: List<Vurus>) {
        geri.addLast(sayfa to vuruslar(sayfa))
        if (geri.size > GECMIS) geri.removeFirst()
        ileri.clear()
        sayfalar[sayfa] = yeni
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

    fun sayfayiTemizle(sayfa: Int) { if (vuruslar(sayfa).isNotEmpty()) degistir(sayfa, emptyList()) }

    fun geriAl(): Int? {
        val (sayfa, onceki) = geri.removeLastOrNull() ?: return null
        ileri.addLast(sayfa to vuruslar(sayfa)); sayfalar[sayfa] = onceki; surum++
        return sayfa
    }

    fun yinele(): Int? {
        val (sayfa, sonraki) = ileri.removeLastOrNull() ?: return null
        geri.addLast(sayfa to vuruslar(sayfa)); sayfalar[sayfa] = sonraki; surum++
        return sayfa
    }

    /** Silgi: (px, py) çevresindeki vuruşların sırası. */
    fun silgiVurusu(sayfa: Int, px: Float, py: Float, yaricap: Float): Set<Int> =
        vuruslar(sayfa).withIndex().filter { it.value.yakin(px, py, yaricap) }.map { it.index }.toSet()

    companion object {
        const val GECMIS = 200

        /** Alan silgisi: (px, py) çevresindeki yarıçap içinde kalan parçalar çıkarılır, vuruş bölünür. */
        fun alanSil(liste: List<Vurus>, px: Float, py: Float, r: Float): List<Vurus> {
            if (liste.none { it.yakin(px, py, r) }) return liste
            val sonuc = ArrayList<Vurus>()
            for (v in liste) {
                if (!v.yakin(px, py, r)) { sonuc.add(v); continue }
                if (v.nokta == 1) continue
                var bas = -1
                fun kapat(son: Int) {
                    if (bas >= 0 && son > bas) sonuc.add(Vurus(v.tur, v.renk, v.kalinlik, v.x.copyOfRange(bas, son + 1), v.y.copyOfRange(bas, son + 1), v.basinc.copyOfRange(bas, son + 1)))
                    bas = -1
                }
                for (i in 0 until v.nokta - 1) {
                    val kesik = Vurus(v.tur, v.renk, 0f, floatArrayOf(v.x[i], v.x[i + 1]), floatArrayOf(v.y[i], v.y[i + 1]), floatArrayOf(0f, 0f)).yakin(px, py, r)
                    if (kesik) kapat(i) else if (bas < 0) bas = i
                }
                kapat(v.nokta - 1)
            }
            return sonuc
        }

        fun tasi(liste: List<Vurus>, secim: Set<Int>, dx: Float, dy: Float): List<Vurus> = liste.mapIndexed { i, v ->
            if (i !in secim) v else Vurus(v.tur, v.renk, v.kalinlik, FloatArray(v.nokta) { v.x[it] + dx }, FloatArray(v.nokta) { v.y[it] + dy }, v.basinc)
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
        return runCatching { NotDurumu(coz(f.readText())) }.getOrDefault(NotDurumu())
    }

    fun kaydet(yilId: Long, sinifDersId: Long, kagit: String, d: NotDurumu) {
        val f = dosya(yilId, sinifDersId, kagit)
        if (d.bos) { f.delete(); return }
        f.parentFile?.mkdirs()
        val gecici = File(f.path + ".tmp")
        gecici.writeText(yaz(d.tumu()))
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
                        a.put(JSONObject().put("t", v.tur.ordinal).put("r", v.renk).put("k", v.kalinlik.toDouble()).put("n", n))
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
                        FloatArray(say) { n.getDouble(it * 3 + 2).toFloat() },
                    )
                }
            }
        }
    }
}
