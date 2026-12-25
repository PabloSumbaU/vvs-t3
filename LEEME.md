# T3 · Proyecto base común

Verificación y Validación del Software · Universidad de Cuenca

Esta carpeta es el punto de partida de todos los grupos para el Trabajo T3. Todos comparan sus herramientas sobre el mismo código y con la misma suite de referencia, así que las mediciones de un grupo se pueden contrastar con las del otro.

## Contenido

| Carpeta | Qué es | Categorías que la usan |
|---|---|---|
| `srh-api/` | Sistema de Reserva de Hoteles: dominio, servicios con dependencias externas (pasarela de pagos y correo), API REST, página web y pruebas de sistema. Versión estable: todas sus pruebas pasan. | Dobles de prueba, mutación, propiedades, generación automática, rendimiento, seguridad, punta a punta, API y gestión de pruebas |
| `srh-datos/` | Esquema de reservas de la Sesión 14: base de datos H2 con restricciones y trigger, y el esquema conceptual en USE con las configuraciones IC-01 a IC-04. | Bases de datos y esquemas conceptuales (OCL) |

## Requisitos

- JDK 17 o 21 y Maven 3.9 o superior. IntelliJ IDEA Community es suficiente.
- Node.js 20 o superior, para Newman y Playwright.
- Según la categoría: Apache JMeter 5.6, Docker (Testcontainers, OWASP ZAP, Kiwi TCMS) o USE 7.
- Una ruta sin tildes, espacios ni símbolos como `&` (por ejemplo, `C:\vvs\t3`). Con un `&` en la ruta, Maven falla en Windows.

## Cómo empezar

1. Copien esta carpeta a un repositorio privado de GitHub del grupo y agreguen al docente como colaborador.
2. Hagan el primer commit sin cambios y etiquétenlo `base`. Todas sus mediciones se comparan contra esa versión.
3. No modifiquen el código de `src/main` salvo que su categoría lo exija (por ejemplo, el adaptador HTTP de la pasarela para WireMock). Si lo hacen, registren el cambio en el informe.

## srh-api

### Compilar y probar

```
cd srh-api
mvn test
```

Resultado esperado: `BUILD SUCCESS`, sin fallos.

| Clase de prueba | Nivel | Qué prueba |
|---|---|---|
| `dominio/CalculadoraReservaTest` | Unidad | RF-08: 14 casos válidos y 8 inválidos (particiones y valores límite) |
| `dominio/PoliticaReembolsoTest` | Unidad | RF-10: 7 casos, incluidos los límites de 48 h y 24 h |
| `integracion/PagosPasarelaTest` | Integración | Par ServicioPagos – PasarelaPagos, con el espía `PasarelaEspia` |
| `integracion/PagosPoliticaTest` | Integración | Par ServicioPagos – PoliticaReembolso, con reloj fijo |
| `integracion/DisponibilidadReservasTest` | Integración | Par ServicioDisponibilidad – RepositorioReservas |
| `integracion/ReservasNotificadorTest` | Integración | Par ServicioReservas – Notificador |
| `sistema/ApiReservasTest` | Sistema | API con REST Assured: levanta el sistema completo en un puerto libre |

Las dos primeras son la **suite escrita a mano de referencia** para las categorías de generación automática y de mutación.

### Cobertura y mutación

```
mvn -Pcobertura verify
mvn -Pmutacion test-compile org.pitest:pitest-maven:mutationCoverage
```

Los informes quedan en `target/site/jacoco/index.html` y en `target/pit-reports/`. PIT muta las clases del paquete `dominio` con sus pruebas unitarias.

### Arrancar el sistema

```
mvn compile
java -cp target/classes ec.edu.ucuenca.vvs.srh.SrhApp
```

Queda en http://localhost:8080 (página web) y http://localhost:8080/api (API). Para otro puerto: `java -Dsrh.puerto=9090 -cp target/classes ec.edu.ucuenca.vvs.srh.SrhApp`. Los datos se guardan en memoria: al reiniciar, el sistema vuelve al estado inicial.

| Operación | Qué hace |
|---|---|
| `GET /api/habitaciones?llegada=…&salida=…&huespedes=…` | Busca habitaciones disponibles |
| `POST /api/reservas` | Crea una reserva |
| `GET /api/reservas/{id}` | Consulta una reserva |
| `POST /api/reservas/{id}/confirmacion` | Confirma y envía el correo |
| `POST /api/reservas/{id}/pagos` | Cobra con la pasarela |
| `POST /api/reservas/{id}/cancelacion` | Cancela y calcula el reembolso |

Datos iniciales: habitaciones 101 (simple, 45,00), 102 (doble, 100,00), 103 (doble, 79,99), 201 (triple, 120,00), 202 (familiar, 150,00) y 203 (doble, fuera de servicio).
Pasarela simulada: aprueba toda tarjeta de 16 dígitos, salvo las terminadas en `0002`. Use `4111111111111111` para un pago aprobado y `4111111111110002` para uno rechazado. No use tarjetas reales.

### Pruebas de sistema ya preparadas (`pruebas-sistema/`)

Con el sistema arrancado:

| Herramienta | Comando | Resultado esperado |
|---|---|---|
| Postman / Newman | `npx newman run pruebas-sistema/SRH.postman_collection.json` | Flujo principal y casos PS-02 a PS-06: 25 aserciones, 0 fallos |
| JMeter | `jmeter -n -t pruebas-sistema/carga-busqueda.jmx -l resultados.jtl -e -o reporte` | Búsqueda con 50 usuarios y 10 repeticiones (`-Jusuarios=…`, `-Jrepeticiones=…`, `-Jrampa=…` para cambiarlos) |
| Playwright | `cd pruebas-sistema/e2e`, `npm install`, `npx playwright install chromium`, `npm test` | E2E-01: buscar, reservar y pagar. 1 prueba, pasa |

Si `npx playwright install` no puede descargar el navegador, quite el comentario de `channel: 'chrome'` en `playwright.config.js` para usar el Chrome instalado.

## srh-datos

```
cd srh-datos
mvn test
```

- `src/main/resources/esquema.sql`: tablas `habitacion`, `cliente` y `reserva` con sus restricciones, y el trigger `tr_sin_solapamiento`.
- `TriggerSolapamiento.java`: cuerpo del trigger. En H2 se escribe en Java; en PostgreSQL deberán escribirlo en PL/pgSQL.
- `BaseDatos.java`: crea una base H2 en memoria, vacía y privada para cada prueba.
- `EsquemaReservaTest.java`: casos BD-01 y BD-02 de ejemplo, con los códigos SQLSTATE de H2.
- `use/srh.use`: esquema conceptual con las invariantes FechasEnOrden y SinSolapamiento.
- `use/IC-01.soil` a `use/IC-04.soil`: las configuraciones de la Sesión 14. Cada archivo indica si en el dominio es válida o inválida.

En USE: `open use/srh.use`, luego `open use/IC-01.soil` y `check`.

El esquema se entrega tal como en la Sesión 14. Que acepte o rechace lo que no debe es parte de lo que su investigación debe encontrar.

## Reglas para comparar

- El escenario es el mismo para todas las herramientas de su categoría (ver el enunciado del T3).
- Registren la versión exacta de cada herramienta, del JDK y del sistema operativo.
- Las mediciones de tiempo se toman en la misma máquina y sin otros programas pesados abiertos.
- Si una herramienta exige un cambio en el proyecto (una dependencia, un plugin, un adaptador), háganlo en una rama propia de esa herramienta.
