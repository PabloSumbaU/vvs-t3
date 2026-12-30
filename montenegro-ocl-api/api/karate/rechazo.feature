@ignore
Feature: un pago rechazado
Scenario:
  Given url baseUrl
  And path 'reservas', id, 'pagos'
  And request { tarjeta: '4111111111110002' }
  When method post
  Then status 402
