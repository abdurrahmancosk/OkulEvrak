package com.okulevrak.app.domain

import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Tatil
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Tatil ve okul haftası hesapları. */
object OkulTakvimi {

    fun haftaBasi(tarih: LocalDate): LocalDate = tarih.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun haftaSonuMu(tarih: LocalDate): Boolean =
        tarih.dayOfWeek == DayOfWeek.SATURDAY || tarih.dayOfWeek == DayOfWeek.SUNDAY

    /** Tarihi kapsayan tatil (yarım gün tatiller dahil). */
    fun tatil(tatiller: List<Tatil>, tarih: LocalDate): Tatil? =
        tatiller.firstOrNull { !tarih.isBefore(it.baslangic) && !tarih.isAfter(it.bitis) }

    /** Belirli ders saati tatile denk geliyor mu? */
    fun dersTatilde(tatiller: List<Tatil>, tarih: LocalDate, dersNo: Int): Tatil? =
        tatiller.firstOrNull {
            !tarih.isBefore(it.baslangic) && !tarih.isAfter(it.bitis) && (it.ilkDersNo == null || dersNo >= it.ilkDersNo)
        }

    /** Günün tamamı tatil mi? */
    fun tamGunTatil(tatiller: List<Tatil>, tarih: LocalDate): Tatil? =
        tatiller.firstOrNull { !tarih.isBefore(it.baslangic) && !tarih.isAfter(it.bitis) && it.ilkDersNo == null }

    /** Haftanın beş iş gününün tamamı tatilse true (ara tatil, yarıyıl tatili). */
    fun haftaTamamenTatil(tatiller: List<Tatil>, herhangiGun: LocalDate): Boolean {
        val pzt = haftaBasi(herhangiGun)
        return (0L..4L).all { tamGunTatil(tatiller, pzt.plusDays(it)) != null }
    }

    /**
     * Okul haftası numarası (yıllık plandaki "N. Hafta").
     * Tamamı tatil olan haftalar sayılmaz; o haftalar ve ders yılı dışı için null döner.
     */
    fun okulHaftasi(yil: EgitimYili, tatiller: List<Tatil>, tarih: LocalDate): Int? {
        if (tarih.isBefore(yil.baslangic) || tarih.isAfter(yil.bitis)) return null
        if (haftaTamamenTatil(tatiller, tarih)) return null
        val ilkPzt = haftaBasi(yil.baslangic)
        val buPzt = haftaBasi(tarih)
        val haftaSayisi = ChronoUnit.WEEKS.between(ilkPzt, buPzt).toInt()
        val atlanan = (0 until haftaSayisi).count { haftaTamamenTatil(tatiller, ilkPzt.plusWeeks(it.toLong())) }
        return haftaSayisi - atlanan + 1
    }
}
