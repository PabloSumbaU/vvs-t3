package ec.edu.ucuenca.vvs.srh.capelo.casos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

import ec.edu.ucuenca.vvs.srh.capelo.motor.MotorPostgres;

@Tag("docker")
@DisplayName("Esquema en PostgreSQL, datos con DbUnit")
class DbUnitPostgresTest extends CasosDbUnit {

    DbUnitPostgresTest() {
        super(new MotorPostgres());
    }
}
