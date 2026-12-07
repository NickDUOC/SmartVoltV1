"""Verifica la API por HTTP y que H2 conserva los datos tras reiniciar."""
import json
import os
from pathlib import Path
import socket
import subprocess
import tempfile
import time
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen
from zipfile import ZipFile

RAIZ = Path(__file__).resolve().parents[1]
JAR = RAIZ / "target/smartvolt-backend-1.0.0.jar"
with socket.socket() as sock:
    sock.bind(("127.0.0.1", 0))
    PORT = sock.getsockname()[1]


def peticion(ruta, status=200, metodo="GET", datos=None):
    headers = {}
    if datos is not None:
        headers["Content-Type"] = "application/json"
    req = Request(
        f"http://127.0.0.1:{PORT}{ruta}",
        json.dumps(datos).encode() if datos is not None else None,
        headers,
        method=metodo,
    )
    try:
        respuesta = urlopen(req, timeout=4)
    except HTTPError as error:
        respuesta = error
    with respuesta:
        assert respuesta.code == status, f"{metodo} {ruta}: HTTP {respuesta.code}, esperado {status}"
        contenido = respuesta.read()
        if contenido and respuesta.headers.get_content_type() == "application/json":
            return json.loads(contenido)
        return contenido


def con_servidor(carpeta, prueba, **variables):
    config = dict(os.environ, SMARTVOLT_HOST="127.0.0.1",
                  SMARTVOLT_PORT=str(PORT), SMARTVOLT_DB=f"jdbc:h2:file:{carpeta}/smartvolt")
    config.update(variables)
    with open(Path(carpeta) / "servidor.log", "w+") as log:
        servidor = subprocess.Popen(["java", "-jar", JAR], cwd=RAIZ, env=config, stdout=log, stderr=log)
        try:
            for _ in range(80):
                if servidor.poll() is not None:
                    log.seek(0)
                    raise RuntimeError(log.read())
                try:
                    peticion("/api/hora")
                    break
                except URLError:
                    time.sleep(0.25)
            else:
                raise RuntimeError("El backend no respondió a tiempo.")
            prueba()
        finally:
            if servidor.poll() is None:
                servidor.terminate()
                servidor.wait(timeout=15)


def guardar():
    with urlopen(f"http://127.0.0.1:{PORT}/", timeout=4) as inicio:
        assert inicio.geturl().endswith("/swagger-ui/index.html")
    peticion("/panel.js", status=404)
    peticion("/panel.css", status=404)
    spec = peticion("/v3/api-docs")
    assert "securitySchemes" not in spec.get("components", {})
    assert {"get", "put", "delete"} <= spec["paths"]["/api/trabajadores/{id}/equipo"].keys()

    trabajadores = peticion("/api/trabajadores?rol=OPERARIO")
    assert any(t["id"] == "OP-8492" for t in trabajadores)
    assert all(t["rol"] == "OPERARIO" for t in trabajadores)
    alta = dict(id="OP-DEMO", correo="demo@example.com", nombre="Demo", faena="Norte", rol="OPERARIO")
    peticion("/api/trabajadores", status=201, metodo="POST", datos=alta)
    peticion("/api/trabajadores", status=409, metodo="POST", datos=alta)
    ruta = "/api/trabajadores/OP-DEMO"
    del alta["id"]
    alta["nombre"] = "Demo actualizada"
    assert peticion(ruta, metodo="PUT", datos=alta)["nombre"] == alta["nombre"]
    assert peticion(ruta)["nombre"] == alta["nombre"]
    peticion(ruta, status=204, metodo="DELETE")
    peticion(ruta, status=404)
    peticion("/api/trabajadores/OP-2264", status=204, metodo="DELETE")

    ruta = "/api/trabajadores/OP-8492/equipo"
    assert peticion(ruta).get("color") is None
    peticion(ruta, status=400, metodo="PUT", datos={"color": "VERDE"})
    for color in ("AMARILLO", "ROJO", "AZUL"):
        peticion(ruta, status=204, metodo="PUT", datos={"color": color})
        assert peticion(ruta)["color"] == color
    peticion("/api/trabajadores/OP-8492", status=409, metodo="DELETE")

    marca = dict(idLocal=1, operarioId="OP-8492", faena="Smart-Volt Norte", tipoMarca="ENTRADA",
                 fechaHora="2026-12-06 09:00:00", fechaHoraUtc="2026-12-06T12:00:00Z",
                 latitud=-33.45, longitud=-70.65, fuenteHora="SERVIDOR", desfaseRelojSeg=0,
                 claveEnvio="demo-instalacion:1")
    primera = peticion("/api/marcas", status=201, metodo="POST", datos=marca)
    reintento = peticion("/api/marcas", status=201, metodo="POST", datos=marca)
    assert primera["id"] == reintento["id"]
    assert len(peticion("/api/marcas")) == 1
    ruta = f"/api/marcas/{primera['id']}"
    marca["longitud"] = -70.66
    assert peticion(ruta, metodo="PUT", datos=marca)["marca"]["longitud"] == -70.66


def verificar_reinicio():
    peticion("/api/trabajadores/OP-2264", status=404)
    peticion("/api/trabajadores/OP-DEMO", status=404)
    assert peticion("/api/trabajadores/OP-8492/equipo")["color"] == "AZUL"
    peticion("/api/trabajadores/OP-8492/equipo", status=204, metodo="DELETE")
    assert peticion("/api/trabajadores/OP-8492/equipo").get("color") is None
    marcas = peticion("/api/marcas")
    assert len(marcas) == 1 and marcas[0]["marca"]["longitud"] == -70.66
    ruta = f"/api/marcas/{marcas[0]['id']}"
    assert peticion(ruta)["id"] == marcas[0]["id"]
    peticion(ruta, status=204, metodo="DELETE")
    peticion(ruta, status=404)


with tempfile.TemporaryDirectory(dir=RAIZ / "target", prefix="prueba-") as carpeta:
    con_servidor(carpeta, guardar)
    con_servidor(carpeta, verificar_reinicio)
def verificar_base_anterior():
    assert peticion("/api/trabajadores/OP-LEGADO")["nombre"] == "Trabajador previo"
    peticion("/api/trabajadores", status=201, metodo="POST", datos=dict(
        id="OP-NUEVO", correo="nuevo@example.com", nombre="Nuevo", faena="Norte", rol="OPERARIO"
    ))


with tempfile.TemporaryDirectory(dir=RAIZ / "target", prefix="legado-") as carpeta:
    raiz = Path(carpeta)
    with ZipFile(JAR) as paquete:
        origen = next(n for n in paquete.namelist() if n.startswith("BOOT-INF/lib/h2-") and n.endswith(".jar"))
        (raiz / "h2.jar").write_bytes(paquete.read(origen))
    sql = raiz / "legado.sql"
    sql.write_text("""
        CREATE TABLE trabajadores (id VARCHAR(40) PRIMARY KEY, correo VARCHAR(254) NOT NULL UNIQUE,
            nombre VARCHAR(120) NOT NULL, faena VARCHAR(120) NOT NULL, rol VARCHAR(20) NOT NULL,
            clave_hash VARCHAR(64) NOT NULL, sal VARCHAR(32) NOT NULL);
        INSERT INTO trabajadores VALUES
            ('OP-LEGADO', 'previo@example.com', 'Trabajador previo', 'Norte', 'OPERARIO', 'demo', 'demo');
        """)
    subprocess.run(["java", "-cp", raiz / "h2.jar", "org.h2.tools.RunScript", "-user", "sa", "-password", "base-temporal",
                    "-url", f"jdbc:h2:file:{raiz}/smartvolt", "-script", sql], check=True)
    con_servidor(carpeta, verificar_base_anterior,
                 SPRING_DATASOURCE_USERNAME="sa", SPRING_DATASOURCE_PASSWORD="base-temporal")

print("Swagger, CRUD sin credenciales, reintentos, persistencia y compatibilidad con la base anterior verificados.")
