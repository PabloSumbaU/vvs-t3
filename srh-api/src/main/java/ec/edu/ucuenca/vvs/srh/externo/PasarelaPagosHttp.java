package ec.edu.ucuenca.vvs.srh.externo;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Adaptador HTTP minimo de la pasarela, creado para el T3 (WireMock).
 * POST /cobros: 200 = aprobado, 402 = rechazado. POST /reembolsos: 200 = aceptado.
 * Cualquier otra respuesta, o ninguna dentro del plazo, es un error.
 */
public class PasarelaPagosHttp implements PasarelaPagos {

    private final HttpClient cliente = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1).build();
    private final String urlBase;
    private final Duration plazo;

    public PasarelaPagosHttp(String urlBase, Duration plazo) {
        this.urlBase = urlBase;
        this.plazo = plazo;
    }

    @Override
    public boolean cobrar(String tarjeta, long centavos) {
        int estado = enviar("/cobros", tarjeta, centavos);
        if (estado != 200 && estado != 402) {
            throw new IllegalStateException("PASARELA_RESPUESTA_" + estado);
        }
        return estado == 200;
    }

    @Override
    public void reembolsar(String tarjeta, long centavos) {
        int estado = enviar("/reembolsos", tarjeta, centavos);
        if (estado != 200) {
            throw new IllegalStateException("PASARELA_RESPUESTA_" + estado);
        }
    }

    private int enviar(String ruta, String tarjeta, long centavos) {
        String cuerpo = "{\"tarjeta\":\"" + tarjeta + "\",\"centavos\":" + centavos + "}";
        HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlBase + ruta))
                .timeout(plazo)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
        try {
            return cliente.send(peticion, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (IOException e) {
            throw new IllegalStateException("PASARELA_NO_RESPONDE", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("PASARELA_NO_RESPONDE", e);
        }
    }
}
