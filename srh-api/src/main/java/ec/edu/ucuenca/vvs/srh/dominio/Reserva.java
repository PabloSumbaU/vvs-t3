package ec.edu.ucuenca.vvs.srh.dominio;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Reserva de una habitacion. Ocupa las noches desde la llegada hasta la vispera de la salida. */
public class Reserva {

    private int id;
    private final int habitacion;
    private final String cliente;
    private final String correo;
    private final LocalDate llegada;
    private final LocalDate salida;
    private final int huespedes;
    private final double total;
    private EstadoReserva estado = EstadoReserva.CREADA;
    private int intentosFallidos;
    private String tarjeta = "";
    private double reembolso;

    public Reserva(int habitacion, String cliente, String correo, LocalDate llegada,
                   LocalDate salida, int huespedes, double total) {
        this.habitacion = habitacion;
        this.cliente = cliente;
        this.correo = correo;
        this.llegada = llegada;
        this.salida = salida;
        this.huespedes = huespedes;
        this.total = total;
    }

    public int noches() {
        return (int) ChronoUnit.DAYS.between(llegada, salida);
    }

    public void registrarIntentoFallido() {
        intentosFallidos++;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getHabitacion() { return habitacion; }
    public String getCliente() { return cliente; }
    public String getCorreo() { return correo; }
    public LocalDate getLlegada() { return llegada; }
    public LocalDate getSalida() { return salida; }
    public int getHuespedes() { return huespedes; }
    public double getTotal() { return total; }
    public EstadoReserva getEstado() { return estado; }
    public void setEstado(EstadoReserva estado) { this.estado = estado; }
    public int getIntentosFallidos() { return intentosFallidos; }
    public String getTarjeta() { return tarjeta; }
    public void setTarjeta(String tarjeta) { this.tarjeta = tarjeta; }
    public double getReembolso() { return reembolso; }
    public void setReembolso(double reembolso) { this.reembolso = reembolso; }
}
