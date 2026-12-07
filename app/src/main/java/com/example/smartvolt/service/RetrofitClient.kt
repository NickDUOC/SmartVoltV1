package com.example.smartvolt.service

import android.content.Context
import android.content.Context.MODE_PRIVATE
import com.example.smartvolt.R
import com.example.smartvolt.data.RelojConfiable
import com.example.smartvolt.model.CalculoHora
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.UUID

object RetrofitClient {
    private lateinit var baseUrl: String
    lateinit var instalacion: String
        private set

    fun iniciar(context: Context) {
        baseUrl = context.getString(R.string.smartvolt_api_url).trimEnd('/') + "/"
        val preferencias = context.getSharedPreferences("smartvolt_api", MODE_PRIVATE)
        instalacion = preferencias.getString("instalacion", null) ?: UUID.randomUUID().toString().also {
            preferencias.edit().putString("instalacion", it).apply()
        }
    }

    private val clienteHttp = OkHttpClient.Builder()
        .followRedirects(false)
        .addInterceptor { chain ->
            val original = chain.request()
            val respuesta = chain.proceed(original)
            if (respuesta.isSuccessful && original.url().encodedPath() == "/api/hora") {
                CalculoHora.leerFechaHttp(respuesta.header("Date"))?.let(RelojConfiable::registrarHoraServidor)
            }
            respuesta
        }
        .build()

    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(clienteHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val api: ApiService by lazy { retrofit.create(ApiService::class.java) }
    val administracion: AdministracionApi by lazy { retrofit.create(AdministracionApi::class.java) }
}
