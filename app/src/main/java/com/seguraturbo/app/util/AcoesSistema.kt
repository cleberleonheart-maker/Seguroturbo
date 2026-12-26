package com.seguraturbo.app.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.seguraturbo.app.model.AcaoConfig

/**
 * Centraliza a abertura das telas de configuração do sistema correspondentes às
 * ações sugeridas pelos alertas de segurança.
 */
object AcoesSistema {

    /** Abre a tela de configuração adequada. Retorna true se conseguiu abrir. */
    fun abrirConfiguracao(ctx: Context, acao: AcaoConfig, pacoteApp: String? = null): Boolean {
        val intent = when (acao) {
            AcaoConfig.FONTES_DESCONHECIDAS -> intentFontesDesconhecidas(ctx)
            AcaoConfig.OPCOES_DESENVOLVEDOR -> Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            AcaoConfig.ACESSIBILIDADE -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            AcaoConfig.SEGURANCA -> Intent(Settings.ACTION_SECURITY_SETTINGS)
            AcaoConfig.BATERIA -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            AcaoConfig.ATUALIZACAO_SISTEMA -> Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)
            AcaoConfig.REDES -> Intent(Settings.ACTION_WIFI_SETTINGS)
            AcaoConfig.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            AcaoConfig.APPS -> intentDetalhesApp(ctx, pacoteApp)
            AcaoConfig.CACHE, AcaoConfig.NENHUMA -> return false
        }
        return tentarAbrir(ctx, intent)
    }

    /**
     * Abre a tela de detalhes do app (informações/desinstalar). Se o pacote não
     * vier ou não existir, cai na lista de apps instalados.
     */
    private fun intentDetalhesApp(ctx: Context, pacote: String?): Intent {
        if (pacote != null && temPacote(ctx, pacote)) {
            return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pacote"))
        }
        return Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
    }

    /**
     * Abre a tela do app para o usuário revisar/revogar permissões. Usa a tela
     * pública de detalhes do app (Configurações > App > Permissões) — não há
     * intent público que abra direto a tela de permissões de um app específico.
     */
    fun abrirPermissoesApp(ctx: Context, pacote: String): Boolean {
        if (!temPacote(ctx, pacote)) return false
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pacote"))
        return tentarAbrir(ctx, intent)
    }

    private fun temPacote(ctx: Context, pacote: String): Boolean = try {
        ctx.packageManager.getApplicationInfo(pacote, 0)
        true
    } catch (e: Exception) {
        false
    }

    /**
     * Abre o app/jogo pelo pacote. Retorna true se conseguiu abrir.
     *
     * Com [noMesmoTask] = true, tenta abrir na mesma tarefa do chamador (sem
     * `FLAG_ACTIVITY_NEW_TASK`), o que faz a atividade entrar na pilha atual —
     * necessário para o bloqueio de tela (screen pinning) cobrir o jogo. Se o
     * contexto não for uma Activity, o sistema exige a flag, então ela é mantida.
     */
    fun abrirApp(ctx: Context, pacote: String, noMesmoTask: Boolean = false): Boolean {
        val intent = ctx.packageManager.getLaunchIntentForPackage(pacote) ?: return false
        if (!noMesmoTask || ctx !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ContextCompat.startActivity(ctx, intent, null)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun intentFontesDesconhecidas(ctx: Context): Intent {
        // A partir do Android 8 a permissão é por app; enviamos o pacote do próprio app.
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    private fun tentarAbrir(ctx: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ContextCompat.startActivity(ctx, intent, null)
            true
        } catch (e: Exception) {
            // Fallback: abre a tela geral de configurações.
            return try {
                val geral = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ContextCompat.startActivity(ctx, geral, null)
                true
            } catch (e2: Exception) {
                false
            }
        }
    }
}
