package com.okulevrak.app.domain

import com.okulevrak.app.data.db.OdevDao
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Odev
import com.okulevrak.app.data.model.OdevAtamasi
import com.okulevrak.app.data.model.OdevTuru
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Dönem notları ekranından proje notu girilirken öğrencinin bağlı olacağı proje ödevini bulur ya da oluşturur.
 * Proje değerlendirmesi bir proje ödevine bağlıdır; ödev yoksa kullanıcı önce "ödev ver" demek zorunda kalmasın diye
 * dönemde tek bir proje ödevi açılır (yalnızca bu öğrenciye atanır). Dönemde proje ödevi varsa o kullanılır.
 */
object ProjeOdevi {
    /** Öğrencinin projesinin bağlı olduğu ödevin kimliği. */
    suspend fun hazirla(dao: OdevDao, yil: EgitimYili, sinifId: Long, donem: Int, ogrenciId: Long, bugun: LocalDate): Long {
        val aralik = DonemHesabi.donemAraligi(yil, donem)
        val projeler = dao.odevler(yil.id, sinifId).first().filter { it.tur == OdevTuru.PROJE && it.teslim in aralik }
        val atamalar = projeler.associate { it.id to dao.atamalar(it.id).first() }
        // Önce öğrenciye atanmış proje, sonra bütün sınıfa verilmiş (ataması olmayan) proje.
        projeler.firstOrNull { p -> atamalar.getValue(p.id).any { it.ogrenciId == ogrenciId } }?.let { return it.id }
        projeler.firstOrNull { p -> atamalar.getValue(p.id).isEmpty() }?.let { return it.id }
        projeler.firstOrNull()?.let {
            dao.atamalariKaydet(listOf(OdevAtamasi(it.id, ogrenciId)))
            return it.id
        }
        val teslim = (if (donem == 2) LocalDate.of(yil.bitis.year, 4, 15) else aralik.endInclusive)
            .coerceIn(aralik.start, aralik.endInclusive)
        val verilis = bugun.coerceIn(aralik.start, teslim)
        val id = dao.odevKaydet(Odev(yilId = yil.id, sinifId = sinifId, icerik = "Proje ödevi", verilis = verilis, teslim = teslim, tur = OdevTuru.PROJE))
        dao.atamalariKaydet(listOf(OdevAtamasi(id, ogrenciId)))
        return id
    }
}
