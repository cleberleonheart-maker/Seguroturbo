package com.seguraturbo.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BenchmarkTermicoTest {

    @Test
    fun `queda zero quando estavel`() {
        assertEquals(0, BenchmarkTermico.quedaPercentual(listOf(1000L, 1000L, 1000L)))
    }

    @Test
    fun `queda calcula da melhor para ultima`() {
        // pico 1000, ultima 800 => 20%
        assertEquals(20, BenchmarkTermico.quedaPercentual(listOf(1000L, 900L, 800L)))
    }

    @Test
    fun `queda limitada entre 0 e 100`() {
        assertEquals(0, BenchmarkTermico.quedaPercentual(emptyList()))
        assertEquals(0, BenchmarkTermico.quedaPercentual(listOf(0L, 0L)))
        assertEquals(100, BenchmarkTermico.quedaPercentual(listOf(100L, 0L)))
    }

    @Test
    fun `queda nao fica negativa quando ultima e maior`() {
        assertEquals(0, BenchmarkTermico.quedaPercentual(listOf(100L, 120L)))
    }

    @Test
    fun `classificacao por faixas`() {
        assertEquals(BenchmarkTermico.Nivel.ESTAVEL, BenchmarkTermico.classificarQueda(0))
        assertEquals(BenchmarkTermico.Nivel.ESTAVEL, BenchmarkTermico.classificarQueda(9))
        assertEquals(BenchmarkTermico.Nivel.LEVE, BenchmarkTermico.classificarQueda(10))
        assertEquals(BenchmarkTermico.Nivel.MODERADO, BenchmarkTermico.classificarQueda(25))
        assertEquals(BenchmarkTermico.Nivel.FORTE, BenchmarkTermico.classificarQueda(45))
    }

    @Test
    fun `analisar resume janelas e temperaturas`() {
        val r = BenchmarkTermico.analisar(
            listOf(
                BenchmarkTermico.Janela(1000L, 30.0f),
                BenchmarkTermico.Janela(900L, 35.0f),
                BenchmarkTermico.Janela(800L, 40.0f)
            )
        )
        assertEquals(1000L, r.iteracoesMax)
        assertEquals(800L, r.iteracoesMin)
        assertEquals(20, r.quedaPct)
        assertEquals(30.0f, r.tempInicioC)
        assertEquals(40.0f, r.tempMaxC)
        assertEquals(40.0f, r.tempFimC)
    }
}
