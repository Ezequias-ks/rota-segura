import Foundation

public enum IdiomaSuportado: String, CaseIterable, Sendable {
    case ptBR = "pt-BR"
    case esES = "es-ES"
    case enUS = "en-US"

    public var nomeExibicao: String {
        switch self {
        case .ptBR: return "Português (Brasil)"
        case .esES: return "Español (España)"
        case .enUS: return "English (US)"
        }
    }

    public static func deCodigo(_ codigo: String?) -> IdiomaSuportado {
        switch codigo?.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() {
        case "es", "es-es": return .esES
        case "en", "en-us": return .enUS
        default: return .ptBR
        }
    }
}

public final class IdiomaApp {
    private static let chave = "codigo_idioma"

    public static var idiomaAtual: IdiomaSuportado {
        let salvo = UserDefaults.standard.string(forKey: chave)
        return IdiomaSuportado.deCodigo(salvo)
    }

    public static func definir(_ codigo: String) {
        let idioma = IdiomaSuportado.deCodigo(codigo)
        UserDefaults.standard.set(idioma.rawValue, forKey: chave)
    }

    public static func texto(_ pt: String, _ es: String, _ en: String) -> String {
        switch idiomaAtual {
        case .ptBR: return pt
        case .esES: return es
        case .enUS: return en
        }
    }
}
