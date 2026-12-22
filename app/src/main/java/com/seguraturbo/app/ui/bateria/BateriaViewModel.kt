package com.seguraturbo.app.ui.bateria

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seguraturbo.app.util.EstadoBateria
import com.seguraturbo.app.util.HistoricoTemperatura
import com.seguraturbo.app.util.LimiteCarga
import com.seguraturbo.app.util.Notificacoes
import com.seguraturbo.app.util.Preferencias
import com.seguraturbo.app.util.SaudeBateria
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado da tela de Bateria: snapshot do sistema + histórico de temperatura.
 * A leitura roda fora da main thread e sobrevive a rotações.
 */
class BateriaViewModel(app: Application) : AndroidViewModel(app) {

    var estado by mutableStateOf<EstadoBateria?>(null)
    var historico by mutableStateOf(HistoricoTemperatura.VAZIO)
    var carregando by mutableStateOf(false)

    /** Limite de carga escolhido (0 = desligado). */
    var limiteCarga by mutableStateOf(0)

    init {
        limiteCarga = Preferencias.limiteCarga(getApplication())
        atualizar()
    }

    /**
     * Guarda o limite escolhido e, se a bateria já estiver carregando acima
     * dele, avisa na hora — o broadcast sticky só chega com a próxima mudança
     * de carga, então sem isso o usuário esperaria sem motivo.
     */
    fun definirLimiteCarga(valor: Int) {
        limiteCarga = valor
        Preferencias.definirLimiteCarga(getApplication(), valor)
        if (valor <= 0) return
        viewModelScope.launch {
            val estado = withContext(Dispatchers.IO) { SaudeBateria.coletar(getApplication()) }
            if (estado != null && estado.nivel >= 0) {
                val acao = LimiteCarga.decidir(valor, estado.carregando, estado.nivel, false)
                if (acao == LimiteCarga.Acao.AVISAR) {
                    Preferencias.definirCargaAvisada(getApplication(), true)
                    Notificacoes.mostrarLimiteCarga(getApplication(), estado.nivel)
                }
            }
        }
    }

    fun atualizar() {
        if (carregando) return
        viewModelScope.launch {
            carregando = true
            try {
                val lido = withContext(Dispatchers.IO) { SaudeBateria.coletar(getApplication()) }
                estado = lido
                historico = withContext(Dispatchers.IO) {
                    SaudeBateria.registrarTemperatura(getApplication(), lido)
                }
            } finally {
                carregando = false
            }
        }
    }
}