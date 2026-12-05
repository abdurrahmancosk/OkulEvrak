package com.okulevrak.app.kulup

import com.okulevrak.app.data.model.KulupEtkinlik
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Sunumun (ve videonun) bir slaytı; içerik düzeyinde. Çizim [SlaytDuzeni] ile şekillere çevrilir. */
sealed class Slayt {
    /** Açılış: etiket, büyük tarih, başlık ve alt başlık [AfisIcerigi]'nden gelir. */
    data object Kapak : Slayt()
    data class Maddeler(val baslik: String, val maddeler: List<String>) : Slayt()
    data class Soz(val soz: String, val sahibi: String?) : Slayt()
    /** Etkinlik künyesi (tarih, kulüp, tema, alt hedef, kaynaklar, güvenlik); yalnız sunumda. */
    data class Bilgi(val baslik: String, val satirlar: List<Pair<String, String>>) : Slayt()
    data class Kapanis(val baslik: String, val altBaslik: String?) : Slayt()
}

/** Bir etkinliğin sunumu: afişle aynı renk ve desen ([icerik]), PowerPoint slaytları ve video sahneleri. */
class Sunum(
    val icerik: AfisIcerigi,
    val kulup: String,
    val tarih: String,
    val slaytlar: List<Slayt>,
    /** Kapakta yazılan başlık: konu başlığı ya da ürün sözcükleri ("afişi", "sunumu"...) atılmış etkinlik adı. */
    val kapakBasligi: String = icerik.baslik,
) {
    /** Videoda künye slaytı gösterilmez. */
    val videoSlaytlari: List<Slayt> get() = slaytlar.filter { it !is Slayt.Bilgi }
}

/**
 * Sunum içeriği: konuya göre ([Konu]) tarihî bilgiler, değerler, kontrol listeleri ve söz; genel etkinliklerde
 * açıklama ve etkinlik akışı. Kural tabanlıdır, bilgiler resmî tarihlerle sınırlıdır.
 */
object SunumIcerigi {
    private val TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr"))
    private fun buyukHarf(s: String) = s.uppercase(Locale("tr"))

    fun kulupAdi(kulupAd: String): String =
        kulupAd.trim().take(60).ifEmpty { "Kulüp" }.let { if (it.lowercase(Locale("tr")).endsWith("kulübü")) it else "$it Kulübü" }

    fun olustur(kulupAd: String, e: KulupEtkinlik): Sunum {
        val k = AfisKonusu.coz(e.baslik, e.aciklama, e.tarih, kulupAd)
        val yil = e.tarih.year
        val aciklama = e.aciklama.trim().take(260)
        val s = mutableListOf<Slayt>(Slayt.Kapak)
        val hakkinda = aciklama.takeIf { it.isNotEmpty() }?.let { Slayt.Maddeler("Etkinlik hakkında", listOf(it)) }
        when (k.konu) {
            Konu.CUMHURIYET -> {
                s += Slayt.Maddeler("Tarihten bir sayfa", listOf(
                    "23 Nisan 1920: Türkiye Büyük Millet Meclisi Ankara'da açıldı.",
                    "13 Ekim 1923: Ankara yeni devletin başkenti oldu.",
                    "29 Ekim 1923: Türkiye Büyük Millet Meclisinde Cumhuriyet ilan edildi.",
                    "29 Ekim 1923: Mustafa Kemal Atatürk ilk Cumhurbaşkanı seçildi.",
                ))
                s += Slayt.Maddeler("Cumhuriyetin değerleri", listOf(
                    "Millî egemenlik: Yönetme yetkisi milletindir.",
                    "Eşitlik: Bütün vatandaşlar kanun önünde eşittir.",
                    "Hukukun üstünlüğü: Herkes hukuka bağlıdır.",
                    "Bilim ve eğitim: Çağdaş uygarlık hedefine ulaşmanın yolu.",
                ))
                s += Slayt.Kapanis("CUMHURİYET BAYRAMIMIZ KUTLU OLSUN", "Cumhuriyetimizin ${yil - 1923}. yılında")
            }
            Konu.ULUSAL_EGEMENLIK -> {
                s += Slayt.Maddeler("Tarihten bir sayfa", listOf(
                    "23 Nisan 1920: Türkiye Büyük Millet Meclisi Ankara'da açıldı.",
                    "Meclis, Millî Mücadele'yi millet adına yönetti.",
                    "Atatürk bu bayramı Türk çocuklarına armağan etti.",
                    "Bugün dünya çocuklarıyla birlikte kutlanan bir bayramdır.",
                ))
                s += Slayt.Maddeler("Ulusal egemenlik nedir?", listOf(
                    "Yönetme yetkisinin millete ait olmasıdır.",
                    "Millet bu yetkiyi seçtiği temsilciler aracılığıyla kullanır.",
                    "Türkiye Büyük Millet Meclisi milletin iradesini temsil eder.",
                ))
                s += Slayt.Kapanis("23 NİSAN KUTLU OLSUN", "Ulusal Egemenlik ve Çocuk Bayramı")
            }
            Konu.GENCLIK -> {
                s += Slayt.Maddeler("Tarihten bir sayfa", listOf(
                    "19 Mayıs 1919: Mustafa Kemal Samsun'a çıktı.",
                    "22 Haziran 1919: Amasya Genelgesi yayımlandı.",
                    "23 Temmuz 1919: Erzurum Kongresi toplandı.",
                    "4 Eylül 1919: Sivas Kongresi toplandı.",
                    "Atatürk bu günü Türk gençliğine armağan etti.",
                ))
                s += Slayt.Maddeler("Gençliğe düşen görev", listOf(
                    "Bilimle ve akılla yol almak",
                    "Sporu bir yaşam biçimi hâline getirmek",
                    "Cumhuriyetin değerlerine sahip çıkmak",
                    "Ülkesi için üretmek ve çalışmak",
                ))
                s += Slayt.Kapanis("19 MAYIS KUTLU OLSUN", "Atatürk'ü Anma, Gençlik ve Spor Bayramı")
            }
            Konu.ZAFER -> {
                s += Slayt.Maddeler("Tarihten bir sayfa", listOf(
                    "26 Ağustos 1922: Büyük Taarruz başladı.",
                    "30 Ağustos 1922: Başkomutanlık Meydan Muharebesi kazanıldı.",
                    "9 Eylül 1922: Ordumuz İzmir'e girdi.",
                    "24 Temmuz 1923: Lozan Barış Antlaşması imzalandı.",
                ))
                s += Slayt.Maddeler("Zaferin anlamı", listOf(
                    "Bağımsızlığın kesinleşmesi",
                    "Milletin birlik ve beraberliği",
                    "Fedakârlık ve kararlılık",
                    "Şehitlerimize ve gazilerimize minnet",
                ))
                s += Slayt.Kapanis("ZAFER BAYRAMIMIZ KUTLU OLSUN", "30 Ağustos ${yil}")
            }
            Konu.ATATURK_ANMA -> {
                s += Slayt.Maddeler("Atatürk'ün hayatından", listOf(
                    "1881: Selanik'te doğdu.",
                    "1915: Çanakkale Savaşlarında Anafartalar Grup Komutanı olarak görev yaptı.",
                    "1919: Samsun'a çıkarak Millî Mücadele'yi başlattı.",
                    "1923: Türkiye Cumhuriyeti'ni kurdu ve ilk Cumhurbaşkanı oldu.",
                    "10 Kasım 1938: Dolmabahçe Sarayı'nda hayata gözlerini yumdu.",
                ))
                s += Slayt.Maddeler("Bize bıraktıkları", listOf(
                    "Bağımsız ve egemen bir Cumhuriyet",
                    "Bilime ve akla dayalı eğitim",
                    "Kadın ve erkeğin eşit hakları",
                    "Çağdaş uygarlık hedefi",
                ))
                s += Slayt.Kapanis("SAYGI, MİNNET VE ÖZLEMLE", "Ulu Önder Mustafa Kemal Atatürk'ü anıyoruz.")
            }
            Konu.OGRETMENLER -> {
                s += Slayt.Maddeler("Tarihten bir sayfa", listOf(
                    "24 Kasım 1928: Atatürk, Millet Mektepleri Başöğretmenliğini kabul etti.",
                    "1 Kasım 1928: Yeni Türk harfleri kabul edildi; okuma yazma seferberliği başladı.",
                    "1981: 24 Kasım, Öğretmenler Günü olarak kutlanmaya başlandı.",
                ))
                s += Slayt.Maddeler("Öğretmenlerimize", listOf(
                    "Bize öğrenmeyi sevdirdiğiniz için,",
                    "Sabrınız ve emeğiniz için,",
                    "Geleceğimize ışık tuttuğunuz için",
                    "Teşekkür ederiz!",
                ))
                s += Slayt.Kapanis("ÖĞRETMENLER GÜNÜNÜZ KUTLU OLSUN", "24 Kasım Öğretmenler Günü")
            }
            Konu.MEDYA -> {
                hakkinda?.let { s += it }
                s += Slayt.Maddeler("Paylaşmadan önce kendine sor", k.maddeler.take(4))
                s += Slayt.Maddeler("Doğrulama adımları", listOf(
                    "Haberin özgün kaynağını bul.",
                    "Yayın tarihini ve bağlamı kontrol et.",
                    "Görseli tersine görsel aramayla sına.",
                    "Güvenilir başka kaynaklarla karşılaştır.",
                    "Duygularını kabartan başlıklara karşı dikkatli ol.",
                ))
                s += Slayt.Maddeler("Yanlış bilgi türleri", listOf(
                    "Uydurma içerik: Tamamen gerçek dışı haber",
                    "Bağlamından koparılmış görsel ya da söz",
                    "Yanıltıcı başlık: İçerikle uyuşmayan başlık",
                    "Taklit hesap: Tanınmış bir kurum ya da kişi gibi görünen sayfa",
                ))
                s += Slayt.Kapanis("DOĞRULA, SONRA PAYLAŞ", kulupAdi(kulupAd))
            }
            Konu.MATEMATIK -> {
                hakkinda?.let { s += it }
                s += Slayt.Maddeler("Matematik her yerde", listOf(
                    "Mimaride: Oran, simetri ve geometri",
                    "Doğada: Fibonacci dizisi ve altın oran",
                    "Teknolojide: Şifreleme ve algoritmalar",
                    "Günlük yaşamda: Bütçe, yüzdeler ve olasılık",
                ))
                s += Slayt.Maddeler("Problem çözme adımları", listOf(
                    "Problemi anla: Ne veriliyor, ne isteniyor?",
                    "Plan yap: Tablo, şekil ya da deneme yoluyla",
                    "Planı uygula ve çöz.",
                    "Kontrol et ve çözümünü arkadaşlarınla paylaş.",
                ))
                s += Slayt.Soz("Doğa kitabı matematik diliyle yazılmıştır.", "Galileo Galilei")
                s += Slayt.Kapanis("TEŞEKKÜRLER", kulupAdi(kulupAd))
            }
            Konu.GENEL -> {
                hakkinda?.let { s += it }
                s += Slayt.Maddeler("Etkinlik akışı", listOf(
                    "Hazırlık: Görev dağılımı ve malzemeler",
                    "Uygulama: Etkinliğin yapılması",
                    "Paylaşım: Ürünlerin okulla paylaşılması",
                    "Değerlendirme: Kazanımlar ve öneriler",
                ))
                s += Slayt.Kapanis("TEŞEKKÜRLER", kulupAdi(kulupAd))
            }
        }
        // Söz, kapanıştan önce (matematikte zaten eklendi)
        if (k.soz != null && s.none { it is Slayt.Soz }) s.add(s.size - 1, Slayt.Soz(k.soz, k.sozSahibi))
        // Künye: kapanıştan önce
        val a = EtkinlikAyrintisi.ayrinti(kulupAd, e.baslik.ifBlank { "Etkinlik" })
        s.add(s.size - 1, Slayt.Bilgi("Etkinlik bilgileri", listOf(
            "Etkinlik" to e.baslik.trim().ifEmpty { "Etkinlik" }.take(140),
            "Tarih" to e.tarih.format(TARIH),
            "Kulüp" to kulupAdi(kulupAd),
            "Tema" to a.tema.ad,
            "Alt hedef" to a.altHedef.toString(),
            "Gerekli kaynaklar" to a.kaynaklar,
            "Güvenlik önlemleri" to a.guvenlik,
        )))
        val kapak = if (k.konu == Konu.MATEMATIK || k.konu == Konu.GENEL) sadeBaslik(k.baslik) else k.baslik
        return Sunum(k, kulupAdi(kulupAd), e.tarih.format(TARIH), s, kapak)
    }

    private val URUN_SOZCUKLERI = Regex(
        "\\s+(için\\s+)?((okul\\s+)?pano(su)?\\s+(ve|ile)\\s+)?(dijital\\s+)?(afiş|afişi|poster|posteri|sunum|sunumu|videosu|video)(\\s+hazırla\\S*)?$",
        RegexOption.IGNORE_CASE,
    )

    /** "Matematik günü afişi" → "Matematik günü"; ürün sözcüğü dışında bir şey kalmazsa başlık olduğu gibi kalır. */
    fun sadeBaslik(baslik: String): String = baslik.replace(URUN_SOZCUKLERI, "").trim().ifEmpty { baslik }
}
