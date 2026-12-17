package com.okulevrak.app.tablo

import com.okulevrak.app.data.db.AyarDao
import com.okulevrak.app.data.model.Ayar
import org.json.JSONArray
import org.json.JSONObject

/**
 * Hesap tablolarını Ayar tablosunda saklar (şema değişmez, yedeğe kendiliğinden girer):
 * "tablo.liste" = [{id, ad, guncelleme}], "tablo.<id>" = tablonun JSON'u.
 */
class TabloDeposu(private val dao: AyarDao) {
    data class Ozet(val id: String, val ad: String, val guncelleme: Long)

    suspend fun liste(): List<Ozet> {
        val s = dao.getir(LISTE) ?: return emptyList()
        val a = JSONArray(s)
        return (0 until a.length()).map { a.getJSONObject(it).let { o -> Ozet(o.getString("id"), o.optString("ad", "Tablo"), o.optLong("guncelleme")) } }
            .sortedByDescending { it.guncelleme }
    }

    suspend fun yukle(id: String): Tablo? = dao.getir("tablo.$id")?.let { Tablo.jsondan(it) }

    suspend fun kaydet(t: Tablo, simdi: Long) {
        t.guncelleme = simdi
        dao.kaydet(Ayar("tablo.${t.id}", t.json()))
        val digerleri = liste().filter { it.id != t.id }
        yazListe(digerleri + Ozet(t.id, t.ad, simdi))
    }

    suspend fun sil(id: String) {
        dao.sil("tablo.$id")
        yazListe(liste().filter { it.id != id })
    }

    private suspend fun yazListe(l: List<Ozet>) {
        val a = JSONArray(); l.forEach { a.put(JSONObject().put("id", it.id).put("ad", it.ad).put("guncelleme", it.guncelleme)) }
        dao.kaydet(Ayar(LISTE, a.toString()))
    }

    companion object { private const val LISTE = "tablo.liste" }
}
