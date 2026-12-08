package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import com.example.data.WalkSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import kotlin.math.PI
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
    private var activeTrack: AudioTrack? = null
    private var fallbackToneGenerator: ToneGenerator? = null

    fun startSirenAndVibration(scope: CoroutineScope, durationMillis: Long = 5_800L) {
        stop()
        alarmJob = scope.launch(Dispatchers.Default) {
            triggerBalancedVibration()
            val pcmSamples = buildBalancedAlarmMotif(sampleRate = 22_050)
            val bufferBytes = pcmSamples.size * 2

            val track = runCatching {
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
                            .setSampleRate(22_050)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull()

            if (track != null && track.state == AudioTrack.STATE_INITIALIZED) {
                activeTrack = track
                val start = System.currentTimeMillis()
                while (isActive && System.currentTimeMillis() - start < durationMillis) {
                    runCatching {
                        track.stop()
                        track.reloadStaticData()
                        track.write(pcmSamples, 0, pcmSamples.size)
                        track.play()
                    }
                    delay(1_850L)
                }
            } else {
                val generator = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 62) }.getOrNull()
                fallbackToneGenerator = generator
                val start = System.currentTimeMillis()
                while (isActive && System.currentTimeMillis() - start < durationMillis) {
                    runCatching { generator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 320) }
                    delay(1_600L)
                }
            }
            stop()
        }
    }

    /**
     * Motivo tipo alarma barrial equilibrada (dos pulsos cálidos 880 Hz -> 659 Hz con ataque y caída suaves),
     * lo suficientemente claro para avisar de un siniestro sin resultar estridente.
     */
    private fun buildBalancedAlarmMotif(sampleRate: Int): ShortArray {
        val noteSamples = (sampleRate * 0.22).toInt()
        val gapSamples = (sampleRate * 0.08).toInt()
        val total = noteSamples * 3 + gapSamples * 2
        val out = ShortArray(total)

        fun writeTone(offset: Int, freqHz: Double, peakAmp: Double) {
            val fade = (noteSamples * 0.18).toInt().coerceAtLeast(1)
            for (i in 0 until noteSamples) {
                val env = when {
                    i < fade -> i.toDouble() / fade
                    i > noteSamples - fade -> (noteSamples - i).toDouble() / fade
                    else -> 1.0
                }.coerceIn(0.0, 1.0)
                val t = i.toDouble() / sampleRate
                val fundamental = sin(2.0 * PI * freqHz * t)
                val warmHarmonic = 0.22 * sin(2.0 * PI * (freqHz * 1.5) * t)
                val sample = ((fundamental + warmHarmonic) / 1.22) * peakAmp * env * Short.MAX_VALUE
                out[offset + i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        writeTone(0, 880.0, 0.52)
        writeTone(noteSamples + gapSamples, 659.25, 0.48)
        writeTone((noteSamples + gapSamples) * 2, 880.0, 0.50)
        return out
    }

    fun triggerShortHaptic() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(85, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(85)
            }
        }
    }

    private fun triggerBalancedVibration() {
        runCatching {
            val vibrator = getVibrator() ?: return
            val pattern = longArrayOf(0, 220, 140, 220, 320, 220)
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
            activeTrack?.stop()
            activeTrack?.release()
        }
        activeTrack = null
        runCatching {
            fallbackToneGenerator?.stopTone()
            fallbackToneGenerator?.release()
        }
        fallbackToneGenerator = null
        runCatching { getVibrator()?.cancel() }
    }
}
