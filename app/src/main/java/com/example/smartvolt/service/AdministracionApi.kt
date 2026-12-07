package com.example.smartvolt.service

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.PUT
import retrofit2.http.Path

data class TrabajadorConEquipo(
    val id: String,
    val nombre: String,
    val faena: String,
    val color: ColorEquipo?
)

interface AdministracionApi {
    @GET("api/trabajadores")
    suspend fun trabajadores(@Query("rol") rol: String = "OPERARIO"): List<TrabajadorConEquipo>

    @PUT("api/trabajadores/{id}/equipo")
    suspend fun asignar(@Path("id") id: String, @Body equipo: EquipoAsignado)

    @DELETE("api/trabajadores/{id}/equipo")
    suspend fun quitar(@Path("id") id: String)
}
