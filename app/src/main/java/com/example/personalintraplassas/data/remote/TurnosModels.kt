package com.example.personalintraplassas.data.remote

import com.google.gson.annotations.SerializedName

data class TurnosSemanaResponse(
    @SerializedName("empleado")
    val empleado: String? = null,
    @SerializedName("area")
    val area: String? = null,
    @SerializedName("semana_inicio")
    val semanaInicio: String? = null,
    @SerializedName("semana_fin")
    val semanaFin: String? = null,
    @SerializedName("dias")
    val dias: List<TurnoDiaDto> = emptyList(),
)

data class TurnoDiaDto(
    @SerializedName("fecha")
    val fecha: String? = null,
    @SerializedName("dia_numero")
    val diaNumero: Int? = null,
    @SerializedName("dia_nombre")
    val diaNombre: String? = null,
    @SerializedName("es_hoy")
    val esHoy: Boolean = false,
    @SerializedName("origen")
    val origen: String? = null,
    @SerializedName("turno")
    val turno: TurnoDto? = null,
)

data class TurnoDto(
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("nombre_turno")
    val nombreTurno: String? = null,
    @SerializedName("grupo")
    val grupo: String? = null,
    @SerializedName("hora_inicio")
    val horaInicio: String? = null,
    @SerializedName("hora_fin")
    val horaFin: String? = null,
    @SerializedName("hora_alm_inicio")
    val horaAlmInicio: String? = null,
    @SerializedName("hora_alm_fin")
    val horaAlmFin: String? = null,
    @SerializedName("fecha_inicio")
    val fechaInicio: String? = null,
    @SerializedName("fecha_fin")
    val fechaFin: String? = null,
    @SerializedName("estado")
    val estado: String? = null,
)

