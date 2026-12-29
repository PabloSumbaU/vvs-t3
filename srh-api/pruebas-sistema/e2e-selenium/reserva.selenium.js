const { Builder, By, until } = require('selenium-webdriver');
const chrome = require('selenium-webdriver/chrome');

async function setDate(driver, element, isoDate) {
    await driver.executeScript(
        'arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event("input", { bubbles: true })); arguments[0].dispatchEvent(new Event("change", { bubbles: true }));',
        element,
        isoDate
    );
}

async function ejecutarFlujo(driver) {
    const fecha = (dias) => new Date(Date.now() + dias * 86400000).toISOString().slice(0, 10);
    const inicio = 30 + Math.floor(Math.random() * 300);

    await driver.get('http://localhost:8080/');

    // Buscar habitaciones (asignando fechas de forma segura para Chrome)
    const inputLlegada = await driver.findElement(By.xpath("//label[contains(.,'Llegada')]//input"));
    await setDate(driver, inputLlegada, fecha(inicio));

    const inputSalida = await driver.findElement(By.xpath("//label[contains(.,'Salida')]//input"));
    await setDate(driver, inputSalida, fecha(inicio + 3));

    await driver.findElement(By.xpath("//button[contains(.,'Buscar habitaciones')]")).click();
    await driver.wait(async () => {
        const text = await driver.findElement(By.css('[role="status"]')).getText();
        return text.includes('habitaciones disponibles');
    }, 5000);

    // Reservar
    const selectHab = await driver.findElement(By.xpath("//label[contains(.,'Habitación')]//select"));
    await selectHab.findElement(By.css('option[value="102"]')).click();

    await driver.findElement(By.xpath("//label[contains(.,'Nombre')]//input")).sendKeys('Ana Vera');
    await driver.findElement(By.xpath("//label[contains(.,'Correo')]//input")).sendKeys('ana@correo.ec');
    await driver.findElement(By.xpath("//button[contains(.,'Reservar')]")).click();
    await driver.wait(async () => {
        const text = await driver.findElement(By.css('[role="status"]')).getText();
        return text.includes('CONFIRMADA');
    }, 5000);

    // Pagar
    await driver.findElement(By.xpath("//button[contains(.,'Pagar')]")).click();
    await driver.wait(async () => {
        const text = await driver.findElement(By.css('[role="status"]')).getText();
        return text.includes('PAGADA. Total 345.00 USD');
    }, 5000);

    // Cancelar
    await driver.findElement(By.xpath("//button[contains(.,'Cancelar')]")).click();
    await driver.wait(async () => {
        const text = await driver.findElement(By.css('[role="status"]')).getText();
        return text.includes('CANCELADA');
    }, 5000);
}

(async () => {
    const options = new chrome.Options();
    options.addArguments('--headless=new');
    const driver = await new Builder().forBrowser('chrome').setChromeOptions(options).build();

    let ok = 0;
    let fail = 0;
    const t0 = Date.now();

    try {
        for (let i = 1; i <= 20; i++) {
            try {
                await ejecutarFlujo(driver);
                ok++;
                console.log(`Ejecucion ${i}/20: OK`);
            } catch (err) {
                fail++;
                console.log(`Ejecucion ${i}/20: FAIL -> ${err.message}`);
            }
        }
    } finally {
        await driver.quit();
    }

    const totalSeg = ((Date.now() - t0) / 1000).toFixed(1);
    console.log(`RESUMEN SELENIUM: ${ok} pasaron, ${fail} fallaron en ${totalSeg} s`);
})();