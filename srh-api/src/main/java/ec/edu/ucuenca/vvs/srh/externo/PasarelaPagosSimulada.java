package ec.edu.ucuenca.vvs.srh.externo;

/**
 * Simulador (sandbox) de la pasarela: rechaza las tarjetas terminadas en 0002
 * y aprueba las demas. No use datos de tarjetas reales.
 */
public class PasarelaPagosSimulada implements PasarelaPagos {

    @Override
    public boolean cobrar(String tarjeta, long centavos) {
        boolean aprobado = !tarjeta.endsWith("0002");
        System.out.println("[PASARELA] cobro de " + centavos + " centavos: "
                + (aprobado ? "APROBADO" : "RECHAZADO"));
        return aprobado;
    }

    @Override
    public void reembolsar(String tarjeta, long centavos) {
        System.out.println("[PASARELA] reembolso de " + centavos + " centavos");
    }
}
