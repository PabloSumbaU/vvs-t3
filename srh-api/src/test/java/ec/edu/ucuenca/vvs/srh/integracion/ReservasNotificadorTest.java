package ec.edu.ucuenca.vvs.srh.integracion;

import ec.edu.ucuenca.vvs.srh.datos.RepositorioHabitaciones;
import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.dominio.Reserva;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioDisponibilidad;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioPagos;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioReservas;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Par ServicioReservas - Notificador")
class ReservasNotificadorTest {

    @Test
    @DisplayName("PI-12: la confirmacion se envia al correo del cliente")
    void confirmacionAlCorreo() {
        List<String> destinatarios = new ArrayList<>();
        var repositorio = new RepositorioReservas();
        var disponibilidad = new ServicioDisponibilidad(new RepositorioHabitaciones(), repositorio);
        var pagos = new ServicioPagos(repositorio, new PasarelaEspia(),
                (correo, mensaje) -> { }, Clock.systemDefaultZone());
        var servicio = new ServicioReservas(repositorio, disponibilidad, pagos,
                (correo, mensaje) -> destinatarios.add(correo));
        Reserva r = servicio.crear(102, "Ana Vera", "ana@correo.ec",
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13), 2);

        servicio.confirmar(r.getId());

        assertEquals(List.of("ana@correo.ec"), destinatarios);
    }
}
