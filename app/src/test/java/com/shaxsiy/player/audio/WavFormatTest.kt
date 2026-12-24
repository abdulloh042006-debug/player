package com.shaxsiy.player.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class WavFormatTest {
    @Test fun correctMonoPcmHeader() {
        val bytes = WavFormat.header(160000)
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(44, bytes.size)
        assertEquals("RIFF", String(bytes, 0, 4))
        assertEquals(160036, b.getInt(4))
        assertEquals("WAVE", String(bytes, 8, 4))
        assertEquals(1, b.getShort(20).toInt())
        assertEquals(1, b.getShort(22).toInt())
        assertEquals(16000, b.getInt(24))
        assertEquals(32000, b.getInt(28))
        assertEquals(16, b.getShort(34).toInt())
        assertEquals("data", String(bytes, 36, 4))
        assertEquals(160000, b.getInt(40))
    }
    @Test(expected = IllegalArgumentException::class) fun rejectOddPcmLength() { WavFormat.header(1) }
    @Test(expected = IllegalArgumentException::class) fun rejectOversizedRecording() { WavFormat.header(1920002) }
}
