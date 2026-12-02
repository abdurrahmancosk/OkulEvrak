package com.okulevrak.app

import com.okulevrak.app.util.DersSaatiUretici
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class DersSaatiUreticiTest {

    @Test
    fun varsayilanOkulSaatleri() {
        val beklenen = listOf(
            "08:20" to "09:00", "09:10" to "09:50", "10:00" to "10:40", "10:50" to "11:30",
            "11:40" to "12:20", "13:10" to "13:50", "14:00" to "14:40", "14:50" to "15:30",
        )
        val gercek = DersSaatiUretici.varsayilan().map { it.baslangic.toString() to it.bitis.toString() }
        assertEquals(beklenen, gercek)
    }

    @Test
    fun ogleArasiYoksaKesintisizDevamEder() {
        val s = DersSaatiUretici.uret(
            ilkDers = LocalTime.of(9, 0), dersDk = 40, teneffusDk = 10,
            ogleArasiSonrasi = 99, ogleSonrasiBaslangic = LocalTime.NOON, dersSayisi = 3,
        )
        assertEquals(LocalTime.of(10, 40), s[2].baslangic)
    }
}
