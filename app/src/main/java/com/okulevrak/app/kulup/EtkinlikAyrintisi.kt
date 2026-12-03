package com.okulevrak.app.kulup

import com.okulevrak.app.data.model.KulupEtkinlik
import com.okulevrak.app.data.pansiyon.TrMetin
import java.time.LocalDate

/**
 * Yıllık çalışma planındaki her etkinlik için Maarif Modeli Okul Temelli Sosyal Etkinlikler Eylem Planı Kılavuzunun
 * istediği bilgiler: "Öğrenci kulübü sosyal etkinlik yıllık çalışma planında her etkinlik için tema, alt hedef,
 * zamanlama, gerekli kaynaklar ve güvenlik önlemleri açık biçimde belirlenir." Tema ve alt hedef e-Okul önerisiyle
 * aynı kuraldan ([EokulRehberi.oneri]) gelir; kaynak ve güvenlik önlemleri çalışmanın türüne göre yazılır.
 */
object EtkinlikAyrintisi {
    data class Ayrinti(
        val baslik: String,
        val tema: EokulRehberi.Tema,
        val altHedef: EokulRehberi.AltHedef,
        val kaynaklar: String,
        val guvenlik: String,
    )

    fun ayrinti(kulupAdi: String, baslik: String): Ayrinti {
        val temiz = baslik.trim().removePrefix("•").trim()
        val th = KulupEtkinlikUretici.toplumHizmetiMi(temiz)
        val sahte = KulupEtkinlik(kulupId = 0, tarih = LocalDate.MIN, baslik = temiz,
            aciklama = KulupEtkinlikUretici.aciklama(temiz), toplumHizmetiSaati = if (th) 1 else 0)
        val o = EokulRehberi.oneri(kulupAdi, sahte)
        return Ayrinti(temiz, o.tema, o.altHedef, kaynaklar(temiz), guvenlik(temiz, th))
    }

    /** Tek madde düz yazılır, birden çoksa her biri ayrı satırda "•" ile. */
    private fun liste(m: Collection<String>): String = m.singleOrNull() ?: m.joinToString("\n") { "• $it" }

    private fun has(s: String, vararg k: String): Boolean = " $s ".let { m -> k.any { " $it" in m } }

    fun kaynaklar(baslik: String): String {
        val s = TrMetin.sade(baslik)
        val k = linkedSetOf<String>()
        if (has(s, "SOYLESI", "KONUSMACI", "KONUK", "PANEL", "SEMINER")) k += "Konuk konuşmacı, konferans salonu ya da sınıf, projeksiyon ve ses düzeni"
        if (has(s, "ROPORTAJ")) k += "Soru formu, telefon ya da ses kayıt cihazı"
        if (has(s, "VIDEO", "FILM CEK", "PODCAST", "RADYO")) k += "Telefon ya da tablet kamerası, mikrofon, bilgisayar ve ücretsiz kurgu yazılımı"
        else if (has(s, "FILM", "BELGESEL")) k += "Akıllı tahta ya da projeksiyon, seçilen kısa film veya belgesel"
        if (has(s, "GEOGEBRA", "YAZILIM", "KODLAMA", "DIJITAL AFIS", "ARSIV", "TERSINE GORSEL", "ALGORITMA", "INTERNET", "SOSYAL MEDYA", "DOGRULAMA", "TEYIT"))
            k += "Bilişim sınıfı ya da akıllı tahta, internet bağlantısı"
        if (has(s, "PANO", "AFIS", "POSTER", "SUSLEME")) k += "Pano, renkli karton, yazıcı çıktıları, makas ve yapıştırıcı"
        if (has(s, "BULTEN", "BROSUR", "GAZETE", "DERGI")) k += "Bilgisayar, yazıcı ve kâğıt (okul imkânlarıyla)"
        if (has(s, "BAGIS", "KAMPANYA", "YARDIM")) k += "Toplama kutuları, duyuru afişleri, teslim tutanağı"
        if (has(s, "SERGI", "SENLIK", "GOSTERI")) k += "Sergi alanı (salon ya da koridor), panolar, masalar"
        if (has(s, "YARISMA", "TURNUVA")) k += "Soru ya da bulmaca kâğıtları, puan çizelgesi, başarı belgeleri"
        if (has(s, "ZEKA", "AKIL OYUN", "SUDOKU", "TANGRAM", "BULMACA")) k += "Zekâ oyunu takımları ve çalışma kâğıtları"
        if (has(s, "DENEY", "OLASILIK", "ANKET")) k += "Deney ve veri toplama malzemeleri (zar, para, anket formu), hesap tablosu"
        else if (has(s, "VERI", "GRAFIK")) k += "Örnek haberler, grafik ve tablolar, akıllı tahta"
        if (has(s, "BILGILENDIRME")) k += "Bilgilendirme sunumu ve broşür (okul imkânlarıyla)"
        if (has(s, "KUTUPHANE")) k += "Okul kütüphanesi"
        if (has(s, "ATOLYE", "COZUMLEME", "TARTISMA", "INCELEME", "KARSILASTIR") && k.isEmpty())
            k += "Sınıf, akıllı tahta, örnek metin ve görseller, çalışma kâğıtları"
        if (k.isEmpty()) k += "Sınıf, akıllı tahta ve okulun mevcut imkânları"
        return liste(k)
    }

    fun guvenlik(baslik: String, toplumHizmeti: Boolean = KulupEtkinlikUretici.toplumHizmetiMi(baslik)): String {
        val s = TrMetin.sade(baslik)
        val g = linkedSetOf<String>()
        val okulDisi = has(s, "GEZI", "ZIYARET", "ORTAOKUL", "HUZUREVI", "AILE BUYUK", "DAGITIL", "IHTIYAC SAHIBI BIR OKUL", "MUZE")
        if (okulDisi) g += "Okul dışı çalışma için okul müdürlüğü onayı ve veli izin belgesi (EK-5) alınır; öğrenciler öğretmen eşliğinde gruplar hâlinde gider"
        if (has(s, "KONUK", "KONUSMACI", "SOYLESI", "GAZETECI", "PANEL")) g += "Konuğun okula gelişi okul müdürlüğünün iznine bağlıdır; söyleşi öğretmen gözetiminde yapılır"
        if (has(s, "VIDEO", "FILM CEK", "ROPORTAJ", "PODCAST", "RADYO", "SOSYAL MEDYA ICERIK", "BULTEN", "ARSIV"))
            g += "Öğrenci görüntü ve sesleri veli izni olmadan yayımlanmaz (KVKK); paylaşım yalnız okulun resmî hesaplarından yapılır"
        if (has(s, "INTERNET", "SOSYAL MEDYA", "DIJITAL", "TERSINE GORSEL", "ALGORITMA", "GEOGEBRA", "YAZILIM", "DOGRULAMA", "TEYIT"))
            g += "Okulun filtreli internet ağı kullanılır; öğrencilerin kişisel bilgileri ve hesapları paylaşılmaz"
        if (has(s, "BAGIS", "KAMPANYA", "YARDIM")) g += "Bağışlar gönüllülük esasıyla toplanır, para toplanmaz; teslim tutanakla yapılır"
        if (has(s, "SERGI", "SENLIK", "GOSTERI")) g += "Sergi alanında çıkış yolları açık tutulur; pano ve masalar sabitlenir, elektrik kabloları açıkta bırakılmaz"
        if (has(s, "PANO", "AFIS", "POSTER", "SUSLEME", "MATERYAL")) g += "Makas ve maket bıçağı öğretmen gözetiminde kullanılır; panolar düşmeyecek biçimde asılır"
        if (has(s, "DENEY")) g += "Deney malzemeleri öğretmen gözetiminde kullanılır"
        if (toplumHizmeti && !okulDisi) g += "Toplum hizmeti çalışması okul müdürlüğünün bilgisi dahilinde, öğretmen gözetiminde yürütülür"
        if (g.isEmpty()) g += "Okul içinde, danışman öğretmen gözetiminde yapılır"
        return liste(g)
    }
}
