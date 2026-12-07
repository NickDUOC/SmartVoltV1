package com.example.smartvolt

import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.MarcaDTO
import com.example.smartvolt.model.aDTO
import com.example.smartvolt.service.ApiService
import com.example.smartvolt.service.ResultadoEnvio
import com.example.smartvolt.service.SincronizadorMarcas
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SincronizadorMarcasTest {

    // api falsa que puede simular un corte de red en el envio numero "fallaen"
    private class ApiFalsa(private val fallaEn: Int? = null) : ApiService {
        val recibidas = mutableListOf<MarcaDTO>()
        override suspend fun enviarMarca(marca: MarcaDTO) {
            if (fallaEn == recibidas.size + 1) throw IOException("Unable to resolve host")
            recibidas.add(marca)
        }

        override suspend fun equipo(id: String) = com.example.smartvolt.service.EquipoAsignado(null)

        override suspend fun consultarHora(): retrofit2.Response<Unit> {
            if (fallaEn != null) throw IOException("Unable to resolve host")
            return retrofit2.Response.success(Unit)
        }
    }

    private fun marca(id: Int, tipo: String = "ENTRADA") =
        Asistencia(id, "OP-8492", "Smart-Volt Norte", tipo, "2026-11-30 08:0$id:00", -23.65, -70.39, false)

    private val pendientes = listOf(marca(1), marca(2, "SALIDA"), marca(3))

    @Test
    fun conConexion_enviaTodasYLasMarca() = runBlocking {
        val api = ApiFalsa()
        val marcadas = mutableListOf<Int>()
        val r = SincronizadorMarcas(api).enviar(pendientes) { marcadas.add(it) }

        assertEquals(ResultadoEnvio(3, 0, null), r)
        assertEquals(listOf(1, 2, 3), marcadas)
        assertEquals(3, api.recibidas.size)
    }

    @Test
    fun seCortaLaRed_lasQueFaltanQuedanPendientes() = runBlocking {
        val marcadas = mutableListOf<Int>()
        val r = SincronizadorMarcas(ApiFalsa(fallaEn = 2)).enviar(pendientes) { marcadas.add(it) }

        assertEquals(1, r.enviadas)
        assertEquals(2, r.fallidas)
        assertNotNull(r.error)
        assertEquals(listOf(1), marcadas) // solo la que llego se marca como enviada
    }

    @Test
    fun sinConexion_ningunaSeMarca() = runBlocking {
        val marcadas = mutableListOf<Int>()
        val r = SincronizadorMarcas(ApiFalsa(fallaEn = 1)).enviar(pendientes) { marcadas.add(it) }

        assertEquals(0, r.enviadas)
        assertEquals(3, r.fallidas)
        assertTrue(marcadas.isEmpty())
    }

    @Test
    fun actualizarHora_sinConexionNoFalla() = runBlocking {
        assertTrue(SincronizadorMarcas(ApiFalsa()).actualizarHora())
        assertFalse(SincronizadorMarcas(ApiFalsa(fallaEn = 1)).actualizarHora())
    }

    @Test
    fun dto_llevaLosDatosDeLaMarca() {
        val dto = marca(7, "SALIDA").aDTO()
        assertNull(dto.id) // el id lo pone el servidor
        assertEquals(7, dto.idLocal)
        assertEquals("OP-8492", dto.operarioId)
        assertEquals("SALIDA", dto.tipoMarca)
        assertEquals(-23.65, dto.latitud, 0.0)
        assertEquals("TELEFONO", dto.fuenteHora) // se envia de donde salio la hora
    }

    @Test
    fun errorSinMensajeUsaElTipoDeExcepcion() = runBlocking {
        val resultado = SincronizadorMarcas(ApiFalsa()).enviar(listOf(marca(1))) {
            throw IOException()
        }

        assertEquals(ResultadoEnvio(0, 1, "IOException"), resultado)
    }

    @Test
    fun mensajes() {
        assertEquals("No hay marcas pendientes.", SincronizadorMarcas.mensaje(ResultadoEnvio(0, 0, null)))
        assertEquals("1 marca enviada al servidor.", SincronizadorMarcas.mensaje(ResultadoEnvio(1, 0, null)))
        assertEquals("3 marcas enviadas al servidor.", SincronizadorMarcas.mensaje(ResultadoEnvio(3, 0, null)))
        assertTrue(SincronizadorMarcas.mensaje(ResultadoEnvio(1, 2, "x")).contains("2 quedan guardadas"))
        assertTrue(SincronizadorMarcas.mensaje(ResultadoEnvio(0, 3, "x")).startsWith("Sin conexión"))
    }
}
