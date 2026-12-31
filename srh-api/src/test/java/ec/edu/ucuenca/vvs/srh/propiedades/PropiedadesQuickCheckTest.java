package ec.edu.ucuenca.vvs.srh.propiedades;

import com.pholser.junit.quickcheck.Property;
import com.pholser.junit.quickcheck.generator.InRange;
import com.pholser.junit.quickcheck.runner.JUnitQuickcheck;
import ec.edu.ucuenca.vvs.srh.dominio.CalculadoraReserva;
import ec.edu.ucuenca.vvs.srh.dominio.PoliticaReembolso;
import org.junit.runner.RunWith;

import java.time.LocalDateTime;

import static org.junit.Assert.*;

@RunWith(JUnitQuickcheck.class)
public class PropiedadesQuickCheckTest {

    private static final LocalDateTime CHECK_IN = LocalDateTime.of(2026, 12, 30, 14, 0);

    @Property
    public void reembolsoSiempreEnRango(
            @InRange(minDouble = 0.0, maxDouble = 50000.0) double totalPagado,
            @InRange(minInt = -24, maxInt = 240) int horasAntes) {
        double reembolso = PoliticaReembolso.calcularReembolso(totalPagado, CHECK_IN, CHECK_IN.minusHours(horasAntes));
        assertTrue(reembolso >= 0.0 && reembolso <= totalPagado + 0.01);
    }

    @Property
    public void reembolsoEsMonotonoConAnticipacion(
            @InRange(minDouble = 1.0, maxDouble = 50000.0) double totalPagado,
            @InRange(minInt = 0, maxInt = 120) int horas1,
            @InRange(minInt = 0, maxInt = 120) int extraHoras) {
        double r1 = PoliticaReembolso.calcularReembolso(totalPagado, CHECK_IN, CHECK_IN.minusHours(horas1));
        double r2 = PoliticaReembolso.calcularReembolso(totalPagado, CHECK_IN, CHECK_IN.minusHours(horas1 + extraHoras));
        assertTrue(r2 >= r1);
    }

    @Property
    public void totalEsMonotonoConNoches(
            @InRange(minInt = 1, maxInt = 29) int noches1,
            @InRange(minDouble = 20.0, maxDouble = 1000.0) double tarifa,
            @InRange(minInt = 1, maxInt = 4) int huespedes,
            @InRange(minInt = 0, maxInt = 20) int reservasPrevias) {
        double t1 = CalculadoraReserva.calcularTotalReserva(noches1, tarifa, huespedes, reservasPrevias);
        double t2 = CalculadoraReserva.calcularTotalReserva(noches1 + 1, tarifa, huespedes, reservasPrevias);
        if (noches1 != 6 && noches1 != 13) {
            assertTrue(t2 >= t1);
        }
    }

    @Property
    public void duplicarNochesSinDescuentoDuplicaTotal(
            @InRange(minInt = 1, maxInt = 3) int noches,
            @InRange(minDouble = 20.0, maxDouble = 1000.0) double tarifa,
            @InRange(minInt = 1, maxInt = 4) int huespedes,
            @InRange(minInt = 0, maxInt = 4) int reservasPrevias) {
        double t1 = CalculadoraReserva.calcularTotalReserva(noches, tarifa, huespedes, reservasPrevias);
        double t2 = CalculadoraReserva.calcularTotalReserva(noches * 2, tarifa, huespedes, reservasPrevias);
        assertEquals(t1 * 2.0, t2, 0.02);
    }
}