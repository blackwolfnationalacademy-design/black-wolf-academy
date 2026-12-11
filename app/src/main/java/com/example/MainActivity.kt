package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.AcademyLogoImage
import com.example.core.AppLanguage
import com.example.core.BrandingCachePreferences
import com.example.core.LanguagePreferences
import com.example.core.NfcHardwareBridge
import com.example.core.ProvideAppDirection
import com.example.core.tr
import com.example.core.wolfBranding
import com.example.core.wolfColors
import com.example.data.CommsAndDocsRepository
import com.example.data.OperationsRepository
import com.example.data.UserAndMemberRepository
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.model.AcademySettings
import com.example.model.UiState
import com.example.ui.components.LanguageToggleChip
import com.example.ui.screens.AcademySplashScreen
import com.example.ui.screens.AppCustomizationScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommsAndAdminScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceAndDocsScreen
import com.example.ui.screens.MembershipAndCardScreen
import com.example.ui.screens.SmartAccessScreen
import com.example.ui.screens.TrainingAndAttendanceScreen
import com.example.ui.theme.BlackWolfTheme
import com.example.ui.theme.WolfCrimson
import com.example.ui.theme.WolfCrimsonBg
import com.example.ui.theme.WolfEmerald
import com.example.ui.theme.WolfEmeraldBg
import com.example.viewmodel.AcademyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_MEMBERSHIP = "membership"
const val ROUTE_ACCESS = "access"
const val ROUTE_TRAINING = "training"
const val ROUTE_FINANCE = "finance"
const val ROUTE_COMMS = "comms"
const val ROUTE_APP_CUSTOMIZATION = "app_customization"

private data class NavTab(
  val route: String,
  val arTitle: String,
  val enTitle: String,
  val icon: ImageVector,
)

private val AcademyNavTabs =
  listOf(
    NavTab(ROUTE_DASHBOARD, "الرئيسية", "Home", Icons.Filled.Dashboard),
    NavTab(ROUTE_MEMBERSHIP, "العضوية", "Card", Icons.Filled.Badge),
    NavTab(ROUTE_ACCESS, "الأبواب", "Access", Icons.Filled.DoorFront),
    NavTab(ROUTE_TRAINING, "التدريب", "Training", Icons.Filled.CalendarMonth),
    NavTab(ROUTE_FINANCE, "المالية", "Finance", Icons.Filled.Payments),
    NavTab(ROUTE_COMMS, "التواصل", "Comms", Icons.Filled.Forum),
  )

class MainActivity : ComponentActivity() {
  private val scannedTagUidState = mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    NfcHardwareBridge.extractTagUidHex(intent)?.let { scannedTagUidState.value = it }

    setContent {
      val context = LocalContext.current
      val scope = rememberCoroutineScope()
      val langPrefs = remember(context) { LanguagePreferences(context) }
      val brandingPrefs = remember(context) { BrandingCachePreferences(context) }
      val language by langPrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.AR)
      val cachedBranding by brandingPrefs.cachedSettingsFlow.collectAsStateWithLifecycle(initialValue = AcademySettings())
      var liveBrandingOverride by remember { mutableStateOf<AcademySettings?>(null) }
      val effectiveBranding = liveBrandingOverride ?: cachedBranding
      var splashDone by remember { mutableStateOf(false) }

      val toggleLanguage: () -> Unit = {
        val next = if (language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        scope.launch { langPrefs.setLanguage(next) }
      }

      BlackWolfTheme(brandingSettings = effectiveBranding) {
        ProvideAppDirection(language = language) {
          if (!splashDone) {
            AcademySplashScreen(onFinished = { splashDone = true })
          } else {
            AppNavigationRoot(
              language = language,
              lastScannedNfcUid = scannedTagUidState.value,
              onToggleLanguage = toggleLanguage,
              onBrandingUpdated = { updated -> liveBrandingOverride = updated },
            )
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    NfcHardwareBridge.extractTagUidHex(intent)?.let { scannedTagUidState.value = it }
  }
}

@Composable
private fun AppNavigationRoot(
  language: AppLanguage,
  lastScannedNfcUid: String?,
  onToggleLanguage: () -> Unit,
  onBrandingUpdated: (AcademySettings) -> Unit,
) {
  val auth = Firebase.auth
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser

  if (user == null) {
    AuthScreen(
      onAuthSuccess = {},
      onToggleLanguage = onToggleLanguage,
    )
  } else {
    androidx.compose.runtime.key(user.uid) {
      AuthenticatedAcademyShell(
        currentUser = user,
        language = language,
        lastScannedNfcUid = lastScannedNfcUid,
        onToggleLanguage = onToggleLanguage,
        onBrandingUpdated = onBrandingUpdated,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAcademyShell(
  currentUser: FirebaseUser,
  language: AppLanguage,
  lastScannedNfcUid: String?,
  onToggleLanguage: () -> Unit,
  onBrandingUpdated: (AcademySettings) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: AcademyViewModel =
    viewModel(
      key = currentUser.uid,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            AcademyViewModel(
              userRepo = UserAndMemberRepository(db),
              opsRepo = OperationsRepository(db),
              commsRepo = CommsAndDocsRepository(db),
              currentUserId = currentUser.uid,
              firebaseUser = currentUser,
              brandingCache = BrandingCachePreferences(app),
            )
          }
        },
    )

  val settingsState by viewModel.academySettingsState.collectAsStateWithLifecycle()
  LaunchedEffect(settingsState) {
    val loaded = (settingsState as? UiState.Success)?.data
    if (loaded != null) {
      onBrandingUpdated(loaded)
    }
  }

  val feedback by viewModel.feedback.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(feedback) {
    val banner = feedback ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(banner.message)
    viewModel.clearFeedback()
  }

  val palette = wolfColors()
  val branding = wolfBranding()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD

  val navigateToTab: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.startDestinationId) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(palette.mainBg)) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = palette.mainBg,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = {
        SnackbarHost(hostState = snackbarHostState) { data ->
          val isErr = feedback?.isError == true
          Snackbar(
            snackbarData = data,
            containerColor = if (isErr) WolfCrimsonBg else WolfEmeraldBg,
            contentColor = if (isErr) WolfCrimson else WolfEmerald,
          )
        }
      },
      topBar = {
        if (currentRoute != ROUTE_APP_CUSTOMIZATION) {
          TopAppBar(
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = palette.secondarySurface,
                titleContentColor = palette.primaryText,
              ),
            title = {
              Row(verticalAlignment = Alignment.CenterVertically) {
                AcademyLogoImage(
                  logoBase64 = branding.logoBase64,
                  contentDescription = "Academy Seal",
                  modifier =
                    Modifier.size(34.dp)
                      .clip(CircleShape)
                      .border(1.dp, palette.accent, CircleShape),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                  Text(
                    text = tr(branding.academyNameAr, branding.academyNameEn),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = branding.branchName,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            },
            actions = {
              LanguageToggleChip(
                onToggle = {
                  val next = if (language == AppLanguage.AR) "en" else "ar"
                  viewModel.syncPreferredLanguage(next)
                  onToggleLanguage()
                },
                modifier = Modifier.padding(end = 8.dp).testTag("topbar_language_toggle"),
              )
            },
          )
        }
      },
      bottomBar = {
        if (!useNavigationRail && currentRoute != ROUTE_APP_CUSTOMIZATION) {
          NavigationBar(containerColor = palette.secondarySurface, contentColor = palette.accentBright) {
            AcademyNavTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tab.enTitle) },
                label = {
                  Text(
                    text = if (language == AppLanguage.AR) tab.arTitle else tab.enTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = palette.accentBright,
                    selectedTextColor = palette.accentBright,
                    indicatorColor = palette.accentContainer,
                    unselectedIconColor = palette.secondaryText,
                    unselectedTextColor = palette.secondaryText,
                  ),
                modifier = Modifier.testTag("nav_${tab.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        horizontalArrangement = Arrangement.Center,
      ) {
        if (useNavigationRail && currentRoute != ROUTE_APP_CUSTOMIZATION) {
          NavigationRail(
            containerColor = palette.secondarySurface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            AcademyNavTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tab.enTitle) },
                label = { Text(if (language == AppLanguage.AR) tab.arTitle else tab.enTitle) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = palette.accentBright,
                    selectedTextColor = palette.accentBright,
                    indicatorColor = palette.accentContainer,
                    unselectedIconColor = palette.secondaryText,
                    unselectedTextColor = palette.secondaryText,
                  ),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).widthIn(max = 920.dp).fillMaxHeight()) {
          NavHost(navController = navController, startDestination = ROUTE_DASHBOARD) {
            composable(ROUTE_DASHBOARD) {
              DashboardScreen(viewModel = viewModel, onNavigateTab = navigateToTab)
            }
            composable(ROUTE_MEMBERSHIP) {
              MembershipAndCardScreen(viewModel = viewModel)
            }
            composable(ROUTE_ACCESS) {
              SmartAccessScreen(viewModel = viewModel, lastScannedNfcUid = lastScannedNfcUid)
            }
            composable(ROUTE_TRAINING) {
              TrainingAndAttendanceScreen(viewModel = viewModel)
            }
            composable(ROUTE_FINANCE) {
              FinanceAndDocsScreen(viewModel = viewModel)
            }
            composable(ROUTE_COMMS) {
              CommsAndAdminScreen(
                viewModel = viewModel,
                onToggleLanguage = {
                  val next = if (language == AppLanguage.AR) "en" else "ar"
                  viewModel.syncPreferredLanguage(next)
                  onToggleLanguage()
                },
                onSignOut = {
                  signOutUser(credentialManager = credentialManager, scope = scope)
                },
                onOpenAppCustomization = {
                  navController.navigate(ROUTE_APP_CUSTOMIZATION) { launchSingleTop = true }
                },
              )
            }
            composable(ROUTE_APP_CUSTOMIZATION) {
              AppCustomizationScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }
}
