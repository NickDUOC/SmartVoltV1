# SmartVolt

SmartVolt es una aplicación Android de control de asistencia para faenas.
Permite marcar entradas y salidas con ubicación, conservar los registros
sin conexión y sincronizarlos con un backend Spring Boot cuando vuelve la red.

Proyecto académico de Desarrollo de Aplicaciones Móviles (DSY1105), Duoc UC.

## Funcionalidades

- Inicio de sesión local con validación de correo y contraseña. El perfil muestra los datos de la cuenta activa.
- Registro de asistencia con GPS, mapa Mapbox y fotografía obligatoria para la entrada. La foto queda en el dispositivo.
- Historial y sincronización de marcas. Room conserva las marcas pendientes cuando falla la conexión.
- Hora UTC con referencia del servidor cuando está disponible. Las marcas registradas sin referencia pueden quedar sin verificar.
- Solicitud de horas extra y revisión local por el supervisor.
- Panel de presencia de la faena y gestión de equipos Amarillo, Rojo y Azul desde la vista de administración.
- Temperatura y viento según la ubicación, consultados a Open-Meteo.

## Arquitectura

| Componente | Tecnologías y responsabilidad |
|---|---|
| App Android, `app/` | Kotlin, Jetpack Compose y Material 3 para la interfaz. Los ViewModels exponen el estado de pantalla con StateFlow. |
| Persistencia móvil | Room guarda las marcas y las solicitudes de horas extra. El inicio de sesión utiliza cuentas locales de demostración. |
| Backend, `backend/` | Spring Boot, H2 y Swagger UI para consultar y gestionar trabajadores, equipos y marcas. |
| Integraciones | Retrofit consume la API propia y Open-Meteo. Mapbox muestra la ubicación en el mapa. |

## Ejecución local

**Requisitos.** Android Studio compatible con Android Gradle Plugin 9.4.1,
Android SDK 37 y un emulador o dispositivo con Android 7.0 o superior.
El proyecto usa Gradle Wrapper 9.6 y apunta a JDK 25 para el daemon de Gradle.
Para el backend se necesita Maven y Java 17 o superior.

Desde la raíz del proyecto:

```bash
cd backend
mvn package
java -jar target/smartvolt-backend-1.0.0.jar
```

1. Abre [Swagger local](http://localhost:8080/swagger-ui/index.html).
2. En Android Studio, abre la carpeta que contiene `settings.gradle.kts`,
   sincroniza Gradle y enciende el emulador. Debug y Release usan Railway
   por defecto.
3. Para la demo local, instala Debug con la URL del computador desde la
   raíz del proyecto. En macOS ejecuta
   `./gradlew :app:installDebug -PSMARTVOLT_API_URL=http://10.0.2.2:8080/`.
   En PowerShell ejecuta
   `.\gradlew.bat :app:installDebug "-PSMARTVOLT_API_URL=http://10.0.2.2:8080/"`.
   Abre SmartVolt desde el emulador. Las cuentas de demostración se
   comparten por separado.
4. Marca una entrada o salida como operario, abre **Historial** y sincroniza.
   Ejecuta `GET /api/marcas` en Swagger para comprobar que el backend recibió
   la marca. También puedes cambiar un equipo desde **Perfil → Cambiar
   equipos del personal** con la cuenta de administración.

Para sustituir el token público de Mapbox, define `MAPBOX_ACCESS_TOKEN` en
`local.properties`, en el entorno o en `gradle.properties`, en ese orden
de prioridad. La propiedad Gradle `SMARTVOLT_API_URL` permite cambiar la URL
del backend al compilar.

## API propia y servicios externos

| Método y ruta | Uso |
|---|---|
| `GET /api/hora` | Obtener una referencia de hora del servidor. |
| `GET /api/trabajadores`, `POST /api/trabajadores` | Listar y crear trabajadores. La lista admite el filtro `rol`. |
| `GET`, `PUT`, `DELETE /api/trabajadores/{id}` | Consultar, editar y eliminar un trabajador. |
| `GET`, `PUT`, `DELETE /api/trabajadores/{id}/equipo` | Consultar, asignar y quitar el equipo de un trabajador. |
| `GET /api/marcas`, `POST /api/marcas` | Listar y sincronizar marcas de asistencia. |
| `GET`, `PUT`, `DELETE /api/marcas/{id}` | Consultar, editar y eliminar una marca. |

Open-Meteo se consulta mediante
`GET https://api.open-meteo.com/v1/forecast` con `latitude`, `longitude` y
`current=temperature_2m,wind_speed_10m`. La app utiliza el SDK de Mapbox
para mostrar el mapa.

El backend publicado está disponible en el [Swagger de Railway](https://smartvolt-backend-production.up.railway.app/swagger-ui/index.html).
Los endpoints de esa instancia están destinados a datos de demostración.
Consulta el [README del backend](backend/README.md) para instrucciones de
despliegue y verificación.

## APK Release firmado

Release apunta a Railway por defecto. Para firmarlo, abre **Build →
Generate Signed App Bundle or APK** en Android Studio, elige **APK**,
selecciona el módulo `app` y la variante `release`, e indica el archivo
`smartvolt-release.jks` y su alias. Usa **Locate** al terminar para
encontrar el APK en la carpeta de destino elegida.

**Estado de entrega.** El APK firmado se generó en
`app/release/app-release.apk`. Queda pendiente adjuntarlo en
[GitHub Releases](https://github.com/NickDUOC/SmartVoltV1/releases).
Selecciona el `.jks` desde su ubicación privada al firmar. La entrega de
la llave de evaluación se coordina por separado con el docente, junto con
la ubicación que corresponda documentar. Las contraseñas se guardan en
privado.

## Pruebas

Desde la raíz, ejecuta:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:reporteCobertura
```

En Windows usa `gradlew.bat`. El reporte HTML queda en
`app/build/reports/jacoco/reporteCobertura/html/index.html`. La última
ejecución verificada tuvo **76 pruebas aprobadas**, **85,96 % de líneas**
y **80,86 % de ramas** en la lógica incluida en el informe.

La participación en el código puede consultarse en el
[historial de commits](https://github.com/NickDUOC/SmartVoltV1/commits).
