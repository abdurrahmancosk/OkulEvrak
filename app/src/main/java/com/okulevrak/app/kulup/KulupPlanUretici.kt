package com.okulevrak.app.kulup

import com.okulevrak.app.data.model.KulupPlanSatiri
import com.okulevrak.app.data.pansiyon.TrMetin

/**
 * Kulüp yıllık çalışma planı taslağı: Eylül–Haziran, her ay için yapılacak çalışmalar, amaç ve belirli gün ve
 * haftalar. Kulübün adına göre hazır şablon seçilir (Medya ve Bilgi Okuryazarlığı, Matematik); diğer kulüpler
 * için genel şablon kullanılır. Öğretmen her ayı sonradan düzenleyebilir.
 */
object KulupPlanUretici {
    /** Eylül'den Haziran'a. */
    val AYLAR = listOf(9, 10, 11, 12, 1, 2, 3, 4, 5, 6)
    const val SORUMLU = "Danışman öğretmen(ler), kulüp temsilcisi ve kulüp üyeleri"

    private data class Ay(val calismalar: List<String>, val amac: String)
    private class Sablon(val alanlar: Set<String>, val aylar: Map<Int, Ay>)

    fun uret(kulupAdi: String, kulupId: Long): List<KulupPlanSatiri> {
        val s = sablon(kulupAdi)
        return AYLAR.map { ay ->
            val a = s.aylar.getValue(ay)
            val calismalar = (BASLANGIC[ay].orEmpty() + a.calismalar + BITIS[ay].orEmpty())
            KulupPlanSatiri(
                kulupId = kulupId, ay = ay, hafta = null,
                etkinlik = calismalar.joinToString("\n"),
                hedef = a.amac,
                sorumlu = SORUMLU,
                belirliGun = BelirliGunler.ayin(ay, s.alanlar).joinToString("\n"),
            )
        }
    }

    /** Şablonun adı (kullanıcıya bilgi için). */
    fun sablonAdi(kulupAdi: String): String = when (sablon(kulupAdi)) {
        MEDYA -> "Medya ve Bilgi Okuryazarlığı"
        MATEMATIK -> "Matematik"
        else -> "genel"
    }

    private fun sablon(kulupAdi: String): Sablon {
        val ad = TrMetin.sade(kulupAdi)
        return when {
            "MEDYA" in ad || "OKURYAZAR" in ad || "GAZETE" in ad -> MEDYA
            "MATEMATIK" in ad || "AKIL VE ZEKA" in ad -> MATEMATIK
            else -> GENEL
        }
    }

    /**
     * Her kulüpte yapılan, Sosyal Etkinlikler Yönetmeliğinin istediği yönetsel çalışmalar: kulüp temsilcisinin
     * seçimi (Md. 4, 17), EK-7/b yıllık planın müdür onayına sunulması ve öğrenci listesinin kurula verilmesi
     * (Md. 16), belgeler (Md. 7, EK-1/EK-2) ve e-Okul Sosyal Etkinlik Modülüne işleme (Md. 8, 9, 16).
     */
    private val BASLANGIC = mapOf(
        9 to listOf(
            "Kulübün tanıtılması ve öğrencilerin kulübe kaydı",
            TEMSILCI_SECIMI,
            "Yıllık çalışma planının (EK-7/b) öğrencilerle birlikte hazırlanması ve okul müdürünün onayına sunulması",
            "Kulüp ve toplum hizmetine katılan öğrenci listesinin sosyal etkinlikler kuruluna verilmesi; toplum hizmeti çalışmalarının belirlenmesi",
            KURUL_ETKINLIKLERI,
        ),
    )
    private val BITIS = mapOf(
        1 to listOf("1. dönem çalışmalarının değerlendirilmesi ve dönem faaliyet raporunun hazırlanması"),
        6 to listOf(
            "Yıl sonu kulüp toplantısı; yıl içindeki çalışmaların değerlendirilmesi",
            "Katılım ve başarı belgelerinin (EK-1, EK-2) düzenlenmesi; yıl sonu faaliyet raporunun hazırlanması",
            "Sosyal etkinliklerin ve verilen belgelerin e-Okul Sosyal Etkinlik Modülüne işlenmesi",
        ),
    )

    /** Maarif kılavuzu 9.2 takvimi: eylem planından uygun etkinliklerin kulüp planlarına alınması (15–25 Eylül). */
    const val KURUL_ETKINLIKLERI = "Sosyal etkinlikler kurulunca kulüple ilişkilendirilen etkinliklerin (protokol, belirli gün ve haftalar, " +
        "millî bayramlar) ve okul temelli sosyal etkinlikler eylem planındaki uygun etkinliklerin plana yansıtılması"

    const val TEMSILCI_SECIMI = "Kulüp temsilcisinin üyeler arasından seçilmesi ve görev dağılımının yapılması"

    /**
     * Yönetmelikte artık bulunmayan genel kurul / yönetim kurulu ifadelerini içeren eski plan satırlarının
     * güncel karşılıkları (önceki sürümlerle oluşturulmuş planlar için).
     */
    val ESKI_SATIRLAR: Map<String, List<String>> = mapOf(
        "Genel kurul toplantısı; kulüp yönetim kurulunun (başkan, başkan yardımcısı, sekreter, sayman) seçilmesi" to listOf(TEMSILCI_SECIMI),
        "Yıllık çalışma planının hazırlanması ve toplum hizmeti çalışmalarının belirlenmesi" to BASLANGIC.getValue(9).drop(2).take(2),
        "Yıl sonu genel kurul toplantısı ve çalışmaların değerlendirilmesi" to BITIS.getValue(6).take(1),
        "Yıl sonu faaliyet raporunun hazırlanması; toplum hizmeti çalışmalarının e-Okul'a işlenmesi" to BITIS.getValue(6).drop(1),
    )
    const val ESKI_SORUMLU = "Danışman öğretmen(ler), kulüp yönetim kurulu"

    /** Şablondaki toplum hizmeti çalışmaları (ay → satırlar); eski planlara eklemek için. */
    fun toplumHizmetiSatirlari(kulupAdi: String): Map<Int, List<String>> =
        sablon(kulupAdi).aylar.mapValues { (_, a) -> a.calismalar.filter { it.startsWith("Toplum hizmeti") } }.filterValues { it.isNotEmpty() }

    /** Eski satırları günceller; değişiklik yoksa aynı metni döner. */
    fun guncelle(etkinlik: String): String = etkinlik.lines().flatMap { l ->
        ESKI_SATIRLAR[l.trim().removePrefix("•").trim()] ?: listOf(l)
    }.joinToString("\n")

    private val MEDYA = Sablon(
        alanlar = setOf("medya", "bilisim", "sosyal"),
        aylar = mapOf(
            9 to Ay(listOf("15 Temmuz Demokrasi ve Millî Birlik Günü anma etkinliğine katılım"),
                "Kulübün amaç ve çalışma esaslarını tanımak; demokratik seçim sürecini deneyimlemek"),
            10 to Ay(listOf(
                "Geleneksel ve yeni medya araçlarının tanıtılması (\"Medya nedir?\" söyleşisi)",
                "Haberin yapısı: 5N1K ile haber çözümleme çalışması",
                "Kulüp panosunun ve okul panosu yayın takviminin hazırlanması",
                "Cumhuriyet Bayramı için pano ve dijital afiş hazırlanması",
            ), "Medya türlerini ayırt etmek; bir haberin yapısını çözümlemek"),
            11 to Ay(listOf(
                "Güvenilir bilgi kaynakları: kaynak karşılaştırma atölyesi",
                "Atatürk Haftası: Atatürk'ün basına verdiği önem konulu sunum ve pano",
                "Öğretmenler Günü için okul içi röportaj ve kısa video çalışması",
            ), "Bilgi kaynaklarının güvenilirliğini sorgulamak; araştırma becerisi kazanmak"),
            12 to Ay(listOf(
                "Dezenformasyon ve yalan haber: doğrulama (teyit) yöntemleri atölyesi",
                "Görsel doğrulama: tersine görsel arama ve fotoğraf manipülasyonu örnekleri",
                "İnsan Hakları ve Demokrasi Haftası: ifade özgürlüğü ve sorumlu paylaşım panosu",
                "Toplum hizmeti: aile büyüklerine sahte haber ve internet dolandırıcılığına karşı bilgilendirme çalışması",
            ), "Yanlış ve yanıltıcı bilgiyi tanımak; doğrulama araçlarını kullanmak"),
            1 to Ay(listOf(
                "Çalışan Gazeteciler Günü: bir gazeteciyle söyleşi ya da röportaj çalışması",
                "Kulüp bülteninin hazırlanması",
            ), "Gazetecilik mesleğini tanımak; ekip çalışmasıyla yayın hazırlamak"),
            2 to Ay(listOf(
                "Güvenli İnternet Günü: dijital ayak izi, mahremiyet ve siber zorbalık farkındalık çalışması",
                "Dünya Radyo Günü: okul radyosu / podcast denemesi",
                "2. dönem çalışma takviminin gözden geçirilmesi",
            ), "İnternette güvenli ve etik davranmak; sesli yayın hazırlamak"),
            3 to Ay(listOf(
                "Reklamlarda ikna teknikleri çözümleme etkinliği",
                "Bilim ve Teknoloji Haftası: bilim haberlerinde veri ve grafik okuryazarlığı",
                "12 Mart ve 18 Mart için pano ve okulun sosyal medya içerikleri",
                "Kütüphaneler Haftası: kütüphanede bilgi arama ve kaynak gösterme çalışması",
                "Toplum hizmeti: Kütüphaneler Haftası'nda okul kütüphanesi için kitap bağışı kampanyası",
            ), "Medya iletilerindeki amaç ve ikna tekniklerini fark etmek; veriyi doğru yorumlamak"),
            4 to Ay(listOf(
                "Sosyal medya ve algoritmalar: yankı odası ve filtre balonu üzerine tartışma",
                "Kısa film / belgesel çözümleme etkinliği",
                "23 Nisan için okul haber bülteninin hazırlanması",
            ), "Algoritmaların bilgiye erişimi nasıl etkilediğini fark etmek"),
            5 to Ay(listOf(
                "Dünya Basın Özgürlüğü Günü: sorumlu habercilik ve etik ilkeler sunumu",
                "Toplum hizmeti: \"Doğru bilgi, güvenli internet\" bilgilendirme broşürünün hazırlanıp dağıtılması",
                "19 Mayıs için pano ve video çalışması",
            ), "Medya etiğini benimsemek; edinilen bilgiyi toplumla paylaşmak"),
            6 to Ay(listOf("Yıl boyunca üretilen içeriklerden sergi ve dijital arşiv oluşturulması"),
                "Yıl boyunca yapılan çalışmaları değerlendirmek ve paylaşmak"),
        ),
    )

    private val MATEMATIK = Sablon(
        alanlar = setOf("matematik", "bilim"),
        aylar = mapOf(
            9 to Ay(listOf("Kulüp çalışma alanlarının ve yarışmaların tanıtılması"),
                "Kulübün amaç ve çalışma esaslarını tanımak; demokratik seçim sürecini deneyimlemek"),
            10 to Ay(listOf(
                "Matematik tarihi: Harezmî, Ali Kuşçu, Cahit Arf ve dünya matematikçileri panosu",
                "Akıl ve zekâ oyunları atölyesi (sudoku, kakuro, tangram)",
                "Cumhuriyet Bayramı için pano hazırlanması",
            ), "Matematiğin tarihsel gelişimini tanımak; problem çözme stratejilerini oyunlarla geliştirmek"),
            11 to Ay(listOf(
                "Atatürk Haftası: Atatürk'ün \"Geometri\" kitabı ve Türkçe matematik terimleri etkinliği",
                "Matematik ve sanat: simetri, örüntü ve süsleme çalışması",
            ), "Matematik terimlerinin gelişimini fark etmek; matematiği sanatla ilişkilendirmek"),
            12 to Ay(listOf(
                "Sınıflar arası matematik bulmacaları yarışması",
                "Tutum, Yatırım ve Türk Malları Haftası: yüzde, faiz ve bütçe hesapları etkinliği",
                "Toplum hizmeti: ihtiyaç sahibi bir okul için matematik ve zekâ oyunu materyali hazırlanıp bağışlanması",
            ), "Matematiksel düşünmeyi yarışma ortamında kullanmak; finansal okuryazarlık geliştirmek"),
            1 to Ay(listOf("Dinamik geometri yazılımı (GeoGebra) tanıtımı ve uygulaması"),
                "Teknolojiyi matematik öğrenmede kullanmak"),
            2 to Ay(listOf(
                "Matematiksel modelleme: gerçek hayat problemi çözme atölyesi",
                "Proje yarışmaları hakkında bilgilendirme ve proje fikirlerinin belirlenmesi",
            ), "Gerçek hayat durumlarını matematiksel olarak modellemek"),
            3 to Ay(listOf(
                "Pi Günü etkinlikleri (π ezberleme yarışması, pano)",
                "Bilim ve Teknoloji Haftası: matematik ve teknoloji sunumu",
                "12 Mart ve 18 Mart için pano hazırlanması",
                "Toplum hizmeti: akran desteği; 9. sınıf öğrencilerine matematik çalışma grubu",
            ), "Matematiğin bilim ve teknolojideki yerini kavramak"),
            4 to Ay(listOf(
                "Olasılık deneyleri; veri toplama ve analiz projesi",
                "Matematik sergisi için hazırlık",
            ), "Veri toplamak, düzenlemek ve yorumlamak"),
            5 to Ay(listOf(
                "Okul matematik sergisi / matematik şenliği",
                "Toplum hizmeti: ortaokul öğrencilerine akıl oyunları atölyesi",
                "19 Mayıs için pano hazırlanması",
            ), "Öğrenilenleri sergilemek ve toplumla paylaşmak"),
            6 to Ay(listOf("Yıl içindeki çalışmaların sergilenmesi"), "Yıl boyunca yapılan çalışmaları değerlendirmek"),
        ),
    )

    private val GENEL = Sablon(
        alanlar = setOf("sosyal"),
        aylar = mapOf(
            9 to Ay(listOf("15 Temmuz Demokrasi ve Millî Birlik Günü anma etkinliğine katılım"),
                "Kulübün amaç ve çalışma esaslarını tanımak; demokratik seçim sürecini deneyimlemek"),
            10 to Ay(listOf(
                "Kulübün çalışma alanıyla ilgili tanıtım ve bilgilendirme sunumu",
                "Kulüp panosunun hazırlanması",
                "Cumhuriyet Bayramı etkinliklerine katılım",
            ), "Kulübün çalışma alanını tanımak"),
            11 to Ay(listOf(
                "Kulübün çalışma alanıyla ilgili araştırma ve inceleme çalışması",
                "Atatürk Haftası etkinliklerine katılım",
            ), "Araştırma ve sunum becerisi geliştirmek"),
            12 to Ay(listOf(
                "Belirli gün ve haftalarla ilgili pano çalışması",
                "Kulüp çalışmalarının okul panosunda paylaşılması",
                "Toplum hizmeti: okul çevresinde yardımlaşma ve dayanışma kampanyası",
            ), "Yapılan çalışmaları okulla paylaşmak"),
            1 to Ay(listOf("Dönem içinde yapılan çalışmaların derlenmesi"), "Dönem çalışmalarını değerlendirmek"),
            2 to Ay(listOf(
                "2. dönem çalışma takviminin gözden geçirilmesi",
                "Kulübün çalışma alanında uygulamalı atölye çalışması",
            ), "Kulüp alanında uygulama becerisi kazanmak"),
            3 to Ay(listOf(
                "Kulübün çalışma alanında konuk konuşmacıyla söyleşi",
                "12 Mart ve 18 Mart için pano hazırlanması",
            ), "Alanında uzman kişilerin deneyimlerinden yararlanmak"),
            4 to Ay(listOf(
                "Toplum hizmeti çalışmasının planlanması ve yürütülmesi",
                "23 Nisan etkinliklerine katılım",
            ), "Topluma hizmet bilinci kazanmak"),
            5 to Ay(listOf(
                "Yıl sonu sergisi / gösterisi için hazırlık",
                "Toplum hizmeti çalışmasının tamamlanması",
                "19 Mayıs etkinliklerine katılım",
            ), "Öğrenilenleri sergilemek ve paylaşmak"),
            6 to Ay(listOf("Yıl sonu sergisi / gösterisi"), "Yıl boyunca yapılan çalışmaları değerlendirmek"),
        ),
    )
}
