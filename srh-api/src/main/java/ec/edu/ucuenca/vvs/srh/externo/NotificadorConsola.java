package ec.edu.ucuenca.vvs.srh.externo;

/** Escribe los correos en la consola en lugar de enviarlos. */
public class NotificadorConsola implements Notificador {

    @Override
    public void enviar(String correo, String mensaje) {
        System.out.println("[CORREO] para " + correo + ": " + mensaje);
    }
}
