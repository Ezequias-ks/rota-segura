package app.gigflow.driver.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import app.gigflow.driver.*
import app.gigflow.driver.ui.Ios.Palette
import app.gigflow.driver.ui.Ios.dp
import app.gigflow.driver.ui.Ios.haptic
import app.gigflow.driver.ui.Ios.pressable
import br.com.kiastech.rotasegura.nucleo.BancoLocal
import br.com.kiastech.rotasegura.nucleo.ClienteApiRotaSegura
import br.com.kiastech.rotasegura.nucleo.ConfiguracaoCombustivelVeiculo
import br.com.kiastech.rotasegura.nucleo.EstadoSessao
import br.com.kiastech.rotasegura.nucleo.IdiomaApp
import br.com.kiastech.rotasegura.nucleo.IdiomaSuportado
import br.com.kiastech.rotasegura.nucleo.NivelRisco
import br.com.kiastech.rotasegura.nucleo.RelatoComunidade
import br.com.kiastech.rotasegura.nucleo.SessaoUsuario
import br.com.kiastech.rotasegura.nucleo.TipoCorrespondencia
import br.com.kiastech.rotasegura.nucleo.ZonaRisco

/** Assist — assistant status, rules, automation switches, diagnostics. */
class AssistScreen(
    ctx: Context,
    private val p: Palette,
    private val settings: SettingsRepository,
    private val db: LocalDb,
    private val aoSolicitarLoginOuLogout: () -> Unit = {},
) {
    val screen = Screen(ctx, p, IdiomaApp.texto("Assistente", "Asistente", "Assistant"))
    private val ctx: Context = ctx
    private val bancoLocal = BancoLocal(ctx)

    private fun gap(h: Float) = View(ctx).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(ctx, h))
    }

    fun refresh() {
        screen.column.removeAllViews()
        val c = screen.column

        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Conta e Fluxo de Trabalho", "Cuenta y Flujo de Trabajo", "Account & Workflow")))
        c.addView(cartaoContaSessao())
        c.addView(gap(10f))
        c.addView(statusCard())
        c.addView(gap(10f))
        c.addView(setupCard())
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Veículo e Combustível", "Vehículo y Combustible", "Vehicle & Fuel")))
        c.addView(cartaoCombustivelVeiculo())
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Áreas de Risco (Escudo)", "Zonas de Riesgo (Escudo)", "Risk Zones (Shield)")))
        c.addView(cartaoZonasRisco())
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Automação", "Automatización", "Automation")))
        c.addView(automationCard())
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Regras de oferta", "Reglas de oferta", "Offer rules")))
        c.addView(rulesCard())
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Regras por aplicativo", "Reglas por aplicación", "Per-app rules")))
        c.addView(perAppCard())
        c.addView(TextView(ctx).apply {
            text = IdiomaApp.texto(
                "Aplicativos sem regra personalizada usam as metas globais acima.",
                "Las aplicaciones sin ajuste propio usan las reglas globales de arriba.",
                "Apps without an override use the global rules above.",
            )
            textSize = Ios.T_FOOTNOTE; setTextColor(p.label3)
            setPadding(dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 16f), 0)
        })
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Preferências", "Preferencias", "Preferences")))
        c.addView(preferencesCard())
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Diagnóstico", "Diagnóstico", "Diagnostics")))
        c.addView(diagnosticsCard())
        c.addView(TextView(ctx).apply {
            text = IdiomaApp.texto(
                "Última leitura realizada em cada app. Se uma oferta não foi avaliada, toque no app para inspecionar os textos lidos.",
                "Última lectura en cada app. Si una oferta no se evaluó, toca la app para ver los textos leídos.",
                "What the assistant last saw in each app. If an offer wasn't scored, tap the app to see the texts it read.",
            )
            textSize = Ios.T_FOOTNOTE; setTextColor(p.label3)
            setPadding(dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 16f), 0)
        })
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Sobre", "Acerca de", "About")))
        c.addView(aboutCard())
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Créditos", "Créditos", "Credits")))
        c.addView(creditsCard())
        screen.animateIn()
    }

    private fun statusCard(): View {
        val card = Sections.card(ctx, p)
        val on = OverlayController.isServiceEnabled(ctx)
        card.addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(ctx, 16f), dp(ctx, 14f), dp(ctx, 16f), dp(ctx, 14f))
            addView(View(ctx).apply {
                background = Ios.rounded(14f, if (on) p.green else p.red, ctx)
                layoutParams = LinearLayout.LayoutParams(dp(ctx, 10f), dp(ctx, 10f))
                    .apply { rightMargin = dp(ctx, 12f) }
            })
            addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                addView(TextView(ctx).apply {
                    text = if (on) {
                        IdiomaApp.texto("Assistente ativo", "Asistente activo", "Assistant is on")
                    } else {
                        IdiomaApp.texto("Assistente desligado", "Asistente desactivado", "Assistant is off")
                    }
                    textSize = Ios.T_HEADLINE
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(p.label)
                })
                addView(TextView(ctx).apply {
                    text = if (on) {
                        IdiomaApp.texto("Analisando ofertas nos apps de corrida", "Analizando ofertas en tus apps de viaje", "Scoring offers in your driver apps")
                    } else {
                        IdiomaApp.texto("Ative para avaliar corridas e áreas de risco", "Actívalo para evaluar ofertas y zonas de riesgo", "Enable it to score and auto-act on offers")
                    }
                    textSize = Ios.T_FOOTNOTE
                    setTextColor(p.label2)
                })
            })
        })
        if (!on) {
            card.addView(LinearLayout(ctx).apply {
                setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), dp(ctx, 14f))
                val btn = iosButton(ctx, p, IdiomaApp.texto("Ativar agora — leva 10 segundos", "Activar ahora — toma 10 segundos", "Enable now — takes 10 seconds"))
                addView(btn, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                btn.setOnClickListener {
                    ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            })
        }
        return card
    }

    /** Guided setup — Mystro's biggest UX lesson: the app does *nothing*
     *  until the accessibility service is on, so surface that loudly. */
    private fun setupCard(): View {
        val serviceOn = OverlayController.isServiceEnabled(ctx)
        val locOn = MileageTracker.hasLocationPermission(ctx)
        val notifOn = android.os.Build.VERSION.SDK_INT < 33 ||
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        if (serviceOn && locOn && notifOn) return View(ctx) // all good — hide

        val card = Sections.card(ctx, p)
        var first = true
        fun step(title: String, subtitle: String, glyph: String, done: Boolean, action: (() -> Unit)?) {
            if (!first) card.addView(Sections.separator(ctx, p))
            first = false
            card.addView(Sections.row(ctx, p,
                title = title,
                subtitle = subtitle,
                iconGlyph = if (done) "checkmark" else glyph,
                iconTint = if (done) p.green else p.orange,
                chevron = !done && action != null,
            ) { action?.invoke() })
        }
        step(
            IdiomaApp.texto("Ativar serviço de acessibilidade", "Activar servicio de accesibilidad", "Enable the accessibility service"),
            IdiomaApp.texto("Obrigatório — sem ele o assistente não lê os cartões", "Obligatorio — sin él el asistente no puede ver las ofertas", "Required — without it the assistant can't see offers at all"),
            "slider", serviceOn,
        ) {
            ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        step(
            IdiomaApp.texto("Permitir acesso à localização", "Permitir acceso a ubicación", "Allow location access"),
            IdiomaApp.texto("Necessário para medir km automáticos no turno", "Necesario para registrar distancia automática del turno", "Needed for automatic shift mileage"),
            "mappin", locOn,
        ) {
            (ctx as? android.app.Activity)?.requestPermissions(
                arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION),
                MainActivity.REQ_LOCATION,
            )
        }
        step(
            IdiomaApp.texto("Permitir notificações", "Permitir notificaciones", "Allow notifications"),
            IdiomaApp.texto("Exibe a notificação de turno enquanto você trabalha", "Muestra la notificación de seguimiento durante el turno", "Shows the shift-tracking notification while a shift runs"),
            "bell", notifOn,
        ) {
            (ctx as? android.app.Activity)?.requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 9)
        }
        c_footer(card, IdiomaApp.texto(
            "Conclua estas etapas para liberar a leitura em tempo real.",
            "Completa estos tres pasos para habilitar la lectura en tiempo real.",
            "Finish these three, then turn on the automation switches below.",
        ))
        return card
    }

    /** What the service last saw per watched app — tap to inspect. */
    private fun diagnosticsCard(): View {
        val card = Sections.card(ctx, p)
        var first = true
        watchedApps.forEach { (name, pkg) ->
            if (!first) card.addView(Sections.separator(ctx, p))
            first = false
            val snap = Diagnostics.get(ctx, pkg)
            val (label, tint) = when {
                snap == null -> IdiomaApp.texto("Ainda não detectado", "Aún no detectado", "Not seen yet") to p.label3
                snap.outcome == "offer" -> "${IdiomaApp.texto("Oferta analisada", "Oferta evaluada", "Offer scored")} · ${ago(snap.at)}" to p.green
                snap.outcome == "miss" -> "${IdiomaApp.texto("Leitura incompleta", "Lectura incompleta", "Screen missed")} · ${ago(snap.at)}" to p.orange
                else -> "${IdiomaApp.texto("Tela visualizada", "Pantalla vista", "Screen seen")} · ${ago(snap.at)}" to p.label2
            }
            card.addView(Sections.row(ctx, p,
                title = name,
                subtitle = label,
                iconGlyph = "doc", iconTint = tint,
                chevron = snap?.texts?.isNotEmpty() == true,
            ) { snap?.let { showDiag(name, it) } })
        }
        return card
    }

    private fun ago(at: Long): String {
        val s = (System.currentTimeMillis() - at) / 1000
        return when {
            s < 60 -> IdiomaApp.texto("agora mesmo", "ahora mismo", "just now")
            s < 3600 -> "${s / 60}m"
            s < 86400 -> "${s / 3600}h"
            else -> "${s / 86400}d"
        }
    }

    /** Sheet listing the texts the parser read — screenshot this to report. */
    private fun showDiag(name: String, snap: Diagnostics.Snap) {
        val sheet = IosSheet(ctx, p)
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 4f), dp(ctx, 20f), dp(ctx, 12f))
        }
        col.addView(TextView(ctx).apply {
            text = "$name · ${snap.outcome}"
            textSize = Ios.T_HEADLINE; setTypeface(typeface, Typeface.BOLD)
            setTextColor(p.label); setPadding(0, 0, 0, dp(ctx, 4f))
        })
        col.addView(TextView(ctx).apply {
            text = if (snap.outcome == "miss")
                IdiomaApp.texto(
                    "Esta tela tinha um valor, mas não foi reconhecida como oferta completa. Compartilhe este relatório para ajustarmos o parser.",
                    "Esta pantalla tenía un precio, pero no se reconoció como oferta completa. Comparte este informe para ajustar el lector.",
                    "This screen had a price on it but wasn't read as an offer — tap 'Share this report' and send it over.",
                )
            else IdiomaApp.texto("Textos lidos na última tela.", "Textos leídos en la última pantalla.", "Everything the assistant read on the last screen.")
            textSize = Ios.T_FOOTNOTE; setTextColor(p.label2)
            setPadding(0, 0, 0, dp(ctx, 10f))
        })
        snap.texts.forEach { t ->
            col.addView(TextView(ctx).apply {
                text = "· $t"
                textSize = Ios.T_FOOTNOTE; setTextColor(p.label)
                setPadding(0, dp(ctx, 2f), 0, dp(ctx, 2f))
            })
        }
        col.addView(TextView(ctx).apply {
            text = IdiomaApp.texto("Compartilhar relatório", "Compartir informe", "Share this report")
            textSize = Ios.T_BODY; setTypeface(typeface, Typeface.BOLD)
            setTextColor(p.tint); gravity = android.view.Gravity.CENTER
            setPadding(0, dp(ctx, 14f), 0, dp(ctx, 6f))
            setOnClickListener {
                val body = buildString {
                    append("$name · outcome=${snap.outcome}\n")
                    append("pkg=${
                        watchedApps.firstOrNull { it.first == name }?.second ?: "?"
                    }\n")
                    append("app=${ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName}\n\n")
                    snap.texts.forEach { append("· $it\n") }
                }
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                ctx.startActivity(Intent.createChooser(send, IdiomaApp.texto("Compartilhar diagnóstico", "Compartir diagnóstico", "Share diagnostics")))
            }
        })
        sheet.add(col).show()
    }

    private fun automationCard(): View {
        val card = Sections.card(ctx, p)
        val (r1, _) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Monitoramento", "Monitoreo", "Monitoring"),
            IdiomaApp.texto("Avaliar ofertas assim que aparecerem na tela", "Evaluar ofertas en cuanto aparezcan en pantalla", "Score offers as they appear"),
            settings.enabled,
        ) {
            settings.enabled = it
            if (!it) GigFlowAccessibilityService.instance?.stopWatching()
        }
        val (r2, _) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Aceite automático (corridas boas)", "Aceptar auto (viajes rentables)", "Auto-accept good offers"),
            IdiomaApp.texto("Somente quando todas as metas e segurança passarem", "Solo cuando todas las metas y seguridad se cumplan", "Only when every rule passes"),
            settings.autoAccept,
        ) { settings.autoAccept = it }
        val (r3, _) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Recusa automática (corridas ruins)", "Rechazar auto (viajes malos)", "Auto-decline bad offers"),
            IdiomaApp.texto("Quando falhar nas metas ou houver área de risco", "Cuando no cumpla metas o exista zona de riesgo", "Only when most rules fail"),
            settings.autoDecline,
        ) { settings.autoDecline = it }
        val (r4, _) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Alertas por voz", "Alertas por voz", "Voice alerts"),
            IdiomaApp.texto("Fala o veredito e alertas de risco em voz alta", "Lee el veredicto y alertas de riesgo en voz alta", "Speak verdicts aloud as offers appear"),
            settings.voiceAlerts,
        ) { settings.voiceAlerts = it }
        val (r5, _) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Registrar km do turno automaticamente", "Registrar km del turno automáticamente", "Auto-track mileage"),
            IdiomaApp.texto("Inicia rastreamento GPS ao abrir um app de corrida", "Inicia seguimiento GPS al abrir una app de viaje", "Start a GPS shift when a driver app opens"),
            settings.autoTrackShift,
        ) { settings.autoTrackShift = it }
        val (r6, _) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Registrar ganhos automaticamente", "Registrar ganancias automáticamente", "Auto-log earnings"),
            IdiomaApp.texto("Captura valores do resumo após a viagem", "Captura los montos del resumen al finalizar el viaje", "Record payouts from post-trip summary screens"),
            settings.autoLogEarnings,
        ) { settings.autoLogEarnings = it }
        card.addView(r1); card.addView(Sections.separator(ctx, p))
        card.addView(r2); card.addView(Sections.separator(ctx, p))
        card.addView(r3); card.addView(Sections.separator(ctx, p))
        card.addView(r4); card.addView(Sections.separator(ctx, p))
        card.addView(r5); card.addView(Sections.separator(ctx, p))
        card.addView(r6)

        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = IdiomaApp.texto("Contagem para aceite automático", "Cuenta regresiva de aceptación", "Auto-accept countdown"),
            subtitle = IdiomaApp.texto("Toque na contagem do card para cancelar", "Toca la cuenta regresiva en la tarjeta para cancelar", "Tap the countdown on the overlay to cancel"),
            iconGlyph = "bolt", iconTint = p.orange,
        ))
        card.addView(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), dp(ctx, 14f))
            val delays = listOf(3, 5, 8, 10)
            addView(IosSegmented(ctx, p,
                delays.map { "${it}s" },
                initial = delays.indexOf(settings.autoAcceptDelaySec).coerceAtLeast(0)
            ).apply { onSelected = { settings.autoAcceptDelaySec = delays[it] } },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        })
        val (rRes, _) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Incluir ofertas agendadas", "Incluir viajes programados", "Include reserved offers"),
            IdiomaApp.texto("Permite aceite automático em corridas agendadas", "Permite aceptación auto en viajes programados", "Scheduled work can auto-accept too"),
            settings.autoAcceptReservations,
        ) { settings.autoAcceptReservations = it }
        card.addView(rRes)
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = IdiomaApp.texto("Testar oferta (R$ 26,50)", "Probar oferta (R$ 26,50)", "Test offer (R$ 26.50)"),
            subtitle = if (OverlayController.isServiceEnabled(ctx))
                IdiomaApp.texto("Simula leitura com cálculo real de combustível", "Simula lectura con cálculo real de combustible", "Simulates reading with real fuel calculation")
            else IdiomaApp.texto("Ative o serviço de acessibilidade primeiro", "Activa primero el servicio de accesibilidad", "Enable the accessibility service first"),
            iconGlyph = "bolt", iconTint = p.tint,
            chevron = OverlayController.isServiceEnabled(ctx),
        ) {
            val svc = GigFlowAccessibilityService.instance
            if (svc != null) svc.testOffer(simularRisco = false)
            else Toast.makeText(ctx, IdiomaApp.texto("Ative o serviço de acessibilidade primeiro", "Activa primero el servicio de accesibilidad", "Enable the accessibility service first"), Toast.LENGTH_SHORT).show()
        })
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = IdiomaApp.texto("Testar alerta de área de risco", "Probar alerta de zona de riesgo", "Test risk zone alert"),
            subtitle = if (OverlayController.isServiceEnabled(ctx))
                IdiomaApp.texto("Dispara alerta vermelho crítico + som e vibração", "Dispara alerta roja crítica + sonido y vibración", "Triggers critical red alert + sound and vibration")
            else IdiomaApp.texto("Ative o serviço de acessibilidade primeiro", "Activa primero el servicio de accesibilidad", "Enable the accessibility service first"),
            iconGlyph = "bolt", iconTint = p.red,
            chevron = OverlayController.isServiceEnabled(ctx),
        ) {
            val svc = GigFlowAccessibilityService.instance
            if (svc != null) svc.testOffer(simularRisco = true)
            else Toast.makeText(ctx, IdiomaApp.texto("Ative o serviço de acessibilidade primeiro", "Activa primero el servicio de accesibilidad", "Enable the accessibility service first"), Toast.LENGTH_SHORT).show()
        })
        c_footer(card, IdiomaApp.texto(
            "Automação é estritamente opt-in e nunca aceita corridas com área de risco crítica.",
            "La automatización es estrictamente opcional y nunca acepta viajes con zona de riesgo crítica.",
            "Automation is strictly opt-in and never accepts rides in critical risk zones.",
        ))
        return card
    }

    private fun cartaoCombustivelVeiculo(): View {
        val card = Sections.card(ctx, p)
        val config = bancoLocal.obterConfiguracaoVeiculo()

        val cur = settings.currencySymbol
        val (linhaPreco, campoPreco) = Sections.formField(
            ctx, p,
            IdiomaApp.texto("Combustível ($cur/L)", "Combustible ($cur/L)", "Fuel ($cur/L)"),
            "%.2f".format(config.precoCombustivelCentavos / 100.0).replace(".", ","),
        )
        val (linhaConsumo, campoConsumo) = Sections.formField(
            ctx, p,
            IdiomaApp.texto("Consumo médio (km/L)", "Consumo medio (km/L)", "Fuel economy (km/L)"),
            "%.1f".format(config.consumoKmPorLitro).replace(".", ","),
        )
        val (linhaMinKm, campoMinKm) = Sections.formField(
            ctx, p,
            IdiomaApp.texto("Meta líquida ($cur/km)", "Meta neta ($cur/km)", "Net target ($cur/km)"),
            "%.2f".format(config.minimoLiquidoPorKmCentavos / 100.0).replace(".", ","),
        )
        val (linhaMinHora, campoMinHora) = Sections.formField(
            ctx, p,
            IdiomaApp.texto("Meta líquida ($cur/hora)", "Meta neta ($cur/hora)", "Net target ($cur/hr)"),
            "%.2f".format(config.minimoLiquidoPorHoraCentavos / 100.0).replace(".", ","),
        )

        card.addView(linhaPreco); card.addView(Sections.separator(ctx, p))
        card.addView(linhaConsumo); card.addView(Sections.separator(ctx, p))
        card.addView(linhaMinKm); card.addView(Sections.separator(ctx, p))
        card.addView(linhaMinHora); card.addView(Sections.separator(ctx, p))

        card.addView(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f))
            val botaoSalvar = iosButton(ctx, p, IdiomaApp.texto("Salvar parâmetros do veículo", "Guardar parámetros del vehículo", "Save vehicle parameters"))
            addView(botaoSalvar, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            botaoSalvar.setOnClickListener {
                fun lerDecimal(campo: android.widget.EditText): Double? =
                    campo.text.toString().trim().replace(",", ".").toDoubleOrNull()

                val preco = lerDecimal(campoPreco) ?: return@setOnClickListener bad(IdiomaApp.texto("Preço do combustível", "Precio del combustible", "Fuel price"))
                val consumo = lerDecimal(campoConsumo)?.takeIf { it >= 1.0 } ?: return@setOnClickListener bad(IdiomaApp.texto("Consumo km/L", "Consumo km/L", "Fuel economy"))
                val minKm = lerDecimal(campoMinKm) ?: return@setOnClickListener bad(IdiomaApp.texto("Meta /km", "Meta /km", "Target /km"))
                val minHora = lerDecimal(campoMinHora) ?: return@setOnClickListener bad(IdiomaApp.texto("Meta /h", "Meta /h", "Target /hr"))

                val precoCentavos = (preco * 100.0).toInt()
                val minKmCentavos = (minKm * 100.0).toInt()
                val minHoraCentavos = (minHora * 100.0).toInt()

                bancoLocal.salvarConfiguracaoVeiculo(
                    ConfiguracaoCombustivelVeiculo(
                        id = 1L,
                        precoCombustivelCentavos = precoCentavos,
                        consumoKmPorLitro = consumo,
                        minimoLiquidoPorKmCentavos = minKmCentavos,
                        minimoLiquidoPorHoraCentavos = minHoraCentavos,
                    ),
                )
                settings.minPerMileCents = (minKmCentavos * 1.609344).toInt()
                settings.minPerHourCents = minHoraCentavos
                Toast.makeText(ctx, IdiomaApp.texto("Parâmetros salvos no SQLite local", "Parámetros guardados en SQLite local", "Parameters saved to local SQLite"), Toast.LENGTH_SHORT).show()
            }
        })
        c_footer(card, IdiomaApp.texto(
            "O custo de combustível (embarque + trajeto) é descontado antes do semáforo.",
            "El costo de combustible (recogida + viaje) se descuenta antes del semáforo.",
            "Fuel cost (pickup + trip) is deducted before scoring.",
        ))
        return card
    }

    private fun cartaoZonasRisco(): View {
        val card = Sections.card(ctx, p)
        val zonas = bancoLocal.listarZonasRisco(apenasAtivas = false)

        card.addView(Sections.row(
            ctx, p,
            title = IdiomaApp.texto("Adicionar área, rua ou bairro", "Añadir zona, calle o barrio", "Add zone, street or neighborhood"),
            subtitle = IdiomaApp.texto("Prioridade máxima sobre o valor da corrida", "Prioridad máxima sobre el valor del viaje", "Highest priority over ride payout"),
            iconGlyph = "plus.circle", iconTint = p.red,
            chevron = true,
        ) { abrirModalNovaZonaRisco() })

        for (zona in zonas) {
            card.addView(Sections.separator(ctx, p))
            val corNivel = if (zona.nivelRisco == NivelRisco.EVITAR_CRITICO) p.red else p.orange
            val subtitulo = buildString {
                append(zona.nivelRisco.rotulo())
                append(" · ")
                append(zona.tipoCorrespondencia.rotulo())
                if (zona.cidadeUf.isNotBlank()) append(" · ${zona.cidadeUf}")
                if (!zona.ativo) append(" · ${IdiomaApp.texto("Desativada", "Desactivada", "Disabled")}")
            }
            card.addView(Sections.row(
                ctx, p,
                title = zona.termoOuNome,
                subtitle = subtitulo,
                iconGlyph = "mappin",
                iconTint = if (zona.ativo) corNivel else p.gray,
                chevron = true,
            ) { abrirOpcoesZonaRisco(zona) })
        }

        c_footer(
            card,
            if (zonas.isEmpty()) IdiomaApp.texto(
                "Nenhuma área cadastrada. Toque acima para adicionar ruas ou bairros a evitar.",
                "Sin zonas registradas. Toca arriba para añadir calles o barrios a evitar.",
                "No zones saved. Tap above to add streets or neighborhoods to avoid.",
            ) else IdiomaApp.texto(
                "${zonas.count { it.ativo }} ativa(s) de ${zonas.size} cadastrada(s). Comparação sem acentos em < 10 ms.",
                "${zonas.count { it.ativo }} activa(s) de ${zonas.size} registrada(s). Comparación sin acentos en < 10 ms.",
                "${zonas.count { it.ativo }} active out of ${zonas.size} saved. Accent-insensitive match in < 10 ms.",
            ),
        )
        return card
    }

    private fun abrirModalNovaZonaRisco() {
        val sheet = IosSheet(ctx, p)
        var tipoSelecionado = TipoCorrespondencia.PALAVRA_CHAVE
        var nivelSelecionado = NivelRisco.EVITAR_CRITICO

        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 4f), dp(ctx, 20f), dp(ctx, 12f))
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto("Nova Área de Risco", "Nueva Zona de Riesgo", "New Risk Zone")
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
                setPadding(0, 0, 0, dp(ctx, 10f))
            })
        }

        val campoTermo = Sections.field(ctx, p, IdiomaApp.texto("Rua, bairro ou palavra-chave", "Calle, barrio o palabra clave", "Street, neighborhood or keyword"), "", numeric = false).apply {
            background = Ios.rounded(Ios.R_BUTTON, p.fill, ctx)
        }
        val campoCidade = Sections.field(ctx, p, IdiomaApp.texto("Cidade/UF (opcional, ex.: Salvador/BA)", "Ciudad (opcional)", "City/State (optional)"), "", numeric = false).apply {
            background = Ios.rounded(Ios.R_BUTTON, p.fill, ctx)
        }

        col.addView(campoTermo)
        col.addView(gap(8f))
        col.addView(campoCidade)
        col.addView(gap(10f))

        col.addView(TextView(ctx).apply {
            text = IdiomaApp.texto("Tipo de correspondência", "Tipo de coincidencia", "Match type")
            textSize = Ios.T_FOOTNOTE
            setTextColor(p.label2)
            setPadding(0, 0, 0, dp(ctx, 4f))
        })
        col.addView(IosSegmented(ctx, p, listOf(
            TipoCorrespondencia.PALAVRA_CHAVE.rotulo(),
            TipoCorrespondencia.BAIRRO.rotulo(),
            TipoCorrespondencia.RUA_EXATA.rotulo(),
        ), initial = 0).apply {
            onSelected = { idx ->
                tipoSelecionado = when (idx) {
                    1 -> TipoCorrespondencia.BAIRRO
                    2 -> TipoCorrespondencia.RUA_EXATA
                    else -> TipoCorrespondencia.PALAVRA_CHAVE
                }
            }
        })
        col.addView(gap(10f))

        col.addView(TextView(ctx).apply {
            text = IdiomaApp.texto("Nível de alerta", "Nivel de alerta", "Alert level")
            textSize = Ios.T_FOOTNOTE
            setTextColor(p.label2)
            setPadding(0, 0, 0, dp(ctx, 4f))
        })
        col.addView(IosSegmented(ctx, p, listOf(
            IdiomaApp.texto("Crítico (Vermelho)", "Crítico (Rojo)", "Critical (Red)"),
            IdiomaApp.texto("Atenção (Amarelo)", "Atención (Amarillo)", "Caution (Yellow)"),
        ), initial = 0).apply {
            onSelected = { idx ->
                nivelSelecionado = if (idx == 1) NivelRisco.ATENCAO else NivelRisco.EVITAR_CRITICO
            }
        })

        sheet.add(col)
        val botaoSalvar = iosButton(ctx, p, IdiomaApp.texto("Salvar área de risco", "Guardar zona de riesgo", "Save risk zone"), p.red)
        sheet.add(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(botaoSalvar)
        })
        botaoSalvar.setOnClickListener {
            val termo = campoTermo.text.toString().trim()
            if (termo.length < 3) {
                Toast.makeText(ctx, IdiomaApp.texto("Informe pelo menos 3 caracteres", "Ingresa al menos 3 caracteres", "Enter at least 3 characters"), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            bancoLocal.inserirZonaRisco(
                termoOuNome = termo,
                tipoCorrespondencia = tipoSelecionado,
                nivelRisco = nivelSelecionado,
                cidadeUf = campoCidade.text.toString().trim(),
            )
            Toast.makeText(ctx, IdiomaApp.texto("Área de risco salva", "Zona de riesgo guardada", "Risk zone saved"), Toast.LENGTH_SHORT).show()
            sheet.dismiss()
            refresh()
        }
        sheet.show()
    }

    private fun abrirOpcoesZonaRisco(zona: ZonaRisco) {
        val sheet = IosSheet(ctx, p)
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 4f), dp(ctx, 20f), dp(ctx, 12f))
            addView(TextView(ctx).apply {
                text = zona.termoOuNome
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                val rotNorm = IdiomaApp.texto("Normalizado", "Normalizado", "Normalized")
                text = "$rotNorm: \"${zona.textoNormalizado}\" · ${zona.nivelRisco.rotulo()}"
                textSize = Ios.T_FOOTNOTE
                setTextColor(p.label2)
                setPadding(0, dp(ctx, 4f), 0, dp(ctx, 8f))
            })
        }
        sheet.add(col)

        val botaoAlternar = iosButton(
            ctx, p,
            if (zona.ativo) IdiomaApp.texto("Desativar temporariamente", "Desactivar temporalmente", "Temporarily disable")
            else IdiomaApp.texto("Reativar área de risco", "Reactivar zona de riesgo", "Re-enable risk zone"),
        )
        val botaoExcluir = iosButton(ctx, p, IdiomaApp.texto("Excluir área", "Eliminar zona", "Delete zone"), p.red)
        sheet.add(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(botaoAlternar)
            addView(botaoExcluir)
            (botaoExcluir.layoutParams as? LinearLayout.LayoutParams)?.topMargin = dp(ctx, 8f)
        })
        botaoAlternar.setOnClickListener {
            bancoLocal.alternarAtivoZonaRisco(zona.id, !zona.ativo)
            sheet.dismiss()
            refresh()
        }
        botaoExcluir.setOnClickListener {
            bancoLocal.excluirZonaRisco(zona.id)
            Toast.makeText(ctx, IdiomaApp.texto("Área removida", "Zona eliminada", "Zone removed"), Toast.LENGTH_SHORT).show()
            sheet.dismiss()
            refresh()
        }
        sheet.show()
    }

    private fun rulesCard(): View {
        val card = Sections.card(ctx, p)
        val isKm = settings.distanceUnit == "KM"
        val cur = settings.currencySymbol
        val curEntry = Currencies.forCode(settings.currencyCode)
        val rCur = Sections.row(ctx, p,
            title = IdiomaApp.texto("Moeda", "Moneda", "Currency"),
            subtitle = curEntry?.name ?: IdiomaApp.texto("Símbolo personalizado", "Símbolo personalizado", "Custom symbol"),
            value = if (curEntry != null) "${curEntry.symbol} · ${curEntry.code}"
                    else settings.currencySymbol,
            iconGlyph = "globe", iconTint = p.tint, chevron = true,
        ) { pickCurrency() }
        val (rMile, mile) = Sections.formField(ctx, p,
            "${IdiomaApp.texto("Mín", "Mín", "Min")} $cur / ${if (isKm) "km" else IdiomaApp.texto("milha", "milla", "mile")}",
            "%.2f".format(if (isKm) settings.minPerMileCents / 1.609344 / 100.0 else settings.minPerMileCents / 100.0))
        val (rHour, hour) = Sections.formField(ctx, p, "${IdiomaApp.texto("Mín", "Mín", "Min")} $cur / ${IdiomaApp.texto("hora", "hora", "hour")}", "%.2f".format(settings.minPerHourCents / 100.0))
        val (rPayout, payout) = Sections.formField(ctx, p, IdiomaApp.texto("Valor mínimo", "Pago mínimo", "Min payout"), "%.2f".format(settings.minPayoutCents / 100.0), hint = cur)
        val (rDist, dist) = Sections.formField(ctx, p, "${IdiomaApp.texto("Distância máx", "Distancia máx", "Max distance")} (${if (isKm) "km" else "mi"})",
            "%.1f".format(if (isKm) settings.maxDistanceKm else settings.maxDistanceKm * 0.621371))
        card.addView(rCur); card.addView(Sections.separator(ctx, p))
        card.addView(rMile); card.addView(Sections.separator(ctx, p))
        card.addView(rHour); card.addView(Sections.separator(ctx, p))
        card.addView(rPayout); card.addView(Sections.separator(ctx, p))
        card.addView(rDist); card.addView(Sections.separator(ctx, p))
        card.addView(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f))
            val btn = iosButton(ctx, p, IdiomaApp.texto("Salvar regras", "Guardar reglas", "Save rules"))
            addView(btn, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            btn.setOnClickListener {
                val perDist = (mile.text.toString().replace(",", ".").toDoubleOrNull() ?: 1.5) * 100
                settings.minPerMileCents = (if (isKm) perDist * 1.609344 else perDist).toInt()
                settings.minPerHourCents = ((hour.text.toString().replace(",", ".").toDoubleOrNull() ?: 20.0) * 100).toInt()
                settings.minPayoutCents = ((payout.text.toString().replace(",", ".").toDoubleOrNull() ?: 4.0) * 100).toInt()
                settings.maxDistanceKm = (dist.text.toString().replace(",", ".").toDoubleOrNull() ?: 25.0).let {
                    if (isKm) it else it / 0.621371
                }
                Toast.makeText(ctx, IdiomaApp.texto("Salvo", "Guardado", "Saved"), Toast.LENGTH_SHORT).show()
            }
        })
        c_footer(card, IdiomaApp.texto(
            "Os limites utilizam a moeda configurada acima (padrão Brasil: BRL / R$).",
            "Los límites utilizan la moneda configurada arriba.",
            "Thresholds are in your configured currency.",
        ))
        return card
    }

    private fun aboutCard(): View {
        val card = Sections.card(ctx, p)
        card.addView(Sections.row(ctx, p,
            title = IdiomaApp.texto("Aplicativos monitorados", "Aplicaciones monitoreadas", "Watched apps"),
            value = "${ctx.resources.getStringArray(app.gigflow.driver.R.array.watched_packages).size} apps",
            iconGlyph = "grid", iconTint = p.tint,
            chevron = true,
        ) { showWatchedApps() })
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = IdiomaApp.texto("Privacidade (LGPD)", "Privacidad (LGPD)", "Privacy (Local)"),
            subtitle = IdiomaApp.texto("Leitura de tela 100% local no dispositivo", "Lectura de pantalla 100% local en el dispositivo", "100% on-device screen processing"),
            iconGlyph = "doc", iconTint = p.green,
        ))
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = IdiomaApp.texto("Versão", "Versión", "Version"),
            value = try {
                ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
            } catch (_: Exception) { "?" },
            iconGlyph = "doc", iconTint = p.gray,
        ))
        c_footer(card, IdiomaApp.texto(
            "Tudo permanece no dispositivo. Rota Segura não possui vínculo com Uber, 99 ou GO.",
            "Todo permanece en el dispositivo. Rota Segura no tiene vínculo con Uber, 99 o GO.",
            "Everything stays on-device. Rota Segura is not affiliated with Uber, 99 or GO.",
        ))
        return card
    }

    /** Idioma, unidades, tempo do overlay, vibração e histórico. */
    private fun preferencesCard(): View {
        val card = Sections.card(ctx, p)
        val idiomaAtual = IdiomaSuportado.deCodigo(settings.codigoIdioma)

        card.addView(Sections.row(
            ctx, p,
            title = IdiomaApp.texto("Idioma", "Idioma", "Language"),
            subtitle = idiomaAtual.nomeExibicao,
            value = idiomaAtual.codigo,
            iconGlyph = "globe", iconTint = p.tint,
            chevron = true,
        ) { escolherIdioma() })
        card.addView(Sections.separator(ctx, p))

        card.addView(prefSegmentedRow(
            IdiomaApp.texto("Unidades", "Unidades", "Units"),
            listOf(IdiomaApp.texto("Milhas", "Millas", "Miles"), IdiomaApp.texto("Quilômetros", "Kilómetros", "Kilometres")),
            if (settings.distanceUnit == "KM") 1 else 0,
        ) {
            settings.distanceUnit = if (it == 1) "KM" else "MI"
        })
        card.addView(Sections.separator(ctx, p))

        val secs = listOf(0, 10, 30, 60)
        card.addView(prefSegmentedRow(
            IdiomaApp.texto("Duração do card flutuante", "Duración de la tarjeta", "Overlay shows for"),
            listOf(IdiomaApp.texto("Até sumir", "Hasta desaparecer", "Until gone"), "10 s", "30 s", "60 s"),
            secs.indexOf(settings.overlaySeconds).coerceAtLeast(0),
        ) {
            settings.overlaySeconds = secs[it]
        })
        card.addView(Sections.separator(ctx, p))

        val (rHap, _) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Resposta tátil", "Vibración táctil", "Haptic feedback"),
            IdiomaApp.texto("Vibrar ao tocar botões e seletores", "Vibrar al tocar botones y controles", "Vibrate on taps and toggles"),
            settings.haptics,
        ) { settings.haptics = it }
        card.addView(rHap)
        card.addView(Sections.separator(ctx, p))

        card.addView(Sections.row(ctx, p,
            title = IdiomaApp.texto("Limpar histórico de ofertas", "Borrar historial de ofertas", "Clear offer log"),
            subtitle = IdiomaApp.texto("Remove o histórico local de ofertas avaliadas", "Elimina el historial local de ofertas evaluadas", "Removes the local history of scored offers"),
            iconGlyph = "trash", iconTint = p.red,
        ) {
            OfferLog.clear(ctx)
            Toast.makeText(ctx, IdiomaApp.texto("Histórico limpo", "Historial borrado", "Offer log cleared"), Toast.LENGTH_SHORT).show()
        })
        return card
    }

    private fun escolherIdioma() {
        val sheet = IosSheet(ctx, p)
        val atual = IdiomaSuportado.deCodigo(settings.codigoIdioma)
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 4f), dp(ctx, 20f), dp(ctx, 10f))
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto("Idioma do aplicativo", "Idioma de la aplicación", "App language")
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Selecione o idioma da interface e dos alertas por voz.",
                    "Selecciona el idioma de la interfaz y alertas por voz.",
                    "Select interface and voice alert language.",
                )
                textSize = Ios.T_FOOTNOTE
                setTextColor(p.label2)
                setPadding(0, dp(ctx, 2f), 0, dp(ctx, 6f))
            })
        }
        sheet.add(col)

        val lista = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(ctx, 8f))
        }
        IdiomaSuportado.entries.forEach { idioma ->
            val selecionado = idioma == atual
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(dp(ctx, 20f), dp(ctx, 10f), dp(ctx, 20f), dp(ctx, 10f))
            }
            row.addView(TextView(ctx).apply {
                text = idioma.codigo
                textSize = Ios.T_CAPTION
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (selecionado) p.tint else p.label)
                gravity = android.view.Gravity.CENTER
                background = Ios.rounded(7f, if (selecionado) p.card2 else p.fill, ctx)
            }, LinearLayout.LayoutParams(dp(ctx, 56f), dp(ctx, 30f)).apply {
                rightMargin = dp(ctx, 12f)
            })
            row.addView(TextView(ctx).apply {
                text = idioma.nomeExibicao
                textSize = Ios.T_BODY
                setTextColor(p.label)
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            if (selecionado) {
                row.addView(Icons.view(ctx, "checkmark", p.tint, 16f))
            }
            row.pressable()
            row.setOnClickListener {
                row.haptic()
                settings.codigoIdioma = idioma.codigo
                IdiomaApp.definir(ctx, idioma.codigo)
                sheet.dismiss()
                (ctx as? android.app.Activity)?.recreate()
            }
            lista.addView(row)
        }
        sheet.add(lista).show()
    }

    private fun prefSegmentedRow(
        label: String, options: List<String>, initial: Int, onPick: (Int) -> Unit,
    ): View {
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16f), dp(ctx, 10f), dp(ctx, 16f), dp(ctx, 12f))
            addView(TextView(ctx).apply {
                text = label; textSize = Ios.T_SUBHEAD; setTextColor(p.label2)
                setPadding(0, 0, 0, dp(ctx, 8f))
            })
            addView(IosSegmented(ctx, p, options, initial = initial).apply {
                onSelected = onPick
            })
        }
    }

    private val watchedApps = listOf(
        "Uber Motorista" to "com.ubercab.driver",
        "99 Motorista" to "com.taxis99",
        "99 Driver" to "com.app99.driver",
    )

    /** Mystro-style per-service filters — one row per watched app. */
    private fun perAppCard(): View {
        val card = Sections.card(ctx, p)
        watchedApps.forEachIndexed { i, (name, pkg) ->
            if (i > 0) card.addView(Sections.separator(ctx, p))
            val overridden = settings.platformOverride(pkg) != null
            card.addView(Sections.row(ctx, p,
                title = name,
                value = if (overridden) IdiomaApp.texto("Personalizado", "Personalizado", "Custom") else null,
                iconGlyph = "slider", iconTint = if (overridden) p.orange else p.gray,
                chevron = true,
            ) { editAppRules(name, pkg) })
        }
        return card
    }

    /** Override sheet: same rule fields, scoped to one driver app. */
    private fun editAppRules(name: String, pkg: String) {
        val sheet = IosSheet(ctx, p)
        val isKm = settings.distanceUnit == "KM"
        val cur = settings.currencySymbol
        val eff = settings.rulesFor(pkg) // effective rules: override ?? global

        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 4f), dp(ctx, 20f), dp(ctx, 16f))
            addView(TextView(ctx).apply {
                text = name
                textSize = Ios.T_HEADLINE; setTypeface(typeface, Typeface.BOLD); setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Substitui as regras globais para ofertas deste aplicativo.",
                    "Anula las reglas globales para ofertas de esta aplicación.",
                    "Overrides the global rules for offers from this app.",
                )
                textSize = Ios.T_FOOTNOTE; setTextColor(p.label2)
                setPadding(0, dp(ctx, 2f), 0, dp(ctx, 12f))
            })
        }

        val (rA, swA) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Aceite automático (boas)", "Aceptar auto (buenas)", "Auto-accept good offers"),
            IdiomaApp.texto("Com contagem regressiva", "Con cuenta regresiva", "Countdown applies"),
            eff.autoAccept,
        ) { }
        val (rD, swD) = Sections.switchRow(ctx, p,
            IdiomaApp.texto("Recusa automática (ruins)", "Rechazar auto (malas)", "Auto-decline bad offers"),
            IdiomaApp.texto("Imediata", "Inmediata", "Immediate"),
            eff.autoDecline,
        ) { }
        col.addView(rA); col.addView(Sections.separator(ctx, p)); col.addView(rD)
        col.addView(Sections.separator(ctx, p))

        val (r1, mile) = Sections.formField(ctx, p,
            "${IdiomaApp.texto("Mín", "Mín", "Min")} $cur / ${if (isKm) "km" else IdiomaApp.texto("milha", "milla", "mile")}",
            "%.2f".format(if (isKm) eff.minPerMileCents / 1.609344 / 100.0 else eff.minPerMileCents / 100.0))
        val (r2, hour) = Sections.formField(ctx, p, "${IdiomaApp.texto("Mín", "Mín", "Min")} $cur / ${IdiomaApp.texto("hora", "hora", "hour")}", "%.2f".format(eff.minPerHourCents / 100.0))
        val (r3, payout) = Sections.formField(ctx, p, IdiomaApp.texto("Valor mínimo", "Pago mínimo", "Min payout"), "%.2f".format(eff.minPayoutCents / 100.0), hint = cur)
        val (r4, dist) = Sections.formField(ctx, p, "${IdiomaApp.texto("Distância máx", "Distancia máx", "Max distance")} (${if (isKm) "km" else "mi"})",
            "%.1f".format(if (isKm) eff.maxDistanceKm else eff.maxDistanceKm * 0.621371))
        col.addView(r1); col.addView(Sections.separator(ctx, p))
        col.addView(r2); col.addView(Sections.separator(ctx, p))
        col.addView(r3); col.addView(Sections.separator(ctx, p))
        col.addView(r4)
        sheet.add(col)

        val save = iosButton(ctx, p, IdiomaApp.texto("Salvar regras do app", "Guardar reglas de la app", "Save overrides"))
        val reset = iosButton(ctx, p, IdiomaApp.texto("Restaurar regras globais", "Restaurar reglas globales", "Reset to global rules"), p.fill)
        reset.setTextColor(p.label)
        sheet.add(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(save); addView(reset)
            (reset.layoutParams as? LinearLayout.LayoutParams)?.topMargin = dp(ctx, 8f)
        })

        save.setOnClickListener {
            val dpm = mile.text.toString().replace(",", ".").toDoubleOrNull() ?: return@setOnClickListener bad(IdiomaApp.texto("Mínimo por distância", "Mínimo por distancia", "Min per-distance"))
            val dph = hour.text.toString().replace(",", ".").toDoubleOrNull() ?: return@setOnClickListener bad(IdiomaApp.texto("Mínimo por hora", "Mínimo por hora", "Min per-hour"))
            val pay = payout.text.toString().replace(",", ".").toDoubleOrNull() ?: return@setOnClickListener bad(IdiomaApp.texto("Valor mínimo", "Pago mínimo", "Min payout"))
            val d = dist.text.toString().replace(",", ".").toDoubleOrNull() ?: return@setOnClickListener bad(IdiomaApp.texto("Distância máxima", "Distancia máxima", "Max distance"))
            settings.setPlatformOverride(pkg, JSONObject()
                .put("autoAccept", swA.isChecked)
                .put("autoDecline", swD.isChecked)
                .put("minPerMileCents", ((if (isKm) dpm * 1.609344 else dpm) * 100).toInt())
                .put("minPerHourCents", (dph * 100).toInt())
                .put("minPayoutCents", (pay * 100).toInt())
                .put("maxDistanceKm", if (isKm) d else d * 1.609344)
            )
            Toast.makeText(ctx, "$name: ${IdiomaApp.texto("regras salvas", "reglas guardadas", "rules saved")}", Toast.LENGTH_SHORT).show()
            sheet.dismiss(); refresh()
        }
        reset.setOnClickListener {
            settings.clearPlatformOverride(pkg)
            sheet.dismiss(); refresh()
        }
        sheet.show()
    }

    private fun bad(msg: String) {
        Toast.makeText(ctx, "$msg: ${IdiomaApp.texto("informe um número válido", "ingresa un número válido", "must be a number")}", Toast.LENGTH_SHORT).show()
    }

    /** Every currency in the registry, plus a custom-symbol escape hatch. */
    private fun pickCurrency() {
        val sheet = IosSheet(ctx, p)
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 4f), dp(ctx, 20f), dp(ctx, 10f))
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto("Moeda", "Moneda", "Currency")
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Usada nos limites de ganho, valores e alertas por voz.",
                    "Usada en los límites de ganancia, montos y alertas por voz.",
                    "Used for rule thresholds, amounts and voice alerts.",
                )
                textSize = Ios.T_FOOTNOTE
                setTextColor(p.label2)
                setPadding(0, dp(ctx, 2f), 0, 0)
            })
        }
        sheet.add(col)

        val list = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(ctx, 8f))
        }
        Currencies.ALL.forEach { c ->
            list.addView(currencyRow(c, sheet))
        }
        list.addView(Sections.separator(ctx, p))
        list.addView(Sections.row(ctx, p,
            title = IdiomaApp.texto("Símbolo personalizado…", "Símbolo personalizado…", "Custom symbol…"),
            subtitle = IdiomaApp.texto("Digite qualquer símbolo monetário", "Escribe cualquier símbolo monetario", "Type any symbol — offers match on it too"),
            iconGlyph = "plus.circle", iconTint = p.gray,
            chevron = true,
        ) { sheet.dismiss(); pickCustomCurrency() })

        val scroll = android.widget.ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            addView(list)
        }
        sheet.add(scroll)
        // Cap the list so the sheet stays a sheet.
        scroll.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 380f))
        sheet.show()
    }

    private fun currencyRow(c: Currencies.Entry, sheet: IosSheet): View {
        val selected = settings.currencyCode == c.code
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 8f), dp(ctx, 20f), dp(ctx, 8f))
        }
        row.addView(TextView(ctx).apply {
            text = c.symbol
            textSize = Ios.T_SUBHEAD
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (selected) p.tint else p.label)
            gravity = android.view.Gravity.CENTER
            background = Ios.rounded(7f,
                if (selected) p.card2 else p.fill, ctx)
        }, LinearLayout.LayoutParams(dp(ctx, 46f), dp(ctx, 30f)).apply {
            rightMargin = dp(ctx, 12f)
        })
        row.addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(ctx).apply {
                text = c.name; textSize = Ios.T_BODY; setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = c.code; textSize = Ios.T_CAPTION; setTextColor(p.label3)
            })
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (selected) {
            row.addView(Icons.view(ctx, "checkmark", p.tint, 16f))
        }
        row.pressable()
        row.setOnClickListener {
            row.haptic()
            settings.currencyCode = c.code
            sheet.dismiss(); refresh()
        }
        return row
    }

    /** Escape hatch for symbols outside the registry. */
    private fun pickCustomCurrency() {
        val sheet = IosSheet(ctx, p)
        val field = android.widget.EditText(ctx).apply {
            hint = "e.g. ¥, R$, din"
            setHintTextColor(p.label3)
            setTextColor(p.label)
            textSize = Ios.T_BODY
            setText(settings.currencySymbol)
            setSingleLine()
            setPadding(dp(ctx, 16f), dp(ctx, 12f), dp(ctx, 16f), dp(ctx, 12f))
            background = Ios.rounded(Ios.R_BUTTON, p.fill, ctx)
        }
        sheet.add(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 4f), dp(ctx, 20f), dp(ctx, 12f))
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto("Moeda personalizada", "Moneda personalizada", "Custom currency")
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
                setPadding(0, 0, 0, dp(ctx, 10f))
            })
            addView(field)
        })
        val save = iosButton(ctx, p, IdiomaApp.texto("Usar este símbolo", "Usar este símbolo", "Use this symbol"))
        sheet.add(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(save)
        })
        save.setOnClickListener {
            val sym = field.text.toString().trim()
            if (sym.isEmpty()) {
                Toast.makeText(ctx, IdiomaApp.texto("Digite um símbolo", "Ingresa un símbolo", "Enter a symbol"), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            settings.currencySymbol = sym
            sheet.dismiss(); refresh()
        }
        sheet.show()
    }

    private fun showWatchedApps() {
        val sheet = IosSheet(ctx, p)
        val names = watchedApps
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 4f), dp(ctx, 20f), dp(ctx, 12f))
        }
        col.addView(TextView(ctx).apply {
            text = IdiomaApp.texto("Aplicativos monitorados", "Aplicaciones monitoreadas", "Watched apps")
            textSize = Ios.T_HEADLINE
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(p.label)
            setPadding(0, 0, 0, dp(ctx, 10f))
        })
        names.forEach { (name, pkg) ->
            col.addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(ctx, 6f), 0, dp(ctx, 6f))
                addView(TextView(ctx).apply {
                    text = name; textSize = Ios.T_BODY; setTextColor(p.label)
                })
                addView(TextView(ctx).apply {
                    text = pkg; textSize = Ios.T_CAPTION; setTextColor(p.label3)
                })
            })
        }
        col.addView(TextView(ctx).apply {
            text = IdiomaApp.texto(
                "O assistente lê apenas estes aplicativos e não enxerga nada além deles.",
                "El asistente solo lee estas aplicaciones y no ve nada más en tu teléfono.",
                "The assistant only reads these apps. It can't see anything else on your phone.",
            )
            textSize = Ios.T_FOOTNOTE; setTextColor(p.label2)
            setPadding(0, dp(ctx, 8f), 0, 0)
        })
        sheet.add(col).show()
    }

    private fun creditsCard(): View {
        val card = Sections.card(ctx, p)
        card.addView(Sections.row(ctx, p,
            title = "Kias Tech — Rota Segura",
            subtitle = "Ezequias Costa de Cerqueira",
            iconGlyph = "person", iconTint = p.tint,
        ))
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = IdiomaApp.texto("Licença MIT (Open Source)", "Licencia MIT (Código Abierto)", "MIT License (Open Source)"),
            subtitle = IdiomaApp.texto(
                "Derivado da base GigFlow — Copyright (c) 2026 Emre Karaaslan",
                "Derivado de la base GigFlow — Copyright (c) 2026 Emre Karaaslan",
                "Derived from GigFlow — Copyright (c) 2026 Emre Karaaslan",
            ),
            iconGlyph = "doc", iconTint = p.gray,
        ))
        return card
    }

    private fun cartaoContaSessao(): View {
        val card = Sections.card(ctx, p)
        val sessao = SessaoUsuario.obter(ctx)

        if (sessao.estado == EstadoSessao.AUTENTICADO) {
            val planoBadge = when (sessao.statusPlano) {
                "PRO_ATIVO" -> "PRO"
                "EXPIRADO" -> IdiomaApp.texto("Expirado", "Expirado", "Expired")
                else -> IdiomaApp.texto("Gratuito", "Gratis", "Free")
            }
            val subtituloPerfil = buildString {
                append(sessao.email)
                if (sessao.cidadeUfPadrao.isNotBlank()) append(" · ${sessao.cidadeUfPadrao}")
            }
            card.addView(Sections.row(
                ctx, p,
                title = sessao.nome.ifBlank { IdiomaApp.texto("Motorista conectado", "Conductor conectado", "Signed-in driver") },
                subtitle = subtituloPerfil,
                value = planoBadge,
                iconGlyph = "person",
                iconTint = if (sessao.planoProAtivo) p.green else p.tint,
            ))
            card.addView(Sections.separator(ctx, p))

            val ultimaSincTexto = if (sessao.ultimaSincronizacaoMs > 0L) {
                "${IdiomaApp.texto("Última sinc.", "Última sinc.", "Last sync")}: ${ago(sessao.ultimaSincronizacaoMs)}"
            } else {
                IdiomaApp.texto("Backup bidirecional de zonas e veículo", "Copia de seguridad de zonas y vehículo", "Two-way backup of zones & vehicle")
            }
            card.addView(Sections.row(
                ctx, p,
                title = IdiomaApp.texto("Sincronizar agora", "Sincronizar ahora", "Sync now"),
                subtitle = ultimaSincTexto,
                iconGlyph = "globe",
                iconTint = p.tint,
                chevron = true,
            ) {
                Toast.makeText(ctx, IdiomaApp.texto("Sincronizando…", "Sincronizando…", "Syncing…"), Toast.LENGTH_SHORT).show()
                ClienteApiRotaSegura.sincronizar(ctx, bancoLocal) { res ->
                    Toast.makeText(
                        ctx,
                        if (res.sucesso) IdiomaApp.texto("Sincronização concluída!", "¡Sincronización completa!", "Sync complete!") else res.mensagem,
                        Toast.LENGTH_SHORT,
                    ).show()
                    refresh()
                }
            })
            card.addView(Sections.separator(ctx, p))

            card.addView(Sections.row(
                ctx, p,
                title = IdiomaApp.texto("Alertas da comunidade", "Alertas de la comunidad", "Community alerts"),
                subtitle = IdiomaApp.texto("Consultar áreas verificadas ou enviar relato", "Consultar zonas verificadas o enviar reporte", "Browse verified areas or report a hazard"),
                iconGlyph = "mappin",
                iconTint = p.orange,
                chevron = true,
            ) { abrirModalComunidade(sessao.cidadeUfPadrao) })
            card.addView(Sections.separator(ctx, p))
        } else {
            card.addView(Sections.row(
                ctx, p,
                title = IdiomaApp.texto("Modo Offline ativo", "Modo Offline activo", "Offline Mode active"),
                subtitle = IdiomaApp.texto(
                    "Entre ou crie sua conta para backup na nuvem e alertas comunitários",
                    "Inicia sesión o regístrate para respaldo en la nube y alertas",
                    "Sign in or register for cloud backup & community alerts",
                ),
                iconGlyph = "person",
                iconTint = p.orange,
                chevron = true,
            ) {
                SessaoUsuario.encerrarSessao(ctx)
                aoSolicitarLoginOuLogout()
            })
            card.addView(Sections.separator(ctx, p))
        }

        card.addView(Sections.row(
            ctx, p,
            title = IdiomaApp.texto("Encerrar turno e pausar assistente", "Finalizar turno y pausar asistente", "End shift & pause assistant"),
            subtitle = if (MileageTracker.running) {
                IdiomaApp.texto("Turno GPS ativo (${"%.1f".format(MileageTracker.kmSoFar)} km) — toque para finalizar", "Turno GPS activo — toca para finalizar", "GPS shift active — tap to finish")
            } else {
                IdiomaApp.texto("Pausa monitoramento e oculta o card flutuante", "Pausa el monitoreo y oculta la tarjeta flotante", "Pauses monitoring and hides floating card")
            },
            iconGlyph = "bolt",
            iconTint = p.gray,
            chevron = true,
        ) { encerrarTurnoOperacional() })

        if (sessao.estado == EstadoSessao.AUTENTICADO) {
            card.addView(Sections.separator(ctx, p))
            card.addView(Sections.row(
                ctx, p,
                title = IdiomaApp.texto("Sair da conta (Logout)", "Cerrar sesión (Logout)", "Sign out"),
                subtitle = IdiomaApp.texto("Encerra sua sessão neste aparelho", "Cierra tu sesión en este dispositivo", "Ends your session on this device"),
                iconGlyph = "trash",
                iconTint = p.red,
                chevron = true,
            ) { confirmarSaidaDaConta() })
        }

        return card
    }

    private fun encerrarTurnoOperacional() {
        if (MileageTracker.running) {
            ctx.startService(MileageTracker.stopIntent(ctx))
        }
        settings.enabled = false
        GigFlowAccessibilityService.instance?.stopWatching()
        Toast.makeText(
            ctx,
            IdiomaApp.texto(
                "Turno encerrado e assistente pausado. Bom descanso!",
                "Turno finalizado y asistente en pausa. ¡Buen descanso!",
                "Shift ended and assistant paused.",
            ),
            Toast.LENGTH_LONG,
        ).show()
        refresh()
    }

    private fun confirmarSaidaDaConta() {
        val sheet = IosSheet(ctx, p)
        sheet.add(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 20f), dp(ctx, 12f))
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto("Sair da conta", "Cerrar sesión", "Sign out")
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Escolha se deseja manter suas áreas de risco salvas offline neste aparelho ou limpar tudo ao sair.",
                    "Elige si deseas mantener tus zonas de riesgo offline en este equipo o limpiar todo al salir.",
                    "Choose whether to keep local risk zones offline on this device or wipe them on sign out.",
                )
                textSize = Ios.T_FOOTNOTE
                setTextColor(p.label2)
                setPadding(0, dp(ctx, 4f), 0, dp(ctx, 6f))
            })
        })

        val botaoManter = iosButton(ctx, p, IdiomaApp.texto("Sair e manter dados locais", "Salir y mantener datos locales", "Sign out & keep local data"))
        val botaoLimpar = iosButton(ctx, p, IdiomaApp.texto("Sair e limpar dados do aparelho", "Salir y borrar datos del equipo", "Sign out & wipe device data"), p.red)
        sheet.add(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(botaoManter)
            addView(botaoLimpar)
            (botaoLimpar.layoutParams as? LinearLayout.LayoutParams)?.topMargin = dp(ctx, 8f)
        })

        fun executarSaida(limparBanco: Boolean) {
            if (MileageTracker.running) {
                ctx.startService(MileageTracker.stopIntent(ctx))
            }
            GigFlowAccessibilityService.instance?.stopWatching()
            ClienteApiRotaSegura.sair(ctx) {
                if (limparBanco) {
                    bancoLocal.limparDadosUsuario()
                }
                SessaoUsuario.encerrarSessao(ctx, limparOnboarding = limparBanco)
                sheet.dismiss()
                aoSolicitarLoginOuLogout()
            }
        }

        botaoManter.setOnClickListener { executarSaida(limparBanco = false) }
        botaoLimpar.setOnClickListener { executarSaida(limparBanco = true) }
        sheet.show()
    }

    private fun abrirModalComunidade(cidadePadrao: String) {
        val sheet = IosSheet(ctx, p)
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 20f), dp(ctx, 12f))
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto("Base Colaborativa de Risco", "Base Colaborativa de Riesgo", "Community Risk Reports")
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Relate ruas ou bairros perigosos para moderação da Kias Tech ou importe locais verificados.",
                    "Reporta calles o barrios peligrosos o importa zonas verificadas.",
                    "Report dangerous streets/areas or import verified community alerts.",
                )
                textSize = Ios.T_FOOTNOTE
                setTextColor(p.label2)
                setPadding(0, dp(ctx, 4f), 0, dp(ctx, 10f))
            })
        }

        val campoCidade = Sections.field(ctx, p, IdiomaApp.texto("Cidade/UF (ex.: Salvador/BA)", "Ciudad", "City/State"), cidadePadrao, numeric = false).apply {
            background = Ios.rounded(Ios.R_BUTTON, p.fill, ctx)
        }
        val campoLocal = Sections.field(ctx, p, IdiomaApp.texto("Bairro, rua ou comunidade", "Barrio o calle", "Neighborhood or street"), "", numeric = false).apply {
            background = Ios.rounded(Ios.R_BUTTON, p.fill, ctx)
        }
        col.addView(campoCidade)
        col.addView(gap(8f))
        col.addView(campoLocal)
        col.addView(gap(10f))

        val listaContainer = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
        }
        col.addView(listaContainer)
        sheet.add(col)

        val botaoEnviar = iosButton(ctx, p, IdiomaApp.texto("Enviar relato à comunidade", "Enviar reporte a la comunidad", "Submit community report"), p.orange)
        val botaoBuscar = iosButton(ctx, p, IdiomaApp.texto("Carregar alertas verificados", "Cargar alertas verificadas", "Load verified alerts"), p.tint)
        sheet.add(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(botaoEnviar)
            addView(botaoBuscar)
            (botaoBuscar.layoutParams as? LinearLayout.LayoutParams)?.topMargin = dp(ctx, 8f)
        })

        botaoEnviar.setOnClickListener {
            val cidade = campoCidade.text.toString().trim()
            val local = campoLocal.text.toString().trim()
            if (cidade.length < 3 || local.length < 3) {
                Toast.makeText(ctx, IdiomaApp.texto("Informe cidade e local", "Ingresa ciudad y lugar", "Enter city and location"), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            ClienteApiRotaSegura.enviarRelatoComunidade(ctx, cidade, local, NivelRisco.EVITAR_CRITICO) { res ->
                Toast.makeText(ctx, res.mensagem, Toast.LENGTH_SHORT).show()
                if (res.sucesso) campoLocal.setText("")
            }
        }

        fun carregarLista() {
            ClienteApiRotaSegura.listarRelatosComunidade(ctx, campoCidade.text.toString().trim()) { res, relatos ->
                listaContainer.removeAllViews()
                if (!res.sucesso) {
                    Toast.makeText(ctx, res.mensagem, Toast.LENGTH_SHORT).show()
                    return@listarRelatosComunidade
                }
                if (relatos.isEmpty()) {
                    listaContainer.addView(TextView(ctx).apply {
                        text = IdiomaApp.texto("Nenhum alerta verificado encontrado para esta cidade.", "Sin alertas verificadas para esta ciudad.", "No verified alerts for this city.")
                        textSize = Ios.T_FOOTNOTE
                        setTextColor(p.label2)
                        setPadding(0, dp(ctx, 6f), 0, dp(ctx, 6f))
                    })
                    return@listarRelatosComunidade
                }
                relatos.take(8).forEach { relato: RelatoComunidade ->
                    listaContainer.addView(Sections.row(
                        ctx, p,
                        title = "${relato.bairroOuRua} (${relato.cidadeUf})",
                        subtitle = "${relato.totalRelatos} relato(s) · Toque para importar ao escudo",
                        iconGlyph = "plus.circle",
                        iconTint = p.red,
                    ) {
                        val inserida = bancoLocal.importarRelatoComunidade(relato)
                        Toast.makeText(
                            ctx,
                            if (inserida) IdiomaApp.texto("Adicionado ao seu escudo local", "Añadido a tu escudo local", "Added to local shield")
                            else IdiomaApp.texto("Já existe no seu escudo local", "Ya existe en tu escudo local", "Already in local shield"),
                            Toast.LENGTH_SHORT,
                        ).show()
                        refresh()
                    })
                }
            }
        }

        botaoBuscar.setOnClickListener { carregarLista() }
        sheet.show()
    }

    private fun openUrl(url: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(ctx, url, Toast.LENGTH_SHORT).show()
        }
    }

    private fun c_footer(card: LinearLayout, text: String) {
        card.addView(TextView(ctx).apply {
            this.text = text
            textSize = Ios.T_CAPTION
            setTextColor(p.label3)
            setPadding(dp(ctx, 16f), dp(ctx, 6f), dp(ctx, 16f), dp(ctx, 10f))
        })
    }
}
