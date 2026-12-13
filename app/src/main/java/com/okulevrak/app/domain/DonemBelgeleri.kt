package com.okulevrak.app.domain

import com.okulevrak.app.belge.AdBicimi
import com.okulevrak.app.belge.Belge
import com.okulevrak.app.belge.Hiza
import com.okulevrak.app.belge.Metin
import com.okulevrak.app.belge.Oge
import com.okulevrak.app.belge.Parca
import java.util.Locale

/**
 * 1. ve 2. performans notlarının değerlendirme ölçeği belgeleri (yazdırılabilir; boş ya da bir öğrencinin
 * dönem ayrıntısıyla doldurulmuş). Proje ölçeği için [ProjeBelgesi] kullanılır.
 */
object DonemBelgeleri {
    private fun yuzde(o: Double?) = o?.let { "%" + Math.round(it * 100) } ?: "veri yok"
    private fun kalin(s: String) = Oge.Paragraf(Metin(listOf(listOf(Parca(s, kalin = true)))), Hiza.SOL, 1.05f, 8f)
    private val KAYNAK_ADLARI = mapOf(
        OnBesOlcek.Kaynak.TAHTA to "Tahtaya kalkma ve soru çözme",
        OnBesOlcek.Kaynak.ODEV to "Ödev kontrolü",
        OnBesOlcek.Kaynak.KITAP to "Kitap kontrolü",
    )
    private val KAYNAK_KISA = mapOf(
        OnBesOlcek.Kaynak.TAHTA to "Tahta", OnBesOlcek.Kaynak.ODEV to "Ödev", OnBesOlcek.Kaynak.KITAP to "Kitap",
    )

    private fun ust(okul: String, yil: String, ad: String, ogrenci: String?, sinif: String?, donem: Int) = listOf(
        Oge.Baslik(okul, ad, "$yil Eğitim-Öğretim Yılı · Matematik · $donem. dönem"),
        Oge.Izgara(listOf("Öğrencinin adı soyadı" to (ogrenci?.let { AdBicimi.duzelt(it) } ?: ""), "Sınıfı" to (sinif ?: "")), 2),
    )

    private fun imza(ogretmen: String) = Oge.Imza(listOf(
        Oge.Imza.blok("Matematik Öğretmeni", ogretmen, listOf("Değerlendiren", "…/…/……")),
    ))

    /** 1. performans (performans ödevi) ölçeği: 20 ölçüt; düzeyler tahta, ödev ve kitap kontrolünden gelir. */
    fun birinci(
        okul: String, yil: String, ogretmen: String, donem: Int,
        ogrenci: String? = null, sinif: String? = null, a: NotAyrintisi? = null,
    ): Belge {
        val kaynakOf = OnBesOlcek.BIRINCI_PERFORMANS.flatMap { (k, l) -> l.map { it to k } }.toMap()
        val satirlar = OnBesOlcek.PERFORMANS.mapIndexed { i, o ->
            val d = a?.takeIf { it.birinciVar }?.birinciDuzeyler?.get(i)
            listOf("${i + 1}. ${o.ad}", KAYNAK_KISA.getValue(kaynakOf.getValue(i))) +
                (5 downTo 0).map { duzey -> if (d == duzey) "X" else "" } + listOf(d?.toString() ?: "")
        }
        return Belge(buildList {
            addAll(ust(okul, yil, "1. PERFORMANS DEĞERLENDİRME ÖLÇEĞİ", ogrenci, sinif, donem))
            add(Oge.AraBaslik("DEĞERLENDİRME ÖLÇÜTLERİ (her ölçüt için bir düzey; 0 Hiç · 1 Zayıf · 2 Kabul edilebilir · 3 Orta · 4 İyi · 5 Çok iyi)"))
            add(Oge.Tablo(
                listOf("Ölçüt", "Kaynak", "5", "4", "3", "2", "1", "0", "Düzey"),
                listOf(5.0f, 1.1f, 0.65f, 0.65f, 0.65f, 0.65f, 0.65f, 0.65f, 1.0f), satirlar,
            ))
            if (a != null && a.birinciVar) {
                add(Oge.AraBaslik("PUANIN FAKTÖRLERİ"))
                val sat = OnBesOlcek.Kaynak.entries.map { k ->
                    val veri = when (k) {
                        OnBesOlcek.Kaynak.TAHTA -> if (a.tahtaKalkis == 0) "Kalkış yok" else
                            "${a.tahtaKalkis} kalkış, ${a.tahtaPuani}/${3 * a.tahtaKalkis} puan" + (if (a.ozgunSoru > 0) ", ${a.ozgunSoru} özgün soru (+${a.ozgunSoru * OnBesOlcek.OZGUN_SORU_PUANI})" else "")
                        OnBesOlcek.Kaynak.ODEV -> if (a.odevSayilan == 0) "Ödev kaydı yok" else
                            "${a.odevSayilan} ödevde ${fmt(a.odevPuani)} tam yapılmış"
                        OnBesOlcek.Kaynak.KITAP -> if (a.kitapSayilan == 0) "Kitap kaydı yok" else
                            "${a.kitapSayilan} kontrolde ${a.kitapGetirdi} getirdi"
                    }
                    listOf(KAYNAK_ADLARI.getValue(k), veri, yuzde(a.kaynakOrani(k)), (a.kaynakDuzeyi(k) ?: 3).toString() + if (a.kaynakDuzeyi(k) == null) " (Orta sayıldı)" else "",
                        "${a.kaynakPuani(k)} / ${a.kaynakEnCok(k)}", a.kaynakKirilan(k).toString())
                }
                add(Oge.Tablo(listOf("Kaynak", "Veri", "Oran", "Düzey", "Alınan puan", "Kırılan puan"), listOf(2.4f, 3.2f, 0.9f, 1.4f, 1.3f, 1.2f), sat))
                add(kalin("1. PERFORMANS NOTU: ${a.birinciToplam} / 100 · ${OnBesOlcek.derece(a.birinciToplam)}"))
            } else {
                add(kalin("1. PERFORMANS NOTU: …… / 100"))
            }
            add(Oge.Paragraf(Metin.duz(
                "Not, 20 ölçütün düzeylerinin toplamıdır (0–100). Her ölçüt, bağlı olduğu kaynağın kontrol listesindeki başarı oranına göre " +
                    "düzeylenir: %95 ve üstü 5 · %80–94 4 · %60–79 3 · %40–59 2 · %40'ın altı 1 · hiç yapılmamış (%0) 0. " +
                    "Kaynaklar: tahtaya kalkma ve soru çözme %50 (10 ölçüt), ödev kontrolü %30 (6 ölçüt), kitap kontrolü %20 (4 ölçüt). " +
                    "Tahtada her kalkış 3 puan üzerinden değerlendirilir (çözdü 3, yardımla çözdü 2, kısmen 1, çözemedi 0); özgün soru kalkış sayılmaz, " +
                    "her biri +3 puan ekler (oran en çok %100). Ödevde yaptı 1, yarım 0,5, yapmadı 0; kitapta getirdi / getirmedi oranına bakılır. " +
                    "Verisi olmayan kaynağın ölçütleri Orta (3) sayılır. Puan dereceleri (Ortaöğretim Kurumları Yönetmeliği md. 44): 85–100 Pekiyi · 70–84 İyi · 60–69 Orta · 50–59 Geçer · 0–49 Geçmez."),
                Hiza.IKI_YANA, 0.9f, 8f))
            add(imza(ogretmen))
        })
    }

    /** 2. performans (ders içi) ölçeği: yarısı tema sonu sınavları, yarısı ders içi davranış. */
    fun ikinci(
        okul: String, yil: String, ogretmen: String, donem: Int,
        ogrenci: String? = null, sinif: String? = null, a: NotAyrintisi? = null,
    ): Belge {
        val sinavPuan = a?.sinavlar?.toMap() ?: emptyMap()
        val temalar = ((2..7).toList() + sinavPuan.keys).distinct().sorted()
        val sinavSatirlari = temalar.map { t -> listOf("Tema $t sonu sınavı", sinavPuan[t]?.toString() ?: "", "50") }
        val davranisSatirlari = OnBesOlcek.OLUMSUZ_TURLER.indices.map { i ->
            listOf(
                NotAyrintisi.TUR_ADLARI[i], a?.kayitSayilari?.get(i)?.toString() ?: "",
                a?.let { (it.kayitSayilari[i] * OnBesOlcek.KAYIT_KESINTISI).coerceAtMost(OnBesOlcek.TUR_PUANI).toString() } ?: "",
                a?.let { "${it.turKalan(i)}" } ?: "", "${OnBesOlcek.TUR_PUANI}",
            )
        }
        return Belge(buildList {
            addAll(ust(okul, yil, "2. PERFORMANS DEĞERLENDİRME ÖLÇEĞİ (DERS İÇİ)", ogrenci, sinif, donem))
            add(Oge.AraBaslik("A) TEMA SONU SINAVLARI (50 puan: sınavların ortalaması)"))
            add(Oge.Tablo(listOf("Sınav", "Alınan puan", "En çok"), listOf(4f, 2f, 1.2f), sinavSatirlari +
                listOf(listOf("Ortalama (yuvarlanmış)", a?.sinavPuani?.toString() ?: "", "50"))))
            add(Oge.AraBaslik("B) DERS İÇİ DAVRANIŞ (50 puan: her tür 10 puan, her olumsuz kayıt 2 puan kırar)"))
            add(Oge.Tablo(listOf("Olumsuz davranış türü", "Kayıt", "Kırılan puan", "Kalan puan", "En çok"), listOf(3.6f, 1f, 1.5f, 1.4f, 1f),
                davranisSatirlari + listOf(listOf("Davranış toplamı", "", a?.davranisKirilan?.toString() ?: "", a?.davranisPuani?.toString() ?: "", "50"))))
            if (a != null && a.ikinciVar) {
                add(kalin("2. PERFORMANS NOTU: ${a.sinavPuani} (sınav) + ${a.davranisPuani} (davranış) = ${a.ikinciToplam} / 100 · ${OnBesOlcek.derece(a.ikinciToplam)}"))
            } else {
                add(kalin(if (a != null) "2. PERFORMANS NOTU: tema sınavı puanı girilmediği için yazılmadı"
                else "2. PERFORMANS NOTU: …… (sınav) + …… (davranış) = …… / 100"))
            }
            add(Oge.Paragraf(Metin.duz(
                "Not iki yarıdan oluşur: (a) dönemdeki tema sonu sınavlarının ortalaması (her sınav 50 puan üzerinden), (b) ders içi davranış puanı. " +
                    "Öğrenci davranıştan 50 puanla başlar; geç gelme, dersin akışını bozma, derste uyuma, öğretmene saygısızlık ve arkadaşa saygısızlık " +
                    "eşit ağırlıklıdır (her tür 10 puan). Her olumsuz kayıt kendi türünün payından 2 puan düşürür; bir tür 5 kayıtta 0'a iner, eksiye düşmez. " +
                    "Hiç olumsuz kayıt yoksa davranış puanı 50'dir. Dönemde tema sınavı girilmemişse 2. performans notu yazılmaz. " +
                    "Puan dereceleri (Ortaöğretim Kurumları Yönetmeliği md. 44): 85–100 Pekiyi · 70–84 İyi · 60–69 Orta · 50–59 Geçer · 0–49 Geçmez."),
                Hiza.IKI_YANA, 0.9f, 8f))
            add(imza(ogretmen))
        })
    }

    private fun fmt(d: Double) = if (d == Math.floor(d)) d.toInt().toString() else String.format(Locale("tr"), "%.1f", d)

    fun dosyaAdi(ad: String, ogrenci: String?) =
        (ad + (ogrenci?.let { " - " + AdBicimi.duzelt(it) } ?: "")).replace(Regex("""[\\/:*?"<>|]"""), "-")
}
