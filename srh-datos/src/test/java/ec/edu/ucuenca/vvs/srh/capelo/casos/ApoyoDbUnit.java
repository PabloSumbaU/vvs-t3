package ec.edu.ucuenca.vvs.srh.capelo.casos;

import java.io.InputStream;
import java.sql.Connection;

import org.dbunit.Assertion;
import org.dbunit.database.DatabaseConfig;
import org.dbunit.database.DatabaseConnection;
import org.dbunit.database.IDatabaseConnection;
import org.dbunit.dataset.IDataSet;
import org.dbunit.dataset.ITable;
import org.dbunit.dataset.xml.FlatXmlDataSetBuilder;
import org.dbunit.ext.h2.H2DataTypeFactory;
import org.dbunit.ext.postgresql.PostgresqlDataTypeFactory;
import org.dbunit.operation.DatabaseOperation;

import ec.edu.ucuenca.vvs.srh.capelo.motor.Motor;

/** Todo el uso de DbUnit esta aqui: cargar un XML y comparar una tabla con otro XML. */
public final class ApoyoDbUnit {

    private ApoyoDbUnit() {
    }

    /** CLEAN_INSERT: vacia las tablas del archivo en orden inverso y las vuelve a llenar. */
    public static void cargar(Motor motor, Connection bd, String archivo) throws Exception {
        DatabaseOperation.CLEAN_INSERT.execute(conexion(motor, bd), leer(archivo));
    }

    /** Compara la tabla reserva completa con la del archivo. */
    static void compararReserva(Motor motor, Connection bd, String archivo) throws Exception {
        ITable real = conexion(motor, bd).createQueryTable("reserva",
                "SELECT id, habitacion, cliente_id, llegada, salida, estado FROM reserva ORDER BY id");
        ITable esperada = leer(archivo).getTable("reserva");
        Assertion.assertEquals(esperada, real);
    }

    private static IDatabaseConnection conexion(Motor motor, Connection bd) throws Exception {
        IDatabaseConnection c = new DatabaseConnection(bd, motor.esquemaSql());
        c.getConfig().setProperty(DatabaseConfig.PROPERTY_DATATYPE_FACTORY,
                motor.nombre().equals("H2") ? new H2DataTypeFactory() : new PostgresqlDataTypeFactory());
        return c;
    }

    private static IDataSet leer(String archivo) throws Exception {
        try (InputStream in = ApoyoDbUnit.class.getResourceAsStream("/capelo/datos/" + archivo)) {
            return new FlatXmlDataSetBuilder().build(in);
        }
    }
}
