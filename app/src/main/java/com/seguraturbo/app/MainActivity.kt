package com.seguraturbo.app

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.seguraturbo.app.ui.MainScreen
import com.seguraturbo.app.ui.onboarding.OnboardingScreen
import com.seguraturbo.app.ui.splash.SplashScreen
import com.seguraturbo.app.ui.theme.Aparencia
import com.seguraturbo.app.ui.theme.Cores
import com.seguraturbo.app.ui.theme.SeguroTurboTheme
import com.seguraturbo.app.util.Agendador
import com.seguraturbo.app.util.AgendadorAtualizacao
import com.seguraturbo.app.util.Armazenamento
import com.seguraturbo.app.util.AtalhoAcao
import com.seguraturbo.app.util.AtalhoPendente
import com.seguraturbo.app.util.AtalhosJogos
import com.seguraturbo.app.util.Notificacoes
import com.seguraturbo.app.util.Preferencias
import com.seguraturbo.app.util.AcoesSistema
import com.seguraturbo.app.util.PerfisJogosStore
import com.seguraturbo.app.util.ModoConcentracao
import com.seguraturbo.app.util.BloqueioTela
import com.seguraturbo.app.util.ResultadoTrocaSim
import com.seguraturbo.app.util.TrocaSimDetector
import com.seguraturbo.app.service.PermissaoSobreposicao
import com.seguraturbo.app.service.ServicoBarraJogo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    /** Aba a abrir (0 = Segurança). Pode ser alterada por atalhos via onNewIntent. */
    private val abaInicial = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Aplica o tema e o tamanho da fonte salvos antes de desenhar.
        val modoTema = Preferencias.temaModo(this)
        Aparencia.temaModo = modoTema
        val sistemaEscuro =
            (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        Cores.aplicarModo(modoTema, sistemaEscuro)
        Aparencia.escalaFonte = Preferencias.escalaFonte(this)
        Aparencia.materialYou = Preferencias.materialYouAtivo(this)
        try { Preferencias.aplicarEconomiaSeBaixa(this) } catch (_: Exception) {}

        // Prepara os canais de notificação e mantém os agendamentos coerentes.
        Notificacoes.criarCanal(this)
        if (Preferencias.lembreteAtivo(this)) {
            Agendador.agendar(this)
        } else {
            Agendador.cancelar(this)
        }
        if (Preferencias.atualizacaoAutomatica(this)) {
            Notificacoes.criarCanalAtualizacao(this)
            AgendadorAtualizacao.agendar(this)
        } else {
            AgendadorAtualizacao.cancelar(this)
        }
        try { if (Preferencias.dndAgendadoAtivo(this)) com.seguraturbo.app.util.DndAgendador.agendar(this) } catch (_: Exception) {}

        // Verifica a troca de SIM (proteção anti-roubo) ao abrir o app.
        if (Preferencias.protecaoSimAtiva(this)) {
            lifecycleScope.launch {
                val resultado = withContext(Dispatchers.IO) {
                    runCatching { TrocaSimDetector.verificar(this@MainActivity) }.getOrNull()
                }
                if (resultado == ResultadoTrocaSim.TROCADO) {
                    Notificacoes.mostrarTrocaSim(this@MainActivity)
                }
            }
        }

        abaInicial.value = abaDe(intent)
        AtalhoPendente.acao = AtalhoAcao.de(intent.getStringExtra("acao"))
        try { AtalhosJogos.sincronizar(this) } catch (_: Exception) {}

        setContent {
            SeguroTurboTheme {
                val contexto = this@MainActivity
                var mostrarSplash by rememberSaveable { mutableStateOf(true) }
                var mostrarOnboarding by rememberSaveable {
                    mutableStateOf(!Preferencias.onboardingVisto(contexto))
                }
                LaunchedEffect(Unit) {
                    delay(1600)
                    mostrarSplash = false
                }
                val tela = when {
                    mostrarSplash -> "splash"
                    mostrarOnboarding -> "onboarding"
                    else -> "app"
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Crossfade(targetState = tela, label = "fluxo") { atual ->
                        when (atual) {
                            "splash" -> SplashScreen()
                            "onboarding" -> OnboardingScreen(
                                onConcluir = {
                                    Preferencias.definirOnboardingVisto(contexto, true)
                                    mostrarOnboarding = false
                                }
                            )
                            else -> MainScreen(abaInicial = abaInicial.value)
                        }
                    }
                }
            }
        }

        window.decorView.post { tratarAtalhoJogo(intent) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        abaInicial.value = abaDe(intent)
        AtalhoPendente.acao = AtalhoAcao.de(intent.getStringExtra("acao"))
        tratarAtalhoJogo(intent)
    }

    override fun onResume() {
        super.onResume()
        // Ao voltar para o app, a bateria pode ter mudado: aplica ou devolve o
        // modo economia automático conforme o estado guardado.
        try { Preferencias.aplicarEconomiaSeBaixa(this) } catch (_: Exception) {}
    }

    override fun onStop() {
        super.onStop()
        // Garante que a última alteração de preferências já está no disco.
        lifecycleScope.launch { Armazenamento.sincronizar() }
    }

    /**
     * Abre o jogo de um atalho dinâmico, aplicando o perfil salvo (barra do Game
     * Turbo, Não Perturbe e bloqueio de tela).
     */
    private fun tratarAtalhoJogo(intent: Intent?) {
        val pacote = intent?.getStringExtra("jogo") ?: return
        intent.removeExtra("jogo")
        val perfil = PerfisJogosStore.obter(this, pacote)
        val fixar = perfil?.travaTela == true
        if (perfil?.naoPerturbe == true) ModoConcentracao.ativar(this)
        if (fixar) BloqueioTela.fixar(this)
        if (perfil?.barraJogo != false && PermissaoSobreposicao.podeDesenhar(this)) {
            ServicoBarraJogo.iniciar(this, pacote)
        }
        val abriu = AcoesSistema.abrirApp(this, pacote, noMesmoTask = fixar)
        if (!abriu && fixar) BloqueioTela.desfixar(this)
    }

    /** Converte o extra "tela" dos atalhos na aba correspondente. */
    private fun abaDe(intent: Intent?): Int = when (intent?.getStringExtra("tela")) {
        "game_turbo" -> 1
        "benchmark" -> 2
        "bateria" -> 3
        else -> 0
    }
}
