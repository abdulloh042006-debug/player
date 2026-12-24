package com.shaxsiy.player.audio

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class AudioSettingsActivity : ComponentActivity() {
    private lateinit var router: AudioRouterManager
    private lateinit var recorder: VoiceRecorderHelper
    private var callback: AudioDeviceCallback? = null
    private var inputs by mutableStateOf<List<AudioDeviceInfo>>(emptyList())
    private var outputs by mutableStateOf<List<AudioDeviceInfo>>(emptyList())
    private var split by mutableStateOf(false)
    private var inputId by mutableStateOf<Int?>(null)
    private var outputId by mutableStateOf<Int?>(null)
    private var theme by mutableStateOf("Tizim")
    private var communication by mutableStateOf(false)
    private var busy by mutableStateOf("")
    private var status by mutableStateOf("Sinov hali bajarilmadi.")
    private var routeLog by mutableStateOf("")
    private var level by mutableFloatStateOf(0f)
    private var clip by mutableStateOf<VoiceRecorderHelper.Clip?>(null)
    private var job: Job? = null
    private val stop = AtomicBoolean(false)
    private var pendingTest = false

    private val prefs by lazy { getSharedPreferences("audio_settings", MODE_PRIVATE) }
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && !isFinishing) startRecording(pendingTest)
        else status = "Mikrofon ruxsatisiz yozib bo‘lmaydi."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        router = AudioRouterManager(this)
        recorder = VoiceRecorderHelper(this)
        split = prefs.getBoolean("split", false)
        theme = prefs.getString("theme", "Tizim") ?: "Tizim"
        outputId = AudioRouterManager.playerOutput.value
        refresh()
        callback = router.observe { refresh() }
        setContent {
            val dark = theme == "Qorong‘i" || (theme == "Tizim" && isSystemInDarkTheme())
            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) { SettingsContent() }
            }
        }
    }

    private fun refresh() {
        inputs = router.inputs
        outputs = router.outputs
        if (outputId != null && outputs.none { it.id == outputId }) {
            AudioRouterManager.playerOutput.value = null
        }
    }

    private fun changeSplitMode(enabled: Boolean) {
        split = enabled
        prefs.edit().putBoolean("split", enabled).apply()
        if (enabled) { inputId = null; outputId = null; AudioRouterManager.playerOutput.value = null }
        status = if (enabled) "Split tanlandi. Haqiqiy yo‘nalishni Mic Test bilan tekshiring."
            else "Mustaqil tanlash yoki avtomatik yo‘nalish."
    }

    private fun selectedInput(): AudioDeviceInfo? = if (split) {
        router.builtIn ?: error("Telefon mikrofoni aniqlanmadi.")
    } else inputId?.let { id -> router.inputs.firstOrNull { it.id == id } ?: error("Tanlangan mikrofon uzilgan.") }

    private fun selectedOutput(): AudioDeviceInfo? = if (split) {
        router.wired ?: error("Simli yoki USB quloqchin ulanmagan.")
    } else outputId?.let { id -> router.outputs.firstOrNull { it.id == id } ?: error("Tanlangan chiqish uzilgan.") }

    private fun report(message: String) = runOnUiThread {
        routeLog = listOf(routeLog, message).filter { it.isNotBlank() }.joinToString("\n")
    }

    private fun requestRecording(test: Boolean) {
        if (busy.isNotEmpty()) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingTest = test; permission.launch(Manifest.permission.RECORD_AUDIO)
        } else startRecording(test)
    }

    private fun startRecording(test: Boolean) {
        if (busy.isNotEmpty()) return
        stop.set(false)
        routeLog = ""
        busy = "Yozilmoqda"
        status = if (test) "5 soniya gapiring." else "Ovoz yozilmoqda (maksimal 60 soniya)."
        job = lifecycleScope.launch {
            try {
                val input = selectedInput()
                val output = if (test || split || communication) selectedOutput() else null
                val lease = if (communication && test) router.communication(output) else null
                if (lease != null && Build.VERSION.SDK_INT < 31) report("Android 26–30: faqat har bir oqimning preferred-device usuli.")
                val newClip = try {
                    recorder.record(input, if (test) 5 else 60, { stop.get() },
                        { value -> runOnUiThread { level = value } }, ::report)
                } finally { lease?.close() }
                clip = newClip
                status = "Yozuv tayyor."
                if (test && !stop.get()) {
                    busy = "Ijro"
                    recorder.play(newClip, output, ::report)
                    status = "Sinov tugadi. Ovoz eshitildimi? Haqiqiy yo‘llar pastda."
                }
            } catch (e: CancellationException) {
                status = "Sinov to‘xtadi."
                throw e
            } catch (e: Exception) {
                status = e.message ?: "Audio xatosi."
            } finally {
                busy = ""; level = 0f
            }
        }
    }

    private fun play() {
        val current = clip ?: return
        if (busy.isNotEmpty()) return
        busy = "Ijro"
        job = lifecycleScope.launch {
            try {
                recorder.play(current, selectedOutput(), ::report)
                status = "Ijro tugadi."
            } catch (e: CancellationException) {
                status = "Ijro to‘xtadi."; throw e
            } catch (e: Exception) { status = e.message ?: "Ijro xatosi." }
            finally { busy = "" }
        }
    }

    private fun share() {
        val current = clip ?: return
        val uri = FileProvider.getUriForFile(this, "${packageName}.voicefiles", current.file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"; putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Ovozli yozuv", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Ovozli faylni yuborish"))
    }

    override fun onStop() {
        job?.cancel() // Visible-only recorder: never keep the mic running in the background.
        super.onStop()
    }

    override fun onDestroy() {
        callback?.let(router::remove)
        super.onDestroy()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun SettingsContent() {
        Scaffold(topBar = {
            TopAppBar(title = { Text("Sozlamalar") }, navigationIcon = {
                IconButton(onClick = { finish() }) { Icon(Icons.Default.ArrowBack, "Orqaga") }
            })
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Audio Splitter / Mic Switcher", style = MaterialTheme.typography.headlineSmall)
                Text("Quloqchin ovoz chiqishi, telefon mikrofoni esa yozish uchun. Mikrofon tanlovi faqat Player diktofoni va sinoviga; chiqish tanlovi Player ichidagi mahalliy ijroga ham tegishli.")
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Split Mode", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { changeSplitMode(!split) }, enabled = busy.isEmpty(), modifier = Modifier.fillMaxWidth()) {
                            Text(if (split) "ON · Telefon mikrofoni + quloqchin" else "OFF · Splitni yoqish")
                        }
                        if (split) {
                            Text("Input: ${AudioRouterManager.label(router.builtIn)}")
                            Text("Output: ${AudioRouterManager.label(router.wired)}")
                            if (router.wired == null) Text("Quloqchinni ulang.", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                DevicePicker("Mikrofon (Input)", inputs, if (split) router.builtIn?.id else inputId,
                    !split && busy.isEmpty()) { inputId = it }
                DevicePicker("Ovoz chiqishi (Output)", outputs, if (split) router.wired?.id else outputId,
                    !split && busy.isEmpty()) { outputId = it; AudioRouterManager.playerOutput.value = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Aloqa rejimi: tajribaviy")
                        Text("Faqat 5 soniyali lokal sinov. Android 12+; kirish qurilmasi avtomatik bog‘lanishi mumkin.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = communication, onCheckedChange = { communication = it },
                        enabled = busy.isEmpty() && Build.VERSION.SDK_INT >= 31)
                }
                HorizontalDivider()
                Text("Diktofon va Mic Test", style = MaterialTheme.typography.titleLarge)
                LinearProgressIndicator(progress = level, modifier = Modifier.fillMaxWidth())
                Button(onClick = { requestRecording(true) }, enabled = busy.isEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text("Mic Test · 5 soniya")
                }
                Button(onClick = { if (busy == "Yozilmoqda") stop.set(true) else requestRecording(false) },
                    enabled = busy.isEmpty() || busy == "Yozilmoqda", modifier = Modifier.fillMaxWidth()) {
                    Text(if (busy == "Yozilmoqda") "Yozishni tugatish" else "Ovoz yozish · 60 soniyagacha")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = ::play, enabled = clip != null && busy.isEmpty()) { Text("Eshitish") }
                    OutlinedButton(onClick = ::share, enabled = clip != null && busy.isEmpty()) { Text("Yuborish") }
                    if (busy == "Ijro") OutlinedButton(onClick = { job?.cancel() }) { Text("To‘xtatish") }
                }
                Text("Holat: $status")
                Text("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                if (routeLog.isNotBlank()) Text(routeLog, style = MaterialTheme.typography.bodySmall)
                clip?.let { Text("Oxirgi yozuv: ${it.route}") }
                Text("Yozuv faqat siz tugmani bosganingizda boshlanadi. Telegramga fayl sifatida yuboriladi; boshqa ilovalarning mikrofonini root-siz majburan almashtirib bo‘lmaydi.",
                    style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text("Sozlamalar ko‘rinishi")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Tizim", "Qorong‘i", "Yorug‘").forEach { option ->
                        FilterChip(selected = theme == option, onClick = {
                            theme = option; prefs.edit().putString("theme", option).apply()
                        }, label = { Text(option) })
                    }
                }
                OutlinedButton(onClick = { changeSplitMode(false); inputId = null; outputId = null; AudioRouterManager.playerOutput.value = null; communication = false },
                    enabled = busy.isEmpty()) { Text("Audio tanlovini tiklash") }
            }
        }
    }
}

@Composable private fun DevicePicker(title: String, devices: List<AudioDeviceInfo>, selected: Int?, enabled: Boolean, choose: (Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        val rows = listOf<AudioDeviceInfo?>(null) + devices
        rows.forEach { d ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected == d?.id, onClick = { choose(d?.id) }, enabled = enabled)
                Text(AudioRouterManager.label(d), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (selected != null && devices.none { it.id == selected }) Text("Tanlangan qurilma uzilgan.", color = MaterialTheme.colorScheme.error)
    }
}
