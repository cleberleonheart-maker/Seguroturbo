package com.seguraturbo.app.util

import android.app.AppOpsManager
import org.junit.Assert.assertEquals
import org.junit.Test

/** Testes do mapeamento do modo do AppOps para o estado exibido (função pura). */
class AuditoriaUsoAppOpsTest {

    @Test
    fun modoPermitidoViraLiberado() {
        assertEquals(
            EstadoAppOps.LIBERADO,
            AuditoriaUsoAppOps.estadoDe(AppOpsManager.MODE_ALLOWED, false)
        )
    }

    @Test
    fun modoErroViraBloqueado() {
        assertEquals(
            EstadoAppOps.BLOQUEADO,
            AuditoriaUsoAppOps.estadoDe(AppOpsManager.MODE_ERRORED, true)
        )
    }

    @Test
    fun modoIgnoradoViraIgnorado() {
        assertEquals(
            EstadoAppOps.IGNORADO,
            AuditoriaUsoAppOps.estadoDe(AppOpsManager.MODE_IGNORED, true)
        )
    }

    @Test
    fun modoPadraoSeguePermissaoConcedida() {
        assertEquals(
            EstadoAppOps.PADRAO_CONCEDIDA,
            AuditoriaUsoAppOps.estadoDe(AppOpsManager.MODE_DEFAULT, true)
        )
    }

    @Test
    fun modoPadraoSemPermissaoViraNegada() {
        assertEquals(
            EstadoAppOps.PADRAO_NEGADA,
            AuditoriaUsoAppOps.estadoDe(AppOpsManager.MODE_DEFAULT, false)
        )
    }

    @Test
    fun bloqueadoPesomaissQueLiberado() {
        // O "pior" estado (bloqueado) precisa pesar mais que "liberado" para a
        // escolha do pior estado por grupo funcionar.
        org.junit.Assert.assertTrue(
            EstadoAppOps.BLOQUEADO.peso > EstadoAppOps.LIBERADO.peso
        )
        org.junit.Assert.assertTrue(
            EstadoAppOps.LIBERADO.peso > EstadoAppOps.PADRAO_CONCEDIDA.peso
        )
        org.junit.Assert.assertTrue(
            EstadoAppOps.PADRAO_CONCEDIDA.peso > EstadoAppOps.IGNORADO.peso
        )
        org.junit.Assert.assertTrue(
            EstadoAppOps.IGNORADO.peso > EstadoAppOps.PADRAO_NEGADA.peso
        )
    }
}