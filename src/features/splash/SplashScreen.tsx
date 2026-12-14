import { useEffect, useRef, useState } from 'react';
import { HighlandsLogo } from '@/components/HighlandsLogo';

interface Props {
  onEnter: () => void;
}

/** Duração do fade de saída, em ms (igual ao CSS de `.hl-splash--leaving`). */
const LEAVE_MS = 350;

/**
 * Tela de início com o logo animado do Fullsterkur, da marca Highlands.
 * Um toque, clique, Enter ou Espaço abre o app.
 */
export function SplashScreen({ onEnter }: Props) {
  const [leaving, setLeaving] = useState(false);
  const buttonRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    buttonRef.current?.focus();
  }, []);

  useEffect(() => {
    if (!leaving) return;
    const t = window.setTimeout(onEnter, LEAVE_MS);
    return () => window.clearTimeout(t);
  }, [leaving, onEnter]);

  return (
    <div className={`hl-splash${leaving ? ' hl-splash--leaving' : ''}`}>
      <button
        ref={buttonRef}
        type="button"
        className="hl-splash__button"
        aria-label="Fullsterkur, da Highlands. Toque para abrir o app"
        onClick={() => setLeaving(true)}
      >
        <HighlandsLogo
          animated
          title="Fullsterkur"
          size="min(64vw, 18rem)"
          className="hl-splash__logo"
        />
        <span className="hl-splash__wordmark" aria-hidden="true">
          FULLSTERKUR
        </span>
        <span className="hl-splash__brand" aria-hidden="true">
          HIGHLANDS
        </span>
        <span className="hl-splash__hint" aria-hidden="true">
          Toque para começar
        </span>
      </button>
    </div>
  );
}
