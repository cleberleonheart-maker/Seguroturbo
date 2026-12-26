package com.seguraturbo.app.ui.benchmark

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seguraturbo.app.R
import com.seguraturbo.app.model.BenchmarkResult
import com.seguraturbo.app.ui.components.BarraProgressoNeon
import com.seguraturbo.app.util.BenchmarkTermico
import com.seguraturbo.app.ui.components.BotaoNeon
import com.seguraturbo.app.ui.components.CartaoFuturista
import com.seguraturbo.app.ui.components.GraficoLinha
import com.seguraturbo.app.ui.components.HistoricoSecao
import com.seguraturbo.app.ui.components.LinhaInfo
import com.seguraturbo.app.ui.components.TituloSecao
import com.seguraturbo.app.ui.components.TesteToqueDialog
import com.seguraturbo.app.ui.components.TesteBateriaDialog
import com.seguraturbo.app.ui.theme.Cores
import com.seguraturbo.app.util.DeviceInfo
import com.seguraturbo.app.util.AtalhoAcao
import com.seguraturbo.app.util.AtalhoPendente
import com.seguraturbo.app.util.Comparacao
import com.seguraturbo.app.util.ReferenciaClasse
import com.seguraturbo.app.util.RelatorioImagem
import com.seguraturbo.app.util.RelatorioPdf
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun BenchmarkScreen(vm: BenchmarkViewModel = viewModel()) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    // Atalho "Testar rede" do ícone: dispara a medição ao abrir a tela.
    LaunchedEffect(Unit) {
        if (AtalhoPendente.consumir() == AtalhoAcao.TESTAR_REDE) vm.testarRede()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { CartaoDispositivo(vm.info) }

        item {
            BotaoNeon(
                texto = stringResource(if (vm.testando) R.string.bm_testing else R.string.bm_start),
                onClick = { vm.iniciar() },
                habilitado = !vm.testando,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (vm.testando) {
            item {
                CartaoFuturista {
                    Text(
                        stringResource(R.string.bm_testing_progress, vm.progresso),
                        color = Cores.Ciano,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    BarraProgressoNeon(progresso = vm.progresso / 100f)
                }
            }
        }

        vm.resultado?.let { r ->
            item {
                CartaoFuturista {
                    Text(
                        stringResource(R.string.bm_total_score),
                        color = Cores.TextoCinza,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    val animado by animateIntAsState(
                        targetValue = r.total,
                        animationSpec = tween(1200),
                        label = "pontuacao"
                    )
                    Text(
                        String.format(Locale.getDefault(), "%,d", animado),
                        color = Cores.Ciano,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            item {
                CartaoFuturista {
                    TituloSecao(stringResource(R.string.bm_results))
                    Spacer(Modifier.height(14.dp))
                    MetricaLinha(stringResource(R.string.bm_cpu), r.cpu, 250_000f, Cores.Ciano)
                    Spacer(Modifier.height(12.dp))
                    MetricaLinha(stringResource(R.string.bm_gpu), r.gpu, 300_000f, Cores.Roxo)
                    Spacer(Modifier.height(12.dp))
                    MetricaLinha(stringResource(R.string.bm_mem), r.mem, 220_000f, Cores.Verde)
                    Spacer(Modifier.height(12.dp))
                    MetricaLinha(stringResource(R.string.bm_ux), r.ux, 160_000f, Cores.Amarelo)
                }
            }
            item {
                CartaoFuturista {
                    TituloSecao(stringResource(R.string.bm_hw_title))
                    Spacer(Modifier.height(10.dp))
                    if (r.gpuFps > 0) {
                        LinhaInfo(
                            stringResource(R.string.bm_gpu_fps),
                            stringResource(R.string.bm_gpu_fps_value, r.gpuFps)
                        )
                    }
                    if (r.armazenamentoMbs > 0.0) {
                        LinhaInfo(
                            stringResource(R.string.bm_storage_speed),
                            stringResource(R.string.bm_storage_speed_value, r.armazenamentoMbs)
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BotaoNeon(
                        texto = stringResource(R.string.share_image),
                        onClick = { scope.launch { compartilhar(contexto, r, vm.info, pdf = false) } },
                        cor = Cores.Verde,
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    BotaoNeon(
                        texto = stringResource(R.string.share_pdf),
                        onClick = { scope.launch { compartilhar(contexto, r, vm.info, pdf = true) } },
                        cor = Cores.Ciano,
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
            }
        }

        item { CartaoRede(vm) }

        item { CartaoToque(vm) }

        item { CartaoTermico(vm) }

        item { CartaoBateriaTeste(vm) }

        if (vm.pontuacoes.isNotEmpty()) {
            val comparacao = Comparacao.resumo(vm.pontuacoes, vm.resultado?.total)
            item {
                CartaoFuturista {
                    TituloSecao(stringResource(R.string.bm_compare_title))
                    Spacer(Modifier.height(10.dp))
                    comparacao.media?.let {
                        LinhaInfo(
                            stringResource(R.string.bm_compare_avg),
                            stringResource(R.string.bm_compare_points, it)
                        )
                    }
                    comparacao.melhor?.let {
                        LinhaInfo(
                            stringResource(R.string.bm_compare_best),
                            stringResource(R.string.bm_compare_points, it)
                        )
                    }
                    comparacao.posicao?.let {
                        LinhaInfo(
                            stringResource(R.string.bm_compare_rank),
                            stringResource(
                                R.string.bm_compare_rank_value,
                                it,
                                comparacao.total
                            )
                        )
                    }
                }
            }
        }
        vm.resultado?.let { res ->
            item {
                CartaoFuturista {
                    TituloSecao("Médias por classe de aparelho")
                    Spacer(Modifier.height(8.dp))
                    Text(ReferenciaClasse.resumo(res.total), color = Cores.TextoClaro, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(ReferenciaClasse.sugestao(res.total), color = Cores.TextoCinza, fontSize = 12.sp)
                }
            }
        }

        if (vm.pontuacoes.size >= 2) {
            item {
                CartaoFuturista {
                    TituloSecao(stringResource(R.string.bm_history_chart))
                    Spacer(Modifier.height(12.dp))
                    GraficoLinha(valores = vm.pontuacoes, cor = Cores.Ciano)
                    Spacer(Modifier.height(14.dp))
                    BotaoNeon(
                        texto = stringResource(R.string.bm_share_chart),
                        onClick = { scope.launch { compartilharGrafico(contexto, vm.pontuacoes) } },
                        cor = Cores.Ciano,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            CartaoFuturista {
                HistoricoSecao(vm.historico, onLimpar = { vm.limparHistorico() })
            }
        }
    }

    if (vm.mostrarTesteToque) {
        TesteToqueDialog(
            onFechar = { vm.mostrarTesteToque = false },
            onConcluido = { vm.registrouTesteToque(it) }
        )
    }
}

@Composable
private fun CartaoToque(vm: BenchmarkViewModel) {
    CartaoFuturista {
        TituloSecao(stringResource(R.string.toque_titulo))
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.toque_desc),
            color = Cores.TextoCinza,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(12.dp))
        BotaoNeon(
            texto = stringResource(R.string.toque_abrir),
            onClick = { vm.mostrarTesteToque = true },
            cor = Cores.Verde,
            modifier = Modifier.fillMaxWidth().height(44.dp)
        )
    }
}

@Composable
private fun CartaoTermico(vm: BenchmarkViewModel) {
    val r = vm.resultadoTermico
    CartaoFuturista {
        TituloSecao(stringResource(R.string.termico_titulo))
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.termico_desc),
            color = Cores.TextoCinza,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(12.dp))
        BotaoNeon(
            texto = stringResource(
                if (vm.testandoTermico) R.string.termico_btn_testando else R.string.termico_btn
            ),
            onClick = { vm.testarTermico() },
            habilitado = !vm.testandoTermico,
            cor = Cores.Amarelo,
            modifier = Modifier.fillMaxWidth().height(44.dp)
        )
        if (vm.testandoTermico) {
            Spacer(Modifier.height(10.dp))
            BarraProgressoNeon(progresso = vm.progressoTermico / 100f, cor = Cores.Amarelo)
            Spacer(Modifier.height(4.dp))
            Text("${vm.progressoTermico}%", color = Cores.TextoCinza, fontSize = 11.sp)
        }
        r?.let { res ->
            Spacer(Modifier.height(12.dp))
            val nivel = when (BenchmarkTermico.classificarQueda(res.quedaPct)) {
                BenchmarkTermico.Nivel.ESTAVEL -> stringResource(R.string.termico_nivel_estavel)
                BenchmarkTermico.Nivel.LEVE -> stringResource(R.string.termico_nivel_leve)
                BenchmarkTermico.Nivel.MODERADO -> stringResource(R.string.termico_nivel_moderado)
                BenchmarkTermico.Nivel.FORTE -> stringResource(R.string.termico_nivel_forte)
            }
            LinhaInfo(stringResource(R.string.termico_queda), "${res.quedaPct}% ($nivel)")
            LinhaInfo(stringResource(R.string.termico_pico), res.iteracoesMax.toString())
            LinhaInfo(stringResource(R.string.termico_fim), res.iteracoesMin.toString())
            res.tempInicioC?.let {
                LinhaInfo(stringResource(R.string.termico_temp_inicio), String.format(java.util.Locale.getDefault(), "%.1f°C", it))
            }
            res.tempMaxC?.let {
                LinhaInfo(stringResource(R.string.termico_temp_max), String.format(java.util.Locale.getDefault(), "%.1f°C", it))
            }
            res.tempFimC?.let {
                LinhaInfo(stringResource(R.string.termico_temp_fim), String.format(java.util.Locale.getDefault(), "%.1f°C", it))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.termico_aviso),
            color = Cores.TextoCinza,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun CartaoRede(vm: BenchmarkViewModel) {
    val resultado = vm.rede
    CartaoFuturista {
        TituloSecao(stringResource(R.string.rede_titulo))
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.rede_desc),
            color = Cores.TextoCinza,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(12.dp))
        BotaoNeon(
            texto = stringResource(
                if (vm.testandoRede) R.string.rede_btn_testando else R.string.rede_btn
            ),
            onClick = { vm.testarRede() },
            habilitado = !vm.testandoRede,
            cor = Cores.Roxo,
            modifier = Modifier.fillMaxWidth().height(44.dp)
        )
        if (!vm.testandoRede) {
            resultado?.let { r ->
                Spacer(Modifier.height(12.dp))
                r.latenciaMs?.let {
                    LinhaInfo(
                        stringResource(R.string.rede_latencia),
                        stringResource(R.string.rede_latencia_valor, it)
                    )
                }
                r.downloadMbps?.let {
                    LinhaInfo(
                        stringResource(R.string.rede_download),
                        stringResource(R.string.rede_download_valor, it)
                    )
                }
                r.uploadMbps?.let {
                    LinhaInfo(
                        stringResource(R.string.rede_upload),
                        stringResource(R.string.rede_upload_valor, it)
                    )
                }
                if (!r.temDados) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.rede_falhou),
                        color = Cores.Amarelo,
                        fontSize = 12.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.rede_aviso),
            color = Cores.TextoCinza,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun CartaoDispositivo(info: DeviceInfo.Info?) {    CartaoFuturista {
        TituloSecao(stringResource(R.string.bm_device_info))
        Spacer(Modifier.height(10.dp))
        if (info == null) {
            Text(stringResource(R.string.bm_loading), color = Cores.TextoCinza, fontSize = 13.sp)
        } else {
            LinhaInfo(stringResource(R.string.bm_model), "${info.fabricante} ${info.modelo}")
            LinhaInfo(stringResource(R.string.bm_chipset), info.chipset)
            LinhaInfo(stringResource(R.string.bm_cores), info.nucleos.toString())
            LinhaInfo(
                stringResource(R.string.bm_ram),
                stringResource(R.string.bm_ram_value, info.ramTotalMb, info.ramLivreMb)
            )
            LinhaInfo(
                stringResource(R.string.bm_storage),
                stringResource(
                    R.string.bm_storage_value,
                    info.armazenamentoLivreGb,
                    info.armazenamentoTotalGb
                )
            )
            LinhaInfo(stringResource(R.string.bm_system), info.versaoAndroid)
        }
    }
}

/** Monta o relatório (imagem ou PDF) do resultado e abre o compartilhamento. */
private suspend fun compartilhar(ctx: Context, r: BenchmarkResult, info: DeviceInfo.Info?, pdf: Boolean) {
    val linhas = buildList {
        info?.let { add(ctx.getString(R.string.rep_aparelho) to "${it.fabricante} ${it.modelo}") }
        info?.let { add(ctx.getString(R.string.rep_chipset) to it.chipset) }
        add(ctx.getString(R.string.rep_total) to "${r.total}")
        add("CPU" to "${r.cpu}")
        add("GPU" to "${r.gpu}")
        add("MEM (RAM)" to "${r.mem}")
        add("UX" to "${r.ux}")
        if (r.gpuFps > 0) add("GPU (OpenGL)" to "${r.gpuFps} FPS")
        if (r.armazenamentoMbs > 0.0) {
            add(
                ctx.getString(R.string.rep_armazenamento)
                    to String.format(Locale.getDefault(), "%.0f MB/s", r.armazenamentoMbs)
            )
        }
    }
    val titulo = ctx.getString(R.string.rep_bm_title)
    val subtitulo = ctx.getString(R.string.rep_bm_subtitle)
    val rotulo = ctx.getString(R.string.bm_share)
    val uri = if (pdf) {
        RelatorioPdf.gerar(ctx, titulo, subtitulo, null, linhas)
    } else {
        RelatorioImagem.gerar(ctx, titulo, subtitulo, null, linhas)
    }
    if (uri == null) {
        Toast.makeText(ctx, R.string.relatorio_erro, Toast.LENGTH_SHORT).show()
        return
    }
    val ok = if (pdf) {
        RelatorioPdf.compartilhar(ctx, uri, rotulo)
    } else {
        RelatorioImagem.compartilhar(ctx, uri, rotulo)
    }
    if (!ok) Toast.makeText(ctx, R.string.relatorio_erro, Toast.LENGTH_SHORT).show()
}

@Composable
private fun CartaoBateriaTeste(vm: BenchmarkViewModel) {
    val contexto = LocalContext.current
    var mostrar by remember { mutableStateOf(false) }
    CartaoFuturista {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Teste de consumo de bateria", color = Cores.TextoClaro, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Mede a drenagem em 10 minutos", color = Cores.TextoCinza, fontSize = 12.sp)
            }
            BotaoNeon(texto = "Testar", onClick = { mostrar = true }, modifier = Modifier.height(40.dp))
        }
    }
    if (mostrar) {
        TesteBateriaDialog { mostrar = false }
    }
}

/** Gera a imagem do gráfico de evolução das pontuações e abre o compartilhamento. */
private suspend fun compartilharGrafico(ctx: Context, pontuacoes: List<Int>) {
    val uri = RelatorioImagem.gerarGrafico(
        ctx,
        ctx.getString(R.string.rep_bm_title),
        ctx.getString(R.string.bm_history_chart),
        pontuacoes
    )
    if (uri == null) {
        Toast.makeText(ctx, R.string.relatorio_erro, Toast.LENGTH_SHORT).show()
        return
    }
    if (!RelatorioImagem.compartilhar(ctx, uri, ctx.getString(R.string.bm_share_chart))) {
        Toast.makeText(ctx, R.string.relatorio_erro, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun MetricaLinha(rotulo: String, valor: Int, maximo: Float, cor: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(rotulo, color = Cores.TextoCinza, fontSize = 13.sp)
            Text(
                String.format(Locale.getDefault(), "%,d", valor),
                color = cor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End
            )
        }
        Spacer(Modifier.height(6.dp))
        BarraProgressoNeon(progresso = valor / maximo, cor = cor)
    }
}
