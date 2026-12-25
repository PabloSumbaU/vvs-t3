package ec.edu.ucuenca.vvs.srh.dominio;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * RF-10 v1.1: 48 h o mas antes del check-in, 100 %; de 24 h a menos de 48 h, 50 %;
 * menos de 24 h, 0 %. Componente ya probado (tabla de decision y valores limite).
 */
public final class PoliticaReembolso {

    private PoliticaReembolso() {
    }

    /**
     * @param totalPagado monto cobrado en USD
     * @param checkIn     fecha y hora del check-in
     * @param cancelacion fecha y hora en que se cancela
     */
    public static double calcularReembolso(double totalPagado, LocalDateTime checkIn,
                                           LocalDateTime cancelacion) {
        if (totalPagado < 0) {
            throw new IllegalArgumentException("ERROR_MONTO");
        }
        long minutos = Duration.between(cancelacion, checkIn).toMinutes();
        if (minutos >= 48 * 60) {
            return totalPagado;
        }
        if (minutos >= 24 * 60) {
            return Math.round(totalPagado * 50.0) / 100.0;
        }
        return 0.0;
    }
}
