package com.seguraturbo.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Testes da comparação da proteção contra troca de SIM (função pura). */
class TrocaSimDetectorTest {

    @Test
    fun semSimAtualNaoDaParaComparar() {
        assertEquals(
            ResultadoTrocaSim.SEM_DADOS,
            TrocaSimDetector.comparar(null, "89551234567890123456")
        )
        assertEquals(
            ResultadoTrocaSim.SEM_DADOS,
            TrocaSimDetector.comparar("   ", "89551234567890123456")
        )
    }

    @Test
    fun primeiraVerificacaoGuardaReferencia() {
        assertEquals(
            ResultadoTrocaSim.PRIMEIRA_VEZ,
            TrocaSimDetector.comparar("89551234567890123456", null)
        )
        assertEquals(
            ResultadoTrocaSim.PRIMEIRA_VEZ,
            TrocaSimDetector.comparar("89551234567890123456", "")
        )
    }

    @Test
    fun mesmoSimFicaIgual() {
        assertEquals(
            ResultadoTrocaSim.IGUAL,
            TrocaSimDetector.comparar("89551234567890123456", "89551234567890123456")
        )
    }

    @Test
    fun simDiferenteTroca() {
        assertEquals(
            ResultadoTrocaSim.TROCADO,
            TrocaSimDetector.comparar("89551111111111111111", "89552222222222222222")
        )
    }
}