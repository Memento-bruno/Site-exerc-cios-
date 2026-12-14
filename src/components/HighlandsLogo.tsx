// GERADO por um script de rig (cinemática inversa). Edite o desenho lá, não à mão.
import './HighlandsLogo.css';

interface Props {
  size?: number | string;
  /** Roda a animação do levantamento (usada na tela de início). */
  animated?: boolean;
  className?: string;
  title?: string;
}

/**
 * Símbolo da marca Highlands: o strongman erguendo a pedra de Atlas entre dois
 * picos nevados. Animado, ele tira a pedra do chão, leva ao peito e trava no alto.
 * Sem animação, as peças ficam na pose final pelos atributos `transform`.
 */
export function HighlandsLogo({
  size = 96,
  animated = false,
  className,
  title = 'Highlands',
}: Props) {
  return (
    <svg
      viewBox="-24 -32 248 270"
      width={size}
      role="img"
      aria-label={title}
      className={[animated ? 'hl-logo hl-logo--animated' : 'hl-logo', className]
        .filter(Boolean)
        .join(' ')}
      style={{ overflow: 'visible' }}
    >
      <g className="hl-rg-mtn">
        <polygon fill="#1A3E9E" points="34,92 -20,232 92,232" />
        <polygon fill="#FFFFFF" points="34,92 46,122 39,117 34,126 29,117 23,122" />
        <polygon fill="#1A3E9E" points="166,92 220,232 108,232" />
        <polygon fill="#FFFFFF" points="166,92 154,122 161,117 166,126 171,117 177,122" />
        <polygon
          fill="#2F6BFF"
          points="-24,238 -24,214 -2,184 12,200 26,186 52,212 74,202 100,214 126,202 148,212 174,186 188,200 202,184 224,214 224,238"
        />
      </g>
      <g className="hl-rg-rays" fill="none" stroke="#FFFFFF" strokeWidth="3" strokeLinecap="round">
        <path d="M100 -14 V-28" />
        <path d="M70 -6 L60 -17" />
        <path d="M130 -6 L140 -17" />
        <path d="M56 18 L42 14" />
        <path d="M144 18 L158 14" />
      </g>
      <g transform="translate(60 222)">
        <path d="M8 -6 L-16 -2 Q-22 0 -22 6 L-22 10 L10 10 Z" fill="#FFFFFF" />
      </g>
      <g transform="translate(140 222)">
        <path d="M-8 -6 L16 -2 Q22 0 22 6 L22 10 L-10 10 Z" fill="#FFFFFF" />
      </g>
      <g className="hl-rg-thighl" transform="translate(86.0 152.0) rotate(120.5)">
        <circle r="15" fill="#FFFFFF" />
        <circle cx="40" r="11.5" fill="#FFFFFF" />
        <polygon fill="#FFFFFF" points="0,-15 40,-11.5 40,11.5 0,15" />
      </g>
      <g className="hl-rg-thighr" transform="translate(114.0 152.0) rotate(59.5)">
        <circle r="15" fill="#FFFFFF" />
        <circle cx="40" r="11.5" fill="#FFFFFF" />
        <polygon fill="#FFFFFF" points="0,-15 40,-11.5 40,11.5 0,15" />
      </g>
      <g className="hl-rg-shinl" transform="translate(65.7 186.4) rotate(99.1)">
        <circle r="11.5" fill="#FFFFFF" />
        <circle cx="36" r="7.5" fill="#FFFFFF" />
        <polygon fill="#FFFFFF" points="0,-11.5 36,-7.5 36,7.5 0,11.5" />
      </g>
      <g className="hl-rg-shinr" transform="translate(134.3 186.4) rotate(80.9)">
        <circle r="11.5" fill="#FFFFFF" />
        <circle cx="36" r="7.5" fill="#FFFFFF" />
        <polygon fill="#FFFFFF" points="0,-11.5 36,-7.5 36,7.5 0,11.5" />
      </g>
      <g className="hl-rg-torso" transform="translate(100 152.0) scale(1 1.000)">
        <path
          d="M-12 -74 L12 -74 L34 -66 L39 -58 L34 -36 L28 -14 L30 0 L30 12 L8 22 L0 14 L-8 22 L-30 12 L-30 0 L-28 -14 L-34 -36 L-39 -58 L-34 -66 Z"
          fill="#FFFFFF"
        />
        <path
          d="M-22 -40 L-6 -34 L0 -38 L6 -34 L22 -40"
          fill="none"
          stroke="#0A0B0D"
          strokeWidth="3"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <polygon fill="#2F6BFF" points="-28,-14 28,-14 30,0 -30,0" />
        <rect
          x="-6"
          y="-12"
          width="12"
          height="10"
          rx="1"
          fill="none"
          stroke="#0A0B0D"
          strokeWidth="2.4"
        />
      </g>
      <g className="hl-rg-head" transform="translate(100 92.0)">
        <path
          d="M0 -32 C9 -32 12 -26 12 -19 L11 -13 L6 -4 L0 0 L-6 -4 L-11 -13 L-12 -19 C-12 -26 -9 -32 0 -32 Z"
          fill="#FFFFFF"
          stroke="#0A0B0D"
          strokeWidth="2.5"
        />
      </g>
      <g className="hl-rg-ual" transform="translate(65.0 92.0) rotate(-86.0)">
        <circle r="14" fill="#FFFFFF" />
        <circle cx="28" r="9.5" fill="#FFFFFF" />
        <polygon fill="#FFFFFF" points="0,-14 28,-9.5 28,9.5 0,14" />
      </g>
      <g className="hl-rg-uar" transform="translate(135.0 92.0) rotate(-94.0)">
        <circle r="14" fill="#FFFFFF" />
        <circle cx="28" r="9.5" fill="#FFFFFF" />
        <polygon fill="#FFFFFF" points="0,-14 28,-9.5 28,9.5 0,14" />
      </g>
      <g className="hl-rg-stone" transform="translate(100 24.0)">
        <circle r="27" fill="#2F6BFF" stroke="#0A0B0D" strokeWidth="4" />
        <clipPath id="hl-stone-clip">
          <circle r="27" />
        </clipPath>
        <g clipPath="url(#hl-stone-clip)">
          <circle cx="12" cy="11" r="27" fill="#1A3E9E" />
          <circle r="20.5" fill="#2F6BFF" />
        </g>
        <path
          d="M-17 -8 A19 19 0 0 1 -4 -19"
          fill="none"
          stroke="#FFFFFF"
          strokeWidth="4"
          strokeLinecap="round"
        />
      </g>
      <g className="hl-rg-fal" transform="translate(67.0 64.1) rotate(-68.2)">
        <circle r="9.5" fill="#FFFFFF" />
        <circle cx="27" r="7" fill="#FFFFFF" />
        <polygon fill="#FFFFFF" points="0,-9.5 27,-7 27,7 0,9.5" />
        <circle cx="29" r="8" fill="#FFFFFF" />
      </g>
      <g className="hl-rg-far" transform="translate(133.0 64.1) rotate(-111.8)">
        <circle r="9.5" fill="#FFFFFF" />
        <circle cx="27" r="7" fill="#FFFFFF" />
        <polygon fill="#FFFFFF" points="0,-9.5 27,-7 27,7 0,9.5" />
        <circle cx="29" r="8" fill="#FFFFFF" />
      </g>
    </svg>
  );
}
