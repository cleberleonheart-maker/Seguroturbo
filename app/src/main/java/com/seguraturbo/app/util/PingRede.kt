package com.seguraturbo.app.util

import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.roundToInt

/**
 * Mede latência de rede de forma honesta (TCP connect), sem precisar de root.
 *
 * Usa um "handshake" TCP para 1.1.1.1:53 (DNS Cloudflare) — parecido com o que
 * o teste de rede já usa, mas barato o suficiente para rodar periodicamente na
 * barra do jogo. Não é ping ICMP (isso exigiria root); por isso o nome/rotulagem
 * na UI deve ser "latência".
 */
object PingRede {

    data class Amostra(val ms: Int?, val falhou: Boolean = ms == null)

    /** Mediana de uma lista de amostras válidas (ms). Null se nenhuma válida. */
    fun medianaMs(amostras: List<Int?>): Int? {
        val validas = amostras.filterNotNull().sorted()
        if (validas.isEmpty()) return null
        val meio = validas.size / 2
        return if (validas.size % 2 == 1) validas[meio]
        else ((validas[meio - 1] + validas[meio]) / 2.0).roundToInt()
    }

    /**
     * Uma medição TCP. Bloqueante — chame fora da thread principal.
     * @return latência em ms, ou null em falha/timeout.
     */
    fun medir(host: String = "1.1.1.1", porta: Int = 53, timeoutMs: Int = 3000): Int? {
        return try {
            val socket = Socket()
            val inicio = System.nanoTime()
            socket.connect(InetSocketAddress(host, porta), timeoutMs)
            val ms = ((System.nanoTime() - inicio) / 1_000_000L).toInt().coerceAtLeast(0)
            try { socket.close() } catch (_: Exception) {}
            ms
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Mede [n] vezes e devolve a mediana (ou null). Bloqueante.
     */
    fun medirMediana(n: Int = 3, host: String = "1.1.1.1", porta: Int = 53, timeoutMs: Int = 3000): Int? {
        val amostras = (0 until n).map { medir(host, porta, timeoutMs) }
        return medianaMs(amostras)
    }

    /** Formata para exibição curta na barra (ex.: "23 ms" ou "—"). */
    fun formatar(ms: Int?): String = if (ms == null) "—" else "$ms ms"
}
