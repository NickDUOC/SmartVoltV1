package com.example.smartvolt

import android.os.Bundle
import com.example.smartvolt.service.RetrofitClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.smartvolt.data.RelojConfiable
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.ui.screen.AdministracionView
import com.example.smartvolt.navigation.Destinos
import com.example.smartvolt.ui.theme.SmartVoltTheme
import com.example.smartvolt.ui.screen.LoginView
import com.example.smartvolt.ui.screen.MainContainerView
import com.example.smartvolt.ui.screen.SplashScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RetrofitClient.iniciar(this)
        RelojConfiable.iniciar(this)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            SmartVoltTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = Destinos.Splash.ruta
                    ) {
                        composable(route = Destinos.Splash.ruta) {
                            SplashScreen(navController = navController)
                        }
                        composable(route = Destinos.Login.ruta) {
                            LoginView(navController = navController)
                        }
                        composable(route = Destinos.GestionEquipos.ruta) {
                            val usuario by Sesion.usuarioActual.collectAsState()
                            if (usuario?.puedeGestionarEquipos == true) {
                                AdministracionView(
                                    onVolver = { navController.popBackStack() },
                                    onCerrarSesion = {
                                        Sesion.cerrar()
                                        navController.navigate(Destinos.Login.ruta) {
                                            popUpTo(Destinos.Home.ruta) { inclusive = true }
                                        }
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                        composable(route = Destinos.Home.ruta) {
                            val usuario by Sesion.usuarioActual.collectAsState()

                            fun irAlLogin() {
                                navController.navigate(route = Destinos.Login.ruta) {
                                    popUpTo(route = Destinos.Home.ruta) { inclusive = true }
                                }
                            }

                            if (usuario == null) {
                                // vuelve al login si se perdio la sesion
                                LaunchedEffect(Unit) { irAlLogin() }
                            } else {
                                val cerrarSesion = {
                                    Sesion.cerrar()
                                    irAlLogin()
                                }
                                MainContainerView(
                                    onCerrarSesion = cerrarSesion,
                                    onGestionarEquipos = if (usuario?.puedeGestionarEquipos == true) {
                                        { navController.navigate(Destinos.GestionEquipos.ruta) }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
