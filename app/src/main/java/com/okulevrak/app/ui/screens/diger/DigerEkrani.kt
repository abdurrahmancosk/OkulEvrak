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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
    YEDEK("diger/yedek", "Yedekleme", "Bütün verileri tek dosyaya yedekle, geri yükle", Icons.Outlined.Backup),
    PAKET("diger/paket", "Kurulum paketi içe aktar", "Hazır verileri tek dosyadan yükleyin", Icons.Outlined.FileOpen),
}

@Composable
fun DigerEkrani(onAc: (DigerSayfa) -> Unit) {
    EkranIskeleti(baslik = "Diğer") { ic ->
        LazyColumn(Modifier.fillMaxSize().padding(ic)) {
            items(DigerSayfa.entries) { s ->
                ListItem(
                    headlineContent = { Text(s.baslik) },
                    supportingContent = { Text(s.aciklama) },
                    leadingContent = { Icon(s.ikon, contentDescription = null) },
                    modifier = Modifier.clickable { onAc(s) },
                )
                HorizontalDivider()
            }
            item {
                ListItem(
                    headlineContent = { Text("OkulEvrak ${BuildConfig.VERSION_NAME}") },
                    supportingContent = { Text("Lise matematik öğretmenleri için evrak yardımcısı.") },
                    leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                )
            }
        }
    }
}
