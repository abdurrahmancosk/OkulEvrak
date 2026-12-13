package com.okulevrak.app.domain

import com.okulevrak.app.data.db.OdevDao
import com.okulevrak.app.data.model.DavranisTuru
import com.okulevrak.app.data.model.DonemNotu
import com.okulevrak.app.data.model.DonemOlcegi
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.OdevTuru
import kotlinx.coroutines.flow.first

/**
 * Dönem notlarını kontrol listelerinden hesaplar ve saklar. Toplam öğretmen tarafından girilmez.
 *
 * 1. performans (performans ödevi): tahta ve soru çözme %50 (özgün sorular dahil), ödev kontrolü %30,
 * kitap kontrolü %20. Her kaynağın düzeyi kendi ölçütlerine yazılır; puan 20 ölçütün toplamıdır.
 *
 * 2. performans (ders içi): yarısı (50 puan) dönemdeki tema sonu sınavlarının ortalamasıdır (sınavlar 50 puan
 * üzerinden girilir). Diğer yarısı (50 puan) ders içi davranıştır: öğrenci 50 puanla başlar, beş olumsuz kayıt
 * türü (geç gelme, dersin akışını bozma, derste uyuma, öğretmene ve arkadaşa saygısızlık) eşit ağırlıklıdır
 * (her biri 10 puan) ve her olumsuz kayıt kendi türünün payından 2 puan düşürür. Hiç tema sınavı girilmemiş
 * öğrencinin 2. performans notu yazılmaz. [DonemNotu.duzeyler]: sınav puanı ve beş türün kayıt sayısı.
 */
object DonemNotuHesaplayici {

    /** e-Okul'a işlendi işareti (her öğrenci ve her not için ayrı). */
    suspend fun eokulIsaretle(dao: OdevDao, yilId: Long, donem: Int, ogrenciId: Long, olcek: DonemOlcegi, islendi: Boolean) {
        val mevcut = dao.donemNotlari(yilId, donem).first().firstOrNull { it.ogrenciId == ogrenciId && it.olcek == olcek } ?: return
        dao.donemNotuKaydet(mevcut.copy(eokulIslendi = islendi))
    }

    /** Sınıfın her öğrencisinin dönem notunu oluşturan faktörler (öğrenci kimliğine göre). */
    suspend fun ayrintilar(dao: OdevDao, yil: EgitimYili, sinifId: Long, donem: Int): Map<Long, NotAyrintisi> {
        val aralik = DonemHesabi.donemAraligi(yil, donem)
        val ogrenciler = dao.ogrencileriGetir(sinifId)
        val odevler = dao.odevler(yil.id, sinifId).first().filter { it.tur != OdevTuru.PROJE && it.teslim in aralik }
        val odevIdleri = odevler.map { it.id }.toSet()
        val odevKontrolleri = dao.sinifinOdevKontrolleri(yil.id, sinifId).first().filter { it.odevId in odevIdleri }
        val kitapKontrolIdleri = dao.kitapKontrolleri(yil.id, sinifId).first().filter { it.tarih in aralik }.map { it.id }.toSet()
        val kitapKayitlari = dao.sinifinKitapKayitlari(yil.id, sinifId).first().filter { it.kontrolId in kitapKontrolIdleri }
        val tahtaKayitlari = dao.tahtaKayitlari(yil.id, sinifId).first().filter { it.tarih in aralik }
        val davranislar = dao.davranislar(yil.id, sinifId).first().filter { it.tarih in aralik }
        val sinavlar = dao.temaSinavlari(yil.id, donem).first().groupBy { it.ogrenciId }
        return ogrenciler.associate { o ->
            val ogrenciDavranis = davranislar.filter { it.ogrenciId == o.id }.map { it.tur }
            o.id to NotAyrintisi.olustur(
                tahtaSonuclari = tahtaKayitlari.filter { it.ogrenciId == o.id }.mapNotNull { it.sonuc },
                ozgunSoru = ogrenciDavranis.count { it == DavranisTuru.OZGUN_SORU_SORDU },
                odevDurumlari = odevKontrolleri.filter { it.ogrenciId == o.id }.map { it.durum },
                kitapDurumlari = kitapKayitlari.filter { it.ogrenciId == o.id }.map { it.durum },
                davranislar = ogrenciDavranis,
                sinavlar = (sinavlar[o.id] ?: emptyList()).map { it.temaNo to it.puan },
            )
        }
    }

    /** Sınıfın dönem notlarını kontrol listelerinden yeniden hesaplar ve saklar. */
    suspend fun yenile(dao: OdevDao, yil: EgitimYili, sinifId: Long, donem: Int) {
        val ayrintilar = ayrintilar(dao, yil, sinifId, donem)
        val mevcut = dao.donemNotlari(yil.id, donem).first()

        for ((ogrenciId, a) in ayrintilar) {
            // Veri yoksa not yazılmaz (e-Okul metninde "—"). 2. performans için dönemde en az bir tema sınavı girilmelidir.
            val ikinciAyrinti = ProjeOlcegi.duzeyleriYaz(listOf(a.sinavPuani ?: 0) + a.kayitSayilari)
            val notlar = listOf(
                Triple(DonemOlcegi.PERFORMANS_ODEV, a.birinciVar, a.birinciToplam to ProjeOlcegi.duzeyleriYaz(a.birinciDuzeyler)),
                Triple(DonemOlcegi.DERS_ICI, a.ikinciVar, a.ikinciToplam to ikinciAyrinti),
            )
            for ((olcek, veriVar, sonuc) in notlar) {
                val eski = mevcut.firstOrNull { it.ogrenciId == ogrenciId && it.olcek == olcek }
                if (!veriVar) {
                    if (eski != null) dao.donemNotuSil(yil.id, ogrenciId, donem, olcek)
                    continue
                }
                val (yeniToplam, duzeyler) = sonuc
                val degisti = eski == null || eski.toplam != yeniToplam
                dao.donemNotuKaydet(
                    DonemNotu(
                        yilId = yil.id, ogrenciId = ogrenciId, donem = donem, olcek = olcek,
                        toplam = yeniToplam,
                        duzeyler = duzeyler,
                        elleGirildi = false,
                        eokulIslendi = if (degisti) false else (eski?.eokulIslendi ?: false),
                    ),
                )
            }
        }
    }
}
