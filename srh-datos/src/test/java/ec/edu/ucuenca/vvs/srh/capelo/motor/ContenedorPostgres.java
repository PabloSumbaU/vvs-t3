package ec.edu.ucuenca.vvs.srh.capelo.motor;

import org.testcontainers.postgresql.PostgreSQLContainer;

/** Un solo contenedor para toda la ejecucion. Testcontainers lo elimina al terminar la JVM. */
final class ContenedorPostgres {

    static final String IMAGEN = "postgres:16-alpine";

    private static PostgreSQLContainer contenedor;

    private ContenedorPostgres() {
    }

    /** Arranca el contenedor la primera vez y devuelve {url, usuario, clave}. */
    static synchronized String[] acceso() {
        if (contenedor == null) {
            contenedor = new PostgreSQLContainer(IMAGEN);
            contenedor.start();
        }
        return new String[] {contenedor.getJdbcUrl(), contenedor.getUsername(), contenedor.getPassword()};
    }
}
