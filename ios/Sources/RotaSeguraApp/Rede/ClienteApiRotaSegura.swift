import Foundation
import RotaSeguraCore

public struct ErroApiRotaSegura: LocalizedError {
    public let mensagem: String
    public var errorDescription: String? { mensagem }
}

public enum ClienteApiRotaSegura {

    public static func entrar(urlBase: String, email: String, senha: String) async throws -> (String, [String: Any]) {
        let body: [String: Any] = ["email": email, "senha": senha, "dispositivo": "iOS"]
        let json = try await requisicao(url: "\(SessaoUsuario.normalizarUrl(urlBase))/api/v1/auth/login", metodo: "POST", token: nil, corpo: body)
        guard let token = json["token"] as? String, let usuario = json["usuario"] as? [String: Any] else {
            throw ErroApiRotaSegura(mensagem: "Resposta inválida do servidor.")
        }
        return (token, usuario)
    }

    public static func cadastrar(urlBase: String, nome: String, email: String, senha: String, cidadeUf: String) async throws -> (String, [String: Any]) {
        let body: [String: Any] = [
            "nome": nome,
            "email": email,
            "senha": senha,
            "cidade_uf_padrao": cidadeUf,
            "dispositivo": "iOS",
        ]
        let json = try await requisicao(url: "\(SessaoUsuario.normalizarUrl(urlBase))/api/v1/auth/cadastro", metodo: "POST", token: nil, corpo: body)
        guard let token = json["token"] as? String, let usuario = json["usuario"] as? [String: Any] else {
            throw ErroApiRotaSegura(mensagem: "Resposta inválida do servidor.")
        }
        return (token, usuario)
    }

    public static func sair(urlBase: String, token: String) async {
        guard !token.isEmpty else { return }
        _ = try? await requisicao(url: "\(SessaoUsuario.normalizarUrl(urlBase))/api/v1/auth/logout", metodo: "POST", token: token, corpo: [:])
    }

    public static func sincronizar(urlBase: String, token: String, banco: BancoLocalSQLite) async throws {
        let config = banco.obterConfiguracaoVeiculo()
        let pendentes = banco.listarZonasPendentesSincronizacao()

        let zonasJson: [[String: Any]] = pendentes.map { z in
            [
                "uuid_zona_local": z.uuidZonaLocal,
                "termo_ou_nome": z.termoOuNome,
                "tipo_correspondencia": z.tipoCorrespondencia.rawValue,
                "nivel_risco": z.nivelRisco.rawValue,
                "cidade_uf": z.cidadeUf,
                "ativo": z.ativo,
                "atualizado_em_ms": z.atualizadoEm,
                "excluida": z.excluida,
            ]
        }

        let payload: [String: Any] = [
            "configuracao_veiculo": [
                "preco_combustivel_centavos": config.precoCombustivelCentavos,
                "consumo_km_por_litro": config.consumoKmPorLitro,
                "minimo_liquido_por_km_centavos": config.minimoLiquidoPorKmCentavos,
                "minimo_liquido_por_hora_centavos": config.minimoLiquidoPorHoraCentavos,
                "atualizado_em_ms": config.atualizadoEm,
            ],
            "zonas_risco": zonasJson,
        ]

        let json = try await requisicao(url: "\(SessaoUsuario.normalizarUrl(urlBase))/api/v1/sincronizacao", metodo: "POST", token: token, corpo: payload)

        var zonasServidor: [ZonaRisco] = []
        if let arr = json["zonas_risco"] as? [[String: Any]] {
            for item in arr {
                let termo = item["termo_ou_nome"] as? String ?? ""
                zonasServidor.append(ZonaRisco(
                    uuidZonaLocal: item["uuid_zona_local"] as? String ?? UUID().uuidString,
                    termoOuNome: termo,
                    textoNormalizado: item["texto_normalizado"] as? String,
                    tipoCorrespondencia: TipoCorrespondencia(rawValue: item["tipo_correspondencia"] as? String ?? "") ?? .palavraChave,
                    nivelRisco: NivelRisco(rawValue: item["nivel_risco"] as? Int ?? 2) ?? .evitarCritico,
                    cidadeUf: item["cidade_uf"] as? String ?? "",
                    ativo: item["ativo"] as? Bool ?? true,
                    atualizadoEm: (item["atualizado_em_ms"] as? NSNumber)?.int64Value ?? 0,
                    sincronizado: true,
                    excluida: item["excluida"] as? Bool ?? false
                ))
            }
        }

        var configServidor: ConfiguracaoCombustivelVeiculo?
        if let cfg = json["configuracao_veiculo"] as? [String: Any] {
            configServidor = ConfiguracaoCombustivelVeiculo(
                precoCombustivelCentavos: cfg["preco_combustivel_centavos"] as? Int ?? 589,
                consumoKmPorLitro: (cfg["consumo_km_por_litro"] as? NSNumber)?.doubleValue ?? 10.0,
                minimoLiquidoPorKmCentavos: cfg["minimo_liquido_por_km_centavos"] as? Int ?? 180,
                minimoLiquidoPorHoraCentavos: cfg["minimo_liquido_por_hora_centavos"] as? Int ?? 3000,
                atualizadoEm: (cfg["atualizado_em_ms"] as? NSNumber)?.int64Value ?? 0,
                sincronizado: true
            )
        }

        banco.aplicarSincronizacaoServidor(zonas: zonasServidor, config: configServidor)
    }

    public static func enviarRelatoComunidade(urlBase: String, token: String, cidadeUf: String, bairroOuRua: String) async throws {
        let body: [String: Any] = [
            "cidade_uf": cidadeUf,
            "bairro_ou_rua": bairroOuRua,
            "nivel_risco": 2,
        ]
        _ = try await requisicao(url: "\(SessaoUsuario.normalizarUrl(urlBase))/api/v1/comunidade/relatos", metodo: "POST", token: token, corpo: body)
    }

    private static func requisicao(url: String, metodo: String, token: String?, corpo: [String: Any]?) async throws -> [String: Any] {
        guard let urlObj = URL(string: url) else {
            throw ErroApiRotaSegura(mensagem: "URL da API inválida.")
        }
        var req = URLRequest(url: urlObj)
        req.httpMethod = metodo
        req.timeoutInterval = 12
        req.setValue("application/json", forHTTPHeaderField: "Accept")
        req.setValue("application/json; charset=UTF-8", forHTTPHeaderField: "Content-Type")
        if let token, !token.isEmpty {
            req.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        if let corpo {
            req.httpBody = try JSONSerialization.data(withJSONObject: corpo)
        }

        let (data, response) = try await URLSession.shared.data(for: req)
        let http = response as? HTTPURLResponse
        let json = (try? JSONSerialization.jsonObject(with: data) as? [String: Any]) ?? [:]
        guard let status = http?.statusCode, (200...299).contains(status) else {
            let msg = (json["mensagem"] as? String) ?? (json["message"] as? String) ?? "Erro HTTP \(http?.statusCode ?? 0)"
            throw ErroApiRotaSegura(mensagem: msg)
        }
        return json
    }
}
