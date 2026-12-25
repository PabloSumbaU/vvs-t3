package ec.edu.ucuenca.vvs.srh.api;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conversion minima de JSON: objetos planos de entrada y mapas o listas de salida. */
final class Json {

    private static final Pattern PAR = Pattern.compile(
            "\"(\\w+)\"\\s*:\\s*(?:\"((?:[^\"\\\\]|\\\\.)*)\"|(-?[\\d.]+|true|false|null))");

    private Json() {
    }

    static Map<String, String> leer(String texto) {
        Map<String, String> campos = new LinkedHashMap<>();
        Matcher m = PAR.matcher(texto);
        while (m.find()) {
            campos.put(m.group(1), m.group(2) != null ? m.group(2).replace("\\\"", "\"") : m.group(3));
        }
        return campos;
    }

    static String escribir(Object valor) {
        if (valor instanceof Map<?, ?> mapa) {
            StringBuilder sb = new StringBuilder("{");
            mapa.forEach((k, v) -> sb.append(sb.length() > 1 ? "," : "")
                    .append('"').append(k).append("\":").append(escribir(v)));
            return sb.append('}').toString();
        }
        if (valor instanceof Collection<?> lista) {
            return "[" + String.join(",", lista.stream().map(Json::escribir).toList()) + "]";
        }
        if (valor instanceof Double d) {
            return String.format(Locale.ROOT, "%.2f", d);
        }
        if (valor instanceof Number || valor instanceof Boolean) {
            return valor.toString();
        }
        return '"' + String.valueOf(valor).replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
