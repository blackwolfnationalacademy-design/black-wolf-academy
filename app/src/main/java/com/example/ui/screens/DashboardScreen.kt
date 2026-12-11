package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AcademyLogoImage
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.core.wolfBranding
import com.example.core.wolfColors
import com.example.model.AccessLog
import com.example.model.Announcement
import com.example.model.Member
import com.example.model.MembershipStatus
import com.example.model.PaymentRecord
import com.example.model.UiState
import com.example.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyAcademyState
import com.example.ui.components.KpiTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.WolfCard
import com.example.ui.theme.WolfBlack
import com.example.ui.theme.WolfCrimson
import com.example.ui.theme.WolfEmerald
import com.example.viewmodel.AcademyViewModel

@Composable
fun DashboardScreen(
  viewModel: AcademyViewModel,
  onNavigateTab: (String) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  val branding = wolfBranding()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val membersState by viewModel.membersState.collectAsStateWithLifecycle()
  val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
  val accessLogsState by viewModel.accessLogsState.collectAsStateWithLifecycle()
  val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
  val sessionsState by viewModel.trainingSessionsState.collectAsStateWithLifecycle()
  val groupsState by viewModel.trainingGroupsState.collectAsStateWithLifecycle()
  val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
  val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
  val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()

  // Recompute metrics cleanly from live state flows
  val profile = (profileState as? UiState.Success)?.data ?: viewModel.currentActor()
  val role = profile.roleEnum()
  val members = (membersState as? UiState.Success)?.data ?: emptyList()
  val payments = (paymentsState as? UiState.Success)?.data ?: emptyList()
  val logs = (accessLogsState as? UiState.Success)?.data ?: emptyList()
  val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
  val sessions = (sessionsState as? UiState.Success)?.data ?: emptyList()
  val groups = (groupsState as? UiState.Success)?.data ?: emptyList()
  val attendance = (attendanceState as? UiState.Success)?.data ?: emptyList()
  val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
  val users = (allUsersState as? UiState.Success)?.data ?: emptyList()

  val pendingMembers = members.filter { it.membershipStatus == MembershipStatus.PENDING.name }
  val activeCount = members.count { it.membershipStatus == MembershipStatus.ACTIVE.name }
  val expiredCount = members.count { it.membershipStatus == MembershipStatus.EXPIRED.name }
  val insideCount = members.count { it.insideAcademy }
  val collectedMad = payments.filter { it.paymentStatus == "PAID" }.sumOf { it.amount }
  val outstandingMad = payments.filter { it.paymentStatus == "PENDING" }.sumOf { it.amount }
  val grantedCount = logs.count { it.decision == "GRANTED" }
  val deniedCount = logs.count { it.decision == "DENIED" }
  val unreadNotifs = notifications.count { !it.readFlag }
  val presentRate =
    if (attendance.isEmpty()) 0
    else ((attendance.count { it.status == "PRESENT" || it.status == "LATE" } * 100.0) / attendance.size).toInt()

  val welcomeLine =
    if (lang == AppLanguage.AR) branding.welcomeMessageAr.ifBlank { "مرحباً بكم في الأكاديمية الوطنية الذئب الأسود" }
    else branding.welcomeMessageEn.ifBlank { "Welcome to Black Wolf National Academy" }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item { Spacer(Modifier.height(4.dp)) }

    // Hero Identity Card
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
              Brush.linearGradient(listOf(palette.cardElevated, palette.secondarySurface, palette.mainBg))
            )
            .border(1.2.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            .padding(18.dp)
      ) {
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            AcademyLogoImage(
              logoBase64 = branding.logoBase64,
              contentDescription = branding.academyNameEn,
              modifier =
                Modifier.size(56.dp)
                  .clip(CircleShape)
                  .border(1.5.dp, palette.accentBright, CircleShape),
              contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (lang == AppLanguage.AR) "مرحباً، ${profile.displayName}" else "Welcome, ${profile.displayName}",
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = welcomeLine,
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(Modifier.height(4.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(
                  text = if (lang == AppLanguage.AR) role.arLabel else role.enLabel,
                  tone = BadgeTone.GOLD,
                )
                if (unreadNotifs > 0) {
                  Spacer(Modifier.width(8.dp))
                  StatusBadge(
                    text = "$unreadNotifs ${tr("إشعار", "new")}",
                    tone = BadgeTone.INFO,
                  )
                }
              }
            }
          }
          Spacer(Modifier.height(14.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = { onNavigateTab("membership") },
              modifier = Modifier.weight(1f).testTag("dash_btn_membership"),
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(tr("البطاقة الذكية", "Smart Card"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = { onNavigateTab("access") },
              modifier = Modifier.weight(1f).testTag("dash_btn_access"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.DoorFront, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(tr("بوابة الدخول", "Door Access"), color = palette.accentBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
    }

    // Command KPIs for General Manager & Staff, or Personal Summary for Athletes/Parents
    item {
      SectionHeader(
        title = if (role.isStaff) tr("لوحة قيادة المدير العام", "Command Dashboard") else tr("ملخص عضويتي", "My Academy Summary"),
        subtitle = if (lang == AppLanguage.AR) branding.academyNameAr else branding.academyNameEn,
        icon = Icons.Filled.Dashboard,
      )
    }

    if (role.isStaff) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(tr("إجمالي الرياضيين", "Total Athletes"), "${members.size}", Icons.Filled.Groups, BadgeTone.GOLD, Modifier.weight(1f))
            KpiTile(tr("العضويات النشطة", "Active Members"), "$activeCount", Icons.Filled.Verified, BadgeTone.SUCCESS, Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(tr("طلبات قيد المراجعة", "Pending Apps"), "${pendingMembers.size}", Icons.Filled.PendingActions, BadgeTone.WARNING, Modifier.weight(1f))
            KpiTile(tr("عضويات منتهية", "Expired"), "$expiredCount", Icons.Filled.Notifications, BadgeTone.DANGER, Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(tr("المدربون / الأفواج", "Coaches / Groups"), "${users.count { it.role == UserRole.COACH.name }} / ${groups.size}", Icons.Filled.PersonPin, BadgeTone.INFO, Modifier.weight(1f))
            KpiTile(tr("داخل الأكاديمية الآن", "Inside Academy"), "$insideCount", Icons.Filled.DoorFront, BadgeTone.SUCCESS, Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(tr("المحصّل (درهم)", "Collected MAD"), "${collectedMad.toInt()}", Icons.Filled.Payments, BadgeTone.SUCCESS, Modifier.weight(1f))
            KpiTile(tr("مستحقات معلقة", "Outstanding MAD"), "${outstandingMad.toInt()}", Icons.Filled.AccountBalanceWallet, BadgeTone.WARNING, Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(tr("دخول مسموح / مرفوض", "Granted / Denied"), "$grantedCount / $deniedCount", Icons.Filled.Security, BadgeTone.GOLD, Modifier.weight(1f))
            KpiTile(tr("نسبة الحضور / الحصص", "Attend % / Sessions"), "$presentRate% / ${sessions.size}", Icons.Filled.EventAvailable, BadgeTone.INFO, Modifier.weight(1f))
          }
        }
      }
    } else {
      item {
        val myMember = members.firstOrNull()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(
              tr("حالة العضوية", "Membership"),
              myMember?.statusEnum()?.let { if (lang == AppLanguage.AR) it.arLabel else it.enLabel }
                ?: tr("غير مسجل", "Not Registered"),
              Icons.Filled.Badge,
              if (myMember?.membershipStatus == MembershipStatus.ACTIVE.name) BadgeTone.SUCCESS else BadgeTone.WARNING,
              Modifier.weight(1f),
            )
            KpiTile(
              tr("الحزام / المستوى", "Belt Rank"),
              myMember?.beltLevel ?: "-",
              Icons.Filled.EmojiEvents,
              BadgeTone.GOLD,
              Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(tr("الحصص المبرمجة", "Upcoming Sessions"), "${sessions.count { it.sessionStatus == "SCHEDULED" }}", Icons.Filled.EventAvailable, BadgeTone.INFO, Modifier.weight(1f))
            KpiTile(tr("مستحقاتي (درهم)", "Balance Due (MAD)"), "${outstandingMad.toInt()}", Icons.Filled.Payments, if (outstandingMad > 0) BadgeTone.WARNING else BadgeTone.SUCCESS, Modifier.weight(1f))
          }
        }
      }
    }

    // Pending Registration Approval Queue (Admins only)
    if (role.isAdminLevel && pendingMembers.isNotEmpty()) {
      item {
        SectionHeader(
          title = tr("طلبات الانخراط الجديدة", "Pending Registrations"),
          icon = Icons.Filled.HowToReg,
        )
      }
      items(pendingMembers.take(4), key = { it.id }) { member ->
        PendingMemberApprovalRow(
          member = member,
          onApprove = {
            viewModel.updateMembershipStatus(
              member,
              MembershipStatus.ACTIVE,
              trStaticMessage(lang, "تم تفعيل عضوية ${member.fullName}", "Activated ${member.fullName}"),
            )
          },
          onReject = {
            viewModel.updateMembershipStatus(
              member,
              MembershipStatus.INACTIVE,
              trStaticMessage(lang, "تم رفض الطلب", "Registration rejected"),
            )
          },
        )
      }
    }

    // Announcements & Competitions
    item {
      SectionHeader(
        title = tr("إعلانات الأكاديمية والبطولات", "Academy & Competition Notices"),
        icon = Icons.Filled.EmojiEvents,
        trailing = {
          Text(
            text = tr("الكل", "View All"),
            style = MaterialTheme.typography.labelLarge,
            color = palette.accentBright,
            modifier = Modifier.clickable { onNavigateTab("comms") }.padding(6.dp),
          )
        },
      )
    }

    if (announcements.isEmpty()) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.EmojiEvents,
          title = tr("لا توجد إعلانات حالياً", "No Announcements Yet"),
          message = tr("ستظهر هنا إعلانات البطولات والتدريبات الجديدة.", "Competition and schedule announcements will appear here."),
        )
      }
    } else {
      items(announcements.take(3), key = { it.id }) { ann ->
        AnnouncementPreviewCard(ann)
      }
    }

    // Recent Financial & Door Access Logs (Staff)
    if (role.isStaff && logs.isNotEmpty()) {
      item {
        SectionHeader(
          title = tr("آخر حركات بوابة الدخول", "Recent Door Access Events"),
          icon = Icons.Filled.DoorFront,
        )
      }
      items(logs.take(4), key = { it.id }) { log ->
        AccessLogMiniRow(log)
      }
    }

    if ((role.isFinancialLevel || role.isAdminLevel) && payments.isNotEmpty()) {
      item {
        SectionHeader(
          title = tr("أحدث المعاملات المالية", "Recent Financial Transactions"),
          icon = Icons.Filled.Payments,
        )
      }
      items(payments.take(3), key = { it.id }) { p ->
        PaymentMiniRow(p)
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}

private fun trStaticMessage(lang: AppLanguage, ar: String, en: String): String =
  if (lang == AppLanguage.AR) ar else en

@Composable
private fun PendingMemberApprovalRow(
  member: Member,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  val palette = wolfColors()
  WolfCard(highlighted = true) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(member.fullName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
        Text(
          "${member.membershipNumber} • ${member.trainingCategory} (${member.beltLevel})",
          style = MaterialTheme.typography.bodyMedium,
          color = palette.secondaryText,
        )
      }
      StatusBadge(tr("قيد المراجعة", "Pending"), BadgeTone.WARNING)
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = onApprove,
        modifier = Modifier.weight(1f),
        colors = ButtonDefaults.buttonColors(containerColor = WolfEmerald, contentColor = WolfBlack),
        shape = RoundedCornerShape(10.dp),
      ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("موافقة وتفعيل", "Approve"))
      }
      OutlinedButton(
        onClick = onReject,
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(10.dp),
      ) {
        Icon(Icons.Filled.Close, contentDescription = null, tint = WolfCrimson, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("رفض", "Reject"), color = WolfCrimson)
      }
    }
  }
}

@Composable
private fun AnnouncementPreviewCard(ann: Announcement) {
  val palette = wolfColors()
  WolfCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(ann.title, style = MaterialTheme.typography.titleMedium, color = palette.accentBright, modifier = Modifier.weight(1f))
      Spacer(Modifier.width(8.dp))
      StatusBadge(ann.category, BadgeTone.INFO)
    }
    Spacer(Modifier.height(6.dp))
    Text(ann.body, style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
    Spacer(Modifier.height(6.dp))
    Text(ann.authorName, style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
  }
}

@Composable
private fun AccessLogMiniRow(log: AccessLog) {
  val palette = wolfColors()
  val granted = log.decision == "GRANTED"
  WolfCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("${log.memberName} (${log.membershipNumber})", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
        Text("${log.accessMethod} • ${log.eventDirection} • ${log.reason}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
      }
      Spacer(Modifier.width(8.dp))
      StatusBadge(
        text = if (granted) tr("مسموح", "GRANTED") else tr("مرفوض", "DENIED"),
        tone = if (granted) BadgeTone.SUCCESS else BadgeTone.DANGER,
      )
    }
  }
}

@Composable
private fun PaymentMiniRow(p: PaymentRecord) {
  val palette = wolfColors()
  WolfCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(p.memberName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
        Text("${p.transactionCode} • ${p.category} • ${p.paymentMethod}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
      }
      Spacer(Modifier.width(8.dp))
      Column(horizontalAlignment = Alignment.End) {
        Text("${p.amount} ${p.currency}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.accentBright)
        StatusBadge(
          p.paymentStatus,
          when (p.paymentStatus) {
            "PAID" -> BadgeTone.SUCCESS
            "PENDING" -> BadgeTone.WARNING
            else -> BadgeTone.DANGER
          },
        )
      }
    }
  }
}
