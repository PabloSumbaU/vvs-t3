package ec.edu.ucuenca.vvs.srh;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import org.h2.tools.RunScript;

/** Crea una base H2 en memoria, vacia y privada, con el esquema del SRH. */
public final class BaseDatos {

    private BaseDatos() {
    }

    public static Connection nueva() {
        try {
            Connection conexion = DriverManager.getConnection("jdbc:h2:mem:");
            try (Reader guion = new InputStreamReader(
                    BaseDatos.class.getResourceAsStream("/esquema.sql"), StandardCharsets.UTF_8)) {
                RunScript.execute(conexion, guion);
            }
            return conexion;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo crear la base de datos", e);
        }
    }

    /** Ejecuta un INSERT, UPDATE o DELETE y devuelve las filas afectadas. */
    public static int ejecutar(Connection conexion, String sql) throws SQLException {
        try (Statement sentencia = conexion.createStatement()) {
            return sentencia.executeUpdate(sql);
        }
    }
}
