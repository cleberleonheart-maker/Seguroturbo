package com.seguraturbo.app.util

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

/** Classificação do estado de saúde da bateria. */
enum class EstadoSaudeBateria {
    /** Sistema reporta saúde boa e temperatura normal. */
    OTIMA,

    /** Algum sinal de atenção (temperatura alta ou saúde fria). */
    ATENCAO,

    /** Problema grave reportado pelo sistema (superaquecimento, mortas etc.). */
    CRITICA,

    /** O sistema não informou a saúde. */
    DESCONHECIDA
}

/** Retrato instantâneo da bateria, lido do sistema. */
data class EstadoBateria(
    /** Carga em % (-1 se indisponível). */
    val nivel: Int,
    val carregando: Boolean,
    /** Um dos `BatteryManager.BATTERY_STATUS_*`. */
    val status: Int,
    /** Um dos `BatteryManager.BATTERY_HEALTH_*`. */
    val saude: Int,
    /** Temperatura em °C (null se indisponível). */
    val temperaturaC: Float?,
    val tecnologia: String?,
    /** Contador de carga em µAh (-1 se indisponível). */
    val cargaMicroAh: Int,
    /** Tensão em mV (-1 se indisponível). */
    val tensaoMv: Int,
    /**
     * Corrente média em µA nos últimos segundos (negativa descarregando,
     * positiva carregando; 0 quando o sistema não mede).
     */
    val correnteMediaMicroA: Int = -1
)

/** Picos de temperatura já registrados pelo app (persistidos no DataStore). */
data class HistoricoTemperatura(
    val amostras: Int,
    val max: Float?,
    val maxEm: Long,
    val min: Float?,
    val minEm: Long
) {
    companion object {
        val VAZIO = HistoricoTemperatura(0, null, 0L, null, 0L)
    }
}

/**
 * Saúde da bateria: junta o que o sistema expõe publicamente (nível, status,
 * saúde reportada, temperatura, tecnologia, contador de carga e tensão) com um
 * histórico de picos de temperatura guardado no aparelho.
 *
 * O Android não expõe ciclos de carga nem capacidade de projeto sem permissões
 * de sistema, então a avaliação usa saúde reportada + temperatura — o que dá
 * para saber de forma honesta, sem inventar números.
 */
object SaudeBateria {

    /** Acima disso o calor já danifica a bateria de forma perceptível. */
    const val TEMP_CRITICA = 45f

    /** Acima disso o calor acelera o desgaste. */
    const val TEMP_ATENCAO = 40f

    /** Lê o estado atual da bateria (null se o sistema não informou). */
    fun coletar(ctx: Context): EstadoBateria? {
        val intent = try {
            ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (e: Exception) {
            null
        } ?: return null

        val nivel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val escala = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct = if (nivel >= 0 && escala > 0) nivel * 100 / escala else -1
        val status = intent.getIntExtra(
            BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN
        )
        val saude = intent.getIntExtra(
            BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN
        )
        val tempBruta = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val carga = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: -1
        val corrente = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE) ?: -1

        return EstadoBateria(
            nivel = pct,
            carregando = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            status = status,
            saude = saude,
            temperaturaC = if (tempBruta != Int.MIN_VALUE) tempBruta / 10f else null,
            tecnologia = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY),
            cargaMicroAh = carga,
            tensaoMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1),
            correnteMediaMicroA = corrente
        )
    }

    /**
     * Estimativa honesta de quantos minutos faltam para a bateria zerar (ao
     * descarregar) ou completar (ao carregar), a partir do contador de carga
     * (µAh) e da corrente média medida pelo sistema (µA). Não é um número de
     * laboratório: o sistema só garante a média dos últimos segundos, então
     * valores absurdos (<= 0 ou acima de 2 dias) são descartados como null.
     */
    fun estimarTempoMinutos(cargaMicroAh: Int, correnteMicroA: Int): Int? {
        if (cargaMicroAh <= 0 || correnteMicroA == 0) return null
        val horas = cargaMicroAh.toDouble() / kotlin.math.abs(correnteMicroA)
        val minutos = (horas * 60).toInt()
        if (minutos <= 0 || minutos > 2 * 24 * 60) return null
        return minutos
    }

    /**
     * Classificação pura (testável na JVM) da saúde reportada + temperatura.
     * Os códigos são as constantes `BatteryManager.BATTERY_HEALTH_*`.
     */
    fun classificar(saude: Int, temperaturaC: Float?): EstadoSaudeBateria = when {
        saude == BatteryManager.BATTERY_HEALTH_OVERHEAT -> EstadoSaudeBateria.CRITICA
        saude == BatteryManager.BATTERY_HEALTH_DEAD -> EstadoSaudeBateria.CRITICA
        saude == BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> EstadoSaudeBateria.CRITICA
        saude == BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> EstadoSaudeBateria.CRITICA
        saude == BatteryManager.BATTERY_HEALTH_COLD -> EstadoSaudeBateria.ATENCAO
        temperaturaC != null && temperaturaC >= TEMP_CRITICA -> EstadoSaudeBateria.CRITICA
        temperaturaC != null && temperaturaC >= TEMP_ATENCAO -> EstadoSaudeBateria.ATENCAO
        saude == BatteryManager.BATTERY_HEALTH_GOOD -> EstadoSaudeBateria.OTIMA
        else -> EstadoSaudeBateria.DESCONHECIDA
    }

    /**
     * Incorpora uma nova amostra de temperatura ao histórico (pura). A primeira
     * amostra define máx/mín; depois só atualiza quando batem novos recordes.
     */
    fun mesclarHistorico(
        h: HistoricoTemperatura,
        temp: Float?,
        agora: Long
    ): HistoricoTemperatura {
        if (temp == null) return h
        if (h.amostras == 0 || h.max == null || h.min == null) {
            return HistoricoTemperatura(1, temp, agora, temp, agora)
        }
        val novoMax = if (temp > h.max) temp else h.max
        val novoMin = if (temp < h.min) temp else h.min
        return HistoricoTemperatura(
            amostras = h.amostras + 1,
            max = novoMax,
            maxEm = if (temp > h.max) agora else h.maxEm,
            min = novoMin,
            minEm = if (temp < h.min) agora else h.minEm
        )
    }

    /** Lê o histórico guardado e incorpora a temperatura atual, se houver. */
    fun registrarTemperatura(ctx: Context, estado: EstadoBateria?): HistoricoTemperatura {
        val atual = Preferencias.historicoTemperatura(ctx)
        val novo = mesclarHistorico(atual, estado?.temperaturaC, System.currentTimeMillis())
        if (novo != atual) Preferencias.gravarHistoricoTemperatura(ctx, novo)
        return novo
    }
}