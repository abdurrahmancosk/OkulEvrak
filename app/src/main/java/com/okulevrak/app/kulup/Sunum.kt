package com.okulevrak.app.kulup

import com.okulevrak.app.belge.Logo
import com.okulevrak.app.belge.Logolar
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
                    "Mustafa Kemal Atatürk ilk Cumhurbaşkanı seçildi.",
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
                    "Bu adımla Millî Mücadele başladı.",
                    "Amasya Genelgesi, Erzurum ve Sivas kongreleriyle millet örgütlendi.",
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
                    "Zafer, Millî Mücadele'nin sonucunu belirledi; ardından Lozan Antlaşması imzalandı.",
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
                    "Yeni Türk harfleriyle okuma yazma seferberliği başladı.",
                    "1981'den beri 24 Kasım Öğretmenler Günü olarak kutlanmaktadır.",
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

/** Slayt düzeninin yapı taşı; 1280×720 piksellik tuvalde konumlanır (PowerPoint 16:9 ile birebir: 1 px = 9525 EMU). */
sealed class Sekil {
    /** Videoda görünme sırası: -1 hep görünür (zemin, alt bilgi), 0, 1, 2... sırayla belirir. */
    abstract val giris: Int
    /** Videoda zemin deseni gibi yavaşça kayar. */
    open val hareketli: Boolean get() = false

    data class Kutu(val x: Float, val y: Float, val w: Float, val h: Float, val renk: Int, val yuvarlak: Float = 0f,
                    override val giris: Int = -1, override val hareketli: Boolean = false) : Sekil()
    data class Elips(val x: Float, val y: Float, val w: Float, val h: Float, val renk: Int,
                     override val giris: Int = -1, override val hareketli: Boolean = false) : Sekil()
    data class Yildiz(val cx: Float, val cy: Float, val r: Float, val renk: Int,
                      override val giris: Int = -1, override val hareketli: Boolean = false) : Sekil()
    data class Yazi(
        val x: Float, val y: Float, val w: Float, val h: Float, val metin: String, val boy: Float, val renk: Int,
        val kalin: Boolean = false, val italik: Boolean = false, val hiza: Hiza = Hiza.SOL, val ortaDikey: Boolean = false,
        /** Baştaki bu kadar karakter kalın yazılır (ör. "29 Ekim 1923:"). */
        val kalinOnEk: Int = 0,
        override val giris: Int = -1, override val hareketli: Boolean = false,
    ) : Sekil()
    data class Resim(val x: Float, val y: Float, val w: Float, val h: Float, val logo: Logo, override val giris: Int = -1) : Sekil()
}

enum class Hiza { SOL, ORTA, SAG }

/** Slaytları şekillere çevirir: renkli zemin ve desen, içerik, altta beyaz şeritte logolar, kulüp adı ve tarih. */
object SlaytDuzeni {
    const val W = 1280f
    const val H = 720f
    private const val KENAR = 64f
    const val ALT = 88f
    private const val BEYAZ = 0xFFFFFFFF.toInt()
    private const val LACIVERT = 0xFF1F3A6E.toInt()
    private const val KOYU_YAZI = 0xFF222222.toInt()
    private const val GRI = 0xFF555555.toInt()

    private fun saydam(renk: Int, alfa: Int) = (renk and 0x00FFFFFF) or (alfa shl 24)

    /** Vurgu renginin üstündeki yazı: açık vurguda zemin rengi, koyu vurguda beyaz. */
    private fun vurguUstu(k: AfisIcerigi): Int {
        val v = k.vurgu
        val parlaklik = (0.299 * ((v shr 16) and 0xFF) + 0.587 * ((v shr 8) and 0xFF) + 0.114 * (v and 0xFF)) / 255
        return if (parlaklik > 0.5) k.zemin else BEYAZ
    }

    fun sekiller(sunum: Sunum, slayt: Slayt, logolar: Logolar?): List<Sekil> {
        val k = sunum.icerik
        val l = mutableListOf<Sekil>(Sekil.Kutu(0f, 0f, W, H, k.zemin))
        val buyukDesen = slayt is Slayt.Kapak || slayt is Slayt.Kapanis
        l += desen(k, buyukDesen)
        when (slayt) {
            is Slayt.Kapak -> kapak(l, k, sunum.kapakBasligi)
            is Slayt.Maddeler -> maddeler(l, k, slayt)
            is Slayt.Soz -> soz(l, k, slayt)
            is Slayt.Bilgi -> bilgi(l, k, slayt)
            is Slayt.Kapanis -> kapanis(l, k, slayt)
        }
        altBilgi(l, k, sunum, logolar)
        return l
    }

    private fun desen(k: AfisIcerigi, buyuk: Boolean): List<Sekil> {
        val soluk = saydam(BEYAZ, 40)
        return when (k.desen) {
            Desen.AY_YILDIZ -> {
                val r = if (buyuk) 74f else 44f
                val cx = W - (if (buyuk) 150f else 110f)
                val cy = if (buyuk) 150f else 92f
                listOf(
                    // Soluk büyük ay: zemine derinlik verir
                    Sekil.Elips(-110f, 330f, 380f, 380f, soluk, hareketli = true),
                    Sekil.Elips(-110f + 70f, 330f + 30f, 320f, 320f, k.zemin, hareketli = true),
                    Sekil.Elips(cx - r, cy - r, 2 * r, 2 * r, BEYAZ),
                    Sekil.Elips(cx + r * 0.3f - r * 0.82f, cy - r * 0.82f, 2 * r * 0.82f, 2 * r * 0.82f, k.zemin),
                    Sekil.Yildiz(cx + r * 0.78f, cy, r * 0.3f, BEYAZ),
                )
            }
            Desen.SEMBOLLER -> listOf(
                Sekil.Yazi(40f, 80f, 220f, 220f, "π", 190f, soluk, kalin = true, hareketli = true),
                Sekil.Yazi(W - 260f, 60f, 220f, 220f, "∑", 170f, soluk, kalin = true, hareketli = true),
                Sekil.Yazi(90f, 400f, 220f, 220f, "√", 160f, soluk, kalin = true, hareketli = true),
                Sekil.Yazi(W - 330f, 380f, 300f, 220f, "∞", 180f, soluk, kalin = true, hareketli = true),
            )
            Desen.SORU_ISARETI -> listOf(
                Sekil.Yazi(W - 330f, 20f, 300f, 560f, "?", 460f, soluk, kalin = true, hareketli = true),
            )
            Desen.YOK -> listOf(
                Sekil.Elips(W - 220f, -160f, 380f, 380f, soluk, hareketli = true),
                Sekil.Elips(-120f, 380f, 320f, 320f, soluk, hareketli = true),
            )
        }
    }

    private fun kapak(l: MutableList<Sekil>, k: AfisIcerigi, baslik: String) {
        l += Sekil.Yazi(KENAR, 44f, W - 2 * KENAR - 300f, 34f, k.etiket, Metin.sigdir(k.etiket, W - 2 * KENAR - 300f, 34f, 22f, 14f, true),
            k.vurgu, kalin = true, giris = 0)
        var y = 120f
        k.buyuk?.let {
            l += Sekil.Yazi(KENAR, y, W - 2 * KENAR, 150f, it, Metin.sigdir(it, W - 2 * KENAR, 150f, 132f, 60f, true), BEYAZ,
                kalin = true, hiza = Hiza.ORTA, ortaDikey = true, giris = 1)
            y += 158f
            l += Sekil.Kutu(W / 2 - 80f, y, 160f, 6f, k.vurgu, giris = 1)
            y += 24f
        }
        val baslikH = if (k.buyuk == null) 220f else 120f
        if (k.buyuk == null) y = 170f
        l += Sekil.Yazi(KENAR + 40f, y, W - 2 * KENAR - 80f, baslikH, baslik,
            Metin.sigdir(baslik, W - 2 * KENAR - 80f, baslikH, if (k.buyuk == null) 64f else 52f, 28f, true), BEYAZ,
            kalin = true, hiza = Hiza.ORTA, ortaDikey = true, giris = 2)
        y += baslikH + 12f
        k.altBaslik?.let {
            val h = (H - ALT - 30f - y).coerceAtLeast(40f)
            l += Sekil.Yazi(KENAR + 80f, y, W - 2 * KENAR - 160f, h, it, Metin.sigdir(it, W - 2 * KENAR - 160f, h, 30f, 18f, false),
                BEYAZ, hiza = Hiza.ORTA, giris = 3)
        }
    }

    private fun baslik(l: MutableList<Sekil>, k: AfisIcerigi, metin: String) {
        l += Sekil.Yazi(KENAR, 36f, W - 2 * KENAR - 200f, 70f, metin, Metin.sigdir(metin, W - 2 * KENAR - 200f, 70f, 46f, 28f, true),
            BEYAZ, kalin = true, ortaDikey = true, giris = 0)
        l += Sekil.Kutu(KENAR, 114f, 120f, 6f, k.vurgu, giris = 0)
    }

    private fun maddeler(l: MutableList<Sekil>, k: AfisIcerigi, s: Slayt.Maddeler) {
        baslik(l, k, s.baslik)
        val ust = 148f
        val alan = H - ALT - 28f - ust
        val n = s.maddeler.size.coerceAtLeast(1)
        val bosluk = 14f
        val tek = n == 1
        val kartH = if (tek) minOf(alan, 260f) else minOf(96f, (alan - bosluk * (n - 1)) / n)
        val metinX = if (tek) KENAR + 40f else KENAR + 96f
        val metinW = W - KENAR - 32f - metinX
        // Bütün maddeler aynı boyda yazılır: en uzun maddeye göre
        val boy = s.maddeler.minOfOrNull { Metin.sigdir(it, metinW, kartH - 16f, if (tek) 34f else 30f, 18f, false) } ?: 26f
        var y = ust + if (tek) (alan - kartH) / 2 else 0f
        s.maddeler.forEachIndexed { i, m ->
            val g = i + 1
            l += Sekil.Kutu(KENAR, y, W - 2 * KENAR, kartH, saydam(BEYAZ, 240), yuvarlak = 18f, giris = g)
            if (!tek) {
                l += Sekil.Elips(KENAR + 22f, y + kartH / 2 - 25f, 50f, 50f, k.vurgu, giris = g)
                l += Sekil.Yazi(KENAR + 22f, y + kartH / 2 - 25f, 50f, 50f, "${i + 1}", 26f, vurguUstu(k), kalin = true,
                    hiza = Hiza.ORTA, ortaDikey = true, giris = g)
            } else {
                l += Sekil.Kutu(KENAR, y, 10f, kartH, k.vurgu, giris = g)
            }
            l += Sekil.Yazi(metinX, y + 8f, metinW, kartH - 16f, m, boy, KOYU_YAZI, ortaDikey = true,
                kalinOnEk = Metin.onEk(m), giris = g)
            y += kartH + bosluk
        }
    }

    private fun soz(l: MutableList<Sekil>, k: AfisIcerigi, s: Slayt.Soz) {
        l += Sekil.Yazi(W / 2 - 80f, 40f, 160f, 150f, "“", 190f, k.vurgu, kalin = true, hiza = Hiza.ORTA, giris = 0)
        val w = W - 2 * KENAR - 160f
        l += Sekil.Yazi(KENAR + 80f, 180f, w, 260f, s.soz, Metin.sigdir(s.soz, w, 260f, 50f, 26f, false, italik = true), BEYAZ,
            italik = true, hiza = Hiza.ORTA, ortaDikey = true, giris = 1)
        s.sahibi?.let {
            l += Sekil.Kutu(W / 2 - 50f, 470f, 100f, 5f, k.vurgu, giris = 2)
            l += Sekil.Yazi(KENAR, 492f, W - 2 * KENAR, 44f, it, 28f, k.vurgu, kalin = true, hiza = Hiza.ORTA, giris = 2)
        }
    }

    private fun bilgi(l: MutableList<Sekil>, k: AfisIcerigi, s: Slayt.Bilgi) {
        baslik(l, k, s.baslik)
        val ust = 146f
        val alt = H - ALT - 24f
        l += Sekil.Kutu(KENAR, ust, W - 2 * KENAR, alt - ust, saydam(BEYAZ, 245), yuvarlak = 18f, giris = 1)
        val etiketW = 250f
        val degerX = KENAR + 32f + etiketW + 16f
        val degerW = W - KENAR - 28f - degerX
        val ic = alt - ust - 36f
        // Yazı boyu: bütün satırlar karta sığana dek küçültülür
        var boy = 25f
        fun yukseklik(b: Float) = s.satirlar.sumOf { (_, d) -> (Metin.satirSayisi(d, degerW, b, false) * b * Metin.SATIR + 10f).toDouble() }.toFloat()
        while (boy > 12f && yukseklik(boy) > ic) boy -= 1f
        var y = ust + 18f
        s.satirlar.forEachIndexed { i, (e, d) ->
            val h = Metin.satirSayisi(d, degerW, boy, false) * boy * Metin.SATIR
            if (i > 0) l += Sekil.Kutu(KENAR + 24f, y - 6f, W - 2 * KENAR - 48f, 1f, saydam(GRI, 60), giris = 1)
            l += Sekil.Yazi(KENAR + 32f, y, etiketW, h, e, boy, LACIVERT, kalin = true, giris = 1)
            l += Sekil.Yazi(degerX, y, degerW, h, d, boy, KOYU_YAZI, giris = 1)
            y += h + 10f
        }
    }

    private fun kapanis(l: MutableList<Sekil>, k: AfisIcerigi, s: Slayt.Kapanis) {
        // Sağ üstteki ay-yıldızla çakışmasın diye başlık ortada daha dar bir kutuda
        val w = 900f
        val x = (W - w) / 2
        l += Sekil.Yazi(x, 220f, w, 180f, s.baslik, Metin.sigdir(s.baslik, w, 180f, 80f, 40f, true), BEYAZ,
            kalin = true, hiza = Hiza.ORTA, ortaDikey = true, giris = 0)
        l += Sekil.Kutu(W / 2 - 80f, 418f, 160f, 6f, k.vurgu, giris = 1)
        s.altBaslik?.let {
            l += Sekil.Yazi(x, 444f, w, 110f, it, Metin.sigdir(it, w, 110f, 34f, 20f, false), BEYAZ,
                hiza = Hiza.ORTA, giris = 1)
        }
    }

    private const val LOGO_W = 170f
    private const val LOGO_H = 62f

    private fun altBilgi(l: MutableList<Sekil>, k: AfisIcerigi, sunum: Sunum, logolar: Logolar?) {
        val ust = H - ALT
        l += Sekil.Kutu(0f, ust - 6f, W, 6f, k.vurgu)
        l += Sekil.Kutu(0f, ust, W, ALT, BEYAZ)
        logolar?.sol?.let { l += logo(it, 36f, ust + (ALT - LOGO_H) / 2, sola = true) }
        logolar?.sag?.let { l += logo(it, W - 36f, ust + (ALT - LOGO_H) / 2, sola = false) }
        val ortaW = W - 2 * (36f + LOGO_W + 20f)
        l += Sekil.Yazi(W / 2 - ortaW / 2, ust + 14f, ortaW, 32f, sunum.kulup, Metin.sigdir(sunum.kulup, ortaW, 32f, 24f, 16f, true),
            LACIVERT, kalin = true, hiza = Hiza.ORTA)
        l += Sekil.Yazi(W / 2 - ortaW / 2, ust + 48f, ortaW, 28f, sunum.tarih, 19f, GRI, hiza = Hiza.ORTA)
    }

    /** Logoyu kutuya oranı korunarak sığdırır; [sola] ise sol kenara, değilse sağ kenara hizalar. */
    private fun logo(logo: Logo, kenar: Float, ust: Float, sola: Boolean): Sekil.Resim {
        val oran = minOf(LOGO_W / logo.gen, LOGO_H / logo.yuk)
        val w = logo.gen * oran
        val h = logo.yuk * oran
        return Sekil.Resim(if (sola) kenar else kenar - w, ust + (LOGO_H - h) / 2, w, h, logo)
    }
}

/** Yazı ölçümü: harf genişliği tahminiyle satır sayısı ve kutuya sığan yazı boyu (PowerPoint ve Android'de aynı sonuç). */
object Metin {
    const val SATIR = 1.22f

    private fun harf(c: Char, kalin: Boolean): Float {
        val o = when {
            c == ' ' -> 0.28f
            c.isUpperCase() || c.isDigit() -> 0.66f
            c in ".,:;'!|ıil" -> 0.30f
            c in "mwMW" -> 0.85f
            else -> 0.53f
        }
        return if (kalin) o * 1.07f else o
    }

    fun genislik(s: String, boy: Float, kalin: Boolean): Float = s.sumOf { harf(it, kalin).toDouble() }.toFloat() * boy

    fun satirSayisi(metin: String, w: Float, boy: Float, kalin: Boolean): Int =
        metin.split('\n').sumOf { p ->
            var satir = 1
            var x = 0f
            val bosluk = genislik(" ", boy, kalin)
            for (kelime in p.split(' ').filter { it.isNotEmpty() }) {
                val kw = genislik(kelime, boy, kalin)
                if (x > 0f && x + bosluk + kw > w) { satir++; x = kw } else x += (if (x > 0f) bosluk else 0f) + kw
                while (x > w) { satir++; x -= w } // kutudan uzun kelime
            }
            satir
        }

    /** Kutuya sığan en büyük yazı boyu ([enBuyuk] ile [enKucuk] arasında). */
    fun sigdir(metin: String, w: Float, h: Float, enBuyuk: Float, enKucuk: Float, kalin: Boolean, italik: Boolean = false): Float {
        var b = enBuyuk
        val kw = if (italik) w * 0.96f else w
        while (b > enKucuk && satirSayisi(metin, kw, b, kalin) * b * SATIR > h) b -= 1f
        return b
    }

    /** "29 Ekim 1923: ..." ya da "Mimaride: ..." gibi maddelerde iki noktaya kadar olan kısım (kalın yazılır). */
    fun onEk(m: String): Int {
        val i = m.indexOf(": ")
        return if (i in 1..34) i + 1 else 0
    }
}
