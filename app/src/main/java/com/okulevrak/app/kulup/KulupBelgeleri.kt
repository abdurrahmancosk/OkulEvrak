package com.okulevrak.app.kulup

import com.okulevrak.app.belge.AdBicimi
import com.okulevrak.app.belge.Belge
import com.okulevrak.app.belge.Hiza
import com.okulevrak.app.belge.Metin
import com.okulevrak.app.belge.Oge
import com.okulevrak.app.belge.Parca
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

/**
 * Kulüp belgeleri (PDF ve Word aynı), Millî Eğitim Bakanlığı Eğitim Kurumları Sosyal Etkinlikler Yönetmeliğine göre:
 * EK-7/b yıllık çalışma planı (Md. 16/g), kurula verilecek öğrenci listesi (Md. 16/a), toplantı tutanakları ve
 * karar defteri (Md. 17/b, Md. 20), katılım ve başarı belgeleri (Md. 7/3, EK-1, EK-2), veli izin belgesi
 * (Md. 16/ğ, EK-5) ile aylık, dönem ve yıl sonu faaliyet raporları.
 */
object KulupBelgeleri {
    private val TR = Locale.forLanguageTag("tr")
    private val KISA = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val AY_YIL = DateTimeFormatter.ofPattern("MMMM yyyy", TR)

    /** Yönetmelikte kulübün tek öğrenci görevi (Md. 4/e, Md. 17). */
    const val TEMSILCI = "Kulüp Temsilcisi"
    val GOREVLER = listOf(TEMSILCI)
    private const val BOS = "……………………………"

    /** Eski sürümlerin yönetim kurulu görevleri: başkan temsilci sayılır. */
    fun gorevDuzelt(gorev: String?): String? = when (val g = gorev?.trim()) {
        null, "", "Üye" -> null
        "Başkan" -> TEMSILCI
        else -> g
    }

    fun ayAdi(ay: Int): String = java.time.Month.of(ay).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, TR)
        .replaceFirstChar { it.titlecase(TR) }

    // ------------------------------------------------------------------ yıllık plan

    /**
     * EK-7/b Öğrenci Kulübü Sosyal Etkinlikler Yıllık Çalışma Planı; danışman öğretmen müdürün onayına sunar.
     * Maarif Modeli Okul Temelli Sosyal Etkinlikler Eylem Planı Kılavuzuna göre her ayın tema ve alt hedefleri
     * (EK 6 örnek planlarındaki gibi) ve her etkinliğin tema, alt hedef, zamanlama, gerekli kaynaklar ve güvenlik
     * önlemleri de yazılır.
     */
    fun plan(v: KulupVerisi): Belge {
        val sirali = v.plan.sortedBy { ayinSirasi(it.ay) * 10 + (it.hafta ?: 0) }
        val ayrintilar = sirali.associateWith { s -> calismalar(s.etkinlik).filterNot(EokulRehberi::kulupIci).map { EtkinlikAyrintisi.ayrinti(v.kulup.ad, it) } }
        val satirlar = sirali.map { s ->
            val gunler = s.belirliGun.takeIf { it.isNotBlank() }?.let { "\nBelirli gün ve haftalar:\n" + madde(it) }.orEmpty()
            listOf(
                ayAdi(s.ay) + (s.hafta?.let { "\n$it. hafta" } ?: ""),
                temaMetni(ayrintilar.getValue(s)),
                s.hedef,
                madde(s.etkinlik) + gunler,
            )
        }
        val ayrintiSatirlari = sirali.flatMap { s ->
            ayrintilar.getValue(s).map { a ->
                listOf(zamanlama(v, s, a.baslik), a.baslik, "${temaAdi(a.tema)}\n${a.altHedef.kod}", a.kaynaklar, a.guvenlik)
            }
        }
        val kullanilan = ayrintilar.values.flatten().map { it.altHedef }.distinct()
            .sortedWith(compareBy({ h -> EokulRehberi.Tema.entries.indexOfFirst { h in it.altHedefler } }, { it.kod }))
        val t = temsilci(v)
        return Belge(buildList {
            add(Oge.Baslik(mudurluk(v), "ÖĞRENCİ KULÜBÜ SOSYAL ETKİNLİKLER YILLIK ÇALIŞMA PLANI", ""))
            add(Oge.Izgara(listOf(
                "Kulüp/Etkinlik Adı" to v.kulup.ad,
                "Öğretim Yılı" to v.yil.ad,
                "Danışman öğretmen(ler)" to danismanlar(v),
                "Kulübün teması" to EokulRehberi.kulupTemasi(v.kulup.ad).ad,
            )))
            add(Oge.Tablo(
                listOf("TARİH", "TEMA / ALT HEDEF", "AMAÇ", "YAPILACAK ETKİNLİKLER"),
                listOf(0.75f, 1.25f, 1.8f, 4f),
                satirlar.ifEmpty { listOf(listOf("—", "", "", "Plan henüz hazırlanmadı")) },
            ))
            add(Oge.Paragraf(Metin.duz(PROTOKOL, etiketleriKalin = true), boyut = 0.9f, ustBosluk = 0.3f))
            if (ayrintiSatirlari.isNotEmpty()) {
                add(Oge.AraBaslik("ETKİNLİKLERİN TEMA, ALT HEDEF, ZAMANLAMA, GEREKLİ KAYNAK VE GÜVENLİK ÖNLEMLERİ"))
                add(Oge.Tablo(
                    listOf("ZAMANLAMA", "ETKİNLİK", "TEMA / ALT HEDEF", "GEREKLİ KAYNAKLAR", "GÜVENLİK ÖNLEMLERİ"),
                    listOf(0.85f, 2f, 1.2f, 1.8f, 2f),
                    ayrintiSatirlari,
                ))
                add(Oge.Paragraf(Metin(kullanilan.map { listOf(Parca(it.kod + " ", kalin = true), Parca(it.metin)) }), boyut = 0.85f, ustBosluk = 0.3f))
            }
            add(Oge.Imza(
                listOf(Oge.Imza.blok("Sosyal Etkinlikler Kurul Başkanı", null)) +
                    ogretmenler(v).map { Oge.Imza.blok("Danışman Öğretmen", it.adSoyad) } +
                    listOf(Oge.Imza.blok("Öğrenci Kulübü Temsilcisi", t?.adSoyad)),
            ))
            add(Oge.Imza(listOf(Oge.Imza.blok("Okul Müdürü", v.profil?.mudur, listOf("OLUR", onayTarihi(v).format(KISA))))))
        })
    }

    /** EK 6 örnek planlarındaki "Protokol Etkinlikleri" sütununun karşılığı. */
    const val PROTOKOL = "Protokol etkinlikleri: Sosyal etkinlikler kurulunca kulüple ilişkilendirilen protokol etkinlikleri, " +
        "belirli gün ve haftalar, millî bayramlar ve okul temelli sosyal etkinlikler eylem planındaki uygun etkinlikler plana eklenir."

    private fun calismalar(metin: String) = metin.lines().map { it.trim().removePrefix("•").trim() }.filter { it.isNotEmpty() }

    /** Dar sütunda "DOĞA-ÇEVRE-TOPLUM" kelime ortasından bölünmesin diye son tireden alt satıra geçilir. */
    private fun temaAdi(t: EokulRehberi.Tema) = t.ad.uppercase(TR).replace("ÇEVRE-", "ÇEVRE-\n")

    /** Ayın temaları ve alt hedef kodları: "BİLİM\nB.4, B.5". */
    private fun temaMetni(a: List<EtkinlikAyrintisi.Ayrinti>): String =
        a.groupBy { it.tema }.entries.sortedBy { it.key.ordinal }.joinToString("\n") { (tema, l) ->
            temaAdi(tema) + "\n" + l.map { it.altHedef.kod }.distinct().sorted().joinToString(", ")
        }

    /** Dönem ve yıl sonu değerlendirmesi için: hangi tema ve alt hedefte kaç etkinlik yapıldı (kulüp içi işler hariç). */
    fun temaDagilimi(kulupAdi: String, e: List<KulupEtkinlik>): Oge.Tablo? {
        val o = e.filterNot { EokulRehberi.kulupIci(it.baslik) }.map { EokulRehberi.oneri(kulupAdi, it) }
        if (o.isEmpty()) return null
        val gruplar = o.groupBy { it.tema to it.altHedef }.entries
            .sortedWith(compareBy({ it.key.first.ordinal }, { it.key.second.kod }))
        return Oge.Tablo(
            listOf("TEMA", "ALT HEDEF", "ETKİNLİK SAYISI"),
            listOf(1.4f, 5f, 1.1f),
            gruplar.map { (k, l) -> listOf(k.first.ad, k.second.toString(), l.size.toString()) },
        )
    }

    /** Etkinliğin tarihi (plandan üretilen kayıt varsa), yoksa ayı. */
    private fun zamanlama(v: KulupVerisi, s: KulupPlanSatiri, baslik: String): String {
        val kayit = v.etkinlikler.firstOrNull { it.baslik.trim() == baslik && (it.planSatiriId == null || it.planSatiriId == s.id) }
        val yil = if (s.ay >= 9) v.yil.baslangic.year else v.yil.bitis.year
        return kayit?.tarih?.format(KISA) ?: "${ayAdi(s.ay)} $yil"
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
            ogeler += Oge.Satir("KULÜP TEMSİLCİSİ", Metin.duz(temsilci(v)?.let { "${ad(it.adSoyad)} (${it.sinif})" } ?: "—"))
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
        if (tur !is RaporTuru.Aylik) {
            temaDagilimi(v.kulup.ad, e)?.let { ogeler += Oge.AraBaslik("TEMA VE ALT HEDEFLERE GÖRE ETKİNLİKLER"); ogeler += it }
        }
        if (tur == RaporTuru.YilSonu && v.ogrenciler.isNotEmpty()) {
            ogeler += Oge.AraBaslik("KULÜP ÖĞRENCİLERİ")
            ogeler += Oge.Tablo(
                listOf("SIRA", "OKUL NO", "ADI SOYADI", "SINIFI", "GÖREVİ"),
                listOf(0.5f, 0.9f, 3f, 1f, 1.6f),
                siraliOgrenciler(v).mapIndexed { i, o -> listOf("${i + 1}", o.okulNo, ad(o.adSoyad), o.sinif, gorevDuzelt(o.gorev) ?: "Üye") },
            )
        }
        ogeler += Oge.Satir(if (tur is RaporTuru.Aylik) "DEĞERLENDİRME" else "DEĞERLENDİRME VE ÖNERİLER",
            Metin.duz(degerlendirme?.takeIf { it.isNotBlank() } ?: varsayilanDegerlendirme(v, tur)))
        ogeler += imza(v, tarih)
        return Belge(ogeler)
    }

    // ------------------------------------------------------------------ öğrenci listesi (Md. 16/a)

    fun ogrenciListesi(v: KulupVerisi): Belge {
        val tarih = onayTarihi(v)
        return Belge(listOf(
            Oge.Baslik(okul(v), "KULÜP VE TOPLUM HİZMETİNE KATILAN ÖĞRENCİ LİSTESİ", "${v.yil.ad} Eğitim-Öğretim Yılı"),
            Oge.Izgara(listOf(
                "Kulüp" to v.kulup.ad,
                "Danışman öğretmen(ler)" to danismanlar(v),
                "Öğrenci sayısı" to v.ogrenciler.size.toString(),
            )),
            Oge.Tablo(
                listOf("SIRA", "OKUL NO", "ADI SOYADI", "SINIFI", "KULÜPTEKİ GÖREVİ"),
                listOf(0.5f, 0.9f, 3f, 1f, 1.6f),
                siraliOgrenciler(v).mapIndexed { i, o -> listOf("${i + 1}", o.okulNo, ad(o.adSoyad), o.sinif, gorevDuzelt(o.gorev) ?: "Üye") }
                    .ifEmpty { listOf(listOf("", "", "Öğrenci eklenmedi", "", "")) },
            ),
            Oge.Paragraf(Metin.duz("Yukarıda adı geçen öğrenciler ${v.yil.ad} eğitim-öğretim yılında ${v.kulup.ad} çalışmalarına ve " +
                "kulübün toplum hizmeti çalışmalarına katılacaktır. Millî Eğitim Bakanlığı Eğitim Kurumları Sosyal Etkinlikler " +
                "Yönetmeliğinin 16 ncı maddesinin (a) bendi gereğince sosyal etkinlikler kuruluna sunulur."), ustBosluk = 4f),
            Oge.Imza(ogretmenler(v).map { Oge.Imza.blok("Danışman Öğretmen", it.adSoyad, listOf(tarih.format(KISA))) }),
        ))
    }

    // ------------------------------------------------------------------ toplantı tutanakları (Md. 17/b, Md. 20)

    /** Bir kulüp toplantısı: her ayın ilk kulüp gününde o ayın çalışmaları görüşülür. */
    data class Toplanti(val no: Int, val tarih: LocalDate, val ay: Int, val gundem: List<String>, val gorusmeler: String, val kararlar: List<String>, val katilan: Int)

    fun toplantilar(v: KulupVerisi): List<Toplanti> {
        val t = temsilci(v)
        val tAd = t?.let { "${ad(it.adSoyad)} (${it.sinif})" } ?: BOS
        val plan = v.plan.groupBy { it.ay }
        val sonuc = mutableListOf<Toplanti>()
        for (ay in KulupPlanUretici.AYLAR) {
            val ayinEtkinlikleri = v.etkinlikler.filter { it.tarih.monthValue == ay && it.tarih in v.yil.baslangic..v.yil.bitis }
            val tarih = ayinEtkinlikleri.minOfOrNull { it.tarih } ?: continue
            val calismalar = plan[ay].orEmpty().flatMap { it.etkinlik.lines() }.map { it.trim().removePrefix("•").trim() }
                .filter { it.isNotEmpty() && it != KulupPlanUretici.TEMSILCI_SECIMI }
            val gunler = plan[ay].orEmpty().flatMap { it.belirliGun.lines() }.map { it.trim() }.filter { it.isNotEmpty() }
            val katilan = ayinEtkinlikleri.filter { it.tarih == tarih }.maxOfOrNull { it.katilimciSayisi }?.takeIf { it > 0 } ?: v.ogrenciler.size
            val ayAd = ayAdi(ay)
            val ilk = sonuc.isEmpty()
            val gundem = mutableListOf("Açılış ve yoklama")
            val kararlar = mutableListOf<String>()
            val gorusmeler: String
            if (ilk) {
                gundem += listOf(
                    "Kulübün amacı ve çalışma esaslarının açıklanması",
                    "Kulüp temsilcisinin seçilmesi ve görev dağılımı",
                    "Yıllık çalışma planının (EK-7/b) ve toplum hizmeti çalışmalarının görüşülmesi",
                )
                gorusmeler = "Danışman öğretmen kulübün amacını, çalışma esaslarını ve kulüp temsilcisinin görevlerini açıkladı. " +
                    "Temsilcilik için aday olan öğrenciler belirlendi; kulüp üyelerinin katılımıyla yapılan seçim sonucunda $tAd kulüp temsilcisi seçildi. " +
                    "Yıllık çalışma planı, sosyal etkinlikler kurulunca kulübe verilen belirli gün ve haftalar ile toplum hizmeti " +
                    "çalışmaları öğrencilerle birlikte görüşüldü."
                kararlar += "$tAd kulüp temsilcisi olarak seçilmiştir."
                kararlar += "Yıllık çalışma planının (EK-7/b) danışman öğretmen tarafından okul müdürünün onayına sunulmasına,"
                kararlar += "Kulüp ve toplum hizmetine katılan öğrenci listesinin sosyal etkinlikler kuruluna verilmesine,"
                kararlar += "Kulüp dışı etkinlik ve toplum hizmeti çalışmaları için veli izin belgelerinin alınmasına,"
            } else {
                gundem += "Önceki ayın çalışmalarının değerlendirilmesi"
                gundem += "$ayAd ayı çalışmalarının planlanması ve görev dağılımı"
                gorusmeler = (if (t != null) "Kulüp temsilcisi ${ad(t.adSoyad)} toplantıyı açtı." else "Toplantı danışman öğretmen tarafından açıldı.") +
                    " Bir önceki ayda yapılan çalışmalar değerlendirildi. $ayAd ayında yıllık çalışma planında yer alan çalışmalar " +
                    "görüşüldü; görev alacak öğrenciler belirlenerek görev dağılımı danışman öğretmene bildirildi."
            }
            if (calismalar.isNotEmpty()) kararlar += "$ayAd ayında şu çalışmaların yapılmasına: " + calismalar.joinToString("; ") + ","
            if (gunler.isNotEmpty()) kararlar += "Belirli gün ve haftalarda kulübe verilen görevlerin yerine getirilmesine: " + gunler.joinToString("; ") + ","
            kararlar += "Çalışmalarla ilgili belgelerin kulüp temsilcisi tarafından kulüp dosyasında saklanmasına oy birliği ile karar verilmiştir."
            gundem += "Dilek ve temenniler"
            sonuc += Toplanti(sonuc.size + 1, tarih, ay, gundem, gorusmeler, kararlar, katilan)
        }
        return sonuc
    }

    fun tutanaklar(v: KulupVerisi): Belge {
        val t = temsilci(v)
        val ogeler = mutableListOf<Oge>()
        val liste = toplantilar(v)
        liste.forEachIndexed { i, x ->
            if (i > 0) ogeler += Oge.SayfaSonu
            ogeler += Oge.Baslik(okul(v), "${v.kulup.ad.uppercase(TR)} TOPLANTI TUTANAĞI", "Karar defteri · ${v.yil.ad} Eğitim-Öğretim Yılı")
            ogeler += Oge.Izgara(listOf(
                "Toplantı no" to x.no.toString(),
                "Tarih" to x.tarih.format(KISA),
                "Toplantıya katılan" to "${x.katilan} öğrenci, danışman öğretmen",
            ))
            ogeler += Oge.Satir("GÜNDEM", Metin.duz(x.gundem.mapIndexed { n, g -> "${n + 1}. $g" }.joinToString("\n")))
            ogeler += Oge.Satir("GÖRÜŞMELER", Metin.duz(x.gorusmeler))
            ogeler += Oge.Satir("KARARLAR", Metin.duz(x.kararlar.mapIndexed { n, k -> "${n + 1}. $k" }.joinToString("\n")))
            ogeler += Oge.Imza(
                ogretmenler(v).map { Oge.Imza.blok("Danışman Öğretmen", it.adSoyad) } +
                    listOf(Oge.Imza.blok("Kulüp Temsilcisi", t?.adSoyad)),
            )
        }
        if (liste.isEmpty()) {
            ogeler += Oge.Baslik(okul(v), "${v.kulup.ad.uppercase(TR)} TOPLANTI TUTANAKLARI", "${v.yil.ad} Eğitim-Öğretim Yılı")
            ogeler += Oge.Paragraf(Metin.duz("Henüz kulüp etkinliği yok; tutanaklar yıllık plan ve etkinlik kayıtlarından hazırlanır."))
        }
        return Belge(ogeler)
    }

    // ------------------------------------------------------------------ belgeler (EK-1, EK-2)

    enum class BelgeTuru(val baslik: String) { KATILIM("SOSYAL ETKİNLİK KATILIM BELGESİ"), BASARI("SOSYAL ETKİNLİK BAŞARI BELGESİ") }

    /** Belgelerin tarihi: ders yılının son günü (bugün daha önceyse yine son gün; belgeler yıl sonunda verilir). */
    fun belgeTarihi(v: KulupVerisi): LocalDate = v.yil.bitis

    /** Her öğrenciye ayrı sayfada EK-1 ya da EK-2 belgesi. T.C. kimlik no ve belge no okulda elle yazılır. */
    fun belgeler(v: KulupVerisi, tur: BelgeTuru, ogrenciler: List<KulupOgrencisi>): Belge {
        val ogeler = mutableListOf<Oge>()
        val tarih = belgeTarihi(v).format(KISA)
        val okulAdi = v.profil?.okulAdi.orEmpty().ifBlank { BOS }
        ogrenciler.sortedWith(compareBy({ OgrenciListesi.sinifSirasi(it.sinif) }, { it.okulNo.toIntOrNull() ?: Int.MAX_VALUE }, { it.adSoyad }))
            .forEachIndexed { i, o ->
                if (i > 0) ogeler += Oge.SayfaSonu
                ogeler += Oge.Paragraf(Metin(listOf(listOf(Parca("Belge No : $BOS")), listOf(Parca("Tarihi : $tarih")))), Hiza.SAG, ustBosluk = 30f)
                ogeler += Oge.Paragraf(Metin(listOf(listOf(Parca(tur.baslik, kalin = true)))), Hiza.ORTA, boyut = 2f, ustBosluk = 40f)
                ogeler += Oge.Paragraf(Metin(listOf(
                    "T.C. Kimlik No" to BOS, "Adı ve Soyadı" to ad(o.adSoyad), "Okulun Adı" to okulAdi, "Sınıfı" to o.sinif, "Okul No" to o.okulNo,
                ).map { (e, d) -> listOf(Parca("$e : ", kalin = true), Parca(d.ifBlank { BOS })) }), Hiza.SOL, boyut = 1.25f, ustBosluk = 40f)
                val neden = when (tur) {
                    BelgeTuru.KATILIM -> "${v.yil.ad} eğitim-öğretim yılında ${v.kulup.ad} çalışmalarına katılımından dolayı"
                    BelgeTuru.BASARI -> "${v.yil.ad} eğitim-öğretim yılında ${v.kulup.ad} çalışmaları alanında gösterdiği başarıdan dolayı"
                }
                ogeler += Oge.Paragraf(Metin.duz("Millî Eğitim Bakanlığı Sosyal Etkinlikler Yönetmeliğinin ilgili hükümlerince $neden bu belge verilmiştir."),
                    Hiza.IKI_YANA, boyut = 1.25f, ustBosluk = 30f)
                ogeler += Oge.Imza(listOf(listOf(""), listOf(""), Oge.Imza.blok("Okul Müdürü", v.profil?.mudur)))
            }
        if (ogeler.isEmpty()) ogeler += Oge.Paragraf(Metin.duz("Belge verilecek öğrenci seçilmedi."))
        return Belge(ogeler)
    }

    // ------------------------------------------------------------------ veli izin belgesi (EK-5)

    /** Her öğrenci için EK-5 Veli İzin Belgesi; sayfada iki belge (kesme çizgisiyle). */
    fun veliIzinleri(v: KulupVerisi): Belge {
        val ogeler = mutableListOf<Oge>()
        val bas = onayTarihi(v).format(KISA)
        val bit = v.yil.bitis.format(KISA)
        siraliOgrenciler(v).sortedWith(compareBy({ OgrenciListesi.sinifSirasi(it.sinif) }, { it.okulNo.toIntOrNull() ?: Int.MAX_VALUE }))
            .forEachIndexed { i, o ->
                if (i > 0 && i % 2 == 0) ogeler += Oge.SayfaSonu
                if (i % 2 == 1) ogeler += Oge.Paragraf(Metin.duz("- - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -"),
                    Hiza.ORTA, ustBosluk = 12f)
                ogeler += Oge.Paragraf(Metin(listOf(listOf(Parca("VELİ İZİN BELGESİ", kalin = true)))), Hiza.ORTA, boyut = 1.5f, ustBosluk = if (i % 2 == 0) 10f else 14f)
                ogeler += Oge.Paragraf(Metin.duz("Velisi bulunduğum ${o.sinif.ifBlank { "……" }} sınıfı ${o.okulNo.ifBlank { "……" }} numaralı ${ad(o.adSoyad)} isimli " +
                    "öğrencinin $bas – $bit tarihleri arasında planlanan ${v.kulup.ad} çalışmalarına ve toplum hizmetine katılmasında " +
                    "herhangi bir sakınca görmediğimi bildiririm.        …… / …… / 20……"), Hiza.IKI_YANA, boyut = 1.1f, ustBosluk = 10f)
                ogeler += Oge.Imza(listOf(listOf(""), Oge.Imza.blok("Veli", null)))
                ogeler += Oge.Paragraf(Metin(listOf("Adres", "Tel", "e-Posta").map { listOf(Parca("$it : ", kalin = true), Parca("……………………………………………………………………")) }),
                    Hiza.SOL, boyut = 1.05f, ustBosluk = 4f)
            }
        if (ogeler.isEmpty()) ogeler += Oge.Paragraf(Metin.duz("Kulübe öğrenci eklenmedi."))
        return Belge(ogeler)
    }

    fun dosyaAdi(v: KulupVerisi, belge: String): String =
        "${v.kulup.ad} - $belge".replace(Regex("""[\\/:*?"<>|]"""), "-")

    // ------------------------------------------------------------------ yardımcılar

    /** Eylül = 0 … Haziran = 9 (yaz ayları sona). */
    fun ayinSirasi(ay: Int): Int = (ay + 3) % 12

    private fun okul(v: KulupVerisi) = v.profil?.okulAdi.orEmpty().uppercase(TR)

    private fun danismanlar(v: KulupVerisi) = v.ogretmenler.joinToString(", ") { ad(it.adSoyad) }

    /** Belgelerde ad yazımı: "Ayşe YILMAZ". */
    private fun ad(s: String) = AdBicimi.duzelt(s)

    private fun madde(metin: String) = metin.lines().map { it.trim() }.filter { it.isNotEmpty() }
        .joinToString("\n") { if (it.startsWith("•")) it else "• $it" }

    private fun donemMetni(tur: RaporTuru, a: ClosedRange<LocalDate>): String = when (tur) {
        is RaporTuru.Aylik -> tur.ay.format(AY_YIL).replaceFirstChar { it.titlecase(TR) }
        else -> "${a.start.format(AY_YIL)} – ${a.endInclusive.format(AY_YIL)}"
    }

    private fun siraliOgrenciler(v: KulupVerisi) = v.ogrenciler.sortedWith(
        compareBy<KulupOgrencisi>({ GOREVLER.indexOf(gorevDuzelt(it.gorev)).let { i -> if (i < 0) GOREVLER.size else i } }, { OgrenciListesi.sinifSirasi(it.sinif) }, { it.adSoyad })
    )

    fun temsilci(v: KulupVerisi): KulupOgrencisi? = v.ogrenciler.firstOrNull { gorevDuzelt(it.gorev) == TEMSILCI }

    private fun ogretmenler(v: KulupVerisi) =
        v.ogretmenler.ifEmpty { listOf(KulupOgretmeni(kulupId = v.kulup.id, adSoyad = v.profil?.ogretmen.orEmpty())) }

    /** "… LİSESİ MÜDÜRLÜĞÜ" (EK-7/b başlığı). */
    private fun mudurluk(v: KulupVerisi): String {
        val o = okul(v)
        return if (o.isBlank() || o.endsWith("MÜDÜRLÜĞÜ")) o else "$o MÜDÜRLÜĞÜ"
    }

    /** Planın onay tarihi: ders yılının başından sonraki ilk kulüp etkinliği (ya da ders yılı başı). */
    fun onayTarihi(v: KulupVerisi): LocalDate =
        v.etkinlikler.map { it.tarih }.filter { it >= v.yil.baslangic }.minOrNull() ?: v.yil.baslangic

    private fun imza(v: KulupVerisi, tarih: LocalDate): Oge.Imza {
        return Oge.Imza(
            ogretmenler(v).map { Oge.Imza.blok("Danışman Öğretmen", it.adSoyad) } +
                listOf(Oge.Imza.blok("Okul Müdürü", v.profil?.mudur, listOf("UYGUNDUR", tarih.format(KISA)))),
        )
    }
}
