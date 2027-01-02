#!/usr/bin/env python3
"""Confere os JSON da biblioteca (shared/src/commonMain/composeResources/files/exercicios/*.json) contra os enums de Catalog.kt.

Uso: python3 android/scripts/validate_exercises.py   (sai com código 1 se houver erro)
"""
import json, re, sys, pathlib, collections

ROOT = pathlib.Path(__file__).resolve().parents[1]
CATALOG = ROOT / "shared/src/commonMain/kotlin/br/com/rumoaos5km/data/catalog/Catalog.kt"
ASSETS = ROOT / "shared/src/commonMain/composeResources/files/exercicios"

src = CATALOG.read_text(encoding="utf-8")
def enum_names(name):
    m = re.search(r"enum class " + name + r"\b[^{]*\{(.*?)\n\}", src, re.S)
    body = m.group(1).split(";")[0]
    return set(re.findall(r"^\s*([A-Z][A-Z0-9_]+)\s*[(,]", body, re.M))

E = {k: enum_names(k) for k in ["Muscle", "Equipment", "Category", "Level", "Mechanic", "Tracking", "Sport", "Position"]}
# Posição -> esporte, lido de `QB("Quarterback", Sport.FUTEBOL_AMERICANO)`.
POS_SPORT = dict(re.findall(r'^\s*([A-Z][A-Z0-9_]+)\("[^"]*",\s*Sport\.([A-Z_]+)\)', src, re.M))
ID_RE = re.compile(r"^[a-z0-9]+(-[a-z0-9]+)*$")
errors, ids, all_items = [], {}, []
for f in sorted(ASSETS.glob("*.json")):
    try:
        data = json.loads(f.read_text(encoding="utf-8"))
    except Exception as e:
        errors.append(f"{f.name}: JSON inválido: {e}"); continue
    if not isinstance(data, list):
        errors.append(f"{f.name}: precisa ser uma lista"); continue
    for i, x in enumerate(data):
        where = f"{f.name}[{i}] {x.get('id', '?')}"
        def err(msg): errors.append(f"{where}: {msg}")
        for key in ["id","name","category","primary","secondary","equipment","level","tracking","met","unilateral","steps","tips","mistakes","aliases","defaultSets","defaultRestSec"]:
            if key not in x: err(f"falta '{key}'")
        if not ID_RE.match(str(x.get("id",""))): err("id deve ser kebab-case ascii")
        if x.get("id") in ids: err(f"id repetido (também em {ids[x['id']]})")
        ids[x.get("id")] = f.name
        if x.get("category") not in E["Category"]: err(f"category inválida {x.get('category')}")
        if x.get("level") not in E["Level"]: err(f"level inválido {x.get('level')}")
        if x.get("tracking") not in E["Tracking"]: err(f"tracking inválido {x.get('tracking')}")
        if x.get("mechanic") is not None and x.get("mechanic") not in E["Mechanic"]: err(f"mechanic inválido {x.get('mechanic')}")
        for k, enum in [("primary","Muscle"),("secondary","Muscle"),("equipment","Equipment")]:
            for v in x.get(k, []):
                if v not in E[enum]: err(f"{k}: '{v}' não existe em {enum}")
        if not x.get("primary"): err("primary vazio")
        if not x.get("equipment"): err("equipment vazio (use PESO_CORPORAL)")
        if len(x.get("steps", [])) < 3: err("pelo menos 3 passos")
        if not x.get("tips"): err("tips vazio")
        if not x.get("mistakes"): err("mistakes vazio")
        met = x.get("met")
        if not isinstance(met, (int, float)) or not (1.0 <= met <= 16.0): err("met fora de 1..16")
        t = x.get("tracking")
        if t in ("REPS_PESO", "REPS") and not x.get("defaultReps"): err("defaultReps obrigatório para REPS/REPS_PESO")
        if t in ("TEMPO", "DISTANCIA_TEMPO") and not x.get("defaultSeconds"): err("defaultSeconds obrigatório para TEMPO/DISTANCIA_TEMPO")
        sport = x.get("sport")
        if sport is not None and sport not in E["Sport"]: err(f"sport inválido {sport}")
        if (x.get("category") == "DRILL") != (sport is not None): err("category DRILL e sport andam juntos")
        for pos in x.get("positions", []) or []:
            if pos not in E["Position"]: err(f"posição inválida {pos}")
            elif POS_SPORT.get(pos) != sport: err(f"posição {pos} não é de {sport}")
        all_items.append(x)
for x in all_items:
    v = x.get("variationOf")
    if v and v not in ids: errors.append(f"{x['id']}: variationOf '{v}' não existe")

c = collections.Counter(x.get("category") for x in all_items)
sp = collections.Counter(x.get("sport") for x in all_items if x.get("sport"))
if sp:
    print("Drills por esporte: " + ", ".join(f"{k}={v}" for k, v in sorted(sp.items())))
print(f"{len(all_items)} exercícios em {len(list(ASSETS.glob('*.json')))} arquivos: " + ", ".join(f"{k}={v}" for k, v in sorted(c.items())))
if errors:
    print(f"{len(errors)} erro(s):"); print("\n".join(errors[:200])); sys.exit(1)
print("OK")
