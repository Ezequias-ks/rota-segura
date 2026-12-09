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
import br.com.kiastech.rotasegura.nucleo.ConfiguracaoCombustivelVeiculo
import br.com.kiastech.rotasegura.nucleo.NivelRisco
import br.com.kiastech.rotasegura.nucleo.TipoCorrespondencia
import br.com.kiastech.rotasegura.nucleo.ZonaRisco

/** Assist — assistant status, rules, automation switches, diagnostics. */
class AssistScreen(
    ctx: Context,
    private val p: Palette,
    private val settings: SettingsRepository,
    private val db: LocalDb,
) {
    val screen = Screen(ctx, p, "Assistente")
    private val ctx: Context = ctx
    private val bancoLocal = BancoLocal(ctx)

    private fun gap(h: Float) = View(ctx).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(ctx, h))
    }

    fun refresh() {
        screen.column.removeAllViews()
        val c = screen.column

        c.addView(statusCard())
        c.addView(gap(10f))
        c.addView(setupCard())
        c.addView(Sections.header(ctx, p, "Veículo e Combustível"))
        c.addView(cartaoCombustivelVeiculo())
        c.addView(Sections.header(ctx, p, "Áreas de Risco (Escudo)"))
        c.addView(cartaoZonasRisco())
        c.addView(Sections.header(ctx, p, "Automation"))
        c.addView(automationCard())
        c.addView(Sections.header(ctx, p, "Offer rules"))
        c.addView(rulesCard())
        c.addView(Sections.header(ctx, p, "Per-app rules"))
        c.addView(perAppCard())
        c.addView(TextView(ctx).apply {
            text = "Apps without an override use the global rules above."
            textSize = Ios.T_FOOTNOTE; setTextColor(p.label3)
            setPadding(dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 16f), 0)
        })
        c.addView(Sections.header(ctx, p, "Preferences"))
        c.addView(preferencesCard())
        c.addView(Sections.header(ctx, p, "Diagnostics"))
        c.addView(diagnosticsCard())
        c.addView(TextView(ctx).apply {
            text = "What the assistant last saw in each app. If an offer wasn't scored, tap the app to see the texts it read — that tells us what to fix."
            textSize = Ios.T_FOOTNOTE; setTextColor(p.label3)
            setPadding(dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 16f), 0)
        })
        c.addView(Sections.header(ctx, p, "About"))
        c.addView(aboutCard())
        c.addView(Sections.header(ctx, p, "Credits"))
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
                    text = if (on) "Assistant is on" else "Assistant is off"
                    textSize = Ios.T_HEADLINE
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(p.label)
                })
                addView(TextView(ctx).apply {
                    text = if (on) "Scoring offers in your driver apps"
                    else "Enable it to score and auto-act on offers"
                    textSize = Ios.T_FOOTNOTE
                    setTextColor(p.label2)
                })
            })
        })
        // Full-width button below the text — an inline button crowded the
        // subtitle and clipped mid-word on narrower screens.
        if (!on) {
            card.addView(LinearLayout(ctx).apply {
                setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), dp(ctx, 14f))
                val btn = iosButton(ctx, p, "Enable now — takes 10 seconds")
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
        step("Enable the accessibility service",
            "Required — without it the assistant can't see offers at all",
            "slider", serviceOn) {
            ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        step("Allow location access",
            "Needed for automatic shift mileage",
            "mappin", locOn) {
            (ctx as? android.app.Activity)?.requestPermissions(
                arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION),
                MainActivity.REQ_LOCATION,
            )
        }
        step("Allow notifications",
            "Shows the shift-tracking notification while a shift runs",
            "bell", notifOn) {
            (ctx as? android.app.Activity)?.requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 9)
        }
        c_footer(card, "Finish these three, then turn on the automation switches below.")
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
                snap == null -> "Not seen yet" to p.label3
                snap.outcome == "offer" -> "Offer scored · ${ago(snap.at)}" to p.green
                snap.outcome == "miss" -> "Screen missed · ${ago(snap.at)}" to p.orange
                else -> "Screen seen · ${ago(snap.at)}" to p.label2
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
            s < 60 -> "just now"
            s < 3600 -> "${s / 60}m ago"
            s < 86400 -> "${s / 3600}h ago"
            else -> "${s / 86400}d ago"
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
                "This screen had a price on it but wasn't read as an offer — the app's layout probably changed. Tap 'Share this report' and send it over."
            else "Everything the assistant read on the last screen."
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
        // Share the raw node dump — [tap]/view-id markers included — so a
        // parse miss can be reported as text, not just a screenshot.
        col.addView(TextView(ctx).apply {
            text = "Share this report"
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
                ctx.startActivity(Intent.createChooser(send, "Share diagnostics"))
            }
        })
        sheet.add(col).show()
    }

    private fun automationCard(): View {
        val card = Sections.card(ctx, p)
        val (r1, _) = Sections.switchRow(ctx, p, "Monitoring",
            "Score offers as they appear", settings.enabled) {
            settings.enabled = it
            // Our own UI events never reach the service's event filter, so
            // tear the overlay down explicitly instead of waiting for the
            // next driver-app frame.
            if (!it) GigFlowAccessibilityService.instance?.stopWatching()
        }
        val (r2, _) = Sections.switchRow(ctx, p, "Auto-accept good offers",
            "Only when every rule passes", settings.autoAccept) { settings.autoAccept = it }
        val (r3, _) = Sections.switchRow(ctx, p, "Auto-decline bad offers",
            "Only when most rules fail", settings.autoDecline) { settings.autoDecline = it }
        val (r4, _) = Sections.switchRow(ctx, p, "Voice alerts",
            "Speak verdicts aloud as offers appear", settings.voiceAlerts) { settings.voiceAlerts = it }
        val (r5, _) = Sections.switchRow(ctx, p, "Auto-track mileage",
            "Start a GPS shift when a driver app opens", settings.autoTrackShift) {
            settings.autoTrackShift = it
        }
        val (r6, _) = Sections.switchRow(ctx, p, "Auto-log earnings",
            "Record payouts from post-trip summary screens", settings.autoLogEarnings) {
            settings.autoLogEarnings = it
        }
        card.addView(r1); card.addView(Sections.separator(ctx, p))
        card.addView(r2); card.addView(Sections.separator(ctx, p))
        card.addView(r3); card.addView(Sections.separator(ctx, p))
        card.addView(r4); card.addView(Sections.separator(ctx, p))
        card.addView(r5); card.addView(Sections.separator(ctx, p))
        card.addView(r6)

        // Auto-accept countdown — Mystro's 5-second window, cancellable.
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = "Auto-accept countdown",
            subtitle = "Tap the countdown on the overlay to cancel",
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
        val (rRes, _) = Sections.switchRow(ctx, p, "Include reserved offers",
            "Scheduled work can auto-accept too", settings.autoAcceptReservations) {
            settings.autoAcceptReservations = it
        }
        card.addView(rRes)
        // Dry-run the whole pipeline: score → overlay → voice. No logging,
        // no taps — safe to use while parked.
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = "Testar oferta (R$ 26,50)",
            subtitle = if (OverlayController.isServiceEnabled(ctx))
                "Simula leitura com cálculo real de combustível"
            else "Ative o serviço de acessibilidade primeiro",
            iconGlyph = "bolt", iconTint = p.tint,
            chevron = OverlayController.isServiceEnabled(ctx),
        ) {
            val svc = GigFlowAccessibilityService.instance
            if (svc != null) svc.testOffer(simularRisco = false)
            else Toast.makeText(ctx, "Ative o serviço de acessibilidade primeiro", Toast.LENGTH_SHORT).show()
        })
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = "Testar alerta de área de risco",
            subtitle = if (OverlayController.isServiceEnabled(ctx))
                "Dispara alerta vermelho crítico + som e vibração"
            else "Ative o serviço de acessibilidade primeiro",
            iconGlyph = "bolt", iconTint = p.red,
            chevron = OverlayController.isServiceEnabled(ctx),
        ) {
            val svc = GigFlowAccessibilityService.instance
            if (svc != null) svc.testOffer(simularRisco = true)
            else Toast.makeText(ctx, "Ative o serviço de acessibilidade primeiro", Toast.LENGTH_SHORT).show()
        })
        c_footer(card, "Automação é estritamente opt-in e nunca aceita corridas com área de risco crítica.")
        return card
    }

    private fun cartaoCombustivelVeiculo(): View {
        val card = Sections.card(ctx, p)
        val config = bancoLocal.obterConfiguracaoVeiculo()

        val (linhaPreco, campoPreco) = Sections.formField(
            ctx, p,
            "Combustível (R$/L)",
            "%.2f".format(config.precoCombustivelCentavos / 100.0).replace(".", ","),
        )
        val (linhaConsumo, campoConsumo) = Sections.formField(
            ctx, p,
            "Consumo médio (km/L)",
            "%.1f".format(config.consumoKmPorLitro).replace(".", ","),
        )
        val (linhaMinKm, campoMinKm) = Sections.formField(
            ctx, p,
            "Meta líquida (R$/km)",
            "%.2f".format(config.minimoLiquidoPorKmCentavos / 100.0).replace(".", ","),
        )
        val (linhaMinHora, campoMinHora) = Sections.formField(
            ctx, p,
            "Meta líquida (R$/hora)",
            "%.2f".format(config.minimoLiquidoPorHoraCentavos / 100.0).replace(".", ","),
        )

        card.addView(linhaPreco); card.addView(Sections.separator(ctx, p))
        card.addView(linhaConsumo); card.addView(Sections.separator(ctx, p))
        card.addView(linhaMinKm); card.addView(Sections.separator(ctx, p))
        card.addView(linhaMinHora); card.addView(Sections.separator(ctx, p))

        card.addView(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f))
            val botaoSalvar = iosButton(ctx, p, "Salvar parâmetros do veículo")
            addView(botaoSalvar, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            botaoSalvar.setOnClickListener {
                fun lerDecimal(campo: android.widget.EditText): Double? =
                    campo.text.toString().trim().replace(",", ".").toDoubleOrNull()

                val preco = lerDecimal(campoPreco) ?: return@setOnClickListener bad("Preço do combustível")
                val consumo = lerDecimal(campoConsumo)?.takeIf { it >= 1.0 } ?: return@setOnClickListener bad("Consumo km/L")
                val minKm = lerDecimal(campoMinKm) ?: return@setOnClickListener bad("Meta R$/km")
                val minHora = lerDecimal(campoMinHora) ?: return@setOnClickListener bad("Meta R$/h")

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
                Toast.makeText(ctx, "Parâmetros salvos no SQLite local", Toast.LENGTH_SHORT).show()
            }
        })
        c_footer(card, "O custo de combustível (embarque + trajeto) é descontado antes do semáforo.")
        return card
    }

    private fun cartaoZonasRisco(): View {
        val card = Sections.card(ctx, p)
        val zonas = bancoLocal.listarZonasRisco(apenasAtivas = false)

        card.addView(Sections.row(
            ctx, p,
            title = "Adicionar área, rua ou bairro",
            subtitle = "Prioridade máxima sobre o valor da corrida",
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
                if (!zona.ativo) append(" · Desativada")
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
            if (zonas.isEmpty()) "Nenhuma área cadastrada. Toque acima para adicionar ruas ou bairros a evitar."
            else "${zonas.count { it.ativo }} ativa(s) de ${zonas.size} cadastrada(s). Comparação sem acentos em < 10 ms.",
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
                text = "Nova Área de Risco"
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
                setPadding(0, 0, 0, dp(ctx, 10f))
            })
        }

        val campoTermo = Sections.field(ctx, p, "Rua, bairro ou palavra-chave", "", numeric = false).apply {
            background = Ios.rounded(Ios.R_BUTTON, p.fill, ctx)
        }
        val campoCidade = Sections.field(ctx, p, "Cidade/UF (opcional, ex.: Salvador/BA)", "", numeric = false).apply {
            background = Ios.rounded(Ios.R_BUTTON, p.fill, ctx)
        }

        col.addView(campoTermo)
        col.addView(gap(8f))
        col.addView(campoCidade)
        col.addView(gap(10f))

        col.addView(TextView(ctx).apply {
            text = "Tipo de correspondência"
            textSize = Ios.T_FOOTNOTE
            setTextColor(p.label2)
            setPadding(0, 0, 0, dp(ctx, 4f))
        })
        col.addView(IosSegmented(ctx, p, listOf("Palavra-chave", "Bairro", "Rua exata"), initial = 0).apply {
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
            text = "Nível de alerta"
            textSize = Ios.T_FOOTNOTE
            setTextColor(p.label2)
            setPadding(0, 0, 0, dp(ctx, 4f))
        })
        col.addView(IosSegmented(ctx, p, listOf("Crítico (Vermelho)", "Atenção (Amarelo)"), initial = 0).apply {
            onSelected = { idx ->
                nivelSelecionado = if (idx == 1) NivelRisco.ATENCAO else NivelRisco.EVITAR_CRITICO
            }
        })

        sheet.add(col)
        val botaoSalvar = iosButton(ctx, p, "Salvar área de risco", p.red)
        sheet.add(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(botaoSalvar)
        })
        botaoSalvar.setOnClickListener {
            val termo = campoTermo.text.toString().trim()
            if (termo.length < 3) {
                Toast.makeText(ctx, "Informe pelo menos 3 caracteres", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            bancoLocal.inserirZonaRisco(
                termoOuNome = termo,
                tipoCorrespondencia = tipoSelecionado,
                nivelRisco = nivelSelecionado,
                cidadeUf = campoCidade.text.toString().trim(),
            )
            Toast.makeText(ctx, "Área de risco salva", Toast.LENGTH_SHORT).show()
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
                text = "Normalizado: \"${zona.textoNormalizado}\" · ${zona.nivelRisco.rotulo()}"
                textSize = Ios.T_FOOTNOTE
                setTextColor(p.label2)
                setPadding(0, dp(ctx, 4f), 0, dp(ctx, 8f))
            })
        }
        sheet.add(col)

        val botaoAlternar = iosButton(
            ctx, p,
            if (zona.ativo) "Desativar temporariamente" else "Reativar área de risco",
        )
        val botaoExcluir = iosButton(ctx, p, "Excluir área", p.red)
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
            Toast.makeText(ctx, "Área removida", Toast.LENGTH_SHORT).show()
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
            title = "Currency",
            subtitle = curEntry?.name ?: "Custom symbol",
            value = if (curEntry != null) "${curEntry.symbol} · ${curEntry.code}"
                    else settings.currencySymbol,
            iconGlyph = "globe", iconTint = p.tint, chevron = true,
        ) { pickCurrency() }
        val (rMile, mile) = Sections.formField(ctx, p,
            "Min $cur / ${if (isKm) "km" else "mile"}",
            "%.2f".format(if (isKm) settings.minPerMileCents / 1.609344 / 100.0 else settings.minPerMileCents / 100.0))
        val (rHour, hour) = Sections.formField(ctx, p, "Min $cur / hour", "%.2f".format(settings.minPerHourCents / 100.0))
        val (rPayout, payout) = Sections.formField(ctx, p, "Min payout", "%.2f".format(settings.minPayoutCents / 100.0), hint = cur)
        val (rDist, dist) = Sections.formField(ctx, p, "Max distance (${if (isKm) "km" else "mi"})",
            "%.1f".format(if (isKm) settings.maxDistanceKm else settings.maxDistanceKm * 0.621371))
        card.addView(rCur); card.addView(Sections.separator(ctx, p))
        card.addView(rMile); card.addView(Sections.separator(ctx, p))
        card.addView(rHour); card.addView(Sections.separator(ctx, p))
        card.addView(rPayout); card.addView(Sections.separator(ctx, p))
        card.addView(rDist); card.addView(Sections.separator(ctx, p))
        card.addView(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f))
            val btn = iosButton(ctx, p, "Save rules")
            addView(btn, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            btn.setOnClickListener {
                val perDist = (mile.text.toString().toDoubleOrNull() ?: 1.5) * 100
                settings.minPerMileCents = (if (isKm) perDist * 1.609344 else perDist).toInt()
                settings.minPerHourCents = ((hour.text.toString().toDoubleOrNull() ?: 20.0) * 100).toInt()
                settings.minPayoutCents = ((payout.text.toString().toDoubleOrNull() ?: 4.0) * 100).toInt()
                settings.maxDistanceKm = (dist.text.toString().toDoubleOrNull() ?: 25.0).let {
                    if (isKm) it else it / 0.621371
                }
                Toast.makeText(ctx, "Saved", Toast.LENGTH_SHORT).show()
            }
        })
        c_footer(card, "Thresholds are in your currency — Ft drivers set forint amounts (e.g. 600 Ft/km).")
        return card
    }

    private fun aboutCard(): View {
        val card = Sections.card(ctx, p)
        card.addView(Sections.row(ctx, p,
            title = "Aplicativos monitorados",
            value = "${ctx.resources.getStringArray(app.gigflow.driver.R.array.watched_packages).size} apps",
            iconGlyph = "grid", iconTint = p.tint,
            chevron = true,
        ) { showWatchedApps() })
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = "Privacidade (LGPD)",
            subtitle = "Leitura de tela 100% local no dispositivo",
            iconGlyph = "doc", iconTint = p.green,
        ))
        card.addView(Sections.separator(ctx, p))
        card.addView(Sections.row(ctx, p,
            title = "Versão",
            value = try {
                ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
            } catch (_: Exception) { "?" },
            iconGlyph = "doc", iconTint = p.gray,
        ))
        c_footer(card, "Tudo permanece no dispositivo. Rota Segura não possui vínculo com Uber, 99 ou GO.")
        return card
    }

    /** Units, overlay timing, haptics, log management. */
    private fun preferencesCard(): View {
        val card = Sections.card(ctx, p)

        // Distance unit — segmented
        card.addView(prefSegmentedRow("Units", listOf("Miles", "Kilometres"),
            if (settings.distanceUnit == "KM") 1 else 0) {
            settings.distanceUnit = if (it == 1) "KM" else "MI"
        })
        card.addView(Sections.separator(ctx, p))

        // Overlay timeout — segmented
        val secs = listOf(0, 10, 30, 60)
        card.addView(prefSegmentedRow("Overlay shows for",
            listOf("Until gone", "10 s", "30 s", "60 s"),
            secs.indexOf(settings.overlaySeconds).coerceAtLeast(0)) {
            settings.overlaySeconds = secs[it]
        })
        card.addView(Sections.separator(ctx, p))

        // Haptics
        val (rHap, _) = Sections.switchRow(ctx, p, "Haptic feedback",
            "Vibrate on taps and toggles", settings.haptics) { settings.haptics = it }
        card.addView(rHap)
        card.addView(Sections.separator(ctx, p))

        // Clear offer log — destructive
        card.addView(Sections.row(ctx, p,
            title = "Clear offer log",
            subtitle = "Removes the local history of scored offers",
            iconGlyph = "trash", iconTint = p.red,
        ) {
            OfferLog.clear(ctx)
            Toast.makeText(ctx, "Offer log cleared", Toast.LENGTH_SHORT).show()
        })
        return card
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
                value = if (overridden) "Custom" else null,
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
                text = "Overrides the global rules for offers from this app."
                textSize = Ios.T_FOOTNOTE; setTextColor(p.label2)
                setPadding(0, dp(ctx, 2f), 0, dp(ctx, 12f))
            })
        }

        val (rA, swA) = Sections.switchRow(ctx, p, "Auto-accept good offers",
            "Countdown applies", eff.autoAccept) { }
        val (rD, swD) = Sections.switchRow(ctx, p, "Auto-decline bad offers",
            "Immediate", eff.autoDecline) { }
        col.addView(rA); col.addView(Sections.separator(ctx, p)); col.addView(rD)
        col.addView(Sections.separator(ctx, p))

        val (r1, mile) = Sections.formField(ctx, p,
            "Min $cur / ${if (isKm) "km" else "mile"}",
            "%.2f".format(if (isKm) eff.minPerMileCents / 1.609344 / 100.0 else eff.minPerMileCents / 100.0))
        val (r2, hour) = Sections.formField(ctx, p, "Min $cur / hour", "%.2f".format(eff.minPerHourCents / 100.0))
        val (r3, payout) = Sections.formField(ctx, p, "Min payout", "%.2f".format(eff.minPayoutCents / 100.0), hint = cur)
        val (r4, dist) = Sections.formField(ctx, p, "Max distance (${if (isKm) "km" else "mi"})",
            "%.1f".format(if (isKm) eff.maxDistanceKm else eff.maxDistanceKm * 0.621371))
        col.addView(r1); col.addView(Sections.separator(ctx, p))
        col.addView(r2); col.addView(Sections.separator(ctx, p))
        col.addView(r3); col.addView(Sections.separator(ctx, p))
        col.addView(r4)
        sheet.add(col)

        val save = iosButton(ctx, p, "Save overrides")
        val reset = iosButton(ctx, p, "Reset to global rules", p.fill)
        reset.setTextColor(p.label)
        sheet.add(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(save); addView(reset)
            (reset.layoutParams as? LinearLayout.LayoutParams)?.topMargin = dp(ctx, 8f)
        })

        save.setOnClickListener {
            val dpm = mile.text.toString().toDoubleOrNull() ?: return@setOnClickListener bad("Min per-distance")
            val dph = hour.text.toString().toDoubleOrNull() ?: return@setOnClickListener bad("Min per-hour")
            val pay = payout.text.toString().toDoubleOrNull() ?: return@setOnClickListener bad("Min payout")
            val d = dist.text.toString().toDoubleOrNull() ?: return@setOnClickListener bad("Max distance")
            settings.setPlatformOverride(pkg, JSONObject()
                .put("autoAccept", swA.isChecked)
                .put("autoDecline", swD.isChecked)
                .put("minPerMileCents", ((if (isKm) dpm * 1.609344 else dpm) * 100).toInt())
                .put("minPerHourCents", (dph * 100).toInt())
                .put("minPayoutCents", (pay * 100).toInt())
                .put("maxDistanceKm", if (isKm) d else d * 1.609344)
            )
            Toast.makeText(ctx, "$name rules saved", Toast.LENGTH_SHORT).show()
            sheet.dismiss(); refresh()
        }
        reset.setOnClickListener {
            settings.clearPlatformOverride(pkg)
            sheet.dismiss(); refresh()
        }
        sheet.show()
    }

    private fun bad(msg: String) {
        Toast.makeText(ctx, "$msg must be a number", Toast.LENGTH_SHORT).show()
    }

    /** Every currency in the registry, plus a custom-symbol escape hatch. */
    private fun pickCurrency() {
        val sheet = IosSheet(ctx, p)
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 4f), dp(ctx, 20f), dp(ctx, 10f))
            addView(TextView(ctx).apply {
                text = "Currency"
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = "Used for rule thresholds, amounts and voice alerts. The assistant matches this currency's symbol and code on offer cards."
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
            title = "Custom symbol…",
            subtitle = "Type any symbol — offers match on it too",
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
                text = "Custom currency"
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
                setPadding(0, 0, 0, dp(ctx, 10f))
            })
            addView(field)
        })
        val save = iosButton(ctx, p, "Use this symbol")
        sheet.add(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(save)
        })
        save.setOnClickListener {
            val sym = field.text.toString().trim()
            if (sym.isEmpty()) {
                Toast.makeText(ctx, "Enter a symbol", Toast.LENGTH_SHORT).show()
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
            text = "Watched apps"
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
            text = "The assistant only reads these apps. It can't see anything else on your phone."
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
            title = "Licença MIT (Open Source)",
            subtitle = "Derivado da base GigFlow — Copyright (c) 2026 Emre Karaaslan",
            iconGlyph = "doc", iconTint = p.gray,
        ))
        return card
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
