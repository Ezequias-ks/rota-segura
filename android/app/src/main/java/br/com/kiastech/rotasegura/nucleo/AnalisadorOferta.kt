package br.com.kiastech.rotasegura.nucleo

import app.gigflow.driver.NodeRef
import app.gigflow.driver.OfferParser
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Extrator heurístico de cartões de oferta adaptado para o mercado brasileiro
 * (Uber, 99, GO e demais plataformas compatíveis), preservando suporte i18n.
 */
object AnalisadorOferta {

    private val REGEX_DINHEIRO = Regex(
        """(R\$|BRL|USD|EUR|GBP|[$€£])\s*(\d(?:[\d., '\u00A0]{0,12}\d)?)|""" +
            """(\d(?:[\d., '\u00A0]{0,12}\d)?)\s*(R\$|BRL|USD|EUR|GBP)(?![\p{L}\p{N}])""",
        RegexOption.IGNORE_CASE,
    )

    private val REGEX_KM = Regex("""(\d{1,3}(?:[.,]\d+)?)\s*km\b""", RegexOption.IGNORE_CASE)
    private val REGEX_METROS = Regex("""(\d{1,4})\s*m\b""", RegexOption.IGNORE_CASE)
    private val REGEX_MILHAS = Regex("""(\d{1,3}(?:[.,]\d+)?)\s*(mi|miles?|mile)\b""", RegexOption.IGNORE_CASE)

    private val REGEX_HORAS_MIN = Regex(
        """(\d{1,2})\s*(?:h|hr|hrs|hora|horas)\b\.?\s*(\d{1,2})?\s*(?:min|mins|minuto|minutos)?""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_MINUTOS = Regex(
        """(\d{1,3})\s*(?:min|mins|minuto|minutos|minute|minutes)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_DICA_TIMER = Regex("""^\d{1,2}$|segundos?|seconds?""", RegexOption.IGNORE_CASE)
    private val REGEX_EXPIRACAO = Regex(
        """^(\d{1,2}):(\d{2})$|^(\d{1,2})\s*(s|sec|seg|segundos?|seconds?)\b|expir[ae]\s*(?:em|in)\s*(\d{1,2})""",
        RegexOption.IGNORE_CASE,
    )

    private val REGEX_GORJETA = Regex("""gorjeta|caixinha|tip|propina""", RegexOption.IGNORE_CASE)
    private val REGEX_RESERVA = Regex("""reserv|agendad|scheduled""", RegexOption.IGNORE_CASE)
    private val REGEX_EMBARQUE = Regex("""at[eé]\s*voc[eê]|embarque|retirada|coleta|pickup|away""", RegexOption.IGNORE_CASE)
    private val REGEX_TRAJETO = Regex("""viagem|corrida|trajeto|destino|entrega|trip|delivery""", RegexOption.IGNORE_CASE)

    private val REGEX_ACEITAR = Regex(
        """aceitar|accept|confirmar|confirm|pegar|match me|claim|grab it|swipe""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_RECUSAR = Regex(
        """recusar|decline|rejeitar|reject|passar|\bpass\b|dispensar|dismiss|fechar|close|pular|skip|n[aã]o obrigado""",
        RegexOption.IGNORE_CASE,
    )

    private val PACOTES_TOQUE_CARTAO = setOf(
        "com.ubercab.driver",
        "com.taxis99",
        "com.app99.driver",
    )

    private data class DistanciaLida(
        val km: Double,
        val ehEmbarque: Boolean,
        val ehTrajeto: Boolean,
    )

    fun converterValorParaDecimal(bruto: String): Double? {
        val limpo = bruto.replace(" ", "").replace("\u00A0", "").replace("'", "")
        val ultimoSeparador = maxOf(limpo.lastIndexOf('.'), limpo.lastIndexOf(','))
        val normalizado = if (ultimoSeparador >= 0 && limpo.length - ultimoSeparador - 1 in 1..2) {
            limpo.substring(0, ultimoSeparador).filter { it.isDigit() } +
                "." + limpo.substring(ultimoSeparador + 1)
        } else {
            limpo.filter { it.isDigit() }
        }
        return normalizado.toDoubleOrNull()
    }

    fun extrairDinheiro(
        texto: String,
        regexExtra: Regex? = null,
        simboloPadrao: String = "R$",
    ): Pair<Double, String>? {
        REGEX_DINHEIRO.find(texto)?.let { match ->
            val valorBruto = match.groupValues[2].ifEmpty { match.groupValues[3] }
            val quantia = converterValorParaDecimal(valorBruto) ?: return@let
            val token = match.groupValues[1].ifEmpty { match.groupValues[4] }.uppercase()
            val simbolo = when (token) {
                "R$", "BRL" -> "R$"
                "USD", "$" -> "$"
                "EUR", "€" -> "€"
                "GBP", "£" -> "£"
                else -> simboloPadrao
            }
            return quantia to simbolo
        }
        val extraMatch = regexExtra?.find(texto) ?: return null
        val quantia = converterValorParaDecimal(
            extraMatch.groupValues[1].ifEmpty { extraMatch.groupValues[2] },
        ) ?: return null
        return quantia to simboloPadrao
    }

    fun analisar(
        pacoteApp: String,
        nos: List<OfferParser.FlatNode>,
        regexMoedaExtra: Regex? = null,
        simboloMoedaPadrao: String = "R$",
    ): OfertaBrasilDetectada? {
        val textosBrutos = nos.map { it.text }

        data class DinheiroNo(val no: OfferParser.FlatNode, val valor: Double, val simbolo: String, val texto: String)

        val nosDinheiro = nos.mapNotNull { no ->
            extrairDinheiro(no.text, regexMoedaExtra, simboloMoedaPadrao)?.let { (valor, simbolo) ->
                DinheiroNo(no, valor, simbolo, no.text)
            }
        }
        if (nosDinheiro.isEmpty()) return null

        val valorPrincipal = nosDinheiro
            .filter { it.valor > 0.5 && !REGEX_GORJETA.containsMatchIn(it.texto) }
            .maxOfOrNull { it.valor } ?: return null
        val noValorPrincipal = nosDinheiro.firstOrNull { it.valor == valorPrincipal }
        val simbolo = noValorPrincipal?.simbolo ?: simboloMoedaPadrao

        val valorGorjeta = nosDinheiro
            .filter { REGEX_GORJETA.containsMatchIn(it.texto) }
            .maxOfOrNull { it.valor }

        val distancias = extrairDistancias(textosBrutos)
        val (distEmbarqueKm, distTrajetoKm, distTotalKm) = consolidarDistancias(distancias)

        val duracaoMin = textosBrutos.mapNotNull { extrairDuracaoMinutos(it) }
            .filter { it in 1.0..600.0 }
            .maxOrNull()

        if (distTotalKm == null && duracaoMin == null) return null

        val expiraEmSeg = textosBrutos.mapNotNull { extrairExpiracaoSegundos(it) }
            .filter { it in 1..300 }
            .minOrNull()

        val ehReserva = textosBrutos.any { REGEX_RESERVA.containsMatchIn(it) }

        val noAceitar = localizarNo(nos, REGEX_ACEITAR, apenasClicaveis = true)
            ?: localizarNo(nos, REGEX_ACEITAR, apenasClicaveis = false)
            ?: toqueCartaoAceitar(pacoteApp, nos, noValorPrincipal?.no)

        val noRecusar = localizarNo(nos, REGEX_RECUSAR, apenasClicaveis = true)
            ?: localizarNo(nos, REGEX_RECUSAR, apenasClicaveis = false)

        val enderecos = filtrarEnderecosCandidatos(nos)

        return OfertaBrasilDetectada(
            pacoteApp = pacoteApp,
            valorBrutoCentavos = (valorPrincipal * 100.0).roundToInt(),
            gorjetaCentavos = valorGorjeta?.let { (it * 100.0).roundToInt() },
            distanciaEmbarqueKm = distEmbarqueKm?.let { arredondarUmaCasa(it) },
            distanciaTrajetoKm = distTrajetoKm?.let { arredondarUmaCasa(it) },
            distanciaTotalKm = distTotalKm?.let { arredondarUmaCasa(it) },
            duracaoMinutos = duracaoMin,
            textosBrutos = textosBrutos,
            enderecosDetectados = enderecos,
            simboloMoeda = simbolo,
            expiraEmSegundos = expiraEmSeg,
            ehReserva = ehReserva,
            noAceitar = noAceitar,
            noRecusar = noRecusar,
        )
    }

    private fun extrairDistancias(textos: List<String>): List<DistanciaLida> {
        val achados = mutableListOf<DistanciaLida>()
        for (texto in textos) {
            val ehEmbarque = REGEX_EMBARQUE.containsMatchIn(texto)
            val ehTrajeto = REGEX_TRAJETO.containsMatchIn(texto)

            REGEX_MILHAS.findAll(texto).forEach { match ->
                val milhas = match.groupValues[1].replace(",", ".").toDoubleOrNull()
                if (milhas != null && milhas in 0.05..350.0) {
                    achados.add(DistanciaLida(milhas * 1.609344, ehEmbarque, ehTrajeto))
                }
            }
            REGEX_KM.findAll(texto).forEach { match ->
                val km = match.groupValues[1].replace(",", ".").toDoubleOrNull()
                if (km != null && km in 0.05..500.0) {
                    achados.add(DistanciaLida(km, ehEmbarque, ehTrajeto))
                }
            }
            REGEX_METROS.findAll(texto).forEach { match ->
                val metros = match.groupValues[1].toDoubleOrNull()
                if (metros != null && metros in 20.0..5000.0) {
                    achados.add(DistanciaLida(metros / 1000.0, ehEmbarque, ehTrajeto))
                }
            }
        }
        return achados
    }

    private fun consolidarDistancias(leituras: List<DistanciaLida>): Triple<Double?, Double?, Double?> {
        if (leituras.isEmpty()) return Triple(null, null, null)

        // Remove duplicatas idênticas comuns quando o Accessibility lê nós pai/filho juntos.
        val unicas = mutableListOf<DistanciaLida>()
        for (l in leituras) {
            val jaExiste = unicas.any { abs(it.km - l.km) < 0.05 && it.ehEmbarque == l.ehEmbarque }
            if (!jaExiste) unicas.add(l)
        }

        if (unicas.size == 1) {
            val unica = unicas.first()
            return if (unica.ehEmbarque && !unica.ehTrajeto) {
                Triple(unica.km, null, unica.km)
            } else {
                Triple(null, unica.km, unica.km)
            }
        }

        val embarqueExplicito = unicas.firstOrNull { it.ehEmbarque && !it.ehTrajeto }
        val trajetoExplicito = unicas.filter { !it.ehEmbarque || it.ehTrajeto }.maxByOrNull { it.km }

        if (embarqueExplicito != null && trajetoExplicito != null && abs(embarqueExplicito.km - trajetoExplicito.km) >= 0.05) {
            return Triple(embarqueExplicito.km, trajetoExplicito.km, embarqueExplicito.km + trajetoExplicito.km)
        }

        // Em telas Uber/99 sem rótulo explícito, o deslocamento até embarque costuma aparecer primeiro (e/ou ser menor).
        val primeira = unicas.first().km
        val maiorRestante = unicas.drop(1).maxOfOrNull { it.km }
        if (maiorRestante != null && abs(primeira - maiorRestante) >= 0.05) {
            val embarque = minOf(primeira, maiorRestante)
            val trajeto = maxOf(primeira, maiorRestante)
            return Triple(embarque, trajeto, embarque + trajeto)
        }

        val unicaKm = unicas.maxOf { it.km }
        return Triple(null, unicaKm, unicaKm)
    }

    private fun extrairDuracaoMinutos(texto: String): Double? {
        if (REGEX_DICA_TIMER.containsMatchIn(texto.trim())) return null
        REGEX_HORAS_MIN.find(texto)?.let { match ->
            val horas = match.groupValues[1].toDoubleOrNull() ?: return@let
            val mins = match.groupValues.getOrNull(2)?.toDoubleOrNull() ?: 0.0
            return horas * 60.0 + mins
        }
        return REGEX_MINUTOS.find(texto)?.groupValues?.get(1)?.toDoubleOrNull()
    }

    private fun extrairExpiracaoSegundos(texto: String): Int? {
        return REGEX_EXPIRACAO.find(texto.trim())?.let { match ->
            val mm = match.groupValues[1].toIntOrNull()
            if (mm != null) {
                mm * 60 + (match.groupValues[2].toIntOrNull() ?: 0)
            } else {
                (match.groupValues[3].ifEmpty { match.groupValues[5] }).toIntOrNull()
            }
        }
    }

    private fun filtrarEnderecosCandidatos(nos: List<OfferParser.FlatNode>): List<String> {
        return nos.mapNotNull { no ->
            val texto = no.text.trim()
            if (texto.length < 4) return@mapNotNull null
            if (REGEX_ACEITAR.matches(texto) || REGEX_RECUSAR.matches(texto)) return@mapNotNull null
            if (!texto.any { it.isLetter() }) return@mapNotNull null
            if (REGEX_EXPIRACAO.matches(texto)) return@mapNotNull null
            texto
        }.distinct()
    }

    private fun localizarNo(
        nos: List<OfferParser.FlatNode>,
        regex: Regex,
        apenasClicaveis: Boolean,
    ): NodeRef? {
        return nos.firstOrNull { no ->
            regex.containsMatchIn(no.text) && (!apenasClicaveis || no.clickable) && no.bounds.width() > 0
        }?.let { NodeRef(it.bounds, it.text) }
    }

    private fun toqueCartaoAceitar(
        pacoteApp: String,
        nos: List<OfferParser.FlatNode>,
        noValor: OfferParser.FlatNode?,
    ): NodeRef? {
        if (pacoteApp !in PACOTES_TOQUE_CARTAO) return null
        val alvo = noValor ?: return null
        val cx = alvo.bounds.centerX()
        val cy = alvo.bounds.centerY()
        return nos
            .filter { it.clickable && it.bounds.contains(cx, cy) }
            .minByOrNull { it.bounds.width() * it.bounds.height() }
            ?.let { NodeRef(it.bounds, it.text) }
    }

    private fun arredondarUmaCasa(valor: Double): Double =
        (valor * 10.0).roundToInt() / 10.0
}
