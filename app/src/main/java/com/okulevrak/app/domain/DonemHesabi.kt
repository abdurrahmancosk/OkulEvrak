package com.okulevrak.app.domain

import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.KitapDurumu
import com.okulevrak.app.data.model.TahtaSonucu
import java.time.LocalDate

/**
 * Dönem notlarının hesabı: 1. dönem yıl başından Ocak sonuna, 2. dönem Şubat'tan yıl sonuna
 * (kitap ve dönem sınırları için KulupBelgeleri ile aynı ayrım).
 * Kontrol listesi kayıtları [OnBesOlcek] düzeylerine çevrilir; veri olmayan ölçütler toplama göre dağılır.
 */
object DonemHesabi {

    fun donemAraligi(yil: EgitimYili, donem: Int): ClosedRange<LocalDate> {
        val subat = LocalDate.of(yil.bitis.year, 2, 1)
        return if (donem == 1) yil.baslangic..subat.minusDays(1) else subat..yil.bitis
    }

    /** Kitap getirme oranı: getirdi / (getirdi + getirmedi). Okulda yok sayılmaz. */
    fun kitapOrani(durumlar: List<KitapDurumu>): Double? {
        val sayilan = durumlar.filter { it != KitapDurumu.OKULDA_YOK }
        if (sayilan.isEmpty()) return null
        return sayilan.count { it == KitapDurumu.GETIRDI }.toDouble() / sayilan.size
    }

    /** Tahta oranı: alınan puanın, her kalkış için en fazla 3 puana oranı. Atla ve "derste yok" sayılmaz. */
    fun tahtaOrani(sonuclar: List<TahtaSonucu>): Double? = OnBesOlcek.tahtaOrani(sonuclar.mapNotNull { it.puan })

    /**
     * Dönem notu düzeyleri: [toplam] girilmişse ölçütler ona göre dağıtılır; girilmemişse
     * veri olmayan ölçütler Orta (3) sayılır ve puan bu şekilde oluşur.
     */
    fun hesapla(toplam: Int?, sabit: Map<Int, Int>): OnBesOlcek.Dagitim {
        if (toplam != null) return OnBesOlcek.dagit(toplam, sabit)
        val duzeyler = List(OnBesOlcek.OLCUT_SAYISI) { i -> sabit[i]?.coerceIn(1, 5) ?: 3 }
        return OnBesOlcek.Dagitim(duzeyler, true)
    }
}
