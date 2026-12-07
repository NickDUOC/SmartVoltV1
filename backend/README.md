# Backend de SmartVolt

Spring Boot publica una API CRUD con Swagger UI. H2 guarda trabajadores, asignaciones y marcas en `backend/data/`. Está configurado para una demo local y los endpoints se pueden usar directamente desde Swagger.

## Iniciar

Con Java 17 o superior y Maven, abre una terminal en la raíz de SmartVolt y ejecuta:

```sh
cd backend
mvn package
java -jar target/smartvolt-backend-1.0.0.jar
```

- [Swagger UI](http://localhost:8080/swagger-ui/index.html) para crear, consultar, actualizar y eliminar registros usando **Try it out**.
- [Inicio del backend](http://localhost:8080/) abre Swagger UI directamente.
- [OpenAPI JSON](http://localhost:8080/v3/api-docs) para consultar la especificación.

## Probar una asignación en Swagger

1. Ejecuta `GET /api/trabajadores?rol=OPERARIO` y copia el ID de un trabajador.
2. Ejecuta `PUT /api/trabajadores/{id}/equipo` con ese ID y el cuerpo `{"color":"AZUL"}`. También puedes usar `AMARILLO` o `ROJO`.
3. Usa `GET /api/trabajadores/{id}/equipo` para consultar la asignación y `DELETE /api/trabajadores/{id}/equipo` para quitarla.

Los grupos **Trabajadores** y **Marcas** tienen operaciones CRUD propias. Al actualizar una marca, usa el objeto interno `marca` devuelto por su GET y conserva el ID local, el operario y la clave de envío.

## Conectar Android

Para conectar Debug al equipo anfitrión desde el emulador, instala la app con `./gradlew :app:installDebug -PSMARTVOLT_API_URL=http://10.0.2.2:8080/` desde la raíz del proyecto. En PowerShell usa `.\gradlew.bat :app:installDebug "-PSMARTVOLT_API_URL=http://10.0.2.2:8080/"`. Inicia sesión con las credenciales de prueba de Carlos Rojas y abre **Perfil → Cambiar equipos del personal**. Los operarios ven el resultado en **Perfil → Mi equipo**.

El inicio de sesión Android sigue siendo local. Crear un trabajador en Swagger registra sus datos para el CRUD y la gestión de equipos. Sus credenciales de Android se gestionan en el repositorio local de usuarios de la app. La asistencia se guarda primero en Room y se envía desde **Historial**. Las horas extra y el panel de supervisión usan Room.

## Verificar

Tras empaquetar el backend, ejecuta `python3 pruebas/verificar.py` desde esta carpeta. La prueba usa bases temporales en `target/` y comprueba los endpoints HTTP, Swagger y el guardado tras reiniciar.

## Despliegue en Railway

Crea un servicio Docker con el contenido de `backend/` como raíz del despliegue.
Puedes subir esta carpeta directamente con Railway CLI desde la raíz de SmartVolt
usando `railway up ./backend --path-as-root` una vez vinculado el servicio.

- Adjunta un volumen al servicio, por ejemplo en `/data`. Se conserva una sola
  réplica para que el archivo H2 tenga un único proceso escritor.
- Configura `/api/hora` como healthcheck y genera un dominio público HTTPS.
- El contenedor toma el puerto de `PORT`. Railway indica dónde montó el volumen
  mediante `RAILWAY_VOLUME_MOUNT_PATH`. Ahí se crea la base H2 con los datos
  de demostración la primera vez.
- Desde el dominio publicado, abre `/` para Swagger y comprueba el CRUD con
  datos ficticios. El backend de la demo tiene endpoints CRUD sin credenciales.

### Demo publicada

- [Swagger en Railway](https://smartvolt-backend-production.up.railway.app/swagger-ui/index.html)
- [Estado del backend](https://smartvolt-backend-production.up.railway.app/api/hora)

La variante Android **Release** apunta a este dominio por defecto. Para
generar el APK firmado, elige Release en Android Studio con tu keystore.
La propiedad Gradle `SMARTVOLT_API_URL` permite reemplazar el dominio si
cambia el despliegue. Con Wi-Fi apagado, comprueba un cambio de equipo o una
marca en el celular y verifica el resultado en Swagger.

La variante **Debug** también apunta a Railway por defecto. Para la demo
local, indica `SMARTVOLT_API_URL` al instalar Debug como se explica arriba.
