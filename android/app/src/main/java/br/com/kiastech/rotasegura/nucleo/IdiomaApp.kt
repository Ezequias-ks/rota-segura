package br.com.kiastech.rotasegura.nucleo

import android.content.Context
import android.content.res.Configuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class IdiomaSuportado(
    val codigo: String,
    val nomeExibicao: String,
    val locale: Locale,
) {
    PT_BR("pt-BR", "Português (Brasil)", Locale("pt", "BR")),
    ES_ES("es-ES", "Español (España)", Locale("es", "ES")),
    EN_US("en-US", "English (US)", Locale.US),
    ;

    companion object {
        fun deCodigo(codigo: String?): IdiomaSuportado = when (codigo?.trim()?.lowercase(Locale.ROOT)) {
            "es", "es-es" -> ES_ES
            "en", "en-us" -> EN_US
            else -> PT_BR
        }
    }
}

object IdiomaApp {

    private const val ARQUIVO_PREFS = "gigflow_prefs"
    private const val CHAVE_IDIOMA = "codigo_idioma"

    @Volatile
    var idiomaAtual: IdiomaSuportado = IdiomaSuportado.PT_BR
        private set

    fun carregar(contexto: Context): IdiomaSuportado {
        val prefs = contexto.getSharedPreferences(ARQUIVO_PREFS, Context.MODE_PRIVATE)
        val salvo = prefs.getString(CHAVE_IDIOMA, IdiomaSuportado.PT_BR.codigo)
        val idioma = IdiomaSuportado.deCodigo(salvo)
        idiomaAtual = idioma
        Locale.setDefault(idioma.locale)
        return idioma
    }

    fun definir(contexto: Context, codigo: String): IdiomaSuportado {
        val idioma = IdiomaSuportado.deCodigo(codigo)
        contexto.getSharedPreferences(ARQUIVO_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(CHAVE_IDIOMA, idioma.codigo)
            .apply()
        idiomaAtual = idioma
        Locale.setDefault(idioma.locale)
        return idioma
    }

    fun aplicarNoContexto(base: Context): Context {
        val idioma = carregar(base)
        val config = Configuration(base.resources.configuration)
        config.setLocale(idioma.locale)
        return base.createConfigurationContext(config)
    }

    fun texto(pt: String, es: String, en: String): String = when (idiomaAtual) {
        IdiomaSuportado.PT_BR -> pt
        IdiomaSuportado.ES_ES -> es
        IdiomaSuportado.EN_US -> en
    }

    fun formatarData(timestampMs: Long, padraoPt: String, padraoEs: String, padraoEn: String): String {
        val padrao = texto(padraoPt, padraoEs, padraoEn)
        return SimpleDateFormat(padrao, idiomaAtual.locale).format(Date(timestampMs))
    }
}
