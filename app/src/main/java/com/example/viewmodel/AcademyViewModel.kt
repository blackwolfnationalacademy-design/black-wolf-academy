package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.BrandingCachePreferences
import com.example.data.CommsAndDocsRepository
import com.example.data.OperationsRepository
import com.example.data.UserAndMemberRepository
import com.example.model.AcademyDocument
import com.example.model.AcademySettings
import com.example.model.AccessDevice
import com.example.model.AccessLog
import com.example.model.AccessMethod
import com.example.model.AccountStatus
import com.example.model.Announcement
import com.example.model.AnnouncementCategory
import com.example.model.AppNotification
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.BeltLevelItem
import com.example.model.BrandingHistoryRecord
import com.example.model.CheckInMethod
import com.example.model.DocStatus
import com.example.model.DocumentType
import com.example.model.DocumentVerification
import com.example.model.FacialCredential
import com.example.model.GroupChat
import com.example.model.GroupMessage
import com.example.model.Member
import com.example.model.MembershipStatus
import com.example.model.NfcCardStatus
import com.example.model.NfcCredential
import com.example.model.PaymentCategory
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.PaymentStatus
import com.example.model.PrivateMessage
import com.example.model.PrivateThread
import com.example.model.SessionStatus
import com.example.model.TrainingCategoryItem
import com.example.model.TrainingGroup
import com.example.model.TrainingSession
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
  val totalAthletes: Int = 0,
  val activeMemberships: Int = 0,
  val pendingRegistrations: Int = 0,
  val expiredMemberships: Int = 0,
  val totalCoaches: Int = 0,
  val trainingGroupsCount: Int = 0,
  val upcomingSessionsCount: Int = 0,
  val attendanceRatePercent: Int = 0,
  val totalCollectedMad: Double = 0.0,
  val outstandingMad: Double = 0.0,
  val accessGrantedCount: Int = 0,
  val accessDeniedCount: Int = 0,
  val insideAcademyCount: Int = 0,
  val unreadNotifications: Int = 0,
  val upcomingCompetitions: Int = 0,
)

data class FeedbackBanner(
  val message: String,
  val isError: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AcademyViewModel(
  private val userRepo: UserAndMemberRepository,
  private val opsRepo: OperationsRepository,
  private val commsRepo: CommsAndDocsRepository,
  private val currentUserId: String,
  private val firebaseUser: FirebaseUser,
  private val brandingCache: BrandingCachePreferences? = null,
) : ViewModel() {

  private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
  val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

  private val _selectedGroupChatId = MutableStateFlow<String?>(null)
  val selectedGroupChatId: StateFlow<String?> = _selectedGroupChatId.asStateFlow()

  private val _selectedThreadId = MutableStateFlow<String?>(null)
  val selectedThreadId: StateFlow<String?> = _selectedThreadId.asStateFlow()

  private val _docVerificationResult = MutableStateFlow<Result<DocumentVerification?>?>(null)
  val docVerificationResult: StateFlow<Result<DocumentVerification?>?> = _docVerificationResult.asStateFlow()

  init {
    viewModelScope.launch {
      userRepo.ensureUserProfileInitialized(firebaseUser).onFailure { err ->
        _feedback.value = FeedbackBanner(err.localizedMessage ?: "Profile initialization failed", isError = true)
      }
    }
    if (brandingCache != null) {
      viewModelScope.launch {
        academySettingsState.collect { st ->
          if (st is UiState.Success) {
            runCatching { brandingCache.saveSettingsCache(st.data) }
          }
        }
      }
    }
  }

  private fun <T> Flow<T>.toSafeUiState(tag: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error in $tag", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tag"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val userProfileState: StateFlow<UiState<UserProfile?>> =
    userRepo.observeOwnProfile(currentUserId).toSafeUiState("profile")

  private val resolvedRoleFlow: Flow<UserRole> =
    userProfileState
      .map { state -> (state as? UiState.Success)?.data?.roleEnum() ?: UserRole.ATHLETE }
      .distinctUntilChanged()

  val allUsersState: StateFlow<UiState<List<UserProfile>>> =
    resolvedRoleFlow
      .flatMapLatest { role ->
        if (role.isStaff) userRepo.observeAllUsers(currentUserId) else flowOf(emptyList())
      }
      .toSafeUiState("users")

  val membersState: StateFlow<UiState<List<Member>>> =
    resolvedRoleFlow
      .flatMapLatest { role -> userRepo.observeMembers(currentUserId, role) }
      .toSafeUiState("members")

  val nfcCredentialsState: StateFlow<UiState<List<NfcCredential>>> =
    resolvedRoleFlow
      .flatMapLatest { role -> userRepo.observeNfcCredentials(currentUserId, role.isAdminLevel) }
      .toSafeUiState("nfc_credentials")

  val facialCredentialsState: StateFlow<UiState<List<FacialCredential>>> =
    resolvedRoleFlow
      .flatMapLatest { role ->
        userRepo.observeFacialCredentials(currentUserId, role == UserRole.GENERAL_MANAGER)
      }
      .toSafeUiState("facial_credentials")

  val trainingGroupsState: StateFlow<UiState<List<TrainingGroup>>> =
    opsRepo.observeTrainingGroups(currentUserId).toSafeUiState("training_groups")

  val trainingSessionsState: StateFlow<UiState<List<TrainingSession>>> =
    opsRepo.observeTrainingSessions(currentUserId).toSafeUiState("training_sessions")

  val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
    resolvedRoleFlow
      .flatMapLatest { role -> opsRepo.observeAttendance(currentUserId, role) }
      .toSafeUiState("attendance")

  val paymentsState: StateFlow<UiState<List<PaymentRecord>>> =
    resolvedRoleFlow
      .flatMapLatest { role -> opsRepo.observePayments(currentUserId, role) }
      .toSafeUiState("payments")

  val accessDevicesState: StateFlow<UiState<List<AccessDevice>>> =
    resolvedRoleFlow
      .flatMapLatest { role ->
        if (role.isStaff) opsRepo.observeAccessDevices(currentUserId) else flowOf(emptyList())
      }
      .toSafeUiState("access_devices")

  val accessLogsState: StateFlow<UiState<List<AccessLog>>> =
    resolvedRoleFlow
      .flatMapLatest { role -> opsRepo.observeAccessLogs(currentUserId, role) }
      .toSafeUiState("access_logs")

  val groupChatsState: StateFlow<UiState<List<GroupChat>>> =
    commsRepo.observeGroupChats(currentUserId).toSafeUiState("group_chats")

  val activeGroupMessagesState: StateFlow<UiState<List<GroupMessage>>> =
    _selectedGroupChatId
      .flatMapLatest { groupId ->
        if (groupId.isNullOrBlank()) flowOf(emptyList())
        else commsRepo.observeGroupMessages(currentUserId, groupId)
      }
      .toSafeUiState("group_messages")

  val privateThreadsState: StateFlow<UiState<List<PrivateThread>>> =
    commsRepo.observePrivateThreads(currentUserId).toSafeUiState("private_threads")

  val activePrivateMessagesState: StateFlow<UiState<List<PrivateMessage>>> =
    _selectedThreadId
      .flatMapLatest { threadId ->
        if (threadId.isNullOrBlank()) flowOf(emptyList())
        else commsRepo.observePrivateMessages(currentUserId, threadId)
      }
      .toSafeUiState("private_messages")

  val announcementsState: StateFlow<UiState<List<Announcement>>> =
    commsRepo.observeAnnouncements(currentUserId).toSafeUiState("announcements")

  val notificationsState: StateFlow<UiState<List<AppNotification>>> =
    commsRepo.observeNotifications(currentUserId).toSafeUiState("notifications")

  val documentsState: StateFlow<UiState<List<AcademyDocument>>> =
    resolvedRoleFlow
      .flatMapLatest { role ->
        commsRepo.observeDocuments(currentUserId, role.isAdminLevel || role.isFinancialLevel)
      }
      .toSafeUiState("documents")

  val academySettingsState: StateFlow<UiState<AcademySettings>> =
    userRepo.observeAcademySettings(currentUserId).toSafeUiState("academy_settings")

  val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
    resolvedRoleFlow
      .flatMapLatest { role ->
        if (role.isAdminLevel) userRepo.observeAuditLogs(currentUserId) else flowOf(emptyList())
      }
      .toSafeUiState("audit_logs")

  val brandingHistoryState: StateFlow<UiState<List<BrandingHistoryRecord>>> =
    resolvedRoleFlow
      .flatMapLatest { role ->
        if (role.isAdminLevel) userRepo.observeBrandingHistory(currentUserId) else flowOf(emptyList())
      }
      .toSafeUiState("branding_history")

  val trainingCategoriesState: StateFlow<UiState<List<TrainingCategoryItem>>> =
    userRepo.observeTrainingCategories(currentUserId).toSafeUiState("training_categories")

  val beltLevelsState: StateFlow<UiState<List<BeltLevelItem>>> =
    userRepo.observeBeltLevels(currentUserId).toSafeUiState("belt_levels")

  fun currentActor(): UserProfile {
    return (userProfileState.value as? UiState.Success)?.data
      ?: UserProfile(
        id = currentUserId,
        userId = currentUserId,
        displayName = firebaseUser.displayName ?: "Member",
        email = firebaseUser.email ?: "",
      )
  }

  fun clearFeedback() {
    _feedback.value = null
  }

  private fun notifyResult(result: Result<*>, successMessage: String) {
    result
      .onSuccess { _feedback.value = FeedbackBanner(successMessage, isError = false) }
      .onFailure { _feedback.value = FeedbackBanner(it.localizedMessage ?: "Operation failed", isError = true) }
  }

  fun selectGroupChat(groupId: String?) {
    _selectedGroupChatId.value = groupId
  }

  fun selectPrivateThread(threadId: String?) {
    _selectedThreadId.value = threadId
  }

  fun syncPreferredLanguage(langCode: String) {
    viewModelScope.launch { userRepo.updatePreferredLanguage(langCode) }
  }

  fun submitRegistration(
    fullName: String,
    dateOfBirth: String,
    address: String,
    phone: String,
    email: String,
    emergencyContact: String,
    guardianName: String?,
    guardianPhone: String?,
    medicalCertificateRef: String?,
    experienceYears: Long,
    martialArtsExperience: String,
    beltLevel: String,
    trainingCategory: String,
    groupId: String,
    photoUri: String?,
    successMsg: String,
  ) {
    viewModelScope.launch {
      val currentMembers = (membersState.value as? UiState.Success)?.data ?: emptyList()
      val isAdmin = currentActor().roleEnum().isAdminLevel
      val res =
        userRepo.submitAthleteRegistration(
          fullName = fullName,
          dateOfBirth = dateOfBirth,
          address = address,
          phone = phone,
          email = email,
          emergencyContact = emergencyContact,
          guardianName = guardianName,
          guardianPhone = guardianPhone,
          medicalCertificateRef = medicalCertificateRef,
          experienceYears = experienceYears,
          martialArtsExperience = martialArtsExperience,
          beltLevel = beltLevel,
          trainingCategory = trainingCategory,
          groupId = groupId,
          photoUri = photoUri,
          existingMembers = currentMembers,
          isAdminSubmitting = isAdmin,
        )
      notifyResult(res, successMsg)
    }
  }

  fun updateMembershipStatus(member: Member, status: MembershipStatus, successMsg: String) {
    viewModelScope.launch {
      notifyResult(userRepo.updateMembershipStatus(member, status, currentActor()), successMsg)
    }
  }

  fun manageNfcCard(
    member: Member,
    cardUid: String,
    status: NfcCardStatus,
    credentialType: String,
    notes: String?,
    successMsg: String,
  ) {
    viewModelScope.launch {
      notifyResult(
        userRepo.issueOrUpdateNfcCard(member, cardUid, status, credentialType, notes, currentActor()),
        successMsg,
      )
    }
  }

  fun updateFacialConsent(member: Member, consentGiven: Boolean, successMsg: String) {
    viewModelScope.launch {
      notifyResult(
        userRepo.recordFacialBiometricConsent(member, consentGiven, "TERM-FACE-01", currentActor()),
        successMsg,
      )
    }
  }

  fun updateUserRole(target: UserProfile, newRole: UserRole, successMsg: String) {
    viewModelScope.launch {
      notifyResult(userRepo.updateUserRole(target, newRole, currentActor()), successMsg)
    }
  }

  fun updateAccountStatus(targetUserId: String, status: AccountStatus, successMsg: String) {
    viewModelScope.launch {
      notifyResult(userRepo.updateAccountStatus(targetUserId, status, currentActor()), successMsg)
    }
  }

  fun saveSettings(settings: AcademySettings, successMsg: String) {
    viewModelScope.launch {
      val res = userRepo.saveAcademySettings(settings, currentActor())
      if (res.isSuccess && brandingCache != null) {
        runCatching { brandingCache.saveSettingsCache(settings) }
      }
      notifyResult(res, successMsg)
    }
  }

  fun restoreDefaultBranding(successMsg: String) {
    viewModelScope.launch {
      val current = (academySettingsState.value as? UiState.Success)?.data ?: AcademySettings()
      val res = userRepo.restoreDefaultBranding(current, currentActor())
      if (res.isSuccess && brandingCache != null) {
        runCatching { brandingCache.saveSettingsCache(AcademySettings.restoreIdentityDefaults(current)) }
      }
      notifyResult(res, successMsg)
    }
  }

  fun createTrainingCategory(
    nameAr: String,
    nameEn: String,
    description: String?,
    monthlyFeeMad: Double,
    successMsg: String,
  ) {
    viewModelScope.launch {
      notifyResult(userRepo.createTrainingCategory(nameAr, nameEn, description, monthlyFeeMad), successMsg)
    }
  }

  fun updateTrainingCategory(
    item: TrainingCategoryItem,
    nameAr: String,
    nameEn: String,
    description: String?,
    monthlyFeeMad: Double,
    status: String,
    successMsg: String,
  ) {
    viewModelScope.launch {
      notifyResult(
        userRepo.updateTrainingCategory(item, nameAr, nameEn, description, monthlyFeeMad, status),
        successMsg,
      )
    }
  }

  fun deleteTrainingCategory(categoryId: String, successMsg: String) {
    viewModelScope.launch { notifyResult(userRepo.deleteTrainingCategory(categoryId), successMsg) }
  }

  fun createBeltLevel(
    nameAr: String,
    nameEn: String,
    colorHex: String,
    sortOrder: Long,
    successMsg: String,
  ) {
    viewModelScope.launch {
      notifyResult(userRepo.createBeltLevel(nameAr, nameEn, colorHex, sortOrder), successMsg)
    }
  }

  fun updateBeltLevel(
    item: BeltLevelItem,
    nameAr: String,
    nameEn: String,
    colorHex: String,
    sortOrder: Long,
    successMsg: String,
  ) {
    viewModelScope.launch {
      notifyResult(userRepo.updateBeltLevel(item, nameAr, nameEn, colorHex, sortOrder), successMsg)
    }
  }

  fun swapBeltOrder(first: BeltLevelItem, second: BeltLevelItem, successMsg: String) {
    viewModelScope.launch { notifyResult(userRepo.swapBeltOrder(first, second), successMsg) }
  }

  fun deleteBeltLevel(beltId: String, successMsg: String) {
    viewModelScope.launch { notifyResult(userRepo.deleteBeltLevel(beltId), successMsg) }
  }

  fun updateMemberProfileByAdmin(
    member: Member,
    fullName: String,
    phone: String,
    email: String,
    address: String,
    beltLevel: String,
    trainingCategory: String,
    groupId: String,
    expirationDate: String,
    successMsg: String,
  ) {
    viewModelScope.launch {
      notifyResult(
        userRepo.updateMemberProfileByAdmin(
          member,
          fullName,
          phone,
          email,
          address,
          beltLevel,
          trainingCategory,
          groupId,
          expirationDate,
          currentActor(),
        ),
        successMsg,
      )
    }
  }

  fun createManualUser(
    displayName: String,
    email: String,
    phone: String?,
    role: UserRole,
    successMsg: String,
  ) {
    viewModelScope.launch {
      notifyResult(userRepo.createManualUser(displayName, email, phone, role, currentActor()), successMsg)
    }
  }

  fun updateUserDetails(
    target: UserProfile,
    displayName: String,
    email: String,
    phone: String?,
    role: UserRole,
    status: AccountStatus,
    successMsg: String,
  ) {
    viewModelScope.launch {
      notifyResult(
        userRepo.updateUserDetails(target, displayName, email, phone, role, status, currentActor()),
        successMsg,
      )
    }
  }

  fun deleteNonGmUser(target: UserProfile, successMsg: String) {
    viewModelScope.launch {
      notifyResult(userRepo.deleteNonGmUser(target, currentActor()), successMsg)
    }
  }

  fun createTrainingGroup(group: TrainingGroup, successMsg: String) {
    viewModelScope.launch { notifyResult(opsRepo.createTrainingGroup(group), successMsg) }
  }

  fun updateTrainingGroup(group: TrainingGroup, successMsg: String) {
    viewModelScope.launch { notifyResult(opsRepo.updateTrainingGroup(group), successMsg) }
  }

  fun deleteTrainingGroup(groupId: String, successMsg: String) {
    viewModelScope.launch { notifyResult(opsRepo.deleteTrainingGroup(groupId), successMsg) }
  }

  fun createTrainingSession(session: TrainingSession, successMsg: String) {
    viewModelScope.launch {
      val members = (membersState.value as? UiState.Success)?.data ?: emptyList()
      notifyResult(opsRepo.createTrainingSession(session, members), successMsg)
    }
  }

  fun updateTrainingSession(session: TrainingSession, successMsg: String) {
    viewModelScope.launch { notifyResult(opsRepo.updateTrainingSession(session), successMsg) }
  }

  fun deleteTrainingSession(sessionId: String, successMsg: String) {
    viewModelScope.launch { notifyResult(opsRepo.deleteTrainingSession(sessionId), successMsg) }
  }

  fun updateSessionStatus(session: TrainingSession, status: SessionStatus, successMsg: String) {
    viewModelScope.launch {
      val members = (membersState.value as? UiState.Success)?.data ?: emptyList()
      notifyResult(opsRepo.updateSessionStatus(session, status, members), successMsg)
    }
  }

  fun markAttendance(
    session: TrainingSession,
    member: Member,
    status: AttendanceStatus,
    method: CheckInMethod,
    correctionNote: String?,
    existing: AttendanceRecord?,
    successMsg: String,
  ) {
    viewModelScope.launch {
      notifyResult(
        opsRepo.recordAttendance(session, member, status, method, correctionNote, existing),
        successMsg,
      )
    }
  }

  fun createPayment(
    member: Member,
    category: PaymentCategory,
    amount: Double,
    method: PaymentMethod,
    dueDate: String,
    notes: String?,
    successMsg: String,
  ) {
    viewModelScope.launch {
      val existing = (paymentsState.value as? UiState.Success)?.data ?: emptyList()
      notifyResult(
        opsRepo.createPaymentRecord(member, category, amount, method, dueDate, notes, existing),
        successMsg,
      )
    }
  }

  fun updatePaymentStatus(payment: PaymentRecord, status: PaymentStatus, notes: String?, successMsg: String) {
    viewModelScope.launch {
      notifyResult(opsRepo.updatePaymentStatus(payment, status, notes), successMsg)
    }
  }

  fun registerAccessDevice(device: AccessDevice, successMsg: String) {
    viewModelScope.launch { notifyResult(opsRepo.upsertAccessDevice(device), successMsg) }
  }

  fun evaluateDoorAccess(
    member: Member,
    method: AccessMethod,
    direction: String,
    entranceId: String,
    deviceId: String,
    offlineMode: Boolean,
    presentedQrToken: String? = null,
    isAdminOverride: Boolean = false,
  ) {
    viewModelScope.launch {
      val payments = (paymentsState.value as? UiState.Success)?.data ?: emptyList()
      val settings = (academySettingsState.value as? UiState.Success)?.data ?: AcademySettings()
      val res =
        opsRepo.evaluateAndLogDoorAccess(
          member = member,
          method = method,
          direction = direction,
          entranceId = entranceId,
          deviceId = deviceId,
          offlineCacheMode = offlineMode,
          memberPayments = payments,
          facialEnabled = settings.facialAccessEnabled,
          presentedQrToken = presentedQrToken,
          isAdminOverride = isAdminOverride,
        )
      res
        .onSuccess { log ->
          val granted = log.decision == "GRANTED"
          _feedback.value =
            FeedbackBanner("${log.decision}: ${log.reason}", isError = !granted)
        }
        .onFailure {
          _feedback.value = FeedbackBanner(it.localizedMessage ?: "Access error", isError = true)
        }
    }
  }

  fun createGroupChat(title: String, groupType: String, successMsg: String) {
    viewModelScope.launch { notifyResult(commsRepo.createGroupChat(title, groupType), successMsg) }
  }

  fun sendGroupMessage(groupId: String, text: String, attachmentName: String? = null) {
    viewModelScope.launch {
      commsRepo.sendGroupMessage(groupId, currentActor(), text, attachmentName, attachmentName?.let { "DOC" })
        .onFailure { _feedback.value = FeedbackBanner(it.localizedMessage ?: "Send failed", isError = true) }
    }
  }

  fun reportGroupMessage(groupId: String, messageId: String, successMsg: String) {
    viewModelScope.launch { notifyResult(commsRepo.reportGroupMessage(groupId, messageId), successMsg) }
  }

  fun createPrivateThread(
    recipientUid: String,
    recipientName: String,
    subject: String,
    initialMessage: String,
    successMsg: String,
  ) {
    viewModelScope.launch {
      val res = commsRepo.createPrivateThread(recipientUid, recipientName, subject, initialMessage, currentActor())
      res.onSuccess { threadId ->
        _selectedThreadId.value = threadId
        _feedback.value = FeedbackBanner(successMsg, isError = false)
      }.onFailure {
        _feedback.value = FeedbackBanner(it.localizedMessage ?: "Failed to start chat", isError = true)
      }
    }
  }

  fun sendPrivateMessage(thread: PrivateThread, text: String, attachmentName: String? = null) {
    viewModelScope.launch {
      commsRepo.sendPrivateMessage(thread, currentActor(), text, attachmentName)
        .onFailure { _feedback.value = FeedbackBanner(it.localizedMessage ?: "Send failed", isError = true) }
    }
  }

  fun publishAnnouncement(title: String, body: String, category: AnnouncementCategory, successMsg: String) {
    viewModelScope.launch {
      notifyResult(commsRepo.publishAnnouncement(title, body, category, currentActor()), successMsg)
    }
  }

  fun markNotificationRead(id: String) {
    viewModelScope.launch { commsRepo.markNotificationRead(id) }
  }

  fun issueDocument(member: Member, type: DocumentType, title: String, successMsg: String) {
    viewModelScope.launch {
      notifyResult(commsRepo.issueOfficialDocument(member, type, title, currentActor()), successMsg)
    }
  }

  fun updateDocumentStatus(doc: AcademyDocument, status: DocStatus, successMsg: String) {
    viewModelScope.launch { notifyResult(commsRepo.updateDocumentStatus(doc, status), successMsg) }
  }

  fun verifyDocument(code: String) {
    viewModelScope.launch {
      _docVerificationResult.value = commsRepo.verifyDocumentByCode(code)
    }
  }

  fun computeDashboardMetrics(): DashboardMetrics {
    val members = (membersState.value as? UiState.Success)?.data ?: emptyList()
    val users = (allUsersState.value as? UiState.Success)?.data ?: emptyList()
    val groups = (trainingGroupsState.value as? UiState.Success)?.data ?: emptyList()
    val sessions = (trainingSessionsState.value as? UiState.Success)?.data ?: emptyList()
    val attendance = (attendanceState.value as? UiState.Success)?.data ?: emptyList()
    val payments = (paymentsState.value as? UiState.Success)?.data ?: emptyList()
    val logs = (accessLogsState.value as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState.value as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState.value as? UiState.Success)?.data ?: emptyList()

    val presentCount = attendance.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
    val attRate = if (attendance.isEmpty()) 0 else ((presentCount * 100.0) / attendance.size).toInt()

    return DashboardMetrics(
      totalAthletes = members.size,
      activeMemberships = members.count { it.membershipStatus == MembershipStatus.ACTIVE.name },
      pendingRegistrations = members.count { it.membershipStatus == MembershipStatus.PENDING.name },
      expiredMemberships = members.count { it.membershipStatus == MembershipStatus.EXPIRED.name },
      totalCoaches = users.count { it.role == UserRole.COACH.name },
      trainingGroupsCount = groups.size,
      upcomingSessionsCount = sessions.count { it.sessionStatus == SessionStatus.SCHEDULED.name },
      attendanceRatePercent = attRate,
      totalCollectedMad = payments.filter { it.paymentStatus == PaymentStatus.PAID.name }.sumOf { it.amount },
      outstandingMad = payments.filter { it.paymentStatus == PaymentStatus.PENDING.name }.sumOf { it.amount },
      accessGrantedCount = logs.count { it.decision == "GRANTED" },
      accessDeniedCount = logs.count { it.decision == "DENIED" },
      insideAcademyCount = members.count { it.insideAcademy },
      unreadNotifications = notifications.count { !it.readFlag },
      upcomingCompetitions = announcements.count { it.category == AnnouncementCategory.COMPETITION.name },
    )
  }

  private companion object {
    const val TAG = "AcademyVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
