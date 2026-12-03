package com.okulevrak.app.kulup

import com.okulevrak.app.belge.AdBicimi
import com.okulevrak.app.data.model.KulupEtkinlik
import com.okulevrak.app.data.pansiyon.TrMetin
import java.time.format.DateTimeFormatter

/**
 * e-Okul "Sosyal Etkinlik Girişi › Okul Etkinlikleri › Sosyal Etkinlik Tanımlama" ekranının alan alan nasıl
 * doldurulacağına dair öneriler.
 *
 * Kaynaklar: Türkiye Yüzyılı Maarif Modeli Okul Temelli Sosyal Etkinlikler Eylem Planı Kılavuzu (5 tema, 26 alt hedef,
 * temalara göre kulüpler) ve e-Okul Sosyal Etkinlik Modülü Uygulama Kılavuzu (TEGM, 2024: etkinlik kategorileri,
 * temsil ve etkinlik düzeyleri, Sosyal Etkinlik Tamamlama onayı). Öneriler kural tabanlıdır; öğretmen ekranda
 * en uygun seçeneği kendisi seçer.
 */
object EokulRehberi {
    private val TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    data class AltHedef(val kod: String, val metin: String) {
        override fun toString() = "$kod $metin"
    }

    enum class Tema(val ad: String, val altHedefler: List<AltHedef>) {
        KULTUR("Kültür Dünyamız", listOf(
            AltHedef("KD.1", "Kültürel değerlere yönelik farkındalık oluşturma çalışmaları yapılacaktır."),
            AltHedef("KD.2", "Somut kültürel mirasın öğrenilmesine yönelik etkinlikler düzenlenecektir."),
            AltHedef("KD.3", "Somut olmayan kültürel mirasın aktarımına yönelik etkinlikler yürütülecektir."),
            AltHedef("KD.4", "Öğrencilerin tarihî mirası tanıyarak geçmişle bağ kurmalarını ve sosyal hayata uyum becerilerini geliştirmelerini amaçlayan etkinlikler düzenlenecektir."),
            AltHedef("KD.5", "Öğrencilerin millî ve evrensel kültür değerlerinden ilham alarak özgün eserler üretmeleri teşvik edilecek, bu eserlerin sergilenmesi sağlanacaktır."),
        )),
        SANAT("Sanat", listOf(
            AltHedef("S.1", "Öğrencilerin geleneksel sanatları tanımaları, tanıtmaları ve bu sanatlarla ilgili etkinlikler yapmaları sağlanacaktır."),
            AltHedef("S.2", "Öğrencilerin sanatçılar ve zanaatkârlarla etkileşimlerini artırmaya yönelik etkinlikler düzenlenecektir."),
            AltHedef("S.3", "Öğrencilerin sahne sanatlarına katılımı artırılacaktır."),
            AltHedef("S.4", "Öğrencilerin sosyal etkinlikler aracılığıyla sanatı bir araç olarak kullanabilecekleri sosyal sorumluluk projeleri ve etkinlikler düzenlenecektir."),
            AltHedef("S.5", "Öğrencilerin sanatın farklı alanları aracılığıyla kendilerini ifade etme becerilerini geliştirecek etkinlikler düzenlenecektir."),
        )),
        SPOR("Spor", listOf(
            AltHedef("SP.1", "Öğrencilerin düzenli fiziksel aktivite ve sağlıklı yaşam alışkanlıkları kazanmaları amacıyla etkinlikler düzenlenecektir."),
            AltHedef("SP.2", "Öğrencilerin sosyal ve duygusal becerilerinin geliştirilmesine katkı sağlayacak spor etkinlikleri gerçekleştirilecektir."),
            AltHedef("SP.3", "Kapsayıcı spor ortamlarının yaygınlaştırılması sağlanacaktır."),
            AltHedef("SP.4", "Geleneksel sporların tanıtımı yapılacak ve bu sporlara katılımın artırılması sağlanacaktır."),
            AltHedef("SP.5", "Öğrencilerin çeşitli spor aktiviteleri aracılığıyla adil oyun anlayışı ile etik değerler kazanmaları ve bu değerleri günlük yaşamlarına aktarmalarına yönelik çalışmalar yapılacaktır."),
        )),
        BILIM("Bilim", listOf(
            AltHedef("B.1", "Öğrencilerin bilim etiği ve araştırma sorumluluğu bilincini artırmaya yönelik etkinlikler düzenlenecektir."),
            AltHedef("B.2", "Öğrencilerin bilimsel araştırma, yöntem, teknik ve becerilerinin artırılmasına yönelik etkinlikler gerçekleştirilecektir."),
            AltHedef("B.3", "Harezmi Eğitim Modeli ile çok boyutlu düşünme becerileri desteklenecektir."),
            AltHedef("B.4", "Öğrencilerin analitik ve eleştirel düşünme becerilerini geliştirmelerine yönelik etkinlikler düzenlenecektir."),
            AltHedef("B.5", "Öğrencilerin dijital okuryazarlık becerilerinin gelişmesine katkı sağlanarak yenilikçi projeler hazırlamaları teşvik edilecektir."),
        )),
        DOGA("Doğa-Çevre-Toplum", listOf(
            AltHedef("DÇT.1", "Öğrencilere doğanın bir emanet olduğu anlayışının kazandırılması, muhtemel sorunlara karşı önleyici bir tutum benimsetilmesi ve sosyal sorumluluk bilincinin geliştirilmesi amacıyla etkinlikler düzenlenecektir."),
            AltHedef("DÇT.2", "Öğrencilerin çevre sorunlarına duyarlılıklarının artırılması ve sürdürülebilir yaşam konusunda sorumluluk bilinçlerinin geliştirilmesi amacıyla etkinlikler düzenlenecektir."),
            AltHedef("DÇT.3", "Öğrencilerin geri dönüşüm, atık yönetimi, enerji tasarrufu ve doğa dostu yaşam alışkanlıklarında sorumluluk üstlenmelerini sağlayacak etkinlikler düzenlenecektir."),
            AltHedef("DÇT.4", "Öğrencilerin ilk yardım ve güvenli davranışlar konusunda bilgi, beceri ve farkındalık kazanmalarına yönelik etkinlikler düzenlenecektir."),
            AltHedef("DÇT.5", "Öğrencilerde afet bilinci oluşturulması amacıyla etkinlikler düzenlenecektir."),
            AltHedef("DÇT.6", "Disiplinler arası çevre ve toplum bilinci projeleri geliştirilecektir."),
        ));

        fun hedef(kod: String) = altHedefler.first { it.kod == kod }
    }

    /** Kılavuzdaki tema-kulüp eşleşmesi (5.1–5.6); kulüp adı sadeleştirilerek aranır. */
    fun kulupTemasi(kulupAdi: String): Tema {
        val s = TrMetin.sade(kulupAdi)
        fun has(vararg k: String) = k.any { it in s }
        return when {
            has("KIZILAY", "YESILAY", "BEYAZAY", "AFET", "SIFIR ATIK", "TABIAT", "CEVRE", "TRAFIK", "ILK YARDIM", "IYILIK",
                "NEZAKET", "DEMOKRASI", "INSAN HAK", "DIPLOMASI", "MESLEK", "YASAM BECERI") -> Tema.DOGA
            has("SAGLIKLI YASAM", "SPOR", "HALK OYUN", "IZCILIK", "DOGA SPOR", "AKIL VE ZEKA", "SATRANC", "COCUK OYUN") -> Tema.SPOR
            has("MEDYA", "OKURYAZAR", "DIJITAL", "SIBERAY", "BILIM", "TEKNOLOJI", "MATEMATIK", "PROJE", "YAPAY ZEKA", "ANALOJI",
                "TASARIM", "MUHENDIS", "HAVACILIK", "UZAY", "GIRISIM", "SOSYAL BILIM", "ROBOT", "KODLAMA") -> Tema.BILIM
            has("FOTOGRAF", "FILM", "GORSEL SANAT", "RESIM", "MUZIK", "SAHNE", "TIYATRO", "GELENEKLI SANAT", "EDEBIYAT", "YAZARLIK", "SANAT") -> Tema.SANAT
            else -> Tema.KULTUR // Tarih ve Kültürel Miras, Kültür ve Yayıncılık, Medeniyet, Münazara, Gezi, Ahilik…
        }
    }

    /** Millî gün ve haftalar (sade metinde rakamlar silindiği için tarihli günler ayrıca aranır). */
    private val MILLI = listOf("ANMA ", "BAYRAM", "ATATURK", "CANAKKALE", "ISTIKLAL", "CUMHURIYET", "ZAFER", "SEHIT", "MILLI BIRLIK")
    private val MILLI_GUN = listOf("15 TEMMUZ", "29 EKİM", "10 KASIM", "12 MART", "18 MART", "23 NİSAN", "19 MAYIS", "30 AĞUSTOS")

    /** Kelime başından eşleşme: "ETIK" "ESTETIK"i, "E OKUL" "VE OKUL"u yakalamaz; sonu boşluklu anahtar tam kelimedir. */
    private fun icerir(sade: String, vararg anahtar: String): Boolean = " $sade ".let { m -> anahtar.any { " $it" in m } }

    private fun milliGun(baslik: String): Boolean =
        icerir(TrMetin.sade(baslik), *MILLI.toTypedArray()) || baslik.uppercase(TrMetin.TR).let { b -> MILLI_GUN.any { it in b } }

    /** Kulüp içi toplantı ve evrak işleri: sosyal etkinlik olarak e-Okul'a işlenmesi gerekmez. */
    fun kulupIci(baslik: String): Boolean {
        val s = TrMetin.sade(baslik)
        return icerir(s, "TEMSILCI", "YILLIK CALISMA PLAN", "OGRENCI LISTESI", "FAALIYET RAPOR", "E OKUL", "CALISMA TAKVIM",
            "DEGERLENDIRIL", "BELGELERININ", "PLANA YANSITIL") || icerir(s, "KULUBUN TANITIL") && icerir(s, "KAYD")
    }

    data class Alan(val ad: String, val deger: String, val not: String? = null)

    data class Oneri(val tema: Tema, val altHedef: AltHedef, val kategori: String?, val duzey: String)

    fun oneri(kulupAdi: String, e: KulupEtkinlik): Oneri {
        val s = TrMetin.sade(e.baslik + " " + e.aciklama)
        val b = TrMetin.sade(e.baslik)
        fun has(vararg k: String) = icerir(s, *k)
        val th = e.toplumHizmetiSaati > 0
        val kulupTema = kulupTemasi(kulupAdi)
        val tema = when {
            th && kulupTema != Tema.SANAT -> Tema.DOGA // sosyal sorumluluk çalışması: DÇT.1 (sanatla yapılıyorsa S.4)
            milliGun(e.baslik) -> Tema.KULTUR
            else -> kulupTema
        }
        val kod = when (tema) {
            Tema.BILIM -> when {
                has("ETIK", "KAYNAK GOSTER", "INTIHAL", "TELIF", "BASIN OZGURLUG") -> "B.1"
                has("HAREZMI", "DISIPLINLER ARASI") -> "B.3"
                has("COZUMLE", "DOGRULA", "TEYIT", "DEZENFORMASYON", "YALAN HABER", "GUVENILIR", "KARSILASTIR", "IKNA", "TARTISMA",
                    "ELESTIREL", "ANALIZ", "PROBLEM", "MANTIK", "ALGORITMA") -> "B.4"
                has("ARASTIRMA", "ANKET", "ROPORTAJ", "BILGI ARAMA", "VERI ", "VERILER", "DENEY", "GOZLEM") -> "B.2"
                has("DIJITAL", "INTERNET", "SOSYAL MEDYA", "VIDEO", "PODCAST", "RADYO", "AFIS", "BULTEN", "PANO", "BROSUR", "ARSIV",
                    "SERGI", "FILM", "MEDYA", "YAZILIM", "KODLAMA", "PROJE") -> "B.5"
                else -> "B.4"
            }
            Tema.DOGA -> when {
                has("AFET", "DEPREM", "YANGIN") -> "DÇT.5"
                has("ILK YARDIM", "TRAFIK", "GUVENLI DAVRAN") -> "DÇT.4"
                has("GERI DONUSUM", "ATIK", "ENERJI", "TASARRUF") -> "DÇT.3"
                has("CEVRE", "DOGA", "AGAC", "FIDAN", "SURDURULEBILIR") && !th -> "DÇT.2"
                has("DISIPLINLER ARASI") -> "DÇT.6"
                else -> "DÇT.1"
            }
            Tema.KULTUR -> when {
                has("GEZI", "MUZE", "OREN", "TARIHI MEKAN") -> "KD.2"
                has("GELENEK", "EL SANAT", "MASAL", "HALK KULTUR") -> "KD.3"
                has("SERGI", "ESER", "SIIR", "YARISMA") -> "KD.5"
                has("TARIH", "SEHIT", "CANAKKALE", "15 TEMMUZ") -> "KD.4"
                else -> "KD.1"
            }
            Tema.SANAT -> when {
                th || has("SOSYAL SORUMLULUK") -> "S.4"
                has("TIYATRO", "DRAMA", "SAHNE", "MUZIK", "KONSER", "DINLETI", "KORO") -> "S.3"
                has("EBRU", "HAT ", "MINYATUR", "TEZHIP", "GELENEK") -> "S.1"
                has("SANATCI", "ZANAAT", "KONUK") -> "S.2"
                else -> "S.5"
            }
            Tema.SPOR -> when {
                has("ADIL OYUN", "FAIR PLAY", "ETIK") -> "SP.5"
                has("GELENEKSEL", "ATA SPOR", "OKCULUK", "GURES", "CIRIT") -> "SP.4"
                has("ENGELLI", "KAPSAYICI", "PARALIMPIK") -> "SP.3"
                has("TURNUVA", "TAKIM", "LIDER", "SATRANC", "ZEKA") -> "SP.2"
                else -> "SP.1"
            }
        }
        val kategori = when {
            th -> when {
                has("BAGIS", "YARDIM", "KAMPANYA") && has("KITAP", "KUTUPHANE", "MATERYAL") ->
                    "Sanat, Kültür ve Bilim İmkânlarının ve Kültürünün Geliştirilmesine Yönelik Çalışmalar"
                has("BAGIS", "YARDIM", "DAYANISMA") -> "Toplumsal Refah ve Eşitliği Sağlamaya Yönelik Çalışmalar"
                has("YASLI", "ENGELLI", "HUZUREVI", "DEZAVANTAJ") -> "Dezavantajlı Bireylerin Toplumsal Entegrasyonuna Yönelik Çalışmalar"
                has("AILE", "VELI") -> "Velilerin ve Diğer Paydaşların Okulla İş Birliğini Artırmaya Yönelik Çalışmalar"
                has("CEVRE", "DOGA", "AGAC", "TARIHI") -> "Tarihi ve Doğal Çevrenin Korunması ve Geliştirilmesine Yönelik Çalışmalar"
                has("TRAFIK") -> "Trafik Kuralları ve Güvenliğine Yönelik Çalışmalar"
                has("SPOR", "SAGLIK") -> "Spor ve Sağlık Kültürünün Geliştirilmesine Yönelik Çalışmalar"
                else -> "Toplumsal Bilinci Geliştirmeye Yönelik Çalışmalar"
            }
            tema == Tema.BILIM -> when {
                icerir(b, "FUAR") -> "Bilim Fuarları"
                icerir(b, "SENLIK", "SERGI", "BILIM SENLIG") -> "Bilim Şenlikleri"
                has("ZEKA", "AKIL OYUN", "MANTIK OYUN", "SATRANC") -> "Zekâ Oyunları"
                has("SOYLESI", "SEMINER", "KONFERANS", "PANEL", "SUNUM") -> "Bilimsel Toplantılar"
                "MATEMATIK" in TrMetin.sade(kulupAdi) || has("MATEMATIK", "GEOMETRI", "FEN", "MUHENDIS", "DENEY") ->
                    "Fen, Teknoloji, Mühendislik ve Matematik Alanlarına Yönelik Uygulamalar"
                else -> "Bilişim Teknolojilerine Yönelik Uygulamalar"
            }
            else -> null
        }
        val duzey = when {
            has("BROSUR", "AFIS", "BULTEN", "DERGI", "VIDEO", "PODCAST", "PANO", "POSTER", "MATERYAL", "MAKET", "ARSIV", "SERGI",
                "TASARIM", "ICERIK", "FILM CEK") -> "Ürün Ortaya Koyma"
            has("SUNUM", "MUNAZARA", "DRAMA", "TIYATRO", "SUNUCU", "ROPORTAJ", "BILGILENDIRME CALISMA", "DINLETI") -> "Performans Gösterme"
            else -> "Katılım"
        }
        return Oneri(tema, tema.hedef(kod), kategori, duzey)
    }

    /** e-Okul'a yazılacak kısa etkinlik adı: "Toplum hizmeti:" öneki atılır, en çok 100 karakter. */
    fun etkinlikAdi(baslik: String): String {
        val a = baslik.removePrefix("Toplum hizmeti:").trim().replaceFirstChar { it.titlecase(TrMetin.TR) }
        if (a.length <= 100) return a
        val kes = a.take(100).substringBeforeLast(' ')
        return kes.trimEnd(',', ';', ':', ' ')
    }

    /** Sosyal Etkinlik Tanımlama ekranındaki sıraya göre alanlar ve önerilen değerler. */
    fun alanlar(v: KulupVerisi, e: KulupEtkinlik): List<Alan> {
        val o = oneri(v.kulup.ad, e)
        val tarih = e.tarih.format(TARIH)
        val ogretmenler = v.ogretmenler.joinToString(", ") { AdBicimi.duzelt(it.adSoyad) }.ifBlank { "Kendinizi seçin" }
        return buildList {
            add(Alan("Etkinlik Türü", "Okul Etkinliği"))
            add(Alan("Etkinlik Teması", o.tema.ad,
                if (o.tema != kulupTemasi(v.kulup.ad)) "Kulübünüz ${kulupTemasi(v.kulup.ad).ad} temasında; bu çalışmanın konusu ${o.tema.ad} temasına daha uygun." else null))
            add(Alan("Alt Hedef", o.altHedef.toString()))
            add(Alan("Etkinlik Kategorisi", o.kategori ?: "Çalışmanın konusuna en yakın kategori",
                if (o.kategori != null) "Listede bu ad yoksa en yakın olanı seçin." else null))
            add(Alan("Etkinlik Adı", etkinlikAdi(e.baslik)))
            add(Alan("Etkinliği Düzenleyen Kulüp(ler)", v.kulup.ad))
            add(Alan("Etkinliği Düzenleyen Öğretmen(ler)", ogretmenler))
            add(Alan("Başlangıç / Bitiş Tarihi", "$tarih – $tarih"))
            if (e.toplumHizmetiSaati > 0) add(Alan("Süre", "${e.toplumHizmetiSaati} saat", "Ekranda süre/saat alanı varsa yazın; yoksa açıklamaya ekleyin."))
            add(Alan("Öğrenci seçimi", "Öğrenci Kulübü: ${v.kulup.ad}" +
                (e.katilimciSayisi.takeIf { it > 0 }?.let { " → katılan $it öğrenciyi işaretleyin" } ?: " → katılan öğrencileri işaretleyin")))
            add(Alan("Temsil Düzeyi", "Okul İçi"))
            add(Alan("Etkinlik Düzeyi", o.duzey,
                when (o.duzey) {
                    "Katılım" -> "Ürün hazırlayan ya da sunum yapan öğrenciler için \"Ürün Ortaya Koyma\" / \"Performans Gösterme\" seçilebilir."
                    else -> "Yalnızca izleyen ya da yardım eden öğrenciler için \"Katılım\" seçin."
                }))
        }
    }

    /** Sekmenin başındaki genel tarif. */
    val GENEL: List<String> = listOf(
        "e-Okul › Öğrenci Sosyal Etkinlik ve Sosyal Sorumluluk Çalışmaları › Sosyal Etkinlik Girişi › OKUL ETKİNLİKLERİ sekmesi.",
        "Her çalışma için \"Sosyal Etkinlik Tanımlama\" bir kez doldurulur. Aşağıdaki kartta \"Nasıl işlenir?\"e dokunun: alanlar ekrandaki sırayla, sizin kulübünüze göre yazılıdır.",
        "Kaydedince etkinlik soldaki \"Okul Etkinlikleri\" listesine eklenir. Aynı etkinliği ikinci kez tanımlamayın; öğrenci eklemek için listeden açın.",
        "\"Onay\" sütunu: Sosyal etkinlikler kurulu başkanı (müdür yardımcısı) \"Sosyal Etkinlik Tamamlama\" ekranından onaylar. Reddedilirse nedeni yazılır; düzeltip yeniden kaydedin.",
        "\"Derece Alma\" yalnızca ilçe, il ve ulusal yarışmalarda alınan dereceler içindir; belgesi EBYS'ye yüklenip EBYS tarih ve sayısı girilir. Okul içi yarışmalar \"Ürün Ortaya Koyma\" ya da \"Performans Gösterme\" olarak işlenir.",
        "Tema ve alt hedefler Maarif Modeli Sosyal Etkinlikler Eylem Planı Kılavuzundandır (5 tema, 26 alt hedef). Öneriler yol göstericidir; ekranda daha uygun bir seçenek görürseniz onu seçin.",
    )
}
