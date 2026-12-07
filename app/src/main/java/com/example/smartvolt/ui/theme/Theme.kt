package com.example.smartvolt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = AzulVolt,
    onPrimary = Color.White,
    primaryContainer = AzulVoltContenedor,
    onPrimaryContainer = AzulVoltOscuro,
    secondary = AmbarVolt,
    onSecondary = Color.White,
    secondaryContainer = AmbarVoltContenedor,
    onSecondaryContainer = AmbarVoltOscuro,
    tertiary = AmbarVolt,
    background = FondoClaro,
    onBackground = Color(0xFF191C22),
    surface = FondoClaro,
    onSurface = Color(0xFF191C22),
    surfaceVariant = SuperficieVarianteClara,
    onSurfaceVariant = TextoVarianteClaro,
    surfaceContainer = Color(0xFFECF0FA),
    surfaceContainerHigh = Color(0xFFE6EAF4),
    outline = BordeClaro
)

private val DarkColorScheme = darkColorScheme(
    primary = AzulVoltNoche,
    onPrimary = AzulVoltNocheTexto,
    primaryContainer = AzulVoltNocheContenedor,
    onPrimaryContainer = AzulVoltContenedor,
    secondary = AmbarVoltNoche,
    onSecondary = AmbarVoltNocheTexto,
    secondaryContainer = AmbarVoltNocheContenedor,
    onSecondaryContainer = AmbarVoltNocheContenedorTexto,
    tertiary = AmbarVoltNoche,
    background = FondoOscuro,
    onBackground = Color(0xFFE1E2EA),
    surface = FondoOscuro,
    onSurface = Color(0xFFE1E2EA),
    surfaceVariant = SuperficieVarianteOscura,
    onSurfaceVariant = TextoVarianteOscuro,
    surfaceContainer = Color(0xFF1B2130),
    surfaceContainerHigh = Color(0xFF252B3A),
    outline = BordeOscuro
)

// colores de estado disponibles en toda la app: smartvolttema.estado
private val LocalColoresEstado = staticCompositionLocalOf { ColoresEstadoClaros }

object SmartVoltTema {
    val estado: ColoresEstado
        @Composable get() = LocalColoresEstado.current
}

@Composable
fun SmartVoltTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val coloresEstado = if (darkTheme) ColoresEstadoOscuros else ColoresEstadoClaros

    CompositionLocalProvider(LocalColoresEstado provides coloresEstado) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
