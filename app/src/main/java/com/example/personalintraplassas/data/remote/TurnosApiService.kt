package com.example.personalintraplassas.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface TurnosApiService {

    @GET("api/turnos/{identificador}/semana")
    suspend fun getTurnosSemana(
        @Path("identificador") identificador: String,
    ): Response<TurnosSemanaResponse>
}

