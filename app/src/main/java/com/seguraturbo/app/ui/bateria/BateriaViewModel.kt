package com.seguraturbo.app.ui.bateria

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seguraturbo.app.util.EstadoBateria
import com.seguraturbo.app.util.HistoricoTemperatura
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

    init {
        atualizar()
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