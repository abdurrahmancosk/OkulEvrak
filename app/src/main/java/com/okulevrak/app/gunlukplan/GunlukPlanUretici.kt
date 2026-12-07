package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.Profil
import com.okulevrak.app.domain.GunDersi
import com.okulevrak.app.domain.GunProgrami
import com.okulevrak.app.ui.Bicim
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Bir günlük planın kapsadığı dersler: aynı sınıfın aynı gündeki ardışık ve aynı plan satırlı dersleri. */
data class PlanBlogu(val tarih: LocalDate, val dersler: List<GunDersi>) {
    val ilk: GunDersi get() = dersler.first()
    val saatNolari: List<Int> get() = dersler.map { it.saat.no }
}

/**
 * Yıllık plan satırından kural tabanlı, sabit biçimli günlük plan taslağı üretir. Temanın ilk haftasında yazılan
 * ölçme, beceri ve değer bilgileri aynı temanın sonraki haftalarına taşınır.
 */
object GunlukPlanUretici {

    /**
     * [dersNo] dersini kapsayan blok. [birlesik] açıksa aynı sınıfın aynı konudaki ardışık dersleri tek plana alınır
     * (ör. 6. ve 7. ders). Tatile denk gelen dersler plana girmez.
     */
    fun blok(gp: GunProgrami, dersNo: Int, birlesik: Boolean): PlanBlogu? {
        val dersler = gp.dersler.filter { it.tatil == null }
        val i = dersler.indexOfFirst { it.saat.no == dersNo }
        if (i < 0) return null
        val d = dersler[i]
        if (!birlesik) return PlanBlogu(gp.tarih, listOf(d))
        fun ayni(o: GunDersi) = o.sinifDers.id == d.sinifDers.id && o.planSatiri?.id == d.planSatiri?.id
        var bas = i
        while (bas > 0 && ayni(dersler[bas - 1]) && dersler[bas - 1].saat.no == dersler[bas].saat.no - 1) bas--
        var son = i
        while (son < dersler.lastIndex && ayni(dersler[son + 1]) && dersler[son + 1].saat.no == dersler[son].saat.no + 1) son++
        return PlanBlogu(gp.tarih, dersler.subList(bas, son + 1))
    }

    /**
     * @param planSatirlari dersin bağlı olduğu yıllık planın bütün satırları (önceki konu ve tema bilgileri için)
     * @param planKaynagi yıllık planın kaynağı ("katalog:anadolu-9"), kitap sayfası eşlemesi için
     */
    fun uret(
        blok: PlanBlogu,
        okulHaftasi: Int?,
        profil: Profil?,
        egitimYili: String,
        planSatirlari: List<PlanSatiri>,
        planKaynagi: String?,
        kitaplar: KitapKaynaklari,
        hazir: HazirEslesme? = null,
    ): GunlukPlanIcerik {
        val sd = blok.ilk.sinifDers
        val p = blok.ilk.planSatiri
        val eski = sd.mufredat == Mufredat.ESKI
        val dakika = blok.dersler.sumOf { Duration.between(it.saat.baslangic, it.saat.bitis).toMinutes() }.toInt()
        val sonucDk = if (dakika >= 70) 15 else 10
        val gelismeDk = (dakika - 5 - 5 - sonucDk).coerceAtLeast(10)
        val saatler = blok.dersler.map { it.saat }
        val ilkNo = saatler.first().no
        val sonNo = saatler.last().no

        val satirlar = planSatirlari.sortedBy { it.sira }
        fun temadan(alan: (PlanSatiri) -> String): String {
            if (p == null) return ""
            alan(p).takeIf { it.isNotBlank() }?.let { return it }
            return satirlar.filter { it.sira < p.sira && it.unite == p.unite }.asReversed().map(alan).firstOrNull { it.isNotBlank() }.orEmpty()
        }
        val onceki = p?.let { s -> satirlar.lastOrNull { it.sira < s.sira && !it.ozelSatir && it.ciktiKodu != s.ciktiKodu } }
        val kitap = p?.let { kitaplar.bul(planKaynagi, it.ciktiKodu) }
        val konu = p?.konu?.takeIf { it.isNotBlank() } ?: p?.unite.orEmpty()

        val hafta = listOfNotNull(okulHaftasi?.let { "$it. hafta" }, p?.tarihAraligi?.takeIf { it.isNotBlank() }?.let { "($it)" })
            .joinToString(" ")
        // Aradaki teneffüsten uzun bir ara (öğle arası) varsa saatler ayrı ayrı yazılır
        val bitisik = saatler.zipWithNext().all { (a, b) -> Duration.between(a.bitis, b.baslangic).toMinutes() <= 15 }
        val saatMetni = if (bitisik) Bicim.saatAraligi(saatler.first().baslangic, saatler.last().bitis)
        else saatler.joinToString(" ve ") { Bicim.saatAraligi(it.baslangic, it.bitis) }
        val dersSaati = (if (ilkNo == sonNo) "$ilkNo. ders" else "$ilkNo–$sonNo. ders") + " ($saatMetni)"
        val sure = if (saatler.size == 1) "$dakika dakika" else "${saatler.size} ders saati ($dakika dakika)"

        val ciktiAdi = if (eski) "kazanımı" else "öğrenme çıktısı"
        val ozel = p?.ozelSatir == true
        val onBilgi = when {
            p == null -> ""
            onceki != null -> "Bir önceki derste işlenen “${kisalt(onceki.konu.ifBlank { onceki.ciktiMetni })}” konusu iki-üç kısa " +
                "soruyla hatırlatılır; öğrencilerin “${kisalt(konu)}” ile ilgili ön bilgileri yoklanarak yeni konuyla bağlantı kurulur."
            else -> "Öğrencilerin “${kisalt(konu)}” ile ilgili ön bilgileri kısa sorularla yoklanır; eksik ön öğrenmeler not edilerek " +
                "derse bağlanır."
        }
        val giris = when {
            p == null -> ""
            ozel -> "Etkinliğin amacı ve yapılacak çalışmalar öğrencilerle paylaşılır."
            else -> "Dersin $ciktiAdi (${p.ciktiKodu}) öğrencilerle paylaşılır. Konunun günlük hayatta ya da diğer derslerde " +
                "nerede karşımıza çıktığına dair kısa bir örnek veya soruyla öğrencilerin dikkati çekilir."
        }
        val kitapYeri = kitap?.let { "Ders kitabının ${it.numara}. ${if (it.tema) "temasındaki" else "bölümündeki"} (s. ${it.ilkSayfa}–${it.sonSayfa})" }
            ?: "Ders kitabındaki"
        val gelisme = when {
            p == null -> ""
            ozel -> "${cumle(p.ciktiMetni)} kapsamında planlanan etkinlik yürütülür; öğrencilerin çalışmaları gözlenir ve geri bildirim verilir."
            else -> "$kitapYeri örnekler üzerinden “${cumle(p.ciktiMetni)}” hedefine yönelik çalışmalar adım adım yürütülür. " +
                "Öğretmen ilk örneği düşüncesini sesli ifade ederek çözer (modelleme); öğrenciler benzer soruları önce bireysel, " +
                "sonra ikili olarak çözer. Öğretmen sınıfı dolaşarak geri bildirim verir, sık yapılan hatalar tahtada birlikte tartışılır." +
                if (saatler.size > 1) " Sonraki ders saatinde öğrenilenler farklı zorluk düzeylerindeki problemlerle pekiştirilir." else ""
        }
        val sonuc = if (p == null) "" else "Dersin ana fikirleri öğrencilerle birlikte özetlenir. Kısa bir çıkış kartı (2-3 soru) " +
            "uygulanarak öğrenme düzeyi belirlenir ve bir sonraki derste işlenecek konu duyurulur."

        val beceriler = if (eski) {
            "Matematiksel düşünme, problem çözme, akıl yürütme ve matematiksel iletişim"
        } else {
            listOf(
                "Sosyal-duygusal öğrenme becerileri" to temadan { it.sdb },
                "Değerler" to temadan { it.degerler },
                "Okuryazarlık becerileri" to temadan { it.okuryazarlik },
            ).filter { it.second.isNotBlank() }
                .joinToString("\n") { (ad, deger) -> "$ad: ${liste(deger)}" }
                .ifEmpty { "Matematiksel muhakeme, problem çözme ve matematiksel iletişim" }
        }
        val olcme = temadan { it.olcme }.let { plan ->
            val cikis = "Ders sonunda çıkış kartı uygulanır; sınıf içi gözlem ve soru-cevapla öğrenme kanıtı toplanır."
            if (plan.isBlank()) cikis else "${cumle(plan.replace('\n', ' '))}. $cikis"
        }
        val farklilastirma = temadan { it.farklilastirma }.ifBlank {
            "Destekleme: Konuyu kavramakta zorlanan öğrencilere adım adım çözümlü örnekler ve akran desteği sağlanır.\n" +
                "Zenginleştirme: Hızlı ilerleyen öğrencilere günlük hayatla ilişkili, çok adımlı bir problem verilir."
        }
        val surec = p?.surecBilesenleri?.trim().orEmpty().let { s ->
            // Eski müfredat planlarında bu sütun çoğunlukla kazanımın aynısıdır
            if (p != null && s.startsWith(p.ciktiKodu) && p.ciktiKodu.isNotBlank()) "" else s
        }
        val odev = kitap?.let { "Ders kitabındaki bölüm sonu alıştırmaları (s. ${it.sonSayfa})." }
            ?: "Konuyla ilgili alıştırmalar (öğretmen tarafından belirlenir)."

        val taslak = GunlukPlanIcerik(
            okul = profil?.okulAdi.orEmpty(),
            egitimYili = egitimYili,
            ders = sd.dersAd,
            sinif = sd.sinifAd,
            tarih = Bicim.tarihGunlu(blok.tarih),
            hafta = hafta,
            dersSaati = dersSaati,
            sure = sure,
            unite = p?.unite.orEmpty(),
            konu = konu,
            ciktiEtiketi = if (eski) "KAZANIM" else "ÖĞRENME ÇIKTISI",
            ciktiKodu = p?.ciktiKodu.orEmpty(),
            ciktiMetni = p?.ciktiMetni.orEmpty(),
            surecBilesenleri = surec,
            beceriler = beceriler,
            kaynak = kitap?.metin ?: sd.kitap.orEmpty(),
            onBilgi = onBilgi, onBilgiSure = 5,
            giris = giris, girisSure = 5,
            gelisme = gelisme, gelismeSure = gelismeDk,
            sonuc = sonuc, sonucSure = sonucDk,
            yontem = p?.yontem?.takeIf { it.isNotBlank() }?.let(::liste)
                ?: "Doğrudan öğretim, soru-cevap, gösterip yaptırma, problem çözme, bireysel ve ikili çalışma",
            aracGerec = p?.aracGerec?.takeIf { it.isNotBlank() }?.let(::liste)
                ?: "Ders kitabı, akıllı tahta, EBA içerikleri, çalışma kâğıdı",
            olcme = olcme,
            farklilastirma = farklilastirma,
            odev = odev,
            ogretmen = profil?.ogretmen.orEmpty(),
            mudur = profil?.mudur.orEmpty(),
            onayTarihi = blok.tarih.format(KISA),
        )
        return if (hazir == null) taslak else hazirdan(taslak, hazir, dakika)
    }

    /**
     * Hazır ders planlarından (blokta birden çok ders saati varsa her biri "1. saat / 2. saat" başlığıyla) şablon
     * alanları. Başlık bilgileri (okul, sınıf, tarih, saat) taslaktan gelir. Süreler toplanır; toplam ders süresinden
     * farklıysa farkı gelişme alır.
     */
    internal fun hazirdan(taslak: GunlukPlanIcerik, e: HazirEslesme, dakika: Int): GunlukPlanIcerik {
        val dersler = e.dersler
        val cok = dersler.size > 1
        fun birlestir(parca: (HazirDers) -> String): String =
            if (!cok) parca(dersler.first()).trim()
            else dersler.mapIndexedNotNull { i, d -> parca(d).trim().takeIf { it.isNotEmpty() }?.let { "${i + 1}. saat: $it" } }
                .joinToString("\n")

        // Akış: ilk bölüm ön bilgi, ikinci giriş (3 bölümlüde yok), aradakiler gelişme, son bölüm sonuç
        fun giris(d: HazirDers) = d.akis.takeIf { it.size >= 4 }?.get(1)
        fun gelisme(d: HazirDers) = d.akis.subList(if (d.akis.size >= 4) 2 else 1, (d.akis.size - 1).coerceAtLeast(1))
        fun bolum(b: AkisBolumu) = "${b.baslangic}–${b.bitis} dk ${b.asama}: ${b.yapilacaklar}"
        fun cikis(d: HazirDers) = d.cikisSoru?.let { s -> "Çıkış kartı: $s" + (d.cikisCevap?.let { " (Beklenen: $it)" } ?: "") }

        val onBilgiSure = dersler.sumOf { it.akis.first().sure }
        val girisSure = dersler.sumOf { giris(it)?.sure ?: 0 }
        val sonucSure = dersler.sumOf { if (it.akis.size > 1) it.akis.last().sure else 0 }
        val gelismeSure = dakika - onBilgiSure - girisSure - sonucSure

        val kodlar = dersler.map { it.ogrenmeCiktisi }.distinct()
        val tekKod = kodlar.singleOrNull()?.takeIf { k -> k in e.tema.ciktilar }
        val kitap = e.tema.kitapAdi
        return taslak.copy(
            unite = "Tema ${e.tema.no}: ${e.tema.ad}",
            konu = dersler.map { it.baslik }.distinct().joinToString(" / "),
            ciktiEtiketi = "ÖĞRENME ÇIKTISI",
            ciktiKodu = kodlar.joinToString(", "),
            ciktiMetni = tekKod?.let { e.tema.ciktilar.getValue(it) }.orEmpty(),
            surecBilesenleri = birlestir { it.surecBilesenleri },
            beceriler = e.tema.beceriler,
            kaynak = dersler.map { d ->
                val s = d.dersKitabi.takeIf { it.isNotBlank() && it != "—" }
                if (s == null) kitap else "$kitap, $s"
            }.distinct().joinToString("; "),
            onBilgi = birlestir { bolum(it.akis.first()) }, onBilgiSure = onBilgiSure,
            giris = birlestir { d -> giris(d)?.let(::bolum).orEmpty() }, girisSure = girisSure,
            gelisme = birlestir { d -> gelisme(d).joinToString("\n", transform = ::bolum) }, gelismeSure = gelismeSure,
            sonuc = birlestir { d ->
                listOfNotNull(d.akis.takeIf { it.size > 1 }?.last()?.let(::bolum), cikis(d)).joinToString("\n")
            },
            sonucSure = sonucSure,
            yontem = dersler.map { it.dersTuru }.distinct().joinToString(", ") +
                "; doğrudan öğretim, rehberli ve bağımsız uygulama" + if (dersler.any { it.cikisSoru != null }) ", çıkış kartı" else "",
            aracGerec = dersler.flatMap { it.materyal }.distinct().joinToString(", ").ifBlank { taslak.aracGerec },
            olcme = birlestir { d -> d.olcme.ifBlank { d.cikisSoru?.let { "Çıkış kartı ile öğrenme kanıtı toplanır: $it" }.orEmpty() } },
            farklilastirma = listOf(
                "Destekleme" to birlestir { it.destekleme.ifBlank { e.tema.destekleme } },
                "Zenginleştirme" to birlestir { it.zenginlestirme.ifBlank { e.tema.zenginlestirme } },
            ).filter { it.second.isNotBlank() }.joinToString("\n") { (ad, m) -> "$ad: ${m.replace("\n", " ")}" },
            odev = birlestir { d -> listOf(d.odev, d.ogretmenNotu.takeIf { it.isNotBlank() }?.let { "Açıklama: $it" }.orEmpty())
                .filter { it.isNotBlank() }.joinToString("\n") },
        )
    }

    private val KISA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    /** Satır ya da virgülle ayrılmış listeyi tek satıra toplar: "SDB2.1. İletişim, \nSDB2.2. İş Birliği" → "SDB2.1. İletişim, SDB2.2. İş Birliği". */
    internal fun liste(metin: String): String =
        metin.split('\n', ',').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")

    /** Sondaki noktalama olmadan. */
    internal fun cumle(metin: String): String = metin.trim().trimEnd('.', ';', ',', ' ')

    private fun kisalt(metin: String, sinir: Int = 90): String {
        val m = cumle(metin.replace('\n', ' '))
        return if (m.length <= sinir) m else m.take(sinir).substringBeforeLast(' ') + "…"
    }
}
