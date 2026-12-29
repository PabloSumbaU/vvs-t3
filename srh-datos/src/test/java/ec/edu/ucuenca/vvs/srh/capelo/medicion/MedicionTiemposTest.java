package ec.edu.ucuenca.vvs.srh.capelo.medicion;

import static ec.edu.ucuenca.vvs.srh.BaseDatos.ejecutar;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import ec.edu.ucuenca.vvs.srh.capelo.casos.ApoyoDbUnit;
import ec.edu.ucuenca.vvs.srh.capelo.motor.Motor;
import ec.edu.ucuenca.vvs.srh.capelo.motor.MotorH2;
import ec.edu.ucuenca.vvs.srh.capelo.motor.MotorPostgres;

/**
 * Tiempos para la tabla del informe. No corre con mvn test; se ejecuta con:
 * mvn test -Pmedicion
 * Escribe target/tiempos.csv. Mediana de 30 repeticiones, tras 5 de calentamiento.
 */
@Tag("medicion")
class MedicionTiemposTest {

    private static final int CALENTAMIENTO = 5;
    private static final int REPETICIONES = 30;

    @Test
    void medir() throws Exception {
        List<String> filas = new ArrayList<>();
        filas.add("motor,arranque_ms,crear_esquema_ms,datos_insert_ms,datos_dbunit_ms,cien_reservas_ms");
        for (Motor motor : List.of(new MotorH2(), new MotorPostgres())) {
            long t = System.nanoTime();
            motor.crearEsquema();
            double arranque = ms(t);
            double[][] m = new double[4][REPETICIONES];
            for (int i = -CALENTAMIENTO; i < REPETICIONES; i++) {
                double[] paso = repeticion(motor);
                for (int k = 0; k < 4 && i >= 0; k++) {
                    m[k][i] = paso[k];
                }
            }
            filas.add(String.format(Locale.ROOT, "%s,%.0f,%.2f,%.2f,%.2f,%.2f", motor.nombre(), arranque,
                    mediana(m[0]), mediana(m[1]), mediana(m[2]), mediana(m[3])));
        }
        Files.createDirectories(Path.of("target"));
        Files.write(Path.of("target", "tiempos.csv"), filas);
        filas.forEach(System.out::println);
    }

    private static double[] repeticion(Motor motor) throws Exception {
        double[] r = new double[4];
        long t = System.nanoTime();
        motor.crearEsquema();
        r[0] = ms(t);
        try (Connection bd = motor.conectar()) {
            t = System.nanoTime();
            ejecutar(bd, "INSERT INTO habitacion VALUES (102, 'DOBLE', 2, 100.00), (103, 'DOBLE', 2, 79.99)");
            ejecutar(bd, "INSERT INTO cliente (id, nombre, correo) VALUES (1, 'Ana Vera', 'ana@correo.ec')");
            reservar(bd, 1, "2027-03-10", "2027-03-13");
            r[1] = ms(t);
            // DbUnit vacia las tablas y las vuelve a llenar con los mismos datos
            t = System.nanoTime();
            ApoyoDbUnit.cargar(motor, bd, "partida.xml");
            r[2] = ms(t);
            // 100 inserciones validas: cada una dispara el trigger
            t = System.nanoTime();
            for (int i = 0; i < 100; i++) {
                java.time.LocalDate dia = java.time.LocalDate.of(2028, 1, 1).plusDays(i);
                reservar(bd, 100 + i, dia.toString(), dia.plusDays(1).toString());
            }
            r[3] = ms(t);
        }
        return r;
    }

    private static void reservar(Connection bd, int id, String llegada, String salida) throws SQLException {
        ejecutar(bd, "INSERT INTO reserva VALUES (" + id + ", 102, 1, DATE '" + llegada + "', DATE '" + salida
                + "', 'CONFIRMADA')");
    }

    private static double ms(long desde) {
        return (System.nanoTime() - desde) / 1e6;
    }

    private static double mediana(double[] v) {
        double[] o = v.clone();
        Arrays.sort(o);
        return o.length % 2 == 1 ? o[o.length / 2] : (o[o.length / 2 - 1] + o[o.length / 2]) / 2;
    }
}
