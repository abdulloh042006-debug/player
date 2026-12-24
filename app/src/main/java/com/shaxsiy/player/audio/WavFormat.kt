package com.shaxsiy.player.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder

internal object WavFormat {
    fun header(size: Int): ByteArray {
        require(size >= 0 && size % 2 == 0 && size <= 60 * 16000 * 2)
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + size); put("WAVEfmt ".toByteArray())
            putInt(16); putShort(1); putShort(1); putInt(16000); putInt(32000)
            putShort(2); putShort(16); put("data".toByteArray()); putInt(size)
        }.array()
    }
}
