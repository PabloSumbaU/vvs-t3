"""Ejecuta IC-01..IC-12 en USE y Alloy, esquema original y corregido.
Uso: python3 scripts/ejecutar_ocl.py <use-gui.jar> <alloy.jar>"""
import subprocess, sys, tempfile, time, re
from pathlib import Path
from generar_casos import CASOS
R = Path(__file__).resolve().parent.parent
USE, ALLOY = (str(Path(a).resolve()) for a in sys.argv[1:3])
out, tiempos = {}, {}

def run(cmd, cwd):
    p = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True, errors="replace", stdin=subprocess.DEVNULL)
    if p.returncode: sys.exit(p.stdout + p.stderr)
    return p.stdout + p.stderr

for v in ("original", "corregido"):
    t = time.time()
    for n in CASOS:
        with tempfile.NamedTemporaryFile("w", suffix=".cmd", delete=False) as f:
            f.write(f"open {R}/ocl/use/casos/IC-{n:02d}.soil\ncheck\nquit\n")
        s = run(["java", "-jar", USE, "-nogui", "-nr", str(R.parent/"srh-datos/use/srh.use") if v == "original" else f"{R}/ocl/use/corregido/srh.use", f.name], R)
        m = re.search(r"checked \d+ invariants.*?(\d+) failures?", s)
        if not m or "Error" in s: sys.exit(s)
        out["USE", v, n] = m.group(1) == "0"
    tiempos["USE", v] = time.time() - t
    t = time.time()
    # En Windows, java sustituye "*" por los archivos de la carpeta actual:
    # por eso Alloy se ejecuta desde una carpeta vacia.
    with tempfile.TemporaryDirectory() as d, tempfile.TemporaryDirectory() as vacia:
        s = run(["java", "-jar", ALLOY, "exec", "-f", "-o", d, "-c", "*", f"{R}/ocl/alloy/srh_{v}.als"], vacia)
    tiempos["Alloy", v] = time.time() - t
    for n, res in re.findall(r"run\s+Acepta(\d+)\s.*?(UNSAT|SAT)", s):
        out["Alloy", v, int(n)] = res == "SAT"
    for nom, res in re.findall(r"(?:check|run)\s+(Sin\w+|Cancelada\w+)\s.*?(UNSAT|SAT)", s):
        print(v, nom, res)

print("\n| Caso | Dominio | USE orig. | Alloy orig. | USE corr. | Alloy corr. |\n|---|---|---|---|---|---|")
S = lambda b: "acepta" if b else "rechaza"
for n, c in CASOS.items():
    print(f"| IC-{n:02d} | {S(c[0])} | " + " | ".join(S(out[h, v, n]) for v in ("original","corregido") for h in ("USE","Alloy")) + " |")
for v in ("original","corregido"):
    for h in ("USE","Alloy"):
        ok = sum(out[h,v,n] == c[0] for n,c in CASOS.items())
        print(f"{h} {v}: {ok}/{len(CASOS)} coinciden con el dominio, {tiempos[h,v]:.1f} s")
