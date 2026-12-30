module srh_corregido
abstract sig Estado {}
one sig CREADA, CONFIRMADA, PAGADA, CANCELADA extends Estado {}
sig Habitacion { capacidad: one Int }
sig Reserva { habitacion: one Habitacion, llegada, salida, huespedes: one Int, estado: one Estado }

pred FechasEnOrden { all r: Reserva | r.llegada < r.salida }
pred cruzan[a, b: Reserva] { a.llegada < b.salida and b.llegada < a.salida }
pred SinSolapamiento { all disj a, b: Reserva |
  (a.habitacion = b.habitacion and a.estado != CANCELADA and b.estado != CANCELADA) implies
  (a.salida <= b.llegada or b.salida <= a.llegada) }
pred CapacidadSuficiente { all r: Reserva | r.huespedes >= 1 and r.huespedes <= r.habitacion.capacidad }
pred Invariantes { FechasEnOrden and SinSolapamiento and CapacidadSuficiente }

// Propiedades del dominio: un contraejemplo significa que el esquema esta mal
assert SinSobrecupo { Invariantes implies all r: Reserva | r.huespedes >= 1 and r.huespedes <= r.habitacion.capacidad }
assert SinDobleOcupacion { Invariantes implies all disj a, b: Reserva |
  (a.habitacion = b.habitacion and a.estado + b.estado in CREADA + CONFIRMADA + PAGADA) implies not cruzan[a, b] }
pred CanceladaNoBloquea { Invariantes and some disj a, b: Reserva |
  a.habitacion = b.habitacion and a.estado = CANCELADA and b.estado != CANCELADA and cruzan[a, b] }
check SinSobrecupo for 3 but 6 Int
check SinDobleOcupacion for 3 but 6 Int
run CanceladaNoBloquea for 3 but 6 Int

// Configuraciones: SAT = el esquema la acepta
pred IC01 {
  some disj h102: Habitacion | some disj r1, r2: Reserva | {
    Habitacion = h102
    Reserva = r1 + r2
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 13
    r1.huespedes = 2
    r1.estado = CONFIRMADA
    r2.habitacion = h102
    r2.llegada = 13
    r2.salida = 15
    r2.huespedes = 1
    r2.estado = CREADA
  }
}
run Acepta01 { IC01 and Invariantes } for 3 but 6 Int
pred IC02 {
  some disj h102: Habitacion | some disj r1, r2: Reserva | {
    Habitacion = h102
    Reserva = r1 + r2
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 13
    r1.huespedes = 2
    r1.estado = CONFIRMADA
    r2.habitacion = h102
    r2.llegada = 12
    r2.salida = 15
    r2.huespedes = 1
    r2.estado = CREADA
  }
}
run Acepta02 { IC02 and Invariantes } for 3 but 6 Int
pred IC03 {
  some disj h102: Habitacion | some disj r1, r2: Reserva | {
    Habitacion = h102
    Reserva = r1 + r2
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 13
    r1.huespedes = 2
    r1.estado = CANCELADA
    r2.habitacion = h102
    r2.llegada = 12
    r2.salida = 15
    r2.huespedes = 1
    r2.estado = CREADA
  }
}
run Acepta03 { IC03 and Invariantes } for 3 but 6 Int
pred IC04 {
  some disj h102: Habitacion | some disj r1: Reserva | {
    Habitacion = h102
    Reserva = r1
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 13
    r1.huespedes = 3
    r1.estado = CONFIRMADA
  }
}
run Acepta04 { IC04 and Invariantes } for 3 but 6 Int
pred IC05 {
  some disj h102, h103: Habitacion | some disj r1, r2: Reserva | {
    Habitacion = h102 + h103
    Reserva = r1 + r2
    h102.capacidad = 2
    h103.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 13
    r1.huespedes = 2
    r1.estado = CONFIRMADA
    r2.habitacion = h103
    r2.llegada = 10
    r2.salida = 13
    r2.huespedes = 2
    r2.estado = CONFIRMADA
  }
}
run Acepta05 { IC05 and Invariantes } for 3 but 6 Int
pred IC06 {
  some disj h102: Habitacion | some disj r1, r2: Reserva | {
    Habitacion = h102
    Reserva = r1 + r2
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 13
    r1.huespedes = 1
    r1.estado = CONFIRMADA
    r2.habitacion = h102
    r2.llegada = 10
    r2.salida = 13
    r2.huespedes = 1
    r2.estado = PAGADA
  }
}
run Acepta06 { IC06 and Invariantes } for 3 but 6 Int
pred IC07 {
  some disj h102: Habitacion | some disj r1, r2: Reserva | {
    Habitacion = h102
    Reserva = r1 + r2
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 20
    r1.huespedes = 1
    r1.estado = PAGADA
    r2.habitacion = h102
    r2.llegada = 12
    r2.salida = 14
    r2.huespedes = 1
    r2.estado = CREADA
  }
}
run Acepta07 { IC07 and Invariantes } for 3 but 6 Int
pred IC08 {
  some disj h102: Habitacion | some disj r1: Reserva | {
    Habitacion = h102
    Reserva = r1
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 13
    r1.huespedes = 2
    r1.estado = CREADA
  }
}
run Acepta08 { IC08 and Invariantes } for 3 but 6 Int
pred IC09 {
  some disj h102: Habitacion | some disj r1: Reserva | {
    Habitacion = h102
    Reserva = r1
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 13
    r1.huespedes = 0
    r1.estado = CREADA
  }
}
run Acepta09 { IC09 and Invariantes } for 3 but 6 Int
pred IC10 {
  some disj h102: Habitacion | some disj r1: Reserva | {
    Habitacion = h102
    Reserva = r1
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 10
    r1.huespedes = 1
    r1.estado = CREADA
  }
}
run Acepta10 { IC10 and Invariantes } for 3 but 6 Int
pred IC11 {
  some disj h102: Habitacion | some disj r1, r2: Reserva | {
    Habitacion = h102
    Reserva = r1 + r2
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 10
    r1.salida = 13
    r1.huespedes = 1
    r1.estado = CANCELADA
    r2.habitacion = h102
    r2.llegada = 11
    r2.salida = 14
    r2.huespedes = 1
    r2.estado = CANCELADA
  }
}
run Acepta11 { IC11 and Invariantes } for 3 but 6 Int
pred IC12 {
  some disj h102: Habitacion | some disj r1: Reserva | {
    Habitacion = h102
    Reserva = r1
    h102.capacidad = 2
    r1.habitacion = h102
    r1.llegada = 13
    r1.salida = 10
    r1.huespedes = 1
    r1.estado = CREADA
  }
}
run Acepta12 { IC12 and Invariantes } for 3 but 6 Int
