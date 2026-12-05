package com.okulevrak.app.kulup

import java.time.LocalDate
import java.util.Locale

/** Afişin arka plan deseni. */
enum class Desen { AY_YILDIZ, SEMBOLLER, SORU_ISARETI, YOK }

/** Etkinliğin konusu: afiş, sunum ve video içeriği buna göre seçilir. */
enum class Konu { CUMHURIYET, ULUSAL_EGEMENLIK, GENCLIK, ZAFER, ATATURK_ANMA, OGRETMENLER, MEDYA, MATEMATIK, GENEL }

/**
 * Afişin içeriği: etkinliğin konusuna göre seçilen renk, desen, başlıklar, maddeler ve söz.
 * Metinler kural tabanlıdır; sözler Atatürk'e ait bilinen sözlerdir.
 */
class AfisIcerigi(
    val zemin: Int,
    val vurgu: Int,
    val desen: Desen,
    val etiket: String,
    val buyuk: String?,
    val baslik: String,
    val altBaslik: String?,
    val maddeler: List<String> = emptyList(),
    val soz: String? = null,
    val sozSahibi: String? = null,
    val konu: Konu = Konu.GENEL,
)

/** Etkinlik başlığından (ve açıklamasından) afiş konusunu bulur ve içeriği hazırlar. */
object AfisKonusu {
    private const val KIRMIZI = 0xFFC8102E.toInt()
    private const val KOYU = 0xFF2B2B2B.toInt()
    private const val LACIVERT = 0xFF1F3A6E.toInt()
    private const val TURKUAZ = 0xFF0F6E78.toInt()
    private const val TURUNCU = 0xFFF28C28.toInt()
    private const val SARI = 0xFFFFC857.toInt()
    private const val BEYAZ = 0xFFFFFFFF.toInt()
    private const val ATATURK = "Mustafa Kemal Atatürk"

    private fun kucuk(s: String) = s.lowercase(Locale("tr"))

    fun coz(baslik: String, aciklama: String, tarih: LocalDate, kulupAd: String): AfisIcerigi {
        val s = kucuk("$baslik $aciklama")
        val yil = tarih.year
        fun var_(vararg k: String) = k.any { s.contains(it) }
        val etiketKulup = kulupAd.uppercase(Locale("tr")).take(60)
        return when {
            var_("cumhuriyet", "29 ekim") -> AfisIcerigi(
                KIRMIZI, BEYAZ, Desen.AY_YILDIZ, etiketKulup, "29 EKİM", "CUMHURİYET BAYRAMI",
                "Cumhuriyetimizin ${yil - 1923}. yılı kutlu olsun!",
                soz = "Ne mutlu Türküm diyene!", sozSahibi = ATATURK, konu = Konu.CUMHURIYET,
            )
            var_("23 nisan", "ulusal egemenlik") -> AfisIcerigi(
                KIRMIZI, BEYAZ, Desen.AY_YILDIZ, etiketKulup, "23 NİSAN", "ULUSAL EGEMENLİK VE ÇOCUK BAYRAMI",
                "${yil - 1920}. yıl kutlu olsun!",
                soz = "Egemenlik kayıtsız şartsız milletindir.", sozSahibi = ATATURK, konu = Konu.ULUSAL_EGEMENLIK,
            )
            var_("19 mayıs", "gençlik ve spor") -> AfisIcerigi(
                KIRMIZI, BEYAZ, Desen.AY_YILDIZ, etiketKulup, "19 MAYIS", "ATATÜRK'Ü ANMA, GENÇLİK VE SPOR BAYRAMI",
                "${yil - 1919}. yıl kutlu olsun!",
                soz = "Ey Türk gençliği! Birinci vazifen, Türk istiklalini, Türk cumhuriyetini, ilelebet muhafaza ve müdafaa etmektir.",
                sozSahibi = ATATURK, konu = Konu.GENCLIK,
            )
            var_("30 ağustos", "zafer bayramı") -> AfisIcerigi(
                KIRMIZI, BEYAZ, Desen.AY_YILDIZ, etiketKulup, "30 AĞUSTOS", "ZAFER BAYRAMI",
                "Büyük Taarruz'un ve Başkomutanlık Meydan Muharebesi'nin ${yil - 1922}. yılı kutlu olsun!",
                soz = "Ordular! İlk hedefiniz Akdeniz'dir, ileri!", sozSahibi = ATATURK, konu = Konu.ZAFER,
            )
            var_("10 kasım", "atatürk'ü anma", "atatürkü anma") -> AfisIcerigi(
                KOYU, KIRMIZI, Desen.AY_YILDIZ, etiketKulup, "10 KASIM", "ATATÜRK'Ü ANMA GÜNÜ",
                "Saygı, minnet ve özlemle anıyoruz.",
                soz = "Hayatta en hakiki mürşit ilimdir, fendir.", sozSahibi = ATATURK, konu = Konu.ATATURK_ANMA,
            )
            var_("öğretmenler günü") -> AfisIcerigi(
                LACIVERT, TURUNCU, Desen.SEMBOLLER, etiketKulup, "24 KASIM", "ÖĞRETMENLER GÜNÜ",
                "Öğretmenlerimizin Öğretmenler Günü kutlu olsun!",
                soz = "Öğretmenler! Yeni nesil sizin eseriniz olacaktır.", sozSahibi = ATATURK, konu = Konu.OGRETMENLER,
            )
            var_("kaynak", "haber", "medya", "dezenformasyon", "bilgi okuryazar", "güvenilir", "doğrula") -> AfisIcerigi(
                TURKUAZ, SARI, Desen.SORU_ISARETI, etiketKulup, null, "DOĞRU BİLGİ, DOĞRU KAYNAK",
                "Paylaşmadan önce kendine sor:",
                maddeler = listOf(
                    "Kaynağı kim?",
                    "Ne zaman yayımlandı?",
                    "Başka güvenilir kaynaklar da aynı şeyi söylüyor mu?",
                    "Kanıt ve veri var mı?",
                    "Doğrulamadan paylaşma!",
                ),
                konu = Konu.MEDYA,
            )
            var_("matematik") -> AfisIcerigi(
                LACIVERT, TURUNCU, Desen.SEMBOLLER, etiketKulup, "MATEMATİK", temizle(baslik, 90),
                "Düşün • Dene • Kanıtla",
                maddeler = aciklamaMaddesi(aciklama), konu = Konu.MATEMATIK,
            )
            else -> AfisIcerigi(
                LACIVERT, TURUNCU, Desen.YOK, "ETKİNLİK DUYURUSU · $etiketKulup".take(70), null, temizle(baslik, 120),
                null, maddeler = aciklamaMaddesi(aciklama),
            )
        }
    }

    private fun temizle(metin: String, enFazla: Int) = metin.trim().ifEmpty { "Etkinlik" }.take(enFazla)

    private fun aciklamaMaddesi(aciklama: String) =
        aciklama.trim().takeIf { it.isNotEmpty() }?.take(200)?.let { listOf(it) } ?: emptyList()
}
