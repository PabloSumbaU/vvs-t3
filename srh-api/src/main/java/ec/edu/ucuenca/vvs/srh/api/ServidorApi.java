package ec.edu.ucuenca.vvs.srh.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import ec.edu.ucuenca.vvs.srh.dominio.Habitacion;
import ec.edu.ucuenca.vvs.srh.dominio.Reserva;
import ec.edu.ucuenca.vvs.srh.servicio.ErrorNegocio;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioDisponibilidad;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioPagos;
import ec.edu.ucuenca.vvs.srh.servicio.ServicioReservas;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** API REST del SRH y pagina web de demostracion, con el servidor HTTP del JDK. */
public class ServidorApi {

    private final ServicioDisponibilidad disponibilidad;
    private final ServicioReservas reservas;
    private final ServicioPagos pagos;
    private HttpServer servidor;
    private ExecutorService hilos;

    private record Respuesta(int estado, Object cuerpo) {
    }

    public ServidorApi(ServicioDisponibilidad disponibilidad, ServicioReservas reservas,
                       ServicioPagos pagos) {
        this.disponibilidad = disponibilidad;
        this.reservas = reservas;
        this.pagos = pagos;
    }

    /** Arranca en el puerto dado (0 = puerto libre) y devuelve el puerto usado. */
    public int iniciar(int puerto) throws IOException {
        // Sin esto el servidor del JDK agrega unos 40 ms a cada respuesta.
        System.setProperty("sun.net.httpserver.nodelay", "true");
        servidor = HttpServer.create(new InetSocketAddress(puerto), 200);
        hilos = Executors.newFixedThreadPool(100);
        servidor.setExecutor(hilos);
        servidor.createContext("/api/", this::atenderApi);
        servidor.createContext("/", this::atenderWeb);
        servidor.start();
        return servidor.getAddress().getPort();
    }

    public void detener() {
        servidor.stop(0);
        hilos.shutdownNow();
    }

    private void atenderApi(HttpExchange http) throws IOException {
        Respuesta r;
        try {
            r = despachar(http);
        } catch (ErrorNegocio e) {
            r = error(e.getEstadoHttp(), e.getMessage());
        } catch (IllegalArgumentException e) {
            r = error(400, e.getMessage());
        } catch (Exception e) {
            r = error(500, "ERROR_INTERNO");
        }
        responder(http, r.estado(), "application/json; charset=utf-8",
                Json.escribir(r.cuerpo()).getBytes(StandardCharsets.UTF_8));
    }

    private Respuesta despachar(HttpExchange http) throws IOException {
        String ruta = http.getRequestURI().getPath();
        String operacion = http.getRequestMethod() + " " + ruta.replaceAll("/\\d+", "/{id}");
        switch (operacion) {
            case "GET /api/habitaciones" -> {
                Map<String, String> q = consulta(http.getRequestURI().getRawQuery());
                return new Respuesta(200, disponibilidad.buscar(
                        fecha(q.get("llegada")), fecha(q.get("salida")),
                        entero(q.get("huespedes"), "ERROR_HUESPEDES"))
                        .stream().map(ServidorApi::vista).toList());
            }
            case "POST /api/reservas" -> {
                Map<String, String> c = cuerpo(http);
                Reserva r = reservas.crear(entero(c.get("habitacion"), "ERROR_HABITACION"),
                        texto(c.get("cliente")), texto(c.get("correo")),
                        fecha(c.get("llegada")), fecha(c.get("salida")),
                        entero(c.get("huespedes"), "ERROR_HUESPEDES"));
                return new Respuesta(201, vista(r));
            }
            case "GET /api/reservas/{id}" -> {
                return new Respuesta(200, vista(reservas.buscar(id(ruta))));
            }
            case "POST /api/reservas/{id}/confirmacion" -> {
                return new Respuesta(200, vista(reservas.confirmar(id(ruta))));
            }
            case "POST /api/reservas/{id}/pagos" -> {
                Reserva r = reservas.buscar(id(ruta));
                int antes = r.getIntentosFallidos();
                pagos.pagar(r, texto(cuerpo(http).get("tarjeta")));
                return new Respuesta(r.getIntentosFallidos() > antes ? 402 : 200, vista(r));
            }
            case "POST /api/reservas/{id}/cancelacion" -> {
                return new Respuesta(200, vista(reservas.cancelar(id(ruta))));
            }
            default -> {
                return error(404, "RUTA_NO_EXISTE");
            }
        }
    }

    private static Map<String, Object> vista(Habitacion h) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("numero", h.numero());
        v.put("tipo", h.tipo());
        v.put("capacidad", h.capacidad());
        v.put("tarifa", h.tarifa());
        return v;
    }

    private static Map<String, Object> vista(Reserva r) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("id", r.getId());
        v.put("habitacion", r.getHabitacion());
        v.put("cliente", r.getCliente());
        v.put("llegada", r.getLlegada());
        v.put("salida", r.getSalida());
        v.put("noches", r.noches());
        v.put("huespedes", r.getHuespedes());
        v.put("total", r.getTotal());
        v.put("estado", r.getEstado());
        v.put("intentosFallidos", r.getIntentosFallidos());
        v.put("tarjeta", r.getTarjeta().isEmpty() ? ""
                : "**** " + r.getTarjeta().substring(r.getTarjeta().length() - 4));
        v.put("reembolso", r.getReembolso());
        return v;
    }

    private static Respuesta error(int estado, String codigo) {
        return new Respuesta(estado, Map.of("error", codigo));
    }

    private static int id(String ruta) {
        return entero(ruta.split("/")[3], "ERROR_ID");
    }

    private static int entero(String valor, String codigo) {
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw new ErrorNegocio(400, codigo);
        }
    }

    private static LocalDate fecha(String valor) {
        try {
            return LocalDate.parse(texto(valor));
        } catch (DateTimeParseException e) {
            throw new ErrorNegocio(400, "ERROR_FECHAS");
        }
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static Map<String, String> cuerpo(HttpExchange http) throws IOException {
        return Json.leer(new String(http.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
    }

    private static Map<String, String> consulta(String q) {
        Map<String, String> m = new LinkedHashMap<>();
        for (String par : (q == null ? "" : q).split("&")) {
            String[] kv = par.split("=", 2);
            m.put(kv[0], kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return m;
    }

    private void atenderWeb(HttpExchange http) throws IOException {
        boolean inicio = http.getRequestURI().getPath().equals("/");
        try (InputStream in = getClass().getResourceAsStream("/web/index.html")) {
            byte[] pagina = inicio && in != null ? in.readAllBytes() : "No encontrado".getBytes(StandardCharsets.UTF_8);
            responder(http, inicio ? 200 : 404, inicio ? "text/html; charset=utf-8" : "text/plain", pagina);
        }
    }

    private static void responder(HttpExchange http, int estado, String tipo, byte[] datos)
            throws IOException {
        http.getResponseHeaders().set("Content-Type", tipo);
        http.sendResponseHeaders(estado, datos.length);
        http.getResponseBody().write(datos);
        http.close();
    }
}
