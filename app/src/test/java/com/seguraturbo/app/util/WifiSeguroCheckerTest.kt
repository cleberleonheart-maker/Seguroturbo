package com.seguraturbo.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Testes da classificação de segurança das redes Wi‑Fi (funções puras). */
class WifiSeguroCheckerTest {

    @Test
    fun capabilitiesAbertaNaoTemMarcadorDeCriptografia() {
        assertEquals(SeguridadRede.ABERTA, WifiSeguroChecker.classificarDeCapabilities("[ESS]"))
        assertEquals(SeguridadRede.ABERTA, WifiSeguroChecker.classificarDeCapabilities(""))
    }

    @Test
    fun capabilitiesWepEhFraqueza() {
        assertEquals(SeguridadRede.WEP, WifiSeguroChecker.classificarDeCapabilities("[ESS] WEP"))
    }

    @Test
    fun capabilitiesWpa2ComTkipEhFraca() {
        assertEquals(
            SeguridadRede.FRACA,
            WifiSeguroChecker.classificarDeCapabilities("[ESS] WPA-PSK-TKIP")
        )
    }

    @Test
    fun capabilitiesWpa2ComCcmpEhBoa() {
        assertEquals(
            SeguridadRede.BOA,
            WifiSeguroChecker.classificarDeCapabilities("[ESS] WPA2-PSK CCMP-128")
        )
    }

    @Test
    fun capabilitiesWpa3EhForte() {
        assertEquals(
            SeguridadRede.FORTE,
            WifiSeguroChecker.classificarDeCapabilities("[ESS] WPA3-SAE CCMP-256")
        )
    }

    @Test
    fun capabilitiesEnterpriseEhBoa() {
        assertEquals(
            SeguridadRede.BOA,
            WifiSeguroChecker.classificarDeCapabilities("[ESS] WPA-EAP AES-128")
        )
    }

    @Test
    fun capabilitiesDesconhecidaSemInformacao() {
        assertEquals(SeguridadRede.DESCONHECIDA, WifiSeguroChecker.classificarDeCapabilities(null))
    }

    @Test
    fun configSemNadaConfiguradoEhAberta() {
        assertEquals(
            SeguridadRede.ABERTA,
            WifiSeguroChecker.classificarDeConfig(false, false, false, false)
        )
    }

    @Test
    fun configComChavesWepEhWep() {
        assertEquals(
            SeguridadRede.WEP,
            WifiSeguroChecker.classificarDeConfig(true, false, false, false)
        )
    }

    @Test
    fun configWepPrevaleSobrePsk() {
        assertEquals(
            SeguridadRede.WEP,
            WifiSeguroChecker.classificarDeConfig(true, true, false, true)
        )
    }

    @Test
    fun configComPskEhBoa() {
        assertEquals(
            SeguridadRede.BOA,
            WifiSeguroChecker.classificarDeConfig(false, true, false, true)
        )
    }

    @Test
    fun configEnterpriseEhBoa() {
        assertEquals(
            SeguridadRede.BOA,
            WifiSeguroChecker.classificarDeConfig(false, false, true, true)
        )
    }

    @Test
    fun configComGerenciamentoDeChavesEhBoa() {
        assertEquals(
            SeguridadRede.BOA,
            WifiSeguroChecker.classificarDeConfig(false, false, false, true)
        )
    }

    @Test
    fun tipoSistemaAbertaEhAberta() {
        assertEquals(
            SeguridadRede.ABERTA,
            WifiSeguroChecker.segurancaPorTipo(android.net.wifi.WifiInfo.SECURITY_TYPE_OPEN)
        )
    }

    @Test
    fun tipoSistemaWepEhWep() {
        // WifiInfo não expõe a constante WEP, mas o valor 1 é o mesmo de
        // WifiConfiguration.SECURITY_TYPE_WEP.
        assertEquals(
            SeguridadRede.WEP,
            WifiSeguroChecker.segurancaPorTipo(android.net.wifi.WifiConfiguration.SECURITY_TYPE_WEP)
        )
    }

    @Test
    fun tipoSistemaPskEhBoa() {
        assertEquals(
            SeguridadRede.BOA,
            WifiSeguroChecker.segurancaPorTipo(android.net.wifi.WifiInfo.SECURITY_TYPE_PSK)
        )
    }

    @Test
    fun tipoSistemaSaeEhForte() {
        assertEquals(
            SeguridadRede.FORTE,
            WifiSeguroChecker.segurancaPorTipo(android.net.wifi.WifiInfo.SECURITY_TYPE_SAE)
        )
    }

    @Test
    fun tipoSistemaDesconhecidoRetornaNull() {
        assertEquals(
            null,
            WifiSeguroChecker.segurancaPorTipo(android.net.wifi.WifiInfo.SECURITY_TYPE_UNKNOWN)
        )
    }
}