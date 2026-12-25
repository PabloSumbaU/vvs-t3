// Revision manual de seguridad del SRH local. Uso: node revision.mjs (con el SRH recien iniciado en el puerto 9090)
const base = 'http://localhost:9090';

async function pedir(titulo, metodo, ruta, cuerpo, cabeceras = {}) {
  let r;
  try {
    r = await fetch(base + ruta, { method: metodo, headers: cabeceras,
      body: cuerpo && JSON.stringify(cuerpo), signal: AbortSignal.timeout(3000) });
  } catch (e) {
    console.log(`- ${titulo}\n  ${metodo} ${ruta} -> SIN RESPUESTA en 3 s (${e.name})`);
    return '';
  }
  const texto = await r.text();
  console.log(`- ${titulo}\n  ${metodo} ${ruta.slice(0, 90)} -> ${r.status} ${texto.slice(0, 260)}`);
  return texto;
}
const reserva = (cambios) => ({ habitacion: 102, cliente: 'Ana Vera', correo: 'ana@correo.ec',
  llegada: '2027-03-10', salida: '2027-03-13', huespedes: 2, ...cambios });

console.log('\n1. Acceso a una reserva ajena (Ana crea y paga; otra persona solo conoce el id)');
const id = JSON.parse(await pedir('Ana crea', 'POST', '/api/reservas', reserva())).id;
await pedir('Ana confirma', 'POST', `/api/reservas/${id}/confirmacion`);
await pedir('Ana paga', 'POST', `/api/reservas/${id}/pagos`, { tarjeta: '4111111111111111' });
await pedir('Un extrano la consulta', 'GET', `/api/reservas/${id}`);
await pedir('Un extrano la cancela', 'POST', `/api/reservas/${id}/cancelacion`);

console.log('\n2. Exposicion de datos: ver arriba nombre, fechas y tarjeta en la consulta del extrano');

console.log('\n3. Entradas extremas');
await pedir('Fecha pasada', 'POST', '/api/reservas', reserva({ llegada: '2020-03-10', salida: '2020-03-13' }));
await pedir('Huespedes negativos', 'GET', '/api/habitaciones?llegada=2027-03-10&salida=2027-03-13&huespedes=-5');
await pedir('Script como nombre', 'POST', '/api/reservas',
  reserva({ habitacion: 103, cliente: '<script>alert(1)</script>' }));
await pedir('Nombre de 100 000 letras (StackOverflowError en Json.leer)', 'POST', '/api/reservas',
  reserva({ habitacion: 201, cliente: 'A'.repeat(100_000) }));

console.log('\n4. Mensajes de error');
await pedir('Id inexistente', 'GET', '/api/reservas/9999');
await pedir('URL mal formada', 'GET', '/api/habitaciones?llegada=%zz');

console.log('\n5. Alerta "User Agent Fuzzer" de ZAP: mismo navegador, dos veces seguidas');
const otra = JSON.parse(await pedir('Crear', 'POST', '/api/reservas', reserva({ habitacion: 202 }))).id;
for (const vez of ['Primera', 'Segunda']) {
  await pedir(`${vez} cancelacion`, 'POST', `/api/reservas/${otra}/cancelacion`, undefined, { 'User-Agent': 'igual' });
}
