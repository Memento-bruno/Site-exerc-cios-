"""Gera o logo animado do app Android (Compose) a partir do logo do site.

Lê src/components/HighlandsLogo.tsx e .css (gerados por gen_app.py) e escreve
android/.../ui/splash/HighlandsLogoData.kt com as formas de cada peça e os quadros
da animação. O desenho e o movimento ficam iguais aos do site, sem WebView.

    python3 scripts/highlands-logo/gen_android.py
"""
import pathlib
import re
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parents[2]
tsx = (ROOT / "src/components/HighlandsLogo.tsx").read_text()
css = (ROOT / "src/components/HighlandsLogo.css").read_text()
OUT = ROOT / "android/app/src/main/java/br/com/rumoaos5km/ui/splash/HighlandsLogoData.kt"

svg = tsx[tsx.index("<svg"):tsx.index("</svg>") + len("</svg>")]
svg = re.sub(r"<svg[^>]*?>", "<svg>", svg, count=1, flags=re.S)
for a, b in (("className=", "class="), ("strokeWidth", "stroke-width"), ("strokeLinecap", "stroke-linecap"),
             ("strokeLinejoin", "stroke-linejoin"), ("clipPath=", "clip-path=")):
    svg = svg.replace(a, b)
assert "{" not in svg, "sobrou expressão JSX no SVG"
root = ET.fromstring(svg)


def num(v):
    return f"{float(v)}f"


def color(v):
    if v is None or v == "none":
        return "null"
    return "0xFF" + v.lstrip("#").upper()


def style(el, inh):
    s = dict(inh)
    for k in ("fill", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin"):
        if k in el.attrib:
            s[k] = el.attrib[k]
    return s


def paint(s):
    return (f"fill = {color(s.get('fill', '#000000'))}, stroke = {color(s.get('stroke'))}, "
            f"strokeWidth = {num(s.get('stroke-width', 0))}, "
            f"round = {'true' if s.get('stroke-linecap') == 'round' or s.get('stroke-linejoin') == 'round' else 'false'}")


def shapes(el, inh, clips):
    out = []
    for c in el:
        s = style(c, inh)
        tag = c.tag
        if tag == "circle":
            out.append(f"Shape.Circle({num(c.get('cx', 0))}, {num(c.get('cy', 0))}, {num(c.get('r'))}, {paint(s)})")
        elif tag == "polygon":
            pts = ", ".join(num(p) for p in re.split(r"[ ,]+", c.get("points").strip()))
            out.append(f"Shape.Poly(floatArrayOf({pts}), {paint(s)})")
        elif tag == "path":
            out.append(f"Shape.SvgPath(\"{c.get('d')}\", {paint(s)})")
        elif tag == "rect":
            out.append(f"Shape.Rect({num(c.get('x'))}, {num(c.get('y'))}, {num(c.get('width'))}, "
                       f"{num(c.get('height'))}, {num(c.get('rx', 0))}, {paint(s)})")
        elif tag == "clipPath":
            clips[c.get("id")] = float(c[0].get("r"))
        elif tag == "g" and "clip-path" in c.attrib:
            cid = re.search(r"#([\w-]+)", c.get("clip-path")).group(1)
            inner = ",\n                ".join(shapes(c, s, clips))
            out.append(f"Shape.Clip({num(clips[cid])}, listOf(\n                {inner},\n            ))")
        else:
            raise SystemExit(f"forma não suportada: {tag}")
    return out


def static_xf(t):
    tx = ty = rot = 0.0
    sy = 1.0
    if t:
        if m := re.search(r"translate\(([-\d.]+)[ ,]+([-\d.]+)\)", t):
            tx, ty = float(m.group(1)), float(m.group(2))
        if m := re.search(r"rotate\(([-\d.]+)\)", t):
            rot = float(m.group(1))
        if m := re.search(r"scale\(([-\d.]+)[ ,]+([-\d.]+)\)", t):
            sy = float(m.group(2))
    return f"Xf({tx}f, {ty}f, {rot}f, {sy}f)"


def frames(name):
    m = re.search(r"@keyframes " + re.escape(name) + r"\{(.*?)\}\}", css, re.S)
    if not m or "rotate" not in m.group(1) and "translate(1" not in m.group(1) and "translate(" not in m.group(1):
        return "null"
    vals = []
    for pct, body in re.findall(r"([\d.]+)%\{transform:([^}]*)", m.group(1)):
        tr = re.search(r"translate\(([-\d.]+)px,([-\d.]+)px\)", body)
        if not tr:
            return "null"
        rot = re.search(r"rotate\(([-\d.]+)deg\)", body)
        sy = re.search(r"scaleY\(([-\d.]+)\)", body)
        vals += [float(pct) / 100, float(tr.group(1)), float(tr.group(2)),
                 float(rot.group(1)) if rot else 0.0, float(sy.group(1)) if sy else 1.0]
    return "floatArrayOf(" + ", ".join(f"{v}f" for v in vals) + ")"


parts = []
clips = {}
for el in root:
    cls = el.get("class")
    kind = {"hl-rg-mtn": "Kind.Mountains", "hl-rg-rays": "Kind.Rays", "hl-rg-shock": "Kind.Shock"}.get(cls, "Kind.Body")
    if el.tag == "g":
        body = shapes(el, style(el, {}), clips)
    else:  # elemento solto (o anel de impacto)
        wrapper = ET.Element("g")
        wrapper.append(el)
        body = shapes(wrapper, {}, clips)
    fr = frames(cls) if cls and kind == "Kind.Body" else "null"
    inner = ",\n            ".join(body)
    parts.append(f"""    Part(
        name = "{cls or 'fixo'}",
        kind = {kind},
        rest = {static_xf(el.get('transform'))},
        frames = {fr},
        shapes = listOf(
            {inner},
        ),
    )""")

kt = f"""// GERADO por scripts/highlands-logo/gen_android.py a partir do logo do site. Não edite à mão.
package br.com.rumoaos5km.ui.splash

/** Peças do logo Fullsterkur na ordem de desenho, no sistema de coordenadas do SVG (viewBox -24 -32 248 270). */
internal val HighlandsParts: List<Part> = listOf(
{",\n".join(parts)},
)
"""
OUT.write_text(kt)
print(f"escrito {OUT.relative_to(ROOT)} ({len(kt)} bytes, {len(parts)} peças)")
