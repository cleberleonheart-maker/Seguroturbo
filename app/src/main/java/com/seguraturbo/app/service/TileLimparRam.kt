package com.seguraturbo.app.service

import android.content.Intent
import android.service.quicksettings.TileService
import com.seguraturbo.app.MainActivity

/**
 * Tile do Quick Settings (barra de notificações): abre o app na tela do
 * Game Turbo e dispara a limpeza de RAM. Reusa o mesmo contrato dos atalhos
 * do ícone (extras "tela" e "acao"), consumido pela GameTurboScreen.
 */
class TileLimparRam : TileService() {

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra("tela", "game_turbo")
            putExtra("acao", "limpar_ram")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivityAndCollapse(intent)
    }
}