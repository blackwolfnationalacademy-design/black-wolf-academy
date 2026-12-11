package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.BrandingCachePreferences
import com.example.core.LocalAppLanguage
import com.example.core.formatHexColor
import com.example.core.wolfBranding
import com.example.core.wolfColors
import com.example.model.AcademySettings
import com.example.model.AppThemeMode
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.screens.AppCustomizationContent
import com.example.ui.theme.BlackWolfTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppCustomizationAcceptanceTest {

  @get:Rule val composeRule = createComposeRule()

  private val gmUser =
    UserProfile(
      id = "gm1",
      userId = "gm1",
      displayName = "General Manager",
      email = "blackwolfnationalacademy@gmail.com",
      role = UserRole.GENERAL_MANAGER.name,
    )

  private val adminUser =
    UserProfile(
      id = "adm1",
      userId = "adm1",
      displayName = "Academy Admin",
      email = "admin@example.com",
      role = UserRole.ACADEMY_ADMIN.name,
    )

  private fun scrollListToTag(tag: String) {
    composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag(tag))
  }

  @Test
  fun `non-GM user is blocked from App Customization screen`() {
    composeRule.setContent {
      CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
        BlackWolfTheme(brandingSettings = AcademySettings()) {
          AppCustomizationContent(
            actor = adminUser,
            settings = AcademySettings(),
            brandingHistory = emptyList(),
            categories = emptyList(),
            belts = emptyList(),
            groups = emptyList(),
            sessions = emptyList(),
            members = emptyList(),
            users = emptyList(),
            onBack = {},
            onSaveSettings = {},
            onRestoreDefault = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("custom_back_button").assertIsDisplayed()
    composeRule.onNodeWithTag("custom_save_button").assertDoesNotExist()
    composeRule.onNodeWithTag("custom_preview_button").assertDoesNotExist()
  }

  @Test
  fun `preview keeps published theme unchanged while save propagates globally and restore resets defaults`() {
    var liveSettings by mutableStateOf(AcademySettings(annualFeeMad = 600.0, monthlyFeeMad = 320.0))

    composeRule.setContent {
      CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
        BlackWolfTheme(brandingSettings = liveSettings) {
          val palette = wolfColors()
          val branding = wolfBranding()
          Column {
            Text(
              text = "${formatHexColor(palette.accent)}|${palette.isLightTheme}|${branding.academyNameEn}",
              modifier = Modifier.testTag("published_branding_probe"),
            )
            AppCustomizationContent(
              actor = gmUser,
              settings = liveSettings,
              brandingHistory = emptyList(),
              categories = emptyList(),
              belts = emptyList(),
              groups = emptyList(),
              sessions = emptyList(),
              members = emptyList(),
              users = emptyList(),
              onBack = {},
              onSaveSettings = { updated -> liveSettings = updated },
              onRestoreDefault = { liveSettings = AcademySettings.restoreIdentityDefaults(liveSettings) },
            )
          }
        }
      }
    }

    // Initial published colors match default Gold (#D4AF37)
    composeRule
      .onNodeWithTag("published_branding_probe")
      .assertTextContains("#D4AF37|false|", substring = true)

    // Edit English Academy Name
    scrollListToTag("custom_name_en_input")
    composeRule.onNodeWithTag("custom_name_en_input").performTextReplacement("Black Wolf Elite Dojo")

    // Pick Accent color #DC2626 via ColorPickerDialog
    scrollListToTag("custom_accent_color_btn")
    composeRule.onNodeWithTag("custom_accent_color_btn").performClick()
    composeRule.onNodeWithTag("color_swatch_#DC2626").performClick()
    composeRule.onNodeWithTag("color_picker_apply_button").performClick()

    // Select LIGHT theme
    scrollListToTag("custom_theme_LIGHT")
    composeRule.onNodeWithTag("custom_theme_LIGHT").performClick()

    // Click Preview: draft dialog opens, outer published theme remains unchanged!
    scrollListToTag("custom_preview_button")
    composeRule.onNodeWithTag("custom_preview_button").performClick()
    composeRule.onNodeWithTag("custom_preview_dialog").assertIsDisplayed()
    composeRule
      .onNodeWithTag("published_branding_probe")
      .assertTextContains("#D4AF37|false|", substring = true)

    // Close preview, then click Save -> global theme immediately propagates #DC2626 & LIGHT
    composeRule.onNodeWithTag("custom_preview_close_btn").performClick()
    scrollListToTag("custom_save_button")
    composeRule.onNodeWithTag("custom_save_button").performClick()

    composeRule
      .onNodeWithTag("published_branding_probe")
      .assertTextContains("#DC2626|true|Black Wolf Elite Dojo", substring = false)
    assertEquals(600.0, liveSettings.annualFeeMad, 0.01)

    // Restore Default -> confirm -> restores Black/Dark Navy/Gold & keeps custom fees intact
    scrollListToTag("custom_restore_default_button")
    composeRule.onNodeWithTag("custom_restore_default_button").performClick()
    composeRule.onNodeWithTag("custom_confirm_restore_button").performClick()

    composeRule
      .onNodeWithTag("published_branding_probe")
      .assertTextContains("#D4AF37|false|${AcademySettings.DEFAULT_NAME_EN}", substring = false)
    assertEquals(AcademySettings.DEFAULT_MAIN_COLOR, liveSettings.mainColorHex)
    assertEquals(AcademySettings.DEFAULT_SECONDARY_COLOR, liveSettings.secondaryColorHex)
    assertEquals(AcademySettings.DEFAULT_ACCENT_COLOR, liveSettings.accentColorHex)
    assertEquals(AppThemeMode.BLACK.name, liveSettings.themeMode)
    assertNull(liveSettings.logoBase64)
    assertNull(liveSettings.splashBgBase64)
    assertEquals(600.0, liveSettings.annualFeeMad, 0.01)
    assertEquals(320.0, liveSettings.monthlyFeeMad, 0.01)
  }

  @Test
  fun `branding cache persists custom branding and theme across restarts`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cache = BrandingCachePreferences(context)

    val custom =
      AcademySettings(
        academyNameAr = "أكاديمية الذئب الذهبية",
        academyNameEn = "Golden Wolf Dojo",
        mainColorHex = "#0B1324",
        secondaryColorHex = "#1E293B",
        accentColorHex = "#DC2626",
        themeMode = AppThemeMode.DARK_NAVY.name,
        splashTitle = "CUSTOM SPLASH",
        splashSubtitle = "LIVE SUBTITLE",
        welcomeMessageAr = "أهلاً بكم",
        welcomeMessageEn = "Welcome Fighters",
        logoBase64 = "QUJDREVGRw==",
        splashBgBase64 = "MTIzNDU2Nzg=",
        annualFeeMad = 550.0,
      )

    cache.saveSettingsCache(custom)
    val loaded = cache.cachedSettingsFlow.first()

    assertEquals("Golden Wolf Dojo", loaded.academyNameEn)
    assertEquals("أكاديمية الذئب الذهبية", loaded.academyNameAr)
    assertEquals("#DC2626", loaded.accentColorHex)
    assertEquals(AppThemeMode.DARK_NAVY.name, loaded.themeMode)
    assertEquals("QUJDREVGRw==", loaded.logoBase64)
    assertEquals("MTIzNDU2Nzg=", loaded.splashBgBase64)
    assertEquals(550.0, loaded.annualFeeMad, 0.01)
  }

  @Test
  fun `restoreIdentityDefaults resets branding fields and clears custom images while preserving operational fees`() {
    val modified =
      AcademySettings(
        academyNameAr = "Custom AR",
        academyNameEn = "Custom EN",
        annualFeeMad = 700.0,
        monthlyFeeMad = 350.0,
        specialFeeMad = 480.0,
        mainColorHex = "#123456",
        secondaryColorHex = "#654321",
        accentColorHex = "#DC2626",
        themeMode = AppThemeMode.LIGHT.name,
        logoBase64 = "abc",
        splashBgBase64 = "xyz",
      )

    val restored = AcademySettings.restoreIdentityDefaults(modified)

    assertEquals(AcademySettings.DEFAULT_NAME_AR, restored.academyNameAr)
    assertEquals(AcademySettings.DEFAULT_NAME_EN, restored.academyNameEn)
    assertEquals(AcademySettings.DEFAULT_MAIN_COLOR, restored.mainColorHex)
    assertEquals(AcademySettings.DEFAULT_SECONDARY_COLOR, restored.secondaryColorHex)
    assertEquals(AcademySettings.DEFAULT_ACCENT_COLOR, restored.accentColorHex)
    assertEquals(AppThemeMode.BLACK.name, restored.themeMode)
    assertNull(restored.logoBase64)
    assertNull(restored.splashBgBase64)
    assertEquals(700.0, restored.annualFeeMad, 0.01)
    assertEquals(350.0, restored.monthlyFeeMad, 0.01)
    assertEquals(480.0, restored.specialFeeMad, 0.01)
    assertTrue(Color(0xFFD4AF37).alpha == 1f)
  }
}
