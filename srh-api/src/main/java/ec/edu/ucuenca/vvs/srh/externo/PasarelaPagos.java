package ec.edu.ucuenca.vvs.srh.externo;

/** Contrato con la pasarela de pagos (sistema externo). */
public interface PasarelaPagos {

    /**
     * Cobra un monto a una tarjeta.
     *
     * @param tarjeta  numero de tarjeta, sin espacios
     * @param centavos monto en centavos de dolar: 345,00 USD son 34500
     * @return true si el cobro fue aprobado; false si fue rechazado
     */
    boolean cobrar(String tarjeta, long centavos);

    /** Devuelve un monto, en centavos, a la tarjeta con la que se pago. */
    void reembolsar(String tarjeta, long centavos);
}
