// @ts-check
// Requiere el SRH corriendo en http://localhost:8080 (ver LEEME.md).
const { defineConfig } = require('@playwright/test');

module.exports = defineConfig({
  testDir: '.',
  use: {
    headless: true,
    // Si no puede descargar los navegadores de Playwright, use el Chrome instalado:
    // channel: 'chrome',
  },
});
