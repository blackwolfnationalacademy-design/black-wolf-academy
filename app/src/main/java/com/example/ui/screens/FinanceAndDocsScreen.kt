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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AcademyQrCodeView
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.PdfExportHelper
import com.example.core.tr
import com.example.core.trStatic
import com.example.core.wolfColors
import com.example.model.AcademyDocument
import com.example.model.AcademySettings
import com.example.model.DocStatus
import com.example.model.DocumentType
import com.example.model.Member
import com.example.model.PaymentCategory
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.PaymentStatus
import com.example.model.UiState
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FinanceAndDocsScreen(viewModel: AcademyViewModel) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val membersState by viewModel.membersState.collectAsStateWithLifecycle()
  val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
  val docsState by viewModel.documentsState.collectAsStateWithLifecycle()
  val settingsState by viewModel.academySettingsState.collectAsStateWithLifecycle()
  val verificationResult by viewModel.docVerificationResult.collectAsStateWithLifecycle()

  val actor = (profileState as? UiState.Success)?.data ?: viewModel.currentActor()
  val role = actor.roleEnum()
  val members = (membersState as? UiState.Success)?.data ?: emptyList()
  val payments = (paymentsState as? UiState.Success)?.data ?: emptyList()
  val docs = (docsState as? UiState.Success)?.data ?: emptyList()
  val settings = (settingsState as? UiState.Success)?.data ?: AcademySettings()

  var tabIdx by remember { mutableIntStateOf(0) }

  Column(modifier = Modifier.fillMaxSize()) {
    TabRow(
      selectedTabIndex = tabIdx,
      containerColor = palette.secondarySurface,
      contentColor = palette.accentBright,
    ) {
      Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text(tr("المالية والوصولات", "Finances")) })
      Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text(tr("الوثائق والتحقق", "Documents & QR")) })
    }

    when (tabIdx) {
      0 ->
        FinanceTab(
          isFinancial = role.isFinancialLevel,
          members = members,
          payments = payments,
          settings = settings,
          onCreatePayment = { m, cat, amt, method, due, notes ->
            viewModel.createPayment(
              m,
              cat,
              amt,
              method,
              due,
              notes,
              trStatic(lang, "تم تسجيل العملية المالية", "Financial transaction recorded"),
            )
          },
          onUpdateStatus = { p, st, note ->
            viewModel.updatePaymentStatus(
              p,
              st,
              note,
              trStatic(lang, "تم تحديث حالة الأداء", "Payment status updated"),
            )
          },
        )
      1 ->
        DocumentsTab(
          isAdminOrFinance = role.isAdminLevel || role.isFinancialLevel,
          members = members,
          docs = docs,
          verificationResult = verificationResult,
          onIssueDoc = { m, type, title ->
            viewModel.issueDocument(
              m,
              type,
              title,
              trStatic(lang, "تم إصدار الوثيقة الرسمية ورمز التحقق", "Official document issued with QR verification"),
            )
          },
          onUpdateDocStatus = { doc, st ->
            viewModel.updateDocumentStatus(
              doc,
              st,
              trStatic(lang, "تم تحديث حالة الوثيقة", "Document status updated"),
            )
          },
          onVerifyCode = { code -> viewModel.verifyDocument(code) },
        )
    }
  }
}

@Composable
private fun FinanceTab(
  isFinancial: Boolean,
  members: List<Member>,
  payments: List<PaymentRecord>,
  settings: AcademySettings,
  onCreatePayment: (Member, PaymentCategory, Double, PaymentMethod, String, String?) -> Unit,
  onUpdateStatus: (PaymentRecord, PaymentStatus, String?) -> Unit,
) {
  val context = LocalContext.current
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf("ALL") }

  var selectedMember by remember(members) { mutableStateOf(members.firstOrNull()) }
  var category by remember { mutableStateOf(PaymentCategory.MONTHLY_TRAINING) }
  var method by remember { mutableStateOf(PaymentMethod.CASH) }
  var amountText by remember(settings.monthlyFeeMad) { mutableStateOf(settings.monthlyFeeMad.toInt().toString()) }
  var dueDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
  var notes by remember { mutableStateOf("") }
  var gatewayRef by remember { mutableStateOf("") }

  val collected = payments.filter { it.paymentStatus == PaymentStatus.PAID.name }.sumOf { it.amount }
  val pending = payments.filter { it.paymentStatus == PaymentStatus.PENDING.name }.sumOf { it.amount }

  val filtered =
    payments.filter { p ->
      val matchQuery =
        searchQuery.isBlank() ||
          p.memberName.contains(searchQuery, ignoreCase = true) ||
          p.transactionCode.contains(searchQuery, ignoreCase = true)
      val matchStatus = statusFilter == "ALL" || p.paymentStatus == statusFilter
      matchQuery && matchStatus
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiTile(tr("إجمالي المحصل (MAD)", "Collected MAD"), "${collected.toInt()}", Icons.Filled.Payments, BadgeTone.SUCCESS, Modifier.weight(1f))
        KpiTile(tr("المستحقات (MAD)", "Pending MAD"), "${pending.toInt()}", Icons.Filled.AccountBalanceWallet, BadgeTone.WARNING, Modifier.weight(1f))
      }
    }

    if (isFinancial && members.isNotEmpty()) {
      item {
        SectionHeader(
          title = tr("تسجيل أداء أو مستحق مالي", "Record Fee / Payment"),
          subtitle = tr("المدفوعات الإلكترونية تبقى معلقة حتى تأكيد مزود الدفع", "Online gateway payments stay PENDING until verified provider confirmation"),
          icon = Icons.Filled.Payments,
        )
      }
      item {
        WolfCard(highlighted = true) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            members.take(4).forEach { m ->
              FilterChip(
                selected = selectedMember?.id == m.id,
                onClick = { selectedMember = m },
                label = { Text(m.fullName.substringBefore(" ")) },
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(PaymentCategory.ANNUAL_MEMBERSHIP, PaymentCategory.MONTHLY_TRAINING, PaymentCategory.SPECIAL_TRAINING).forEach { c ->
              FilterChip(
                selected = category == c,
                onClick = {
                  category = c
                  amountText =
                    when (c) {
                      PaymentCategory.ANNUAL_MEMBERSHIP -> settings.annualFeeMad.toInt().toString()
                      PaymentCategory.MONTHLY_TRAINING -> settings.monthlyFeeMad.toInt().toString()
                      else -> settings.specialFeeMad.toInt().toString()
                    }
                },
                label = { Text(if (lang == AppLanguage.AR) c.arLabel else c.enLabel.substringBefore(" ")) },
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaymentMethod.entries.forEach { m ->
              FilterChip(
                selected = method == m,
                onClick = { method = m },
                label = { Text(m.name.substringBefore("_")) },
              )
            }
          }
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = amountText,
              onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
              label = { Text(tr("المبلغ (MAD)", "Amount (MAD)")) },
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = dueDate,
              onValueChange = { dueDate = it },
              label = { Text(tr("تاريخ الاستحقاق", "Due Date")) },
              modifier = Modifier.weight(1f),
            )
          }
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(notes, { notes = it }, label = { Text(tr("ملاحظة", "Notes")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = {
              val target = selectedMember ?: return@Button
              val amt = amountText.toDoubleOrNull() ?: return@Button
              onCreatePayment(target, category, amt, method, dueDate, notes.ifBlank { null })
            },
            modifier = Modifier.fillMaxWidth().testTag("record_payment_button"),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Text(tr("حفظ المعاملة المالية", "Save Transaction"), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        label = { Text(tr("بحث بالاسم أو رقم المعاملة", "Search by athlete or TXN ID")) },
        modifier = Modifier.fillMaxWidth(),
      )
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("ALL", "PAID", "PENDING", "REFUNDED").forEach { st ->
          FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.Payments,
          title = tr("لا توجد معاملات مالية", "No Financial Records"),
          message = tr("ستظهر هنا وصولات الانخراط والتدريب الشهرية.", "Membership and training fee transactions will appear here."),
        )
      }
    } else {
      items(filtered, key = { it.id }) { p ->
        WolfCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(p.memberName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text("${p.transactionCode} • ${p.category}", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
              Text("${p.paymentMethod} • Due: ${p.dueDate}", style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("${p.amount} ${p.currency}", style = MaterialTheme.typography.titleMedium, color = palette.accentBright, fontWeight = FontWeight.Bold)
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

          Spacer(Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = {
                PdfExportHelper.exportPaymentReceiptPdf(context, p).onSuccess { file ->
                  PdfExportHelper.sharePdfFile(context, file, "Share Payment Receipt PDF")
                }
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(tr("وصل PDF", "PDF Receipt"), color = palette.accentBright)
            }

            if (isFinancial && p.paymentStatus == PaymentStatus.PENDING.name && p.paymentMethod != PaymentMethod.ONLINE_GATEWAY.name) {
              Button(
                onClick = { onUpdateStatus(p, PaymentStatus.PAID, "Confirmed by Financial Admin") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = WolfEmerald, contentColor = WolfBlack),
              ) {
                Text(tr("تأكيد الأداء", "Mark Paid"))
              }
            }
            if (isFinancial && p.paymentStatus == PaymentStatus.PAID.name) {
              OutlinedButton(
                onClick = { onUpdateStatus(p, PaymentStatus.REFUNDED, "Refunded by Financial Admin") },
                modifier = Modifier.weight(1f),
              ) {
                Text(tr("استرجاع", "Refund"), color = WolfCrimson)
              }
            }
          }

          if (isFinancial && p.paymentStatus == PaymentStatus.PENDING.name && p.paymentMethod == PaymentMethod.ONLINE_GATEWAY.name) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              OutlinedTextField(
                value = gatewayRef,
                onValueChange = { gatewayRef = it },
                label = { Text(tr("مرجع بوابة الدفع المؤكد", "Verified Provider Ref")) },
                modifier = Modifier.weight(1f),
              )
              Button(
                onClick = {
                  if (gatewayRef.isNotBlank()) {
                    onUpdateStatus(p, PaymentStatus.PAID, "Gateway Ref: $gatewayRef")
                  }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WolfEmerald, contentColor = WolfBlack),
              ) {
                Text(tr("تأكيد", "Verify"))
              }
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun DocumentsTab(
  isAdminOrFinance: Boolean,
  members: List<Member>,
  docs: List<AcademyDocument>,
  verificationResult: Result<com.example.model.DocumentVerification?>?,
  onIssueDoc: (Member, DocumentType, String) -> Unit,
  onUpdateDocStatus: (AcademyDocument, DocStatus) -> Unit,
  onVerifyCode: (String) -> Unit,
) {
  val context = LocalContext.current
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  var selectedMember by remember(members) { mutableStateOf(members.firstOrNull()) }
  var docType by remember { mutableStateOf(DocumentType.MEMBERSHIP_CERT) }
  var docTitle by remember { mutableStateOf("شهادة الانخراط الرسمية / Official Membership Certificate") }
  var verifyInput by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // QR Document Verification Tool
    item {
      SectionHeader(
        title = tr("التحقق من مصداقية الوثائق عبر QR", "Document QR Verification"),
        icon = Icons.Filled.QrCodeScanner,
      )
      WolfCard(highlighted = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = verifyInput,
            onValueChange = { verifyInput = it },
            label = { Text(tr("أدخل رمز التحقق (VRF-...)", "Enter Verification Code (VRF-...)")) },
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = { if (verifyInput.isNotBlank()) onVerifyCode(verifyInput) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Icon(Icons.Filled.Verified, contentDescription = null)
          }
        }
        verificationResult?.let { res ->
          Spacer(Modifier.height(8.dp))
          res.onSuccess { v ->
            if (v == null) {
              Text(tr("لم يتم العثور على وثيقة بهذا الرمز.", "No official document found for this verification code."), color = WolfCrimson)
            } else {
              Text(
                tr(
                  "وثيقة صالحة: ${v.documentNumber} • ${v.documentType} • الحالة: ${v.docStatus} • ${v.issueDate}",
                  "Verified: ${v.documentNumber} • ${v.documentType} • Status: ${v.docStatus} • ${v.issueDate}",
                ),
                color = WolfEmerald,
                fontWeight = FontWeight.Bold,
              )
            }
          }.onFailure { err ->
            Text(err.localizedMessage ?: "Verification error", color = WolfCrimson)
          }
        }
      }
    }

    if (isAdminOrFinance && members.isNotEmpty()) {
      item {
        SectionHeader(
          title = tr("إصدار وثيقة رقمية رسمية", "Issue Official Digital Document"),
          icon = Icons.Filled.Description,
        )
        WolfCard {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            members.take(4).forEach { m ->
              FilterChip(
                selected = selectedMember?.id == m.id,
                onClick = { selectedMember = m },
                label = { Text(m.fullName.substringBefore(" ")) },
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DocumentType.entries.take(2).forEach { dt ->
              FilterChip(
                selected = docType == dt,
                onClick = {
                  docType = dt
                  docTitle = "${dt.arLabel} / ${dt.enLabel}"
                },
                label = { Text(if (lang == AppLanguage.AR) dt.arLabel else dt.enLabel) },
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DocumentType.entries.drop(2).forEach { dt ->
              FilterChip(
                selected = docType == dt,
                onClick = {
                  docType = dt
                  docTitle = "${dt.arLabel} / ${dt.enLabel}"
                },
                label = { Text(if (lang == AppLanguage.AR) dt.arLabel else dt.enLabel) },
              )
            }
          }
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(docTitle, { docTitle = it }, label = { Text(tr("عنوان الوثيقة", "Document Title")) }, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = {
              val target = selectedMember ?: return@Button
              onIssueDoc(target, docType, docTitle)
            },
            modifier = Modifier.fillMaxWidth().testTag("issue_document_button"),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) {
            Text(tr("إصدار الوثيقة مع QR", "Issue Document & QR"), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    if (docs.isEmpty()) {
      item {
        EmptyAcademyState(
          icon = Icons.Filled.Description,
          title = tr("لا توجد وثائق مصدرة", "No Digital Documents"),
          message = tr("ستظهر هنا الشهادات والرسائل الرسمية ورموز التحقق.", "Issued certificates and official letters appear here."),
        )
      }
    } else {
      items(docs, key = { it.id }) { doc ->
        WolfCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(doc.title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
              Text("${doc.documentNumber} • ${doc.recipientName}", style = MaterialTheme.typography.bodyMedium, color = palette.accentBright)
              Text("Code: ${doc.verificationCode} • ${doc.issueDate}", style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
              Spacer(Modifier.height(6.dp))
              StatusBadge(
                doc.docStatus,
                when (doc.docStatus) {
                  "APPROVED" -> BadgeTone.SUCCESS
                  "REVOKED" -> BadgeTone.DANGER
                  else -> BadgeTone.NEUTRAL
                },
              )
            }
            Spacer(Modifier.width(10.dp))
            AcademyQrCodeView(
              payload = "BWA-DOC|${doc.documentNumber}|${doc.verificationCode}",
              modifier = Modifier.size(82.dp),
            )
          }
          Spacer(Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = {
                PdfExportHelper.exportOfficialDocumentPdf(context, doc).onSuccess { file ->
                  PdfExportHelper.sharePdfFile(context, file, "Share Official Document PDF")
                }
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(tr("تحميل PDF", "Export PDF"), color = palette.accentBright)
            }
            if (isAdminOrFinance && doc.docStatus == DocStatus.APPROVED.name) {
              OutlinedButton(onClick = { onUpdateDocStatus(doc, DocStatus.REVOKED) }, modifier = Modifier.weight(1f)) {
                Text(tr("إلغاء", "Revoke"), color = WolfCrimson)
              }
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}
