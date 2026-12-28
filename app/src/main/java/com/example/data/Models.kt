package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

const val PANIC_RADIUS_METERS = 550.0 // ~5 cuadras a la redonda en Buenos Aires
const val ALERT_TTL_MS = 6L * 60L * 60L * 1000L // Las alertas vencen del radar luego de 6 horas
const val REPORT_MAP_TTL_MS = 24L * 60L * 60L * 1000L // Reportes de más de 24 hs caducan y se eliminan automáticamente
const val PRESENCE_TTL_MS = 6L * 60L * 1000L // Dispositivos activos en primer o segundo plano en los últimos 6 minutos
const val MAX_FREE_FAMILY_LINKS = 2
const val CHAT_MAX_CHARS = 120
const val CHAT_COOLDOWN_SECONDS = 45
const val ADMIN_OWNER_EMAIL = "larejacam@gmail.com"
const val DEFAULT_MP_ALIAS = "red-activa"
const val DEFAULT_PLUS_ARS = 1900L
const val DEFAULT_SPONSOR_ARS = 5000L

enum class PlanTier(val label: String) {
    FREE("Plan Vecino (Gratis)"),
    TRIAL("Prueba Familia Plus (7 días gratis)"),
    PLUS("Plan Familia Plus ($1.900 ARS/mes)")
}

object PlanSource {
    const val MANUAL = "MANUAL"
    const val REFERRAL_TRIAL = "REFERRAL_TRIAL"
    const val PAYMENT = "PAYMENT"
    const val CODE = "CODE"
}

const val TRIAL_DURATION_MS = 7L * 24L * 60L * 60L * 1000L
const val DAY_MS = 24L * 60L * 60L * 1000L

data class EffectivePlanStatus(
    val effectiveTier: PlanTier,
    val rawTier: PlanTier,
    val isExpired: Boolean,
    val expiresAtMs: Long,
    val remainingDays: Int,
    val remainingHours: Int,
    val source: String,
    val isPlusOrTrial: Boolean
) {
    val sourceLabel: String
        get() = when (source) {
            PlanSource.REFERRAL_TRIAL -> "Referido"
            PlanSource.PAYMENT -> "Pago"
            PlanSource.CODE -> "Código"
            PlanSource.MANUAL -> "Manual"
            else -> ""
        }
}

fun resolveEffectivePlan(
    user: UserProfile,
    nowMs: Long = System.currentTimeMillis()
): EffectivePlanStatus {
    val rawTier = enumValues<PlanTier>().firstOrNull { it.name == user.planTier } ?: PlanTier.FREE
    val expiresAtMs = user.planExpiresAtMs
    return when {
        expiresAtMs > 0L && nowMs >= expiresAtMs -> EffectivePlanStatus(
            effectiveTier = PlanTier.FREE,
            rawTier = rawTier,
            isExpired = rawTier != PlanTier.FREE,
            expiresAtMs = expiresAtMs,
            remainingDays = 0,
            remainingHours = 0,
            source = user.planSource,
            isPlusOrTrial = false
        )
        expiresAtMs > nowMs -> {
            val diffMs = expiresAtMs - nowMs
            val hours = ((diffMs + 3_599_999L) / 3_600_000L).toInt().coerceAtLeast(1)
            val days = ((diffMs + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
            val eff = if (rawTier == PlanTier.TRIAL) PlanTier.TRIAL else PlanTier.PLUS
            EffectivePlanStatus(
                effectiveTier = eff,
                rawTier = rawTier,
                isExpired = false,
                expiresAtMs = expiresAtMs,
                remainingDays = days,
                remainingHours = hours,
                source = user.planSource,
                isPlusOrTrial = true
            )
        }
        rawTier == PlanTier.TRIAL -> EffectivePlanStatus(
            effectiveTier = PlanTier.FREE,
            rawTier = rawTier,
            isExpired = true,
            expiresAtMs = 0L,
            remainingDays = 0,
            remainingHours = 0,
            source = user.planSource,
            isPlusOrTrial = false
        )
        rawTier == PlanTier.PLUS -> EffectivePlanStatus(
            effectiveTier = PlanTier.PLUS,
            rawTier = rawTier,
            isExpired = false,
            expiresAtMs = 0L,
            remainingDays = 0,
            remainingHours = 0,
            source = user.planSource,
            isPlusOrTrial = true
        )
        else -> EffectivePlanStatus(
            effectiveTier = PlanTier.FREE,
            rawTier = rawTier,
            isExpired = false,
            expiresAtMs = 0L,
            remainingDays = 0,
            remainingHours = 0,
            source = user.planSource,
            isPlusOrTrial = false
        )
    }
}

enum class EmergencyType(val label: String, val shortLabel: String, val incidentPhrase: String) {
    SECURITY("Seguridad / Robo", "Seguridad", "un robo o emergencia de seguridad"),
    FIRE("Incendio", "Fuego", "un incendio"),
    MEDICAL("Emergencia Médica", "Médica", "una emergencia médica")
}

enum class ReportCategory(val label: String) {
    SUSPICIOUS("Actividad sospechosa"),
    THEFT("Robo ocurrido"),
    OUTAGE("Corte de luz / calle oscura"),
    HAZARD("Incendio / Accidente / Corte")
}

enum class TrafficLightStatus(val title: String, val subtitle: String) {
    GREEN("Barrio Tranquilo", "Sin alertas activas ni reportes recientes en tu sector"),
    ORANGE("Precaución Vecinal", "Se registraron reportes preventivos recientes en el barrio"),
    RED("Alerta Activa", "Emergencia activa o múltiples incidentes en curso")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val municipality: String = "",
    val barrioId: String = "",
    val barrioName: String = "",
    val address: String = "",
    val latitude: Double = -34.6037,
    val longitude: Double = -58.3816,
    val planTier: String = PlanTier.FREE.name,
    val planExpiresAtMs: Long = 0L,
    val planSource: String = "",
    val referralTrialUsed: Boolean = false,
    val referralTrialGrantedAtMs: Long = 0L,
    val referralTrialLinkId: String = "",
    val redeemedCode: String = "",
    val inviteCode: String = "",
    val invitedByCode: String = "",
    val invitedNeighborsCount: Long = 0L,
    val trustedContactName: String = "",
    val trustedContactPhone: String = "",
    val medicalConditions: String = "",
    val medications: String = "",
    val medicalNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tierEnum: PlanTier
        get() = resolveEffectivePlan(this).effectiveTier

    val hasPlusAccess: Boolean
        get() = resolveEffectivePlan(this).isPlusOrTrial

    val hasMedicalInfo: Boolean
        get() = medicalConditions.isNotBlank() || medications.isNotBlank() || medicalNotes.isNotBlank()

    val formattedMedicalSummary: String
        get() = buildList {
            if (medicalConditions.isNotBlank()) add("Condiciones: ${medicalConditions.trim()}")
            if (medications.isNotBlank()) add("Medicación: ${medications.trim()}")
            if (medicalNotes.isNotBlank()) add("Nota médica: ${medicalNotes.trim()}")
        }.joinToString(" · ")
}

@Keep
@IgnoreExtraProperties
data class BarrioStats(
    @DocumentId val id: String = "",
    val barrioId: String = "",
    val name: String = "",
    val municipality: String = "",
    val centerLat: Double = -34.6037,
    val centerLng: Double = -58.3816,
    val registeredCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BarrioMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val barrioId: String = "",
    val municipality: String = "",
    val isOnline: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCurrentlyLive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isOnline) return false
        val updatedMs = updatedAt?.toDate()?.time ?: return false
        return (nowMs - updatedMs) <= PRESENCE_TTL_MS
    }
}

@Keep
@IgnoreExtraProperties
data class PanicAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderAddress: String = "",
    val barrioId: String = "",
    val barrioName: String = "",
    val municipality: String = "",
    val emergencyType: String = EmergencyType.SECURITY.name,
    val latitude: Double = -34.6037,
    val longitude: Double = -58.3816,
    val status: String = "ACTIVE",
    val callerUid: String = "",
    val callerName: String = "",
    val responderCount: Long = 0L,
    val silentMode: Boolean = false,
    val medicalConditions: String = "",
    val medications: String = "",
    val medicalNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: EmergencyType
        get() = enumValues<EmergencyType>().firstOrNull { it.name == emergencyType } ?: EmergencyType.SECURITY

    val isAlertActive: Boolean
        get() = status == "ACTIVE"

    fun isCurrentlyActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (status != "ACTIVE") return false
        val createdMs = createdAt?.toDate()?.time ?: return true
        return (nowMs - createdMs) <= ALERT_TTL_MS
    }

    val hasMedicalInfo: Boolean
        get() = medicalConditions.isNotBlank() || medications.isNotBlank() || medicalNotes.isNotBlank()

    val formattedMedicalSummary: String
        get() = buildList {
            if (medicalConditions.isNotBlank()) add("Condiciones: ${medicalConditions.trim()}")
            if (medications.isNotBlank()) add("Medicación: ${medications.trim()}")
            if (medicalNotes.isNotBlank()) add("Nota médica: ${medicalNotes.trim()}")
        }.joinToString(" · ")
}

@Keep
@IgnoreExtraProperties
data class AlertMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    val quickAction: Boolean = false,
    val barrioId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BarrioChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    val barrioId: String = "",
    val alertId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IncidentReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val barrioId: String = "",
    val barrioName: String = "",
    val municipality: String = "",
    val category: String = ReportCategory.SUSPICIOUS.name,
    val locationLabel: String = "",
    val description: String = "",
    val latitude: Double = -34.6037,
    val longitude: Double = -58.3816,
    val photoData: String = "",
    val confirmCount: Long = 0L,
    val confirmedByUids: List<String> = emptyList(),
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ReportCategory
        get() = enumValues<ReportCategory>().firstOrNull { it.name == category } ?: ReportCategory.SUSPICIOUS

    fun isFreshForMap(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (status != "OPEN") return false
        val createdMs = createdAt?.toDate()?.time ?: return true
        return (nowMs - createdMs) <= REPORT_MAP_TTL_MS
    }

    fun isExpiredFromMap(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (status != "OPEN") return false
        val createdMs = createdAt?.toDate()?.time ?: return false
        return (nowMs - createdMs) > REPORT_MAP_TTL_MS
    }
}

@Keep
@IgnoreExtraProperties
data class ReportComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val barrioId: String = "",
    val text: String = "",
    val photoData: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalkSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val destinationLabel: String = "",
    val durationMinutes: Long = 15L,
    val status: String = "ACTIVE",
    val notifyTargetName: String = "",
    val transportType: String = "CAMINANDO",
    val transportLine: String = "",
    val currentLocationLabel: String = "",
    val currentLat: Double = 0.0,
    val currentLng: Double = 0.0,
    val liveLocationActive: Boolean = false,
    val targetRelativeUid: String = "",
    val sessionMode: String = "REGRESO",
    val targetLat: Double = 0.0,
    val targetLng: Double = 0.0,
    @ServerTimestamp val locationUpdatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val transportLabel: String
        get() = when (transportType) {
            "COLECTIVO" -> if (transportLine.isNotBlank()) "Colectivo $transportLine" else "Colectivo"
            "TREN" -> if (transportLine.isNotBlank()) "Tren $transportLine" else "Tren"
            "OTRO" -> if (transportLine.isNotBlank()) transportLine else "Traslado"
            else -> "Caminando"
        }

    val hasCoordinates: Boolean
        get() = currentLat != 0.0 && currentLng != 0.0

    val isEnCamino: Boolean
        get() = sessionMode == "EN_CAMINO"

    val hasTargetCoordinates: Boolean
        get() = targetLat != 0.0 && targetLng != 0.0
}

@Keep
@IgnoreExtraProperties
data class CameraInquiry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val municipality: String = "",
    val barrioName: String = "",
    val propertyType: String = "CASA",
    val notes: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlusRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val userEmail: String = "",
    val barrioId: String = "",
    val transferReference: String = "",
    val amountArs: Long = DEFAULT_PLUS_ARS,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivationCodeEntry(
    @DocumentId val id: String = "",
    val code: String = "",
    val createdByUid: String = "",
    val planTier: String = PlanTier.PLUS.name,
    val used: Boolean = false,
    val usedByUid: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val usedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NeighborhoodSponsor(
    @DocumentId val id: String = "",
    val sponsorId: String = "",
    val ownerUid: String = "",
    val businessName: String = "",
    val categoryLabel: String = "",
    val description: String = "",
    val phone: String = "",
    val municipality: String = "",
    val paymentMethod: String = "MERCADO_PAGO",
    val mpOperationId: String = "",
    val active: Boolean = false,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppMonetizationConfig(
    @DocumentId val id: String = "",
    val startIoAppId: String = "",
    val mpAlias: String = DEFAULT_MP_ALIAS,
    val paymentVerifyUrl: String = "",
    val sponsorMonthlyArs: Long = DEFAULT_SPONSOR_ARS,
    val plusMonthlyArs: Long = DEFAULT_PLUS_ARS,
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val updateUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AndroidReleaseInfo(
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val apkUrl: String = "",
    val changelog: String = ""
) {
    val hasValidHttpsApkUrl: Boolean
        get() = apkUrl.trim().startsWith("https://", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class FamilyCodeEntry(
    @DocumentId val id: String = "",
    val code: String = "",
    val userId: String = "",
    val displayName: String = "",
    val barrioName: String = "",
    val municipality: String = "",
    val phone: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyLink(
    @DocumentId val id: String = "",
    val linkId: String = "",
    val memberUids: List<String> = emptyList(),
    val requesterUid: String = "",
    val requesterName: String = "",
    val requesterPhone: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    val targetPhone: String = "",
    val relationLabel: String = "Familiar",
    val status: String = "PENDING",
    val sharingLiveFromUids: List<String> = emptyList(),
    val locationRequestFromUid: String = "",
    val locationRequestFromName: String = "",
    val locationRequestId: String = "",
    val locationRequestAtMs: Long = 0L,
    val locationShareFromUid: String = "",
    val locationShareFromName: String = "",
    val locationShareId: String = "",
    val locationShareAtMs: Long = 0L,
    val quickChatEpoch: Long = 1L,
    val quickChatAwaitingOkUid: String = "",
    val quickChatArrivalId: String = "",
    val quickChatArrivalFromName: String = "",
    val quickChatArrivalAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun relativeUid(myUid: String): String =
        if (requesterUid == myUid) targetUid else requesterUid

    fun relativeName(myUid: String): String =
        if (requesterUid == myUid) targetName else requesterName

    fun relativePhone(myUid: String): String =
        if (requesterUid == myUid) targetPhone else requesterPhone

    fun isIncomingPendingFor(myUid: String): Boolean =
        status == "PENDING" && targetUid == myUid

    val isAccepted: Boolean
        get() = status == "ACTIVE"

    fun isSharingLiveBy(uid: String): Boolean =
        sharingLiveFromUids.contains(uid)

    fun isLocationRequestedFromMe(myUid: String): Boolean =
        status == "ACTIVE" &&
            locationRequestFromUid.isNotBlank() &&
            locationRequestFromUid != myUid &&
            locationRequestId.isNotBlank()

    fun isAwaitingMyOk(myUid: String): Boolean =
        status == "ACTIVE" &&
            quickChatAwaitingOkUid.isNotBlank() &&
            quickChatAwaitingOkUid != myUid
}

@Keep
@IgnoreExtraProperties
data class FamilyQuickMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "PRESET",
    val sessionEpoch: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyLiveLocation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val locationLabel: String = "",
    val transportLabel: String = "",
    val destinationLabel: String = "",
    val walkStatus: String = "IDLE",
    val walkSessionId: String = "",
    val walkEventAtMs: Long = 0L,
    val batteryLevel: Int = -1,
    val batteryCharging: Boolean = false,
    val checkInText: String = "",
    val checkInAtMs: Long = 0L,
    val zoneEventText: String = "",
    val zoneEventAtMs: Long = 0L,
    val zoneEventId: String = "",
    val zoneEventNotifyUid: String = "",
    val liveLocationActive: Boolean = false,
    val authorizedViewerUids: List<String> = emptyList(),
    val meetupMode: Boolean = false,
    val meetupTargetUid: String = "",
    val meetupTargetLat: Double = 0.0,
    val meetupTargetLng: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasCoordinates: Boolean
        get() = latitude != 0.0 && longitude != 0.0

    val hasMeetupTargetCoordinates: Boolean
        get() = meetupTargetLat != 0.0 && meetupTargetLng != 0.0
}

@Keep
@IgnoreExtraProperties
data class RelativeHabitualZone(
    @DocumentId val id: String = "",
    val zoneId: String = "",
    val linkId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val createdByName: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    val name: String = "",
    val addressLabel: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radiusMeters: Double = 180.0,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class HabitualSafeZone(
    val id: String,
    val name: String,
    val addressLabel: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Double = 180.0,
    val enabled: Boolean = true,
    val lastKnownInside: Boolean? = null
)

@Keep
@IgnoreExtraProperties
data class MunicipalityChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val barrioName: String = "",
    val municipality: String = "",
    val muniId: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ActiveZoneInfo(
    val municipality: String,
    val muniChatId: String,
    val barrioId: String,
    val barrioName: String,
    val centerLat: Double,
    val centerLng: Double,
    val trackingLiveGps: Boolean,
    val awayFromHome: Boolean
)

enum class MunicipalBulletinCategory(val label: String) {
    WEATHER("Tormenta / Clima"),
    TRAFFIC("Tránsito / Cortes"),
    MUNICIPAL("Boletín Oficial")
}

data class MunicipalBulletinItem(
    val id: String,
    val title: String,
    val source: String,
    val publishedLabel: String,
    val url: String,
    val category: MunicipalBulletinCategory
)

data class MunicipalWeatherInfo(
    val locationName: String,
    val conditionLabel: String,
    val temperatureC: Int,
    val feelsLikeC: Int,
    val minTempC: Int,
    val maxTempC: Int,
    val humidityPct: Int,
    val windKmh: Int,
    val rainChancePct: Int,
    val isStormOrHeavyRain: Boolean,
    val updatedAtLabel: String,
    val sourceUrl: String = "https://www.smn.gob.ar/"
) {
    val isSevereAlert: Boolean
        get() = isStormOrHeavyRain || windKmh >= 45 || rainChancePct >= 75
}

object GeoUtils {
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun formatBlocksOnly(meters: Double): String {
        val cuadras = ((meters / 110.0).roundToInt()).coerceAtLeast(1)
        return if (cuadras == 1) "1 cuadra" else "$cuadras cuadras"
    }

    fun formatDistanceAndBlocks(meters: Double): String {
        val rounded = meters.roundToInt().coerceAtLeast(10)
        return "$rounded m · ${formatBlocksOnly(meters)}"
    }

    fun isWithinFiveBlocks(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Boolean {
        return distanceMeters(lat1, lon1, lat2, lon2) <= PANIC_RADIUS_METERS
    }

    fun formatElapsedSince(activatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val totalSeconds = ((nowMs - activatedAtMs) / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val mins = (totalSeconds % 3600L) / 60L
        val secs = totalSeconds % 60L
        return if (hours > 0L) {
            String.format("%dh %02dm %02ds", hours, mins, secs)
        } else {
            String.format("%02dm %02ds", mins, secs)
        }
    }
}
