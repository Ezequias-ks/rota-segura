package br.com.kiastech.rotasegura.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotorRegrasTest {

    private fun parametrosPadrao() = ParametrosAvaliacao(
        configVeiculo = ConfiguracaoCombustivelVeiculo(
            precoCombustivelCentavos = 600, // R$ 6,00/L
            consumoKmPorLitro = 10.0,      // R$ 0,60/km
            minimoLiquidoPorKmCentavos = 180,
            minimoLiquidoPorHoraCentavos = 3000,
        ),
        minimoCorridaCentavos = 800,
        distanciaMaximaKm = 30.0,
    )

    @Test
    fun descontaCombustivelEClassificaCorridaLucrativaComoVerde() {
        val oferta = OfertaBrasilDetectada(
            pacoteApp = "com.ubercab.driver",
            valorBrutoCentavos = 3000, // R$ 30,00
            gorjetaCentavos = null,
            distanciaEmbarqueKm = 2.0,
            distanciaTrajetoKm = 8.0,
            distanciaTotalKm = 10.0,   // 10 km -> R$ 6,00 combustível -> R$ 24,00 líquido (R$ 2,40/km)
            duracaoMinutos = 30.0,     // R$ 48,00/h líquido
            textosBrutos = listOf("R$ 30,00", "Av. Oceânica, Barra"),
            enderecosDetectados = listOf("Av. Oceânica, Barra"),
        )

        val avaliada = MotorRegras.avaliar(oferta, parametrosPadrao(), emptyList())

        assertEquals(600, avaliada.custoCombustivelCentavos)
        assertEquals(2400, avaliada.lucroLiquidoCentavos)
        assertEquals(240, avaliada.liquidoPorKmCentavos)
        assertEquals(4800, avaliada.liquidoPorHoraCentavos)
        assertEquals(VereditoRota.VERDE, avaliada.veredito)
    }

    @Test
    fun zonaRiscoCriticaSobrepoeCorridaDeAltoValor() {
        val oferta = OfertaBrasilDetectada(
            pacoteApp = "com.ubercab.driver",
            valorBrutoCentavos = 15000, // R$ 150,00
            gorjetaCentavos = null,
            distanciaEmbarqueKm = 1.0,
            distanciaTrajetoKm = 9.0,
            distanciaTotalKm = 10.0,
            duracaoMinutos = 20.0,
            textosBrutos = listOf("R$ 150,00", "Rua do Beco Perigoso, 50"),
            enderecosDetectados = listOf("Rua do Beco Perigoso, 50"),
        )

        val zonaCritica = ZonaRisco(
            id = 10L,
            uuidZonaLocal = "z10",
            termoOuNome = "Beco Perigoso",
            textoNormalizado = "beco perigoso",
            tipoCorrespondencia = TipoCorrespondencia.PALAVRA_CHAVE,
            nivelRisco = NivelRisco.EVITAR_CRITICO,
            cidadeUf = "Salvador/BA",
            ativo = true,
            atualizadoEm = 1000L,
            sincronizado = true,
        )

        val avaliada = MotorRegras.avaliar(oferta, parametrosPadrao(), listOf(zonaCritica))

        assertTrue(avaliada.temRiscoCritico)
        assertEquals(VereditoRota.VERMELHO, avaliada.veredito)
    }
}
