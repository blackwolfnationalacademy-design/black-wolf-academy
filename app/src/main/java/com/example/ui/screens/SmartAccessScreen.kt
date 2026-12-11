package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AcademyQrCodeView
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.NfcHardwareBridge
import com.example.core.QrMatrixGenerator
import com.example.core.tr
import com.example.core.trStatic
import com.example.core.wolfColors
import com.example.model.AcademySettings
import com.example.model.AccessDevice
import com.example.model.AccessLog
import com.example.model.AccessMethod
import com.example.model.DeviceType
import com.example.model.HardwareStatus
import com.example.model.Member
import com.example.model.UiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyAcademyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.WolfCard
import com.example.ui.theme.WolfAmber
import com.example.ui.theme.WolfCrimson
import com.example.ui.theme.WolfEmerald
import com.example.viewmodel.AcademyViewModel
import kotlinx.coroutines.delay

@Composable
fun SmartAccessScreen(
  viewModel: AcademyViewModel,
  lastScannedNfcUid: String?,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val membersState by viewModel.membersState.collectAsStateWithLifecycle()
  val logsState by viewModel.accessLogsState.collectAsStateWithLifecycle()
  val devicesState by viewModel.accessDevicesState.collectAsStateWithLifecycle()
  val settingsState by viewModel.academySettingsState.collectAsStateWithLifecycle()

  val actor = (profileState as? UiState.Success)?.data ?: viewModel.currentActor()
  val role = actor.roleEnum()
  val members = (membersState as? UiState.Success)?.data ?: emptyList()
  val logs = (logsState as? UiState.Success)?.data ?: emptyList()
  val devices = (devicesState as? UiState.Success)?.data ?: emptyList()
  val settings = (settingsState as? UiState.Success)?.data ?: AcademySettings()

  var tabIdx by remember { mutableIntStateOf(0) }

  Column(modifier = Modifier.fillMaxSize()) {
    TabRow(
      selectedTabIndex = tabIdx,
      containerColor = palette.secondarySurface,
      contentColor = palette.accentBright,
    ) {
      Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text(tr("تصريح الدخول", "Mobile Pass")) })
      Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text(tr("بوابة الأبواب والوجه", "Door & Biometrics")) })
      Tab(selected = tabIdx == 2, onClick = { tabIdx = 2 }, text = { Text(tr("سجل الدخول", "Access Logs")) })
    }

    when (tabIdx) {
      0 ->
        MobileAccessPassTab(
          member = members.firstOrNull(),
          lastScannedNfcUid = lastScannedNfcUid,
          offlineGraceHours = settings.offlineGraceHours,
        )
      1 ->
        DoorAndHardwareTab(
          isStaff = role.isStaff,
          isAdmin = role.isAdminLevel,
          members = members,
          devices = devices,
          settings = settings,
          onEvaluateAccess = { member, method, dir, offline, override, token ->
            viewModel.evaluateDoorAccess(
              member = member,
              method = method,
              direction = dir,
              entranceId = "GATE-MAIN-01",
              deviceId = devices.firstOrNull()?.deviceName ?: "NFC-READER-01",
              offlineMode = offline,
              presentedQrToken = token,
              isAdminOverride = override,
            )
          },
          onRegisterDevice = { dev ->
            viewModel.registerAccessDevice(
              dev,
              trStatic(lang, "تم حفظ جهاز التحكم", "Access device registered"),
            )
          },
          onUpdateFacialConsent = { m, consent ->
            viewModel.updateFacialConsent(
              m,
              consent,
              trStatic(lang, "تم تحديث موافقة القانون 09-08", "CNDP biometric consent updated"),
            )
          },
        )
      2 -> AccessHistoryTab(logs = logs)
    }
  }
}

@Composable
private fun MobileAccessPassTab(
  member: Member?,
  lastScannedNfcUid: String?,
  offlineGraceHours: Long,
) {
  val context = LocalContext.current
  val palette = wolfColors()
  val nfcCapability = remember(context) { NfcHardwareBridge.inspectCapability(context) }

  var nowSeconds by remember { mutableLongStateOf(System.currentTimeMillis() / 1000L) }
  LaunchedEffect(Unit) {
    while (true) {
      nowSeconds = System.currentTimeMillis() / 1000L
      delay(1000L)
    }
  }
  val windowEpoch = nowSeconds / 30L
  val remainingSec = (30L - (nowSeconds % 30L)).toInt()
  val progress = remainingSec / 30f

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SectionHeader(
        title = tr("تصريح الدخول الديناميكي", "Dynamic Anti-Replay Pass"),
        subtitle = tr("يتجدد الرمز كل 30 ثانية لمنع إعادة استخدام لقطات الشاشة", "Token rotates every 30s to prevent screenshot reuse"),
        icon = Icons.Filled.QrCode2,
      )
    }

    if (member == null) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.QrCode2,
          title = tr("لا يوجد ملف عضوية مرتبط", "No Linked Athlete Profile"),
          message = tr("سجل عضويتك لتفعيل رمز الدخول الذكي QR و NFC.", "Register an athlete profile to activate dynamic QR & NFC passes."),
        )
      }
    } else {
      val token = QrMatrixGenerator.computeDynamicToken(member.qrTokenSeed, member.id, windowEpoch)
      item {
        WolfCard(highlighted = true) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(member.fullName, style = MaterialTheme.typography.titleLarge, color = palette.primaryText)
            Text(member.membershipNumber, style = MaterialTheme.typography.titleMedium, color = palette.accentBright)
            Spacer(Modifier.height(14.dp))
            AcademyQrCodeView(payload = token, modifier = Modifier.size(190.dp))
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier.fillMaxWidth().height(6.dp),
              color = palette.accentBright,
              trackColor = palette.secondarySurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = tr("صالح لمدة $remainingSec ثانية • الرمز: ${token.takeLast(8)}", "Valid for ${remainingSec}s • Token: ${token.takeLast(8)}"),
              style = MaterialTheme.typography.labelSmall,
              color = palette.secondaryText,
            )
          }
        }
      }
    }

    item {
      WolfCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Nfc, contentDescription = null, tint = palette.accentBright)
          Spacer(Modifier.width(10.dp))
          Text(tr("حالة مستشعر NFC في الهاتف", "Device NFC Hardware Status"), style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          StatusBadge(
            text = if (nfcCapability.hardwareSupported) tr("NFC مدعوم", "NFC Supported") else tr("NFC غير متوفر بالجهاز", "No NFC Hardware"),
            tone = if (nfcCapability.hardwareSupported) BadgeTone.SUCCESS else BadgeTone.WARNING,
          )
          if (nfcCapability.hardwareSupported) {
            StatusBadge(
              text = if (nfcCapability.adapterEnabled) tr("مفعّل", "Enabled") else tr("معطّل", "Disabled"),
              tone = if (nfcCapability.adapterEnabled) BadgeTone.SUCCESS else BadgeTone.DANGER,
            )
          }
        }
        if (!lastScannedNfcUid.isNullOrBlank()) {
          Spacer(Modifier.height(8.dp))
          Text(
            text = tr("آخر بطاقة مقروءة: $lastScannedNfcUid", "Last Read NFC Tag UID: $lastScannedNfcUid"),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.accentBright,
          )
        }
        Spacer(Modifier.height(6.dp))
        Text(
          text = tr(
            "سياسة العمل دون إنترنت: مخزون محلي آمن حتى $offlineGraceHours ساعة للأبواب المتوافقة.",
            "Offline Access Policy: Local authorization cache valid up to ${offlineGraceHours}h on compatible gate controllers.",
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = palette.secondaryText,
        )
      }
    }
  }
}

@Composable
private fun DoorAndHardwareTab(
  isStaff: Boolean,
  isAdmin: Boolean,
  members: List<Member>,
  devices: List<AccessDevice>,
  settings: AcademySettings,
  onEvaluateAccess: (Member, AccessMethod, String, Boolean, Boolean, String?) -> Unit,
  onRegisterDevice: (AccessDevice) -> Unit,
  onUpdateFacialConsent: (Member, Boolean) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  var selectedMember by remember(members) { mutableStateOf(members.firstOrNull()) }
  var selectedMethod by remember { mutableStateOf(AccessMethod.NFC_CARD) }
  var direction by remember { mutableStateOf("ENTRY") }
  var offlineMode by remember { mutableStateOf(false) }
  var devName by remember { mutableStateOf("Main Dojo Gate NFC-01") }
  var devEntrance by remember { mutableStateOf("Main Entrance") }
  var devType by remember { mutableStateOf(DeviceType.NFC_READER) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Fire Safety & Hardware Compliance Banner (Mandatory per Spec Section 6F)
    item {
      WolfCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Warning, contentDescription = null, tint = WolfAmber)
          Spacer(Modifier.width(10.dp))
          Text(tr("السلامة والطوارئ ومطابقة العتاد", "Fire Safety & Hardware Testing Notice"), style = MaterialTheme.typography.titleMedium, color = WolfAmber)
        }
        Spacer(Modifier.height(6.dp))
        Text(
          text = tr(
            "مخرج الطوارئ والحريق يعمل ميكانيكياً بشكل مستقل تماماً عن التطبيق (Fail-Safe). تفعيل القفل الإلكتروني والوجه يتطلب ربط واختبار الأجهزة الفعلية ميدانياً.",
            "Emergency fire exits operate mechanically independent of this app (Fail-Safe). Physical door relays and facial terminals require field hardware testing before live activation.",
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = palette.secondaryText,
        )
      }
    }

    if (isStaff && members.isNotEmpty()) {
      item {
        SectionHeader(
          title = tr("فحص وتسجيل عبور البوابة", "Entrance Access Verification"),
          subtitle = tr("التحقق من الهوية، صلاحية العضوية، الأداء وبطاقة NFC", "Verifies identity, membership, balance & credential rules"),
          icon = Icons.Filled.DoorFront,
        )
      }

      item {
        WolfCard(highlighted = true) {
          Text(tr("اختر العضو", "Select Athlete"), style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            members.take(4).forEach { m ->
              FilterChip(
                selected = selectedMember?.id == m.id,
                onClick = { selectedMember = m },
                label = { Text(m.fullName.substringBefore(" ")) },
              )
            }
          }

          Spacer(Modifier.height(8.dp))
          Text(tr("وسيلة الدخول", "Access Method"), style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(AccessMethod.NFC_CARD, AccessMethod.MOBILE_QR, AccessMethod.FACIAL_TERMINAL).forEach { method ->
              FilterChip(
                selected = selectedMethod == method,
                onClick = { selectedMethod = method },
                label = { Text(if (lang == AppLanguage.AR) method.arLabel else method.enLabel) },
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(selected = direction == "ENTRY", onClick = { direction = "ENTRY" }, label = { Text(tr("دخول", "ENTRY")) })
              FilterChip(selected = direction == "EXIT", onClick = { direction = "EXIT" }, label = { Text(tr("خروج", "EXIT")) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(tr("وضع محلي", "Offline"), style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
              Spacer(Modifier.width(6.dp))
              Switch(checked = offlineMode, onCheckedChange = { offlineMode = it })
            }
          }

          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                val target = selectedMember ?: return@Button
                val token =
                  if (selectedMethod == AccessMethod.MOBILE_QR) {
                    QrMatrixGenerator.computeDynamicToken(target.qrTokenSeed, target.id, System.currentTimeMillis() / 30_000L)
                  } else null
                onEvaluateAccess(target, selectedMethod, direction, offlineMode, false, token)
              },
              modifier = Modifier.weight(1f).testTag("evaluate_access_button"),
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
              Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(tr("تحقق وتسجيل", "Verify & Log"), fontWeight = FontWeight.Bold)
            }
            if (isAdmin) {
              OutlinedButton(
                onClick = {
                  val target = selectedMember ?: return@OutlinedButton
                  onEvaluateAccess(target, AccessMethod.ADMIN_OVERRIDE, direction, offlineMode, true, null)
                },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, WolfAmber),
              ) {
                Text(tr("تجاوز إداري", "Admin Override"), color = WolfAmber)
              }
            }
          }
        }
      }
    }

    // CNDP Law 09-08 Biometric Consent Section
    item {
      SectionHeader(
        title = tr("حماية المعطيات البيومترية (القانون 09-08)", "CNDP Biometric Consent (Law 09-08)"),
        subtitle = tr("لا يتم تفعيل التعرف على الوجه إلا بموافقة صريحة وتخزين مشفر", "Facial access requires explicit consent & encrypted terminal templates"),
        icon = Icons.Filled.Face,
      )
    }

    val consentTarget = selectedMember ?: members.firstOrNull()
    if (consentTarget != null) {
      item {
        WolfCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(consentTarget.fullName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text(
                tr(
                  "بوابة الوجه على مستوى الأكاديمية: ${if (settings.facialAccessEnabled) "مفعلة" else "قيد الانتظار القانوني/العتادي"}",
                  "Academy Facial Gate: ${if (settings.facialAccessEnabled) "Enabled" else "Pending Legal & Hardware Setup"}",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText,
              )
            }
            StatusBadge(
              text = if (consentTarget.biometricConsentGiven) tr("موافق", "Consented") else tr("غير موافق", "No Consent"),
              tone = if (consentTarget.biometricConsentGiven) BadgeTone.SUCCESS else BadgeTone.WARNING,
            )
          }
          Spacer(Modifier.height(10.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
              checked = consentTarget.biometricConsentGiven,
              onCheckedChange = { checked -> onUpdateFacialConsent(consentTarget, checked) },
            )
            Text(
              text = tr(
                "أوافق بصفتي العضو/الولي على معالجة القالب البيومتري وفق القانون المغربي 09-08 مع حق الإلغاء والحذف في أي وقت.",
                "I grant explicit consent for encrypted facial template processing under Moroccan Law 09-08 (CNDP), with right to revoke anytime.",
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = palette.primaryText,
            )
          }
        }
      }
    }

    // Hardware Devices Registry (Admin)
    if (isAdmin) {
      item {
        SectionHeader(
          title = tr("الأجهزة والبوابات المسجلة", "Registered Access Hardware"),
          icon = Icons.Filled.Router,
        )
      }
      item {
        WolfCard {
          OutlinedTextField(devName, { devName = it }, label = { Text(tr("اسم الجهاز", "Device Name")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(devEntrance, { devEntrance = it }, label = { Text(tr("المدخل", "Entrance")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeviceType.entries.forEach { t ->
              FilterChip(selected = devType == t, onClick = { devType = t }, label = { Text(t.name.substringBefore("_")) })
            }
          }
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = {
              onRegisterDevice(
                AccessDevice(
                  deviceName = devName,
                  entranceName = devEntrance,
                  deviceType = devType.name,
                  hardwareStatus = HardwareStatus.OFFLINE_CACHE.name,
                  firmwareVersion = "BWA-CTRL-1.0",
                )
              )
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Text(tr("تسجيل جهاز دخول", "Register Hardware Controller"), fontWeight = FontWeight.Bold)
          }
        }
      }
      items(devices, key = { it.id }) { d ->
        WolfCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
              Text(d.deviceName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text("${d.entranceName} • ${d.deviceType} • FW ${d.firmwareVersion}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
            }
            StatusBadge(d.hardwareStatus, BadgeTone.INFO)
          }
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun AccessHistoryTab(logs: List<AccessLog>) {
  val palette = wolfColors()
  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SectionHeader(
        title = tr("سجل أحداث الدخول والخروج", "Door Access Audit Trail"),
        subtitle = tr("سجل غير قابل للتعديل لجميع محاولات العبور", "Immutable log of all granted & denied entrance events"),
        icon = Icons.Filled.History,
      )
    }

    if (logs.isEmpty()) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.DoorFront,
          title = tr("لا توجد حركات دخول مسجلة", "No Access Logs Yet"),
          message = tr("ستظهر هنا جميع عمليات المسح عبر NFC و QR والوجه.", "NFC, QR, and facial terminal access attempts will appear here."),
        )
      }
    } else {
      items(logs, key = { it.id }) { log ->
        val granted = log.decision == "GRANTED"
        WolfCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${log.memberName} (${log.membershipNumber})", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text("${log.accessMethod} • ${log.eventDirection} • ${log.deviceId}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
              Text(log.reason, style = MaterialTheme.typography.labelSmall, color = if (granted) WolfEmerald else WolfCrimson)
            }
            Column(horizontalAlignment = Alignment.End) {
              StatusBadge(log.decision, if (granted) BadgeTone.SUCCESS else BadgeTone.DANGER)
              if (log.offlineAuthorized) {
                Spacer(Modifier.height(4.dp))
                StatusBadge("OFFLINE", BadgeTone.WARNING)
              }
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}
