package com.example.smartvolt.ui.theme

import androidx.compose.ui.graphics.Color


// modo claro
val AzulVolt = Color(0xFF0B4DA2)
val AzulVoltContenedor = Color(0xFFD6E3FF)
val AzulVoltOscuro = Color(0xFF001B3E)
val AmbarVolt = Color(0xFF7C5800)
val AmbarVoltContenedor = Color(0xFFFFC233)
val AmbarVoltOscuro = Color(0xFF271900)
val FondoClaro = Color(0xFFF7F9FF)
val SuperficieVarianteClara = Color(0xFFE1E6F2)
val TextoVarianteClaro = Color(0xFF434750)
val BordeClaro = Color(0xFF747780)

// modo oscuro
val AzulVoltNoche = Color(0xFFA9C7FF)
val AzulVoltNocheTexto = Color(0xFF003063)
val AzulVoltNocheContenedor = Color(0xFF00468C)
val AmbarVoltNoche = Color(0xFFFFC233)
val AmbarVoltNocheTexto = Color(0xFF412D00)
val AmbarVoltNocheContenedor = Color(0xFF5E4200)
val AmbarVoltNocheContenedorTexto = Color(0xFFFFDF9E)
val FondoOscuro = Color(0xFF0F1420)
val SuperficieVarianteOscura = Color(0xFF2B3140)
val TextoVarianteOscuro = Color(0xFFC4C6D0)
val BordeOscuro = Color(0xFF8E9099)

data class ColoresEstado(
    val positivo: Color,            // entrada / aprobada / en faena
    val positivoContenedor: Color,
    val enPositivoContenedor: Color,
    val negativo: Color,            // salida / rechazada
    val negativoContenedor: Color,
    val enNegativoContenedor: Color,
    val pendiente: Color,           // pendiente de sincronizar / de revisar
    val pendienteContenedor: Color,
    val enPendienteContenedor: Color
)

val ColoresEstadoClaros = ColoresEstado(
    positivo = Color(0xFF1B873F),
    positivoContenedor = Color(0xFFD3F5DC),
    enPositivoContenedor = Color(0xFF00391A),
    negativo = Color(0xFFC62828),
    negativoContenedor = Color(0xFFFFDAD6),
    enNegativoContenedor = Color(0xFF410002),
    pendiente = Color(0xFF8A5A00),
    pendienteContenedor = Color(0xFFFFE8B3),
    enPendienteContenedor = Color(0xFF2B1D00)
)

val ColoresEstadoOscuros = ColoresEstado(
    positivo = Color(0xFF6DDB8B),
    positivoContenedor = Color(0xFF0F3D1F),
    enPositivoContenedor = Color(0xFFB6F2C6),
    negativo = Color(0xFFFF8A80),
    negativoContenedor = Color(0xFF5C1512),
    enNegativoContenedor = Color(0xFFFFDAD6),
    pendiente = Color(0xFFFFC233),
    pendienteContenedor = Color(0xFF4A3300),
    enPendienteContenedor = Color(0xFFFFDF9E)
)
