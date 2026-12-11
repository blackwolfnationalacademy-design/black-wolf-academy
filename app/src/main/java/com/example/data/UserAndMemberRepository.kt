package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.core.isValidHexColor
import com.example.model.AcademySettings
import com.example.model.AccountStatus
import com.example.model.AdminRoleRecord
import com.example.model.AuditLog
import com.example.model.BeltLevelItem
import com.example.model.BrandingHistoryRecord
import com.example.model.CredentialStatus
import com.example.model.FacialCredential
import com.example.model.FacialStatus
import com.example.model.Member
import com.example.model.MembershipStatus
import com.example.model.NfcCardStatus
import com.example.model.NfcCredential
import com.example.model.TrainingCategoryItem
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.text.SimpleDateFormat
import java.util.Calendar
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

private const val GENERAL_MANAGER_EMAIL = "blackwolfnationalacademy@gmail.com"

class UserAndMemberRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun todayIso(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  private fun oneYearFromNowIso(): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.YEAR, 1)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
  }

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

  suspend fun ensureUserProfileInitialized(user: FirebaseUser): Result<UserProfile> =
    try {
      val uid = user.uid
      val userRef = db.collection("users").document(uid)
      val snap = userRef.get().await()
      val isBootstrappedGm =
        user.isEmailVerified && user.email?.equals(GENERAL_MANAGER_EMAIL, ignoreCase = true) == true

      if (!snap.exists()) {
        val initialRole = if (isBootstrappedGm) UserRole.GENERAL_MANAGER else UserRole.ATHLETE
        val profile =
          UserProfile(
            id = uid,
            userId = uid,
            displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Black Wolf Member",
            email = user.email ?: "member@blackwolf.academy",
            phone = user.phoneNumber,
            role = initialRole.name,
            accountStatus = AccountStatus.ACTIVE.name,
            preferredLanguage = "ar",
            academyBranchId = "main_rabat",
            photoUri = user.photoUrl?.toString(),
          )
        userRef.set(profile.toCreateMap()).await()
        if (isBootstrappedGm) {
          ensureGmAdminAndDefaults(uid, profile.email, profile.displayName)
        }
        Result.success(profile)
      } else {
        val existing =
          snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: UserProfile(id = uid, userId = uid, email = user.email ?: "")
        if (isBootstrappedGm && existing.role != UserRole.GENERAL_MANAGER.name) {
          userRef
            .update(
              mapOf(
                "role" to UserRole.GENERAL_MANAGER.name,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
          ensureGmAdminAndDefaults(uid, existing.email, existing.displayName)
          Result.success(existing.copy(role = UserRole.GENERAL_MANAGER.name))
        } else {
          if (isBootstrappedGm) {
            ensureGmAdminAndDefaults(uid, existing.email, existing.displayName)
          }
          Result.success(existing)
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/${user.uid}")
      Result.failure(e)
    }

  private suspend fun ensureGmAdminAndDefaults(uid: String, email: String, name: String) {
    val adminRef = db.collection("admins").document(uid)
    if (!adminRef.get().await().exists()) {
      adminRef
        .set(
          AdminRoleRecord(
              uid = uid,
              email = email,
              displayName = name,
              role = UserRole.GENERAL_MANAGER.name,
              activeFlag = true,
              grantedByUid = uid,
            )
            .toCreateMap()
        )
        .await()
    }
    val settingsRef = db.collection("academy_settings").document("default")
    if (!settingsRef.get().await().exists()) {
      settingsRef.set(AcademySettings(updatedByUid = uid).toCreateMap()).await()
    }
  }

  fun observeOwnProfile(uid: String): Flow<UserProfile?> = flow {
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeAllUsers(uid: String): Flow<List<UserProfile>> = flow {
    val path = "users"
    emitAll(
      db.collection("users")
        .snapshots()
        .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeMembers(uid: String, role: UserRole): Flow<List<Member>> = flow {
    val path = "members"
    val query =
      when {
        role.isStaff -> db.collection(path)
        role == UserRole.PARENT -> db.collection(path).whereEqualTo("guardianUid", uid)
        else -> db.collection(path).whereEqualTo("userId", uid)
      }
    emitAll(
      query
        .snapshots()
        .map { it.toObjects(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeNfcCredentials(uid: String, isAdmin: Boolean): Flow<List<NfcCredential>> = flow {
    val path = "nfc_credentials"
    val query = if (isAdmin) db.collection(path) else db.collection(path).whereEqualTo("userId", uid)
    emitAll(
      query
        .snapshots()
        .map { it.toObjects(NfcCredential::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeFacialCredentials(uid: String, isGeneralManager: Boolean): Flow<List<FacialCredential>> = flow {
    val path = "facial_credentials"
    val query = if (isGeneralManager) db.collection(path) else db.collection(path).whereEqualTo("userId", uid)
    emitAll(
      query
        .snapshots()
        .map { it.toObjects(FacialCredential::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeAcademySettings(uid: String): Flow<AcademySettings> = flow {
    val path = "academy_settings/default"
    emitAll(
      db.collection("academy_settings")
        .document("default")
        .snapshots()
        .map {
          it.toObject(AcademySettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: AcademySettings()
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeAuditLogs(uid: String): Flow<List<AuditLog>> = flow {
    val path = "audit_logs"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeBrandingHistory(uid: String): Flow<List<BrandingHistoryRecord>> = flow {
    val path = "branding_history"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(BrandingHistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeTrainingCategories(uid: String): Flow<List<TrainingCategoryItem>> = flow {
    val path = "training_categories"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(TrainingCategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.nameEn.lowercase(Locale.US) }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  fun observeBeltLevels(uid: String): Flow<List<BeltLevelItem>> = flow {
    val path = "belt_levels"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(BeltLevelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.sortOrder }
        }
        .catch { handleStreamError(it, path, uid) }
    )
  }

  suspend fun updateUserRole(
    targetUser: UserProfile,
    newRole: UserRole,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "users/${targetUser.userId}"
    return try {
      val uid = requireUserId()
      db.collection("users")
        .document(targetUser.userId)
        .update(mapOf("role" to newRole.name, "updatedAt" to FieldValue.serverTimestamp()))
        .await()

      val adminRef = db.collection("admins").document(targetUser.userId)
      if (newRole.isStaff) {
        val existingAdmin = adminRef.get().await()
        if (existingAdmin.exists()) {
          adminRef
            .update(
              mapOf(
                "role" to newRole.name,
                "activeFlag" to true,
                "grantedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        } else {
          adminRef
            .set(
              AdminRoleRecord(
                  uid = targetUser.userId,
                  email = targetUser.email,
                  displayName = targetUser.displayName,
                  role = newRole.name,
                  activeFlag = true,
                  grantedByUid = uid,
                )
                .toCreateMap()
            )
            .await()
        }
      } else if (adminRef.get().await().exists()) {
        adminRef
          .update(mapOf("activeFlag" to false, "updatedAt" to FieldValue.serverTimestamp()))
          .await()
      }
      logAudit(actor, "ROLE_UPDATED", "users", targetUser.userId, "Assigned role ${newRole.name}")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateAccountStatus(
    targetUserId: String,
    newStatus: AccountStatus,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "users/$targetUserId"
    return try {
      requireUserId()
      db.collection("users")
        .document(targetUserId)
        .update(mapOf("accountStatus" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      logAudit(actor, "ACCOUNT_STATUS_${newStatus.name}", "users", targetUserId, "Status -> ${newStatus.name}")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePreferredLanguage(langCode: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return try {
      db.collection("users")
        .document(uid)
        .update(mapOf("preferredLanguage" to langCode, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
      Result.failure(e)
    }
  }

  suspend fun submitAthleteRegistration(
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
    existingMembers: List<Member>,
    isAdminSubmitting: Boolean,
  ): Result<Unit> {
    val path = "members"
    return try {
      val uid = requireUserId()
      val duplicate =
        existingMembers.any {
          it.fullName.equals(fullName.trim(), ignoreCase = true) &&
            it.phone.trim() == phone.trim() &&
            it.membershipStatus != MembershipStatus.INACTIVE.name
        }
      require(!duplicate) { "Duplicate athlete registration detected for this name and phone number." }

      val docRef = db.collection(path).document()
      val seqSuffix = docRef.id.takeLast(4).uppercase(Locale.US)
      val year = Calendar.getInstance().get(Calendar.YEAR)
      val membershipNo = "BWA-$year-$seqSuffix"
      val regDate = todayIso()
      val expDate = oneYearFromNowIso()
      val seed = UUID.randomUUID().toString().replace("-", "").take(16)

      val member =
        Member(
          userId = uid,
          guardianUid = if (!guardianName.isNullOrBlank()) uid else null,
          membershipNumber = membershipNo,
          fullName = fullName.trim(),
          dateOfBirth = dateOfBirth.trim(),
          photoUri = photoUri?.takeIf { it.isNotBlank() },
          address = address.trim(),
          phone = phone.trim(),
          email = email.trim(),
          emergencyContact = emergencyContact.trim(),
          guardianName = guardianName?.trim()?.takeIf { it.isNotBlank() },
          guardianPhone = guardianPhone?.trim()?.takeIf { it.isNotBlank() },
          medicalCertificateRef = medicalCertificateRef?.trim()?.takeIf { it.isNotBlank() },
          experienceYears = experienceYears.coerceIn(0L, 80L),
          martialArtsExperience = martialArtsExperience.trim().ifBlank { "Beginner" },
          beltLevel = beltLevel.trim(),
          trainingCategory = trainingCategory.trim(),
          groupId = groupId.trim(),
          membershipStatus =
            if (isAdminSubmitting) MembershipStatus.ACTIVE.name else MembershipStatus.PENDING.name,
          registrationDate = regDate,
          expirationDate = expDate,
          nfcCardStatus = NfcCardStatus.UNISSUED.name,
          qrTokenSeed = seed,
          biometricConsentGiven = false,
          facialEnrolled = false,
          insideAcademy = false,
          academyBranchId = "main_rabat",
        )
      docRef.set(member.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateMembershipStatus(
    member: Member,
    newStatus: MembershipStatus,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "members/${member.id}"
    return try {
      requireUserId()
      db.collection("members")
        .document(member.id)
        .update(
          mapOf(
            "membershipStatus" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      logAudit(
        actor,
        "MEMBERSHIP_${newStatus.name}",
        "members",
        member.id,
        "${member.fullName} (${member.membershipNumber}) -> ${newStatus.name}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun issueOrUpdateNfcCard(
    member: Member,
    cardUid: String,
    newStatus: NfcCardStatus,
    credentialType: String,
    notes: String?,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "nfc_credentials"
    return try {
      val uid = requireUserId()
      val cleanUid = cardUid.trim().uppercase(Locale.US)
      require(cleanUid.length >= 4) { "Card UID must be at least 4 characters." }

      val existingCreds =
        db.collection(path)
          .whereEqualTo("memberId", member.id)
          .get()
          .await()
          .toObjects(NfcCredential::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

      if (newStatus == NfcCardStatus.ACTIVE) {
        // Revoke previous active cards when issuing/replacing
        for (old in existingCreds.filter { it.cardUid != cleanUid && it.status == CredentialStatus.ACTIVE.name }) {
          db.collection(path)
            .document(old.id)
            .update(
              mapOf(
                "status" to CredentialStatus.REVOKED.name,
                "notes" to "Replaced by $cleanUid",
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        }
      }

      val match = existingCreds.firstOrNull { it.cardUid == cleanUid }
      val mappedCredStatus =
        when (newStatus) {
          NfcCardStatus.ACTIVE -> CredentialStatus.ACTIVE.name
          NfcCardStatus.SUSPENDED -> CredentialStatus.SUSPENDED.name
          NfcCardStatus.REVOKED, NfcCardStatus.UNISSUED -> CredentialStatus.REVOKED.name
        }

      if (match != null) {
        db.collection(path)
          .document(match.id)
          .update(
            mapOf(
              "status" to mappedCredStatus,
              "notes" to (notes ?: match.notes ?: ""),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        val credRef = db.collection(path).document()
        credRef
          .set(
            NfcCredential(
                memberId = member.id,
                userId = member.userId,
                membershipNumber = member.membershipNumber,
                cardUid = cleanUid,
                credentialType = credentialType,
                status = mappedCredStatus,
                issuedByUid = uid,
                notes = notes?.takeIf { it.isNotBlank() },
              )
              .toCreateMap()
          )
          .await()
      }

      db.collection("members")
        .document(member.id)
        .update(
          mapOf(
            "nfcCardUid" to cleanUid,
            "nfcCardStatus" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      logAudit(
        actor,
        "NFC_CARD_${newStatus.name}",
        "nfc_credentials",
        member.id,
        "Card $cleanUid for ${member.membershipNumber}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun recordFacialBiometricConsent(
    member: Member,
    consentGiven: Boolean,
    terminalId: String,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "facial_credentials"
    return try {
      requireUserId()
      val today = todayIso()
      val exp = oneYearFromNowIso()
      val existing =
        db.collection(path)
          .whereEqualTo("memberId", member.id)
          .get()
          .await()
          .toObjects(FacialCredential::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .firstOrNull()

      if (existing != null) {
        val nextStatus =
          if (consentGiven && actor.roleEnum() == UserRole.GENERAL_MANAGER) FacialStatus.ENROLLED.name
          else if (consentGiven) FacialStatus.CONSENT_PENDING.name
          else FacialStatus.REVOKED.name
        db.collection(path)
          .document(existing.id)
          .update(
            mapOf(
              "consentSigned" to consentGiven,
              "status" to nextStatus,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        val status =
          if (consentGiven && actor.roleEnum() == UserRole.GENERAL_MANAGER) FacialStatus.ENROLLED.name
          else if (consentGiven) FacialStatus.CONSENT_PENDING.name
          else FacialStatus.REVOKED.name
        db.collection(path)
          .document()
          .set(
            FacialCredential(
                memberId = member.id,
                userId = member.userId,
                consentSigned = consentGiven,
                cndpNoticeVersion = "Law-09-08-CNDP-v1",
                encryptedTemplateRef = "ENC-SHA256-${member.membershipNumber}",
                terminalId = terminalId,
                status = status,
                retentionExpiresAt = exp,
              )
              .toCreateMap()
          )
          .await()
      }

      db.collection("members")
        .document(member.id)
        .update(
          mapOf(
            "biometricConsentGiven" to consentGiven,
            "biometricConsentDate" to today,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      if (actor.roleEnum().isStaff) {
        logAudit(
          actor,
          if (consentGiven) "CNDP_BIOMETRIC_CONSENT_RECORDED" else "CNDP_BIOMETRIC_REVOKED",
          "facial_credentials",
          member.id,
          "Consent=$consentGiven",
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun saveAcademySettings(
    settings: AcademySettings,
    actor: UserProfile,
    actionType: String = "UPDATE_BRANDING",
    historySummary: String = "Updated academy identity, theme & configuration",
  ): Result<Unit> {
    val path = "academy_settings/default"
    return try {
      val uid = requireUserId()
      require(settings.academyNameAr.trim().length >= 2) { "Arabic academy name must be at least 2 characters." }
      require(settings.academyNameEn.trim().length >= 2) { "English academy name must be at least 2 characters." }
      require(isValidHexColor(settings.mainColorHex)) { "Main color must be #RRGGBB hex." }
      require(isValidHexColor(settings.secondaryColorHex)) { "Secondary color must be #RRGGBB hex." }
      require(isValidHexColor(settings.accentColorHex)) { "Accent color must be #RRGGBB hex." }

      val cleanLogo = settings.logoBase64?.takeIf { it.isNotBlank() }
      val cleanSplash = settings.splashBgBase64?.takeIf { it.isNotBlank() }
      if (cleanLogo != null) require(cleanLogo.length <= 220_000) { "Logo image exceeds cloud size limit." }
      if (cleanSplash != null) require(cleanSplash.length <= 280_000) { "Splash image exceeds cloud size limit." }

      val cleanSettings =
        settings.copy(
          academyNameAr = settings.academyNameAr.trim(),
          academyNameEn = settings.academyNameEn.trim(),
          branchName = settings.branchName.trim().ifBlank { AcademySettings.DEFAULT_BRANCH },
          mainColorHex = settings.mainColorHex.trim().uppercase(Locale.US),
          secondaryColorHex = settings.secondaryColorHex.trim().uppercase(Locale.US),
          accentColorHex = settings.accentColorHex.trim().uppercase(Locale.US),
          splashTitle = settings.splashTitle.trim().ifBlank { AcademySettings.DEFAULT_SPLASH_TITLE },
          splashSubtitle = settings.splashSubtitle.trim().ifBlank { AcademySettings.DEFAULT_SPLASH_SUBTITLE },
          welcomeMessageAr = settings.welcomeMessageAr.trim().ifBlank { AcademySettings.DEFAULT_WELCOME_AR },
          welcomeMessageEn = settings.welcomeMessageEn.trim().ifBlank { AcademySettings.DEFAULT_WELCOME_EN },
          logoBase64 = cleanLogo,
          splashBgBase64 = cleanSplash,
          updatedByUid = uid,
        )

      val ref = db.collection("academy_settings").document("default")
      if (ref.get().await().exists()) {
        val updates =
          mutableMapOf<String, Any>(
            "academyNameAr" to cleanSettings.academyNameAr,
            "academyNameEn" to cleanSettings.academyNameEn,
            "branchName" to cleanSettings.branchName,
            "annualFeeMad" to cleanSettings.annualFeeMad,
            "monthlyFeeMad" to cleanSettings.monthlyFeeMad,
            "specialFeeMad" to cleanSettings.specialFeeMad,
            "offlineGraceHours" to cleanSettings.offlineGraceHours,
            "cndpPolicyVersion" to cleanSettings.cndpPolicyVersion,
            "facialAccessEnabled" to cleanSettings.facialAccessEnabled,
            "mainColorHex" to cleanSettings.mainColorHex,
            "secondaryColorHex" to cleanSettings.secondaryColorHex,
            "accentColorHex" to cleanSettings.accentColorHex,
            "themeMode" to cleanSettings.themeMode,
            "splashTitle" to cleanSettings.splashTitle,
            "splashSubtitle" to cleanSettings.splashSubtitle,
            "welcomeMessageAr" to cleanSettings.welcomeMessageAr,
            "welcomeMessageEn" to cleanSettings.welcomeMessageEn,
            "logoBase64" to (cleanLogo ?: FieldValue.delete()),
            "splashBgBase64" to (cleanSplash ?: FieldValue.delete()),
            "contactPhone" to cleanSettings.contactPhone.trim(),
            "contactWhatsapp" to cleanSettings.contactWhatsapp.trim(),
            "contactEmail" to cleanSettings.contactEmail.trim(),
            "contactAddress" to cleanSettings.contactAddress.trim(),
            "contactSocial" to cleanSettings.contactSocial.trim(),
            "updatedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ref.update(updates).await()
      } else {
        ref.set(cleanSettings.toCreateMap()).await()
      }

      runCatching {
        db.collection("branding_history")
          .document()
          .set(
            BrandingHistoryRecord(
                actorUid = uid,
                actorName = actor.displayName.ifBlank { actor.email },
                actionType = actionType,
                summary = historySummary.take(300),
                mainColorHex = cleanSettings.mainColorHex,
                secondaryColorHex = cleanSettings.secondaryColorHex,
                accentColorHex = cleanSettings.accentColorHex,
                themeMode = cleanSettings.themeMode,
                academyNameAr = cleanSettings.academyNameAr,
                academyNameEn = cleanSettings.academyNameEn,
              )
              .toCreateMap()
          )
          .await()
      }

      logAudit(actor, actionType, "academy_settings", "default", historySummary)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun restoreDefaultBranding(
    currentSettings: AcademySettings,
    actor: UserProfile,
  ): Result<Unit> {
    val restored = AcademySettings.restoreIdentityDefaults(currentSettings)
    return saveAcademySettings(
      settings = restored,
      actor = actor,
      actionType = "RESTORE_DEFAULT",
      historySummary = "Restored default Black Wolf identity (#060911, #0B1324, #D4AF37, BLACK theme)",
    )
  }

  suspend fun createTrainingCategory(
    nameAr: String,
    nameEn: String,
    description: String?,
    monthlyFeeMad: Double,
  ): Result<Unit> {
    val path = "training_categories"
    return try {
      val uid = requireUserId()
      require(nameAr.trim().length >= 2 && nameEn.trim().length >= 2) { "Arabic and English names required." }
      require(monthlyFeeMad >= 0.0 && monthlyFeeMad <= 100_000.0) { "Invalid monthly fee." }
      db.collection(path)
        .document()
        .set(
          TrainingCategoryItem(
              nameAr = nameAr.trim(),
              nameEn = nameEn.trim(),
              description = description?.trim()?.takeIf { it.isNotBlank() },
              monthlyFeeMad = monthlyFeeMad,
              status = "ACTIVE",
              createdByUid = uid,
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

  suspend fun updateTrainingCategory(
    item: TrainingCategoryItem,
    nameAr: String,
    nameEn: String,
    description: String?,
    monthlyFeeMad: Double,
    status: String,
  ): Result<Unit> {
    val path = "training_categories/${item.id}"
    return try {
      requireUserId()
      require(nameAr.trim().length >= 2 && nameEn.trim().length >= 2) { "Category name must be >= 2 characters." }
      val updates =
        mutableMapOf<String, Any>(
          "nameAr" to nameAr.trim(),
          "nameEn" to nameEn.trim(),
          "description" to (description?.trim()?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
          "monthlyFeeMad" to monthlyFeeMad.coerceIn(0.0, 100_000.0),
          "status" to status,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("training_categories").document(item.id).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteTrainingCategory(categoryId: String): Result<Unit> {
    val path = "training_categories/$categoryId"
    return try {
      requireUserId()
      db.collection("training_categories").document(categoryId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun createBeltLevel(
    nameAr: String,
    nameEn: String,
    colorHex: String,
    sortOrder: Long,
  ): Result<Unit> {
    val path = "belt_levels"
    return try {
      val uid = requireUserId()
      require(nameAr.trim().length >= 2 && nameEn.trim().length >= 2) { "Belt AR and EN names required." }
      require(isValidHexColor(colorHex)) { "Invalid belt hex color." }
      db.collection(path)
        .document()
        .set(
          BeltLevelItem(
              nameAr = nameAr.trim(),
              nameEn = nameEn.trim(),
              colorHex = colorHex.trim().uppercase(Locale.US),
              sortOrder = sortOrder.coerceIn(0L, 500L),
              createdByUid = uid,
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

  suspend fun updateBeltLevel(
    item: BeltLevelItem,
    nameAr: String,
    nameEn: String,
    colorHex: String,
    sortOrder: Long,
  ): Result<Unit> {
    val path = "belt_levels/${item.id}"
    return try {
      requireUserId()
      require(nameAr.trim().length >= 2 && nameEn.trim().length >= 2) { "Belt names required." }
      require(isValidHexColor(colorHex)) { "Invalid hex color." }
      db.collection("belt_levels")
        .document(item.id)
        .update(
          mapOf(
            "nameAr" to nameAr.trim(),
            "nameEn" to nameEn.trim(),
            "colorHex" to colorHex.trim().uppercase(Locale.US),
            "sortOrder" to sortOrder.coerceIn(0L, 500L),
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

  suspend fun swapBeltOrder(first: BeltLevelItem, second: BeltLevelItem): Result<Unit> {
    return try {
      requireUserId()
      val batch = db.batch()
      val firstRef = db.collection("belt_levels").document(first.id)
      val secondRef = db.collection("belt_levels").document(second.id)
      batch.update(firstRef, mapOf("sortOrder" to second.sortOrder, "updatedAt" to FieldValue.serverTimestamp()))
      batch.update(secondRef, mapOf("sortOrder" to first.sortOrder, "updatedAt" to FieldValue.serverTimestamp()))
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "belt_levels")
      Result.failure(e)
    }
  }

  suspend fun deleteBeltLevel(beltId: String): Result<Unit> {
    val path = "belt_levels/$beltId"
    return try {
      requireUserId()
      db.collection("belt_levels").document(beltId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updateMemberProfileByAdmin(
    member: Member,
    fullName: String,
    phone: String,
    email: String,
    address: String,
    beltLevel: String,
    trainingCategory: String,
    groupId: String,
    expirationDate: String,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "members/${member.id}"
    return try {
      requireUserId()
      require(fullName.trim().length >= 2) { "Athlete name required." }
      db.collection("members")
        .document(member.id)
        .update(
          mapOf(
            "fullName" to fullName.trim(),
            "phone" to phone.trim(),
            "email" to email.trim(),
            "address" to address.trim(),
            "beltLevel" to beltLevel.trim(),
            "trainingCategory" to trainingCategory.trim(),
            "groupId" to groupId.trim(),
            "expirationDate" to expirationDate.trim(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      logAudit(actor, "MEMBER_EDITED", "members", member.id, "Updated profile for ${fullName.trim()}")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun createManualUser(
    displayName: String,
    email: String,
    phone: String?,
    role: UserRole,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "users"
    return try {
      val actorUid = requireUserId()
      require(role != UserRole.GENERAL_MANAGER) { "Cannot manually create a General Manager account." }
      require(displayName.trim().isNotEmpty() && email.trim().contains("@")) { "Valid name and email required." }

      val docRef = db.collection(path).document()
      val newUid = docRef.id
      val profile =
        UserProfile(
          id = newUid,
          userId = newUid,
          displayName = displayName.trim(),
          email = email.trim(),
          phone = phone?.trim()?.takeIf { it.isNotBlank() },
          role = role.name,
          accountStatus = AccountStatus.ACTIVE.name,
          preferredLanguage = "ar",
          academyBranchId = "main_rabat",
        )
      docRef.set(profile.toCreateMap()).await()

      if (role.isStaff) {
        db.collection("admins")
          .document(newUid)
          .set(
            AdminRoleRecord(
                uid = newUid,
                email = profile.email,
                displayName = profile.displayName,
                role = role.name,
                activeFlag = true,
                grantedByUid = actorUid,
              )
              .toCreateMap()
          )
          .await()
      }
      logAudit(actor, "USER_CREATED", "users", newUid, "Added ${profile.displayName} (${role.name})")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserDetails(
    target: UserProfile,
    displayName: String,
    email: String,
    phone: String?,
    role: UserRole,
    status: AccountStatus,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "users/${target.userId}"
    return try {
      val actorUid = requireUserId()
      require(displayName.trim().isNotEmpty() && email.trim().contains("@")) { "Valid name and email required." }
      val effectiveRole =
        if (target.role == UserRole.GENERAL_MANAGER.name) UserRole.GENERAL_MANAGER else role

      val updates =
        mutableMapOf<String, Any>(
          "displayName" to displayName.trim(),
          "email" to email.trim(),
          "phone" to (phone?.trim()?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
          "role" to effectiveRole.name,
          "accountStatus" to status.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("users").document(target.userId).update(updates).await()

      val adminRef = db.collection("admins").document(target.userId)
      if (effectiveRole.isStaff) {
        val snap = adminRef.get().await()
        if (snap.exists()) {
          adminRef
            .update(
              mapOf(
                "role" to effectiveRole.name,
                "activeFlag" to (status == AccountStatus.ACTIVE),
                "displayName" to displayName.trim(),
                "grantedByUid" to actorUid,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        } else {
          adminRef
            .set(
              AdminRoleRecord(
                  uid = target.userId,
                  email = email.trim(),
                  displayName = displayName.trim(),
                  role = effectiveRole.name,
                  activeFlag = (status == AccountStatus.ACTIVE),
                  grantedByUid = actorUid,
                )
                .toCreateMap()
            )
            .await()
        }
      } else if (adminRef.get().await().exists()) {
        adminRef.update(mapOf("activeFlag" to false, "updatedAt" to FieldValue.serverTimestamp())).await()
      }

      logAudit(actor, "USER_UPDATED", "users", target.userId, "Edited ${displayName.trim()} (${effectiveRole.name})")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteNonGmUser(target: UserProfile, actor: UserProfile): Result<Unit> {
    val path = "users/${target.userId}"
    return try {
      requireUserId()
      require(target.role != UserRole.GENERAL_MANAGER.name && target.userId != actor.userId) {
        "Cannot delete the General Manager account."
      }
      db.collection("users").document(target.userId).delete().await()
      val adminRef = db.collection("admins").document(target.userId)
      if (adminRef.get().await().exists()) {
        adminRef.delete().await()
      }
      logAudit(actor, "USER_DELETED", "users", target.userId, "Deleted ${target.displayName} (${target.email})")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun logAudit(
    actor: UserProfile,
    action: String,
    targetCollection: String,
    targetId: String,
    details: String,
  ) {
    runCatching {
      val uid = auth.currentUser?.uid ?: return
      db.collection("audit_logs")
        .document()
        .set(
          AuditLog(
              actorUid = uid,
              actorName = actor.displayName.ifBlank { actor.email },
              actorRole = actor.role,
              action = action.take(80),
              targetCollection = targetCollection.take(60),
              targetId = targetId.take(128),
              details = details.take(500),
            )
            .toCreateMap()
        )
        .await()
    }
  }
}
