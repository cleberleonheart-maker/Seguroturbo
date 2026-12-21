package com.seguraturbo.app.util

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Estado em que o sistema deixa um app usar uma permissão sensível, segundo o
 * AppOps (a camada real de controle por baixo das permissões).
 */
enum class EstadoAppOps(val peso: Int) {
    /** O sistema bloqueia ativamente o uso (ex.: o usuário revoke o acesso). */
    BLOQUEADO(4),

    /** O sistema permite o uso explicitamente (ex.: "permitir o tempo todo"). */
    LIBERADO(3),

    /** Segue a concessão da permissão: concedida = pode usar. */
    PADRAO_CONCEDIDA(2),

    /** O uso é ignorado pelo sistema (ex.: apps em segundo plano). */
    IGNORADO(1),

    /** Segue a concessão da permissão, mas ela não está concedida. */
    PADRAO_NEGADA(0)
}

/** Um app e o estado do seu uso de uma permissão sensível (via AppOps). */
data class UsoPermissaoApp(
    val grupo: GrupoPermissao,
    val pacote: String,
    val nome: String,
    val estado: EstadoAppOps
)

/** Contagem de apps por estado, por grupo de permissão (resumo do diálogo). */
data class ResumoUsoAppOps(
    val grupo: GrupoPermissao,
    val liberados: Int,
    val bloqueados: Int,
    val outros: Int
)

/**
 * Auditoria de uso via AppOpsManager: mostra o que o sistema permite **agora**
 * em relação a câmera, microfone, localização, SMS, contatos etc. Complementa a
 * [AuditoriaPermissoes] (que olha só a concessão): aqui aparece também o que o
 * sistema bloqueia ou ignora na hora do uso.
 *
 * Como no Android 11+ só enxergamos os apps visíveis, a lista cobre os apps
 * instalados pelo usuário. Nada é enviado para fora do aparelho.
 */
object AuditoriaUsoAppOps {

    /**
     * Operações AppOps auditadas por grupo — as constantes públicas
     * `AppOpsManager.OPSTR_*` (nomes de operação do sistema).
     */
    private val OPS_POR_GRUPO: List<Pair<GrupoPermissao, List<String>>> = listOf(
        GrupoPermissao.CAMERA to listOf(AppOpsManager.OPSTR_CAMERA),
        GrupoPermissao.MICROFONE to listOf(AppOpsManager.OPSTR_RECORD_AUDIO),
        GrupoPermissao.LOCALIZACAO to listOf(
            AppOpsManager.OPSTR_FINE_LOCATION,
            AppOpsManager.OPSTR_COARSE_LOCATION
        ),
        GrupoPermissao.SMS to listOf(AppOpsManager.OPSTR_READ_SMS),
        GrupoPermissao.CONTATOS to listOf(AppOpsManager.OPSTR_READ_CONTACTS),
        GrupoPermissao.CHAMADAS to listOf(AppOpsManager.OPSTR_READ_CALL_LOG),
        GrupoPermissao.TELEFONE to listOf(AppOpsManager.OPSTR_READ_PHONE_STATE)
    )

    suspend fun listar(ctx: Context): List<UsoPermissaoApp> = withContext(Dispatchers.IO) {
        val appOps = ctx.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return@withContext emptyList()
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolvidos = try {
            pm.queryIntentActivities(intent, 0)
        } catch (e: Exception) {
            return@withContext emptyList()
        }
        val apps = resolvidos.asSequence()
            .mapNotNull { it.activityInfo?.applicationInfo }
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .distinctBy { it.packageName }
            .filter { it.packageName != ctx.packageName }
            .toList()

        val resultado = mutableListOf<UsoPermissaoApp>()
        for (app in apps) {
            for ((grupo, _) in OPS_POR_GRUPO) {
                val estado = estadoDoGrupo(appOps, pm, app, grupo) ?: continue
                resultado += UsoPermissaoApp(
                    grupo = grupo,
                    pacote = app.packageName,
                    nome = rotulo(pm, app),
                    estado = estado
                )
            }
        }
        resultado
    }

    /** Pior estado entre as operações do grupo, ou null se nada a mostrar. */
    private fun estadoDoGrupo(
        appOps: AppOpsManager,
        pm: PackageManager,
        app: ApplicationInfo,
        grupo: GrupoPermissao
    ): EstadoAppOps? {
        val ops = OPS_POR_GRUPO.firstOrNull { it.first == grupo }?.second ?: return null
        var pior: EstadoAppOps? = null
        for (op in ops) {
            val mode = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    appOps.unsafeCheckOpNoThrow(op, app.uid, app.packageName)
                } else {
                    @Suppress("DEPRECATION")
                    appOps.checkOpNoThrow(op, app.uid, app.packageName)
                }
            } catch (e: Exception) {
                continue
            }
            val concedida = grupo.permissoes.any { permissao ->
                try {
                    pm.checkPermission(permissao, app.packageName) ==
                        PackageManager.PERMISSION_GRANTED
                } catch (e: Exception) {
                    false
                }
            }
            val estado = estadoDe(mode, concedida)
            if (estado == EstadoAppOps.PADRAO_NEGADA) continue
            if (pior == null || estado.peso > pior!!.peso) pior = estado
        }
        return pior
    }

    /**
     * Converte o modo do AppOps em um estado legível. Função pura (testável na
     * JVM): [mode] é um dos `AppOpsManager.MODE_*`.
     */
    fun estadoDe(mode: Int, permissaoConcedida: Boolean): EstadoAppOps = when (mode) {
        AppOpsManager.MODE_ALLOWED, AppOpsManager.MODE_FOREGROUND -> EstadoAppOps.LIBERADO
        AppOpsManager.MODE_ERRORED -> EstadoAppOps.BLOQUEADO
        AppOpsManager.MODE_IGNORED -> EstadoAppOps.IGNORADO
        else ->
            if (permissaoConcedida) EstadoAppOps.PADRAO_CONCEDIDA
            else EstadoAppOps.PADRAO_NEGADA
    }

    /** Resumo por grupo: quantos apps estão liberados, bloqueados ou outros. */
    fun resumo(entradas: List<UsoPermissaoApp>): List<ResumoUsoAppOps> =
        OPS_POR_GRUPO.mapNotNull { (grupo, _) ->
            val doGrupo = entradas.filter { it.grupo == grupo }
            if (doGrupo.isEmpty()) return@mapNotNull null
            ResumoUsoAppOps(
                grupo = grupo,
                liberados = doGrupo.count {
                    it.estado == EstadoAppOps.LIBERADO ||
                        it.estado == EstadoAppOps.PADRAO_CONCEDIDA
                },
                bloqueados = doGrupo.count { it.estado == EstadoAppOps.BLOQUEADO },
                outros = doGrupo.count { it.estado == EstadoAppOps.IGNORADO }
            )
        }

    private fun rotulo(pm: PackageManager, app: ApplicationInfo): String =
        runCatching { app.loadLabel(pm).toString() }.getOrDefault(app.packageName)
}