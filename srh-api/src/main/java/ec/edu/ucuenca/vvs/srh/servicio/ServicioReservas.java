package ec.edu.ucuenca.vvs.srh.servicio;

import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.dominio.CalculadoraReserva;
import ec.edu.ucuenca.vvs.srh.dominio.EstadoReserva;
import ec.edu.ucuenca.vvs.srh.dominio.Habitacion;
import ec.edu.ucuenca.vvs.srh.dominio.Reserva;
import ec.edu.ucuenca.vvs.srh.externo.Notificador;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** RF-04, RF-05 y RF-06: crear, confirmar y cancelar reservas. */
public class ServicioReservas {

    private final RepositorioReservas reservas;
    private final ServicioDisponibilidad disponibilidad;
    private final ServicioPagos pagos;
    private final Notificador notificador;

    public ServicioReservas(RepositorioReservas reservas, ServicioDisponibilidad disponibilidad,
                            ServicioPagos pagos, Notificador notificador) {
        this.reservas = reservas;
        this.disponibilidad = disponibilidad;
        this.pagos = pagos;
        this.notificador = notificador;
    }

    public synchronized Reserva crear(int habitacion, String cliente, String correo,
                                      LocalDate llegada, LocalDate salida, int huespedes) {
        if (cliente.isBlank()) {
            throw new ErrorNegocio(400, "ERROR_CLIENTE");
        }
        if (!correo.matches("[^@ ]+@[^@ ]+\\.[^@ ]+")) {
            throw new ErrorNegocio(400, "ERROR_CORREO");
        }
        ServicioDisponibilidad.validarFechas(llegada, salida);
        Habitacion h = disponibilidad.habitacion(habitacion);
        if (huespedes > h.capacidad()) {
            throw new ErrorNegocio(400, "ERROR_CAPACIDAD");
        }
        int noches = (int) ChronoUnit.DAYS.between(llegada, salida);
        double total = CalculadoraReserva.calcularTotalReserva(
                noches, h.tarifa(), huespedes, reservasPrevias(correo));
        if (!disponibilidad.estaDisponible(habitacion, llegada, salida)) {
            throw new ErrorNegocio(409, "HABITACION_OCUPADA");
        }
        return reservas.guardar(
                new Reserva(habitacion, cliente, correo, llegada, salida, huespedes, total));
    }

    public Reserva confirmar(int id) {
        Reserva r = buscar(id);
        if (r.getEstado() != EstadoReserva.CREADA) {
            throw new ErrorNegocio(409, "ESTADO_INVALIDO");
        }
        r.setEstado(EstadoReserva.CONFIRMADA);
        notificador.enviar(r.getCorreo(), "Reserva " + r.getId() + " confirmada");
        return reservas.guardar(r);
    }

    public Reserva cancelar(int id) {
        Reserva r = buscar(id);
        if (r.getEstado() == EstadoReserva.CANCELADA) {
            throw new ErrorNegocio(409, "ESTADO_INVALIDO");
        }
        if (r.getEstado() == EstadoReserva.PAGADA) {
            pagos.reembolsar(r);
        }
        r.setEstado(EstadoReserva.CANCELADA);
        return reservas.guardar(r);
    }

    public Reserva buscar(int id) {
        return reservas.buscar(id)
                .orElseThrow(() -> new ErrorNegocio(404, "RESERVA_NO_EXISTE"));
    }

    /** Reservas pagadas del mismo cliente (RF-08: cliente frecuente con 5 o mas). */
    private int reservasPrevias(String correo) {
        return (int) reservas.todas().stream()
                .filter(r -> r.getCorreo().equalsIgnoreCase(correo))
                .filter(r -> r.getEstado() == EstadoReserva.PAGADA)
                .count();
    }
}
