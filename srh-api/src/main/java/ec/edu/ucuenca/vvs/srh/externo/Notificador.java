package ec.edu.ucuenca.vvs.srh.externo;

/** Contrato con el servicio de correo (RF-05 y RF-17). */
public interface Notificador {

    /**
     * @param correo  direccion de correo del destinatario
     * @param mensaje texto del mensaje
     */
    void enviar(String correo, String mensaje);
}
