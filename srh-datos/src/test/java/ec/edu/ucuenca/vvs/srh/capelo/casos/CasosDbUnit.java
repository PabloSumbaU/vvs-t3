package ec.edu.ucuenca.vvs.srh.capelo.casos;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ec.edu.ucuenca.vvs.srh.capelo.motor.Motor;

/** Los mismos casos, con los datos en XML, y dos comparaciones de la tabla completa. */
abstract class CasosDbUnit extends CasosEsquema {

    protected CasosDbUnit(Motor motor) {
        super(motor);
    }

    @Override
    protected void cargarDatos() throws Exception {
        ApoyoDbUnit.cargar(motor, bd, "partida.xml");
    }

    @Test
    @DisplayName("DU-01: tras una reserva valida la tabla es igual al XML esperado")
    void tablaDespuesDeReservar() throws Exception {
        reservar(bd, 2, 103, "2027-03-10", "2027-03-13", "CREADA");
        ApoyoDbUnit.compararReserva(motor, bd, "esperado-reserva-valida.xml");
    }

    @Test
    @DisplayName("DU-02: tras un rechazo del trigger la tabla no cambia")
    void tablaDespuesDeUnRechazo() throws Exception {
        assertThrows(SQLException.class,
                () -> reservar(bd, 2, 102, "2027-03-12", "2027-03-15", "CREADA"));
        ApoyoDbUnit.compararReserva(motor, bd, "partida.xml");
    }
}
