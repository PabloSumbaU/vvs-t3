package ec.edu.ucuenca.vvs.srh.integracion;

import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.dominio.EstadoReserva;
import ec.edu.ucuenca.vvs.srh.dominio.Reserva;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioPagos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Par ServicioPagos - PoliticaReembolso")
class PagosPoliticaTest {

    private static Clock relojEn(LocalDateTime momento) {
        ZoneId zona = ZoneId.systemDefault();
        return Clock.fixed(momento.atZone(zona).toInstant(), zona);
    }

    /** Reserva pagada de 300,00 USD con check-in el 10/12/2026 a las 14:00. */
    @ParameterizedTest(name = "{0}: cancela {1} -> {2}")
    @CsvSource({
        "PI-08, 2026-12-07T14:00, 300.00",
        "PI-09, 2026-12-08T14:00, 300.00",
        "PI-10, 2026-12-09T14:00, 150.00",
        "PI-11, 2026-12-09T14:01,   0.00"
    })
    void reembolsoSegunAnticipacion(String id, LocalDateTime cancelacion, double esperado) {
        ServicioPagos pagos = new ServicioPagos(new RepositorioReservas(), new PasarelaEspia(),
                (correo, mensaje) -> { }, relojEn(cancelacion));
        Reserva r = new Reserva(102, "Ana Vera", "ana@correo.ec",
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13), 2, 300.00);
        r.setEstado(EstadoReserva.PAGADA);
        r.setTarjeta("4111111111111111");

        pagos.reembolsar(r);

        assertEquals(esperado, r.getReembolso(), 0.001, id);
    }
}
