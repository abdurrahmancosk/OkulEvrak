package com.okulevrak.app.domain

import com.okulevrak.app.data.model.DavranisTuru
import com.okulevrak.app.data.model.KitapDurumu
import com.okulevrak.app.data.model.Odev
import com.okulevrak.app.data.model.OdevAtamasi
import com.okulevrak.app.data.model.OdevDurumu
import com.okulevrak.app.data.model.OdevTuru
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.kulup.OgrenciListesi
import java.time.LocalDate

/** Bir sınıfın belirli bir gündeki dersi. */
data class SinifDersi(val tarih: LocalDate, val dersNo: Int)

/** Ödevlerin teslim günü hesabı ve kontrol listesi yardımcıları. */
object OdevTakvimi {

    /** Sınıfın o günkü (tatile denk gelmeyen) ders saatleri. */
    fun gununDersleri(v: YilVerisi, sinifId: Long, tarih: LocalDate): List<Int> {
        val g = GunProgramiHesap.hesapla(tarih, v.yil, v.saatler, v.surumler, v.tatiller, v.sinifDersler, v.hucreler)
        if (g.durum != GunProgrami.Durum.NORMAL) return emptyList()
        return g.dersler.filter { it.sinifDers.sinifId == sinifId && it.tatil == null }.map { it.saat.no }
    }

    /** [sonra] gününden sonraki ilk ders (ödevin varsayılan teslim günü); ders yılı içinde bulunamazsa null. */
    fun sonrakiDers(v: YilVerisi, sinifId: Long, sonra: LocalDate, enFazlaGun: Int = 70): SinifDersi? {
        var t = sonra.plusDays(1)
        repeat(enFazlaGun) {
            if (t.isAfter(v.yil.bitis)) return null
            gununDersleri(v, sinifId, t).firstOrNull()?.let { return SinifDersi(t, it) }
            t = t.plusDays(1)
        }
        return null
    }

    /**
     * Varsayılan teslim günü: ev ödevi sınıfın bir sonraki dersi; performans ödevi yaklaşık iki hafta sonraki ilk
     * ders; proje ödevi 15 Nisan'ı içine alan haftanın son dersi (öğretmen değiştirebilir).
     */
    fun varsayilanTeslim(v: YilVerisi, sinifId: Long, verilis: LocalDate, tur: OdevTuru): SinifDersi? = when (tur) {
        OdevTuru.EV -> sonrakiDers(v, sinifId, verilis)
        OdevTuru.PERFORMANS -> sonrakiDers(v, sinifId, verilis.plusDays(13)) ?: sonrakiDers(v, sinifId, verilis)
        OdevTuru.PROJE -> projeTeslimi(v, sinifId, verilis)
    }

    /** Proje ödevlerinin son teslim haftası: 15 Nisan'ı içine alan hafta (Pazartesi–Pazar). */
    fun projeTeslimHaftasi(verilis: LocalDate): ClosedRange<LocalDate> {
        val yil = if (verilis.monthValue >= 9) verilis.year + 1 else verilis.year
        val nisan = LocalDate.of(yil, 4, 15)
        val pazartesi = nisan.minusDays((nisan.dayOfWeek.value - 1).toLong())
        return pazartesi..pazartesi.plusDays(6)
    }

    /** Proje teslimi: o haftadaki sınıfın son ders günü (ilk dersi); haftada ders yoksa sonraki ilk ders. */
    fun projeTeslimi(v: YilVerisi, sinifId: Long, verilis: LocalDate): SinifDersi? {
        val hafta = projeTeslimHaftasi(verilis)
        if (verilis.isAfter(hafta.endInclusive)) return sonrakiDers(v, sinifId, verilis)
        var t = hafta.endInclusive
        while (!t.isBefore(hafta.start)) {
            if (!t.isBefore(verilis)) gununDersleri(v, sinifId, t).firstOrNull()?.let { return SinifDersi(t, it) }
            t = t.minusDays(1)
        }
        return sonrakiDers(v, sinifId, hafta.endInclusive)
    }

    /** Ödevden sorumlu öğrenciler: ataması yoksa bütün sınıf, varsa yalnızca atananlar. */
    fun sorumlular(ogrenciler: List<SinifOgrencisi>, atamalar: List<OdevAtamasi>): List<SinifOgrencisi> =
        if (atamalar.isEmpty()) ogrenciler else atamalar.map { it.ogrenciId }.toSet().let { s -> ogrenciler.filter { it.id in s } }

    val OdevTuru.ad: String
        get() = when (this) {
            OdevTuru.EV -> "Ödev"
            OdevTuru.PERFORMANS -> "Performans ödevi"
            OdevTuru.PROJE -> "Proje ödevi"
        }

    /** Çizelge sütun başlığının altındaki kısa ad (ev ödevinde yok). */
    val OdevTuru.kisa: String?
        get() = when (this) {
            OdevTuru.EV -> null
            OdevTuru.PERFORMANS -> "Perf."
            OdevTuru.PROJE -> "Proje"
        }

    /** Teslim günü gelmiş ama hiç işaretlenmemiş ödevler (kontrol bekleyen). */
    fun kontrolBekleyen(odevler: List<Odev>, isaretliOdevler: Set<Long>, bugun: LocalDate): List<Odev> =
        odevler.filter { !it.teslim.isAfter(bugun) && it.id !in isaretliOdevler }

    val OdevDurumu.etiket: String
        get() = when (this) {
            OdevDurumu.YAPTI -> "Yaptı"
            OdevDurumu.YARIM -> "Yarım"
            OdevDurumu.YAPMADI -> "Yapmadı"
            OdevDurumu.KONTROLDE_YOK -> "Kontrolde yok"
            OdevDurumu.VERILISTE_YOK -> "Verilişte yok"
        }

    /** Çizelgedeki kısa işaret. */
    val OdevDurumu.simge: String
        get() = when (this) {
            OdevDurumu.YAPTI -> "+"
            OdevDurumu.YARIM -> "½"
            OdevDurumu.YAPMADI -> "−"
            OdevDurumu.KONTROLDE_YOK -> "G"
            OdevDurumu.VERILISTE_YOK -> "V"
        }

    val KitapDurumu.etiket: String
        get() = when (this) {
            KitapDurumu.GETIRDI -> "Getirdi"
            KitapDurumu.GETIRMEDI -> "Getirmedi"
            KitapDurumu.OKULDA_YOK -> "Okulda yok"
        }

    val KitapDurumu.simge: String
        get() = when (this) {
            KitapDurumu.GETIRDI -> "+"
            KitapDurumu.GETIRMEDI -> "−"
            KitapDurumu.OKULDA_YOK -> "G"
        }

    /** Liste adı ("Dersin akışını bozanlar"). */
    val DavranisTuru.listeAdi: String
        get() = when (this) {
            DavranisTuru.AKISI_BOZDU -> "Dersin akışını bozanlar"
            DavranisTuru.GEC_GELDI -> "Derse geç gelenler"
            DavranisTuru.UYUDU -> "Derste uyuyanlar"
            DavranisTuru.SOZ_ALDI -> "Söz alanlar"
            DavranisTuru.OZGUN_SORU_SORDU -> "Özgün soru soranlar"
            DavranisTuru.OGRETMENE_SAYGISIZ -> "Öğretmene saygısızlık yapanlar"
            DavranisTuru.ARKADASA_SAYGISIZ -> "Arkadaşına saygısızlık yapanlar"
        }

    /** Sekme ve düğme adı. */
    val DavranisTuru.kisaAd: String
        get() = when (this) {
            DavranisTuru.AKISI_BOZDU -> "Akışı bozan"
            DavranisTuru.GEC_GELDI -> "Geç gelen"
            DavranisTuru.UYUDU -> "Uyuyan"
            DavranisTuru.SOZ_ALDI -> "Söz aldı"
            DavranisTuru.OZGUN_SORU_SORDU -> "Özgün soru"
            DavranisTuru.OGRETMENE_SAYGISIZ -> "Öğretmene saygısız"
            DavranisTuru.ARKADASA_SAYGISIZ -> "Arkadaşa saygısız"
        }

    /** Listede öğrencinin yanındaki düğme. */
    val DavranisTuru.isaret: String
        get() = when (this) {
            DavranisTuru.AKISI_BOZDU -> "Bozdu"
            DavranisTuru.GEC_GELDI -> "Geç geldi"
            DavranisTuru.UYUDU -> "Uyudu"
            DavranisTuru.SOZ_ALDI -> "Söz aldı"
            DavranisTuru.OZGUN_SORU_SORDU -> "Özgün soru sordu"
            DavranisTuru.OGRETMENE_SAYGISIZ -> "Öğretmene saygısızlık"
            DavranisTuru.ARKADASA_SAYGISIZ -> "Arkadaşa saygısızlık"
        }

    /** Öğrencinin satırındaki işaret. */
    val DavranisTuru.etiket: String
        get() = when (this) {
            DavranisTuru.AKISI_BOZDU -> "Dersin akışını bozdu"
            DavranisTuru.GEC_GELDI -> "Derse geç geldi"
            DavranisTuru.UYUDU -> "Derste uyudu"
            DavranisTuru.SOZ_ALDI -> "Kendiliğinden söz aldı"
            DavranisTuru.OZGUN_SORU_SORDU -> "Dersi dinlediğini gösteren özgün soru sordu"
            DavranisTuru.OGRETMENE_SAYGISIZ -> "Öğretmene saygısızlık yaptı"
            DavranisTuru.ARKADASA_SAYGISIZ -> "Arkadaşına saygısızlık yaptı"
        }

    const val ODEV_ACIKLAMA = "+ yaptı · ½ yarım · − yapmadı · G kontrol günü okulda yok · V ödev verildiğinde okulda yok"
    const val KITAP_ACIKLAMA = "+ getirdi · − getirmedi · G okulda yok"

    /** Sınıf adlarını karşılaştırmak için: "9. Sınıf / C Şubesi", "9-C", "9/C" → "9C". */
    fun sinifAnahtari(ad: String): String =
        OgrenciListesi.sinifDuzelt(ad).uppercase(java.util.Locale.forLanguageTag("tr")).filter { it.isLetterOrDigit() }

    /**
     * e-Okul listesindeki öğrencileri sınıflara dağıtır (sınıf adına göre). [varsayilan] verilirse (bir sınıfın
     * sayfasından yükleme) yalnızca o sınıfın öğrencileri alınır: sınıfı yazmayanlar ve o sınıfa uyanlar; listede
     * tek bir sınıf adı varsa ama uygulamadaki adla eşleşmiyorsa da liste o sınıfa verilir.
     */
    fun dagit(liste: List<OgrenciListesi.Ogrenci>, siniflar: List<Sinif>, varsayilan: Long? = null): Map<Long, List<OgrenciListesi.Ogrenci>> {
        val idler = siniflar.associate { sinifAnahtari(it.ad) to it.id }
        fun sinifi(o: OgrenciListesi.Ogrenci) = o.sinif.takeIf { it.isNotBlank() }?.let { idler[sinifAnahtari(it)] }
        if (varsayilan != null) {
            val farkliAdlar = liste.mapNotNull { it.sinif.takeIf(String::isNotBlank)?.let(::sinifAnahtari) }.toSet()
            val baskaSinif = liste.any { sinifi(it).let { id -> id != null && id != varsayilan } }
            val secilen = if (farkliAdlar.size <= 1 && !baskaSinif) liste else liste.filter { it.sinif.isBlank() || sinifi(it) == varsayilan }
            return if (secilen.isEmpty()) emptyMap() else mapOf(varsayilan to secilen)
        }
        return liste.mapNotNull { o -> sinifi(o)?.let { it to o } }.groupBy({ it.first }, { it.second })
    }
}
