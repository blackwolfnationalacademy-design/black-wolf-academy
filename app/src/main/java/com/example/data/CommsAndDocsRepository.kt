package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AcademyDocument
import com.example.model.Announcement
import com.example.model.AnnouncementCategory
import com.example.model.AppNotification
import com.example.model.DocStatus
import com.example.model.DocumentType
import com.example.model.DocumentVerification
import com.example.model.GroupChat
import com.example.model.GroupMessage
import com.example.model.Member
import com.example.model.PrivateMessage
import com.example.model.PrivateThread
import com.example.model.UserProfile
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
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommsAndDocsRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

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

  fun observeGroupChats(uid: String): Flow<List<GroupChat>> = flow {
    val path = "group_chats"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { it.toObjects(GroupChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeGroupMessages(uid: String, groupId: String): Flow<List<GroupMessage>> = flow {
    val path = "group_chats/$groupId/messages"
    emitAll(
      db.collection("group_chats")
        .document(groupId)
        .collection("messages")
        .snapshots()
        .map { snap ->
          snap
            .toObjects(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observePrivateThreads(uid: String): Flow<List<PrivateThread>> = flow {
    val path = "private_messages"
    emitAll(
      db.collection(path)
        .whereArrayContains("participantUids", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(PrivateThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observePrivateMessages(uid: String, threadId: String): Flow<List<PrivateMessage>> = flow {
    val path = "private_messages/$threadId/messages"
    emitAll(
      db.collection("private_messages")
        .document(threadId)
        .collection("messages")
        .whereArrayContains("participantUids", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(PrivateMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeAnnouncements(uid: String): Flow<List<Announcement>> = flow {
    val path = "announcements"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
    val path = "notifications"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeDocuments(uid: String, isAdminOrFinancial: Boolean): Flow<List<AcademyDocument>> = flow {
    val path = "documents"
    val query =
      if (isAdminOrFinancial) db.collection(path)
      else db.collection(path).whereEqualTo("userId", uid)
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap
            .toObjects(AcademyDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  suspend fun createGroupChat(title: String, groupType: String): Result<Unit> {
    val path = "group_chats"
    return try {
      val uid = requireUserId()
      require(title.trim().length >= 2) { "Group title required" }
      db.collection(path)
        .document()
        .set(GroupChat(title = title.trim(), groupType = groupType, createdByUid = uid).toCreateMap())
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun sendGroupMessage(
    groupId: String,
    actor: UserProfile,
    text: String,
    attachmentName: String? = null,
    attachmentType: String? = null,
  ): Result<Unit> {
    val path = "group_chats/$groupId/messages"
    return try {
      val uid = requireUserId()
      require(text.isNotBlank()) { "Message cannot be empty" }
      db.collection("group_chats")
        .document(groupId)
        .collection("messages")
        .document()
        .set(
          GroupMessage(
              senderUid = uid,
              senderName = actor.displayName.ifBlank { actor.email },
              senderRole = actor.role,
              text = text.trim().take(1500),
              attachmentName = attachmentName?.takeIf { it.isNotBlank() },
              attachmentType = attachmentType?.takeIf { it.isNotBlank() },
              moderated = false,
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

  suspend fun reportGroupMessage(groupId: String, messageId: String): Result<Unit> {
    val path = "group_chats/$groupId/messages/$messageId"
    return try {
      val uid = requireUserId()
      db.collection("group_chats")
        .document(groupId)
        .collection("messages")
        .document(messageId)
        .update("reportedByUid", uid)
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun createPrivateThread(
    recipientUid: String,
    recipientName: String,
    subject: String,
    initialMessage: String,
    actor: UserProfile,
  ): Result<String> {
    val path = "private_messages"
    return try {
      val uid = requireUserId()
      require(recipientUid.isNotBlank() && recipientUid != uid) { "Select a valid recipient" }
      require(initialMessage.isNotBlank()) { "Message required" }
      val participants = listOf(uid, recipientUid)
      val threadRef = db.collection(path).document()
      val names = "${actor.displayName} ↔ $recipientName"
      threadRef
        .set(
          PrivateThread(
              participantUids = participants,
              participantNames = names.take(200),
              subject = subject.trim().ifBlank { "Academy Message" }.take(120),
              lastMessage = initialMessage.trim().take(500),
            )
            .toCreateMap()
        )
        .await()

      threadRef
        .collection("messages")
        .document()
        .set(
          PrivateMessage(
              threadId = threadRef.id,
              participantUids = participants,
              senderUid = uid,
              senderName = actor.displayName.ifBlank { actor.email },
              text = initialMessage.trim().take(1500),
              readFlag = false,
            )
            .toCreateMap()
        )
        .await()

      Result.success(threadRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun sendPrivateMessage(
    thread: PrivateThread,
    actor: UserProfile,
    text: String,
    attachmentName: String? = null,
  ): Result<Unit> {
    val path = "private_messages/${thread.id}/messages"
    return try {
      val uid = requireUserId()
      require(text.isNotBlank()) { "Message cannot be empty" }
      db.collection("private_messages")
        .document(thread.id)
        .collection("messages")
        .document()
        .set(
          PrivateMessage(
              threadId = thread.id,
              participantUids = thread.participantUids,
              senderUid = uid,
              senderName = actor.displayName.ifBlank { actor.email },
              text = text.trim().take(1500),
              attachmentName = attachmentName?.takeIf { it.isNotBlank() },
              readFlag = false,
            )
            .toCreateMap()
        )
        .await()

      db.collection("private_messages")
        .document(thread.id)
        .update(
          mapOf(
            "lastMessage" to text.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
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

  suspend fun publishAnnouncement(
    title: String,
    body: String,
    category: AnnouncementCategory,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "announcements"
    return try {
      val uid = requireUserId()
      require(title.trim().length >= 2 && body.trim().length >= 2) { "Title and body required" }
      db.collection(path)
        .document()
        .set(
          Announcement(
              title = title.trim().take(140),
              body = body.trim().take(2000),
              category = category.name,
              authorUid = uid,
              authorName = actor.displayName.ifBlank { actor.email },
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

  suspend fun markNotificationRead(notificationId: String): Result<Unit> {
    val path = "notifications/$notificationId"
    return try {
      requireUserId()
      db.collection("notifications").document(notificationId).update("readFlag", true).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun issueOfficialDocument(
    member: Member,
    documentType: DocumentType,
    title: String,
    actor: UserProfile,
  ): Result<AcademyDocument> {
    val path = "documents"
    return try {
      val uid = requireUserId()
      val docRef = db.collection(path).document()
      val docNo = "DOC-BWA-${docRef.id.takeLast(5).uppercase(Locale.US)}"
      val verCode = "VRF-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
      val date = todayIso()
      val authority = "Black Wolf National Academy"

      val doc =
        AcademyDocument(
          id = docRef.id,
          documentNumber = docNo,
          userId = member.userId,
          memberId = member.id,
          recipientName = member.fullName,
          documentType = documentType.name,
          title = title.trim().ifBlank { documentType.enLabel }.take(140),
          issuingAuthority = authority,
          issueDate = date,
          verificationCode = verCode,
          docStatus = DocStatus.APPROVED.name,
          issuedByUid = uid,
        )
      docRef.set(doc.toCreateMap()).await()

      // Write PII-free verification stub
      db.collection("document_verification")
        .document(verCode)
        .set(
          DocumentVerification(
              documentNumber = docNo,
              documentType = documentType.name,
              docStatus = DocStatus.APPROVED.name,
              issueDate = date,
              issuingAuthority = authority,
            )
            .toCreateMap()
        )
        .await()

      Result.success(doc)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateDocumentStatus(document: AcademyDocument, newStatus: DocStatus): Result<Unit> {
    val path = "documents/${document.id}"
    return try {
      requireUserId()
      db.collection("documents")
        .document(document.id)
        .update(mapOf("docStatus" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      db.collection("document_verification")
        .document(document.verificationCode)
        .update(mapOf("docStatus" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun verifyDocumentByCode(code: String): Result<DocumentVerification?> {
    val clean = code.trim().uppercase(Locale.US)
    val path = "document_verification/$clean"
    return try {
      requireUserId()
      require(clean.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid verification code format" }
      val snap = db.collection("document_verification").document(clean).get().await()
      if (!snap.exists()) Result.success(null)
      else Result.success(snap.toObject(DocumentVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      Result.failure(e)
    }
  }
}
