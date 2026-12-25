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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Escenario comun de dobles de prueba (DP-01 a DP-04) con Mockito. */
@ExtendWith(MockitoExtension.class)
@DisplayName("ServicioPagos con Mockito")
class PagosMockitoTest {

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
        when(pasarela.cobrar(APROBADA, 34500L)).thenReturn(true);

        pagos.pagar(reserva, APROBADA);

        assertEquals(EstadoReserva.PAGADA, reserva.getEstado());
        verify(pasarela).cobrar(APROBADA, 34500L);
        verify(notificador).enviar(CORREO, "Pago recibido de la reserva 1");
    }

    @Test
    @DisplayName("DP-02: pago rechazado, sigue CONFIRMADA y no se envia correo")
    void pagoRechazado() {
        when(pasarela.cobrar(RECHAZADA, 34500L)).thenReturn(false);

        pagos.pagar(reserva, RECHAZADA);

        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(1, reserva.getIntentosFallidos());
        verify(pasarela).cobrar(RECHAZADA, 34500L);
        verifyNoInteractions(notificador);
    }

    /** Comportamiento actual: el error se propaga y no cuenta como intento fallido. */
    @Test
    @DisplayName("DP-03: la pasarela no responde, sigue CONFIRMADA y no se envia correo")
    void pasarelaNoResponde() {
        when(pasarela.cobrar(APROBADA, 34500L))
                .thenThrow(new IllegalStateException("PASARELA_NO_RESPONDE"));

        assertThrows(IllegalStateException.class, () -> pagos.pagar(reserva, APROBADA));

        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(0, reserva.getIntentosFallidos());
        verify(pasarela).cobrar(APROBADA, 34500L);
        verifyNoInteractions(notificador);
    }

    /** Comportamiento actual: se cobro, pero quien llama recibe un error. */
    @Test
    @DisplayName("DP-04a: el correo falla al pagar, el cobro ya se hizo")
    void correoFallaAlPagar() {
        when(pasarela.cobrar(APROBADA, 34500L)).thenReturn(true);
        doThrow(new IllegalStateException("CORREO_CAIDO"))
                .when(notificador).enviar(anyString(), anyString());

        assertThrows(IllegalStateException.class, () -> pagos.pagar(reserva, APROBADA));

        assertEquals(EstadoReserva.PAGADA, reserva.getEstado());
        verify(pasarela).cobrar(APROBADA, 34500L);
    }

    /**
     * HALLAZGO. La prueba pasa porque documenta el defecto actual: lo correcto
     * seria un solo reembolso. Si se corrige el servicio, debe cambiarse a times(1).
     */
    @Test
    @DisplayName("DP-04b (defecto): el correo falla al cancelar y se reembolsa dos veces")
    void correoFallaAlCancelar() {
        reserva.setEstado(EstadoReserva.PAGADA);
        reserva.setTarjeta(APROBADA);
        doThrow(new IllegalStateException("CORREO_CAIDO"))
                .when(notificador).enviar(anyString(), contains("cancelada"));
        var reservas = new ServicioReservas(repositorio,
                new ServicioDisponibilidad(new RepositorioHabitaciones(), repositorio),
                pagos, notificador);

        assertThrows(IllegalStateException.class, () -> reservas.cancelar(reserva.getId()));
        assertEquals(EstadoReserva.PAGADA, reserva.getEstado());
        assertThrows(IllegalStateException.class, () -> reservas.cancelar(reserva.getId()));

        verify(pasarela, times(2)).reembolsar(APROBADA, 34500L);
    }
}
