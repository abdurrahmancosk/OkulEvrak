package com.okulevrak.app.data.db

import androidx.room.TypeConverter
import java.time.LocalDate
import java.time.LocalTime

class Converters {
    @TypeConverter fun tarihtenSayiya(d: LocalDate?): Long? = d?.toEpochDay()
    @TypeConverter fun sayidanTarihe(v: Long?): LocalDate? = v?.let(LocalDate::ofEpochDay)

    @TypeConverter fun saattenSayiya(t: LocalTime?): Int? = t?.toSecondOfDay()
    @TypeConverter fun sayidanSaate(v: Int?): LocalTime? = v?.let { LocalTime.ofSecondOfDay(it.toLong()) }

    // Listeler: öğeler satır sonu içermez; birim ayırıcı (U+001F) ile birleştirilir.
    @TypeConverter fun metinListesindenMetne(l: List<String>?): String? = l?.joinToString(AYIRICI)
    @TypeConverter fun metindenMetinListesine(v: String?): List<String>? =
        v?.let { if (it.isEmpty()) emptyList() else it.split(AYIRICI) }

    @TypeConverter fun sayiListesindenMetne(l: List<Int>?): String? = l?.joinToString(",")
    @TypeConverter fun metindenSayiListesine(v: String?): List<Int>? =
        v?.let { if (it.isEmpty()) emptyList() else it.split(",").map(String::toInt) }

    private companion object { const val AYIRICI = "\u001F" }
}
