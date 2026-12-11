import Foundation
import UserNotifications
import RotaSeguraCore

public enum NotificadorRisco {

    public static func solicitarPermissao() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { _, _ in }
    }

    public static func exibirVeredito(_ avaliada: OfertaAvaliadaRota) {
        let conteudo = UNMutableNotificationContent()
        let moeda = avaliada.oferta.simboloMoeda
        let liq = formatarCentavos(avaliada.lucroLiquidoCentavos, moeda: moeda)
        let comb = formatarCentavos(avaliada.custoCombustivelCentavos, moeda: moeda)

        if avaliada.temRiscoCritico {
            let nomes = avaliada.riscosDetectados.map(\.zona.termoOuNome).joined(separator: ", ")
            conteudo.title = IdiomaApp.texto("ALERTA CRÍTICO — ÁREA DE RISCO", "ALERTA CRÍTICA — ZONA DE RIESGO", "CRITICAL RISK ZONE")
            conteudo.body = "\(nomes) · \(IdiomaApp.texto("Líquido", "Neto", "Net")): \(liq)"
            conteudo.sound = .defaultCritical
            if #available(iOS 15.0, *) {
                conteudo.interruptionLevel = .timeSensitive
            }
        } else {
            let tituloVeredito: String = switch avaliada.veredito {
            case .verde: IdiomaApp.texto("CORRIDA LUCRATIVA", "VIAJE RENTABLE", "GOOD OFFER")
            case .amarelo: IdiomaApp.texto("MARGEM LIMITE", "MARGEN LÍMITE", "BORDERLINE")
            case .vermelho: IdiomaApp.texto("PREJUÍZO / RECUSAR", "PÉRDIDA / RECHAZAR", "SKIP IT")
            }
            conteudo.title = "\(tituloVeredito) · \(liq)"
            conteudo.body = "\(IdiomaApp.texto("Combustível", "Combustible", "Fuel")): -\(comb)"
            conteudo.sound = .default
        }

        let req = UNNotificationRequest(identifier: UUID().uuidString, content: conteudo, trigger: nil)
        UNUserNotificationCenter.current().add(req)
    }

    public static func dispararAlertaCerca(identificador: String) {
        let conteudo = UNMutableNotificationContent()
        conteudo.title = IdiomaApp.texto("Atenção: Área de Risco Próxima", "Atención: Zona de Riesgo Cercana", "Caution: Nearby Risk Zone")
        conteudo.body = IdiomaApp.texto(
            "Você entrou no perímetro de uma região marcada como risco (\(identificador)).",
            "Ingresaste al perímetro de una zona marcada como riesgo.",
            "You entered a saved risk perimeter."
        )
        conteudo.sound = .defaultCritical
        let req = UNNotificationRequest(identifier: "cerca-\(identificador)", content: conteudo, trigger: nil)
        UNUserNotificationCenter.current().add(req)
    }

    public static func formatarCentavos(_ centavos: Int, moeda: String = "R$") -> String {
        let valor = Double(centavos) / 100.0
        return String(format: "%@ %.2f", moeda, valor).replacingOccurrences(of: ".", with: ",")
    }
}
