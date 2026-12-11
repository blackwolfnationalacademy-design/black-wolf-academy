package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

private fun cleanMap(pairs: List<Pair<String, Any?>>): Map<String, Any> {
  val out = LinkedHashMap<String, Any>()
  for ((k, v) in pairs) {
    if (v != null) out[k] = v
  }
  return out
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val phone: String? = null,
  val role: String = UserRole.ATHLETE.name,
  val accountStatus: String = AccountStatus.ACTIVE.name,
  val preferredLanguage: String = "ar",
  val academyBranchId: String = "main_rabat",
  val photoUri: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun roleEnum(): UserRole = safeEnum(role, UserRole.ATHLETE)

  fun statusEnum(): AccountStatus = safeEnum(accountStatus, AccountStatus.ACTIVE)

  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "userId" to userId,
        "displayName" to displayName,
        "email" to email,
        "phone" to phone,
        "role" to role,
        "accountStatus" to accountStatus,
        "preferredLanguage" to preferredLanguage,
        "academyBranchId" to academyBranchId,
        "photoUri" to photoUri,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class AdminRoleRecord(
  @DocumentId val id: String = "",
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val role: String = UserRole.COACH.name,
  val activeFlag: Boolean = true,
  val grantedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "uid" to uid,
        "email" to email,
        "displayName" to displayName,
        "role" to role,
        "activeFlag" to activeFlag,
        "grantedByUid" to grantedByUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class Member(
  @DocumentId val id: String = "",
  val userId: String = "",
  val guardianUid: String? = null,
  val membershipNumber: String = "",
  val fullName: String = "",
  val dateOfBirth: String = "",
  val photoUri: String? = null,
  val address: String = "",
  val phone: String = "",
  val email: String = "",
  val emergencyContact: String = "",
  val guardianName: String? = null,
  val guardianPhone: String? = null,
  val medicalCertificateRef: String? = null,
  val experienceYears: Long = 0L,
  val martialArtsExperience: String = "",
  val beltLevel: String = "White",
  val trainingCategory: String = "Wushu Sanda",
  val groupId: String = "grp_sanda_seniors",
  val membershipStatus: String = MembershipStatus.PENDING.name,
  val registrationDate: String = "",
  val expirationDate: String = "",
  val nfcCardUid: String? = null,
  val nfcCardStatus: String = NfcCardStatus.UNISSUED.name,
  val qrTokenSeed: String = "",
  val biometricConsentGiven: Boolean = false,
  val biometricConsentDate: String? = null,
  val facialEnrolled: Boolean = false,
  val insideAcademy: Boolean = false,
  val academyBranchId: String = "main_rabat",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun statusEnum(): MembershipStatus = safeEnum(membershipStatus, MembershipStatus.PENDING)

  fun nfcStatusEnum(): NfcCardStatus = safeEnum(nfcCardStatus, NfcCardStatus.UNISSUED)

  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "userId" to userId,
        "guardianUid" to guardianUid,
        "membershipNumber" to membershipNumber,
        "fullName" to fullName,
        "dateOfBirth" to dateOfBirth,
        "photoUri" to photoUri,
        "address" to address,
        "phone" to phone,
        "email" to email,
        "emergencyContact" to emergencyContact,
        "guardianName" to guardianName,
        "guardianPhone" to guardianPhone,
        "medicalCertificateRef" to medicalCertificateRef,
        "experienceYears" to experienceYears,
        "martialArtsExperience" to martialArtsExperience,
        "beltLevel" to beltLevel,
        "trainingCategory" to trainingCategory,
        "groupId" to groupId,
        "membershipStatus" to membershipStatus,
        "registrationDate" to registrationDate,
        "expirationDate" to expirationDate,
        "nfcCardUid" to nfcCardUid,
        "nfcCardStatus" to nfcCardStatus,
        "qrTokenSeed" to qrTokenSeed,
        "biometricConsentGiven" to biometricConsentGiven,
        "biometricConsentDate" to biometricConsentDate,
        "facialEnrolled" to facialEnrolled,
        "insideAcademy" to insideAcademy,
        "academyBranchId" to academyBranchId,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class NfcCredential(
  @DocumentId val id: String = "",
  val memberId: String = "",
  val userId: String = "",
  val membershipNumber: String = "",
  val cardUid: String = "",
  val credentialType: String = "PHYSICAL_NFC",
  val status: String = CredentialStatus.ACTIVE.name,
  val issuedByUid: String = "",
  val notes: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "memberId" to memberId,
        "userId" to userId,
        "membershipNumber" to membershipNumber,
        "cardUid" to cardUid,
        "credentialType" to credentialType,
        "status" to status,
        "issuedByUid" to issuedByUid,
        "notes" to notes,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class FacialCredential(
  @DocumentId val id: String = "",
  val memberId: String = "",
  val userId: String = "",
  val consentSigned: Boolean = false,
  val cndpNoticeVersion: String = "CNDP-09-08-v1",
  val encryptedTemplateRef: String = "",
  val terminalId: String = "TERM-FACE-01",
  val status: String = FacialStatus.CONSENT_PENDING.name,
  val retentionExpiresAt: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "memberId" to memberId,
        "userId" to userId,
        "consentSigned" to consentSigned,
        "cndpNoticeVersion" to cndpNoticeVersion,
        "encryptedTemplateRef" to encryptedTemplateRef,
        "terminalId" to terminalId,
        "status" to status,
        "retentionExpiresAt" to retentionExpiresAt,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class AccessDevice(
  @DocumentId val id: String = "",
  val deviceName: String = "",
  val entranceName: String = "",
  val deviceType: String = DeviceType.NFC_READER.name,
  val hardwareStatus: String = HardwareStatus.OFFLINE_CACHE.name,
  val lastHeartbeat: String = "",
  val firmwareVersion: String = "1.0.0",
  val academyBranchId: String = "main_rabat",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "deviceName" to deviceName,
        "entranceName" to entranceName,
        "deviceType" to deviceType,
        "hardwareStatus" to hardwareStatus,
        "lastHeartbeat" to lastHeartbeat,
        "firmwareVersion" to firmwareVersion,
        "academyBranchId" to academyBranchId,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class AccessLog(
  @DocumentId val id: String = "",
  val memberId: String = "",
  val userId: String = "",
  val memberName: String = "",
  val membershipNumber: String = "",
  val accessMethod: String = AccessMethod.MOBILE_QR.name,
  val decision: String = AccessDecision.GRANTED.name,
  val reason: String = "",
  val entranceId: String = "GATE-MAIN-01",
  val deviceId: String = "NFC-READER-01",
  val offlineAuthorized: Boolean = false,
  val eventDirection: String = "ENTRY",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "memberId" to memberId,
        "userId" to userId,
        "memberName" to memberName,
        "membershipNumber" to membershipNumber,
        "accessMethod" to accessMethod,
        "decision" to decision,
        "reason" to reason,
        "entranceId" to entranceId,
        "deviceId" to deviceId,
        "offlineAuthorized" to offlineAuthorized,
        "eventDirection" to eventDirection,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val memberId: String = "",
  val memberName: String = "",
  val transactionCode: String = "",
  val category: String = PaymentCategory.MONTHLY_TRAINING.name,
  val amount: Double = 0.0,
  val currency: String = "MAD",
  val paymentMethod: String = PaymentMethod.CASH.name,
  val paymentStatus: String = PaymentStatus.PENDING.name,
  val dueDate: String = "",
  val paidDate: String? = null,
  val recordedByUid: String = "",
  val notes: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun statusEnum(): PaymentStatus = safeEnum(paymentStatus, PaymentStatus.PENDING)

  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "userId" to userId,
        "memberId" to memberId,
        "memberName" to memberName,
        "transactionCode" to transactionCode,
        "category" to category,
        "amount" to amount,
        "currency" to currency,
        "paymentMethod" to paymentMethod,
        "paymentStatus" to paymentStatus,
        "dueDate" to dueDate,
        "paidDate" to paidDate,
        "recordedByUid" to recordedByUid,
        "notes" to notes,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class TrainingGroup(
  @DocumentId val id: String = "",
  val nameAr: String = "",
  val nameEn: String = "",
  val discipline: String = Discipline.WUSHU_SANDA.name,
  val coachUid: String = "",
  val coachName: String = "",
  val skillLevel: String = "Intermediate",
  val maxParticipants: Long = 25L,
  val memberCount: Long = 0L,
  val academyBranchId: String = "main_rabat",
  val groupStatus: String = "ACTIVE",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "nameAr" to nameAr,
        "nameEn" to nameEn,
        "discipline" to discipline,
        "coachUid" to coachUid,
        "coachName" to coachName,
        "skillLevel" to skillLevel,
        "maxParticipants" to maxParticipants,
        "memberCount" to memberCount,
        "academyBranchId" to academyBranchId,
        "groupStatus" to groupStatus,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class TrainingSession(
  @DocumentId val id: String = "",
  val groupId: String = "",
  val groupName: String = "",
  val title: String = "",
  val discipline: String = Discipline.WUSHU_SANDA.name,
  val coachUid: String = "",
  val coachName: String = "",
  val location: String = "Main Hall A",
  val dayOfWeek: Long = 1L,
  val sessionDate: String = "",
  val startTime: String = "18:00",
  val endTime: String = "19:30",
  val skillLevel: String = "All Levels",
  val maxParticipants: Long = 25L,
  val recurring: Boolean = true,
  val sessionStatus: String = SessionStatus.SCHEDULED.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "groupId" to groupId,
        "groupName" to groupName,
        "title" to title,
        "discipline" to discipline,
        "coachUid" to coachUid,
        "coachName" to coachName,
        "location" to location,
        "dayOfWeek" to dayOfWeek,
        "sessionDate" to sessionDate,
        "startTime" to startTime,
        "endTime" to endTime,
        "skillLevel" to skillLevel,
        "maxParticipants" to maxParticipants,
        "recurring" to recurring,
        "sessionStatus" to sessionStatus,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
  @DocumentId val id: String = "",
  val sessionId: String = "",
  val sessionTitle: String = "",
  val groupId: String = "",
  val memberId: String = "",
  val userId: String = "",
  val memberName: String = "",
  val attendanceDate: String = "",
  val status: String = AttendanceStatus.PRESENT.name,
  val checkInMethod: String = CheckInMethod.MANUAL_COACH.name,
  val recordedByUid: String = "",
  val correctionNote: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "sessionId" to sessionId,
        "sessionTitle" to sessionTitle,
        "groupId" to groupId,
        "memberId" to memberId,
        "userId" to userId,
        "memberName" to memberName,
        "attendanceDate" to attendanceDate,
        "status" to status,
        "checkInMethod" to checkInMethod,
        "recordedByUid" to recordedByUid,
        "correctionNote" to correctionNote,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class GroupChat(
  @DocumentId val id: String = "",
  val title: String = "",
  val groupType: String = GroupChatType.TRAINING_CLASS.name,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "title" to title,
        "groupType" to groupType,
        "createdByUid" to createdByUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class GroupMessage(
  @DocumentId val id: String = "",
  val senderUid: String = "",
  val senderName: String = "",
  val senderRole: String = UserRole.ATHLETE.name,
  val text: String = "",
  val attachmentName: String? = null,
  val attachmentType: String? = null,
  val moderated: Boolean = false,
  val reportedByUid: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "senderUid" to senderUid,
        "senderName" to senderName,
        "senderRole" to senderRole,
        "text" to text,
        "attachmentName" to attachmentName,
        "attachmentType" to attachmentType,
        "moderated" to moderated,
        "reportedByUid" to reportedByUid,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class PrivateThread(
  @DocumentId val id: String = "",
  val participantUids: List<String> = emptyList(),
  val participantNames: String = "",
  val subject: String = "",
  val lastMessage: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "participantUids" to participantUids,
        "participantNames" to participantNames,
        "subject" to subject,
        "lastMessage" to lastMessage,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class PrivateMessage(
  @DocumentId val id: String = "",
  val threadId: String = "",
  val participantUids: List<String> = emptyList(),
  val senderUid: String = "",
  val senderName: String = "",
  val text: String = "",
  val attachmentName: String? = null,
  val readFlag: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "threadId" to threadId,
        "participantUids" to participantUids,
        "senderUid" to senderUid,
        "senderName" to senderName,
        "text" to text,
        "attachmentName" to attachmentName,
        "readFlag" to readFlag,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class Announcement(
  @DocumentId val id: String = "",
  val title: String = "",
  val body: String = "",
  val category: String = AnnouncementCategory.GENERAL.name,
  val authorUid: String = "",
  val authorName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "title" to title,
        "body" to body,
        "category" to category,
        "authorUid" to authorUid,
        "authorName" to authorName,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val body: String = "",
  val type: String = "SCHEDULE_CHANGE",
  val readFlag: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "userId" to userId,
        "title" to title,
        "body" to body,
        "type" to type,
        "readFlag" to readFlag,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class AcademyDocument(
  @DocumentId val id: String = "",
  val documentNumber: String = "",
  val userId: String = "",
  val memberId: String = "",
  val recipientName: String = "",
  val documentType: String = DocumentType.MEMBERSHIP_CERT.name,
  val title: String = "",
  val issuingAuthority: String = "Black Wolf National Academy",
  val issueDate: String = "",
  val verificationCode: String = "",
  val docStatus: String = DocStatus.APPROVED.name,
  val issuedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "documentNumber" to documentNumber,
        "userId" to userId,
        "memberId" to memberId,
        "recipientName" to recipientName,
        "documentType" to documentType,
        "title" to title,
        "issuingAuthority" to issuingAuthority,
        "issueDate" to issueDate,
        "verificationCode" to verificationCode,
        "docStatus" to docStatus,
        "issuedByUid" to issuedByUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class DocumentVerification(
  @DocumentId val id: String = "",
  val documentNumber: String = "",
  val documentType: String = DocumentType.MEMBERSHIP_CERT.name,
  val docStatus: String = DocStatus.APPROVED.name,
  val issueDate: String = "",
  val issuingAuthority: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "documentNumber" to documentNumber,
        "documentType" to documentType,
        "docStatus" to docStatus,
        "issueDate" to issueDate,
        "issuingAuthority" to issuingAuthority,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class AcademySettings(
  @DocumentId val id: String = "",
  val academyNameAr: String = DEFAULT_NAME_AR,
  val academyNameEn: String = DEFAULT_NAME_EN,
  val branchName: String = DEFAULT_BRANCH,
  val annualFeeMad: Double = 450.0,
  val monthlyFeeMad: Double = 250.0,
  val specialFeeMad: Double = 350.0,
  val offlineGraceHours: Long = 48L,
  val cndpPolicyVersion: String = "Law 09-08 / CNDP-2026-v1",
  val facialAccessEnabled: Boolean = false,
  val mainColorHex: String = DEFAULT_MAIN_COLOR,
  val secondaryColorHex: String = DEFAULT_SECONDARY_COLOR,
  val accentColorHex: String = DEFAULT_ACCENT_COLOR,
  val themeMode: String = AppThemeMode.BLACK.name,
  val splashTitle: String = DEFAULT_SPLASH_TITLE,
  val splashSubtitle: String = DEFAULT_SPLASH_SUBTITLE,
  val welcomeMessageAr: String = DEFAULT_WELCOME_AR,
  val welcomeMessageEn: String = DEFAULT_WELCOME_EN,
  val logoBase64: String? = null,
  val splashBgBase64: String? = null,
  val contactPhone: String = "+212 537 00 00 00",
  val contactWhatsapp: String = "+212 600 00 00 00",
  val contactEmail: String = "blackwolfnationalacademy@gmail.com",
  val contactAddress: String = "National Martial Arts Center, Rabat",
  val contactSocial: String = "@blackwolfacademy",
  val updatedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "academyNameAr" to academyNameAr,
        "academyNameEn" to academyNameEn,
        "branchName" to branchName,
        "annualFeeMad" to annualFeeMad,
        "monthlyFeeMad" to monthlyFeeMad,
        "specialFeeMad" to specialFeeMad,
        "offlineGraceHours" to offlineGraceHours,
        "cndpPolicyVersion" to cndpPolicyVersion,
        "facialAccessEnabled" to facialAccessEnabled,
        "mainColorHex" to mainColorHex,
        "secondaryColorHex" to secondaryColorHex,
        "accentColorHex" to accentColorHex,
        "themeMode" to themeMode,
        "splashTitle" to splashTitle,
        "splashSubtitle" to splashSubtitle,
        "welcomeMessageAr" to welcomeMessageAr,
        "welcomeMessageEn" to welcomeMessageEn,
        "logoBase64" to logoBase64,
        "splashBgBase64" to splashBgBase64,
        "contactPhone" to contactPhone,
        "contactWhatsapp" to contactWhatsapp,
        "contactEmail" to contactEmail,
        "contactAddress" to contactAddress,
        "contactSocial" to contactSocial,
        "updatedByUid" to updatedByUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )

  companion object {
    const val DEFAULT_NAME_AR = "الأكاديمية الوطنية الذئب الأسود لفنون الحرب الصينية"
    const val DEFAULT_NAME_EN = "Black Wolf National Academy of Chinese Martial Arts"
    const val DEFAULT_BRANCH = "المركز الوطني الرئيسي - الرباط / Main HQ"
    const val DEFAULT_MAIN_COLOR = "#060911"
    const val DEFAULT_SECONDARY_COLOR = "#0B1324"
    const val DEFAULT_ACCENT_COLOR = "#D4AF37"
    const val DEFAULT_SPLASH_TITLE = "BLACK WOLF ACADEMY"
    const val DEFAULT_SPLASH_SUBTITLE = DEFAULT_NAME_AR
    const val DEFAULT_WELCOME_AR = "مرحباً بكم في الأكاديمية الوطنية الذئب الأسود"
    const val DEFAULT_WELCOME_EN = "Welcome to Black Wolf National Academy"

    fun restoreIdentityDefaults(current: AcademySettings): AcademySettings =
      current.copy(
        academyNameAr = DEFAULT_NAME_AR,
        academyNameEn = DEFAULT_NAME_EN,
        mainColorHex = DEFAULT_MAIN_COLOR,
        secondaryColorHex = DEFAULT_SECONDARY_COLOR,
        accentColorHex = DEFAULT_ACCENT_COLOR,
        themeMode = AppThemeMode.BLACK.name,
        splashTitle = DEFAULT_SPLASH_TITLE,
        splashSubtitle = DEFAULT_SPLASH_SUBTITLE,
        welcomeMessageAr = DEFAULT_WELCOME_AR,
        welcomeMessageEn = DEFAULT_WELCOME_EN,
        logoBase64 = null,
        splashBgBase64 = null,
      )
  }
}

@Keep
@IgnoreExtraProperties
data class BrandingHistoryRecord(
  @DocumentId val id: String = "",
  val actorUid: String = "",
  val actorName: String = "",
  val actionType: String = "UPDATE_BRANDING",
  val summary: String = "",
  val mainColorHex: String = AcademySettings.DEFAULT_MAIN_COLOR,
  val secondaryColorHex: String = AcademySettings.DEFAULT_SECONDARY_COLOR,
  val accentColorHex: String = AcademySettings.DEFAULT_ACCENT_COLOR,
  val themeMode: String = AppThemeMode.BLACK.name,
  val academyNameAr: String = AcademySettings.DEFAULT_NAME_AR,
  val academyNameEn: String = AcademySettings.DEFAULT_NAME_EN,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "actorUid" to actorUid,
        "actorName" to actorName,
        "actionType" to actionType,
        "summary" to summary,
        "mainColorHex" to mainColorHex,
        "secondaryColorHex" to secondaryColorHex,
        "accentColorHex" to accentColorHex,
        "themeMode" to themeMode,
        "academyNameAr" to academyNameAr,
        "academyNameEn" to academyNameEn,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class TrainingCategoryItem(
  @DocumentId val id: String = "",
  val nameAr: String = "",
  val nameEn: String = "",
  val description: String? = null,
  val monthlyFeeMad: Double = 250.0,
  val status: String = "ACTIVE",
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "nameAr" to nameAr,
        "nameEn" to nameEn,
        "description" to description,
        "monthlyFeeMad" to monthlyFeeMad,
        "status" to status,
        "createdByUid" to createdByUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class BeltLevelItem(
  @DocumentId val id: String = "",
  val nameAr: String = "",
  val nameEn: String = "",
  val colorHex: String = "#FFFFFF",
  val sortOrder: Long = 0L,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "nameAr" to nameAr,
        "nameEn" to nameEn,
        "colorHex" to colorHex,
        "sortOrder" to sortOrder,
        "createdByUid" to createdByUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    )
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
  @DocumentId val id: String = "",
  val actorUid: String = "",
  val actorName: String = "",
  val actorRole: String = "",
  val action: String = "",
  val targetCollection: String = "",
  val targetId: String = "",
  val details: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    cleanMap(
      listOf(
        "actorUid" to actorUid,
        "actorName" to actorName,
        "actorRole" to actorRole,
        "action" to action,
        "targetCollection" to targetCollection,
        "targetId" to targetId,
        "details" to details,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    )
}
