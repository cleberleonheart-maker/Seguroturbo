package com.seguraturbo.app.util

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo

/**
 * Monitor de apps novos: guarda um retrato dos apps visíveis a cada scan e
 * compara com o retrato anterior, avisando quando algo foi instalado entre uma
 * varredura e outra (evolução do detector de stalkerware para monitoramento
 * contínuo). Tudo local: só nomes de pacote, sem rede e sem permissão extra.
 */
object MonitorAppsNovos {

    /** Resultado da comparação entre dois retratos de apps. */
    data class Diferenca(
        val novos: Set<String>,
        val removidos: Set<String>
    )

    /**
     * Pacotes visíveis não pertencentes ao sistema (mesma regra do Android 11+:
     * só enxergamos apps com atividade de launcher). Ignora o próprio
     * SeguroTurbo, que é distribuído fora da loja.
     */
    fun pacotesVisiveis(ctx: Context): Set<String> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolvidos = pm.queryIntentActivities(intent, 0)
        return resolvidos.asSequence()
            .mapNotNull { it.activityInfo?.applicationInfo }
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .map { it.packageName }
            .filter { it != ctx.packageName }
            .toSet()
    }

    /** Comparação pura entre o retrato anterior e o atual. */
    fun diferenca(anterior: Set<String>, atual: Set<String>): Diferenca =
        Diferenca(novos = atual - anterior, removidos = anterior - atual)
}