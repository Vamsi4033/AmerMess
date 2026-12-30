package com.example.data

import android.content.Context
import com.example.model.AppLanguage

object AppPreferences {
  private const val PREFS_NAME = "amarmess_prefs"
  private const val KEY_APP_LANGUAGE = "app_language"

  fun getSavedLanguage(context: Context): AppLanguage {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val stored = prefs.getString(KEY_APP_LANGUAGE, null) ?: return AppLanguage.BN
    return runCatching { AppLanguage.valueOf(stored) }.getOrDefault(AppLanguage.BN)
  }

  fun saveLanguage(context: Context, language: AppLanguage) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_APP_LANGUAGE, language.name)
      .apply()
  }
}
