"""Gera a tela de início do app Android a partir do logo do site.

Lê src/components/HighlandsLogo.tsx e .css (gerados por gen_app.py) e escreve
android/app/src/main/assets/splash.html, com o mesmo SVG, a mesma animação e o
mesmo texto da tela de início do site. Rode depois de mudar o logo:

    python3 scripts/highlands-logo/gen_android.py
"""
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[2]
tsx = (ROOT / "src/components/HighlandsLogo.tsx").read_text()
css = (ROOT / "src/components/HighlandsLogo.css").read_text()

body = tsx[tsx.index("<svg"):tsx.index("</svg>") + len("</svg>")]
body = re.sub(r"<svg[^>]*?>", '<svg viewBox="-24 -32 248 270" class="hl-logo hl-logo--animated" '
              'role="img" aria-label="Fullsterkur" style="overflow:visible">', body, count=1, flags=re.S)
for a, b in (("className=", "class="), ("strokeWidth", "stroke-width"), ("strokeLinecap", "stroke-linecap"),
             ("strokeLinejoin", "stroke-linejoin"), ("clipPath=", "clip-path=")):
    body = body.replace(a, b)
body = re.sub(r"<(circle|path|polygon|rect)([^>]*?)\s*/>", r"<\1\2></\1>", body, flags=re.S)
assert "{" not in body, "sobrou expressão JSX no SVG"

html = f"""<!DOCTYPE html>
<!-- GERADO por scripts/highlands-logo/gen_android.py. Não edite à mão. -->
<html lang="pt-BR"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<style>
html,body{{margin:0;height:100%;background:#0a0b0d;color:#fff;overflow:hidden;
  font-family:system-ui,-apple-system,Roboto,sans-serif;-webkit-user-select:none;user-select:none}}
.wrap{{display:flex;height:100%;flex-direction:column;align-items:center;justify-content:center;gap:1.5rem;
  padding:2rem 1.5rem;box-sizing:border-box;animation:hl-fade-in 400ms ease-out both}}
.hl-logo{{width:min(64vw,18rem)}}
.wordmark{{font-weight:900;font-size:clamp(1.25rem,6.4vw,2rem);letter-spacing:.22em;padding-left:.22em;
  animation:hl-slam 450ms 2950ms cubic-bezier(.2,1.4,.4,1) both}}
.hint{{margin-top:2rem;font-size:.875rem;font-weight:600;letter-spacing:.12em;text-transform:uppercase;color:#a3aab5;
  animation:hl-rise 600ms 3500ms ease-out both,hl-pulse 2.4s 4.2s ease-in-out infinite}}
@keyframes hl-fade-in{{from{{opacity:0}}}}
@keyframes hl-slam{{from{{opacity:0;transform:scale(1.5);letter-spacing:.5em}}}}
@keyframes hl-rise{{from{{opacity:0;transform:translateY(12px)}}}}
@keyframes hl-pulse{{50%{{opacity:.45}}}}
{css}
</style></head>
<body><div class="wrap">
{body}
<span class="wordmark" aria-hidden="true">FULLSTERKUR</span>
<span class="hint" aria-hidden="true">Toque para começar</span>
</div></body></html>
"""
out = ROOT / "android/app/src/main/assets/splash.html"
out.write_text(html)
print(f"escrito {out.relative_to(ROOT)} ({len(html)} bytes)")
