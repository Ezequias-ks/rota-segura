package br.com.kiastech.rotasegura.nucleo

import app.gigflow.driver.NodeRef

enum class TipoCorrespondencia {
    RUA_EXATA,
    BAIRRO,
    PALAVRA_CHAVE,
    ;

    fun rotulo(): String = when (this) {
        RUA_EXATA -> IdiomaApp.texto("Rua exata", "Calle exacta", "Exact street")
        BAIRRO -> IdiomaApp.texto("Bairro", "Barrio", "Neighborhood")
        PALAVRA_CHAVE -> IdiomaApp.texto("Palavra-chave", "Palabra clave", "Keyword")
    }

    companion object {
        fun deTexto(valor: String?): TipoCorrespondencia =
            entries.firstOrNull { it.name == valor } ?: PALAVRA_CHAVE
    }
}

enum class NivelRisco(val codigo: Int) {
    ATENCAO(1),
    EVITAR_CRITICO(2),
    ;

    fun rotulo(): String = when (this) {
        ATENCAO -> IdiomaApp.texto("Atenção (Amarelo)", "Atención (Amarillo)", "Caution (Yellow)")
        EVITAR_CRITICO -> IdiomaApp.texto("Evitar — Crítico (Vermelho)", "Evitar — Crítico (Rojo)", "Avoid — Critical (Red)")
    }

    companion object {
        fun deCodigo(codigo: Int): NivelRisco =
            if (codigo >= EVITAR_CRITICO.codigo) EVITAR_CRITICO else ATENCAO
    }
}

enum class VereditoRota {
    VERDE,
    AMARELO,
    VERMELHO,
    ;

    fun paraNomeLegado(): String = when (this) {
        VERDE -> "GOOD"
        AMARELO -> "MEH"
        VERMELHO -> "BAD"
    }
}

data class ZonaRisco(
    val id: Long,
    val uuidZonaLocal: String,
    val termoOuNome: String,
    val textoNormalizado: String,
    val tipoCorrespondencia: TipoCorrespondencia,
    val nivelRisco: NivelRisco,
    val cidadeUf: String,
    val ativo: Boolean,
    val atualizadoEm: Long,
    val sincronizado: Boolean,
    val excluida: Boolean = false,
)

data class RelatoComunidade(
    val id: Long,
    val cidadeUf: String,
    val bairroOuRua: String,
    val textoNormalizado: String,
    val nivelRisco: NivelRisco,
    val totalRelatos: Int,
    val statusVerificacao: String,
)

data class ConfiguracaoCombustivelVeiculo(
    val id: Long = 1L,
    val precoCombustivelCentavos: Int = 589,
    val consumoKmPorLitro: Double = 10.0,
    val minimoLiquidoPorKmCentavos: Int = 180,
    val minimoLiquidoPorHoraCentavos: Int = 3000,
    val atualizadoEm: Long = System.currentTimeMillis(),
    val sincronizado: Boolean = false,
)

data class RegraAplicativo(
    val nomePacote: String,
    val nomeExibicaoApp: String,
    val habilitado: Boolean,
    val minimoKmPersonalizadoCentavos: Int,
)

data class ParametrosAvaliacao(
    val habilitado: Boolean = true,
    val aceiteAutomatico: Boolean = false,
    val recusaAutomatica: Boolean = false,
    val configVeiculo: ConfiguracaoCombustivelVeiculo = ConfiguracaoCombustivelVeiculo(),
    val minimoCorridaCentavos: Int = 800,
    val distanciaMaximaKm: Double = 40.0,
    val segundosSobreposicao: Int = 0,
)

data class OfertaBrasilDetectada(
    val pacoteApp: String,
    val valorBrutoCentavos: Int,
    val gorjetaCentavos: Int?,
    val distanciaEmbarqueKm: Double?,
    val distanciaTrajetoKm: Double?,
    val distanciaTotalKm: Double?,
    val duracaoMinutos: Double?,
    val textosBrutos: List<String>,
    val enderecosDetectados: List<String>,
    val simboloMoeda: String = "R$",
    val expiraEmSegundos: Int? = null,
    val ehReserva: Boolean = false,
    val noAceitar: NodeRef? = null,
    val noRecusar: NodeRef? = null,
    val vistoEm: Long = System.currentTimeMillis(),
) {
    val impressaoDigital: String
        get() = "$pacoteApp|$valorBrutoCentavos|$distanciaTotalKm|$duracaoMinutos|${textosBrutos.take(6).joinToString("|")}"
}

data class ResultadoRisco(
    val zona: ZonaRisco,
    val trechoEncontrado: String,
)

data class OfertaAvaliadaRota(
    val oferta: OfertaBrasilDetectada,
    val custoCombustivelCentavos: Int,
    val lucroLiquidoCentavos: Int,
    val liquidoPorKmCentavos: Int?,
    val liquidoPorHoraCentavos: Int?,
    val veredito: VereditoRota,
    val riscosDetectados: List<ResultadoRisco>,
    val motivos: List<String>,
) {
    val temRiscoCritico: Boolean
        get() = riscosDetectados.any { it.zona.nivelRisco == NivelRisco.EVITAR_CRITICO }

    val temRiscoAtencao: Boolean
        get() = riscosDetectados.any { it.zona.nivelRisco == NivelRisco.ATENCAO }
}
