package br.com.kiastech.rotasegura.nucleo

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import app.gigflow.driver.ui.Ios

/**
 * Card flutuante do Rota Segura renderizado via TYPE_ACCESSIBILITY_OVERLAY
 * sem bloquear toques nos botões nativos dos aplicativos de corrida.
 */
class ControladorSobreposicao(private val servico: AccessibilityService) {

    enum class AcaoOverlay { ACEITAR, RECUSAR, CANCELAR_AUTO, EXPIRADA }

    private val gerenciadorJanela = servico.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var visualizacao: LinearLayout? = null
    private var textoContagem: TextView? = null
    private var textoExpiracao: TextView? = null
    private val manipulador = Handler(Looper.getMainLooper())
    private var tarefaExpiracao: Runnable? = null

    fun exibir(
        avaliada: OfertaAvaliadaRota,
        segundosAceiteAuto: Int = 0,
        aoAgir: (AcaoOverlay) -> Unit,
    ) {
        ocultar()
        val oferta = avaliada.oferta
        val moeda = oferta.simboloMoeda

        val (corFundoBadge, textoBadge) = when {
            avaliada.temRiscoCritico -> Color.parseColor("#B91C1C") to
                IdiomaApp.texto("ÁREA DE RISCO CRÍTICA", "ZONA DE RIESGO CRÍTICA", "CRITICAL RISK ZONE")
            avaliada.veredito == VereditoRota.VERDE -> Color.parseColor("#16915A") to
                IdiomaApp.texto("CORRIDA LUCRATIVA", "VIAJE RENTABLE", "GOOD OFFER")
            avaliada.veredito == VereditoRota.AMARELO && avaliada.temRiscoAtencao ->
                Color.parseColor("#B07A0D") to
                    IdiomaApp.texto("ATENÇÃO: ÁREA DE RISCO", "ATENCIÓN: ZONA DE RIESGO", "CAUTION: RISK ZONE")
            avaliada.veredito == VereditoRota.AMARELO -> Color.parseColor("#B07A0D") to
                IdiomaApp.texto("MARGEM LIMITE", "MARGEN LÍMITE", "BORDERLINE")
            else -> Color.parseColor("#D2432E") to
                IdiomaApp.texto("PREJUÍZO / RECUSAR", "PÉRDIDA / RECHAZAR", "SKIP IT")
        }

        val densidade = servico.resources.displayMetrics.density
        fun Int.dp() = (this * densidade).toInt()

        val corCard = if (avaliada.temRiscoCritico) {
            Color.parseColor("#F52A0A0A")
        } else {
            Color.parseColor("#F214191F")
        }

        val conteiner = LinearLayout(servico).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 10.dp(), 16.dp(), 12.dp())
            background = GradientDrawable().apply {
                cornerRadius = 14.dp().toFloat()
                setColor(corCard)
                if (avaliada.temRiscoCritico) {
                    setStroke(2.dp(), Color.parseColor("#FF453A"))
                }
            }
            elevation = 8.dp().toFloat()
        }

        val titulo = TextView(servico).apply {
            val prefixoReserva = if (oferta.ehReserva) {
                IdiomaApp.texto("AGENDADA · ", "PROGRAMADA · ", "RESERVED · ")
            } else {
                ""
            }
            text = "$prefixoReserva$textoBadge  ·  ${formatarMoeda(oferta.valorBrutoCentavos, moeda)}"
            setTextColor(Color.WHITE)
            textSize = 14.5f
            setTypeface(typeface, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = 8.dp().toFloat()
                setColor(corFundoBadge)
            }
            setPadding(10.dp(), 5.dp(), 10.dp(), 5.dp())
        }
        conteiner.addView(titulo)

        if (avaliada.riscosDetectados.isNotEmpty()) {
            val nomesRisco = avaliada.riscosDetectados.joinToString(", ") { it.zona.termoOuNome }
            val alertaRisco = TextView(servico).apply {
                val prefAlerta = IdiomaApp.texto("ALERTA DE SEGURANÇA", "ALERTA DE SEGURIDAD", "SAFETY ALERT")
                text = "$prefAlerta: $nomesRisco"
                setTextColor(Color.parseColor("#FFE4E6"))
                textSize = 12.5f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, 8.dp(), 0, 0)
            }
            conteiner.addView(alertaRisco)
        }

        val detalhes = buildString {
            append("${IdiomaApp.texto("Líquido", "Neto", "Net")}: ${formatarMoeda(avaliada.lucroLiquidoCentavos, moeda)}")
            if (avaliada.custoCombustivelCentavos > 0) {
                val comb = IdiomaApp.texto("comb.", "comb.", "fuel")
                append(" ($comb -${formatarMoeda(avaliada.custoCombustivelCentavos, moeda)})")
            }
            append("\n")
            val partes = mutableListOf<String>()
            avaliada.liquidoPorKmCentavos?.let { partes.add("${formatarMoeda(it, moeda)}/km") }
            avaliada.liquidoPorHoraCentavos?.let { partes.add("${formatarMoeda(it, moeda)}/h") }
            oferta.distanciaTotalKm?.let { distTotal ->
                if (oferta.distanciaEmbarqueKm != null && oferta.distanciaTrajetoKm != null) {
                    partes.add("${"%.1f".format(distTotal)} km (${"%.1f".format(oferta.distanciaEmbarqueKm)}+${"%.1f".format(oferta.distanciaTrajetoKm)})")
                } else {
                    partes.add("${"%.1f".format(distTotal)} km")
                }
            }
            oferta.duracaoMinutos?.let { partes.add("${it.toInt()} min") }
            append(partes.joinToString(" · "))

            val motivosFinanceiros = avaliada.motivos.filterNot {
                it.startsWith("ÁREA DE RISCO") || it.startsWith("ATENÇÃO NA ROTA") ||
                    it.startsWith("ZONA DE RIESGO") || it.startsWith("ATENCIÓN EN LA RUTA") ||
                    it.startsWith("CRITICAL RISK") || it.startsWith("ROUTE CAUTION")
            }
            if (motivosFinanceiros.isNotEmpty()) {
                append("\n${motivosFinanceiros.joinToString(" · ")}")
            }
        }

        conteiner.addView(
            TextView(servico).apply {
                text = detalhes
                setTextColor(Color.parseColor("#E5E7EB"))
                textSize = 12.5f
                setPadding(0, 8.dp(), 0, 0)
            },
        )

        if (oferta.noAceitar != null || oferta.noRecusar != null) {
            val linhaBotoes = LinearLayout(servico).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 10.dp(), 0, 0)
            }
            fun botao(rotulo: String, cor: Int, acao: AcaoOverlay) = Button(servico).apply {
                text = rotulo
                textSize = 12f
                setTextColor(Color.WHITE)
                isAllCaps = false
                background = GradientDrawable().apply {
                    cornerRadius = 18.dp().toFloat()
                    setColor(cor)
                }
                setOnClickListener { aoAgir(acao) }
            }
            oferta.noRecusar?.let {
                linhaBotoes.addView(botao(IdiomaApp.texto("Recusar", "Rechazar", "Decline"), Color.parseColor("#4A5260"), AcaoOverlay.RECUSAR))
            }
            if (oferta.noAceitar != null && !avaliada.temRiscoCritico) {
                linhaBotoes.addView(
                    botao(IdiomaApp.texto("Aceitar", "Aceptar", "Accept"), Color.parseColor("#0B8A80"), AcaoOverlay.ACEITAR),
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { marginStart = 8.dp() },
                )
            }
            conteiner.addView(linhaBotoes)
        }

        if (oferta.expiraEmSegundos != null) {
            if (segundosAceiteAuto <= 0) {
                textoExpiracao = TextView(servico).apply {
                    text = IdiomaApp.texto(
                        "Expira em ${oferta.expiraEmSegundos}s",
                        "Expira en ${oferta.expiraEmSegundos}s",
                        "Expires in ${oferta.expiraEmSegundos}s",
                    )
                    setTextColor(Color.parseColor("#9CA3AF"))
                    textSize = 12f
                    setPadding(0, 8.dp(), 0, 0)
                }
                conteiner.addView(textoExpiracao)
            }
            iniciarContagemExpiracao(oferta.expiraEmSegundos) { aoAgir(AcaoOverlay.EXPIRADA) }
        }

        if (segundosAceiteAuto > 0 && !avaliada.temRiscoCritico) {
            textoContagem = TextView(servico).apply {
                text = IdiomaApp.texto(
                    "Aceite automático em ${segundosAceiteAuto}s · toque para cancelar",
                    "Aceptación auto en ${segundosAceiteAuto}s · toca para cancelar",
                    "Auto-accepting in ${segundosAceiteAuto}s · tap to cancel",
                )
                setTextColor(Color.parseColor("#8BC5FF"))
                textSize = 12.5f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, 8.dp(), 0, 0)
                setOnClickListener { aoAgir(AcaoOverlay.CANCELAR_AUTO) }
            }
            conteiner.addView(textoContagem)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 24.dp()
        }

        try {
            gerenciadorJanela.addView(conteiner, params)
            visualizacao = conteiner
        } catch (_: Exception) {
            // O serviço pode estar em transição de desconexão.
        }

        if (avaliada.temRiscoCritico) {
            acionarAlertaRisco(critico = true)
        } else if (avaliada.temRiscoAtencao) {
            acionarAlertaRisco(critico = false)
        }
    }

    fun atualizarContagemAceite(segundosRestantes: Int) {
        textoContagem?.text = IdiomaApp.texto(
            "Aceite automático em ${segundosRestantes}s · toque para cancelar",
            "Aceptación auto en ${segundosRestantes}s · toca para cancelar",
            "Auto-accepting in ${segundosRestantes}s · tap to cancel",
        )
    }

    fun ocultar() {
        tarefaExpiracao?.let { manipulador.removeCallbacks(it) }
        tarefaExpiracao = null
        visualizacao?.let {
            try {
                gerenciadorJanela.removeView(it)
            } catch (_: Exception) {
            }
        }
        visualizacao = null
        textoContagem = null
        textoExpiracao = null
    }

    private fun iniciarContagemExpiracao(segundosIniciais: Int, aoExpirar: () -> Unit) {
        tarefaExpiracao?.let { manipulador.removeCallbacks(it) }
        var restante = segundosIniciais
        val tarefa = object : Runnable {
            override fun run() {
                restante--
                if (restante <= 0) {
                    aoExpirar()
                    return
                }
                textoExpiracao?.text = IdiomaApp.texto(
                    "Expira em ${restante}s",
                    "Expira en ${restante}s",
                    "Expires in ${restante}s",
                )
                manipulador.postDelayed(this, 1000)
            }
        }
        tarefaExpiracao = tarefa
        manipulador.postDelayed(tarefa, 1000)
    }

    private fun acionarAlertaRisco(critico: Boolean) {
        try {
            val vibrador = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (servico.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                servico.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrador != null && vibrador.hasVibrator()) {
                val padrao = if (critico) longArrayOf(0, 220, 100, 260, 100, 320) else longArrayOf(0, 180)
                vibrador.vibrate(VibrationEffect.createWaveform(padrao, -1))
            }
        } catch (_: Exception) {
        }

        if (!critico) return
        try {
            val gerador = ToneGenerator(AudioManager.STREAM_ALARM, 90)
            gerador.startTone(ToneGenerator.TONE_SUP_ERROR, 450)
            manipulador.postDelayed({
                try {
                    gerador.release()
                } catch (_: Exception) {
                }
            }, 600)
        } catch (_: Exception) {
        }
    }

    private fun formatarMoeda(centavos: Int?, simbolo: String): String =
        Ios.money(centavos, simbolo)

    companion object {
        fun servicoAtivo(contexto: Context): Boolean {
            val am = contexto.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
            val servicos = am.getEnabledAccessibilityServiceList(
                android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_GENERIC,
            )
            return servicos.any {
                it.resolveInfo.serviceInfo.packageName == contexto.packageName
            }
        }
    }
}
