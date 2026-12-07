package cl.smartvolt;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class Api {
    public enum ColorEquipo { AMARILLO, ROJO, AZUL }
    public enum RolTrabajador { OPERARIO, SUPERVISOR }

    public record EquipoAsignado(ColorEquipo color) {}
    public record DatosTrabajador(String correo, String nombre, String faena, RolTrabajador rol) {}
    public record AltaTrabajador(String id, String correo, String nombre, String faena, RolTrabajador rol) {}
    public record Trabajador(String id, String correo, String nombre, String faena,
                             RolTrabajador rol, ColorEquipo color) {}

    public record Marca(Integer idLocal, String operarioId, String faena, String tipoMarca,
            String fechaHora, Double latitud, Double longitud, String fechaHoraUtc,
            String fuenteHora, long desfaseRelojSeg, String claveEnvio) {}

    public record MarcaGuardada(long id, OffsetDateTime recibidoEn, Marca marca) {}

    private static final String TRABAJADORES = """
            SELECT t.id, t.correo, t.nombre, t.faena, t.rol, e.color
            FROM trabajadores t LEFT JOIN equipos_trabajadores e ON e.trabajador_id = t.id
            """;
    private final JdbcTemplate db;

    Api(JdbcTemplate db) {
        this.db = db;
    }

    @GetMapping("/hora")
    @Tag(name = "Hora")
    public Map<String, Instant> hora() {
        return Map.of("utc", Instant.now());
    }

    @GetMapping("/trabajadores")
    @Tag(name = "Trabajadores")
    public List<Trabajador> trabajadores(@RequestParam(required = false) RolTrabajador rol) {
        return rol == null
                ? db.query(TRABAJADORES + " ORDER BY t.nombre, t.id", Api::leerTrabajador)
                : db.query(TRABAJADORES + " WHERE t.rol = ? ORDER BY t.nombre, t.id", Api::leerTrabajador, rol.name());
    }

    @GetMapping("/trabajadores/{id}")
    @Tag(name = "Trabajadores")
    public Trabajador trabajador(@PathVariable String id) {
        return db.query(TRABAJADORES + " WHERE t.id = ?", Api::leerTrabajador, id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trabajador inexistente"));
    }

    @PostMapping("/trabajadores")
    @ResponseStatus(HttpStatus.CREATED)
    @Tag(name = "Trabajadores")
    public Trabajador crearTrabajador(@RequestBody AltaTrabajador alta) {
        if (!texto(alta.id(), 40) || !alta.id().matches("[A-Za-z0-9_-]+")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID de trabajador inválido");
        }
        var datos = new DatosTrabajador(alta.correo(), alta.nombre(), alta.faena(), alta.rol());
        validarTrabajador(datos);
        try {
            db.update("INSERT INTO trabajadores(id,correo,nombre,faena,rol) VALUES (?,?,?,?,?)",
                    alta.id(), normalizarCorreo(datos.correo()), datos.nombre().trim(),
                    datos.faena().trim(), datos.rol().name());
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El ID o correo ya existe");
        }
        return trabajador(alta.id());
    }

    @PutMapping("/trabajadores/{id}")
    @Tag(name = "Trabajadores")
    public Trabajador actualizarTrabajador(@PathVariable String id, @RequestBody DatosTrabajador datos) {
        validarTrabajador(datos);
        try {
            verificarFilas(db.update("UPDATE trabajadores SET correo=?, nombre=?, faena=?, rol=? WHERE id=?",
                    normalizarCorreo(datos.correo()), datos.nombre().trim(), datos.faena().trim(),
                    datos.rol().name(), id), "Trabajador inexistente");
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya existe");
        }
        return trabajador(id);
    }

    @DeleteMapping("/trabajadores/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Tag(name = "Trabajadores")
    public void eliminarTrabajador(@PathVariable String id) {
        try {
            verificarFilas(db.update("DELETE FROM trabajadores WHERE id=?", id), "Trabajador inexistente");
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El trabajador conserva marcas o un equipo asignado");
        }
    }

    @GetMapping("/trabajadores/{id}/equipo")
    @Tag(name = "Asignaciones")
    public EquipoAsignado equipo(@PathVariable String id) {
        return new EquipoAsignado(trabajador(id).color());
    }

    @PutMapping("/trabajadores/{id}/equipo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Crear o cambiar la asignación de equipo")
    @Tag(name = "Asignaciones")
    public void asignar(@PathVariable String id, @RequestBody EquipoAsignado equipo) {
        trabajador(id);
        if (equipo.color() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona Amarillo, Rojo o Azul");
        }
        db.update("MERGE INTO equipos_trabajadores(trabajador_id, color) KEY(trabajador_id) VALUES (?, ?)",
                id, equipo.color().name());
    }

    @DeleteMapping("/trabajadores/{id}/equipo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Tag(name = "Asignaciones")
    public void quitarEquipo(@PathVariable String id) {
        trabajador(id);
        db.update("DELETE FROM equipos_trabajadores WHERE trabajador_id = ?", id);
    }

    @PostMapping("/marcas")
    @ResponseStatus(HttpStatus.CREATED)
    @Tag(name = "Marcas")
    public MarcaGuardada guardar(@RequestBody Marca marca) {
        validarMarca(marca);
        try {
            db.update("""
                    INSERT INTO marcas(clave_envio,id_local,operario_id,faena,tipo,fecha_hora,latitud,longitud,
                    fecha_hora_utc,fuente_hora,desfase) VALUES (?,?,?,?,?,?,?,?,?,?,?)
                    """, marca.claveEnvio(), marca.idLocal(), marca.operarioId(), marca.faena(), marca.tipoMarca(),
                    marca.fechaHora(), marca.latitud(), marca.longitud(), marca.fechaHoraUtc(), marca.fuenteHora(),
                    marca.desfaseRelojSeg());
        } catch (DuplicateKeyException e) {
            var anterior = buscarPorClave(marca.claveEnvio());
            if (!anterior.marca().operarioId().equals(marca.operarioId())
                    || !anterior.marca().idLocal().equals(marca.idLocal())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "La clave de envío ya existe");
            }
            return anterior;
        }
        return buscarPorClave(marca.claveEnvio());
    }

    @GetMapping("/marcas")
    @Tag(name = "Marcas")
    public List<MarcaGuardada> marcas() {
        return db.query("SELECT * FROM marcas ORDER BY id DESC", Api::leerMarca);
    }

    @GetMapping("/marcas/{id}")
    @Tag(name = "Marcas")
    public MarcaGuardada marca(@PathVariable long id) {
        return db.query("SELECT * FROM marcas WHERE id=?", Api::leerMarca, id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Marca inexistente"));
    }

    @PutMapping("/marcas/{id}")
    @Tag(name = "Marcas")
    public MarcaGuardada actualizarMarca(@PathVariable long id, @RequestBody Marca cambios) {
        var original = marca(id).marca();
        if (!original.claveEnvio().equals(cambios.claveEnvio()) || !original.idLocal().equals(cambios.idLocal())
                || !original.operarioId().equals(cambios.operarioId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Conserva la identidad de la marca");
        }
        validarMarca(cambios);
        verificarFilas(db.update("""
                UPDATE marcas SET faena=?, tipo=?, fecha_hora=?, latitud=?, longitud=?,
                    fecha_hora_utc=?, fuente_hora=?, desfase=? WHERE id=?
                """, cambios.faena(), cambios.tipoMarca(), cambios.fechaHora(), cambios.latitud(), cambios.longitud(),
                cambios.fechaHoraUtc(), cambios.fuenteHora(), cambios.desfaseRelojSeg(), id), "Marca inexistente");
        return marca(id);
    }

    @DeleteMapping("/marcas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Tag(name = "Marcas")
    public void eliminarMarca(@PathVariable long id) {
        verificarFilas(db.update("DELETE FROM marcas WHERE id=?", id), "Marca inexistente");
    }

    private MarcaGuardada buscarPorClave(String clave) {
        return db.queryForObject("SELECT * FROM marcas WHERE clave_envio=?", Api::leerMarca, clave);
    }

    private void validarMarca(Marca marca) {
        if (marca.idLocal() == null || marca.idLocal() <= 0 || !texto(marca.claveEnvio(), 64)
                || !texto(marca.operarioId(), 40) || !texto(marca.faena(), 120)
                || !("ENTRADA".equals(marca.tipoMarca()) || "SALIDA".equals(marca.tipoMarca()))
                || !texto(marca.fechaHora(), 30) || marca.fechaHoraUtc() == null || marca.fechaHoraUtc().length() > 40
                || !texto(marca.fuenteHora(), 20)
                || !coordenada(marca.latitud(), 90) || !coordenada(marca.longitud(), 180)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Marca inválida");
        }
        trabajador(marca.operarioId());
    }

    private static void validarTrabajador(DatosTrabajador datos) {
        if (!texto(datos.correo(), 254) || !datos.correo().trim().matches("[^@\\s]+@[^@\\s]+")
                || !texto(datos.nombre(), 120) || !texto(datos.faena(), 120) || datos.rol() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos del trabajador inválidos");
        }
    }

    private static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private static Trabajador leerTrabajador(java.sql.ResultSet fila, int numero) throws java.sql.SQLException {
        String color = fila.getString("color");
        return new Trabajador(fila.getString("id"), fila.getString("correo"), fila.getString("nombre"),
                fila.getString("faena"), RolTrabajador.valueOf(fila.getString("rol")),
                color == null ? null : ColorEquipo.valueOf(color));
    }

    private static MarcaGuardada leerMarca(java.sql.ResultSet fila, int numero) throws java.sql.SQLException {
        var marca = new Marca(fila.getInt("id_local"), fila.getString("operario_id"), fila.getString("faena"),
                fila.getString("tipo"), fila.getString("fecha_hora"), fila.getDouble("latitud"),
                fila.getDouble("longitud"), fila.getString("fecha_hora_utc"), fila.getString("fuente_hora"),
                fila.getLong("desfase"), fila.getString("clave_envio"));
        return new MarcaGuardada(fila.getLong("id"), fila.getObject("recibido_en", OffsetDateTime.class), marca);
    }

    private static boolean texto(String valor, int max) {
        return valor != null && !valor.isBlank() && valor.length() <= max;
    }

    private static boolean coordenada(Double valor, int max) {
        return valor != null && Double.isFinite(valor) && Math.abs(valor) <= max;
    }

    private static void verificarFilas(int filas, String mensaje) {
        if (filas == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, mensaje);
    }
}
