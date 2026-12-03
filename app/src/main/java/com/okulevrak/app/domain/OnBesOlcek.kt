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

    /** Ölçütlerin dizin sabitleri (PERFORMANS listesinde). */
    object P {
        const val KITAP_YARDIMCI = 3      // Derse değişik yardımcı kaynaklarla gelir
        const val KITAP_HAZIRLIKLI = 4    // Derse hazırlıklı gelir
        const val TAHTA_KONUSUR = 6       // Kendisine görüşü sorulduğunda konuşur
        const val TAHTA_OZGUN = 7         // Belirttiği görüş ve verdiği örnekler özgündür
        const val ARASTIRMA_OZEN = 12     // İnceleme ve araştırma ödevlerini özenir
        const val CIKARIM = 13            // Gözlemlerinde mantıklı çıkarımlarda bulunur
        const val ZAMANINDA_GIRER = 17    // Derslere zamanında girer
        const val AKISI_BOZMAZ = 18       // Dersin akışını bozmaz
        const val ODEV_ZAMANINDA = 19     // Ödevlerini zamanında hazırlayarak sunar
    }

    /** Ölçüt 1..5 düzeyi için tam puan: düzeyler toplamı, 20..100 aralığında. */
    fun puan(duzeyler: List<Int>): Int = duzeyler.sumOf { it.coerceIn(EN_AZ_DUZEY, EN_COK_DUZEY) }

    /** Yönetmelik md. 44 derece aralıkları (tam puan üzerinden). */
    fun derece(puan: Int): String = when {
        puan >= 85 -> "Pekiyi"
        puan >= 70 -> "İyi"
        puan >= 60 -> "Orta"
        puan >= 50 -> "Geçer"
        else -> "Geçmez"
    }

    /** Sonucu döndürür: düzeyler ve hedefe ulaşılıp ulaşılmadığı. */
    class Dagitim(val duzeyler: List<Int>, val hedefeUlasti: Boolean)

    /**
     * Toplam nota göre dağıtım.
     *
     * [sabit]: veriden gelen ölçütler (dizin → düzey). Bunlar değişmez.
     * Kalan ölçütler, toplam [toplam] olacak şekilde 1..5 arasında düzgünce dağıtılır.
     * Toplam sabit ölçütlerle ulaşılamazsa en yakın değer kullanılır ve [Dagitim.hedefeUlasti] false olur.
     */
    fun dagit(toplam: Int, sabit: Map<Int, Int> = emptyMap()): Dagitim {
        val n = OLCUT_SAYISI
        val duzeyler = MutableList(n) { 0 }
        sabit.forEach { (i, d) -> if (i in 0 until n) duzeyler[i] = d.coerceIn(EN_AZ_DUZEY, EN_COK_DUZEY) }
        val bos = (0 until n).filter { it !in sabit.keys }
        val sabitToplam = (0 until n).filter { it in sabit.keys }.sumOf { duzeyler[it] }
        val hedef = toplam.coerceIn(EN_AZ_PUAN, EN_COK_PUAN)
        if (bos.isEmpty()) return Dagitim(duzeyler, sabitToplam == hedef)
        val kalanHedef = (hedef - sabitToplam).coerceIn(bos.size * EN_AZ_DUZEY, bos.size * EN_COK_DUZEY)
        // Her boş ölçüte taban düzey, kalan birimler sırayla +1 olarak dağıtılır (düzgün dağılım).
        val taban = kalanHedef / bos.size
        val artan = kalanHedef % bos.size
        bos.forEachIndexed { k, i -> duzeyler[i] = if (k < artan) taban + 1 else taban }
        return Dagitim(duzeyler, duzeyler.sum() == hedef)
    }

    /** Kontrol listesindeki oranı düzeye çevirir (oran 0..1). */
    fun oranDuzeyi(oran: Double): Int = when {
        oran >= 0.95 -> 5
        oran >= 0.80 -> 4
        oran >= 0.60 -> 3
        oran >= 0.40 -> 2
        else -> 1
    }

    /** Geç gelme / akışı bozma sayısından düzey (az olan daha iyi). */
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

    /** Tahtaya kalkma: sonuç puanlarının (her kalkış 3 üzerinden) oranı. Puanı olmayan sonuçlar listeye girmez. */
    fun tahtaOrani(puanlar: List<Int>): Double? {
        if (puanlar.isEmpty()) return null
        return puanlar.sum().toDouble() / (3.0 * puanlar.size)
    }

    /**
     * Veriye göre sabit düzeyler: ödev, kitap, tahta/soru ve geç/akış/uyuma gibi kontrol listesi kayıtlarından.
     * Veri olmayan ölçütler sabit değildir (toplam nota göre dağılır).
     */
    fun performansSabitleri(
        odevOrani: Double? = null,
        kitapOrani: Double? = null,
        tahtaOrani: Double? = null,
    ): Map<Int, Int> = buildMap {
        odevOrani?.let { d -> put(P.ODEV_ZAMANINDA, oranDuzeyi(d)); put(P.ARASTIRMA_OZEN, oranDuzeyi(d)) }
        kitapOrani?.let { d -> put(P.KITAP_YARDIMCI, oranDuzeyi(d)); put(P.KITAP_HAZIRLIKLI, oranDuzeyi(d)) }
        tahtaOrani?.let { d ->
            val k = oranDuzeyi(d)
            put(P.TAHTA_KONUSUR, k); put(P.TAHTA_OZGUN, k); put(P.CIKARIM, k)
        }
    }

    /** Ders içi (2. performans) sabitleri: geç gelme ve akış/uyuma kayıt sayılarından. */
    fun dersIciSabitleri(gecSayi: Int?, akisSayi: Int?): Map<Int, Int> = buildMap {
        gecSayi?.let { put(P.ZAMANINDA_GIRER, sayiDuzeyi(it)) }
        akisSayi?.let { put(P.AKISI_BOZMAZ, sayiDuzeyi(it)) }
    }
}
