package com.seguraturbo.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Testes da comparação pura entre retratos de apps (monitor de apps novos). */
class MonitorAppsNovosTest {

    @Test
    fun detectaAppsNovos() {
        val dif = MonitorAppsNovos.diferenca(
            setOf("com.a", "com.b"),
            setOf("com.a", "com.b", "com.c")
        )
        assertEquals(setOf("com.c"), dif.novos)
        assertEquals(emptySet<String>(), dif.removidos)
    }

    @Test
    fun detectaAppsRemovidos() {
        val dif = MonitorAppsNovos.diferenca(
            setOf("com.a", "com.b"),
            setOf("com.a")
        )
        assertEquals(emptySet<String>(), dif.novos)
        assertEquals(setOf("com.b"), dif.removidos)
    }

    @Test
    fun mesmoRetratoNaoGeraDiferenca() {
        val dif = MonitorAppsNovos.diferenca(setOf("com.a"), setOf("com.a"))
        assertEquals(emptySet<String>(), dif.novos)
        assertEquals(emptySet<String>(), dif.removidos)
    }

    @Test
    fun retratoAntigoVazioTrataTudoComoNovo() {
        val dif = MonitorAppsNovos.diferenca(emptySet(), setOf("com.a", "com.b"))
        assertEquals(setOf("com.a", "com.b"), dif.novos)
    }
}