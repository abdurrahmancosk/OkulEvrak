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

    /**
     * Veri kaynakları. Her kaynağın etkisi (0–100) öğretmen tarafından uygulamada seçilir:
     * 0 ise kaynak hiçbir ölçütü sabitlemez; 100 ise veri düzeyi tam uygulanır; arada kalan değerler
     * veri düzeyi ile Orta (3) arasında karıştırılır. Varsayılan 100.
     */
    enum class VeriKaynagi(val anahtar: String, val baslik: String) {
        ODEV("donem.agirlik.odev", "Ödev kontrolü"),
        KITAP("donem.agirlik.kitap", "Kitap kontrolü"),
        TAHTA("donem.agirlik.tahta", "Tahtaya kalkma ve soru çözme"),
        GEC("donem.agirlik.gec", "Derse geç gelme"),
        AKIS("donem.agirlik.akis", "Dersin akışını bozma ve uyuma"),
    }

    const val VARSAYILAN_ETKI = 100

    /** Her kaynağın bağlı olduğu ölçütler (dizin, OnBesOlcek.PERFORMANS sırasına göre). */
    private val OLCUTLARI = mapOf(
        VeriKaynagi.ODEV to listOf(OnBesOlcek.P.ARASTIRMA_OZEN, OnBesOlcek.P.ODEV_ZAMANINDA),
        VeriKaynagi.KITAP to listOf(OnBesOlcek.P.KITAP_YARDIMCI, OnBesOlcek.P.KITAP_HAZIRLIKLI),
        VeriKaynagi.TAHTA to listOf(OnBesOlcek.P.TAHTA_KONUSUR, OnBesOlcek.P.TAHTA_OZGUN, OnBesOlcek.P.CIKARIM),
        VeriKaynagi.GEC to listOf(OnBesOlcek.P.ZAMANINDA_GIRER),
        VeriKaynagi.AKIS to listOf(OnBesOlcek.P.AKISI_BOZMAZ),
    )

    /** Veri düzeyi ile etkiye göre karıştırılmış düzey. Etki 0 ise null (ölçüt sabitlenmez). */
    fun karistir(veriDuzeyi: Int, etki: Int): Int? {
        val e = etki.coerceIn(0, 100)
        if (e == 0) return null
        return Math.round(e / 100.0 * veriDuzeyi + (1 - e / 100.0) * 3).toInt().coerceIn(1, 5)
    }

    /** Kaynak düzeyleri ve etkilerinden ölçüt sabitleri. */
    fun sabitler(duzeyler: Map<VeriKaynagi, Int>, etkiler: Map<VeriKaynagi, Int>): Map<Int, Int> = buildMap {
        for ((kaynak, duzey) in duzeyler) {
            val karisik = karistir(duzey, etkiler[kaynak] ?: VARSAYILAN_ETKI) ?: continue
            OLCUTLARI.getValue(kaynak).forEach { put(it, karisik) }
        }
    }

    private val PERF_KAYNAKLARI = setOf(VeriKaynagi.ODEV, VeriKaynagi.KITAP, VeriKaynagi.TAHTA)
    private val DERS_KAYNAKLARI = setOf(VeriKaynagi.GEC, VeriKaynagi.AKIS)

    /** Öğretmen toplamı girer ya da siler; ardından bütün öğrencilerin dönem notu veriye göre yenilenir. */
    suspend fun toplamGir(
        dao: OdevDao, yil: EgitimYili, sinifId: Long, donem: Int, ogrenciId: Long, olcek: DonemOlcegi, toplam: Int?,
        etkiler: Map<VeriKaynagi, Int> = emptyMap(),
    ) {
        val mevcut = dao.donemNotlari(yil.id, donem).first().firstOrNull { it.ogrenciId == ogrenciId && it.olcek == olcek }
        dao.donemNotuKaydet(
            (mevcut ?: DonemNotu(yil.id, ogrenciId, donem, olcek, 0, "")).copy(
                toplam = toplam ?: 0,
                elleGirildi = toplam != null,
                eokulIslendi = if (toplam != null && toplam != mevcut?.toplam) false else (mevcut?.eokulIslendi ?: false),
            ),
        )
        yenile(dao, yil, sinifId, donem, etkiler)
    }

    /** e-Okul'a işlendi işareti (her öğrenci ve her not için ayrı). */
    suspend fun eokulIsaretle(dao: OdevDao, yilId: Long, donem: Int, ogrenciId: Long, olcek: DonemOlcegi, islendi: Boolean) {
        val mevcut = dao.donemNotlari(yilId, donem).first().firstOrNull { it.ogrenciId == ogrenciId && it.olcek == olcek } ?: return
        dao.donemNotuKaydet(mevcut.copy(eokulIslendi = islendi))
    }

    /** Sınıfın dönem notlarını kontrol listelerinden yeniden hesaplar ve saklar. */
    suspend fun yenile(dao: OdevDao, yil: EgitimYili, sinifId: Long, donem: Int, etkiler: Map<VeriKaynagi, Int> = emptyMap()) {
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

            val veriDuzeyleri = buildMap<VeriKaynagi, Int> {
                odev?.let { put(VeriKaynagi.ODEV, OnBesOlcek.oranDuzeyi(it)) }
                kitap?.let { put(VeriKaynagi.KITAP, OnBesOlcek.oranDuzeyi(it)) }
                tahta?.let { put(VeriKaynagi.TAHTA, OnBesOlcek.oranDuzeyi(it)) }
                put(VeriKaynagi.GEC, OnBesOlcek.sayiDuzeyi(gec))
                put(VeriKaynagi.AKIS, OnBesOlcek.sayiDuzeyi(akisUyku))
            }
            val olcekSabitleri = mapOf(
                DonemOlcegi.PERFORMANS_ODEV to sabitler(veriDuzeyleri.filterKeys { it in PERF_KAYNAKLARI }, etkiler),
                DonemOlcegi.DERS_ICI to sabitler(veriDuzeyleri.filterKeys { it in DERS_KAYNAKLARI }, etkiler),
            )
            for ((olcek, sabit) in olcekSabitleri) {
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
