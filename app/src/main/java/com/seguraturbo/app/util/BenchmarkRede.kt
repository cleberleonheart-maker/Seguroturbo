package com.seguraturbo.app.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Teste de rede real: mede a **latência** (ida e volta), a **velocidade de
 * download** e a **velocidade de upload** contra os endpoints públicos do
 * Cloudflare Speed Test.
 *
 * Dicas honestas: os números variam com a rede, o horário e o Wi‑Fi/dados
 * móveis; o objetivo é dar uma noção, não um valor de laboratório.
 */
object BenchmarkRede {

    /** Resultado do teste (cada campo é null quando não foi possível medir). */
    data class Resultado(
        val latenciaMs: Long?,
        val downloadMbps: Double?,
        val uploadMbps: Double? = null
    ) {
        val temDados: Boolean
            get() = latenciaMs != null || downloadMbps != null || uploadMbps != null
    }

    private const val URL_LATENCIA = "https://speed.cloudflare.com/__down?bytes=0"
    private const val URL_DOWNLOAD = "https://speed.cloudflare.com/__down?bytes=10000000"
    private const val URL_UPLOAD = "https://speed.cloudflare.com/__up"

    /** Quantas vezes tentamos a latência (pegamos a melhor amostra). */
    private const val TENTATIVAS_LATENCIA = 3

    /** Tempo máximo baixando, em segundos, para não demorar demais. */
    private const val LIMITE_DOWNLOAD_S = 8.0

    /** Tamanho do corpo enviado no teste de upload (1 MB). */
    private const val TAMANHO_UPLOAD = 1_000_000

    /** Tempo máximo enviando o corpo, em segundos; acima disso desistimos. */
    private const val LIMITE_UPLOAD_S = 8.0

    suspend fun executar(): Resultado = withContext(Dispatchers.IO) {
        Resultado(
            latenciaMs = medirLatencia(),
            downloadMbps = medirDownload(),
            uploadMbps = medirUpload()
        )
    }

    /** Converte bytes baixados em megabits por segundo. */
    internal fun mbps(bytes: Long, segundos: Double): Double =
        if (segundos <= 0.0) 0.0 else (bytes * 8.0 / 1_000_000.0) / segundos

    /** Melhor (menor) latência entre as amostras; null se a lista estiver vazia. */
    internal fun melhorLatencia(amostras: List<Long>): Long? = amostras.minOrNull()

    private fun medirLatencia(): Long? {
        val amostras = mutableListOf<Long>()
        repeat(TENTATIVAS_LATENCIA) {
            medirUmaLatencia()?.let { amostras += it }
        }
        return melhorLatencia(amostras)
    }

    private fun medirUmaLatencia(): Long? = try {
        val inicio = System.nanoTime()
        val conexao = (URL(URL_LATENCIA).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            requestMethod = "GET"
        }
        conexao.inputStream.use { it.readBytes() }
        val ms = (System.nanoTime() - inicio) / 1_000_000
        conexao.disconnect()
        ms
    } catch (e: Exception) {
        null
    }

    private fun medirDownload(): Double? = try {
        val inicio = System.nanoTime()
        val conexao = (URL(URL_DOWNLOAD).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 15000
            requestMethod = "GET"
        }
        var total = 0L
        conexao.inputStream.use { entrada ->
            val buffer = ByteArray(64 * 1024)
            var lidos = entrada.read(buffer)
            while (lidos != -1 &&
                (System.nanoTime() - inicio) < (LIMITE_DOWNLOAD_S * 1_000_000_000).toLong()
            ) {
                total += lidos
                lidos = entrada.read(buffer)
            }
        }
        val segundos = (System.nanoTime() - inicio) / 1_000_000_000.0
        conexao.disconnect()
        if (total <= 0L) null else mbps(total, segundos)
    } catch (e: Exception) {
        null
    }

    /**
     * Envia um corpo fixo de 1 MB para o endpoint de upload e mede quanto
     * tempo levou. Em conexões lentas o limite de [LIMITE_UPLOAD_S] estoura e
     * devolvemos null (é mais honesto do que medir pela metade).
     */
    private fun medirUpload(): Double? = try {
        val payload = ByteArray(TAMANHO_UPLOAD) { (it % 251).toByte() }
        val inicio = System.nanoTime()
        val conexao = (URL(URL_UPLOAD).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 15000
            requestMethod = "POST"
            doOutput = true
            setFixedLengthStreamingMode(payload.size)
        }
        var estourouPrazo = false
        conexao.outputStream.use { saida ->
            var offset = 0
            while (offset < payload.size && !estourouPrazo) {
                val restanteNs = (LIMITE_UPLOAD_S * 1_000_000_000L) -
                    (System.nanoTime() - inicio)
                if (restanteNs <= 0L) {
                    estourouPrazo = true
                } else {
                    val n = minOf(64 * 1024, payload.size - offset)
                    saida.write(payload, offset, n)
                    offset += n
                }
            }
        }
        if (estourouPrazo) {
            conexao.disconnect()
            null
        } else {
            val segundos = (System.nanoTime() - inicio) / 1_000_000_000.0
            // Espera a resposta para encerrar a conexão de forma limpa.
            runCatching { conexao.responseCode }
            conexao.disconnect()
            mbps(payload.size.toLong(), segundos)
        }
    } catch (e: Exception) {
        null
    }
}
