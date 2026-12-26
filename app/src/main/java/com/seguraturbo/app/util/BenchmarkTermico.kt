package com.seguraturbo.app.util

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Teste de throttling térmico (estresse curto de CPU).
 *
 * Mede o desempenho da CPU em janelas consecutivas e observa a temperatura da
 * bateria (lida pelo chamador via BatteryManager). A queda de desempenho entre
 * a melhor janela e a última indica throttling térmico/sustentado.
 *
 * Funções puras = testáveis sem Android.
 */
object BenchmarkTermico {

    data class Janela(val iteracoes: Long, val tempC: Float?)

    data class Resultado(
        val janelas: List<Janela>,
        val iteracoesMax: Long,
        val iteracoesMin: Long,
        val quedaPct: Int,
        val tempInicioC: Float?,
        val tempMaxC: Float?,
        val tempFimC: Float?
    )

    /** Queda percentual da melhor para a última janela (0..100). */
    fun quedaPercentual(janelas: List<Long>): Int {
        if (janelas.isEmpty()) return 0
        val pico = janelas.maxOrNull() ?: 0L
        val ultima = janelas.last()
        if (pico <= 0L) return 0
        val queda = ((pico - ultima).toDouble() / pico.toDouble() * 100.0).roundToInt()
        return queda.coerceIn(0, 100)
    }

    /** Classificação honesta da queda observada. */
    fun classificarQueda(quedaPct: Int): Nivel {
        return when {
            quedaPct < 10 -> Nivel.ESTAVEL
            quedaPct < 25 -> Nivel.LEVE
            quedaPct < 45 -> Nivel.MODERADO
            else -> Nivel.FORTE
        }
    }

    enum class Nivel { ESTAVEL, LEVE, MODERADO, FORTE }

    /** Monta o resultado a partir das janelas medidas. */
    fun analisar(janelas: List<Janela>): Resultado {
        val iters = janelas.map { it.iteracoes }
        val pico = iters.maxOrNull() ?: 0L
        val min = iters.minOrNull() ?: 0L
        val queda = quedaPercentual(iters)
        val temps = janelas.mapNotNull { it.tempC }
        return Resultado(
            janelas = janelas,
            iteracoesMax = pico,
            iteracoesMin = min,
            quedaPct = queda,
            tempInicioC = janelas.firstOrNull()?.tempC,
            tempMaxC = temps.maxOrNull(),
            tempFimC = janelas.lastOrNull()?.tempC
        )
    }

    /**
     * Uma janela de carga de CPU (bloqueante). Reaproveita o mesmo tipo de
     * trabalho aritmético do BenchmarkEngine, mas em janela curta.
     */
    fun medirJanelaCpu(duracaoMs: Int): Long {
        val fim = System.nanoTime() + duracaoMs * 1_000_000L
        var x = 1.0001
        var iter = 0L
        while (System.nanoTime() < fim) {
            var i = 0
            while (i < 20000) {
                x = x * 1.0000001 + 0.0000003
                if (x > 10_000.0) x = 1.0001
                i++
            }
            iter += 20000
        }
        @Suppress("UNUSED_VARIABLE")
        val sink = x
        return iter
    }
}
