package com.shaxsiy.player.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.*
import android.os.SystemClock
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max

/** Records only on explicit request; no background capture or network transfer. */
class VoiceRecorderHelper(private val context: Context) {
    companion object { const val RATE = 16000 }
    data class Clip(val pcm: ByteArray, val file: File, val route: String)
    @SuppressLint("MissingPermission")
    suspend fun record(input: AudioDeviceInfo?, seconds: Int, stopped: () -> Boolean,
                       level: (Float) -> Unit, report: (String) -> Unit): Clip = withContext(Dispatchers.IO) {
        val minimum = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        check(minimum > 0) { "16 kHz PCM qurilmada mavjud emas." }
        val buffer = ShortArray(320)
        val stream = AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT, max(minimum, 4096))
        val bytes = ByteArrayOutputStream()
        var actual: AudioDeviceInfo? = null
        try {
            check(stream.state == AudioRecord.STATE_INITIALIZED) { "Mikrofon ishga tushmadi." }
            check(stream.setPreferredDevice(input)) { "Tanlangan mikrofon rad etildi." }
            stream.startRecording()
            check(stream.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "Yozish boshlanmadi." }
            val start = SystemClock.elapsedRealtime()
            var verified = false
            val limit = seconds.coerceIn(1, 60) * RATE * 2
            while (bytes.size() < limit && !stopped() && SystemClock.elapsedRealtime() - start < seconds * 1000L + 2000L) {
                coroutineContext.ensureActive()
                val n = stream.read(buffer, 0, buffer.size, AudioRecord.READ_NON_BLOCKING)
                check(n >= 0) { "Mikrofondan o‘qish xatosi: $n" }
                actual = stream.routedDevice
                if (input != null && input.id != actual?.id) {
                    check(!verified && SystemClock.elapsedRealtime() - start < 700) {
                        "Tanlangan mikrofon ishlamadi. Haqiqiy yo‘l: ${AudioRouterManager.label(actual)}"
                    }
                    delay(10)
                    continue // Never save samples from a different microphone.
                }
                if (!verified && n > 0) {
                    verified = true
                    report("Haqiqiy mikrofon: ${AudioRouterManager.label(actual)}")
                }
                if (n == 0) { delay(10); continue }
                val count = minOf(n, (limit - bytes.size()) / 2)
                val chunk = ByteBuffer.allocate(count * 2).order(ByteOrder.LITTLE_ENDIAN)
                var peak = 0
                for (i in 0 until count) {
                    chunk.putShort(buffer[i]); peak = max(peak, abs(buffer[i].toInt()))
                }
                bytes.write(chunk.array())
                level(peak / 32768f)
            }
            check(bytes.size() > 0) { "Ovoz yozilmadi. Ruxsat va mikrofonni tekshiring." }
            coroutineContext.ensureActive()
        } finally {
            runCatching { stream.stop() }
            stream.release()
            level(0f)
        }
        val pcm = bytes.toByteArray()
        val folder = File(context.cacheDir, "voice_notes").apply { mkdirs() }
        folder.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86400000L }?.forEach { it.delete() }
        val file = File.createTempFile("ovoz-", ".wav", folder)
        file.outputStream().use { it.write(WavFormat.header(pcm.size)); it.write(pcm) }
        Clip(pcm, file, AudioRouterManager.label(actual))
    }

    /** Playback of the user's own saved recording. Start muted until the chosen output is verified. */
    suspend fun play(clip: Clip, output: AudioDeviceInfo?, report: (String) -> Unit) = withContext(Dispatchers.IO) {
        val manager = requireNotNull(context.getSystemService(AudioManager::class.java))
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs).build()
        check(manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) { "Audio hozir band." }
        try {
            val minimum = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            check(minimum > 0) { "Ijro formati mavjud emas." }
            val track = AudioTrack.Builder().setAudioAttributes(attrs)
                .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(max(minimum, 4096)).setTransferMode(AudioTrack.MODE_STREAM).build()
            try {
                check(track.state == AudioTrack.STATE_INITIALIZED && track.setPreferredDevice(output)) { "Chiqish qurilmasi rad etildi." }
                track.setVolume(0f)
                track.play()
                // A short silent warm-up is not a recording and contains no music.
                val pre = ByteArray(max(minimum, 4096))
                track.write(pre, 0, pre.size, AudioTrack.WRITE_NON_BLOCKING)
                val until = SystemClock.elapsedRealtime() + 1000
                while (track.routedDevice == null || (output != null && track.routedDevice?.id != output.id)) {
                    coroutineContext.ensureActive()
                    check(SystemClock.elapsedRealtime() < until) { "Tanlangan chiqish ishlamadi: ${AudioRouterManager.label(track.routedDevice)}" }
                    delay(20)
                }
                report("Haqiqiy chiqish: ${AudioRouterManager.label(track.routedDevice)}")
                track.setVolume(1f)
                var offset = 0
                val deadline = SystemClock.elapsedRealtime() + clip.pcm.size * 1000L / (RATE * 2) + 5000
                while (offset < clip.pcm.size) {
                    coroutineContext.ensureActive()
                    check(SystemClock.elapsedRealtime() < deadline) { "Ijro vaqti tugadi." }
                    check(output == null || track.routedDevice?.id == output.id) { "Chiqish o‘zgardi; ijro to‘xtatildi." }
                    val n = track.write(clip.pcm, offset, minOf(640, clip.pcm.size - offset), AudioTrack.WRITE_NON_BLOCKING)
                    check(n >= 0) { "Ijro xatosi: $n" }
                    offset += n
                    if (n == 0) delay(10)
                }
                // Drain buffered audio, while still checking output and cancellation.
                val end = SystemClock.elapsedRealtime() + 500
                while (SystemClock.elapsedRealtime() < end) {
                    coroutineContext.ensureActive()
                    check(output == null || track.routedDevice?.id == output.id) { "Chiqish o‘zgardi." }
                    delay(20)
                }
            } finally {
                runCatching { track.stop() }
                track.release()
            }
        } finally {
            manager.abandonAudioFocusRequest(focus)
        }
    }

}
