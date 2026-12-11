import Foundation

public enum AnalisadorOferta {

    private static let padraoDinheiro = #"(R\$|BRL|USD|EUR|GBP|[$€£])\s*(\d[\d., ]{0,10}\d?)|(\d[\d., ]{0,10}\d?)\s*(R\$|BRL|USD|EUR|GBP)"#
    private static let padraoKm = #"(\d{1,3}(?:[.,]\d+)?)\s*km\b"#
    private static let padraoMetros = #"(\d{1,4})\s*m\b"#
    private static let padraoMinutos = #"(\d{1,3})\s*(?:min|mins|minuto|minutos)\b"#

    public static func analisar(linhasOCR: [String], simboloPadrao: String = "R$") -> OfertaDetectada? {
        let limpas = linhasOCR
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
        guard !limpas.isEmpty else { return nil }

        var valores: [(Double, String)] = []
        var distanciasKm: [(km: Double, embarque: Bool)] = []
        var duracaoMinutos: Double?

        for linha in limpas {
            if let (valor, simbolo) = extrairDinheiro(linha, simboloPadrao: simboloPadrao), valor > 0.5 {
                valores.append((valor, simbolo))
            }

            let ehEmbarque = linha.range(of: #"até você|embarque|retirada|coleta|pickup|away"#, options: [.regularExpression, .caseInsensitive]) != nil

            for match in capturarGrupos(padraoKm, em: linha) {
                if let km = Double(match.replacingOccurrences(of: ",", with: ".")), km >= 0.05 && km <= 500 {
                    distanciasKm.append((km, ehEmbarque))
                }
            }
            for match in capturarGrupos(padraoMetros, em: linha) {
                if let metros = Double(match), metros >= 20 && metros <= 5000 {
                    distanciasKm.append((metros / 1000.0, ehEmbarque))
                }
            }
            for match in capturarGrupos(padraoMinutos, em: linha) {
                if let mins = Double(match), mins >= 1 && mins <= 600 {
                    duracaoMinutos = max(duracaoMinutos ?? 0, mins)
                }
            }
        }

        guard let principal = valores.max(by: { $0.0 < $1.0 }) else { return nil }
        guard !distanciasKm.isEmpty || duracaoMinutos != nil else { return nil }

        let (embarqueKm, trajetoKm, totalKm) = consolidarDistancias(distanciasKm)
        let enderecos = limpas.filter { linha in
            linha.count >= 4 && linha.rangeOfCharacter(from: .letters) != nil
        }

        return OfertaDetectada(
            valorBrutoCentavos: Int((principal.0 * 100.0).rounded()),
            distanciaEmbarqueKm: embarqueKm,
            distanciaTrajetoKm: trajetoKm,
            distanciaTotalKm: totalKm,
            duracaoMinutos: duracaoMinutos,
            textosBrutos: limpas,
            enderecosDetectados: enderecos,
            simboloMoeda: principal.1
        )
    }

    private static func consolidarDistancias(_ leituras: [(km: Double, embarque: Bool)]) -> (Double?, Double?, Double?) {
        guard !leituras.isEmpty else { return (nil, nil, nil) }
        if leituras.count == 1 {
            let unica = leituras[0]
            return unica.embarque ? (unica.km, nil, unica.km) : (nil, unica.km, unica.km)
        }
        let embarque = leituras.first { $0.embarque }?.km ?? min(leituras[0].km, leituras[1].km)
        let trajeto = leituras.filter { !$0.embarque }.map(\.km).max() ?? max(leituras[0].km, leituras[1].km)
        if abs(embarque - trajeto) < 0.05 {
            return (nil, trajeto, trajeto)
        }
        return (embarque, trajeto, ((embarque + trajeto) * 10).rounded() / 10)
    }

    private static func extrairDinheiro(_ texto: String, simboloPadrao: String) -> (Double, String)? {
        guard let regex = try? NSRegularExpression(pattern: padraoDinheiro, options: [.caseInsensitive]) else { return nil }
        let range = NSRange(texto.startIndex..<texto.endIndex, in: texto)
        guard let match = regex.firstMatch(in: texto, range: range) else { return nil }

        let grupoValor = match.range(at: 2).location != NSNotFound ? match.range(at: 2) : match.range(at: 3)
        let grupoSimbolo = match.range(at: 1).location != NSNotFound ? match.range(at: 1) : match.range(at: 4)
        guard let rVal = Range(grupoValor, in: texto) else { return nil }

        let bruto = String(texto[rVal]).replacingOccurrences(of: " ", with: "")
        guard let numero = converterValorParaDecimal(bruto) else { return nil }

        var simbolo = simboloPadrao
        if let rSim = Range(grupoSimbolo, in: texto) {
            switch String(texto[rSim]).uppercased() {
            case "R$", "BRL": simbolo = "R$"
            case "USD", "$": simbolo = "$"
            case "EUR", "€": simbolo = "€"
            case "GBP", "£": simbolo = "£"
            default: break
            }
        }
        return (numero, simbolo)
    }

    private static func converterValorParaDecimal(_ bruto: String) -> Double? {
        let ultimoPonto = bruto.lastIndex(of: ".")
        let ultimaVirgula = bruto.lastIndex(of: ",")
        let sep = [ultimoPonto, ultimaVirgula].compactMap { $0 }.max()

        if let sep {
            let decCount = bruto.distance(from: sep, to: bruto.endIndex) - 1
            if decCount == 1 || decCount == 2 {
                let inteiro = bruto[..<sep].filter(\.isNumber)
                let decimal = bruto[bruto.index(after: sep)...].filter(\.isNumber)
                return Double("\(inteiro).\(decimal)")
            }
        }
        return Double(bruto.filter(\.isNumber))
    }

    private static func capturarGrupos(_ padrao: String, em texto: String) -> [String] {
        guard let regex = try? NSRegularExpression(pattern: padrao, options: [.caseInsensitive]) else { return [] }
        let range = NSRange(texto.startIndex..<texto.endIndex, in: texto)
        return regex.matches(in: texto, range: range).compactMap { match in
            guard let r = Range(match.range(at: 1), in: texto) else { return nil }
            return String(texto[r])
        }
    }
}
