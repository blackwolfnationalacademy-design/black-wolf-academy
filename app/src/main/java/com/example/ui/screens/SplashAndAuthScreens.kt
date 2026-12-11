package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.AcademyLogoImage
import com.example.core.AcademySplashBackgroundImage
import com.example.core.tr
import com.example.core.wolfBranding
import com.example.core.wolfColors
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.WolfCard
import com.example.ui.theme.WolfCrimson
import com.example.ui.theme.WolfCrimsonBg

@Composable
fun AcademySplashScreen(onFinished: () -> Unit) {
  val branding = wolfBranding()
  val palette = wolfColors()
  val scale = remember { Animatable(0.78f) }
  val alpha = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    alpha.animateTo(1f, animationSpec = tween(420))
    scale.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    kotlinx.coroutines.delay(950)
    onFinished()
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(palette.mainBg)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    if (!branding.splashBgBase64.isNullOrBlank()) {
      AcademySplashBackgroundImage(
        splashBgBase64 = branding.splashBgBase64,
        contentDescription = "Splash Background",
        modifier = Modifier.fillMaxSize().alpha(0.28f),
        contentScale = ContentScale.Crop,
      )
    }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                palette.mainBg.copy(alpha = 0.72f),
                palette.secondarySurface.copy(alpha = 0.78f),
                palette.mainBg.copy(alpha = 0.92f),
              )
            )
          )
    )
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(24.dp).scale(scale.value).alpha(alpha.value),
    ) {
      AcademyLogoImage(
        logoBase64 = branding.logoBase64,
        contentDescription = "Academy Crest",
        modifier =
          Modifier.size(152.dp)
            .clip(CircleShape)
            .border(2.dp, palette.accent, CircleShape),
        contentScale = ContentScale.Crop,
      )
      Spacer(Modifier.height(22.dp))
      Text(
        text = branding.splashTitle,
        style = MaterialTheme.typography.displayLarge,
        color = palette.accentBright,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(8.dp))
      Text(
        text = branding.splashSubtitle,
        style = MaterialTheme.typography.titleMedium,
        color = palette.primaryText,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(18.dp))
      CircularProgressIndicator(
        modifier = Modifier.size(26.dp),
        color = palette.accent,
        strokeWidth = 2.5.dp,
      )
    }
  }
}

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  onToggleLanguage: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val branding = wolfBranding()
  val palette = wolfColors()

  var isLoading by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(palette.mainBg)
        .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    AcademySplashBackgroundImage(
      splashBgBase64 = branding.splashBgBase64,
      contentDescription = "Academy Training Hall",
      modifier = Modifier.fillMaxWidth().height(320.dp),
      contentScale = ContentScale.Crop,
    )
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(330.dp)
          .background(
            Brush.verticalGradient(
              listOf(
                palette.mainBg.copy(alpha = 0.25f),
                palette.secondarySurface.copy(alpha = 0.72f),
                palette.mainBg,
              )
            )
          )
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = palette.accentContainer.copy(alpha = 0.9f),
          border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Shield, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = tr("بوابة آمنة", "SECURE PORTAL"),
              style = MaterialTheme.typography.labelSmall,
              color = palette.accentBright,
            )
          }
        }
        LanguageToggleChip(
          onToggle = onToggleLanguage,
          modifier = Modifier.testTag("auth_language_toggle"),
        )
      }

      Spacer(Modifier.height(64.dp))

      AcademyLogoImage(
        logoBase64 = branding.logoBase64,
        contentDescription = "Academy Official Seal",
        modifier =
          Modifier.size(116.dp)
            .clip(CircleShape)
            .border(2.5.dp, palette.accentBright, CircleShape),
        contentScale = ContentScale.Crop,
      )

      Spacer(Modifier.height(16.dp))

      Text(
        text = branding.splashTitle,
        style = MaterialTheme.typography.headlineLarge,
        color = palette.accentBright,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = tr(branding.academyNameAr, branding.academyNameEn),
        style = MaterialTheme.typography.titleMedium,
        color = palette.primaryText,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = tr(
          "إدارة ذكية للعضويات، البطاقات الرقمية NFC/QR، التحكم في الأبواب، الحضور والمالية",
          "Smart Digital Platform for Memberships, NFC/QR Access, Training, Finance & Command",
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = palette.secondaryText,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 520.dp),
      )

      Spacer(Modifier.height(24.dp))

      WolfCard(highlighted = true, modifier = Modifier.widthIn(max = 540.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = palette.accentBright)
          Spacer(Modifier.width(10.dp))
          Text(
            text = tr("تسجيل الدخول الموحد بالأدوار", "Role-Based Google Sign-In"),
            style = MaterialTheme.typography.titleMedium,
            color = palette.primaryText,
          )
        }
        Spacer(Modifier.height(8.dp))
        Text(
          text = tr(
            "يربط حسابك تلقائياً بصلاحيات المدير العام، المسؤول المالي، الإدارة، المدرب، الرياضي أو ولي الأمر.",
            "Authenticates your Google identity with strict role-based access for General Manager, Finance, Admins, Coaches, Athletes, and Parents.",
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = palette.secondaryText,
        )

        if (!errorMsg.isNullOrBlank()) {
          Spacer(Modifier.height(12.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = WolfCrimsonBg,
            border = BorderStroke(1.dp, WolfCrimson.copy(alpha = 0.6f)),
          ) {
            Text(
              text = errorMsg!!,
              style = MaterialTheme.typography.bodyMedium,
              color = WolfCrimson,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Spacer(Modifier.height(18.dp))

        Button(
          onClick = {
            errorMsg = null
            isLoading = true
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
              },
              onAuthError = { msg ->
                isLoading = false
                errorMsg = msg
              },
              scope = scope,
              onAuthCancelled = { isLoading = false },
            )
          },
          enabled = !isLoading,
          modifier =
            Modifier.fillMaxWidth()
              .height(54.dp)
              .testTag("google_sign_in_button"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = palette.accent,
              contentColor = palette.onAccent,
              disabledContainerColor = palette.cardElevated,
              disabledContentColor = palette.secondaryText,
            ),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = palette.onAccent,
              strokeWidth = 2.5.dp,
            )
          } else {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
              text = tr("تسجيل الدخول عبر Google", "Sign in with Google"),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Spacer(Modifier.height(16.dp))
      Text(
        text = tr(
          "متوافق مع معايير حماية المعطيات الشخصية (القانون 09-08 / CNDP)",
          "Compliant with Moroccan Law 09-08 & CNDP biometric protection standards",
        ),
        style = MaterialTheme.typography.labelSmall,
        color = palette.subtleText,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(24.dp))
    }
  }
}
