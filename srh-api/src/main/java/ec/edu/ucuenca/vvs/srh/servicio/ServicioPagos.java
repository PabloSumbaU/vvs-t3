package ec.edu.ucuenca.vvs.srh.servicio;

import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.dominio.EstadoReserva;
import ec.edu.ucuenca.vvs.srh.dominio.PoliticaReembolso;
import ec.edu.ucuenca.vvs.srh.dominio.Reserva;
import ec.edu.ucuenca.vvs.srh.externo.Notificador;
import ec.edu.ucuenca.vvs.srh.externo.PasarelaPagos;

import java.time.Clock;
import java.time.LocalDateTime;

/** RF-09 y RF-10: cobros y reembolsos. */
public class ServicioPagos {

    static final int MAX_INTENTOS = 3;

    private final RepositorioReservas reservas;
    private final PasarelaPagos pasarela;
    private final Notificador notificador;
    private final Clock reloj;

    public ServicioPagos(RepositorioReservas reservas, PasarelaPagos pasarela,
                         Notificador notificador, Clock reloj) {
        this.reservas = reservas;
        this.pasarela = pasarela;
        this.notificador = notificador;
        this.reloj = reloj;
    }

    /** Cobra la reserva. Al tercer rechazo la reserva se cancela. */
    public Reserva pagar(Reserva r, String tarjeta) {
        if (!tarjeta.matches("\\d{16}")) {
            throw new ErrorNegocio(400, "ERROR_TARJETA");
        }
        if (r.getEstado() != EstadoReserva.CONFIRMADA) {
            throw new ErrorNegocio(409, "ESTADO_INVALIDO");
        }
        if (pasarela.cobrar(tarjeta, aCentavos(r.getTotal()))) {
            r.setTarjeta(tarjeta);
            r.setEstado(EstadoReserva.PAGADA);
            notificador.enviar(r.getCorreo(), "Pago recibido de la reserva " + r.getId());
        } else {
            r.registrarIntentoFallido();
            if (r.getIntentosFallidos() >= MAX_INTENTOS) {
                r.setEstado(EstadoReserva.CANCELADA);
            }
        }
        return reservas.guardar(r);
    }

    /** Calcula el reembolso de una reserva pagada y lo envia a la pasarela. */
    public void reembolsar(Reserva r) {
        LocalDateTime checkIn = r.getLlegada().atTime(14, 0);
        double monto = PoliticaReembolso.calcularReembolso(
                r.getTotal(), checkIn, LocalDateTime.now(reloj));
        r.setReembolso(monto);
        if (monto > 0) {
            pasarela.reembolsar(r.getTarjeta(), aCentavos(monto));
        }
        notificador.enviar(r.getCorreo(), "Reserva " + r.getId() + " cancelada. Reembolso: " + monto);
    }

    private static long aCentavos(double usd) {
        return Math.round(usd * 100);
    }
}
