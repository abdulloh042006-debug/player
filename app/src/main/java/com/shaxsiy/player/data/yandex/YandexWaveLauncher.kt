package com.shaxsiy.player.data.yandex

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

enum class WaveLaunchResult { APP, WEB, UNAVAILABLE }

/** Decision is separate from Android so it can be checked without a music account. */
internal fun openWaveDestination(
    openApp: () -> Boolean,
    openWeb: () -> Boolean
): WaveLaunchResult = when {
    openApp() -> WaveLaunchResult.APP
    openWeb() -> WaveLaunchResult.WEB
    else -> WaveLaunchResult.UNAVAILABLE
}

/** Opens the official client or public website. No account data or playback commands. */
object YandexWaveLauncher {
    private const val MUSIC_PACKAGE = "ru.yandex.music"
    private const val MUSIC_HOME = "https://music.yandex.com/"

    fun open(context: Context): WaveLaunchResult = openWaveDestination(
        openApp = {
            try {
                val intent = context.packageManager.getLaunchIntentForPackage(MUSIC_PACKAGE)
                intent != null && start(context, intent)
            } catch (_: SecurityException) {
                false
            }
        },
        openWeb = { start(context, Intent(Intent.ACTION_VIEW, Uri.parse(MUSIC_HOME))) }
    )

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
