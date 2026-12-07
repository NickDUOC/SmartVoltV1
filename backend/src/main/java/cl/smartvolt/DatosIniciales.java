package cl.smartvolt;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class DatosIniciales implements ApplicationRunner {
    private final JdbcTemplate db;

    DatosIniciales(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (Boolean.TRUE.equals(db.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM datos_iniciales WHERE nombre = 'trabajadores')", Boolean.class))) return;
        try (var lector = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/trabajadores-demo.tsv"), StandardCharsets.UTF_8))) {
            for (String linea : lector.lines().toList()) {
                String[] trabajador = linea.split("\t");
                db.update("""
                        INSERT INTO trabajadores(id, correo, nombre, faena, rol)
                        SELECT ?, ?, ?, ?, ? WHERE NOT EXISTS (SELECT 1 FROM trabajadores WHERE id = ? OR correo = ?)
                        """, trabajador[0], trabajador[1], trabajador[2], trabajador[3], trabajador[4],
                        trabajador[0], trabajador[1]);
            }
        }
        db.update("INSERT INTO datos_iniciales(nombre) VALUES ('trabajadores')");
    }
}
