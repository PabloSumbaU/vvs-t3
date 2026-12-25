package ec.edu.ucuenca.vvs.srh.datos;

import ec.edu.ucuenca.vvs.srh.dominio.Reserva;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Almacen de reservas (en memoria). */
public class RepositorioReservas {

    private final Map<Integer, Reserva> reservas = new ConcurrentSkipListMap<>();
    private final AtomicInteger secuencia = new AtomicInteger();

    public Reserva guardar(Reserva reserva) {
        if (reserva.getId() == 0) {
            reserva.setId(secuencia.incrementAndGet());
        }
        reservas.put(reserva.getId(), reserva);
        return reserva;
    }

    public Optional<Reserva> buscar(int id) {
        return Optional.ofNullable(reservas.get(id));
    }

    public List<Reserva> todas() {
        return List.copyOf(reservas.values());
    }

    /**
     * Reservas de una habitacion que ocupan al menos una noche del rango.
     * Devuelve las reservas en cualquier estado.
     *
     * @param primeraNoche primera noche del rango (incluida)
     * @param ultimaNoche  ultima noche del rango (incluida)
     */
    public List<Reserva> queOcupan(int habitacion, LocalDate primeraNoche, LocalDate ultimaNoche) {
        return reservas.values().stream()
                .filter(r -> r.getHabitacion() == habitacion)
                .filter(r -> !r.getLlegada().isAfter(ultimaNoche))
                .filter(r -> r.getSalida().isAfter(primeraNoche))
                .toList();
    }
}
