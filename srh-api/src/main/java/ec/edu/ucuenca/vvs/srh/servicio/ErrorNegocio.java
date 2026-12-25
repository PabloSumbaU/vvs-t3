package ec.edu.ucuenca.vvs.srh.servicio;

/** Regla de negocio incumplida. El mensaje es el codigo de error y estadoHttp, la respuesta de la API. */
public class ErrorNegocio extends RuntimeException {

    private final int estadoHttp;

    public ErrorNegocio(int estadoHttp, String codigo) {
        super(codigo);
        this.estadoHttp = estadoHttp;
    }

    public int getEstadoHttp() {
        return estadoHttp;
    }
}
