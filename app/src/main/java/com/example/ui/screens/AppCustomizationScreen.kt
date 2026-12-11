package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AcademyLogoImage
import com.example.core.AcademySplashBackgroundImage
import com.example.core.AppLanguage
import com.example.core.ImageBrandingHelper
import com.example.core.LocalAppLanguage
import com.example.core.formatHexColor
import com.example.core.isValidHexColor
import com.example.core.parseHexColor
import com.example.core.tr
import com.example.core.trStatic
import com.example.core.wolfColors
import com.example.model.AcademySettings
import com.example.model.AccountStatus
import com.example.model.AppThemeMode
import com.example.model.BeltLevelItem
import com.example.model.BrandingHistoryRecord
import com.example.model.Member
import com.example.model.TrainingCategoryItem
import com.example.model.TrainingGroup
import com.example.model.TrainingSession
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyAcademyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.WolfCard
import com.example.ui.theme.BlackWolfTheme
import com.example.viewmodel.AcademyViewModel
import kotlin.math.roundToInt

@Composable
fun AppCustomizationScreen(
  viewModel: AcademyViewModel,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val lang = LocalAppLanguage.current
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val settingsState by viewModel.academySettingsState.collectAsStateWithLifecycle()
  val historyState by viewModel.brandingHistoryState.collectAsStateWithLifecycle()
  val categoriesState by viewModel.trainingCategoriesState.collectAsStateWithLifecycle()
  val beltsState by viewModel.beltLevelsState.collectAsStateWithLifecycle()
  val groupsState by viewModel.trainingGroupsState.collectAsStateWithLifecycle()
  val sessionsState by viewModel.trainingSessionsState.collectAsStateWithLifecycle()
  val membersState by viewModel.membersState.collectAsStateWithLifecycle()
  val usersState by viewModel.allUsersState.collectAsStateWithLifecycle()

  val actor = (profileState as? UiState.Success)?.data ?: viewModel.currentActor()
  val settings = (settingsState as? UiState.Success)?.data ?: AcademySettings()
  val history = (historyState as? UiState.Success)?.data ?: emptyList()
  val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
  val belts = (beltsState as? UiState.Success)?.data ?: emptyList()
  val groups = (groupsState as? UiState.Success)?.data ?: emptyList()
  val sessions = (sessionsState as? UiState.Success)?.data ?: emptyList()
  val members = (membersState as? UiState.Success)?.data ?: emptyList()
  val users = (usersState as? UiState.Success)?.data ?: emptyList()

  AppCustomizationContent(
    actor = actor,
    settings = settings,
    brandingHistory = history,
    categories = categories,
    belts = belts,
    groups = groups,
    sessions = sessions,
    members = members,
    users = users,
    onBack = onBack,
    onSaveSettings = { updated ->
      viewModel.saveSettings(
        updated,
        trStatic(lang, "تم حفظ التخصيص وتطبيقه على التطبيق بالكامل", "Customization saved and applied globally"),
      )
    },
    onRestoreDefault = {
      viewModel.restoreDefaultBranding(
        trStatic(lang, "تم استرجاع الهوية الافتراضية للأكاديمية", "Default Black Wolf identity restored"),
      )
    },
    onCreateCategory = { nAr, nEn, desc, fee ->
      viewModel.createTrainingCategory(nAr, nEn, desc, fee, trStatic(lang, "تمت إضافة التخصص", "Category added"))
    },
    onUpdateCategory = { item, nAr, nEn, desc, fee, st ->
      viewModel.updateTrainingCategory(item, nAr, nEn, desc, fee, st, trStatic(lang, "تم تحديث التخصص", "Category updated"))
    },
    onDeleteCategory = { id ->
      viewModel.deleteTrainingCategory(id, trStatic(lang, "تم حذف التخصص", "Category deleted"))
    },
    onCreateBelt = { nAr, nEn, hex, ord ->
      viewModel.createBeltLevel(nAr, nEn, hex, ord, trStatic(lang, "تمت إضافة الحزام", "Belt level added"))
    },
    onUpdateBelt = { item, nAr, nEn, hex, ord ->
      viewModel.updateBeltLevel(item, nAr, nEn, hex, ord, trStatic(lang, "تم تحديث الحزام", "Belt updated"))
    },
    onSwapBeltOrder = { a, b ->
      viewModel.swapBeltOrder(a, b, trStatic(lang, "تم تغيير ترتيب الأحزمة", "Belt order updated"))
    },
    onDeleteBelt = { id ->
      viewModel.deleteBeltLevel(id, trStatic(lang, "تم حذف الحزام", "Belt deleted"))
    },
    onCreateGroup = { grp ->
      viewModel.createTrainingGroup(grp, trStatic(lang, "تم إنشاء الفوج", "Group created"))
    },
    onUpdateGroup = { grp ->
      viewModel.updateTrainingGroup(grp, trStatic(lang, "تم تحديث الفوج", "Group updated"))
    },
    onDeleteGroup = { id ->
      viewModel.deleteTrainingGroup(id, trStatic(lang, "تم حذف الفوج", "Group deleted"))
    },
    onCreateSession = { s ->
      viewModel.createTrainingSession(s, trStatic(lang, "تمت إضافة الحصة", "Session added"))
    },
    onUpdateSession = { s ->
      viewModel.updateTrainingSession(s, trStatic(lang, "تم تحديث الحصة", "Session updated"))
    },
    onDeleteSession = { id ->
      viewModel.deleteTrainingSession(id, trStatic(lang, "تم حذف الحصة", "Session deleted"))
    },
    onUpdateMember = { m, name, phone, email, addr, belt, cat, grpId, exp ->
      viewModel.updateMemberProfileByAdmin(
        m,
        name,
        phone,
        email,
        addr,
        belt,
        cat,
        grpId,
        exp,
        trStatic(lang, "تم تحديث ملف الرياضي", "Athlete profile updated"),
      )
    },
    onCreateUser = { name, email, phone, role ->
      viewModel.createManualUser(name, email, phone, role, trStatic(lang, "تمت إضافة المستخدم", "User added"))
    },
    onUpdateUser = { u, name, email, phone, role, st ->
      viewModel.updateUserDetails(u, name, email, phone, role, st, trStatic(lang, "تم تحديث المستخدم", "User updated"))
    },
    onDeleteUser = { u ->
      viewModel.deleteNonGmUser(u, trStatic(lang, "تم حذف المستخدم", "User deleted"))
    },
  )
}

@Composable
fun AppCustomizationContent(
  actor: UserProfile,
  settings: AcademySettings,
  brandingHistory: List<BrandingHistoryRecord>,
  categories: List<TrainingCategoryItem>,
  belts: List<BeltLevelItem>,
  groups: List<TrainingGroup>,
  sessions: List<TrainingSession>,
  members: List<Member>,
  users: List<UserProfile>,
  onBack: () -> Unit,
  onSaveSettings: (AcademySettings) -> Unit,
  onRestoreDefault: () -> Unit,
  onCreateCategory: (String, String, String?, Double) -> Unit = { _, _, _, _ -> },
  onUpdateCategory: (TrainingCategoryItem, String, String, String?, Double, String) -> Unit = { _, _, _, _, _, _ -> },
  onDeleteCategory: (String) -> Unit = {},
  onCreateBelt: (String, String, String, Long) -> Unit = { _, _, _, _ -> },
  onUpdateBelt: (BeltLevelItem, String, String, String, Long) -> Unit = { _, _, _, _, _ -> },
  onSwapBeltOrder: (BeltLevelItem, BeltLevelItem) -> Unit = { _, _ -> },
  onDeleteBelt: (String) -> Unit = {},
  onCreateGroup: (TrainingGroup) -> Unit = {},
  onUpdateGroup: (TrainingGroup) -> Unit = {},
  onDeleteGroup: (String) -> Unit = {},
  onCreateSession: (TrainingSession) -> Unit = {},
  onUpdateSession: (TrainingSession) -> Unit = {},
  onDeleteSession: (String) -> Unit = {},
  onUpdateMember: (Member, String, String, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
  onCreateUser: (String, String, String?, UserRole) -> Unit = { _, _, _, _ -> },
  onUpdateUser: (UserProfile, String, String, String?, UserRole, AccountStatus) -> Unit = { _, _, _, _, _, _ -> },
  onDeleteUser: (UserProfile) -> Unit = {},
) {
  val palette = wolfColors()

  if (actor.roleEnum() != UserRole.GENERAL_MANAGER) {
    Column(
      modifier = Modifier.fillMaxSize().padding(20.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      EmptyAcademyState(
        icon = Icons.Filled.Lock,
        title = tr("صلاحية المدير العام فقط", "General Manager Access Only"),
        message = tr(
          "قسم ضبط التطبيق متاح حصرياً للمدير العام لحماية هوية الأكاديمية.",
          "App Customization is strictly restricted to the General Manager.",
        ),
      )
      Spacer(Modifier.height(14.dp))
      OutlinedButton(onClick = onBack, modifier = Modifier.testTag("custom_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text(tr("رجوع", "Back"))
      }
    }
    return
  }

  var topTab by remember { mutableIntStateOf(0) }

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(
      color = palette.secondarySurface,
      border = BorderStroke(1.dp, palette.border),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("custom_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.accentBright)
        }
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = tr("ضبط التطبيق - App Customization", "App Customization"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.accentBright,
          )
          Text(
            text = tr("تحكم يدوي شامل في الهوية والمظهر والمحتوى", "Manual Branding, Theme & Content Control"),
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondaryText,
          )
        }
        StatusBadge("GM", BadgeTone.GOLD)
      }
    }

    TabRow(
      selectedTabIndex = topTab,
      containerColor = palette.secondarySurface,
      contentColor = palette.accentBright,
    ) {
      Tab(selected = topTab == 0, onClick = { topTab = 0 }, text = { Text(tr("الهوية والمظهر", "Branding")) }, modifier = Modifier.testTag("custom_tab_branding"))
      Tab(selected = topTab == 1, onClick = { topTab = 1 }, text = { Text(tr("المحتوى", "Content")) }, modifier = Modifier.testTag("custom_tab_content"))
      Tab(selected = topTab == 2, onClick = { topTab = 2 }, text = { Text(tr("السجل", "History")) }, modifier = Modifier.testTag("custom_tab_history"))
    }

    when (topTab) {
      0 ->
        IdentityAndBrandingPane(
          settings = settings,
          onSaveSettings = onSaveSettings,
          onRestoreDefault = onRestoreDefault,
        )
      1 ->
        ManualContentManagementPane(
          actor = actor,
          settings = settings,
          categories = categories,
          belts = belts,
          groups = groups,
          sessions = sessions,
          members = members,
          users = users,
          onSaveSettings = onSaveSettings,
          onCreateCategory = onCreateCategory,
          onUpdateCategory = onUpdateCategory,
          onDeleteCategory = onDeleteCategory,
          onCreateBelt = onCreateBelt,
          onUpdateBelt = onUpdateBelt,
          onSwapBeltOrder = onSwapBeltOrder,
          onDeleteBelt = onDeleteBelt,
          onCreateGroup = onCreateGroup,
          onUpdateGroup = onUpdateGroup,
          onDeleteGroup = onDeleteGroup,
          onCreateSession = onCreateSession,
          onUpdateSession = onUpdateSession,
          onDeleteSession = onDeleteSession,
          onUpdateMember = onUpdateMember,
          onCreateUser = onCreateUser,
          onUpdateUser = onUpdateUser,
          onDeleteUser = onDeleteUser,
        )
      2 -> BrandingHistoryPane(brandingHistory)
    }
  }
}

private enum class ColorTarget { MAIN, SECONDARY, ACCENT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdentityAndBrandingPane(
  settings: AcademySettings,
  onSaveSettings: (AcademySettings) -> Unit,
  onRestoreDefault: () -> Unit,
) {
  val context = LocalContext.current
  val palette = wolfColors()

  var nameAr by remember(settings) { mutableStateOf(settings.academyNameAr) }
  var nameEn by remember(settings) { mutableStateOf(settings.academyNameEn) }
  var mainHex by remember(settings) { mutableStateOf(settings.mainColorHex) }
  var secondaryHex by remember(settings) { mutableStateOf(settings.secondaryColorHex) }
  var accentHex by remember(settings) { mutableStateOf(settings.accentColorHex) }
  var themeMode by remember(settings) { mutableStateOf(settings.themeMode) }
  var splashTitle by remember(settings) { mutableStateOf(settings.splashTitle) }
  var splashSubtitle by remember(settings) { mutableStateOf(settings.splashSubtitle) }
  var welcomeAr by remember(settings) { mutableStateOf(settings.welcomeMessageAr) }
  var welcomeEn by remember(settings) { mutableStateOf(settings.welcomeMessageEn) }
  var logoBase64 by remember(settings) { mutableStateOf(settings.logoBase64) }
  var splashBgBase64 by remember(settings) { mutableStateOf(settings.splashBgBase64) }

  var errorMessage by remember { mutableStateOf<String?>(null) }
  var activeColorPicker by remember { mutableStateOf<ColorTarget?>(null) }
  var showPreviewModal by remember { mutableStateOf(false) }
  var showRestoreConfirm by remember { mutableStateOf(false) }

  val logoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        ImageBrandingHelper.processPickedImageToBase64(context, uri, 280, 210_000)
          .onSuccess {
            logoBase64 = it
            errorMessage = null
          }
          .onFailure { errorMessage = it.localizedMessage }
      }
    }

  val splashPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        ImageBrandingHelper.processPickedImageToBase64(context, uri, 640, 270_000)
          .onSuccess {
            splashBgBase64 = it
            errorMessage = null
          }
          .onFailure { errorMessage = it.localizedMessage }
      }
    }

  fun buildDraft(): AcademySettings =
    settings.copy(
      academyNameAr = nameAr.trim().ifBlank { AcademySettings.DEFAULT_NAME_AR },
      academyNameEn = nameEn.trim().ifBlank { AcademySettings.DEFAULT_NAME_EN },
      mainColorHex = mainHex.trim().uppercase(),
      secondaryColorHex = secondaryHex.trim().uppercase(),
      accentColorHex = accentHex.trim().uppercase(),
      themeMode = themeMode,
      splashTitle = splashTitle.trim().ifBlank { AcademySettings.DEFAULT_SPLASH_TITLE },
      splashSubtitle = splashSubtitle.trim().ifBlank { AcademySettings.DEFAULT_SPLASH_SUBTITLE },
      welcomeMessageAr = welcomeAr.trim().ifBlank { AcademySettings.DEFAULT_WELCOME_AR },
      welcomeMessageEn = welcomeEn.trim().ifBlank { AcademySettings.DEFAULT_WELCOME_EN },
      logoBase64 = logoBase64?.takeIf { it.isNotBlank() },
      splashBgBase64 = splashBgBase64?.takeIf { it.isNotBlank() },
    )

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Names & Welcome Text
    item {
      SectionHeader(title = tr("أسماء الأكاديمية ورسالة الترحيب", "Academy Identity & Welcome"), icon = Icons.Filled.Brush)
      WolfCard(highlighted = true) {
        OutlinedTextField(
          value = nameAr,
          onValueChange = { nameAr = it },
          label = { Text(tr("اسم الأكاديمية بالعربية *", "Academy Name (Arabic) *")) },
          modifier = Modifier.fillMaxWidth().testTag("custom_name_ar_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = nameEn,
          onValueChange = { nameEn = it },
          label = { Text(tr("اسم الأكاديمية بالإنجليزية *", "Academy Name (English) *")) },
          modifier = Modifier.fillMaxWidth().testTag("custom_name_en_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = welcomeAr,
          onValueChange = { welcomeAr = it },
          label = { Text(tr("رسالة الترحيب الرئيسية (عربي)", "Home Welcome Message (Arabic)")) },
          modifier = Modifier.fillMaxWidth().testTag("custom_welcome_ar_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = welcomeEn,
          onValueChange = { welcomeEn = it },
          label = { Text(tr("رسالة الترحيب الرئيسية (إنجليزي)", "Home Welcome Message (English)")) },
          modifier = Modifier.fillMaxWidth().testTag("custom_welcome_en_input"),
        )
      }
    }

    // 2. Academy Logo & Splash Assets
    item {
      SectionHeader(title = tr("الشعار وشاشة البداية (Splash)", "Academy Logo & Splash Screen"), icon = Icons.Filled.Image)
      WolfCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          AcademyLogoImage(
            logoBase64 = logoBase64,
            contentDescription = "Academy Logo Preview",
            modifier = Modifier.size(64.dp).clip(CircleShape).border(1.5.dp, palette.accent, CircleShape),
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(tr("شعار الأكاديمية", "Academy Logo"), style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text(
              if (logoBase64.isNullOrBlank()) tr("الشعار الافتراضي للأكاديمية", "Using default Wolf crest")
              else tr("شعار مخصص جاهز للحفظ", "Custom logo uploaded"),
              style = MaterialTheme.typography.labelSmall,
              color = palette.secondaryText,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.testTag("custom_logo_upload_btn"),
              ) {
                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (logoBase64.isNullOrBlank()) tr("رفع", "Upload") else tr("تغيير", "Replace"))
              }
              if (!logoBase64.isNullOrBlank()) {
                OutlinedButton(
                  onClick = { logoBase64 = null },
                  modifier = Modifier.testTag("custom_logo_remove_btn"),
                ) {
                  Icon(Icons.Filled.Delete, contentDescription = null, tint = Color(0xFFE5484D), modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(tr("حذف", "Remove"), color = Color(0xFFE5484D))
                }
              }
            }
          }
        }

        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          AcademySplashBackgroundImage(
            splashBgBase64 = splashBgBase64,
            contentDescription = "Splash Background Preview",
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, palette.border, RoundedCornerShape(12.dp)),
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(tr("خلفية شاشة البداية", "Splash Background Image"), style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = { splashPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.testTag("custom_splash_upload_btn"),
              ) {
                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (splashBgBase64.isNullOrBlank()) tr("رفع", "Upload") else tr("تغيير", "Replace"))
              }
              if (!splashBgBase64.isNullOrBlank()) {
                OutlinedButton(
                  onClick = { splashBgBase64 = null },
                  modifier = Modifier.testTag("custom_splash_remove_btn"),
                ) {
                  Text(tr("حذف", "Remove"), color = Color(0xFFE5484D))
                }
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = splashTitle,
          onValueChange = { splashTitle = it },
          label = { Text(tr("عنوان شاشة البداية", "Splash Title")) },
          modifier = Modifier.fillMaxWidth().testTag("custom_splash_title_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = splashSubtitle,
          onValueChange = { splashSubtitle = it },
          label = { Text(tr("العنوان الفرعي لشاشة البداية", "Splash Subtitle")) },
          modifier = Modifier.fillMaxWidth().testTag("custom_splash_subtitle_input"),
        )
      }
    }

    // 3. Colors & Theme Mode
    item {
      SectionHeader(title = tr("الألوان والثيم العام", "Colors & Global Theme"), icon = Icons.Filled.Palette)
      WolfCard {
        ColorPickerRow(
          label = tr("اللون الرئيسي (Main)", "Main Color"),
          hex = mainHex,
          onClick = { activeColorPicker = ColorTarget.MAIN },
          tag = "custom_main_color_btn",
        )
        Spacer(Modifier.height(8.dp))
        ColorPickerRow(
          label = tr("اللون الثانوي (Secondary)", "Secondary Color"),
          hex = secondaryHex,
          onClick = { activeColorPicker = ColorTarget.SECONDARY },
          tag = "custom_secondary_color_btn",
        )
        Spacer(Modifier.height(8.dp))
        ColorPickerRow(
          label = tr("اللون الذهبي / البارز (Accent)", "Gold / Accent Color"),
          hex = accentHex,
          onClick = { activeColorPicker = ColorTarget.ACCENT },
          tag = "custom_accent_color_btn",
        )
      }
    }

    item {
      WolfCard {
        Text(tr("ثيم التطبيق", "Application Theme"), style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          AppThemeMode.entries.forEach { mode ->
            FilterChip(
              selected = themeMode == mode.name,
              onClick = { themeMode = mode.name },
              label = { Text(tr(mode.arLabel, mode.enLabel)) },
              modifier = Modifier.testTag("custom_theme_${mode.name}"),
            )
          }
        }
      }
    }

    if (!errorMessage.isNullOrBlank()) {
      item {
        Text(errorMessage!!, color = Color(0xFFE5484D), style = MaterialTheme.typography.bodyMedium)
      }
    }

    // 4. Preview, Save, Restore Default Buttons
    item {
      WolfCard(highlighted = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { showPreviewModal = true },
            modifier = Modifier.weight(1f).testTag("custom_preview_button"),
          ) {
            Icon(Icons.Filled.Preview, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("معاينة", "Preview"), color = palette.accentBright)
          }
          Button(
            onClick = {
              val draft = buildDraft()
              if (!isValidHexColor(draft.mainColorHex) ||
                !isValidHexColor(draft.secondaryColorHex) ||
                !isValidHexColor(draft.accentColorHex)
              ) {
                errorMessage = "All color hex codes must use #RRGGBB format."
              } else {
                errorMessage = null
                onSaveSettings(draft)
              }
            },
            modifier = Modifier.weight(1f).testTag("custom_save_button"),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("حفظ", "Save"), fontWeight = FontWeight.Bold)
          }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
          onClick = { showRestoreConfirm = true },
          modifier = Modifier.fillMaxWidth().testTag("custom_restore_default_button"),
          border = BorderStroke(1.dp, Color(0xFFE5484D).copy(alpha = 0.6f)),
        ) {
          Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = Color(0xFFE5484D))
          Spacer(Modifier.width(6.dp))
          Text(tr("استرجاع الافتراضي", "Restore Default"), color = Color(0xFFE5484D), fontWeight = FontWeight.Bold)
        }
      }
    }

    item { Spacer(Modifier.height(20.dp)) }
  }

  activeColorPicker?.let { target ->
    val initial =
      when (target) {
        ColorTarget.MAIN -> mainHex
        ColorTarget.SECONDARY -> secondaryHex
        ColorTarget.ACCENT -> accentHex
      }
    ColorPickerDialog(
      title =
        when (target) {
          ColorTarget.MAIN -> tr("اختر اللون الرئيسي", "Pick Main Color")
          ColorTarget.SECONDARY -> tr("اختر اللون الثانوي", "Pick Secondary Color")
          ColorTarget.ACCENT -> tr("اختر اللون البارز / الذهبي", "Pick Accent Color")
        },
      initialHex = initial,
      onDismiss = { activeColorPicker = null },
      onConfirm = { chosen ->
        when (target) {
          ColorTarget.MAIN -> mainHex = chosen
          ColorTarget.SECONDARY -> secondaryHex = chosen
          ColorTarget.ACCENT -> accentHex = chosen
        }
        activeColorPicker = null
      },
    )
  }

  if (showPreviewModal) {
    BrandingLivePreviewDialog(
      draft = buildDraft(),
      onClose = { showPreviewModal = false },
      onApplySave = {
        showPreviewModal = false
        onSaveSettings(buildDraft())
      },
    )
  }

  if (showRestoreConfirm) {
    AlertDialog(
      onDismissRequest = { showRestoreConfirm = false },
      title = { Text(tr("تأكيد استرجاع الهوية الافتراضية", "Confirm Restore Default")) },
      text = {
        Text(
          tr(
            "سيتم استرجاع ألوان الأسود والكحلي الداكن والذهبي والشعار الافتراضي دون المساس ببيانات الرياضيين أو المدفوعات أو الجداول.",
            "This restores Black, Dark Navy, Gold, and the original academy logo & text without deleting athletes, payments, or schedules.",
          )
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showRestoreConfirm = false
            onRestoreDefault()
          },
          modifier = Modifier.testTag("custom_confirm_restore_button"),
        ) {
          Text(tr("تأكيد الاسترجاع", "Restore Default"))
        }
      },
      dismissButton = {
        TextButton(onClick = { showRestoreConfirm = false }) { Text(tr("إلغاء", "Cancel")) }
      },
    )
  }
}

@Composable
private fun ColorPickerRow(
  label: String,
  hex: String,
  onClick: () -> Unit,
  tag: String,
) {
  val palette = wolfColors()
  val color = parseHexColor(hex, palette.accent)
  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag(tag),
    shape = RoundedCornerShape(12.dp),
    color = palette.cardElevated,
    border = BorderStroke(1.dp, palette.border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
        Text(hex.uppercase(), style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
      }
      Box(
        modifier = Modifier.size(30.dp).clip(CircleShape).background(color).border(1.5.dp, palette.primaryText, CircleShape)
      )
    }
  }
}

@Composable
private fun ColorPickerDialog(
  title: String,
  initialHex: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  val initialColor = parseHexColor(initialHex, Color(0xFFD4AF37))
  var r by remember { mutableFloatStateOf((initialColor.red * 255f)) }
  var g by remember { mutableFloatStateOf((initialColor.green * 255f)) }
  var b by remember { mutableFloatStateOf((initialColor.blue * 255f)) }
  var hexText by remember { mutableStateOf(formatHexColor(initialColor)) }

  val presets =
    listOf(
      "#060911",
      "#0B1324",
      "#D4AF37",
      "#DC2626",
      "#2EC486",
      "#4C9AFF",
      "#F5A623",
      "#1E293B",
      "#F4F6FA",
      "#7C3AED",
    )

  fun updateFromSliders(nr: Float, ng: Float, nb: Float) {
    r = nr
    g = ng
    b = nb
    hexText = String.format("#%02X%02X%02X", nr.roundToInt().coerceIn(0, 255), ng.roundToInt().coerceIn(0, 255), nb.roundToInt().coerceIn(0, 255))
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(42.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(parseHexColor(hexText, initialColor))
              .border(1.dp, Color.Gray, RoundedCornerShape(10.dp))
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          presets.take(5).forEach { p ->
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(parseHexColor(p, Color.Gray))
                  .border(1.5.dp, if (hexText.equals(p, true)) Color.White else Color.Gray, CircleShape)
                  .clickable {
                    val c = parseHexColor(p, initialColor)
                    r = c.red * 255f
                    g = c.green * 255f
                    b = c.blue * 255f
                    hexText = p
                  }
                  .testTag("color_swatch_$p")
            )
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          presets.drop(5).forEach { p ->
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(parseHexColor(p, Color.Gray))
                  .border(1.5.dp, if (hexText.equals(p, true)) Color.White else Color.Gray, CircleShape)
                  .clickable {
                    val c = parseHexColor(p, initialColor)
                    r = c.red * 255f
                    g = c.green * 255f
                    b = c.blue * 255f
                    hexText = p
                  }
                  .testTag("color_swatch_$p")
            )
          }
        }
        OutlinedTextField(
          value = hexText,
          onValueChange = { next ->
            hexText = next
            if (isValidHexColor(next)) {
              val c = parseHexColor(next, initialColor)
              r = c.red * 255f
              g = c.green * 255f
              b = c.blue * 255f
            }
          },
          label = { Text("Hex (#RRGGBB)") },
          modifier = Modifier.fillMaxWidth().testTag("color_picker_hex_input"),
        )
        Text("R: ${r.roundToInt()}  G: ${g.roundToInt()}  B: ${b.roundToInt()}", style = MaterialTheme.typography.labelSmall)
        Slider(value = r, onValueChange = { updateFromSliders(it, g, b) }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = Color.Red))
        Slider(value = g, onValueChange = { updateFromSliders(r, it, b) }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = Color.Green))
        Slider(value = b, onValueChange = { updateFromSliders(r, g, it) }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = Color.Blue))
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (isValidHexColor(hexText)) onConfirm(hexText.trim().uppercase())
        },
        modifier = Modifier.testTag("color_picker_apply_button"),
      ) {
        Text(tr("تطبيق", "Apply"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(tr("إلغاء", "Cancel")) }
    },
  )
}

@Composable
private fun BrandingLivePreviewDialog(
  draft: AcademySettings,
  onClose: () -> Unit,
  onApplySave: () -> Unit,
) {
  val lang = LocalAppLanguage.current
  Dialog(onDismissRequest = onClose) {
    BlackWolfTheme(brandingSettings = draft) {
      val previewPalette = wolfColors()
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = previewPalette.mainBg,
        border = BorderStroke(1.5.dp, previewPalette.accent),
        modifier = Modifier.fillMaxWidth().testTag("custom_preview_dialog"),
      ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            StatusBadge(tr("معاينة مباشرة (غير منشورة)", "Live Draft Preview"), BadgeTone.GOLD)
            Text(draft.themeMode, style = MaterialTheme.typography.labelSmall, color = previewPalette.secondaryText)
          }
          Spacer(Modifier.height(10.dp))

          // Mini Splash Preview
          Box(
            modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(16.dp))
          ) {
            AcademySplashBackgroundImage(
              splashBgBase64 = draft.splashBgBase64,
              contentDescription = "Splash Preview",
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(Brush.verticalGradient(listOf(previewPalette.mainBg.copy(alpha = 0.45f), previewPalette.mainBg.copy(alpha = 0.88f))))
                  .padding(12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AcademyLogoImage(
                  logoBase64 = draft.logoBase64,
                  contentDescription = "Draft Logo",
                  modifier = Modifier.size(44.dp).clip(CircleShape).border(1.5.dp, previewPalette.accent, CircleShape),
                )
                Spacer(Modifier.height(4.dp))
                Text(draft.splashTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = previewPalette.accentBright)
                Text(draft.splashSubtitle, style = MaterialTheme.typography.labelSmall, color = previewPalette.primaryText, maxLines = 1)
              }
            }
          }

          Spacer(Modifier.height(10.dp))
          // Mock Top Header & Card
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = previewPalette.cardSurface,
            border = BorderStroke(1.dp, previewPalette.border),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = if (lang == AppLanguage.AR) draft.academyNameAr else draft.academyNameEn,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = previewPalette.accentBright,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = if (lang == AppLanguage.AR) draft.welcomeMessageAr else draft.welcomeMessageEn,
                style = MaterialTheme.typography.bodyMedium,
                color = previewPalette.primaryText,
              )
              Spacer(Modifier.height(10.dp))
              Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = previewPalette.accent, contentColor = previewPalette.onAccent),
              ) {
                Text(tr("زر نموذجي بالثيم الجديد", "Sample Primary Button"), fontWeight = FontWeight.Bold)
              }
            }
          }

          Spacer(Modifier.height(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f).testTag("custom_preview_close_btn")) {
              Text(tr("إغلاق المعاينة", "Close Preview"))
            }
            Button(
              onClick = onApplySave,
              modifier = Modifier.weight(1f).testTag("custom_preview_save_btn"),
              colors = ButtonDefaults.buttonColors(containerColor = previewPalette.accent, contentColor = previewPalette.onAccent),
            ) {
              Text(tr("حفظ الآن", "Save Now"), fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BrandingHistoryPane(history: List<BrandingHistoryRecord>) {
  val palette = wolfColors()
  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SectionHeader(
        title = tr("سجل تعديلات الهوية والمظهر", "Branding Change History"),
        icon = Icons.Filled.History,
      )
    }
    if (history.isEmpty()) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.History,
          title = tr("لا توجد تعديلات سابقة", "No Branding Changes Yet"),
          message = tr("سيتم توثيق جميع تعديلات الألوان والشعار والثيم هنا.", "All saved branding updates and restores appear here."),
        )
      }
    } else {
      items(history, key = { it.id }) { h ->
        WolfCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${h.academyNameEn}", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text("${h.actorName} • ${h.themeMode}", style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
              Text(h.summary, style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
            }
            StatusBadge(h.actionType, if (h.actionType == "RESTORE_DEFAULT") BadgeTone.WARNING else BadgeTone.SUCCESS)
          }
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(h.mainColorHex, h.secondaryColorHex, h.accentColorHex).forEach { hex ->
              Box(
                Modifier.size(18.dp)
                  .clip(CircleShape)
                  .background(parseHexColor(hex, palette.accent))
                  .border(1.dp, palette.border, CircleShape)
              )
              Text(hex, style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}
