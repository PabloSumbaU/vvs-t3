// @ts-check
const { test, expect } = require('@playwright/test');

// Requiere el SRH corriendo en http://localhost:8080
test('E2E-01: buscar, reservar, pagar y cancelar una habitacion doble', async ({ page }) => {
  // Fechas al azar para poder repetir la prueba sin reiniciar el sistema
  const fecha = dias => new Date(Date.now() + dias * 86400000).toISOString().slice(0, 10);
  const inicio = 30 + Math.floor(Math.random() * 300);

  await page.goto('http://localhost:8080/');
  await page.getByLabel('Llegada').fill(fecha(inicio));
  await page.getByLabel('Salida').fill(fecha(inicio + 3));
  await page.getByRole('button', { name: 'Buscar habitaciones' }).click();
  await expect(page.getByRole('status')).toContainText('habitaciones disponibles');

  await page.getByLabel('Habitación').selectOption('102');
  await page.getByLabel('Nombre').fill('Ana Vera');
  await page.getByLabel('Correo').fill('ana@correo.ec');
  await page.getByRole('button', { name: 'Reservar' }).click();
  await expect(page.getByRole('status')).toContainText('CONFIRMADA');

  await page.getByRole('button', { name: 'Pagar' }).click();
  await expect(page.getByRole('status')).toContainText('PAGADA. Total 345.00 USD');

  // Paso agregado: cancelar la reserva
  await page.getByRole('button', { name: 'Cancelar' }).click();
  await expect(page.getByRole('status')).toContainText('CANCELADA');
});