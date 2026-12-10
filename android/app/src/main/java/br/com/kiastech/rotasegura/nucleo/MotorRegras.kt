package br.com.kiastech.rotasegura.nucleo

import kotlin.math.roundToInt

/**
 * Motor de avaliação financeira e de segurança do Rota Segura.
 *
 * Regra absoluta: a detecção de área de risco tem prioridade máxima sobre
 * qualquer métrica financeira — uma corrida com endereço em zona crítica
 * recebe veredito VERMELHO mesmo quando o pagamento por km/h é alto.
 */
object MotorRegras {

    fun avaliar(
        oferta: OfertaBrasilDetectada,
        parametros: ParametrosAvaliacao,
        zonasAtivas: List<ZonaRisco>,
        minimoKmPersonalizadoCentavos: Int? = null,
    ): OfertaAvaliadaRota {
        val riscosDetectados = detectarRiscos(oferta, zonasAtivas)
        val temRiscoCritico = riscosDetectados.any { it.zona.nivelRisco == NivelRisco.EVITAR_CRITICO }
        val temRiscoAtencao = riscosDetectados.any { it.zona.nivelRisco == NivelRisco.ATENCAO }

        val distanciaKm = oferta.distanciaTotalKm ?: oferta.distanciaTrajetoKm ?: oferta.distanciaEmbarqueKm
        val config = parametros.configVeiculo

        val custoCombustivelCentavos = if (distanciaKm != null && distanciaKm > 0.0 && config.consumoKmPorLitro > 0.0) {
            val litros = distanciaKm / config.consumoKmPorLitro
            (litros * config.precoCombustivelCentavos).roundToInt()
        } else {
            0
        }

        val lucroLiquidoCentavos = oferta.valorBrutoCentavos - custoCombustivelCentavos

        val liquidoPorKmCentavos = distanciaKm
            ?.takeIf { it > 0.0 }
            ?.let { (lucroLiquidoCentavos / it).roundToInt() }

        val liquidoPorHoraCentavos = oferta.duracaoMinutos
            ?.takeIf { it > 0.0 }
            ?.let { (lucroLiquidoCentavos * 60.0 / it).roundToInt() }

        val motivos = mutableListOf<String>()
        for (risco in riscosDetectados) {
            val prefixo = if (risco.zona.nivelRisco == NivelRisco.EVITAR_CRITICO) {
                IdiomaApp.texto("ÁREA DE RISCO CRÍTICA", "ZONA DE RIESGO CRÍTICA", "CRITICAL RISK ZONE")
            } else {
                IdiomaApp.texto("ATENÇÃO NA ROTA", "ATENCIÓN EN LA RUTA", "ROUTE CAUTION")
            }
            motivos.add("$prefixo: ${risco.zona.termoOuNome}")
        }

        val minimoKm = minimoKmPersonalizadoCentavos
            ?.takeIf { it > 0 }
            ?: config.minimoLiquidoPorKmCentavos

        var aprovados = 0
        var verificacoes = 0

        if (liquidoPorKmCentavos != null) {
            verificacoes++
            if (liquidoPorKmCentavos >= minimoKm) {
                aprovados++
            } else {
                motivos.add(IdiomaApp.texto("abaixo da meta líquida/km", "por debajo de la meta neta/km", "below net/km target"))
            }
        }
        if (liquidoPorHoraCentavos != null) {
            verificacoes++
            if (liquidoPorHoraCentavos >= config.minimoLiquidoPorHoraCentavos) {
                aprovados++
            } else {
                motivos.add(IdiomaApp.texto("abaixo da meta líquida/h", "por debajo de la meta neta/h", "below net/hour target"))
            }
        }
        verificacoes++
        if (lucroLiquidoCentavos >= parametros.minimoCorridaCentavos) {
            aprovados++
        } else {
            motivos.add(IdiomaApp.texto("lucro líquido abaixo do piso", "beneficio neto por debajo del mínimo", "net profit below floor"))
        }
        if (distanciaKm != null) {
            verificacoes++
            if (distanciaKm <= parametros.distanciaMaximaKm) {
                aprovados++
            } else {
                motivos.add(IdiomaApp.texto("distância total acima do limite", "distancia total por encima del límite", "total distance above limit"))
            }
        }

        val veredito = when {
            temRiscoCritico -> VereditoRota.VERMELHO
            lucroLiquidoCentavos <= 0 -> VereditoRota.VERMELHO
            temRiscoAtencao -> {
                if (aprovados < (verificacoes + 1) / 2) VereditoRota.VERMELHO else VereditoRota.AMARELO
            }
            verificacoes == 0 -> VereditoRota.AMARELO
            aprovados == verificacoes -> VereditoRota.VERDE
            aprovados >= verificacoes / 2 -> VereditoRota.AMARELO
            else -> VereditoRota.VERMELHO
        }

        return OfertaAvaliadaRota(
            oferta = oferta,
            custoCombustivelCentavos = custoCombustivelCentavos,
            lucroLiquidoCentavos = lucroLiquidoCentavos,
            liquidoPorKmCentavos = liquidoPorKmCentavos,
            liquidoPorHoraCentavos = liquidoPorHoraCentavos,
            veredito = veredito,
            riscosDetectados = riscosDetectados,
            motivos = motivos.distinct(),
        )
    }

    fun detectarRiscos(
        oferta: OfertaBrasilDetectada,
        zonasAtivas: List<ZonaRisco>,
    ): List<ResultadoRisco> {
        if (zonasAtivas.isEmpty()) return emptyList()

        val candidatos = if (oferta.enderecosDetectados.isNotEmpty()) {
            oferta.enderecosDetectados
        } else {
            oferta.textosBrutos
        }
        val trechosNormalizados = NormalizadorTexto.extrairTrechosCandidatos(candidatos)
        if (trechosNormalizados.isEmpty()) return emptyList()

        val encontrados = mutableListOf<ResultadoRisco>()
        val idsJaRegistrados = mutableSetOf<Long>()

        for (zona in zonasAtivas) {
            if (!zona.ativo || zona.id in idsJaRegistrados) continue
            val trechoMatch = trechosNormalizados.firstOrNull { trecho ->
                NormalizadorTexto.correspondeZona(trecho, zona)
            }
            if (trechoMatch != null) {
                idsJaRegistrados.add(zona.id)
                encontrados.add(ResultadoRisco(zona = zona, trechoEncontrado = trechoMatch))
            }
        }
        return encontrados.sortedByDescending { it.zona.nivelRisco.codigo }
    }
}
