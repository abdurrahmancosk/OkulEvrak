package com.okulevrak.app.domain

import com.okulevrak.app.belge.AdBicimi
import com.okulevrak.app.belge.Belge
import com.okulevrak.app.belge.Hiza
import com.okulevrak.app.belge.Metin
import com.okulevrak.app.belge.Oge
import com.okulevrak.app.belge.Parca
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Proje değerlendirme ölçeği belgesi (yazdırılabilir; boş ya da bir öğrencinin değerlendirmesiyle doldurulmuş). */
object ProjeBelgesi {
    private val TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun olcek(
        okul: String, yil: String, ogretmen: String,
        ogrenci: String? = null, sinif: String? = null, konu: String? = null,
        teslim: LocalDate? = null, duzeyler: List<Int>? = null, yorum: String = "",
    ): Belge {
        val satirlar = ProjeOlcegi.OLCUTLER.mapIndexed { i, o ->
            val d = duzeyler?.getOrNull(i)
            fun hucre(duzey: Int) = (if (d == duzey) "[X] " else "") + o.aciklamalar[duzey]
            listOf(
                "${o.ad}\n(${o.surec} · ${o.agirlik} puan)", hucre(4), hucre(3), hucre(2), hucre(1),
                d?.let { "%.1f".format(o.agirlik * it / 4.0).replace('.', ',') } ?: "",
            )
        }
        val puan = duzeyler?.let { ProjeOlcegi.puan(it) }
        return Belge(buildList {
            add(Oge.Baslik(okul, "PROJE DEĞERLENDİRME ÖLÇEĞİ", "$yil Eğitim-Öğretim Yılı · Matematik · Analitik dereceli puanlama anahtarı"))
            add(Oge.Izgara(listOf(
                "Öğrencinin adı soyadı" to (ogrenci?.let { AdBicimi.duzelt(it) } ?: ""),
                "Sınıfı" to (sinif ?: ""),
                "Teslim tarihi" to (teslim?.format(TARIH) ?: ""),
                "Proje konusu" to (konu ?: ""),
            ), 2))
            add(Oge.AraBaslik("DEĞERLENDİRME ÖLÇÜTLERİ (her ölçüt için bir düzey işaretlenir)"))
            add(Oge.Tablo(
                listOf("Ölçüt", "Çok iyi (%100)", "İyi (%75)", "Orta (%50)", "Geliştirilmeli (%25)", "Puan"),
                listOf(2.2f, 3f, 3f, 3f, 3f, 0.9f), satirlar,
            ))
            val toplam = if (puan != null) "TOPLAM PUAN: ${ProjeOlcegi.puanMetni(puan)} / 100 · ${ProjeOlcegi.derece(puan)}"
            else "TOPLAM PUAN: …… / 100"
            add(Oge.Paragraf(Metin(listOf(listOf(Parca(toplam, kalin = true)))), Hiza.SOL, 1.05f, 8f))
            if (yorum.isNotBlank()) add(Oge.Satir("Öğretmen görüşü", Metin.duz(yorum)))
            add(Oge.Paragraf(Metin.duz(
                "Puan dereceleri (Ortaöğretim Kurumları Yönetmeliği md. 44): 85–100 Pekiyi · 70–84,99 İyi · 60–69,99 Orta · 50–59,99 Geçer · 0–49,99 Geçmez. " +
                    "Proje, öğrencinin kendi çabasıyla hazırlanmalı; veli ve dış katkı sınırlı tutulmalıdır. Sonuç, teslimi izleyen 10 işgünü içinde öğrenciye duyurulur ve e-Okul'a işlenir."),
                Hiza.IKI_YANA, 0.9f, 8f))
            add(Oge.Imza(listOf(
                Oge.Imza.blok("Matematik Öğretmeni", ogretmen, listOf("Değerlendiren", "…/…/……")),
                Oge.Imza.blok("Öğrenci", null, listOf("Gördüm", "…/…/……")),
            )))
        })
    }

    fun dosyaAdi(ogrenci: String?) = "Proje değerlendirme ölçeği" + (ogrenci?.let { " - " + AdBicimi.duzelt(it) } ?: "")
        .replace(Regex("""[\\/:*?"<>|]"""), "-")
}
