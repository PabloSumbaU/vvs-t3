# Esquemas conceptuales/OCL y pruebas de API (Ronny Montenegro)

- **Categoría A:** USE, Alloy Analyzer y Eclipse OCL sobre el esquema Habitación–Reserva.
- **Categoría B:** Newman, Karate y REST Assured con los casos PS-01 a PS-06.

Se reutilizan `srh-datos/use/srh.use`, la colección de `srh-api/pruebas-sistema/` y `ApiReservasTest`.

## Requisitos
JDK 21, Python 3.10+, Node 20+ y Maven 3.9+. Use una ruta sin espacios ni tildes.

Descargue en `montenegro-ocl-api/tools/`:

- [USE 7.1.1](https://github.com/useocl/use/releases/download/v7.1.1/use-7.1.1.zip) (descomprimir)
- [Alloy 6.2.0](https://github.com/AlloyTools/org.alloytools.alloy/releases/download/v6.2.0/org.alloytools.alloy.dist.jar) (guardar como `alloy.jar`)
- [Karate 1.4.1](https://github.com/karatelabs/karate/releases/download/v1.4.1/karate-1.4.1.jar) (guardar como `karate.jar`)

Los comandos son para PowerShell, desde la raíz del repositorio.

## Esquemas conceptuales (IC-01 a IC-12, original y corregido)

```powershell
python montenegro-ocl-api/scripts/ejecutar_ocl.py montenegro-ocl-api/tools/use-7.1.1/lib/use-gui.jar montenegro-ocl-api/tools/alloy.jar
```

Original: 8 de 12 casos coinciden con el dominio. Corregido: 12 de 12. Los casos se definen en `scripts/generar_casos.py`; al ejecutarlo regenera los `.soil`, `.xmi` y `.als`.

**Eclipse OCL (manual):** importe `ocl/eclipse-ocl/embebido/` en un proyecto de Eclipse Modeling Tools con el SDK de OCL. Abra cada instancia de `original/instancias/` con *Sample Reflective Ecore Model Editor* y ejecute *Validate* sobre `Hotel`; repita en `corregido/instancias/`. Las reglas están dentro de cada `srh.ecore`, porque al cargarlas desde un documento `.ocl` aparte con *Load Document*, *Validate* no aplicó ninguna.

Resultado: 8 de 12 con el original y 12 de 12 con el corregido.

## Pruebas de API

Con el puerto 8080 libre, el script arranca y detiene el SRH en cada corrida (10 para el tiempo y 200 para la estabilidad, cerca de 30 minutos):

```powershell
python montenegro-ocl-api/scripts/medir_api.py montenegro-ocl-api/tools/karate.jar 10 200
```

A mano, con el SRH arrancado en otra terminal:

```powershell
npx newman@6.2.3 run srh-api/pruebas-sistema/SRH.postman_collection.json
java -jar montenegro-ocl-api/tools/karate.jar -g montenegro-ocl-api/api/karate montenegro-ocl-api/api/karate/reservas.feature
```

REST Assured levanta su propio servidor (aún sin medir):

```powershell
mvn -f srh-api/pom.xml test "-Dtest=ApiReservasTest"
```

**Hallazgo:** la colección de Postman elige fechas al azar y a veces chocan; falla cerca del 6 % de las veces sin cambios en el código. Para integración continua se usa `api/postman/SRH.sin_choques.postman_collection.json`, con fechas separadas; la original se conserva para reproducir el hallazgo.
