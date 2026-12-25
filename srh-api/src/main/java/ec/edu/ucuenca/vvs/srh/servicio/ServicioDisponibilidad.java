package ec.edu.ucuenca.vvs.srh.servicio;

import ec.edu.ucuenca.vvs.srh.datos.RepositorioHabitaciones;
import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.dominio.Habitacion;
import ec.edu.ucuenca.vvs.srh.dominio.EstadoReserva;

import java.time.LocalDate;
import java.util.List;

/** RF-01, RF-02 y RF-14: busqueda de habitaciones disponibles. */
public class ServicioDisponibilidad {

    private final RepositorioHabitaciones habitaciones;
    private final RepositorioReservas reservas;

    public ServicioDisponibilidad(RepositorioHabitaciones habitaciones, RepositorioReservas reservas) {
        this.habitaciones = habitaciones;
        this.reservas = reservas;
    }

    public Habitacion habitacion(int numero) {
        return habitaciones.buscar(numero)
                .filter(Habitacion::enServicio)
                .orElseThrow(() -> new ErrorNegocio(404, "HABITACION_NO_EXISTE"));
    }

    /** Dice si la habitacion esta libre entre la llegada y la salida. */
    public boolean estaDisponible(int numero, LocalDate llegada, LocalDate salida) {
        return reservas.queOcupan(numero, llegada, salida.minusDays(1)).stream()
                .allMatch(r -> r.getEstado() == EstadoReserva.CANCELADA);
    }

    /** Habitaciones en servicio, libres en esas fechas y con capacidad para los huespedes. */
    public List<Habitacion> buscar(LocalDate llegada, LocalDate salida, int huespedes) {
        validarFechas(llegada, salida);
        consultarPortalExterno();
        return habitaciones.todas().stream()
                .filter(Habitacion::enServicio)
                .filter(h -> h.capacidad() >= huespedes)
                .filter(h -> estaDisponible(h.numero(), llegada, salida))
                .toList();
    }

    static void validarFechas(LocalDate llegada, LocalDate salida) {
        if (!salida.isAfter(llegada)) {
            throw new ErrorNegocio(400, "ERROR_FECHAS");
        }
    }

    /** RF-18: consulta al portal externo. Simula la latencia de la red (40 ms). */
    private void consultarPortalExterno() {
        try {
            Thread.sleep(40);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
