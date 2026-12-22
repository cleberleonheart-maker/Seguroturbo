package com.seguraturbo.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Testes da regra pura do alerta de limite de carga. */
class LimiteCargaTest {

    @Test
    fun alertaDesligadoNaoFazNada() {
        assertEquals(LimiteCarga.Acao.NENHUMA, LimiteCarga.decidir(0, true, 95, false))
    }

    @Test
    fun carregandoNoLimiteAvisa() {
        assertEquals(LimiteCarga.Acao.AVISAR, LimiteCarga.decidir(80, true, 80, false))
    }

    @Test
    fun carregandoAcimaDoLimiteAvisa() {
        assertEquals(LimiteCarga.Acao.AVISAR, LimiteCarga.decidir(80, true, 93, false))
    }

    @Test
    fun avisoEUnicoPorCicloDeCarga() {
        assertEquals(LimiteCarga.Acao.NENHUMA, LimiteCarga.decidir(80, true, 85, true))
    }

    @Test
    fun abaixoDoLimiteNaoAvisa() {
        assertEquals(LimiteCarga.Acao.NENHUMA, LimiteCarga.decidir(90, true, 79, false))
    }

    @Test
    fun descarregandoResetaOCiclo() {
        assertEquals(LimiteCarga.Acao.RESETAR, LimiteCarga.decidir(80, false, 40, true))
    }

    @Test
    fun descarregandoSemAvisoAnteriorSoReseta() {
        assertEquals(LimiteCarga.Acao.RESETAR, LimiteCarga.decidir(80, false, 40, false))
    }

    @Test
    fun desligadoNemAvisaNemReseta() {
        assertEquals(LimiteCarga.Acao.NENHUMA, LimiteCarga.decidir(0, false, 40, true))
    }
}