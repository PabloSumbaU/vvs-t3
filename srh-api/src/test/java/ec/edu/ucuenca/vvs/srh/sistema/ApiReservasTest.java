package ec.edu.ucuenca.vvs.srh.sistema;

import ec.edu.ucuenca.vvs.srh.SrhApp;
import ec.edu.ucuenca.vvs.srh.api.ServidorApi;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;

@DisplayName("API REST del SRH (sistema completo)")
class ApiReservasTest {

    private static final String APROBADA = "4111111111111111";
    private static final String RECHAZADA = "4111111111110002";

    private ServidorApi api;

    @BeforeEach
    void arrancarSistema() throws IOException {
        api = SrhApp.ensamblar(Clock.systemDefaultZone());
        RestAssured.port = api.iniciar(0);
    }

    @AfterEach
    void detenerSistema() {
        api.detener();
    }

    private static int crearConfirmada() {
        int id = given().contentType(ContentType.JSON)
                .body("""
                    {"habitacion": 102, "cliente": "Ana Vera", "correo": "ana@correo.ec",
                     "llegada": "2027-03-10", "salida": "2027-03-13", "huespedes": 2}""")
                .when().post("/api/reservas")
                .then().statusCode(201).extract().path("id");
        when().post("/api/reservas/" + id + "/confirmacion").then().statusCode(200);
        return id;
    }

    private static io.restassured.response.ValidatableResponse pagar(int id, String tarjeta) {
        return given().contentType(ContentType.JSON)
                .body("{\"tarjeta\": \"" + tarjeta + "\"}")
                .when().post("/api/reservas/" + id + "/pagos")
                .then();
    }

    @Test
    @DisplayName("PS-01: crear, confirmar y pagar deja la reserva PAGADA por 345,00")
    void flujoCompleto() {
        int id = crearConfirmada();

        pagar(id, APROBADA)
                .statusCode(200)
                .body("estado", equalTo("PAGADA"))
                .body("total", equalTo(345.00f));
    }

    @Test
    @DisplayName("PS-02: la busqueda incluye toda habitacion con capacidad suficiente")
    void busquedaPorCapacidad() {
        given().queryParam("llegada", "2027-03-10").queryParam("salida", "2027-03-13")
                .queryParam("huespedes", 2)
                .when().get("/api/habitaciones")
                .then().statusCode(200)
                .body("numero", hasItems(102, 103, 201, 202));
    }

    @Test
    @DisplayName("PS-03: consultar una reserva que no existe responde 404")
    void reservaInexistente() {
        when().get("/api/reservas/9999")
                .then().statusCode(404).body("error", equalTo("RESERVA_NO_EXISTE"));
    }

    @Test
    @DisplayName("PS-04: 2,5 huespedes (texto no entero) responde 400")
    void huespedesNoEntero() {
        given().contentType(ContentType.JSON)
                .body("""
                    {"habitacion": 102, "cliente": "Ana Vera", "correo": "ana@correo.ec",
                     "llegada": "2027-03-10", "salida": "2027-03-13", "huespedes": 2.5}""")
                .when().post("/api/reservas")
                .then().statusCode(400).body("error", equalTo("ERROR_HUESPEDES"));
    }

    @Test
    @DisplayName("PS-05: al tercer pago rechazado la reserva se cancela")
    void tercerRechazoCancela() {
        int id = crearConfirmada();
        pagar(id, RECHAZADA).statusCode(402).body("estado", equalTo("CONFIRMADA"));
        pagar(id, RECHAZADA).statusCode(402).body("estado", equalTo("CONFIRMADA"));

        pagar(id, RECHAZADA).statusCode(402).body("estado", equalTo("CANCELADA"));
    }

    @Test
    @DisplayName("PS-06: la API muestra solo los 4 ultimos digitos de la tarjeta (RNF-03)")
    void tarjetaEnmascarada() {
        int id = crearConfirmada();
        pagar(id, APROBADA).statusCode(200);

        when().get("/api/reservas/" + id)
                .then().body("tarjeta", equalTo("**** 1111"));
    }
}
