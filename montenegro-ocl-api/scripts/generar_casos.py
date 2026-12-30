"""Fuente unica de los casos IC-01..IC-12: genera .soil (USE), .xmi (Eclipse) y .als (Alloy)."""
from pathlib import Path
R = Path(__file__).resolve().parent.parent / "ocl"
C, F, P, X = "CREADA", "CONFIRMADA", "PAGADA", "CANCELADA"
# id: (valida en el dominio, descripcion, {habitacion: capacidad}, [(hab, llegada, salida, huespedes, estado)])
CASOS = {
 1: (True, "llegada el dia de la salida anterior", {102:2}, [(102,10,13,2,F),(102,13,15,1,C)]),
 2: (False,"estancias 10-13 y 12-15 superpuestas", {102:2}, [(102,10,13,2,F),(102,12,15,1,C)]),
 3: (True, "superpuesta con una CANCELADA", {102:2}, [(102,10,13,2,X),(102,12,15,1,C)]),
 4: (False,"3 huespedes con capacidad 2", {102:2}, [(102,10,13,3,F)]),
 5: (True, "mismas fechas en habitaciones distintas", {102:2,103:2}, [(102,10,13,2,F),(103,10,13,2,F)]),
 6: (False,"fechas identicas en la misma habitacion", {102:2}, [(102,10,13,1,F),(102,10,13,1,P)]),
 7: (False,"una estancia contenida en otra", {102:2}, [(102,10,20,1,P),(102,12,14,1,C)]),
 8: (True, "huespedes igual a la capacidad", {102:2}, [(102,10,13,2,C)]),
 9: (False,"reserva con 0 huespedes", {102:2}, [(102,10,13,0,C)]),
 10:(False,"llegada igual a salida", {102:2}, [(102,10,10,1,C)]),
 11:(True, "dos CANCELADAS superpuestas", {102:2}, [(102,10,13,1,X),(102,11,14,1,X)]),
 12:(False,"salida anterior a la llegada", {102:2}, [(102,13,10,1,C)]),
}

def soil(n, ok, d, habs, res):
    s = [f"-- IC-{n:02d} (debe ser {'VALIDA' if ok else 'INVALIDA'}): {d}"]
    for h, cap in habs.items():
        s += [f"!new Habitacion('h{h}')", f"!h{h}.numero := {h}", f"!h{h}.capacidad := {cap}"]
    for i, (h, a, b, g, e) in enumerate(res, 1):
        s += [f"!new Reserva('r{i}')", f"!r{i}.llegada := {a}", f"!r{i}.salida := {b}",
              f"!r{i}.huespedes := {g}", f"!r{i}.estado := EstadoReserva::{e}", f"!insert (h{h}, r{i}) into Asignacion"]
    return "\n".join(s) + "\n"

def xmi(habs, res):
    s = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<srh:Hotel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:srh="http://ucuenca.edu.ec/vvs/srh" xsi:schemaLocation="http://ucuenca.edu.ec/vvs/srh ../srh.ecore">']
    for h, cap in habs.items():
        s.append(f'  <habitaciones numero="{h}" capacidad="{cap}">')
        s += [f'    <reservas llegada="{a}" salida="{b}" huespedes="{g}" estado="{e}"/>' for x,a,b,g,e in res if x == h]
        s.append('  </habitaciones>')
    return "\n".join(s + ['</srh:Hotel>']) + "\n"

def als_caso(n, habs, res):
    hs = [f"h{h}" for h in habs]; rs = [f"r{i}" for i in range(1, len(res)+1)]
    f = [f"Habitacion = {' + '.join(hs)}", f"Reserva = {' + '.join(rs)}"]
    f += [f"h{h}.capacidad = {c}" for h, c in habs.items()]
    for r, (h,a,b,g,e) in zip(rs, res):
        f += [f"{r}.habitacion = h{h}", f"{r}.llegada = {a}", f"{r}.salida = {b}", f"{r}.huespedes = {g}", f"{r}.estado = {e}"]
    decl = [f"some disj {', '.join(x)}: {t}" for x, t in ((hs,"Habitacion"), (rs,"Reserva"))]
    return f"pred IC{n:02d} {{\n  {decl[0]} | {decl[1]} | {{\n    " + "\n    ".join(f) + "\n  }\n}\n"

BASE = """module srh_{v}
abstract sig Estado {{}}
one sig CREADA, CONFIRMADA, PAGADA, CANCELADA extends Estado {{}}
sig Habitacion {{ capacidad: one Int }}
sig Reserva {{ habitacion: one Habitacion, llegada, salida, huespedes: one Int, estado: one Estado }}

pred FechasEnOrden {{ all r: Reserva | r.llegada < r.salida }}
pred cruzan[a, b: Reserva] {{ a.llegada < b.salida and b.llegada < a.salida }}
"""
INV = {
 "original": "pred SinSolapamiento { all disj a, b: Reserva | a.habitacion = b.habitacion implies\n  (a.salida <= b.llegada or b.salida <= a.llegada) }\npred Invariantes { FechasEnOrden and SinSolapamiento }\n",
 "corregido": "pred SinSolapamiento { all disj a, b: Reserva |\n  (a.habitacion = b.habitacion and a.estado != CANCELADA and b.estado != CANCELADA) implies\n  (a.salida <= b.llegada or b.salida <= a.llegada) }\npred CapacidadSuficiente { all r: Reserva | r.huespedes >= 1 and r.huespedes <= r.habitacion.capacidad }\npred Invariantes { FechasEnOrden and SinSolapamiento and CapacidadSuficiente }\n"}
PROPIEDADES = """
// Propiedades del dominio: un contraejemplo significa que el esquema esta mal
assert SinSobrecupo { Invariantes implies all r: Reserva | r.huespedes >= 1 and r.huespedes <= r.habitacion.capacidad }
assert SinDobleOcupacion { Invariantes implies all disj a, b: Reserva |
  (a.habitacion = b.habitacion and a.estado + b.estado in CREADA + CONFIRMADA + PAGADA) implies not cruzan[a, b] }
pred CanceladaNoBloquea { Invariantes and some disj a, b: Reserva |
  a.habitacion = b.habitacion and a.estado = CANCELADA and b.estado != CANCELADA and cruzan[a, b] }
check SinSobrecupo for 3 but 6 Int
check SinDobleOcupacion for 3 but 6 Int
run CanceladaNoBloquea for 3 but 6 Int
"""
def generar():
    for n, (ok, d, habs, res) in CASOS.items():
        (R/f"use/casos/IC-{n:02d}.soil").write_text(soil(n, ok, d, habs, res))
        for v in ("original", "corregido"):
            (R/f"eclipse-ocl/embebido/{v}/instancias/IC-{n:02d}.xmi").write_text(xmi(habs, res))
    for v, inv in INV.items():
        t = BASE.format(v=v) + inv + PROPIEDADES + "\n// Configuraciones: SAT = el esquema la acepta\n"
        for n, (_, _, habs, res) in CASOS.items():
            t += als_caso(n, habs, res) + f"run Acepta{n:02d} {{ IC{n:02d} and Invariantes }} for 3 but 6 Int\n"
        (R/f"alloy/srh_{v}.als").write_text(t)

if __name__ == "__main__":
    generar()
