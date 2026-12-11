package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AcademyLogoImage
import com.example.core.AcademyQrCodeView
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.core.trStatic
import com.example.core.wolfBranding
import com.example.core.wolfColors
import com.example.model.BeltLevelItem
import com.example.model.Discipline
import com.example.model.Member
import com.example.model.MembershipStatus
import com.example.model.NfcCardStatus
import com.example.model.TrainingCategoryItem
import com.example.model.UiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyAcademyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.WolfCard
import com.example.ui.theme.WolfBlack
import com.example.ui.theme.WolfCrimson
import com.example.ui.theme.WolfEmerald
import com.example.viewmodel.AcademyViewModel

@Composable
fun MembershipAndCardScreen(viewModel: AcademyViewModel) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val membersState by viewModel.membersState.collectAsStateWithLifecycle()
  val categoriesState by viewModel.trainingCategoriesState.collectAsStateWithLifecycle()
  val beltsState by viewModel.beltLevelsState.collectAsStateWithLifecycle()

  val actor = (profileState as? UiState.Success)?.data ?: viewModel.currentActor()
  val role = actor.roleEnum()
  val members = (membersState as? UiState.Success)?.data ?: emptyList()
  val dynamicCategories =
    ((categoriesState as? UiState.Success)?.data ?: emptyList()).filter { it.status == "ACTIVE" }
  val dynamicBelts =
    ((beltsState as? UiState.Success)?.data ?: emptyList()).sortedBy { it.sortOrder }

  var selectedSubTab by remember { mutableIntStateOf(0) }
  var inspectedMemberId by remember { mutableStateOf<String?>(null) }
  val activeCardMember = members.firstOrNull { it.id == inspectedMemberId } ?: members.firstOrNull()

  Column(modifier = Modifier.fillMaxSize()) {
    TabRow(
      selectedTabIndex = selectedSubTab,
      containerColor = palette.secondarySurface,
      contentColor = palette.accentBright,
    ) {
      Tab(
        selected = selectedSubTab == 0,
        onClick = { selectedSubTab = 0 },
        text = { Text(tr("البطاقة الرقمية", "Digital Card")) },
      )
      Tab(
        selected = selectedSubTab == 1,
        onClick = { selectedSubTab = 1 },
        text = { Text(tr("تسجيل رياضي", "Registration")) },
      )
      Tab(
        selected = selectedSubTab == 2,
        onClick = { selectedSubTab = 2 },
        text = { Text(if (role.isStaff) tr("الأعضاء و NFC", "Members & NFC") else tr("حالة الملف", "My Records")) },
      )
    }

    when (selectedSubTab) {
      0 ->
        DigitalCardTab(
          member = activeCardMember,
          members = members,
          onSelectMember = { inspectedMemberId = it.id },
          onGoRegister = { selectedSubTab = 1 },
        )
      1 ->
        AthleteRegistrationTab(
          defaultEmail = actor.email,
          dynamicCategories = dynamicCategories,
          dynamicBelts = dynamicBelts,
          onSubmit = { form ->
            viewModel.submitRegistration(
              fullName = form.fullName,
              dateOfBirth = form.dob,
              address = form.address,
              phone = form.phone,
              email = form.email,
              emergencyContact = form.emergency,
              guardianName = form.guardianName,
              guardianPhone = form.guardianPhone,
              medicalCertificateRef = form.medicalRef,
              experienceYears = form.expYears.toLongOrNull() ?: 0L,
              martialArtsExperience = form.experienceText,
              beltLevel = form.belt,
              trainingCategory = form.category,
              groupId = form.groupId,
              photoUri = form.photoUri,
              successMsg = trStatic(
                lang,
                "تم إرسال طلب التسجيل وحفظه بنجاح",
                "Athlete registration submitted and saved",
              ),
            )
            selectedSubTab = 2
          },
        )
      2 ->
        MembersAndNfcManagementTab(
          members = members,
          isAdmin = role.isAdminLevel,
          onSelectForCard = {
            inspectedMemberId = it.id
            selectedSubTab = 0
          },
          onUpdateMembership = { m, st ->
            viewModel.updateMembershipStatus(
              m,
              st,
              trStatic(lang, "تم تحديث حالة العضوية", "Membership status updated"),
            )
          },
          onManageNfc = { m, uid, st, type, notes ->
            viewModel.manageNfcCard(
              m,
              uid,
              st,
              type,
              notes,
              trStatic(lang, "تم تحديث بطاقة NFC الذكية", "NFC smart card updated"),
            )
          },
        )
    }
  }
}

@Composable
private fun DigitalCardTab(
  member: Member?,
  members: List<Member>,
  onSelectMember: (Member) -> Unit,
  onGoRegister: () -> Unit,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  val branding = wolfBranding()
  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (member == null) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.Badge,
          title = tr("لا توجد بطاقة عضوية بعد", "No Digital Membership Card Yet"),
          message = tr("قم بتسجيل رياضي لإنشاء رقم عضوية وبطاقة رقمية ذكية.", "Complete athlete registration to generate an official digital membership card."),
        )
        Spacer(Modifier.height(12.dp))
        Button(
          onClick = onGoRegister,
          modifier = Modifier.fillMaxWidth().height(50.dp),
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        ) {
          Text(tr("بدء التسجيل الآن", "Register Athlete Now"), fontWeight = FontWeight.Bold)
        }
      }
      return@LazyColumn
    }

    if (members.size > 1) {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          members.take(5).forEach { m ->
            FilterChip(
              selected = m.id == member.id,
              onClick = { onSelectMember(m) },
              label = { Text(m.fullName.substringBefore(" ")) },
            )
          }
        }
      }
    }

    // Official Smart Digital Membership Card (PII-free QR payload: only opaque member ref + number)
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
              Brush.linearGradient(
                listOf(palette.cardElevated, palette.secondarySurface, palette.mainBg)
              )
            )
            .border(1.8.dp, palette.accentBright, RoundedCornerShape(24.dp))
            .padding(20.dp)
      ) {
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              AcademyLogoImage(
                logoBase64 = branding.logoBase64,
                contentDescription = branding.academyNameEn,
                modifier = Modifier.size(44.dp).clip(CircleShape).border(1.dp, palette.accent, CircleShape),
                contentScale = ContentScale.Crop,
              )
              Spacer(Modifier.width(10.dp))
              Column {
                Text(
                  text = if (lang == AppLanguage.AR) branding.academyNameAr else branding.academyNameEn.uppercase(),
                  style = MaterialTheme.typography.labelLarge,
                  color = palette.accentBright,
                )
                Text(tr("بطاقة العضوية الذكية", "OFFICIAL SMART PASS"), style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
              }
            }
            Spacer(Modifier.width(8.dp))
            val st = member.statusEnum()
            StatusBadge(
              text = if (lang == AppLanguage.AR) st.arLabel else st.enLabel,
              tone = if (st == MembershipStatus.ACTIVE) BadgeTone.SUCCESS else BadgeTone.WARNING,
            )
          }

          Spacer(Modifier.height(18.dp))

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (!member.photoUri.isNullOrBlank()) {
              AsyncImage(
                model = member.photoUri,
                contentDescription = member.fullName,
                modifier = Modifier.size(74.dp).clip(RoundedCornerShape(16.dp)).border(1.5.dp, palette.accent, RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
              )
            } else {
              Image(
                painter = painterResource(id = R.drawable.ic_wolf_foreground_1796964214192),
                contentDescription = member.fullName,
                modifier = Modifier.size(74.dp).clip(RoundedCornerShape(16.dp)).border(1.5.dp, palette.accent, RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
              )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(member.fullName, style = MaterialTheme.typography.titleLarge, color = palette.primaryText)
              Text(member.membershipNumber, style = MaterialTheme.typography.titleMedium, color = palette.accentBright, fontWeight = FontWeight.Bold)
              Text("${member.trainingCategory} • ${member.beltLevel}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
            }
          }

          Spacer(Modifier.height(18.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
              Text(tr("تاريخ الصلاحية", "Valid Until") + ": ${member.expirationDate}", style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
              Text(tr("بطاقة NFC", "NFC Card") + ": ${member.nfcCardUid ?: tr("غير مرتبطة", "Unlinked")}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
              StatusBadge(
                text = "NFC: ${member.nfcStatusEnum().let { if (lang == AppLanguage.AR) it.arLabel else it.enLabel }}",
                tone = if (member.nfcCardStatus == NfcCardStatus.ACTIVE.name) BadgeTone.SUCCESS else BadgeTone.NEUTRAL,
              )
            }
            Spacer(Modifier.width(12.dp))
            // Public QR only carries opaque verification reference (NO private PII!)
            AcademyQrCodeView(
              payload = "BWA-CARD|${member.membershipNumber}|${member.id.take(10)}",
              modifier = Modifier.size(104.dp),
            )
          }
        }
      }
    }

    item {
      WolfCard {
        Text(tr("حماية الخصوصية على البطاقة", "Smart Card Privacy Safeguard"), style = MaterialTheme.typography.titleMedium, color = palette.accentBright)
        Spacer(Modifier.height(4.dp))
        Text(
          tr(
            "رمز QR ومعرف NFC يحملان رقماً مرجعياً مشفراً فقط، ولا يكشفان أي معطيات شخصية (الهاتف، العنوان أو الملف الطبي) عند القراءة.",
            "Public QR and NFC identifiers carry opaque reference IDs only—never exposing phone numbers, addresses, or medical records.",
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = palette.secondaryText,
        )
      }
    }
  }
}

private data class RegistrationFormData(
  val fullName: String,
  val dob: String,
  val address: String,
  val phone: String,
  val email: String,
  val emergency: String,
  val guardianName: String?,
  val guardianPhone: String?,
  val medicalRef: String?,
  val expYears: String,
  val experienceText: String,
  val belt: String,
  val category: String,
  val groupId: String,
  val photoUri: String?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AthleteRegistrationTab(
  defaultEmail: String,
  dynamicCategories: List<TrainingCategoryItem>,
  dynamicBelts: List<BeltLevelItem>,
  onSubmit: (RegistrationFormData) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()

  val categoryOptions =
    remember(dynamicCategories) {
      if (dynamicCategories.isNotEmpty()) {
        dynamicCategories.map { it.nameEn to it.nameAr }
      } else {
        Discipline.entries.map { it.enLabel to it.arLabel }
      }
    }

  val defaultBelts =
    remember {
      listOf(
        "White / أبيض",
        "Yellow / أصفر",
        "Orange / برتقالي",
        "Green / أخضر",
        "Blue / أزرق",
        "Brown / بني",
        "Black 1st Dan / أسود",
      )
    }
  val beltOptions =
    remember(dynamicBelts) {
      if (dynamicBelts.isNotEmpty()) {
        dynamicBelts.map { "${it.nameEn} / ${it.nameAr}" }
      } else {
        defaultBelts
      }
    }

  var fullName by remember { mutableStateOf("") }
  var dob by remember { mutableStateOf("2005-05-14") }
  var address by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var email by remember { mutableStateOf(defaultEmail) }
  var emergency by remember { mutableStateOf("") }
  var guardianName by remember { mutableStateOf("") }
  var guardianPhone by remember { mutableStateOf("") }
  var medicalRef by remember { mutableStateOf("MED-CERT-2026") }
  var expYears by remember { mutableStateOf("1") }
  var experienceText by remember { mutableStateOf("Wushu Sanda basics") }
  var belt by remember(beltOptions) { mutableStateOf(beltOptions.firstOrNull() ?: "White / أبيض") }
  var selectedCategoryEn by remember(categoryOptions) {
    mutableStateOf(categoryOptions.firstOrNull()?.first ?: Discipline.WUSHU_SANDA.enLabel)
  }
  var selectedPhotoUri by remember { mutableStateOf<String?>(null) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) selectedPhotoUri = uri.toString()
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = tr("تسجيل منخرط جديد", "New Athlete Registration"),
        subtitle = tr("املأ جميع الحقول لإصدار ملف العضوية", "Complete all required fields for administrative review"),
        icon = Icons.Filled.PersonAdd,
      )
    }

    item {
      WolfCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (!selectedPhotoUri.isNullOrBlank()) {
            AsyncImage(
              model = selectedPhotoUri,
              contentDescription = "Selected Athlete Photo",
              modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
              contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
          }
          OutlinedButton(
            onClick = {
              photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.testTag("pick_athlete_photo_button"),
          ) {
            Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = palette.accentBright)
            Spacer(Modifier.width(8.dp))
            Text(tr("اختيار صورة الرياضي", "Select Athlete Photo"), color = palette.accentBright)
          }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(fullName, { fullName = it }, label = { Text(tr("الاسم الكامل *", "Full Name *")) }, modifier = Modifier.fillMaxWidth().testTag("reg_full_name"))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(dob, { dob = it }, label = { Text(tr("تاريخ الازدياد (YYYY-MM-DD) *", "Date of Birth *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(phone, { phone = it }, label = { Text(tr("رقم الهاتف *", "Phone Number *")) }, modifier = Modifier.fillMaxWidth().testTag("reg_phone"))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(email, { email = it }, label = { Text(tr("البريد الإلكتروني *", "Email *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(address, { address = it }, label = { Text(tr("العنوان الكامل *", "Address *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(emergency, { emergency = it }, label = { Text(tr("جهة الاتصال للطوارئ *", "Emergency Contact *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(guardianName, { guardianName = it }, label = { Text(tr("اسم ولي الأمر (للقاصرين)", "Parent / Guardian Name")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(guardianPhone, { guardianPhone = it }, label = { Text(tr("هاتف ولي الأمر", "Guardian Phone")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(medicalRef, { medicalRef = it }, label = { Text(tr("مرجع الشهادة الطبية", "Medical Certificate Ref")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(expYears, { expYears = it.filter(Char::isDigit) }, label = { Text(tr("سنوات الخبرة", "Years")) }, modifier = Modifier.weight(0.35f))
          OutlinedTextField(experienceText, { experienceText = it }, label = { Text(tr("الخبرة القتالية", "Experience")) }, modifier = Modifier.weight(0.65f))
        }

        Spacer(Modifier.height(12.dp))
        Text(tr("التخصص القتالي", "Training Category"), style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          categoryOptions.forEach { (en, ar) ->
            FilterChip(
              selected = selectedCategoryEn == en,
              onClick = { selectedCategoryEn = en },
              label = { Text(if (lang == AppLanguage.AR && ar.isNotBlank()) ar else en) },
            )
          }
        }

        Spacer(Modifier.height(10.dp))
        Text(tr("الحزام / المستوى التقني", "Belt Level"), style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          beltOptions.forEach { b ->
            FilterChip(selected = belt == b, onClick = { belt = b }, label = { Text(b.substringBefore(" /")) })
          }
        }

        if (!validationError.isNullOrBlank()) {
          Spacer(Modifier.height(10.dp))
          Text(validationError!!, color = WolfCrimson, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(16.dp))
        Button(
          onClick = {
            if (fullName.trim().length < 2 || phone.trim().length < 5 || address.trim().length < 2 || emergency.trim().length < 3) {
              validationError = "Please complete Name, Phone, Address, and Emergency Contact."
            } else {
              validationError = null
              onSubmit(
                RegistrationFormData(
                  fullName = fullName,
                  dob = dob,
                  address = address,
                  phone = phone,
                  email = email,
                  emergency = emergency,
                  guardianName = guardianName,
                  guardianPhone = guardianPhone,
                  medicalRef = medicalRef,
                  expYears = expYears,
                  experienceText = experienceText,
                  belt = belt,
                  category = selectedCategoryEn,
                  groupId = "grp_${selectedCategoryEn.lowercase().replace(" ", "_")}",
                  photoUri = selectedPhotoUri,
                )
              )
            }
          },
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_registration_button"),
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        ) {
          Icon(Icons.Filled.HowToReg, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(tr("حفظ وإرسال طلب الانخراط", "Submit Registration"), fontWeight = FontWeight.Bold)
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun MembersAndNfcManagementTab(
  members: List<Member>,
  isAdmin: Boolean,
  onSelectForCard: (Member) -> Unit,
  onUpdateMembership: (Member, MembershipStatus) -> Unit,
  onManageNfc: (Member, String, NfcCardStatus, String, String?) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  var cardUidInput by remember { mutableStateOf("04:A2:7C:9E:1B:44:80") }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = tr("سجل المنخرطين وبطاقات NFC", "Members & NFC Smart Cards"),
        subtitle = tr("الموافقة على الطلبات وإدارة دورة حياة البطاقات", "Approve memberships and issue/suspend/revoke NFC cards"),
        icon = Icons.Filled.CreditCard,
      )
    }

    if (isAdmin) {
      item {
        WolfCard {
          OutlinedTextField(
            value = cardUidInput,
            onValueChange = { cardUidInput = it },
            label = { Text(tr("معرف بطاقة NFC الجديد (UID)", "NFC Smart Card UID (e.g. 04:A2:...)")) },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    if (members.isEmpty()) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.Badge,
          title = tr("لا توجد ملفات أعضاء", "No Member Records"),
          message = tr("استخدم تبويب تسجيل رياضي لإضافة أول منخرط.", "Use the Registration tab to enroll an athlete."),
        )
      }
    } else {
      items(members, key = { it.id }) { m ->
        val st = m.statusEnum()
        WolfCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(m.fullName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text("${m.membershipNumber} • ${m.trainingCategory} • ${m.beltLevel}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
              Text("NFC: ${m.nfcCardUid ?: "-"} (${m.nfcCardStatus})", style = MaterialTheme.typography.labelSmall, color = palette.accentBright)
            }
            StatusBadge(
              text = if (lang == AppLanguage.AR) st.arLabel else st.enLabel,
              tone =
                when (st) {
                  MembershipStatus.ACTIVE -> BadgeTone.SUCCESS
                  MembershipStatus.PENDING -> BadgeTone.WARNING
                  else -> BadgeTone.DANGER
                },
            )
          }

          Spacer(Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onSelectForCard(m) }, modifier = Modifier.weight(1f)) {
              Icon(Icons.Filled.Badge, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(tr("عرض البطاقة", "View Card"), color = palette.accentBright)
            }
            if (isAdmin && m.membershipStatus != MembershipStatus.ACTIVE.name) {
              Button(
                onClick = { onUpdateMembership(m, MembershipStatus.ACTIVE) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = WolfEmerald, contentColor = WolfBlack),
              ) {
                Text(tr("تفعيل", "Activate"))
              }
            }
            if (isAdmin && m.membershipStatus == MembershipStatus.ACTIVE.name) {
              OutlinedButton(
                onClick = { onUpdateMembership(m, MembershipStatus.SUSPENDED) },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, WolfCrimson.copy(alpha = 0.6f)),
              ) {
                Text(tr("تعليق", "Suspend"), color = WolfCrimson)
              }
            }
          }

          if (isAdmin) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { onManageNfc(m, cardUidInput, NfcCardStatus.ACTIVE, "PHYSICAL_NFC", "Issued/Replaced by Admin") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
              ) {
                Icon(Icons.Filled.Nfc, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr("إصدار/استبدال NFC", "Issue/Replace NFC"))
              }
              OutlinedButton(
                onClick = {
                  onManageNfc(
                    m,
                    m.nfcCardUid ?: cardUidInput,
                    NfcCardStatus.REVOKED,
                    "PHYSICAL_NFC",
                    "Revoked by Admin",
                  )
                },
                modifier = Modifier.weight(1f),
              ) {
                Text(tr("إلغاء البطاقة", "Revoke Card"), color = WolfCrimson)
              }
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}
