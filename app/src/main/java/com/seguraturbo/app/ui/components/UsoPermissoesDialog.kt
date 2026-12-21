package com.seguraturbo.app.ui.components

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
import com.seguraturbo.app.util.AuditoriaUsoAppOps
import com.seguraturbo.app.util.EstadoAppOps
import com.seguraturbo.app.util.UsoPermissaoApp

/**
 * Diálogo de auditoria de uso via AppOps: mostra, grupo de permissão por
 * grupo, quais apps o sistema deixa usar câmera, microfone, localização etc.
 * agora — incluindo os casos em que o sistema bloqueia ou ignora o uso mesmo
 * com a permissão concedida. A análise roda fora da thread principal.
 */
@Composable
fun UsoPermissoesDialog(onFechar: () -> Unit) {
    val ctx = LocalContext.current
    var carregando by remember { mutableStateOf(true) }
    var entradas by remember { mutableStateOf<List<UsoPermissaoApp>>(emptyList()) }

    LaunchedEffect(Unit) {
        entradas = AuditoriaUsoAppOps.listar(ctx)
        carregando = false
    }

    AlertDialog(
        onDismissRequest = onFechar,
        containerColor = Cores.Superficie,
        title = {
            Text(
                stringResource(R.string.uso_titulo),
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
                        stringResource(R.string.uso_carregando),
                        color = Cores.TextoCinza,
                        fontSize = 14.sp
                    )
                    entradas.isEmpty() -> Text(
                        stringResource(R.string.uso_vazio),
                        color = Cores.Verde,
                        fontSize = 14.sp
                    )
                    else -> {
                        Text(
                            stringResource(R.string.uso_resumo),
                            color = Cores.Ciano,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        AuditoriaUsoAppOps.resumo(entradas).forEach { resumo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(resumo.grupo.rotuloRes),
                                    color = Cores.TextoClaro,
                                    fontSize = 13.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (resumo.liberados > 0) {
                                        SeloStatus(
                                            stringResource(R.string.uso_liberados, resumo.liberados),
                                            Cores.Ciano
                                        )
                                    }
                                    if (resumo.bloqueados > 0) {
                                        SeloStatus(
                                            stringResource(R.string.uso_bloqueados, resumo.bloqueados),
                                            Cores.Verde
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.uso_apps),
                            color = Cores.Ciano,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        entradas
                            .sortedWith(
                                compareByDescending<UsoPermissaoApp> { it.estado.peso }
                                    .thenBy { it.nome.lowercase() }
                            )
                            .forEach { entrada ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            entrada.nome,
                                            color = Cores.TextoClaro,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            stringResource(entrada.grupo.rotuloRes),
                                            color = Cores.TextoCinza,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    SeloStatus(
                                        stringResource(rotuloEstado(entrada.estado)),
                                        corEstado(entrada.estado)
                                    )
                                }
                            }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.uso_aviso),
                            color = Cores.TextoCinza,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onFechar) {
                Text(
                    stringResource(R.string.perm_fechar),
                    color = Cores.Ciano,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@androidx.annotation.StringRes
private fun rotuloEstado(estado: EstadoAppOps): Int = when (estado) {
    EstadoAppOps.LIBERADO -> R.string.uso_liberado
    EstadoAppOps.BLOQUEADO -> R.string.uso_bloqueado
    EstadoAppOps.IGNORADO -> R.string.uso_ignorado
    EstadoAppOps.PADRAO_CONCEDIDA -> R.string.uso_padrao
    EstadoAppOps.PADRAO_NEGADA -> R.string.uso_padrao
}

@Composable
private fun corEstado(estado: EstadoAppOps) = when (estado) {
    EstadoAppOps.LIBERADO -> Cores.Amarelo
    EstadoAppOps.BLOQUEADO -> Cores.Verde
    EstadoAppOps.IGNORADO -> Cores.TextoCinza
    EstadoAppOps.PADRAO_CONCEDIDA -> Cores.Ciano
    EstadoAppOps.PADRAO_NEGADA -> Cores.TextoCinza
}