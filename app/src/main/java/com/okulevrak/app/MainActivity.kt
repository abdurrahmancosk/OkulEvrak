package com.okulevrak.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.okulevrak.app.ui.OkulEvrakUygulamasi
import com.okulevrak.app.ui.theme.OkulEvrakTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as OkulEvrakApp
        setContent {
            OkulEvrakTheme {
                OkulEvrakUygulamasi(app.veritabani)
            }
        }
    }
}
