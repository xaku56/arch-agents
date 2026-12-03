package dev.omalauncher.ui

import dev.omalauncher.HostNative
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.Test
import java.util.Random

class PixelsNativeTest {
    private val rnd = Random(4)

    private fun picture(
        w: Int,
        h: Int,
    ) = IntArray(w * h) { i ->
        if (rnd.nextInt(3) == 0) rnd.nextInt() else (((i % w) * 255 / w) shl 16) or (((i / w) * 255 / h) shl 8) or (0xff shl 24) or (i and 0xff)
    }

    @Test fun sameMask() {
        for (round in 0 until 50) {
            val size = 1 + rnd.nextInt(200)
            val kotlin =
                when (round % 5) {
                    0 -> IntArray(size * size) { if (rnd.nextBoolean()) 0xff000000.toInt() or rnd.nextInt(8) else 0 }
                    1 -> IntArray(size * size)
                    else -> picture(size, size)
                }
            val c = kotlin.copyOf()
            val changed = brightnessToAlpha(kotlin)
            assertEquals("round $round", if (changed) 1 else 0, PixelsNative.brightnessToAlpha(c, BLACK_LOGO))
            assertArrayEquals("round $round", kotlin, c)
        }
    }

    companion object {
        @BeforeClass
        @JvmStatic
        fun build() = HostNative.load("pixels.c")
    }
}
