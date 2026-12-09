package br.com.kiastech.rotasegura.nucleo

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID

/**
 * Repositório SQLite local (Offline-First) do Rota Segura.
 * Mantém paridade direta de esquema com as tabelas de sincronização do backend.
 */
class BancoLocal(contexto: Context) : SQLiteOpenHelper(contexto, NOME_BANCO, null, VERSAO_BANCO) {

    companion object {
        private const val NOME_BANCO = "rota_segura.db"
        private const val VERSAO_BANCO = 1
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE zonas_risco (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                uuid_zona_local TEXT UNIQUE NOT NULL,
                termo_ou_nome TEXT NOT NULL,
                texto_normalizado TEXT NOT NULL,
                tipo_correspondencia TEXT NOT NULL,
                nivel_risco INTEGER NOT NULL,
                cidade_uf TEXT NOT NULL DEFAULT '',
                ativo INTEGER NOT NULL DEFAULT 1,
                atualizado_em INTEGER NOT NULL,
                sincronizado INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_zonas_risco_norm ON zonas_risco(ativo, texto_normalizado)")

        db.execSQL(
            """
            CREATE TABLE configuracao_combustivel_veiculo (
                id INTEGER PRIMARY KEY,
                preco_combustivel_centavos INTEGER NOT NULL,
                consumo_km_por_litro REAL NOT NULL,
                minimo_liquido_por_km_centavos INTEGER NOT NULL,
                minimo_liquido_por_hora_centavos INTEGER NOT NULL,
                atualizado_em INTEGER NOT NULL,
                sincronizado INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE regras_aplicativos (
                nome_pacote TEXT PRIMARY KEY,
                nome_exibicao_app TEXT NOT NULL,
                habilitado INTEGER NOT NULL DEFAULT 1,
                minimo_km_personalizado_centavos INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )

        inserirDadosIniciais(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, versaoAntiga: Int, versaoNova: Int) {
        // Sem migrações pendentes na versão 1.
    }

    private fun inserirDadosIniciais(db: SQLiteDatabase) {
        val agora = System.currentTimeMillis()
        val configInicial = ContentValues().apply {
            put("id", 1L)
            put("preco_combustivel_centavos", 589)
            put("consumo_km_por_litro", 10.0)
            put("minimo_liquido_por_km_centavos", 180)
            put("minimo_liquido_por_hora_centavos", 3000)
            put("atualizado_em", agora)
            put("sincronizado", 0)
        }
        db.insertWithOnConflict("configuracao_combustivel_veiculo", null, configInicial, SQLiteDatabase.CONFLICT_IGNORE)

        val pacotesPadrao = listOf(
            Triple("com.ubercab.driver", "Uber Motorista", 1),
            Triple("com.taxis99", "99 Motorista", 1),
            Triple("com.app99.driver", "99 Driver", 1),
        )
        for ((pacote, exibicao, habilitado) in pacotesPadrao) {
            val cv = ContentValues().apply {
                put("nome_pacote", pacote)
                put("nome_exibicao_app", exibicao)
                put("habilitado", habilitado)
                put("minimo_km_personalizado_centavos", 0)
            }
            db.insertWithOnConflict("regras_aplicativos", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    // ---- Zonas de Risco ----

    fun listarZonasRisco(apenasAtivas: Boolean = false): List<ZonaRisco> {
        val filtro = if (apenasAtivas) "WHERE ativo = 1" else ""
        val sql = """
            SELECT id, uuid_zona_local, termo_ou_nome, texto_normalizado,
                   tipo_correspondencia, nivel_risco, cidade_uf, ativo,
                   atualizado_em, sincronizado
            FROM zonas_risco
            $filtro
            ORDER BY nivel_risco DESC, termo_ou_nome ASC
        """.trimIndent()

        val lista = mutableListOf<ZonaRisco>()
        readableDatabase.rawQuery(sql, null).use { cursor ->
            while (cursor.moveToNext()) {
                lista.add(
                    ZonaRisco(
                        id = cursor.getLong(0),
                        uuidZonaLocal = cursor.getString(1),
                        termoOuNome = cursor.getString(2),
                        textoNormalizado = cursor.getString(3),
                        tipoCorrespondencia = TipoCorrespondencia.deTexto(cursor.getString(4)),
                        nivelRisco = NivelRisco.deCodigo(cursor.getInt(5)),
                        cidadeUf = cursor.getString(6).orEmpty(),
                        ativo = cursor.getInt(7) == 1,
                        atualizadoEm = cursor.getLong(8),
                        sincronizado = cursor.getInt(9) == 1,
                    ),
                )
            }
        }
        return lista
    }

    fun inserirZonaRisco(
        termoOuNome: String,
        tipoCorrespondencia: TipoCorrespondencia,
        nivelRisco: NivelRisco,
        cidadeUf: String = "",
    ): ZonaRisco {
        val limpo = termoOuNome.trim()
        val normalizado = NormalizadorTexto.normalizar(limpo)
        val uuid = UUID.randomUUID().toString()
        val agora = System.currentTimeMillis()
        val cv = ContentValues().apply {
            put("uuid_zona_local", uuid)
            put("termo_ou_nome", limpo)
            put("texto_normalizado", normalizado)
            put("tipo_correspondencia", tipoCorrespondencia.name)
            put("nivel_risco", nivelRisco.codigo)
            put("cidade_uf", cidadeUf.trim())
            put("ativo", 1)
            put("atualizado_em", agora)
            put("sincronizado", 0)
        }
        val id = writableDatabase.insertOrThrow("zonas_risco", null, cv)
        return ZonaRisco(
            id = id,
            uuidZonaLocal = uuid,
            termoOuNome = limpo,
            textoNormalizado = normalizado,
            tipoCorrespondencia = tipoCorrespondencia,
            nivelRisco = nivelRisco,
            cidadeUf = cidadeUf.trim(),
            ativo = true,
            atualizadoEm = agora,
            sincronizado = false,
        )
    }

    fun alternarAtivoZonaRisco(id: Long, ativo: Boolean) {
        val cv = ContentValues().apply {
            put("ativo", if (ativo) 1 else 0)
            put("atualizado_em", System.currentTimeMillis())
            put("sincronizado", 0)
        }
        writableDatabase.update("zonas_risco", cv, "id = ?", arrayOf(id.toString()))
    }

    fun excluirZonaRisco(id: Long) {
        writableDatabase.delete("zonas_risco", "id = ?", arrayOf(id.toString()))
    }

    // ---- Configuração de Combustível e Metas ----

    fun obterConfiguracaoVeiculo(): ConfiguracaoCombustivelVeiculo {
        val sql = """
            SELECT id, preco_combustivel_centavos, consumo_km_por_litro,
                   minimo_liquido_por_km_centavos, minimo_liquido_por_hora_centavos,
                   atualizado_em, sincronizado
            FROM configuracao_combustivel_veiculo
            WHERE id = 1
        """.trimIndent()
        readableDatabase.rawQuery(sql, null).use { cursor ->
            if (cursor.moveToFirst()) {
                return ConfiguracaoCombustivelVeiculo(
                    id = cursor.getLong(0),
                    precoCombustivelCentavos = cursor.getInt(1),
                    consumoKmPorLitro = cursor.getDouble(2),
                    minimoLiquidoPorKmCentavos = cursor.getInt(3),
                    minimoLiquidoPorHoraCentavos = cursor.getInt(4),
                    atualizadoEm = cursor.getLong(5),
                    sincronizado = cursor.getInt(6) == 1,
                )
            }
        }
        return ConfiguracaoCombustivelVeiculo()
    }

    fun salvarConfiguracaoVeiculo(config: ConfiguracaoCombustivelVeiculo) {
        val cv = ContentValues().apply {
            put("id", 1L)
            put("preco_combustivel_centavos", config.precoCombustivelCentavos.coerceAtLeast(0))
            put("consumo_km_por_litro", config.consumoKmPorLitro.coerceAtLeast(1.0))
            put("minimo_liquido_por_km_centavos", config.minimoLiquidoPorKmCentavos.coerceAtLeast(0))
            put("minimo_liquido_por_hora_centavos", config.minimoLiquidoPorHoraCentavos.coerceAtLeast(0))
            put("atualizado_em", System.currentTimeMillis())
            put("sincronizado", 0)
        }
        writableDatabase.insertWithOnConflict(
            "configuracao_combustivel_veiculo",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE,
        )
    }

    // ---- Regras por Aplicativo ----

    fun listarRegrasAplicativos(): List<RegraAplicativo> {
        val sql = """
            SELECT nome_pacote, nome_exibicao_app, habilitado, minimo_km_personalizado_centavos
            FROM regras_aplicativos
            ORDER BY nome_exibicao_app ASC
        """.trimIndent()
        val lista = mutableListOf<RegraAplicativo>()
        readableDatabase.rawQuery(sql, null).use { cursor ->
            while (cursor.moveToNext()) {
                lista.add(
                    RegraAplicativo(
                        nomePacote = cursor.getString(0),
                        nomeExibicaoApp = cursor.getString(1),
                        habilitado = cursor.getInt(2) == 1,
                        minimoKmPersonalizadoCentavos = cursor.getInt(3),
                    ),
                )
            }
        }
        return lista
    }

    fun obterRegraAplicativo(nomePacote: String): RegraAplicativo? {
        val sql = """
            SELECT nome_pacote, nome_exibicao_app, habilitado, minimo_km_personalizado_centavos
            FROM regras_aplicativos
            WHERE nome_pacote = ?
        """.trimIndent()
        readableDatabase.rawQuery(sql, arrayOf(nomePacote)).use { cursor ->
            if (cursor.moveToFirst()) {
                return RegraAplicativo(
                    nomePacote = cursor.getString(0),
                    nomeExibicaoApp = cursor.getString(1),
                    habilitado = cursor.getInt(2) == 1,
                    minimoKmPersonalizadoCentavos = cursor.getInt(3),
                )
            }
        }
        return null
    }

    fun salvarRegraAplicativo(regra: RegraAplicativo) {
        val cv = ContentValues().apply {
            put("nome_pacote", regra.nomePacote)
            put("nome_exibicao_app", regra.nomeExibicaoApp)
            put("habilitado", if (regra.habilitado) 1 else 0)
            put("minimo_km_personalizado_centavos", regra.minimoKmPersonalizadoCentavos.coerceAtLeast(0))
        }
        writableDatabase.insertWithOnConflict(
            "regras_aplicativos",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE,
        )
    }
}
