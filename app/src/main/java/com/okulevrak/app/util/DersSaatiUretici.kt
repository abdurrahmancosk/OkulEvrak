package com.okulevrak.app.util

import java.time.LocalTime

/** Ders saatlerini kurala göre üretir; kullanıcı sonra tek tek düzenleyebilir. */
object DersSaatiUretici {

    data class Aralik(val no: Int, val baslangic: LocalTime, val bitis: LocalTime)

    /**
     * @param ilkDers ilk dersin başlangıcı
     * @param dersDk ders süresi (dk)
     * @param teneffusDk teneffüs süresi (dk)
     * @param ogleArasiSonrasi öğle arasından önceki son dersin numarası
     * @param ogleSonrasiBaslangic öğle arasından sonraki ilk dersin başlangıcı
     * @param dersSayisi günlük toplam ders sayısı
     */
    fun uret(
        ilkDers: LocalTime,
        dersDk: Long,
        teneffusDk: Long,
        ogleArasiSonrasi: Int,
        ogleSonrasiBaslangic: LocalTime,
        dersSayisi: Int,
    ): List<Aralik> {
        require(dersSayisi > 0) { "Ders sayısı pozitif olmalı" }
        val sonuc = ArrayList<Aralik>(dersSayisi)
        var bas = ilkDers
        for (no in 1..dersSayisi) {
            if (no == ogleArasiSonrasi + 1) bas = ogleSonrasiBaslangic
            val bit = bas.plusMinutes(dersDk)
            sonuc += Aralik(no, bas, bit)
            bas = bit.plusMinutes(teneffusDk)
        }
        return sonuc
    }

    /** Okulun varsayılanı: 08:20, 40 dk ders, 10 dk teneffüs, 5. dersten sonra öğle, 6. ders 13:10, 8 ders. */
    fun varsayilan(): List<Aralik> = uret(
        ilkDers = LocalTime.of(8, 20),
        dersDk = 40,
        teneffusDk = 10,
        ogleArasiSonrasi = 5,
        ogleSonrasiBaslangic = LocalTime.of(13, 10),
        dersSayisi = 8,
    )
}
