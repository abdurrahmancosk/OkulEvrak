package com.okulevrak.app.kulup

import com.okulevrak.app.belge.Oge
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Kulup
import com.okulevrak.app.data.model.KulupEtkinlik
import com.okulevrak.app.data.model.KulupOgrencisi
import com.okulevrak.app.data.model.KulupOgretmeni
import com.okulevrak.app.data.model.Profil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Kulüp planı şablonları, öğrenci listesi okuma ve raporlar (adlar uydurmadır). */
class KulupTest {
    private val yil = EgitimYili(1, "2026-2027", LocalDate.of(2026, 9, 14), LocalDate.of(2027, 6, 25))

    @Test
    fun medyaKulubuPlani() {
        val p = KulupPlanUretici.uret("Medya ve Bilgi Okuryazarlığı Kulübü", 7)
        assertEquals(KulupPlanUretici.AYLAR, p.map { it.ay })
        assertTrue(p.all { it.kulupId == 7L && it.etkinlik.isNotBlank() && it.hedef.isNotBlank() })
        val eylul = p.first { it.ay == 9 }.etkinlik
        // Yönetmelik: genel kurul / yönetim kurulu yok; üyeler kulüp temsilcisini seçer (Md. 4/e, 17)
        assertTrue(eylul.contains("Kulüp temsilcisinin üyeler arasından seçilmesi") && eylul.contains("(EK-7/b)") && eylul.contains("sosyal etkinlikler kuruluna"))
        assertTrue(p.none { "yönetim kurulu" in it.etkinlik.lowercase() || "genel kurul" in it.etkinlik.lowercase() || "yönetim kurulu" in it.sorumlu })
        assertTrue(p.first { it.ay == 1 }.etkinlik.contains("1. dönem çalışmalarının değerlendirilmesi"))
        assertTrue(p.first { it.ay == 6 }.etkinlik.contains("yıl sonu faaliyet raporunun hazırlanması") && p.first { it.ay == 6 }.etkinlik.contains("e-Okul Sosyal Etkinlik Modülüne"))
        assertTrue(p.first { it.ay == 3 }.belirliGun.contains("Şehitler Günü (18 Mart)")) // EK-8 adı
        assertTrue(p.first { it.ay == 4 }.belirliGun.contains("Kişisel Verileri Koruma Günü"))
        assertTrue(p.first { it.ay == 1 }.belirliGun.contains("Gazeteciler Günü"))
        assertTrue(p.first { it.ay == 2 }.belirliGun.contains("Güvenli İnternet Günü"))
        assertTrue(p.first { it.ay == 10 }.belirliGun.contains("Cumhuriyet Bayramı"))
        assertTrue(p.none { "Pi Günü" in it.belirliGun })
        assertEquals("Medya ve Bilgi Okuryazarlığı", KulupPlanUretici.sablonAdi("MEDYA VE BİLGİ OKURYAZARLIĞI KULÜBÜ"))
        // Maarif kılavuzu 9.2: kurulun ve eylem planının etkinlikleri Eylül'de plana alınır (kulüp içi iş, e-Okul'a işlenmez)
        assertTrue(eylul.contains(KulupPlanUretici.KURUL_ETKINLIKLERI) && EokulRehberi.kulupIci(KulupPlanUretici.KURUL_ETKINLIKLERI))
        assertTrue(EtkinlikAyrintisi.kaynaklar("Kısa film / belgesel çözümleme etkinliği").contains("projeksiyon"))
        assertEquals("Okul içinde, danışman öğretmen gözetiminde yapılır", EtkinlikAyrintisi.guvenlik("Reklamlarda ikna teknikleri çözümleme etkinliği"))
        assertTrue(EtkinlikAyrintisi.guvenlik("Toplum hizmeti: ortaokul öğrencilerine akıl oyunları atölyesi").contains("EK-5"))
    }

    @Test
    fun digerKulupSablonlari() {
        assertEquals("Matematik", KulupPlanUretici.sablonAdi("Matematik Kulübü"))
        assertTrue(KulupPlanUretici.uret("Matematik Kulübü", 1).first { it.ay == 3 }.belirliGun.contains("Pi Günü"))
        assertEquals("genel", KulupPlanUretici.sablonAdi("Satranç Kulübü"))
        val genel = KulupPlanUretici.uret("Satranç Kulübü", 1)
        assertEquals(10, genel.size)
        assertTrue(genel.first { it.ay == 11 }.belirliGun.contains("Atatürk Haftası"))
        assertTrue(genel.none { "Gazeteciler" in it.belirliGun })
    }

    @Test
    fun ogrenciListesiBasliklaOkunur() {
        val satirlar = listOf(
            listOf("T.C. ÖRNEK LİSESİ"),
            listOf("S.No", "Öğrenci No", "Adı", "Soyadı", "Sınıfı"),
            listOf("1", "1021", "Ayşe", "YILMAZ", "9. Sınıf / A Şubesi"),
            listOf("2", "1187", "Mehmet Can", "DEMİR", "10/B"),
            listOf("3", "1203", "Zeynep", "KAYA", "Hazırlık / C"),
            listOf("", "", "", "", ""),
        )
        val o = OgrenciListesi.satirlardan(satirlar)
        assertEquals(listOf("1021", "1187", "1203"), o.map { it.okulNo })
        assertEquals(listOf("Ayşe YILMAZ", "Mehmet Can DEMİR", "Zeynep KAYA"), o.map { it.adSoyad })
        assertEquals(listOf("9-A", "10-B", "HZ-C"), o.map { it.sinif })
    }

    @Test
    fun yapistirilanVeHtmlListe() {
        val sekmeli = "Okul No\tAdı Soyadı\tSınıf\n1021\tAyşe Yılmaz\t9-A\n1187\tMehmet Can Demir\t10-B\n"
        assertEquals(listOf("Ayşe Yılmaz", "Mehmet Can Demir"), OgrenciListesi.metinden(sekmeli).map { it.adSoyad })
        val basliksiz = "1 1021 Ayşe Yılmaz 9-A\n2 1187 Mehmet Can Demir 10/B"
        val b = OgrenciListesi.metinden(basliksiz)
        assertEquals(listOf("1021", "1187"), b.map { it.okulNo })
        assertEquals(listOf("9-A", "10-B"), b.map { it.sinif })
        val html = """<html><body><table><tr><th>Öğrenci No</th><th>Adı Soyadı</th><th>Şubesi</th></tr>
            <tr><td>1021</td><td>Ay&#351;e Y&#305;lmaz</td><td>9 A</td></tr><tr><td>1187</td><td>Mehmet&nbsp;Demir</td><td>10-B</td></tr></table>"""
        val h = OgrenciListesi.dosyadan("liste.xls", html.toByteArray())
        assertEquals(listOf("Ayşe Yılmaz", "Mehmet Demir"), h.map { it.adSoyad })
        assertEquals("9-A", h.first().sinif)
        val ole = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 0, 0, 0, 0)
        assertThrows(OgrenciListesi.Hata::class.java) { OgrenciListesi.dosyadan("liste.xls", ole) }
    }

    private fun veri(): KulupVerisi {
        val k = Kulup(5, 1, "Medya ve Bilgi Okuryazarlığı Kulübü")
        return KulupVerisi(
            kulup = k,
            ogretmenler = listOf(KulupOgretmeni(1, 5, "Deniz Aksoy", ben = true), KulupOgretmeni(2, 5, "selin er")),
            ogrenciler = listOf(
                KulupOgrencisi(1, 5, "1021", "Ayşe YILMAZ", "9-A", "Başkan"),
                KulupOgrencisi(2, 5, "1187", "Mehmet DEMİR", "10-B", "Sekreter"),
                KulupOgrencisi(3, 5, "1203", "Zeynep KAYA", "HZ-C", null),
            ),
            plan = KulupPlanUretici.uret(k.ad, 5),
            etkinlikler = listOf(
                KulupEtkinlik(1, 5, LocalDate.of(2026, 10, 20), "Haber çözümleme", "5N1K ile", 18, 0),
                KulupEtkinlik(2, 5, LocalDate.of(2026, 12, 8), "Teyit atölyesi", "", 15, 2),
                KulupEtkinlik(3, 5, LocalDate.of(2027, 2, 9), "Güvenli internet", "", 20, 3),
            ),
            profil = Profil(okulAdi = "Örnek Sosyal Bilimler Lisesi", mudur = "kemal arıkan", ogretmen = "Deniz Aksoy"),
            yil = yil,
        )
    }

    @Test
    fun raporlarDonemineGoreHazirlanir() {
        val v = veri()
        assertEquals(LocalDate.of(2027, 1, 31), KulupBelgeleri.aralik(yil, RaporTuru.BirinciDonem).endInclusive)
        assertEquals(2, KulupBelgeleri.etkinlikleri(v, RaporTuru.BirinciDonem).size)
        assertEquals(1, KulupBelgeleri.etkinlikleri(v, RaporTuru.IkinciDonem).size)
        assertEquals(1, KulupBelgeleri.etkinlikleri(v, RaporTuru.Aylik(YearMonth.of(2026, 12))).size)
        val d = KulupBelgeleri.varsayilanDegerlendirme(v, RaporTuru.BirinciDonem)
        assertTrue(d, d.startsWith("1. dönemde kulüp yıllık çalışma planı doğrultusunda 2 etkinlik"))
        assertTrue(d.contains("33 öğrenci katılımı") && d.contains("2 saat toplum hizmeti"))
        assertTrue(KulupBelgeleri.varsayilanDegerlendirme(v, RaporTuru.Aylik(YearMonth.of(2026, 11))).contains("kayıtlı etkinlik bulunmamaktadır"))

        val yilSonu = KulupBelgeleri.rapor(v, RaporTuru.YilSonu, null, LocalDate.of(2027, 6, 20))
        val tablolar = yilSonu.ogeler.filterIsInstance<Oge.Tablo>()
        assertEquals(3, tablolar[0].satirlar.size)            // etkinlikler
        assertEquals(listOf("TEMA", "ALT HEDEF", "ETKİNLİK SAYISI"), tablolar[1].basliklar) // izleme ve değerlendirme
        assertEquals(3, tablolar[1].satirlar.sumOf { it[2].toInt() })
        // Eski "Başkan" görevi kulüp temsilcisi sayılır
        assertEquals(listOf("Kulüp Temsilcisi", "Üye", "Sekreter"), tablolar[2].satirlar.map { it[4] })
        val temsilci = yilSonu.ogeler.filterIsInstance<Oge.Satir>().first { it.etiket == "KULÜP TEMSİLCİSİ" }.metin.duzMetin
        assertEquals("Ayşe YILMAZ (9-A)", temsilci)
        val imza = yilSonu.ogeler.last() as Oge.Imza
        assertEquals(3, imza.sutunlar.size) // iki danışman + müdür
        assertEquals(listOf("UYGUNDUR", "20.06.2027", "", "", "Kemal ARIKAN", "Okul Müdürü"), imza.sutunlar.last()) // ad üstte, unvan altta
        assertEquals(listOf("", "", "Selin ER", "Danışman Öğretmen"), imza.sutunlar[1])

        val aylik = KulupBelgeleri.rapor(v, RaporTuru.Aylik(YearMonth.of(2026, 12)), "Elle yazılan değerlendirme", LocalDate.of(2027, 1, 5))
        assertTrue(aylik.ogeler.filterIsInstance<Oge.Satir>().any { it.etiket == "PLANLANAN ÇALIŞMALAR" && it.metin.duzMetin.contains("• Dezenformasyon") })
        assertTrue(aylik.ogeler.filterIsInstance<Oge.Satir>().any { it.metin.duzMetin == "Elle yazılan değerlendirme" })
        assertEquals("31.12.2026", (aylik.ogeler.last() as Oge.Imza).sutunlar.last()[1])

        val dezenformasyon = "Dezenformasyon ve yalan haber: doğrulama (teyit) yöntemleri atölyesi"
        val plan = KulupBelgeleri.plan(v.copy(etkinlikler = v.etkinlikler + KulupEtkinlik(9, 5, LocalDate.of(2026, 12, 3), dezenformasyon)))
        val (t, ayrinti) = plan.ogeler.filterIsInstance<Oge.Tablo>()
        // EK-7/b sütunları + Maarif kılavuzu: tema ve alt hedef (EK 6 örnek planları)
        assertEquals(listOf("TARİH", "TEMA / ALT HEDEF", "AMAÇ", "YAPILACAK ETKİNLİKLER"), t.basliklar)
        assertEquals(10, t.satirlar.size)
        assertEquals("Eylül", t.satirlar.first()[0])
        assertTrue(t.satirlar[1][3].contains("Belirli gün ve haftalar:\n•") && t.satirlar[1][3].contains("• Cumhuriyet Bayramı (29 Ekim)"))
        assertTrue(t.satirlar[3][1], t.satirlar[3][1].startsWith("BİLİM\nB.")) // Aralık: doğrulama atölyesi
        // Her etkinlik için tema, alt hedef, zamanlama, gerekli kaynaklar ve güvenlik önlemleri
        assertEquals(listOf("ZAMANLAMA", "ETKİNLİK", "TEMA / ALT HEDEF", "GEREKLİ KAYNAKLAR", "GÜVENLİK ÖNLEMLERİ"), ayrinti.basliklar)
        assertTrue(ayrinti.satirlar.all { r -> r.all { it.isNotBlank() } })
        assertTrue(ayrinti.satirlar.none { "temsilcisinin" in it[1] || "EK-7/b" in it[1] }) // kulüp içi işler ayrıntıya girmez
        val dez = ayrinti.satirlar.first { it[1].startsWith("Dezenformasyon") }
        assertEquals("BİLİM\nB.4", dez[2])
        assertTrue(dez[3].contains("internet bağlantısı") && dez[4].contains("filtreli internet"))
        assertEquals("03.12.2026", dez[0]) // kayıtlı etkinliğin tarihi
        val aile = ayrinti.satirlar.first { "aile büyüklerine" in it[1] }
        assertTrue(aile[2].startsWith("DOĞA-ÇEVRE-\nTOPLUM\nDÇT.1") && aile[4].contains("veli izin belgesi (EK-5)"))
        assertTrue(ayrinti.satirlar.first { it[1].startsWith("Görsel doğrulama") }[0] == "Aralık 2026")
        assertTrue(plan.ogeler.filterIsInstance<Oge.Paragraf>().any { p -> p.metin.duzMetin.lines().any { it.startsWith("B.4 Öğrencilerin analitik") } })
        assertTrue(plan.ogeler.filterIsInstance<Oge.Paragraf>().any { it.metin.duzMetin.startsWith("Protokol etkinlikleri:") })
        assertEquals("ÖRNEK SOSYAL BİLİMLER LİSESİ MÜDÜRLÜĞÜ", (plan.ogeler.first() as Oge.Baslik).ust)
        val imzalar = plan.ogeler.filterIsInstance<Oge.Imza>()
        assertEquals(listOf("Sosyal Etkinlikler Kurul Başkanı", "Danışman Öğretmen", "Danışman Öğretmen", "Öğrenci Kulübü Temsilcisi"),
            imzalar[0].sutunlar.map { it.last() })
        assertEquals(listOf("", "", Oge.Imza.BOS_AD, "Sosyal Etkinlikler Kurul Başkanı"), imzalar[0].sutunlar.first()) // ad elle yazılır
        assertEquals("Ayşe YILMAZ", imzalar[0].sutunlar.last()[2])
        assertEquals(listOf("OLUR", "20.10.2026", "", "", "Kemal ARIKAN", "Okul Müdürü"), imzalar[1].sutunlar.single())
    }

    @Test
    fun yonetmelikBelgeleri() {
        val v = veri()
        // Md. 16/a: öğrenci listesi, temsilci başta
        val liste = KulupBelgeleri.ogrenciListesi(v)
        assertEquals(listOf("Ayşe YILMAZ", "Zeynep KAYA", "Mehmet DEMİR"), liste.ogeler.filterIsInstance<Oge.Tablo>().single().satirlar.map { it[2] })
        assertTrue(liste.ogeler.filterIsInstance<Oge.Paragraf>().single().metin.duzMetin.contains("16 ncı maddesinin (a) bendi"))

        // Toplantı tutanakları: etkinliği olan her ay bir toplantı, ilki temsilci seçimi
        val toplantilar = KulupBelgeleri.toplantilar(v)
        assertEquals(listOf(10, 12, 2), toplantilar.map { it.ay })
        assertEquals(LocalDate.of(2026, 10, 20), toplantilar[0].tarih)
        assertEquals("Ayşe YILMAZ (9-A) kulüp temsilcisi olarak seçilmiştir.", toplantilar[0].kararlar[0])
        assertTrue(toplantilar[1].gundem.contains("Aralık ayı çalışmalarının planlanması ve görev dağılımı"))
        assertTrue(toplantilar[1].kararlar.any { it.startsWith("Aralık ayında şu çalışmaların yapılmasına: ") })
        val tutanak = KulupBelgeleri.tutanaklar(v)
        assertEquals(3, tutanak.zorunluSayfa)
        assertEquals(listOf("Danışman Öğretmen", "Danışman Öğretmen", "Kulüp Temsilcisi"), tutanak.ogeler.filterIsInstance<Oge.Imza>().first().sutunlar.map { it.last() })

        // EK-1 / EK-2: öğrenci başına bir sayfa; T.C. kimlik no boş bırakılır
        val katilim = KulupBelgeleri.belgeler(v, KulupBelgeleri.BelgeTuru.KATILIM, v.ogrenciler)
        assertEquals(3, katilim.zorunluSayfa)
        val metin = katilim.ogeler.filterIsInstance<Oge.Paragraf>().joinToString("\n") { it.metin.duzMetin }
        assertTrue(metin.contains("SOSYAL ETKİNLİK KATILIM BELGESİ") && metin.contains("T.C. Kimlik No : ……"))
        assertTrue(metin.contains("2026-2027 eğitim-öğretim yılında Medya ve Bilgi Okuryazarlığı Kulübü çalışmalarına katılımından dolayı bu belge verilmiştir."))
        assertTrue(metin.contains("Tarihi : 25.06.2027"))
        val basari = KulupBelgeleri.belgeler(v, KulupBelgeleri.BelgeTuru.BASARI, listOfNotNull(KulupBelgeleri.temsilci(v)))
        assertEquals(1, basari.zorunluSayfa)
        assertTrue(basari.ogeler.filterIsInstance<Oge.Paragraf>().any { "alanında gösterdiği başarıdan dolayı" in it.metin.duzMetin })

        // EK-5: sayfada iki belge
        val veli = KulupBelgeleri.veliIzinleri(v)
        assertEquals(2, veli.zorunluSayfa)
        assertTrue(veli.ogeler.filterIsInstance<Oge.Paragraf>().any {
            it.metin.duzMetin.startsWith("Velisi bulunduğum 9-A sınıfı 1021 numaralı Ayşe YILMAZ isimli öğrencinin 20.10.2026 – 25.06.2027")
        })
    }

    @Test
    fun adlarResmiYazilir() {
        val a = com.okulevrak.app.belge.AdBicimi::duzelt
        assertEquals("Ayşe Nur YILMAZ", a("AYŞE NUR YILMAZ"))
        assertEquals("İsmail IŞIK", a("ismail ışık"))
        assertEquals("Ilgın ÇİFTÇİ", a("ILGIN Çiftçi"))
        assertEquals("Ali Rıza KARA-DENİZ", a("ali rıza kara-deniz"))
        assertEquals("", a("  "))
        // Belgelerde öğrenci adları da aynı biçimde
        val v = veri().let { it.copy(ogrenciler = it.ogrenciler.map { o -> o.copy(adSoyad = o.adSoyad.uppercase(java.util.Locale.forLanguageTag("tr"))) }) }
        assertEquals("Ayşe YILMAZ", KulupBelgeleri.ogrenciListesi(v).ogeler.filterIsInstance<Oge.Tablo>().single().satirlar[0][2])
    }

    @Test
    fun eskiPlanSatirlariGuncellenir() {
        val eski = "Kulübün tanıtılması ve öğrencilerin kulübe kaydı\nGenel kurul toplantısı; kulüp yönetim kurulunun (başkan, başkan yardımcısı, sekreter, sayman) seçilmesi\nYıllık çalışma planının hazırlanması ve toplum hizmeti çalışmalarının belirlenmesi"
        assertEquals(KulupPlanUretici.uret("Spor Kulübü", 1).first { it.ay == 9 }.etkinlik.lines().take(4).joinToString("\n"),
            KulupPlanUretici.guncelle(eski))
        assertEquals("Elle yazılmış satır", KulupPlanUretici.guncelle("Elle yazılmış satır"))
        assertEquals(KulupBelgeleri.TEMSILCI, KulupBelgeleri.gorevDuzelt("Başkan"))
        assertEquals(null, KulupBelgeleri.gorevDuzelt("Üye"))
    }
}
