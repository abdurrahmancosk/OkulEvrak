package com.okulevrak.app.tablo

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sqrt

const val SUTUN_SAYISI = 26
const val SATIR_SAYISI = 200

/** Hücre adresi (0 tabanlı satır ve sütun); metin biçimi "B5". */
data class Adres(val satir: Int, val sutun: Int) {
    override fun toString() = sutunAdi(sutun) + (satir + 1)

    companion object {
        fun sutunAdi(i: Int): String = ('A' + i).toString()
        private val BICIM = Regex("^\\$?([A-Za-z])\\$?([0-9]+)$")

        fun coz(s: String): Adres? {
            val m = BICIM.matchEntire(s.trim()) ?: return null
            val sutun = m.groupValues[1].uppercase()[0] - 'A'
            val satir = (m.groupValues[2].toIntOrNull() ?: return null) - 1
            return if (sutun in 0 until SUTUN_SAYISI && satir in 0 until SATIR_SAYISI) Adres(satir, sutun) else null
        }

        /** "A2:A10" → dikdörtgen içindeki adresler (satır satır). */
        fun aralik(s: String): List<Adres>? {
            val p = s.trim().split(':')
            val a = coz(p.getOrNull(0) ?: return null) ?: return null
            val b = if (p.size == 1) a else coz(p[1]) ?: return null
            if (p.size > 2) return null
            val r0 = minOf(a.satir, b.satir); val r1 = maxOf(a.satir, b.satir)
            val c0 = minOf(a.sutun, b.sutun); val c1 = maxOf(a.sutun, b.sutun)
            return (r0..r1).flatMap { r -> (c0..c1).map { c -> Adres(r, c) } }
        }
    }
}

/** Bir hücrenin hesaplanmış değeri. */
sealed interface Sonuc {
    data class Sayi(val v: Double) : Sonuc
    data class Metin(val s: String) : Sonuc
    data class Hata(val kod: String) : Sonuc
    data object Bos : Sonuc
}

/** Ekranda gösterilen sayı biçimi: en çok 12 anlamlı basamak, ondalık ayırıcı virgül. */
fun sayiYaz(d: Double): String {
    if (d == 0.0) return "0"
    return BigDecimal(d).round(MathContext(12)).stripTrailingZeros().toPlainString().replace('.', ',')
}

fun Sonuc.goster(): String = when (this) {
    is Sonuc.Sayi -> sayiYaz(v)
    is Sonuc.Metin -> s
    is Sonuc.Hata -> kod
    Sonuc.Bos -> ""
}

private val SAYI_DESENI = Regex("^[+-]?([0-9]+([.,][0-9]*)?|[.,][0-9]+)([eE][+-]?[0-9]+)?$")

/** Hücreye doğrudan yazılan metin sayıysa değerini verir ("3,5" ve "3.5" kabul edilir). */
fun sayiMi(s: String): Double? {
    val t = s.trim()
    if (!SAYI_DESENI.matches(t)) return null
    return t.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

// ---------------------------------------------------------------- ayrıştırma

private enum class T { SAYI, YAZI, AD, ISLEM, AC, KAPA, AYRAC, IKINOKTA }
private class Jeton(val tur: T, val metin: String, val bas: Int, val son: Int)

private class FormulHatasi(val kod: String) : Exception(kod)

private fun jetonla(f: String): List<Jeton> {
    val out = ArrayList<Jeton>(); var i = 0
    while (i < f.length) {
        val c = f[i]
        when {
            c.isWhitespace() -> i++
            c.isDigit() || ((c == ',' || c == '.') && i + 1 < f.length && f[i + 1].isDigit()) -> {
                var j = i
                while (j < f.length && (f[j].isDigit() || f[j] == ',' || f[j] == '.')) j++
                if (j < f.length && (f[j] == 'e' || f[j] == 'E') && j + 1 < f.length &&
                    (f[j + 1].isDigit() || ((f[j + 1] == '+' || f[j + 1] == '-') && j + 2 < f.length && f[j + 2].isDigit()))) {
                    j += 2; while (j < f.length && f[j].isDigit()) j++
                }
                out += Jeton(T.SAYI, f.substring(i, j), i, j); i = j
            }
            c == '"' -> {
                var j = i + 1; while (j < f.length && f[j] != '"') j++
                if (j >= f.length) throw FormulHatasi("#SÖZDİZİMİ!")
                out += Jeton(T.YAZI, f.substring(i + 1, j), i, j + 1); i = j + 1
            }
            c.isLetter() || c == '$' || c == '_' -> {
                var j = i
                while (j < f.length && (f[j].isLetterOrDigit() || f[j] == '$' || f[j] == '_')) j++
                out += Jeton(T.AD, f.substring(i, j), i, j); i = j
            }
            c == '(' -> { out += Jeton(T.AC, "(", i, i + 1); i++ }
            c == ')' -> { out += Jeton(T.KAPA, ")", i, i + 1); i++ }
            c == ';' -> { out += Jeton(T.AYRAC, ";", i, i + 1); i++ }
            c == ':' -> { out += Jeton(T.IKINOKTA, ":", i, i + 1); i++ }
            c == '<' || c == '>' -> {
                val iki = i + 1 < f.length && (f[i + 1] == '=' || (c == '<' && f[i + 1] == '>'))
                val m = if (iki) f.substring(i, i + 2) else c.toString()
                out += Jeton(T.ISLEM, m, i, i + m.length); i += m.length
            }
            c in "+-*/^=" -> { out += Jeton(T.ISLEM, c.toString(), i, i + 1); i++ }
            else -> throw FormulHatasi(if (f.startsWith("#BAŞV!", i)) "#BAŞV!" else "#SÖZDİZİMİ!")
        }
    }
    return out
}

private sealed interface Dugum
private class Say(val v: Double) : Dugum
private class Yazi(val s: String) : Dugum
private class Hucre(val a: Adres) : Dugum
private class Aralik(val liste: List<Adres>) : Dugum
private class Islem(val op: String, val l: Dugum, val r: Dugum) : Dugum
private class Eksi(val x: Dugum) : Dugum
private class Cagri(val ad: String, val arg: List<Dugum>) : Dugum

private class Ayristirici(private val j: List<Jeton>) {
    private var p = 0
    private fun bak() = j.getOrNull(p)
    private fun islemMi(vararg o: String) = bak()?.let { it.tur == T.ISLEM && it.metin in o } == true

    fun coz(): Dugum {
        val d = karsilastir()
        if (p != j.size) throw FormulHatasi("#SÖZDİZİMİ!")
        return d
    }

    private fun karsilastir(): Dugum {
        var s = topla()
        while (islemMi("=", "<>", "<", ">", "<=", ">=")) { val o = j[p++].metin; s = Islem(o, s, topla()) }
        return s
    }
    private fun topla(): Dugum {
        var s = carp()
        while (islemMi("+", "-")) { val o = j[p++].metin; s = Islem(o, s, carp()) }
        return s
    }
    private fun carp(): Dugum {
        var s = tekli()
        while (islemMi("*", "/")) { val o = j[p++].metin; s = Islem(o, s, tekli()) }
        return s
    }
    // Matematikteki gibi: −2^2 = −4
    private fun tekli(): Dugum {
        if (islemMi("-")) { p++; return Eksi(tekli()) }
        if (islemMi("+")) { p++; return tekli() }
        return kuvvet()
    }
    private fun kuvvet(): Dugum {
        val t = temel()
        if (islemMi("^")) { p++; return Islem("^", t, tekli()) }
        return t
    }
    private fun temel(): Dugum {
        val t = bak() ?: throw FormulHatasi("#SÖZDİZİMİ!")
        when (t.tur) {
            T.SAYI -> { p++; return Say(sayiMi(t.metin) ?: throw FormulHatasi("#SÖZDİZİMİ!")) }
            T.YAZI -> { p++; return Yazi(t.metin) }
            T.AC -> {
                p++; val d = karsilastir()
                if (bak()?.tur != T.KAPA) throw FormulHatasi("#SÖZDİZİMİ!")
                p++; return d
            }
            T.AD -> {
                p++
                if (bak()?.tur == T.AC) {
                    p++; val arg = ArrayList<Dugum>()
                    if (bak()?.tur == T.KAPA) { p++ } else {
                        while (true) {
                            arg += karsilastir()
                            val s = bak() ?: throw FormulHatasi("#SÖZDİZİMİ!")
                            p++
                            if (s.tur == T.KAPA) break
                            if (s.tur != T.AYRAC) throw FormulHatasi("#SÖZDİZİMİ!")
                        }
                    }
                    return Cagri(ad = adSadelestir(t.metin), arg = arg)
                }
                val a = Adres.coz(t.metin) ?: throw FormulHatasi("#AD?")
                if (bak()?.tur == T.IKINOKTA) {
                    p++
                    val u = bak(); if (u?.tur != T.AD) throw FormulHatasi("#SÖZDİZİMİ!")
                    p++
                    val b = Adres.coz(u.metin) ?: throw FormulHatasi("#AD?")
                    return Aralik(Adres.aralik("$a:$b")!!)
                }
                return Hucre(a)
            }
            else -> throw FormulHatasi("#SÖZDİZİMİ!")
        }
    }
}

/** İşlev adını büyük harfe çevirip Türkçe harfleri sadeleştirir: KAREKÖK → KAREKOK. */
internal fun adSadelestir(ad: String): String =
    ad.uppercase(Locale.forLanguageTag("tr"))
        .replace('İ', 'I').replace('Ö', 'O').replace('Ü', 'U').replace('Ş', 'S').replace('Ç', 'C').replace('Ğ', 'G')

private val ESLEME = mapOf(
    "SUM" to "TOPLA", "AVERAGE" to "ORTALAMA", "MAX" to "MAK", "COUNT" to "ADET", "SQRT" to "KAREKOK", "ABS" to "MUTLAK",
    "ROUND" to "YUVARLA", "IF" to "EGER", "POWER" to "KUVVET", "MEDIAN" to "MEDYAN", "SLOPE" to "EGIM", "INTERCEPT" to "KESIM",
    "PRODUCT" to "CARPIM",
)

// ---------------------------------------------------------------- hesaplama

/**
 * Bir tablonun değerlerini hesaplar. [ham] bir hücrenin yazılı metnini verir. Sonuçlar bellekte tutulur;
 * döngüsel başvuru [Sonuc.Hata]("#DÖNGÜ!") olur.
 */
class Hesap(private val ham: (Adres) -> String) {
    private val bellek = HashMap<Adres, Sonuc>()
    private val islemde = HashSet<Adres>()

    fun deger(a: Adres): Sonuc {
        bellek[a]?.let { return it }
        if (!islemde.add(a)) return Sonuc.Hata("#DÖNGÜ!")
        val s = try { hesapla(ham(a).trim()) } finally { islemde.remove(a) }
        // döngüye girmiş zincirlerin ara sonuçlarını bellekte tutma
        if (!(s is Sonuc.Hata && s.kod == "#DÖNGÜ!" && islemde.isNotEmpty())) bellek[a] = s
        return s
    }

    /** Formül ya da sayı/metin; hücre dışı deneme için de kullanılır. */
    fun hesapla(metin: String): Sonuc {
        if (metin.isEmpty()) return Sonuc.Bos
        if (!metin.startsWith("=")) return sayiMi(metin)?.let { Sonuc.Sayi(it) } ?: Sonuc.Metin(metin)
        val f = metin.substring(1)
        return try {
            val agac = Ayristirici(jetonla(f)).coz()
            deg(agac)
        } catch (e: FormulHatasi) { Sonuc.Hata(e.kod) }
    }

    private fun sayiYap(s: Sonuc): Double = when (s) {
        is Sonuc.Sayi -> s.v
        Sonuc.Bos -> 0.0
        is Sonuc.Metin -> sayiMi(s.s) ?: throw FormulHatasi("#DEĞER!")
        is Sonuc.Hata -> throw FormulHatasi(s.kod)
    }

    private fun sayiyaCevir(v: Double): Sonuc.Sayi {
        if (!v.isFinite()) throw FormulHatasi("#SAYI!")
        return Sonuc.Sayi(v)
    }

    private fun deg(d: Dugum): Sonuc = when (d) {
        is Say -> Sonuc.Sayi(d.v)
        is Yazi -> Sonuc.Metin(d.s)
        is Hucre -> deger(d.a)
        is Aralik -> throw FormulHatasi("#DEĞER!")
        is Eksi -> Sonuc.Sayi(-sayiYap(deg(d.x)))
        is Islem -> islem(d)
        is Cagri -> cagri(d)
    }

    private fun islem(d: Islem): Sonuc {
        val sol = deg(d.l); val sag = deg(d.r)
        if (d.op in listOf("=", "<>", "<", ">", "<=", ">=")) {
            if (sol is Sonuc.Hata) throw FormulHatasi(sol.kod)
            if (sag is Sonuc.Hata) throw FormulHatasi(sag.kod)
            val metinMi = sol is Sonuc.Metin && sayiMi(sol.s) == null || sag is Sonuc.Metin && sayiMi(sag.s) == null
            val c = if (metinMi) sol.goster().compareTo(sag.goster()) else sayiYap(sol).compareTo(sayiYap(sag))
            val dogru = when (d.op) { "=" -> c == 0; "<>" -> c != 0; "<" -> c < 0; ">" -> c > 0; "<=" -> c <= 0; else -> c >= 0 }
            return Sonuc.Sayi(if (dogru) 1.0 else 0.0)
        }
        val a = sayiYap(sol); val b = sayiYap(sag)
        return sayiyaCevir(when (d.op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> { if (b == 0.0) throw FormulHatasi("#BÖL/0!"); a / b }
            else -> { if (a == 0.0 && b < 0) throw FormulHatasi("#BÖL/0!"); a.pow(b) }
        })
    }

    /** Bir bağımsız değişkenden sayıları toplar: aralıkta yalnız sayılar alınır, doğrudan verilen metin sayıya çevrilir. */
    private fun sayilar(arg: List<Dugum>): List<Double> {
        val out = ArrayList<Double>()
        for (g in arg) {
            if (g is Aralik) {
                for (a in g.liste) when (val s = deger(a)) {
                    is Sonuc.Sayi -> out += s.v
                    is Sonuc.Hata -> throw FormulHatasi(s.kod)
                    else -> {}
                }
            } else out += sayiYap(deg(g))
        }
        return out
    }

    private fun cift(arg: List<Dugum>): Pair<List<Double>, List<Double>> {
        val y = arg.getOrNull(0) as? Aralik; val x = arg.getOrNull(1) as? Aralik
        if (arg.size != 2 || y == null || x == null || y.liste.size != x.liste.size) throw FormulHatasi("#DEĞER!")
        val ys = ArrayList<Double>(); val xs = ArrayList<Double>()
        for ((ay, ax) in y.liste.zip(x.liste)) {
            val sy = deger(ay); val sx = deger(ax)
            if (sy is Sonuc.Hata) throw FormulHatasi(sy.kod)
            if (sx is Sonuc.Hata) throw FormulHatasi(sx.kod)
            if (sy is Sonuc.Sayi && sx is Sonuc.Sayi) { ys += sy.v; xs += sx.v }
        }
        if (xs.size < 2) throw FormulHatasi("#BÖL/0!")
        return ys to xs
    }

    private fun tek(arg: List<Dugum>): Double {
        if (arg.size != 1) throw FormulHatasi("#DEĞER!")
        return sayiYap(deg(arg[0]))
    }

    private fun cagri(c: Cagri): Sonuc {
        val ad = ESLEME[c.ad] ?: c.ad
        return when (ad) {
            "TOPLA" -> sayiyaCevir(sayilar(c.arg).sum())
            "CARPIM" -> sayiyaCevir(sayilar(c.arg).fold(1.0) { a, b -> a * b })
            "ORTALAMA" -> { val s = sayilar(c.arg); if (s.isEmpty()) throw FormulHatasi("#BÖL/0!"); sayiyaCevir(s.sum() / s.size) }
            "MAK" -> { val s = sayilar(c.arg); if (s.isEmpty()) Sonuc.Sayi(0.0) else Sonuc.Sayi(s.max()) }
            "MIN" -> { val s = sayilar(c.arg); if (s.isEmpty()) Sonuc.Sayi(0.0) else Sonuc.Sayi(s.min()) }
            "ADET" -> Sonuc.Sayi(sayilar(c.arg).size.toDouble())
            "MEDYAN" -> {
                val s = sayilar(c.arg).sorted(); if (s.isEmpty()) throw FormulHatasi("#SAYI!")
                Sonuc.Sayi(if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2)
            }
            "KAREKOK" -> { val x = tek(c.arg); if (x < 0) throw FormulHatasi("#SAYI!"); Sonuc.Sayi(sqrt(x)) }
            "MUTLAK" -> Sonuc.Sayi(abs(tek(c.arg)))
            "YUVARLA" -> {
                if (c.arg.size != 2) throw FormulHatasi("#DEĞER!")
                val x = sayiYap(deg(c.arg[0])); val n = sayiYap(deg(c.arg[1])).toInt()
                sayiyaCevir(BigDecimal(x).setScale(n, java.math.RoundingMode.HALF_UP).toDouble())
            }
            "KUVVET" -> {
                if (c.arg.size != 2) throw FormulHatasi("#DEĞER!")
                sayiyaCevir(sayiYap(deg(c.arg[0])).pow(sayiYap(deg(c.arg[1]))))
            }
            "MOD" -> {
                if (c.arg.size != 2) throw FormulHatasi("#DEĞER!")
                val x = sayiYap(deg(c.arg[0])); val b = sayiYap(deg(c.arg[1]))
                if (b == 0.0) throw FormulHatasi("#BÖL/0!")
                sayiyaCevir(x - b * floor(x / b))
            }
            "EGER" -> {
                if (c.arg.size !in 2..3) throw FormulHatasi("#DEĞER!")
                val kosul = sayiYap(deg(c.arg[0])) != 0.0
                if (kosul) deg(c.arg[1]) else if (c.arg.size == 3) deg(c.arg[2]) else Sonuc.Sayi(0.0)
            }
            "EGIM" -> {
                val (y, x) = cift(c.arg); val mx = x.average(); val my = y.average()
                val pay = x.indices.sumOf { (x[it] - mx) * (y[it] - my) }; val payda = x.sumOf { (it - mx) * (it - mx) }
                if (payda == 0.0) throw FormulHatasi("#BÖL/0!")
                sayiyaCevir(pay / payda)
            }
            "KESIM" -> {
                val (y, x) = cift(c.arg); val mx = x.average(); val my = y.average()
                val pay = x.indices.sumOf { (x[it] - mx) * (y[it] - my) }; val payda = x.sumOf { (it - mx) * (it - mx) }
                if (payda == 0.0) throw FormulHatasi("#BÖL/0!")
                sayiyaCevir(my - pay / payda * mx)
            }
            else -> throw FormulHatasi("#AD?")
        }
    }
}

// ---------------------------------------------------------------- kopyalama

private val BASVURU = Regex("^(\\$?)([A-Za-z])(\\$?)([0-9]+)$")

/**
 * Formülü [dSatir] satır ve [dSutun] sütun kaydırır (aşağı/sağa doldurma). $ ile sabitlenmiş sütun ya da satır
 * yerinde kalır. Tablo dışına çıkan başvuru #BAŞV! olur. Formül değilse aynen döner.
 */
fun formulKaydir(metin: String, dSatir: Int, dSutun: Int): String {
    if (!metin.startsWith("=")) return metin
    val f = metin.substring(1)
    val jetonlar = try { jetonla(f) } catch (e: FormulHatasi) { return metin }
    val sb = StringBuilder("="); var son = 0
    for (j in jetonlar) {
        if (j.tur != T.AD) continue
        val m = BASVURU.matchEntire(j.metin) ?: continue
        val sutunMutlak = m.groupValues[1] == "$"; val satirMutlak = m.groupValues[3] == "$"
        val sutun = m.groupValues[2].uppercase()[0] - 'A' + if (sutunMutlak) 0 else dSutun
        val satir = (m.groupValues[4].toIntOrNull() ?: 1) - 1 + if (satirMutlak) 0 else dSatir
        sb.append(f, son, j.bas)
        if (sutun in 0 until SUTUN_SAYISI && satir in 0 until SATIR_SAYISI)
            sb.append(if (sutunMutlak) "$" else "").append(Adres.sutunAdi(sutun)).append(if (satirMutlak) "$" else "").append(satir + 1)
        else sb.append("#BAŞV!")
        son = j.son
    }
    sb.append(f, son, f.length)
    return sb.toString()
}
