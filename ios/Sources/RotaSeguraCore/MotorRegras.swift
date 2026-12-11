import Foundation

public enum MotorRegras {

    public static func avaliar(
        oferta: OfertaDetectada,
        parametros: ParametrosAvaliacao,
        zonasAtivas: [ZonaRisco]
    ) -> OfertaAvaliadaRota {
        let riscos = detectarRiscos(oferta: oferta, zonasAtivas: zonasAtivas)
        let temCritico = riscos.contains { $0.zona.nivelRisco == .evitarCritico }
        let temAtencao = riscos.contains { $0.zona.nivelRisco == .atencao }

        let distanciaKm = oferta.distanciaTotalKm ?? oferta.distanciaTrajetoKm ?? oferta.distanciaEmbarqueKm
        let config = parametros.configVeiculo

        let custoCombustivelCentavos: Int
        if let distanciaKm, distanciaKm > 0, config.consumoKmPorLitro > 0 {
            let litros = distanciaKm / config.consumoKmPorLitro
            custoCombustivelCentavos = Int((litros * Double(config.precoCombustivelCentavos)).rounded())
        } else {
            custoCombustivelCentavos = 0
        }

        let lucroLiquidoCentavos = oferta.valorBrutoCentavos - custoCombustivelCentavos

        let liquidoPorKmCentavos: Int? = distanciaKm.flatMap { d in
            d > 0 ? Int((Double(lucroLiquidoCentavos) / d).rounded()) : nil
        }

        let liquidoPorHoraCentavos: Int? = oferta.duracaoMinutos.flatMap { m in
            m > 0 ? Int((Double(lucroLiquidoCentavos) * 60.0 / m).rounded()) : nil
        }

        var motivos: [String] = []
        for risco in riscos {
            let prefixo = risco.zona.nivelRisco == .evitarCritico
                ? IdiomaApp.texto("ÁREA DE RISCO CRÍTICA", "ZONA DE RIESGO CRÍTICA", "CRITICAL RISK ZONE")
                : IdiomaApp.texto("ATENÇÃO NA ROTA", "ATENCIÓN EN LA RUTA", "ROUTE CAUTION")
            motivos.append("\(prefixo): \(risco.zona.termoOuNome)")
        }

        var aprovados = 0
        var verificacoes = 0

        if let liqKm = liquidoPorKmCentavos {
            verificacoes += 1
            if liqKm >= config.minimoLiquidoPorKmCentavos {
                aprovados += 1
            } else {
                motivos.append(IdiomaApp.texto("abaixo da meta líquida/km", "por debajo de la meta neta/km", "below net/km target"))
            }
        }

        if let liqHora = liquidoPorHoraCentavos {
            verificacoes += 1
            if liqHora >= config.minimoLiquidoPorHoraCentavos {
                aprovados += 1
            } else {
                motivos.append(IdiomaApp.texto("abaixo da meta líquida/h", "por debajo de la meta neta/h", "below net/hour target"))
            }
        }

        verificacoes += 1
        if lucroLiquidoCentavos >= parametros.minimoCorridaCentavos {
            aprovados += 1
        } else {
            motivos.append(IdiomaApp.texto("lucro líquido abaixo do piso", "beneficio neto por debajo del mínimo", "net profit below floor"))
        }

        if let distanciaKm {
            verificacoes += 1
            if distanciaKm <= parametros.distanciaMaximaKm {
                aprovados += 1
            } else {
                motivos.append(IdiomaApp.texto("distância total acima do limite", "distancia total por encima del límite", "total distance above limit"))
            }
        }

        let veredito: VereditoRota
        if temCritico || lucroLiquidoCentavos <= 0 {
            veredito = .vermelho
        } else if temAtencao {
            veredito = aprovados < (verificacoes + 1) / 2 ? .vermelho : .amarelo
        } else if verificacoes == 0 {
            veredito = .amarelo
        } else if aprovados == verificacoes {
            veredito = .verde
        } else if aprovados >= verificacoes / 2 {
            veredito = .amarelo
        } else {
            veredito = .vermelho
        }

        return OfertaAvaliadaRota(
            oferta: oferta,
            custoCombustivelCentavos: custoCombustivelCentavos,
            lucroLiquidoCentavos: lucroLiquidoCentavos,
            liquidoPorKmCentavos: liquidoPorKmCentavos,
            liquidoPorHoraCentavos: liquidoPorHoraCentavos,
            veredito: veredito,
            riscosDetectados: riscos,
            motivos: motivos
        )
    }

    public static func detectarRiscos(oferta: OfertaDetectada, zonasAtivas: [ZonaRisco]) -> [ResultadoRisco] {
        guard !zonasAtivas.isEmpty else { return [] }
        let candidatos = oferta.enderecosDetectados.isEmpty ? oferta.textosBrutos : oferta.enderecosDetectados
        let trechos = NormalizadorTexto.extrairTrechosCandidatos(candidatos)
        guard !trechos.isEmpty else { return [] }

        var encontrados: [ResultadoRisco] = []
        var idsVistos = Set<String>()

        for zona in zonasAtivas where zona.ativo && !zona.excluida {
            if idsVistos.contains(zona.uuidZonaLocal) { continue }
            if let match = trechos.first(where: { NormalizadorTexto.correspondeZona(textoNormalizadoTela: $0, zona: zona) }) {
                idsVistos.insert(zona.uuidZonaLocal)
                encontrados.append(ResultadoRisco(zona: zona, trechoEncontrado: match))
            }
        }

        return encontrados.sorted { $0.zona.nivelRisco.rawValue > $1.zona.nivelRisco.rawValue }
    }
}
