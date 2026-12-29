package ec.edu.ucuenca.vvs.srh.capelo.motor;

import java.sql.Connection;
import java.sql.SQLException;

/** Lo que cambia entre motores. Los casos de prueba son los mismos para todos. */
public interface Motor {

    String nombre();

    /** Deja una base vacia con el esquema del SRH. */
    void crearEsquema() throws SQLException;

    /** Abre otra conexion a la misma base. */
    Connection conectar() throws SQLException;

    /** Esquema SQL donde quedan las tablas (lo necesita DbUnit). */
    String esquemaSql();

    // SQLSTATE que devuelve cada motor
    String nulo();

    String repetido();

    String hijoSinPadre();

    String padreConHijos();

    String check();

    /** true si, tras un error, el motor rechaza todo hasta el ROLLBACK. */
    boolean unErrorAnulaLaTransaccion();
}
