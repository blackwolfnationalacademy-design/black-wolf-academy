package com.example.core

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "black_wolf_prefs")

enum class AppLanguage(val code: String, val isRtl: Boolean) {
  AR("ar", true),
  EN("en", false),
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }

@Composable
fun tr(ar: String, en: String): String {
  return if (LocalAppLanguage.current == AppLanguage.AR) ar else en
}

fun trStatic(lang: AppLanguage, ar: String, en: String): String {
  return if (lang == AppLanguage.AR) ar else en
}

@Composable
fun ProvideAppDirection(language: AppLanguage, content: @Composable () -> Unit) {
  val direction = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  CompositionLocalProvider(
    LocalAppLanguage provides language,
    LocalLayoutDirection provides direction,
  ) {
    content()
  }
}

class LanguagePreferences(private val context: Context) {
  private val keyLang = stringPreferencesKey("preferred_language")

  val languageFlow: Flow<AppLanguage> =
    context.settingsDataStore.data.map { prefs ->
      when (prefs[keyLang]) {
        AppLanguage.EN.code -> AppLanguage.EN
        else -> AppLanguage.AR
      }
    }

  suspend fun setLanguage(language: AppLanguage) {
    context.settingsDataStore.edit { prefs -> prefs[keyLang] = language.code }
  }
}
