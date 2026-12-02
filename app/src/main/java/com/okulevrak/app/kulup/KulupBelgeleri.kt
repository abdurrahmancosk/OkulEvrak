package com.okulevrak.app.kulup

import com.okulevrak.app.belge.Belge
import com.okulevrak.app.belge.Metin
import com.okulevrak.app.belge.Oge
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Kulup
import com.okulevrak.app.data.model.KulupEtkinlik
import com.okulevrak.app.data.model.KulupOgrencisi
import com.okulevrak.app.data.model.KulupOgretmeni
import com.okulevrak.app.data.model.KulupPlanSatiri
import com.okulevrak.app.data.model.Profil
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Bir kulübün belgeler için gereken bütün verileri. */
data class KulupVerisi(
    val kulup: Kulup,
    val ogretmenler: List<KulupOgretmeni>,
    val ogrenciler: List<KulupOgrencisi>,
    val plan: List<KulupPlanSatiri>,
    val etkinlikler: List<KulupEtkinlik>,
    val profil: Profil?,
    val yil: EgitimYili,
)

/** Rapor türü: bir ay, 1. dönem (Eylül–Ocak), 2. dönem (Şubat–Haziran) ya da bütün yıl. */
sealed interface RaporTuru {
    val anahtar: String

    data class Aylik(val ay: YearMonth) : RaporTuru { override val anahtar get() = "ay-$ay" }
    data object BirinciDonem : RaporTuru { override val anahtar = "donem1" }
    data object IkinciDonem : RaporTuru { override val anahtar = "donem2" }
    data object YilSonu : RaporTuru { override val anahtar = "yil" }
}

/** Kulüp yıllık çalışma planı ve faaliyet raporları (sabit, profesyonel biçim; PDF ve Word aynı). */
object KulupBelgeleri {
    private val TR = Locale.forLanguageTag("tr")
    private val KISA = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val AY_YIL = DateTimeFormatter.ofPattern("MMMM yyyy", TR)
    val GOREVLER = listOf("Başkan", "Başkan Yardımcısı", "Sekreter", "Sayman")

    fun ayAdi(ay: Int): String = java.time.Month.of(ay).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, TR)
        .replaceFirstChar { it.titlecase(TR) }

    // ------------------------------------------------------------------ yıllık plan

    fun plan(v: KulupVerisi): Belge {
        val satirlar = v.plan.sortedBy { ayinSirasi(it.ay) * 10 + (it.hafta ?: 0) }.map { s ->
            listOf(
                ayAdi(s.ay) + (s.hafta?.let { "\n$it. hafta" } ?: ""),
                madde(s.etkinlik),
                s.hedef,
                s.belirliGun,
            )
        }
        return Belge(listOf(
            Oge.Baslik(okul(v), "${v.kulup.ad.uppercase(TR)} YILLIK ÇALIŞMA PLANI", "${v.yil.ad} Eğitim-Öğretim Yılı"),
            Oge.Izgara(listOf(
                "Kulüp" to v.kulup.ad,
                "Danışman öğretmen(ler)" to danismanlar(v),
                "Öğrenci sayısı" to v.ogrenciler.size.takeIf { it > 0 }?.toString().orEmpty(),
            )),
            Oge.Tablo(
                listOf("AY", "YAPILACAK ÇALIŞMALAR", "AMAÇ", "BELİRLİ GÜN VE HAFTALAR"),
                listOf(0.75f, 3.3f, 1.8f, 1.9f),
                satirlar.ifEmpty { listOf(listOf("—", "Plan henüz hazırlanmadı", "", "")) },
            ),
            Oge.Satir("SORUMLULAR", Metin.duz(v.plan.firstOrNull()?.sorumlu ?: KulupPlanUretici.SORUMLU)),
            imza(v, v.yil.baslangic),
        ))
    }

    // ------------------------------------------------------------------ raporlar

    fun aralik(yil: EgitimYili, tur: RaporTuru): ClosedRange<LocalDate> {
        val subat = LocalDate.of(yil.bitis.year, 2, 1)
        return when (tur) {
            is RaporTuru.Aylik -> tur.ay.atDay(1)..tur.ay.atEndOfMonth()
            RaporTuru.BirinciDonem -> yil.baslangic..subat.minusDays(1)
            RaporTuru.IkinciDonem -> subat..yil.bitis
            RaporTuru.YilSonu -> yil.baslangic..yil.bitis
        }
    }

    fun baslik(tur: RaporTuru): String = when (tur) {
        is RaporTuru.Aylik -> "${tur.ay.format(AY_YIL).replaceFirstChar { it.titlecase(TR) }} faaliyet raporu"
        RaporTuru.BirinciDonem -> "1. dönem faaliyet raporu"
        RaporTuru.IkinciDonem -> "2. dönem faaliyet raporu"
        RaporTuru.YilSonu -> "Yıl sonu faaliyet raporu"
    }

    private fun belgeBasligi(tur: RaporTuru): String = when (tur) {
        is RaporTuru.Aylik -> "KULÜP AYLIK FAALİYET RAPORU"
        RaporTuru.BirinciDonem -> "KULÜP 1. DÖNEM FAALİYET RAPORU"
        RaporTuru.IkinciDonem -> "KULÜP 2. DÖNEM FAALİYET RAPORU"
        RaporTuru.YilSonu -> "KULÜP YIL SONU FAALİYET RAPORU"
    }

    fun etkinlikleri(v: KulupVerisi, tur: RaporTuru): List<KulupEtkinlik> {
        val a = aralik(v.yil, tur)
        return v.etkinlikler.filter { it.tarih in a }.sortedBy { it.tarih }
    }

    /** Raporun kendiliğinden yazılan değerlendirme metni (öğretmen değiştirebilir). */
    fun varsayilanDegerlendirme(v: KulupVerisi, tur: RaporTuru): String {
        val e = etkinlikleri(v, tur)
        val donem = when (tur) {
            is RaporTuru.Aylik -> "${ayAdi(tur.ay.monthValue)} ayında"
            RaporTuru.BirinciDonem -> "1. dönemde"
            RaporTuru.IkinciDonem -> "2. dönemde"
            RaporTuru.YilSonu -> "${v.yil.ad} eğitim-öğretim yılında"
        }
        if (e.isEmpty()) return "$donem kulübe ait kayıtlı etkinlik bulunmamaktadır."
        val katilim = e.sumOf { it.katilimciSayisi }
        val saat = e.sumOf { it.toplumHizmetiSaati }
        val cumleler = mutableListOf(
            "$donem kulüp yıllık çalışma planı doğrultusunda ${e.size} etkinlik gerçekleştirilmiştir.",
        )
        if (katilim > 0) cumleler += "Etkinliklere toplam $katilim öğrenci katılımı sağlanmıştır."
        if (saat > 0) cumleler += "Toplam $saat saat toplum hizmeti çalışması yapılmıştır."
        cumleler += "Çalışmalar öğrencilerin iş birliği, sorumluluk ve iletişim becerilerinin gelişimine katkı sağlamıştır."
        when (tur) {
            RaporTuru.BirinciDonem -> cumleler += "2. dönemde planda yer alan çalışmaların sürdürülmesi ve öğrenci katılımının artırılması hedeflenmektedir."
            RaporTuru.YilSonu -> cumleler += "Gelecek yıl kulüp çalışmalarının okul dışı kurumlarla iş birliği yapılarak zenginleştirilmesi önerilmektedir."
            else -> Unit
        }
        return cumleler.joinToString(" ")
    }

    fun rapor(v: KulupVerisi, tur: RaporTuru, degerlendirme: String?, bugun: LocalDate): Belge {
        val a = aralik(v.yil, tur)
        val e = etkinlikleri(v, tur)
        val tarih = minOf(a.endInclusive, maxOf(bugun, a.start))
        val ogeler = mutableListOf<Oge>(
            Oge.Baslik(okul(v), belgeBasligi(tur), "${v.yil.ad} Eğitim-Öğretim Yılı"),
            Oge.Izgara(listOf(
                "Kulüp" to v.kulup.ad,
                "Dönem" to donemMetni(tur, a),
                "Danışman öğretmen(ler)" to danismanlar(v),
                "Öğrenci sayısı" to v.ogrenciler.size.toString(),
                "Etkinlik sayısı" to e.size.toString(),
                "Toplum hizmeti" to "${e.sumOf { it.toplumHizmetiSaati }} saat",
            )),
        )
        if (tur is RaporTuru.Aylik) {
            val planlanan = v.plan.filter { it.ay == tur.ay.monthValue }.joinToString("\n") { it.etkinlik }
            ogeler += Oge.Satir("PLANLANAN ÇALIŞMALAR", Metin.duz(madde(planlanan)))
        } else {
            ogeler += Oge.Satir("KULÜP YÖNETİM KURULU", Metin.duz(yonetim(v), etiketleriKalin = true))
        }
        ogeler += Oge.AraBaslik("GERÇEKLEŞTİRİLEN ETKİNLİKLER")
        ogeler += Oge.Tablo(
            listOf("SIRA", "TARİH", "ETKİNLİK", "AÇIKLAMA", "KATILIMCI", "T.H. SAAT"),
            listOf(0.45f, 0.95f, 2.2f, 2.9f, 0.85f, 0.75f),
            e.mapIndexed { i, x ->
                listOf("${i + 1}", x.tarih.format(KISA), x.baslik, x.aciklama, x.katilimciSayisi.takeIf { it > 0 }?.toString().orEmpty(),
                    x.toplumHizmetiSaati.takeIf { it > 0 }?.toString().orEmpty())
            }.ifEmpty { listOf(listOf("", "", "Kayıtlı etkinlik yok", "", "", "")) },
        )
        if (tur == RaporTuru.YilSonu && v.ogrenciler.isNotEmpty()) {
            ogeler += Oge.AraBaslik("KULÜP ÖĞRENCİLERİ")
            ogeler += Oge.Tablo(
                listOf("SIRA", "OKUL NO", "ADI SOYADI", "SINIFI", "GÖREVİ"),
                listOf(0.5f, 0.9f, 3f, 1f, 1.6f),
                siraliOgrenciler(v).mapIndexed { i, o -> listOf("${i + 1}", o.okulNo, o.adSoyad, o.sinif, o.gorev ?: "Üye") },
            )
        }
        ogeler += Oge.Satir(if (tur is RaporTuru.Aylik) "DEĞERLENDİRME" else "DEĞERLENDİRME VE ÖNERİLER",
            Metin.duz(degerlendirme?.takeIf { it.isNotBlank() } ?: varsayilanDegerlendirme(v, tur)))
        ogeler += imza(v, tarih)
        return Belge(ogeler)
    }

    fun dosyaAdi(v: KulupVerisi, belge: String): String =
        "${v.kulup.ad} - $belge".replace(Regex("""[\\/:*?"<>|]"""), "-")

    // ------------------------------------------------------------------ yardımcılar

    /** Eylül = 0 … Haziran = 9 (yaz ayları sona). */
    fun ayinSirasi(ay: Int): Int = (ay + 3) % 12

    private fun okul(v: KulupVerisi) = v.profil?.okulAdi.orEmpty().uppercase(TR)

    private fun danismanlar(v: KulupVerisi) = v.ogretmenler.joinToString(", ") { it.adSoyad }

    private fun madde(metin: String) = metin.lines().map { it.trim() }.filter { it.isNotEmpty() }
        .joinToString("\n") { if (it.startsWith("•")) it else "• $it" }

    private fun donemMetni(tur: RaporTuru, a: ClosedRange<LocalDate>): String = when (tur) {
        is RaporTuru.Aylik -> tur.ay.format(AY_YIL).replaceFirstChar { it.titlecase(TR) }
        else -> "${a.start.format(AY_YIL)} – ${a.endInclusive.format(AY_YIL)}"
    }

    private fun siraliOgrenciler(v: KulupVerisi) = v.ogrenciler.sortedWith(
        compareBy<KulupOgrencisi>({ GOREVLER.indexOf(it.gorev).let { i -> if (i < 0) GOREVLER.size else i } }, { OgrenciListesi.sinifSirasi(it.sinif) }, { it.adSoyad })
    )

    private fun yonetim(v: KulupVerisi): String = GOREVLER.mapNotNull { g ->
        v.ogrenciler.filter { it.gorev == g }.takeIf { it.isNotEmpty() }
            ?.let { o -> "$g: " + o.joinToString(", ") { "${it.adSoyad} (${it.sinif})" } }
    }.joinToString("\n")

    private fun imza(v: KulupVerisi, tarih: LocalDate): Oge.Imza {
        val ogretmenler = v.ogretmenler.ifEmpty { listOf(KulupOgretmeni(kulupId = v.kulup.id, adSoyad = v.profil?.ogretmen.orEmpty())) }
        return Oge.Imza(
            ogretmenler.map { listOf("Danışman Öğretmen", it.adSoyad.ifBlank { " " }, "İmza") } +
                listOf(listOf("Uygundur", tarih.format(KISA), "Okul Müdürü", v.profil?.mudur.orEmpty().ifBlank { " " }, "İmza")),
        )
    }
}
