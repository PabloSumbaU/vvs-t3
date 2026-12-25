package ec.edu.ucuenca.vvs.srh.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Suite escrita a mano para RF-10 v1.1 (tabla de decision y valores limite).
 * Total pagado: 300,00 USD. Check-in: 10/12/2026 a las 14:00.
 */
@DisplayName("RF-10: PoliticaReembolso")
class PoliticaReembolsoTest {

    static final LocalDateTime CHECK_IN = LocalDateTime.of(2026, 12, 10, 14, 0);

    @ParameterizedTest(name = "{0}: cancela {1} -> {2}")
    @CsvSource({
        "PR-01, 2026-12-07T14:00, 300.00",
        "PR-02, 2026-12-08T14:00, 300.00",
        "PR-03, 2026-12-08T14:01, 150.00",
        "PR-04, 2026-12-09T14:00, 150.00",
        "PR-05, 2026-12-09T14:01,   0.00",
        "PR-06, 2026-12-10T16:00,   0.00"
    })
    void reembolsoSegunAnticipacion(String id, LocalDateTime cancelacion, double esperado) {
        assertEquals(esperado,
                PoliticaReembolso.calcularReembolso(300.00, CHECK_IN, cancelacion), 0.001, id);
    }

    @Test
    @DisplayName("PR-07: monto negativo -> ERROR_MONTO")
    void montoNegativo() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> PoliticaReembolso.calcularReembolso(-0.01, CHECK_IN, CHECK_IN.minusDays(3)));
        assertEquals("ERROR_MONTO", e.getMessage());
    }
}
