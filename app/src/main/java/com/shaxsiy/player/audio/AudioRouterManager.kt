package com.shaxsiy.player.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper

/** Preferences are requests; only an active stream can confirm its actual route. */
class AudioRouterManager(context: Context) {
    val manager = requireNotNull(context.getSystemService(AudioManager::class.java))
    val inputs get() = manager.getDevices(AudioManager.GET_DEVICES_INPUTS).toList()
    val outputs get() = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
    val builtIn get() = inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
    val wired get() = outputs.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET
    }

    fun observe(change: () -> Unit): AudioDeviceCallback {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = change()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = change()
        }
        manager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        return callback
    }
    fun remove(callback: AudioDeviceCallback) = manager.unregisterAudioDeviceCallback(callback)

    /** Only a short, explicitly requested local communication test.
     * Android selects the paired input; this is not a global input switch.
     * Never take over an existing call. API 26–30 use per-stream preference instead.
     */
    fun communication(output: AudioDeviceInfo?): AutoCloseable {
        check(manager.mode == AudioManager.MODE_NORMAL) { "Faol aloqa rejimi bor; avval qo‘ng‘iroqni tugating." }
        if (Build.VERSION.SDK_INT < 31) return AutoCloseable {}
        val candidate = manager.availableCommunicationDevices.firstOrNull { it.id == output?.id }
            ?: error("Bu chiqish aloqa rejimida tanlanmaydi. Oddiy Split sinovini ishlating.")
        manager.mode = AudioManager.MODE_IN_COMMUNICATION
        try {
            check(manager.setCommunicationDevice(candidate)) { "Android aloqa yo‘nalishini rad etdi." }
        } catch (e: Exception) {
            manager.clearCommunicationDevice()
            manager.mode = AudioManager.MODE_NORMAL
            throw e
        }
        return AutoCloseable {
            manager.clearCommunicationDevice()
            if (manager.mode == AudioManager.MODE_IN_COMMUNICATION) manager.mode = AudioManager.MODE_NORMAL
        }
    }

    companion object {
        // Session-only device ID; never persist it across processes or reconnects.
        val playerOutput = kotlinx.coroutines.flow.MutableStateFlow<Int?>(null)

        fun label(device: AudioDeviceInfo?): String {
            if (device == null) return "Avtomatik / aniqlanmagan"
            val type = when (device.type) {
                AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Telefon mikrofoni"
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Telefon dinamigi"
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Telefon quloq dinamigi"
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Simli quloqchin (mikrofonsiz)"
                AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Simli garnitura"
                AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "USB audio"
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"
                else -> "Audio qurilma (${device.type})"
            }
            return "$type · ${device.productName} [${device.id}]"
        }
    }
}
