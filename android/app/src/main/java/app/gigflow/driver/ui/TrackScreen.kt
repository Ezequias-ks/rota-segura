package app.gigflow.driver.ui

import android.app.Activity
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
import org.json.JSONObject
import java.util.*

/**
 * Track — quick-add earnings / expenses / mileage in iOS grouped-form style.
 * Tap a record → action sheet with Edit / Delete. Everything is local.
 */
class TrackScreen(
    ctx: Context,
    private val p: Palette,
    private val db: LocalDb,
    private val settings: SettingsRepository,
) {
    val screen = Screen(ctx, p, IdiomaApp.texto("Registrar", "Registro", "Track"))
    private val ctx: Context = ctx

    private fun money(cents: Int?) = Ios.money(cents, settings.currencySymbol)
    private var kind = 0 // 0 earning, 1 expense, 2 mileage
    private var editing: LocalDb.Row? = null

    fun refresh() {
        screen.column.removeAllViews()
        val c = screen.column

        // Segmented picker
        c.addView(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), dp(ctx, 4f), dp(ctx, 16f), dp(ctx, 8f))
            addView(IosSegmented(ctx, p, listOf(
                IdiomaApp.texto("Ganho", "Ingreso", "Earning"),
                IdiomaApp.texto("Gasto", "Gasto", "Expense"),
                IdiomaApp.texto("Km", "Distancia", "Mileage"),
            ), initial = kind).apply {
                onSelected = { kind = it; editing = null; refresh() }
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        })

        c.addView(Sections.header(ctx, p, if (editing != null) {
            IdiomaApp.texto("Editar registro", "Editar registro", "Edit record")
        } else when (kind) {
            0 -> IdiomaApp.texto("Novo ganho", "Nuevo ingreso", "New earning")
            1 -> IdiomaApp.texto("Novo gasto", "Nuevo gasto", "New expense")
            else -> IdiomaApp.texto("Nova quilometragem", "Nuevo kilometraje", "New mileage")
        }))
        val card = Sections.card(ctx, p)
        buildForm(card)
        c.addView(card)

        // Automatic shift tracking — Gridwise-style: start a shift, drive in
        // any app, GPS accumulates km and saves one mileage record on stop.
        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Controle de turno", "Control de turno", "Shift tracking")))
        val shiftCard = Sections.card(ctx, p)
        val running = MileageTracker.running
        val km = MileageTracker.kmSoFar
        shiftCard.addView(Sections.row(ctx, p,
            title = if (running) {
                IdiomaApp.texto("Turno em andamento", "Turno en curso", "Shift in progress")
            } else {
                IdiomaApp.texto("Quilometragem automática", "Kilometraje automático", "Automatic mileage")
            },
            subtitle = when {
                running -> "${distText(km)} ${IdiomaApp.texto("registrados · continue dirigindo", "registrados · sigue conduciendo", "tracked · keep driving")}"
                MileageTracker.hasLocationPermission(ctx) ->
                    IdiomaApp.texto("O GPS registra a distância enquanto você trabalha", "El GPS registra tu distancia mientras trabajas", "GPS tracks your distance while you work")
                else -> IdiomaApp.texto("Precisa da permissão de localização para medir distância", "Necesita permiso de ubicación para registrar distancia", "Needs location permission to track distance")
            },
        ))
        shiftCard.addView(Sections.separator(ctx, p))
        shiftCard.addView(LinearLayout(ctx).apply {
            setPadding(dp(ctx, 16f), dp(ctx, 8f), dp(ctx, 16f), dp(ctx, 16f))
            val btn = iosButton(ctx, p,
                if (running) {
                    IdiomaApp.texto("Parar e salvar turno", "Detener y guardar turno", "Stop & save shift")
                } else {
                    IdiomaApp.texto("Iniciar turno", "Iniciar turno", "Start shift")
                },
                tint = if (running) p.red else null)
            addView(btn, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            btn.setOnClickListener {
                if (running) {
                    ctx.stopService(MileageTracker.stopIntent(ctx))
                } else if (!MileageTracker.hasLocationPermission(ctx)) {
                    (ctx as Activity).requestPermissions(
                        arrayOf(
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                        MainActivity.REQ_LOCATION,
                    )
                } else {
                    ctx.startForegroundService(MileageTracker.startIntent(ctx))
                }
                // The service flips `running` asynchronously — don't repaint
                // now or the button redraws stale; refresh once it has started.
                shiftCard.postDelayed({ refresh() }, 700)
            }
        })
        c.addView(shiftCard)
        c.addView(TextView(ctx).apply {
            text = IdiomaApp.texto(
                "A distância rastreada é estimada — edite o registro criado se necessário.",
                "La distancia registrada es una estimación — edita el registro si es necesario.",
                "Tracked distance is an estimate — edit the record it creates if needed.",
            )
            textSize = Ios.T_FOOTNOTE; setTextColor(p.label2)
            setPadding(dp(ctx, 20f), dp(ctx, 6f), 0, 0)
        })

        c.addView(Sections.header(ctx, p, IdiomaApp.texto("Recentes", "Recientes", "Recent")))
        val recentCard = Sections.card(ctx, p)
        val rows = db.all(8)
        if (rows.isEmpty()) {
            recentCard.addView(TextView(ctx).apply {
                text = IdiomaApp.texto(
                    "Os registros adicionados aparecem aqui. Toque para editar ou excluir.",
                    "Los registros que añadas aparecen aquí. Toca uno para editar o eliminar.",
                    "Records you add appear here. Tap one to edit or delete.",
                )
                textSize = Ios.T_SUBHEAD; setTextColor(p.label2)
                setPadding(dp(ctx, 16f), dp(ctx, 14f), dp(ctx, 16f), dp(ctx, 14f))
            })
        } else {
            rows.forEachIndexed { i, r ->
                if (i > 0) recentCard.addView(Sections.separator(ctx, p))
                recentCard.addView(recentRow(r))
            }
        }
        c.addView(recentCard)
        screen.animateIn()
    }

    private fun buildForm(card: LinearLayout) {
        val edit = editing
        val pl = edit?.payload
        when (kind) {
            0 -> { // Earning
                val (rAmount, amount) = Sections.formField(ctx, p, IdiomaApp.texto("Valor", "Monto", "Amount"),
                    edit?.let { "%.2f".format(pl!!.optInt("amountCents") / 100.0) } ?: "", hint = "0.00")
                val (rTip, tip) = Sections.formField(ctx, p, IdiomaApp.texto("Gorjeta", "Propina", "Tip"),
                    edit?.let { "%.2f".format(pl!!.optInt("tipCents") / 100.0) } ?: "", hint = "0.00")
                val (rHours, hours) = Sections.formField(ctx, p, IdiomaApp.texto("Horas", "Horas", "Hours"),
                    edit?.let { pl!!.optDouble("hours").takeIf { h -> h > 0 }?.toString() ?: "" } ?: "", hint = IdiomaApp.texto("opcional", "opcional", "optional"))
                card.addView(rAmount); card.addView(Sections.separator(ctx, p))
                card.addView(rTip); card.addView(Sections.separator(ctx, p))
                card.addView(rHours)
                addSaveRow(card, if (edit != null) IdiomaApp.texto("Salvar ganho", "Guardar ingreso", "Save earning") else IdiomaApp.texto("Registrar ganho", "Registrar ingreso", "Log earning"), edit != null) {
                    val amt = amount.text.toString().replace(",", ".").toDoubleOrNull()
                        ?: return@addSaveRow err(IdiomaApp.texto("Informe um valor", "Ingresa un monto", "Enter an amount"))
                    save("earning", JSONObject()
                        .put("amountCents", (amt * 100).toInt())
                        .put("tipCents", ((tip.text.toString().replace(",", ".").toDoubleOrNull() ?: 0.0) * 100).toInt())
                        .put("hours", hours.text.toString().replace(",", ".").toDoubleOrNull() ?: 0.0))
                }
            }
            1 -> { // Expense
                val (rAmount, amount) = Sections.formField(ctx, p, IdiomaApp.texto("Valor", "Monto", "Amount"),
                    edit?.let { "%.2f".format(pl!!.optInt("amountCents") / 100.0) } ?: "", hint = "0.00")
                val (rNote, note) = Sections.formField(ctx, p, IdiomaApp.texto("Observação", "Nota", "Note"),
                    edit?.let { pl!!.optString("description") } ?: "", numeric = false, hint = IdiomaApp.texto("combustível, pedágio…", "gasolina, peaje…", "gas, toll…"))
                card.addView(rAmount); card.addView(Sections.separator(ctx, p))
                card.addView(rNote)
                addSaveRow(card, if (edit != null) IdiomaApp.texto("Salvar gasto", "Guardar gasto", "Save expense") else IdiomaApp.texto("Registrar gasto", "Registrar gasto", "Log expense"), edit != null) {
                    val amt = amount.text.toString().replace(",", ".").toDoubleOrNull()
                        ?: return@addSaveRow err(IdiomaApp.texto("Informe um valor", "Ingresa un monto", "Enter an amount"))
                    save("expense", JSONObject()
                        .put("amountCents", (amt * 100).toInt())
                        .put("category", "OTHER")
                        .put("description", note.text.toString().ifBlank { null }))
                }
            }
            else -> { // Mileage — honours the distance-unit preference
                val (rDist, dist) = Sections.formField(ctx, p,
                    if (isKm()) IdiomaApp.texto("Quilômetros", "Kilómetros", "Kilometres") else IdiomaApp.texto("Milhas", "Millas", "Miles"),
                    edit?.let { "%.1f".format(distDisplay(pl!!.optDouble("distanceKm"))) } ?: "", hint = "0.0")
                val (rFrom, from) = Sections.formField(ctx, p, IdiomaApp.texto("Origem", "Origen", "From"),
                    edit?.let { pl!!.optString("startLocation") } ?: "", numeric = false, hint = IdiomaApp.texto("opcional", "opcional", "optional"))
                card.addView(rDist); card.addView(Sections.separator(ctx, p))
                card.addView(rFrom)
                addSaveRow(card, if (edit != null) IdiomaApp.texto("Salvar km", "Guardar distancia", "Save mileage") else IdiomaApp.texto("Registrar km", "Registrar distancia", "Log mileage"), edit != null) {
                    val v = dist.text.toString().replace(",", ".").toDoubleOrNull()
                        ?: return@addSaveRow err(IdiomaApp.texto("Informe a distância", "Ingresa una distancia", "Enter a distance"))
                    save("mileage", JSONObject()
                        .put("distanceKm", if (isKm()) v else v * 1.60934)
                        .put("purpose", "WORK")
                        .put("startLocation", from.text.toString().ifBlank { null }))
                }
            }
        }
    }

    private fun addSaveRow(card: LinearLayout, label: String, isEdit: Boolean, onSave: () -> Unit) {
        card.addView(Sections.separator(ctx, p))
        card.addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f), dp(ctx, 12f))
            if (isEdit) {
                val cancel = iosButton(ctx, p, IdiomaApp.texto("Cancelar", "Cancelar", "Cancel"), p.fill)
                cancel.setTextColor(p.label)
                addView(cancel, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { rightMargin = dp(ctx, 8f) })
                cancel.setOnClickListener { editing = null; refresh() }
            }
            val btn = iosButton(ctx, p, label)
            addView(btn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            btn.setOnClickListener { onSave() }
        })
    }

    /** Action sheet for a record — iOS-style: details + Edit + destructive Delete. */
    private fun showRecordSheet(r: LocalDb.Row) {
        val sheet = IosSheet(ctx, p)
        val pad = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 20f), dp(ctx, 8f), dp(ctx, 20f), 0)
        }
        pad.addView(TextView(ctx).apply {
            text = when (r.type) {
                "earning" -> IdiomaApp.texto("Ganho", "Ingreso", "Earning") + " · " + money(r.payload.optInt("amountCents"))
                "expense" -> (r.payload.optString("description").ifBlank { IdiomaApp.texto("Gasto", "Gasto", "Expense") }) +
                    " · " + money(r.payload.optInt("amountCents"))
                else -> IdiomaApp.texto("Km", "Distancia", "Mileage") + " · " + distText(r.payload.optDouble("distanceKm"))
            }
            textSize = Ios.T_HEADLINE
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(p.label)
        })
        pad.addView(TextView(ctx).apply {
            text = IdiomaApp.formatarData(r.createdAt, "EEEE, d 'de' MMM 'às' HH:mm", "EEEE, d 'de' MMM 'a las' HH:mm", "EEEE, MMM d 'at' h:mm a")
            textSize = Ios.T_FOOTNOTE
            setTextColor(p.label2)
            setPadding(0, dp(ctx, 2f), 0, dp(ctx, 16f))
        })
        sheet.add(pad)

        val editBtn = iosButton(ctx, p, IdiomaApp.texto("Editar", "Editar", "Edit"))
        val delBtn = iosButton(ctx, p, IdiomaApp.texto("Excluir", "Eliminar", "Delete"), p.red)
        val cancel = iosButton(ctx, p, IdiomaApp.texto("Cancelar", "Cancelar", "Cancel"), p.fill)
        cancel.setTextColor(p.label)
        val btnCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
            listOf(editBtn, delBtn, cancel).forEach { b ->
                addView(b, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = dp(ctx, 8f) })
            }
        }
        sheet.add(btnCol)

        editBtn.setOnClickListener {
            sheet.dismiss()
            editing = r
            kind = when (r.type) { "earning" -> 0; "expense" -> 1; else -> 2 }
            refresh()
        }
        delBtn.setOnClickListener {
            sheet.dismiss()
            db.delete(r.clientId)
            Toast.makeText(ctx, IdiomaApp.texto("Excluído", "Eliminado", "Deleted"), Toast.LENGTH_SHORT).show()
            refresh()
        }
        cancel.setOnClickListener { sheet.dismiss() }
        sheet.show()
        sheet.onDismiss { }
    }

    private fun isKm() = settings.distanceUnit == "KM"
    private fun distDisplay(km: Double) = if (isKm()) km else km * 0.621371
    private fun distText(km: Double) =
        "%.1f %s".format(distDisplay(km), if (isKm()) "km" else "mi")

    private fun err(msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    private fun save(type: String, payload: JSONObject) {
        val edit = editing
        if (edit != null) {
            db.update(edit.clientId, type, payload)
            editing = null
            err(IdiomaApp.texto("Atualizado", "Actualizado", "Updated"))
        } else {
            db.insert(type, payload)
            err(IdiomaApp.texto("Salvo", "Guardado", "Saved"))
        }
        refresh()
    }

    private fun recentRow(r: LocalDb.Row): View {
        val (label, amount, tint) = when (r.type) {
            "earning" -> Triple(IdiomaApp.texto("Ganho", "Ingreso", "Earning"), "+${money(r.payload.optInt("amountCents"))}", p.green)
            "expense" -> Triple(r.payload.optString("description").ifBlank { IdiomaApp.texto("Gasto", "Gasto", "Expense") },
                "-${money(r.payload.optInt("amountCents"))}", p.red)
            else -> Triple(IdiomaApp.texto("Km", "Distancia", "Mileage"), distText(r.payload.optDouble("distanceKm")), p.tint)
        }
        return Sections.row(ctx, p,
            title = label,
            subtitle = IdiomaApp.formatarData(r.createdAt, "d 'de' MMM, HH:mm", "d 'de' MMM, HH:mm", "MMM d, h:mm a"),
            value = amount,
            iconGlyph = when (r.type) { "earning" -> "bolt"; "expense" -> "tag"; else -> "speed" },
            iconTint = tint,
            chevron = true,
        ) { showRecordSheet(r) }
    }
}
