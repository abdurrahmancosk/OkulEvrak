package com.okulevrak.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.ui.screens.BugunEkrani
import com.okulevrak.app.ui.screens.YakindaEkrani

private enum class Sekme(val rota: String, val etiket: String, val ikon: ImageVector) {
    BUGUN("bugun", "Bugün", Icons.Outlined.Today),
    PLAN("plan", "Plan", Icons.Outlined.MenuBook),
    PROGRAM("program", "Program", Icons.Outlined.CalendarMonth),
    KULUP("kulup", "Kulüp", Icons.Outlined.Groups),
    DIGER("diger", "Diğer", Icons.Outlined.MoreHoriz),
}

@Composable
fun OkulEvrakUygulamasi(db: OkulEvrakDatabase) {
    val nav = rememberNavController()
    val girdi by nav.currentBackStackEntryAsState()
    val aktifRota = girdi?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Sekme.entries.forEach { s ->
                    NavigationBarItem(
                        selected = aktifRota == s.rota,
                        onClick = {
                            nav.navigate(s.rota) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(s.ikon, contentDescription = null) },
                        label = { Text(s.etiket) },
                    )
                }
            }
        },
    ) { ic ->
        NavHost(nav, startDestination = Sekme.BUGUN.rota, modifier = Modifier.padding(ic)) {
            composable(Sekme.BUGUN.rota) { BugunEkrani(db) }
            composable(Sekme.PLAN.rota) { YakindaEkrani("Yıllık plan", "Aşama 4") }
            composable(Sekme.PROGRAM.rota) { YakindaEkrani("Ders programı", "Aşama 2") }
            composable(Sekme.KULUP.rota) { YakindaEkrani("Kulüpler", "Aşama 9") }
            composable(Sekme.DIGER.rota) { YakindaEkrani("Belgeler ve ayarlar", "Aşama 2 ve 10") }
        }
    }
}
