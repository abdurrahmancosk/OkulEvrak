package com.okulevrak.app.domain

import com.okulevrak.app.data.db.OdevDao
import com.okulevrak.app.data.model.DavranisTuru
import com.okulevrak.app.data.model.DonemNotu
import com.okulevrak.app.data.model.DonemOlcegi
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.OdevTuru
import kotlinx.coroutines.flow.first

/**
 * Kontrol listelerinden dönem notlarını üretir ve saklar.
 *
 * 1. performans (performans ödevi ölçeği): ödev kontrolü, kitap kontrolü, tahtaya kalkma ve soru çözme.
 * 2. performans (ders içi ölçeği): geç gelme, dersin akışını bozma ve derste uyuma kayıtları.
 *
 * Her iki not da 20 ölçütlü ölçekle dağıtılır: veriden gelen ölçütler sabittir, kalanlar öğretmenin girdiği
 * toplama göre dağılır. Öğretmen toplam girmediyse veri dışı ölçütler Orta sayılır.
 */
object DonemNotuHesaplayici {

    /** Öğretmen toplamı girer ya da siler; ardından bütün öğrencilerin dönem notu veriye göre yenilenir. */
    suspend fun toplamGir(dao: OdevDao, yil: EgitimYili, sinifId: Long, donem: Int, ogrenciId: Long, olcek: DonemOlcegi, toplam: Int?) {
        val mevcut = dao.donemNotlari(yil.id, donem).first().firstOrNull { it.ogrenciId == ogrenciId && it.olcek == olcek }
        dao.donemNotuKaydet(
            (mevcut ?: DonemNotu(yil.id, ogrenciId, donem, olcek, 0, "")).copy(
                toplam = toplam ?: 0,
                elleGirildi = toplam != null,
                eokulIslendi = if (toplam != null && toplam != mevcut?.toplam) false else (mevcut?.eokulIslendi ?: false),
            ),
        )
        yenile(dao, yil, sinifId, donem)
    }

    /** e-Okul'a işlendi işareti (her öğrenci ve her not için ayrı). */
    suspend fun eokulIsaretle(dao: OdevDao, yilId: Long, donem: Int, ogrenciId: Long, olcek: DonemOlcegi, islendi: Boolean) {
        val mevcut = dao.donemNotlari(yilId, donem).first().firstOrNull { it.ogrenciId == ogrenciId && it.olcek == olcek } ?: return
        dao.donemNotuKaydet(mevcut.copy(eokulIslendi = islendi))
    }

    /** Sınıfın dönem notlarını kontrol listelerinden yeniden hesaplar ve saklar. */
    suspend fun yenile(dao: OdevDao, yil: EgitimYili, sinifId: Long, donem: Int) {
        val aralik = DonemHesabi.donemAraligi(yil, donem)
        val ogrenciler = dao.ogrencileriGetir(sinifId)
        val odevler = dao.odevler(yil.id, sinifId).first().filter { it.tur != OdevTuru.PROJE && it.teslim in aralik }
        val odevIdleri = odevler.map { it.id }.toSet()
        val odevKontrolleri = dao.sinifinOdevKontrolleri(yil.id, sinifId).first().filter { it.odevId in odevIdleri }
        val kitapKontrolIdleri = dao.kitapKontrolleri(yil.id, sinifId).first().filter { it.tarih in aralik }.map { it.id }.toSet()
        val kitapKayitlari = dao.sinifinKitapKayitlari(yil.id, sinifId).first().filter { it.kontrolId in kitapKontrolIdleri }
        val tahtaKayitlari = dao.tahtaKayitlari(yil.id, sinifId).first().filter { it.tarih in aralik }
        val davranislar = dao.davranislar(yil.id, sinifId).first().filter { it.tarih in aralik }
        val mevcut = dao.donemNotlari(yil.id, donem).first()

        for (o in ogrenciler) {
            val odev = OnBesOlcek.odevOrani(odevKontrolleri.filter { it.ogrenciId == o.id }.map { it.durum })
            val kitap = DonemHesabi.kitapOrani(kitapKayitlari.filter { it.ogrenciId == o.id }.map { it.durum })
            val tahta = DonemHesabi.tahtaOrani(tahtaKayitlari.filter { it.ogrenciId == o.id }.mapNotNull { it.sonuc })
            val ogrenciDavranis = davranislar.filter { it.ogrenciId == o.id }
            val gec = ogrenciDavranis.count { it.tur == DavranisTuru.GEC_GELDI }
            val akisUyku = ogrenciDavranis.count { it.tur == DavranisTuru.AKISI_BOZDU || it.tur == DavranisTuru.UYUDU }

            val sabitler = mapOf(
                DonemOlcegi.PERFORMANS_ODEV to OnBesOlcek.performansSabitleri(odevOrani = odev, kitapOrani = kitap, tahtaOrani = tahta),
                DonemOlcegi.DERS_ICI to OnBesOlcek.dersIciSabitleri(gecSayi = gec, akisSayi = akisUyku),
            )
            for ((olcek, sabit) in sabitler) {
                val eski = mevcut.firstOrNull { it.ogrenciId == o.id && it.olcek == olcek }
                val toplam = eski?.takeIf { it.elleGirildi }?.toplam
                val dagitim = DonemHesabi.hesapla(toplam, sabit)
                val yeniToplam = OnBesOlcek.puan(dagitim.duzeyler)
                val degisti = eski == null || eski.toplam != yeniToplam
                dao.donemNotuKaydet(
                    DonemNotu(
                        yilId = yil.id, ogrenciId = o.id, donem = donem, olcek = olcek,
                        toplam = yeniToplam,
                        duzeyler = ProjeOlcegi.duzeyleriYaz(dagitim.duzeyler),
                        elleGirildi = eski?.elleGirildi ?: false,
                        eokulIslendi = if (degisti) false else (eski?.eokulIslendi ?: false),
                    ),
                )
            }
        }
    }

}
