package ec.edu.ucuenca.vvs.srh;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.h2.api.Trigger;

/**
 * Regla de negocio: dos reservas activas de una habitacion no se superponen.
 * Se puede llegar el dia en que otra reserva sale. Una CANCELADA no ocupa fechas.
 * En H2 el cuerpo de un trigger se escribe en Java; en PostgreSQL, en PL/pgSQL.
 */
public class TriggerSolapamiento implements Trigger {

    // Posicion de las columnas en la tabla reserva
    private static final int ID = 0;
    private static final int HABITACION = 1;
    private static final int LLEGADA = 3;
    private static final int SALIDA = 4;
    private static final int ESTADO = 5;

    @Override
    public void fire(Connection conexion, Object[] anterior, Object[] nueva) throws SQLException {
        if ("CANCELADA".equals(nueva[ESTADO])) {
            return;
        }
        String sql = "SELECT COUNT(*) FROM reserva WHERE habitacion = ? AND id <> ? "
                + "AND estado <> 'CANCELADA' AND llegada < ? AND salida > ?";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setObject(1, nueva[HABITACION]);
            consulta.setObject(2, nueva[ID]);
            consulta.setObject(3, nueva[SALIDA]);
            consulta.setObject(4, nueva[LLEGADA]);
            try (ResultSet fila = consulta.executeQuery()) {
                fila.next();
                if (fila.getInt(1) > 0) {
                    throw new SQLException("SOLAPAMIENTO", "45000");
                }
            }
        }
    }
}
