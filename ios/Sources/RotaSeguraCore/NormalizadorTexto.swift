import Foundation

public enum NormalizadorTexto {

    public static func normalizar(_ texto: String) -> String {
        let limpo = texto.trimmingCharacters(in: .whitespacesAndNewlines)
        if limpo.isEmpty { return "" }

        let semAcentos = limpo.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: Locale(identifier: "pt_BR"))
        let colapsado = semAcentos.replacingOccurrences(of: "\\s+", with: " ", options: .regularExpression)
        return colapsado.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
    }

    public static func extrairTrechosCandidatos(_ textosBrutos: [String]) -> [String] {
        var vistos = Set<String>()
        var resultado: [String] = []

        for bruto in textosBrutos {
            let norm = normalizar(bruto)
            if norm.count >= 3 && vistos.insert(norm).inserted {
                resultado.append(norm)
            }
            let partes = norm.components(separatedBy: CharacterSet(charactersIn: ",;-–—|/•"))
            for parte in partes {
                let limpo = parte.trimmingCharacters(in: .whitespacesAndNewlines)
                if limpo.count >= 3 && vistos.insert(limpo).inserted {
                    resultado.append(limpo)
                }
            }
        }
        return resultado
    }

    public static func correspondeZona(textoNormalizadoTela: String, zona: ZonaRisco) -> Bool {
        guard zona.ativo, !zona.excluida, !zona.textoNormalizado.isEmpty, !textoNormalizadoTela.isEmpty else {
            return false
        }
        let alvo = zona.textoNormalizado
        switch zona.tipoCorrespondencia {
        case .palavraChave:
            if alvo.count <= 3 {
                return contemTermoDelimitado(texto: textoNormalizadoTela, termo: alvo)
            }
            return textoNormalizadoTela.contains(alvo)
        case .bairro, .ruaExata:
            return contemTermoDelimitado(texto: textoNormalizadoTela, termo: alvo)
        }
    }

    private static func contemTermoDelimitado(texto: String, termo: String) -> Bool {
        let escapado = NSRegularExpression.escapedPattern(for: termo)
        let padrao = "(?<![\\p{L}\\p{N}])\(escapado)(?![\\p{L}\\p{N}])"
        guard let regex = try? NSRegularExpression(pattern: padrao) else { return false }
        let range = NSRange(texto.startIndex..<texto.endIndex, in: texto)
        return regex.firstMatch(in: texto, range: range) != nil
    }
}
