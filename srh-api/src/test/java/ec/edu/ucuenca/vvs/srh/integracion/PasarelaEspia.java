package ec.edu.ucuenca.vvs.srh.integracion;

import ec.edu.ucuenca.vvs.srh.externo.PasarelaPagos;

import java.util.ArrayList;
import java.util.List;

/**
 * Reemplaza a la pasarela real durante la integracion.
 * Como stub, responde lo que la prueba decide (aprobar).
 * Como espia, anota los montos que recibe para revisarlos despues.
 */
class PasarelaEspia implements PasarelaPagos {

    boolean aprobar = true;
    final List<Long> cobros = new ArrayList<>();
    final List<Long> reembolsos = new ArrayList<>();

    @Override
    public boolean cobrar(String tarjeta, long centavos) {
        cobros.add(centavos);
        return aprobar;
    }

    @Override
    public void reembolsar(String tarjeta, long centavos) {
        reembolsos.add(centavos);
    }
}
