import re
from rig import *
DUR=3.2
inner=mountains(cls="hl-rg-mtn")+('<g class="hl-rg-rays" fill="none" stroke="#FFFFFF" stroke-width="3" stroke-linecap="round"><path d="M100 -14 V-28"></path><path d="M70 -6 L60 -17"></path><path d="M130 -6 L140 -17"></path><path d="M56 18 L42 14"></path><path d="M144 18 L158 14"></path></g>')+figure(anim=True,prefix='hl-rg',uid='hl')
def jsx(s):
    s=re.sub(r'<(circle|path|polygon|rect)([^>]*)></\1>',r'<\1\2 />',s)
    for a,b in (('class=','className='),('stroke-width','strokeWidth'),('stroke-linecap','strokeLinecap'),('stroke-linejoin','strokeLinejoin'),('clip-path','clipPath')):
        s=s.replace(a,b)
    s=s.replace('<clipPath id="schl">','<clipPath id="hl-stone-clip">').replace('url(#schl)','url(#hl-stone-clip)')
    s=s.replace('><','>\n      <')
    return s
tsx=f'''// GERADO por um script de rig (cinemática inversa). Edite o desenho lá, não à mão.
import './HighlandsLogo.css';

interface Props {{
  size?: number | string;
  /** Roda a animação do levantamento (usada na tela de início). */
  animated?: boolean;
  className?: string;
  title?: string;
}}

/**
 * Símbolo da marca Highlands: o strongman erguendo a pedra de Atlas entre dois
 * picos nevados. Animado, ele tira a pedra do chão, leva ao peito e trava no alto.
 * Sem animação, as peças ficam na pose final pelos atributos `transform`.
 */
export function HighlandsLogo({{ size = 96, animated = false, className, title = 'Highlands' }}: Props) {{
  return (
    <svg
      viewBox="-24 -32 248 270"
      width={{size}}
      role="img"
      aria-label={{title}}
      className={{[animated ? 'hl-logo hl-logo--animated' : 'hl-logo', className].filter(Boolean).join(' ')}}
      style={{{{ overflow: 'visible' }}}}
    >
      {jsx(inner)}
    </svg>
  );
}}
'''
open('src/components/HighlandsLogo.tsx','w').write(tsx)
kf=keyframes(prefix='hl-rg',n=32)
css='/* GERADO junto com HighlandsLogo.tsx. Quadros amostrados do rig do atleta. */\n'
css+='.hl-logo{height:auto}\n.hl-logo .hl-rg-rays{opacity:0}\n'
css+="".join(f'.hl-logo--animated .hl-rg-{n}{{animation:hl-rg-{n} {DUR}s linear both}}\n' for n in ORDER)
css+=f'''.hl-logo--animated .hl-rg-mtn{{animation:hl-rg-mtn 700ms cubic-bezier(.2,.8,.2,1) both}}
@keyframes hl-rg-mtn{{from{{transform:translateY(30px);opacity:0}}}}
.hl-logo--animated .hl-rg-rays{{transform-origin:100px 24px;animation:hl-rg-rays 700ms {DUR*0.84:.2f}s ease-out both}}
@keyframes hl-rg-rays{{0%{{transform:scale(.6);opacity:0}}30%{{transform:scale(1);opacity:1}}100%{{transform:scale(1.25);opacity:0}}}}
@media (prefers-reduced-motion: reduce){{.hl-logo--animated [class^="hl-rg-"]{{animation:none}}}}
'''+kf
open('src/components/HighlandsLogo.css','w').write(css)
print(len(tsx),len(css))
