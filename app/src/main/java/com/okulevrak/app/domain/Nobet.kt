package com.okulevrak.app.domain

import com.okulevrak.app.data.model.NobetDuzeni
import com.okulevrak.app.data.model.NobetIstisna
import com.okulevrak.app.data.model.Tatil
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Haftalık dönen nöbet yerini hesaplar. */
object Nobet {

    /**
     * Tarihteki nöbet yeri; nöbet yoksa null.
     * İstisna varsa o geçerlidir. Döngü takvim haftalarıyla ilerler ve başlangıç haftasından önceki
     * tarihler için hesaplanmaz.
     */
    fun yer(duzen: NobetDuzeni?, istisnalar: List<NobetIstisna>, tatiller: List<Tatil>, tarih: LocalDate): String? {
        istisnalar.firstOrNull { it.tarih == tarih }?.let { return it.yer }
        if (duzen == null || duzen.yerler.isEmpty()) return null
        if (tarih.dayOfWeek.value != duzen.gun) return null
        if (OkulTakvimi.tamGunTatil(tatiller, tarih) != null) return null
        val ilkHafta = OkulTakvimi.haftaBasi(duzen.baslangicTarihi)
        val buHafta = OkulTakvimi.haftaBasi(tarih)
        if (buHafta.isBefore(ilkHafta)) return null
        val fark = ChronoUnit.WEEKS.between(ilkHafta, buHafta)
        return duzen.yerler[Math.floorMod(fark + duzen.baslangicYerIndeksi, duzen.yerler.size.toLong()).toInt()]
    }
}
