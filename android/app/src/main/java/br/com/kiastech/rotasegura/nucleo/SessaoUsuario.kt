package br.com.kiastech.rotasegura.nucleo

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

enum class EstadoSessao {
    NAO_AUTENTICADO,
    AUTENTICADO,
    MODO_OFFLINE,
    ;

    companion object {
        fun deTexto(valor: String?): EstadoSessao =
            entries.firstOrNull { it.name == valor } ?: NAO_AUTENTICADO
    }
}

data class DadosUsuarioSessao(
    val estado: EstadoSessao,
    val tokenBearer: String,
    val usuarioId: Long,
    val nome: String,
    val email: String,
    val cidadeUfPadrao: String,
    val statusPlano: String,
    val planoProAtivo: Boolean,
    val planoExpiraEm: String,
    val urlBaseApi: String,
    val ultimaSincronizacaoMs: Long,
    val onboardingConcluido: Boolean,
)

/**
 * Gerencia o estado de entrada/saída do motorista no aplicativo:
 * login autenticado (token Sanctum), modo offline-first e logout seguro.
 */
object SessaoUsuario {

    private const val ARQUIVO_PREFS = "rota_segura_sessao"
    const val URL_PADRAO_API = "https://api.rotasegura.kiastech.com.br"

    private fun prefs(contexto: Context): SharedPreferences =
        contexto.getSharedPreferences(ARQUIVO_PREFS, Context.MODE_PRIVATE)

    fun obter(contexto: Context): DadosUsuarioSessao {
        val p = prefs(contexto)
        return DadosUsuarioSessao(
            estado = EstadoSessao.deTexto(p.getString("estado", EstadoSessao.NAO_AUTENTICADO.name)),
            tokenBearer = p.getString("token_bearer", "").orEmpty(),
            usuarioId = p.getLong("usuario_id", 0L),
            nome = p.getString("nome", "").orEmpty(),
            email = p.getString("email", "").orEmpty(),
            cidadeUfPadrao = p.getString("cidade_uf_padrao", "").orEmpty(),
            statusPlano = p.getString("status_plano", "GRATUITO").orEmpty(),
            planoProAtivo = p.getBoolean("plano_pro_ativo", false),
            planoExpiraEm = p.getString("plano_expira_em", "").orEmpty(),
            urlBaseApi = p.getString("url_base_api", URL_PADRAO_API).orEmpty().ifBlank { URL_PADRAO_API },
            ultimaSincronizacaoMs = p.getLong("ultima_sincronizacao_ms", 0L),
            onboardingConcluido = p.getBoolean("onboarding_concluido", false),
        )
    }

    fun podeEntrarNoApp(contexto: Context): Boolean =
        obter(contexto).estado != EstadoSessao.NAO_AUTENTICADO

    fun registrarLogin(
        contexto: Context,
        token: String,
        usuarioJson: JSONObject,
        urlBaseApi: String,
    ) {
        prefs(contexto).edit()
            .putString("estado", EstadoSessao.AUTENTICADO.name)
            .putString("token_bearer", token)
            .putLong("usuario_id", usuarioJson.optLong("id", 0L))
            .putString("nome", usuarioJson.optString("nome", ""))
            .putString("email", usuarioJson.optString("email", ""))
            .putString("cidade_uf_padrao", usuarioJson.optString("cidade_uf_padrao", ""))
            .putString("status_plano", usuarioJson.optString("status_plano", "GRATUITO"))
            .putBoolean("plano_pro_ativo", usuarioJson.optBoolean("plano_pro_ativo", false))
            .putString("plano_expira_em", usuarioJson.optString("plano_expira_em", ""))
            .putString("url_base_api", normalizarUrl(urlBaseApi))
            .apply()
    }

    fun atualizarUsuario(contexto: Context, usuarioJson: JSONObject) {
        prefs(contexto).edit()
            .putString("nome", usuarioJson.optString("nome", ""))
            .putString("email", usuarioJson.optString("email", ""))
            .putString("cidade_uf_padrao", usuarioJson.optString("cidade_uf_padrao", ""))
            .putString("status_plano", usuarioJson.optString("status_plano", "GRATUITO"))
            .putBoolean("plano_pro_ativo", usuarioJson.optBoolean("plano_pro_ativo", false))
            .putString("plano_expira_em", usuarioJson.optString("plano_expira_em", ""))
            .apply()
    }

    fun entrarModoOffline(contexto: Context) {
        prefs(contexto).edit()
            .putString("estado", EstadoSessao.MODO_OFFLINE.name)
            .putString("token_bearer", "")
            .putString("status_plano", "OFFLINE")
            .apply()
    }

    fun salvarUrlBaseApi(contexto: Context, url: String) {
        prefs(contexto).edit()
            .putString("url_base_api", normalizarUrl(url))
            .apply()
    }

    fun registrarSincronizacao(contexto: Context, servidorEmMs: Long) {
        prefs(contexto).edit()
            .putLong("ultima_sincronizacao_ms", servidorEmMs)
            .apply()
    }

    fun marcarOnboardingConcluido(contexto: Context, concluido: Boolean = true) {
        prefs(contexto).edit()
            .putBoolean("onboarding_concluido", concluido)
            .apply()
    }

    fun encerrarSessao(contexto: Context, limparOnboarding: Boolean = false) {
        val urlAtual = obter(contexto).urlBaseApi
        val onboardingAtual = if (limparOnboarding) false else obter(contexto).onboardingConcluido
        prefs(contexto).edit()
            .clear()
            .putString("estado", EstadoSessao.NAO_AUTENTICADO.name)
            .putString("url_base_api", urlAtual)
            .putBoolean("onboarding_concluido", onboardingAtual)
            .apply()
    }

    fun normalizarUrl(url: String): String {
        val limpa = url.trim().trimEnd('/')
        return if (limpa.startsWith("http://") || limpa.startsWith("https://")) {
            limpa
        } else if (limpa.isNotEmpty()) {
            "https://$limpa"
        } else {
            URL_PADRAO_API
        }
    }
}
