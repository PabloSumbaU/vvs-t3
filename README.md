# Dobles de prueba y seguridad dinámica

Comparación de herramientas sobre el Sistema de Reserva de Hoteles (SRH):

- **Categoría A, dobles de prueba:** Mockito, EasyMock y WireMock, comparados con el espía escrito a mano.
- **Categoría B, seguridad dinámica:** OWASP ZAP y Nuclei, con una revisión manual.

El proyecto base y su documentación original están en [LEEME.md](LEEME.md). La etiqueta `base` marca la versión sin cambios.

## Requisitos

| Programa | Versión usada | Para qué |
|---|---|---|
| JDK | 21 (sirve 17) | Todo |
| Maven | 3.9 o superior | Compilar y probar. IntelliJ IDEA ya lo incluye |
| Git | Cualquiera reciente | Descargar el repositorio |
| Node.js | 20 o superior | Solo la revisión manual de seguridad |
| [ZAP](https://www.zaproxy.org/download/) | 2.17.1 | Solo el escaneo con ZAP |
| [Nuclei](https://github.com/projectdiscovery/nuclei/releases/tag/v3.11.1) | 3.11.1 | Solo el escaneo con Nuclei |

Mockito, EasyMock y WireMock no se instalan: Maven los descarga. Los comandos son para PowerShell en Windows. Use una ruta sin espacios ni tildes.

```powershell
git clone https://github.com/PabloSumbaU/vvs-t3.git C:\vvs\t3
```

## Categoría A: dobles de prueba

```powershell
cd C:\vvs\t3\srh-api
mvn test "-Dtest=PagosMockitoTest"
mvn test "-Dtest=PagosEasyMockTest"
mvn test "-Dtest=PagosWireMockTest"
```

Cada comando debe terminar con `Tests run: 5, Failures: 0` y `BUILD SUCCESS`. Con `mvn test` se ejecuta la suite completa: 62 pruebas.

En IntelliJ: abra la carpeta `srh-api`, espere a que Maven termine y ejecute cada clase con la flecha verde.

| Caso | Qué comprueba |
|---|---|
| DP-01 | Pago aprobado: queda `PAGADA` y se envía un correo |
| DP-02 | Pago rechazado: sigue `CONFIRMADA` y no se envía correo |
| DP-03 | La pasarela no responde: el error se propaga y no cuenta como intento fallido |
| DP-04a | El correo falla al pagar: el cobro ya se hizo |
| DP-04b | El correo falla al cancelar: **se reembolsa dos veces (defecto)** |

DP-04b pasa porque documenta el defecto actual. Para verlo fallar, exija un solo reembolso:

| Clase | Cambie | Por |
|---|---|---|
| `PagosMockitoTest` | `times(2)` | `times(1)` |
| `PagosEasyMockTest` | `expectLastCall().times(2);` | `expectLastCall().once();` |
| `PagosWireMockTest` | `verify(2,` | `verify(1,` |

## Categoría B: seguridad dinámica

**Escanee solo su copia local.** Escanear sistemas ajenos sin permiso puede ser ilegal.

### 1. Iniciar el SRH

En una terminal que quede abierta:

```powershell
cd C:\vvs\t3\srh-api
mvn compile
java "-Dsrh.puerto=9090" -cp target/classes ec.edu.ucuenca.vvs.srh.SrhApp
```

Espere a ver `SRH 1.0 en http://localhost:9090` antes de escanear. Si un escaneo no muestra nada, compruebe que esa página abre y repítalo.

Los datos están en memoria. Reinicie el SRH antes de cada herramienta para partir del mismo estado.

### 2. ZAP

En otra terminal, con la ventana de ZAP cerrada:

```powershell
cd "C:\Program Files\ZAP\Zed Attack Proxy"
java -jar zap-2.17.1.jar -cmd -silent -autorun C:\vvs\t3\pruebas-seguridad\zap\plan.yaml
```

Termina con `Automation plan succeeded!`. El informe queda en `pruebas-seguridad/zap/informes/zap.html`, con 6 tipos de alerta.

### 3. Nuclei

Descomprima Nuclei en `C:\vvs\nuclei` y ejecute la plantilla propia:

```powershell
$env:DISABLE_NUCLEI_TEMPLATES_PUBLIC_DOWNLOAD = "true"
C:\vvs\nuclei\nuclei.exe -duc -ni -t C:\vvs\t3\pruebas-seguridad\nuclei\reserva-ajena.yaml -u http://127.0.0.1:9090
```

Debe mostrar `[srh-reserva-ajena] [http] [high]`. Use `127.0.0.1` y no `localhost`: en nuestras pruebas Nuclei no resolvió `localhost` y terminó sin resultados.

Las plantillas públicas se ejecutan en GitHub Actions, porque Windows Defender bloquea su descarga. No desactive el antivirus.

### 4. Revisión manual

```powershell
node C:\vvs\t3\pruebas-seguridad\manual\revision.mjs
```

Comprueba el acceso a reservas ajenas, la exposición de datos, las entradas extremas y los mensajes de error. Hay una salida de ejemplo en `pruebas-seguridad/manual/resultado.txt`.

## Bases de datos y rendimiento

Parte de Christian Capelo. Cada carpeta tiene su guía:

- **[Bases de datos](srh-datos/README.md):** H2, Testcontainers con PostgreSQL y DbUnit.
- **[Rendimiento](capelo-rendimiento/README.md):** JMeter, k6 y Gatling.

## Esquemas conceptuales y pruebas de API

Parte de Ronny Montenegro: **[guía](montenegro-ocl-api/README.md)** de USE, Alloy, Eclipse OCL, Newman, Karate y REST Assured.

## GitHub Actions

| Flujo | Cuándo corre | Qué hace |
|---|---|---|
| `pruebas.yml` | En cada push | Pruebas de dobles y suite completa |
| `seguridad.yml` | Al cambiar `pruebas-seguridad/`, o a mano | Nuclei con la plantilla propia y las públicas |
| `capelo-bases-de-datos.yml` | Al cambiar `srh-datos/`, o a mano | Las 78 pruebas en H2 y PostgreSQL, y sus tiempos |
| `capelo-rendimiento.yml` | Al cambiar `capelo-rendimiento/` o el código de `srh-api`, o a mano | k6 con 50 usuarios contra RNF-01 |
| `montenegro-ocl-api.yml` | Al cambiar `montenegro-ocl-api/`, `srh-api/` o `srh-datos/use/`, o a mano | REST Assured, Newman, Karate, USE y Alloy |

Los informes se descargan desde cada ejecución, en la sección *Artifacts*.

## Cambios respecto al proyecto base

- `srh-api/src/main/.../externo/PasarelaPagosHttp.java`: adaptador HTTP de la pasarela que exige WireMock. La aplicación sigue usando `PasarelaPagosSimulada`.
- `srh-api/pom.xml`: dependencias de prueba de Mockito 5.25.0, EasyMock 5.7.0 y WireMock 3.13.3.
- `srh-api/src/test/.../dobles/`: las pruebas de los tres dobles.
- `pruebas-seguridad/` y `.github/workflows/`: escaneos y ejecución automática.
