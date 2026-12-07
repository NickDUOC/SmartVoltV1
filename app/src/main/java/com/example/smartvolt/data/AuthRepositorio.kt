package com.example.smartvolt.data

import com.example.smartvolt.model.Rol
import com.example.smartvolt.model.Usuario

// repositorio de usuarios locales
interface AuthRepositorio {
    // devuelve el usuario si el correo y la contrasena coinciden, o null
    fun autenticar(correo: String, clave: String): Usuario?

    // operarios de una faena (para el panel del supervisor)
    fun operariosDeFaena(faena: String): List<Usuario> = emptyList()
}

// cuentas de prueba con hash y tal
object AuthRepositorioLocal : AuthRepositorio {

    val usuarios = listOf(
        Usuario(
            correo = "juan.perez@duocuc.cl",
            claveHash = "a9667161301ac30dcf221b0267643e05bc4e428dabd856e3ef4a0beeb8e32962",
            sal = "a5ec378984738c619d3e6e906dddb5d2",
            nombre = "Juan Pérez",
            operarioId = "OP-8492",
            faena = "Smart-Volt Norte"
        ),
        Usuario(
            correo = "maria.gonzalez@gmail.com",
            claveHash = "9afd9e790e1b8c1c775efcb3772df07c455b1d6ea534f78018f593851209fa8a",
            sal = "69fb89c90c613775ac60fdff66216034",
            nombre = "María González",
            operarioId = "OP-5170",
            faena = "Smart-Volt Sur"
        ),
        Usuario(
            correo = "pedro.soto@duocuc.cl",
            claveHash = "ab248082367747fa5b69a28488f838bfe619378f29685fa7d5ea39f5afc02970",
            sal = "d2dd541151b8df4f340c35daf15d31bc",
            nombre = "Pedro Soto",
            operarioId = "OP-3317",
            faena = "Smart-Volt Norte"
        ),
        Usuario(
            correo = "ana.munoz@gmail.com",
            claveHash = "0dd8eda3ea0d3c9b0af973b18222b42f73a4ba12b050b0030310fa03e670c5aa",
            sal = "9b790944994c916f1c1b5fc5e7592fb3",
            nombre = "Ana Muñoz",
            operarioId = "OP-2264",
            faena = "Smart-Volt Norte"
        ),
        Usuario(
            correo = "carlos.rojas@duocuc.cl",
            claveHash = "3591b630d0a7a1d15be4626bc47be52a774adf89b9751d81de7470405c81dc5a",
            sal = "ec89d0dde0f64322c90f341334afef8a",
            nombre = "Carlos Rojas",
            operarioId = "SU-1001",
            faena = "Smart-Volt Norte",
            rol = Rol.SUPERVISOR
        )
    )

    override fun operariosDeFaena(faena: String): List<Usuario> =
        usuarios.filter { it.faena == faena && it.rol == Rol.OPERARIO }

    override fun autenticar(correo: String, clave: String): Usuario? {
        // el correo no distingue mayusculas la contrasena si
        val usuario = usuarios.find { it.correo.equals(correo.trim(), ignoreCase = true) }
            ?: return null
        return usuario.takeIf { HashClave.verificar(clave, it.sal, it.claveHash) }
    }
}
