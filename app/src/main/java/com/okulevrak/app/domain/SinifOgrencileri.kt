package com.okulevrak.app.domain

import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.kulup.OgrenciListesi
import kotlinx.coroutines.flow.first

/** Kurulum paketindeki sınıf listelerini (sınıf adına göre) sınıflara ekler. */
object SinifOgrencileri {
    /** Sınıfta olmayan öğrencileri ekler (okul no ya da ad soyad aynıysa atlar); eklenen sayısını döner. */
    suspend fun ekle(db: OkulEvrakDatabase, liste: List<KurulumPaketi.OgrenciBilgisi>): Int {
        if (liste.isEmpty()) return 0
        val siniflar = db.sinifDao().tumu().first()
        val dagilim = OdevTakvimi.dagit(liste.map { OgrenciListesi.Ogrenci(it.okulNo, it.adSoyad, it.sinif) }, siniflar)
        var sayi = 0
        val dao = db.odevDao()
        for ((sinifId, ogrenciler) in dagilim) {
            val mevcut = dao.ogrencileriGetir(sinifId)
            val yeni = ogrenciler.filter { b -> mevcut.none { o -> (b.okulNo.isNotEmpty() && o.okulNo == b.okulNo) || o.adSoyad == b.adSoyad } }
                .distinctBy { it.okulNo.ifEmpty { it.adSoyad } }
            val bas = TahtaSecici.baslangic(mevcut, dao.sinifinTahtaKayitlari(sinifId))
            if (yeni.isNotEmpty()) dao.ogrencileriEkle(yeni.map { SinifOgrencisi(sinifId = sinifId, okulNo = it.okulNo, adSoyad = it.adSoyad, tahtaBaslangic = bas) })
            sayi += yeni.size
        }
        return sayi
    }

    /** Tek öğrenci ekler ya da günceller; yeni öğrencinin tahta başlangıç sayısı sınıfın en düşüğü olur. */
    suspend fun kaydet(db: OkulEvrakDatabase, o: SinifOgrencisi) {
        val dao = db.odevDao()
        val yeni = if (o.id == 0L) o.copy(tahtaBaslangic = TahtaSecici.baslangic(dao.ogrencileriGetir(o.sinifId), dao.sinifinTahtaKayitlari(o.sinifId))) else o
        dao.ogrenciKaydet(yeni)
    }
}
