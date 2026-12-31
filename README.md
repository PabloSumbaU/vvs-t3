# T3: comparación de herramientas de prueba sobre el SRH

Trabajo T3 de Verificación y Validación del Software, Universidad de Cuenca. Cada integrante compara herramientas de dos categorías sobre el mismo proyecto: el Sistema de Reserva de Hoteles (SRH).

## Integrantes y guías

Cada guía explica cómo instalar y ejecutar esa parte en una máquina nueva.

| Integrante | Categoría A | Categoría B | Guía |
|---|---|---|---|
| Pablo Sumba | Dobles de prueba: Mockito, EasyMock, WireMock | Seguridad dinámica: OWASP ZAP, Nuclei | [Dobles y seguridad](sumba-dobles-y-seguridad/README.md) |
| Christian Capelo | Bases de datos: H2, Testcontainers, DbUnit | Rendimiento: JMeter, k6, Gatling | [Bases de datos](srh-datos/README.md) y [rendimiento](capelo-rendimiento/README.md) |
| Ronny Montenegro | Esquemas conceptuales y OCL: USE, Alloy, Eclipse OCL | Pruebas de API: Newman, Karate, REST Assured | [OCL y API](montenegro-ocl-api/README.md) |
| Vinicio Yanza | Propiedades: jqwik, junit-quickcheck, QuickTheories | Punta a punta: Playwright, Selenium, Cypress | [Propiedades y punta a punta](srh-api/pruebas-sistema/README.md) |
| Rafael | Mutación: PIT, Major, LittleDarwin | Generación automática: Randoop, EvoSuite, asistente de IA | Pendiente de unir |

## Cómo empezar

Todas las partes usan JDK 21 y Maven 3.9 o superior. Lo demás depende de cada guía. Use una ruta sin espacios, tildes ni `&`.

```powershell
git clone https://github.com/PabloSumbaU/vvs-t3.git C:\vvs\t3
cd C:\vvs\t3\srh-api
mvn test
```

Debe terminar con `BUILD SUCCESS`.

## Carpetas

| Carpeta | Contenido |
|---|---|
| `srh-api/` | Sistema de reservas y sus pruebas |
| `srh-api/pruebas-sistema/` | Guía de propiedades y pruebas punta a punta con Playwright, Selenium y Cypress |
| `srh-datos/` | Esquema de base de datos y sus pruebas |
| `sumba-dobles-y-seguridad/` | Guía de dobles de prueba y seguridad |
| `pruebas-seguridad/` | Escaneos con ZAP y Nuclei, y revisión manual |
| `capelo-rendimiento/` | Pruebas de carga y sus resultados |
| `montenegro-ocl-api/` | Esquemas, reglas OCL y pruebas de API |

El proyecto base y su documentación original están en [LEEME.md](LEEME.md). La etiqueta `base` marca la versión sin cambios.

## GitHub Actions

| Flujo | Cuándo corre | Qué hace |
|---|---|---|
| `pruebas.yml` | En cada push | Pruebas de dobles y suite completa |
| `seguridad.yml` | Al cambiar `pruebas-seguridad/`, o a mano | Nuclei con la plantilla propia y las públicas |
| `capelo-bases-de-datos.yml` | Al cambiar `srh-datos/`, o a mano | Las 78 pruebas en H2 y PostgreSQL, y sus tiempos |
| `capelo-rendimiento.yml` | Al cambiar `capelo-rendimiento/` o el código de `srh-api`, o a mano | k6 con 50 usuarios contra RNF-01 |
| `montenegro-ocl-api.yml` | Al cambiar `montenegro-ocl-api/`, `srh-api/` o `srh-datos/use/`, o a mano | REST Assured, Newman, Karate, USE y Alloy |

Los informes se descargan desde cada ejecución, en la sección *Artifacts*.
