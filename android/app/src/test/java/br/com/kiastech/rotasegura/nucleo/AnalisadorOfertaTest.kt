package br.com.kiastech.rotasegura.nucleo

import android.graphics.Rect
import app.gigflow.driver.OfferParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AnalisadorOfertaTest {

    @Test
    fun extraiOfertaBrasileiraComVirgulaEMetros() {
        val nos = listOf(
            OfferParser.FlatNode("R$ 24,50", Rect(20, 100, 300, 150), clickable = false),
            OfferParser.FlatNode("800 m até você", Rect(20, 160, 300, 200), clickable = false),
            OfferParser.FlatNode("7,2 km viagem", Rect(20, 210, 300, 250), clickable = false),
            OfferParser.FlatNode("18 min", Rect(20, 260, 200, 300), clickable = false),
            OfferParser.FlatNode("Rua das Hortênsias, Pituba", Rect(20, 310, 400, 360), clickable = false),
            OfferParser.FlatNode("Aceitar", Rect(20, 400, 400, 460), clickable = true),
        )

        val oferta = AnalisadorOferta.analisar("com.ubercab.driver", nos)
        assertNotNull(oferta)
        oferta!!

        assertEquals(2450, oferta.valorBrutoCentavos)
        assertEquals(0.8, oferta.distanciaEmbarqueKm!!, 0.05)
        assertEquals(7.2, oferta.distanciaTrajetoKm!!, 0.05)
        assertEquals(8.0, oferta.distanciaTotalKm!!, 0.05)
        assertEquals(18.0, oferta.duracaoMinutos!!, 0.01)
        assertEquals("R$", oferta.simboloMoeda)
    }
}
