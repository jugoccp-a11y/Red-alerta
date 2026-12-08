package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import kotlin.math.max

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

    fun openExternalMap(context: Context, latitude: Double, longitude: Double, label: String) {
        val encodedLabel = Uri.encode(label)
        val uri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun shareInviteCode(context: Context, inviteCode: String, barrioName: String) {
        val message = "Sumate a Red Activa en el barrio $barrioName para recibir alertas vecinales a 5 cuadras. Código de invitación: $inviteCode"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(intent, "Invitar vecino a Red Activa").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun compressPickedImageToBase64(context: Context, uri: Uri): String? {
        return runCatching {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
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
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }
}

class LocalAlertPlayer(private val context: Context) {
    private var alarmJob: Job? = null
    private var toneGenerator: ToneGenerator? = null

    fun startSirenAndVibration(scope: CoroutineScope, durationMillis: Long = 10_000L) {
        stop()
        alarmJob = scope.launch(Dispatchers.Default) {
            val generator = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 90) }.getOrNull()
            toneGenerator = generator
            triggerPulseVibration()
            val start = System.currentTimeMillis()
            var toggle = false
            while (isActive && System.currentTimeMillis() - start < durationMillis) {
                runCatching {
                    val tone = if (toggle) ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD else ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK
                    generator?.startTone(tone, 380)
                }
                toggle = !toggle
                delay(460)
            }
            stop()
        }
    }

    fun triggerShortHaptic() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(90, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(90)
            }
        }
    }

    private fun triggerPulseVibration() {
        runCatching {
            val vibrator = getVibrator() ?: return
            val pattern = longArrayOf(0, 350, 180, 350, 180, 350)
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

    fun stop() {
        alarmJob?.cancel()
        alarmJob = null
        runCatching {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        }
        toneGenerator = null
        runCatching { getVibrator()?.cancel() }
    }
}
