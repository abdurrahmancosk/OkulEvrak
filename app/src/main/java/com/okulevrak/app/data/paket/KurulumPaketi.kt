package com.okulevrak.app.data.paket

import com.okulevrak.app.data.pansiyon.PansiyonGunu
import com.okulevrak.app.data.pansiyon.PansiyonListesi
import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.model.Seviye
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.TextStyle
import java.util.Locale

class PaketHatasi(mesaj: String) : Exception(mesaj)

/**
 * İlk kurulum paketi (.okulevrak / .json). Kişisel veriler içerdiği için depoya konmaz;
 * kullanıcı telefonda "Kurulum paketi içe aktar" ile yükler.
 */
data class KurulumPaketi(
    val surum: Int,
    val profil: ProfilBilgisi?,
    val yil: YilBilgisi,
    val tatiller: List<TatilBilgisi>,
    val dersSaatleri: List<SaatBilgisi>,
    val dersler: List<DersBilgisi>,
    val siniflar: List<SinifBilgisi>,
    val sinifDersleri: List<SinifDersBilgisi>,
    val programlar: List<ProgramBilgisi>,
    val nobet: NobetBilgisi?,
    val kulupler: List<KulupBilgisi>,
    val yillikPlanlar: List<PlanBilgisi> = emptyList(),
    /** Okulun pansiyon (belletmen) listelerinden öğretmenin kendi nöbetleri. */
    val pansiyonListeleri: List<PansiyonListesi> = emptyList(),
    /** Uygulama ayarları (yalnızca [AYAR_ONEKLERI] ile başlayan anahtarlar), ör. "zil.acik" = "true". */
    val ayarlar: Map<String, String> = emptyMap(),
    /** Sınıf listeleri (ödev, kitap ve ders içi listeler için); `sinif` alanına göre sınıflara dağıtılır. */
    val sinifOgrencileri: List<OgrenciBilgisi> = emptyList(),
    /** Proje ödevi konuları (zümre tutanağı, program ve ders kitabından), düzeye göre. */
    val projeKonulari: List<ProjeKonusuBilgisi> = emptyList(),
) {
    data class ProjeKonusuBilgisi(val seviye: Seviye, val ad: String, val aciklama: String = "")
    data class ProfilBilgisi(val okulAdi: String, val okulTuru: OkulTuru, val mudur: String, val ogretmen: String, val brans: String)
    data class YilBilgisi(val ad: String, val baslangic: LocalDate, val bitis: LocalDate)
    data class TatilBilgisi(val ad: String, val baslangic: LocalDate, val bitis: LocalDate, val ilkDersNo: Int?)
    data class SaatBilgisi(val no: Int, val baslangic: LocalTime, val bitis: LocalTime)
    data class DersBilgisi(val anahtar: String, val kod: String, val ad: String, val mufredat: Mufredat, val kitap: String?)
    data class SinifBilgisi(val ad: String, val seviye: Seviye)
    /** [plan]: "katalog:<id>" (uygulamadaki MEB planı) ya da [yillikPlanlar] içindeki bir anahtar. */
    data class SinifDersBilgisi(val anahtar: String, val sinif: String, val ders: String, val haftalikSaat: Int, val plan: String? = null)
    data class PlanBilgisi(val anahtar: String, val baslik: String, val seviye: Seviye, val haftalikSaat: Int, val satirlar: List<PlanSatirBilgisi>)
    data class PlanSatirBilgisi(
        val hafta: Int, val tarih: String, val saat: Int, val unite: String, val konu: String,
        val kod: String, val metin: String, val surec: String, val olcme: String, val sdb: String,
        val degerler: String, val okuryazarlik: String, val belirli: String, val yontem: String,
        val arac: String, val farklilastirma: String,
    )
    data class ProgramBilgisi(
        val belgeNo: String,
        val baslangic: LocalDate,
        val tahmini: Boolean,
        val not: String?,
        /** gün (1=Pzt) → ders saati no → sınıf-ders anahtarı */
        val hucreler: Map<Int, Map<Int, String>>,
    ) {
        val toplamSaat: Int get() = hucreler.values.sumOf { it.size }
    }
    data class NobetBilgisi(val gun: Int, val yerler: List<String>, val baslangicTarihi: LocalDate, val baslangicYerIndeksi: Int)
    data class KulupBilgisi(val ad: String, val ogretmenler: List<OgretmenBilgisi>, val ogrenciler: List<OgrenciBilgisi> = emptyList())
    data class OgrenciBilgisi(val okulNo: String, val adSoyad: String, val sinif: String, val gorev: String?)
    data class OgretmenBilgisi(val adSoyad: String, val ben: Boolean)

    /** İçe aktarmadan önce kullanıcıya gösterilecek özet. */
    fun ozet(): List<Pair<String, String>> {
        val t = DateTimeFormatter.ofPattern("d.MM.yyyy")
        val satirlar = mutableListOf<Pair<String, String>>()
        profil?.let {
            satirlar += "Okul" to it.okulAdi
            satirlar += "Öğretmen" to it.ogretmen
            satirlar += "Okul müdürü" to it.mudur
        }
        satirlar += "Eğitim yılı" to "${yil.ad} (${yil.baslangic.format(t)} – ${yil.bitis.format(t)})"
        satirlar += "Tatiller" to "${tatiller.size} kayıt"
        if (dersSaatleri.isNotEmpty()) {
            satirlar += "Ders saatleri" to "${dersSaatleri.size} ders, ${dersSaatleri.first().baslangic} – ${dersSaatleri.last().bitis}"
        }
        satirlar += "Sınıf ve dersler" to sinifDersleri.joinToString { sd ->
            val d = dersler.first { it.anahtar == sd.ders }
            "${sd.sinif} ${d.kod} (${sd.haftalikSaat})"
        }
        satirlar += "Ders programları" to programlar.sortedBy { it.baslangic }.joinToString { p ->
            "${p.belgeNo} ${p.baslangic.format(t)}" + if (p.tahmini) " (tahmini)" else ""
        }
        nobet?.let { n ->
            val gun = DayOfWeek.of(n.gun).getDisplayName(TextStyle.FULL, Locale.forLanguageTag("tr"))
            satirlar += "Nöbet" to "$gun, ${n.yerler.joinToString(" → ")}"
        }
        if (kulupler.isNotEmpty()) satirlar += "Kulüp" to kulupler.joinToString { it.ad }
        if (pansiyonListeleri.isNotEmpty()) {
            satirlar += "Pansiyon nöbeti" to pansiyonListeleri.joinToString { l ->
                "${l.ad.ifEmpty { "liste" }}: ${l.nobetler.size} gün (${l.baslangic.format(t)} – ${l.bitis.format(t)})"
            }
        }
        if (ayarlar["zil.acik"] == "true") satirlar += "Okul zili" to "Açık"
        val planli = sinifDersleri.filter { it.plan != null }
        if (planli.isNotEmpty()) {
            satirlar += "Yıllık planlar" to planli.joinToString { sd ->
                val p = sd.plan!!
                val ad = if (p.startsWith("katalog:")) "MEB" else yillikPlanlar.firstOrNull { it.anahtar == p }?.baslik ?: p
                "${sd.sinif} ${dersler.first { it.anahtar == sd.ders }.kod}: $ad"
            }
        }
        return satirlar
    }

    companion object {
        const val TUR = "okulevrak-kurulum"
        const val SURUM = 1
        /** Paketle değiştirilebilecek ayar grupları. */
        val AYAR_ONEKLERI = listOf("zil.", "bildirim.")

        fun ayristir(metin: String): KurulumPaketi {
            val kok = try {
                JSONObject(metin)
            } catch (e: Exception) {
                throw PaketHatasi("Dosya okunamadı: geçerli bir kurulum paketi değil.")
            }
            if (kok.optString("tur") != TUR) throw PaketHatasi("Bu dosya bir OkulEvrak kurulum paketi değil.")
            val surum = kok.optInt("surum", 0)
            if (surum < 1 || surum > SURUM) throw PaketHatasi("Paket sürümü ($surum) bu uygulama sürümünde desteklenmiyor.")

            val profil = kok.optJSONObject("profil")?.let {
                ProfilBilgisi(
                    okulAdi = it.metin("okulAdi"),
                    okulTuru = enumDegeri(it.metin("okulTuru"), "okulTuru"),
                    mudur = it.optString("mudur"),
                    ogretmen = it.optString("ogretmen"),
                    brans = it.optString("brans", "Matematik"),
                )
            }
            val yilJ = kok.optJSONObject("egitimYili") ?: throw PaketHatasi("Eğitim yılı bilgisi eksik.")
            val yil = YilBilgisi(yilJ.metin("ad"), yilJ.tarih("baslangic"), yilJ.tarih("bitis"))
            if (yil.bitis.isBefore(yil.baslangic)) throw PaketHatasi("Eğitim yılının bitişi başlangıcından önce olamaz.")

            val tatiller = kok.dizi("tatiller").nesneler().map {
                val t = TatilBilgisi(it.metin("ad"), it.tarih("baslangic"), it.tarih("bitis"),
                    if (it.has("ilkDersNo") && !it.isNull("ilkDersNo")) it.getInt("ilkDersNo") else null)
                if (t.bitis.isBefore(t.baslangic)) throw PaketHatasi("“${t.ad}” tatilinin bitişi başlangıcından önce.")
                t
            }
            val saatler = kok.dizi("dersSaatleri").nesneler().map {
                SaatBilgisi(it.getInt("no"), it.saat("baslangic"), it.saat("bitis"))
            }.sortedBy { it.no }
            if (saatler.map { it.no }.toSet().size != saatler.size) throw PaketHatasi("Ders saati numaraları tekrar ediyor.")

            val dersler = kok.dizi("dersler").nesneler().map {
                DersBilgisi(it.metin("anahtar"), it.metin("kod"), it.metin("ad"),
                    enumDegeri(it.metin("mufredat"), "mufredat"), it.optString("kitap").ifBlank { null })
            }
            tekil(dersler.map { it.anahtar }, "ders anahtarı")
            val siniflar = kok.dizi("siniflar").nesneler().map {
                SinifBilgisi(it.metin("ad"), enumDegeri(it.metin("seviye"), "seviye"))
            }
            tekil(siniflar.map { it.ad }, "sınıf adı")
            val sinifAdlari = siniflar.map { it.ad }.toSet()
            val dersAnahtarlari = dersler.map { it.anahtar }.toSet()
            val yillikPlanlar = kok.dizi("yillikPlanlar").nesneler().map { p ->
                PlanBilgisi(
                    anahtar = p.metin("anahtar"), baslik = p.metin("baslik"),
                    seviye = enumDegeri(p.metin("seviye"), "seviye"), haftalikSaat = p.optInt("haftalikSaat", 2),
                    satirlar = p.dizi("satirlar").nesneler().map { r ->
                        PlanSatirBilgisi(
                            hafta = r.getInt("hafta"), tarih = r.optString("tarih"), saat = r.optInt("saat", 1).coerceAtLeast(1),
                            unite = r.optString("unite"), konu = r.optString("konu"), kod = r.optString("kod"),
                            metin = r.optString("metin"), surec = r.optString("surec"), olcme = r.optString("olcme"),
                            sdb = r.optString("sdb"), degerler = r.optString("degerler"), okuryazarlik = r.optString("okuryazarlik"),
                            belirli = r.optString("belirli"), yontem = r.optString("yontem"), arac = r.optString("arac"),
                            farklilastirma = r.optString("farklilastirma"),
                        )
                    },
                )
            }
            tekil(yillikPlanlar.map { it.anahtar }, "plan anahtarı")
            val planAnahtarlari = yillikPlanlar.map { it.anahtar }.toSet()
            val sinifDersleri = kok.dizi("sinifDersleri").nesneler().map {
                val plan = it.optString("plan").ifBlank { null }
                if (plan != null && !plan.startsWith("katalog:") && plan !in planAnahtarlari) {
                    throw PaketHatasi("Bilinmeyen yıllık plan: $plan")
                }
                val sd = SinifDersBilgisi(it.metin("anahtar"), it.metin("sinif"), it.metin("ders"), it.getInt("haftalikSaat"), plan)
                if (sd.sinif !in sinifAdlari) throw PaketHatasi("Bilinmeyen sınıf: ${sd.sinif}")
                if (sd.ders !in dersAnahtarlari) throw PaketHatasi("Bilinmeyen ders: ${sd.ders}")
                sd
            }
            tekil(sinifDersleri.map { it.anahtar }, "sınıf-ders anahtarı")
            val sdAnahtarlari = sinifDersleri.map { it.anahtar }.toSet()
            val saatNolari = saatler.map { it.no }.toSet()

            val programlar = kok.dizi("programlar").nesneler().map { p ->
                val gunlerJ = p.optJSONObject("gunler") ?: JSONObject()
                val hucreler = mutableMapOf<Int, Map<Int, String>>()
                for (anahtar in gunlerJ.keys()) {
                    val gun = anahtar.toIntOrNull()?.takeIf { it in 1..7 }
                        ?: throw PaketHatasi("Geçersiz gün: $anahtar (${p.optString("belgeNo")})")
                    val dizi = gunlerJ.getJSONArray(anahtar)
                    val gunHucreleri = mutableMapOf<Int, String>()
                    for (i in 0 until dizi.length()) {
                        if (dizi.isNull(i)) continue
                        val sd = dizi.getString(i)
                        val no = i + 1
                        if (sd !in sdAnahtarlari) throw PaketHatasi("Bilinmeyen sınıf-ders “$sd” (${p.optString("belgeNo")})")
                        if (saatNolari.isNotEmpty() && no !in saatNolari) throw PaketHatasi("Tanımsız ders saati: $no")
                        gunHucreleri[no] = sd
                    }
                    if (gunHucreleri.isNotEmpty()) hucreler[gun] = gunHucreleri
                }
                ProgramBilgisi(p.metin("belgeNo"), p.tarih("baslangic"), p.optBoolean("tahmini", false),
                    p.optString("not").ifBlank { null }, hucreler)
            }
            val nobet = kok.optJSONObject("nobet")?.let {
                val yerler = it.dizi("yerler").let { d -> (0 until d.length()).map(d::getString) }
                if (yerler.isEmpty()) throw PaketHatasi("Nöbet yerleri boş.")
                val indeks = it.optInt("baslangicYerIndeksi", 0)
                if (indeks !in yerler.indices) throw PaketHatasi("Nöbet başlangıç yeri geçersiz.")
                NobetBilgisi(it.getInt("gun"), yerler, it.tarih("baslangicTarihi"), indeks)
            }
            val kulupler = kok.dizi("kulupler").nesneler().map { k ->
                KulupBilgisi(k.metin("ad"), k.dizi("ogretmenler").nesneler().map {
                    OgretmenBilgisi(it.metin("adSoyad"), it.optBoolean("ben", false))
                }, k.dizi("ogrenciler").nesneler().map {
                    OgrenciBilgisi(it.optString("okulNo").trim(), it.metin("adSoyad"), it.optString("sinif").trim(),
                        it.optString("gorev").trim().ifEmpty { null })
                })
            }
            val pansiyonListeleri = kok.dizi("pansiyonListeleri").nesneler().map { l ->
                val bas = l.tarih("baslangic")
                val bit = l.tarih("bitis")
                if (bit.isBefore(bas)) throw PaketHatasi("Pansiyon listesinin bitişi başlangıcından önce: $bas – $bit")
                val nobetler = l.dizi("nobetler").nesneler().map {
                    val gun = it.tarih("tarih")
                    if (gun.isBefore(bas) || gun.isAfter(bit)) throw PaketHatasi("Pansiyon nöbeti liste aralığının dışında: $gun")
                    PansiyonGunu(gun, it.optString("gorev").trim().ifEmpty { "Pansiyon nöbeti" }, it.optString("birlikte").trim())
                }
                tekil(nobetler.map { it.tarih.toString() }, "pansiyon nöbeti tarihi")
                PansiyonListesi(l.optString("ad").trim(), bas, bit, nobetler)
            }
            val ayarlar = kok.optJSONObject("ayarlar")?.let { a ->
                a.keys().asSequence()
                    .filter { k -> AYAR_ONEKLERI.any { k.startsWith(it) } }
                    .associateWith { a.get(it).toString() }
            } ?: emptyMap()
            return KurulumPaketi(surum, profil, yil, tatiller, saatler, dersler, siniflar, sinifDersleri,
                programlar, nobet, kulupler, yillikPlanlar, pansiyonListeleri, ayarlar,
                kok.dizi("sinifOgrencileri").nesneler().map {
                    OgrenciBilgisi(it.optString("okulNo").trim(), it.metin("adSoyad"), it.metin("sinif").trim(), null)
                },
                kok.dizi("projeKonulari").nesneler().map {
                    ProjeKonusuBilgisi(enumDegeri(it.metin("seviye"), "seviye"), it.metin("ad"), it.optString("aciklama").trim())
                })
        }

        private fun JSONObject.metin(ad: String): String {
            if (!has(ad) || isNull(ad)) throw PaketHatasi("“$ad” alanı eksik.")
            return getString(ad).trim().also { if (it.isEmpty()) throw PaketHatasi("“$ad” alanı boş.") }
        }

        private fun JSONObject.tarih(ad: String): LocalDate = try {
            LocalDate.parse(metin(ad))
        } catch (e: DateTimeParseException) {
            throw PaketHatasi("“$ad” tarihi YYYY-AA-GG biçiminde olmalı: ${optString(ad)}")
        }

        private fun JSONObject.saat(ad: String): LocalTime = try {
            LocalTime.parse(metin(ad))
        } catch (e: DateTimeParseException) {
            throw PaketHatasi("“$ad” saati SS:DD biçiminde olmalı: ${optString(ad)}")
        }

        private fun JSONObject.dizi(ad: String): JSONArray = optJSONArray(ad) ?: JSONArray()

        private fun JSONArray.nesneler(): List<JSONObject> = (0 until length()).map(::getJSONObject)

        private inline fun <reified E : Enum<E>> enumDegeri(deger: String, alan: String): E =
            enumValues<E>().firstOrNull { it.name == deger }
                ?: throw PaketHatasi("“$alan” için geçersiz değer: $deger")

        private fun tekil(degerler: List<String>, ne: String) {
            val tekrar = degerler.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
            if (tekrar.isNotEmpty()) throw PaketHatasi("Tekrarlanan $ne: ${tekrar.joinToString()}")
        }
    }
}
