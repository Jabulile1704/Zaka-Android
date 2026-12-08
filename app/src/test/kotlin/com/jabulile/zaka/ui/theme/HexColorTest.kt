package com.jabulile.zaka.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class HexColorTest {
    private val slate = Color(0xFF334155)

    @Test
    fun `six digits read as an opaque colour`() {
        assertEquals(Color(0xFF1E5AA8), "1E5AA8".hexColor())
    }

    @Test
    fun `a leading hash is accepted`() {
        assertEquals(Color(0xFF1E5AA8), "#1E5AA8".hexColor())
    }

    @Test
    fun `anything unreadable falls back instead of crashing`() {
        listOf("", "zz", "#", "12345", "1234567", "GGGGGG", " ", "#-12345").forEach {
            assertEquals(it, slate, it.hexColor())
        }
    }
}
