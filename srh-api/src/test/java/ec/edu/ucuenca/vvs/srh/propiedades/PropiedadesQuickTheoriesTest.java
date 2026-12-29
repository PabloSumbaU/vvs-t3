package ec.edu.ucuenca.vvs.srh.propiedades;

import ec.edu.ucuenca.vvs.srh.dominio.CalculadoraReserva;
import ec.edu.ucuenca.vvs.srh.dominio.PoliticaReembolso;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.quicktheories.QuickTheory.qt;
import static org.quicktheories.generators.SourceDSL.*;

class PropiedadesQuickTheoriesTest {

    private static final LocalDateTime CHECK_IN = LocalDateTime.of(2026, 12, 30, 14, 0);

    @Test
    void reembolsoSiempreEnRango() {
        qt().forAll(doubles().between(0.0, 50000.0), integers().between(-24, 240))
                .check((totalPagado, horasAntes) -> {
                    double r = PoliticaReembolso.calcularReembolso(totalPagado, CHECK_IN, CHECK_IN.minusHours(horasAntes));
                    return r >= 0.0 && r <= totalPagado + 0.01;
                });
    }

    @Test
    void reembolsoEsMonotonoConAnticipacion() {
        qt().forAll(doubles().between(1.0, 50000.0), integers().between(0, 120), integers().between(0, 120))
                .check((totalPagado, horas1, extraHoras) -> {
                    double r1 = PoliticaReembolso.calcularReembolso(totalPagado, CHECK_IN, CHECK_IN.minusHours(horas1));
                    double r2 = PoliticaReembolso.calcularReembolso(totalPagado, CHECK_IN, CHECK_IN.minusHours(horas1 + extraHoras));
                    return r2 >= r1;
                });
    }

    @Test
    void totalEsMonotonoConNoches() {
        qt().forAll(
                integers().between(1, 29),
                doubles().between(20.0, 1000.0),
                integers().between(1, 4),
                integers().between(0, 20)
        ).check((noches1, tarifa, huespedes, reservasPrevias) -> {
            if (noches1 == 6 || noches1 == 13) return true;
            double t1 = CalculadoraReserva.calcularTotalReserva(noches1, tarifa, huespedes, reservasPrevias);
            double t2 = CalculadoraReserva.calcularTotalReserva(noches1 + 1, tarifa, huespedes, reservasPrevias);
            return t2 >= t1;
        });
    }

    @Test
    void duplicarNochesSinDescuentoDuplicaTotal() {
        qt().forAll(
                integers().between(1, 3),
                doubles().between(20.0, 1000.0),
                integers().between(1, 4),
                integers().between(0, 4)
        ).check((noches, tarifa, huespedes, reservasPrevias) -> {
            double t1 = CalculadoraReserva.calcularTotalReserva(noches, tarifa, huespedes, reservasPrevias);
            double t2 = CalculadoraReserva.calcularTotalReserva(noches * 2, tarifa, huespedes, reservasPrevias);
            return Math.abs((t1 * 2.0) - t2) <= 0.02;
        });
    }
}