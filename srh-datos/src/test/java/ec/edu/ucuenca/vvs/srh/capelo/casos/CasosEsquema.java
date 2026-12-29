package ec.edu.ucuenca.vvs.srh.capelo.casos;

import static ec.edu.ucuenca.vvs.srh.BaseDatos.ejecutar;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import ec.edu.ucuenca.vvs.srh.capelo.motor.Motor;

/**
 * Escenario comun de la categoria Bases de datos. Cada subclase lo ejecuta en un motor.
 * Datos de partida: habitaciones 102 y 103, un cliente y la reserva 1 (102, del 10 al 13).
 *
 * BD-xx: el esquema hace lo que debe.
 * H-xx: hallazgos. La prueba pasa porque documenta lo que el esquema HACE hoy, que no es lo
 * que la regla de negocio pide. Si se corrige el esquema, estas pruebas deben fallar.
 */
abstract class CasosEsquema {

    protected final Motor motor;
    protected Connection bd;

    protected CasosEsquema(Motor motor) {
        this.motor = motor;
    }

    @BeforeEach
    void prepararBase() throws Exception {
        motor.crearEsquema();
        bd = motor.conectar();
        cargarDatos();
    }

    @AfterEach
    void cerrarBase() throws SQLException {
        if (bd != null) {
            bd.close();
        }
    }

    /** Preparacion con INSERT. Las clases de DbUnit la reemplazan por un archivo XML. */
    protected void cargarDatos() throws Exception {
        ejecutar(bd, "INSERT INTO habitacion VALUES (102, 'DOBLE', 2, 100.00), (103, 'DOBLE', 2, 79.99)");
        ejecutar(bd, "INSERT INTO cliente (id, nombre, correo) VALUES (1, 'Ana Vera', 'ana@correo.ec')");
        reservar(bd, 1, 102, "2027-03-10", "2027-03-13", "CONFIRMADA");
    }

    protected static int reservar(Connection c, int id, int habitacion, String llegada, String salida,
                                  String estado) throws SQLException {
        return ejecutar(c, "INSERT INTO reserva VALUES (" + id + ", " + habitacion + ", 1, DATE '"
                + llegada + "', DATE '" + salida + "', '" + estado + "')");
    }

    private static void rechaza(String sqlstate, Executable accion) {
        SQLException e = assertThrows(SQLException.class, accion);
        assertEquals(sqlstate, e.getSQLState(), e.getMessage());
    }

    /** Pares de reservas activas de la misma habitacion que comparten al menos una noche. */
    private int paresSuperpuestos() throws SQLException {
        try (Statement s = bd.createStatement(); ResultSet r = s.executeQuery(
                "SELECT COUNT(*) FROM reserva a JOIN reserva b ON a.habitacion = b.habitacion AND a.id < b.id "
                        + "WHERE a.estado <> 'CANCELADA' AND b.estado <> 'CANCELADA' "
                        + "AND a.llegada < b.salida AND b.llegada < a.salida")) {
            r.next();
            return r.getInt(1);
        }
    }

    // ---- Restricciones ----

    @Test
    @DisplayName("BD-01: reserva valida -> se guarda una fila")
    void reservaValida() throws SQLException {
        assertEquals(1, reservar(bd, 2, 103, "2027-03-10", "2027-03-13", "CREADA"));
    }

    @Test
    @DisplayName("BD-02: tarifa 19,99 -> la rechaza el CHECK")
    void tarifaBajoElMinimo() {
        rechaza(motor.check(), () -> ejecutar(bd, "INSERT INTO habitacion VALUES (104, 'SIMPLE', 1, 19.99)"));
    }

    @Test
    @DisplayName("BD-03: tarifas 20,00 y 1000,00 -> se aceptan los limites")
    void tarifasEnElLimite() throws SQLException {
        assertEquals(2, ejecutar(bd,
                "INSERT INTO habitacion VALUES (104, 'SIMPLE', 1, 20.00), (105, 'SIMPLE', 1, 1000.00)"));
    }

    @Test
    @DisplayName("BD-04: tarifa 1000,01 -> la rechaza el CHECK")
    void tarifaSobreElMaximo() {
        rechaza(motor.check(), () -> ejecutar(bd, "INSERT INTO habitacion VALUES (104, 'SIMPLE', 1, 1000.01)"));
    }

    @Test
    @DisplayName("BD-05: habitacion sin tipo -> la rechaza NOT NULL")
    void tipoNulo() {
        rechaza(motor.nulo(), () -> ejecutar(bd, "INSERT INTO habitacion VALUES (104, NULL, 1, 50.00)"));
    }

    @Test
    @DisplayName("BD-06: correo repetido -> lo rechaza UNIQUE")
    void correoRepetido() {
        rechaza(motor.repetido(), () -> ejecutar(bd,
                "INSERT INTO cliente (id, nombre, correo) VALUES (2, 'Otra Ana', 'ana@correo.ec')"));
    }

    @Test
    @DisplayName("BD-07: reserva de una habitacion que no existe -> la rechaza la FK")
    void habitacionInexistente() {
        rechaza(motor.hijoSinPadre(), () -> reservar(bd, 2, 999, "2027-03-10", "2027-03-13", "CREADA"));
    }

    @Test
    @DisplayName("BD-08: borrar una habitacion con reservas -> lo rechaza la FK")
    void borrarHabitacionConReservas() {
        rechaza(motor.padreConHijos(), () -> ejecutar(bd, "DELETE FROM habitacion WHERE numero = 102"));
    }

    @Test
    @DisplayName("BD-09: salida anterior a la llegada -> la rechaza el CHECK")
    void salidaAntesDeLlegada() {
        rechaza(motor.check(), () -> reservar(bd, 2, 103, "2027-03-10", "2027-03-09", "CREADA"));
    }

    // ---- Trigger ----

    @Test
    @DisplayName("BD-10: del 12 al 15 se superpone -> la rechaza el trigger")
    void superpuesta() {
        SQLException e = assertThrows(SQLException.class,
                () -> reservar(bd, 2, 102, "2027-03-12", "2027-03-15", "CREADA"));
        assertEquals("45000", e.getSQLState());
        assertTrue(e.getMessage().contains("SOLAPAMIENTO"));
    }

    @Test
    @DisplayName("BD-11: llegar el 13, dia en que otra sale -> se acepta")
    void contigua() throws SQLException {
        assertEquals(1, reservar(bd, 2, 102, "2027-03-13", "2027-03-15", "CREADA"));
    }

    @Test
    @DisplayName("BD-12: una CANCELADA no ocupa fechas -> se acepta")
    void canceladaEncima() throws SQLException {
        assertEquals(1, reservar(bd, 2, 102, "2027-03-11", "2027-03-12", "CANCELADA"));
    }

    // ---- Diferencia entre motores ----

    @Test
    @DisplayName("BD-13: tras un rechazo dentro de una transaccion, H2 sigue y PostgreSQL la anula (25P02)")
    void continuarTrasUnRechazo() throws SQLException {
        bd.setAutoCommit(false);
        rechaza(motor.check(), () -> reservar(bd, 2, 103, "2027-03-10", "2027-03-09", "CREADA"));
        if (motor.unErrorAnulaLaTransaccion()) {
            rechaza("25P02", () -> reservar(bd, 3, 103, "2027-03-10", "2027-03-13", "CREADA"));
            bd.rollback();
        } else {
            assertEquals(1, reservar(bd, 3, 103, "2027-03-10", "2027-03-13", "CREADA"));
            bd.commit();
        }
    }

    // ---- Hallazgos: el esquema acepta lo que no debe ----

    @Test
    @DisplayName("H-01: acepta una habitacion sin tarifa (CHECK no rechaza NULL)")
    void hallazgoTarifaNula() throws SQLException {
        assertEquals(1, ejecutar(bd, "INSERT INTO habitacion VALUES (104, 'SIMPLE', 1, NULL)"));
    }

    @Test
    @DisplayName("H-02: acepta una reserva de cero noches")
    void hallazgoCeroNoches() throws SQLException {
        assertEquals(1, reservar(bd, 2, 103, "2027-03-10", "2027-03-10", "CREADA"));
    }

    @Test
    @DisplayName("H-03: reactivar una CANCELADA con UPDATE deja dos reservas superpuestas")
    void hallazgoReactivar() throws SQLException {
        reservar(bd, 2, 102, "2027-03-11", "2027-03-12", "CANCELADA");
        ejecutar(bd, "UPDATE reserva SET estado = 'CREADA' WHERE id = 2");
        assertEquals(1, paresSuperpuestos());
    }

    @Test
    @DisplayName("H-04: mover las fechas con UPDATE deja dos reservas superpuestas")
    void hallazgoMoverFechas() throws SQLException {
        reservar(bd, 2, 102, "2027-03-13", "2027-03-15", "CREADA");
        ejecutar(bd, "UPDATE reserva SET llegada = DATE '2027-03-11' WHERE id = 2");
        assertEquals(1, paresSuperpuestos());
    }

    @Test
    @DisplayName("H-05: dos transacciones a la vez guardan reservas superpuestas")
    void hallazgoConcurrencia() throws SQLException {
        try (Connection a = motor.conectar(); Connection b = motor.conectar()) {
            a.setAutoCommit(false);
            b.setAutoCommit(false);
            reservar(a, 2, 103, "2027-06-10", "2027-06-13", "CREADA");
            // El trigger de b no ve la fila de a, que aun no se confirma
            reservar(b, 3, 103, "2027-06-11", "2027-06-12", "CREADA");
            a.commit();
            b.commit();
        }
        assertEquals(1, paresSuperpuestos());
    }
}
