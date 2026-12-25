package ec.edu.ucuenca.vvs.srh.dobles;

import ec.edu.ucuenca.vvs.srh.datos.RepositorioHabitaciones;
import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.dominio.EstadoReserva;
import ec.edu.ucuenca.vvs.srh.dominio.Reserva;
import ec.edu.ucuenca.vvs.srh.externo.Notificador;
import ec.edu.ucuenca.vvs.srh.externo.PasarelaPagos;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioDisponibilidad;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioPagos;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioReservas;
import org.easymock.EasyMockExtension;
import org.easymock.Mock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.easymock.EasyMock.anyString;
import static org.easymock.EasyMock.contains;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Escenario comun de dobles de prueba (DP-01 a DP-04) con EasyMock.
 * Cada prueba graba las llamadas esperadas, pasa a reproduccion (replay) y verifica.
 */
@ExtendWith(EasyMockExtension.class)
@DisplayName("ServicioPagos con EasyMock")
class PagosEasyMockTest {

    private static final String APROBADA = "4111111111111111";
    private static final String RECHAZADA = "4111111111110002";
    private static final String CORREO = "ana@correo.ec";

    /** Fecha fija, mas de 48 h antes del check-in: corresponde un reembolso del 100 %. */
    private static final Clock RELOJ =
            Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);

    @Mock
    private PasarelaPagos pasarela;
    @Mock
    private Notificador notificador;

    private RepositorioReservas repositorio;
    private ServicioPagos pagos;
    private Reserva reserva;

    @BeforeEach
    void reservaConfirmadaDe345() {
        repositorio = new RepositorioReservas();
        pagos = new ServicioPagos(repositorio, pasarela, notificador, RELOJ);
        reserva = new Reserva(102, "Ana Vera", CORREO,
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13), 2, 345.00);
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        repositorio.guardar(reserva);
    }

    @Test
    @DisplayName("DP-01: pago aprobado, queda PAGADA y se envia un correo")
    void pagoAprobado() {
        expect(pasarela.cobrar(APROBADA, 34500L)).andReturn(true);
        notificador.enviar(CORREO, "Pago recibido de la reserva 1");
        replay(pasarela, notificador);

        pagos.pagar(reserva, APROBADA);

        assertEquals(EstadoReserva.PAGADA, reserva.getEstado());
        verify(pasarela, notificador);
    }

    /** No se graba ningun correo: si el servicio enviara uno, la prueba fallaria. */
    @Test
    @DisplayName("DP-02: pago rechazado, sigue CONFIRMADA y no se envia correo")
    void pagoRechazado() {
        expect(pasarela.cobrar(RECHAZADA, 34500L)).andReturn(false);
        replay(pasarela, notificador);

        pagos.pagar(reserva, RECHAZADA);

        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(1, reserva.getIntentosFallidos());
        verify(pasarela, notificador);
    }

    /** Comportamiento actual: el error se propaga y no cuenta como intento fallido. */
    @Test
    @DisplayName("DP-03: la pasarela no responde, sigue CONFIRMADA y no se envia correo")
    void pasarelaNoResponde() {
        expect(pasarela.cobrar(APROBADA, 34500L))
                .andThrow(new IllegalStateException("PASARELA_NO_RESPONDE"));
        replay(pasarela, notificador);

        assertThrows(IllegalStateException.class, () -> pagos.pagar(reserva, APROBADA));

        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(0, reserva.getIntentosFallidos());
        verify(pasarela, notificador);
    }

    /** Comportamiento actual: se cobro, pero quien llama recibe un error. */
    @Test
    @DisplayName("DP-04a: el correo falla al pagar, el cobro ya se hizo")
    void correoFallaAlPagar() {
        expect(pasarela.cobrar(APROBADA, 34500L)).andReturn(true);
        notificador.enviar(anyString(), anyString());
        expectLastCall().andThrow(new IllegalStateException("CORREO_CAIDO"));
        replay(pasarela, notificador);

        assertThrows(IllegalStateException.class, () -> pagos.pagar(reserva, APROBADA));

        assertEquals(EstadoReserva.PAGADA, reserva.getEstado());
        verify(pasarela, notificador);
    }

    /**
     * HALLAZGO. La prueba pasa porque documenta el defecto actual: lo correcto
     * seria un solo reembolso. Con once() en lugar de times(2), la prueba falla.
     */
    @Test
    @DisplayName("DP-04b (defecto): el correo falla al cancelar y se reembolsa dos veces")
    void correoFallaAlCancelar() {
        reserva.setEstado(EstadoReserva.PAGADA);
        reserva.setTarjeta(APROBADA);
        pasarela.reembolsar(APROBADA, 34500L);
        expectLastCall().times(2);
        notificador.enviar(anyString(), contains("cancelada"));
        expectLastCall().andThrow(new IllegalStateException("CORREO_CAIDO")).times(2);
        replay(pasarela, notificador);
        var reservas = new ServicioReservas(repositorio,
                new ServicioDisponibilidad(new RepositorioHabitaciones(), repositorio),
                pagos, notificador);

        assertThrows(IllegalStateException.class, () -> reservas.cancelar(reserva.getId()));
        assertEquals(EstadoReserva.PAGADA, reserva.getEstado());
        assertThrows(IllegalStateException.class, () -> reservas.cancelar(reserva.getId()));

        verify(pasarela, notificador);
    }
}
