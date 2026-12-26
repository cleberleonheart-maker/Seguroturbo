package com.seguraturbo.app.ui.benchmark

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seguraturbo.app.model.BenchmarkResult
import com.seguraturbo.app.model.HistoricoEntrada
import com.seguraturbo.app.util.BenchmarkEngine
import com.seguraturbo.app.util.BenchmarkRede
import com.seguraturbo.app.util.BenchmarkStore
import com.seguraturbo.app.util.BenchmarkTermico
import com.seguraturbo.app.util.DeviceInfo
import com.seguraturbo.app.util.HistoricoStore
import com.seguraturbo.app.util.TesteToque
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado da tela de Benchmark. Coleta informações reais do aparelho e roda um
 * teste de CPU de verdade, registrando o resultado no histórico.
 */
class BenchmarkViewModel(app: Application) : AndroidViewModel(app) {

    var testando by mutableStateOf(false)
    var progresso by mutableStateOf(0)
    var resultado by mutableStateOf<BenchmarkResult?>(null)
    var info by mutableStateOf<DeviceInfo.Info?>(null)
    var historico by mutableStateOf<List<HistoricoEntrada>>(emptyList())
    var pontuacoes by mutableStateOf<List<Int>>(emptyList())

    /** Estado do teste de rede. */
    var testandoRede by mutableStateOf(false)
    var rede by mutableStateOf<BenchmarkRede.Resultado?>(null)

    /** true = o diálogo do teste de toque está aberto. */
    var mostrarTesteToque by mutableStateOf(false)

    /** Estado do teste de estresse térmico (throttling). */
    var testandoTermico by mutableStateOf(false)
    var progressoTermico by mutableStateOf(0)
    var resultadoTermico by mutableStateOf<BenchmarkTermico.Resultado?>(null)

    init {
        info = DeviceInfo.coletar(getApplication<Application>())
        carregarHistorico()
        pontuacoes = BenchmarkStore.listar(getApplication<Application>())
    }

    private fun carregarHistorico() {
        historico = HistoricoStore.listar(getApplication<Application>())
    }

    fun iniciar() {
        if (testando) return
        viewModelScope.launch {
            testando = true
            progresso = 0
            resultado = null
            val r = BenchmarkEngine.runBenchmark(getApplication<Application>()) { progresso = it }
            resultado = r
            testando = false
            BenchmarkStore.adicionar(getApplication<Application>(), r.total)
            pontuacoes = BenchmarkStore.listar(getApplication<Application>())
            HistoricoStore.adicionar(
                getApplication<Application>(),
                HistoricoEntrada(
                    tipo = HistoricoEntrada.Tipo.BENCHMARK,
                    data = System.currentTimeMillis(),
                    titulo = "${r.total} pontos",
                    detalhe = "CPU ${r.cpu} · GPU ${r.gpu} · MEM ${r.mem} · UX ${r.ux}"
                )
            )
            carregarHistorico()
            info = DeviceInfo.coletar(getApplication<Application>())
        }
    }

    /** Mede latência, download e upload (rede real). */
    fun testarRede() {
        if (testandoRede) return
        viewModelScope.launch {
            testandoRede = true
            rede = null
            val r = BenchmarkRede.executar()
            rede = r
            testandoRede = false
            if (r.temDados) {
                val download = r.downloadMbps?.let {
                    String.format(java.util.Locale.getDefault(), "%.1f", it)
                } ?: "?"
                val upload = r.uploadMbps?.let {
                    String.format(java.util.Locale.getDefault(), "%.1f", it)
                }
                HistoricoStore.adicionar(
                    getApplication<Application>(),
                    HistoricoEntrada(
                        tipo = HistoricoEntrada.Tipo.BENCHMARK,
                        data = System.currentTimeMillis(),
                        titulo = "Rede: $download Mbps",
                        detalhe = buildString {
                            append("Latência ${r.latenciaMs ?: "?"} ms")
                            if (upload != null) append(" · Upload $upload Mbps")
                        }
                    )
                )
                carregarHistorico()
            }
        }
    }

    /** Guarda no histórico o resultado de um teste de toque. */
    fun registrouTesteToque(r: TesteToque.Resultado) {
        HistoricoStore.adicionar(
            getApplication<Application>(),
            HistoricoEntrada(
                tipo = HistoricoEntrada.Tipo.BENCHMARK,
                data = System.currentTimeMillis(),
                titulo = String.format(
                    java.util.Locale.getDefault(), "Toque: %.1f/s", r.toquesPorSegundo
                ),
                detalhe = "${r.toques} toques · multitouch ${r.maxPontos} dedos"
            )
        )
        carregarHistorico()
    }

    /** Roda o teste de estresse térmico (6 janelas de 5s) fora da thread principal. */
    fun testarTermico() {
        if (testandoTermico) return
        viewModelScope.launch {
            testandoTermico = true
            progressoTermico = 0
            resultadoTermico = null
            val r = withContext(Dispatchers.Default) {
                val janelas = mutableListOf<BenchmarkTermico.Janela>()
                val total = 6
                for (i in 0 until total) {
                    val iters = BenchmarkTermico.medirJanelaCpu(5000)
                    val temp = lerTemperaturaBateriaC()
                    janelas += BenchmarkTermico.Janela(iters, temp)
                    progressoTermico = ((i + 1) * 100) / total
                }
                BenchmarkTermico.analisar(janelas)
            }
            resultadoTermico = r
            testandoTermico = false
            HistoricoStore.adicionar(
                getApplication<Application>(),
                HistoricoEntrada(
                    tipo = HistoricoEntrada.Tipo.BENCHMARK,
                    data = System.currentTimeMillis(),
                    titulo = "Térmico: queda ${r.quedaPct}%",
                    detalhe = buildString {
                        append("pico ${r.iteracoesMax} · fim ${r.iteracoesMin}")
                        r.tempMaxC?.let { append(" · máx ${String.format(java.util.Locale.getDefault(), "%.1f", it)}°C") }
                    }
                )
            )
            carregarHistorico()
        }
    }

    /** Lê a temperatura da bateria (°C) pelo broadcast sticky; null se indisponível. */
    private fun lerTemperaturaBateriaC(): Float? {
        return try {
            val ctx = getApplication<Application>()
            val intent = ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
            val decimos = intent?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            if (decimos == null || decimos == Int.MIN_VALUE) null else decimos / 10f
        } catch (_: Exception) {
            null
        }
    }

    fun limparHistorico() {
        HistoricoStore.limpar(getApplication<Application>())
        BenchmarkStore.limpar(getApplication<Application>())
        pontuacoes = emptyList()
        carregarHistorico()
    }
}
