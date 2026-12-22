package com.seguraturbo.app

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.seguraturbo.app.util.BateriaLimiteReceiver

/**
 * Inicialização do processo: registra o observador do broadcast de bateria
 * (sticky) já na criação, para o alerta de limite de carga funcionar enquanto
 * o processo estiver vivo — inclusive quando o sistema o inicia em segundo
 * plano (boot, workers). ACTION_BATTERY_CHANGED é uma broadcast protegida do
 * sistema; o receiver não precisa ser exportado.
 */
class SeguroTurboApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val filtro = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ContextCompat.registerReceiver(
            this,
            BateriaLimiteReceiver(),
            filtro,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}