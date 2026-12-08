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
const val CHAT_MAX_CHARS = 120
const val CHAT_COOLDOWN_SECONDS = 45

enum class PlanTier(val label: String) {
    FREE("Plan Vecino (Gratis)"),
    PLUS("Plan Plus ($5.000 ARS/mes)")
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
        get() = enumValues<PlanTier>().firstOrNull { it.name == planTier } ?: PlanTier.FREE

    val hasPlusAccess: Boolean
        get() = tierEnum == PlanTier.PLUS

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
}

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
    val barrioId: String = "",
    val transferReference: String = "",
    val amountArs: Long = 5000L,
    val status: String = "TRIAL_ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null
)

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
