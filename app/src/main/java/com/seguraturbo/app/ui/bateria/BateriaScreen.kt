package com.seguraturbo.app.ui.bateria

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seguraturbo.app.R
import com.seguraturbo.app.ui.components.BarraProgressoNeon
import com.seguraturbo.app.ui.components.BotaoNeon
import com.seguraturbo.app.ui.components.CartaoFuturista
import com.seguraturbo.app.ui.components.LinhaInfo
import com.seguraturbo.app.ui.components.SeloStatus
import com.seguraturbo.app.ui.components.TituloSecao
import com.seguraturbo.app.ui.theme.Cores
import com.seguraturbo.app.util.EstadoBateria
import com.seguraturbo.app.util.EstadoSaudeBateria
import com.seguraturbo.app.util.Formato
import com.seguraturbo.app.util.HistoricoTemperatura
import com.seguraturbo.app.util.SaudeBateria
import android.os.BatteryManager

/**
 * Tela de Saúde da bateria: estado atual, saúde reportada pelo sistema,
 * histórico de picos de temperatura e dicas de conservação. Tudo lido das
 * APIs públicas do Android — nada sai do aparelho.
 */
@Composable
fun BateriaScreen(vm: BateriaViewModel = viewModel()) {

    // Ao voltar para a tela, releitura do estado (carregou? esquentou?).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) vm.atualizar()
        }
        lifecycleOwner.lifecycle.addObserver(observador)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observador) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { CartaoEstado(vm) }

        vm.estado?.let { estado ->
            item { CartaoSaude(estado) }
        }

        item { CartaoTemperatura(vm.historico) }

        item { CartaoLimiteCarga(vm) }

        item {
            BotaoNeon(
                texto = stringResource(R.string.bat_atualizar),
                onClick = { vm.atualizar() },
                habilitado = !vm.carregando,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item { CartaoDicas() }
    }
}

@Composable
private fun CartaoEstado(vm: BateriaViewModel) {
    val estado = vm.estado
    CartaoFuturista {
        TituloSecao(stringResource(R.string.bat_estado_titulo))
        Spacer(Modifier.height(12.dp))
        if (estado == null) {
            Text(
                stringResource(R.string.bat_indisponivel),
                color = Cores.TextoCinza,
                fontSize = 14.sp
            )
            return@CartaoFuturista
        }
        val rotuloStatus: Int = when {
            estado.nivel < 0 -> R.string.bat_indisponivel
            estado.status == BatteryManager.BATTERY_STATUS_FULL -> R.string.bat_cheio
            estado.carregando -> R.string.bat_carregando
            estado.status == BatteryManager.BATTERY_STATUS_DISCHARGING ->
                R.string.bat_descarregando
            else -> R.string.bat_status_desconhecido
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (estado.carregando) "🔌" else "🔋", fontSize = 30.sp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(rotuloStatus),
                    color = Cores.TextoClaro,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (estado.nivel >= 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.bat_nivel_valor, estado.nivel),
                        color = Cores.Ciano,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    BarraProgressoNeon(
                        progresso = estado.nivel / 100f,
                        cor = if (estado.nivel <= 20) Cores.Amarelo else Cores.Verde
                    )
                    val estimativa = SaudeBateria.estimarTempoMinutos(
                        estado.cargaMicroAh,
                        estado.correnteMediaMicroA
                    )
                    val rotuloTempo = when {
                        estado.status == BatteryManager.BATTERY_STATUS_FULL -> null
                        estado.carregando -> R.string.bat_tempo_para_carregar
                        else -> R.string.bat_tempo_restante
                    }
                    if (estimativa != null && rotuloTempo != null) {
                        Spacer(Modifier.height(8.dp))
                        LinhaInfo(
                            stringResource(rotuloTempo),
                            Formato.tempoMinutos(estimativa)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.bat_tempo_desc),
                            color = Cores.TextoCinza,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaoSaude(estado: EstadoBateria) {
    val classificacao = SaudeBateria.classificar(estado.saude, estado.temperaturaC)
    val cor = when (classificacao) {
        EstadoSaudeBateria.OTIMA -> Cores.Verde
        EstadoSaudeBateria.ATENCAO -> Cores.Amarelo
        EstadoSaudeBateria.CRITICA -> Cores.Vermelho
        EstadoSaudeBateria.DESCONHECIDA -> Cores.TextoCinza
    }
    CartaoFuturista {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TituloSecao(stringResource(R.string.bat_saude_titulo))
            SeloStatus(stringResource(rotuloClassificacao(classificacao)), cor)
        }
        Spacer(Modifier.height(8.dp))
        LinhaInfo(
            stringResource(R.string.bat_saude),
            stringResource(rotuloSaude(estado.saude))
        )
        LinhaInfo(
            stringResource(R.string.bat_temperatura),
            estado.temperaturaC?.let { stringResource(R.string.bat_temperatura_valor, it) }
                ?: stringResource(R.string.bat_indisponivel_valor)
        )
        LinhaInfo(
            stringResource(R.string.bat_tecnologia),
            estado.tecnologia ?: stringResource(R.string.bat_indisponivel_valor)
        )
        LinhaInfo(
            stringResource(R.string.bat_carga),
            if (estado.cargaMicroAh > 0) {
                stringResource(R.string.bat_carga_valor, estado.cargaMicroAh / 1000)
            } else {
                stringResource(R.string.bat_indisponivel_valor)
            }
        )
        LinhaInfo(
            stringResource(R.string.bat_tensao),
            if (estado.tensaoMv > 0) {
                stringResource(R.string.bat_tensao_valor, estado.tensaoMv / 1000f)
            } else {
                stringResource(R.string.bat_indisponivel_valor)
            }
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.bat_aviso),
            color = Cores.TextoCinza,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun CartaoTemperatura(historico: HistoricoTemperatura) {
    CartaoFuturista {
        TituloSecao(stringResource(R.string.bat_hist_titulo))
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.bat_hist_desc),
            color = Cores.TextoCinza,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))
        if (historico.amostras == 0 || historico.max == null) {
            Text(
                stringResource(R.string.bat_hist_sem_dados),
                color = Cores.TextoCinza,
                fontSize = 13.sp
            )
        } else {
            LinhaInfo(
                stringResource(R.string.bat_hist_max_rotulo),
                stringResource(R.string.bat_hist_max, historico.max)
            )
            LinhaInfo(
                stringResource(R.string.bat_hist_min_rotulo),
                stringResource(R.string.bat_hist_min, historico.min ?: 0f)
            )
            LinhaInfo(
                stringResource(R.string.bat_hist_amostras_rotulo),
                stringResource(R.string.bat_hist_amostras, historico.amostras)
            )
            if ((historico.max ?: 0f) >= SaudeBateria.TEMP_CRITICA) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.bat_hist_quente),
                    color = Cores.Vermelho,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else if ((historico.max ?: 0f) >= SaudeBateria.TEMP_ATENCAO) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.bat_hist_morno),
                    color = Cores.Amarelo,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun CartaoLimiteCarga(vm: BateriaViewModel) {
    CartaoFuturista {
        TituloSecao(stringResource(R.string.bat_limite_titulo))
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.bat_limite_desc),
            color = Cores.TextoCinza,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // 0 = desligado; 80/90 são valores fixos (não dependem de idioma).
            val opcoes = listOf(
                Triple(0, R.string.bat_limite_off, null),
                Triple(80, null, "80%"),
                Triple(90, null, "90%")
            )
            opcoes.forEach { (valor, rotuloRes, rotuloDireto) ->
                val selecionado = vm.limiteCarga == valor
                val cor = if (selecionado) Cores.Ciano else Cores.TextoCinza
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cor.copy(alpha = if (selecionado) 0.16f else 0.05f))
                        .border(
                            width = 1.dp,
                            color = cor.copy(alpha = if (selecionado) 0.9f else 0.3f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { vm.definirLimiteCarga(valor) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        rotuloRes?.let { stringResource(it) } ?: rotuloDireto.orEmpty(),
                        color = cor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CartaoDicas() {
    CartaoFuturista {
        TituloSecao(stringResource(R.string.bat_dicas_titulo))
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.bat_dicas),
            color = Cores.TextoCinza,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun rotuloClassificacao(classificacao: EstadoSaudeBateria): Int = when (classificacao) {
    EstadoSaudeBateria.OTIMA -> R.string.bat_class_otima
    EstadoSaudeBateria.ATENCAO -> R.string.bat_class_atencao
    EstadoSaudeBateria.CRITICA -> R.string.bat_class_critica
    EstadoSaudeBateria.DESCONHECIDA -> R.string.bat_class_desconhecida
}

@Composable
private fun rotuloSaude(saude: Int): Int = when (saude) {
    BatteryManager.BATTERY_HEALTH_GOOD -> R.string.bat_saude_boa
    BatteryManager.BATTERY_HEALTH_OVERHEAT -> R.string.bat_saude_superaquecimento
    BatteryManager.BATTERY_HEALTH_DEAD -> R.string.bat_saude_morta
    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> R.string.bat_saude_sobretensao
    BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> R.string.bat_saude_falha
    BatteryManager.BATTERY_HEALTH_COLD -> R.string.bat_saude_fria
    else -> R.string.bat_saude_desconhecida
}