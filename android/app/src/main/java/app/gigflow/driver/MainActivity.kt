package app.gigflow.driver

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.FrameLayout
import app.gigflow.driver.ui.*
import br.com.kiastech.rotasegura.nucleo.BancoLocal
import br.com.kiastech.rotasegura.nucleo.ClienteApiRotaSegura
import br.com.kiastech.rotasegura.nucleo.EstadoSessao
import br.com.kiastech.rotasegura.nucleo.IdiomaApp
import br.com.kiastech.rotasegura.nucleo.SessaoUsuario

/**
 * Rota Segura — Activity principal com fluxo completo de entrada (Login / Offline / Boas-vindas),
 * cinco abas operacionais e saída segura (Encerrar Turno / Logout).
 */
class MainActivity : Activity() {

    companion object {
        const val REQ_LOCATION = 7
    }

    private lateinit var settings: SettingsRepository
    private lateinit var db: LocalDb
    private lateinit var p: Ios.Palette
    private lateinit var root: FrameLayout

    private lateinit var dashboard: DashboardScreen
    private lateinit var offers: OffersScreen
    private lateinit var track: TrackScreen
    private lateinit var plan: PlanScreen
    private lateinit var assist: AssistScreen

    private lateinit var content: FrameLayout
    private lateinit var tabBar: TabBar
    private var current = 0
    private var autenticacao: TelaAutenticacao? = null
    private var abaSalva = 0

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(IdiomaApp.aplicarNoContexto(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IdiomaApp.carregar(this)
        settings = SettingsRepository(this)
        db = LocalDb(this)
        p = Ios.palette(this)
        abaSalva = savedInstanceState?.getInt("aba_atual", 0) ?: 0

        root = FrameLayout(this).apply {
            setBackgroundColor(p.groupedBg)
        }
        setContentView(root)

        // Edge-to-edge: mantém barra de status e oculta barra de navegação com deslize transitório.
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { ctl ->
                ctl.hide(WindowInsets.Type.navigationBars())
                ctl.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            root.setOnApplyWindowInsetsListener { _, insets ->
                val sys = insets.getInsets(WindowInsets.Type.systemBars())
                if (::content.isInitialized && ::tabBar.isInitialized) {
                    content.setPadding(0, sys.top, 0, 0)
                    tabBar.setPadding(0, 0, 0, sys.bottom)
                }
                autenticacao?.root?.setPadding(0, sys.top, 0, sys.bottom)
                insets
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        }

        if (SessaoUsuario.podeEntrarNoApp(this)) {
            exibirAreaPrincipal(abaSalva)
        } else {
            exibirTelaAutenticacao()
        }
    }

    private fun exibirTelaAutenticacao() {
        root.removeAllViews()
        val tela = TelaAutenticacao(this, p) { autenticado ->
            autenticacao = null
            exibirAreaPrincipal(0)
            if (autenticado) {
                sincronizarSilenciosamente()
            }
        }
        autenticacao = tela
        root.addView(
            tela.root,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        root.requestApplyInsets()
    }

    private fun exibirAreaPrincipal(abaInicial: Int) {
        root.removeAllViews()
        dashboard = DashboardScreen(this, p, db, settings)
        offers = OffersScreen(this, p, settings)
        track = TrackScreen(this, p, db, settings)
        plan = PlanScreen(this, p, db, settings)
        assist = AssistScreen(
            ctx = this,
            p = p,
            settings = settings,
            db = db,
            aoSolicitarLoginOuLogout = { exibirTelaAutenticacao() },
        )

        content = FrameLayout(this)
        tabBar = TabBar(this, p)
        tabBar.setTabs(listOf(
            TabBar.Tab("house", IdiomaApp.texto("Início", "Inicio", "Home")),
            TabBar.Tab("tag", IdiomaApp.texto("Ofertas", "Ofertas", "Offers")),
            TabBar.Tab("plus.circle", IdiomaApp.texto("Registrar", "Registro", "Track")),
            TabBar.Tab("calendar", IdiomaApp.texto("Agenda", "Horario", "Plan")),
            TabBar.Tab("slider", IdiomaApp.texto("Assistente", "Asistente", "Assist")),
        ))
        tabBar.onSelect = { show(it) }

        root.addView(
            content,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        root.addView(
            tabBar,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        root.requestApplyInsets()
        tabBar.select(abaInicial.coerceIn(0, 4))

        if (SessaoUsuario.obter(this).estado == EstadoSessao.AUTENTICADO) {
            sincronizarSilenciosamente()
        }
        TelaBoasVindas.exibirSeNecessario(this, p) {
            if (::tabBar.isInitialized) tabBar.select(4)
        }
    }

    private fun sincronizarSilenciosamente() {
        val bancoLocal = BancoLocal(this)
        ClienteApiRotaSegura.sincronizar(this, bancoLocal) { res ->
            if (res.sucesso && ::tabBar.isInitialized) {
                refresh(current)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("aba_atual", current)
    }

    private fun show(i: Int) {
        current = i
        val target = when (i) {
            0 -> dashboard.screen
            1 -> offers.screen
            2 -> track.screen
            3 -> plan.screen
            else -> assist.screen
        }
        if (target.parent == content) return
        content.removeAllViews()
        target.alpha = 0f
        content.addView(target, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        target.animate().alpha(1f).setDuration(Ios.ANIM_FAST).start()
        refresh(i)
    }

    private fun refresh(i: Int): Unit {
        Ios.hapticsEnabled = settings.haptics
        return when (i) {
            0 -> dashboard.refresh()
            1 -> offers.refresh()
            2 -> track.refresh()
            3 -> plan.refresh()
            else -> assist.refresh()
        }
    }

    override fun onResume() {
        super.onResume()
        if (SessaoUsuario.podeEntrarNoApp(this) && ::tabBar.isInitialized) {
            refresh(current)
        }
    }

    /** Location permission result — granted means the user tapped Start shift. */
    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_LOCATION) {
            if (MileageTracker.hasLocationPermission(this)) {
                startForegroundService(MileageTracker.startIntent(this))
            }
            if (::track.isInitialized) track.refresh()
        }
    }
}
