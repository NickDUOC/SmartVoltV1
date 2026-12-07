package com.example.smartvolt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartvolt.data.AuthRepositorio
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.AsistenciaDAO
import com.example.smartvolt.model.EstadoPresencia
import com.example.smartvolt.model.FuenteHora
import com.example.smartvolt.model.MarcaDTO
import com.example.smartvolt.model.Rol
import com.example.smartvolt.model.SelloHora
import com.example.smartvolt.model.SolicitudDAO
import com.example.smartvolt.model.SolicitudHoraExtra
import com.example.smartvolt.model.Usuario
import com.example.smartvolt.service.AdministracionApi
import com.example.smartvolt.service.ApiService
import com.example.smartvolt.service.ColorEquipo
import com.example.smartvolt.service.EquipoAsignado
import com.example.smartvolt.service.SincronizadorMarcas
import com.example.smartvolt.service.TrabajadorConEquipo
import com.example.smartvolt.viewmodel.AdministracionViewModel
import com.example.smartvolt.viewmodel.EquipoViewModel
import com.example.smartvolt.viewmodel.FormularioViewModel
import com.example.smartvolt.viewmodel.HorasExtrasViewModel
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class FlujosViewModelTest {
    private val operario = Usuario("operario@example.com", "", "", "Operario", "OP-1", "Norte")
    private val supervisor = operario.copy(nombre = "Supervisor", operarioId = "SU-1", rol = Rol.SUPERVISOR)
    private val utc = Instant.parse("2026-11-30T15:00:00Z").toEpochMilli()
    private val hoy = "2026-11-30"
    private val marcas = DaoMarcas()
    private val solicitudes = DaoSolicitudes()
    private val api = ApiMarcas()
    private val fotosBorradas = mutableListOf<String>()
    private val modelos = mutableListOf<ViewModel>()

    private fun <T : ViewModel> T.registrar(): T = apply { modelos.add(this) }

    private fun probar(bloque: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        Sesion.iniciar(operario)
        try {
            bloque()
        } finally {
            modelos.forEach { it.viewModelScope.cancel() }
            runCurrent()
            Sesion.cerrar()
            Dispatchers.resetMain()
        }
    }

    private fun asistencia() = FormularioViewModel(
        dao = marcas,
        sincronizador = SincronizadorMarcas(api, "instalacion-test"),
        sellarHora = { Triple(SelloHora(utc, FuenteHora.SERVIDOR, 0), 500L, 1) },
        corregirHora = { marca ->
            marca.takeIf { it.fuenteHora == FuenteHora.TELEFONO.name }
                ?.copy(fuenteHora = FuenteHora.CORREGIDA.name)
        },
        tieneFoto = { it == "foto.jpg" },
        borrarFoto = { fotosBorradas.add(it) }
    ).registrar()

    private fun horasExtra() = HorasExtrasViewModel(solicitudes, { hoy }, { "$hoy 12:00:00" }).registrar()

    @Test
    fun entradaExigeFotoYSoloGuardaUnaVezConDobleToque() = probar {
        val modelo = asistencia()
        backgroundScope.launch { modelo.listaAsistencias.collect {} }
        runCurrent()
        modelo.registrarMarca("ENTRADA", -33.0, -70.0)
        runCurrent()
        assertTrue(modelo.uiState.value.mensajeMarca.orEmpty().contains("foto"))
        assertTrue(marcas.datos.value.isEmpty())

        modelo.registrarMarca("ENTRADA", -33.0, -70.0, "vacia.jpg")
        runCurrent()
        assertEquals(listOf("vacia.jpg"), fotosBorradas)

        modelo.registrarMarca("ENTRADA", -33.0, -70.0, "foto.jpg")
        modelo.registrarMarca("ENTRADA", -33.0, -70.0, "duplicada.jpg")
        runCurrent()
        val entrada = modelo.listaAsistencias.value.single()
        assertEquals("foto.jpg", entrada.fotoEntrada)
        assertEquals("SERVIDOR", entrada.fuenteHora)
        assertEquals(-33.0, entrada.latitud, 0.0)
        assertEquals("SALIDA", modelo.uiState.value.proximoTipoMarcaPermitido)
        assertEquals(listOf("vacia.jpg", "duplicada.jpg"), fotosBorradas)

        modelo.mensajeMarcaMostrado()
        assertNull(modelo.uiState.value.mensajeMarca)
        modelo.registrarMarca("SALIDA", -33.0, -70.0)
        runCurrent()
        assertEquals(listOf("SALIDA", "ENTRADA"), modelo.listaAsistencias.value.map { it.tipoMarca })
        assertEquals("FUERA DE FAENA", modelo.uiState.value.estadoActual)
    }

    @Test
    fun marcaFueraDeOrdenOSinSesionNoSeGuarda() = probar {
        val modelo = asistencia()
        runCurrent()
        modelo.registrarMarca("SALIDA", 0.0, 0.0)
        Sesion.cerrar()
        modelo.registrarMarca("ENTRADA", 0.0, 0.0, "foto.jpg")
        modelo.sincronizarConServidor()
        runCurrent()
        assertTrue(marcas.datos.value.isEmpty())
        assertEquals(listOf("foto.jpg"), fotosBorradas)
        assertFalse(modelo.uiState.value.isSincronizandoServidor)
    }

    @Test
    fun errorDeRoomPermiteReintentarYBorraFotoHuerfana() = probar {
        val modelo = asistencia()
        runCurrent()
        marcas.fallaGuardado = true
        modelo.registrarMarca("ENTRADA", -33.0, -70.0, "foto.jpg")
        runCurrent()
        assertEquals(listOf("foto.jpg"), fotosBorradas)
        assertFalse(modelo.uiState.value.isVerificandoGps)
        assertEquals("ENTRADA", modelo.uiState.value.proximoTipoMarcaPermitido)
        assertTrue(modelo.uiState.value.mensajeMarca.orEmpty().contains("No se pudo guardar"))

        marcas.fallaGuardado = false
        modelo.registrarMarca("ENTRADA", -33.0, -70.0, "foto.jpg")
        runCurrent()
        assertEquals(1, marcas.datos.value.size)
    }

    @Test
    fun marcaQuedaPendienteSiFallaLaRedYSeEnviaAlReintentar() = probar {
        marcas.datos.value = listOf(marca())
        val modelo = asistencia()
        runCurrent()

        api.sinConexion = true
        modelo.sincronizarConServidor()
        modelo.sincronizarConServidor()
        runCurrent()
        assertEquals(1, api.intentos)
        assertFalse(marcas.datos.value.single().sincronizado)
        assertEquals("CORREGIDA", marcas.datos.value.single().fuenteHora)
        assertTrue(modelo.uiState.value.errorSincronizacion)

        api.sinConexion = false
        modelo.sincronizarConServidor()
        runCurrent()
        assertTrue(marcas.datos.value.single().sincronizado)
        assertEquals("instalacion-test:1", api.ultimaMarca?.claveEnvio)
        assertFalse(modelo.uiState.value.errorSincronizacion)
        assertEquals("1 marca enviada al servidor.", modelo.uiState.value.mensajeSincronizacion)

        modelo.sincronizarConServidor()
        runCurrent()
        assertEquals("No hay marcas pendientes.", modelo.uiState.value.mensajeSincronizacion)
        assertEquals(2, api.intentos)
    }

    @Test
    fun errorAlLeerPendientesQuitaElEstadoDeCarga() = probar {
        val modelo = asistencia()
        marcas.fallaLectura = true
        modelo.sincronizarConServidor()
        runCurrent()
        assertTrue(modelo.uiState.value.errorSincronizacion)
        assertFalse(modelo.uiState.value.isSincronizandoServidor)
        assertEquals(0, api.intentos)
    }

    @Test
    fun solicitudValidaCierraFormularioYSeReflejaEnLaLista() = probar {
        val modelo = horasExtra()
        backgroundScope.launch { modelo.misSolicitudes.collect {} }
        modelo.abrirFormulario()
        assertFalse(modelo.enviarSolicitud())
        assertNotNull(modelo.uiState.value.errorFecha)
        assertNotNull(modelo.uiState.value.errorHoras)
        assertNotNull(modelo.uiState.value.errorMotivo)
        modelo.cerrarFormulario()
        assertFalse(modelo.uiState.value.mostrandoFormulario)
        modelo.abrirFormulario()
        modelo.onFechaChange(hoy)
        modelo.onHorasChange("1,5")
        modelo.onMotivoChange("  Mantención programada  ")
        assertTrue(modelo.enviarSolicitud())
        assertFalse(modelo.enviarSolicitud())
        runCurrent()
        val solicitud = modelo.misSolicitudes.value.single()
        assertEquals(1.5, solicitud.horas, 0.0)
        assertEquals("Mantención programada", solicitud.motivo)
        assertEquals("PENDIENTE", solicitud.estado)
        assertFalse(modelo.uiState.value.mostrandoFormulario)
        assertNotNull(modelo.uiState.value.mensaje)
        modelo.mensajeMostrado()
        assertNull(modelo.uiState.value.mensaje)
    }

    @Test
    fun solicitudInvalidaMuestraSoloElErrorDelCampoIncorrecto() = probar {
        val modelo = horasExtra()
        modelo.onFechaChange(hoy)
        modelo.onHorasChange("1,25")
        modelo.onMotivoChange("Mantención programada")
        assertFalse(modelo.enviarSolicitud())
        assertNull(modelo.uiState.value.errorFecha)
        assertNotNull(modelo.uiState.value.errorHoras)
        assertNull(modelo.uiState.value.errorMotivo)

        modelo.onHorasChange("2")
        modelo.onMotivoChange("Corto")
        assertFalse(modelo.enviarSolicitud())
        assertNull(modelo.uiState.value.errorHoras)
        assertNotNull(modelo.uiState.value.errorMotivo)
        assertTrue(solicitudes.datos.value.isEmpty())
    }

    @Test
    fun solicitudDuplicadaSeQuedaEnElFormulario() = probar {
        solicitudes.datos.value = listOf(solicitud())
        val modelo = horasExtra()
        modelo.abrirFormulario()
        modelo.onFechaChange(hoy)
        modelo.onHorasChange("2")
        modelo.onMotivoChange("Cierre de faena")
        assertTrue(modelo.enviarSolicitud())
        runCurrent()
        assertNotNull(modelo.uiState.value.errorFecha)
        assertTrue(modelo.uiState.value.mostrandoFormulario)
        assertFalse(modelo.uiState.value.enviando)
        assertEquals(1, solicitudes.datos.value.size)
    }

    @Test
    fun soloSupervisorRevisaYElRechazoExigeMotivo() = probar {
        val solicitud = solicitud()
        solicitudes.datos.value = listOf(solicitud)
        val comoOperario = horasExtra()
        assertFalse(comoOperario.esSupervisor.value)
        comoOperario.aprobar(solicitud)
        comoOperario.rechazar(solicitud, "Falta información")
        runCurrent()
        assertEquals("PENDIENTE", solicitudes.datos.value.single().estado)

        Sesion.iniciar(supervisor)
        val modelo = horasExtra()
        backgroundScope.launch { modelo.porRevisar.collect {} }
        backgroundScope.launch { modelo.revisadas.collect {} }
        runCurrent()
        assertTrue(modelo.esSupervisor.value)
        assertEquals(listOf(solicitud), modelo.porRevisar.value)
        assertNotNull(modelo.rechazar(solicitud, "no"))
        modelo.aprobar(solicitud)
        runCurrent()
        assertTrue(modelo.porRevisar.value.isEmpty())
        assertEquals("APROBADA", modelo.revisadas.value.single().estado)
        assertEquals(supervisor.nombre, modelo.revisadas.value.single().revisadaPor)

        val segunda = solicitud.copy(id = 2)
        solicitudes.datos.value += segunda
        assertNull(modelo.rechazar(segunda, "  Falta información  "))
        runCurrent()
        assertEquals("RECHAZADA", modelo.revisadas.value.last().estado)
        assertEquals("Falta información", modelo.revisadas.value.last().comentarioSupervisor)

        Sesion.cerrar()
        assertFalse(modelo.enviarSolicitud())
        modelo.aprobar(segunda)
        modelo.rechazar(segunda, "Falta información")
        runCurrent()
        assertEquals("RECHAZADA", solicitudes.datos.value.last().estado)
    }

    @Test
    fun presenciaSeActualizaCuandoLlegaUnaMarca() = probar {
        Sesion.iniciar(supervisor)
        val otro = operario.copy(operarioId = "OP-2", faena = "Sur")
        val repo = object : AuthRepositorio {
            override fun autenticar(correo: String, clave: String): Usuario? = null
            override fun operariosDeFaena(faena: String) = listOf(operario, otro).filter { it.faena == faena }
        }
        val modelo = EquipoViewModel(marcas, repo) { utc }.registrar()
        backgroundScope.launch { modelo.equipo.collect {} }
        runCurrent()
        assertEquals(EstadoPresencia.SIN_MARCAR, modelo.equipo.value.single().estado)
        marcas.datos.value = listOf(marca(), marca().copy(id = 2, operarioId = otro.operarioId, faena = otro.faena))
        runCurrent()
        assertEquals(EstadoPresencia.EN_FAENA, modelo.equipo.value.single().estado)
        assertEquals(1, modelo.equipo.value.single().marcasPendientes)
    }

    @Test
    fun asignarYQuitarEquipoSoloCambianLaListaTrasConfirmacion() = probar {
        val admin = ApiAdministracion()
        val modelo = AdministracionViewModel(admin).registrar()
        runCurrent()
        val trabajador = modelo.estado.value.trabajadores!!.first()

        modelo.guardarEquipo(trabajador.id, ColorEquipo.ROJO)
        modelo.guardarEquipo(trabajador.id, ColorEquipo.AZUL)
        assertNull(modelo.estado.value.trabajadores!!.first().color)
        runCurrent()
        assertEquals(ColorEquipo.ROJO, modelo.estado.value.trabajadores!!.first().color)
        assertNull(modelo.estado.value.trabajadores!!.last().color)

        admin.falla = true
        modelo.guardarEquipo(trabajador.id, null)
        runCurrent()
        assertTrue(modelo.estado.value.error)
        assertFalse(modelo.estado.value.ocupado)
        assertEquals(ColorEquipo.ROJO, modelo.estado.value.trabajadores!!.first().color)

        admin.falla = false
        modelo.guardarEquipo(trabajador.id, null)
        runCurrent()
        assertNull(modelo.estado.value.trabajadores!!.first().color)
        assertEquals("Asignación eliminada.", modelo.estado.value.mensaje)
        assertFalse(modelo.estado.value.error)
    }

    private fun marca() = Asistencia(
        id = 1, operarioId = operario.operarioId, faena = operario.faena,
        tipoMarca = "ENTRADA", fechaHora = "$hoy 09:00:00", latitud = 0.0, longitud = 0.0
    )

    private fun solicitud() = SolicitudHoraExtra(
        id = 1, operarioId = operario.operarioId, nombreOperario = operario.nombre,
        faena = operario.faena, fecha = hoy, horas = 1.5, motivo = "Cierre de faena",
        creadaEn = "$hoy 12:00:00"
    )

    private class DaoMarcas : AsistenciaDAO {
        val datos = MutableStateFlow<List<Asistencia>>(emptyList())
        var fallaGuardado = false
        var fallaLectura = false

        override suspend fun agregarAsistencia(asistencia: Asistencia) {
            if (fallaGuardado) throw IOException("guardado")
            datos.value = listOf(asistencia.copy(id = datos.value.size + 1)) + datos.value
        }

        override fun listarAsistencias() = datos
        override fun listarAsistenciasDe(operarioId: String) =
            datos.map { lista -> lista.filter { it.operarioId == operarioId } }
        override fun listarAsistenciasDeFaena(faena: String) =
            datos.map { lista -> lista.filter { it.faena == faena } }
        override fun obtenerUltimaAsistencia(operarioId: String) =
            listarAsistenciasDe(operarioId).map { it.firstOrNull() }

        override suspend fun listarPendientes(operarioId: String): List<Asistencia> {
            if (fallaLectura) throw IOException("lectura")
            return datos.value.filter { it.operarioId == operarioId && !it.sincronizado }
        }

        override suspend fun actualizarAsistencia(asistencia: Asistencia) {
            datos.value = datos.value.map { if (it.id == asistencia.id) asistencia else it }
        }

        override suspend fun marcarSincronizada(id: Int) {
            datos.value = datos.value.map { if (it.id == id) it.copy(sincronizado = true) else it }
        }
    }

    private class DaoSolicitudes : SolicitudDAO {
        val datos = MutableStateFlow<List<SolicitudHoraExtra>>(emptyList())

        override suspend fun agregarSolicitud(solicitud: SolicitudHoraExtra) {
            datos.value += solicitud.copy(id = datos.value.size + 1)
        }

        override fun listarSolicitudesDe(operarioId: String) =
            datos.map { lista -> lista.filter { it.operarioId == operarioId } }
        override fun listarPendientesParaRevisar(supervisorId: String) =
            datos.map { lista -> lista.filter { it.operarioId != supervisorId && it.estado == "PENDIENTE" } }
        override fun listarRevisadas(supervisorId: String) =
            datos.map { lista -> lista.filter { it.operarioId != supervisorId && it.estado != "PENDIENTE" } }

        override suspend fun contarSolicitudesActivas(operarioId: String, fecha: String) =
            datos.value.count { it.operarioId == operarioId && it.fecha == fecha && it.estado != "RECHAZADA" }

        override suspend fun actualizarEstado(id: Int, estado: String, comentario: String?, revisadaPor: String) {
            datos.value = datos.value.map {
                if (it.id == id) it.copy(estado = estado, comentarioSupervisor = comentario, revisadaPor = revisadaPor)
                else it
            }
        }
    }

    private class ApiMarcas : ApiService {
        var sinConexion = false
        var intentos = 0
        var ultimaMarca: MarcaDTO? = null

        override suspend fun enviarMarca(marca: MarcaDTO) {
            intentos++
            if (sinConexion) throw IOException("sin conexión")
            ultimaMarca = marca
        }

        override suspend fun consultarHora(): Response<Unit> {
            if (sinConexion) throw IOException("sin conexión")
            return Response.success(Unit)
        }

        override suspend fun equipo(id: String) = EquipoAsignado(null)
    }

    private class ApiAdministracion : AdministracionApi {
        var falla = false

        override suspend fun trabajadores(rol: String) = listOf(
            TrabajadorConEquipo("OP-1", "Operario", "Norte", null),
            TrabajadorConEquipo("OP-2", "Otro operario", "Sur", null)
        )

        override suspend fun asignar(id: String, equipo: EquipoAsignado) {
            if (falla) throw IOException("sin conexión")
        }

        override suspend fun quitar(id: String) {
            if (falla) throw IOException("sin conexión")
        }
    }
}
