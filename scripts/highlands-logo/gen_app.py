import re
from rig import *
DUR=3.2
inner=mountains(cls="hl-rg-mtn")+('<g class="hl-rg-rays" fill="none" stroke="#FFFFFF" stroke-width="3" stroke-linecap="round"><path d="M100 -14 V-28"></path><path d="M70 -6 L60 -17"></path><path d="M130 -6 L140 -17"></path><path d="M56 18 L42 14"></path><path d="M144 18 L158 14"></path></g>')+'<circle class="hl-rg-shock" cx="100" cy="22" r="34" fill="none" stroke="#FFFFFF" stroke-width="3"></circle>'+figure(anim=True,prefix='hl-rg',uid='hl')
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
LOCK=DUR*0.84
css+='.hl-logo .hl-rg-shock{opacity:0}\n'
css+=f'''.hl-logo--animated{{animation:hl-rg-shake 420ms {LOCK:.2f}s linear both}}
@keyframes hl-rg-shake{{0%,100%{{transform:none}}15%{{transform:translate(0,5px)}}35%{{transform:translate(-3px,-2px)}}55%{{transform:translate(3px,2px)}}75%{{transform:translate(-1px,1px)}}}}
.hl-logo--animated .hl-rg-mtn{{animation:hl-rg-mtn 800ms cubic-bezier(.2,.8,.2,1) both}}
@keyframes hl-rg-mtn{{from{{transform:translateY(40px);opacity:0}}}}
.hl-logo--animated .hl-rg-rays{{transform-origin:100px 22px;animation:hl-rg-rays 800ms {LOCK:.2f}s ease-out both}}
@keyframes hl-rg-rays{{0%{{transform:scale(.7);opacity:0}}25%{{transform:scale(1.2);opacity:1}}100%{{transform:scale(1.6);opacity:0}}}}
.hl-logo--animated .hl-rg-shock{{transform-origin:100px 22px;animation:hl-rg-shock 900ms {LOCK:.2f}s cubic-bezier(.1,.7,.3,1) both}}
@keyframes hl-rg-shock{{0%{{transform:scale(1);opacity:0}}8%{{transform:scale(1.1);opacity:.9}}100%{{transform:scale(3.4);opacity:0}}}}
@media (prefers-reduced-motion: reduce){{.hl-logo--animated,.hl-logo--animated [class^="hl-rg-"]{{animation:none}}}}
'''+kf
open('src/components/HighlandsLogo.css','w').write(css)
print(len(tsx),len(css))
