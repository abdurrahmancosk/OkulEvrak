package com.okulevrak.app.domain

import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.KitapDurumu
import com.okulevrak.app.data.model.TahtaSonucu
import java.time.LocalDate

/**
 * Dönem notlarının hesabı: 1. dönem yıl başından Ocak sonuna, 2. dönem Şubat'tan yıl sonuna
 * (kitap ve dönem sınırları için KulupBelgeleri ile aynı ayrım).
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

    /** Tahta ve soru çözme oranı (özgün soru sayısı ayrıca verilir). Atla ve "derste yok" sayılmaz. */
    fun tahtaOrani(sonuclar: List<TahtaSonucu>, ozgunSayisi: Int = 0): Double? =
        OnBesOlcek.tahtaOrani(sonuclar.mapNotNull { it.puan }, ozgunSayisi)
}
