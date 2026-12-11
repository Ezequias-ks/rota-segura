package br.com.kiastech.rotasegura.nucleo

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Cliente HTTP leve (HttpURLConnection + org.json) para autenticação Sanctum,
 * sincronização bidirecional e alertas comunitários do backend Laravel 13.
 */
object ClienteApiRotaSegura {

    data class ResultadoHttp(
        val sucesso: Boolean,
        val codigoHttp: Int,
        val mensagem: String,
        val corpo: JSONObject? = null,
    )

    private val manipuladorPrincipal = Handler(Looper.getMainLooper())

    fun entrar(
        contexto: Context,
        urlBase: String,
        email: String,
        senha: String,
        aoConcluir: (ResultadoHttp) -> Unit,
    ) {
        val payload = JSONObject()
            .put("email", email.trim())
            .put("senha", senha)
            .put("dispositivo", "Android ${Build.MODEL}")

        executarRequisicao(
            urlCompleta = "${SessaoUsuario.normalizarUrl(urlBase)}/api/v1/auth/login",
            metodo = "POST",
            tokenBearer = null,
            corpo = payload,
        ) { resultado ->
            if (resultado.sucesso && resultado.corpo != null) {
                val token = resultado.corpo.optString("token", "")
                val usuario = resultado.corpo.optJSONObject("usuario")
                if (token.isNotBlank() && usuario != null) {
                    SessaoUsuario.registrarLogin(contexto, token, usuario, urlBase)
                    aplicarConfiguracaoOpcional(contexto, resultado.corpo.optJSONObject("configuracao_veiculo"))
                }
            }
            aoConcluir(resultado)
        }
    }

    fun cadastrar(
        contexto: Context,
        urlBase: String,
        nome: String,
        email: String,
        senha: String,
        cidadeUf: String,
        aoConcluir: (ResultadoHttp) -> Unit,
    ) {
        val payload = JSONObject()
            .put("nome", nome.trim())
            .put("email", email.trim())
            .put("senha", senha)
            .put("cidade_uf_padrao", cidadeUf.trim())
            .put("dispositivo", "Android ${Build.MODEL}")

        executarRequisicao(
            urlCompleta = "${SessaoUsuario.normalizarUrl(urlBase)}/api/v1/auth/cadastro",
            metodo = "POST",
            tokenBearer = null,
            corpo = payload,
        ) { resultado ->
            if (resultado.sucesso && resultado.corpo != null) {
                val token = resultado.corpo.optString("token", "")
                val usuario = resultado.corpo.optJSONObject("usuario")
                if (token.isNotBlank() && usuario != null) {
                    SessaoUsuario.registrarLogin(contexto, token, usuario, urlBase)
                    aplicarConfiguracaoOpcional(contexto, resultado.corpo.optJSONObject("configuracao_veiculo"))
                }
            }
            aoConcluir(resultado)
        }
    }

    fun sair(
        contexto: Context,
        aoConcluir: (ResultadoHttp) -> Unit,
    ) {
        val sessao = SessaoUsuario.obter(contexto)
        if (sessao.estado != EstadoSessao.AUTENTICADO || sessao.tokenBearer.isBlank()) {
            aoConcluir(ResultadoHttp(true, 200, "Sessão local encerrada."))
            return
        }

        executarRequisicao(
            urlCompleta = "${sessao.urlBaseApi}/api/v1/auth/logout",
            metodo = "POST",
            tokenBearer = sessao.tokenBearer,
            corpo = JSONObject(),
            aoConcluir = aoConcluir,
        )
    }

    fun sincronizar(
        contexto: Context,
        bancoLocal: BancoLocal,
        aoConcluir: (ResultadoHttp) -> Unit,
    ) {
        val sessao = SessaoUsuario.obter(contexto)
        if (sessao.estado != EstadoSessao.AUTENTICADO || sessao.tokenBearer.isBlank()) {
            aoConcluir(ResultadoHttp(false, 401, "Usuário não autenticado."))
            return
        }

        val configLocal = bancoLocal.obterConfiguracaoVeiculo()
        val configJson = JSONObject()
            .put("preco_combustivel_centavos", configLocal.precoCombustivelCentavos)
            .put("consumo_km_por_litro", configLocal.consumoKmPorLitro)
            .put("minimo_liquido_por_km_centavos", configLocal.minimoLiquidoPorKmCentavos)
            .put("minimo_liquido_por_hora_centavos", configLocal.minimoLiquidoPorHoraCentavos)
            .put("atualizado_em_ms", configLocal.atualizadoEm)

        val zonasArray = JSONArray()
        for (zona in bancoLocal.listarZonasPendentesSincronizacao()) {
            zonasArray.put(
                JSONObject()
                    .put("uuid_zona_local", zona.uuidZonaLocal)
                    .put("termo_ou_nome", zona.termoOuNome)
                    .put("tipo_correspondencia", zona.tipoCorrespondencia.name)
                    .put("nivel_risco", zona.nivelRisco.codigo)
                    .put("cidade_uf", zona.cidadeUf)
                    .put("ativo", zona.ativo)
                    .put("atualizado_em_ms", zona.atualizadoEm)
                    .put("excluida", zona.excluida),
            )
        }

        val payload = JSONObject()
            .put("configuracao_veiculo", configJson)
            .put("zonas_risco", zonasArray)

        executarRequisicao(
            urlCompleta = "${sessao.urlBaseApi}/api/v1/sincronizacao",
            metodo = "POST",
            tokenBearer = sessao.tokenBearer,
            corpo = payload,
        ) { resultado ->
            if (resultado.sucesso && resultado.corpo != null) {
                resultado.corpo.optJSONObject("usuario")?.let {
                    SessaoUsuario.atualizarUsuario(contexto, it)
                }
                val zonasServidor = lerZonasDoJson(resultado.corpo.optJSONArray("zonas_risco"))
                val configServidor = lerConfigDoJson(resultado.corpo.optJSONObject("configuracao_veiculo"))
                bancoLocal.aplicarSincronizacaoServidor(zonasServidor, configServidor)
                val servidorEm = resultado.corpo.optLong("servidor_em_ms", System.currentTimeMillis())
                SessaoUsuario.registrarSincronizacao(contexto, servidorEm)
            }
            aoConcluir(resultado)
        }
    }

    fun listarRelatosComunidade(
        contexto: Context,
        cidadeUf: String,
        aoConcluir: (ResultadoHttp, List<RelatoComunidade>) -> Unit,
    ) {
        val sessao = SessaoUsuario.obter(contexto)
        if (sessao.estado != EstadoSessao.AUTENTICADO || sessao.tokenBearer.isBlank()) {
            aoConcluir(ResultadoHttp(false, 401, "Entre na sua conta para acessar os relatos da comunidade."), emptyList())
            return
        }
        val query = if (cidadeUf.isNotBlank()) {
            "?cidade_uf=${java.net.URLEncoder.encode(cidadeUf.trim(), "UTF-8")}"
        } else {
            ""
        }

        executarRequisicao(
            urlCompleta = "${sessao.urlBaseApi}/api/v1/comunidade/relatos$query",
            metodo = "GET",
            tokenBearer = sessao.tokenBearer,
            corpo = null,
        ) { resultado ->
            val lista = mutableListOf<RelatoComunidade>()
            val arr = resultado.corpo?.optJSONArray("relatos")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    lista.add(
                        RelatoComunidade(
                            id = item.optLong("id", 0L),
                            cidadeUf = item.optString("cidade_uf", ""),
                            bairroOuRua = item.optString("bairro_ou_rua", ""),
                            textoNormalizado = item.optString("texto_normalizado", ""),
                            nivelRisco = NivelRisco.deCodigo(item.optInt("nivel_risco", 2)),
                            totalRelatos = item.optInt("total_relatos", 1),
                            statusVerificacao = item.optString("status_verificacao", "PENDENTE"),
                        ),
                    )
                }
            }
            aoConcluir(resultado, lista)
        }
    }

    fun enviarRelatoComunidade(
        contexto: Context,
        cidadeUf: String,
        bairroOuRua: String,
        nivelRisco: NivelRisco,
        aoConcluir: (ResultadoHttp) -> Unit,
    ) {
        val sessao = SessaoUsuario.obter(contexto)
        if (sessao.estado != EstadoSessao.AUTENTICADO || sessao.tokenBearer.isBlank()) {
            aoConcluir(ResultadoHttp(false, 401, "Entre na sua conta para relatar à comunidade."))
            return
        }

        val payload = JSONObject()
            .put("cidade_uf", cidadeUf.trim())
            .put("bairro_ou_rua", bairroOuRua.trim())
            .put("nivel_risco", nivelRisco.codigo)

        executarRequisicao(
            urlCompleta = "${sessao.urlBaseApi}/api/v1/comunidade/relatos",
            metodo = "POST",
            tokenBearer = sessao.tokenBearer,
            corpo = payload,
            aoConcluir = aoConcluir,
        )
    }

    private fun aplicarConfiguracaoOpcional(contexto: Context, configJson: JSONObject?) {
        val config = lerConfigDoJson(configJson) ?: return
        BancoLocal(contexto).aplicarSincronizacaoServidor(emptyList(), config)
    }

    private fun lerConfigDoJson(json: JSONObject?): ConfiguracaoCombustivelVeiculo? {
        if (json == null) return null
        return ConfiguracaoCombustivelVeiculo(
            id = 1L,
            precoCombustivelCentavos = json.optInt("preco_combustivel_centavos", 589),
            consumoKmPorLitro = json.optDouble("consumo_km_por_litro", 10.0),
            minimoLiquidoPorKmCentavos = json.optInt("minimo_liquido_por_km_centavos", 180),
            minimoLiquidoPorHoraCentavos = json.optInt("minimo_liquido_por_hora_centavos", 3000),
            atualizadoEm = json.optLong("atualizado_em_ms", System.currentTimeMillis()),
            sincronizado = true,
        )
    }

    private fun lerZonasDoJson(arr: JSONArray?): List<ZonaRisco> {
        if (arr == null) return emptyList()
        val lista = mutableListOf<ZonaRisco>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val termo = item.optString("termo_ou_nome", "")
            lista.add(
                ZonaRisco(
                    id = 0L,
                    uuidZonaLocal = item.optString("uuid_zona_local", ""),
                    termoOuNome = termo,
                    textoNormalizado = item.optString("texto_normalizado", NormalizadorTexto.normalizar(termo)),
                    tipoCorrespondencia = TipoCorrespondencia.deTexto(item.optString("tipo_correspondencia")),
                    nivelRisco = NivelRisco.deCodigo(item.optInt("nivel_risco", 2)),
                    cidadeUf = item.optString("cidade_uf", ""),
                    ativo = item.optBoolean("ativo", true),
                    atualizadoEm = item.optLong("atualizado_em_ms", System.currentTimeMillis()),
                    sincronizado = true,
                    excluida = item.optBoolean("excluida", false),
                ),
            )
        }
        return lista
    }

    private fun executarRequisicao(
        urlCompleta: String,
        metodo: String,
        tokenBearer: String?,
        corpo: JSONObject?,
        aoConcluir: (ResultadoHttp) -> Unit,
    ) {
        Thread {
            var conexao: HttpURLConnection? = null
            val resultado = try {
                conexao = (URL(urlCompleta).openConnection() as HttpURLConnection).apply {
                    requestMethod = metodo
                    connectTimeout = 12_000
                    readTimeout = 12_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    if (!tokenBearer.isNullOrBlank()) {
                        setRequestProperty("Authorization", "Bearer $tokenBearer")
                    }
                    if (corpo != null && metodo != "GET") {
                        doOutput = true
                        OutputStreamWriter(outputStream, Charsets.UTF_8).use { writer ->
                            writer.write(corpo.toString())
                            writer.flush()
                        }
                    }
                }

                val codigo = conexao.responseCode
                val stream = if (codigo in 200..299) conexao.inputStream else conexao.errorStream
                val textoResposta = stream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
                }.orEmpty()

                val json = try {
                    if (textoResposta.isNotBlank()) JSONObject(textoResposta) else null
                } catch (_: Exception) {
                    null
                }

                val msg = extrairMensagemErro(json, codigo)
                ResultadoHttp(
                    sucesso = codigo in 200..299,
                    codigoHttp = codigo,
                    mensagem = msg,
                    corpo = json,
                )
            } catch (e: Exception) {
                ResultadoHttp(
                    sucesso = false,
                    codigoHttp = 0,
                    mensagem = IdiomaApp.texto(
                        "Sem conexão com o servidor (${e.javaClass.simpleName}).",
                        "Sin conexión con el servidor (${e.javaClass.simpleName}).",
                        "Unable to reach server (${e.javaClass.simpleName}).",
                    ),
                )
            } finally {
                conexao?.disconnect()
            }

            manipuladorPrincipal.post { aoConcluir(resultado) }
        }.start()
    }

    private fun extrairMensagemErro(json: JSONObject?, codigo: Int): String {
        if (json != null) {
            val erros = json.optJSONObject("errors")
            if (erros != null) {
                val primeiraChave = erros.keys().asSequence().firstOrNull()
                val arr = primeiraChave?.let { erros.optJSONArray(it) }
                val primeiroErro = arr?.optString(0)
                if (!primeiroErro.isNullOrBlank()) return primeiroErro
            }
            val msg = json.optString("mensagem").ifBlank { json.optString("message") }
            if (msg.isNotBlank()) return msg
        }
        return if (codigo in 200..299) {
            "OK"
        } else {
            "HTTP $codigo"
        }
    }
}
