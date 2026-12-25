package ec.edu.ucuenca.vvs.srh.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * RF-08 v1.1: total a pagar de una reserva en USD.
 * Version corregida despues de las practicas de caja blanca y JUnit.
 */
public final class CalculadoraReserva {

    private CalculadoraReserva() {
    }

    public static double calcularTotalReserva(int noches, double tarifa,
                                              int huespedes, int reservasPrevias) {
        if (noches < 1 || noches > 30) {
            throw new IllegalArgumentException("ERROR_NOCHES");
        }
        if (Double.isNaN(tarifa) || tarifa < 20.0 || tarifa > 1000.0) {
            throw new IllegalArgumentException("ERROR_TARIFA");
        }
        if (huespedes < 1 || huespedes > 4) {
            throw new IllegalArgumentException("ERROR_HUESPEDES");
        }
        if (reservasPrevias < 0) {
            throw new IllegalArgumentException("ERROR_HISTORIAL");
        }
        int recargo = huespedes > 2 ? (huespedes - 2) * 15 : 0;
        int descuento = noches >= 14 ? 10 : noches >= 7 ? 5 : 0;
        if (reservasPrevias >= 5) {
            descuento += 5;
        }
        BigDecimal total = BigDecimal.valueOf(tarifa)
                .add(BigDecimal.valueOf(recargo))
                .multiply(BigDecimal.valueOf(noches))
                .multiply(BigDecimal.valueOf(100 - descuento, 2))
                .multiply(new BigDecimal("1.15"));
        return total.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
