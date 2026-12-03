package com.okulevrak.app.kulup

import com.okulevrak.app.belge.AdBicimi
import com.okulevrak.app.data.model.KulupOgrencisi
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Kulüp olarak e-Okul Sosyal Etkinlik Modülüne işlenmesi gerekenler (Sosyal Etkinlikler Yönetmeliği):
 * öğrencilerin kulüp seçimi (Md. 8/5), yapılan kulüp çalışmaları (Md. 8/5, 16/e), toplum hizmeti çalışmaları ve
 * katılan öğrenciler (Md. 9/3), verilen belgeler (Md. 7/8, 16/e). Öğretmen listeye bakarak işler, isterse "işlendi"
 * olarak işaretler.
 */
object EokulIslemleri {
    private val KISA = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    /** [tarih] null ise her zaman işlenebilir; [kopya] e-Okul'a yapıştırılacak metindir. */
    data class Madde(val anahtar: String, val baslik: String, val ayrinti: String, val tarih: LocalDate?, val kopya: String = "")

    data class Bolum(val baslik: String, val aciklama: String, val maddeler: List<Madde>)

    fun etkinlikAnahtari(tarih: LocalDate, baslik: String) = "e|$tarih|$baslik"

    /** Başarı belgesi alacaklar: kayıtlı seçim (öğrenci id'leri, virgülle) yoksa kulüp temsilcisi. */
    fun basarili(v: KulupVerisi, kayit: String?): List<KulupOgrencisi> =
        kayit?.let { k -> k.split(',').mapNotNull { it.toLongOrNull() }.toSet().let { ids -> v.ogrenciler.filter { it.id in ids } } }
            ?: listOfNotNull(KulupBelgeleri.temsilci(v))

    fun bolumler(v: KulupVerisi, basari: List<KulupOgrencisi>): List<Bolum> {
        val ogrenciler = v.ogrenciler.sortedWith(compareBy({ OgrenciListesi.sinifSirasi(it.sinif) }, { it.okulNo.toIntOrNull() ?: Int.MAX_VALUE }))
        fun liste(o: List<KulupOgrencisi>) = o.joinToString("\n") { listOf(it.okulNo, AdBicimi.duzelt(it.adSoyad), it.sinif).filter(String::isNotBlank).joinToString(" · ") }
        val etkinlikler = v.etkinlikler.filter { it.tarih in v.yil.baslangic..v.yil.bitis }.sortedBy { it.tarih }
        val (th, calisma) = etkinlikler.partition { it.toplumHizmetiSaati > 0 }
        fun madde(e: com.okulevrak.app.data.model.KulupEtkinlik, saatli: Boolean) = Madde(
            anahtar = etkinlikAnahtari(e.tarih, e.baslik),
            baslik = "${e.tarih.format(KISA)} · ${e.baslik}",
            ayrinti = listOfNotNull(
                e.aciklama.takeIf { it.isNotBlank() },
                e.katilimciSayisi.takeIf { it > 0 }?.let { "Katılan: $it öğrenci" },
                if (saatli) "Süre: ${e.toplumHizmetiSaati} saat" else null,
            ).joinToString("\n"),
            tarih = e.tarih,
            kopya = listOf(e.baslik, e.aciklama).filter(String::isNotBlank).joinToString(". ").removeSuffix(".") + ".",
        )
        val thToplam = th.sumOf { it.toplumHizmetiSaati }
        val temsilci = KulupBelgeleri.temsilci(v)
        return listOf(
            Bolum("Yıl başında", "Öğrencinin seçtiği kulüp e-Okul'a işlenir (Md. 8/5). Danışman öğretmen atamasını okul idaresi yapar; kontrol edin.", listOf(
                Madde("ogrenciler", "Kulüp öğrencileri (${ogrenciler.size} öğrenci)", liste(ogrenciler).ifEmpty { "Kulübe öğrenci eklenmedi." }, null,
                    kopya = liste(ogrenciler)),
                Madde("danisman", "Danışman öğretmen(ler)", v.ogretmenler.joinToString("\n") { AdBicimi.duzelt(it.adSoyad) }.ifEmpty { "Eklenmedi" }, null),
                Madde("temsilci", "Kulüp temsilcisi", temsilci?.let { "${AdBicimi.duzelt(it.adSoyad)} (${it.sinif})" } ?: "Henüz seçilmedi (Öğrenciler sekmesinden belirleyin)", null),
            )),
            Bolum("Kulüp çalışmaları", "Yapılan her çalışma tarihi, konusu ve katılan öğrencilerle işlenir (Md. 8/5, 16/e).", calisma.map { madde(it, false) }),
            Bolum("Toplum hizmeti çalışmaları",
                "Çalışma, süresi ve katılan öğrenciler işlenir (Md. 9/3). Yıllık hedef ${KulupEtkinlikUretici.YILLIK_TOPLUM_HIZMETI} saat; planlanan $thToplam saat.",
                th.map { madde(it, true) }),
            Bolum("Belgeler (yıl sonunda)", "Öğrencilere verilen belgeler e-Okul'a işlenir (Md. 7/8, 16/e).", listOf(
                Madde("katilim", "Katılım belgesi (EK-1): ${ogrenciler.size} öğrenci", liste(ogrenciler).ifEmpty { "—" }, v.yil.bitis, kopya = liste(ogrenciler)),
                Madde("basari", "Başarı belgesi (EK-2): ${basari.size} öğrenci", liste(basari).ifEmpty { "Öğrenci seçilmedi (Raporlar › Başarı belgeleri)" }, v.yil.bitis,
                    kopya = liste(basari)),
            )),
        )
    }

    /** Tarihi gelmiş ve işlendi işareti olmayan maddeler. */
    fun bekleyenler(bolumler: List<Bolum>, islenen: Set<String>, bugun: LocalDate): List<Madde> =
        bolumler.flatMap { it.maddeler }.filter { it.anahtar !in islenen && (it.tarih == null || it.tarih <= bugun) && it.anahtar != "danisman" && it.anahtar != "temsilci" }
}
