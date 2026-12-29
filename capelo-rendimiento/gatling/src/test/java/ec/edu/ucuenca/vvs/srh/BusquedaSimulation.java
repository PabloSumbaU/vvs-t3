package ec.edu.ucuenca.vvs.srh;

import static io.gatling.javaapi.core.CoreDsl.exec;
import static io.gatling.javaapi.core.CoreDsl.global;
import static io.gatling.javaapi.core.CoreDsl.rampUsers;
import static io.gatling.javaapi.core.CoreDsl.repeat;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

/** Mismo escenario que carga-busqueda.jmx y k6/busqueda.js. */
public class BusquedaSimulation extends Simulation {

    private static final int USUARIOS = Integer.getInteger("usuarios", 50);
    private static final int REPETICIONES = Integer.getInteger("repeticiones", 500);
    private static final int RAMPA = Integer.getInteger("rampa", 5);
    private static final String URL = System.getProperty("url", "http://localhost:8080");

    private final HttpProtocolBuilder protocolo = http.baseUrl(URL);

    private final ScenarioBuilder busqueda = scenario("Busqueda de habitaciones").exec(
            repeat(REPETICIONES).on(exec(
                    http("GET /api/habitaciones").get("/api/habitaciones")
                            .queryParam("llegada", "2027-03-10")
                            .queryParam("salida", "2027-03-13")
                            .queryParam("huespedes", "2")
                            .check(status().is(200)))));

    {
        setUp(busqueda.injectOpen(rampUsers(USUARIOS).during(RAMPA)))
                .protocols(protocolo)
                .assertions(global().failedRequests().count().is(0L));
    }
}
