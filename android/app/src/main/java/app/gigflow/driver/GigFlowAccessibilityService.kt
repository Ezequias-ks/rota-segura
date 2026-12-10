package app.gigflow.driver

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityEvent
import br.com.kiastech.rotasegura.nucleo.AnalisadorOferta
import br.com.kiastech.rotasegura.nucleo.BancoLocal
import br.com.kiastech.rotasegura.nucleo.ControladorSobreposicao
import br.com.kiastech.rotasegura.nucleo.IdiomaApp
import br.com.kiastech.rotasegura.nucleo.MotorRegras
import br.com.kiastech.rotasegura.nucleo.NivelRisco
import br.com.kiastech.rotasegura.nucleo.OfertaAvaliadaRota
import br.com.kiastech.rotasegura.nucleo.OfertaBrasilDetectada
import br.com.kiastech.rotasegura.nucleo.TipoCorrespondencia
import br.com.kiastech.rotasegura.nucleo.VereditoRota
import br.com.kiastech.rotasegura.nucleo.ZonaRisco
import org.json.JSONObject

/**
 * Watches the configured driver apps' windows, extracts offer cards, scores
 * them against the user's rules, shows the floating verdict, and optionally
 * taps accept/decline when automation toggles are on.
 *
 * Everything runs on-device — no screen content or offer data leaves the phone.
 */
class GigFlowAccessibilityService : AccessibilityService() {

    private lateinit var settings: SettingsRepository
    private lateinit var overlay: ControladorSobreposicao
    private lateinit var bancoLocal: BancoLocal

    private var lastFingerprint = ""
    private var lastSeenAt = 0L
    private var lastScanAt = 0L
    private var activeOffer: OfertaAvaliadaRota? = null

    private val handler = Handler(Looper.getMainLooper())
    private var hideRunnable: Runnable? = null
    private var hideToken = ""
    private var tts: TextToSpeech? = null
    private var localDb: LocalDb? = null
    private var countdownTicker: Runnable? = null

    // Auto-shift tracking state
    private var lastDriverAppAt = 0L
    private var idleStopCheck: Runnable? = null
    private val loggedCompletions = mutableSetOf<String>()

    companion object {
        /** Auto-stop shift tracking after this long with no driver-app events. */
        private const val IDLE_STOP_MS = 30 * 60_000L

        /** Frames can flicker mid-animation; give an offer this long to
         *  reappear before hiding the overlay. */
        private const val MISS_GRACE_MS = 2_000L

        /** Live instance while the service is enabled — null otherwise. */
        @Volatile var instance: GigFlowAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val idioma = IdiomaApp.carregar(this)
        settings = SettingsRepository(this)
        overlay = ControladorSobreposicao(this)
        bancoLocal = BancoLocal(this)
        localDb = LocalDb(this)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = IdiomaApp.carregar(this).locale
            }
        }
        tts?.language = idioma.locale
        instance = this
    }

    /**
     * Oferta sintética de teste no padrão brasileiro para validar cálculo líquido
     * com combustível, card flutuante e alerta de zona de risco sem esperar chamada real.
     */
    fun testOffer(simularRisco: Boolean = false) {
        handler.post {
            val dead = NodeRef(android.graphics.Rect(8, 1150, 14, 1190), "teste")
            val zonasAtivas = bancoLocal.listarZonasRisco(apenasAtivas = true).toMutableList()
            val enderecoTeste = if (simularRisco) {
                val primeiraZona = zonasAtivas.firstOrNull()
                if (primeiraZona != null) {
                    "Embarque: ${primeiraZona.termoOuNome}"
                } else {
                    zonasAtivas.add(
                        ZonaRisco(
                            id = -1L,
                            uuidZonaLocal = "teste-risco",
                            termoOuNome = "Área de Risco Simulada",
                            textoNormalizado = "area de risco simulada",
                            tipoCorrespondencia = TipoCorrespondencia.PALAVRA_CHAVE,
                            nivelRisco = NivelRisco.EVITAR_CRITICO,
                            cidadeUf = "",
                            ativo = true,
                            atualizadoEm = System.currentTimeMillis(),
                            sincronizado = false,
                        ),
                    )
                    "Embarque: Área de Risco Simulada"
                }
            } else {
                "Av. Paralela, 1400 - Centro"
            }

            val o = OfertaBrasilDetectada(
                pacoteApp = "br.com.kiastech.rotasegura.teste",
                valorBrutoCentavos = 2650,
                gorjetaCentavos = null,
                distanciaEmbarqueKm = 2.1,
                distanciaTrajetoKm = 8.4,
                distanciaTotalKm = 10.5,
                duracaoMinutos = 22.0,
                textosBrutos = listOf("R$ 26,50", "2,1 km até você", "8,4 km", "22 min", enderecoTeste),
                enderecosDetectados = listOf(enderecoTeste),
                simboloMoeda = settings.currencySymbol,
                expiraEmSegundos = 12,
                noAceitar = dead,
                noRecusar = dead,
            )
            val parametros = settings.parametrosRota(bancoLocal, o.pacoteApp)
            val avaliada = MotorRegras.avaliar(o, parametros, zonasAtivas)
            activeOffer = avaliada
            val delay = if (settings.autoAccept && !avaliada.temRiscoCritico && avaliada.veredito == VereditoRota.VERDE)
                settings.autoAcceptDelaySec else 0
            overlay.exibir(avaliada, delay) { acao ->
                cancelAutoAccept()
                if (acao == ControladorSobreposicao.AcaoOverlay.EXPIRADA) offerGone()
                overlay.ocultar()
            }
            if (delay > 0) scheduleAutoAccept(avaliada, dead, delay)
            if (settings.voiceAlerts) {
                tts?.language = IdiomaApp.carregar(this).locale
                val fala = if (avaliada.temRiscoCritico) {
                    IdiomaApp.texto(
                        "Alerta crítico, área de risco detectada",
                        "Alerta crítica, zona de riesgo detectada",
                        "Critical alert, risk zone detected",
                    )
                } else {
                    val prefixo = IdiomaApp.texto("Oferta de teste", "Oferta de prueba", "Test offer")
                    "$prefixo, ${spokenAmount(o.valorBrutoCentavos, o.simboloMoeda)}"
                }
                tts?.speak(fala, TextToSpeech.QUEUE_FLUSH, null, "test")
            }
        }
    }

    /**
     * UI-initiated teardown. Our own package's events never reach
     * onAccessibilityEvent (manifest filter), so turning monitoring off
     * inside the app wouldn't clear the overlay/pending taps — the
     * Monitoring toggle calls this directly.
     */
    fun stopWatching() = handler.post { offerGone() }

    /**
     * Offer cards often live in a popup/dialog window that isn't the
     * "active" window, and rootInActiveWindow is a known-null API. Fall
     * back to scanning all interactive windows for the driver app.
     */
    private fun appWindowRoot(pkg: String): android.view.accessibility.AccessibilityNodeInfo? {
        rootInActiveWindow?.let {
            if (it.packageName?.toString() == pkg) return it
            it.recycle() // non-matching roots are ours to free
        }
        try {
            for (w in windows) {
                val r = w.root ?: continue
                if (r.packageName?.toString() == pkg) return r
                r.recycle()
            }
        } catch (_: Exception) { }
        return null
    }

    /** Hide the overlay only after the offer's been missing for a bit —
     *  single-frame parse misses are normal (animations, partial draws)
     *  and shouldn't flicker the verdict off. */
    private fun maybeOfferGone(now: Long) {
        if (activeOffer == null) return
        if (now - lastSeenAt < MISS_GRACE_MS) return
        offerGone()
    }

    /** Last-known fix — good enough for tagging where an offer appeared. */
    private fun lastLocation(): Pair<Double, Double>? {
        if (!MileageTracker.hasLocationPermission(this)) return null
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return try {
            (lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER))
                ?.let { it.latitude to it.longitude }
        } catch (_: SecurityException) { null }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        android.util.Log.d("GigFlowSvc", "event pkg=${event.packageName} type=${event.eventType}")
        val pkg = event.packageName?.toString() ?: return
        val now = System.currentTimeMillis()

        // Events only arrive from watched driver apps (manifest filters), so
        // any event means the driver is inside a work app — feed the
        // auto-shift tracker before anything else.
        onDriverAppSeen(now)

        IdiomaApp.carregar(this)
        val prefs = settings.rulesFor(pkg) // per-app overrides over globals
        val regraApp = bancoLocal.obterRegraAplicativo(pkg)
        if (!prefs.enabled || regraApp?.habilitado == false) { offerGone(); return }
        if (now - lastScanAt < 350) return // throttle contentChanged storms
        lastScanAt = now

        val curSymbol = settings.currencySymbol
        val extraRe = OfferParser.extraMoney(settings.currencyCode, curSymbol)

        val root = appWindowRoot(pkg) ?: run {
            Diagnostics.record(this, pkg, "idle", listOf("(window not readable)"))
            maybeOfferGone(now)
            return
        }

        val nodes = OfferParser.flatten(root)
        val oferta = AnalisadorOferta.analisar(pkg, nodes, extraRe, curSymbol)
        if (oferta == null) {
            val hasMoney = nodes.any {
                AnalisadorOferta.extrairDinheiro(it.text, extraRe, curSymbol) != null
            }
            Diagnostics.record(this, pkg, if (hasMoney) "miss" else "idle",
                nodes.map { it.diag() })
            maybeLogCompletion(pkg, nodes, now, extraRe, curSymbol)
            maybeOfferGone(now)
            return
        }
        Diagnostics.record(this, pkg, "offer", nodes.map { it.diag() })

        // Same card still on screen — don't rescore/re-overlay every frame.
        if (oferta.impressaoDigital == lastFingerprint && now - lastSeenAt < 60_000) {
            lastSeenAt = now
            return
        }
        lastFingerprint = oferta.impressaoDigital
        lastSeenAt = now

        val parametros = settings.parametrosRota(bancoLocal, pkg)
        val zonasAtivas = bancoLocal.listarZonasRisco(apenasAtivas = true)
        val avaliada = MotorRegras.avaliar(
            oferta = oferta,
            parametros = parametros,
            zonasAtivas = zonasAtivas,
            minimoKmPersonalizadoCentavos = regraApp?.minimoKmPersonalizadoCentavos,
        )
        activeOffer = avaliada

        val loc = lastLocation()

        OfferLog.add(this, OfferLog.Entry(
            at = oferta.vistoEm,
            pkg = pkg,
            payoutCents = oferta.valorBrutoCentavos,
            distanceKm = oferta.distanciaTotalKm,
            durationMin = oferta.duracaoMinutos,
            perMileCents = avaliada.liquidoPorKmCentavos?.let { (it * 1.609344).toInt() },
            perHourCents = avaliada.liquidoPorHoraCentavos,
            verdict = avaliada.veredito.paraNomeLegado(),
            action = "shown",
            lat = loc?.first,
            lng = loc?.second,
            reservation = oferta.ehReserva,
            currency = oferta.simboloMoeda,
        ))

        if (settings.voiceAlerts) {
            tts?.language = IdiomaApp.idiomaAtual.locale
            val fala = if (avaliada.temRiscoCritico) {
                val zona = avaliada.riscosDetectados.first().zona.termoOuNome
                IdiomaApp.texto(
                    "Alerta de risco, $zona",
                    "Alerta de riesgo, $zona",
                    "Risk alert, $zona",
                )
            } else {
                val rotulo = when (avaliada.veredito) {
                    VereditoRota.VERDE -> IdiomaApp.texto("Corrida lucrativa", "Viaje rentable", "Good offer")
                    VereditoRota.AMARELO -> IdiomaApp.texto("Margem limite", "Margen límite", "Borderline offer")
                    VereditoRota.VERMELHO -> IdiomaApp.texto("Recusar corrida", "Rechazar viaje", "Skip it")
                }
                "$rotulo, ${spokenAmount(oferta.valorBrutoCentavos, oferta.simboloMoeda)}"
            }
            tts?.speak(fala, TextToSpeech.QUEUE_FLUSH, null, "offer")
        }

        val autoAcceptDelay =
            if (prefs.autoAccept && !avaliada.temRiscoCritico && avaliada.veredito == VereditoRota.VERDE &&
                oferta.noAceitar != null && (settings.autoAcceptReservations || !oferta.ehReserva))
                settings.autoAcceptDelaySec else 0

        overlay.exibir(avaliada, autoAcceptDelay) { action ->
            cancelAutoAccept()
            when (action) {
                ControladorSobreposicao.AcaoOverlay.ACEITAR -> oferta.noAceitar?.let {
                    acceptGesture(it, oferta.pacoteApp)
                    recordAction(avaliada, "manual_accept")
                }
                ControladorSobreposicao.AcaoOverlay.RECUSAR -> oferta.noRecusar?.let {
                    GesturePerformer.tap(this, it.bounds)
                    recordAction(avaliada, "manual_decline")
                }
                ControladorSobreposicao.AcaoOverlay.EXPIRADA -> offerGone()
                ControladorSobreposicao.AcaoOverlay.CANCELAR_AUTO -> Unit
            }
            overlay.ocultar()
        }

        val secs = prefs.overlaySeconds
        if (secs > 0) {
            val token = oferta.impressaoDigital
            hideToken = token
            hideRunnable?.let { handler.removeCallbacks(it) }
            val r = Runnable { if (hideToken == token) overlay.ocultar() }
            hideRunnable = r
            handler.postDelayed(r, secs * 1000L)
        }

        if (autoAcceptDelay > 0) {
            scheduleAutoAccept(avaliada, oferta.noAceitar!!, autoAcceptDelay)
        } else if (prefs.autoDecline && avaliada.veredito == VereditoRota.VERMELHO) {
            oferta.noRecusar?.let { node ->
                GesturePerformer.tap(this, node.bounds) { ok ->
                    if (ok) recordAction(avaliada, "auto_decline")
                }
            }
        }
    }

    /**
     * The accept affordance differs per app: most are a tap on the labelled
     * control, but Amazon Flex uses a "swipe to accept" slider where a tap
     * does nothing. Uber/Lyft need no special gesture — the parser resolves
     * the tappable request card itself for those (tap-anywhere accept).
     */
    private fun acceptGesture(node: NodeRef, pkg: String, done: (Boolean) -> Unit = {}) {
        if (pkg == "com.amazon.rabbit" || node.label.contains("swipe", ignoreCase = true)) {
            GesturePerformer.swipeRight(this, node.bounds, done)
        } else {
            GesturePerformer.tap(this, node.bounds, done)
        }
    }

    /** Tick the overlay countdown down, then tap accept at 0. */
    private fun scheduleAutoAccept(avaliada: OfertaAvaliadaRota, node: NodeRef, delaySec: Int) {
        cancelAutoAccept()
        var left = delaySec
        val ticker = object : Runnable {
            override fun run() {
                left--
                if (left <= 0) {
                    acceptGesture(node, avaliada.oferta.pacoteApp) { ok ->
                        if (ok) recordAction(avaliada, "auto_accept")
                    }
                    overlay.ocultar()
                } else {
                    overlay.atualizarContagemAceite(left)
                    handler.postDelayed(this, 1000)
                }
            }
        }
        countdownTicker = ticker
        handler.postDelayed(ticker, 1000)
    }

    /**
     * Auto shift tracking (opt-in): opening any watched driver app starts GPS
     * mileage; 30 minutes without a watched app stops it. The overlay
     * permission we already hold exempts us from background-FGS limits, but
     * guard anyway — worst case is the user taps "Start shift" themselves.
     */
    private fun onDriverAppSeen(now: Long) {
        lastDriverAppAt = now
        if (!settings.autoTrackShift) return
        if (!MileageTracker.hasLocationPermission(this)) return
        if (!MileageTracker.running) {
            try {
                startForegroundService(MileageTracker.startIntent(this))
            } catch (_: Exception) { /* background-start blocked — manual start still works */ }
        }
        // Arm the idle-stop check; every driver-app event pushes it out.
        idleStopCheck?.let { handler.removeCallbacks(it) }
        val check = Runnable {
            if (System.currentTimeMillis() - lastDriverAppAt >= IDLE_STOP_MS &&
                MileageTracker.running
            ) {
                stopService(MileageTracker.stopIntent(this))
            }
        }
        idleStopCheck = check
        handler.postDelayed(check, IDLE_STOP_MS)
    }

    /**
     * Post-trip earnings capture — reads the completed-delivery / earnings
     * summary screen and records the payout as a local earning.
     */
    private fun maybeLogCompletion(
        pkg: String,
        nodes: List<OfferParser.FlatNode>,
        now: Long,
        extra: Regex? = null,
        extraSymbol: String = "$",
    ) {
        if (!settings.autoLogEarnings) return
        val comp = CompletionParser.parse(pkg, nodes, extra, extraSymbol) ?: return
        if (!loggedCompletions.add(comp.fingerprint)) return // already logged this screen
        if (loggedCompletions.size > 200) loggedCompletions.clear()

        val payload = JSONObject()
            .put("amountCents", comp.payoutCents)
            .put("category", "TRIP")
            .put("platformKey", platformKeyFor(pkg))
            .put("notes", "Auto-captured")
            .put("earnedAt", now)
        comp.tipCents?.let { payload.put("tipCents", it) }

        localDb?.insert("earning", payload)
        if (settings.voiceAlerts) {
            tts?.speak(
                "Logged ${spokenAmount(comp.payoutCents, comp.currencySymbol)}",
                TextToSpeech.QUEUE_ADD, null, "earn",
            )
        }
    }

    /** "12.50 dollars" / "1850 forints" — names and zero-decimal handling
     *  come from the currency registry. */
    private fun spokenAmount(cents: Int, symbol: String): String =
        Currencies.spokenAmount(cents, symbol)

    private fun cancelAutoAccept() {
        countdownTicker?.let { handler.removeCallbacks(it) }
        countdownTicker = null
    }

    private fun recordAction(s: OfertaAvaliadaRota, action: String) {
        val o = s.oferta
        if (o.pacoteApp.startsWith("br.com.kiastech.rotasegura.teste")) return
        OfferLog.add(this, OfferLog.Entry(
            at = o.vistoEm, pkg = o.pacoteApp, payoutCents = o.valorBrutoCentavos,
            distanceKm = o.distanciaTotalKm, durationMin = o.duracaoMinutos,
            perMileCents = s.liquidoPorKmCentavos?.let { (it * 1.609344).toInt() },
            perHourCents = s.liquidoPorHoraCentavos,
            verdict = s.veredito.paraNomeLegado(), action = action,
            lat = null, lng = null,
            reservation = o.ehReserva,
            currency = o.simboloMoeda,
        ))
    }

    /** "· [tap] (btn_accept) Aceitar" — clickability and the view id. */
    private fun OfferParser.FlatNode.diag() = buildString {
        if (clickable) append("[tap] ")
        viewId?.substringAfterLast('/')?.let { append("($it) ") }
        append(text)
    }

    /** Watched-package → platform key used to tag captured earnings. */
    private fun platformKeyFor(pkg: String): String = when {
        "uber" in pkg -> "uber"
        "taxis99" in pkg || "app99" in pkg -> "99"
        "lyft" in pkg -> "lyft"
        "doordash" in pkg -> "doordash"
        "instacart" in pkg -> "instacart"
        "amazon" in pkg || "rabbit" in pkg -> "amazon-flex"
        "spark" in pkg || "walmart" in pkg -> "spark"
        "wolt" in pkg -> "wolt"
        "foodora" in pkg || "logistics.rider" in pkg -> "foodora"
        else -> "other"
    }

    private fun offerGone() {
        hideRunnable?.let { handler.removeCallbacks(it) }
        hideToken = ""
        cancelAutoAccept() // never tap bounds for a card that's no longer up
        activeOffer = null
        lastFingerprint = ""
        overlay.ocultar()
    }

    override fun onInterrupt() {
        offerGone()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        // Service toggled off in Settings — tear everything down now, don't
        // wait for onDestroy or a stale `instance` would still answer the UI.
        offerGone()
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        cancelAutoAccept()
        hideRunnable?.let { handler.removeCallbacks(it) }
        idleStopCheck?.let { handler.removeCallbacks(it) }
        overlay.ocultar()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }
}
