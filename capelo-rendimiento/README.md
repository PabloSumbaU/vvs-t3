# Rendimiento: JMeter, k6 y Gatling (Capelo)

La misma búsqueda de habitaciones con las tres herramientas. Requiere JDK 17 o 21, Maven 3.9 o superior, JMeter 5.6 (con su carpeta `bin` en el PATH) y k6.

Los comandos se ejecutan desde la raíz del repositorio, en una ruta sin espacios, tildes ni `&`.

1. Arranque el sistema en una terminal y déjela abierta:

```
mvn -f srh-api/pom.xml compile
java -cp srh-api/target/classes ec.edu.ucuenca.vvs.srh.SrhApp
```

2. En otra terminal, ejecute la misma carga con cada herramienta (50 usuarios, 500 búsquedas cada uno, entrada en 5 s):

```
java capelo-rendimiento/Medir.java jmeter 50 500 5
java capelo-rendimiento/Medir.java k6 50 500 5
java capelo-rendimiento/Medir.java gatling 50 500 5
```

3. Busque con cuántos usuarios se incumple RNF-01 (el 95 % de las búsquedas responde en 500 ms o menos y sin errores). Se detiene en el primer escalón que lo incumple:

```
java capelo-rendimiento/Medir.java escalera k6 "50,100,400,800,1000,1200,1400,1600"
```

Cada ejecución agrega una fila a `capelo-rendimiento/resultados/mediciones.csv`: p95, peticiones por segundo, errores, y CPU y memoria del generador. La salida completa de la herramienta queda en la misma carpeta.

Por qué 500 repeticiones y no las 10 del plan original: una búsqueda dura unos 43 ms, así que con 10 repeticiones cada usuario termina en menos de medio segundo, mientras los 50 entran a lo largo de 5 s. Nunca hay 50 usuarios a la vez.

Cierre los programas pesados antes de medir y repita cada medición tres veces.

### Sin el medidor

```
jmeter -n -t srh-api/pruebas-sistema/carga-busqueda.jmx -Jrepeticiones=500 -l resultados.jtl -e -o reporte
k6 run -e USUARIOS=50 -e REPETICIONES=500 capelo-rendimiento/k6/busqueda.js
mvn -f capelo-rendimiento/gatling/pom.xml gatling:test -Dusuarios=50 -Drepeticiones=500
```

GitHub Actions comprueba RNF-01 con k6 en `.github/workflows/capelo-rendimiento.yml` y marca la ejecución en rojo si no se cumple.
