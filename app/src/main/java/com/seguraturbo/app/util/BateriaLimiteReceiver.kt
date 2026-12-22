package com.seguraturbo.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.BatteryManager

/**
 * Observa o broadcast "sticky" [Intent.ACTION_BATTERY_CHANGED] e avisa quando
 * a carga atinge o limite escolhido pelo usuário (ex.: 80%), uma vez por ciclo
 * de carga. O registro é feito em `SeguroTurboApp.onCreate` (e vale enquanto o
 * processo viver — inclusive quando o sistema o inicia em segundo plano, como
 * após o boot); se o processo for morto, a avaliação volta no próximo
 * lançamento do app. A decisão fica em [LimiteCarga] (pura e testável).
 */
class BateriaLimiteReceiver : BroadcastReceiver() {

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BATTERY_CHANGED) return
        val nivel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val escala = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (nivel < 0 || escala <= 0) return
        val pct = nivel * 100 / escala
        val status = intent.getIntExtra(
            BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN
        )
        val carregando = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val acao = LimiteCarga.decidir(
            limite = Preferencias.limiteCarga(ctx),
            carregando = carregando,
            nivel = pct,
            jaAvisado = Preferencias.cargaAvisada(ctx)
        )
        when (acao) {
            LimiteCarga.Acao.AVISAR -> {
                Preferencias.definirCargaAvisada(ctx, true)
                Notificacoes.mostrarLimiteCarga(ctx, pct)
            }
            LimiteCarga.Acao.RESETAR -> Preferencias.definirCargaAvisada(ctx, false)
            LimiteCarga.Acao.NENHUMA -> Unit
        }
    }
}