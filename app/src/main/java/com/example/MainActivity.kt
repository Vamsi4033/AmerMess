package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.AppPreferences
import com.example.navigation.MessBondhuApp
import com.example.notifications.LocalNotificationHelper
import com.example.ui.strings.ActiveAppLanguage

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    ActiveAppLanguage.current = AppPreferences.getSavedLanguage(this)
    LocalNotificationHelper.createNotificationChannel(this)
    enableEdgeToEdge()
    setContent {
      MessBondhuApp()
    }
  }
}
