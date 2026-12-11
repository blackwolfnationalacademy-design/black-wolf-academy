package com.example.data

import com.example.core.OperationType
import com.example.core.QrMatrixGenerator
import com.example.core.handleFirestoreError
import com.example.model.AccessDecision
import com.example.model.AccessDevice
import com.example.model.AccessLog
import com.example.model.AccessMethod
import com.example.model.AppNotification
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.CheckInMethod
import com.example.model.Member
import com.example.model.MembershipStatus
import com.example.model.NfcCardStatus
import com.example.model.PaymentCategory
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.PaymentStatus
import com.example.model.SessionStatus
import com.example.model.TrainingGroup
import com.example.model.TrainingSession
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OperationsRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun todayIso(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  private fun nowTimeIso(): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

  private fun handleStreamError(error: Throwable, path: String, uid: String): Nothing {
    val firestoreError =
      generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val toLog = firestoreError ?: (error as? Exception)
    if (toLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(toLog, OperationType.LIST, path)
    }
    throw error
  }

  fun observeTrainingGroups(uid: String): Flow<List<TrainingGroup>> = flow {
    val path = "training_groups"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { it.toObjects(TrainingGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeTrainingSessions(uid: String): Flow<List<TrainingSession>> = flow {
    val path = "training_sessions"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(TrainingSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { "${it.sessionDate} ${it.startTime}" }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeAttendance(uid: String, role: UserRole): Flow<List<AttendanceRecord>> = flow {
    val path = "attendance_records"
    val query = if (role.isStaff) db.collection(path) else db.collection(path).whereEqualTo("userId", uid)
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap
            .toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observePayments(uid: String, role: UserRole): Flow<List<PaymentRecord>> = flow {
    val path = "payment_records"
    val query =
      if (role.isFinancialLevel || role.isAdminLevel) db.collection(path)
      else db.collection(path).whereEqualTo("userId", uid)
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap
            .toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeAccessDevices(uid: String): Flow<List<AccessDevice>> = flow {
    val path = "access_devices"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { it.toObjects(AccessDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeAccessLogs(uid: String, role: UserRole): Flow<List<AccessLog>> = flow {
    val path = "access_logs"
    val query = if (role.isStaff) db.collection(path) else db.collection(path).whereEqualTo("userId", uid)
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap
            .toObjects(AccessLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  suspend fun createTrainingGroup(group: TrainingGroup): Result<Unit> {
    val path = "training_groups"
    return try {
      requireUserId()
      require(group.nameAr.isNotBlank() && group.nameEn.isNotBlank()) { "Group name required" }
      db.collection(path).document().set(group.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateTrainingGroup(group: TrainingGroup): Result<Unit> {
    val path = "training_groups/${group.id}"
    return try {
      requireUserId()
      require(group.nameAr.trim().length >= 2 && group.nameEn.trim().length >= 2) { "Group name required" }
      db.collection("training_groups")
        .document(group.id)
        .update(
          mapOf(
            "nameAr" to group.nameAr.trim(),
            "nameEn" to group.nameEn.trim(),
            "discipline" to group.discipline,
            "coachUid" to group.coachUid,
            "coachName" to group.coachName.trim(),
            "skillLevel" to group.skillLevel.trim(),
            "maxParticipants" to group.maxParticipants.coerceIn(1L, 200L),
            "memberCount" to group.memberCount.coerceIn(0L, 200L),
            "groupStatus" to group.groupStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteTrainingGroup(groupId: String): Result<Unit> {
    val path = "training_groups/$groupId"
    return try {
      requireUserId()
      db.collection("training_groups").document(groupId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun createTrainingSession(
    session: TrainingSession,
    affectedMembers: List<Member>,
  ): Result<Unit> {
    val path = "training_sessions"
    return try {
      requireUserId()
      require(session.title.trim().length >= 2) { "Session title must be at least 2 characters." }
      val docRef = db.collection(path).document()
      docRef.set(session.toCreateMap()).await()
      notifyGroupMembers(
        affectedMembers.filter { it.groupId == session.groupId || session.groupId.isBlank() },
        title = "حصة تدريبية جديدة / New Training Session",
        body = "${session.title} • ${session.sessionDate} (${session.startTime}-${session.endTime}) • ${session.location}",
        type = "SCHEDULE_CHANGE",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateTrainingSession(session: TrainingSession): Result<Unit> {
    val path = "training_sessions/${session.id}"
    return try {
      requireUserId()
      require(session.title.trim().length >= 2) { "Session title must be at least 2 characters." }
      db.collection("training_sessions")
        .document(session.id)
        .update(
          mapOf(
            "groupId" to session.groupId,
            "groupName" to session.groupName.trim(),
            "title" to session.title.trim(),
            "discipline" to session.discipline,
            "location" to session.location.trim(),
            "dayOfWeek" to session.dayOfWeek.coerceIn(1L, 7L),
            "sessionDate" to session.sessionDate.trim(),
            "startTime" to session.startTime.trim(),
            "endTime" to session.endTime.trim(),
            "skillLevel" to session.skillLevel.trim(),
            "coachUid" to session.coachUid,
            "coachName" to session.coachName.trim(),
            "maxParticipants" to session.maxParticipants.coerceIn(1L, 200L),
            "recurring" to session.recurring,
            "sessionStatus" to session.sessionStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteTrainingSession(sessionId: String): Result<Unit> {
    val path = "training_sessions/$sessionId"
    return try {
      requireUserId()
      db.collection("training_sessions").document(sessionId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updateSessionStatus(
    session: TrainingSession,
    newStatus: SessionStatus,
    affectedMembers: List<Member>,
  ): Result<Unit> {
    val path = "training_sessions/${session.id}"
    return try {
      requireUserId()
      db.collection("training_sessions")
        .document(session.id)
        .update(
          mapOf(
            "sessionStatus" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      if (newStatus == SessionStatus.CANCELLED) {
        notifyGroupMembers(
          affectedMembers.filter { it.groupId == session.groupId },
          title = "إلغاء حصة تدريبية / Session Cancelled",
          body = "${session.title} (${session.sessionDate} ${session.startTime})",
          type = "SCHEDULE_CHANGE",
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  private suspend fun notifyGroupMembers(
    members: List<Member>,
    title: String,
    body: String,
    type: String,
  ) {
    val distinctUids = members.map { it.userId }.distinct().take(25)
    for (targetUid in distinctUids) {
      runCatching {
        db.collection("notifications")
          .document()
          .set(
            AppNotification(
                userId = targetUid,
                title = title.take(140),
                body = body.take(500),
                type = type,
                readFlag = false,
              )
              .toCreateMap()
          )
          .await()
      }
    }
  }

  suspend fun recordAttendance(
    session: TrainingSession,
    member: Member,
    status: AttendanceStatus,
    method: CheckInMethod,
    correctionNote: String? = null,
    existingRecord: AttendanceRecord? = null,
  ): Result<Unit> {
    val path = "attendance_records"
    return try {
      val uid = requireUserId()
      if (existingRecord != null && existingRecord.id.isNotBlank()) {
        db.collection(path)
          .document(existingRecord.id)
          .update(
            mapOf(
              "status" to status.name,
              "correctionNote" to (correctionNote?.take(250) ?: "Coach updated status"),
              "recordedByUid" to uid,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        db.collection(path)
          .document()
          .set(
            AttendanceRecord(
                sessionId = session.id,
                sessionTitle = session.title,
                groupId = session.groupId,
                memberId = member.id,
                userId = member.userId,
                memberName = member.fullName,
                attendanceDate = session.sessionDate.ifBlank { todayIso() },
                status = status.name,
                checkInMethod = method.name,
                recordedByUid = uid,
                correctionNote = correctionNote?.takeIf { it.isNotBlank() },
              )
              .toCreateMap()
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun createPaymentRecord(
    member: Member,
    category: PaymentCategory,
    amount: Double,
    method: PaymentMethod,
    dueDate: String,
    notes: String?,
    existingPayments: List<PaymentRecord>,
    verifiedGatewayRef: String? = null,
  ): Result<Unit> {
    val path = "payment_records"
    return try {
      val uid = requireUserId()
      require(amount > 0.0 && amount <= 1_000_000.0) { "Amount must be positive." }

      val docRef = db.collection(path).document()
      val txnCode = "TXN-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}-${docRef.id.takeLast(5).uppercase(Locale.US)}"
      require(existingPayments.none { it.transactionCode == txnCode }) { "Duplicate transaction code." }

      // Never simulate online payment success: ONLINE_GATEWAY remains PENDING until provider webhook/verified ref
      val status =
        when (method) {
          PaymentMethod.CASH, PaymentMethod.CARD_POS, PaymentMethod.BANK_TRANSFER ->
            PaymentStatus.PAID.name
          PaymentMethod.ONLINE_GATEWAY ->
            if (!verifiedGatewayRef.isNullOrBlank()) PaymentStatus.PAID.name
            else PaymentStatus.PENDING.name
        }

      val record =
        PaymentRecord(
          userId = member.userId,
          memberId = member.id,
          memberName = member.fullName,
          transactionCode = txnCode,
          category = category.name,
          amount = amount,
          currency = "MAD",
          paymentMethod = method.name,
          paymentStatus = status,
          dueDate = dueDate.ifBlank { todayIso() },
          paidDate = if (status == PaymentStatus.PAID.name) todayIso() else null,
          recordedByUid = uid,
          notes = notes?.takeIf { it.isNotBlank() },
        )
      docRef.set(record.toCreateMap()).await()

      db.collection("notifications")
        .document()
        .set(
          AppNotification(
              userId = member.userId,
              title =
                if (status == PaymentStatus.PAID.name) "تأكيد الأداء / Payment Confirmed"
                else "فاتورة قيد الانتظار / Pending Invoice",
              body = "$txnCode • $amount MAD (${category.enLabel})",
              type = if (status == PaymentStatus.PAID.name) "PAYMENT_PAID" else "PAYMENT_DUE",
            )
            .toCreateMap()
        )
        .await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePaymentStatus(
    payment: PaymentRecord,
    newStatus: PaymentStatus,
    notes: String? = null,
  ): Result<Unit> {
    val path = "payment_records/${payment.id}"
    return try {
      requireUserId()
      // Never mark an ONLINE_GATEWAY payment PAID without explicit verification note/ref
      if (payment.paymentMethod == PaymentMethod.ONLINE_GATEWAY.name &&
        newStatus == PaymentStatus.PAID &&
        notes.isNullOrBlank()
      ) {
        return Result.failure(
          IllegalStateException("Online gateway confirmation reference required before marking PAID.")
        )
      }
      val updates =
        mutableMapOf<String, Any>(
          "paymentStatus" to newStatus.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (newStatus == PaymentStatus.PAID) {
        updates["paidDate"] = todayIso()
      }
      if (!notes.isNullOrBlank()) {
        updates["notes"] = notes.take(300)
      }
      db.collection("payment_records").document(payment.id).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun upsertAccessDevice(device: AccessDevice): Result<Unit> {
    val path = "access_devices"
    return try {
      requireUserId()
      if (device.id.isBlank()) {
        db.collection(path)
          .document()
          .set(device.copy(lastHeartbeat = nowTimeIso()).toCreateMap())
          .await()
      } else {
        db.collection(path)
          .document(device.id)
          .update(
            mapOf(
              "deviceName" to device.deviceName,
              "entranceName" to device.entranceName,
              "hardwareStatus" to device.hardwareStatus,
              "lastHeartbeat" to nowTimeIso(),
              "firmwareVersion" to device.firmwareVersion,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  /**
   * Evaluates full smart access rules (identity, membership status, NFC credential status,
   * payment eligibility, dynamic QR time window, CNDP biometric consent) and records an
   * immutable AccessLog event. Physical door relay actuation requires hardware controller
   * integration & field testing.
   */
  suspend fun evaluateAndLogDoorAccess(
    member: Member,
    method: AccessMethod,
    direction: String,
    entranceId: String,
    deviceId: String,
    offlineCacheMode: Boolean,
    memberPayments: List<PaymentRecord>,
    facialEnabled: Boolean,
    presentedQrToken: String? = null,
    isAdminOverride: Boolean = false,
  ): Result<AccessLog> {
    val path = "access_logs"
    return try {
      requireUserId()
      val hasOverdueDebt =
        memberPayments.any {
          it.memberId == member.id &&
            (it.paymentStatus == PaymentStatus.FAILED.name ||
              (it.paymentStatus == PaymentStatus.PENDING.name && it.dueDate < todayIso()))
        }

      val (decision, reason) =
        when {
          isAdminOverride && method == AccessMethod.ADMIN_OVERRIDE ->
            AccessDecision.GRANTED to "Manual General Manager / Admin override"
          member.membershipStatus != MembershipStatus.ACTIVE.name ->
            AccessDecision.DENIED to "Membership status is ${member.membershipStatus}"
          member.expirationDate < todayIso() ->
            AccessDecision.DENIED to "Membership expired on ${member.expirationDate}"
          hasOverdueDebt ->
            AccessDecision.DENIED to "Overdue balance requires settlement"
          (method == AccessMethod.NFC_CARD || method == AccessMethod.MOBILE_NFC) &&
            member.nfcCardStatus != NfcCardStatus.ACTIVE.name ->
            AccessDecision.DENIED to "NFC credential status is ${member.nfcCardStatus}"
          method == AccessMethod.FACIAL_TERMINAL && (!facialEnabled || !member.biometricConsentGiven) ->
            AccessDecision.DENIED to "CNDP biometric consent or terminal authorization missing"
          method == AccessMethod.MOBILE_QR && presentedQrToken != null -> {
            val epoch = System.currentTimeMillis() / 30_000L
            val validNow = QrMatrixGenerator.computeDynamicToken(member.qrTokenSeed, member.id, epoch)
            val validPrev = QrMatrixGenerator.computeDynamicToken(member.qrTokenSeed, member.id, epoch - 1)
            if (presentedQrToken == validNow || presentedQrToken == validPrev) {
              AccessDecision.GRANTED to "Time-limited dynamic QR token verified"
            } else {
              AccessDecision.DENIED to "Expired or replayed QR token"
            }
          }
          else -> AccessDecision.GRANTED to "All identity, status & eligibility checks passed"
        }

      val log =
        AccessLog(
          memberId = member.id,
          userId = member.userId,
          memberName = member.fullName,
          membershipNumber = member.membershipNumber,
          accessMethod = method.name,
          decision = decision.name,
          reason = reason,
          entranceId = entranceId,
          deviceId = deviceId,
          offlineAuthorized = offlineCacheMode,
          eventDirection = direction,
        )
      db.collection(path).document().set(log.toCreateMap()).await()

      if (decision == AccessDecision.GRANTED) {
        val nowInside = direction == "ENTRY"
        runCatching {
          db.collection("members")
            .document(member.id)
            .update(
              mapOf(
                "insideAcademy" to nowInside,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        }
      } else {
        runCatching {
          db.collection("notifications")
            .document()
            .set(
              AppNotification(
                  userId = member.userId,
                  title = "تنبيه رفض الدخول / Access Denied Alert",
                  body = "${member.membershipNumber}: $reason",
                  type = "ACCESS_ALERT",
                )
                .toCreateMap()
            )
            .await()
        }
      }

      Result.success(log)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }
}
