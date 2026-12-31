package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.InetAddress
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

class RedActivaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val verifyHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para operar en Red Activa.")
    }

    fun isOwnerAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun requireAdmin() {
        if (!isOwnerAdmin()) {
            throw SecurityException("Acceso restringido al administrador propietario.")
        }
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operationType: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operationType, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada; lectura bloqueada." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.also { loaded ->
                            if (BuildConfig.DEBUG) {
                                Log.i(
                                    "RedActivaData",
                                    "Perfil cargado uid=$userId inviteCode=${loaded.inviteCode} phonePresent=${loaded.phone.isNotBlank()} fromCache=${snapshot.metadata.isFromCache}"
                                )
                            }
                        }
                    } else {
                        if (BuildConfig.DEBUG) {
                            Log.i("RedActivaData", "Perfil inexistente para uid=$userId (fromCache=${snapshot.metadata.isFromCache})")
                        }
                        null
                    }
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeBarrioStats(barrioId: String): Flow<BarrioStats?> = flow {
        val uid = requireUserId()
        val path = "barrios/$barrioId"
        emitAll(
            db.collection("barrios").document(barrioId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(BarrioStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeBarrioAlerts(barrioId: String): Flow<List<PanicAlert>> = flow {
        val uid = requireUserId()
        val cleanBarrioId = barrioId.trim().take(64)
        val path = "alerts"
        emitAll(
            db.collection("alerts")
                .whereEqualTo("barrioId", cleanBarrioId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PanicAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAlertMessages(alertId: String, barrioId: String): Flow<List<AlertMessage>> = flow {
        val uid = requireUserId()
        val path = "alerts/$alertId/messages"
        emitAll(
            db.collection("alerts").document(alertId).collection("messages")
                .whereEqualTo("barrioId", barrioId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AlertMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeBarrioReports(barrioId: String): Flow<List<IncidentReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection("reports")
                .whereEqualTo("barrioId", barrioId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(IncidentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        // Tope local sin orderBy para no exigir índice compuesto (barrioId + createdAt DESC) en Firestore.
                        .take(REPORTS_HISTORY_LIMIT)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMunicipalityBarrios(municipality: String): Flow<List<BarrioStats>> = flow {
        val uid = requireUserId()
        val path = "barrios"
        emitAll(
            db.collection("barrios")
                .whereEqualTo("municipality", municipality)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BarrioStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMunicipalityAlerts(municipality: String): Flow<List<PanicAlert>> = flow {
        val uid = requireUserId()
        val cleanMuni = BuenosAiresCatalog.canonicalMunicipalityLabel(municipality)
            .ifBlank { municipality.trim() }
            .take(60)
        val path = "alerts"
        emitAll(
            db.collection("alerts")
                .whereEqualTo("municipality", cleanMuni)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PanicAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMunicipalityReports(municipality: String): Flow<List<IncidentReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection("reports")
                .whereEqualTo("municipality", municipality)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(IncidentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        // Tope local sin orderBy para no exigir índice compuesto (municipality + createdAt DESC) en Firestore.
                        .take(REPORTS_HISTORY_LIMIT)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeBarrioMembers(barrioId: String): Flow<List<BarrioMember>> = flow {
        val uid = requireUserId()
        val cleanBarrioId = barrioId.trim().take(64)
        val path = "barrio_members"
        emitAll(
            db.collection("barrio_members")
                .whereEqualTo("barrioId", cleanBarrioId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BarrioMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMunicipalityMembers(municipality: String): Flow<List<BarrioMember>> = flow {
        val uid = requireUserId()
        val cleanMuni = BuenosAiresCatalog.canonicalMunicipalityLabel(municipality)
            .ifBlank { municipality.trim() }
            .take(60)
        val path = "barrio_members"
        emitAll(
            db.collection("barrio_members")
                .whereEqualTo("municipality", cleanMuni)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BarrioMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeBarrioMembersCount(barrioId: String): Flow<Long> =
        observeBarrioMembers(barrioId).map { list ->
            val now = System.currentTimeMillis()
            list.count { it.isCurrentlyLive(now) }.toLong()
        }

    fun observeMunicipalityMembersCount(municipality: String): Flow<Long> =
        observeMunicipalityMembers(municipality).map { list ->
            val now = System.currentTimeMillis()
            list.count { it.isCurrentlyLive(now) }.toLong()
        }

    fun observeBarrioChatMessages(barrioId: String): Flow<List<BarrioChatMessage>> = flow {
        val uid = requireUserId()
        val path = "barrios/$barrioId/chat_messages"
        emitAll(
            db.collection("barrios").document(barrioId).collection("chat_messages")
                .whereEqualTo("barrioId", barrioId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BarrioChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        // Tope local sin orderBy para evitar pérdida de mensajes UUID o error de índice compuesto.
                        .takeLast(CHAT_HISTORY_LIMIT)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMunicipalityChatMessages(muniId: String): Flow<List<MunicipalityChatMessage>> = flow {
        val uid = requireUserId()
        val path = "municipality_chats/$muniId/chat_messages"
        emitAll(
            db.collection("municipality_chats").document(muniId).collection("chat_messages")
                .whereEqualTo("muniId", muniId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MunicipalityChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        // Tope local sin orderBy para evitar pérdida de mensajes UUID o error de índice compuesto.
                        .takeLast(CHAT_HISTORY_LIMIT)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeFamilyLinks(userId: String): Flow<List<FamilyLink>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada; lectura bloqueada." }
        val path = "family_links"
        emitAll(
            db.collection("family_links")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(FamilyLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    if (BuildConfig.DEBUG) {
                        Log.i(
                            "RedActivaData",
                            "family_links cargados uid=$userId total=${items.size} accepted=${items.count { it.isAccepted }} fromCache=${snapshot.metadata.isFromCache}"
                        )
                    }
                    items
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeFamilyQuickMessages(linkId: String): Flow<List<FamilyQuickMessage>> = flow {
        val uid = requireUserId()
        val path = "family_links/$linkId/quick_messages"
        emitAll(
            db.collection("family_links")
                .document(linkId)
                .collection("quick_messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FamilyQuickMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        // Tope local sin orderBy para evitar pérdida de mensajes UUID o error de índice compuesto.
                        .takeLast(CHAT_HISTORY_LIMIT)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeRelativeHabitualZones(linkId: String): Flow<List<RelativeHabitualZone>> = flow {
        val uid = requireUserId()
        val path = "family_links/$linkId/habitual_zones"
        emitAll(
            db.collection("family_links")
                .document(linkId)
                .collection("habitual_zones")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RelativeHabitualZone::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAuthorizedFamilyLocations(userId: String): Flow<List<FamilyLiveLocation>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada; lectura bloqueada." }
        val path = "family_locations"
        emitAll(
            db.collection("family_locations")
                .whereArrayContains("authorizedViewerUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FamilyLiveLocation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeWalkSessions(userId: String): Flow<List<WalkSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada; lectura bloqueada." }
        val path = "users/$userId/walk_sessions"
        emitAll(
            db.collection("users").document(userId).collection("walk_sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(WALK_SESSIONS_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WalkSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCameraInquiries(userId: String): Flow<List<CameraInquiry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada; lectura bloqueada." }
        val path = "camera_inquiries"
        emitAll(
            db.collection("camera_inquiries")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CameraInquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyPlusRequests(userId: String): Flow<List<PlusRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada; lectura bloqueada." }
        val path = "plus_requests"
        emitAll(
            db.collection("plus_requests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PlusRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeActiveGlobalSponsors(): Flow<List<NeighborhoodSponsor>> = flow {
        val uid = requireUserId()
        val path = "neighborhood_sponsors"
        emitAll(
            db.collection("neighborhood_sponsors")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(NeighborhoodSponsor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMonetizationConfig(): Flow<AppMonetizationConfig?> = flow {
        val uid = requireUserId()
        val path = "app_config/monetization"
        emitAll(
            db.collection("app_config").document("monetization")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(AppMonetizationConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeAllPlusRequestsForAdmin(): Flow<List<PlusRequest>> = flow {
        val uid = requireUserId()
        requireAdmin()
        val path = "plus_requests"
        emitAll(
            db.collection("plus_requests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(ADMIN_LIST_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PlusRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        requireAdmin()
        val path = "users"
        emitAll(
            db.collection("users")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(ADMIN_LIST_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeActivationCodesAdmin(): Flow<List<ActivationCodeEntry>> = flow {
        val uid = requireUserId()
        requireAdmin()
        val path = "activation_codes"
        emitAll(
            db.collection("activation_codes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(ADMIN_LIST_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ActivationCodeEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllSponsorsAdmin(): Flow<List<NeighborhoodSponsor>> = flow {
        val uid = requireUserId()
        requireAdmin()
        val path = "neighborhood_sponsors"
        emitAll(
            db.collection("neighborhood_sponsors")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(ADMIN_LIST_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(NeighborhoodSponsor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllCameraInquiriesForAdmin(): Flow<List<CameraInquiry>> = flow {
        val uid = requireUserId()
        requireAdmin()
        val path = "camera_inquiries"
        emitAll(
            db.collection("camera_inquiries")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(ADMIN_LIST_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CameraInquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun registerNeighborProfile(
        fullName: String,
        phone: String,
        municipality: String,
        barrioId: String,
        barrioName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        invitedByCode: String,
        trustedContactName: String,
        trustedContactPhone: String,
        medicalConditions: String = "",
        medications: String = "",
        medicalNotes: String = ""
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(60)
            val cleanPhone = phone.trim().take(25)
            val cleanMunicipality = BuenosAiresCatalog.canonicalMunicipalityLabel(municipality)
                .ifBlank { municipality.trim() }
                .take(60)
            val cleanBarrioName = barrioName.trim().take(60)
            val cleanAddress = address.trim().take(120)

            require(cleanName.length >= 2) { "Ingresá tu nombre completo (mín. 2 caracteres)." }
            require(cleanPhone.length >= 6) { "Ingresá un teléfono válido (mín. 6 dígitos)." }
            require(cleanMunicipality.length >= 2) { "Seleccioná un municipio." }
            require(cleanBarrioName.length >= 2) { "Seleccioná o escribí tu barrio." }
            require(cleanAddress.length >= 4) { "Ingresá tu dirección completa." }

            val ownInviteCode = (100000 + java.security.SecureRandom().nextInt(900000)).toString()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val existingUser = userRef.get().await()

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "fullName" to cleanName,
                "phone" to cleanPhone,
                "municipality" to cleanMunicipality,
                "barrioId" to barrioId,
                "barrioName" to cleanBarrioName,
                "address" to cleanAddress,
                "latitude" to latitude,
                "longitude" to longitude,
                "planTier" to PlanTier.FREE.name,
                "inviteCode" to ownInviteCode,
                "invitedNeighborsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (invitedByCode.trim().isNotEmpty()) {
                payload["invitedByCode"] = invitedByCode.trim().uppercase().take(16)
            }
            if (trustedContactName.trim().isNotEmpty()) {
                payload["trustedContactName"] = trustedContactName.trim().take(60)
            }
            if (trustedContactPhone.trim().isNotEmpty()) {
                payload["trustedContactPhone"] = trustedContactPhone.trim().take(25)
            }
            if (medicalConditions.trim().isNotEmpty()) {
                payload["medicalConditions"] = medicalConditions.trim().take(200)
            }
            if (medications.trim().isNotEmpty()) {
                payload["medications"] = medications.trim().take(200)
            }
            if (medicalNotes.trim().isNotEmpty()) {
                payload["medicalNotes"] = medicalNotes.trim().take(200)
            }

            if (!existingUser.exists()) {
                userRef.set(payload.filterValues { it != null }).await()

                val memberRef = db.collection("barrio_members").document(uid)
                path = memberRef.path
                memberRef.set(
                    mapOf(
                        "userId" to uid,
                        "barrioId" to barrioId,
                        "municipality" to cleanMunicipality,
                        "isOnline" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val barrioRef = db.collection("barrios").document(barrioId)
                path = barrioRef.path
                val barrioSnap = barrioRef.get().await()
                if (barrioSnap.exists()) {
                    barrioRef.update(
                        mapOf(
                            "registeredCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    barrioRef.set(
                        mapOf(
                            "barrioId" to barrioId,
                            "name" to cleanBarrioName,
                            "municipality" to cleanMunicipality,
                            "centerLat" to latitude,
                            "centerLng" to longitude,
                            "registeredCount" to 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                if (BuildConfig.DEBUG) {
                    Log.i("RedActivaData", "registerNeighborProfile omitido: users/$uid ya existe; se preservan datos e inviteCode=${existingUser.getString("inviteCode")}")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncBarrioMembership(profile: UserProfile): Result<Unit> =
        syncBarrioMembershipForZone(
            barrioId = profile.barrioId,
            barrioName = profile.barrioName,
            municipality = profile.municipality,
            centerLat = profile.latitude,
            centerLng = profile.longitude
        )

    suspend fun syncBarrioMembershipForZone(
        barrioId: String,
        barrioName: String,
        municipality: String,
        centerLat: Double,
        centerLng: Double
    ): Result<Unit> {
        var path = "barrio_members/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanBarrioId = barrioId.trim().take(64)
            val cleanMuni = BuenosAiresCatalog.canonicalMunicipalityLabel(municipality)
                .ifBlank { municipality.trim() }
                .take(60)
            if (cleanBarrioId.length < 2 || cleanMuni.length < 2) {
                return Result.success(Unit)
            }
            val memberRef = db.collection("barrio_members").document(uid)
            path = memberRef.path
            memberRef.set(
                mapOf(
                    "userId" to uid,
                    "barrioId" to cleanBarrioId,
                    "municipality" to cleanMuni,
                    "isOnline" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val barrioRef = db.collection("barrios").document(cleanBarrioId)
            path = barrioRef.path
            val barrioSnap = barrioRef.get().await()
            if (!barrioSnap.exists()) {
                barrioRef.set(
                    mapOf(
                        "barrioId" to cleanBarrioId,
                        "name" to barrioName.take(60).ifBlank { "Barrio" },
                        "municipality" to cleanMuni,
                        "centerLat" to centerLat,
                        "centerLng" to centerLng,
                        "registeredCount" to 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendPresenceHeartbeat(
        barrioId: String,
        municipality: String,
        isOnline: Boolean = true
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val cleanBarrioId = barrioId.trim().take(64)
        val cleanMuni = BuenosAiresCatalog.canonicalMunicipalityLabel(municipality)
            .ifBlank { municipality.trim() }
            .take(60)
        if (cleanBarrioId.length < 2 || cleanMuni.length < 2) return Result.success(Unit)
        val path = "barrio_members/$uid"
        return try {
            db.collection("barrio_members").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "barrioId" to cleanBarrioId,
                    "municipality" to cleanMuni,
                    "isOnline" to isOnline,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTrustedContact(name: String, phone: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            val cleanPhone = phone.trim().take(25)
            require(cleanName.length >= 2 && cleanPhone.length >= 6) {
                "Completá nombre y teléfono del contacto familiar."
            }
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "trustedContactName" to cleanName,
                    "trustedContactPhone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHomeLocation(latitude: Double, longitude: Double): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                "Coordenadas fuera de rango."
            }
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMedicalInfo(
        medicalConditions: String,
        medications: String,
        medicalNotes: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "medicalConditions" to medicalConditions.trim().take(200),
                    "medications" to medications.trim().take(200),
                    "medicalNotes" to medicalNotes.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNeighborProfile(
        fullName: String,
        phone: String,
        municipality: String,
        barrioId: String,
        barrioName: String,
        address: String,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(60)
            val cleanPhone = phone.trim().take(25)
            val cleanMunicipality = BuenosAiresCatalog.canonicalMunicipalityLabel(municipality)
                .ifBlank { municipality.trim() }
                .take(60)
            val cleanBarrioId = barrioId.trim().take(64)
            val cleanBarrioName = barrioName.trim().take(60)
            val cleanAddress = address.trim().take(120)

            require(cleanName.length >= 2) { "Ingresá tu nombre completo (mín. 2 caracteres)." }
            require(cleanPhone.length >= 6) { "Ingresá un teléfono válido (mín. 6 dígitos)." }
            require(cleanMunicipality.length >= 2) { "Seleccioná un municipio." }
            require(cleanBarrioId.length >= 2) { "Barrio inválido." }
            require(cleanBarrioName.length >= 2) { "Seleccioná o escribí tu barrio." }
            require(cleanAddress.length >= 4) { "Ingresá tu dirección completa." }
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                "Coordenadas fuera de rango."
            }

            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "fullName" to cleanName,
                    "phone" to cleanPhone,
                    "municipality" to cleanMunicipality,
                    "barrioId" to cleanBarrioId,
                    "barrioName" to cleanBarrioName,
                    "address" to cleanAddress,
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun downgradeToFreePlan(): Result<Unit> {
        val uidOrPlaceholder = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidOrPlaceholder"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "planTier" to PlanTier.FREE.name,
                    "planExpiresAtMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun downgradeExpiredPlanIfNeeded(
        profile: UserProfile,
        nowMs: Long = System.currentTimeMillis()
    ): Result<Boolean> {
        val status = resolveEffectivePlan(profile, nowMs)
        if (!status.isExpired || profile.planTier == PlanTier.FREE.name) {
            return Result.success(false)
        }
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            if (uid != profile.userId && !isOwnerAdmin()) return Result.success(false)
            db.collection("users").document(profile.userId).update(
                mapOf(
                    "planTier" to PlanTier.FREE.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimReferralTrialIfEligible(
        profile: UserProfile,
        linkId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Result<Boolean> {
        if (profile.referralTrialUsed || linkId.isBlank()) return Result.success(false)
        val current = resolveEffectivePlan(profile, nowMs)
        // Nunca pisar un Plan Plus pago/vigente con más de 7 días restantes
        if (current.effectiveTier == PlanTier.PLUS &&
            (current.expiresAtMs == 0L || current.expiresAtMs - nowMs > TRIAL_DURATION_MS)
        ) {
            return Result.success(false)
        }
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            if (uid != profile.userId) return Result.success(false)
            val expiresAtMs = nowMs + TRIAL_DURATION_MS
            db.collection("users").document(uid).update(
                mapOf(
                    "planTier" to PlanTier.TRIAL.name,
                    "planExpiresAtMs" to expiresAtMs,
                    "planSource" to PlanSource.REFERRAL_TRIAL,
                    "referralTrialUsed" to true,
                    "referralTrialGrantedAtMs" to nowMs,
                    "referralTrialLinkId" to linkId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun isSafePublicHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return false
        val addr = runCatching { InetAddress.getByName(host) }.getOrNull()
        if (addr != null) {
            if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress) {
                return false
            }
        }
        return true
    }

    private suspend fun callPaymentVerifyEndpoint(
        verifyUrl: String,
        payloadJson: JSONObject
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        try {
            if (!isSafePublicHttpsUrl(verifyUrl)) {
                return@withContext Result.failure(IllegalArgumentException("URL de verificación inválida."))
            }
            val idToken = auth.currentUser?.getIdToken(false)?.await()?.token
                ?: return@withContext Result.failure(IllegalStateException("Sesión sin token válido."))
            val body = payloadJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url(verifyUrl.trim())
                .addHeader("Authorization", "Bearer $idToken")
                .post(body)
                .build()
            verifyHttpClient.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Verificación automática HTTP ${resp.code}"))
                }
                val json = runCatching { JSONObject(text) }.getOrDefault(JSONObject())
                Result.success(json)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitPlusRequest(
        profile: UserProfile,
        transferReference: String,
        paymentVerifyUrl: String = ""
    ): Result<String> {
        var path = "plus_requests"
        return try {
            val uid = requireUserId()
            val refText = transferReference.trim().take(80)
            require(refText.length >= 6 && refText.any { it.isDigit() }) {
                "Ingresá el N° de operación real de Mercado Pago (mín. 6 caracteres con números)."
            }
            val docId = "plus_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("plus_requests").document(docId)
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "fullName" to profile.fullName.take(60).ifBlank { "Vecino" },
                "barrioId" to profile.barrioId,
                "transferReference" to refText,
                "amountArs" to DEFAULT_PLUS_ARS,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val userEmail = auth.currentUser?.email.orEmpty().trim().take(120)
            if (userEmail.isNotBlank()) {
                payload["userEmail"] = userEmail
            }
            docRef.set(payload).await()

            val cleanVerifyUrl = paymentVerifyUrl.trim()
            if (cleanVerifyUrl.isNotEmpty()) {
                val verifyResult = callPaymentVerifyEndpoint(
                    cleanVerifyUrl,
                    JSONObject().apply {
                        put("type", "PLUS")
                        put("operationId", refText)
                        put("requestId", docId)
                        put("uid", uid)
                        put("amountArs", DEFAULT_PLUS_ARS)
                    }
                ).getOrNull()
                if (verifyResult != null && verifyResult.optBoolean("verified", false)) {
                    val codeFromServer = verifyResult.optString("activationCode", "").trim()
                    if (codeFromServer.isNotEmpty()) {
                        redeemActivationCode(codeFromServer).getOrThrow()
                    }
                    return Result.success("¡Pago corroborado al instante! Plan Familia Plus activado.")
                }
            }

            Result.success(
                "Comprobante #$refText enviado. Si pagaste por Mercado Pago, se valida en minutos o podés usar tu código de activación."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemActivationCode(rawCode: String): Result<Unit> {
        val cleanCode = rawCode.trim().uppercase().take(40)
        var path = "activation_codes/$cleanCode"
        return try {
            val uid = requireUserId()
            require(cleanCode.matches(Regex("^[A-Z0-9_\\-]{6,40}$"))) {
                "Ingresá un código de activación válido (ej. RA-PLUS-XXXXXX)."
            }
            val codeRef = db.collection("activation_codes").document(cleanCode)
            val snap = codeRef.get().await()
            if (!snap.exists()) {
                throw IllegalStateException("Código inexistente. Verificá que esté bien escrito.")
            }
            val used = snap.getBoolean("used") ?: true
            if (used) {
                throw IllegalStateException("Ese código de activación ya fue utilizado.")
            }

            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            batch.update(
                codeRef,
                mapOf(
                    "used" to true,
                    "usedByUid" to uid,
                    "usedAt" to FieldValue.serverTimestamp()
                )
            )
            val expiresAtMs = System.currentTimeMillis() + 30L * DAY_MS
            batch.update(
                userRef,
                mapOf(
                    "planTier" to PlanTier.PLUS.name,
                    "planExpiresAtMs" to expiresAtMs,
                    "planSource" to PlanSource.CODE,
                    "redeemedCode" to cleanCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            path = "${codeRef.path}+${userRef.path}"
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitGlobalSponsor(
        profile: UserProfile,
        businessName: String,
        categoryLabel: String,
        description: String,
        phone: String,
        mpOperationId: String,
        paymentVerifyUrl: String = ""
    ): Result<String> {
        var path = "neighborhood_sponsors"
        return try {
            val uid = requireUserId()
            val cleanBusiness = businessName.trim().take(60)
            val cleanCategory = categoryLabel.trim().take(50)
            val cleanDesc = description.trim().take(140)
            val cleanPhone = phone.trim().take(25)
            val cleanOpId = mpOperationId.trim().take(60)

            require(cleanBusiness.length >= 2) { "Ingresá el nombre del comercio (mín. 2 caracteres)." }
            require(cleanCategory.length >= 2) { "Indicá el rubro o categoría." }
            require(cleanPhone.length >= 6) { "Ingresá un teléfono o WhatsApp válido." }
            require(cleanOpId.length >= 4) { "Ingresá el N° de operación de Mercado Pago (mín. 4 caracteres)." }

            val sponsorId = "spon_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("neighborhood_sponsors").document(sponsorId)
            path = docRef.path
            docRef.set(
                mapOf(
                    "sponsorId" to sponsorId,
                    "ownerUid" to uid,
                    "businessName" to cleanBusiness,
                    "categoryLabel" to cleanCategory,
                    "description" to cleanDesc,
                    "phone" to cleanPhone,
                    "municipality" to profile.municipality.trim().take(60),
                    "paymentMethod" to "MERCADO_PAGO",
                    "mpOperationId" to cleanOpId,
                    "active" to false,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val cleanVerifyUrl = paymentVerifyUrl.trim()
            if (cleanVerifyUrl.isNotEmpty()) {
                val verifyResult = callPaymentVerifyEndpoint(
                    cleanVerifyUrl,
                    JSONObject().apply {
                        put("type", "SPONSOR")
                        put("operationId", cleanOpId)
                        put("sponsorId", sponsorId)
                        put("uid", uid)
                    }
                ).getOrNull()
                if (verifyResult != null && verifyResult.optBoolean("verified", false)) {
                    return Result.success("¡Pago corroborado! Tu Comercio Amigo '$cleanBusiness' ya está publicado en toda la red.")
                }
            }

            Result.success(
                "Solicitud de Comercio Amigo '$cleanBusiness' enviada con operación #$cleanOpId. Se publicará globalmente al corroborarse el pago."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approvePlusRequestAdmin(request: PlusRequest): Result<Unit> {
        val path = "plus_requests/${request.id}"
        return try {
            requireUserId()
            requireAdmin()
            val batch = db.batch()
            batch.update(
                db.collection("plus_requests").document(request.id),
                mapOf(
                    "status" to "APPROVED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val expiresAtMs = System.currentTimeMillis() + 30L * DAY_MS
            batch.update(
                db.collection("users").document(request.userId),
                mapOf(
                    "planTier" to PlanTier.PLUS.name,
                    "planExpiresAtMs" to expiresAtMs,
                    "planSource" to PlanSource.PAYMENT,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectPlusRequestAdmin(requestId: String): Result<Unit> {
        val path = "plus_requests/$requestId"
        return try {
            requireUserId()
            requireAdmin()
            db.collection("plus_requests").document(requestId).update(
                mapOf(
                    "status" to "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserPlanByAdmin(
        targetUid: String,
        tier: PlanTier,
        durationDays: Int = 0,
        source: String = PlanSource.MANUAL,
        existingExpiresAtMs: Long = 0L
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            requireAdmin()
            val nowMs = System.currentTimeMillis()
            val expiresAtMs = when {
                tier == PlanTier.FREE -> 0L
                durationDays > 0 -> {
                    val baseMs = if (tier == PlanTier.PLUS && existingExpiresAtMs > nowMs) {
                        existingExpiresAtMs
                    } else {
                        nowMs
                    }
                    baseMs + durationDays.toLong() * DAY_MS
                }
                else -> 0L
            }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "planTier" to tier.name,
                    "planExpiresAtMs" to expiresAtMs,
                    "planSource" to source,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createActivationCodeAdmin(note: String): Result<String> {
        val suffix = UUID.randomUUID().toString().replace("-", "").uppercase().take(6)
        val code = "RA-PLUS-$suffix"
        val path = "activation_codes/$code"
        return try {
            val uid = requireUserId()
            requireAdmin()
            val payload = mutableMapOf<String, Any>(
                "code" to code,
                "createdByUid" to uid,
                "planTier" to PlanTier.PLUS.name,
                "used" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val cleanNote = note.trim().take(80)
            if (cleanNote.isNotBlank()) {
                payload["note"] = cleanNote
            }
            db.collection("activation_codes").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSponsorStatusAdmin(sponsorId: String, active: Boolean, status: String): Result<Unit> {
        val path = "neighborhood_sponsors/$sponsorId"
        return try {
            requireUserId()
            requireAdmin()
            db.collection("neighborhood_sponsors").document(sponsorId).update(
                mapOf(
                    "active" to active,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createSponsorAdmin(
        businessName: String,
        categoryLabel: String,
        description: String,
        phone: String,
        municipality: String
    ): Result<Unit> {
        val sponsorId = "spon_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "neighborhood_sponsors/$sponsorId"
        return try {
            val uid = requireUserId()
            requireAdmin()
            val cleanBusiness = businessName.trim().take(60)
            val cleanCategory = categoryLabel.trim().take(50)
            val cleanPhone = phone.trim().take(25)
            require(cleanBusiness.length >= 2 && cleanCategory.length >= 2 && cleanPhone.length >= 6) {
                "Completá nombre, rubro y teléfono del comercio."
            }
            db.collection("neighborhood_sponsors").document(sponsorId).set(
                mapOf(
                    "sponsorId" to sponsorId,
                    "ownerUid" to uid,
                    "businessName" to cleanBusiness,
                    "categoryLabel" to cleanCategory,
                    "description" to description.trim().take(140),
                    "phone" to cleanPhone,
                    "municipality" to municipality.trim().take(60),
                    "paymentMethod" to "ADMIN",
                    "mpOperationId" to "ADMIN",
                    "active" to true,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSponsorAdmin(sponsorId: String): Result<Unit> {
        val path = "neighborhood_sponsors/$sponsorId"
        return try {
            requireUserId()
            requireAdmin()
            require(sponsorId.isNotBlank())
            db.collection("neighborhood_sponsors").document(sponsorId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAdmin(targetUid: String, inviteCode: String = ""): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val myUid = requireUserId()
            requireAdmin()
            require(targetUid.isNotBlank() && targetUid != myUid) {
                "No podés eliminar tu propia cuenta de administrador."
            }
            db.collection("users").document(targetUid).delete().await()
            runCatching { db.collection("barrio_members").document(targetUid).delete().await() }
            runCatching { db.collection("family_locations").document(targetUid).delete().await() }
            val cleanCode = inviteCode.trim().uppercase()
            if (cleanCode.length >= 4) {
                runCatching { db.collection("family_codes").document(cleanCode).delete().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMonetizationConfigAdmin(
        startIoAppId: String,
        mpAlias: String,
        paymentVerifyUrl: String,
        sponsorMonthlyArs: Long,
        plusMonthlyArs: Long,
        latestVersionCode: Long = 0L,
        latestVersionName: String = "",
        updateUrl: String = ""
    ): Result<Unit> {
        val path = "app_config/monetization"
        return try {
            requireUserId()
            requireAdmin()
            val cleanAlias = mpAlias.trim().take(40).ifBlank { DEFAULT_MP_ALIAS }
            val cleanUrl = paymentVerifyUrl.trim().take(200)
            if (cleanUrl.isNotEmpty() && !isSafePublicHttpsUrl(cleanUrl)) {
                throw IllegalArgumentException("La URL de verificación automática debe comenzar con https:// y apuntar a un servidor público.")
            }
            val cleanUpdateUrl = updateUrl.trim().take(240)
            if (cleanUpdateUrl.isNotEmpty() && !isSafePublicHttpsUrl(cleanUpdateUrl)) {
                throw IllegalArgumentException("El enlace de actualización debe comenzar con https:// y apuntar a un sitio público.")
            }
            db.collection("app_config").document("monetization").set(
                mapOf(
                    "startIoAppId" to startIoAppId.trim().take(40),
                    "mpAlias" to cleanAlias,
                    "paymentVerifyUrl" to cleanUrl,
                    "sponsorMonthlyArs" to sponsorMonthlyArs.coerceIn(0L, 1_000_000L),
                    "plusMonthlyArs" to plusMonthlyArs.coerceIn(0L, 1_000_000L),
                    "latestVersionCode" to latestVersionCode.coerceIn(0L, 1_000_000L),
                    "latestVersionName" to latestVersionName.trim().take(24),
                    "updateUrl" to cleanUpdateUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCameraInquiryStatusAdmin(inquiryId: String, status: String): Result<Unit> {
        val path = "camera_inquiries/$inquiryId"
        return try {
            requireUserId()
            requireAdmin()
            require(inquiryId.isNotBlank())
            require(status in setOf("PENDING", "ANSWERED"))
            db.collection("camera_inquiries").document(inquiryId)
                .update(mapOf("status" to status))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCameraInquiryAdmin(inquiryId: String): Result<Unit> {
        val path = "camera_inquiries/$inquiryId"
        return try {
            requireUserId()
            requireAdmin()
            require(inquiryId.isNotBlank())
            db.collection("camera_inquiries").document(inquiryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun triggerPanicAlert(
        profile: UserProfile,
        emergencyType: EmergencyType,
        silentMode: Boolean,
        latitude: Double,
        longitude: Double,
        targetBarrioId: String = profile.barrioId,
        targetBarrioName: String = profile.barrioName,
        targetMunicipality: String = profile.municipality,
        locationAddress: String = profile.address
    ): Result<String> {
        var path = "alerts"
        return try {
            val uid = requireUserId()
            val alertId = "alert_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("alerts").document(alertId)
            path = docRef.path
            val cleanBarrioId = targetBarrioId.trim().take(64).ifBlank { profile.barrioId.trim().take(64) }
            val cleanBarrioName = targetBarrioName.trim().take(60)
                .ifBlank { profile.barrioName.trim().take(60) }
                .ifBlank { "Barrio" }
                .let { if (it.length < 2) "Barrio" else it }
            val cleanMunicipality = BuenosAiresCatalog.canonicalMunicipalityLabel(targetMunicipality)
                .ifBlank { targetMunicipality.trim() }
                .ifBlank { BuenosAiresCatalog.canonicalMunicipalityLabel(profile.municipality) }
                .ifBlank { profile.municipality.trim() }
                .take(60)
                .let { if (it.length < 2) "Moreno" else it }
            val cleanSenderName = profile.fullName.trim().take(60).let { if (it.length < 2) "Vecino" else it }
            val cleanAddress = locationAddress.trim().take(120)
                .ifBlank { profile.address.trim().take(120) }
                .let { addr -> if (addr.length < 4) "Ubicación actual ($cleanBarrioName)" else addr }
                .take(120)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "senderName" to cleanSenderName,
                "senderAddress" to cleanAddress,
                "barrioId" to cleanBarrioId,
                "barrioName" to cleanBarrioName,
                "municipality" to cleanMunicipality,
                "emergencyType" to emergencyType.name,
                "latitude" to latitude,
                "longitude" to longitude,
                "status" to "ACTIVE",
                "responderCount" to 0L,
                "silentMode" to silentMode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profile.medicalConditions.isNotBlank()) {
                payload["medicalConditions"] = profile.medicalConditions.trim().take(200)
            }
            if (profile.medications.isNotBlank()) {
                payload["medications"] = profile.medications.trim().take(200)
            }
            if (profile.medicalNotes.isNotBlank()) {
                payload["medicalNotes"] = profile.medicalNotes.trim().take(200)
            }
            docRef.set(payload.filterValues { it != null }).await()
            Log.i("RedActivaPanic", "Alerta creada OK: $alertId barrio=$cleanBarrioId muni=$cleanMunicipality silent=$silentMode")
            Result.success(alertId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("RedActivaPanic", "Error al crear alerta en $path: ${e.message}", e)
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markCalled911(alertId: String, callerName: String): Result<Unit> {
        val path = "alerts/$alertId"
        return try {
            val uid = requireUserId()
            require(alertId.isNotBlank())
            db.collection("alerts").document(alertId).update(
                mapOf(
                    "callerUid" to uid,
                    "callerName" to callerName.trim().take(60),
                    "responderCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveAlert(alertId: String): Result<Unit> {
        val path = "alerts/$alertId"
        return try {
            requireUserId()
            require(alertId.isNotBlank())
            db.collection("alerts").document(alertId).update(
                mapOf(
                    "status" to "RESOLVED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Log.i("RedActivaPanic", "Alerta resuelta por creador: alertId=$alertId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAlert(alertId: String): Result<Unit> {
        val path = "alerts/$alertId"
        return try {
            requireUserId()
            require(alertId.isNotBlank())
            db.collection("alerts").document(alertId).delete().await()
            Log.i("RedActivaPanic", "Alerta eliminada por creador: alertId=$alertId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendBarrioChatMessage(
        profile: UserProfile,
        text: String,
        alertId: String? = null
    ): Result<Unit> {
        var path = "barrios/${profile.barrioId}/chat_messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Escribí un mensaje antes de enviar." }
            val msgId = "chat_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("barrios")
                .document(profile.barrioId)
                .collection("chat_messages")
                .document(msgId)
            path = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to profile.fullName.trim().take(60).ifBlank { "Vecino" },
                "text" to cleanText,
                "barrioId" to profile.barrioId,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!alertId.isNullOrBlank()) {
                payload["alertId"] = alertId.take(128)
            }
            ref.set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBarrioChatMessage(barrioId: String, messageId: String): Result<Unit> {
        val path = "barrios/$barrioId/chat_messages/$messageId"
        return try {
            requireUserId()
            require(barrioId.isNotBlank() && messageId.isNotBlank())
            db.collection("barrios")
                .document(barrioId)
                .collection("chat_messages")
                .document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendAlertMessage(
        alertId: String,
        barrioId: String,
        authorName: String,
        text: String,
        quickAction: Boolean
    ): Result<Unit> {
        var path = "alerts/$alertId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(CHAT_MAX_CHARS)
            require(cleanText.isNotEmpty()) { "Escribí un mensaje breve." }
            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("alerts").document(alertId).collection("messages").document(msgId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().take(60),
                    "text" to cleanText,
                    "quickAction" to quickAction,
                    "barrioId" to barrioId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        profile: UserProfile,
        category: ReportCategory,
        locationLabel: String,
        description: String,
        latitude: Double,
        longitude: Double,
        photoData: String?,
        targetBarrioId: String = profile.barrioId,
        targetBarrioName: String = profile.barrioName,
        targetMunicipality: String = profile.municipality
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val cleanLoc = locationLabel.trim().take(100)
            val cleanDesc = description.trim().take(220)
            require(cleanLoc.length >= 3) { "Indicá la esquina o altura aproximada (mín. 3 caracteres)." }
            require(cleanDesc.length >= 4) { "Describí brevemente lo ocurrido (mín. 4 caracteres)." }

            val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("reports").document(reportId)
            path = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to profile.fullName.take(60),
                "barrioId" to targetBarrioId.take(64).ifBlank { profile.barrioId },
                "barrioName" to targetBarrioName.take(60).ifBlank { profile.barrioName.take(60) },
                "municipality" to BuenosAiresCatalog.canonicalMunicipalityLabel(targetMunicipality)
                    .ifBlank { targetMunicipality }
                    .take(60)
                    .ifBlank { profile.municipality.take(60) },
                "category" to category.name,
                "locationLabel" to cleanLoc,
                "description" to cleanDesc,
                "latitude" to latitude,
                "longitude" to longitude,
                "confirmCount" to 1L,
                "confirmedByUids" to listOf(uid),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoData.isNullOrBlank() && photoData.length <= 180_000) {
                payload["photoData"] = photoData
            }
            ref.set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmReport(reportId: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            val uid = requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "confirmCount" to FieldValue.increment(1L),
                    "confirmedByUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to "RESOLVED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            require(reportId.isNotBlank())
            db.collection("reports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeReportComments(reportId: String, barrioId: String): Flow<List<ReportComment>> = flow {
        val uid = requireUserId()
        val path = "reports/$reportId/comments"
        emitAll(
            db.collection("reports").document(reportId).collection("comments")
                .whereEqualTo("barrioId", barrioId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReportComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun submitReportComment(
        profile: UserProfile,
        report: IncidentReport,
        text: String,
        photoData: String?
    ): Result<Unit> {
        var path = "reports/${report.id}/comments"
        return try {
            val uid = requireUserId()
            val hasPhoto = !photoData.isNullOrBlank() && photoData.length <= 180_000
            val rawClean = text.trim().take(250)
            val cleanText = if (rawClean.isEmpty() && hasPhoto) "Foto adjunta" else rawClean
            require(cleanText.isNotEmpty()) { "Escribí un comentario o adjuntá una foto antes de publicar." }
            val commentId = "repcmt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("reports").document(report.id).collection("comments").document(commentId)
            path = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to profile.fullName.trim().take(60).ifBlank { "Vecino" },
                "barrioId" to report.barrioId.take(64),
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (hasPhoto) {
                payload["photoData"] = photoData
            }
            ref.set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReportComment(reportId: String, commentId: String): Result<Unit> {
        val path = "reports/$reportId/comments/$commentId"
        return try {
            requireUserId()
            require(reportId.isNotBlank() && commentId.isNotBlank())
            db.collection("reports").document(reportId).collection("comments").document(commentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun startWalkSession(
        destinationLabel: String,
        durationMinutes: Long,
        notifyTargetName: String,
        transportType: String = "CAMINANDO",
        transportLine: String = "",
        currentLocationLabel: String = "",
        currentLat: Double? = null,
        currentLng: Double? = null,
        liveLocationActive: Boolean = true,
        targetRelativeUid: String = "",
        sessionMode: String = "REGRESO",
        targetLat: Double? = null,
        targetLng: Double? = null
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/walk_sessions"
        return try {
            val uid = requireUserId()
            val cleanDest = destinationLabel.trim().take(100)
            val cleanNotify = notifyTargetName.trim().take(60).ifBlank { "Contacto de confianza" }
            val validTransport = transportType.takeIf { it in setOf("CAMINANDO", "COLECTIVO", "TREN", "OTRO") } ?: "CAMINANDO"
            val validMode = sessionMode.takeIf { it in setOf("REGRESO", "EN_CAMINO") } ?: "REGRESO"
            require(cleanDest.length >= 2) { "Indicá el origen o destino del recorrido." }
            require(durationMinutes in 5L..120L) { "Elegí un tiempo entre 5 y 120 minutos." }

            val sessionId = "walk_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("users").document(uid).collection("walk_sessions").document(sessionId)
            path = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "destinationLabel" to cleanDest,
                "durationMinutes" to durationMinutes,
                "status" to "ACTIVE",
                "notifyTargetName" to cleanNotify,
                "transportType" to validTransport,
                "transportLine" to transportLine.trim().take(60),
                "currentLocationLabel" to currentLocationLabel.trim().take(120),
                "liveLocationActive" to liveLocationActive,
                "sessionMode" to validMode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanTargetUid = targetRelativeUid.trim().take(128)
            if (cleanTargetUid.isNotBlank()) {
                payload["targetRelativeUid"] = cleanTargetUid
            }
            if (currentLat != null && currentLng != null && currentLat in -90.0..90.0 && currentLng in -180.0..180.0) {
                payload["currentLat"] = currentLat
                payload["currentLng"] = currentLng
                payload["locationUpdatedAt"] = FieldValue.serverTimestamp()
            }
            if (targetLat != null && targetLng != null && targetLat != 0.0 && targetLng != 0.0 &&
                targetLat in -90.0..90.0 && targetLng in -180.0..180.0
            ) {
                payload["targetLat"] = targetLat
                payload["targetLng"] = targetLng
            }
            ref.set(payload.filterValues { it != null }).await()
            Result.success(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWalkLiveLocation(
        sessionId: String,
        currentLat: Double,
        currentLng: Double,
        currentLocationLabel: String,
        liveLocationActive: Boolean = true
    ): Result<Unit> {
        val uidOrPlaceholder = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidOrPlaceholder/walk_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank())
            require(currentLat in -90.0..90.0 && currentLng in -180.0..180.0) {
                "Coordenadas fuera de rango."
            }
            db.collection("users").document(uid).collection("walk_sessions").document(sessionId)
                .update(
                    mapOf(
                        "currentLat" to currentLat,
                        "currentLng" to currentLng,
                        "currentLocationLabel" to currentLocationLabel.trim().take(120),
                        "liveLocationActive" to liveLocationActive,
                        "locationUpdatedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWalkSessionStatus(sessionId: String, status: String): Result<Unit> {
        val uidOrPlaceholder = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidOrPlaceholder/walk_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(status == "ARRIVED" || status == "OVERDUE")
            db.collection("users").document(uid).collection("walk_sessions").document(sessionId)
                .update(
                    mapOf(
                        "status" to status,
                        "liveLocationActive" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun extendWalkSession(sessionId: String, currentDurationMinutes: Long, extraMinutes: Long = 10L): Result<Long> {
        val uidOrPlaceholder = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidOrPlaceholder/walk_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank())
            val nextDuration = (currentDurationMinutes + extraMinutes).coerceIn(5L, 180L)
            db.collection("users").document(uid).collection("walk_sessions").document(sessionId)
                .update(
                    mapOf(
                        "durationMinutes" to nextDuration,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(nextDuration)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitCameraInquiry(
        profile: UserProfile,
        contactName: String,
        contactPhone: String,
        localityLabel: String,
        propertyType: String,
        notes: String
    ): Result<Unit> {
        var path = "camera_inquiries"
        return try {
            val uid = requireUserId()
            val cleanName = contactName.trim().take(60).ifBlank { profile.fullName.take(60) }
            val cleanPhone = contactPhone.trim().take(25).ifBlank { profile.phone.take(25) }
            val cleanLocality = localityLabel.trim().take(60).ifBlank { profile.barrioName.take(60) }
            require(cleanName.length >= 2) { "Completá tu nombre para la consulta." }
            require(cleanPhone.length >= 6) { "Completá un teléfono o WhatsApp válido." }
            require(cleanLocality.length >= 2) { "Indicá tu localidad o barrio." }

            val inquiryId = "cam_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("camera_inquiries").document(inquiryId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "phone" to cleanPhone,
                    "municipality" to profile.municipality.take(60),
                    "barrioName" to cleanLocality,
                    "propertyType" to propertyType,
                    "notes" to notes.trim().take(300),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMunicipalityChatMessage(
        profile: UserProfile,
        activeMunicipality: String,
        activeBarrioName: String,
        text: String
    ): Result<Unit> {
        val muniId = BuenosAiresCatalog.municipalityChatId(activeMunicipality)
        var path = "municipality_chats/$muniId/chat_messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Escribí un mensaje antes de enviar." }
            val msgId = "mchat_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("municipality_chats")
                .document(muniId)
                .collection("chat_messages")
                .document(msgId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to profile.fullName.trim().take(60).ifBlank { "Vecino" },
                    "barrioName" to activeBarrioName.trim().take(60).ifBlank { "Barrio" },
                    "municipality" to BuenosAiresCatalog.canonicalMunicipalityLabel(activeMunicipality)
                        .ifBlank { activeMunicipality }
                        .take(60)
                        .ifBlank { profile.municipality.take(60) },
                    "muniId" to muniId,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMunicipalityChatMessage(muniId: String, messageId: String): Result<Unit> {
        val path = "municipality_chats/$muniId/chat_messages/$messageId"
        return try {
            requireUserId()
            require(muniId.isNotBlank() && messageId.isNotBlank())
            db.collection("municipality_chats")
                .document(muniId)
                .collection("chat_messages")
                .document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncFamilyCode(profile: UserProfile): Result<Unit> {
        val cleanCode = profile.inviteCode.trim().uppercase().take(16)
        if (cleanCode.length < 4) return Result.success(Unit)
        val path = "family_codes/$cleanCode"
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "code" to cleanCode,
                "userId" to uid,
                "displayName" to profile.fullName.trim().take(60).ifBlank { "Familiar" },
                "barrioName" to profile.barrioName.trim().take(60).ifBlank { "Barrio" },
                "municipality" to BuenosAiresCatalog.canonicalMunicipalityLabel(profile.municipality)
                    .ifBlank { profile.municipality.trim() }
                    .take(60)
                    .ifBlank { "Buenos Aires" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanPhone = profile.phone.trim().take(25)
            if (cleanPhone.isNotBlank()) {
                payload["phone"] = cleanPhone
            }
            db.collection("family_codes").document(cleanCode).set(payload, SetOptions.merge()).await()
            if (BuildConfig.DEBUG) {
                Log.i("RedActivaData", "family_codes/$cleanCode sincronizado (merge, phonePresent=${cleanPhone.isNotBlank()})")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun requestFamilyLinkByCode(
        profile: UserProfile,
        rawCode: String,
        relationLabel: String,
        currentLinkedCount: Int
    ): Result<String> {
        var path = "family_codes"
        return try {
            val uid = requireUserId()
            val cleanCode = rawCode
                .replace(Regex("[\\u2010-\\u2015\\u2212]"), "-")
                .replace(Regex("\\s+"), "")
                .uppercase()
                .take(16)
            val isValidNewCode = cleanCode.matches(Regex("^\\d{6}$"))
            val isValidLegacyCode = cleanCode.length >= 4 && cleanCode.matches(Regex("^[A-Z0-9_\\-]+$")) && cleanCode.any { it.isLetter() }
            require(isValidNewCode || isValidLegacyCode) {
                "Ingresá un código de 6 dígitos (ej. 482917) o un código anterior (ej. RA-4821)."
            }
            val effectivePlan = resolveEffectivePlan(profile)
            if (!effectivePlan.isPlusOrTrial && currentLinkedCount >= MAX_FREE_FAMILY_LINKS) {
                throw IllegalStateException(
                    "En Plan Vecino gratis podés enlazar hasta $MAX_FREE_FAMILY_LINKS familiares. Tus vínculos actuales siguen activos; pasá a Plan Familia Plus para agregar más."
                )
            }

            val codeRef = db.collection("family_codes").document(cleanCode)
            path = codeRef.path
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                throw IllegalStateException("No encontramos ningún usuario con el código $cleanCode. Pedile que abra la app primero.")
            }
            val codeEntry = codeSnap.toObject(FamilyCodeEntry::class.java)
                ?: throw IllegalStateException("Código inválido.")
            val targetUid = codeEntry.userId
            if (targetUid == uid) {
                throw IllegalStateException("Ese es tu propio código familiar. Ingresá el código de tu familiar.")
            }

            val linkId = listOf(uid, targetUid).sorted().joinToString("_").take(128)
            val linkRef = db.collection("family_links").document(linkId)
            path = linkRef.path
            val existing = linkRef.get().await()
            if (existing.exists()) {
                val status = existing.getString("status")
                return if (status == "ACTIVE") {
                    Result.success("Ya estás vinculado con ${codeEntry.displayName}.")
                } else {
                    Result.success("Ya hay una solicitud pendiente con ${codeEntry.displayName}.")
                }
            }

            val cleanRelation = relationLabel.trim().take(30).ifBlank { "Familiar" }
            val payload = mutableMapOf<String, Any>(
                "linkId" to linkId,
                "memberUids" to listOf(uid, targetUid),
                "requesterUid" to uid,
                "requesterName" to profile.fullName.trim().take(60).ifBlank { "Familiar" },
                "targetUid" to targetUid,
                "targetName" to codeEntry.displayName.trim().take(60).ifBlank { "Familiar" },
                "relationLabel" to cleanRelation,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profile.phone.trim().take(25).takeIf { it.isNotBlank() }?.let { payload["requesterPhone"] = it }
            codeEntry.phone.trim().take(25).takeIf { it.isNotBlank() }?.let { payload["targetPhone"] = it }
            linkRef.set(payload).await()
            Result.success("Solicitud enviada a ${codeEntry.displayName}. Cuando acepte podrán verse en tiempo real.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFamilyLink(linkId: String, acceptorPhone: String = ""): Result<Unit> {
        val path = "family_links/$linkId"
        return try {
            requireUserId()
            require(linkId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "status" to "ACTIVE",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanPhone = acceptorPhone.trim().take(25)
            if (cleanPhone.isNotBlank()) {
                updates["targetPhone"] = cleanPhone
            }
            db.collection("family_links").document(linkId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncOwnPhoneInFamilyLink(link: FamilyLink, myPhone: String): Result<Unit> {
        val cleanPhone = myPhone.trim().take(25)
        if (cleanPhone.isBlank() || !link.isAccepted) return Result.success(Unit)
        val path = "family_links/${link.id}"
        return try {
            val uid = requireUserId()
            val field = if (link.requesterUid == uid) "requesterPhone" else if (link.targetUid == uid) "targetPhone" else return Result.success(Unit)
            val current = if (link.requesterUid == uid) link.requesterPhone else link.targetPhone
            if (current == cleanPhone) return Result.success(Unit)
            db.collection("family_links").document(link.id).update(
                mapOf(
                    field to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFamilyLink(linkId: String, relativeUid: String? = null): Result<Unit> {
        val path = "family_links/$linkId"
        return try {
            val uid = requireUserId()
            require(linkId.isNotBlank())
            val linkRef = db.collection("family_links").document(linkId)
            val resolvedRelativeUid = relativeUid?.trim()?.takeIf { it.isNotBlank() && it != uid }
                ?: runCatching {
                    val snap = linkRef.get().await()
                    val members = (snap.get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    members.firstOrNull { it.isNotBlank() && it != uid }
                }.getOrNull()
            linkRef.delete().await()
            if (!resolvedRelativeUid.isNullOrBlank()) {
                runCatching {
                    db.collection("family_locations").document(uid).update(
                        mapOf(
                            "authorizedViewerUids" to FieldValue.arrayRemove(resolvedRelativeUid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }.onFailure { err ->
                    val code = (err as? FirebaseFirestoreException)?.code
                    if (code != FirebaseFirestoreException.Code.NOT_FOUND) {
                        Log.e(
                            "RedActivaData",
                            "No se pudo revocar acceso en family_locations/$uid para $resolvedRelativeUid: ${err.message}",
                            err
                        )
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun publishFamilyLiveLocation(
        profile: UserProfile,
        authorizedViewerUids: List<String>,
        latitude: Double,
        longitude: Double,
        locationLabel: String,
        transportLabel: String,
        destinationLabel: String,
        walkStatus: String,
        walkSessionId: String,
        walkEventAtMs: Long,
        batteryLevel: Int,
        batteryCharging: Boolean,
        checkInText: String,
        checkInAtMs: Long,
        zoneEventText: String,
        zoneEventAtMs: Long,
        zoneEventId: String,
        zoneEventNotifyUid: String = "",
        liveLocationActive: Boolean,
        meetupMode: Boolean = false,
        meetupTargetUid: String = "",
        meetupTargetLat: Double = 0.0,
        meetupTargetLng: Double = 0.0
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "family_locations/$uid"
        return try {
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
            val cleanViewers = authorizedViewerUids.filter { it.isNotBlank() && it != uid }.distinct().take(25)
            val validStatus = walkStatus.takeIf { it in setOf("IDLE", "ACTIVE", "ARRIVED", "OVERDUE") } ?: "IDLE"
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to profile.fullName.trim().take(60).ifBlank { "Familiar" },
                "latitude" to latitude,
                "longitude" to longitude,
                "locationLabel" to locationLabel.trim().take(120),
                "transportLabel" to transportLabel.trim().take(60),
                "destinationLabel" to destinationLabel.trim().take(120),
                "walkStatus" to validStatus,
                "walkSessionId" to walkSessionId.trim().take(128),
                "walkEventAtMs" to walkEventAtMs.coerceAtLeast(0L),
                "batteryLevel" to batteryLevel.coerceIn(-1, 100),
                "batteryCharging" to batteryCharging,
                "checkInText" to checkInText.trim().take(120),
                "checkInAtMs" to checkInAtMs.coerceAtLeast(0L),
                "zoneEventText" to zoneEventText.trim().take(120),
                "zoneEventAtMs" to zoneEventAtMs.coerceAtLeast(0L),
                "zoneEventId" to zoneEventId.trim().take(128),
                "zoneEventNotifyUid" to zoneEventNotifyUid.trim().take(128),
                "liveLocationActive" to liveLocationActive,
                "authorizedViewerUids" to cleanViewers,
                "meetupMode" to meetupMode,
                "meetupTargetUid" to meetupTargetUid.trim().take(128),
                "meetupTargetLat" to meetupTargetLat.coerceIn(-90.0, 90.0),
                "meetupTargetLng" to meetupTargetLng.coerceIn(-180.0, 180.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("family_locations").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setFamilyLiveLocationSharing(
        linkId: String,
        isSharing: Boolean,
        sharerName: String = ""
    ): Result<Unit> {
        val path = "family_links/$linkId"
        return try {
            val uid = requireUserId()
            require(linkId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "sharingLiveFromUids" to if (isSharing) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isSharing) {
                updates["locationRequestFromUid"] = ""
                updates["locationRequestFromName"] = ""
                updates["locationRequestId"] = ""
                updates["locationRequestAtMs"] = 0L
                updates["locationShareFromUid"] = uid
                updates["locationShareFromName"] = sharerName.trim().take(60).ifBlank { "Familiar" }
                updates["locationShareId"] = "locshare_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                updates["locationShareAtMs"] = System.currentTimeMillis()
            } else {
                updates["locationShareFromUid"] = ""
                updates["locationShareFromName"] = ""
                updates["locationShareId"] = ""
                updates["locationShareAtMs"] = 0L
            }
            db.collection("family_links").document(linkId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestFamilyLiveLocation(linkId: String, requesterName: String): Result<Unit> {
        val path = "family_links/$linkId"
        return try {
            val uid = requireUserId()
            require(linkId.isNotBlank())
            val reqId = "locreq_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("family_links").document(linkId).update(
                mapOf(
                    "locationRequestFromUid" to uid,
                    "locationRequestFromName" to requesterName.trim().take(60).ifBlank { "Familiar" },
                    "locationRequestId" to reqId,
                    "locationRequestAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondFamilyLiveLocationRequest(
        linkId: String,
        accept: Boolean,
        responderName: String = ""
    ): Result<Unit> {
        val path = "family_links/$linkId"
        return try {
            val uid = requireUserId()
            require(linkId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "locationRequestFromUid" to "",
                "locationRequestFromName" to "",
                "locationRequestId" to "",
                "locationRequestAtMs" to 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (accept) {
                updates["sharingLiveFromUids"] = FieldValue.arrayUnion(uid)
                updates["locationShareFromUid"] = uid
                updates["locationShareFromName"] = responderName.trim().take(60).ifBlank { "Familiar" }
                updates["locationShareId"] = "locshare_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                updates["locationShareAtMs"] = System.currentTimeMillis()
            }
            db.collection("family_links").document(linkId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRelativeHabitualZone(
        link: FamilyLink,
        profile: UserProfile,
        targetUid: String,
        targetName: String,
        name: String,
        addressLabel: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double
    ): Result<Unit> {
        var path = "family_links/${link.id}/habitual_zones"
        return try {
            val uid = requireUserId()
            require(link.isAccepted && uid in link.memberUids && targetUid in link.memberUids && targetUid != uid) {
                "Vínculo familiar inválido para guardar zona."
            }
            val cleanName = name.trim().take(40)
            require(cleanName.length >= 2) { "Escribí un nombre válido para la zona (mín. 2 caracteres)." }
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "Coordenadas inválidas." }
            val cleanRadius = radiusMeters.coerceIn(50.0, 5000.0)
            val zoneId = "rzone_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("family_links").document(link.id)
                .collection("habitual_zones").document(zoneId)
            path = ref.path
            ref.set(
                mapOf(
                    "zoneId" to zoneId,
                    "linkId" to link.id,
                    "memberUids" to link.memberUids,
                    "createdByUid" to uid,
                    "createdByName" to profile.fullName.trim().take(60).ifBlank { "Familiar" },
                    "targetUid" to targetUid,
                    "targetName" to targetName.trim().take(60).ifBlank { "Familiar" },
                    "name" to cleanName,
                    "addressLabel" to addressLabel.trim().take(120),
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "radiusMeters" to cleanRadius,
                    "enabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRelativeHabitualZone(linkId: String, zoneId: String, enabled: Boolean): Result<Unit> {
        val path = "family_links/$linkId/habitual_zones/$zoneId"
        return try {
            requireUserId()
            require(linkId.isNotBlank() && zoneId.isNotBlank())
            db.collection("family_links").document(linkId)
                .collection("habitual_zones").document(zoneId)
                .update(
                    mapOf(
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRelativeHabitualZone(linkId: String, zoneId: String): Result<Unit> {
        val path = "family_links/$linkId/habitual_zones/$zoneId"
        return try {
            requireUserId()
            require(linkId.isNotBlank() && zoneId.isNotBlank())
            db.collection("family_links").document(linkId)
                .collection("habitual_zones").document(zoneId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendFamilyQuickMessage(
        link: FamilyLink,
        profile: UserProfile,
        text: String,
        isArrivedSafe: Boolean
    ): Result<Unit> {
        var path = "family_links/${link.id}/quick_messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(120)
            require(cleanText.isNotEmpty()) { "Mensaje vacío." }
            val senderName = profile.fullName.trim().take(60).ifBlank { "Familiar" }
            val epoch = link.quickChatEpoch.coerceAtLeast(1L)
            val msgId = "qm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val msgRef = db.collection("family_links").document(link.id)
                .collection("quick_messages").document(msgId)
            path = msgRef.path
            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "senderName" to senderName,
                    "memberUids" to link.memberUids,
                    "text" to cleanText,
                    "messageType" to if (isArrivedSafe) "ARRIVED_SAFE" else "PRESET",
                    "sessionEpoch" to epoch,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (isArrivedSafe) {
                val linkRef = db.collection("family_links").document(link.id)
                path = linkRef.path
                val arrivalId = "arr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                linkRef.update(
                    mapOf(
                        "quickChatAwaitingOkUid" to uid,
                        "quickChatArrivalId" to arrivalId,
                        "quickChatArrivalFromName" to senderName,
                        "quickChatArrivalAtMs" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeFamilyArrivalOkAndCloseChat(
        link: FamilyLink,
        profile: UserProfile
    ): Result<Unit> {
        val path = "family_links/${link.id}"
        return try {
            val uid = requireUserId()
            val nextEpoch = link.quickChatEpoch.coerceAtLeast(1L) + 1L
            db.collection("family_links").document(link.id).update(
                mapOf(
                    "quickChatEpoch" to nextEpoch,
                    "quickChatAwaitingOkUid" to "",
                    "quickChatArrivalId" to "",
                    "quickChatArrivalFromName" to "",
                    "quickChatArrivalAtMs" to 0L,
                    "sharingLiveFromUids" to FieldValue.arrayRemove(link.relativeUid(uid), uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFamilyLinkRelation(linkId: String, relationLabel: String): Result<Unit> {
        val path = "family_links/$linkId"
        return try {
            requireUserId()
            require(linkId.isNotBlank())
            val cleanRelation = relationLabel.trim().take(30)
            require(cleanRelation.length >= 2) { "Ingresá un vínculo o apodo de al menos 2 caracteres." }
            db.collection("family_links").document(linkId).update(
                mapOf(
                    "relationLabel" to cleanRelation,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun stopFamilyLiveConnection(link: FamilyLink): Result<Unit> {
        val path = "family_links/${link.id}"
        return try {
            val uid = requireUserId()
            require(link.id.isNotBlank())
            db.collection("family_links").document(link.id).update(
                mapOf(
                    "sharingLiveFromUids" to FieldValue.arrayRemove(link.relativeUid(uid), uid),
                    "locationShareFromUid" to "",
                    "locationShareFromName" to "",
                    "locationShareId" to "",
                    "locationShareAtMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private companion object {
        const val CHAT_HISTORY_LIMIT = 50
        const val REPORTS_HISTORY_LIMIT = 40
        const val WALK_SESSIONS_QUERY_LIMIT = 30L
        const val ADMIN_LIST_QUERY_LIMIT = 100L
    }
}
