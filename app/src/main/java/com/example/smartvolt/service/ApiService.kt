package com.example.smartvolt.service

import com.example.smartvolt.model.MarcaDTO
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

enum class ColorEquipo(val etiqueta: String) {
    AMARILLO("Amarillo"), ROJO("Rojo"), AZUL("Azul")
}

data class EquipoAsignado(val color: ColorEquipo?)

interface ApiService {
    @POST("api/marcas")
    suspend fun enviarMarca(@Body marca: MarcaDTO)

    @GET("api/hora")
    suspend fun consultarHora(): Response<Unit>

    @GET("api/trabajadores/{id}/equipo")
    suspend fun equipo(@Path("id") id: String): EquipoAsignado
}
