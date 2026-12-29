"""Mide Newman y Karate contra un SRH recien arrancado en cada corrida.
Uso: python3 scripts/medir_api.py <karate.jar> [corridas_tiempo] [corridas_estabilidad]"""
import subprocess, sys, time, statistics, json, tempfile, shutil
from pathlib import Path
from urllib.request import urlopen
R = Path(__file__).resolve().parent.parent
K = str(Path(sys.argv[1]).resolve())
N = int(sys.argv[2]) if len(sys.argv) > 2 else 10
E = int(sys.argv[3]) if len(sys.argv) > 3 else 200
cls = tempfile.mkdtemp()
src = [str(p) for p in (R.parent/"srh-api/src/main/java").rglob("*.java")]
subprocess.run(["javac", "-encoding", "utf-8", "-d", cls, *src], check=True)
shutil.copytree(R.parent/"srh-api/src/main/resources", cls, dirs_exist_ok=True)
NPX = shutil.which("npx")
NEWMAN = [NPX, "newman", "run", str(R.parent/"srh-api/pruebas-sistema/SRH.postman_collection.json")]
KARATE = ["java", "-jar", K, "-g", str(R/"api/karate"), "-o", str(R/"resultados/karate"), str(R/"api/karate/reservas.feature")]

def corrida(cmd):
    s = subprocess.Popen(["java", "-cp", cls, "ec.edu.ucuenca.vvs.srh.SrhApp"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        for _ in range(200):
            try: urlopen("http://localhost:8080/api/habitaciones?llegada=2030-01-01&salida=2030-01-02&huespedes=1"); break
            except OSError: time.sleep(.05)
        t = time.time(); p = subprocess.run(cmd, capture_output=True, text=True, cwd=R)
        return time.time() - t, p
    finally:
        s.terminate(); s.wait()

for nombre, cmd in (("Newman", NEWMAN), ("Karate", KARATE)):
    ts, fallos = [], 0
    for _ in range(N):
        t, p = corrida(cmd); ts.append(t); fallos += p.returncode != 0
        if p.returncode: print(p.stdout[-2000:])
    print(f"{nombre}: mediana {statistics.median(ts):.2f} s, min {min(ts):.2f}, max {max(ts):.2f}, {fallos}/{N} corridas con fallo")
    fallos = 0
    for _ in range(E):
        t, p = corrida(cmd)
        if p.returncode:
            fallos += 1
            if fallos == 1: (R/f"resultados/primer_fallo_{nombre}.txt").write_text(p.stdout)
    if E: print(f"{nombre} estabilidad: {fallos}/{E} corridas con fallo ({100*fallos/E:.1f} %)", flush=True)
