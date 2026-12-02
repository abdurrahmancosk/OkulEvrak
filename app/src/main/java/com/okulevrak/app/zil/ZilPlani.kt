package com.okulevrak.app.zil

import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.domain.OkulTakvimi
import java.time.LocalDate
import java.time.LocalDateTime

data class ZilZamani(val an: LocalDateTime, val dersNo: Int, val baslangic: Boolean) {
    val aciklama: String get() = if (baslangic) "$dersNo. ders başlıyor" else "$dersNo. ders bitti"
}

/** Bir günün zil zamanları: ders saatlerinin başlangıç ve bitişleri; hafta sonu ve tatillerde zil yok. */
object ZilPlani {
    /** [derslerim]: öğretmenin o gün dersi olan ders saati numaraları ([ZilKapsami.DERSLERIM] için). */
    fun zamanlar(
        tarih: LocalDate,
        yil: EgitimYili?,
        saatler: List<DersSaati>,
        tatiller: List<Tatil>,
        derslerim: Set<Int>,
        ayar: ZilAyarlari,
    ): List<ZilZamani> {
        if (!ayar.acik || yil == null) return emptyList()
        if (tarih.isBefore(yil.baslangic) || tarih.isAfter(yil.bitis)) return emptyList()
        if (OkulTakvimi.haftaSonuMu(tarih) || OkulTakvimi.tamGunTatil(tatiller, tarih) != null) return emptyList()
        val sonuc = mutableListOf<ZilZamani>()
        for (s in saatler.sortedBy { it.no }) {
            if (OkulTakvimi.dersTatilde(tatiller, tarih, s.no) != null) continue
            if (ayar.kapsam == ZilKapsami.DERSLERIM && s.no !in derslerim) continue
            if (ayar.baslangic) sonuc += ZilZamani(tarih.atTime(s.baslangic), s.no, true)
            if (ayar.bitis) sonuc += ZilZamani(tarih.atTime(s.bitis), s.no, false)
        }
        // Teneffüssüz ardışık derslerde bitiş ve başlangıç aynı ana düşer: tek zil
        return sonuc.sortedBy { it.an }.distinctBy { it.an }
    }
}
