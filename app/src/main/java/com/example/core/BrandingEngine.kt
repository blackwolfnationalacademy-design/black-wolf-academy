package com.example.core

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AcademySettings
import com.example.model.AppThemeMode
import com.example.model.safeEnum
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.brandingDataStore by preferencesDataStore(name = "black_wolf_branding_cache")

data class WolfDynamicPalette(
  val mainBg: Color,
  val secondarySurface: Color,
  val cardSurface: Color,
  val cardElevated: Color,
  val border: Color,
  val accent: Color,
  val accentBright: Color,
  val accentMuted: Color,
  val accentContainer: Color,
  val onAccent: Color,
  val primaryText: Color,
  val secondaryText: Color,
  val subtleText: Color,
  val isLightTheme: Boolean,
)

data class WolfBrandingContext(
  val settings: AcademySettings = AcademySettings(),
  val palette: WolfDynamicPalette = computeDynamicPalette(AcademySettings()),
)

val LocalWolfBranding = staticCompositionLocalOf { WolfBrandingContext() }

@Composable
@ReadOnlyComposable
fun wolfColors(): WolfDynamicPalette = LocalWolfBranding.current.palette

@Composable
@ReadOnlyComposable
fun wolfBranding(): AcademySettings = LocalWolfBranding.current.settings

private val HEX_REGEX = Regex("^#[0-9a-fA-F]{6}$")

fun isValidHexColor(hex: String): Boolean = HEX_REGEX.matches(hex.trim())

fun parseHexColor(hex: String?, fallback: Color): Color {
  val clean = hex?.trim().orEmpty()
  if (!HEX_REGEX.matches(clean)) return fallback
  return runCatching { Color(android.graphics.Color.parseColor(clean)) }.getOrDefault(fallback)
}

fun formatHexColor(color: Color): String {
  val rgb = color.toArgb() and 0xFFFFFF
  return String.format("#%06X", rgb)
}

fun computeDynamicPalette(settings: AcademySettings): WolfDynamicPalette {
  val defaultMain = Color(0xFF060911)
  val defaultSecondary = Color(0xFF0B1324)
  val defaultAccent = Color(0xFFD4AF37)

  val rawMain = parseHexColor(settings.mainColorHex, defaultMain)
  val rawSecondary = parseHexColor(settings.secondaryColorHex, defaultSecondary)
  val accent = parseHexColor(settings.accentColorHex, defaultAccent)
  val mode = safeEnum(settings.themeMode, AppThemeMode.BLACK)

  val onAccent = if (accent.luminance() > 0.42f) Color(0xFF060911) else Color(0xFFFDFBF7)

  return when (mode) {
    AppThemeMode.LIGHT -> {
      val mainBg = if (rawMain.luminance() > 0.7f) rawMain else Color(0xFFF4F6FA)
      val secondarySurface = if (rawSecondary.luminance() > 0.65f) rawSecondary else Color(0xFFFFFFFF)
      val cardSurface = Color(0xFFFFFFFF)
      val cardElevated = lerp(secondarySurface, accent, 0.06f)
      val border = lerp(Color(0xFFD0D7E5), accent, 0.22f)
      val accentBright = lerp(accent, Color(0xFF1A1A1A), 0.12f)
      val accentMuted = lerp(accent, Color(0xFF6B7280), 0.25f)
      val accentContainer = lerp(Color(0xFFFFFFFF), accent, 0.14f)
      WolfDynamicPalette(
        mainBg = mainBg,
        secondarySurface = secondarySurface,
        cardSurface = cardSurface,
        cardElevated = cardElevated,
        border = border,
        accent = accent,
        accentBright = accentBright,
        accentMuted = accentMuted,
        accentContainer = accentContainer,
        onAccent = onAccent,
        primaryText = Color(0xFF0E1525),
        secondaryText = Color(0xFF475569),
        subtleText = Color(0xFF64748B),
        isLightTheme = true,
      )
    }
    AppThemeMode.DARK_NAVY -> {
      val mainBg = lerp(rawSecondary, rawMain, 0.35f)
      val secondarySurface = rawSecondary
      val cardSurface = lerp(rawSecondary, Color.White, 0.05f)
      val cardElevated = lerp(rawSecondary, Color.White, 0.11f)
      val border = lerp(rawSecondary, Color.White, 0.20f)
      val accentBright = lerp(accent, Color.White, 0.28f)
      val accentMuted = lerp(accent, mainBg, 0.32f)
      val accentContainer = lerp(mainBg, accent, 0.18f)
      WolfDynamicPalette(
        mainBg = mainBg,
        secondarySurface = secondarySurface,
        cardSurface = cardSurface,
        cardElevated = cardElevated,
        border = border,
        accent = accent,
        accentBright = accentBright,
        accentMuted = accentMuted,
        accentContainer = accentContainer,
        onAccent = onAccent,
        primaryText = Color(0xFFF7F4EB),
        secondaryText = Color(0xFFB4C0D6),
        subtleText = Color(0xFF8896B2),
        isLightTheme = false,
      )
    }
    AppThemeMode.BLACK -> {
      val mainBg = rawMain
      val secondarySurface = rawSecondary
      val cardSurface = lerp(rawSecondary, Color.White, 0.04f)
      val cardElevated = lerp(rawSecondary, Color.White, 0.10f)
      val border = lerp(rawSecondary, Color.White, 0.18f)
      val accentBright = lerp(accent, Color.White, 0.28f)
      val accentMuted = lerp(accent, mainBg, 0.32f)
      val accentContainer = lerp(mainBg, accent, 0.18f)
      WolfDynamicPalette(
        mainBg = mainBg,
        secondarySurface = secondarySurface,
        cardSurface = cardSurface,
        cardElevated = cardElevated,
        border = border,
        accent = accent,
        accentBright = accentBright,
        accentMuted = accentMuted,
        accentContainer = accentContainer,
        onAccent = onAccent,
        primaryText = Color(0xFFF7F4EB),
        secondaryText = Color(0xFFA0AEC7),
        subtleText = Color(0xFF7B8AA6),
        isLightTheme = false,
      )
    }
  }
}

class BrandingCachePreferences(private val context: Context) {
  private val keyJson = stringPreferencesKey("cached_academy_settings_json")

  val cachedSettingsFlow: Flow<AcademySettings> =
    context.brandingDataStore.data.map { prefs ->
      val raw = prefs[keyJson] ?: return@map AcademySettings()
      decodeSettingsJson(raw)
    }

  suspend fun saveSettingsCache(settings: AcademySettings) {
    val json = encodeSettingsJson(settings)
    context.brandingDataStore.edit { prefs -> prefs[keyJson] = json }
  }

  private fun encodeSettingsJson(s: AcademySettings): String =
    JSONObject()
      .apply {
        put("academyNameAr", s.academyNameAr)
        put("academyNameEn", s.academyNameEn)
        put("branchName", s.branchName)
        put("annualFeeMad", s.annualFeeMad)
        put("monthlyFeeMad", s.monthlyFeeMad)
        put("specialFeeMad", s.specialFeeMad)
        put("offlineGraceHours", s.offlineGraceHours)
        put("cndpPolicyVersion", s.cndpPolicyVersion)
        put("facialAccessEnabled", s.facialAccessEnabled)
        put("mainColorHex", s.mainColorHex)
        put("secondaryColorHex", s.secondaryColorHex)
        put("accentColorHex", s.accentColorHex)
        put("themeMode", s.themeMode)
        put("splashTitle", s.splashTitle)
        put("splashSubtitle", s.splashSubtitle)
        put("welcomeMessageAr", s.welcomeMessageAr)
        put("welcomeMessageEn", s.welcomeMessageEn)
        put("logoBase64", s.logoBase64 ?: "")
        put("splashBgBase64", s.splashBgBase64 ?: "")
        put("contactPhone", s.contactPhone)
        put("contactWhatsapp", s.contactWhatsapp)
        put("contactEmail", s.contactEmail)
        put("contactAddress", s.contactAddress)
        put("contactSocial", s.contactSocial)
      }
      .toString()

  private fun decodeSettingsJson(raw: String): AcademySettings =
    runCatching {
      val j = JSONObject(raw)
      val d = AcademySettings()
      AcademySettings(
        academyNameAr = j.optString("academyNameAr", d.academyNameAr).ifBlank { d.academyNameAr },
        academyNameEn = j.optString("academyNameEn", d.academyNameEn).ifBlank { d.academyNameEn },
        branchName = j.optString("branchName", d.branchName).ifBlank { d.branchName },
        annualFeeMad = j.optDouble("annualFeeMad", d.annualFeeMad),
        monthlyFeeMad = j.optDouble("monthlyFeeMad", d.monthlyFeeMad),
        specialFeeMad = j.optDouble("specialFeeMad", d.specialFeeMad),
        offlineGraceHours = j.optLong("offlineGraceHours", d.offlineGraceHours),
        cndpPolicyVersion = j.optString("cndpPolicyVersion", d.cndpPolicyVersion),
        facialAccessEnabled = j.optBoolean("facialAccessEnabled", d.facialAccessEnabled),
        mainColorHex = j.optString("mainColorHex", d.mainColorHex).ifBlank { d.mainColorHex },
        secondaryColorHex = j.optString("secondaryColorHex", d.secondaryColorHex).ifBlank { d.secondaryColorHex },
        accentColorHex = j.optString("accentColorHex", d.accentColorHex).ifBlank { d.accentColorHex },
        themeMode = j.optString("themeMode", d.themeMode).ifBlank { d.themeMode },
        splashTitle = j.optString("splashTitle", d.splashTitle).ifBlank { d.splashTitle },
        splashSubtitle = j.optString("splashSubtitle", d.splashSubtitle).ifBlank { d.splashSubtitle },
        welcomeMessageAr = j.optString("welcomeMessageAr", d.welcomeMessageAr).ifBlank { d.welcomeMessageAr },
        welcomeMessageEn = j.optString("welcomeMessageEn", d.welcomeMessageEn).ifBlank { d.welcomeMessageEn },
        logoBase64 = j.optString("logoBase64", "").takeIf { it.isNotBlank() },
        splashBgBase64 = j.optString("splashBgBase64", "").takeIf { it.isNotBlank() },
        contactPhone = j.optString("contactPhone", d.contactPhone),
        contactWhatsapp = j.optString("contactWhatsapp", d.contactWhatsapp),
        contactEmail = j.optString("contactEmail", d.contactEmail),
        contactAddress = j.optString("contactAddress", d.contactAddress),
        contactSocial = j.optString("contactSocial", d.contactSocial),
      )
    }.getOrDefault(AcademySettings())
}
