package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.isValidHexColor
import com.example.core.parseHexColor
import com.example.core.tr
import com.example.model.AcademySettings
import com.example.model.AccountStatus
import com.example.model.BeltLevelItem
import com.example.model.Discipline
import com.example.model.Member
import com.example.model.SessionStatus
import com.example.model.TrainingCategoryItem
import com.example.model.TrainingGroup
import com.example.model.TrainingSession
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.WolfCard
import com.example.core.wolfColors

@Composable
fun ManualContentManagementPane(
  actor: UserProfile,
  settings: AcademySettings,
  categories: List<TrainingCategoryItem>,
  belts: List<BeltLevelItem>,
  groups: List<TrainingGroup>,
  sessions: List<TrainingSession>,
  members: List<Member>,
  users: List<UserProfile>,
  onSaveSettings: (AcademySettings) -> Unit,
  onCreateCategory: (String, String, String?, Double) -> Unit,
  onUpdateCategory: (TrainingCategoryItem, String, String, String?, Double, String) -> Unit,
  onDeleteCategory: (String) -> Unit,
  onCreateBelt: (String, String, String, Long) -> Unit,
  onUpdateBelt: (BeltLevelItem, String, String, String, Long) -> Unit,
  onSwapBeltOrder: (BeltLevelItem, BeltLevelItem) -> Unit,
  onDeleteBelt: (String) -> Unit,
  onCreateGroup: (TrainingGroup) -> Unit,
  onUpdateGroup: (TrainingGroup) -> Unit,
  onDeleteGroup: (String) -> Unit,
  onCreateSession: (TrainingSession) -> Unit,
  onUpdateSession: (TrainingSession) -> Unit,
  onDeleteSession: (String) -> Unit,
  onUpdateMember: (Member, String, String, String, String, String, String, String, String) -> Unit,
  onCreateUser: (String, String, String?, UserRole) -> Unit,
  onUpdateUser: (UserProfile, String, String, String?, UserRole, AccountStatus) -> Unit,
  onDeleteUser: (UserProfile) -> Unit,
) {
  val palette = wolfColors()
  var sectionIdx by remember { mutableIntStateOf(0) }
  val sections =
    listOf(
      tr("التخصصات", "Categories"),
      tr("الأحزمة", "Belts"),
      tr("الأسعار والتواصل", "Prices & Contact"),
      tr("الأفواج والحصص", "Groups & Schedule"),
      tr("الرياضيون والمدربون", "Athletes & Coaches"),
      tr("المستخدمون", "Users"),
    )

  Column(modifier = Modifier.fillMaxWidth()) {
    ScrollableTabRow(
      selectedTabIndex = sectionIdx,
      containerColor = palette.secondarySurface,
      contentColor = palette.accentBright,
      edgePadding = 12.dp,
    ) {
      sections.forEachIndexed { idx, label ->
        Tab(selected = sectionIdx == idx, onClick = { sectionIdx = idx }, text = { Text(label) })
      }
    }

    when (sectionIdx) {
      0 -> CategoriesSection(categories, onCreateCategory, onUpdateCategory, onDeleteCategory)
      1 -> BeltsSection(belts, onCreateBelt, onUpdateBelt, onSwapBeltOrder, onDeleteBelt)
      2 -> PricingAndContactSection(settings, onSaveSettings)
      3 ->
        GroupsAndScheduleSection(
          actor = actor,
          groups = groups,
          sessions = sessions,
          coaches = users.filter { it.role == UserRole.COACH.name || it.role == UserRole.GENERAL_MANAGER.name },
          onCreateGroup = onCreateGroup,
          onUpdateGroup = onUpdateGroup,
          onDeleteGroup = onDeleteGroup,
          onCreateSession = onCreateSession,
          onUpdateSession = onUpdateSession,
          onDeleteSession = onDeleteSession,
        )
      4 ->
        AthletesAndCoachesSection(
          members = members,
          users = users,
          onUpdateMember = onUpdateMember,
          onCreateCoach = { name, email, phone -> onCreateUser(name, email, phone, UserRole.COACH) },
          onUpdateCoach = { u, name, email, phone, st -> onUpdateUser(u, name, email, phone, UserRole.COACH, st) },
        )
      5 -> UsersManagementSection(actor, users, onCreateUser, onUpdateUser, onDeleteUser)
    }
  }
}

@Composable
private fun CategoriesSection(
  categories: List<TrainingCategoryItem>,
  onCreate: (String, String, String?, Double) -> Unit,
  onUpdate: (TrainingCategoryItem, String, String, String?, Double, String) -> Unit,
  onDelete: (String) -> Unit,
) {
  val palette = wolfColors()
  var editing by remember { mutableStateOf<TrainingCategoryItem?>(null) }
  var nameAr by remember { mutableStateOf("") }
  var nameEn by remember { mutableStateOf("") }
  var desc by remember { mutableStateOf("") }
  var fee by remember { mutableStateOf("250") }

  LazyColumn(
    modifier = Modifier.fillMaxWidth().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SectionHeader(title = tr("إدارة التخصصات التدريبية", "Training Categories"), icon = Icons.Filled.Category)
      WolfCard(highlighted = true) {
        OutlinedTextField(nameAr, { nameAr = it }, label = { Text(tr("الاسم بالعربية *", "Name (AR) *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(nameEn, { nameEn = it }, label = { Text(tr("الاسم بالإنجليزية *", "Name (EN) *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(desc, { desc = it }, label = { Text(tr("الوصف", "Description")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(fee, { fee = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text(tr("الرسوم الشهرية (MAD)", "Monthly Fee (MAD)")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = {
              val parsedFee = fee.toDoubleOrNull() ?: 250.0
              val target = editing
              if (target == null) {
                onCreate(nameAr, nameEn, desc.ifBlank { null }, parsedFee)
              } else {
                onUpdate(target, nameAr, nameEn, desc.ifBlank { null }, parsedFee, target.status)
                editing = null
              }
              nameAr = ""
              nameEn = ""
              desc = ""
              fee = "250"
            },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (editing == null) tr("إضافة تخصص", "Add Category") else tr("حفظ التعديل", "Update"))
          }
          if (editing != null) {
            OutlinedButton(onClick = {
              editing = null
              nameAr = ""
              nameEn = ""
              desc = ""
              fee = "250"
            }) { Text(tr("إلغاء", "Cancel")) }
          }
        }
      }
    }

    itemsIndexed(categories, key = { _, item -> item.id }) { _, cat ->
      WolfCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${cat.nameAr} / ${cat.nameEn}", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text("${cat.monthlyFeeMad.toInt()} MAD • ${cat.description ?: "-"}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
          }
          StatusBadge(cat.status, if (cat.status == "ACTIVE") BadgeTone.SUCCESS else BadgeTone.WARNING)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = {
            editing = cat
            nameAr = cat.nameAr
            nameEn = cat.nameEn
            desc = cat.description.orEmpty()
            fee = cat.monthlyFeeMad.toInt().toString()
          }, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("تعديل", "Edit"))
          }
          OutlinedButton(onClick = {
            val nextStatus = if (cat.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
            onUpdate(cat, cat.nameAr, cat.nameEn, cat.description, cat.monthlyFeeMad, nextStatus)
          }, modifier = Modifier.weight(1f)) {
            Text(if (cat.status == "ACTIVE") tr("تعليق", "Suspend") else tr("تفعيل", "Activate"))
          }
          IconButton(onClick = { onDelete(cat.id) }) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete Category", tint = Color(0xFFE5484D))
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun BeltsSection(
  belts: List<BeltLevelItem>,
  onCreate: (String, String, String, Long) -> Unit,
  onUpdate: (BeltLevelItem, String, String, String, Long) -> Unit,
  onSwapOrder: (BeltLevelItem, BeltLevelItem) -> Unit,
  onDelete: (String) -> Unit,
) {
  val palette = wolfColors()
  var editing by remember { mutableStateOf<BeltLevelItem?>(null) }
  var nameAr by remember { mutableStateOf("") }
  var nameEn by remember { mutableStateOf("") }
  var colorHex by remember { mutableStateOf("#D4AF37") }
  val beltColors = listOf("#FFFFFF", "#FACC15", "#FB923C", "#22C55E", "#3B82F6", "#78350F", "#111827", "#D4AF37")

  LazyColumn(
    modifier = Modifier.fillMaxWidth().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SectionHeader(title = tr("إدارة وترتيب الأحزمة", "Belt Levels & Order"), icon = Icons.Filled.MilitaryTech)
      WolfCard(highlighted = true) {
        OutlinedTextField(nameAr, { nameAr = it }, label = { Text(tr("اسم الحزام بالعربية *", "Belt (AR) *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(nameEn, { nameEn = it }, label = { Text(tr("اسم الحزام بالإنجليزية *", "Belt (EN) *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(colorHex, { colorHex = it }, label = { Text(tr("لون الحزام (#RRGGBB)", "Color Hex")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          beltColors.forEach { hex ->
            FilterChip(
              selected = colorHex.equals(hex, ignoreCase = true),
              onClick = { colorHex = hex },
              label = {
                Box(Modifier.size(16.dp).clip(CircleShape).background(parseHexColor(hex, Color.Gray)).border(1.dp, palette.border, CircleShape))
              },
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        Button(
          onClick = {
            val cleanHex = if (isValidHexColor(colorHex)) colorHex else "#FFFFFF"
            val target = editing
            if (target == null) {
              val nextOrder = (belts.maxOfOrNull { it.sortOrder } ?: 0L) + 1L
              onCreate(nameAr, nameEn, cleanHex, nextOrder)
            } else {
              onUpdate(target, nameAr, nameEn, cleanHex, target.sortOrder)
              editing = null
            }
            nameAr = ""
            nameEn = ""
          },
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        ) {
          Text(if (editing == null) tr("إضافة مستوى حزام", "Add Belt Level") else tr("تحديث الحزام", "Update Belt"))
        }
      }
    }

    itemsIndexed(belts, key = { _, b -> b.id }) { index, belt ->
      WolfCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
              Modifier.size(24.dp)
                .clip(CircleShape)
                .background(parseHexColor(belt.colorHex, Color.White))
                .border(1.dp, palette.border, CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text("#${index + 1} • ${belt.nameAr} / ${belt.nameEn}", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text(belt.colorHex, style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
            }
          }
          Row {
            if (index > 0) {
              IconButton(onClick = { onSwapOrder(belt, belts[index - 1]) }) {
                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move Up", tint = palette.accentBright)
              }
            }
            if (index < belts.lastIndex) {
              IconButton(onClick = { onSwapOrder(belt, belts[index + 1]) }) {
                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move Down", tint = palette.accentBright)
              }
            }
            IconButton(onClick = {
              editing = belt
              nameAr = belt.nameAr
              nameEn = belt.nameEn
              colorHex = belt.colorHex
            }) {
              Icon(Icons.Filled.Edit, contentDescription = "Edit Belt", tint = palette.primaryText)
            }
            IconButton(onClick = { onDelete(belt.id) }) {
              Icon(Icons.Filled.Delete, contentDescription = "Delete Belt", tint = Color(0xFFE5484D))
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun PricingAndContactSection(
  settings: AcademySettings,
  onSaveSettings: (AcademySettings) -> Unit,
) {
  val palette = wolfColors()
  var annual by remember(settings.annualFeeMad) { mutableStateOf(settings.annualFeeMad.toInt().toString()) }
  var monthly by remember(settings.monthlyFeeMad) { mutableStateOf(settings.monthlyFeeMad.toInt().toString()) }
  var special by remember(settings.specialFeeMad) { mutableStateOf(settings.specialFeeMad.toInt().toString()) }
  var phone by remember(settings.contactPhone) { mutableStateOf(settings.contactPhone) }
  var whatsapp by remember(settings.contactWhatsapp) { mutableStateOf(settings.contactWhatsapp) }
  var email by remember(settings.contactEmail) { mutableStateOf(settings.contactEmail) }
  var address by remember(settings.contactAddress) { mutableStateOf(settings.contactAddress) }
  var social by remember(settings.contactSocial) { mutableStateOf(settings.contactSocial) }

  LazyColumn(
    modifier = Modifier.fillMaxWidth().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(title = tr("أسعار العضوية والتدريب", "Membership & Training Fees"), icon = Icons.Filled.Payments)
      WolfCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(annual, { annual = it.filter(Char::isDigit) }, label = { Text(tr("السنوي MAD", "Annual")) }, modifier = Modifier.weight(1f))
          OutlinedTextField(monthly, { monthly = it.filter(Char::isDigit) }, label = { Text(tr("الشهري MAD", "Monthly")) }, modifier = Modifier.weight(1f))
          OutlinedTextField(special, { special = it.filter(Char::isDigit) }, label = { Text(tr("الخاص MAD", "Special")) }, modifier = Modifier.weight(1f))
        }
      }
    }

    item {
      SectionHeader(title = tr("معلومات التواصل للأكاديمية", "Academy Contact Information"), icon = Icons.Filled.ContactPhone)
      WolfCard {
        OutlinedTextField(phone, { phone = it }, label = { Text(tr("الهاتف", "Phone")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(whatsapp, { whatsapp = it }, label = { Text("WhatsApp") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(email, { email = it }, label = { Text(tr("البريد الإلكتروني", "Email")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(address, { address = it }, label = { Text(tr("العنوان", "Address")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(social, { social = it }, label = { Text(tr("حساب التواصل الاجتماعي", "Social Media")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Button(
          onClick = {
            onSaveSettings(
              settings.copy(
                annualFeeMad = annual.toDoubleOrNull() ?: settings.annualFeeMad,
                monthlyFeeMad = monthly.toDoubleOrNull() ?: settings.monthlyFeeMad,
                specialFeeMad = special.toDoubleOrNull() ?: settings.specialFeeMad,
                contactPhone = phone,
                contactWhatsapp = whatsapp,
                contactEmail = email,
                contactAddress = address,
                contactSocial = social,
              )
            )
          },
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        ) {
          Text(tr("حفظ الأسعار ومعلومات التواصل", "Save Prices & Contact"), fontWeight = FontWeight.Bold)
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun GroupsAndScheduleSection(
  actor: UserProfile,
  groups: List<TrainingGroup>,
  sessions: List<TrainingSession>,
  coaches: List<UserProfile>,
  onCreateGroup: (TrainingGroup) -> Unit,
  onUpdateGroup: (TrainingGroup) -> Unit,
  onDeleteGroup: (String) -> Unit,
  onCreateSession: (TrainingSession) -> Unit,
  onUpdateSession: (TrainingSession) -> Unit,
  onDeleteSession: (String) -> Unit,
) {
  val palette = wolfColors()
  var editingGroup by remember { mutableStateOf<TrainingGroup?>(null) }
  var gNameAr by remember { mutableStateOf("") }
  var gNameEn by remember { mutableStateOf("") }
  var gLevel by remember { mutableStateOf("All Levels") }
  var selectedCoach by remember(coaches) { mutableStateOf(coaches.firstOrNull()) }

  var editingSession by remember { mutableStateOf<TrainingSession?>(null) }
  var sTitle by remember { mutableStateOf("") }
  var sDate by remember { mutableStateOf("2026-06-15") }
  var sStart by remember { mutableStateOf("18:00") }
  var sEnd by remember { mutableStateOf("19:30") }
  var sLoc by remember { mutableStateOf("Main Dojo Hall") }

  LazyColumn(
    modifier = Modifier.fillMaxWidth().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SectionHeader(title = tr("إدارة الأفواج التدريبية", "Training Groups"), icon = Icons.Filled.Groups)
      WolfCard {
        OutlinedTextField(gNameAr, { gNameAr = it }, label = { Text(tr("اسم الفوج (AR) *", "Group Name (AR) *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(gNameEn, { gNameEn = it }, label = { Text(tr("اسم الفوج (EN) *", "Group Name (EN) *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(gLevel, { gLevel = it }, label = { Text(tr("المستوى", "Skill Level")) }, modifier = Modifier.fillMaxWidth())
        if (coaches.isNotEmpty()) {
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            coaches.take(4).forEach { c ->
              FilterChip(
                selected = selectedCoach?.userId == c.userId,
                onClick = { selectedCoach = c },
                label = { Text(c.displayName.substringBefore(" ")) },
              )
            }
          }
        }
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = {
            val coachUid = selectedCoach?.userId ?: actor.userId
            val coachName = selectedCoach?.displayName ?: actor.displayName
            val target = editingGroup
            if (target == null) {
              onCreateGroup(
                TrainingGroup(
                  nameAr = gNameAr,
                  nameEn = gNameEn,
                  discipline = Discipline.WUSHU_SANDA.name,
                  coachUid = coachUid,
                  coachName = coachName,
                  skillLevel = gLevel,
                )
              )
            } else {
              onUpdateGroup(
                target.copy(
                  nameAr = gNameAr,
                  nameEn = gNameEn,
                  coachUid = coachUid,
                  coachName = coachName,
                  skillLevel = gLevel,
                )
              )
              editingGroup = null
            }
            gNameAr = ""
            gNameEn = ""
          },
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        ) {
          Text(if (editingGroup == null) tr("إنشاء فوج", "Create Group") else tr("حفظ الفوج", "Save Group"))
        }
      }
    }

    itemsIndexed(groups, key = { _, g -> "grp_${g.id}" }) { _, g ->
      WolfCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${g.nameAr} / ${g.nameEn}", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text("${tr("المدرب", "Coach")}: ${g.coachName} • ${g.skillLevel}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
          }
          StatusBadge(g.groupStatus, if (g.groupStatus == "ACTIVE") BadgeTone.SUCCESS else BadgeTone.WARNING)
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = {
            editingGroup = g
            gNameAr = g.nameAr
            gNameEn = g.nameEn
            gLevel = g.skillLevel
          }, modifier = Modifier.weight(1f)) { Text(tr("تعديل", "Edit")) }
          OutlinedButton(onClick = {
            val next = if (g.groupStatus == "ACTIVE") "SUSPENDED" else "ACTIVE"
            onUpdateGroup(g.copy(groupStatus = next))
          }, modifier = Modifier.weight(1f)) {
            Text(if (g.groupStatus == "ACTIVE") tr("تعليق", "Suspend") else tr("تفعيل", "Activate"))
          }
          IconButton(onClick = { onDeleteGroup(g.id) }) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete Group", tint = Color(0xFFE5484D))
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(6.dp))
      SectionHeader(title = tr("إدارة جدول الحصص", "Training Schedules"), icon = Icons.Filled.CalendarMonth)
      WolfCard {
        OutlinedTextField(sTitle, { sTitle = it }, label = { Text(tr("عنوان الحصة *", "Session Title *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedTextField(sDate, { sDate = it }, label = { Text(tr("التاريخ", "Date")) }, modifier = Modifier.weight(1f))
          OutlinedTextField(sStart, { sStart = it }, label = { Text(tr("من", "Start")) }, modifier = Modifier.weight(0.6f))
          OutlinedTextField(sEnd, { sEnd = it }, label = { Text(tr("إلى", "End")) }, modifier = Modifier.weight(0.6f))
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(sLoc, { sLoc = it }, label = { Text(tr("القاعة", "Location")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = {
            val grp = groups.firstOrNull()
            val target = editingSession
            if (target == null) {
              onCreateSession(
                TrainingSession(
                  groupId = grp?.id ?: "grp_default",
                  groupName = grp?.nameEn ?: "Academy Main Group",
                  title = sTitle,
                  coachUid = actor.userId,
                  coachName = actor.displayName,
                  location = sLoc,
                  sessionDate = sDate,
                  startTime = sStart,
                  endTime = sEnd,
                  sessionStatus = SessionStatus.SCHEDULED.name,
                )
              )
            } else {
              onUpdateSession(target.copy(title = sTitle, sessionDate = sDate, startTime = sStart, endTime = sEnd, location = sLoc))
              editingSession = null
            }
            sTitle = ""
          },
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        ) {
          Text(if (editingSession == null) tr("إضافة حصة للجدول", "Add Session") else tr("حفظ تعديل الحصة", "Save Session"))
        }
      }
    }

    itemsIndexed(sessions, key = { _, s -> "ses_${s.id}" }) { _, s ->
      WolfCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(s.title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text("${s.sessionDate} (${s.startTime}-${s.endTime}) • ${s.location}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
          }
          Row {
            IconButton(onClick = {
              editingSession = s
              sTitle = s.title
              sDate = s.sessionDate
              sStart = s.startTime
              sEnd = s.endTime
              sLoc = s.location
            }) { Icon(Icons.Filled.Edit, contentDescription = "Edit Session", tint = palette.accentBright) }
            IconButton(onClick = { onDeleteSession(s.id) }) {
              Icon(Icons.Filled.Delete, contentDescription = "Delete Session", tint = Color(0xFFE5484D))
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun AthletesAndCoachesSection(
  members: List<Member>,
  users: List<UserProfile>,
  onUpdateMember: (Member, String, String, String, String, String, String, String, String) -> Unit,
  onCreateCoach: (String, String, String?) -> Unit,
  onUpdateCoach: (UserProfile, String, String, String?, AccountStatus) -> Unit,
) {
  val palette = wolfColors()
  var editingMember by remember { mutableStateOf<Member?>(null) }
  var mName by remember { mutableStateOf("") }
  var mPhone by remember { mutableStateOf("") }
  var mEmail by remember { mutableStateOf("") }
  var mAddress by remember { mutableStateOf("") }
  var mBelt by remember { mutableStateOf("") }
  var mCat by remember { mutableStateOf("") }
  var mGroup by remember { mutableStateOf("") }
  var mExp by remember { mutableStateOf("") }

  var editingCoach by remember { mutableStateOf<UserProfile?>(null) }
  var cName by remember { mutableStateOf("") }
  var cEmail by remember { mutableStateOf("") }
  var cPhone by remember { mutableStateOf("") }

  val coaches = users.filter { it.role == UserRole.COACH.name }

  LazyColumn(
    modifier = Modifier.fillMaxWidth().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SectionHeader(title = tr("تعديل بيانات الرياضيين", "Edit Athlete Information"), icon = Icons.Filled.Badge)
      if (editingMember != null) {
        val m = editingMember!!
        WolfCard(highlighted = true) {
          Text("${tr("تعديل", "Editing")}: ${m.membershipNumber}", style = MaterialTheme.typography.titleMedium, color = palette.accentBright)
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(mName, { mName = it }, label = { Text(tr("الاسم الكامل", "Full Name")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(mPhone, { mPhone = it }, label = { Text(tr("الهاتف", "Phone")) }, modifier = Modifier.weight(1f))
            OutlinedTextField(mBelt, { mBelt = it }, label = { Text(tr("الحزام", "Belt")) }, modifier = Modifier.weight(1f))
          }
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(mCat, { mCat = it }, label = { Text(tr("التخصص", "Category")) }, modifier = Modifier.weight(1f))
            OutlinedTextField(mExp, { mExp = it }, label = { Text(tr("الانتهاء", "Expiry")) }, modifier = Modifier.weight(1f))
          }
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(mAddress, { mAddress = it }, label = { Text(tr("العنوان", "Address")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                onUpdateMember(m, mName, mPhone, mEmail, mAddress, mBelt, mCat, mGroup, mExp)
                editingMember = null
              },
              modifier = Modifier.weight(1f),
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(tr("حفظ التعديلات", "Save Athlete")) }
            OutlinedButton(onClick = { editingMember = null }) { Text(tr("إلغاء", "Cancel")) }
          }
        }
      }
    }

    itemsIndexed(members, key = { _, m -> "mem_${m.id}" }) { _, m ->
      WolfCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(m.fullName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text("${m.membershipNumber} • ${m.trainingCategory} • ${m.beltLevel}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
          }
          OutlinedButton(onClick = {
            editingMember = m
            mName = m.fullName
            mPhone = m.phone
            mEmail = m.email
            mAddress = m.address
            mBelt = m.beltLevel
            mCat = m.trainingCategory
            mGroup = m.groupId
            mExp = m.expirationDate
          }) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("تعديل", "Edit"))
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(6.dp))
      SectionHeader(title = tr("إدارة المدربين", "Coach Information"), icon = Icons.Filled.SportsMartialArts)
      WolfCard {
        OutlinedTextField(cName, { cName = it }, label = { Text(tr("اسم المدرب *", "Coach Name *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(cEmail, { cEmail = it }, label = { Text(tr("البريد الإلكتروني *", "Coach Email *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(cPhone, { cPhone = it }, label = { Text(tr("الهاتف", "Phone")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = {
            val target = editingCoach
            if (target == null) {
              onCreateCoach(cName, cEmail, cPhone.ifBlank { null })
            } else {
              onUpdateCoach(target, cName, cEmail, cPhone.ifBlank { null }, target.statusEnum())
              editingCoach = null
            }
            cName = ""
            cEmail = ""
            cPhone = ""
          },
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        ) {
          Text(if (editingCoach == null) tr("إضافة مدرب", "Add Coach") else tr("حفظ تعديل المدرب", "Save Coach"))
        }
      }
    }

    itemsIndexed(coaches, key = { _, c -> "coach_${c.userId}" }) { _, c ->
      WolfCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(c.displayName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text("${c.email} • ${c.phone ?: "-"}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
          }
          StatusBadge(c.accountStatus, if (c.accountStatus == AccountStatus.ACTIVE.name) BadgeTone.SUCCESS else BadgeTone.DANGER)
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = {
            editingCoach = c
            cName = c.displayName
            cEmail = c.email
            cPhone = c.phone.orEmpty()
          }, modifier = Modifier.weight(1f)) { Text(tr("تعديل", "Edit")) }
          OutlinedButton(onClick = {
            val next = if (c.accountStatus == AccountStatus.ACTIVE.name) AccountStatus.SUSPENDED else AccountStatus.ACTIVE
            onUpdateCoach(c, c.displayName, c.email, c.phone, next)
          }, modifier = Modifier.weight(1f)) {
            Text(if (c.accountStatus == AccountStatus.ACTIVE.name) tr("تعليق", "Suspend") else tr("تفعيل", "Activate"))
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun UsersManagementSection(
  actor: UserProfile,
  users: List<UserProfile>,
  onCreateUser: (String, String, String?, UserRole) -> Unit,
  onUpdateUser: (UserProfile, String, String, String?, UserRole, AccountStatus) -> Unit,
  onDeleteUser: (UserProfile) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  var editingUser by remember { mutableStateOf<UserProfile?>(null) }
  var uName by remember { mutableStateOf("") }
  var uEmail by remember { mutableStateOf("") }
  var uPhone by remember { mutableStateOf("") }
  var uRole by remember { mutableStateOf(UserRole.ATHLETE) }

  val assignableRoles = listOf(UserRole.ATHLETE, UserRole.PARENT, UserRole.COACH, UserRole.ACADEMY_ADMIN, UserRole.FINANCIAL_ADMIN)

  LazyColumn(
    modifier = Modifier.fillMaxWidth().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SectionHeader(title = tr("إدارة المستخدمين الكاملة", "Full User Management"), icon = Icons.Filled.ManageAccounts)
      WolfCard(highlighted = true) {
        OutlinedTextField(uName, { uName = it }, label = { Text(tr("الاسم *", "Display Name *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(uEmail, { uEmail = it }, label = { Text(tr("البريد الإلكتروني *", "Email *")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(uPhone, { uPhone = it }, label = { Text(tr("الهاتف", "Phone")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          assignableRoles.take(3).forEach { r ->
            FilterChip(selected = uRole == r, onClick = { uRole = r }, label = { Text(if (lang == AppLanguage.AR) r.arLabel else r.enLabel) })
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          assignableRoles.drop(3).forEach { r ->
            FilterChip(selected = uRole == r, onClick = { uRole = r }, label = { Text(if (lang == AppLanguage.AR) r.arLabel else r.enLabel) })
          }
        }
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = {
            val target = editingUser
            if (target == null) {
              onCreateUser(uName, uEmail, uPhone.ifBlank { null }, uRole)
            } else {
              onUpdateUser(target, uName, uEmail, uPhone.ifBlank { null }, uRole, target.statusEnum())
              editingUser = null
            }
            uName = ""
            uEmail = ""
            uPhone = ""
          },
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        ) {
          Text(if (editingUser == null) tr("إضافة مستخدم جديد", "Add User") else tr("حفظ بيانات المستخدم", "Save User"))
        }
      }
    }

    itemsIndexed(users, key = { _, u -> "usr_${u.userId}" }) { _, u ->
      val isProtectedGm = u.role == UserRole.GENERAL_MANAGER.name || u.userId == actor.userId
      WolfCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(u.displayName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text("${u.email} • ${u.role}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
          }
          StatusBadge(u.accountStatus, if (u.accountStatus == AccountStatus.ACTIVE.name) BadgeTone.SUCCESS else BadgeTone.DANGER)
        }
        if (!isProtectedGm) {
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
              editingUser = u
              uName = u.displayName
              uEmail = u.email
              uPhone = u.phone.orEmpty()
              uRole = u.roleEnum()
            }, modifier = Modifier.weight(1f)) { Text(tr("تعديل", "Edit")) }
            OutlinedButton(onClick = {
              val next = if (u.accountStatus == AccountStatus.ACTIVE.name) AccountStatus.SUSPENDED else AccountStatus.ACTIVE
              onUpdateUser(u, u.displayName, u.email, u.phone, u.roleEnum(), next)
            }, modifier = Modifier.weight(1f)) {
              Text(if (u.accountStatus == AccountStatus.ACTIVE.name) tr("تعليق", "Suspend") else tr("تفعيل", "Reactivate"))
            }
            IconButton(onClick = { onDeleteUser(u) }) {
              Icon(Icons.Filled.Delete, contentDescription = "Delete User", tint = Color(0xFFE5484D))
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}
