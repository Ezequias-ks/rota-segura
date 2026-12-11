import Foundation
import SQLite3
import RotaSeguraCore

/// Repositório SQLite3 nativo (Offline-First) do Rota Segura no iOS.
public final class BancoLocalSQLite {

    private var db: OpaquePointer?
    private let fila = DispatchQueue(label: "br.com.kiastech.rotasegura.sqlite")

    public init() {
        abrirBanco()
        criarTabelasSeNecessario()
    }

    deinit {
        if db != nil { sqlite3_close(db) }
    }

    private func abrirBanco() {
        let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first!
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let arquivo = dir.appendingPathComponent("rota_segura.db").path
        sqlite3_open(arquivo, &db)
    }

    private func criarTabelasSeNecessario() {
        fila.sync {
            executarSQL("""
                CREATE TABLE IF NOT EXISTS zonas_risco (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    uuid_zona_local TEXT UNIQUE NOT NULL,
                    termo_ou_nome TEXT NOT NULL,
                    texto_normalizado TEXT NOT NULL,
                    tipo_correspondencia TEXT NOT NULL,
                    nivel_risco INTEGER NOT NULL,
                    cidade_uf TEXT NOT NULL DEFAULT '',
                    ativo INTEGER NOT NULL DEFAULT 1,
                    atualizado_em INTEGER NOT NULL,
                    sincronizado INTEGER NOT NULL DEFAULT 0,
                    excluida INTEGER NOT NULL DEFAULT 0,
                    latitude REAL,
                    longitude REAL,
                    raio_metros REAL DEFAULT 350
                );
            """)

            executarSQL("""
                CREATE TABLE IF NOT EXISTS configuracao_combustivel_veiculo (
                    id INTEGER PRIMARY KEY,
                    preco_combustivel_centavos INTEGER NOT NULL,
                    consumo_km_por_litro REAL NOT NULL,
                    minimo_liquido_por_km_centavos INTEGER NOT NULL,
                    minimo_liquido_por_hora_centavos INTEGER NOT NULL,
                    atualizado_em INTEGER NOT NULL,
                    sincronizado INTEGER NOT NULL DEFAULT 0
                );
            """)

            executarSQL("""
                INSERT OR IGNORE INTO configuracao_combustivel_veiculo
                (id, preco_combustivel_centavos, consumo_km_por_litro, minimo_liquido_por_km_centavos, minimo_liquido_por_hora_centavos, atualizado_em, sincronizado)
                VALUES (1, 589, 10.0, 180, 3000, \(Int64(Date().timeIntervalSince1970 * 1000)), 0);
            """)
        }
    }

    public func listarZonasRisco(apenasAtivas: Bool = false) -> [ZonaRisco] {
        fila.sync {
            let whereClause = apenasAtivas ? "WHERE excluida = 0 AND ativo = 1" : "WHERE excluida = 0"
            return consultarZonas(whereClause: whereClause)
        }
    }

    public func listarZonasPendentesSincronizacao() -> [ZonaRisco] {
        fila.sync {
            return consultarZonas(whereClause: "WHERE sincronizado = 0")
        }
    }

    private func consultarZonas(whereClause: String) -> [ZonaRisco] {
        let sql = """
            SELECT id, uuid_zona_local, termo_ou_nome, texto_normalizado,
                   tipo_correspondencia, nivel_risco, cidade_uf, ativo,
                   atualizado_em, sincronizado, excluida, latitude, longitude, raio_metros
            FROM zonas_risco
            \(whereClause)
            ORDER BY nivel_risco DESC, termo_ou_nome ASC;
        """
        var stmt: OpaquePointer?
        var lista: [ZonaRisco] = []
        guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else { return [] }
        defer { sqlite3_finalize(stmt) }

        while sqlite3_step(stmt) == SQLITE_ROW {
            let lat: Double? = sqlite3_column_type(stmt, 11) == SQLITE_NULL ? nil : sqlite3_column_double(stmt, 11)
            let lon: Double? = sqlite3_column_type(stmt, 12) == SQLITE_NULL ? nil : sqlite3_column_double(stmt, 12)
            let raio: Double? = sqlite3_column_type(stmt, 13) == SQLITE_NULL ? nil : sqlite3_column_double(stmt, 13)

            lista.append(ZonaRisco(
                id: sqlite3_column_int64(stmt, 0),
                uuidZonaLocal: String(cString: sqlite3_column_text(stmt, 1)),
                termoOuNome: String(cString: sqlite3_column_text(stmt, 2)),
                textoNormalizado: String(cString: sqlite3_column_text(stmt, 3)),
                tipoCorrespondencia: TipoCorrespondencia(rawValue: String(cString: sqlite3_column_text(stmt, 4))) ?? .palavraChave,
                nivelRisco: NivelRisco(rawValue: Int(sqlite3_column_int(stmt, 5))) ?? .evitarCritico,
                cidadeUf: String(cString: sqlite3_column_text(stmt, 6)),
                ativo: sqlite3_column_int(stmt, 7) == 1,
                atualizadoEm: sqlite3_column_int64(stmt, 8),
                sincronizado: sqlite3_column_int(stmt, 9) == 1,
                excluida: sqlite3_column_int(stmt, 10) == 1,
                latitude: lat,
                longitude: lon,
                raioMetros: raio
            ))
        }
        return lista
    }

    public func inserirZonaRisco(
        termoOuNome: String,
        tipoCorrespondencia: TipoCorrespondencia,
        nivelRisco: NivelRisco,
        cidadeUf: String = "",
        latitude: Double? = nil,
        longitude: Double? = nil,
        raioMetros: Double? = 350
    ) {
        fila.sync {
            let uuid = UUID().uuidString
            let limpo = termoOuNome.trimmingCharacters(in: .whitespacesAndNewlines)
            let norm = NormalizadorTexto.normalizar(limpo)
            let agora = Int64(Date().timeIntervalSince1970 * 1000)

            let sql = """
                INSERT INTO zonas_risco
                (uuid_zona_local, termo_ou_nome, texto_normalizado, tipo_correspondencia, nivel_risco, cidade_uf, ativo, atualizado_em, sincronizado, excluida, latitude, longitude, raio_metros)
                VALUES (?, ?, ?, ?, ?, ?, 1, ?, 0, 0, ?, ?, ?);
            """
            var stmt: OpaquePointer?
            guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else { return }
            defer { sqlite3_finalize(stmt) }

            sqlite3_bind_text(stmt, 1, (uuid as NSString).utf8String, -1, nil)
            sqlite3_bind_text(stmt, 2, (limpo as NSString).utf8String, -1, nil)
            sqlite3_bind_text(stmt, 3, (norm as NSString).utf8String, -1, nil)
            sqlite3_bind_text(stmt, 4, (tipoCorrespondencia.rawValue as NSString).utf8String, -1, nil)
            sqlite3_bind_int(stmt, 5, Int32(nivelRisco.rawValue))
            sqlite3_bind_text(stmt, 6, (cidadeUf as NSString).utf8String, -1, nil)
            sqlite3_bind_int64(stmt, 7, agora)
            if let latitude { sqlite3_bind_double(stmt, 8, latitude) } else { sqlite3_bind_null(stmt, 8) }
            if let longitude { sqlite3_bind_double(stmt, 9, longitude) } else { sqlite3_bind_null(stmt, 9) }
            if let raioMetros { sqlite3_bind_double(stmt, 10, raioMetros) } else { sqlite3_bind_null(stmt, 10) }

            sqlite3_step(stmt)
        }
    }

    public func alternarAtivoZonaRisco(id: Int64, ativo: Bool) {
        fila.sync {
            let agora = Int64(Date().timeIntervalSince1970 * 1000)
            executarSQL("UPDATE zonas_risco SET ativo = \(ativo ? 1 : 0), atualizado_em = \(agora), sincronizado = 0 WHERE id = \(id);")
        }
    }

    public func excluirZonaRisco(id: Int64) {
        fila.sync {
            let agora = Int64(Date().timeIntervalSince1970 * 1000)
            executarSQL("UPDATE zonas_risco SET ativo = 0, excluida = 1, atualizado_em = \(agora), sincronizado = 0 WHERE id = \(id);")
        }
    }

    public func obterConfiguracaoVeiculo() -> ConfiguracaoCombustivelVeiculo {
        fila.sync {
            obterConfiguracaoSemTrava()
        }
    }

    private func obterConfiguracaoSemTrava() -> ConfiguracaoCombustivelVeiculo {
        let sql = """
            SELECT preco_combustivel_centavos, consumo_km_por_litro,
                   minimo_liquido_por_km_centavos, minimo_liquido_por_hora_centavos,
                   atualizado_em, sincronizado
            FROM configuracao_combustivel_veiculo WHERE id = 1;
        """
        var stmt: OpaquePointer?
        guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else {
            return ConfiguracaoCombustivelVeiculo()
        }
        defer { sqlite3_finalize(stmt) }
        if sqlite3_step(stmt) == SQLITE_ROW {
            return ConfiguracaoCombustivelVeiculo(
                precoCombustivelCentavos: Int(sqlite3_column_int(stmt, 0)),
                consumoKmPorLitro: sqlite3_column_double(stmt, 1),
                minimoLiquidoPorKmCentavos: Int(sqlite3_column_int(stmt, 2)),
                minimoLiquidoPorHoraCentavos: Int(sqlite3_column_int(stmt, 3)),
                atualizadoEm: sqlite3_column_int64(stmt, 4),
                sincronizado: sqlite3_column_int(stmt, 5) == 1
            )
        }
        return ConfiguracaoCombustivelVeiculo()
    }

    public func salvarConfiguracaoVeiculo(_ config: ConfiguracaoCombustivelVeiculo, sincronizado: Bool = false) {
        fila.sync {
            let agora = config.atualizadoEm > 0 ? config.atualizadoEm : Int64(Date().timeIntervalSince1970 * 1000)
            executarSQL("""
                INSERT OR REPLACE INTO configuracao_combustivel_veiculo
                (id, preco_combustivel_centavos, consumo_km_por_litro, minimo_liquido_por_km_centavos, minimo_liquido_por_hora_centavos, atualizado_em, sincronizado)
                VALUES (1, \(max(0, config.precoCombustivelCentavos)), \(max(1.0, config.consumoKmPorLitro)), \(max(0, config.minimoLiquidoPorKmCentavos)), \(max(0, config.minimoLiquidoPorHoraCentavos)), \(agora), \(sincronizado ? 1 : 0));
            """)
        }
    }

    public func aplicarSincronizacaoServidor(zonas: [ZonaRisco], config: ConfiguracaoCombustivelVeiculo?) {
        fila.sync {
            for z in zonas {
                if z.excluida {
                    let esc = z.uuidZonaLocal.replacingOccurrences(of: "'", with: "''")
                    executarSQL("DELETE FROM zonas_risco WHERE uuid_zona_local = '\(esc)';")
                } else {
                    let sql = """
                        INSERT OR REPLACE INTO zonas_risco
                        (uuid_zona_local, termo_ou_nome, texto_normalizado, tipo_correspondencia, nivel_risco, cidade_uf, ativo, atualizado_em, sincronizado, excluida)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, 0);
                    """
                    var stmt: OpaquePointer?
                    if sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK {
                        sqlite3_bind_text(stmt, 1, (z.uuidZonaLocal as NSString).utf8String, -1, nil)
                        sqlite3_bind_text(stmt, 2, (z.termoOuNome as NSString).utf8String, -1, nil)
                        sqlite3_bind_text(stmt, 3, (NormalizadorTexto.normalizar(z.termoOuNome) as NSString).utf8String, -1, nil)
                        sqlite3_bind_text(stmt, 4, (z.tipoCorrespondencia.rawValue as NSString).utf8String, -1, nil)
                        sqlite3_bind_int(stmt, 5, Int32(z.nivelRisco.rawValue))
                        sqlite3_bind_text(stmt, 6, (z.cidadeUf as NSString).utf8String, -1, nil)
                        sqlite3_bind_int(stmt, 7, z.ativo ? 1 : 0)
                        sqlite3_bind_int64(stmt, 8, z.atualizadoEm)
                        sqlite3_step(stmt)
                    }
                    sqlite3_finalize(stmt)
                }
            }
            executarSQL("DELETE FROM zonas_risco WHERE excluida = 1;")
            if let config {
                let atual = obterConfiguracaoSemTrava()
                if config.atualizadoEm >= atual.atualizadoEm {
                    executarSQL("""
                        INSERT OR REPLACE INTO configuracao_combustivel_veiculo
                        (id, preco_combustivel_centavos, consumo_km_por_litro, minimo_liquido_por_km_centavos, minimo_liquido_por_hora_centavos, atualizado_em, sincronizado)
                        VALUES (1, \(config.precoCombustivelCentavos), \(config.consumoKmPorLitro), \(config.minimoLiquidoPorKmCentavos), \(config.minimoLiquidoPorHoraCentavos), \(config.atualizadoEm), 1);
                    """)
                }
            }
        }
    }

    public func limparDadosUsuario() {
        fila.sync {
            executarSQL("DELETE FROM zonas_risco;")
            executarSQL("DELETE FROM configuracao_combustivel_veiculo;")
        }
        criarTabelasSeNecessario()
    }

    private func executarSQL(_ sql: String) {
        sqlite3_exec(db, sql, nil, nil, nil)
    }
}
