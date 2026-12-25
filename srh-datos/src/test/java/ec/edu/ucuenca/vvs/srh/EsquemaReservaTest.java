package ec.edu.ucuenca.vvs.srh;

import static ec.edu.ucuenca.vvs.srh.BaseDatos.ejecutar;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Datos de partida: habitaciones 102 y 103, un cliente y la reserva 1 (102, del 10 al 13). */
class EsquemaReservaTest {

    // Codigos SQLSTATE que devuelve H2
    static final String NULO = "23502";
    static final String REPETIDO = "23505";
    static final String HIJO_SIN_PADRE = "23506";
    static final String PADRE_CON_HIJOS = "23503";
    static final String CHECK = "23513";

    private Connection bd;

    @BeforeEach
    void crearBase() throws SQLException {
        bd = BaseDatos.nueva();
        ejecutar(bd, "INSERT INTO habitacion VALUES (102, 'DOBLE', 2, 100.00), (103, 'DOBLE', 2, 79.99)");
        ejecutar(bd, "INSERT INTO cliente (id, nombre, correo) VALUES (1, 'Ana Vera', 'ana@correo.ec')");
        reservar(1, 102, "2027-03-10", "2027-03-13", "CONFIRMADA");
    }

    @AfterEach
    void cerrarBase() throws SQLException {
        bd.close();
    }

    private int reservar(int id, int habitacion, String llegada, String salida, String estado)
            throws SQLException {
        return ejecutar(bd, "INSERT INTO reserva VALUES (" + id + ", " + habitacion + ", 1, DATE '"
                + llegada + "', DATE '" + salida + "', '" + estado + "')");
    }

    @Test
    @DisplayName("BD-01: reserva valida -> se guarda una fila")
    void reservaValida() throws SQLException {
        assertEquals(1, reservar(2, 103, "2027-03-10", "2027-03-13", "CREADA"));
    }

    @Test
    @DisplayName("BD-02: tarifa 19,99 -> la rechaza el CHECK")
    void tarifaBajoElMinimo() {
        SQLException e = assertThrows(SQLException.class,
                () -> ejecutar(bd, "INSERT INTO habitacion VALUES (104, 'SIMPLE', 1, 19.99)"));
        assertEquals(CHECK, e.getSQLState());
    }

    // Agregue aqui los casos de su investigacion.
}
