package com.okulevrak.app.kulup

import java.time.LocalDate
import java.util.Locale

/** Etkinliğin konusu: afiş, sunum ve video içeriği (renkler, çizimler, müzik) buna göre seçilir. */
enum class Konu { CUMHURIYET, ULUSAL_EGEMENLIK, GENCLIK, ZAFER, ATATURK_ANMA, OGRETMENLER, MEDYA, MATEMATIK, GENEL }

/**
 * Konunun renkleri: [zemin]→[zemin2] koyu renk geçişi (kapak, söz, kapanış), [vurgu] (çizgiler, numaralar),
 * [acik] içerik slaytlarının açık zemini, [koyu] açık zemindeki başlık rengi, [ikinci] ikincil vurgu.
 */
data class Palet(val zemin: Int, val zemin2: Int, val vurgu: Int, val acik: Int, val koyu: Int, val ikinci: Int) {
    companion object {
        private fun r(x: Long) = x.toInt()
        fun konu(k: Konu): Palet = when (k) {
            Konu.CUMHURIYET -> Palet(r(0xFFD0121F), r(0xFF7E0814), r(0xFFF2C14E), r(0xFFFBF6F2), r(0xFF9B0D1A), r(0xFF1F2A44))
            Konu.ULUSAL_EGEMENLIK -> Palet(r(0xFF1E88E5), r(0xFF0D47A1), r(0xFFE30A17), r(0xFFF3F8FE), r(0xFF0D47A1), r(0xFFFFC107))
            Konu.GENCLIK -> Palet(r(0xFF16306B), r(0xFF0A1633), r(0xFFE30A17), r(0xFFF4F6FB), r(0xFF16306B), r(0xFF4FC3F7))
            Konu.ZAFER -> Palet(r(0xFF9E0F1E), r(0xFF3E060C), r(0xFFE8B04A), r(0xFFFBF7EF), r(0xFF7A0B17), r(0xFF5C4A2A))
            Konu.ATATURK_ANMA -> Palet(r(0xFF2A2C31), r(0xFF0B0C0E), r(0xFFC8102E), r(0xFFF3F3F4), r(0xFF1F2024), r(0xFFB9BEC7))
            Konu.OGRETMENLER -> Palet(r(0xFF7A2E3B), r(0xFF3A1720), r(0xFFF4A259), r(0xFFFCF6EE), r(0xFF7A2E3B), r(0xFF2E6F73))
            Konu.MEDYA -> Palet(r(0xFF0E3B53), r(0xFF071E2B), r(0xFFFFC857), r(0xFFF1F7F8), r(0xFF0E3B53), r(0xFF19A7A0))
            Konu.MATEMATIK -> Palet(r(0xFF12355B), r(0xFF0A1C30), r(0xFFFFB627), r(0xFFF5F8FC), r(0xFF12355B), r(0xFF3DA5D9))
            Konu.GENEL -> Palet(r(0xFF3B2C85), r(0xFF1B1446), r(0xFFFF8A5B), r(0xFFF6F5FC), r(0xFF3B2C85), r(0xFF2EC4B6))
        }
    }
}

/**
 * Afişin içeriği: etkinliğin konusuna göre seçilen renk, desen, başlıklar, maddeler ve söz.
 * Metinler kural tabanlıdır; sözler Atatürk'e ait bilinen sözlerdir.
 */
class AfisIcerigi(
    val etiket: String,
    val buyuk: String?,
    val baslik: String,
    val altBaslik: String?,
    val maddeler: List<String> = emptyList(),
    val soz: String? = null,
    val sozSahibi: String? = null,
    val konu: Konu = Konu.GENEL,
    /** Kapak çizimindeki yıl rozeti (ör. "103. YIL"). */
    val rozet: String? = null,
) {
    val palet: Palet get() = Palet.konu(konu)
}

/** Etkinlik başlığından (ve açıklamasından) afiş konusunu bulur ve içeriği hazırlar. */
object AfisKonusu {
    private const val ATATURK = "Mustafa Kemal Atatürk"

    private fun kucuk(s: String) = s.lowercase(Locale("tr"))

    fun coz(baslik: String, aciklama: String, tarih: LocalDate, kulupAd: String): AfisIcerigi {
        val s = kucuk("$baslik $aciklama")
        val yil = tarih.year
        fun var_(vararg k: String) = k.any { s.contains(it) }
        val etiketKulup = kulupAd.uppercase(Locale("tr")).take(60)
        return when {
            var_("cumhuriyet", "29 ekim") -> AfisIcerigi(
                etiketKulup, "29 EKİM", "CUMHURİYET BAYRAMI",
                "Cumhuriyetimizin ${yil - 1923}. yılı kutlu olsun!",
                soz = "Ne mutlu Türküm diyene!", sozSahibi = ATATURK, konu = Konu.CUMHURIYET, rozet = "${yil - 1923}. YIL",
            )
            var_("23 nisan", "ulusal egemenlik") -> AfisIcerigi(
                etiketKulup, "23 NİSAN", "ULUSAL EGEMENLİK VE ÇOCUK BAYRAMI",
                "${yil - 1920}. yıl kutlu olsun!",
                soz = "Egemenlik kayıtsız şartsız milletindir.", sozSahibi = ATATURK, konu = Konu.ULUSAL_EGEMENLIK, rozet = "${yil - 1920}. YIL",
            )
            var_("19 mayıs", "gençlik ve spor") -> AfisIcerigi(
                etiketKulup, "19 MAYIS", "ATATÜRK'Ü ANMA, GENÇLİK VE SPOR BAYRAMI",
                "${yil - 1919}. yıl kutlu olsun!",
                soz = "Ey Türk gençliği! Birinci vazifen, Türk istiklalini, Türk cumhuriyetini, ilelebet muhafaza ve müdafaa etmektir.",
                sozSahibi = ATATURK, konu = Konu.GENCLIK, rozet = "${yil - 1919}. YIL",
            )
            var_("30 ağustos", "zafer bayramı") -> AfisIcerigi(
                etiketKulup, "30 AĞUSTOS", "ZAFER BAYRAMI",
                "Büyük Taarruz'un ve Başkomutanlık Meydan Muharebesi'nin ${yil - 1922}. yılı kutlu olsun!",
                soz = "Ordular! İlk hedefiniz Akdeniz'dir, ileri!", sozSahibi = ATATURK, konu = Konu.ZAFER, rozet = "${yil - 1922}. YIL",
            )
            var_("10 kasım", "atatürk'ü anma", "atatürkü anma") -> AfisIcerigi(
                etiketKulup, "10 KASIM", "ATATÜRK'Ü ANMA GÜNÜ",
                "Saygı, minnet ve özlemle anıyoruz.",
                soz = "Hayatta en hakiki mürşit ilimdir, fendir.", sozSahibi = ATATURK, konu = Konu.ATATURK_ANMA, rozet = "${yil - 1938}. YIL",
            )
            var_("öğretmenler günü") -> AfisIcerigi(
                etiketKulup, "24 KASIM", "ÖĞRETMENLER GÜNÜ",
                "Öğretmenlerimizin Öğretmenler Günü kutlu olsun!",
                soz = "Öğretmenler! Yeni nesil sizin eseriniz olacaktır.", sozSahibi = ATATURK, konu = Konu.OGRETMENLER,
            )
            var_("kaynak", "haber", "medya", "dezenformasyon", "bilgi okuryazar", "güvenilir", "doğrula") -> AfisIcerigi(
                etiketKulup, null, "DOĞRU BİLGİ, DOĞRU KAYNAK",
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
                etiketKulup, "MATEMATİK", temizle(baslik, 90),
                "Düşün • Dene • Kanıtla",
                maddeler = aciklamaMaddesi(aciklama), konu = Konu.MATEMATIK,
            )
            else -> AfisIcerigi(
                "ETKİNLİK DUYURUSU · $etiketKulup".take(70), null, temizle(baslik, 120),
                null, maddeler = aciklamaMaddesi(aciklama),
            )
        }
    }

    private fun temizle(metin: String, enFazla: Int) = metin.trim().ifEmpty { "Etkinlik" }.take(enFazla)

    private fun aciklamaMaddesi(aciklama: String) =
        aciklama.trim().takeIf { it.isNotEmpty() }?.take(200)?.let { listOf(it) } ?: emptyList()
}
