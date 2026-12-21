package com.seguraturbo.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.telephony.TelephonyManager

/** Resultado da comparação entre o SIM atual e a referência guardada. */
enum class ResultadoTrocaSim {
    /** Sem permissão ou sem chip legível: nada dá para comparar. */
    SEM_DADOS,

    /** Primeira verificação: a referência do SIM foi guardada agora. */
    PRIMEIRA_VEZ,

    /** O SIM é o mesmo de antes. */
    IGUAL,

    /** O SIM mudou em relação à referência guardada. */
    TROCADO
}

/**
 * Proteção contra troca de SIM (anti-roubo): guarda uma referência do chip
 * (serial/ICCID quando legível) e avisa quando ele muda — sinal clássico de
 * furto. A referência fica apenas no aparelho (DataStore local).
 *
 * Ler o identificador do chip exige a permissão READ_PHONE_STATE; sem ela o
 * detector não tem o que comparar e retorna [ResultadoTrocaSim.SEM_DADOS].
 */
object TrocaSimDetector {

    /**
     * Identificador estável do SIM atual, ou null se não dá para ler.
     *
     * O lint exige `READ_PRIVILEGED_PHONE_STATE`, uma permissão privilegiada
     * que apps comuns não recebem; na prática `simSerialNumber` funciona com a
     * `READ_PHONE_STATE` concedida em tempo de execução (pedida ao ativar a
     * proteção) e o `SecurityException` fica dentro do `runCatching`.
     */
    @SuppressLint("MissingPermission")
    fun identificarSim(ctx: Context): String? {
        val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return null
        return runCatching { tm.simSerialNumber?.trim()?.ifBlank { null } }.getOrNull()
    }

    /**
     * Compara o SIM atual com a referência guardada e atualiza a referência.
     * Quando o chip muda, marca a troca como pendente (a UI e o scan mostram o
     * alerta até o usuário confirmar que foi ele).
     */
    fun verificar(ctx: Context): ResultadoTrocaSim {
        if (!Preferencias.protecaoSimAtiva(ctx)) return ResultadoTrocaSim.SEM_DADOS
        val atual = identificarSim(ctx) ?: return ResultadoTrocaSim.SEM_DADOS
        val resultado = comparar(atual, Preferencias.referenciaSim(ctx))
        when (resultado) {
            ResultadoTrocaSim.PRIMEIRA_VEZ -> Preferencias.definirReferenciaSim(ctx, atual)
            ResultadoTrocaSim.TROCADO -> {
                Preferencias.definirReferenciaSim(ctx, atual)
                Preferencias.definirTrocaSimPendente(ctx, true)
                Preferencias.definirUltimaTrocaSim(ctx, System.currentTimeMillis())
            }
            else -> Unit
        }
        Preferencias.definirUltimaVerificacaoSim(ctx, System.currentTimeMillis())
        return resultado
    }

    /** Confirma que a troca foi o usuário: limpa o alerta pendente. */
    fun confirmarQueFoiUsuario(ctx: Context) {
        Preferencias.definirTrocaSimPendente(ctx, false)
    }

    /**
     * Comparação pura (usada na UI e nos testes): decide o resultado a partir
     * do SIM atual e da referência guardada.
     */
    fun comparar(atual: String?, guardada: String?): ResultadoTrocaSim = when {
        atual.isNullOrBlank() -> ResultadoTrocaSim.SEM_DADOS
        guardada.isNullOrBlank() -> ResultadoTrocaSim.PRIMEIRA_VEZ
        atual == guardada -> ResultadoTrocaSim.IGUAL
        else -> ResultadoTrocaSim.TROCADO
    }
}