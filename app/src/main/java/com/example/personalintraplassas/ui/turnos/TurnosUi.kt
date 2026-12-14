package com.example.personalintraplassas.ui.turnos

import android.content.Context
import androidx.core.content.ContextCompat
import com.example.personalintraplassas.R
import com.example.personalintraplassas.data.remote.TurnoDiaDto
import com.example.personalintraplassas.databinding.ItemTurnoDiaBinding
import java.text.SimpleDateFormat
import java.util.Locale

internal fun bindTurnoDia(
    context: Context,
    binding: ItemTurnoDiaBinding,
    day: TurnoDiaDto,
) {
    val locale = Locale.forLanguageTag("es-CO")
    val date = day.fecha?.let { parseTurnoDate(it) }
    val dayName = day.diaNombre
        ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        .orEmpty()
    binding.tvDayName.text = dayName
    binding.tvDayDate.text = date?.let {
        SimpleDateFormat("d MMM", locale).format(it).removeSuffix(".")
    }.orEmpty()

    val color = if (day.esHoy) R.color.header_background else R.color.footer_divider
    binding.root.strokeColor = ContextCompat.getColor(context, color)
    binding.root.strokeWidth = context.resources.getDimensionPixelSize(
        if (day.esHoy) R.dimen.shift_today_stroke else R.dimen.shift_card_stroke,
    )

    val shift = day.turno
    if (shift == null) {
        binding.tvShiftName.setText(R.string.shift_rest_day)
        binding.tvShiftTime.visibility = android.view.View.GONE
        binding.tvLunchTime.visibility = android.view.View.GONE
        binding.tvShiftGroup.visibility = android.view.View.GONE
        return
    }

    binding.tvShiftName.text = shift.nombreTurno
        ?.takeIf { it.isNotBlank() }
        ?: context.getString(R.string.shift_assigned)
    val start = shift.horaInicio?.take(5).orEmpty()
    val end = shift.horaFin?.take(5).orEmpty()
    binding.tvShiftTime.text = if (start.isNotEmpty() && end.isNotEmpty()) {
        context.getString(R.string.shift_hours, start, end)
    } else {
        context.getString(R.string.shift_hours_unavailable)
    }
    binding.tvShiftTime.visibility = android.view.View.VISIBLE

    val lunchStart = shift.horaAlmInicio?.take(5).orEmpty()
    val lunchEnd = shift.horaAlmFin?.take(5).orEmpty()
    if (lunchStart.isNotEmpty() && lunchEnd.isNotEmpty()) {
        binding.tvLunchTime.text = context.getString(R.string.shift_lunch_hours, lunchStart, lunchEnd)
        binding.tvLunchTime.visibility = android.view.View.VISIBLE
    } else {
        binding.tvLunchTime.visibility = android.view.View.GONE
    }

    val group = shift.grupo?.takeIf { it.isNotBlank() } ?: when (day.origen) {
        "empleado" -> context.getString(R.string.shift_source_employee)
        "area" -> context.getString(R.string.shift_source_area)
        else -> null
    }
    if (group == null) {
        binding.tvShiftGroup.visibility = android.view.View.GONE
    } else {
        binding.tvShiftGroup.text = group
        binding.tvShiftGroup.visibility = android.view.View.VISIBLE
    }
}

internal fun formatTurnoDate(value: String?): String? {
    if (value.isNullOrBlank()) return null
    val date = parseTurnoDate(value) ?: return null
    return SimpleDateFormat("d MMM", Locale.forLanguageTag("es-CO"))
        .format(date)
        .removeSuffix(".")
}

private fun parseTurnoDate(value: String) = try {
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
    }.parse(value)
} catch (_: java.text.ParseException) {
    null
}
