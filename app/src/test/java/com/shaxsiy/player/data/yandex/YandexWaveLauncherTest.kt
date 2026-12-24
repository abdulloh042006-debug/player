package com.shaxsiy.player.data.yandex

import org.junit.Assert.assertEquals
import org.junit.Test

class YandexWaveLauncherTest {
    @Test fun installedAppSkipsWeb() {
        val result = openWaveDestination({ true }, { error("Web must not open") })
        assertEquals(WaveLaunchResult.APP, result)
    }

    @Test fun unavailableAppFallsBackToWeb() {
        val result = openWaveDestination({ false }, { true })
        assertEquals(WaveLaunchResult.WEB, result)
    }

    @Test fun unavailableAppAndWebReturnsError() {
        val result = openWaveDestination({ false }, { false })
        assertEquals(WaveLaunchResult.UNAVAILABLE, result)
    }
}
