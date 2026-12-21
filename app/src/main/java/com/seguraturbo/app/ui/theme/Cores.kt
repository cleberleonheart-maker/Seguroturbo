package com.seguraturbo.app.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Conjunto de cores de um tema (claro ou escuro). */
data class Paleta(
    val fundo: Color,
    val fundoSuave: Color,
    val superficie: Color,
    val superficieClara: Color,
    val borda: Color,
    val ciano: Color,
    val roxo: Color,
    val verde: Color,
    val amarelo: Color,
    val vermelho: Color,
    val textoClaro: Color,
    val textoCinza: Color
)

private val PALETA_ESCURA = Paleta(
    fundo = Color(0xFF05070A),
    fundoSuave = Color(0xFF0A0F1A),
    superficie = Color(0xFF0F1522),
    superficieClara = Color(0xFF16203A),
    borda = Color(0xFF1E2A3E),
    ciano = Color(0xFF00F2FF),
    roxo = Color(0xFFBC13FE),
    verde = Color(0xFF00FF88),
    amarelo = Color(0xFFFFD600),
    vermelho = Color(0xFFFF0055),
    textoClaro = Color(0xFFE7ECFF),
    textoCinza = Color(0xFFB4C0DE)
)

/**
 * Escuro "AMOLED": fundo e superfícies em preto puro (#000000). Em telas OLED,
 * pixels pretos ficam desligados, economizando bateria. As cores neon seguem iguais.
 */
private val PALETA_AMOLED = PALETA_ESCURA.copy(
    fundo = Color(0xFF000000),
    fundoSuave = Color(0xFF000000),
    superficie = Color(0xFF000000),
    superficieClara = Color(0xFF0A0A0A),
    borda = Color(0xFF1A1A1A)
)

private val PALETA_HYPERGLASS = Paleta(
    fundo = Color(0xFF07111F),
    fundoSuave = Color(0xFF0C1B2D),
    superficie = Color(0xD9102438),
    superficieClara = Color(0xB31A3652),
    borda = Color(0x665BC7FF),
    ciano = Color(0xFF5BE7FF),
    roxo = Color(0xFF8AB4FF),
    verde = Color(0xFF34D399),
    amarelo = Color(0xFFFBBF24),
    vermelho = Color(0xFFFB7185),
    textoClaro = Color(0xFFF2F7FF),
    textoCinza = Color(0xFFA9BCD1)
)

private val PALETA_CLARA = Paleta(
    fundo = Color(0xFFF3F6FC),
    fundoSuave = Color(0xFFFFFFFF),
    superficie = Color(0xFFFFFFFF),
    superficieClara = Color(0xFFEDF1FA),
    borda = Color(0xFFD6DEEE),
    ciano = Color(0xFF0090A8),
    roxo = Color(0xFF8A1FD1),
    verde = Color(0xFF00874B),
    amarelo = Color(0xFFB07900),
    vermelho = Color(0xFFD10043),
    textoClaro = Color(0xFF101828),
    textoCinza = Color(0xFF4A5568)
)

/**
 * Paleta central do app. As cores são expostas por getters que leem um estado
 * observável, então alternar o tema recompõe automaticamente as telas sem
 * precisar trocar cada `Cores.X` espalhado pelo código.
 */
object Cores {

    var escuro by mutableStateOf(true)
        private set

    var amoled by mutableStateOf(false)
        private set

    var hyperglass by mutableStateOf(false)
        private set

    private val p: Paleta
        get() = when {
            hyperglass -> PALETA_HYPERGLASS
            escuro && amoled -> PALETA_AMOLED
            escuro -> PALETA_ESCURA
            else -> PALETA_CLARA
        }

    fun definirTema(temaEscuro: Boolean) {
        escuro = temaEscuro
        amoled = false
        hyperglass = false
    }

    /** Ativa a variação de preto puro (apenas faz efeito no tema escuro). */
    fun definirAmoled(ativo: Boolean) {
        amoled = ativo
        hyperglass = false
    }

    /** Aplica o tema a partir do modo escolhido, seguindo o sistema quando preciso. */
    fun aplicarModo(modo: com.seguraturbo.app.model.TemaModo, sistemaEscuro: Boolean) {
        when (modo) {
            com.seguraturbo.app.model.TemaModo.SISTEMA -> {
                escuro = sistemaEscuro
                amoled = false
                hyperglass = false
            }
            com.seguraturbo.app.model.TemaModo.CLARO -> {
                escuro = false
                amoled = false
                hyperglass = false
            }
            com.seguraturbo.app.model.TemaModo.ESCURO -> {
                escuro = true
                amoled = false
                hyperglass = false
            }
            com.seguraturbo.app.model.TemaModo.AMOLED -> {
                escuro = true
                amoled = true
                hyperglass = false
            }
            com.seguraturbo.app.model.TemaModo.HYPERGLASS -> {
                escuro = true
                amoled = false
                hyperglass = true
            }
        }
    }

    // Fundos
    val Fundo get() = p.fundo
    val FundoSuave get() = p.fundoSuave
    val Superficie get() = p.superficie
    val SuperficieClara get() = p.superficieClara
    val Borda get() = p.borda

    // Neon
    val Ciano get() = p.ciano
    val Roxo get() = p.roxo
    val Verde get() = p.verde
    val Amarelo get() = p.amarelo
    val Vermelho get() = p.vermelho

    // Texto
    val TextoClaro get() = p.textoClaro
    val TextoCinza get() = p.textoCinza

    /** Retorna a cor neon correspondente ao nível de risco da ameaça. */
    fun corPorRisco(risco: String): Color = when (risco) {
        "ALTO" -> Vermelho
        "MÉDIO" -> Amarelo
        else -> Verde
    }

    /** Cor neon correspondente ao nível de risco de um app. */
    fun corPorRiscoApp(risco: com.seguraturbo.app.util.RiscoApp): Color = when (risco) {
        com.seguraturbo.app.util.RiscoApp.ALTO -> Vermelho
        com.seguraturbo.app.util.RiscoApp.MEDIO -> Amarelo
        com.seguraturbo.app.util.RiscoApp.BAIXO -> Ciano
        com.seguraturbo.app.util.RiscoApp.NENHUM -> Verde
    }

    /** Cor de destaque conforme a pontuação de segurança (0–100). */
    fun corPorScore(score: Int): Color = when {
        score >= 80 -> Verde
        score >= 50 -> Amarelo
        else -> Vermelho
    }
}
