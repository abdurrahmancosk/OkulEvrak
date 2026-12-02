package com.okulevrak.app.kulup

/**
 * Kulüp planlarında kullanılan belirli gün ve haftalar: Sosyal Etkinlikler Yönetmeliği EK-8 Belirli Gün ve Haftalar
 * Çizelgesi (18/1/2023 değişikliği) adlarıyla. Pi Günü, Dünya Radyo Günü, Güvenli İnternet Günü gibi EK-8'de
 * olmayan birkaç kulübe özgü gün de eklenmiştir (Md. 18: sosyal etkinlikler kurulu kulüplere dağıtır). Ulusal
 * günler her kulübün planına girer; diğerleri kulübün ilgi alanına göre seçilir.
 */
object BelirliGunler {
    data class Gun(val ay: Int, val metin: String, val alanlar: Set<String>)

    const val ULUSAL = "ulusal"

    val LISTE: List<Gun> = listOf(
        Gun(9, "15 Temmuz Demokrasi ve Millî Birlik Günü anma programı", setOf(ULUSAL)),
        Gun(9, "Gaziler Günü (19 Eylül)", setOf(ULUSAL)),
        Gun(10, "Hayvanları Koruma Günü (4 Ekim)", setOf("cevre")),
        Gun(10, "Dünya Afet Azaltma Günü (13 Ekim)", setOf("saglik", "bilim")),
        Gun(10, "Birleşmiş Milletler Günü (24 Ekim)", setOf("sosyal")),
        Gun(10, "Dünya Kız Çocukları Günü (11 Ekim)", setOf("sosyal")),
        Gun(10, "Cumhuriyet Bayramı (29 Ekim)", setOf(ULUSAL)),
        Gun(10, "Kızılay Haftası (29 Ekim-4 Kasım)", setOf("saglik", "sosyal")),
        Gun(11, "Organ Bağışı ve Nakli Haftası (3-9 Kasım)", setOf("saglik")),
        Gun(11, "Atatürk Haftası (10-16 Kasım)", setOf(ULUSAL)),
        Gun(11, "Dünya Felsefe Günü (20 Kasım)", setOf("edebiyat", "matematik")),
        Gun(11, "Dünya Çocuk Hakları Günü (20 Kasım)", setOf("sosyal")),
        Gun(11, "Öğretmenler Günü (24 Kasım)", setOf(ULUSAL)),
        Gun(12, "Dünya Engelliler Günü (3 Aralık)", setOf("sosyal")),
        Gun(12, "İnsan Hakları ve Demokrasi Haftası (10 Aralık'ı içine alan hafta)", setOf("sosyal", "medya")),
        Gun(12, "Tutum, Yatırım ve Türk Malları Haftası (12-18 Aralık)", setOf("ekonomi", "matematik")),
        Gun(12, "Mehmet Akif Ersoy'u Anma Haftası (20-27 Aralık)", setOf("edebiyat")),
        Gun(1, "Çalışan Gazeteciler Günü (10 Ocak)", setOf("medya")),
        Gun(1, "Enerji Tasarrufu Haftası (Ocak ayının 2. haftası)", setOf("cevre", "bilim")),
        Gun(2, "Güvenli İnternet Günü (Şubat ayının 2. salısı)", setOf("medya", "bilisim")),
        Gun(2, "Dünya Radyo Günü (13 Şubat)", setOf("medya")),
        Gun(2, "Sivil Savunma Günü (28 Şubat)", setOf("saglik")),
        Gun(3, "Yeşilay Haftası (1 Mart'ı içine alan hafta)", setOf("saglik")),
        Gun(3, "Deprem Haftası (1-7 Mart)", setOf("bilim", "saglik")),
        Gun(3, "Girişimcilik Haftası (Mart ayının ilk haftası)", setOf("ekonomi")),
        Gun(3, "Bilim ve Teknoloji Haftası (8-14 Mart)", setOf("bilim", "medya", "matematik", "bilisim")),
        Gun(3, "Tüketiciyi Koruma Haftası (15-21 Mart)", setOf("ekonomi")),
        Gun(3, "İstiklâl Marşı'nın Kabulü ve Mehmet Akif Ersoy'u Anma Günü (12 Mart)", setOf(ULUSAL)),
        Gun(3, "Pi Günü (14 Mart)", setOf("matematik")),
        Gun(3, "Şehitler Günü (18 Mart)", setOf(ULUSAL)),
        Gun(3, "Orman Haftası (21-26 Mart)", setOf("cevre")),
        Gun(3, "Kütüphaneler Haftası (Mart ayının son pazartesisini içine alan hafta)", setOf("medya", "edebiyat")),
        Gun(4, "Kişisel Verileri Koruma Günü (7 Nisan)", setOf("medya", "bilisim")),
        Gun(4, "Dünya Sağlık Günü / Dünya Sağlık Haftası (7-13 Nisan)", setOf("saglik")),
        Gun(4, "Ulusal Egemenlik ve Çocuk Bayramı (23 Nisan)", setOf(ULUSAL)),
        Gun(5, "Dünya Basın Özgürlüğü Günü (3 Mayıs)", setOf("medya")),
        Gun(5, "Bilişim Haftası (Mayıs ayının ilk haftası)", setOf("bilisim", "medya", "matematik")),
        Gun(5, "Trafik ve İlkyardım Haftası (Mayıs ayının ilk haftası)", setOf("saglik")),
        Gun(5, "Engelliler Haftası (10-16 Mayıs)", setOf("sosyal")),
        Gun(5, "Müzeler Haftası (18-24 Mayıs)", setOf("sosyal", "edebiyat")),
        Gun(5, "Atatürk'ü Anma ve Gençlik ve Spor Bayramı (19 Mayıs)", setOf(ULUSAL)),
        Gun(5, "İstanbul'un Fethi (29 Mayıs)", setOf(ULUSAL)),
        Gun(6, "Hayat Boyu Öğrenme Haftası (Haziran ayının ilk haftası)", setOf("medya", "edebiyat", "matematik")),
        Gun(6, "Çevre ve İklim Değişikliği Haftası (Haziran ayının 2. haftası)", setOf("cevre")),
    )

    /** [ay] ayında ulusal günler ve [alanlar] ile ilgili günler. */
    fun ayin(ay: Int, alanlar: Set<String>): List<String> =
        LISTE.filter { it.ay == ay && (ULUSAL in it.alanlar || it.alanlar.any { a -> a in alanlar }) }.map { it.metin }
}
