package com.example.smartvolt.service

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class RespuestaClima(@SerializedName("current") val current: ClimaActual?)

data class ClimaActual(
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("wind_speed_10m") val viento: Double?
)

interface ClimaApi {
    @GET("v1/forecast?current=temperature_2m,wind_speed_10m")
    suspend fun actual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double
    ): RespuestaClima
}

object ClienteClima {
    val api: ClimaApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApi::class.java)
    }
}
