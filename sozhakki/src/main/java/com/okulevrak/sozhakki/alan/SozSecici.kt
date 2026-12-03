package com.okulevrak.sozhakki.alan

import kotlin.random.Random

/**
 * Parmak kaldıranlar arasından söz verilecek öğrenciyi seçer.
 *
 * Kural: parmak kaldıranların en az söz almışının sayısı m ise yalnızca sayısı m ya da m+1 olanlar adaydır; böylece seçilen
 * öğrenci söz aldıktan sonra da parmak kaldıranlar arasındaki fark [FARK]'ı (2) aşmaz. Adaylardan biri rastgele seçilir,
 * sıra tahmin edilemez. Az önce söz alan öğrenci, başka aday varken üst üste seçilmez.
 */
object SozSecici {
    const val FARK = 2

    /** [sayilar]: öğrenci → söz sayısı (yalnızca parmak kaldıranlar; atlananlar ve derste olmayanlar çıkarılmış). */
    fun adaylar(sayilar: Map<Long, Int>, sonSozAlan: Long?): List<Long> {
        if (sayilar.isEmpty()) return emptyList()
        val m = sayilar.values.min()
        val a = sayilar.filter { it.value <= m + FARK - 1 }.keys.toList()
        // Az önce söz alan öğrenci, fark sınırı içinde başka aday varken seçilmez
        return a.filter { it != sonSozAlan }.ifEmpty { a }
    }

    fun sec(sayilar: Map<Long, Int>, sonSozAlan: Long?, rastgele: Random = Random.Default): Long? =
        adaylar(sayilar, sonSozAlan).takeIf { it.isNotEmpty() }?.random(rastgele)

    /**
     * Doğrudan söz verilecek öğrencinin, karşılaştırılan öğrencilerin en az söz alanından kaç söz önde olduğu.
     * Söz aldıktan sonraki fark [FARK]'ı aşacaksa (öndelik ≥ 2) kullanıcı uyarılır.
     */
    fun onde(sayi: Int, digerleri: Collection<Int>): Int = if (digerleri.isEmpty()) 0 else sayi - digerleri.min()

    fun uyarilmali(sayi: Int, digerleri: Collection<Int>): Boolean = onde(sayi, digerleri) + 1 > FARK
}

/** Dersin başı ve sonu: ders programı olmadığı için sınıf açılınca başlar; bitirilince, gün değişince ya da 1 saat boş kalınca biter. */
object DersKurali {
    const val BOSLUK_MS = 60 * 60 * 1000L

    fun suruyor(baslangic: Long, sonIslem: Long, bitti: Boolean, simdi: Long, zaman: java.time.ZoneId = java.time.ZoneId.systemDefault()): Boolean {
        if (bitti) return false
        if (simdi - sonIslem > BOSLUK_MS) return false
        val gun = { t: Long -> java.time.Instant.ofEpochMilli(t).atZone(zaman).toLocalDate() }
        return gun(baslangic) == gun(simdi)
    }
}
