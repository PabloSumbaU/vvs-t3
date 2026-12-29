# Bases de datos: H2, Testcontainers y DbUnit (Capelo)

Los mismos casos sobre el esquema de reservas, en H2 y en PostgreSQL. Requiere JDK 17 o 21 y Maven 3.9 o superior. Docker solo hace falta para PostgreSQL; sin Docker, esas pruebas corren en GitHub Actions.

Los comandos se ejecutan desde la raíz del repositorio, en una ruta sin espacios, tildes ni `&`.

```
mvn -f srh-datos/pom.xml test -Psin-docker    # H2 y DbUnit sobre H2: 40 pruebas
mvn -f srh-datos/pom.xml test                 # todo, con Docker: 78 pruebas
mvn -f srh-datos/pom.xml test -Pmedicion      # tiempos, con Docker: srh-datos/target/tiempos.csv
```

Las pruebas están en `src/test/java/.../srh/capelo/` y sus datos en `src/test/resources/capelo/`.

Los mismos casos (`CasosEsquema`) se ejecutan de cuatro formas:

| Clase | Motor | Datos de partida |
|---|---|---|
| `EsquemaH2Test` | H2 | INSERT |
| `EsquemaPostgresTest` | PostgreSQL 16 (Testcontainers) | INSERT |
| `DbUnitH2Test` | H2 | `capelo/datos/partida.xml` |
| `DbUnitPostgresTest` | PostgreSQL 16 (Testcontainers) | `capelo/datos/partida.xml` |

- `BD-01` a `BD-13`: lo que el esquema hace bien y las diferencias entre motores.
- `H-01` a `H-05`: **hallazgos**. Pasan porque documentan un defecto del esquema: aceptan algo que la regla de negocio prohíbe. Si se corrige el esquema, deben fallar.
- `DU-01` y `DU-02`: solo en DbUnit, comparan la tabla completa con un XML.

Sin Docker, también se puede usar un PostgreSQL instalado: defina `SRH_PG_URL`, `SRH_PG_USUARIO` y `SRH_PG_CLAVE`. Use una base vacía, porque **las pruebas borran el esquema `public`**.

GitHub Actions ejecuta las 78 pruebas y mide los tiempos con `.github/workflows/capelo-bases-de-datos.yml`. También se puede lanzar a mano desde la pestaña Actions.
