package com.seguraturbo.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.seguraturbo.app.model.HistoricoEntrada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Gera um relatório em HTML com o histórico do app, pronto para abrir no
 * navegador ou compartilhar. Tudo é montado no aparelho, sem enviar nada.
 */
object RelatorioHtml {

    private const val COR_DESTAQUE = "#00A6C8"
    private const val COR_TEXTO = "#10202E"
    private const val COR_MUTED = "#5A6B7A"

    /** Monta o HTML do histórico (mais recente primeiro). */
    internal fun montarHtml(
        ctx: Context,
        titulo: String,
        subtitulo: String,
        entradas: List<HistoricoEntrada>
    ): String {
        val sb = StringBuilder()
        sb.append("<!DOCTYPE html>\n")
        sb.append("<html lang=\"pt-BR\">\n")
        sb.append("<head>\n")
        sb.append("    <meta charset=\"utf-8\">\n")
        sb.append("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
        sb.append("    <title>$titulo</title>\n")
        sb.append("    <style>\n")
        sb.append("        body { font-family: system-ui, sans-serif; background: #f5f7fa; color: $COR_TEXTO; margin: 0; padding: 20px; }\n")
        sb.append("        .container { max-width: 700px; margin: 0 auto; background: #ffffff; border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.08); padding: 24px; }\n")
        sb.append("        header { border-bottom: 4px solid $COR_DESTAQUE; padding-bottom: 12px; margin-bottom: 20px; }\n")
        sb.append("        h1 { margin: 0; font-size: 22px; color: $COR_TEXTO; }\n")
        sb.append("        .subtitulo { color: $COR_MUTED; font-size: 14px; margin-top: 4px; }\n")
        sb.append("        table { width: 100%; border-collapse: collapse; margin-top: 16px; }\n")
        sb.append("        th { text-align: left; font-size: 12px; text-transform: uppercase; color: $COR_MUTED; padding: 8px 6px; border-bottom: 1px solid #e2e8f0; }\n")
        sb.append("        td { font-size: 13px; padding: 8px 6px; border-bottom: 1px solid #f1f5f9; }\n")
        sb.append("        tr:last-child td { border-bottom: none; }\n")
        sb.append("        .tipo-scan { color: #00A6C8; font-weight: 600; }\n")
        .append("        .tipo-limpeza { color: #B8860B; font-weight: 600; }\n")
        sb.append("        .tipo-benchmark { color: #0A8F4D; font-weight: 600; }\n")
        sb.append("        .tipo-turbo { color: #C2183C; font-weight: 600; }\n")
        sb.append("        .vazio { text-align: center; color: $COR_MUTED; padding: 40px; }\n")
        sb.append("        .rodape { margin-top: 24px; padding-top: 12px; border-top: 1px solid #e2e8f0; font-size: 11px; color: $COR_MUTED; }\n")
        sb.append("    </style>\n")
        sb.append("</head>\n")
        sb.append("<body>\n")
        sb.append("    <div class=\"container\">\n")
        sb.append("        <header>\n")
        sb.append("            <h1>$titulo</h1>\n")
        sb.append("            <div class=\"subtitulo\">$subtitulo</div>\n")
        sb.append("        </header>\n")

        if (entradas.isEmpty()) {
            sb.append("        <div class=\"vazio\">Nenhum registro encontrado.</div>\n")
        } else {
            sb.append("        <table>\n")
            sb.append("            <thead><tr>")
            sb.append("<th>Data</th><th>Tipo</th><th>Título</th><th>Detalhe</th>")
            sb.append("</tr></thead>\n")
            sb.append("            <tbody>\n")
            entradas.sortedByDescending { it.data }.forEach { e ->
                sb.append("                <tr>\n")
                sb.append("                    <td>${formatarData(e.data)}</td>\n")
                sb.append("                    <td><span class=\"tipo-${e.tipo.name.toLowerCase()}\">${e.tipo.name}</span></td>\n")
                sb.append("                    <td>${escHtml(e.titulo)}</td>\n")
                sb.append("                    <td>${escHtml(e.detalhe)}</td>\n")
                sb.append("                </tr>\n")
            }
            sb.append("            </tbody>\n")
            sb.append("        </table>\n")
        }

        sb.append("        <div class=\"rodape\">\n")
        sb.append("            SeguroTurbo • Segurança • Desempenho • Benchmark\n")
        sb.append("        </div>\n")
        sb.append("    </div>\n")
        sb.append("</body>\n")
        sb.append("</html>\n")
        return sb.toString()
    }

    private fun formatarData(millis: Long): String {
        return java.text.SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            java.util.Locale.getDefault()
        ).format(java.util.Date(millis))
    }

    private fun escHtml(texto: String): String =
        texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    /** Gera o arquivo HTML no cache (roda fora da main thread). */
    suspend fun gerar(
        ctx: Context,
        titulo: String,
        subtitulo: String,
        entradas: List<HistoricoEntrada>
    ): File? =
        withContext(Dispatchers.IO) {
            val dir = File(ctx.cacheDir, "relatorios").apply { mkdirs() }
            val arquivo = File(dir, "seguraturbo_relatorio.html")
            try {
                arquivo.writeText(montarHtml(ctx, titulo, subtitulo, entradas))
                arquivo
            } catch (e: Exception) {
                null
            }
        }

    /** Gera o HTML e abre o compartilhamento. Retorna false se não deu. */
    suspend fun compartilhar(
        ctx: Context,
        entradas: List<HistoricoEntrada>,
        texto: String
    ): Boolean {
        val arquivo = gerar(
            ctx,
            texto,
            "${entradas.size} registro(s)",
            entradas
        ) ?: return false
        val uri = try {
            FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", arquivo)
        } catch (e: Exception) {
            return false
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, texto)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            ctx.startActivity(
                Intent.createChooser(intent, texto).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }
    }
}
