Feature: Casos de sistema PS-01 a PS-06 del SRH

Background:
  * url baseUrl
  * def LocalDate = Java.type('java.time.LocalDate')
  * def fechas = function(n){ var d = LocalDate.now().plusDays(30 + n * 10); return { llegada: d + '', salida: d.plusDays(3) + '' } }
  * def reserva = function(f){ return { habitacion: 102, cliente: 'Ana Vera', correo: 'ana@correo.ec', llegada: f.llegada, salida: f.salida, huespedes: 2 } }

Scenario: PS-01 crear, confirmar y pagar
  * def f = fechas(1)
  Given path 'habitaciones'
  And params { llegada: '#(f.llegada)', salida: '#(f.salida)', huespedes: 2 }
  When method get
  Then status 200
  And match response[*].numero contains 102
  Given path 'reservas'
  And request reserva(f)
  When method post
  Then status 201
  And match response contains { estado: 'CREADA', total: 345 }
  * def id = response.id
  Given path 'reservas', id, 'confirmacion'
  When method post
  Then status 200
  And match response.estado == 'CONFIRMADA'
  Given path 'reservas', id, 'pagos'
  And request { tarjeta: '4111111111111111' }
  When method post
  Then status 200
  And match response.estado == 'PAGADA'

Scenario: PS-02 la busqueda incluye toda habitacion con capacidad suficiente
  * def f = fechas(2)
  Given path 'habitaciones'
  And params { llegada: '#(f.llegada)', salida: '#(f.salida)', huespedes: 2 }
  When method get
  Then status 200
  And match response[*].numero contains [102, 103, 201, 202]

Scenario: PS-03 reserva inexistente
  Given path 'reservas', 9999
  When method get
  Then status 404
  And match response.error == 'RESERVA_NO_EXISTE'

Scenario: PS-04 huespedes no entero
  * def cuerpo = reserva(fechas(3))
  * set cuerpo.huespedes = 2.5
  Given path 'reservas'
  And request cuerpo
  When method post
  Then status 400
  And match response.error == 'ERROR_HUESPEDES'

Scenario: PS-05 al tercer pago rechazado la reserva se cancela
  Given path 'reservas'
  And request reserva(fechas(4))
  When method post
  Then status 201
  * def id = response.id
  Given path 'reservas', id, 'confirmacion'
  When method post
  Then status 200
  * def rechazar =
  """
  function(esperado) {
    var r = karate.call('rechazo.feature', { id: id });
    if (r.response.estado != esperado) karate.fail('estado ' + r.response.estado + ', se esperaba ' + esperado);
  }
  """
  * rechazar('CONFIRMADA')
  * rechazar('CONFIRMADA')
  * rechazar('CANCELADA')

Scenario: PS-06 solo se muestran los 4 ultimos digitos
  Given path 'reservas'
  And request reserva(fechas(5))
  When method post
  Then status 201
  * def id = response.id
  Given path 'reservas', id, 'confirmacion'
  When method post
  Then status 200
  Given path 'reservas', id, 'pagos'
  And request { tarjeta: '4111111111111111' }
  When method post
  Then status 200
  Given path 'reservas', id
  When method get
  Then status 200
  And match response.tarjeta == '**** 1111'
