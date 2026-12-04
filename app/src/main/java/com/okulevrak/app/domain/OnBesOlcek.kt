package com.okulevrak.app.domain

import com.okulevrak.app.data.model.OdevDurumu

/**
 * Zümrenin 20 ölçütlü ölçeği (Proje ve Performans notları için aynı yapı).
 *
 * Her ölçüt 1–5 düzeyindedir (1 Zayıf · 2 Kabul edilebilir · 3 Orta · 4 İyi · 5 Çok iyi).
 * Puan = 20 ölçütün toplamı; en az 20, en çok 100.
 *
 * Kaynak: sınıf değerlendirme dosyasındaki "Ölçüt1" (proje) ve "Ölçüt2" (performans) sayfaları.
 * Ölçüt sayısı ve adları dosyayla birebir aynıdır.
 */
object OnBesOlcek {
    const val OLCUT_SAYISI = 20
    const val EN_AZ_DUZEY = 1
    const val EN_COK_DUZEY = 5
    const val EN_AZ_PUAN = OLCUT_SAYISI * EN_AZ_DUZEY
    const val EN_COK_PUAN = OLCUT_SAYISI * EN_COK_DUZEY

    val DUZEY_ADLARI = listOf("Zayıf", "Kabul edilebilir", "Orta", "İyi", "Çok iyi")

    /** Ölçütler: ad, grup adı. Sıra dosyadaki sırayla aynıdır. */
    class Olcut(val ad: String, val grup: String)

    /** Proje ölçeği: ölçüt listesi (3 grup, 20 ölçüt). */
    val PROJE: List<Olcut> = listOf(
        "1. PROJE HAZIRLAMA" to listOf(
            "Projenin amacını belirleme.",
            "Projenin amacına uygun çalışma planı yapma.",
            "Farklı kaynaklardan bilgi toplama.",
            "Hazırlamaya istekli oluş.",
            "Projeyi plana göre gerçekleştirme.",
        ),
        "2. PROJE İÇERİĞİ" to listOf(
            "Türkçe'yi doğru ve düzgün kullanma.",
            "Gösterilen özen, temizlik, tertip ve düzen.",
            "Bilgilerin doğruluğu.",
            "Toplanan bilgileri düzenleme.",
            "Toplanan bilgileri analiz etme.",
            "Elde edilen bilgilerden çıkarımda bulunma.",
            "Amaca ve hedeflere uygun tasarım.",
            "Yaratıcılık yeteneğini kullanma.",
            "Kritik düşünme becerisini kullanma.",
            "Çalışma raporu hazırlama.",
        ),
        "3. PROJE GÖREV SUNUMU" to listOf(
            "Türkçe'yi doğru ve düzgün konuşma.",
            "Konu ile ilgili kavramları anlama ve anlatma.",
            "Akıcı bir dil ve beden dilini kullanma.",
            "Ödevin zamanında teslim edilmesi.",
            "Sunum sırasında özgüvene sahip olma.",
        ),
    ).flatMap { (grup, adlar) -> adlar.map { Olcut(it, grup) } }

    /** Performans ölçeği (1. ve 2. performans notu): ölçüt listesi (5 grup, 20 ölçüt). */
    val PERFORMANS: List<Olcut> = listOf(
        "1. DERSE HAZIRLIK" to listOf(
            "Kaynak bilgisi sorgulama.",
            "Bilgi kaynaklarını kendisi bulur.",
            "Bilgiyi nereden edineceğini bildiğini söyler.",
            "Derse değişik yardımcı kaynaklarla gelir.",
            "Derse hazırlıklı gelir.",
        ),
        "2. ETKİNLİKLERE KATILIM" to listOf(
            "Kendiliğinden söz alarak görüşünü söyler.",
            "Kendisine görüşü sorulduğunda konuşur.",
            "Belirttiği görüş ve verdiği örnekler özgündür.",
            "Yeni ve özgün sorular sorar.",
            "Dersi dinlediğini gösteren özgün sorular sorar.",
        ),
        "3. ARAŞTIRMA-GÖZLEM" to listOf(
            "Bilgi toplamak için çeşitli kaynaklara başvurur.",
            "Verilenden farklı kaynakları da araştırır.",
            "İnceleme ve araştırma ödevlerini özenir.",
            "Gözlemlerinde mantıklı çıkarımlarda bulunur.",
            "Araştırma-incelemede genellemeler yapar.",
        ),
        "4. SUNUM" to listOf(
            "Verilenlerden grafik ve çizelgeler oluşturur.",
            "Yönteme uygun deney yapar.",
        ),
        "5. UYGULAMA" to listOf(
            "Derslere zamanında girer.",
            "Dersin akışını bozmaz.",
            "Ödevlerini zamanında hazırlayarak sunar.",
        ),
    ).flatMap { (grup, adlar) -> adlar.map { Olcut(it, grup) } }

    /** Performans notunun veri kaynakları (her biri ölçütlerin bir bölümünü belirler). */
    enum class Kaynak { TAHTA, ODEV, KITAP, GEC, AKIS, UYKU, OGRETMEN_SAYGI, ARKADAS_SAYGI }

    /**
     * 1. performans (performans ödevi): 20 ölçütün dağılımı tahta %50 (10), ödev %30 (6), kitap %20 (4).
     * Dizinler [PERFORMANS] listesindeki sıradır (0'dan başlar).
     * Tahta: söz alma, görüş, özgün soru, çıkarım, genelleme, grafik ve deney (2.1–2.5, 3.1, 3.4, 3.5, 4.1, 4.2).
     * Ödev: zamanında sunma, özen, kaynak ve araştırma (1.3, 3.2, 3.3, 5.1, 5.2, 5.3).
     * Kitap: kaynak sorgulama, bulma, yardımcı kaynak, hazırlıklılık (1.1, 1.2, 1.4, 1.5).
     */
    val BIRINCI_PERFORMANS: Map<Kaynak, List<Int>> = mapOf(
        Kaynak.TAHTA to listOf(5, 6, 7, 8, 9, 10, 13, 14, 15, 16),
        Kaynak.ODEV to listOf(2, 11, 12, 17, 18, 19),
        Kaynak.KITAP to listOf(0, 1, 3, 4),
    )

    /**
     * 2. performans (ders içi): beş olumsuz kayıt türü eşit paylıdır, her biri 4 ölçüt.
     * Dizinler [PERFORMANS] listesindeki sıradır.
     */
    val IKINCI_PERFORMANS: Map<Kaynak, List<Int>> = mapOf(
        Kaynak.GEC to listOf(4, 17, 19, 2),
        Kaynak.AKIS to listOf(18, 6, 8, 16),
        Kaynak.UYKU to listOf(5, 9, 13, 14),
        Kaynak.OGRETMEN_SAYGI to listOf(3, 15, 7, 12),
        Kaynak.ARKADAS_SAYGI to listOf(10, 11, 0, 1),
    )

    /** Puan = 20 ölçütün düzeylerinin toplamı; en az 20, en çok 100. */
    fun puan(duzeyler: List<Int>): Int = duzeyler.sumOf { it.coerceIn(EN_AZ_DUZEY, EN_COK_DUZEY) }

    /** Yönetmelik md. 44 derece aralıkları (tam puan üzerinden). */
    fun derece(puan: Int): String = when {
        puan >= 85 -> "Pekiyi"
        puan >= 70 -> "İyi"
        puan >= 60 -> "Orta"
        puan >= 50 -> "Geçer"
        else -> "Geçmez"
    }

    /**
     * Kaynak düzeylerinden 20 ölçütün düzeyleri. Düzeyi olmayan kaynağın ölçütleri Orta (3) sayılır.
     * Her kaynağın düzeyi, bağlı olduğu bütün ölçütlere aynen yazılır.
     */
    fun duzeyler(kaynakDuzeyi: Map<Kaynak, Int>, dagilim: Map<Kaynak, List<Int>>): List<Int> {
        val d = MutableList(OLCUT_SAYISI) { 3 }
        dagilim.forEach { (kaynak, dizinler) ->
            val lv = (kaynakDuzeyi[kaynak] ?: 3).coerceIn(EN_AZ_DUZEY, EN_COK_DUZEY)
            dizinler.forEach { d[it] = lv }
        }
        return d
    }

    /** Kontrol listesindeki oranı düzeye çevirir (oran 0..1). */
    fun oranDuzeyi(oran: Double): Int = when {
        oran >= 0.95 -> 5
        oran >= 0.80 -> 4
        oran >= 0.60 -> 3
        oran >= 0.40 -> 2
        else -> 1
    }

    /** Olumsuz kayıt sayısından düzey (az olan daha iyi). */
    fun sayiDuzeyi(kayit: Int): Int = when {
        kayit <= 0 -> 5
        kayit == 1 -> 4
        kayit == 2 -> 3
        kayit <= 4 -> 2
        else -> 1
    }

    /** Ödev kontrolü: yaptı = 1, yarım = 0,5; "kontrolde yok" ve "okulda yok" sayılmaz. Veri yoksa null. */
    fun odevOrani(durumlar: List<OdevDurumu>): Double? {
        val sayilan = durumlar.filter { it != OdevDurumu.KONTROLDE_YOK && it != OdevDurumu.VERILISTE_YOK }
        if (sayilan.isEmpty()) return null
        return sayilan.sumOf { if (it == OdevDurumu.YAPTI) 1.0 else if (it == OdevDurumu.YARIM) 0.5 else 0.0 } / sayilan.size
    }

    /** Her özgün soru, kalkış sayısını artırmadan eklenen bonus puandır (bir "çözdü" kadar). */
    const val OZGUN_SORU_PUANI = 3

    /**
     * Tahta ve soru çözme oranı: kalkış puanları toplamı (her kalkış 3 üzerinden) artı özgün soru bonusu,
     * kalkış sayısı × 3'e bölünür; en çok 1. Özgün soru kalkış sayılmaz, paydayı büyütmez.
     * Puanı olmayan sonuçlar (atla, derste yok) listeye girmez. Hiç kalkış yoksa null.
     */
    fun tahtaOrani(puanlar: List<Int>, ozgunSayisi: Int = 0): Double? {
        if (puanlar.isEmpty()) return null
        val toplam = puanlar.sum() + ozgunSayisi * OZGUN_SORU_PUANI
        return (toplam.toDouble() / (3.0 * puanlar.size)).coerceAtMost(1.0)
    }
}
