package com.okulevrak.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.db.OkulEvrakDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", Locale.forLanguageTag("tr"))
private val SAAT = DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun BugunEkrani(db: OkulEvrakDatabase) {
    val yilDao = db.yilDao()
    val saatler by yilDao.aktifYil()
        .flatMapLatest { yil -> yil?.let { yilDao.dersSaatleri(it.id) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Bugün", style = MaterialTheme.typography.headlineMedium)
        Text(LocalDate.now().format(TARIH), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.padding(8.dp))
        Text(
            "Ders programı ve yıllık planlar sonraki aşamalarda yüklenecek. Şimdilik ders saatleri:",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.padding(4.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(saatler, key = { it.no }) { s ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp)) {
                        Text("${s.no}. ders", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(16.dp))
                        Text("${s.baslangic.format(SAAT)} – ${s.bitis.format(SAAT)}")
                    }
                }
            }
        }
    }
}
