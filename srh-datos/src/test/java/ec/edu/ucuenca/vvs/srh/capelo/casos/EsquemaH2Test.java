package ec.edu.ucuenca.vvs.srh.capelo.casos;

import org.junit.jupiter.api.DisplayName;

import ec.edu.ucuenca.vvs.srh.capelo.motor.MotorH2;

@DisplayName("Esquema en H2, datos con INSERT")
class EsquemaH2Test extends CasosEsquema {

    EsquemaH2Test() {
        super(new MotorH2());
    }
}
