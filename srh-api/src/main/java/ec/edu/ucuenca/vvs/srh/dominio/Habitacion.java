package ec.edu.ucuenca.vvs.srh.dominio;

/** Habitacion del hotel. enServicio = false: fuera de servicio (RF-14). */
public record Habitacion(int numero, String tipo, int capacidad, double tarifa, boolean enServicio) {
}
