package com.seguraturbo.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Testes da classificação e do histórico de temperatura da bateria (lógica pura). */
class SaudeBateriaTest {

    // Constantes do BatteryManager (inteiros em linha de compilação).
    private val SAUDE_BOA = 2
    private val SAUDE_SUPERAQUECIMENTO = 3
    private val SAUDE_MORTA = 4
    private val SAUDE_SOBRETENSAO = 5
    private val SAUDE_FALHA = 6
    private val SAUDE_FRIA = 7
    private val SAUDE_DESCONHECIDA = 1

    @Test
    fun saudeBoaComTemperaturaNormalEOtima() {
        assertEquals(
            EstadoSaudeBateria.OTIMA,
            SaudeBateria.classificar(SAUDE_BOA, 28f)
        )
    }

    @Test
    fun superaquecimentoReportadoECritico() {
        assertEquals(
            EstadoSaudeBateria.CRITICA,
            SaudeBateria.classificar(SAUDE_SUPERAQUECIMENTO, 30f)
        )
    }

    @Test
    fun bateriaMortaESCritica() {
        assertEquals(
            EstadoSaudeBateria.CRITICA,
            SaudeBateria.classificar(SAUDE_MORTA, null)
        )
    }

    @Test
    fun sobreTensaoECritica() {
        assertEquals(
            EstadoSaudeBateria.CRITICA,
            SaudeBateria.classificar(SAUDE_SOBRETENSAO, null)
        )
    }

    @Test
    fun falhaNaoEspecificaECritica() {
        assertEquals(
            EstadoSaudeBateria.CRITICA,
            SaudeBateria.classificar(SAUDE_FALHA, null)
        )
    }

    @Test
    fun bateriaFriaEAtencao() {
        assertEquals(
            EstadoSaudeBateria.ATENCAO,
            SaudeBateria.classificar(SAUDE_FRIA, 10f)
        )
    }

    @Test
    fun temperaturaMuitoAltaECriticaMesmoComSaudeBoa() {
        assertEquals(
            EstadoSaudeBateria.CRITICA,
            SaudeBateria.classificar(SAUDE_BOA, 46f)
        )
    }

    @Test
    fun temperaturaQuenteEAtencao() {
        assertEquals(
            EstadoSaudeBateria.ATENCAO,
            SaudeBateria.classificar(SAUDE_BOA, 41f)
        )
    }

    @Test
    fun saudeDesconhecidaSemTemperaturaEDesconhecida() {
        assertEquals(
            EstadoSaudeBateria.DESCONHECIDA,
            SaudeBateria.classificar(SAUDE_DESCONHECIDA, null)
        )
    }

    @Test
    fun historicoVazioPrimeiraAmostraDefineMaxMin() {
        val h = SaudeBateria.mesclarHistorico(HistoricoTemperatura.VAZIO, 30f, 1000L)
        assertEquals(1, h.amostras)
        assertEquals(30f, h.max)
        assertEquals(30f, h.min)
        assertEquals(1000L, h.maxEm)
    }

    @Test
    fun temperaturaSemValorNaoMudaHistorico() {
        val h = SaudeBateria.mesclarHistorico(HistoricoTemperatura.VAZIO, null, 1000L)
        assertEquals(HistoricoTemperatura.VAZIO, h)
    }

    @Test
    fun novosRecordesAtualizamMaxMinEMomentos() {
        val inicial = HistoricoTemperatura(5, 40f, 100L, 15f, 200L)
        val maisQuente = SaudeBateria.mesclarHistorico(inicial, 44f, 300L)
        assertEquals(6, maisQuente.amostras)
        assertEquals(44f, maisQuente.max)
        assertEquals(300L, maisQuente.maxEm)
        assertEquals(15f, maisQuente.min)
        assertEquals(200L, maisQuente.minEm)

        val maisFria = SaudeBateria.mesclarHistorico(inicial, 12f, 400L)
        assertEquals(6, maisFria.amostras)
        assertEquals(40f, maisFria.max)
        assertEquals(100L, maisFria.maxEm)
        assertEquals(12f, maisFria.min)
        assertEquals(400L, maisFria.minEm)
    }

    @Test
    fun temperaturaIntermediariaNaoMudaRecordes() {
        val inicial = HistoricoTemperatura(5, 40f, 100L, 15f, 200L)
        val meio = SaudeBateria.mesclarHistorico(inicial, 25f, 500L)
        assertEquals(6, meio.amostras)
        assertEquals(40f, meio.max)
        assertEquals(100L, meio.maxEm)
        assertEquals(15f, meio.min)
        assertEquals(200L, meio.minEm)
    }

    // ---- Estimativa de tempo (contador de carga + corrente média) ----

    @Test
    fun descarregandoEstimaMinutosRestantes() {
        // 3000 mAh restantes drenando a 500 mA = 6 horas = 360 minutos.
        assertEquals(360, SaudeBateria.estimarTempoMinutos(3_000_000, -500_000))
    }

    @Test
    fun carregandoEstimaMinutosAteCheio() {
        // Corrente positiva (carregando) também estima:
        // 500 mAh a 1000 mA = 0,5 h = 30 minutos.
        assertEquals(30, SaudeBateria.estimarTempoMinutos(500_000, 1_000_000))
    }

    @Test
    fun correnteZeroNaoEstima() {
        org.junit.Assert.assertNull(SaudeBateria.estimarTempoMinutos(3_000_000, 0))
    }

    @Test
    fun cargaInvalidaNaoEstima() {
        org.junit.Assert.assertNull(SaudeBateria.estimarTempoMinutos(0, -500_000))
        org.junit.Assert.assertNull(SaudeBateria.estimarTempoMinutos(-1, -500_000))
    }

    @Test
    fun estimativaAbsurdaViraNula() {
        // Corrente minúscula daria dias de autonomia: melhor não inventar número.
        org.junit.Assert.assertNull(SaudeBateria.estimarTempoMinutos(3_000_000, -1))
    }
}