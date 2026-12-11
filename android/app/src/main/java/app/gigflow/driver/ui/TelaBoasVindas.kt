package app.gigflow.driver.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import app.gigflow.driver.MileageTracker
import app.gigflow.driver.OverlayController
import app.gigflow.driver.ui.Ios.Palette
import app.gigflow.driver.ui.Ios.dp
import br.com.kiastech.rotasegura.nucleo.IdiomaApp
import br.com.kiastech.rotasegura.nucleo.SessaoUsuario

/**
 * Onboarding inicial apresentado na primeira entrada do motorista no app,
 * guiando as 3 etapas essenciais antes de rodar na rua.
 */
object TelaBoasVindas {

    fun exibirSeNecessario(ctx: Context, p: Palette, aoIrParaAssistente: () -> Unit) {
        if (SessaoUsuario.obter(ctx).onboardingConcluido) return

        val sheet = IosSheet(ctx, p)
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 20f), dp(ctx, 12f))
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto("Primeiros passos no Rota Segura", "Primeros pasos en Rota Segura", "Getting started in Rota Segura")
                textSize = Ios.T_TITLE2
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Prepare o assistente em menos de 1 minuto antes de iniciar o turno:",
                    "Prepara el asistente en menos de 1 minuto antes de iniciar tu turno:",
                    "Set up your assistant in under 1 minute before starting your shift:",
                )
                textSize = Ios.T_FOOTNOTE
                setTextColor(p.label2)
                setPadding(0, dp(ctx, 4f), 0, dp(ctx, 12f))
            })
        }

        val acessibilidadeOk = OverlayController.isServiceEnabled(ctx)
        val localizacaoOk = MileageTracker.hasLocationPermission(ctx)

        val cardPassos = Sections.card(ctx, p)
        cardPassos.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        cardPassos.addView(Sections.row(
            ctx, p,
            title = IdiomaApp.texto("1. Serviço de Acessibilidade", "1. Servicio de Accesibilidad", "1. Accessibility Service"),
            subtitle = IdiomaApp.texto("Necessário para ler ofertas da Uber e 99", "Necesario para leer ofertas de Uber y 99", "Required to inspect Uber & 99 offer cards"),
            iconGlyph = if (acessibilidadeOk) "checkmark" else "slider",
            iconTint = if (acessibilidadeOk) p.green else p.orange,
            chevron = !acessibilidadeOk,
        ) {
            ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        cardPassos.addView(Sections.separator(ctx, p))
        cardPassos.addView(Sections.row(
            ctx, p,
            title = IdiomaApp.texto("2. Combustível e Metas do Veículo", "2. Combustible y Metas", "2. Vehicle Fuel & Targets"),
            subtitle = IdiomaApp.texto("Informe preço/L e consumo km/L na aba Assistente", "Configura precio/L y consumo km/L en Asistente", "Set fuel price and km/L in the Assistant tab"),
            iconGlyph = if (localizacaoOk) "car" else "car",
            iconTint = p.tint,
            chevron = true,
        ) {
            SessaoUsuario.marcarOnboardingConcluido(ctx, true)
            sheet.dismiss()
            aoIrParaAssistente()
        })
        cardPassos.addView(Sections.separator(ctx, p))
        cardPassos.addView(Sections.row(
            ctx, p,
            title = IdiomaApp.texto("3. Escudo de Áreas de Risco", "3. Escudo de Zonas de Riesgo", "3. Risk Zone Shield"),
            subtitle = IdiomaApp.texto("Cadastre bairros/ruas a evitar com alerta sonoro", "Registra barrios o calles a evitar con alerta sonora", "Add streets/neighborhoods to trigger critical alerts"),
            iconGlyph = "mappin",
            iconTint = p.red,
            chevron = true,
        ) {
            SessaoUsuario.marcarOnboardingConcluido(ctx, true)
            sheet.dismiss()
            aoIrParaAssistente()
        })

        col.addView(cardPassos)
        sheet.add(col)

        val botaoConcluir = iosButton(ctx, p, IdiomaApp.texto("Entendi, começar agora", "Entendido, empezar ahora", "Got it, start now"))
        sheet.add(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(botaoConcluir)
        })
        botaoConcluir.setOnClickListener {
            SessaoUsuario.marcarOnboardingConcluido(ctx, true)
            sheet.dismiss()
        }
        sheet.onDismiss {
            SessaoUsuario.marcarOnboardingConcluido(ctx, true)
        }
        sheet.show()
    }
}
