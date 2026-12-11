package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.core.trStatic
import com.example.core.wolfColors
import com.example.model.AcademySettings
import com.example.model.AccountStatus
import com.example.model.Announcement
import com.example.model.AnnouncementCategory
import com.example.model.AppNotification
import com.example.model.AuditLog
import com.example.model.GroupChat
import com.example.model.GroupChatType
import com.example.model.GroupMessage
import com.example.model.PrivateMessage
import com.example.model.PrivateThread
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyAcademyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.WolfCard
import com.example.ui.theme.WolfAmber
import com.example.ui.theme.WolfCrimson
import com.example.viewmodel.AcademyViewModel

@Composable
fun CommsAndAdminScreen(
  viewModel: AcademyViewModel,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
  onOpenAppCustomization: () -> Unit = {},
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val groupsState by viewModel.groupChatsState.collectAsStateWithLifecycle()
  val selectedGroupId by viewModel.selectedGroupChatId.collectAsStateWithLifecycle()
  val groupMsgsState by viewModel.activeGroupMessagesState.collectAsStateWithLifecycle()
  val threadsState by viewModel.privateThreadsState.collectAsStateWithLifecycle()
  val selectedThreadId by viewModel.selectedThreadId.collectAsStateWithLifecycle()
  val privateMsgsState by viewModel.activePrivateMessagesState.collectAsStateWithLifecycle()
  val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
  val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
  val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()
  val settingsState by viewModel.academySettingsState.collectAsStateWithLifecycle()
  val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()

  val actor = (profileState as? UiState.Success)?.data ?: viewModel.currentActor()
  val role = actor.roleEnum()
  val groupChats = (groupsState as? UiState.Success)?.data ?: emptyList()
  val groupMessages = (groupMsgsState as? UiState.Success)?.data ?: emptyList()
  val privateThreads = (threadsState as? UiState.Success)?.data ?: emptyList()
  val privateMessages = (privateMsgsState as? UiState.Success)?.data ?: emptyList()
  val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
  val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
  val allUsers = (allUsersState as? UiState.Success)?.data ?: emptyList()
  val settings = (settingsState as? UiState.Success)?.data ?: AcademySettings()
  val auditLogs = (auditLogsState as? UiState.Success)?.data ?: emptyList()

  var tabIdx by remember { mutableIntStateOf(0) }

  Column(modifier = Modifier.fillMaxSize()) {
    TabRow(
      selectedTabIndex = tabIdx,
      containerColor = palette.secondarySurface,
      contentColor = palette.accentBright,
    ) {
      Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text(tr("المجموعات", "Groups")) })
      Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text(tr("الخاص", "Private")) })
      Tab(selected = tabIdx == 2, onClick = { tabIdx = 2 }, text = { Text(tr("الإدارة والإعدادات", "Admin & Settings")) })
    }

    when (tabIdx) {
      0 ->
        GroupChatsTab(
          isStaff = role.isStaff,
          groups = groupChats,
          selectedGroupId = selectedGroupId,
          messages = groupMessages,
          onSelectGroup = { viewModel.selectGroupChat(it) },
          onCreateGroup = { title, type ->
            viewModel.createGroupChat(
              title,
              type.name,
              trStatic(lang, "تم إنشاء قناة المحادثة", "Group channel created"),
            )
          },
          onSend = { gid, txt -> viewModel.sendGroupMessage(gid, txt) },
          onReport = { gid, mid ->
            viewModel.reportGroupMessage(
              gid,
              mid,
              trStatic(lang, "تم التبليغ عن الرسالة للمراجعة", "Message reported to administration"),
            )
          },
        )
      1 ->
        PrivateMessagingTab(
          actorUid = actor.userId,
          users = allUsers.filter { it.userId != actor.userId },
          threads = privateThreads,
          selectedThreadId = selectedThreadId,
          messages = privateMessages,
          onSelectThread = { viewModel.selectPrivateThread(it) },
          onCreateThread = { toUid, toName, subj, msg ->
            viewModel.createPrivateThread(
              toUid,
              toName,
              subj,
              msg,
              trStatic(lang, "تم بدء المحادثة الخاصة", "Private conversation started"),
            )
          },
          onSendReply = { thread, txt -> viewModel.sendPrivateMessage(thread, txt) },
        )
      2 ->
        AdminNotificationsAndSettingsTab(
          actor = actor,
          users = allUsers,
          announcements = announcements,
          notifications = notifications,
          settings = settings,
          auditLogs = auditLogs,
          onPublishAnnouncement = { t, b, cat ->
            viewModel.publishAnnouncement(
              t,
              b,
              cat,
              trStatic(lang, "تم نشر الإعلان للجميع", "Announcement published"),
            )
          },
          onMarkNotificationRead = { viewModel.markNotificationRead(it) },
          onUpdateRole = { target, newRole ->
            viewModel.updateUserRole(
              target,
              newRole,
              trStatic(lang, "تم تحديث صلاحيات المستخدم", "User role updated"),
            )
          },
          onUpdateStatus = { uid, st ->
            viewModel.updateAccountStatus(
              uid,
              st,
              trStatic(lang, "تم تحديث حالة الحساب", "Account status updated"),
            )
          },
          onSaveSettings = { s ->
            viewModel.saveSettings(
              s,
              trStatic(lang, "تم حفظ إعدادات الأكاديمية", "Academy settings saved"),
            )
          },
          onToggleLanguage = onToggleLanguage,
          onSignOut = onSignOut,
          onOpenAppCustomization = onOpenAppCustomization,
        )
    }
  }
}

@Composable
private fun GroupChatsTab(
  isStaff: Boolean,
  groups: List<GroupChat>,
  selectedGroupId: String?,
  messages: List<GroupMessage>,
  onSelectGroup: (String?) -> Unit,
  onCreateGroup: (String, GroupChatType) -> Unit,
  onSend: (String, String) -> Unit,
  onReport: (String, String) -> Unit,
) {
  val palette = wolfColors()
  var newTitle by remember { mutableStateOf("") }
  var newType by remember { mutableStateOf(GroupChatType.TRAINING_CLASS) }
  var msgInput by remember { mutableStateOf("") }

  val activeGroup = groups.firstOrNull { it.id == selectedGroupId } ?: groups.firstOrNull()
  if (activeGroup != null && selectedGroupId != activeGroup.id) {
    onSelectGroup(activeGroup.id)
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SectionHeader(
        title = tr("المجموعات والفرق التدريبية", "Training & Coach Group Chats"),
        icon = Icons.Filled.Forum,
      )
    }

    if (isStaff) {
      item {
        WolfCard {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = newTitle,
              onValueChange = { newTitle = it },
              label = { Text(tr("اسم مجموعة جديدة", "New Group Title")) },
              modifier = Modifier.weight(1f),
            )
            Button(
              onClick = {
                if (newTitle.isNotBlank()) {
                  onCreateGroup(newTitle, newType)
                  newTitle = ""
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
              Text(tr("إنشاء", "Create"))
            }
          }
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GroupChatType.entries.forEach { t ->
              FilterChip(selected = newType == t, onClick = { newType = t }, label = { Text(t.name.substringBefore("_")) })
            }
          }
        }
      }
    }

    if (groups.isNotEmpty()) {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          groups.forEach { g ->
            FilterChip(
              selected = activeGroup?.id == g.id,
              onClick = { onSelectGroup(g.id) },
              label = { Text(g.title) },
            )
          }
        }
      }
    }

    if (activeGroup == null) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.Forum,
          title = tr("لا توجد مجموعات محادثة بعد", "No Group Channels Yet"),
          message = tr("ستظهر مجموعات التدريب والمدربين هنا.", "Training class and coach group chats will appear here."),
        )
      }
    } else {
      item {
        WolfCard(highlighted = true) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = msgInput,
              onValueChange = { msgInput = it },
              label = { Text(tr("رسالة إلى ${activeGroup.title}", "Message ${activeGroup.title}")) },
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = {
                if (msgInput.isNotBlank()) {
                  onSend(activeGroup.id, msgInput)
                  msgInput = ""
                }
              },
            ) {
              Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = palette.accentBright)
            }
          }
        }
      }

      items(messages, key = { it.id }) { m ->
        WolfCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${m.senderName} (${m.senderRole})", style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
              Spacer(Modifier.height(4.dp))
              Text(m.text, style = MaterialTheme.typography.bodyLarge, color = palette.primaryText)
            }
            IconButton(onClick = { onReport(activeGroup.id, m.id) }) {
              Icon(Icons.Filled.Report, contentDescription = "Report", tint = WolfAmber, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun PrivateMessagingTab(
  actorUid: String,
  users: List<UserProfile>,
  threads: List<PrivateThread>,
  selectedThreadId: String?,
  messages: List<PrivateMessage>,
  onSelectThread: (String?) -> Unit,
  onCreateThread: (String, String, String, String) -> Unit,
  onSendReply: (PrivateThread, String) -> Unit,
) {
  val palette = wolfColors()
  var recipientUid by remember { mutableStateOf("") }
  var recipientName by remember { mutableStateOf("") }
  var subject by remember { mutableStateOf("") }
  var firstMessage by remember { mutableStateOf("") }
  var replyText by remember { mutableStateOf("") }

  val activeThread = threads.firstOrNull { it.id == selectedThreadId } ?: threads.firstOrNull()
  if (activeThread != null && selectedThreadId != activeThread.id) {
    onSelectThread(activeThread.id)
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SectionHeader(
        title = tr("الرسائل الخاصة المحمية", "Protected Private Messages"),
        subtitle = tr("الرياضي ↔ المدرب • ولي الأمر ↔ الإدارة", "Athlete ↔ Coach • Parent ↔ Admin (strictly isolated)"),
        icon = Icons.Filled.Lock,
      )
    }

    if (users.isNotEmpty()) {
      item {
        WolfCard {
          Text(tr("بدء محادثة خاصة جديدة", "New Private Conversation"), style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            users.take(4).forEach { u ->
              FilterChip(
                selected = recipientUid == u.userId,
                onClick = {
                  recipientUid = u.userId
                  recipientName = u.displayName
                },
                label = { Text(u.displayName.substringBefore(" ")) },
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(subject, { subject = it }, label = { Text(tr("الموضوع", "Subject")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(firstMessage, { firstMessage = it }, label = { Text(tr("الرسالة", "Message")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          Button(
            onClick = {
              if (recipientUid.isNotBlank() && firstMessage.isNotBlank()) {
                onCreateThread(recipientUid, recipientName, subject, firstMessage)
                subject = ""
                firstMessage = ""
              }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Text(tr("إرسال رسالة خاصة", "Start Private Thread"), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    if (threads.isNotEmpty()) {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          threads.forEach { t ->
            FilterChip(
              selected = activeThread?.id == t.id,
              onClick = { onSelectThread(t.id) },
              label = { Text(t.subject.take(18)) },
            )
          }
        }
      }
    }

    if (activeThread == null) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.Lock,
          title = tr("لا توجد محادثات خاصة", "No Private Conversations"),
          message = tr("جميع المراسلات الخاصة محمية بقواعد وصول صارمة.", "Private threads are accessible strictly to participants."),
        )
      }
    } else {
      item {
        WolfCard(highlighted = true) {
          Text("${activeThread.subject} (${activeThread.participantNames})", style = MaterialTheme.typography.titleMedium, color = palette.accentBright)
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = replyText,
              onValueChange = { replyText = it },
              label = { Text(tr("اكتب رداً...", "Write reply...")) },
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = {
                if (replyText.isNotBlank()) {
                  onSendReply(activeThread, replyText)
                  replyText = ""
                }
              },
            ) {
              Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Reply", tint = palette.accentBright)
            }
          }
        }
      }

      items(messages, key = { it.id }) { m ->
        val mine = m.senderUid == actorUid
        WolfCard(highlighted = mine) {
          Text(m.senderName, style = MaterialTheme.typography.labelSmall, color = if (mine) palette.accentBright else palette.secondaryText)
          Spacer(Modifier.height(4.dp))
          Text(m.text, style = MaterialTheme.typography.bodyLarge, color = palette.primaryText)
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun AdminNotificationsAndSettingsTab(
  actor: UserProfile,
  users: List<UserProfile>,
  announcements: List<Announcement>,
  notifications: List<AppNotification>,
  settings: AcademySettings,
  auditLogs: List<AuditLog>,
  onPublishAnnouncement: (String, String, AnnouncementCategory) -> Unit,
  onMarkNotificationRead: (String) -> Unit,
  onUpdateRole: (UserProfile, UserRole) -> Unit,
  onUpdateStatus: (String, AccountStatus) -> Unit,
  onSaveSettings: (AcademySettings) -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
  onOpenAppCustomization: () -> Unit,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  val role = actor.roleEnum()
  val isGm = role == UserRole.GENERAL_MANAGER

  var annTitle by remember { mutableStateOf("") }
  var annBody by remember { mutableStateOf("") }
  var annCategory by remember { mutableStateOf(AnnouncementCategory.COMPETITION) }

  var annualFee by remember(settings.annualFeeMad) { mutableStateOf(settings.annualFeeMad.toInt().toString()) }
  var monthlyFee by remember(settings.monthlyFeeMad) { mutableStateOf(settings.monthlyFeeMad.toInt().toString()) }
  var graceHours by remember(settings.offlineGraceHours) { mutableStateOf(settings.offlineGraceHours.toString()) }
  var facialEnabled by remember(settings.facialAccessEnabled) { mutableStateOf(settings.facialAccessEnabled) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Profile, Language & Sign Out Card
    item {
      WolfCard(highlighted = true) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(actor.displayName, style = MaterialTheme.typography.titleLarge, color = palette.primaryText)
            Text(actor.email, style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
            Spacer(Modifier.height(4.dp))
            StatusBadge(if (lang == AppLanguage.AR) role.arLabel else role.enLabel, BadgeTone.GOLD)
          }
          OutlinedButton(onClick = onToggleLanguage) {
            Text(if (lang == AppLanguage.AR) "English (LTR)" else "العربية (RTL)", color = palette.accentBright)
          }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
          onClick = onSignOut,
          modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = WolfCrimson)
          Spacer(Modifier.width(8.dp))
          Text(tr("تسجيل الخروج الآمن", "Secure Sign Out"), color = WolfCrimson, fontWeight = FontWeight.Bold)
        }
      }
    }

    // Notifications Center
    item {
      SectionHeader(title = tr("مركز الإشعارات", "Notification Inbox"), icon = Icons.Filled.Notifications)
    }
    if (notifications.isEmpty()) {
      item {
        WolfCard {
          Text(tr("لا توجد إشعارات جديدة.", "No notifications yet."), color = palette.secondaryText)
        }
      }
    } else {
      items(notifications.take(5), key = { it.id }) { n ->
        WolfCard(highlighted = !n.readFlag) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(n.title, style = MaterialTheme.typography.titleMedium, color = palette.accentBright)
              Text(n.body, style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
            }
            if (!n.readFlag) {
              OutlinedButton(onClick = { onMarkNotificationRead(n.id) }) {
                Text(tr("تمت القراءة", "Mark Read"), color = palette.accentBright)
              }
            }
          }
        }
      }
    }

    // Staff Announcements Publisher
    if (role.isStaff) {
      item {
        SectionHeader(title = tr("نشر إعلان أو بطولة", "Publish Announcement / Competition"), icon = Icons.Filled.Campaign)
        WolfCard {
          OutlinedTextField(annTitle, { annTitle = it }, label = { Text(tr("عنوان الإعلان", "Title")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(annBody, { annBody = it }, label = { Text(tr("التفاصيل", "Details")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AnnouncementCategory.entries.forEach { c ->
              FilterChip(selected = annCategory == c, onClick = { annCategory = c }, label = { Text(c.name) })
            }
          }
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = {
              if (annTitle.isNotBlank() && annBody.isNotBlank()) {
                onPublishAnnouncement(annTitle, annBody, annCategory)
                annTitle = ""
                annBody = ""
              }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Text(tr("نشر الإعلان", "Publish"), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    // General Manager Only: App Customization + RBAC + Settings
    if (isGm) {
      item {
        SectionHeader(
          title = tr("لوحة المدير العام — ضبط التطبيق", "Admin Dashboard — App Customization"),
          icon = Icons.Filled.Palette,
        )
        WolfCard(highlighted = true) {
          Text(
            text = tr("ضبط التطبيق – App Customization", "ضبط التطبيق – App Customization"),
            style = MaterialTheme.typography.titleMedium,
            color = palette.accentBright,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = tr(
              "تخصيص الهوية البصرية، الشعار، الألوان، شاشة البداية، وإدارة التخصصات والأحزمة والأسعار والمجموعات والمستخدمين يدوياً.",
              "Customize academy identity, logo, colors, theme, splash artwork, and manually manage categories, belts, fees, groups, schedules & users.",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryText,
          )
          Spacer(Modifier.height(12.dp))
          Button(
            onClick = onOpenAppCustomization,
            modifier = Modifier.fillMaxWidth().testTag("open_app_customization_button"),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Icon(Icons.Filled.Palette, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(tr("فتح ضبط التطبيق – App Customization", "Open ضبط التطبيق – App Customization"), fontWeight = FontWeight.Bold)
          }
        }
      }

      item {
        SectionHeader(
          title = tr("إدارة الأدوار والصلاحيات (المدير العام فقط)", "Role & Access Control (GM Only)"),
          icon = Icons.Filled.AdminPanelSettings,
        )
      }
      items(users, key = { it.userId }) { u ->
        WolfCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(u.displayName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text(u.email, style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
            }
            StatusBadge(u.role, BadgeTone.GOLD)
          }
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(UserRole.FINANCIAL_ADMIN, UserRole.ACADEMY_ADMIN, UserRole.COACH, UserRole.ATHLETE).forEach { r ->
              FilterChip(
                selected = u.role == r.name,
                onClick = { onUpdateRole(u, r) },
                label = { Text(r.name.substringBefore("_")) },
              )
            }
          }
          if (u.userId != actor.userId) {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
              onClick = {
                val next = if (u.accountStatus == AccountStatus.ACTIVE.name) AccountStatus.SUSPENDED else AccountStatus.ACTIVE
                onUpdateStatus(u.userId, next)
              },
            ) {
              Text(
                if (u.accountStatus == AccountStatus.ACTIVE.name) tr("تعليق الحساب", "Suspend Account") else tr("تفعيل الحساب", "Activate Account"),
                color = if (u.accountStatus == AccountStatus.ACTIVE.name) WolfCrimson else palette.accentBright,
              )
            }
          }
        }
      }

      // Academy Settings
      item {
        SectionHeader(title = tr("إعدادات الأكاديمية والتسعيرة", "Academy Policy & Pricing"), icon = Icons.Filled.Settings)
        WolfCard {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(annualFee, { annualFee = it.filter(Char::isDigit) }, label = { Text(tr("الانخراط السنوي", "Annual MAD")) }, modifier = Modifier.weight(1f))
            OutlinedTextField(monthlyFee, { monthlyFee = it.filter(Char::isDigit) }, label = { Text(tr("الشهري", "Monthly MAD")) }, modifier = Modifier.weight(1f))
          }
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(graceHours, { graceHours = it.filter(Char::isDigit) }, label = { Text(tr("ساعات الدخول المحلي دون إنترنت", "Offline Gate Cache (Hours)")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("تفعيل بوابة التعرف على الوجه (بعد استيفاء CNDP)", "Enable Facial Recognition Gate (CNDP)"), color = palette.primaryText, modifier = Modifier.weight(1f))
            Switch(checked = facialEnabled, onCheckedChange = { facialEnabled = it })
          }
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = {
              onSaveSettings(
                settings.copy(
                  annualFeeMad = annualFee.toDoubleOrNull() ?: settings.annualFeeMad,
                  monthlyFeeMad = monthlyFee.toDoubleOrNull() ?: settings.monthlyFeeMad,
                  offlineGraceHours = (graceHours.toLongOrNull() ?: settings.offlineGraceHours).coerceIn(0L, 720L),
                  facialAccessEnabled = facialEnabled,
                )
              )
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Text(tr("حفظ الإعدادات", "Save Settings"), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    if (role.isAdminLevel && auditLogs.isNotEmpty()) {
      item {
        SectionHeader(title = tr("سجل التدقيق الإداري", "Administrative Audit Trail"), icon = Icons.Filled.AdminPanelSettings)
      }
      items(auditLogs.take(10), key = { it.id }) { a ->
        WolfCard {
          Text("${a.action} • ${a.targetCollection}", style = MaterialTheme.typography.titleMedium, color = palette.accentBright)
          Text("${a.actorName} (${a.actorRole}): ${a.details}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}
