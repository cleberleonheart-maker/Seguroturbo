package com.seguraturbo.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppsDuplicadosTest {

    @Test
    fun `normalizarNome remove espacos e caixa`() {
        assertEquals("meu app", AppsDuplicados.normalizarNome("  Meu   App  "))
    }

    @Test
    fun `agruparPorNome detecta mesmo nome com pacotes diferentes`() {
        val apps = listOf(
            AppsDuplicados.AppInfo("com.whatsapp", "WhatsApp"),
            AppsDuplicados.AppInfo("com.whatsapp.w4b", "WhatsApp"),
            AppsDuplicados.AppInfo("com.telegram", "Telegram")
        )
        val grupos = AppsDuplicados.agruparPorNome(apps)
        assertEquals(1, grupos.size)
        assertEquals(2, grupos[0].apps.size)
    }

    @Test
    fun `agruparPorNome ignora nomes unicos`() {
        val apps = listOf(
            AppsDuplicados.AppInfo("com.a", "Alpha"),
            AppsDuplicados.AppInfo("com.b", "Beta")
        )
        assertTrue(AppsDuplicados.agruparPorNome(apps).isEmpty())
    }

    @Test
    fun `agruparPorNome ignora pacotes duplicados na entrada`() {
        val apps = listOf(
            AppsDuplicados.AppInfo("com.a", "Alpha"),
            AppsDuplicados.AppInfo("com.a", "Alpha")
        )
        assertTrue(AppsDuplicados.agruparPorNome(apps).isEmpty())
    }

    @Test
    fun `containersInstalados reconhece parallel space`() {
        val apps = listOf(
            AppsDuplicados.AppInfo("com.lbe.parallel.intl", "Parallel Space"),
            AppsDuplicados.AppInfo("com.telegram", "Telegram")
        )
        val c = AppsDuplicados.containersInstalados(apps)
        assertEquals(1, c.size)
        assertEquals("com.lbe.parallel.intl", c[0].pacote)
    }

    @Test
    fun `suspeitos sem sinal retorna vazio`() {
        val apps = listOf(
            AppsDuplicados.AppInfo("com.a", "Alpha"),
            AppsDuplicados.AppInfo("com.b", "Beta")
        )
        val r = AppsDuplicados.suspeitos(apps, temOutroPerfil = false)
        assertFalse(r.temSuspeita)
        assertEquals(0, r.totalDuplicados)
    }

    @Test
    fun `suspeitos sinaliza outro perfil mesmo sem duplicatas`() {
        val r = AppsDuplicados.suspeitos(emptyList(), temOutroPerfil = true)
        assertTrue(r.temSuspeita)
    }
}
