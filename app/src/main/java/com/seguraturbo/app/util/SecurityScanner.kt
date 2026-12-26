package com.seguraturbo.app.util

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.seguraturbo.app.model.AcaoConfig
import com.seguraturbo.app.model.Threat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scanner de segurança com verificações REAIS do dispositivo:
 *  - root / superusuário
 *  - bloqueio de tela
 *  - serviços de acessibilidade ativos
 *  - instalação de fontes desconhecidas
 *  - opções de desenvolvedor
 *  - patch de segurança do sistema (data das últimas correções)
 *  - Google Play Protect / verificação de apps
 *  - Rede: Wi‑Fi aberto, VPN e DNS privado
 *  - apps com permissões sensíveis
 *  - stalkerware/ratware conhecidos (lista curada, offline) e combinações incomuns
 *  - apps instalados desde a última varredura (monitor de apps novos)
 *  - troca de SIM pendente (proteção anti-roubo)
 *  - cache/temporários acumulados
 *
 * (Não é um antivírus: não analisa assinaturas de malware — é educativo.)
 */
object SecurityScanner {

    data class Resultado(val ameacas: List<Threat>, val score: Int)

    /**
     * Executa o scan completo. Toda a coleta roda fora da main thread; o
     * retorno acontece no dispatcher de quem chamou, para que a UI possa
     * atualizar o estado com segurança.
     */
    suspend fun scan(ctx: Context, onThreatFound: (Threat) -> Unit): Resultado {
        val encontradas = withContext(Dispatchers.IO) { coletar(ctx) }
        encontradas.forEach { onThreatFound(it) }
        val score = (100 - encontradas.sumOf { it.peso }).coerceIn(0, 100)
        return Resultado(encontradas, score)
    }

    /** Coleta as ameaças (executa dentro de Dispatchers.IO). */
    private fun coletar(ctx: Context): List<Threat> {
        val encontradas = mutableListOf<Threat>()

        verificarIntegridade(ctx).forEach { encontradas += it }

        if (!temBloqueioDeTela(ctx)) {
            encontradas += Threat(
                nome = "Sem bloqueio de tela",
                tipo = "SISTEMA",
                risco = "ALTO",
                descricao = "Nenhum PIN, senha ou biometria protege o aparelho.",
                acao = AcaoConfig.SEGURANCA,
                peso = 25
            )
        }

        verificarBloqueioAutomatico(ctx)?.let { encontradas += it }

        val servicosAcessibilidade = servicosAcessibilidadeAtivosCount(ctx)
        if (servicosAcessibilidade > 0) {
            val lista = servicosAcessibilidadeAtivosLista(ctx)
            val nomes = StringBuilder()
            for (s in lista) { if (nomes.isNotEmpty()) nomes.append(", "); nomes.append(s) }
            val desc = "$servicosAcessibilidade serviço(s): $nomes. Habilite apenas o que você reconhece."
            encontradas += Threat(
                nome = "Serviços de acessibilidade ativos",
                tipo = "ACESSIBILIDADE",
                risco = "MÉDIO",
                descricao = desc,
                acao = AcaoConfig.ACESSIBILIDADE,
                peso = 15
            )
        }

        if (fontesDesconhecidas(ctx)) {
            encontradas += Threat(
                nome = "Fontes desconhecidas ativadas",
                tipo = "CONFIGURAÇÃO",
                risco = "MÉDIO",
                descricao = "A instalação de apps de fora da loja oficial está permitida.",
                acao = AcaoConfig.FONTES_DESCONHECIDAS,
                peso = 15
            )
        }

        if (opcoesDesenvolvedor(ctx)) {
            encontradas += Threat(
                nome = "Opções de desenvolvedor ativas",
                tipo = "CONFIGURAÇÃO",
                risco = "BAIXO",
                descricao = "Depuração/opções de desenvolvedor estão habilitadas.",
                acao = AcaoConfig.OPCOES_DESENVOLVEDOR,
                peso = 8
            )
        }

        verificarPatchSeguranca()?.let { encontradas += it }

        verificarPlayProtect(ctx)?.let { encontradas += it }

        verificarRede(ctx)?.let { encontradas += it }

        verificarPerfilDispositivo(ctx)?.let { encontradas += it }

        verificarAppsDuplicados(ctx)?.let { encontradas += it }

        val appsSensiveis = appsComPermissoesSensiveis(ctx)
        if (appsSensiveis.isNotEmpty()) {
            encontradas += Threat(
                nome = "${appsSensiveis.size} app(s) com permissões sensíveis",
                tipo = "PRIVACIDADE",
                risco = "BAIXO",
                descricao = "Acesso a câmera, microfone, localização ou mensagens: " +
                    appsSensiveis.take(3).joinToString(", ") +
                    if (appsSensiveis.size > 3) "…" else "",
                peso = 5
            )
        }

        val foraDaLoja = appsForaDaLoja(ctx)
        if (foraDaLoja.isNotEmpty()) {
            encontradas += Threat(
                nome = "${foraDaLoja.size} app(s) instalados fora da loja",
                tipo = "APPS",
                risco = "BAIXO",
                descricao = "Não vieram da Play Store: " +
                    foraDaLoja.take(3).joinToString(", ") +
                    (if (foraDaLoja.size > 3) "…" else "") +
                    ". Instale apps apenas de fontes em que você confia.",
                peso = 6
            )
        }

        val stalkerware = DetectorStalkerware.procurarBloqueante(ctx)
        stalkerware.forEach { app ->
            encontradas += Threat(
                nome = "App de vigilância conhecido: ${app.nome}",
                tipo = "STALKERWARE",
                risco = "ALTO",
                descricao = "O app \"${app.nome}\" (${app.pacote}) é um software de " +
                    "monitoramento/espionagem conhecido (${app.categoria}). Ele pode " +
                    "gravar sua tela, mensagens, chamadas e localização sem que você saiba. " +
                    "Se você não reconhece este app, abra os detalhes e desinstale-o. " +
                    "Se alguém instalou sem seu consentimento, procure ajuda (a ONG SaferNet " +
                    "orienta vítimas de stalkerware).",
                acao = AcaoConfig.APPS,
                peso = 40,
                pacoteApp = app.pacote
            )
        }

        val combinacao = DetectorStalkerware.combinacaoSuspeitaBloqueante(ctx)
        if (combinacao.isNotEmpty()) {
            encontradas += Threat(
                nome = "${combinacao.size} app(s) com combinação incomum de permissões",
                tipo = "STALKERWARE",
                risco = "MÉDIO",
                descricao = "Estes apps pedem ao mesmo tempo acesso a mensagens, localização, " +
                    "contatos e/ou microfone — combinação típica de apps de vigilância: " +
                    combinacao.take(3).joinToString(", ") +
                    (if (combinacao.size > 3) "…" else "") +
                    ". Confira se você confia em todos eles.",
                acao = AcaoConfig.APPS,
                peso = 12
            )
        }

        verificarAppsNovos(ctx)?.let { encontradas += it }

        if (Preferencias.trocaSimPendente(ctx)) {
            encontradas += Threat(
                nome = "Troca de SIM detectada",
                tipo = "SIM",
                risco = "ALTO",
                descricao = "O chip do aparelho mudou desde a última verificação da " +
                    "proteção contra troca de SIM. Se não foi você, trate o aparelho " +
                    "como comprometido: avise seu banco e seus contatos e revise as " +
                    "contas conectadas a ele.",
                peso = 25
            )
        }

        val cache = StorageCleaner.calcularCacheBytes(ctx)
        if (cache > 0) {
            encontradas += Threat(
                nome = "Arquivos temporários acumulados",
                tipo = "LIXO",
                risco = "BAIXO",
                descricao = "${Formato.tamanho(cache)} de cache podem ser liberados.",
                acao = AcaoConfig.CACHE,
                peso = 5
            )
        }

        return encontradas
    }

    /**
     * Avalia a integridade do sistema (root, SELinux e bootloader) e monta os
     * alertas correspondentes. Cada caso é explicado no texto do alerta.
     */
    private fun verificarIntegridade(ctx: Context): List<Threat> {
        val diag = try {
            IntegridadeSistema.coletar(ctx)
        } catch (e: Exception) {
            return emptyList()
        }
        val ameacas = mutableListOf<Threat>()

        // Play Integrity (avaliação local baseada em integridade do sistema)
        val integridadeOk = !diag.rooteado && diag.selinux != IntegridadeSistema.Selinux.PERMISSIVE && !diag.bootloaderSuspeito
        ameacas += Threat(
            nome = if (integridadeOk) "Play Integrity: OK" else "Play Integrity: Atenção",
            tipo = "INTEGRIDADE",
            risco = if (integridadeOk) "BAIXO" else "MÉDIO",
            descricao = if (integridadeOk) {
                "Avaliação local: sem indícios fortes de comprometimento (root/bootloader/SELinux). " +
                    "A verificação completa do Play Integrity é feita pelo Google Play em apps que a exigem."
            } else {
                "Avaliação local encontrou indícios que podem reduzir a integridade do dispositivo " +
                    "(root, SELinux em permissivo ou build modificado). A verificação completa " +
                    "do Play Integrity é feita pelo Google Play em apps que a exigem."
            },
            peso = if (integridadeOk) 0 else 8
        )

        if (diag.rooteado) {
            ameacas += Threat(
                nome = "Acesso root detectado",
                tipo = "SISTEMA",
                risco = "ALTO",
                descricao = "Foram encontrados indícios de root (superusuário). Isso reduz a " +
                    "proteção do sistema: apps maliciosos podem obter controle total do " +
                    "aparelho. Se você não rooteou o aparelho, é sinal de alerta.",
                peso = 30
            )
        }

        if (diag.selinux == IntegridadeSistema.Selinux.PERMISSIVE) {
            ameacas += Threat(
                nome = "SELinux em modo permissivo",
                tipo = "SISTEMA",
                risco = "ALTO",
                descricao = "O SELinux está no modo permissivo (registra mas não bloqueia " +
                    "ações indevidas) em vez do modo \"Enforcing\". Isso enfraquece o " +
                    "isolamento entre os apps e é típico de sistemas modificados.",
                peso = 20
            )
        }

        if (diag.bootloaderSuspeito) {
            ameacas += Threat(
                nome = "Integridade do sistema duvidosa",
                tipo = "SISTEMA",
                risco = "MÉDIO",
                descricao = "Foram encontrados sinais de build de teste (test-keys/dev-keys " +
                    "ou userdebug/eng). O bootloader pode estar desbloqueado ou o sistema " +
                    "modificado, permitindo alterar o software de forma não oficial.",
                peso = 15
            )
        }

        return ameacas
    }

    private fun temBloqueioDeTela(ctx: Context): Boolean = try {
        val km = ctx.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        km.isDeviceSecure
    } catch (e: Exception) {
        true // na dúvida, não alarmar
    }

    private fun servicosAcessibilidadeAtivosCount(ctx: Context): Int = try {
        val am = ctx.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).size
    } catch (_: Exception) {
        0
    }

    private fun servicosAcessibilidadeAtivosLista(ctx: Context): List<String> = try {
        val am = ctx.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val lista = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        lista.mapNotNull { it.resolveInfo?.serviceInfo?.packageName }
    } catch (_: Exception) {
        emptyList()
    }

    /**
     * Lista os apps com atividade de launcher que têm permissões sensíveis
     * **concedidas**. Enxergamos apenas os apps visíveis (regra do Android 11+),
     * o que é suficiente.
     */
    private fun appsComPermissoesSensiveis(ctx: Context): List<String> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolvidos = try {
            pm.queryIntentActivities(intent, 0)
        } catch (e: Exception) {
            return emptyList()
        }
        return resolvidos.asSequence()
            .mapNotNull { it.activityInfo?.applicationInfo }
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .distinctBy { it.packageName }
            .filter { app -> temPermissaoSensivelConcedida(pm, app.packageName) }
            .map { runCatching { it.loadLabel(pm).toString() }.getOrDefault(it.packageName) }
            .sorted()
            .toList()
    }

    /**
     * Lista apps visíveis (não de sistema) que não foram instalados pela Play
     * Store — normalmente vieram de sideload/instalação manual. Ignora o próprio
     * SeguroTurbo, que é distribuído pelo GitHub.
     */
    private fun appsForaDaLoja(ctx: Context): List<String> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolvidos = try {
            pm.queryIntentActivities(intent, 0)
        } catch (e: Exception) {
            return emptyList()
        }
        return resolvidos.asSequence()
            .mapNotNull { it.activityInfo?.applicationInfo }
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .distinctBy { it.packageName }
            .filter { it.packageName != ctx.packageName }
            .filter { instaladorDe(pm, it.packageName) != "com.android.vending" }
            .map { runCatching { it.loadLabel(pm).toString() }.getOrDefault(it.packageName) }
            .sorted()
            .toList()
    }

    /** Pacote que instalou o app (Play Store, sideload, etc.) ou null se desconhecido. */
    private fun instaladorDe(pm: PackageManager, pacote: String): String? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pm.getInstallSourceInfo(pacote).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(pacote)
        }
    } catch (e: Exception) {
        null
    }

    /**
     * Compara os apps visíveis com o retrato do scan anterior: quando algo foi
     * instalado entre uma varredura e outra, avisa (com risco maior se o app
     * novo já tem permissão sensível concedida). O retrato é atualizado a cada
     * scan, então o alerta aparece uma única vez. No primeiro scan apenas
     * registramos a base, sem alarme.
     */
    /**
     * Detecta apps duplicados/clones (mesmo nome exibido com pacotes diferentes)
     * e containers de app paralelo conhecidos. Limitação: não enumera pacotes de
     * outros perfis de usuário (work profile) — apenas sinaliza a existência de
     * outro perfil, quando detectável.
     */
    private fun verificarAppsDuplicados(ctx: Context): Threat? {
        val apps = try {
            val pm = ctx.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .mapNotNull { it.activityInfo?.applicationInfo }
                .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
                .filter { it.packageName != ctx.packageName }
                .map { ai ->
                    val nome = try { ai.loadLabel(pm)?.toString().orEmpty() } catch (e: Exception) { ai.packageName }
                    AppsDuplicados.AppInfo(pacote = ai.packageName, nome = nome)
                }
        } catch (e: Exception) {
            return null
        }
        val temOutroPerfil = temOutroPerfilUsuario(ctx)
        val r = AppsDuplicados.suspeitos(apps, temOutroPerfil)
        if (!r.temSuspeita) return null

        val partes = mutableListOf<String>()
        if (r.grupos.isNotEmpty()) {
            val exemplos = r.grupos.take(3).joinToString("; ") { g ->
                g.apps.take(3).joinToString(", ") { it.nome }
            }
            partes += "${r.totalDuplicados} app(s) compartilham o mesmo nome ($exemplos)"
        }
        if (r.containers.isNotEmpty()) {
            partes += "container(es) de app paralelo detectado(s): " +
                r.containers.take(3).joinToString(", ") { it.nome }
        }
        if (r.temOutroPerfil) {
            partes += "há outro perfil de usuário (ex.: trabalho); apps duplicados nele não podem ser listados por limitação do Android"
        }
        val desc = partes.joinToString(". ") + ". Confirme se você reconhece todas as cópias."

        return Threat(
            nome = "Apps duplicados/clones detectados",
            tipo = "APPS",
            risco = "BAIXO",
            descricao = desc,
            acao = AcaoConfig.APPS,
            peso = 5
        )
    }

    /**
     * Indica se existe mais de um perfil de usuário no aparelho (ex.: perfil de
     * trabalho). Usa API pública; em caso de falha retorna false (não acusa).
     */
    private fun temOutroPerfilUsuario(ctx: Context): Boolean {
        return try {
            val um = ctx.getSystemService(Context.USER_SERVICE) as? android.os.UserManager ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                um.userProfiles.size > 1
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun verificarAppsNovos(ctx: Context): Threat? {
        val atual = try {
            MonitorAppsNovos.pacotesVisiveis(ctx)
        } catch (e: Exception) {
            return null
        }
        if (atual.isEmpty()) return null
        val anterior = Preferencias.appsSnapshot(ctx)
        Preferencias.definirAppsSnapshot(ctx, atual)
        if (anterior.isEmpty()) return null
        val novos = MonitorAppsNovos.diferenca(anterior, atual).novos
        if (novos.isEmpty()) return null

        val pm = ctx.packageManager
        val comPermissao = novos.filter {
            AuditoriaPermissoes.gruposConcedidos(pm, it).isNotEmpty()
        }
        val nomes = novos.take(3).joinToString(", ") { rotuloApp(pm, it) } +
            if (novos.size > 3) "…" else ""
        val sensiveis = if (comPermissao.isNotEmpty()) {
            " Pelo menos ${comPermissao.size} deles já tem permissão sensível concedida."
        } else {
            ""
        }
        return Threat(
            nome = if (comPermissao.isNotEmpty()) {
                "${novos.size} app(s) novo(s) com permissões sensíveis"
            } else {
                "${novos.size} app(s) novo(s) desde o último scan"
            },
            tipo = "APPS",
            risco = if (comPermissao.isNotEmpty()) "MÉDIO" else "BAIXO",
            descricao = "Foram instalados apps desde a última varredura: $nomes.$sensiveis " +
                "Confira se você reconhece todos; se não reconhecer, desinstale.",
            acao = AcaoConfig.APPS,
            peso = if (comPermissao.isNotEmpty()) 12 else 5
        )
    }

    /** Nome amigável de um pacote (usa o próprio pacote como reserva). */
    private fun rotuloApp(pm: PackageManager, pacote: String): String = try {
        val info = pm.getApplicationInfo(pacote, 0)
        runCatching { info.loadLabel(pm).toString() }.getOrDefault(pacote)
    } catch (e: Exception) {
        pacote
    }

    /**
     * Verdadeiro quando o app tem alguma permissão sensível **concedida**.
     * Pedir não é o mesmo que ter: app que pede e o usuário nega não merece
     * alerta de privacidade.
     */
    private fun temPermissaoSensivelConcedida(pm: PackageManager, pacote: String): Boolean =
        AuditoriaPermissoes.gruposConcedidos(pm, pacote).isNotEmpty()

    /**
     * A partir do Android 8 (API 26) a instalação de fontes desconhecidas é por app,
     * consultada via PackageManager. A antiga Settings.Secure.INSTALL_NON_MARKET_APPS
     * está depreciada e sempre retorna 0 no Android moderno.
     */
    private fun fontesDesconhecidas(ctx: Context): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.packageManager.canRequestPackageInstalls()
        } else {
            @Suppress("DEPRECATION")
            Settings.Secure.getInt(ctx.contentResolver, Settings.Secure.INSTALL_NON_MARKET_APPS, 0) == 1
        }
    } catch (e: Exception) {
        false
    }

    private fun opcoesDesenvolvedor(ctx: Context): Boolean = try {
        Settings.Global.getInt(ctx.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
    } catch (e: Exception) {
        false
    }

    /**
     * Avalia o tempo até a tela bloquear sozinha (SCREEN_OFF_TIMEOUT). Quanto
     * maior, mais tempo o aparelho fica desprotegido se for deixado de lado.
     */
    private fun verificarBloqueioAutomatico(ctx: Context): Threat? = try {
        val ms = Settings.System.getInt(
            ctx.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000
        )
        if (ms > 300000) {
            Threat(
                nome = "Bloqueio automático demorado",
                tipo = "TELA",
                risco = "BAIXO",
                descricao = "A tela só bloqueia após ${ms / 60000} min sem uso. " +
                    "Reduza esse tempo para proteger o aparelho.",
                acao = AcaoConfig.DISPLAY,
                peso = 6
            )
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }

    /**
     * Confere se o aparelho é gerenciado (Device Owner / Profile Owner) ou tem um
     * perfil de trabalho. É apenas informativo: um aparelho corporativo pode ter
     * políticas que limitam instalações e acessos, então avisamos o usuário.
     */
    private fun verificarPerfilDispositivo(ctx: Context): Threat? {
        val diag = try {
            PerfilDispositivo.coletar(ctx)
        } catch (e: Exception) {
            return null
        }
        return when (diag.tipo) {
            PerfilDispositivo.Tipo.GERENCIADO -> Threat(
                nome = "Aparelho gerenciado",
                tipo = "PRIVACIDADE",
                risco = "BAIXO",
                descricao = "Este aparelho é gerenciado por uma organização (Device Owner " +
                    "ou Profile Owner). Um administrador pode aplicar políticas, instalar " +
                    "apps e restringir configurações. Se você não reconhece esse " +
                    "gerenciamento, procure o responsável pelo aparelho.",
                peso = 4
            )
            PerfilDispositivo.Tipo.PERFIL_TRABALHO -> Threat(
                nome = "Perfil de trabalho ativo",
                tipo = "PRIVACIDADE",
                risco = "BAIXO",
                descricao = "Há um perfil de trabalho neste aparelho. Apps do trabalho " +
                    "ficam separados dos pessoais, mas o administrador da organização " +
                    "pode gerenciar o que está nesse perfil.",
                peso = 3
            )
            PerfilDispositivo.Tipo.PESSOAL -> null
        }
    }

    /**
     * Verifica a data do último patch de segurança do sistema (Android). Um patch
     * com mais de 6 meses indica que o aparelho pode estar exposto a falhas já
     * corrigidas em versões mais novas.
     */
    private fun verificarPatchSeguranca(): Threat? {
        val patch = Build.VERSION.SECURITY_PATCH?.trim().orEmpty()
        if (patch.isEmpty()) {
            return Threat(
                nome = "Nível de patch de segurança desconhecido",
                tipo = "SISTEMA",
                risco = "MÉDIO",
                descricao = "O sistema não informa a data das últimas correções de segurança.",
                acao = AcaoConfig.ATUALIZACAO_SISTEMA,
                peso = 12
            )
        }
        val meses = mesesDesde(patch) ?: return null
        if (meses <= 6) {
            // Mesmo se recente, avisa quando estiver muito próximo (mais de 3 meses)
            if (meses >= 4) {
                return Threat(
                    nome = "Patch de segurança próximo do vencimento",
                    tipo = "SISTEMA",
                    risco = "BAIXO",
                    descricao = "Últimas correções de segurança de $patch (~$meses meses atrás). " +
                        "Fique atento a atualizações do sistema.",
                    acao = AcaoConfig.ATUALIZACAO_SISTEMA,
                    peso = 3
                )
            }
            return null
        }
        return Threat(
            nome = "Sistema desatualizado",
            tipo = "SISTEMA",
            risco = "ALTO",
            descricao = "Últimas correções de segurança de $patch (~$meses meses atrás). " +
                "Há mais de 6 meses sem correções — procure atualizações do sistema com urgência.",
            acao = AcaoConfig.ATUALIZACAO_SISTEMA,
            peso = 20
        )
    }

    /** Número de meses (aprox.) desde uma data no formato "yyyy-MM-dd". */
    internal fun mesesDesde(dataIso: String): Int? {
        return try {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
            val quando = fmt.parse(dataIso)?.time
            if (quando == null) {
                null
            } else {
                ((System.currentTimeMillis() - quando) / (1000L * 60 * 60 * 24 * 30))
                    .toInt().coerceAtLeast(0)
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Confere se o Google Play Protect está disponível. Não existe API pública
     * para ler o resultado do Protect, então verificamos a presença da Play Store
     * e a verificação de pacotes (package verifier) do sistema.
     */
    private fun verificarPlayProtect(ctx: Context): Threat? {
        if (!temApp(ctx, "com.android.vending")) {
            return Threat(
                nome = "Google Play Protect indisponível",
                tipo = "PRIVACIDADE",
                risco = "MÉDIO",
                descricao = "A Play Store não está instalada, então os apps não passam " +
                    "pela verificação automática do Google Play Protect.",
                peso = 10
            )
        }
        val verificador = try {
            Settings.Global.getInt(ctx.contentResolver, "package_verifier_enable", 1)
        } catch (e: Exception) {
            1
        }
        if (verificador == 0) {
            return Threat(
                nome = "Verificação de apps desativada",
                tipo = "PRIVACIDADE",
                risco = "MÉDIO",
                descricao = "A verificação de apps (usada pelo Google Play Protect) está " +
                    "desligada no sistema.",
                acao = AcaoConfig.SEGURANCA,
                peso = 10
            )
        }
        return null
    }

    private fun temApp(ctx: Context, pacote: String): Boolean = try {
        ctx.packageManager.getApplicationInfo(pacote, 0)
        true
    } catch (e: Exception) {
        false
    }

    /**
     * Avalia a rede atual: alerta quando o Wi‑Fi conectado não tem senha e
     * informa (na descrição) se há VPN ativa e DNS privado — recursos que
     * protegem o tráfego em redes públicas.
     */
    private fun verificarRede(ctx: Context): Threat? {
        val rede = try {
            RedeSeguranca.analisar(ctx)
        } catch (e: Exception) {
            return null
        }
        if (!rede.wifiAberta) return null

        val comVpn = rede.vpnAtiva
        val dns = if (rede.dnsPrivadoAtivo) "DNS privado ativo" else "DNS privado desativado"
        val vpn = if (comVpn) "VPN ativa" else "VPN inativa"
        return Threat(
            nome = if (comVpn) "Rede Wi‑Fi aberta (com VPN)" else "Rede Wi‑Fi aberta",
            tipo = "REDE",
            risco = if (comVpn) "BAIXO" else "MÉDIO",
            descricao = "Conectado a uma rede sem senha; o tráfego pode ser interceptado. " +
                "$vpn · $dns. Evite acessar contas e bancos enquanto estiver nessa rede.",
            acao = AcaoConfig.REDES,
            peso = if (comVpn) 5 else 12
        )
    }
}
