package ec.edu.ucuenca.vvs.srh.integracion;

import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.dominio.EstadoReserva;
import ec.edu.ucuenca.vvs.srh.dominio.Reserva;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioPagos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Par ServicioPagos - PasarelaPagos")
class PagosPasarelaTest {

    private final PasarelaEspia pasarela = new PasarelaEspia();
    private final ServicioPagos pagos = new ServicioPagos(new RepositorioReservas(),
            pasarela, (correo, mensaje) -> { }, Clock.systemDefaultZone());

    private static Reserva confirmada(double total) {
        Reserva r = new Reserva(102, "Ana Vera", "ana@correo.ec",
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13), 2, total);
        r.setEstado(EstadoReserva.CONFIRMADA);
        return r;
    }

    @Test
    @DisplayName("PI-01: un total de 345,00 USD se cobra como 34500 centavos")
    void montoEnteroSeEnviaEnCentavos() {
        Reserva r = confirmada(345.00);

        pagos.pagar(r, "4111111111111111");

        assertEquals(List.of(34500L), pasarela.cobros);
        assertEquals(EstadoReserva.PAGADA, r.getEstado());
    }

    @Test
    @DisplayName("PI-02: un total de 551,93 USD se cobra como 55193 centavos")
    void montoConCentavosSeEnviaExacto() {
        pagos.pagar(confirmada(551.93), "4111111111111111");

        assertEquals(List.of(55193L), pasarela.cobros);
    }

    @Test
    @DisplayName("PI-03: si la pasarela rechaza, la reserva sigue confirmada")
    void rechazoNoCambiaElEstado() {
        pasarela.aprobar = false;
        Reserva r = confirmada(345.00);

        pagos.pagar(r, "4111111111110002");

        assertEquals(EstadoReserva.CONFIRMADA, r.getEstado());
        assertEquals(1, r.getIntentosFallidos());
    }
}
