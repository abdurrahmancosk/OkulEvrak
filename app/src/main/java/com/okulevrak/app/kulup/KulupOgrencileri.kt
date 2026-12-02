package com.okulevrak.app.kulup

import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.KulupOgrencisi
import com.okulevrak.app.data.paket.KurulumPaketi
import kotlinx.coroutines.flow.first

object KulupOgrencileri {
    /** Kulüpte olmayan öğrencileri ekler (okul no ya da ad soyad aynıysa atlar); eklenen sayısını döner. */
    suspend fun ekle(db: OkulEvrakDatabase, kulupId: Long, ogrenciler: List<KurulumPaketi.OgrenciBilgisi>): Int {
        val mevcut = db.kulupDao().ogrenciler(kulupId).first()
        val yeni = ogrenciler.filter { b -> mevcut.none { o -> (b.okulNo.isNotEmpty() && o.okulNo == b.okulNo) || o.adSoyad == b.adSoyad } }
        if (yeni.isNotEmpty()) {
            db.kulupDao().ogrencileriEkle(yeni.map {
                KulupOgrencisi(kulupId = kulupId, okulNo = it.okulNo, adSoyad = it.adSoyad, sinif = OgrenciListesi.sinifDuzelt(it.sinif), gorev = KulupBelgeleri.gorevDuzelt(it.gorev))
            })
        }
        return yeni.size
    }
}
