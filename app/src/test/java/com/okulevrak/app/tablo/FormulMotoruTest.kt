package com.okulevrak.app.tablo

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FormulMotoruTest {
    private fun hesapla(vararg h: Pair<String, String>, f: String): String {
        val t = Tablo("t", "t"); h.forEach { (a, m) -> t.yaz(Adres.coz(a)!!, m) }
        return Hesap { t.ham(it) }.hesapla(f).goster()
    }

    @Test fun dortIslem() {
        assertEquals("7", hesapla(f = "=1+2*3"))
        assertEquals("9", hesapla(f = "=(1+2)*3"))
        assertEquals("-4", hesapla(f = "=-2^2"))
        assertEquals("8", hesapla(f = "=2^3"))
        assertEquals("0,5", hesapla(f = "=1/2"))
        assertEquals("0,3", hesapla(f = "=0,1+0,2"))
        assertEquals("#BÖL/0!", hesapla(f = "=1/0"))
    }

    @Test fun hucreBasvurulari() {
        assertEquals("11", hesapla("A1" to "3", "B1" to "4,5", f = "=A1*2+B1+0,5"))
        assertEquals("#AD?", hesapla(f = "=Z99+1".replace("Z99", "FOO")))
        assertEquals("#DEĞER!", hesapla("A1" to "merhaba", f = "=A1+1"))
        assertEquals("1", hesapla(f = "=A1+1"))
    }

    @Test fun islevler() {
        val v = arrayOf("A1" to "1", "A2" to "2", "A3" to "3", "A4" to "10")
        assertEquals("16", hesapla(*v, f = "=TOPLA(A1:A4)"))
        assertEquals("4", hesapla(*v, f = "=ORTALAMA(A1:A4)"))
        assertEquals("10", hesapla(*v, f = "=MAK(A1:A4)"))
        assertEquals("1", hesapla(*v, f = "=MİN(A1:A4)"))
        assertEquals("4", hesapla(*v, f = "=ADET(A1:A4)"))
        assertEquals("2,5", hesapla(*v, f = "=MEDYAN(A1:A4)"))
        assertEquals("3", hesapla(f = "=KAREKÖK(9)"))
        assertEquals("5", hesapla(f = "=MUTLAK(-5)"))
        assertEquals("3,14", hesapla(f = "=YUVARLA(3,14159;2)"))
        assertEquals("1", hesapla(f = "=MOD(10;3)"))
        assertEquals("yüksek".length.toString().let { "10" }, hesapla(f = "=EĞER(3>2;10;20)"))
        assertEquals("20", hesapla(f = "=EĞER(3<2;10;20)"))
        assertEquals("6", hesapla(*v, f = "=TOPLA(A1:A3)"))
        assertEquals("#SAYI!", hesapla(f = "=KAREKÖK(-1)"))
    }

    @Test fun egimVeKesim() {
        val v = arrayOf("A1" to "1", "A2" to "2", "A3" to "3", "B1" to "5", "B2" to "7", "B3" to "9")
        assertEquals("2", hesapla(*v, f = "=EĞİM(B1:B3;A1:A3)"))
        assertEquals("3", hesapla(*v, f = "=KESİM(B1:B3;A1:A3)"))
    }

    @Test fun dongu() {
        val t = Tablo("t", "t"); t.yaz(Adres.coz("A1")!!, "=B1+1"); t.yaz(Adres.coz("B1")!!, "=A1+1")
        assertEquals("#DÖNGÜ!", Hesap { t.ham(it) }.deger(Adres.coz("A1")!!).goster())
    }

    @Test fun kaydirma() {
        assertEquals("=A6+\$B\$1", formulKaydir("=A5+\$B\$1", 1, 0))
        assertEquals("=C5*2", formulKaydir("=B5*2", 0, 1))
        assertEquals("=TOPLA(A3:A5)", formulKaydir("=TOPLA(A1:A3)", 2, 0))
        assertEquals("=#BAŞV!+1", formulKaydir("=A1+1", -1, 0))
        assertEquals("12", formulKaydir("12", 3, 3))
    }

    @Test fun asagiDoldurVeSablon() {
        val t = Tablo.dogrusalSablon("s", "ş")
        val h = t.hesap()
        assertEquals("5", h.deger(Adres.coz("B5")!!).goster())     // 2*1+3
        assertEquals("23", h.deger(Adres.coz("B14")!!).goster())   // 2*10+3
        t.seriYaz(Adres.coz("D1")!!, 1.0, 0.5, 4)
        assertEquals("1", t.ham(Adres.coz("D1")!!)); assertEquals("2,5", t.ham(Adres.coz("D4")!!))
        t.yaz(Adres.coz("E1")!!, "=D1*2"); t.asagiDoldur(Adres.coz("E1")!!, 3)
        assertEquals("=D4*2", t.ham(Adres.coz("E4")!!))
    }

    @Test fun jsonGidisDonus() {
        val t = Tablo.dogrusalSablon("s", "Deneme")
        val k = Tablo.jsondan(t.json())
        assertEquals("Deneme", k.ad); assertEquals(t.hucreler, k.hucreler); assertEquals(t.grafik, k.grafik)
    }
}
