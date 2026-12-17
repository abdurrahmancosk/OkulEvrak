package com.okulevrak.app.domain

import com.okulevrak.app.data.model.Seviye
import java.time.LocalDate

/**
 * Proje değerlendirme ölçeği: zümrenin 20 ölçütlü ölçeği ([OnBesOlcek.PROJE]), her ölçüt 1–5 düzey.
 * Puan = ölçüt düzeylerinin toplamı (0–100). Derece: Ortaöğretim Kurumları Yönetmeliği md. 44.
 */
object ProjeOlcegi {
    /** Düzey adları, 1..5 (dizin = düzey - 1). */
    val DUZEY_ADLARI = OnBesOlcek.DUZEY_ADLARI

    val OLCUTLER: List<OnBesOlcek.Olcut> get() = OnBesOlcek.PROJE

    const val TOPLAM = OnBesOlcek.EN_COK_PUAN

    /** Dosyadaki düzeyler metni: 20 değer, virgülle. Eski 6 ölçütlü kayıtlar okunmaz (boş sayılır). */
    fun duzeyleriOku(metin: String): List<Int> {
        val l = metin.split(',').map { it.trim().toIntOrNull()?.coerceIn(OnBesOlcek.EN_AZ_DUZEY, OnBesOlcek.EN_COK_DUZEY) }
        if (l.size != OnBesOlcek.OLCUT_SAYISI || l.any { it == null }) return List(OnBesOlcek.OLCUT_SAYISI) { 1 }
        return l.map { it!! }
    }

    fun duzeyleriYaz(l: List<Int>): String = l.joinToString(",")

    /** Eski (0.17.0, 6 ölçütlü) kayıt mı? Bu kayıtlar yeni ölçekte gösterilmez, ayrıca işaretlenir. */
    fun eskiKayit(metin: String): Boolean = metin.split(',').size != OnBesOlcek.OLCUT_SAYISI

    fun puan(duzeyler: List<Int>): Double = OnBesOlcek.puan(duzeyler).toDouble()

    fun puanTam(duzeyler: List<Int>): Int = OnBesOlcek.puan(duzeyler)

    /** Yönetmelik md. 44: 85–100 Pekiyi, 70–84,99 İyi, 60–69,99 Orta, 50–59,99 Geçer, 0–49,99 Geçmez. */
    fun derece(puan: Double): String = when {
        puan >= 85 -> "Pekiyi"
        puan >= 70 -> "İyi"
        puan >= 60 -> "Orta"
        puan >= 50 -> "Geçer"
        else -> "Geçmez"
    }

    /** Tam sayı puan (ölçek toplamı) için: "78 / 100". */
    fun puanMetni(puan: Double): String = puan.toInt().toString()

    /** Kontrol listesinde kullanıcıya gösterilen kısa metin: "79 · İyi". */
    fun ozet(puan: Double) = "${puanMetni(puan)} · ${derece(puan)}"

    /** Yönetmelik md. 49/2: sonuç, teslimi izleyen 10 işgünü içinde duyurulur ve e-Okul'a işlenir. */
    fun duyuruSonGunu(teslim: LocalDate): LocalDate {
        var t = teslim
        var n = 0
        while (n < 10) {
            t = t.plusDays(1)
            if (t.dayOfWeek != java.time.DayOfWeek.SATURDAY && t.dayOfWeek != java.time.DayOfWeek.SUNDAY) n++
        }
        return t
    }

    /** Konu listesi başlığı için sınıf düzeyi adı. */
    fun seviyeAdi(s: Seviye) = when (s) {
        Seviye.HZ -> "Hazırlık"
        Seviye.S9 -> "9. sınıf"
        Seviye.S10 -> "10. sınıf"
        Seviye.S11 -> "11. sınıf"
        Seviye.S12 -> "12. sınıf"
    }
}
