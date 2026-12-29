package ec.edu.ucuenca.vvs.srh.capelo.motor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * PostgreSQL real. Por defecto lo levanta Testcontainers (requiere Docker).
 * Sin Docker se puede usar un PostgreSQL ya instalado, con una base VACIA dedicada a las
 * pruebas (el esquema public se borra en cada caso), definiendo SRH_PG_URL, SRH_PG_USUARIO
 * y SRH_PG_CLAVE.
 */
public class MotorPostgres implements Motor {

    private static String[] acceso() {
        String url = System.getenv("SRH_PG_URL");
        return url == null || url.isBlank()
                ? ContenedorPostgres.acceso()
                : new String[] {url, System.getenv("SRH_PG_USUARIO"), System.getenv("SRH_PG_CLAVE")};
    }

    @Override
    public String nombre() {
        return "PostgreSQL";
    }

    @Override
    public void crearEsquema() throws SQLException {
        try (Connection c = conectar(); Statement s = c.createStatement();
             InputStream guion = MotorPostgres.class.getResourceAsStream("/capelo/esquema-postgresql.sql")) {
            s.execute("DROP SCHEMA public CASCADE; CREATE SCHEMA public");
            s.execute(new String(guion.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public Connection conectar() throws SQLException {
        String[] a = acceso();
        return DriverManager.getConnection(a[0], a[1], a[2]);
    }

    @Override
    public String esquemaSql() {
        return "public";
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
        return "23503";
    }

    @Override
    public String padreConHijos() {
        return "23503";
    }

    @Override
    public String check() {
        return "23514";
    }

    @Override
    public boolean unErrorAnulaLaTransaccion() {
        return true;
    }
}
