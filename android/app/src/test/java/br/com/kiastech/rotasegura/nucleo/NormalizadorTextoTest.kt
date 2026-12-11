package br.com.kiastech.rotasegura.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NormalizadorTextoTest {

    @Test
    fun removeAcentosECaixaAlta() {
        assertEquals("sao caetano do sul - centro", NormalizadorTexto.normalizar("  São Caetano do Sul - CENTRO  "))
        assertEquals("aguas claras", NormalizadorTexto.normalizar("Águas Claras"))
    }

    @Test
    fun correspondeZonaComPalavraChaveERuaExata() {
        val zonaBairro = ZonaRisco(
            id = 1L,
            uuidZonaLocal = "u1",
            termoOuNome = "Águas Claras",
            textoNormalizado = "aguas claras",
            tipoCorrespondencia = TipoCorrespondencia.BAIRRO,
            nivelRisco = NivelRisco.EVITAR_CRITICO,
            cidadeUf = "Salvador/BA",
            ativo = true,
            atualizadoEm = 1000L,
            sincronizado = false,
        )

        assertTrue(NormalizadorTexto.correspondeZona("embarque: aguas claras, salvador", zonaBairro))
        assertFalse(NormalizadorTexto.correspondeZona("av paralela, salvador", zonaBairro))
    }

    @Test
    fun palavraChaveCurtaExigeFronteiraDePalavra() {
        val zonaCurta = ZonaRisco(
            id = 2L,
            uuidZonaLocal = "u2",
            termoOuNome = "Sul",
            textoNormalizado = "sul",
            tipoCorrespondencia = TipoCorrespondencia.PALAVRA_CHAVE,
            nivelRisco = NivelRisco.ATENCAO,
            cidadeUf = "",
            ativo = true,
            atualizadoEm = 1000L,
            sincronizado = false,
        )

        assertTrue(NormalizadorTexto.correspondeZona("zona sul", zonaCurta))
        assertFalse(NormalizadorTexto.correspondeZona("consulta medica", zonaCurta))
    }
}
