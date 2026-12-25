package ec.edu.ucuenca.vvs.srh.datos;

import ec.edu.ucuenca.vvs.srh.dominio.Habitacion;

import java.util.List;
import java.util.Optional;

/** Catalogo de habitaciones del hotel (en memoria). */
public class RepositorioHabitaciones {

    private final List<Habitacion> habitaciones = List.of(
            new Habitacion(101, "simple", 1, 45.00, true),
            new Habitacion(102, "doble", 2, 100.00, true),
            new Habitacion(103, "doble", 2, 79.99, true),
            new Habitacion(201, "triple", 3, 120.00, true),
            new Habitacion(202, "familiar", 4, 150.00, true),
            new Habitacion(203, "doble", 2, 100.00, false));

    public List<Habitacion> todas() {
        return habitaciones;
    }

    public Optional<Habitacion> buscar(int numero) {
        return habitaciones.stream().filter(h -> h.numero() == numero).findFirst();
    }
}
