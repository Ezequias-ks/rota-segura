import XCTest
@testable import RotaSeguraCore

final class RotaSeguraCoreTests: XCTestCase {

    func testNormalizacaoEAreaDeRisco() {
        XCTAssertEqual(NormalizadorTexto.normalizar("  São Caetano  "), "sao caetano")

        let zona = ZonaRisco(
            termoOuNome: "Águas Claras",
            tipoCorrespondencia: .bairro,
            nivelRisco: .evitarCritico
        )
        XCTAssertTrue(NormalizadorTexto.correspondeZona(textoNormalizadoTela: "embarque: aguas claras, salvador", zona: zona))
        XCTAssertFalse(NormalizadorTexto.correspondeZona(textoNormalizadoTela: "av paralela, salvador", zona: zona))
    }

    func testAnalisadorEMotorComPrioridadeRisco() {
        let linhas = [
            "R$ 85,00",
            "1,5 km até você",
            "8,5 km",
            "20 min",
            "Rua do Beco Perigoso, 12",
        ]
        let oferta = AnalisadorOferta.analisar(linhasOCR: linhas)
        XCTAssertNotNil(oferta)

        let zonaCritica = ZonaRisco(termoOuNome: "Beco Perigoso", nivelRisco: .evitarCritico)
        let avaliada = MotorRegras.avaliar(
            oferta: oferta!,
            parametros: ParametrosAvaliacao(
                configVeiculo: ConfiguracaoCombustivelVeiculo(
                    precoCombustivelCentavos: 600,
                    consumoKmPorLitro: 10.0
                )
            ),
            zonasAtivas: [zonaCritica]
        )

        XCTAssertEqual(avaliada.custoCombustivelCentavos, 600)
        XCTAssertEqual(avaliada.lucroLiquidoCentavos, 7900)
        XCTAssertTrue(avaliada.temRiscoCritico)
        XCTAssertEqual(avaliada.veredito, .vermelho)
    }
}
