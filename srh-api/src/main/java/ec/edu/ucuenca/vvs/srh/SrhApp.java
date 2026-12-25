package ec.edu.ucuenca.vvs.srh;

import ec.edu.ucuenca.vvs.srh.api.ServidorApi;
import ec.edu.ucuenca.vvs.srh.datos.RepositorioHabitaciones;
import ec.edu.ucuenca.vvs.srh.datos.RepositorioReservas;
import ec.edu.ucuenca.vvs.srh.externo.NotificadorConsola;
import ec.edu.ucuenca.vvs.srh.externo.PasarelaPagosSimulada;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioDisponibilidad;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioPagos;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioReservas;

import java.io.IOException;
import java.time.Clock;

/** Arma el sistema completo y lo publica en http://localhost:8080. */
public class SrhApp {

    public static void main(String[] args) throws IOException {
        int puerto = Integer.getInteger("srh.puerto", 8080);
        ensamblar(Clock.systemDefaultZone()).iniciar(puerto);
        System.out.println("SRH 1.0 en http://localhost:" + puerto + " (Ctrl + C para detener)");
    }

    /** Integra todos los componentes. Las pruebas de sistema tambien lo usan. */
    public static ServidorApi ensamblar(Clock reloj) {
        var reservas = new RepositorioReservas();
        var notificador = new NotificadorConsola();
        var disponibilidad = new ServicioDisponibilidad(new RepositorioHabitaciones(), reservas);
        var pagos = new ServicioPagos(reservas, new PasarelaPagosSimulada(), notificador, reloj);
        var servicio = new ServicioReservas(reservas, disponibilidad, pagos, notificador);
        return new ServidorApi(disponibilidad, servicio, pagos);
    }
}
