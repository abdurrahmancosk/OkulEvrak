package com.okulevrak.app.domain

import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.data.model.YilHucresi
import com.okulevrak.app.util.DersSaatiUretici
import java.time.LocalDate

/** 2026-2027 takvimi ve dört program sürümüyle test verisi. */
object TestVerisi {
    val yil = EgitimYili(id = 1, ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 14), bitis = LocalDate.of(2027, 6, 25))

    val tatiller = listOf(
        Tatil(1, 1, "Cumhuriyet Bayramı arifesi", LocalDate.of(2026, 10, 28), LocalDate.of(2026, 10, 28), ilkDersNo = 6),
        Tatil(2, 1, "Cumhuriyet Bayramı", LocalDate.of(2026, 10, 29), LocalDate.of(2026, 10, 29)),
        Tatil(3, 1, "1. dönem ara tatili", LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20)),
        Tatil(4, 1, "Yılbaşı", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1)),
        Tatil(5, 1, "Yarıyıl tatili", LocalDate.of(2027, 1, 25), LocalDate.of(2027, 2, 5)),
        Tatil(6, 1, "2. dönem ara tatili", LocalDate.of(2027, 3, 8), LocalDate.of(2027, 3, 12)),
        Tatil(7, 1, "Ulusal Egemenlik ve Çocuk Bayramı", LocalDate.of(2027, 4, 23), LocalDate.of(2027, 4, 23)),
        Tatil(8, 1, "Kurban Bayramı", LocalDate.of(2027, 5, 17), LocalDate.of(2027, 5, 19)),
    )

    val saatler = DersSaatiUretici.varsayilan().map { DersSaati(1, it.no, it.baslangic, it.bitis) }

    private fun sd(id: Long, sinif: String, seviye: Seviye, kod: String, ad: String, muf: Mufredat, saat: Int) =
        SinifDersAyrinti(id, 1, id, sinif, seviye, id, kod, ad, muf, null, saat, null)

    val c9 = sd(1, "9-C", Seviye.S9, "MAT", "Matematik", Mufredat.MAARIF, 6)
    val b12 = sd(2, "12-B", Seviye.S12, "MAT", "Matematik", Mufredat.ESKI, 6)
    val hzA = sd(3, "HZ-A", Seviye.HZ, "MATHZ", "Matematik (Hazırlık)", Mufredat.MAARIF, 3)
    val hzB = sd(4, "HZ-B", Seviye.HZ, "MATHZ", "Matematik (Hazırlık)", Mufredat.MAARIF, 3)
    val hzC = sd(5, "HZ-C", Seviye.HZ, "MATHZ", "Matematik (Hazırlık)", Mufredat.MAARIF, 3)
    val a11 = sd(6, "11-A", Seviye.S11, "SMU", "Matematik Uygulamaları I", Mufredat.MAARIF, 1)
    val b12u = sd(7, "12-B", Seviye.S12, "MTU", "Matematik Uygulamaları II", Mufredat.ESKI, 2)
    val sinifDersler = listOf(c9, b12, hzA, hzB, hzC, a11, b12u)

    val surumler = listOf(
        ProgramSurumu(1, 1, "121-2", LocalDate.of(2026, 9, 14), tahmini = true),
        ProgramSurumu(2, 1, "121-2", LocalDate.of(2026, 9, 28)),
        ProgramSurumu(3, 1, "121-3", LocalDate.of(2026, 10, 12)),
        ProgramSurumu(4, 1, "121-4", LocalDate.of(2026, 11, 23)),
    )

    private fun gun(surum: Long, gun: Int, vararg dersler: SinifDersAyrinti?) =
        dersler.mapIndexedNotNull { i, d -> d?.let { YilHucresi(surum, gun, i + 1, it.id) } }

    private fun p121_2(s: Long) =
        gun(s, 1, c9, c9, null, null, a11, b12, b12, hzC) +
        gun(s, 3, null, hzC, hzC, c9, c9, null, b12, b12) +
        gun(s, 4, null, null, hzB, hzB, b12u, b12u, hzA, hzA) +
        gun(s, 5, null, null, b12, b12, hzA, hzB, c9, c9)

    val hucreler: List<YilHucresi> = p121_2(1) + p121_2(2) +
        gun(3, 1, c9, c9, null, null, a11, b12, b12, hzC) +
        gun(3, 3, null, null, hzA, hzA, hzB, hzB, b12, b12) +
        gun(3, 4, null, null, c9, c9, b12u, b12u, hzC, hzC) +
        gun(3, 5, null, null, b12, b12, hzA, hzB, c9, c9) +
        gun(4, 1, c9, c9, null, null, b12, b12, null, hzC) +
        gun(4, 3, null, a11, hzA, hzA, hzB, hzB, b12, b12) +
        gun(4, 4, null, null, b12u, b12u, c9, c9, hzC, hzC) +
        gun(4, 5, null, null, hzB, c9, c9, hzA, b12, b12)

    fun gunProgrami(tarih: LocalDate) =
        GunProgramiHesap.hesapla(tarih, yil, saatler, surumler, tatiller, sinifDersler, hucreler)
}
