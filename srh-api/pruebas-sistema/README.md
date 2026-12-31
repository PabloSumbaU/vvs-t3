# Pruebas de Propiedades (Categoría A) y E2E (Categoría B) — Bruno Vinicio Yanza

## Categoría A: Pruebas basadas en propiedades (`jqwik`, `junit-quickcheck`, `QuickTheories`)
Desde la carpeta `srh-api`:
- `mvn test -Dtest="ec.edu.ucuenca.vvs.srh.propiedades.*Test"`

## Categoría B: Pruebas E2E

### 1. Playwright
Requisitos: servidor `SrhApp` corriendo en `http://localhost:8080`.
- `cd srh-api/pruebas-sistema/e2e`
- `npm install`
- `npm test`
- Para ejecutar 20 repeticiones: `npx playwright test --repeat-each=20`

### 2. Cypress
- `cd srh-api/pruebas-sistema/e2e-cypress`
- `npm install`
- `npx cypress run --spec cypress/e2e/reserva.cy.js`

### 3. Selenium WebDriver
- `cd srh-api/pruebas-sistema/e2e-selenium`
- `npm install`
- `node reserva.selenium.js`