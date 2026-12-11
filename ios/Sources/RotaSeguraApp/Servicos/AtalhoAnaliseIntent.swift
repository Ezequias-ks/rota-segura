import Foundation
import AppIntents
import RotaSeguraCore
#if canImport(UIKit)
import UIKit
#endif

/// Atalho nativo do iOS para acionamento via Back Tap (Toque Atrás) ou Siri/Atalhos.
@available(iOS 16.0, *)
public struct AtalhoAnaliseIntent: AppIntent {
    public static var title: LocalizedStringResource = "Analisar Corrida no Rota Segura"
    public static var description = IntentDescription("Executa OCR local na captura de tela fornecida e exibe alerta de lucro líquido e área de risco.")

    @Parameter(title: "Captura de Tela da Oferta")
    public var captura: IntentFile?

    public init() {}

    public func perform() async throws -> some IntentResult & ProvidesDialog {
        let banco = BancoLocalSQLite()
        let config = banco.obterConfiguracaoVeiculo()
        let zonas = banco.listarZonasRisco(apenasAtivas: true)

        #if canImport(UIKit)
        if let captura, let imagem = UIImage(data: captura.data) {
            let linhas = try await LeitorTelaVision.extrairLinhas(daImagem: imagem)
            if let oferta = AnalisadorOferta.analisar(linhasOCR: linhas) {
                let avaliada = MotorRegras.avaliar(
                    oferta: oferta,
                    parametros: ParametrosAvaliacao(configVeiculo: config),
                    zonasAtivas: zonas
                )
                NotificadorRisco.exibirVeredito(avaliada)
                let liq = NotificadorRisco.formatarCentavos(avaliada.lucroLiquidoCentavos, moeda: oferta.simboloMoeda)
                let resumo = avaliada.temRiscoCritico
                    ? "ALERTA CRÍTICO: Área de risco detectada! Líquido \(liq)."
                    : "Veredito \(avaliada.veredito.rawValue): líquido \(liq)."
                return .result(dialog: IntentDialog(stringLiteral: resumo))
            }
        }
        #endif

        return .result(dialog: "Nenhuma oferta válida identificada na captura.")
    }
}

@available(iOS 16.0, *)
public struct RotaSeguraShortcutsProvider: AppShortcutsProvider {
    public static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: AtalhoAnaliseIntent(),
            phrases: [
                "Analisar corrida no \(.applicationName)",
                "Verificar rota no \(.applicationName)"
            ],
            shortTitle: "Analisar Corrida",
            systemImageName: "shield.lefthalf.filled"
        )
    }
}
