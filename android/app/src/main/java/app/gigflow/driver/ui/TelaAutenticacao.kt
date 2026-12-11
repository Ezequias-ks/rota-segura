package app.gigflow.driver.ui

import android.content.Context
import android.graphics.Typeface
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import app.gigflow.driver.ui.Ios.Palette
import app.gigflow.driver.ui.Ios.dp
import br.com.kiastech.rotasegura.nucleo.ClienteApiRotaSegura
import br.com.kiastech.rotasegura.nucleo.IdiomaApp
import br.com.kiastech.rotasegura.nucleo.SessaoUsuario

/**
 * Tela de entrada do usuário: Login, Criar Conta (Laravel Sanctum)
 * ou acesso imediato no Modo Offline-First.
 */
class TelaAutenticacao(
    private val ctx: Context,
    private val p: Palette,
    private val aoEntrarNoApp: (autenticado: Boolean) -> Unit,
) {
    val root: ScrollView = ScrollView(ctx).apply {
        setBackgroundColor(p.groupedBg)
        isVerticalScrollBarEnabled = false
        isFillViewport = true
    }

    private var modoCadastro = false
    private var carregando = false

    private val coluna = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, dp(ctx, 24f), 0, dp(ctx, 32f))
    }

    init {
        root.addView(
            coluna,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        renderizar()
    }

    fun renderizar() {
        coluna.removeAllViews()
        val sessao = SessaoUsuario.obter(ctx)

        val cabecalho = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 16f), dp(ctx, 20f), dp(ctx, 16f))
            addView(TextView(ctx).apply {
                text = "Kias Tech · Rota Segura"
                textSize = Ios.T_CAPTION
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.tint)
            })
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto("Bem-vindo ao Rota Segura", "Bienvenido a Rota Segura", "Welcome to Rota Segura")
                textSize = 28f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
                setPadding(0, dp(ctx, 4f), 0, dp(ctx, 6f))
            })
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Entre na sua conta para sincronizar áreas de risco, metas do veículo e alertas comunitários, ou continue offline.",
                    "Inicia sesión para sincronizar zonas de riesgo, metas del vehículo y alertas, o continúa sin conexión.",
                    "Sign in to sync risk zones, vehicle targets and community alerts, or continue offline.",
                )
                textSize = Ios.T_FOOTNOTE
                setTextColor(p.label2)
            })
        }
        coluna.addView(cabecalho)

        val seletor = LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), dp(ctx, 12f))
            addView(
                IosSegmented(
                    ctx,
                    p,
                    listOf(
                        IdiomaApp.texto("Entrar", "Iniciar sesión", "Sign in"),
                        IdiomaApp.texto("Criar conta", "Crear cuenta", "Create account"),
                    ),
                    initial = if (modoCadastro) 1 else 0,
                ).apply {
                    onSelected = { idx ->
                        modoCadastro = idx == 1
                        renderizar()
                    }
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        coluna.addView(seletor)

        val card = Sections.card(ctx, p)
        val campoNome = campoTexto(IdiomaApp.texto("Nome completo", "Nombre completo", "Full name"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        val campoCidade = campoTexto(IdiomaApp.texto("Cidade/UF (ex.: Salvador/BA)", "Ciudad (ej.: Madrid)", "City/State"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        val campoEmail = campoTexto(IdiomaApp.texto("E-mail", "Correo electrónico", "Email"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val campoSenha = campoTexto(IdiomaApp.texto("Senha (mín. 6 caracteres)", "Contraseña (mín. 6 caracteres)", "Password (min. 6 chars)"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)

        if (modoCadastro) {
            card.addView(campoNome)
            card.addView(Sections.separator(ctx, p))
            card.addView(campoCidade)
            card.addView(Sections.separator(ctx, p))
        }
        card.addView(campoEmail)
        card.addView(Sections.separator(ctx, p))
        card.addView(campoSenha)
        coluna.addView(card)

        val erroView = TextView(ctx).apply {
            textSize = Ios.T_FOOTNOTE
            setTextColor(p.red)
            visibility = View.GONE
            setPadding(dp(ctx, 20f), dp(ctx, 10f), dp(ctx, 20f), 0)
        }
        coluna.addView(erroView)

        val acoes = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16f), dp(ctx, 16f), dp(ctx, 16f), dp(ctx, 8f))
        }

        val botaoPrincipal = iosButton(
            ctx,
            p,
            if (modoCadastro) {
                IdiomaApp.texto("Criar conta e entrar", "Crear cuenta y entrar", "Create account & enter")
            } else {
                IdiomaApp.texto("Entrar no aplicativo", "Entrar en la aplicación", "Sign in")
            },
        )
        acoes.addView(
            botaoPrincipal,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT),
        )

        val botaoOffline = iosButton(
            ctx,
            p,
            IdiomaApp.texto("Continuar sem conta (Modo Offline)", "Continuar sin cuenta (Modo Offline)", "Continue without account (Offline)"),
            p.fill,
        ).apply {
            setTextColor(p.label)
        }
        acoes.addView(
            botaoOffline,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(ctx, 10f)
            },
        )
        coluna.addView(acoes)

        val textoServidor = TextView(ctx).apply {
            text = "${IdiomaApp.texto("Servidor API", "Servidor API", "API Server")}: ${sessao.urlBaseApi}"
            textSize = Ios.T_CAPTION
            setTextColor(p.label3)
            gravity = Gravity.CENTER
            setPadding(dp(ctx, 16f), dp(ctx, 14f), dp(ctx, 16f), dp(ctx, 6f))
            setOnClickListener { editarServidorApi() }
        }
        coluna.addView(textoServidor)

        val avisoLgpd = TextView(ctx).apply {
            text = IdiomaApp.texto(
                "Privacidade (LGPD): a leitura das telas de corrida ocorre 100% no seu aparelho e nunca é enviada ao servidor.",
                "Privacidad: la lectura de pantalla ocurre 100% en tu dispositivo y nunca se envía al servidor.",
                "Privacy: ride screen inspection runs 100% on-device and is never sent to any server.",
            )
            textSize = Ios.T_CAPTION
            setTextColor(p.label3)
            gravity = Gravity.CENTER
            setPadding(dp(ctx, 24f), dp(ctx, 6f), dp(ctx, 24f), 0)
        }
        coluna.addView(avisoLgpd)

        botaoPrincipal.setOnClickListener {
            if (carregando) return@setOnClickListener
            val email = campoEmail.text.toString().trim()
            val senha = campoSenha.text.toString()
            val nome = campoNome.text.toString().trim()
            val cidade = campoCidade.text.toString().trim()

            if (modoCadastro && nome.length < 2) {
                mostrarErro(erroView, IdiomaApp.texto("Informe seu nome.", "Ingresa tu nombre.", "Enter your name."))
                return@setOnClickListener
            }
            if (!email.contains("@") || email.length < 5) {
                mostrarErro(erroView, IdiomaApp.texto("Informe um e-mail válido.", "Ingresa un correo válido.", "Enter a valid email."))
                return@setOnClickListener
            }
            if (senha.length < 6) {
                mostrarErro(erroView, IdiomaApp.texto("A senha deve ter pelo menos 6 caracteres.", "La contraseña debe tener al menos 6 caracteres.", "Password must be at least 6 characters."))
                return@setOnClickListener
            }

            carregando = true
            erroView.visibility = View.GONE
            botaoPrincipal.text = IdiomaApp.texto("Conectando…", "Conectando…", "Connecting…")

            val urlAtual = SessaoUsuario.obter(ctx).urlBaseApi
            val aoFinalizar: (ClienteApiRotaSegura.ResultadoHttp) -> Unit = { res ->
                carregando = false
                if (res.sucesso) {
                    aoEntrarNoApp(true)
                } else {
                    botaoPrincipal.text = if (modoCadastro) {
                        IdiomaApp.texto("Criar conta e entrar", "Crear cuenta y entrar", "Create account & enter")
                    } else {
                        IdiomaApp.texto("Entrar no aplicativo", "Entrar en la aplicación", "Sign in")
                    }
                    mostrarErro(erroView, res.mensagem)
                }
            }

            if (modoCadastro) {
                ClienteApiRotaSegura.cadastrar(ctx, urlAtual, nome, email, senha, cidade, aoFinalizar)
            } else {
                ClienteApiRotaSegura.entrar(ctx, urlAtual, email, senha, aoFinalizar)
            }
        }

        botaoOffline.setOnClickListener {
            SessaoUsuario.entrarModoOffline(ctx)
            aoEntrarNoApp(false)
        }
    }

    private fun mostrarErro(view: TextView, mensagem: String) {
        view.text = mensagem
        view.visibility = View.VISIBLE
    }

    private fun campoTexto(hint: String, tipoEntrada: Int): EditText =
        EditText(ctx).apply {
            this.hint = hint
            setHintTextColor(p.label3)
            setTextColor(p.label)
            textSize = Ios.T_BODY
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setPadding(dp(ctx, 16f), dp(ctx, 13f), dp(ctx, 16f), dp(ctx, 13f))
            inputType = tipoEntrada
            setSingleLine()
        }

    private fun editarServidorApi() {
        val sheet = IosSheet(ctx, p)
        val campoUrl = EditText(ctx).apply {
            hint = "https://api.rotasegura.kiastech.com.br"
            setHintTextColor(p.label3)
            setTextColor(p.label)
            textSize = Ios.T_BODY
            setText(SessaoUsuario.obter(ctx).urlBaseApi)
            setSingleLine()
            setPadding(dp(ctx, 14f), dp(ctx, 12f), dp(ctx, 14f), dp(ctx, 12f))
            background = Ios.rounded(Ios.R_BUTTON, p.fill, ctx)
        }
        sheet.add(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 20f), dp(ctx, 12f))
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto("Servidor da API (Laravel)", "Servidor de API (Laravel)", "API Server (Laravel)")
                textSize = Ios.T_HEADLINE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Use o domínio da Hostinger em produção ou http://10.0.2.2:8000 no emulador local.",
                    "Usa el dominio de Hostinger o http://10.0.2.2:8000 en emulador local.",
                    "Use your Hostinger domain in production or http://10.0.2.2:8000 for local emulator.",
                )
                textSize = Ios.T_FOOTNOTE
                setTextColor(p.label2)
                setPadding(0, dp(ctx, 4f), 0, dp(ctx, 10f))
            })
            addView(campoUrl)
        })
        val salvar = iosButton(ctx, p, IdiomaApp.texto("Salvar servidor", "Guardar servidor", "Save server"))
        sheet.add(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(salvar)
        })
        salvar.setOnClickListener {
            SessaoUsuario.salvarUrlBaseApi(ctx, campoUrl.text.toString())
            Toast.makeText(ctx, IdiomaApp.texto("Servidor atualizado", "Servidor actualizado", "Server updated"), Toast.LENGTH_SHORT).show()
            sheet.dismiss()
            renderizar()
        }
        sheet.show()
    }
}
