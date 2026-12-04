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
 * 2. performans (ders içi): geç gelme, dersin akışını bozma, derste uyuma, öğretmene ve arkadaşa
 * saygısızlık kayıtları eşit paylıdır (her biri 4 ölçüt).
 */
object DonemNotuHesaplayici {

    /** Ders içi kayıtlardan düzey. */
    private fun dersIciDuzeyleri(davranislar: List<DavranisTuru>): Map<OnBesOlcek.Kaynak, Int> = mapOf(
        OnBesOlcek.Kaynak.GEC to OnBesOlcek.sayiDuzeyi(davranislar.count { it == DavranisTuru.GEC_GELDI }),
        OnBesOlcek.Kaynak.AKIS to OnBesOlcek.sayiDuzeyi(davranislar.count { it == DavranisTuru.AKISI_BOZDU }),
        OnBesOlcek.Kaynak.UYKU to OnBesOlcek.sayiDuzeyi(davranislar.count { it == DavranisTuru.UYUDU }),
        OnBesOlcek.Kaynak.OGRETMEN_SAYGI to OnBesOlcek.sayiDuzeyi(davranislar.count { it == DavranisTuru.OGRETMENE_SAYGISIZ }),
        OnBesOlcek.Kaynak.ARKADAS_SAYGI to OnBesOlcek.sayiDuzeyi(davranislar.count { it == DavranisTuru.ARKADASA_SAYGISIZ }),
    )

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
            val ikinci = OnBesOlcek.duzeyler(
                dersIciDuzeyleri(ogrenciDavranis.map { it.tur }),
                OnBesOlcek.IKINCI_PERFORMANS,
            )

            // Veri yoksa not yazılmaz (e-Okul metninde "—"). 2. performans: sınıfta o dönem hiç ders içi kaydı
            // yoksa bu kayıtlar tutulmuyor demektir; kayıtsız öğrenci "hiç olumsuz davranmadı" sayılmaz.
            val birinciVar = tahta != null || odev != null || kitap != null
            val ikinciVar = davranislar.isNotEmpty()
            val notlar = listOf(
                Triple(DonemOlcegi.PERFORMANS_ODEV, birinciVar, birinci),
                Triple(DonemOlcegi.DERS_ICI, ikinciVar, ikinci),
            )
            for ((olcek, veriVar, duzeyler) in notlar) {
                val eski = mevcut.firstOrNull { it.ogrenciId == o.id && it.olcek == olcek }
                if (!veriVar) {
                    if (eski != null) dao.donemNotuSil(yil.id, o.id, donem, olcek)
                    continue
                }
                val yeniToplam = OnBesOlcek.puan(duzeyler)
                val degisti = eski == null || eski.toplam != yeniToplam
                dao.donemNotuKaydet(
                    DonemNotu(
                        yilId = yil.id, ogrenciId = o.id, donem = donem, olcek = olcek,
                        toplam = yeniToplam,
                        duzeyler = ProjeOlcegi.duzeyleriYaz(duzeyler),
                        elleGirildi = false,
                        eokulIslendi = if (degisti) false else (eski?.eokulIslendi ?: false),
                    ),
                )
            }
        }
    }
}
