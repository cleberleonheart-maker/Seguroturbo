package com.seguraturbo.app.util

import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat

/** Nível de segurança da criptografia de uma rede Wi‑Fi. */
enum class SeguridadRede {
    /** Sem senha: qualquer um pode entrar e interceptar o tráfego. */
    ABERTA,

    /** WEP: criptografia antiga, quebrada há anos. */
    WEP,

    /** WPA com TKIP: considerado fraco. */
    FRACA,

    /** WPA/WPA2 (AES), WPA Enterprise ou OWE: adequada. */
    BOA,

    /** WPA3 (SAE) ou enterprise WPA3: a mais forte disponível. */
    FORTE,

    /** O sistema não deixou determinar o tipo. */
    DESCONHECIDA
}

/** Uma rede Wi‑Fi avaliada (salva, atual ou próxima). */
data class RedeWifi(
    /** Nome (SSID) ou null quando o sistema oculta o nome. */
    val nome: String?,
    val seguranca: SeguridadRede,
    /** Nível do sinal em dBm (só nas redes próximas). */
    val nivelSinal: Int? = null
)

/**
 * Verificador de Wi‑Fi seguro: classifica a criptografia da rede atual, das
 * redes salvas e das redes próximas, sinalizando redes abertas e WEP.
 *
 * Usa apenas APIs públicas do sistema (WifiManager); nenhum dado de rede sai
 * do aparelho. Em Android 13+ o scan exige a permissão NEARBY_WIFI_DEVICES;
 * até o Android 12 o sistema exige também a permissão de Localização para
 * mostrar os nomes — o diálogo trata esses casos e explica o que falta.
 */
object WifiSeguroChecker {

    /** Nome que o sistema devolve quando esconde o SSID. */
    private const val SSID_OCULTO = "<unknown ssid>"

    /**
     * Classificação pura a partir da string `capabilities` do ScanResult
     * (testável na JVM). Ex.: "[ESS] WPA2-PSK CCMP".
     */
    fun classificarDeCapabilities(capabilities: String?): SeguridadRede {
        val caps = capabilities?.uppercase()?.replace(" ", "") ?: return SeguridadRede.DESCONHECIDA
        if (caps.contains("WEP")) return SeguridadRede.WEP
        if (caps.contains("WPA3") || caps.contains("SAE")) return SeguridadRede.FORTE
        if (caps.contains("TKIP")) return SeguridadRede.FRACA
        if (caps.contains("WPA") || caps.contains("RSN") || caps.contains("OWE")) {
            return SeguridadRede.BOA
        }
        // Sem nenhum marcador de criptografia = rede aberta.
        return SeguridadRede.ABERTA
    }

    /**
     * Classificação pura a partir dos campos públicos de uma
     * [WifiConfiguration] (testável na JVM):
     *  - chaves WEP presentes → WEP
     *  - PSK, enterprise ou gerenciamento de chaves → BOA
     *  - nada configurado → ABERTA
     *
     * Os bits internos de `allowedKeyManagement` não são API pública, então
     * WPA3 (SAE) em redes salvas só aparece como FORTE quando o scan da rede
     * confirma (via [classificarDeCapabilities]).
     */
    fun classificarDeConfig(
        temWep: Boolean,
        temPsk: Boolean,
        temEnterprise: Boolean,
        temGerenciamentoDeChaves: Boolean
    ): SeguridadRede = when {
        temWep -> SeguridadRede.WEP
        temPsk || temEnterprise || temGerenciamentoDeChaves -> SeguridadRede.BOA
        else -> SeguridadRede.ABERTA
    }

    /** Rede em que o aparelho está conectado agora (null se não há Wi‑Fi). */
    @Suppress("DEPRECATION")
    fun redeAtual(ctx: Context): RedeWifi? {
        val wifi = ctx.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return null
        val info = try {
            wifi.connectionInfo
        } catch (e: Exception) {
            null
        } ?: return null
        if (info.networkId == -1) return null

        val nome = desmascarar(info.ssid)
        val seguranca = segurancaDaRedeAtual(wifi, info) ?: SeguridadRede.DESCONHECIDA
        return RedeWifi(nome, seguranca)
    }

    /** Redes salvas no aparelho, com a classificação de cada uma. */
    @Suppress("DEPRECATION")
    fun redesSalvas(ctx: Context): List<RedeWifi> {
        val wifi = ctx.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return emptyList()
        val configs = try {
            wifi.configuredNetworks
        } catch (e: SecurityException) {
            // Sem a permissão de rede (Localização/Nearby) o sistema nega a leitura.
            null
        } catch (e: Exception) {
            null
        } ?: return emptyList()
        val noScan = try {
            wifi.scanResults ?: emptyList()
        } catch (e: SecurityException) {
            emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        return configs.mapNotNull { config ->
            val nome = desmascarar(config.SSID) ?: return@mapNotNull null
            // Se a rede está no ar, o scan dá o tipo exato (WPA3 etc.).
            val doScan = noScan.asSequence()
                .firstOrNull { desmascarar(it.SSID) == nome }
                ?.let { classificarDeCapabilities(it.capabilities) }
                ?.takeIf { it != SeguridadRede.DESCONHECIDA }
            RedeWifi(nome, doScan ?: classificarDeConfig(config))
        }.sortedBy { it.nome?.lowercase() }
    }

    /**
     * Redes próximas: dispara um scan (se permitido) e lista o que o sistema
     * viu, mantendo a entrada mais forte por nome. Exige as permissões de
     * scan do Android (ver [podeEscanar]).
     */
    @Suppress("DEPRECATION")
    fun escanearEListar(ctx: Context): List<RedeWifi> {
        val wifi = ctx.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return emptyList()
        try {
            wifi.startScan()
        } catch (e: Exception) {
            // Scan limitado pelo sistema ou sem permissão: usamos o cache.
        }
        val resultados = try {
            wifi.scanResults
        } catch (e: SecurityException) {
            // Scan sem permissão de rede: sem resultados.
            null
        } catch (e: Exception) {
            null
        } ?: return emptyList()
        return resultados
            .mapNotNull { resultado ->
                val nome = desmascarar(resultado.SSID) ?: return@mapNotNull null
                RedeWifi(
                    nome = nome,
                    seguranca = classificarDeCapabilities(resultado.capabilities),
                    nivelSinal = resultado.level.takeIf { it != 0 }
                )
            }
            .groupBy { it.nome }
            .values
            .map { grupo -> grupo.maxByOrNull { it.nivelSinal ?: Int.MIN_VALUE }!! }
            .sortedWith(
                compareByDescending<RedeWifi> { it.nivelSinal ?: 0 }
                    .thenBy { it.nome?.lowercase() ?: "" }
            )
    }

    /**
     * Verdadeiro quando o sistema permite escanear: Android 13+ exige
     * NEARBY_WIFI_DEVICES (normal, já declarada no manifest); versões mais
     * antigas exigem a permissão de Localização.
     */
    fun podeEscanar(ctx: Context): Boolean {
        val temNearby = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                ctx, "android.permission.NEARBY_WIFI_DEVICES"
            ) == PackageManager.PERMISSION_GRANTED
        val temLocalizacao = Build.VERSION.SDK_INT > Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                ctx, "android.permission.ACCESS_FINE_LOCATION"
            ) == PackageManager.PERMISSION_GRANTED
        return temNearby && temLocalizacao
    }

    /**
     * Segurança da rede atual: primeiro o tipo que o sistema reporta
     * (Android 12+); depois a configuração salva (qualquer versão) e, por
     * fim, a comparação com o resultado de scan.
     */
    private fun segurancaDaRedeAtual(wifi: WifiManager, info: WifiInfo): SeguridadRede? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            segurancaPorTipo(info.currentSecurityType)?.let { return it }
        }
        val config = try {
            wifi.configuredNetworks?.firstOrNull { it.networkId == info.networkId }
        } catch (e: SecurityException) {
            // Sem a permissão de rede o sistema nega a leitura das configurações.
            null
        } catch (e: Exception) {
            null
        }
        if (config != null) return classificarDeConfig(config)

        val noScan = try {
            wifi.scanResults?.firstOrNull { it.BSSID == info.bssid }
        } catch (e: SecurityException) {
            null
        } catch (e: Exception) {
            null
        }
        return noScan?.let { classificarDeCapabilities(it.capabilities) }
    }

    /**
     * Mapeia os tipos públicos `WifiInfo.SECURITY_TYPE_*` (Android 12+) para a
     * classificação do verificador. WEP não tem constante em WifiInfo, mas
     * vale o mesmo número em WifiConfiguration.
     */
    fun segurancaPorTipo(tipo: Int): SeguridadRede? = when (tipo) {
        WifiInfo.SECURITY_TYPE_OPEN -> SeguridadRede.ABERTA
        WifiConfiguration.SECURITY_TYPE_WEP -> SeguridadRede.WEP
        WifiInfo.SECURITY_TYPE_PSK -> SeguridadRede.BOA
        WifiInfo.SECURITY_TYPE_EAP -> SeguridadRede.BOA
        WifiInfo.SECURITY_TYPE_SAE -> SeguridadRede.FORTE
        WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE_192_BIT -> SeguridadRede.FORTE
        WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE -> SeguridadRede.FORTE
        WifiInfo.SECURITY_TYPE_OWE -> SeguridadRede.BOA
        WifiInfo.SECURITY_TYPE_WAPI_PSK, WifiInfo.SECURITY_TYPE_WAPI_CERT -> SeguridadRede.BOA
        else -> null
    }

    /** Remove aspas e o marcador de SSID oculto. */
    private fun desmascarar(ssid: String?): String? {
        val limpo = ssid?.trim()?.trim('"')?.ifBlank { null } ?: return null
        return if (limpo == SSID_OCULTO) null else limpo
    }

    private fun classificarDeConfig(config: WifiConfiguration): SeguridadRede =
        classificarDeConfig(
            temWep = config.wepKeys?.any { !it.isNullOrBlank() } == true,
            temPsk = !config.preSharedKey.isNullOrBlank(),
            temEnterprise = config.enterpriseConfig != null,
            temGerenciamentoDeChaves = (config.allowedKeyManagement?.cardinality() ?: 0) > 0
        )
}