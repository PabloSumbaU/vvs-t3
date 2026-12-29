import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ejecuta el escenario de busqueda con una herramienta y anota p95, rendimiento, errores, CPU y
 * memoria del generador en capelo-rendimiento/resultados/mediciones.csv.
 *
 * Desde la raiz del repositorio y con el SRH arrancado:
 *   java capelo-rendimiento/Medir.java k6 50
 *   java capelo-rendimiento/Medir.java jmeter 50 500 5
 *   java capelo-rendimiento/Medir.java escalera k6 50,100,400,800,1000,1200,1400,1600
 *
 * RNF-01: el 95 % de las busquedas responde en 500 ms o menos y sin errores. La escalera se
 * detiene en el primer escalon que lo incumple. Otro umbral: agregue los ms al final.
 *
 * p95 y peticiones por segundo se calculan igual para JMeter y k6, a partir del registro de cada
 * peticion. Gatling guarda su registro en binario, asi que se toman de su resumen en consola.
 */
public class Medir {

    static final boolean WINDOWS = System.getProperty("os.name").toLowerCase().contains("win");
    static final String URL = System.getProperty("url", "http://localhost:8080");
    static final Path SALIDA = Path.of("capelo-rendimiento", "resultados");
    static final String CABECERA =
            "herramienta,usuarios,repeticiones,rampa_s,peticiones,errores,p95_ms,peticiones_por_s,cpu_s,memoria_mb";

    static int codigo;

    record Resultado(long peticiones, long errores, double p95, double porSegundo) {
    }

    public static void main(String[] a) throws Exception {
        if (a.length < 2 || (a[0].equals("escalera") && a.length < 3)) {
            System.out.println("Uso: java capelo-rendimiento/Medir.java k6|jmeter|gatling USUARIOS [REPETICIONES] [RAMPA]");
            System.out.println("     java capelo-rendimiento/Medir.java escalera k6|jmeter|gatling 50,100,400 [UMBRAL_MS]");
            return;
        }
        Files.createDirectories(SALIDA);
        calentar();
        if (!a[0].equals("escalera")) {
            medir(a[0], Integer.parseInt(a[1]), a.length > 2 ? Integer.parseInt(a[2]) : 500,
                    a.length > 3 ? Integer.parseInt(a[3]) : 5);
            // k6 y Gatling devuelven error si no se cumplen sus umbrales
            System.exit(codigo);
        }
        double umbral = a.length > 3 ? Double.parseDouble(a[3]) : 500;
        for (String u : a[2].split(",")) {
            int usuarios = Integer.parseInt(u.trim());
            // Unas 30 000 peticiones por escalon, para que todos duren lo suficiente
            Resultado r = medir(a[1], usuarios, Math.max(50, 30000 / usuarios), 5);
            if (r.p95() > umbral || r.errores() > 0) {
                System.out.printf("%n>>> RNF-01 se incumple con %d usuarios: p95 = %.0f ms (umbral %.0f ms), errores = %d%n",
                        usuarios, r.p95(), umbral, r.errores());
                return;
            }
        }
        System.out.println("\n>>> Ningun escalon supero el umbral ni dio errores.");
    }

    /** 2000 peticiones que no se miden: la JVM del servidor compila el codigo caliente. */
    static void calentar() throws Exception {
        HttpClient c = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        HttpRequest r = HttpRequest.newBuilder(URI.create(
                URL + "/api/habitaciones?llegada=2027-03-10&salida=2027-03-13&huespedes=2")).build();
        try {
            for (int i = 0; i < 40; i++) {
                List<java.util.concurrent.CompletableFuture<HttpResponse<String>>> lote = new ArrayList<>();
                for (int k = 0; k < 50; k++) {
                    lote.add(c.sendAsync(r, HttpResponse.BodyHandlers.ofString()));
                }
                lote.forEach(java.util.concurrent.CompletableFuture::join);
            }
        } catch (java.util.concurrent.CompletionException e) {
            throw new IllegalStateException("El SRH no responde en " + URL + ". Arranquelo primero.", e);
        }
    }

    static Resultado medir(String herramienta, int usuarios, int repeticiones, int rampa) throws Exception {
        String base = herramienta + "-" + usuarios;
        Path registro = SALIDA.resolve(base + ".csv");
        Path consola = SALIDA.resolve(base + ".txt");
        Files.deleteIfExists(registro);
        List<String> orden = new ArrayList<>(WINDOWS ? List.of("cmd", "/c") : List.of());
        switch (herramienta) {
            case "jmeter" -> orden.addAll(List.of("jmeter", "-n",
                    "-t", "srh-api/pruebas-sistema/carga-busqueda.jmx",
                    "-Jusuarios=" + usuarios, "-Jrepeticiones=" + repeticiones, "-Jrampa=" + rampa,
                    "-Jjmeter.save.saveservice.output_format=csv",
                    "-Jjmeter.save.saveservice.print_field_names=true",
                    "-Jjmeter.save.saveservice.timestamp_format=ms",
                    "-j", SALIDA.resolve(base + ".log").toString(), "-l", registro.toString()));
            case "k6" -> orden.addAll(List.of("k6", "run", "-e", "USUARIOS=" + usuarios,
                    "-e", "REPETICIONES=" + repeticiones, "-e", "RAMPA=" + rampa, "-e", "URL=" + URL,
                    "--out", "csv=" + registro, "capelo-rendimiento/k6/busqueda.js"));
            case "gatling" -> orden.addAll(List.of("mvn", "-B", "-f", "capelo-rendimiento/gatling/pom.xml", "gatling:test",
                    "-Dusuarios=" + usuarios, "-Drepeticiones=" + repeticiones, "-Drampa=" + rampa, "-Durl=" + URL));
            default -> throw new IllegalArgumentException("Herramienta desconocida: " + herramienta);
        }
        System.out.println("\n== " + herramienta + ", " + usuarios + " usuarios x " + repeticiones);
        ProcessBuilder pb = new ProcessBuilder(orden).redirectErrorStream(true).redirectOutput(consola.toFile());
        pb.environment().put("K6_CSV_TIME_FORMAT", "unix_milli");
        Process p = pb.start();
        Map<Long, double[]> uso = new HashMap<>();
        while (p.isAlive()) {
            muestrear(p, uso);
            Thread.sleep(500);
        }
        if (!herramienta.equals("gatling") && !Files.exists(registro)) {
            System.out.println(Files.readString(consola));
            throw new IllegalStateException(herramienta + " no genero resultados. Revise el mensaje de arriba.");
        }
        codigo = p.exitValue();
        // El generador es el proceso que mas CPU uso; cmd, mvn y los scripts de arranque quedan fuera
        double[] mayor = uso.values().stream().max((x, y) -> Double.compare(x[0], y[0])).orElse(new double[2]);
        Resultado r = switch (herramienta) {
            case "jmeter" -> leerJmeter(registro);
            case "k6" -> leerK6(registro);
            default -> leerGatling(consola);
        };
        String fila = String.format(Locale.ROOT, "%s,%d,%d,%d,%d,%d,%.0f,%.0f,%.1f,%.0f", herramienta, usuarios,
                repeticiones, rampa, r.peticiones(), r.errores(), r.p95(), r.porSegundo(), mayor[0], mayor[1]);
        Path csv = SALIDA.resolve("mediciones.csv");
        if (!Files.exists(csv)) {
            Files.writeString(csv, CABECERA + System.lineSeparator());
        }
        Files.writeString(csv, fila + System.lineSeparator(), StandardOpenOption.APPEND);
        System.out.println(CABECERA + "\n" + fila + "\nSalida completa: " + consola);
        return r;
    }

    // ---- Recursos del generador: pid -> {segundos de CPU, pico de memoria en MB} ----

    static void muestrear(Process p, Map<Long, double[]> uso) {
        List<ProcessHandle> todos = new ArrayList<>(p.descendants().toList());
        todos.add(p.toHandle());
        for (ProcessHandle h : todos) {
            double cpu = h.info().totalCpuDuration().map(d -> d.toMillis() / 1000.0).orElse(0.0);
            double[] u = uso.computeIfAbsent(h.pid(), k -> new double[2]);
            u[0] = Math.max(u[0], cpu);
            if (cpu > 0.3) {
                u[1] = Math.max(u[1], memoriaMb(h.pid()));
            }
        }
    }

    static double memoriaMb(long pid) {
        List<String> orden = WINDOWS
                ? List.of("tasklist", "/FI", "PID eq " + pid, "/FO", "CSV", "/NH")
                : List.of("ps", "-o", "rss=", "-p", String.valueOf(pid));
        try {
            Process q = new ProcessBuilder(orden).start();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(q.getInputStream()))) {
                String linea;
                while ((linea = in.readLine()) != null) {
                    // En Windows la memoria es la ultima columna: "123.456 KB"
                    String kb = linea.substring(linea.lastIndexOf("\",\"") + 1).replaceAll("\\D", "");
                    if (!kb.isEmpty()) {
                        return Long.parseLong(kb) / 1024.0;
                    }
                }
            }
        } catch (IOException e) {
            return 0;
        }
        return 0;
    }

    // ---- Lectura de resultados ----

    static Resultado leerJmeter(Path archivo) throws IOException {
        List<String> filas = Files.readAllLines(archivo);
        List<String> c = List.of(filas.get(0).split(","));
        int ts = c.indexOf("timeStamp");
        int ms = c.indexOf("elapsed");
        int cod = c.indexOf("responseCode");
        List<double[]> v = new ArrayList<>();
        for (String f : filas.subList(1, filas.size())) {
            String[] x = f.split(",");
            // timeStamp de JMeter es el inicio de la peticion
            v.add(new double[] {Double.parseDouble(x[ts]), Double.parseDouble(x[ms]), x[cod].equals("200") ? 0 : 1});
        }
        return resumir(v);
    }

    static Resultado leerK6(Path archivo) throws IOException {
        List<double[]> v = new ArrayList<>();
        try (BufferedReader in = Files.newBufferedReader(archivo)) {
            List<String> c = List.of(in.readLine().split(","));
            int nombre = c.indexOf("metric_name");
            int ts = c.indexOf("timestamp");
            int valor = c.indexOf("metric_value");
            int cod = c.indexOf("status");
            String linea;
            while ((linea = in.readLine()) != null) {
                String[] x = linea.split(",", -1);
                if (x[nombre].equals("http_req_duration")) {
                    double ms = Double.parseDouble(x[valor]);
                    // timestamp de k6 es el fin de la peticion
                    v.add(new double[] {Double.parseDouble(x[ts]) - ms, ms, x[cod].equals("200") ? 0 : 1});
                }
            }
        }
        return resumir(v);
    }

    static Resultado resumir(List<double[]> v) {
        List<Double> tiempos = new ArrayList<>();
        double inicio = Double.MAX_VALUE;
        double fin = 0;
        long errores = 0;
        for (double[] x : v) {
            tiempos.add(x[1]);
            inicio = Math.min(inicio, x[0]);
            fin = Math.max(fin, x[0] + x[1]);
            errores += (long) x[2];
        }
        Collections.sort(tiempos);
        int n = tiempos.size();
        double p95 = tiempos.get((int) Math.ceil(n * 0.95) - 1);
        return new Resultado(n, errores, p95, n / ((fin - inicio) / 1000));
    }

    static Resultado leerGatling(Path consola) throws IOException {
        String t = Files.readString(consola);
        double[] total = numeros(t, "request count", 3);
        double p95 = numeros(t, "95th percentile", 1)[0];
        double rps = numeros(t, "mean (?:requests/sec|throughput)", 1)[0];
        if (p95 < 0) {
            System.out.println("No se encontro el resumen de Gatling. Lea " + consola + " o el informe HTML.");
        }
        return new Resultado((long) total[0], (long) Math.max(0, total[2]), p95, rps);
    }

    /** Los primeros n numeros que siguen a la etiqueta en la ultima linea que la contiene. */
    static double[] numeros(String texto, String etiqueta, int n) {
        double[] r = new double[n];
        java.util.Arrays.fill(r, -1);
        Matcher linea = Pattern.compile("(?m)^.*" + etiqueta + "([^\\r\\n]*)").matcher(texto);
        while (linea.find()) {
            Matcher num = Pattern.compile("\\d[\\d,]*(?:\\.\\d+)?").matcher(linea.group(1));
            for (int i = 0; i < n && num.find(); i++) {
                r[i] = Double.parseDouble(num.group().replace(",", ""));
            }
        }
        return r;
    }
}
