package com.seguraturbo.app.util

/**
 * Detecta indícios de apps duplicados/clones no aparelho.
 *
 * Sinais considerados (heurística, honesta):
 *  - dois apps visíveis com o MESMO nome exibido mas pacotes diferentes
 *    (ex.: "WhatsApp" instalado duas vezes por um launcher paralelo);
 *  - presença de um "container" de apps paralelos/clone conhecido
 *    (Parallel Space, Dual Space, Island etc.).
 *
 * Limitação (declarada na UI): a API pública do Android não permite enumerar
 * apps de outro perfil de usuário (perfil de trabalho); por isso a detecção
 * cobre clones no perfil principal e a presença de containers conhecidos.
 *
 * Todas as funções de decisão são puras e testáveis.
 */
object AppsDuplicados {

    data class AppInfo(val pacote: String, val nome: String)

    /** Grupo de apps com o mesmo nome exibido (suspeita de clone/duplicata). */
    data class GrupoSuspeito(val nomeNormalizado: String, val apps: List<AppInfo>)

    /**
     * Pacotes de containers de apps paralelos/clone conhecidos. Não é uma lista
     * de malware — são apps que criam uma "segunda cópia" de outros apps.
     */
    private val CONTAINERS_CONHECIDOS = setOf(
        "com.lbe.parallel.intl",
        "com.lbe.parallel.intl.arm64",
        "com.parallel.space.lite",
        "com.parallel.space.pro",
        "com.parallel.space.pro.arm64",
        "com.excelliance.dualaid",
        "com.excelliance.multiaccount",
        "com.ludashi.dualspace",
        "com.ludashi.superboost",
        "com.jiubang.commerce.gomultiple",
        "com.polestar.super.clone",
        "com.trendmicro.tmas",
        "com.cloneapp.parallelspace",
        "com.cloneapp.parallelspace.dualspace",
        "com.oasisfeng.island",
        "com.vmos.app",
        "com.vmos.pro",
        "com.pspace.vandroid",
        "in.dualspace.cloner",
        "com.app.hider.master.pro",
        "com.f1player",
        "com.in.parallel.accounts"
    )

    /** Normaliza o nome para comparação (minúsculas, espaços colapsados). */
    fun normalizarNome(nome: String): String =
        nome.trim().lowercase().split(Regex("\\s+")).joinToString(" ")

    /**
     * Retorna os containers de clone/paralelo conhecidos que estão instalados.
     */
    fun containersInstalados(apps: List<AppInfo>): List<AppInfo> {
        val conhecidos = CONTAINERS_CONHECIDOS
        return apps.filter { it.pacote in conhecidos }
    }

    /**
     * Agrupa apps pelo nome exibido normalizado e devolve grupos com 2+ pacotes
     * diferentes (mesmo nome, apps distintos = provável clone/duplicata).
     */
    fun agruparPorNome(apps: List<AppInfo>): List<GrupoSuspeito> {
        return apps
            .groupBy { normalizarNome(it.nome) }
            .filter { (nome, grupo) -> nome.isNotBlank() && grupo.map { it.pacote }.distinct().size >= 2 }
            .map { (nome, grupo) ->
                // dedup por pacote, mantendo o primeiro nome visto
                val distintos = grupo.distinctBy { it.pacote }
                GrupoSuspeito(nomeNormalizado = nome, apps = distintos)
            }
            .sortedByDescending { it.apps.size }
    }

    /**
     * Suspeitas consolidadas: grupos de mesmo nome + containers conhecidos.
     * @param apps lista de apps visíveis (pacote + nome).
     * @param temOutroPerfil true se o sistema reporta mais de um perfil de usuário
     *        (ex.: perfil de trabalho) — não enumerável, mas vale avisar.
     */
    fun suspeitos(apps: List<AppInfo>, temOutroPerfil: Boolean = false): Resultado {
        val grupos = agruparPorNome(apps)
        val containers = containersInstalados(apps)
        return Resultado(grupos = grupos, containers = containers, temOutroPerfil = temOutroPerfil)
    }

    data class Resultado(
        val grupos: List<GrupoSuspeito>,
        val containers: List<AppInfo>,
        val temOutroPerfil: Boolean
    ) {
        val temSuspeita: Boolean get() = grupos.isNotEmpty() || containers.isNotEmpty() || temOutroPerfil
        /** Quantidade de apps envolvidos em duplicatas de nome (exclui containers). */
        val totalDuplicados: Int get() = grupos.sumOf { it.apps.size }
    }
}
