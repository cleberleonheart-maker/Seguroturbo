package com.seguraturbo.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PingRedeTest {

    @Test
    fun `mediana de lista impar`() {
        assertEquals(20, PingRede.medianaMs(listOf(30, 10, 20)))
    }

    @Test
    fun `mediana de lista par`() {
        assertEquals(15, PingRede.medianaMs(listOf(10, 20)))
    }

    @Test
    fun `mediana ignora nulos`() {
        assertEquals(10, PingRede.medianaMs(listOf(null, 10, null)))
    }

    @Test
    fun `mediana de vazio e null`() {
        assertNull(PingRede.medianaMs(emptyList()))
        assertNull(PingRede.medianaMs(listOf(null, null)))
    }

    @Test
    fun `formatar mostra traco para null`() {
        assertEquals("—", PingRede.formatar(null))
        assertEquals("42 ms", PingRede.formatar(42))
    }
}
