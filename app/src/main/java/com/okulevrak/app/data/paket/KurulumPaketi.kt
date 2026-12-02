package com.okulevrak.app.data.paket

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
) {
    data class ProfilBilgisi(val okulAdi: String, val okulTuru: OkulTuru, val mudur: String, val ogretmen: String, val brans: String)
    data class YilBilgisi(val ad: String, val baslangic: LocalDate, val bitis: LocalDate)
    data class TatilBilgisi(val ad: String, val baslangic: LocalDate, val bitis: LocalDate, val ilkDersNo: Int?)
    data class SaatBilgisi(val no: Int, val baslangic: LocalTime, val bitis: LocalTime)
    data class DersBilgisi(val anahtar: String, val kod: String, val ad: String, val mufredat: Mufredat, val kitap: String?)
    data class SinifBilgisi(val ad: String, val seviye: Seviye)
    data class SinifDersBilgisi(val anahtar: String, val sinif: String, val ders: String, val haftalikSaat: Int)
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
    data class KulupBilgisi(val ad: String, val ogretmenler: List<OgretmenBilgisi>)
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
        return satirlar
    }

    companion object {
        const val TUR = "okulevrak-kurulum"
        const val SURUM = 1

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
            val sinifDersleri = kok.dizi("sinifDersleri").nesneler().map {
                val sd = SinifDersBilgisi(it.metin("anahtar"), it.metin("sinif"), it.metin("ders"), it.getInt("haftalikSaat"))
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
                })
            }
            return KurulumPaketi(surum, profil, yil, tatiller, saatler, dersler, siniflar, sinifDersleri,
                programlar, nobet, kulupler)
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
