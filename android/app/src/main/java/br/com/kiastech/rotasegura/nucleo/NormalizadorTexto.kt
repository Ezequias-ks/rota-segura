package br.com.kiastech.rotasegura.nucleo

import java.text.Normalizer
import java.util.Locale

/**
 * Utilitário de normalização de texto para cruzamento rápido (< 10 ms)
 * contra a tabela local `zonas_risco`, removendo acentos e padronizando
 * caixa baixa sem dependências externas.
 */
object NormalizadorTexto {

    private val REGEX_ACENTOS = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val REGEX_ESPACOS = Regex("\\s+")
    private val REGEX_SEPARADORES = Regex("[,;\\-–—|/•]+")

    /**
     * Remove acentos/diacríticos, converte para minúsculas e colapsa espaços.
     */
    fun normalizar(texto: String): String {
        if (texto.isBlank()) return ""
        val decomposto = Normalizer.normalize(texto, Normalizer.Form.NFD)
        val semAcentos = REGEX_ACENTOS.replace(decomposto, "")
        return REGEX_ESPACOS.replace(semAcentos.lowercase(Locale.ROOT), " ").trim()
    }

    /**
     * Verifica se o texto normalizado da tela coincide com uma zona de risco ativa.
     */
    fun correspondeZona(textoNormalizadoTela: String, zona: ZonaRisco): Boolean {
        if (!zona.ativo || zona.textoNormalizado.isBlank() || textoNormalizadoTela.isBlank()) {
            return false
        }
        val alvo = zona.textoNormalizado
        return when (zona.tipoCorrespondencia) {
            TipoCorrespondencia.PALAVRA_CHAVE -> {
                if (alvo.length <= 3) {
                    contemTermoDelimited(textoNormalizadoTela, alvo)
                } else {
                    textoNormalizadoTela.contains(alvo)
                }
            }
            TipoCorrespondencia.BAIRRO,
            TipoCorrespondencia.RUA_EXATA -> contemTermoDelimited(textoNormalizadoTela, alvo)
        }
    }

    /**
     * Gera trechos normalizados úteis a partir de uma linha de endereço lida da tela.
     */
    fun extrairTrechosCandidatos(textosBrutos: List<String>): List<String> {
        val saida = linkedSetOf<String>()
        for (bruto in textosBrutos) {
            val norm = normalizar(bruto)
            if (norm.length >= 3) {
                saida.add(norm)
                for (parte in REGEX_SEPARADORES.split(norm)) {
                    val limpo = parte.trim()
                    if (limpo.length >= 3) saida.add(limpo)
                }
            }
        }
        return saida.toList()
    }

    private fun contemTermoDelimited(texto: String, termo: String): Boolean {
        val padrao = Regex("(?<![\\p{L}\\p{N}])${Regex.escape(termo)}(?![\\p{L}\\p{N}])")
        return padrao.containsMatchIn(texto)
    }
}
