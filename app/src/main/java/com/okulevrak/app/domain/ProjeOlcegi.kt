package com.okulevrak.app.domain

import com.okulevrak.app.data.model.Seviye
import kotlin.math.roundToInt

/**
 * Proje ödevi değerlendirme ölçeği (analitik dereceli puanlama anahtarı), 100 tam puan üzerinden.
 *
 * Dayanak: Ortaöğretim Matematik Dersi Öğretim Programı (proje ödevi; hazırlık, içerik ve sunum süreçlerini içeren
 * derecelendirme ölçeği, öz değerlendirme), Matematik Zümresi tutanağı (çaba, yaratıcılık, teknik beceri, kalite;
 * veli katkısı sınırlı) ve Ortaöğretim Kurumları Yönetmeliği md. 44, 48, 50 (ölçekleri zümre belirler).
 * Zümre başkanlığı ölçeği değiştirirse yalnızca [OLCUTLER] güncellenir.
 */
object ProjeOlcegi {
    /** Düzey 0 = yapılmadı/boş; 1..4 yüzde 25..100. */
    val DUZEY_ADLARI = listOf("Yapılmadı", "Geliştirilmeli", "Orta", "İyi", "Çok iyi")

    class Olcut(val ad: String, val agirlik: Int, val surec: String, val aciklamalar: List<String>)

    val OLCUTLER = listOf(
        Olcut("Hazırlık ve planlama", 15, "Hazırlık",
            listOf(
                "Konuyu anlamamış; plan ve kaynak taraması yok.",
                "Konuyu kısmen anlamış; plan veya kaynak taraması çok sınırlı.",
                "Konuyu anlamış; basit bir plan yapmış, az sayıda kaynağa bakmış.",
                "Konuyu iyi anlamış; planlı çalışmış, birkaç güvenilir kaynak taramış.",
                "Konuyu tam kavramış; çalışmasını önceden planlamış, çeşitli ve güvenilir kaynakları taramış; kararlarını gerekçelendirmiş.",
            )),
        Olcut("Matematiksel içeriğin doğruluğu", 30, "İçerik",
            listOf(
                "İçerik matematiksel olarak yanlış ya da yok.",
                "İçerikte çok sayıda hata ve eksik var.",
                "İçeriğin büyük kısmı doğru; bazı kavram yanılgıları ve eksikler var.",
                "İçerik doğru ve kapsamlı; küçük hatalar var.",
                "İçerik tamamen doğru, kapsamlı; matematiksel dil, gösterim ve gerekçelendirme eksiksiz.",
            )),
        Olcut("Araştırma ve günlük yaşamla ilişkilendirme", 15, "İçerik",
            listOf(
                "Araştırma yok; günlük yaşamla ilişki kurulmamış.",
                "Araştırma çok sınırlı; ilişki kurulmamış ya da yüzeysel.",
                "Araştırma var; günlük yaşamdan bir örnek verilmiş.",
                "Araştırma yeterli; konu günlük yaşam ve başka alanlarla ilişkilendirilmiş.",
                "Araştırma derinlikli; farklı kaynaklardan bilgi birleştirilmiş, anlamlı ve özgün ilişkiler kurulmuş.",
            )),
        Olcut("Yaratıcılık ve özgünlük (kendi çabası)", 15, "İçerik",
            listOf(
                "Hazır kaynaktan olduğu gibi alınmış; kendi çabası görünmüyor.",
                "Çoğunlukla hazır içerik; kendi katkısı çok az.",
                "Kendi çabası var; özgün yanı sınırlı.",
                "Kendi yorum ve örnekleri var; özgün fikirler içeriyor.",
                "Çalışma öğrencinin kendi ürünü; özgün fikir, örnek veya tasarım içeriyor; veli/dış katkı yok.",
            )),
        Olcut("Sunum ve biçim (dijital araç kullanımı dahil)", 15, "Sunum",
            listOf(
                "Sunum yapılmamış ya da anlaşılmıyor.",
                "Sunum dağınık; biçim ve araç kullanımı yetersiz.",
                "Sunum anlaşılır; düzen ve görseller orta düzeyde.",
                "Sunum düzenli ve akıcı; görsel ve araçlar uygun kullanılmış.",
                "Sunum akıcı, görsel ve teknik açıdan nitelikli; sorulara hâkim ve yanıtlayabiliyor.",
            )),
        Olcut("Zamanında teslim ve çaba", 10, "Süreç",
            listOf(
                "Teslim edilmemiş.",
                "Teslim çok gecikmiş; çaba görünmüyor.",
                "Kısa gecikmeyle teslim; çaba orta.",
                "Zamanında teslim; düzenli çalışma.",
                "Zamanında teslim; süreç boyunca düzenli, sorumluluk sahibi ve istekli.",
            )),
    )

    const val TOPLAM = 100

    fun duzeyleriOku(metin: String): List<Int> {
        val l = metin.split(',').map { it.trim().toIntOrNull()?.coerceIn(0, 4) ?: 0 }
        return List(OLCUTLER.size) { l.getOrNull(it) ?: 0 }
    }

    fun duzeyleriYaz(l: List<Int>): String = l.joinToString(",")

    /** Doldurulan ölçütlerin puanı, 100 üzerinden (yuvarlanmamış). */
    fun puan(duzeyler: List<Int>): Double = OLCUTLER.indices.sumOf { OLCUTLER[it].agirlik * (duzeyler.getOrElse(it) { 0 }.coerceIn(0, 4) / 4.0) }

    fun puanTam(duzeyler: List<Int>): Int = puan(duzeyler).roundToInt()

    /** Yönetmelik md. 44: 85–100 Pekiyi, 70–84,99 İyi, 60–69,99 Orta, 50–59,99 Geçer, 0–49,99 Geçmez. */
    fun derece(puan: Double): String = when {
        puan >= 85 -> "Pekiyi"
        puan >= 70 -> "İyi"
        puan >= 60 -> "Orta"
        puan >= 50 -> "Geçer"
        else -> "Geçmez"
    }

    /** "92,5" ya da tam sayıysa "93" (virgüllü, en çok bir basamak). */
    fun puanMetni(puan: Double): String {
        val r = (puan * 10).roundToInt() / 10.0
        return if (r == r.toInt().toDouble()) r.toInt().toString() else "%.1f".format(r).replace('.', ',')
    }

    /** Kontrol listesinde kullanıcıya gösterilen kısa metin: "79 · İyi". */
    fun ozet(puan: Double) = "${puanMetni(puan)} · ${derece(puan)}"

    /** Yönetmelik md. 49/2: sonuç, teslimi izleyen 10 işgünü içinde duyurulur ve e-Okul'a işlenir. */
    fun duyuruSonGunu(teslim: java.time.LocalDate): java.time.LocalDate {
        var t = teslim
        var n = 0
        while (n < 10) {
            t = t.plusDays(1)
            if (t.dayOfWeek != java.time.DayOfWeek.SATURDAY && t.dayOfWeek != java.time.DayOfWeek.SUNDAY) n++
        }
        return t
    }

    /** Kitap kaynaklı sınıf düzeyi adı (konu listesi başlığı için). */
    fun seviyeAdi(s: Seviye) = when (s) {
        Seviye.HZ -> "Hazırlık"
        Seviye.S9 -> "9. sınıf"
        Seviye.S10 -> "10. sınıf"
        Seviye.S11 -> "11. sınıf"
        Seviye.S12 -> "12. sınıf"
    }
}
