package com.seguraturbo.app.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.seguraturbo.app.MainActivity
import com.seguraturbo.app.R

/** Canal e envio do lembrete de verificação de segurança. */
object Notificacoes {

    const val CANAL = "seguraturbo_lembrete"
    const val CANAL_ATUALIZACAO = "seguraturbo_atualizacao"
    const val CANAL_JOGO = "seguraturbo_jogo"
    const val CANAL_SIM = "seguraturbo_sim"
    const val CANAL_CARGA = "seguraturbo_carga"
    private const val ID_LEMBRETE = 1001
    private const val ID_ATUALIZACAO = 1002
    private const val ID_TROCA_SIM = 1003
    private const val ID_CARGA = 1004

    fun criarCanal(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = ctx.getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CANAL) == null) {
                val canal = NotificationChannel(
                    CANAL,
                    ctx.getString(R.string.notif_canal_lembrete),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = ctx.getString(R.string.notif_canal_lembrete_desc)
                }
                mgr.createNotificationChannel(canal)
            }
        }
    }

    fun criarCanalAtualizacao(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = ctx.getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CANAL_ATUALIZACAO) == null) {
                val canal = NotificationChannel(
                    CANAL_ATUALIZACAO,
                    ctx.getString(R.string.notif_canal_atualizacao),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = ctx.getString(R.string.notif_canal_atualizacao_desc)
                }
                mgr.createNotificationChannel(canal)
            }
        }
    }

    /** Notificação persistente da barra flutuante do Game Turbo. */
    fun notificacaoJogo(ctx: Context, texto: String): android.app.Notification {
        criarCanalJogo(ctx)
        val abrir = Intent(ctx, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            ctx,
            2,
            abrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(ctx, CANAL_JOGO)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle(ctx.getString(R.string.notif_barra_titulo))
            .setContentText(texto)
            .setContentIntent(pending)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun criarCanalJogo(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = ctx.getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CANAL_JOGO) == null) {
                val canal = NotificationChannel(
                    CANAL_JOGO,
                    ctx.getString(R.string.notif_barra_canal),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = ctx.getString(R.string.notif_barra_canal_desc)
                    setShowBadge(false)
                }
                mgr.createNotificationChannel(canal)
            }
        }
    }

    /** Avisa que há uma versão nova disponível (checagem em segundo plano). */
    fun mostrarAtualizacao(ctx: Context, versao: String) {
        criarCanalAtualizacao(ctx)
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return

        val abrir = Intent(ctx, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            ctx,
            1,
            abrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacao = NotificationCompat.Builder(ctx, CANAL_ATUALIZACAO)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle(ctx.getString(R.string.upd_titulo))
            .setContentText(ctx.getString(R.string.upd_disponivel, versao))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(ctx).notify(ID_ATUALIZACAO, notificacao)
        } catch (e: SecurityException) {
            // Permissão revogada entre a checagem e o envio.
        }
    }

    private fun criarCanalSim(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = ctx.getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CANAL_SIM) == null) {
                val canal = NotificationChannel(
                    CANAL_SIM,
                    ctx.getString(R.string.notif_canal_sim),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = ctx.getString(R.string.notif_canal_sim_desc)
                }
                mgr.createNotificationChannel(canal)
            }
        }
    }

    /** Avisa que o chip do aparelho foi trocado (proteção anti-roubo). */
    fun mostrarTrocaSim(ctx: Context) {
        criarCanalSim(ctx)
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return

        val abrir = Intent(ctx, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            ctx,
            3,
            abrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacao = NotificationCompat.Builder(ctx, CANAL_SIM)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle(ctx.getString(R.string.notif_troca_sim_titulo))
            .setContentText(ctx.getString(R.string.notif_troca_sim_texto))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            NotificationManagerCompat.from(ctx).notify(ID_TROCA_SIM, notificacao)
        } catch (e: SecurityException) {
            // Permissão de notificação revogada entre a checagem e o envio.
        }
    }

    private fun criarCanalCarga(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = ctx.getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CANAL_CARGA) == null) {
                val canal = NotificationChannel(
                    CANAL_CARGA,
                    ctx.getString(R.string.notif_canal_carga),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = ctx.getString(R.string.notif_canal_carga_desc)
                }
                mgr.createNotificationChannel(canal)
            }
        }
    }

    /** Avisa que a bateria atingiu o limite de carga escolhido. */
    fun mostrarLimiteCarga(ctx: Context, nivel: Int) {
        criarCanalCarga(ctx)
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return

        val abrir = Intent(ctx, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            ctx,
            4,
            abrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacao = NotificationCompat.Builder(ctx, CANAL_CARGA)
            .setSmallIcon(R.drawable.ic_battery)
            .setContentTitle(ctx.getString(R.string.notif_limite_titulo))
            .setContentText(ctx.getString(R.string.notif_limite_texto, nivel))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(ctx).notify(ID_CARGA, notificacao)
        } catch (e: SecurityException) {
            // Permissão de notificação revogada entre a checagem e o envio.
        }
    }

    fun mostrarLembrete(ctx: Context) {
        criarCanal(ctx)
        // Sem permissão (Android 13+), não há o que mostrar.
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return

        val abrir = Intent(ctx, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            ctx,
            0,
            abrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacao = NotificationCompat.Builder(ctx, CANAL)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle(ctx.getString(R.string.notif_titulo))
            .setContentText(ctx.getString(R.string.notif_texto))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(ctx).notify(ID_LEMBRETE, notificacao)
        } catch (e: SecurityException) {
            // Permissão revogada entre a checagem e o envio.
        }
    }
}
