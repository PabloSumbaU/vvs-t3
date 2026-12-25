package ec.edu.ucuenca.vvs.srh.integracion;

import ec.edu.ucuenca.vvs.srh.datos.RepositorioHabitaciones;
import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.dominio.EstadoReserva;
import ec.edu.ucuenca.vvs.srh.dominio.Reserva;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioDisponibilidad;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Los dos componentes son los reales: no hace falta ningun doble. */
@DisplayName("Par ServicioDisponibilidad - RepositorioReservas")
class DisponibilidadReservasTest {

    private RepositorioReservas repositorio;
    private ServicioDisponibilidad disponibilidad;
    private Reserva existente;

    private static LocalDate dic(int dia) {
        return LocalDate.of(2026, 12, dia);
    }

    @BeforeEach
    void reservaDel10Al13() {
        repositorio = new RepositorioReservas();
        disponibilidad = new ServicioDisponibilidad(new RepositorioHabitaciones(), repositorio);
        existente = repositorio.guardar(new Reserva(102, "Ana Vera", "ana@correo.ec",
                dic(10), dic(13), 2, 345.00));
    }

    @Test
    @DisplayName("PI-04: una estancia superpuesta no esta disponible")
    void superpuesta() {
        assertFalse(disponibilidad.estaDisponible(102, dic(12), dic(15)));
    }

    @Test
    @DisplayName("PI-05: se puede llegar el dia en que otra reserva sale")
    void llegarElDiaDeSalida() {
        assertTrue(disponibilidad.estaDisponible(102, dic(13), dic(15)));
    }

    @Test
    @DisplayName("PI-06: se puede salir el dia en que otra reserva llega")
    void salirElDiaDeLlegada() {
        assertTrue(disponibilidad.estaDisponible(102, dic(8), dic(10)));
    }

    @Test
    @DisplayName("PI-07: una reserva cancelada libera la habitacion")
    void canceladaLibera() {
        existente.setEstado(EstadoReserva.CANCELADA);

        assertTrue(disponibilidad.estaDisponible(102, dic(10), dic(13)));
    }
}
