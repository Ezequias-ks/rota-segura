package app.gigflow.driver.ui

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import app.gigflow.driver.*
import app.gigflow.driver.ui.Ios.Palette
import app.gigflow.driver.ui.Ios.dp
import br.com.kiastech.rotasegura.nucleo.IdiomaApp
import br.com.kiastech.rotasegura.nucleo.IdiomaSuportado
import org.json.JSONObject
import java.util.*

/**
 * Plan — recurring weekly work blocks: pick a day, set a start/end time
 * and an optional earnings target. Saves locally.
 */
class PlanScreen(
    ctx: Context,
    private val p: Palette,
    private val db: LocalDb,
    private val settings: SettingsRepository,
) {
    val screen = Screen(ctx, p, IdiomaApp.texto("Agenda", "Horario", "Schedule"))
    private val ctx: Context = ctx

    private fun money(cents: Int?) = Ios.money(cents, settings.currencySymbol)
    private var pickedDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun
    private var dayBtns = mutableListOf<TextView>()

    private val dayNames: List<String>
        get() = when (IdiomaApp.idiomaAtual) {
            IdiomaSuportado.PT_BR -> listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")
            IdiomaSuportado.ES_ES -> listOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")
            IdiomaSuportado.EN_US -> listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        }

    fun refresh() {
        screen.column.removeAllViews()
        val c = screen.column

        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Novo turno", "Nuevo turno", "New shift")))
        c.addView(formCard())
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Esta semana", "Esta semana", "This week")))
        c.addView(listCard())
        c.addView(TextView(ctx).apply {
            text = IdiomaApp.texto(
                "Turnos recorrentes se repetem toda semana. Toque para excluir.",
                "Los bloques recurrentes se repiten cada semana. Toca uno para eliminar.",
                "Recurring blocks repeat every week. Tap one to delete.",
            )
            textSize = Ios.T_FOOTNOTE; setTextColor(p.label3)
            setPadding(dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 16f), dp(ctx, 16f))
        })
        screen.animateIn()
    }

    private fun formCard(): View {
        val card = Sections.card(ctx, p)

        val (rTitle, title) = Sections.formField(
            ctx, p,
            IdiomaApp.texto("Nome", "Nombre", "Label"),
            "", numeric = false,
            hint = IdiomaApp.texto("Pico da noite no centro", "Hora pico nocturna", "Downtown dinner rush"),
        )
        card.addView(rTitle); card.addView(Sections.separator(ctx, p))

        // day-of-week picker — 7 letter circles
        dayBtns.clear()
        card.addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(ctx, 10f), dp(ctx, 12f), dp(ctx, 10f), dp(ctx, 12f))
            dayNames.forEachIndexed { i, d ->
                val tv = TextView(ctx).apply {
                    text = d.take(1)
                    textSize = Ios.T_SUBHEAD
                    gravity = Gravity.CENTER
                    setTypeface(typeface, Typeface.BOLD)
                    setOnClickListener { pickedDay = i; paintDays() }
                }
                addView(tv, LinearLayout.LayoutParams(dp(ctx, 40f), dp(ctx, 40f))
                    .apply { setMargins(dp(ctx, 2f), 0, dp(ctx, 2f), 0) })
                dayBtns.add(tv)
            }
        })
        paintDays()

        card.addView(Sections.separator(ctx, p))
        val (rFrom, from) = Sections.formField(ctx, p, IdiomaApp.texto("Das", "Desde", "From"), "17:00", numeric = false, hint = "17:00")
        val (rTo, to) = Sections.formField(ctx, p, IdiomaApp.texto("Às", "Hasta", "To"), "21:00", numeric = false, hint = "21:00")
        val (rTarget, target) = Sections.formField(ctx, p, IdiomaApp.texto("Meta", "Meta", "Target"), "", hint = "${IdiomaApp.texto("opcional", "opcional", "optional")} ${settings.currencySymbol}")
        card.addView(rFrom); card.addView(Sections.separator(ctx, p))
        card.addView(rTo); card.addView(Sections.separator(ctx, p))
        card.addView(rTarget); card.addView(Sections.separator(ctx, p))

        card.addView(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f))
            val btn = iosButton(ctx, p, IdiomaApp.texto("Adicionar turno", "Añadir turno", "Add shift"))
            addView(btn, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            btn.setOnClickListener {
                val s = parseTime(from.text.toString()) ?: return@setOnClickListener bad(IdiomaApp.texto("Início deve ser HH:MM", "Inicio debe ser HH:MM", "From must be HH:MM"))
                val e = parseTime(to.text.toString()) ?: return@setOnClickListener bad(IdiomaApp.texto("Fim deve ser HH:MM", "Fin debe ser HH:MM", "To must be HH:MM"))
                if (e <= s) return@setOnClickListener bad(IdiomaApp.texto("Fim deve ser após o início", "El fin debe ser posterior al inicio", "End must be after start"))
                add(title.text.toString().ifBlank { null }, s, e,
                    (target.text.toString().replace(",", ".").toDoubleOrNull()?.times(100))?.toInt())
            }
        })
        return card
    }

    private fun paintDays() {
        dayBtns.forEachIndexed { i, tv ->
            val sel = i == pickedDay
            tv.background = if (sel) Ios.rounded(20f, p.tint, ctx) else Ios.rounded(20f, p.fill, ctx)
            tv.setTextColor(if (sel) android.graphics.Color.WHITE else p.label2)
        }
    }

    private fun parseTime(t: String): Int? {
        val m = Regex("""^\s*(\d{1,2})[:.]?(\d{2})?\s*$""").matchEntire(t) ?: return null
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toIntOrNull() ?: 0
        if (h > 23 || min > 59) return null
        return h * 60 + min
    }

    private fun bad(msg: String) { Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show() }

    private fun add(title: String?, startMin: Int, endMin: Int, targetCents: Int?) {
        val payload = JSONObject()
            .put("title", title)
            .put("dayOfWeek", pickedDay)
            .put("startMin", startMin)
            .put("endMin", endMin)
        targetCents?.let { payload.put("targetCents", it) }
        db.insertSchedule(payload)
        Toast.makeText(ctx, IdiomaApp.texto("Adicionado", "Añadido", "Added"), Toast.LENGTH_SHORT).show()
        refresh()
    }

    private fun fmt(min: Int): String = if (IdiomaApp.idiomaAtual == IdiomaSuportado.EN_US) {
        "%d:%02d %s".format(((min / 60 + 11) % 12) + 1, min % 60, if (min / 60 < 12) "AM" else "PM")
    } else {
        "%02d:%02d".format(min / 60, min % 60)
    }

    private fun listCard(): View {
        val card = Sections.card(ctx, p)
        val scheds = db.schedules().sortedBy { (it.payload.optInt("dayOfWeek") + 6) % 7 * 1440 + it.payload.optInt("startMin") }
        if (scheds.isEmpty()) {
            card.addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Nenhum turno planejado — adicione seu primeiro bloco acima.",
                    "Sin turnos planificados — añade tu primer bloque arriba.",
                    "No shifts planned — add your first block above.",
                )
                textSize = Ios.T_SUBHEAD; setTextColor(p.label2)
                setPadding(dp(ctx, 16f), dp(ctx, 14f), dp(ctx, 16f), dp(ctx, 14f))
            })
            return card
        }
        scheds.forEachIndexed { i, s ->
            val pl = s.payload
            if (i > 0) card.addView(Sections.separator(ctx, p))
            card.addView(Sections.row(ctx, p,
                title = pl.optString("title").ifBlank {
                    dayNames.getOrElse(pl.optInt("dayOfWeek")) { "?" } + " · " + IdiomaApp.texto("Turno", "Turno", "Shift")
                },
                subtitle = "${dayNames.getOrElse(pl.optInt("dayOfWeek")) { "?" }} · " +
                    "${fmt(pl.optInt("startMin"))} – ${fmt(pl.optInt("endMin"))}" +
                    (pl.optInt("targetCents").takeIf { it > 0 }
                        ?.let { " · ${IdiomaApp.texto("meta", "meta", "target")} ${money(it)}" } ?: ""),
                iconGlyph = "calendar", iconTint = p.tint,
                chevron = true,
            ) { confirmDelete(s) })
        }
        return card
    }

    private fun confirmDelete(s: LocalDb.Sched) {
        val sheet = IosSheet(ctx, p)
        val pl = s.payload
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 8f), dp(ctx, 20f), 0)
            addView(TextView(ctx).apply {
                text = pl.optString("title").ifBlank { dayNames.getOrElse(pl.optInt("dayOfWeek")) { IdiomaApp.texto("Turno", "Turno", "Shift") } }
                textSize = Ios.T_HEADLINE; setTypeface(typeface, Typeface.BOLD); setTextColor(p.label)
            })
            addView(TextView(ctx).apply {
                text = "${dayNames.getOrElse(pl.optInt("dayOfWeek")) { "" }} · ${fmt(pl.optInt("startMin"))} – ${fmt(pl.optInt("endMin"))}"
                textSize = Ios.T_FOOTNOTE; setTextColor(p.label2)
                setPadding(0, dp(ctx, 2f), 0, dp(ctx, 16f))
            })
        }
        sheet.add(col)
        val del = iosButton(ctx, p, IdiomaApp.texto("Excluir turno", "Eliminar turno", "Delete shift"), p.red)
        val cancel = iosButton(ctx, p, IdiomaApp.texto("Cancelar", "Cancelar", "Cancel"), p.fill)
        cancel.setTextColor(p.label)
        sheet.add(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            addView(del); addView(cancel)
            (cancel.layoutParams as? LinearLayout.LayoutParams)?.topMargin = dp(ctx, 8f)
        })
        del.setOnClickListener {
            sheet.dismiss()
            db.deleteSchedule(s.clientId)
            Toast.makeText(ctx, IdiomaApp.texto("Excluído", "Eliminado", "Deleted"), Toast.LENGTH_SHORT).show()
            refresh()
        }
        cancel.setOnClickListener { sheet.dismiss() }
        sheet.show()
    }
}
