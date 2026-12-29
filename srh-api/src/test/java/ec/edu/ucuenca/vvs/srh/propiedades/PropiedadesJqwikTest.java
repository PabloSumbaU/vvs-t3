package ec.edu.ucuenca.vvs.srh.propiedades;

import ec.edu.ucuenca.vvs.srh.dominio.CalculadoraReserva;
import ec.edu.ucuenca.vvs.srh.dominio.PoliticaReembolso;
import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PropiedadesJqwikTest {

    private static final LocalDateTime CHECK_IN = LocalDateTime.of(2026, 12, 30, 14, 0);

    // 1. Rango: 0 <= reembolso <= totalPagado
    @Property
    void reembolsoSiempreEnRango(
            @ForAll @DoubleRange(min = 0.0, max = 50000.0) double totalPagado,
            @ForAll @IntRange(min = -24, max = 240) int horasAntes) {
        LocalDateTime cancelacion = CHECK_IN.minusHours(horasAntes);
        double reembolso = PoliticaReembolso.calcularReembolso(totalPagado, CHECK_IN, cancelacion);
        assertTrue(reembolso >= 0.0 && reembolso <= totalPagado + 0.01,
                "Reembolso fuera de rango: " + reembolso + " para total " + totalPagado);
    }

    // 2. Monotonía (PoliticaReembolso): cancelar antes nunca da menos reembolso
    @Property
    void reembolsoEsMonotonoConAnticipacion(
            @ForAll @DoubleRange(min = 1.0, max = 50000.0) double totalPagado,
            @ForAll @IntRange(min = 0, max = 120) int horas1,
            @ForAll @IntRange(min = 0, max = 120) int extraHoras) {
        int horas2 = horas1 + extraHoras;
        double r1 = PoliticaReembolso.calcularReembolso(totalPagado, CHECK_IN, CHECK_IN.minusHours(horas1));
        double r2 = PoliticaReembolso.calcularReembolso(totalPagado, CHECK_IN, CHECK_IN.minusHours(horas2));
        assertTrue(r2 >= r1, "Violación de monotonía: " + r2 + " < " + r1);
    }

    // 3. Monotonía (CalculadoraReserva): más noches con misma tarifa/huéspedes/historial >= total
    @Property
    void totalEsMonotonoConNoches(
            @ForAll @IntRange(min = 1, max = 29) int noches1,
            @ForAll @DoubleRange(min = 20.0, max = 1000.0) double tarifa,
            @ForAll @IntRange(min = 1, max = 4) int huespedes,
            @ForAll @IntRange(min = 0, max = 20) int reservasPrevias) {
        double t1 = CalculadoraReserva.calcularTotalReserva(noches1, tarifa, huespedes, reservasPrevias);
        double t2 = CalculadoraReserva.calcularTotalReserva(noches1 + 1, tarifa, huespedes, reservasPrevias);
        // Al pasar de 6->7 o 13->14 puede bajar por el escalón de descuento, por eso comparamos dentro del mismo tramo
        if (noches1 != 6 && noches1 != 13) {
            assertTrue(t2 >= t1, "Total disminuyó al aumentar noches de " + noches1 + " a " + (noches1 + 1));
        }
    }

    // 4. Metamórfica (CalculadoraReserva): en noches 1..3 (sin descuento por estancia), duplicar noches duplica el total
    @Property
    void duplicarNochesSinDescuentoDuplicaTotal(
            @ForAll @IntRange(min = 1, max = 3) int noches,
            @ForAll @DoubleRange(min = 20.0, max = 1000.0) double tarifa,
            @ForAll @IntRange(min = 1, max = 4) int huespedes,
            @ForAll @IntRange(min = 0, max = 4) int reservasPrevias) {
        double t1 = CalculadoraReserva.calcularTotalReserva(noches, tarifa, huespedes, reservasPrevias);
        double t2 = CalculadoraReserva.calcularTotalReserva(noches * 2, tarifa, huespedes, reservasPrevias);
        assertEquals(t1 * 2.0, t2, 0.02, "No se cumple relación metamórfica 2x");
    }
}