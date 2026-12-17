package com.okulevrak.app.domain

import com.okulevrak.app.data.model.Ayar

/**
 * Yazılı sınav notları: dönemde 2 yazılı, her biri 0–100. Not hesabına girmez (e-Okul'a olduğu gibi işlenir).
 * `Ayar` tablosunda tutulur (şema değişmez, yedeğe kendiliğinden girer): `yazili.<yilId>.<dönem>.<no>.<öğrenciId>`.
 */
object YaziliSinavlari {
    const val ADET = 2
    const val EN_COK = 100

    fun onek(yilId: Long, donem: Int) = "yazili.$yilId.$donem."
    fun anahtar(yilId: Long, donem: Int, no: Int, ogrenciId: Long) = "${onek(yilId, donem)}$no.$ogrenciId"

    /** Kayıtlardan (öğrenci kimliği, yazılı no) → puan. */
    fun coz(kayitlar: List<Ayar>): Map<Pair<Long, Int>, Int> = buildMap {
        for (k in kayitlar) {
            val p = k.anahtar.split('.')
            if (p.size != 5) continue
            val no = p[3].toIntOrNull() ?: continue
            val ogr = p[4].toLongOrNull() ?: continue
            val puan = k.deger.toIntOrNull() ?: continue
            put(ogr to no, puan.coerceIn(0, EN_COK))
        }
    }
}
