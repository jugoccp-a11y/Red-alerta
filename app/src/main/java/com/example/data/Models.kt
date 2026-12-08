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

enum class EmergencyType(val label: String, val shortLabel: String) {
    SECURITY("Seguridad / Robo", "Seguridad"),
    FIRE("Incendio", "Fuego"),
    MEDICAL("Emergencia Médica", "Médica")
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tierEnum: PlanTier
        get() = enumValues<PlanTier>().firstOrNull { it.name == planTier } ?: PlanTier.FREE

    val hasPlusAccess: Boolean
        get() = tierEnum == PlanTier.PLUS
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: EmergencyType
        get() = enumValues<EmergencyType>().firstOrNull { it.name == emergencyType } ?: EmergencyType.SECURITY

    val isAlertActive: Boolean
        get() = status == "ACTIVE"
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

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

    fun formatDistanceAndBlocks(meters: Double): String {
        val rounded = meters.roundToInt().coerceAtLeast(10)
        val cuadras = ((meters / 110.0).roundToInt()).coerceAtLeast(1)
        val cuadraLabel = if (cuadras == 1) "1 cuadra" else "$cuadras cuadras"
        return "$rounded m · $cuadraLabel"
    }

    fun isWithinFiveBlocks(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Boolean {
        return distanceMeters(lat1, lon1, lat2, lon2) <= PANIC_RADIUS_METERS
    }
}
