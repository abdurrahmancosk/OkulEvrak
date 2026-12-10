package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBox
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.okulevrak.app.ui.theme.OkulTema
import com.okulevrak.app.ui.YuvarlakSimge
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.vector.ImageVector
import com.okulevrak.app.BuildConfig
import com.okulevrak.app.ui.EkranIskeleti

enum class DigerSayfa(val rota: String, val baslik: String, val aciklama: String, val ikon: ImageVector) {
    PROFIL("diger/profil", "Profil", "Okul, okul türü, müdür ve öğretmen bilgileri", Icons.Outlined.AccountBox),
    YIL("diger/yil", "Eğitim yılı ve tatiller", "Ders yılı tarihleri, ara tatiller, bayramlar", Icons.Outlined.DateRange),
    PROGRAM("diger/program", "Ders programı", "Haftalık ders programı ve program sürümleri", Icons.Outlined.CalendarMonth),
    SAATLER("diger/saatler", "Ders saatleri", "Derslerin başlangıç ve bitiş saatleri", Icons.Outlined.Schedule),
    SINIFLAR("diger/siniflar", "Sınıflar ve dersler", "Girdiğiniz sınıflar, dersler, haftalık saatler", Icons.Outlined.Groups),
    NOBET("diger/nobet", "Nöbet", "Okul ve pansiyon nöbetleri, nöbet listesi yükleme", Icons.Outlined.Shield),
    BILDIRIM("diger/bildirim", "Bildirimler", "Ders öncesi, nöbet ve pansiyon hatırlatmaları", Icons.Outlined.Notifications),
    ZIL("diger/zil", "Okul zili", "Ders başlangıç ve bitişlerinde zil", Icons.Outlined.NotificationsActive),
    TUTANAK("diger/tutanak", "Toplantı tutanakları", "Zümre, şube ve öğretmenler kurulu tutanakları", Icons.Outlined.Description),
    DERS_KAGITLARI("diger/derskagitlari", "Ders kâğıtları", "Hazırlık sınıfı çalışma kâğıtları, quizler ve sınavlar (PDF ve Word)", Icons.Outlined.Description),
    HESAP_TABLOSU("diger/hesaptablosu", "Hesap tablosu", "Formüllü tablo ve grafik (sütun, çizgi, nokta, daire); internet gerekmez", Icons.Outlined.TableChart),
    YEDEK("diger/yedek", "Yedekleme", "Bütün verileri tek dosyaya yedekle, geri yükle", Icons.Outlined.Backup),
    PAKET("diger/paket", "Kurulum paketi içe aktar", "Hazır verileri tek dosyadan yükleyin", Icons.Outlined.FileOpen),
}

@Composable
fun DigerEkrani(onAc: (DigerSayfa) -> Unit) {
    val okul = OkulTema.renkler
    val baglam = androidx.compose.ui.platform.LocalContext.current
    val sayfalar = androidx.compose.runtime.remember {
        DigerSayfa.entries.filter { it != DigerSayfa.DERS_KAGITLARI || com.okulevrak.app.belge.DersKagitlari.mevcut(baglam) }
    }
    EkranIskeleti(baslik = "Diğer") { ic ->
        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(sayfalar) { i, s ->
                val r = okul.sira(i)
                Card(
                    onClick = { onAc(s) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    ListItem(
                        headlineContent = { Text(s.baslik, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(s.aciklama) },
                        leadingContent = { YuvarlakSimge(s.ikon, r.zemin, r.vurgu) },
                        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
                    Text("OkulEvrak ${BuildConfig.VERSION_NAME} · Lise matematik öğretmenleri için evrak yardımcısı",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
