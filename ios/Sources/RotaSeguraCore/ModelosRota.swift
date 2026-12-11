import Foundation

public enum TipoCorrespondencia: String, Codable, CaseIterable, Sendable {
    case ruaExata = "RUA_EXATA"
    case bairro = "BAIRRO"
    case palavraChave = "PALAVRA_CHAVE"

    public var rotulo: String {
        switch self {
        case .ruaExata: return IdiomaApp.texto("Rua exata", "Calle exacta", "Exact street")
        case .bairro: return IdiomaApp.texto("Bairro", "Barrio", "Neighborhood")
        case .palavraChave: return IdiomaApp.texto("Palavra-chave", "Palabra clave", "Keyword")
        }
    }
}

public enum NivelRisco: Int, Codable, CaseIterable, Sendable {
    case atencao = 1
    case evitarCritico = 2

    public var rotulo: String {
        switch self {
        case .atencao: return IdiomaApp.texto("Atenção (Amarelo)", "Atención (Amarillo)", "Caution (Yellow)")
        case .evitarCritico: return IdiomaApp.texto("Evitar — Crítico (Vermelho)", "Evitar — Crítico (Rojo)", "Avoid — Critical (Red)")
        }
    }
}

public enum VereditoRota: String, Codable, Sendable {
    case verde = "VERDE"
    case amarelo = "AMARELO"
    case vermelho = "VERMELHO"
}

public struct ZonaRisco: Identifiable, Codable, Sendable {
    public let id: Int64
    public let uuidZonaLocal: String
    public let termoOuNome: String
    public let textoNormalizado: String
    public let tipoCorrespondencia: TipoCorrespondencia
    public let nivelRisco: NivelRisco
    public let cidadeUf: String
    public let ativo: Bool
    public let atualizadoEm: Int64
    public let sincronizado: Bool
    public let excluida: Bool
    public let latitude: Double?
    public let longitude: Double?
    public let raioMetros: Double?

    public init(
        id: Int64 = 0,
        uuidZonaLocal: String = UUID().uuidString,
        termoOuNome: String,
        textoNormalizado: String? = nil,
        tipoCorrespondencia: TipoCorrespondencia = .palavraChave,
        nivelRisco: NivelRisco = .evitarCritico,
        cidadeUf: String = "",
        ativo: Bool = true,
        atualizadoEm: Int64 = Int64(Date().timeIntervalSince1970 * 1000),
        sincronizado: Bool = false,
        excluida: Bool = false,
        latitude: Double? = nil,
        longitude: Double? = nil,
        raioMetros: Double? = nil
    ) {
        self.id = id
        self.uuidZonaLocal = uuidZonaLocal
        self.termoOuNome = termoOuNome
        self.textoNormalizado = textoNormalizado ?? NormalizadorTexto.normalizar(termoOuNome)
        self.tipoCorrespondencia = tipoCorrespondencia
        self.nivelRisco = nivelRisco
        self.cidadeUf = cidadeUf
        self.ativo = ativo
        self.atualizadoEm = atualizadoEm
        self.sincronizado = sincronizado
        self.excluida = excluida
        self.latitude = latitude
        self.longitude = longitude
        self.raioMetros = raioMetros
    }
}

public struct ConfiguracaoCombustivelVeiculo: Codable, Sendable {
    public var precoCombustivelCentavos: Int
    public var consumoKmPorLitro: Double
    public var minimoLiquidoPorKmCentavos: Int
    public var minimoLiquidoPorHoraCentavos: Int
    public var atualizadoEm: Int64
    public var sincronizado: Bool

    public init(
        precoCombustivelCentavos: Int = 589,
        consumoKmPorLitro: Double = 10.0,
        minimoLiquidoPorKmCentavos: Int = 180,
        minimoLiquidoPorHoraCentavos: Int = 3000,
        atualizadoEm: Int64 = Int64(Date().timeIntervalSince1970 * 1000),
        sincronizado: Bool = false
    ) {
        self.precoCombustivelCentavos = precoCombustivelCentavos
        self.consumoKmPorLitro = consumoKmPorLitro
        self.minimoLiquidoPorKmCentavos = minimoLiquidoPorKmCentavos
        self.minimoLiquidoPorHoraCentavos = minimoLiquidoPorHoraCentavos
        self.atualizadoEm = atualizadoEm
        self.sincronizado = sincronizado
    }
}

public struct ParametrosAvaliacao: Sendable {
    public var configVeiculo: ConfiguracaoCombustivelVeiculo
    public var minimoCorridaCentavos: Int
    public var distanciaMaximaKm: Double

    public init(
        configVeiculo: ConfiguracaoCombustivelVeiculo = ConfiguracaoCombustivelVeiculo(),
        minimoCorridaCentavos: Int = 800,
        distanciaMaximaKm: Double = 40.0
    ) {
        self.configVeiculo = configVeiculo
        self.minimoCorridaCentavos = minimoCorridaCentavos
        self.distanciaMaximaKm = distanciaMaximaKm
    }
}

public struct OfertaDetectada: Sendable {
    public let valorBrutoCentavos: Int
    public let distanciaEmbarqueKm: Double?
    public let distanciaTrajetoKm: Double?
    public let distanciaTotalKm: Double?
    public let duracaoMinutos: Double?
    public let textosBrutos: [String]
    public let enderecosDetectados: [String]
    public let simboloMoeda: String

    public init(
        valorBrutoCentavos: Int,
        distanciaEmbarqueKm: Double? = nil,
        distanciaTrajetoKm: Double? = nil,
        distanciaTotalKm: Double? = nil,
        duracaoMinutos: Double? = nil,
        textosBrutos: [String],
        enderecosDetectados: [String],
        simboloMoeda: String = "R$"
    ) {
        self.valorBrutoCentavos = valorBrutoCentavos
        self.distanciaEmbarqueKm = distanciaEmbarqueKm
        self.distanciaTrajetoKm = distanciaTrajetoKm
        self.distanciaTotalKm = distanciaTotalKm
        self.duracaoMinutos = duracaoMinutos
        self.textosBrutos = textosBrutos
        self.enderecosDetectados = enderecosDetectados
        self.simboloMoeda = simboloMoeda
    }
}

public struct ResultadoRisco: Sendable {
    public let zona: ZonaRisco
    public let trechoEncontrado: String
}

public struct OfertaAvaliadaRota: Sendable {
    public let oferta: OfertaDetectada
    public let custoCombustivelCentavos: Int
    public let lucroLiquidoCentavos: Int
    public let liquidoPorKmCentavos: Int?
    public let liquidoPorHoraCentavos: Int?
    public let veredito: VereditoRota
    public let riscosDetectados: [ResultadoRisco]
    public let motivos: [String]

    public var temRiscoCritico: Bool {
        riscosDetectados.contains { $0.zona.nivelRisco == .evitarCritico }
    }

    public var temRiscoAtencao: Bool {
        riscosDetectados.contains { $0.zona.nivelRisco == .atencao }
    }
}

public struct RelatoComunidade: Identifiable, Sendable {
    public let id: Int64
    public let cidadeUf: String
    public let bairroOuRua: String
    public let textoNormalizado: String
    public let nivelRisco: NivelRisco
    public let totalRelatos: Int
    public let statusVerificacao: String
}
