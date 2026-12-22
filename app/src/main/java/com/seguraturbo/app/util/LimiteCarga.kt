package com.seguraturbo.app.util

/**
 * Regra pura do alerta de limite de carga: decide quando avisar (uma vez por
 * ciclo de carga) e quando resetar o ciclo. Separada do receiver para ser
 * testável na JVM.
 */
object LimiteCarga {

    enum class Acao { NENHUMA, AVISAR, RESETAR }

    /**
     * - limite <= 0: alerta desligado → [Acao.NENHUMA];
     * - não está carregando (plugue fora/descarregando): o ciclo acabou →
     *   [Acao.RESETAR], para o próximo ciclo de carga avisar de novo;
     * - carregando com nível >= limite e sem aviso no ciclo atual →
     *   [Acao.AVISAR].
     */
    fun decidir(limite: Int, carregando: Boolean, nivel: Int, jaAvisado: Boolean): Acao = when {
        limite <= 0 -> Acao.NENHUMA
        !carregando -> Acao.RESETAR
        nivel >= limite && !jaAvisado -> Acao.AVISAR
        else -> Acao.NENHUMA
    }
}