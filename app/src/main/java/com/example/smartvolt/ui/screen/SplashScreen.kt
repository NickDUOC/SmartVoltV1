package com.example.smartvolt.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.smartvolt.R
import com.example.smartvolt.navigation.Destinos
import com.example.smartvolt.ui.theme.AmbarVoltContenedor
import com.example.smartvolt.ui.theme.AzulVolt
import com.example.smartvolt.ui.theme.AzulVoltOscuro
import com.example.smartvolt.ui.theme.SmartVoltTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(navController: NavController) {
    // animacion entrada del logo
    val animacion = remember { Animatable(0f) }

    LaunchedEffect(key1 = true) {
        animacion.animateTo(1f, animationSpec = tween(durationMillis = 900))
        delay(2100) // 3 segundos en total
        navController.navigate(route = Destinos.Login.ruta) {
            popUpTo(route = Destinos.Splash.ruta) { inclusive = true }
        }
    }

    ContenidoSplash(progreso = animacion.value)
}

@Composable
private fun ContenidoSplash(progreso: Float) {
    // asegurar colores del splash
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AzulVolt, AzulVoltOscuro))),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_smartvolt),
            contentDescription = "Logo SmartVolt",
            modifier = Modifier
                .size(120.dp)
                .scale(0.6f + 0.4f * progreso)
                .alpha(progreso)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "SmartVolt",
            style = MaterialTheme.typography.displaySmall,
            color = Color.White,
            modifier = Modifier.alpha(progreso)
        )
        Text(
            text = "Control de asistencia en faena",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.alpha(progreso)
        )
        Spacer(modifier = Modifier.height(32.dp))
        LinearProgressIndicator(
            modifier = Modifier.size(width = 140.dp, height = 4.dp),
            color = AmbarVoltContenedor,
            trackColor = Color.White.copy(alpha = 0.25f)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SplashPreview() {
    SmartVoltTheme { ContenidoSplash(progreso = 1f) }
}
