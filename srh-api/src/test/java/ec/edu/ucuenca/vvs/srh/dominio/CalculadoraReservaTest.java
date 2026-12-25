package ec.edu.ucuenca.vvs.srh.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Suite escrita a mano para RF-08 v1.1 (particiones y valores limite).
 * Es la linea base con la que se comparan las pruebas generadas y la mutacion en el T3.
 */
@DisplayName("RF-08: CalculadoraReserva")
class CalculadoraReservaTest {

    @ParameterizedTest(name = "{0}: ({1}, {2}, {3}, {4}) -> {5}")
    @CsvSource({
        "CR-01,  3,  100.00, 2, 0,   345.00",
        "CR-02, 10,  100.00, 3, 6,  1190.25",
        "CR-03, 20,  100.00, 1, 2,  2070.00",
        "CR-04,  8,  100.00, 3, 6,   952.20",
        "CR-05,  1,   20.00, 1, 0,    23.00",
        "CR-06,  6,  100.00, 2, 4,   690.00",
        "CR-07,  7,  100.00, 2, 4,   764.75",
        "CR-08, 13,  100.00, 2, 4,  1420.25",
        "CR-09, 14,  100.00, 2, 4,  1449.00",
        "CR-10,  7,  100.00, 2, 5,   724.50",
        "CR-11, 14,  100.00, 2, 5,  1368.50",
        "CR-12,  3,  100.00, 3, 0,   396.75",
        "CR-13,  3,  100.00, 4, 0,   448.50",
        "CR-14, 30, 1000.00, 4, 5, 30204.75"
    })
    void entradasValidas(String id, int noches, double tarifa, int huespedes,
                         int previas, double esperado) {
        assertEquals(esperado,
                CalculadoraReserva.calcularTotalReserva(noches, tarifa, huespedes, previas),
                0.001, id);
    }

    @ParameterizedTest(name = "{0}: ({1}, {2}, {3}, {4}) -> {5}")
    @CsvSource({
        "CR-15,  0,  100.00, 2,  0, ERROR_NOCHES",
        "CR-16, 31,  100.00, 2,  0, ERROR_NOCHES",
        "CR-17,  3,   19.99, 2,  0, ERROR_TARIFA",
        "CR-18,  3, 1000.01, 2,  0, ERROR_TARIFA",
        "CR-19,  3,     NaN, 2,  0, ERROR_TARIFA",
        "CR-20,  3,  100.00, 0,  0, ERROR_HUESPEDES",
        "CR-21,  3,  100.00, 5,  0, ERROR_HUESPEDES",
        "CR-22,  3,  100.00, 2, -1, ERROR_HISTORIAL"
    })
    void entradasInvalidas(String id, int noches, double tarifa, int huespedes,
                           int previas, String codigo) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> CalculadoraReserva.calcularTotalReserva(noches, tarifa, huespedes, previas),
                id);
        assertEquals(codigo, e.getMessage(), id);
    }
}
