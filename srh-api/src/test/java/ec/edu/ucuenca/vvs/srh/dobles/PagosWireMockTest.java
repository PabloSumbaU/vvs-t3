package ec.edu.ucuenca.vvs.srh.dobles;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.matching.RequestPatternBuilder;
import ec.edu.ucuenca.vvs.srh.datos.RepositorioHabitaciones;
import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.dominio.EstadoReserva;
import ec.edu.ucuenca.vvs.srh.dominio.Reserva;
import ec.edu.ucuenca.vvs.srh.externo.Notificador;
import ec.edu.ucuenca.vvs.srh.externo.PasarelaPagosHttp;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioDisponibilidad;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioPagos;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioReservas;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Escenario comun de dobles de prueba (DP-01 a DP-04) con WireMock.
 * WireMock reemplaza al servidor de la pasarela, y PasarelaPagosHttp le habla por HTTP.
 * El Notificador no usa HTTP: su doble se escribe a mano.
 */
@DisplayName("ServicioPagos con WireMock")
class PagosWireMockTest {

    private static final String APROBADA = "4111111111111111";
    private static final String RECHAZADA = "4111111111110002";
    private static final String CORREO = "ana@correo.ec";

    /** Plazo amplio para que una maquina lenta no corte los casos normales. */
    private static final Duration PLAZO = Duration.ofSeconds(10);
    /** Solo DP-03: la demora simulada supera este plazo. */
    private static final Duration PLAZO_CORTO = Duration.ofSeconds(1);
    private static final int DEMORA_MS = 3000;

    /** Fecha fija, mas de 48 h antes del check-in: corresponde un reembolso del 100 %. */
    private static final Clock RELOJ =
            Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);

    @RegisterExtension
    static final WireMockExtension servidor = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort()).build();

    private final List<String> correos = new ArrayList<>();
    private final Notificador correoFunciona = (correo, mensaje) -> correos.add(correo + ": " + mensaje);
    private final Notificador correoCaido = (correo, mensaje) -> {
        throw new IllegalStateException("CORREO_CAIDO");
    };

    private RepositorioReservas repositorio;
    private Reserva reserva;

    /** La primera peticion es la mas lenta: se hace antes de las pruebas. */
    @BeforeAll
    static void calentarServidor() {
        servidor.stubFor(post("/cobros").willReturn(ok()));
        new PasarelaPagosHttp(servidor.baseUrl(), PLAZO).cobrar(APROBADA, 1);
    }

    @BeforeEach
    void reservaConfirmadaDe345() {
        repositorio = new RepositorioReservas();
        reserva = new Reserva(102, "Ana Vera", CORREO,
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13), 2, 345.00);
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        repositorio.guardar(reserva);
    }

    private ServicioPagos pagosCon(Notificador notificador) {
        return pagosCon(notificador, PLAZO);
    }

    private ServicioPagos pagosCon(Notificador notificador, Duration plazo) {
        return new ServicioPagos(repositorio,
                new PasarelaPagosHttp(servidor.baseUrl(), plazo), notificador, RELOJ);
    }

    /** Peticion que debio recibir el servidor: ruta, tarjeta y monto de 345,00 USD. */
    private static RequestPatternBuilder peticion(String ruta, String tarjeta) {
        return postRequestedFor(urlEqualTo(ruta)).withRequestBody(
                equalToJson("{\"tarjeta\":\"" + tarjeta + "\",\"centavos\":34500}"));
    }

    @Test
    @DisplayName("DP-01: pago aprobado, queda PAGADA y se envia un correo")
    void pagoAprobado() {
        servidor.stubFor(post("/cobros").willReturn(ok()));

        pagosCon(correoFunciona).pagar(reserva, APROBADA);

        assertEquals(EstadoReserva.PAGADA, reserva.getEstado());
        servidor.verify(1, peticion("/cobros", APROBADA));
        assertEquals(List.of(CORREO + ": Pago recibido de la reserva 1"), correos);
    }

    @Test
    @DisplayName("DP-02: pago rechazado, sigue CONFIRMADA y no se envia correo")
    void pagoRechazado() {
        servidor.stubFor(post("/cobros").willReturn(aResponse().withStatus(402)));

        pagosCon(correoFunciona).pagar(reserva, RECHAZADA);

        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(1, reserva.getIntentosFallidos());
        servidor.verify(1, peticion("/cobros", RECHAZADA));
        assertEquals(List.of(), correos);
    }

    /**
     * Comportamiento actual: el error se propaga y no cuenta como intento fallido.
     * La peticion si llego al servidor: la pasarela pudo haber cobrado.
     */
    @Test
    @DisplayName("DP-03: la pasarela no responde, sigue CONFIRMADA y no se envia correo")
    void pasarelaNoResponde() {
        servidor.stubFor(post("/cobros").willReturn(ok().withFixedDelay(DEMORA_MS)));

        var error = assertThrows(IllegalStateException.class,
                () -> pagosCon(correoFunciona, PLAZO_CORTO).pagar(reserva, APROBADA));

        assertEquals("PASARELA_NO_RESPONDE", error.getMessage());
        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(0, reserva.getIntentosFallidos());
        servidor.verify(1, peticion("/cobros", APROBADA));
        assertEquals(List.of(), correos);
    }

    /** Comportamiento actual: se cobro, pero quien llama recibe un error. */
    @Test
    @DisplayName("DP-04a: el correo falla al pagar, el cobro ya se hizo")
    void correoFallaAlPagar() {
        servidor.stubFor(post("/cobros").willReturn(ok()));

        assertThrows(IllegalStateException.class,
                () -> pagosCon(correoCaido).pagar(reserva, APROBADA));

        assertEquals(EstadoReserva.PAGADA, reserva.getEstado());
        servidor.verify(1, peticion("/cobros", APROBADA));
    }

    /**
     * HALLAZGO. La prueba pasa porque documenta el defecto actual: lo correcto
     * seria un solo reembolso. Con verify(1, ...) en lugar de verify(2, ...), falla.
     */
    @Test
    @DisplayName("DP-04b (defecto): el correo falla al cancelar y se reembolsa dos veces")
    void correoFallaAlCancelar() {
        reserva.setEstado(EstadoReserva.PAGADA);
        reserva.setTarjeta(APROBADA);
        servidor.stubFor(post("/reembolsos").willReturn(ok()));
        var reservas = new ServicioReservas(repositorio,
                new ServicioDisponibilidad(new RepositorioHabitaciones(), repositorio),
                pagosCon(correoCaido), correoCaido);

        assertThrows(IllegalStateException.class, () -> reservas.cancelar(reserva.getId()));
        assertEquals(EstadoReserva.PAGADA, reserva.getEstado());
        assertThrows(IllegalStateException.class, () -> reservas.cancelar(reserva.getId()));

        servidor.verify(2, peticion("/reembolsos", APROBADA));
    }
}
