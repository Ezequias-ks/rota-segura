import Foundation
import SwiftUI

public enum EstadoSessao: String {
    case naoAutenticado = "NAO_AUTENTICADO"
    case autenticado = "AUTENTICADO"
    case modoOffline = "MODO_OFFLINE"
}

public final class SessaoUsuario: ObservableObject {
    public static let urlPadraoApi = "https://api.rotasegura.kiastech.com.br"

    @Published public private(set) var estado: EstadoSessao
    @Published public private(set) var tokenBearer: String
    @Published public private(set) var nome: String
    @Published public private(set) var email: String
    @Published public private(set) var cidadeUfPadrao: String
    @Published public private(set) var statusPlano: String
    @Published public private(set) var planoProAtivo: Bool
    @Published public var urlBaseApi: String
    @Published public var onboardingConcluido: Bool
    @Published public var turnoAtivo: Bool = false

    private let defaults = UserDefaults.standard

    public init() {
        let estadoStr = defaults.string(forKey: "rs_estado") ?? EstadoSessao.naoAutenticado.rawValue
        self.estado = EstadoSessao(rawValue: estadoStr) ?? .naoAutenticado
        self.tokenBearer = defaults.string(forKey: "rs_token") ?? ""
        self.nome = defaults.string(forKey: "rs_nome") ?? ""
        self.email = defaults.string(forKey: "rs_email") ?? ""
        self.cidadeUfPadrao = defaults.string(forKey: "rs_cidade") ?? ""
        self.statusPlano = defaults.string(forKey: "rs_plano") ?? "GRATUITO"
        self.planoProAtivo = defaults.bool(forKey: "rs_pro_ativo")
        self.urlBaseApi = defaults.string(forKey: "rs_url_api") ?? Self.urlPadraoApi
        self.onboardingConcluido = defaults.bool(forKey: "rs_onboarding")
    }

    public func registrarLogin(token: String, usuario: [String: Any], urlBase: String) {
        self.estado = .autenticado
        self.tokenBearer = token
        self.nome = usuario["nome"] as? String ?? ""
        self.email = usuario["email"] as? String ?? ""
        self.cidadeUfPadrao = usuario["cidade_uf_padrao"] as? String ?? ""
        self.statusPlano = usuario["status_plano"] as? String ?? "GRATUITO"
        self.planoProAtivo = usuario["plano_pro_ativo"] as? Bool ?? false
        self.urlBaseApi = Self.normalizarUrl(urlBase)
        persistir()
    }

    public func entrarModoOffline() {
        self.estado = .modoOffline
        self.tokenBearer = ""
        self.statusPlano = "OFFLINE"
        self.planoProAtivo = false
        persistir()
    }

    public func concluirOnboarding() {
        self.onboardingConcluido = true
        defaults.set(true, forKey: "rs_onboarding")
    }

    public func encerrarSessao(limparOnboarding: Bool = false) {
        self.estado = .naoAutenticado
        self.tokenBearer = ""
        self.nome = ""
        self.email = ""
        self.cidadeUfPadrao = ""
        self.statusPlano = "GRATUITO"
        self.planoProAtivo = false
        self.turnoAtivo = false
        if limparOnboarding { self.onboardingConcluido = false }
        persistir()
    }

    private func persistir() {
        defaults.set(estado.rawValue, forKey: "rs_estado")
        defaults.set(tokenBearer, forKey: "rs_token")
        defaults.set(nome, forKey: "rs_nome")
        defaults.set(email, forKey: "rs_email")
        defaults.set(cidadeUfPadrao, forKey: "rs_cidade")
        defaults.set(statusPlano, forKey: "rs_plano")
        defaults.set(planoProAtivo, forKey: "rs_pro_ativo")
        defaults.set(urlBaseApi, forKey: "rs_url_api")
        defaults.set(onboardingConcluido, forKey: "rs_onboarding")
    }

    public static func normalizarUrl(_ url: String) -> String {
        let limpa = url.trimmingCharacters(in: .whitespacesAndNewlines).trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        if limpa.hasPrefix("http://") || limpa.hasPrefix("https://") { return limpa }
        return limpa.isEmpty ? urlPadraoApi : "https://\(limpa)"
    }
}
