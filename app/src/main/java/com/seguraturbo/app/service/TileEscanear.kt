package com.seguraturbo.app.service

import android.content.Intent
import android.service.quicksettings.TileService
import com.seguraturbo.app.MainActivity

/**
 * Tile do Quick Settings (barra de notificações): abre o app na tela de
 * Segurança e dispara a varredura. Reusa o mesmo contrato dos atalhos do ícone
 * (extras "tela" e "acao"), consumido pela SegurancaScreen — nada de lógica
 * nova, só mais uma porta de entrada.
 */
class TileEscanear : TileService() {

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra("tela", "seguranca")
            putExtra("acao", "escanear")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivityAndCollapse(intent)
    }
}