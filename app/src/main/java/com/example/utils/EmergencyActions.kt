package com.example.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.util.Log
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.WalkSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object EmergencyActions {

    fun dialPhoneNumber(context: Context, phone: String) {
        val sanitized = phone.filter { it.isDigit() || it == '+' }
        if (sanitized.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$sanitized")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openWhatsAppChat(context: Context, phone: String, prefilledMessage: String? = null): Boolean {
        val trimmed = phone.trim()
        val hasPlus = trimmed.startsWith("+")
        var digits = trimmed.filter { it.isDigit() }
        if (digits.length < 6) return false
        if (!hasPlus) {
            if (digits.startsWith("00")) {
                digits = digits.drop(2)
            } else if (digits.startsWith("0")) {
                digits = digits.drop(1)
            }
            if (!digits.startsWith("54") && digits.length in 8..11) {
                digits = "549$digits"
            } else if (digits.startsWith("54") && !digits.startsWith("549") && digits.length == 12) {
                digits = "549${digits.drop(2)}"
            }
        }
        val query = if (!prefilledMessage.isNullOrBlank()) "?text=${Uri.encode(prefilledMessage)}" else ""
        val uri = Uri.parse("https://wa.me/$digits$query")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun readBatteryStatus(context: Context): Pair<Int, Boolean> {
        return runCatching {
            val appContext = context.applicationContext
            val batteryIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val pct = if (level >= 0 && scale > 0) {
                ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
            } else {
                val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: -1
            }
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            pct to isCharging
        }.getOrDefault(-1 to false)
    }

    fun openExternalMap(context: Context, latitude: Double, longitude: Double, label: String) {
        val encodedLabel = Uri.encode(label)
        val uri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun shareInviteCode(context: Context, inviteCode: String, barrioName: String) {
        val message = "Sumate a Red Activa en el barrio $barrioName para recibir alertas vecinales al instante en todo el barrio. Código de invitación: $inviteCode"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(intent, "Invitar vecino a Red Activa").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun shareFamilyCode(context: Context, familyCode: String, userName: String) {
        val message = "Conectate conmigo en la sección Familia de Red Activa para seguirnos en vivo al volver a casa. Mi Código Familiar de $userName es: $familyCode"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(intent, "Compartir Código Familiar").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun shareNeighborhoodShield(
        context: Context,
        neighborCount: Long,
        barrioName: String,
        familyCode: String
    ) {
        val safeCount = neighborCount.coerceAtLeast(1L)
        val safeBarrio = barrioName.trim().ifBlank { "mi barrio" }
        val cleanCode = familyCode.trim()
        val message = buildString {
            append("Ya somos $safeCount vecinos conectados en $safeBarrio con RedActiva. Sumate gratis para cuidarnos entre todos y con tu familia.")
            if (cleanCode.isNotBlank()) {
                append(" Mi código familiar: $cleanCode")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(intent, "Compartir Escudo de mi cuadra").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun sendCameraEmailToLaRejaCam(
        context: Context,
        fullName: String,
        phone: String,
        locality: String,
        propertyType: String,
        notes: String
    ) {
        val subject = "Consulta La Reja Cam - $locality ($fullName)"
        val body = buildString {
            append("Hola equipo de La Reja Cam,\n\n")
            append("Quisiera solicitar asesoramiento / presupuesto para instalación de cámaras:\n\n")
            append("• Nombre: ${fullName.trim()}\n")
            append("• Teléfono de contacto: ${phone.trim()}\n")
            append("• Localidad / Municipio: ${locality.trim()}\n")
            append("• Tipo de lugar: $propertyType\n")
            if (notes.isNotBlank()) {
                append("• Detalle / Consulta: ${notes.trim()}\n")
            }
            append("\nEnviado desde la app Red Activa.")
        }
        val mailtoUri = Uri.parse(
            "mailto:larejacam@gmail.com" +
                "?subject=${Uri.encode(subject)}" +
                "&body=${Uri.encode(body)}"
        )
        val emailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(emailIntent) }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf("larejacam@gmail.com"))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            val chooser = Intent.createChooser(fallback, "Enviar consulta a larejacam@gmail.com").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(chooser) }
        }
    }

    fun openPrivacyEmail(context: Context) {
        val subject = "Consulta de Privacidad / Datos - Red Activa"
        val body = "Hola equipo de Red Activa (La Reja Cam),\n\nMe comunico por una consulta sobre mis datos personales o políticas de privacidad:\n\n"
        val mailtoUri = Uri.parse(
            "mailto:larejacam@gmail.com" +
                "?subject=${Uri.encode(subject)}" +
                "&body=${Uri.encode(body)}"
        )
        val emailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(emailIntent) }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf("larejacam@gmail.com"))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            val chooser = Intent.createChooser(fallback, "Contactar por privacidad").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(chooser) }
        }
    }

    fun openSponsorEmail(context: Context, municipality: String) {
        val cleanMuni = municipality.ifBlank { "Mi partido" }
        val subject = "Auspicio Comercio Vecino - RedActiva ($cleanMuni)"
        val body = buildString {
            append("Hola equipo de RedActiva,\n\n")
            append("Me gustaría consultar para anunciar mi comercio/servicio en el espacio estratégico de $cleanMuni dentro de RedActiva.\n\n")
            append("• Nombre del comercio: \n")
            append("• Rubro: \n")
            append("• Localidad / Barrio: $cleanMuni\n")
            append("• WhatsApp de contacto: \n")
        }
        val mailtoUri = Uri.parse(
            "mailto:larejacam@gmail.com" +
                "?subject=${Uri.encode(subject)}" +
                "&body=${Uri.encode(body)}"
        )
        val emailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(emailIntent) }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf("larejacam@gmail.com"))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            val chooser = Intent.createChooser(fallback, "Consultar auspicio local").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(chooser) }
        }
    }

    fun copyTextToClipboard(context: Context, label: String, text: String): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
    }

    fun openMercadoPagoTransfer(
        context: Context,
        alias: String = com.example.data.DEFAULT_MP_ALIAS
    ): Boolean {
        val cleanAlias = alias.trim().ifBlank { com.example.data.DEFAULT_MP_ALIAS }
        copyTextToClipboard(context, "Alias Mercado Pago RedActiva", cleanAlias)

        val candidates = listOfNotNull(
            context.packageManager.getLaunchIntentForPackage("com.mercadopago.wallet")?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Intent.ACTION_VIEW, Uri.parse("mercadopago://home")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.mercadopago.com.ar/")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        for (intent in candidates) {
            if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
                return true
            }
        }
        return false
    }

    fun shareWalkLiveLocation(context: Context, userName: String, session: WalkSession) {
        val whereText = buildString {
            append("$userName está volviendo a casa (${session.transportLabel}).")
            if (session.currentLocationLabel.isNotBlank()) {
                append("\nUbicación actual: ${session.currentLocationLabel}")
            }
            append("\nDestino: ${session.destinationLabel}")
            if (session.hasCoordinates) {
                append("\nVer en Google Maps: https://maps.google.com/?q=${session.currentLat},${session.currentLng}")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, whereText)
        }
        val chooser = Intent.createChooser(intent, "Compartir ubicación de regreso").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun shareTripInvite(
        context: Context,
        userName: String,
        destinationLabel: String,
        updateUrl: String = ""
    ) {
        val safeUrl = updateUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }
        val msg = buildString {
            append("Seguime en este viaje con RedActiva")
            if (userName.isNotBlank()) append(" ($userName)")
            if (destinationLabel.isNotBlank()) append(" · Destino: $destinationLabel")
            if (safeUrl != null) {
                append("\nDescargá RedActiva para seguir mi recorrido en vivo:\n$safeUrl")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, msg)
        }
        val chooser = Intent.createChooser(intent, "Seguime en este viaje con RedActiva").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun openUpdateUrl(context: Context, updateUrl: String): Boolean {
        val clean = updateUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun compressPickedImageToBase64(context: Context, uri: Uri): String? {
        return runCatching {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
            encodeBitmapToBase64(original)
        }.getOrNull()
    }

    fun createCameraPhotoTarget(context: Context): Pair<Uri, File>? {
        return runCatching {
            val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
            val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            uri to file
        }.getOrNull()
    }

    fun compressCameraFileToBase64(file: File): String? {
        return runCatching {
            val original = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            encodeBitmapToBase64(original)
        }.also {
            runCatching { file.delete() }
        }.getOrNull()
    }

    fun saveFamilyAvatar(context: Context, linkId: String, uri: Uri): Boolean {
        return runCatching {
            val input = context.contentResolver.openInputStream(uri) ?: return false
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return false
            val maxDim = 256f
            val scale = maxDim / max(original.width, original.height).toFloat()
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }
            val dir = File(context.filesDir, "family_avatars").apply { mkdirs() }
            val safeName = linkId.replace("[^a-zA-Z0-9_\\-]".toRegex(), "_")
            val file = File(dir, "$safeName.jpg")
            FileOutputStream(file).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            true
        }.getOrDefault(false)
    }

    fun deleteFamilyAvatar(context: Context, linkId: String) {
        runCatching {
            val dir = File(context.filesDir, "family_avatars")
            val safeName = linkId.replace("[^a-zA-Z0-9_\\-]".toRegex(), "_")
            File(dir, "$safeName.jpg").delete()
        }
    }

    fun loadFamilyAvatarBitmap(context: Context, linkId: String): Bitmap? {
        return runCatching {
            val dir = File(context.filesDir, "family_avatars")
            val safeName = linkId.replace("[^a-zA-Z0-9_\\-]".toRegex(), "_")
            val file = File(dir, "$safeName.jpg")
            if (!file.exists()) return null
            BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull()
    }

    private fun encodeBitmapToBase64(original: Bitmap): String? {
        val maxDim = 480f
        val scale = maxDim / max(original.width, original.height).toFloat()
        val targetBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            original
        }
        val out = ByteArrayOutputStream()
        targetBitmap.compress(Bitmap.CompressFormat.JPEG, 60, out)
        val bytes = out.toByteArray()
        if (bytes.size > 120_000) return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}

object EmergencyAudioController {
    @Volatile
    var sirenStartedElapsedMs: Long = 0L
        private set

    @Volatile
    private var emergencyActive: Boolean = false

    @Volatile
    var activeAlertId: String? = null
        private set

    @Volatile
    private var activeEmergencyPlayer: LocalAlertPlayer? = null

    fun isEmergencyPlaying(): Boolean = emergencyActive

    fun isPlayingAlert(alertId: String): Boolean {
        return emergencyActive && activeAlertId == alertId
    }

    fun registerEmergencyStart(player: LocalAlertPlayer, alertId: String? = null) {
        val previous = activeEmergencyPlayer
        if (previous != null && previous !== player) {
            previous.stopEmergencyOnly()
        }
        activeEmergencyPlayer = player
        activeAlertId = alertId?.takeIf { it.isNotBlank() }
        emergencyActive = true
        sirenStartedElapsedMs = SystemClock.elapsedRealtime()
    }

    fun shouldSilenceOnScreenOff(nowElapsed: Long = SystemClock.elapsedRealtime()): Boolean {
        return emergencyActive && (nowElapsed - sirenStartedElapsedMs) >= 400L
    }

    fun shouldSilenceOnScreenToggle(nowElapsed: Long = SystemClock.elapsedRealtime()): Boolean {
        return emergencyActive && (nowElapsed - sirenStartedElapsedMs) >= 2_000L
    }

    fun shouldSilenceOnVolumeChange(nowElapsed: Long = SystemClock.elapsedRealtime()): Boolean {
        return emergencyActive && (nowElapsed - sirenStartedElapsedMs) >= 1_800L
    }

    fun clearIfPlayer(player: LocalAlertPlayer) {
        if (activeEmergencyPlayer === player) {
            emergencyActive = false
            activeAlertId = null
            activeEmergencyPlayer = null
        }
    }

    /**
     * Silencia únicamente la alerta indicada. Si está sonando otra alerta más nueva
     * con un alertId distinto, NO la interrumpe.
     */
    fun stopIfAlert(alertId: String?) {
        if (!alertId.isNullOrBlank()) {
            val currentId = activeAlertId
            if (!currentId.isNullOrBlank() && currentId != alertId) {
                return
            }
        }
        stopAll()
    }

    fun stopAll() {
        val current = activeEmergencyPlayer
        emergencyActive = false
        activeAlertId = null
        activeEmergencyPlayer = null
        current?.stopEmergencyOnly()
    }
}

class LocalAlertPlayer(private val context: Context) {
    private var alarmJob: Job? = null
    private var activeMediaPlayer: MediaPlayer? = null
    private var activeTrack: AudioTrack? = null
    private var chimeJob: Job? = null
    private var chimeTrack: AudioTrack? = null
    private var fallbackToneGenerator: ToneGenerator? = null
    private var fallbackRingtone: Ringtone? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var focusChangeListener: AudioManager.OnAudioFocusChangeListener? = null
    private var wakeLock: PowerManager.WakeLock? = null

    fun startSirenAndVibration(
        scope: CoroutineScope,
        durationMillis: Long = Long.MAX_VALUE,
        alertId: String? = null
    ) {
        val cleanId = alertId?.takeIf { it.isNotBlank() }
        if (cleanId != null && AlertMonitorPrefs.isAlertSilenced(context, cleanId)) {
            Log.w(TAG, "Alarma omitida: alertId=$cleanId está marcada como silenciada.")
            return
        }
        // Si ya está sonando exactamente esta misma alerta, no reiniciar ni duplicar MediaPlayer
        if (cleanId != null && EmergencyAudioController.isPlayingAlert(cleanId)) {
            Log.d(TAG, "Alarma ya reproduciéndose para alertId=$cleanId.")
            return
        }

        Log.i(TAG, "Iniciando alarma de emergencia para alertId=${cleanId ?: "sin_id"}")
        EmergencyAudioController.stopAll()
        stopEmergencyOnly()
        EmergencyAudioController.registerEmergencyStart(this, cleanId)
        acquireEmergencyWakeLock(540_000L) // 9 min inicial; se renueva mientras siga activa

        alarmJob = scope.launch(Dispatchers.IO) {
            requestEmergencyAudioFocus()
            val startElapsed = SystemClock.elapsedRealtime()
            var lastWakeRefresh = startElapsed

            val startedMediaPlayer = startCivicLoopMediaPlayer()
            if (startedMediaPlayer) {
                var cycle = 0
                while (isActive && (durationMillis == Long.MAX_VALUE || SystemClock.elapsedRealtime() - startElapsed < durationMillis)) {
                    if (cleanId != null && AlertMonitorPrefs.isAlertSilenced(context, cleanId)) break
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastWakeRefresh >= 480_000L) {
                        acquireEmergencyWakeLock(540_000L)
                        lastWakeRefresh = now
                    }
                    triggerAlertVibration()
                    delay(1_960L)
                    val mp = activeMediaPlayer
                    val stillPlaying = runCatching { mp?.isPlaying == true }.getOrDefault(false)
                    if (!stillPlaying && (cleanId == null || !AlertMonitorPrefs.isAlertSilenced(context, cleanId))) {
                        Log.e(TAG, "MediaPlayer dejó de reproducir inesperadamente durante alertId=$cleanId; activando fallback Ringtone/ToneGenerator.")
                        runRingtoneFallback(durationMillis, startElapsed, cleanId)
                        break
                    }
                    cycle += 1
                }
            } else {
                // Fallback limpio con AudioTrack (Fire OS / dispositivos sin MediaPlayer disponible)
                val sampleRate = 22_050
                val pcmCycle = buildUrgentAlarmCycle(sampleRate = sampleRate)
                val minBufBytes = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(sampleRate)
                val bufferBytes = maxOf(minBufBytes, pcmCycle.size * 2)

                val track = try {
                    AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(bufferBytes)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()
                } catch (e: Exception) {
                    Log.e(TAG, "AudioTrack.Builder falló: ${e.message}", e)
                    null
                }

                if (track != null && track.state == AudioTrack.STATE_INITIALIZED) {
                    activeTrack = track
                    try {
                        track.setVolume(0.95f)
                        track.play()
                    } catch (e: Exception) {
                        Log.e(TAG, "AudioTrack.play falló: ${e.message}", e)
                    }
                    var cycleCount = 0
                    while (isActive && (durationMillis == Long.MAX_VALUE || SystemClock.elapsedRealtime() - startElapsed < durationMillis)) {
                        if (cleanId != null && AlertMonitorPrefs.isAlertSilenced(context, cleanId)) break
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastWakeRefresh >= 480_000L) {
                            acquireEmergencyWakeLock(540_000L)
                            lastWakeRefresh = now
                        }
                        triggerAlertVibration()
                        val written = try {
                            track.write(pcmCycle, 0, pcmCycle.size, AudioTrack.WRITE_BLOCKING)
                        } catch (e: Exception) {
                            Log.e(TAG, "AudioTrack.write falló: ${e.message}", e)
                            -1
                        }
                        if (written < 0) {
                            Log.e(TAG, "AudioTrack.write devolvió $written; activando fallback Ringtone/ToneGenerator.")
                            runRingtoneFallback(durationMillis, startElapsed, cleanId)
                            break
                        }
                        cycleCount += 1
                    }
                } else {
                    Log.e(TAG, "AudioTrack no inicializado (state=${track?.state}); usando fallback Ringtone/ToneGenerator.")
                    runRingtoneFallback(durationMillis, startElapsed, cleanId)
                }
            }
            stopEmergencyOnly()
        }
    }

    private suspend fun runRingtoneFallback(durationMillis: Long, startElapsed: Long, cleanId: String?) {
        val ringtone = try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, uri)?.also { rt ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    rt.isLooping = true
                }
                rt.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                rt.play()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ringtone fallback falló: ${e.message}", e)
            null
        }
        fallbackRingtone = ringtone

        val generator = if (ringtone == null) {
            try {
                ToneGenerator(AudioManager.STREAM_ALARM, 82)
            } catch (e: Exception) {
                Log.e(TAG, "ToneGenerator fallback falló: ${e.message}", e)
                null
            }
        } else {
            null
        }
        fallbackToneGenerator = generator

        while (durationMillis == Long.MAX_VALUE || SystemClock.elapsedRealtime() - startElapsed < durationMillis) {
            if (cleanId != null && AlertMonitorPrefs.isAlertSilenced(context, cleanId)) break
            triggerAlertVibration()
            if (generator != null) {
                try {
                    generator.startTone(ToneGenerator.TONE_CDMA_SOFT_ERROR_LITE, 480)
                } catch (e: Exception) {
                    Log.e(TAG, "ToneGenerator.startTone falló: ${e.message}", e)
                }
            } else if (ringtone != null && !ringtone.isPlaying) {
                try {
                    ringtone.play()
                } catch (e: Exception) {
                    Log.e(TAG, "Ringtone re-play falló: ${e.message}", e)
                }
            }
            delay(2_200L)
        }
    }

    private fun startCivicLoopMediaPlayer(): Boolean {
        return try {
            val afd = context.resources.openRawResourceFd(R.raw.civic_alert_pulse)
            if (afd == null) {
                Log.e(TAG, "No se pudo abrir R.raw.civic_alert_pulse (afd == null).")
                return false
            }
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                mp.isLooping = true
                mp.setVolume(1.0f, 1.0f)
                mp.setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error asíncrono what=$what extra=$extra")
                    false
                }
                mp.prepare()
                mp.start()
                activeMediaPlayer = mp
                Log.i(TAG, "MediaPlayer iniciado OK con civic_alert_pulse.wav")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error preparando/iniciando MediaPlayer: ${e.message}", e)
                runCatching { afd.close() }
                runCatching { mp.release() }
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error abriendo recurso de alarma civic_alert_pulse: ${e.message}", e)
            false
        }
    }

    /**
     * Sonido suave y positivo ("Estoy bien" / avisos entre familiares) con dos notas cálidas ascendentes (Do5 -> Sol5)
     * y vibración corta, independiente de si el teléfono está bloqueado.
     */
    fun playArrivalOkChime(scope: CoroutineScope) {
        if (EmergencyAudioController.isEmergencyPlaying()) return
        stopChimeOnly()
        acquireBriefChimeWakeLock()
        chimeJob = scope.launch(Dispatchers.IO) {
            triggerShortHaptic()
            val sampleRate = 22_050
            val pcmSamples = buildArrivalOkChime(sampleRate = sampleRate)
            val bufferBytes = pcmSamples.size * 2
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull()

            if (track != null && track.state == AudioTrack.STATE_INITIALIZED) {
                chimeTrack = track
                runCatching {
                    track.setVolume(0.85f)
                    track.write(pcmSamples, 0, pcmSamples.size)
                    track.play()
                }
                delay(900L)
            } else {
                val generator = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 82) }.getOrNull()
                runCatching { generator?.startTone(ToneGenerator.TONE_PROP_ACK, 300) }
                delay(450L)
                runCatching {
                    generator?.stopTone()
                    generator?.release()
                }
            }
            stopChimeOnly()
        }
    }

    private fun buildArrivalOkChime(sampleRate: Int): ShortArray {
        val note1Samples = (sampleRate * 0.17).toInt()
        val gapSamples = (sampleRate * 0.04).toInt()
        val note2Samples = (sampleRate * 0.30).toInt()
        val total = note1Samples + gapSamples + note2Samples
        val out = ShortArray(total)

        fun writeChimeNote(offset: Int, length: Int, freqHz: Double, peakAmp: Double) {
            val attack = (length * 0.08).toInt().coerceAtLeast(1)
            for (i in 0 until length) {
                val env = if (i < attack) {
                    i.toDouble() / attack
                } else {
                    val decayProgress = (i - attack).toDouble() / (length - attack).coerceAtLeast(1)
                    (1.0 - decayProgress) * (1.0 - decayProgress * 0.35)
                }.coerceIn(0.0, 1.0)
                val t = i.toDouble() / sampleRate
                val tone = sin(2.0 * PI * freqHz * t) + 0.18 * sin(2.0 * PI * (freqHz * 2.0) * t)
                val sample = (tone / 1.18) * peakAmp * env * Short.MAX_VALUE
                out[offset + i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        writeChimeNote(0, note1Samples, 523.25, 0.78) // Do5
        writeChimeNote(note1Samples + gapSamples, note2Samples, 783.99, 0.84) // Sol5
        return out
    }

    /**
     * Tono de alerta cívica claro, firme y tolerable (La4 440 Hz -> Do#5 554.37 Hz)
     * con ataque/caída cosenoidal suave y pausa integrada para transmisión continua MODE_STREAM.
     */
    private fun buildUrgentAlarmCycle(sampleRate: Int): ShortArray {
        val note1Samples = (sampleRate * 0.22).toInt()
        val gapSamples = (sampleRate * 0.06).toInt()
        val note2Samples = (sampleRate * 0.26).toInt()
        val midPauseSamples = (sampleRate * 0.18).toInt()
        val cyclePauseSamples = (sampleRate * 0.70).toInt()
        val total = (note1Samples + gapSamples + note2Samples) * 2 + midPauseSamples + cyclePauseSamples
        val out = ShortArray(total)

        fun writeWarmPulse(offset: Int, length: Int, freqHz: Double, secondFreqHz: Double, peakAmp: Double) {
            val attack = (length * 0.08).toInt().coerceAtLeast(1)
            val release = (length * 0.16).toInt().coerceAtLeast(1)
            for (i in 0 until length) {
                val env = when {
                    i < attack -> 0.5 * (1.0 - cos(PI * i.toDouble() / attack))
                    i > length - release -> {
                        val rem = (length - i).toDouble() / release
                        0.5 * (1.0 - cos(PI * rem))
                    }
                    else -> 1.0
                }.coerceIn(0.0, 1.0)
                val t = i.toDouble() / sampleRate
                val fundamental = sin(2.0 * PI * freqHz * t)
                val fifthHarmonic = 0.30 * sin(2.0 * PI * secondFreqHz * t)
                val octaveHarmonic = 0.14 * sin(2.0 * PI * (freqHz * 2.0) * t)
                val sample = ((fundamental + fifthHarmonic + octaveHarmonic) / 1.44) * peakAmp * env * Short.MAX_VALUE
                out[offset + i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        val pairLen = note1Samples + gapSamples + note2Samples
        writeWarmPulse(0, note1Samples, 659.25, 987.77, 0.90)
        writeWarmPulse(note1Samples + gapSamples, note2Samples, 880.00, 1318.51, 0.94)
        val secondOffset = pairLen + midPauseSamples
        writeWarmPulse(secondOffset, note1Samples, 659.25, 987.77, 0.90)
        writeWarmPulse(secondOffset + note1Samples + gapSamples, note2Samples, 880.00, 1318.51, 0.94)
        return out
    }

    private fun acquireEmergencyWakeLock(timeoutMs: Long) {
        runCatching {
            releaseEmergencyWakeLock()
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RedActiva:ContinuousAlarmWake")
            wl.setReferenceCounted(false)
            wl.acquire(timeoutMs.coerceIn(10_000L, 610_000L))
            wakeLock = wl
        }
    }

    private fun releaseEmergencyWakeLock() {
        runCatching {
            wakeLock?.let { if (it.isHeld) it.release() }
        }
        wakeLock = null
    }

    private fun acquireBriefChimeWakeLock() {
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RedActiva:FamilyChimeWake")
            wl.setReferenceCounted(false)
            wl.acquire(3_000L)
        }
    }

    private fun requestEmergencyAudioFocus() {
        runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val listener = AudioManager.OnAudioFocusChangeListener { }
            focusChangeListener = listener
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(listener)
                    .build()
                audioFocusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    listener,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonEmergencyAudioFocus() {
        runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                focusChangeListener?.let { audioManager.abandonAudioFocus(it) }
            }
            focusChangeListener = null
        }
    }

    fun triggerShortHaptic() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(95, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(95)
            }
        }
    }

    private fun triggerAlertVibration() {
        runCatching {
            val vibrator = getVibrator() ?: return
            val pattern = longArrayOf(0, 350, 120, 350, 120, 420, 260, 350)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun stopEmergencyOnly() {
        EmergencyAudioController.clearIfPlayer(this)
        alarmJob?.cancel()
        alarmJob = null
        runCatching {
            activeMediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        activeMediaPlayer = null
        runCatching { activeTrack?.pause() }
        runCatching { activeTrack?.flush() }
        runCatching { activeTrack?.stop() }
        runCatching { activeTrack?.release() }
        activeTrack = null
        runCatching {
            fallbackToneGenerator?.stopTone()
            fallbackToneGenerator?.release()
        }
        fallbackToneGenerator = null
        runCatching {
            fallbackRingtone?.stop()
        }
        fallbackRingtone = null
        abandonEmergencyAudioFocus()
        releaseEmergencyWakeLock()
        runCatching { getVibrator()?.cancel() }
    }

    private fun stopChimeOnly() {
        chimeJob?.cancel()
        chimeJob = null
        runCatching { chimeTrack?.stop() }
        runCatching { chimeTrack?.release() }
        chimeTrack = null
    }

    fun stop() {
        stopEmergencyOnly()
        stopChimeOnly()
    }

    companion object {
        private const val TAG = "LocalAlertPlayer"
    }
}
