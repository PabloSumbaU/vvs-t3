package ec.edu.ucuenca.vvs.srh.capelo.motor;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import org.h2.tools.RunScript;

/**
 * H2 en memoria. BaseDatos.nueva() crea una base privada por conexion; aqui la base tiene
 * nombre para que dos conexiones vean los mismos datos (caso H-05).
 */
public class MotorH2 implements Motor {

    private static final String URL = "jdbc:h2:mem:srh;DB_CLOSE_DELAY=-1";

    @Override
    public String nombre() {
        return "H2";
    }

    @Override
    public void crearEsquema() throws SQLException {
        try (Connection c = conectar(); Statement s = c.createStatement()) {
            s.execute("DROP ALL OBJECTS");
            try (Reader guion = new InputStreamReader(
                    MotorH2.class.getResourceAsStream("/esquema.sql"), StandardCharsets.UTF_8)) {
                RunScript.execute(c, guion);
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    @Override
    public Connection conectar() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    @Override
    public String esquemaSql() {
        return "PUBLIC";
    }

    @Override
    public String nulo() {
        return "23502";
    }

    @Override
    public String repetido() {
        return "23505";
    }

    @Override
    public String hijoSinPadre() {
        return "23506";
    }

    @Override
    public String padreConHijos() {
        return "23503";
    }

    @Override
    public String check() {
        return "23513";
    }

    @Override
    public boolean unErrorAnulaLaTransaccion() {
        return false;
    }
}
