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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.CheckInMethod
import com.example.model.Discipline
import com.example.model.Member
import com.example.model.SessionStatus
import com.example.model.TrainingGroup
import com.example.model.TrainingSession
import com.example.model.UiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyAcademyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.WolfCard
import com.example.ui.theme.WolfCrimson
import com.example.viewmodel.AcademyViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrainingAndAttendanceScreen(viewModel: AcademyViewModel) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val groupsState by viewModel.trainingGroupsState.collectAsStateWithLifecycle()
  val sessionsState by viewModel.trainingSessionsState.collectAsStateWithLifecycle()
  val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
  val membersState by viewModel.membersState.collectAsStateWithLifecycle()

  val actor = (profileState as? UiState.Success)?.data ?: viewModel.currentActor()
  val role = actor.roleEnum()
  val groups = (groupsState as? UiState.Success)?.data ?: emptyList()
  val sessions = (sessionsState as? UiState.Success)?.data ?: emptyList()
  val attendance = (attendanceState as? UiState.Success)?.data ?: emptyList()
  val members = (membersState as? UiState.Success)?.data ?: emptyList()

  var tabIdx by remember { mutableIntStateOf(0) }

  Column(modifier = Modifier.fillMaxSize()) {
    TabRow(
      selectedTabIndex = tabIdx,
      containerColor = palette.secondarySurface,
      contentColor = palette.accentBright,
    ) {
      Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text(tr("البرنامج", "Calendar")) })
      Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text(tr("الحضور", "Attendance")) })
      Tab(selected = tabIdx == 2, onClick = { tabIdx = 2 }, text = { Text(tr("الأفواج", "Groups")) })
    }

    when (tabIdx) {
      0 ->
        CalendarScheduleTab(
          isStaff = role.isStaff,
          actorName = actor.displayName,
          actorUid = actor.userId,
          groups = groups,
          sessions = sessions,
          onCreateSession = { session ->
            viewModel.createTrainingSession(
              session,
              trStatic(lang, "تمت برمجة الحصة وإشعار الرياضيين", "Session scheduled and athletes notified"),
            )
          },
          onCancelSession = { session ->
            viewModel.updateSessionStatus(
              session,
              SessionStatus.CANCELLED,
              trStatic(lang, "تم إلغاء الحصة وإرسال إشعار", "Session cancelled and athletes notified"),
            )
          },
        )
      1 ->
        AttendanceTab(
          isStaff = role.isStaff,
          sessions = sessions,
          members = members,
          attendance = attendance,
          onMarkAttendance = { s, m, status, method, note, existing ->
            viewModel.markAttendance(
              s,
              m,
              status,
              method,
              note,
              existing,
              trStatic(lang, "تم تسجيل الحضور في السجل", "Attendance saved"),
            )
          },
        )
      2 ->
        TrainingGroupsTab(
          isStaff = role.isStaff,
          actorUid = actor.userId,
          actorName = actor.displayName,
          groups = groups,
          onCreateGroup = { grp ->
            viewModel.createTrainingGroup(
              grp,
              trStatic(lang, "تم إنشاء الفوج التدريبي", "Training group created"),
            )
          },
        )
    }
  }
}

@Composable
private fun CalendarScheduleTab(
  isStaff: Boolean,
  actorName: String,
  actorUid: String,
  groups: List<TrainingGroup>,
  sessions: List<TrainingSession>,
  onCreateSession: (TrainingSession) -> Unit,
  onCancelSession: (TrainingSession) -> Unit,
) {
  val palette = wolfColors()
  var viewFilter by remember { mutableStateOf("WEEKLY") }
  var title by remember { mutableStateOf("Wushu Sanda Sparring") }
  var location by remember { mutableStateOf("Main Tatami Hall A") }
  var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
  var startTime by remember { mutableStateOf("18:30") }
  var endTime by remember { mutableStateOf("20:00") }
  var recurring by remember { mutableStateOf(true) }
  var showCreateForm by remember { mutableStateOf(false) }

  val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  val filteredSessions =
    when (viewFilter) {
      "DAILY" -> sessions.filter { it.sessionDate == today }
      "GROUP" -> sessions.sortedBy { it.groupName }
      else -> sessions
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = tr("رزنامة الحصص التدريبية", "Training Schedule"),
        subtitle = tr("عرض يومي، أسبوعي، شهري وحسب الفوج", "Daily, Weekly, Monthly & Group views"),
        icon = Icons.Filled.CalendarMonth,
        trailing =
          if (isStaff) {
            {
              OutlinedButton(onClick = { showCreateForm = !showCreateForm }) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr("حصة جديدة", "Add"), color = palette.accentBright)
              }
            }
          } else null,
      )
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
          "DAILY" to tr("اليوم", "Daily"),
          "WEEKLY" to tr("الأسبوع", "Weekly"),
          "MONTHLY" to tr("الشهر", "Monthly"),
          "GROUP" to tr("الفوج", "Group"),
        ).forEach { (key, label) ->
          FilterChip(selected = viewFilter == key, onClick = { viewFilter = key }, label = { Text(label) })
        }
      }
    }

    if (isStaff && showCreateForm) {
      item {
        WolfCard(highlighted = true) {
          OutlinedTextField(title, { title = it }, label = { Text(tr("عنوان الحصة", "Session Title")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(location, { location = it }, label = { Text(tr("القاعة / المكان", "Training Hall")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(date, { date = it }, label = { Text(tr("التاريخ", "Date")) }, modifier = Modifier.weight(1f))
            OutlinedTextField(startTime, { startTime = it }, label = { Text(tr("من", "Start")) }, modifier = Modifier.weight(0.6f))
            OutlinedTextField(endTime, { endTime = it }, label = { Text(tr("إلى", "End")) }, modifier = Modifier.weight(0.6f))
          }
          Spacer(Modifier.height(8.dp))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(tr("حصة أسبوعية متكررة", "Recurring Weekly Session"), color = palette.primaryText)
            Switch(checked = recurring, onCheckedChange = { recurring = it })
          }
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = {
              val grp = groups.firstOrNull()
              onCreateSession(
                TrainingSession(
                  groupId = grp?.id ?: "grp_wushu_sanda",
                  groupName = grp?.nameEn ?: "Wushu Sanda Seniors",
                  title = title,
                  discipline = grp?.discipline ?: Discipline.WUSHU_SANDA.name,
                  coachUid = actorUid,
                  coachName = actorName,
                  location = location,
                  dayOfWeek = 1L,
                  sessionDate = date,
                  startTime = startTime,
                  endTime = endTime,
                  skillLevel = grp?.skillLevel ?: "All Levels",
                  maxParticipants = grp?.maxParticipants ?: 25L,
                  recurring = recurring,
                  sessionStatus = SessionStatus.SCHEDULED.name,
                )
              )
              showCreateForm = false
            },
            modifier = Modifier.fillMaxWidth().testTag("create_session_button"),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Text(tr("حفظ وإشعار الأعضاء", "Schedule & Notify"), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    if (filteredSessions.isEmpty()) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.CalendarMonth,
          title = tr("لا توجد حصص مبرمجة", "No Sessions Scheduled"),
          message = tr("ستظهر الحصص التدريبية هنا فور برمجتها.", "Scheduled martial arts classes will appear here."),
        )
      }
    } else {
      items(filteredSessions, key = { it.id }) { s ->
        WolfCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(s.title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text("${s.sessionDate} • ${s.startTime} - ${s.endTime} • ${s.location}", style = MaterialTheme.typography.bodyMedium, color = palette.accentBright)
              Text("${s.groupName} • ${tr("المدرب", "Coach")}: ${s.coachName}", style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
            }
            StatusBadge(
              s.sessionStatus,
              when (s.sessionStatus) {
                "SCHEDULED" -> BadgeTone.SUCCESS
                "CANCELLED" -> BadgeTone.DANGER
                else -> BadgeTone.NEUTRAL
              },
            )
          }
          if (isStaff && s.sessionStatus == SessionStatus.SCHEDULED.name) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { onCancelSession(s) }) {
              Text(tr("إلغاء الحصة وإشعار الأعضاء", "Cancel & Notify Members"), color = WolfCrimson)
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun AttendanceTab(
  isStaff: Boolean,
  sessions: List<TrainingSession>,
  members: List<Member>,
  attendance: List<AttendanceRecord>,
  onMarkAttendance: (TrainingSession, Member, AttendanceStatus, CheckInMethod, String?, AttendanceRecord?) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  var selectedSession by remember(sessions) { mutableStateOf(sessions.firstOrNull()) }
  var selectedMethod by remember { mutableStateOf(CheckInMethod.MANUAL_COACH) }
  var correctionNote by remember { mutableStateOf("") }

  val present = attendance.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
  val rate = if (attendance.isEmpty()) 0 else ((present * 100.0) / attendance.size).toInt()

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = tr("تتبع الحضور داخل القاعة", "Session Attendance Tracking"),
        subtitle = tr("دخول البوابة لا يُحتسب حضوراً إلا بتأكيد الحصة • نسبة الحضور: $rate%", "Gate entry is separate from class attendance • Rate: $rate%"),
        icon = Icons.Filled.FactCheck,
      )
    }

    if (isStaff && sessions.isNotEmpty() && members.isNotEmpty()) {
      item {
        WolfCard(highlighted = true) {
          Text(tr("الحصة المختارة", "Selected Session"), style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            sessions.take(3).forEach { s ->
              FilterChip(selected = selectedSession?.id == s.id, onClick = { selectedSession = s }, label = { Text(s.title.take(16)) })
            }
          }
          Spacer(Modifier.height(6.dp))
          Text(tr("طريقة التحقق", "Check-in Method"), style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(CheckInMethod.MANUAL_COACH, CheckInMethod.QR_SESSION, CheckInMethod.NFC_SESSION).forEach { m ->
              FilterChip(
                selected = selectedMethod == m,
                onClick = { selectedMethod = m },
                label = { Text(if (lang == AppLanguage.AR) m.arLabel else m.enLabel) },
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(
            value = correctionNote,
            onValueChange = { correctionNote = it },
            label = { Text(tr("ملاحظة التصحيح / التأخير (اختياري)", "Audit / Correction Note (optional)")) },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      items(members, key = { it.id }) { m ->
        val s = selectedSession ?: return@items
        val existing = attendance.firstOrNull { it.sessionId == s.id && it.memberId == m.id }
        WolfCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(m.fullName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text("${m.membershipNumber} • ${m.trainingCategory}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
            }
            if (existing != null) {
              StatusBadge(existing.status, if (existing.status == "PRESENT") BadgeTone.SUCCESS else BadgeTone.WARNING)
            }
          }
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AttendanceStatus.entries.forEach { st ->
              OutlinedButton(
                onClick = { onMarkAttendance(s, m, st, selectedMethod, correctionNote.ifBlank { null }, existing) },
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  text = if (lang == AppLanguage.AR) st.arLabel else st.enLabel.take(4),
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.accentBright,
                )
              }
            }
          }
        }
      }
    }

    item {
      SectionHeader(title = tr("سجل الحضور الفردي والجماعي", "Attendance History"), icon = Icons.Filled.CheckCircle)
    }

    if (attendance.isEmpty()) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.FactCheck,
          title = tr("لا توجد سجلات حضور بعد", "No Attendance Records Yet"),
          message = tr("تظهر هنا إحصائيات الحضور الفردية والجماعية.", "Individual and group attendance logs will appear here."),
        )
      }
    } else {
      items(attendance.take(20), key = { it.id }) { rec ->
        WolfCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${rec.memberName} • ${rec.sessionTitle}", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text("${rec.attendanceDate} • ${rec.checkInMethod}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
              if (!rec.correctionNote.isNullOrBlank()) {
                Text(tr("تصحيح: ${rec.correctionNote}", "Audit: ${rec.correctionNote}"), style = MaterialTheme.typography.labelSmall, color = palette.accentBright)
              }
            }
            StatusBadge(
              rec.status,
              when (rec.status) {
                "PRESENT" -> BadgeTone.SUCCESS
                "LATE", "EXCUSED" -> BadgeTone.WARNING
                else -> BadgeTone.DANGER
              },
            )
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun TrainingGroupsTab(
  isStaff: Boolean,
  actorUid: String,
  actorName: String,
  groups: List<TrainingGroup>,
  onCreateGroup: (TrainingGroup) -> Unit,
) {
  val palette = wolfColors()
  var nameAr by remember { mutableStateOf("فوج الووشو ساندا - متقدم") }
  var nameEn by remember { mutableStateOf("Wushu Sanda Advanced") }
  var discipline by remember { mutableStateOf(Discipline.WUSHU_SANDA) }
  var level by remember { mutableStateOf("Advanced") }
  var maxCap by remember { mutableStateOf("25") }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = tr("الأفواج التدريبية والتخصصات", "Training Groups & Disciplines"),
        icon = Icons.Filled.Groups,
      )
    }

    if (isStaff) {
      item {
        WolfCard(highlighted = true) {
          OutlinedTextField(nameAr, { nameAr = it }, label = { Text(tr("اسم الفوج بالعربية", "Group Name (Arabic)")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(nameEn, { nameEn = it }, label = { Text(tr("اسم الفوج بالإنجليزية", "Group Name (English)")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(level, { level = it }, label = { Text(tr("المستوى", "Skill Level")) }, modifier = Modifier.weight(1f))
            OutlinedTextField(maxCap, { maxCap = it.filter(Char::isDigit) }, label = { Text(tr("الحد الأقصى", "Max Cap")) }, modifier = Modifier.weight(0.7f))
          }
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Discipline.entries.take(2).forEach { d ->
              FilterChip(selected = discipline == d, onClick = { discipline = d }, label = { Text(d.enLabel) })
            }
          }
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = {
              onCreateGroup(
                TrainingGroup(
                  nameAr = nameAr,
                  nameEn = nameEn,
                  discipline = discipline.name,
                  coachUid = actorUid,
                  coachName = actorName,
                  skillLevel = level,
                  maxParticipants = (maxCap.toLongOrNull() ?: 25L).coerceIn(1L, 200L),
                )
              )
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Text(tr("إنشاء فوج تدريبي", "Create Training Group"), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    items(groups, key = { it.id }) { g ->
      WolfCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${g.nameAr} / ${g.nameEn}", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text("${g.discipline} • ${g.skillLevel} • ${tr("المدرب", "Coach")}: ${g.coachName}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
          }
          StatusBadge("${g.memberCount}/${g.maxParticipants}", BadgeTone.GOLD)
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}
