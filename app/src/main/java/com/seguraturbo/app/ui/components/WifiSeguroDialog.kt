package com.seguraturbo.app.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.location.LocationManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import com.seguraturbo.app.R
import com.seguraturbo.app.ui.theme.Cores
import com.seguraturbo.app.util.RedeWifi
import com.seguraturbo.app.util.SeguridadRede
import com.seguraturbo.app.util.WifiSeguroChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Verificador de Wi‑Fi seguro: mostra a criptografia da rede atual, das redes
 * salvas e (opcional) das redes próximas, sinalizando redes abertas e WEP.
 * Tudo lido das APIs do sistema; nenhum dado de rede sai do aparelho.
 */
@Composable
fun WifiSeguroDialog(onFechar: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var redeAtual by remember { mutableStateOf<RedeWifi?>(null) }
    var salvas by remember { mutableStateOf<List<RedeWifi>>(emptyList()) }
    var proximas by remember { mutableStateOf<List<RedeWifi>?>(null) }
    var escaneando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        val (atual, listasSalvas) = withContext(Dispatchers.IO) {
            WifiSeguroChecker.redeAtual(ctx) to WifiSeguroChecker.redesSalvas(ctx)
        }
        redeAtual = atual
        salvas = listasSalvas
    }

    fun pedirPermissaoEscan() {
        val activity = ctx as? Activity ?: run {
            aviso = R.string.wifi_sem_activity
            return
        }
        val permissoes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        ActivityCompat.requestPermissions(activity, permissoes, 42)
        aviso = R.string.wifi_permissao_pendente
    }

    fun escanear() {
        if (escaneando) return
        if (!WifiSeguroChecker.podeEscanar(ctx)) {
            pedirPermissaoEscan()
            return
        }
        if (!servicosLocalizacaoLigados(ctx)) {
            aviso = R.string.wifi_localizacao_desligada
            return
        }
        aviso = null
        escaneando = true
        scope.launch {
            val resultado = withContext(Dispatchers.IO) {
                WifiSeguroChecker.escanearEListar(ctx)
            }
            proximas = resultado
            escaneando = false
        }
    }

    AlertDialog(
        onDismissRequest = onFechar,
        containerColor = Cores.Superficie,
        title = {
            Text(
                stringResource(R.string.wifi_titulo),
                color = Cores.Ciano,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SecaoRede(
                    titulo = R.string.wifi_atual,
                    rede = redeAtual,
                    vazio = R.string.wifi_sem_rede_atual
                )

                Spacer(Modifier.height(14.dp))
                TituloSecao(stringResource(R.string.wifi_salvas))
                Spacer(Modifier.height(6.dp))
                if (salvas.isEmpty()) {
                    Text(
                        stringResource(R.string.wifi_sem_salvas),
                        color = Cores.TextoCinza,
                        fontSize = 13.sp
                    )
                } else {
                    salvas.forEach { rede -> LinhaRede(rede) }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TituloSecao(stringResource(R.string.wifi_proximas))
                    TextButton(
                        onClick = { escanear() },
                        enabled = !escaneando
                    ) {
                        Text(
                            stringResource(
                                if (escaneando) R.string.wifi_escaneando else R.string.wifi_escanear
                            ),
                            color = Cores.Ciano,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                aviso?.let { recurso ->
                    Text(
                        stringResource(recurso),
                        color = Cores.Amarelo,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(6.dp))
                }
                when {
                    escaneando -> Text(
                        stringResource(R.string.wifi_escaneando),
                        color = Cores.TextoCinza,
                        fontSize = 13.sp
                    )
                    proximas == null -> Text(
                        stringResource(R.string.wifi_proximas_dica),
                        color = Cores.TextoCinza,
                        fontSize = 13.sp
                    )
                    proximas!!.isEmpty() -> Text(
                        stringResource(R.string.wifi_sem_resultado),
                        color = Cores.TextoCinza,
                        fontSize = 13.sp
                    )
                    else -> proximas!!.forEach { rede -> LinhaRede(rede, mostrarSinal = true) }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.wifi_aviso),
                    color = Cores.TextoCinza,
                    fontSize = 10.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onFechar) {
                Text(
                    stringResource(R.string.wifi_fechar),
                    color = Cores.Ciano,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun SecaoRede(titulo: Int, rede: RedeWifi?, vazio: Int) {
    TituloSecao(stringResource(titulo))
    Spacer(Modifier.height(6.dp))
    if (rede == null) {
        Text(
            stringResource(vazio),
            color = Cores.TextoCinza,
            fontSize = 13.sp
        )
    } else {
        LinhaRede(rede)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(dicaSeguranca(rede.seguranca)),
            color = corSeguranca(rede.seguranca),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun LinhaRede(rede: RedeWifi, mostrarSinal: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                rede.nome ?: stringResource(R.string.wifi_ssid_oculto),
                color = Cores.TextoClaro,
                fontSize = 13.sp
            )
            if (mostrarSinal && rede.nivelSinal != null) {
                Text(
                    stringResource(R.string.wifi_sinal, rede.nivelSinal),
                    color = Cores.TextoCinza,
                    fontSize = 10.sp
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        SeloStatus(stringResource(rotuloSeguranca(rede.seguranca)), corSeguranca(rede.seguranca))
    }
}

@androidx.annotation.StringRes
private fun rotuloSeguranca(seguranca: SeguridadRede): Int = when (seguranca) {
    SeguridadRede.ABERTA -> R.string.wifi_seg_aberta
    SeguridadRede.WEP -> R.string.wifi_seg_wep
    SeguridadRede.FRACA -> R.string.wifi_seg_fraca
    SeguridadRede.BOA -> R.string.wifi_seg_boa
    SeguridadRede.FORTE -> R.string.wifi_seg_forte
    SeguridadRede.DESCONHECIDA -> R.string.wifi_seg_desconhecida
}

@androidx.annotation.StringRes
private fun dicaSeguranca(seguranca: SeguridadRede): Int = when (seguranca) {
    SeguridadRede.ABERTA -> R.string.wifi_dica_aberta
    SeguridadRede.WEP -> R.string.wifi_dica_wep
    SeguridadRede.FRACA -> R.string.wifi_dica_fraca
    SeguridadRede.BOA -> R.string.wifi_dica_boa
    SeguridadRede.FORTE -> R.string.wifi_dica_forte
    SeguridadRede.DESCONHECIDA -> R.string.wifi_dica_desconhecida
}

@Composable
private fun corSeguranca(seguranca: SeguridadRede): Color = when (seguranca) {
    SeguridadRede.ABERTA, SeguridadRede.WEP -> Cores.Vermelho
    SeguridadRede.FRACA -> Cores.Amarelo
    SeguridadRede.BOA -> Cores.Verde
    SeguridadRede.FORTE -> Cores.Ciano
    SeguridadRede.DESCONHECIDA -> Cores.TextoCinza
}

private fun servicosLocalizacaoLigados(ctx: Context): Boolean = try {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
} catch (e: Exception) {
    true // na dúvida, deixa tentar
}