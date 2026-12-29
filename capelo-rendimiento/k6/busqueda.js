// Mismo escenario que srh-api/pruebas-sistema/carga-busqueda.jmx:
// USUARIOS usuarios, cada uno repite la busqueda REPETICIONES veces, sin pausas,
// y entran repartidos en RAMPA segundos.
import http from 'k6/http';
import { check, sleep } from 'k6';

const USUARIOS = Number(__ENV.USUARIOS || 50);
const REPETICIONES = Number(__ENV.REPETICIONES || 500);
const RAMPA = Number(__ENV.RAMPA || 5);
// RNF-01: con 50 usuarios, el 95 % responde en 500 ms o menos y sin errores
const UMBRAL_MS = Number(__ENV.UMBRAL_MS || 500);
const URL = __ENV.URL || 'http://localhost:8080';

export const options = {
  scenarios: {
    busqueda: {
      executor: 'per-vu-iterations',
      vus: USUARIOS,
      iterations: REPETICIONES,
      maxDuration: '30m',
    },
  },
  // Si no se cumplen, k6 termina con error y GitHub Actions marca la ejecucion en rojo
  thresholds: {
    checks: ['rate==1.0'],
    http_req_duration: [`p(95)<=${UMBRAL_MS}`],
  },
};

export default function () {
  if (__ITER === 0) {
    sleep((RAMPA * (__VU - 1)) / USUARIOS);
  }
  const r = http.get(`${URL}/api/habitaciones?llegada=2027-03-10&salida=2027-03-13&huespedes=2`);
  check(r, { 'Responde 200': (x) => x.status === 200 });
}
