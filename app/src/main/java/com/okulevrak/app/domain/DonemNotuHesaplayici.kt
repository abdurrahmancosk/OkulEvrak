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
        val sinavlar = dao.temaSinavlari(yil.id, donem).first().groupBy { it.ogrenciId }

        for (o in ogrenciler) {
            val odev = OnBesOlcek.odevOrani(odevKontrolleri.filter { it.ogrenciId == o.id }.map { it.durum })
            val kitap = DonemHesabi.kitapOrani(kitapKayitlari.filter { it.ogrenciId == o.id }.map { it.durum })
            val ogrenciDavranis = davranislar.filter { it.ogrenciId == o.id }
            val tahta = DonemHesabi.tahtaOrani(
                tahtaKayitlari.filter { it.ogrenciId == o.id }.mapNotNull { it.sonuc },
                ozgunSayisi = ogrenciDavranis.count { it.tur == DavranisTuru.OZGUN_SORU_SORDU },
            )

            val birinci = OnBesOlcek.duzeyler(
                buildMap {
                    tahta?.let { put(OnBesOlcek.Kaynak.TAHTA, OnBesOlcek.oranDuzeyi(it)) }
                    odev?.let { put(OnBesOlcek.Kaynak.ODEV, OnBesOlcek.oranDuzeyi(it)) }
                    kitap?.let { put(OnBesOlcek.Kaynak.KITAP, OnBesOlcek.oranDuzeyi(it)) }
                },
                OnBesOlcek.BIRINCI_PERFORMANS,
            )
            // 2. performans: tema sınavı ortalaması (0–50) + davranış puanı (0–50, olumsuz kayıt yoksa 50).
            val sinav = OnBesOlcek.sinavPuani((sinavlar[o.id] ?: emptyList()).map { it.puan })
            val kayitSayilari = OnBesOlcek.OLUMSUZ_TURLER.map { tur -> ogrenciDavranis.count { it.tur == tur } }
            val davranis = OnBesOlcek.davranisPuani(kayitSayilari)
            val ikinciToplam = (sinav ?: 0) + davranis
            val ikinciAyrinti = ProjeOlcegi.duzeyleriYaz(listOf(sinav ?: 0) + kayitSayilari)

            // Veri yoksa not yazılmaz (e-Okul metninde "—"). 2. performans için dönemde en az bir tema sınavı girilmelidir.
            val birinciVar = tahta != null || odev != null || kitap != null
            val ikinciVar = sinav != null
            val notlar = listOf(
                Triple(DonemOlcegi.PERFORMANS_ODEV, birinciVar, OnBesOlcek.puan(birinci) to ProjeOlcegi.duzeyleriYaz(birinci)),
                Triple(DonemOlcegi.DERS_ICI, ikinciVar, ikinciToplam to ikinciAyrinti),
            )
            for ((olcek, veriVar, sonuc) in notlar) {
                val eski = mevcut.firstOrNull { it.ogrenciId == o.id && it.olcek == olcek }
                if (!veriVar) {
                    if (eski != null) dao.donemNotuSil(yil.id, o.id, donem, olcek)
                    continue
                }
                val (yeniToplam, duzeyler) = sonuc
                val degisti = eski == null || eski.toplam != yeniToplam
                dao.donemNotuKaydet(
                    DonemNotu(
                        yilId = yil.id, ogrenciId = o.id, donem = donem, olcek = olcek,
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
