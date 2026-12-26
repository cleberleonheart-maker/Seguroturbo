package com.seguraturbo.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seguraturbo.app.R
import com.seguraturbo.app.ui.theme.Cores
import com.seguraturbo.app.util.AcoesSistema
import com.seguraturbo.app.util.AppComPermissoes
import com.seguraturbo.app.util.AuditoriaPermissoes
import com.seguraturbo.app.util.InventarioCsv
import com.seguraturbo.app.util.RiscoApp
import kotlinx.coroutines.launch

/**
 * Diálogo de auditoria de permissões: mostra um resumo por permissão e a lista
 * de apps com acesso sensível concedido (câmera, microfone, localização, SMS,
 * contatos etc.). A análise roda fora da thread principal ao abrir o diálogo.
 */
@Composable
fun PermissoesDialog(onFechar: () -> Unit) {
    val ctx = LocalContext.current
    var carregando by remember { mutableStateOf(true) }
    var apps by remember { mutableStateOf<List<AppComPermissoes>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        apps = AuditoriaPermissoes.listar(ctx)
        carregando = false
    }

    AlertDialog(
        onDismissRequest = onFechar,
        containerColor = Cores.Superficie,
        title = {
            Text(
                stringResource(R.string.perm_titulo),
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
                when {
                    carregando -> Text(
                        stringResource(R.string.perm_carregando),
                        color = Cores.TextoCinza,
                        fontSize = 14.sp
                    )
                    apps.isEmpty() -> Text(
                        stringResource(R.string.perm_vazio),
                        color = Cores.Verde,
                        fontSize = 14.sp
                    )
                    else -> {
                        Text(
                            stringResource(R.string.perm_resumo),
                            color = Cores.Ciano,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        AuditoriaPermissoes.resumo(apps).forEach { (grupo, quantidade) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(grupo.rotuloRes),
                                    color = Cores.TextoClaro,
                                    fontSize = 13.sp
                                )
                                SeloStatus(
                                    stringResource(R.string.perm_contagem, quantidade),
                                    Cores.Ciano
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.perm_risco_resumo),
                            color = Cores.Ciano,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        AuditoriaPermissoes.resumoRisco(apps).forEach { (risco, quantidade) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(rotuloRisco(risco)),
                                    color = Cores.TextoClaro,
                                    fontSize = 13.sp
                                )
                                SeloStatus(
                                    stringResource(R.string.perm_contagem, quantidade),
                                    Cores.corPorRiscoApp(risco)
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.perm_apps),
                            color = Cores.Ciano,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        apps.sortedByDescending { AuditoriaPermissoes.riscoDe(it).peso }
                            .forEach { app ->
                            val risco = AuditoriaPermissoes.riscoDe(app)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        app.nome,
                                        color = Cores.TextoClaro,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SeloStatus(
                                        stringResource(rotuloRisco(risco)),
                                        Cores.corPorRiscoApp(risco)
                                    )
                                }
                                Text(
                                    app.grupos.joinToString(" · ") { ctx.getString(it.rotuloRes) },
                                    color = Cores.TextoCinza,
                                    fontSize = 11.sp
                                )
                                if (app.temInternet) {
                                    Text(
                                        stringResource(R.string.perm_risco_internet),
                                        color = Cores.TextoCinza,
                                        fontSize = 10.sp
                                    )
                                }
                                TextButton(onClick = { AcoesSistema.abrirPermissoesApp(ctx, app.pacote) }) {
                                    Text(
                                        stringResource(R.string.perm_revogar),
                                        color = Cores.Ciano,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.perm_aviso),
                            color = Cores.TextoCinza,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!carregando && apps.isNotEmpty()) {
                    TextButton(onClick = {
                        scope.launch {
                            val ok = InventarioCsv.compartilhar(
                                ctx,
                                apps,
                                rotulo = { ctx.getString(it.rotuloRes) },
                                texto = ctx.getString(R.string.perm_exportar_texto)
                            )
                            if (!ok) {
                                Toast.makeText(ctx, R.string.relatorio_erro, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) {
                        Text(
                            stringResource(R.string.perm_exportar),
                            color = Cores.Verde,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                TextButton(onClick = onFechar) {
                    Text(
                        stringResource(R.string.perm_fechar),
                        color = Cores.Ciano,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    )
}

/** Rótulo traduzível de um nível de risco de app. */
@androidx.annotation.StringRes
private fun rotuloRisco(risco: RiscoApp): Int = when (risco) {
    RiscoApp.ALTO -> R.string.perm_risco_alto
    RiscoApp.MEDIO -> R.string.perm_risco_medio
    RiscoApp.BAIXO -> R.string.perm_risco_baixo
    RiscoApp.NENHUM -> R.string.perm_risco_baixo
}
